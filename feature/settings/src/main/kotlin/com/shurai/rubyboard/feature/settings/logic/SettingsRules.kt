// Pure rules behind the settings controls: option lists, value buckets and the "at least one language" rule.
// Ayar denetimlerinin arkasındaki saf kurallar: seçenek listeleri, değer dilimleri ve "en az bir dil" kuralı.
package com.shurai.rubyboard.feature.settings.logic

import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Language

object SettingsRules {
    /**
     * Clipboard expiry choices in minutes: 15 min, 1 h, 1 day, never ([EXPIRY_NEVER]). Pinned items never expire.
     * Pano silinme seçenekleri (dakika): 15 dk, 1 sa, 1 gün, hiç ([EXPIRY_NEVER]). Sabitlenenler hiç silinmez.
     */
    val CLIPBOARD_EXPIRY_MINUTES = listOf(15, 60, 1_440, EXPIRY_NEVER)

    /** core:data contract: 0 minutes = never expire. / core:data sözleşmesi: 0 dakika = hiç silinmez. */
    const val EXPIRY_NEVER = 0

    /** Clipboard history size choices. / Pano geçmişi boyut seçenekleri. */
    val CLIPBOARD_MAX_ITEMS = listOf(20, 50, 100)

    /** Long-press slider step in ms. / Uzun basma kaydırıcısı adımı (ms). */
    const val LONG_PRESS_STEP_MS = 50

    /** The option closest to [value] (a stored value may predate the current list). / [value]'ye en yakın seçenek. */
    fun nearest(value: Int, options: List<Int>): Int = options.minBy { kotlin.math.abs(it - value) }

    /** Expiry choice for a stored value; 0 (never) is matched exactly, not by distance. / Saklanan değerin seçeneği. */
    fun expiryChoice(minutes: Int): Int =
        if (minutes <= EXPIRY_NEVER) EXPIRY_NEVER else nearest(minutes, CLIPBOARD_EXPIRY_MINUTES.filter { it != EXPIRY_NEVER })

    /** 0..100 → 0 light, 1 medium, 2 strong. / 0..100 → 0 hafif, 1 orta, 2 güçlü. */
    fun strengthBucket(value: Int): Int = when {
        value < 34 -> 0
        value < 67 -> 1
        else -> 2
    }

    /** Snaps a long-press delay into range and onto the slider step. / Uzun basma süresini aralığa ve adıma oturtur. */
    fun snapLongPress(ms: Int): Int {
        val r = KeyboardSettings.LONG_PRESS_RANGE
        val snapped = Math.round(ms / LONG_PRESS_STEP_MS.toFloat()) * LONG_PRESS_STEP_MS
        return snapped.coerceIn(r.first, r.last)
    }

    /**
     * Enables or disables [language], keeping at least one language and an enabled active language.
     * Order follows [Language.entries] so the language list is stable.
     *
     * [language]'ı açar ya da kapatır; en az bir dil ve etkin bir aktif dil kalır.
     * Sıra [Language.entries]'i izler, böylece dil listesi kararlı olur.
     */
    fun setLanguageEnabled(s: KeyboardSettings, language: Language, enabled: Boolean): KeyboardSettings {
        val next = Language.entries.filter { if (it == language) enabled else it in s.languages }
        if (next.isEmpty()) return s
        val active = if (s.activeLanguage in next) s.activeLanguage else next.first()
        return s.copy(languages = next, activeLanguage = active)
    }

    /** Makes [language] active, enabling it if needed. / [language]'ı aktif yapar, gerekirse açar. */
    fun setActiveLanguage(s: KeyboardSettings, language: Language): KeyboardSettings =
        setLanguageEnabled(s, language, true).copy(activeLanguage = language)

    // -----------------------------------------------------------------------------------------
    // Appearance / Görünüm
    // -----------------------------------------------------------------------------------------

    /** Ranges mirror core:data clamping. / Aralıklar core:data sınırlamasıyla aynı. */
    val LABEL_SCALE_RANGE = 80..130
    val BACKGROUND_DIM_RANGE = 0..80
    val KEY_OPACITY_RANGE = 40..100

    /** Percent sliders move in 5 % steps: fine enough to judge, coarse enough to hit. / Yüzde kaydırıcıları %5 adımlı. */
    const val PERCENT_STEP = 5

    /** Slider "steps" argument (inner tick count) for [range] at [PERCENT_STEP]. / Kaydırıcı ara adım sayısı. */
    fun sliderSteps(range: IntRange, step: Int = PERCENT_STEP): Int = ((range.last - range.first) / step - 1).coerceAtLeast(0)

    /** Rounds a slider value onto the step grid inside [range]. / Kaydırıcı değerini aralık içinde adıma oturtur. */
    fun snapPercent(value: Float, range: IntRange, step: Int = PERCENT_STEP): Int {
        val snapped = range.first + Math.round((value - range.first) / step) * step
        return snapped.coerceIn(range.first, range.last)
    }

    /** True when an image is both chosen and active. / Resim hem seçili hem etkinse true. */
    fun hasImageBackground(s: KeyboardSettings): Boolean =
        s.background == KeyboardBackground.IMAGE && !s.backgroundImagePath.isNullOrBlank()

    /**
     * Switches to the theme background but keeps the image path, so "Image" can be chosen again without re-picking.
     * Tema arka planına geçer ama resim yolunu tutar; "Resim" yeniden seçilince resmi tekrar seçmek gerekmez.
     */
    fun useThemeBackground(s: KeyboardSettings): KeyboardSettings = s.copy(background = KeyboardBackground.THEME)

    /**
     * Switches to the image background; null when no image was picked yet (the caller opens the picker instead).
     * Resim arka planına geçer; henüz resim seçilmediyse null (çağıran bunun yerine seçiciyi açar).
     */
    fun useImageBackground(s: KeyboardSettings): KeyboardSettings? =
        if (s.backgroundImagePath.isNullOrBlank()) null else s.copy(background = KeyboardBackground.IMAGE)

    /**
     * "Remove image": back to the theme and forget the path. The file itself is cleaned up by the app.
     * "Resmi kaldır": temaya dön ve yolu unut. Dosyanın kendisini uygulama temizler.
     */
    fun removeBackgroundImage(s: KeyboardSettings): KeyboardSettings =
        s.copy(background = KeyboardBackground.THEME, backgroundImagePath = null)

    /**
     * BitmapFactory inSampleSize: the largest power of two that keeps both sides at least the requested size,
     * so a 12 MP photo is never decoded at full size just for a preview.
     * BitmapFactory inSampleSize: iki kenarı da istenen boyutun altına düşürmeyen en büyük ikinin kuvveti;
     * 12 MP bir fotoğraf yalnız önizleme için tam boyutta açılmaz.
     */
    fun sampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        if (width <= 0 || height <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
        var size = 1
        while (width / (size * 2) >= reqWidth && height / (size * 2) >= reqHeight) size *= 2
        return size
    }
}
