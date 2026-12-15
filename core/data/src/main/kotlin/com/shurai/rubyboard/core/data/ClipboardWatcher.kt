// Watches the system clipboard while the keyboard is alive: records new clips into history and offers
// the latest one in the strip for a short time (like FlorisBoard's "clipboard suggestion").
// Why only while alive: Android lets only the focused/default IME read the clipboard in the background.
// Klavye yaşarken sistem panosunu izler: yeni kopyaları geçmişe yazar, sonuncuyu kısa süre şeritte önerir
// (FlorisBoard'un "pano önerisi" gibi).
// Neden yalnız yaşarken: Android arka planda panoyu yalnız odaktaki/varsayılan IME'nin okumasına izin verir.
package com.shurai.rubyboard.core.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.SystemClock
import com.shurai.rubyboard.core.model.ClipboardRepository
import com.shurai.rubyboard.core.model.KeyboardSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ClipboardWatcher(
    context: Context,
    private val repository: ClipboardRepository,
    private val settings: Flow<KeyboardSettings>,
    private val scope: CoroutineScope,
    /** True while the current field is incognito (no history). / Geçerli alan gizliyken true (geçmiş yok). */
    private val incognito: () -> Boolean = { false },
    private val clock: () -> Long = System::currentTimeMillis,
    /** Clip text is read here; coerceToText may open a content URI. / Metin burada okunur; coerceToText URI açabilir. */
    private val readDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val appContext = context.applicationContext
    private val clipboard = appContext.getSystemService(ClipboardManager::class.java)

    private val _offer = MutableStateFlow<String?>(null)

    /** Latest clip offered to the strip: null when none, older than 60 s, used or dismissed. / Şeritte önerilen son kopya. */
    val offer: StateFlow<String?> = _offer.asStateFlow()

    private sealed interface Event {
        /** System clip changed (initial = check on start). / Sistem kopyası değişti (initial = başlangıç denetimi). */
        data class SystemChanged(val initial: Boolean) : Event
        data class OwnCopy(val text: String) : Event
    }

    // Unlimited but processed one by one, so two quick copies land in order.
    // Sınırsız ama tek tek işlenir; iki hızlı kopya sırayla yazılır.
    private var events: Channel<Event>? = null
    private var jobs: List<Job> = emptyList()
    private var offerJob: Job? = null
    @Volatile private var latestSettings: KeyboardSettings? = null
    private var lastText: String? = null
    private var lastTimeMs = 0L

    private val listener = ClipboardManager.OnPrimaryClipChangedListener {
        events?.trySend(Event.SystemChanged(initial = false))
    }

    fun start() {
        if (events != null) return
        val channel = Channel<Event>(Channel.UNLIMITED)
        events = channel
        jobs = listOf(
            scope.launch {
                settings.collect {
                    latestSettings = it
                    if (!it.clipboardSuggestion) dismissOffer()
                }
            },
            scope.launch { for (e in channel) handle(e) },
        )
        clipboard?.addPrimaryClipChangedListener(listener)
        // Pick up a clip copied while the keyboard was not running. / Klavye yokken yapılan kopyayı yakala.
        channel.trySend(Event.SystemChanged(initial = true))
    }

    fun stop() {
        clipboard?.removePrimaryClipChangedListener(listener)
        events?.close()
        events = null
        jobs.forEach { it.cancel() }
        jobs = emptyList()
        dismissOffer()
    }

    fun dismissOffer() {
        offerJob?.cancel()
        offerJob = null
        _offer.value = null
    }

    /** Call when the keyboard itself copies/cuts so it is recorded too. / Klavye kendisi kopyalayınca/kesince çağır. */
    fun recordOwnCopy(text: String) {
        val channel = events
        if (channel != null) {
            channel.trySend(Event.OwnCopy(text))
        } else {
            scope.launch { handle(Event.OwnCopy(text)) }
        }
    }

    private suspend fun handle(event: Event) {
        val clip: ReadClip = when (event) {
            is Event.OwnCopy -> ReadClip(event.text, sensitive = false, ageMs = 0L)
            is Event.SystemChanged -> withContext(readDispatcher) { readPrimaryClip() } ?: return
        }
        val initial = event is Event.SystemChanged && event.initial
        // A live change is new by definition; only the start-up check trusts the clip timestamp.
        // Canlı değişiklik tanım gereği yenidir; yalnız başlangıç denetimi kopya zaman damgasına güvenir.
        val ageMs = if (initial) clip.ageMs else 0L
        val text = clip.text
        if (text.isBlank()) return
        // The app's own mark wins; otherwise guess (OTP / password) so the panel masks it and it stays in memory only.
        // Uygulamanın kendi işareti önce gelir; yoksa tahmin et (OTP / şifre): panel maskeler, yalnız bellekte kalır.
        val sensitive = clip.sensitive || SensitiveClip.looksSensitive(text)
        val now = clock()
        // Android often fires the listener twice for one copy; our own copy also echoes back.
        // Android tek kopyada dinleyiciyi çoğu kez iki kez çağırır; kendi kopyamız da geri yankılanır.
        if (text == lastText && now - lastTimeMs < ECHO_WINDOW_MS) return
        if (initial && (text == lastText || ageMs >= OFFER_LIFETIME_MS)) {
            // Old clip at start-up: remember it so a later echo is ignored, but neither store nor offer.
            // Başlangıçta eski kopya: sonraki yankı yok sayılsın diye hatırla, ama ne sakla ne öner.
            lastText = text
            lastTimeMs = now
            return
        }
        lastText = text
        lastTimeMs = now

        val s = latestSettings ?: settings.firstOrNull() ?: KeyboardSettings()
        if (s.clipboardHistory && !incognito()) {
            repository.add(text, sensitive)
            repository.prune(s, now)
        }
        if (s.clipboardSuggestion) {
            offer(FileClipboardRepository.capText(text), if (sensitive) SENSITIVE_OFFER_MS else OFFER_LIFETIME_MS - ageMs)
        }
    }

    private fun offer(text: String, lifetimeMs: Long) {
        offerJob?.cancel()
        _offer.value = text
        offerJob = scope.launch {
            delay(lifetimeMs.coerceAtLeast(0))
            if (_offer.value == text) _offer.value = null
        }
    }

    private class ReadClip(val text: String, val sensitive: Boolean, val ageMs: Long)

    private fun readPrimaryClip(): ReadClip? {
        val cm = clipboard ?: return null
        val clip: ClipData = try {
            cm.primaryClip
        } catch (_: SecurityException) {
            // Not the focused/default IME right now. / Şu an odaktaki/varsayılan IME değiliz.
            null
        } catch (_: RuntimeException) {
            null
        } ?: return null
        if (clip.itemCount == 0) return null
        val desc = clip.description
        val sensitive = try {
            desc?.extras?.getBoolean(EXTRA_IS_SENSITIVE, false) == true
        } catch (_: RuntimeException) {
            false
        }
        val text = try {
            clip.getItemAt(0).coerceToText(appContext)?.toString()
        } catch (_: SecurityException) {
            null
        } catch (_: RuntimeException) {
            null
        } ?: return null
        // ClipDescription timestamp is elapsedRealtime-based (0 when unknown → treated as old).
        // ClipDescription zaman damgası elapsedRealtime tabanlı (bilinmiyorsa 0 → eski sayılır).
        val stamp = desc?.timestamp ?: 0L
        val age = if (stamp > 0) (SystemClock.elapsedRealtime() - stamp).coerceAtLeast(0) else Long.MAX_VALUE / 2
        return ReadClip(text, sensitive, age)
    }

    companion object {
        /** ClipDescription.EXTRA_IS_SENSITIVE (API 33), as a literal because minSdk is 31. / minSdk 31 olduğu için düz metin. */
        const val EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE"
        const val OFFER_LIFETIME_MS = 60_000L
        const val SENSITIVE_OFFER_MS = FileClipboardRepository.SENSITIVE_LIFETIME_MS
        private const val ECHO_WINDOW_MS = 1_500L
    }
}
