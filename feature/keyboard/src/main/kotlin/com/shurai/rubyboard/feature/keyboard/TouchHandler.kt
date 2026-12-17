// One multi-touch state machine for the whole key area. Per-key clickables cannot do rolling typing
// (a second finger must commit the first key at once), slides that cross keys, or glide; this can.
// Bütün tuş alanı için tek çoklu dokunma durum makinesi. Tuş başına tıklanabilirler kayan yazmayı
// (ikinci parmak ilk tuşu hemen yazmalı), tuşlar arası kaydırmayı ya da glide'ı yapamaz; bu yapar.
package com.shurai.rubyboard.feature.keyboard

import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.geometry.Offset
import com.shurai.rubyboard.core.model.FieldType
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.KeyboardState
import com.shurai.rubyboard.core.model.Panel
import com.shurai.rubyboard.core.model.ShiftState
import com.shurai.rubyboard.feature.keyboard.layout.KeyDef
import com.shurai.rubyboard.feature.keyboard.layout.KeyKind
import com.shurai.rubyboard.feature.keyboard.layout.KeyStyle
import com.shurai.rubyboard.feature.keyboard.layout.PopupSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

internal class TouchHandler(private val overlay: OverlayState) {
    // Updated from composition (SideEffect). / Kompozisyondan güncellenir (SideEffect).
    var geometry: KeyGeometry? = null
        private set
    var settings: KeyboardSettings = KeyboardSettings()
    var state: KeyboardState = KeyboardState()
    var emit: (KeyAction) -> Unit = {}
    var density: Float = 1f

    private var scope: CoroutineScope? = null
    private val touches = HashMap<Long, Touch>(4)
    private var lastShiftDownMs = 0L
    private var lastShiftLeftCaps = false

    private enum class Mode { KEY, POPUP, SPACE_CURSOR, DELETE_REPEAT, DELETE_SWIPE, GLIDE, DONE }

    private class Touch(var key: Int, val startX: Float, val startY: Float) {
        /** Key under the finger without the adaptive hitbox. / Uyarlanır alan olmadan parmağın altındaki tuş. */
        var baseKey = key
        var mode = Mode.KEY
        var job: Job? = null
        var anchorX = 0f
        /** Finger position when the popup opened; selection moves relative to it. / Pencere açıldığındaki parmak konumu. */
        var popupX = 0f
        var popupY = 0f
        /** The finger left its long-press spot; selection now follows it. / Parmak yerinden ayrıldı; seçim onu izler. */
        var popupMoved = false
        var lastX = 0f
        var lastY = 0f
        var emitted = 0
        var words = 0
        /** Swiped up far enough to type the key's hint on release. / Bırakınca ipucunu yazacak kadar yukarı kaydı. */
        var swipeUp = false
    }

    private fun dp(v: Float) = v * density

    fun updateGeometry(g: KeyGeometry) {
        val old = geometry
        geometry = g
        // A new page (different key set) invalidates held touches; a shift change keeps them.
        // Yeni sayfa (farklı tuş kümesi) tutulan dokunuşları geçersiz kılar; shift değişimi korur.
        if (old != null && old.keys.size != g.keys.size) cancelAll()
    }

    // Glide typing was removed at the user's request: it misfired and nobody used it.
    // Kaydırarak yazma kullanıcının isteğiyle kaldırıldı: yanlış tetikleniyordu ve kullanılmıyordu.
    private val glideEnabled: Boolean
        get() = false

    // Predictive hitbox only for plain letter taps on the letters page. / Tahmini alan yalnız harf sayfasında düz dokunuşta.
    private val adaptiveEnabled: Boolean
        get() = settings.adaptiveHitbox &&
            state.page == KeyPage.LETTERS &&
            state.fieldType != FieldType.PASSWORD &&
            state.nextCharWeights.isNotEmpty()

