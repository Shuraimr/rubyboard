// Every user setting of the keyboard in one immutable value (Figma A01–A12). Stored by core:data.
// Klavyenin bütün kullanıcı ayarları tek değişmez değerde (Figma A01–A12). core:data saklar.
package com.shurai.rubyboard.core.model

enum class ThemeMode { SYSTEM, DARK, LIGHT }

enum class Language(val tag: String) { TR("tr"), EN("en") }

/** Turkish key arrangement. / Türkçe tuş dizilişi. */
enum class TurkishLayout { Q, F }

enum class OneHandedMode { OFF, LEFT, RIGHT }

data class KeyboardSettings(
    // Languages / Diller
    val languages: List<Language> = listOf(Language.TR, Language.EN),
    val activeLanguage: Language = Language.TR,
    val turkishLayout: TurkishLayout = TurkishLayout.Q,
    val showLanguageKey: Boolean = false,
    // Preferences / Tercihler
    val numberRow: Boolean = false,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val keyPopup: Boolean = true,
    val longPressDelayMs: Int = 300,
    val showEmojiKey: Boolean = true,
    // Appearance / Görünüm
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val keyBorders: Boolean = false,
    val cornerPercent: Int = 100,
    /** 0 = very short … 4 = very tall, 2 = normal. / 0 = çok kısa … 4 = çok uzun, 2 = normal. */
    val heightStep: Int = 2,
    val oneHanded: OneHandedMode = OneHandedMode.OFF,
    // Glide / Kaydırarak yazma
    val glideTyping: Boolean = true,
    val glideTrail: Boolean = true,
    val spaceCursorSlide: Boolean = true,
    val deleteSwipe: Boolean = true,
    // Correction / Düzeltme
    val showSuggestions: Boolean = true,
    val autoCorrect: Boolean = true,
    val nextWordPrediction: Boolean = true,
    val learnWords: Boolean = true,
    val blockOffensive: Boolean = true,
    // Sound & vibration / Ses ve titreşim
    val haptics: Boolean = true,
    /** 0..100 */
    val hapticStrength: Int = 50,
    val keySound: Boolean = false,
    /** 0..100 */
    val soundVolume: Int = 50,
    // Clipboard / Pano
    val clipboardHistory: Boolean = true,
    val clipboardSuggestion: Boolean = true,
    /** Unpinned items older than this are removed. / Bundan eski sabitlenmemiş öğeler silinir. */
    val clipboardExpiryMinutes: Int = 60,
    val clipboardMaxItems: Int = 50,
    // Privacy / Gizlilik
    val alwaysIncognito: Boolean = false,
) {
    companion object {
        const val HEIGHT_STEPS = 5
        val LONG_PRESS_RANGE = 200..700
    }
}
