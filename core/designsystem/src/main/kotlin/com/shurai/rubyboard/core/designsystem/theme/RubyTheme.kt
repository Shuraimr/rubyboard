// RubyTheme: picks dark/light (or Material You) tokens, provides them via CompositionLocal and wraps MaterialTheme.
// RubyTheme: koyu/açık (ya da Material You) token'ları seçer, CompositionLocal ile verir ve MaterialTheme'i sarar.
package com.shurai.rubyboard.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.shurai.rubyboard.core.designsystem.icon.ActiveIconPack
import com.shurai.rubyboard.core.designsystem.icon.LocalIconPack
import com.shurai.rubyboard.core.model.ColorSchemeId
import com.shurai.rubyboard.core.model.IconPack
import com.shurai.rubyboard.core.model.KeyboardFont

private val LocalRubyColors = staticCompositionLocalOf { TelaDark }
private val LocalRubyCorners = staticCompositionLocalOf { RubyCorners(scale = 1f) }
private val LocalRubyIsDark = staticCompositionLocalOf { true }
private val LocalRubyMotion = staticCompositionLocalOf { true }

object RubyTheme {
    val colors: RubyColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyColors.current

    val corners: RubyCorners
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyCorners.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyIsDark.current

    /** False when the user or the system turned animations off. / Kullanıcı ya da sistem animasyonları kapattıysa false. */
    val animationsEnabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalRubyMotion.current

    /** Icon pack chosen in settings (Figma T5-5). / Ayarlarda seçilen simge paketi (Figma T5-5). */
    val iconPack: IconPack
        @Composable
        @ReadOnlyComposable
        get() = LocalIconPack.current
}

/**
 * @param dark null follows the system. / null sistemi izler.
 * @param dynamic Material You colours instead of tela. / tela yerine Material You renkleri.
 * @param cornerPercent 0..100, same scale as the launcher's corner setting. / 0..100, launcher köşe ayarıyla aynı ölçek.
 * @param iconPack icons of keys, strip and panels. / Tuş, şerit ve panel simgeleri.
 */
@Composable
fun RubyTheme(
    dark: Boolean? = null,
    dynamic: Boolean = false,
    cornerPercent: Int = 100,
    scheme: ColorSchemeId = ColorSchemeId.TELA,
    font: KeyboardFont = KeyboardFont.INTER,
    animations: Boolean = true,
    iconPack: IconPack = IconPack.MATERIAL_ROUNDED,
    content: @Composable () -> Unit,
) {
    val isDark = dark ?: isSystemInDarkTheme()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val colors = if (dynamic) {
        remember(context, isDark, configuration) { dynamicRubyColors(context, isDark) }
    } else {
        val pair = RubyColorSchemes[scheme] ?: (TelaDark to TelaLight)
        if (isDark) pair.first else pair.second
    }
    val corners = remember(cornerPercent) { RubyCorners(scale = cornerPercent.coerceIn(0, 100) / 100f) }
    val materialScheme = remember(colors, isDark) { colors.toMaterialScheme(isDark) }
    val typography = remember(font) { rubyTypography(font.fontFamily()) }
    // System animator scale 0 always wins over the in-app switch. / Sistem animasyon ölçeği 0 ise her zaman kapalı.
    val systemAnimations = remember(context) {
        android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
    val shapes = remember(corners) { corners.toMaterialShapes() }
    // Written before the content composes, so KeyboardIcons/PanelIcons read the new pack in this same pass.
    // İçerik çizilmeden önce yazılır; KeyboardIcons/PanelIcons yeni paketi aynı geçişte okur.
    ActiveIconPack.set(iconPack)

    CompositionLocalProvider(
        LocalRubyColors provides colors,
        LocalRubyCorners provides corners,
        LocalRubyIsDark provides isDark,
        LocalRubyMotion provides (animations && systemAnimations),
        LocalIconPack provides iconPack,
    ) {
        MaterialTheme(colorScheme = materialScheme, typography = typography, shapes = shapes, content = content)
    }
}
