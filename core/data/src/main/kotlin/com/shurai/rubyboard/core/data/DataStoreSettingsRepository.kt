// KeyboardSettings stored in DataStore Preferences, one key per field.
// Why one key per field (not a JSON blob): adding a field later needs no migration, unknown or broken
// values fall back to the default one by one, and edit() keeps every update atomic.
// KeyboardSettings, DataStore Preferences'ta alan başına bir anahtarla saklanır.
// Neden alan başına anahtar (JSON değil): sonradan alan eklemek taşıma gerektirmez, bilinmeyen ya da bozuk
// değerler tek tek varsayılana döner ve edit() her güncellemeyi bölünmez tutar.
package com.shurai.rubyboard.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.shurai.rubyboard.core.model.ColorSchemeId
import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardFont
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.OneHandedMode
import com.shurai.rubyboard.core.model.SettingsRepository
import com.shurai.rubyboard.core.model.ThemeMode
import com.shurai.rubyboard.core.model.IconPack
import com.shurai.rubyboard.core.model.TurkishLayout
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<KeyboardSettings> = dataStore.data
        // A read error must not kill the keyboard: show defaults instead.
        // Okuma hatası klavyeyi öldürmemeli: varsayılanları göster.
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it.toSettings() }
        .distinctUntilChanged()

    override suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings) {
        dataStore.edit { prefs ->
            val current = prefs.toSettings()
            val next = transform(current).sanitized()
            if (next != current) prefs.write(next)
        }
    }
}

/** Preference keys; internal so tests can plant broken values. / Tercih anahtarları; testler bozuk değer koyabilsin diye internal. */
internal object SettingsKeys {
    val languages = stringPreferencesKey("languages")
    val activeLanguage = stringPreferencesKey("active_language")
    val turkishLayout = stringPreferencesKey("turkish_layout")
    val showLanguageKey = booleanPreferencesKey("show_language_key")
    val numberRow = booleanPreferencesKey("number_row")
    val autoCapitalize = booleanPreferencesKey("auto_capitalize")
    val doubleSpacePeriod = booleanPreferencesKey("double_space_period")
    val keyPopup = booleanPreferencesKey("key_popup")
    val longPressDelayMs = intPreferencesKey("long_press_delay_ms")
    val keyHints = booleanPreferencesKey("key_hints")
    val swipeUpHint = booleanPreferencesKey("swipe_up_hint")
    val iconPack = stringPreferencesKey("icon_pack")
    val landscapeSplit = booleanPreferencesKey("landscape_split_fullscreen")
    val showEmojiKey = booleanPreferencesKey("show_emoji_key")
    val themeMode = stringPreferencesKey("theme_mode")
    val dynamicColor = booleanPreferencesKey("dynamic_color")
    val colorScheme = stringPreferencesKey("color_scheme")
    val font = stringPreferencesKey("font")
    val labelScalePercent = intPreferencesKey("label_scale_percent")
    val background = stringPreferencesKey("background")
    val backgroundImagePath = stringPreferencesKey("background_image_path")
    val backgroundDimPercent = intPreferencesKey("background_dim_percent")
    val keyOpacityPercent = intPreferencesKey("key_opacity_percent")
    val animations = booleanPreferencesKey("animations")
    val adaptiveHitbox = booleanPreferencesKey("adaptive_hitbox")
    val keyBorders = booleanPreferencesKey("key_borders")
    val cornerPercent = intPreferencesKey("corner_percent")
    val heightStep = intPreferencesKey("height_step")
    val oneHanded = stringPreferencesKey("one_handed")
    val glideTyping = booleanPreferencesKey("glide_typing")
    val glideTrail = booleanPreferencesKey("glide_trail")
    val spaceCursorSlide = booleanPreferencesKey("space_cursor_slide")
    val deleteSwipe = booleanPreferencesKey("delete_swipe")
    val showSuggestions = booleanPreferencesKey("show_suggestions")
    val autoCorrect = booleanPreferencesKey("auto_correct")
    val nextWordPrediction = booleanPreferencesKey("next_word_prediction")
    val learnWords = booleanPreferencesKey("learn_words")
    val blockOffensive = booleanPreferencesKey("block_offensive")
    val haptics = booleanPreferencesKey("haptics")
    val hapticStrength = intPreferencesKey("haptic_strength")
    val keySound = booleanPreferencesKey("key_sound")
    val soundVolume = intPreferencesKey("sound_volume")
    val clipboardHistory = booleanPreferencesKey("clipboard_history")
    val clipboardSuggestion = booleanPreferencesKey("clipboard_suggestion")
    val clipboardExpiryMinutes = intPreferencesKey("clipboard_expiry_minutes")
    val clipboardMaxItems = intPreferencesKey("clipboard_max_items")
    val alwaysIncognito = booleanPreferencesKey("always_incognito")
}

