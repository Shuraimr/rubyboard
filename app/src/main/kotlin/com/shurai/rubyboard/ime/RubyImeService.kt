// The keyboard service: hosts the Compose UI, wires settings/clipboard/dictionary to the controller,
// and does the Android-only work (haptics, sound, switching IMEs, launching activities).
// Why it implements LifecycleOwner/SavedStateRegistryOwner: ComposeView looks for both on the window's
// decor view, and an IME window (unlike an Activity) does not provide them by itself.
//
// Klavye servisi: Compose arayüzünü barındırır, ayar/pano/sözlüğü denetleyiciye bağlar ve yalnız
// Android'e özgü işleri yapar (titreşim, ses, IME değiştirme, etkinlik açma).
// Neden LifecycleOwner/SavedStateRegistryOwner: ComposeView ikisini pencerenin decor view'ında arar;
// IME penceresi (Activity'nin aksine) bunları kendiliğinden sağlamaz.
package com.shurai.rubyboard.ime

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.shurai.rubyboard.core.data.ClipboardWatcher
import com.shurai.rubyboard.core.data.DataGraph
import com.shurai.rubyboard.core.dictionary.RubyDictionary
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.settings.SettingsActivity
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RubyImeService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner, ImeHost {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // One thread for the dictionary: the engine is not thread-safe and must never block typing.
    // Sözlük için tek iş parçacığı: motor iş parçacığı güvenli değil ve yazmayı asla bekletmemeli.
    private val engineExecutor = Executors.newSingleThreadExecutor { r -> Thread(r, "rubyboard-dict").apply { priority = Thread.NORM_PRIORITY - 1 } }
    private val engineDispatcher = engineExecutor.asCoroutineDispatcher()
    private val engine = RubyDictionary()

    private lateinit var controller: ImeController
    private lateinit var clipboardWatcher: ClipboardWatcher
    private var vibrator: Vibrator? = null
    private var audio: AudioManager? = null

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        val settingsRepo = DataGraph.settings(this)
        val clipboardRepo = DataGraph.clipboard(this)
        val learnedRepo = DataGraph.learnedWords(this)
        controller = ImeController(
            host = this,
            scope = scope,
            engine = engine,
            engineDispatcher = engineDispatcher,
            settingsRepository = settingsRepo,
            clipboard = clipboardRepo,
            learnedWords = learnedRepo,
            emojiRecents = DataGraph.emojiRecents(this),
        )
        vibrator = getSystemService(VibratorManager::class.java)?.defaultVibrator
        audio = getSystemService(AudioManager::class.java)

        clipboardWatcher = ClipboardWatcher(
            context = this,
            repository = clipboardRepo,
            settings = settingsRepo.settings,
            scope = scope,
            incognito = { controller.state.value.incognito },
        )
        clipboardWatcher.start()

        scope.launch {
            settingsRepo.settings.collect { s ->
                controller.onSettings(s)
                // Engine options live on its own thread. / Motor seçenekleri kendi iş parçacığında.
                launch(engineDispatcher) {
                    engine.setBlockOffensive(s.blockOffensive)
                    engine.setTurkishLayout(s.turkishLayout)
                }
            }
        }
        scope.launch { clipboardWatcher.offer.collect { controller.onClipboardOffer(it) } }
        scope.launch { loadDictionaries(learnedRepo) }
        // Learned words are written at most every 30 s while typing. / Öğrenilenler yazarken en çok 30 sn'de bir yazılır.
        scope.launch {
            while (isActive) {
                delay(30_000)
                controller.persistLearned()
            }
        }
        // Expired clipboard items are dropped every few minutes. / Süresi dolan pano öğeleri birkaç dakikada bir atılır.
        scope.launch {
            while (isActive) {
                clipboardRepo.prune(controller.settings)
                delay(5 * 60_000)
            }
        }
    }

    private suspend fun loadDictionaries(learnedRepo: com.shurai.rubyboard.core.model.LearnedWordsRepository) {
        val learned = learnedRepo.data.first()
        withContext(engineDispatcher) {
            // Active language first so suggestions appear as soon as possible. / Önce etkin dil.
            val first = controller.settings.activeLanguage
            val order = listOf(first) + Language.entries.filter { it != first }
            for (language in order) {
                runCatching {
                    assets.open("dict/${language.tag}.txt").use { engine.load(language, it) }
                }
                runCatching {
                    assets.open("dict/${language.tag}_block.txt").use { engine.loadBlocklist(language, it) }
                }
            }
            engine.restoreLearned(learned)
        }
    }

    override fun onCreateInputView(): View {
        window.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val state by controller.state.collectAsState()
                val settings by DataGraph.settings(context).settings.collectAsState(initial = controller.settings)
                val clips by DataGraph.clipboard(context).items.collectAsState(initial = emptyList())
                val recents by DataGraph.emojiRecents(context).recents.collectAsState(initial = emptyList())
                val skinTone by DataGraph.emojiRecents(context).skinTone.collectAsState(initial = null)
                KeyboardRoot(
                    state = state,
                    settings = settings,
                    clips = clips,
                    emojiRecents = recents,
                    skinTone = skinTone,
                    onSkinTone = { tone -> scope.launch { DataGraph.emojiRecents(context).setSkinTone(tone) } },
                    onAction = controller::handle,
                )
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        if (info != null) controller.onStartInput(info, restarting)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        controller.onFinishInput()
        super.onFinishInput()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        controller.onUpdateSelection(newSelStart, newSelEnd, candidatesStart, candidatesEnd)
    }

    // The full-screen extract UI in landscape hides the app; keep the app visible. / Yatayda tam ekran yerine uygulama görünsün.
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onDestroy() {
        // The repository coalesces writes every 2 s; save and flush now so nothing learned is lost.
        // Depo yazmaları 2 sn'de birleştirir; öğrenilen kaybolmasın diye şimdi kaydet ve yaz.
        val learned = DataGraph.learnedWords(this)
        kotlinx.coroutines.runBlocking {
            kotlinx.coroutines.withTimeoutOrNull(800) {
                controller.persistLearnedNow()
                learned.flush()
            }
        }
        clipboardWatcher.stop()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        scope.cancel()
        engineExecutor.shutdown()
        super.onDestroy()
    }

    // ---- ImeHost -------------------------------------------------------------------------------------

    override val inputConnection: InputConnection? get() = currentInputConnection
    override val editorInfo: EditorInfo? get() = currentInputEditorInfo

    override fun sendKey(keyCode: Int, metaState: Int) {
        val ic = currentInputConnection ?: return
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
        ic.sendKeyEvent(KeyEvent(now, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, keyCode, 0, metaState))
    }

    override fun performEditorAction(action: Int) {
        currentInputConnection?.performEditorAction(action)
    }

    override fun hideKeyboard() = requestHideSelf(0)

    override fun switchIme() {
        getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
    }

    /** Hands over to the system voice IME (e.g. Google voice typing); we have no recognizer ourselves. / Sistem ses klavyesine geçer. */
    override fun openVoiceInput() {
        val imm = getSystemService(InputMethodManager::class.java) ?: return
        for (ime in imm.enabledInputMethodList) {
            val subtypes = imm.getEnabledInputMethodSubtypeList(ime, true)
            val voice = subtypes.firstOrNull { it.mode == "voice" } ?: continue
            switchInputMethod(ime.id, voice)
            return
        }
        switchIme()
    }

    override fun openSettings() {
        startActivity(Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun feedback() {
        val s = controller.settings
        if (s.haptics && s.hapticStrength > 0) {
            val amplitude = (s.hapticStrength * 255 / 100).coerceIn(1, 255)
            vibrator?.vibrate(VibrationEffect.createOneShot(12, amplitude))
        }
        if (s.keySound && s.soundVolume > 0) {
            audio?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, s.soundVolume / 100f)
        }
    }

    override fun canSwitchIme(): Boolean = shouldOfferSwitchingToNextInputMethod()

    override fun recordOwnCopy(text: String) = clipboardWatcher.recordOwnCopy(text)

    override fun dismissClipboardOffer() = clipboardWatcher.dismissOffer()
}
