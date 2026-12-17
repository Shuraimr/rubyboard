// Every user setting of the keyboard in one immutable value (Figma A01–A12). Stored by core:data.
// Klavyenin bütün kullanıcı ayarları tek değişmez değerde (Figma A01–A12). core:data saklar.
package com.shurai.rubyboard.core.model

enum class ThemeMode { SYSTEM, DARK, LIGHT }

enum class Language(val tag: String) { TR("tr"), EN("en") }

/**
 * Turkish key arrangement. EN_Q is the 10-column English QWERTY used for Turkish: many people learned on it and
 * reach ç ğ ı ö ş ü by long-pressing c g i o s u (Turkish casing still applies, i → İ).
 * Türkçe tuş dizilişi. EN_Q, Türkçe için kullanılan 10 sütunlu İngilizce QWERTY: çoğu kişi buna alışkın ve
 * ç ğ ı ö ş ü'ye c g i o s u'ya uzun basarak ulaşır (Türkçe büyük harf yine geçerli, i → İ).
 */
enum class TurkishLayout { Q, F, EN_Q }

enum class OneHandedMode { OFF, LEFT, RIGHT }

/**
 * Bundled icon styles for key and strip icons; each pack keeps its own open licence (see docs).
 * Tuş ve şerit simgeleri için gömülü simge stilleri; her paket kendi açık lisansını korur (bkz. docs).
 */
enum class IconPack { MATERIAL_ROUNDED, MATERIAL_SHARP, LUCIDE, PHOSPHOR }

/** Accent colour families, same names and values as RUBY launcher. / Vurgu renk aileleri, RUBY launcher ile aynı. */
enum class ColorSchemeId { TELA, YAKUT, GECE, LAVANTA, KEHRIBAR }

/** Bundled key-label fonts (OFL 1.1) or the system font. / Gömülü tuş yazı tipleri (OFL 1.1) ya da sistem yazı tipi. */
enum class KeyboardFont { INTER, SYSTEM, ATKINSON, MAPLE_MONO }

/** What is drawn behind the keys. / Tuşların arkasında ne çizilir. */
enum class KeyboardBackground { THEME, IMAGE }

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
    /** Small corner hints on letter keys (digit, symbol or Turkish letter). / Harf tuşlarında köşe ipuçları. */
    val keyHints: Boolean = true,
    /**
     * Swipe up on a key types its corner hint at once, without waiting for long-press (as on Gboard).
     * Tuşta yukarı kaydırma köşe ipucunu uzun basmayı beklemeden yazar (Gboard'daki gibi).
     */
    val swipeUpHint: Boolean = true,
    val showEmojiKey: Boolean = true,
    // Appearance / Görünüm
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val colorScheme: ColorSchemeId = ColorSchemeId.TELA,
    val font: KeyboardFont = KeyboardFont.INTER,
    /** Key label size in percent, 80..130. / Tuş yazısı boyutu yüzde, 80..130. */
    val labelScalePercent: Int = 100,
    val background: KeyboardBackground = KeyboardBackground.THEME,
    /** Absolute path of the copied background image in app storage. / Uygulama deposundaki arka plan resminin yolu. */
    val backgroundImagePath: String? = null,
    /** Darkening over the image so keys stay readable, 0..80. / Tuşlar okunaklı kalsın diye resmin üstündeki karartma, 0..80. */
    val backgroundDimPercent: Int = 35,
    /** Key surfaces opacity over an image background, 40..100. / Resim arka planında tuş yüzeyi opaklığı, 40..100. */
    val keyOpacityPercent: Int = 85,
    /** Motion for key press, popups, panels (also off when the system turns animations off). / Hareket efektleri. */
    val animations: Boolean = true,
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
    /**
     * Predictive touch targets: likely next letters get a slightly larger invisible hit area. Off by default because a
     * bad guess can make typing harder; the keyboard only shifts borders between neighbours, never the key cores.
     * Tahmine dayalı dokunma alanı: olası sonraki harflerin görünmez dokunma alanı biraz büyür. Varsayılan kapalı, çünkü
     * yanlış tahmin yazmayı zorlaştırabilir; klavye yalnız komşular arasındaki sınırı kaydırır, tuş çekirdeğine dokunmaz.
     */
    val adaptiveHitbox: Boolean = false,
    /** Icon style for keys and the strip. / Tuş ve şerit simge stili. */
    val iconPack: IconPack = IconPack.MATERIAL_ROUNDED,
    /**
     * In landscape, full-screen apps (games) get the split keyboard so the middle of the screen stays visible.
     * Yatayda tam ekran uygulamalarda (oyun) bölünmüş klavye; ekranın ortası görünür kalır.
     */
    val landscapeSplitInFullscreen: Boolean = true,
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
