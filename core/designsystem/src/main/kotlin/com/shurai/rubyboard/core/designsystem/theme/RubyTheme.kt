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

private val LocalRubyColors = staticCompositionLocalOf { TelaDark }
private val LocalRubyCorners = staticCompositionLocalOf { RubyCorners(scale = 1f) }
private val LocalRubyIsDark = staticCompositionLocalOf { true }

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
}

/**
 * @param dark null follows the system. / null sistemi izler.
 * @param dynamic Material You colours instead of tela. / tela yerine Material You renkleri.
 * @param cornerPercent 0..100, same scale as the launcher's corner setting. / 0..100, launcher köşe ayarıyla aynı ölçek.
 */
@Composable
fun RubyTheme(
    dark: Boolean? = null,
    dynamic: Boolean = false,
    cornerPercent: Int = 100,
    content: @Composable () -> Unit,
) {
    val isDark = dark ?: isSystemInDarkTheme()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val colors = if (dynamic) {
        remember(context, isDark, configuration) { dynamicRubyColors(context, isDark) }
    } else {
        if (isDark) TelaDark else TelaLight
    }
    val corners = remember(cornerPercent) { RubyCorners(scale = cornerPercent.coerceIn(0, 100) / 100f) }
    val materialScheme = remember(colors, isDark) { colors.toMaterialScheme(isDark) }
    val typography = remember { rubyTypography() }
    val shapes = remember(corners) { corners.toMaterialShapes() }

    CompositionLocalProvider(
        LocalRubyColors provides colors,
        LocalRubyCorners provides corners,
        LocalRubyIsDark provides isDark,
    ) {
        MaterialTheme(colorScheme = materialScheme, typography = typography, shapes = shapes, content = content)
    }
}
