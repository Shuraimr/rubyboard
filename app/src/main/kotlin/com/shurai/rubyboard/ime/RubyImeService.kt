// The keyboard service. Hosts a Compose UI as the input view and turns key taps into InputConnection calls.
// Why it implements LifecycleOwner/SavedStateRegistryOwner: ComposeView looks for both on the window's
// decor view, and an IME window (unlike an Activity) does not provide them by itself.
//
// Klavye servisi. Compose arayüzünü giriş görünümü olarak barındırır, tuş dokunuşlarını InputConnection çağrılarına çevirir.
// Neden LifecycleOwner/SavedStateRegistryOwner: ComposeView ikisini de pencerenin decor view'ında arar;
// IME penceresi (Activity'nin aksine) bunları kendiliğinden sağlamaz.
package com.shurai.rubyboard.ime

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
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
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme

class RubyImeService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onCreateInputView(): View {
        window.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                RubyTheme {
                    KeyboardPlaceholder(onKey = ::onKey)
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    private fun onKey(key: KeyAction) {
        val ic = currentInputConnection ?: return
        when (key) {
            is KeyAction.Text -> ic.commitText(key.text, 1)
            // Key events (not deleteSurroundingText) so a selection is deleted as a whole.
            // Seçim bütün olarak silinsin diye deleteSurroundingText değil tuş olayı.
            KeyAction.Backspace -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            KeyAction.Enter -> enter()
        }
    }

    // Runs the field's action (Send, Search, Go…) when it has one, otherwise inserts a new line.
    // Alanın bir eylemi (Gönder, Ara, Git…) varsa onu çalıştırır, yoksa yeni satır ekler.
    private fun enter() {
        val info = currentInputEditorInfo
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val noEnterAction = info != null && (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (!noEnterAction && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            currentInputConnection?.performEditorAction(action)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }
}
