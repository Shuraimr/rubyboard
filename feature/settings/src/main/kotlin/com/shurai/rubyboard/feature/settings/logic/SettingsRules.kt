// Pure rules behind the settings controls: option lists, value buckets and the "at least one language" rule.
// Ayar denetimlerinin arkasındaki saf kurallar: seçenek listeleri, değer dilimleri ve "en az bir dil" kuralı.
package com.shurai.rubyboard.feature.settings.logic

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
}
