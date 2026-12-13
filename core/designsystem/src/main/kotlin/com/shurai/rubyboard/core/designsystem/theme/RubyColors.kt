// Colour tokens. Names and values match ruby-launcher and the Figma "Renk" variable collection.
// Renk token'ları. Adlar ve değerler ruby-launcher ve Figma "Renk" değişken koleksiyonuyla aynı.
package com.shurai.rubyboard.core.designsystem.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.shurai.rubyboard.core.model.ColorSchemeId

@Immutable
data class RubyColors(
    val zemin: Color,
    val yuzey1: Color,
    val yuzey2: Color,
    val yuzey3: Color,
    val kenar: Color,
    val yazi: Color,
    val yazi2: Color,
    val ton: Color,
    val tonUstu: Color,
    val vurgu: Color,
    val vurguUstu: Color,
)

internal val TelaDark = RubyColors(
    zemin = Color(0xFF101414),
    yuzey1 = Color(0xFF161B1B),
    yuzey2 = Color(0xFF1C2222),
    yuzey3 = Color(0xFF242B2B),
    kenar = Color(0xFF34403F),
    yazi = Color(0xFFE6EDEC),
    yazi2 = Color(0xFF9DAAA8),
    ton = Color(0xFF12403C),
    tonUstu = Color(0xFFB5F0E6),
    vurgu = Color(0xFF5ED8C6),
    vurguUstu = Color(0xFF00201C),
)

internal val TelaLight = RubyColors(
    zemin = Color(0xFFEEF4F3),
    yuzey1 = Color(0xFFF6FAF9),
    yuzey2 = Color(0xFFFFFFFF),
    yuzey3 = Color(0xFFE3ECEA),
    kenar = Color(0xFFC3D1CE),
    yazi = Color(0xFF0E1716),
    yazi2 = Color(0xFF4B5B59),
    ton = Color(0xFFC9EEE7),
    tonUstu = Color(0xFF00332D),
    vurgu = Color(0xFF006B5F),
    vurguUstu = Color(0xFFFFFFFF),
)

// Static schemes share Tela's neutral surfaces so switching accent keeps contrast identical (same as the launcher).
// Sabit şemalar Tela'nın nötr yüzeylerini paylaşır; vurgu değişince kontrast aynı kalır (launcher ile aynı).
internal val YakutDark = TelaDark.copy(vurgu = Color(0xFFFF8A9A), vurguUstu = Color(0xFF3A0010), ton = Color(0xFF4A1824), tonUstu = Color(0xFFFFD9DF))
internal val YakutLight = TelaLight.copy(vurgu = Color(0xFFB4233F), vurguUstu = Color(0xFFFFFFFF), ton = Color(0xFFFFDDE2), tonUstu = Color(0xFF5C0A1F))
internal val GeceDark = TelaDark.copy(vurgu = Color(0xFF9DB4FF), vurguUstu = Color(0xFF0A1433), ton = Color(0xFF1F2A4D), tonUstu = Color(0xFFD6DFFF))
internal val GeceLight = TelaLight.copy(vurgu = Color(0xFF2F55D4), vurguUstu = Color(0xFFFFFFFF), ton = Color(0xFFDCE5FF), tonUstu = Color(0xFF14306E))
internal val LavantaDark = TelaDark.copy(vurgu = Color(0xFFD2BEFF), vurguUstu = Color(0xFF24104F), ton = Color(0xFF352659), tonUstu = Color(0xFFEBDDFF))
internal val LavantaLight = TelaLight.copy(vurgu = Color(0xFF6A45C8), vurguUstu = Color(0xFFFFFFFF), ton = Color(0xFFEBE0FF), tonUstu = Color(0xFF2E1468))
internal val KehribarDark = TelaDark.copy(vurgu = Color(0xFFFFD77A), vurguUstu = Color(0xFF3B2800), ton = Color(0xFF3F300D), tonUstu = Color(0xFFFFE3A6))
internal val KehribarLight = TelaLight.copy(vurgu = Color(0xFF8A5A00), vurguUstu = Color(0xFFFFFFFF), ton = Color(0xFFFFEBC2), tonUstu = Color(0xFF4A3000))

/** Every static scheme: first = dark, second = light. / Tüm sabit şemalar: first = koyu, second = açık. */
val RubyColorSchemes: Map<ColorSchemeId, Pair<RubyColors, RubyColors>> = mapOf(
    ColorSchemeId.TELA to (TelaDark to TelaLight),
    ColorSchemeId.YAKUT to (YakutDark to YakutLight),
    ColorSchemeId.GECE to (GeceDark to GeceLight),
    ColorSchemeId.LAVANTA to (LavantaDark to LavantaLight),
    ColorSchemeId.KEHRIBAR to (KehribarDark to KehribarLight),
)

/**
 * Maps Material You dynamic colours onto RUBY tokens (minSdk 31, so always available).
 * Material You dinamik renklerini RUBY token'larına eşler (minSdk 31, hep vardır).
 */
internal fun dynamicRubyColors(context: Context, dark: Boolean): RubyColors {
    val cs = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    return RubyColors(
        zemin = cs.surface,
        yuzey1 = cs.surfaceContainerLow,
        yuzey2 = cs.surfaceContainer,
        yuzey3 = cs.surfaceContainerHighest,
        kenar = cs.outlineVariant,
        yazi = cs.onSurface,
        yazi2 = cs.onSurfaceVariant,
        ton = cs.primaryContainer,
        tonUstu = cs.onPrimaryContainer,
        vurgu = cs.primary,
        vurguUstu = cs.onPrimary,
    )
}

/**
 * Maps RUBY tokens onto Material 3 roles so stock M3 components (switches, sliders, dialogs) match.
 * RUBY token'larını Material 3 rollerine eşler ki hazır M3 bileşenleri (anahtar, kaydırıcı, iletişim kutusu) uysun.
 */
internal fun RubyColors.toMaterialScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        background = zemin,
        onBackground = yazi,
        surface = yuzey2,
        onSurface = yazi,
        surfaceVariant = yuzey3,
        onSurfaceVariant = yazi2,
        surfaceContainerLowest = zemin,
        surfaceContainerLow = yuzey1,
        surfaceContainer = yuzey1,
        surfaceContainerHigh = yuzey3,
        surfaceContainerHighest = yuzey3,
        outline = kenar,
        outlineVariant = kenar,
        primary = vurgu,
        onPrimary = vurguUstu,
        primaryContainer = ton,
        onPrimaryContainer = tonUstu,
        secondaryContainer = ton,
        onSecondaryContainer = tonUstu,
    )
}