/** 0 = never expire; upper bound one week. / 0 = hiç silinmez; üst sınır bir hafta. */
internal val CLIPBOARD_EXPIRY_RANGE = 0..7 * 24 * 60
internal val CLIPBOARD_MAX_ITEMS_RANGE = 1..500
private val PERCENT_RANGE = 0..100
private val HEIGHT_RANGE = 0 until KeyboardSettings.HEIGHT_STEPS
internal val LABEL_SCALE_RANGE = 80..130
internal val BACKGROUND_DIM_RANGE = 0..80
internal val KEY_OPACITY_RANGE = 40..100

private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
    name?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: fallback

private fun parseLanguages(raw: String?): List<Language>? =
    raw?.split(',')?.mapNotNull { n -> Language.entries.firstOrNull { it.name == n.trim() } }?.distinct()

/**
 * Keeps every value inside its legal range so the UI never sees an impossible setting.
 * Her değeri yasal aralığında tutar; arayüz imkânsız bir ayar görmez.
 */
internal fun KeyboardSettings.sanitized(): KeyboardSettings {
    val langs = languages.distinct().ifEmpty { KeyboardSettings().languages }
    return copy(
        languages = langs,
        // The active language must be one of the enabled ones. / Etkin dil açık dillerden biri olmalı.
        activeLanguage = if (activeLanguage in langs) activeLanguage else langs.first(),
        longPressDelayMs = longPressDelayMs.coerceIn(KeyboardSettings.LONG_PRESS_RANGE),
        cornerPercent = cornerPercent.coerceIn(PERCENT_RANGE),
        labelScalePercent = labelScalePercent.coerceIn(LABEL_SCALE_RANGE),
        // A blank path is no image; IMAGE without a path would draw nothing, so fall back to the theme.
        // Boş yol resim değildir; yolsuz IMAGE hiçbir şey çizmez, bu yüzden temaya dönülür.
        backgroundImagePath = backgroundImagePath?.takeIf { it.isNotBlank() },
        background = if (background == KeyboardBackground.IMAGE && backgroundImagePath.isNullOrBlank()) {
            KeyboardBackground.THEME
        } else {
            background
        },
        backgroundDimPercent = backgroundDimPercent.coerceIn(BACKGROUND_DIM_RANGE),
        keyOpacityPercent = keyOpacityPercent.coerceIn(KEY_OPACITY_RANGE),
        heightStep = heightStep.coerceIn(HEIGHT_RANGE),
        hapticStrength = hapticStrength.coerceIn(PERCENT_RANGE),
        soundVolume = soundVolume.coerceIn(PERCENT_RANGE),
        clipboardExpiryMinutes = clipboardExpiryMinutes.coerceIn(CLIPBOARD_EXPIRY_RANGE),
        clipboardMaxItems = clipboardMaxItems.coerceIn(CLIPBOARD_MAX_ITEMS_RANGE),
    )
}

internal fun Preferences.toSettings(): KeyboardSettings {
    val d = KeyboardSettings()
    val k = SettingsKeys
    return KeyboardSettings(
        languages = parseLanguages(this[k.languages]) ?: d.languages,
        activeLanguage = enumOr(this[k.activeLanguage], d.activeLanguage),
        turkishLayout = enumOr<TurkishLayout>(this[k.turkishLayout], d.turkishLayout),
        showLanguageKey = this[k.showLanguageKey] ?: d.showLanguageKey,
        numberRow = this[k.numberRow] ?: d.numberRow,
        autoCapitalize = this[k.autoCapitalize] ?: d.autoCapitalize,
        doubleSpacePeriod = this[k.doubleSpacePeriod] ?: d.doubleSpacePeriod,
        keyPopup = this[k.keyPopup] ?: d.keyPopup,
        longPressDelayMs = this[k.longPressDelayMs] ?: d.longPressDelayMs,
        keyHints = this[k.keyHints] ?: d.keyHints,
        swipeUpHint = this[k.swipeUpHint] ?: d.swipeUpHint,
        iconPack = enumOr<IconPack>(this[k.iconPack], d.iconPack),
        landscapeSplitInFullscreen = this[k.landscapeSplit] ?: d.landscapeSplitInFullscreen,
        showEmojiKey = this[k.showEmojiKey] ?: d.showEmojiKey,
        themeMode = enumOr<ThemeMode>(this[k.themeMode], d.themeMode),
        dynamicColor = this[k.dynamicColor] ?: d.dynamicColor,
        colorScheme = enumOr<ColorSchemeId>(this[k.colorScheme], d.colorScheme),
        font = enumOr<KeyboardFont>(this[k.font], d.font),
        labelScalePercent = this[k.labelScalePercent] ?: d.labelScalePercent,
        background = enumOr<KeyboardBackground>(this[k.background], d.background),
        backgroundImagePath = this[k.backgroundImagePath] ?: d.backgroundImagePath,
        backgroundDimPercent = this[k.backgroundDimPercent] ?: d.backgroundDimPercent,
        keyOpacityPercent = this[k.keyOpacityPercent] ?: d.keyOpacityPercent,
        animations = this[k.animations] ?: d.animations,
        keyBorders = this[k.keyBorders] ?: d.keyBorders,
        cornerPercent = this[k.cornerPercent] ?: d.cornerPercent,
        heightStep = this[k.heightStep] ?: d.heightStep,
        oneHanded = enumOr<OneHandedMode>(this[k.oneHanded], d.oneHanded),
        glideTyping = this[k.glideTyping] ?: d.glideTyping,
        glideTrail = this[k.glideTrail] ?: d.glideTrail,
        spaceCursorSlide = this[k.spaceCursorSlide] ?: d.spaceCursorSlide,
        deleteSwipe = this[k.deleteSwipe] ?: d.deleteSwipe,
        showSuggestions = this[k.showSuggestions] ?: d.showSuggestions,
        autoCorrect = this[k.autoCorrect] ?: d.autoCorrect,
        nextWordPrediction = this[k.nextWordPrediction] ?: d.nextWordPrediction,
        learnWords = this[k.learnWords] ?: d.learnWords,
        blockOffensive = this[k.blockOffensive] ?: d.blockOffensive,
        adaptiveHitbox = this[k.adaptiveHitbox] ?: d.adaptiveHitbox,
        haptics = this[k.haptics] ?: d.haptics,
        hapticStrength = this[k.hapticStrength] ?: d.hapticStrength,
        keySound = this[k.keySound] ?: d.keySound,
        soundVolume = this[k.soundVolume] ?: d.soundVolume,
        clipboardHistory = this[k.clipboardHistory] ?: d.clipboardHistory,
        clipboardSuggestion = this[k.clipboardSuggestion] ?: d.clipboardSuggestion,
        clipboardExpiryMinutes = this[k.clipboardExpiryMinutes] ?: d.clipboardExpiryMinutes,
        clipboardMaxItems = this[k.clipboardMaxItems] ?: d.clipboardMaxItems,
        alwaysIncognito = this[k.alwaysIncognito] ?: d.alwaysIncognito,
    ).sanitized()
}

