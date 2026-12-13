// Pure gesture maths (distance → words, distance → cursor steps, backspace repeat speed), kept apart
// from pointer code so the feel can be tuned and unit-tested.
// Saf hareket hesapları (mesafe → kelime, mesafe → imleç adımı, geri tuşu tekrar hızı); işaretçi kodundan
// ayrı ki his ayarlanabilsin ve birim testi yapılabilsin.
package com.shurai.rubyboard.feature.keyboard

import kotlin.math.pow
import kotlin.math.roundToInt

object Gestures {
    /** dp per word for the delete swipe. / Silme kaydırmasında kelime başına dp. */
    const val DELETE_WORD_STEP_DP = 24f

    /** dp per character for the space-bar cursor. / Boşluk imlecinde karakter başına dp. */
    const val CURSOR_STEP_DP = 12f

    /** Movement that turns a space/delete press into a slide. / Basışı kaydırmaya çeviren hareket. */
    const val SLIDE_START_DP = 14f

    /** After this many repeated characters, backspace deletes whole words. / Bu kadar karakterden sonra kelime siler. */
    const val REPEAT_CHARS_BEFORE_WORDS = 20

    /** Second tap within this time makes shift caps lock. / Bu süre içinde ikinci dokunuş Caps Lock. */
    const val DOUBLE_TAP_MS = 300L

    /**
     * Words selected by dragging left [distancePx] from the backspace key: the first word after half
     * a step, then one per step. Back at the start (or right of it) → 0, which cancels.
     *
     * Geri tuşundan sola [distancePx] sürüklemeyle seçilen kelime: ilki yarım adımda, sonra her adımda bir.
     * Başlangıca (ya da sağına) dönünce 0, yani iptal.
     */
    fun deleteWords(distancePx: Float, stepPx: Float): Int {
        if (distancePx <= 0f || stepPx <= 0f) return 0
        return (distancePx / stepPx).roundToInt()
    }

    /** Signed cursor steps for a horizontal drag, truncated toward zero. / Yatay sürükleme için işaretli adım. */
    fun cursorSteps(dxPx: Float, stepPx: Float): Int {
        if (stepPx <= 0f) return 0
        return (dxPx / stepPx).toInt()
    }

    /**
     * Delay before repeat number [count] (1-based): starts at 100 ms and speeds up to 40 ms; in word mode
     * a calmer 220 ms so the user can stop in time.
     *
     * [count]. tekrardan önceki bekleme (1'den): 100 ms'den 40 ms'ye hızlanır; kelime kipinde kullanıcı
     * zamanında durabilsin diye daha sakin 220 ms.
     */
    fun repeatIntervalMs(count: Int): Long {
        if (isWordRepeat(count)) return 220L
        val ms = 100.0 * 0.9.pow((count - 1).coerceAtLeast(0))
        return ms.coerceAtLeast(40.0).toLong()
    }

    fun isWordRepeat(count: Int): Boolean = count > REPEAT_CHARS_BEFORE_WORDS
}
