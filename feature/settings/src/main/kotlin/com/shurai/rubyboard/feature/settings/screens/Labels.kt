// Localised labels for setting values, shared by the main list summaries and the detail screens.
// Ayar değerlerinin yerelleştirilmiş etiketleri; ana liste özetleri ve ayrıntı ekranları ortak kullanır.
package com.shurai.rubyboard.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.shurai.rubyboard.core.model.ColorSchemeId
import com.shurai.rubyboard.core.model.KeyboardFont
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.ThemeMode
import com.shurai.rubyboard.feature.settings.R
import com.shurai.rubyboard.feature.settings.logic.SettingsRules

@Composable
internal fun languageName(language: Language): String = when (language) {
    Language.TR -> stringResource(R.string.set_lang_tr)
    Language.EN -> stringResource(R.string.set_lang_en)
}

@Composable
internal fun heightLabel(step: Int): String = stringResource(
    when (step.coerceIn(0, 4)) {
        0 -> R.string.set_height_0
        1 -> R.string.set_height_1
        2 -> R.string.set_height_2
        3 -> R.string.set_height_3
        else -> R.string.set_height_4
    },
)

@Composable
internal fun strengthLabel(value: Int): String = stringResource(
    when (SettingsRules.strengthBucket(value)) {
        0 -> R.string.set_strength_light
        1 -> R.string.set_strength_medium
        else -> R.string.set_strength_strong
    },
)

@Composable
internal fun themeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.set_theme_system
        ThemeMode.DARK -> R.string.set_theme_dark
        ThemeMode.LIGHT -> R.string.set_theme_light
    },
)

@Composable
internal fun expiryLabel(minutes: Int): String = when (SettingsRules.expiryChoice(minutes)) {
    15 -> stringResource(R.string.set_expiry_15m)
    60 -> stringResource(R.string.set_expiry_1h)
    1_440 -> stringResource(R.string.set_expiry_1d)
    else -> stringResource(R.string.set_expiry_never)
}

@Composable
internal fun schemeLabel(scheme: ColorSchemeId): String = stringResource(
    when (scheme) {
        ColorSchemeId.TELA -> R.string.set_scheme_tela
        ColorSchemeId.YAKUT -> R.string.set_scheme_yakut
        ColorSchemeId.GECE -> R.string.set_scheme_gece
        ColorSchemeId.LAVANTA -> R.string.set_scheme_lavanta
        ColorSchemeId.KEHRIBAR -> R.string.set_scheme_kehribar
    },
)

@Composable
internal fun fontLabel(font: KeyboardFont): String = stringResource(
    when (font) {
        KeyboardFont.INTER -> R.string.set_font_inter
        KeyboardFont.SYSTEM -> R.string.set_font_system
        KeyboardFont.ATKINSON -> R.string.set_font_atkinson
        KeyboardFont.MAPLE_MONO -> R.string.set_font_maple
    },
)

@Composable
internal fun percentLabel(value: Int): String = stringResource(R.string.set_percent, value)