    /** Pointer loop; runs until the modifier leaves composition. / Değiştirici kompozisyondan çıkana dek döner. */
    suspend fun PointerInputScope.run() {
        coroutineScope {
            scope = this
            try {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        for (change in event.changes) {
                            val id = change.id.value
                            when {
                                change.changedToDownIgnoreConsumed() ->
                                    down(id, change.position.x, change.position.y, change.uptimeMillis)
                                change.changedToUpIgnoreConsumed() ->
                                    up(id, change.position.x, change.position.y, change.uptimeMillis)
                                change.pressed && change.positionChangeIgnoreConsumed() != Offset.Zero -> {
                                    val touch = touches[id]
                                    if (touch != null && touch.mode == Mode.GLIDE) {
                                        // Historical samples keep fast glide strokes smooth.
                                        // Geçmiş örnekler hızlı glide çizgilerini düzgün tutar.
                                        for (h in change.historical) {
                                            overlay.trail.add(h.position.x, h.position.y, h.uptimeMillis)
                                        }
                                    }
                                    move(id, change.position.x, change.position.y, change.uptimeMillis)
                                }
                            }
                        }
                    }
                }
            } finally {
                cancelAll()
                scope = null
            }
        }
    }

    fun cancelAll() {
        for (t in touches.values) {
            t.job?.cancel()
            if (t.mode == Mode.DELETE_SWIPE && t.words > 0) emit(KeyAction.PreviewDeleteWords(0))
        }
        touches.clear()
        overlay.clearAll()
    }

    // ---- Down / Basış ----

    private fun down(id: Long, x: Float, y: Float, t: Long) {
        val g = geometry ?: return
        // The one-handed side buttons handle their own touches. / Tek el yan düğmeleri kendi dokunuşunu işler.
        if (!g.inKeyRegion(x)) return
        // A second finger during glide is ignored, as on Gboard. / Glide sırasında ikinci parmak yok sayılır.
        if (touches.values.any { it.mode == Mode.GLIDE }) return
        val base = g.hitTest(x, y)
        if (base < 0) return
        val index = if (adaptiveEnabled) AdaptiveHitbox.hitTest(g, x, y, state.nextCharWeights) else base
        emit(KeyAction.KeyDownFeedback)

        // Rolling typing: the previous finger's key is typed now, before this one.
        // Kayan yazma: önceki parmağın tuşu şimdi, bundan önce yazılır.
        for (other in touches.values) {
            if (other.mode == Mode.KEY) {
                other.job?.cancel()
                finishTap(other)
                other.mode = Mode.DONE
            }
        }

        val touch = Touch(index, x, y)
        touch.lastX = x
        touch.lastY = y
        touch.baseKey = base
        touches[id] = touch
        overlay.setPressed(index, true)
        val key = g.keys[index]
        when (key.kind) {
            KeyKind.SHIFT -> {
                // Shift acts on down so "shift + letter" chords work; double tap = caps lock.
                // Shift basışta çalışır ki "shift + harf" birlikte çalışsın; çift dokunma = Caps Lock.
                if (t - lastShiftDownMs < Gestures.DOUBLE_TAP_MS && !lastShiftLeftCaps) {
                    emit(KeyAction.CapsLock)
                    lastShiftDownMs = 0L
                } else {
                    lastShiftLeftCaps = state.shift == ShiftState.CAPS_LOCK
                    emit(KeyAction.Shift)
                    lastShiftDownMs = t
                }
                touch.mode = Mode.DONE
            }
            KeyKind.CHAR -> {
                showPreview(index, key)
                if (key.popup != null) startLongPress(touch)
            }
            KeyKind.SPACE -> startLongPress(touch)
            KeyKind.DELETE -> startRepeat(touch)
            else -> Unit
        }
    }

    private fun showPreview(index: Int, key: KeyDef) {
        val previewable = settings.keyPopup &&
            key.style == KeyStyle.LETTER &&
            state.page != KeyPage.NUMBER && state.page != KeyPage.PHONE
        overlay.preview.intValue = if (previewable) index else -1
    }

    private fun startLongPress(touch: Touch) {
        touch.job?.cancel()
        touch.job = scope?.launch {
            delay(settings.longPressDelayMs.toLong())
            onLongPress(touch)
        }
    }

    private fun startRepeat(touch: Touch) {
        touch.job = scope?.launch {
            delay(settings.longPressDelayMs.toLong())
            if (touch.mode != Mode.KEY) return@launch
            touch.mode = Mode.DELETE_REPEAT
            var count = 0
            while (isActive) {
                count++
                emit(if (Gestures.isWordRepeat(count)) KeyAction.DeleteWords(1) else KeyAction.Backspace)
                delay(Gestures.repeatIntervalMs(count))
            }
        }
    }

    private fun onLongPress(touch: Touch) {
        if (touch.mode != Mode.KEY) return
        val g = geometry ?: return
        val key = g.keys.getOrNull(touch.key) ?: return
        when (key.kind) {
            // The globe key is gone (Figma T5-2): long-press on space opens the language list when there are
            // two or more languages; with one it turns space into a cursor trackpad, as a sideways slide does.
            // Küre tuşu kalktı (Figma T5-2): boşluğa uzun basmak 2+ dil varken dil listesini açar; tek dilde
            // boşluğu, yana kaydırma gibi, imleç trackpad'ine çevirir.
            KeyKind.SPACE -> {
                emit(KeyAction.KeyDownFeedback)
                if (settings.languages.size > 1) {
                    touch.mode = Mode.DONE
                    overlay.setPressed(touch.key, false)
                    emit(KeyAction.OpenPanel(Panel.LANGUAGES))
                } else {
                    touch.mode = Mode.SPACE_CURSOR
                    touch.anchorX = touch.lastX
                    touch.emitted = 0
                    overlay.cursorKey.intValue = touch.key
                }
            }
            KeyKind.CHAR -> {
                // Long-press ignores the adaptive guess: the popup belongs to the key really under the finger.
                // Uzun basma uyarlanır tahmini yok sayar: açılır pencere gerçekten parmağın altındaki tuşundur.
                var spec = key.popup ?: return
                val base = touch.baseKey
                if (base != touch.key) {
                    val baseSpec = g.keys.getOrNull(base)?.takeIf { it.kind == KeyKind.CHAR }?.popup
                    if (baseSpec != null) {
                        overlay.setPressed(touch.key, false)
                        touch.key = base
                        overlay.setPressed(base, true)
                        spec = baseSpec
                    }
                }
                touch.mode = Mode.POPUP
                overlay.preview.intValue = -1
                emit(KeyAction.KeyDownFeedback)
                touch.popupX = touch.lastX
                touch.popupY = touch.lastY
                openPopup(g, touch.key, spec)
            }
            else -> Unit
        }
    }

    private fun openPopup(g: KeyGeometry, index: Int, spec: PopupSpec) {
        val longest = spec.rows.maxOf { row -> row.maxOf { it.length } }
        val cellW = if (longest > 2) dp(16f) + dp(10f) * longest else dp(38f)
        val cellH = (dp(46f) * g.height(index) / dp(NORMAL_KEY_HEIGHT_DP)).coerceAtLeast(dp(38f))
        val gap = dp(2f)
        val pad = dp(4f)
        val cols = spec.columns
        val width = cols * cellW + (cols - 1) * gap + pad * 2
        val height = spec.rows.size * cellH + (spec.rows.size - 1) * gap + pad * 2
        // Default cell centred over the key. When that runs past the right edge, the rows are mirrored so the
        // default (the Turkish letter) still sits right above the finger and the rest extend to the left.
        // Varsayılan hücre tuşun üstünde ortalanır. Sağ kenardan taşarsa satırlar aynalanır; böylece varsayılan
        // (Türkçe harf) yine parmağın tam üstünde kalır, kalanlar sola uzanır.
        var shown = spec
        var wanted = g.centerX(index) - (pad + spec.defaultCol * (cellW + gap) + cellW / 2f)
        if (wanted + width > g.totalWidth) {
            shown = spec.mirrored()
            wanted = g.centerX(index) - (pad + shown.defaultCol * (cellW + gap) + cellW / 2f)
        }
        val left = wanted.coerceIn(0f, (g.totalWidth - width).coerceAtLeast(0f))
        // Never higher than one cell above the key area, so it stays inside the keyboard window (over the strip).
        // Tuş alanının bir hücreden fazla üstüne çıkmaz; klavye penceresinin içinde (şeridin üstünde) kalır.
        val top = (g.top[index] - dp(4f) - height).coerceAtLeast(-cellH)
        overlay.popupRow.intValue = shown.defaultRow
        overlay.popupCol.intValue = shown.defaultCol
        overlay.popup = PopupUi(shown, index, left, top, cellW, cellH, gap, pad)
    }

    // ---- Move / Hareket ----

    private fun move(id: Long, x: Float, y: Float, t: Long) {
        val touch = touches[id] ?: return
        touch.lastX = x
        touch.lastY = y
        val g = geometry ?: return
        when (touch.mode) {
            Mode.KEY -> moveKey(touch, g, x, y, t)
            Mode.POPUP -> {
                val popup = overlay.popup ?: return
                if (!touch.popupMoved && hypot(x - touch.popupX, y - touch.popupY) > dp(POPUP_SLOP_DP)) touch.popupMoved = true
                val (row, col) = popup.cellFor(x, y, touch.popupMoved)
                overlay.popupRow.intValue = row
                overlay.popupCol.intValue = col
            }
            Mode.SPACE_CURSOR -> {
                val steps = Gestures.cursorSteps(x - touch.anchorX, dp(Gestures.CURSOR_STEP_DP))
                val delta = steps - touch.emitted
                if (delta != 0) {
                    touch.emitted = steps
                    emit(KeyAction.MoveCursor(delta))
                }
            }
            Mode.DELETE_SWIPE -> updateDeleteSwipe(touch, x)
            Mode.GLIDE -> {
                overlay.trail.add(x, y, t)
                overlay.trail.commit()
            }
            Mode.DELETE_REPEAT, Mode.DONE -> Unit
        }
    }

    private fun moveKey(touch: Touch, g: KeyGeometry, x: Float, y: Float, t: Long) {
        val key = g.keys.getOrNull(touch.key) ?: return
        val dx = x - touch.startX
        when (key.kind) {
            KeyKind.SPACE -> if (settings.spaceCursorSlide && abs(dx) > dp(Gestures.SLIDE_START_DP)) {
                touch.job?.cancel()
                touch.mode = Mode.SPACE_CURSOR
                touch.anchorX = x
                touch.emitted = 0
                overlay.cursorKey.intValue = touch.key
            }
            KeyKind.DELETE -> if (settings.deleteSwipe && -dx > dp(Gestures.SLIDE_START_DP)) {
                touch.job?.cancel()
                touch.mode = Mode.DELETE_SWIPE
                touch.words = 0
                overlay.deleteKey.intValue = touch.key
                overlay.deleteWords.intValue = 0
                updateDeleteSwipe(touch, x)
            }
            KeyKind.CHAR -> {
                val distance = hypot(dx, y - touch.startY)
                updateSwipeUp(touch, g, key, dx, touch.startY - y)
                // After a swipe up, glide starts only once the finger crosses onto another key, so a short flick
                // up (which leaves the top row upward and still hits the same key) never becomes a glide.
                // Yukarı kaydırmadan sonra glide yalnız parmak başka bir tuşa geçince başlar; kısa yukarı fiske
                // (üst satırdan yukarı çıkar, yine aynı tuşa düşer) asla glide olmaz.
                if (glideEnabled && key.glideChar != null && distance > g.unitKeyWidth * GLIDE_START_KEYS &&
                    (!touch.swipeUp || g.hitTest(x, y) != touch.key)
                ) {
                    touch.swipeUp = false
                    startGlide(touch, x, y, t)
                    return
                }
                // A swipe up stays on its key. / Yukarı kaydırma tuşunda kalır.
                if (touch.swipeUp) return
                // A small wobble must not undo the adaptive choice. / Küçük titreme uyarlanır seçimi bozmamalı.
                if (touch.key != touch.baseKey && distance < dp(ADAPTIVE_SLOP_DP)) return
                // Without glide the finger may slide to correct the key before release.
                // Glide yokken parmak bırakmadan önce tuşu düzeltmek için kayabilir.
                val now = g.hitTest(x, y)
                if (now != touch.key && now >= 0 && g.keys[now].kind == KeyKind.CHAR) {
                    overlay.setPressed(touch.key, false)
                    touch.key = now
                    touch.baseKey = now
                    overlay.setPressed(now, true)
                    showPreview(now, g.keys[now])
                    if (g.keys[now].popup != null) startLongPress(touch) else touch.job?.cancel()
                }
            }
            else -> Unit
        }
    }

    /**
     * Swipe up types the corner hint at once (Gboard-like): mostly vertical, at least [SWIPE_UP_KEYS] of the
     * key's height. Sliding back down undoes it, so the plain letter or the long-press is still reachable.
     * Yukarı kaydırma köşe ipucunu hemen yazar (Gboard gibi): çoğunlukla dikey, en az tuş yüksekliğinin
     * [SWIPE_UP_KEYS] katı. Geri aşağı kaydırmak bunu geri alır; düz harf ya da uzun basma yine erişilebilir.
     */
    private fun updateSwipeUp(touch: Touch, g: KeyGeometry, key: KeyDef, dx: Float, up: Float) {
        if (!settings.swipeUpHint || key.hint == null) return
        val threshold = g.height(touch.key) * SWIPE_UP_KEYS
        if (!touch.swipeUp && up > threshold && up > abs(dx) * SWIPE_UP_RATIO) {
            touch.swipeUp = true
            touch.job?.cancel()
            // The letter bubble goes away: release will not type that letter. / Harf balonu kalkar: bırakış o harfi yazmaz.
            if (overlay.preview.intValue == touch.key) overlay.preview.intValue = -1
            emit(KeyAction.KeyDownFeedback)
        } else if (touch.swipeUp && up < threshold / 2f) {
            touch.swipeUp = false
            showPreview(touch.key, key)
            if (key.popup != null) startLongPress(touch)
        }
    }

    private fun updateDeleteSwipe(touch: Touch, x: Float) {
        val words = Gestures.deleteWords(touch.startX - x, dp(Gestures.DELETE_WORD_STEP_DP))
        if (words != touch.words) {
            touch.words = words
            overlay.deleteWords.intValue = words
            emit(KeyAction.PreviewDeleteWords(words))
        }
    }

    private fun startGlide(touch: Touch, x: Float, y: Float, t: Long) {
        touch.job?.cancel()
        touch.mode = Mode.GLIDE
        overlay.setPressed(touch.key, false)
        overlay.preview.intValue = -1
        val trail = overlay.trail
        trail.reset()
        trail.add(touch.startX, touch.startY, t)
        trail.add(x, y, t)
        trail.commit()
        overlay.glideActive.value = true
    }

    // ---- Up / Bırakma ----

    private fun up(id: Long, x: Float, y: Float, t: Long) {
        val touch = touches.remove(id) ?: return
        touch.job?.cancel()
        overlay.setPressed(touch.key, false)
        if (overlay.preview.intValue == touch.key) overlay.preview.intValue = -1
        when (touch.mode) {
            Mode.KEY -> finishTap(touch)
            Mode.POPUP -> {
                val popup = overlay.popup
                overlay.popup = null
                if (popup != null) {
                    val (row, col) = popup.cellFor(x, y, touch.popupMoved)
                    emit(KeyAction.Text(popup.spec.rows[row][col]))
                }
            }
            Mode.SPACE_CURSOR -> overlay.cursorKey.intValue = -1
            Mode.DELETE_SWIPE -> {
                overlay.deleteKey.intValue = -1
                overlay.deleteWords.intValue = 0
                emit(if (touch.words > 0) KeyAction.DeleteWords(touch.words) else KeyAction.PreviewDeleteWords(0))
            }
            Mode.GLIDE -> {
                val g = geometry
                overlay.trail.add(x, y, t)
                overlay.trail.commit()
                val path = overlay.trail.toPoints()
                // The overlay fades the trail out and then resets it. / Katman izi söndürür, sonra sıfırlar.
                overlay.glideActive.value = false
                if (g != null) emit(KeyAction.Glide(path, g.glideKeys))
            }
            Mode.DELETE_REPEAT, Mode.DONE -> Unit
        }
    }

    /** The plain tap of a key. / Tuşun düz dokunuşu. */
    private fun finishTap(touch: Touch) {
        val g = geometry ?: return
        val key = g.keys.getOrNull(touch.key) ?: return
        overlay.setPressed(touch.key, false)
        if (overlay.preview.intValue == touch.key) overlay.preview.intValue = -1
        val hint = key.hint
        if (touch.swipeUp && hint != null) emit(KeyAction.Text(hint)) else tapAction(key)?.let(emit)
    }

    fun tapAction(key: KeyDef): KeyAction? = when (key.kind) {
        KeyKind.CHAR -> KeyAction.Text(key.text)
        KeyKind.SPACE -> KeyAction.Space
        KeyKind.DELETE -> KeyAction.Backspace
        KeyKind.ENTER -> KeyAction.Enter
        KeyKind.SYMBOLS -> KeyAction.ShowPage(KeyPage.SYMBOLS_1)
        KeyKind.SYMBOLS_2 -> KeyAction.ShowPage(KeyPage.SYMBOLS_2)
        KeyKind.LETTERS -> KeyAction.ShowPage(KeyPage.LETTERS)
        KeyKind.EMOJI -> KeyAction.OpenPanel(Panel.EMOJI)
        KeyKind.SHIFT -> null
    }

    private companion object {
        /** Movement (in key widths) that turns a letter press into glide. / Harf basışını glide'a çeviren hareket. */
        const val GLIDE_START_KEYS = 0.9f

        /** Movement before a slide may override the adaptive key. / Kaymanın uyarlanır tuşu geçersiz kılabileceği mesafe. */
        const val ADAPTIVE_SLOP_DP = 10f

        /** Upward travel (in key heights) that arms swipe-up-for-hint. / Yukarı-ipucunu kuran yukarı yol (tuş boyu). */
        const val SWIPE_UP_KEYS = 0.4f

        /** Swipe up must be this much more vertical than horizontal. / Yukarı kaydırma bu kat daha dikey olmalı. */
        const val SWIPE_UP_RATIO = 1.5f
    }
}

/** Finger travel (dp) before the long-press selection starts following the finger. / Seçimin parmağı izlemesi için gereken yol. */
private const val POPUP_SLOP_DP = 10f