internal fun MutablePreferences.write(s: KeyboardSettings) {
    val k = SettingsKeys
    this[k.languages] = s.languages.joinToString(",") { it.name }
    this[k.activeLanguage] = s.activeLanguage.name
    this[k.turkishLayout] = s.turkishLayout.name
    this[k.showLanguageKey] = s.showLanguageKey
    this[k.numberRow] = s.numberRow
    this[k.autoCapitalize] = s.autoCapitalize
    this[k.doubleSpacePeriod] = s.doubleSpacePeriod
    this[k.keyPopup] = s.keyPopup
    this[k.longPressDelayMs] = s.longPressDelayMs
    this[k.keyHints] = s.keyHints
    this[k.swipeUpHint] = s.swipeUpHint
    this[k.iconPack] = s.iconPack.name
    this[k.landscapeSplit] = s.landscapeSplitInFullscreen
    this[k.showEmojiKey] = s.showEmojiKey
    this[k.themeMode] = s.themeMode.name
    this[k.dynamicColor] = s.dynamicColor
    this[k.colorScheme] = s.colorScheme.name
    this[k.font] = s.font.name
    this[k.labelScalePercent] = s.labelScalePercent
    this[k.background] = s.background.name
    // Null path removes the key, otherwise a stale path would survive "remove image".
    // Null yol anahtarı siler; yoksa "resmi kaldır" sonrası eski yol kalırdı.
    val path = s.backgroundImagePath
    if (path == null) remove(k.backgroundImagePath) else this[k.backgroundImagePath] = path
    this[k.backgroundDimPercent] = s.backgroundDimPercent
    this[k.keyOpacityPercent] = s.keyOpacityPercent
    this[k.animations] = s.animations
    this[k.keyBorders] = s.keyBorders
    this[k.cornerPercent] = s.cornerPercent
    this[k.heightStep] = s.heightStep
    this[k.oneHanded] = s.oneHanded.name
    this[k.glideTyping] = s.glideTyping
    this[k.glideTrail] = s.glideTrail
    this[k.spaceCursorSlide] = s.spaceCursorSlide
    this[k.deleteSwipe] = s.deleteSwipe
    this[k.showSuggestions] = s.showSuggestions
    this[k.autoCorrect] = s.autoCorrect
    this[k.nextWordPrediction] = s.nextWordPrediction
    this[k.learnWords] = s.learnWords
    this[k.blockOffensive] = s.blockOffensive
    this[k.adaptiveHitbox] = s.adaptiveHitbox
    this[k.haptics] = s.haptics
    this[k.hapticStrength] = s.hapticStrength
    this[k.keySound] = s.keySound
    this[k.soundVolume] = s.soundVolume
    this[k.clipboardHistory] = s.clipboardHistory
    this[k.clipboardSuggestion] = s.clipboardSuggestion
    this[k.clipboardExpiryMinutes] = s.clipboardExpiryMinutes
    this[k.clipboardMaxItems] = s.clipboardMaxItems
    this[k.alwaysIncognito] = s.alwaysIncognito
}
