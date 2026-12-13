// Inter (same files as ruby-launcher) and the Material typography built from it.
// Inter (ruby-launcher ile aynı dosyalar) ve ondan kurulan Material tipografisi.
package com.shurai.rubyboard.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.shurai.rubyboard.core.designsystem.R
import com.shurai.rubyboard.core.model.KeyboardFont

// latin + latin-ext subsets (Turkish included), OFL 1.1: docs/yazi-tipleri/.
// latin + latin-ext alt kümeleri (Türkçe dahil), OFL 1.1: docs/yazi-tipleri/.
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val MapleMono = FontFamily(
    Font(R.font.maple_mono_regular, FontWeight.Normal),
    Font(R.font.maple_mono_medium, FontWeight.Medium),
    Font(R.font.maple_mono_semibold, FontWeight.SemiBold),
    Font(R.font.maple_mono_bold, FontWeight.Bold),
)

// Atkinson ships two weights; Compose picks the nearest for Medium/SemiBold.
// Atkinson iki ağırlıkla gelir; Compose Medium/SemiBold için en yakınını seçer.
private val Atkinson = FontFamily(
    Font(R.font.atkinson_regular, FontWeight.Normal),
    Font(R.font.atkinson_bold, FontWeight.Bold),
)

fun KeyboardFont.fontFamily(): FontFamily = when (this) {
    KeyboardFont.INTER -> Inter
    KeyboardFont.SYSTEM -> FontFamily.Default
    KeyboardFont.ATKINSON -> Atkinson
    KeyboardFont.MAPLE_MONO -> MapleMono
}

/**
 * Material's default type scale switched to Inter, so text without a style still follows the family.
 * Material'ın varsayılan yazı ölçeği Inter'e çevrilmiş; stil verilmeyen metin de aileyi izler.
 */
internal fun rubyTypography(family: FontFamily = Inter): Typography {
    val base = Typography()
    fun TextStyle.f() = copy(fontFamily = family)
    return Typography(
        displayLarge = base.displayLarge.f(), displayMedium = base.displayMedium.f(), displaySmall = base.displaySmall.f(),
        headlineLarge = base.headlineLarge.f(), headlineMedium = base.headlineMedium.f(), headlineSmall = base.headlineSmall.f(),
        titleLarge = base.titleLarge.f(), titleMedium = base.titleMedium.f(), titleSmall = base.titleSmall.f(),
        bodyLarge = base.bodyLarge.f(), bodyMedium = base.bodyMedium.f(), bodySmall = base.bodySmall.f(),
        labelLarge = base.labelLarge.f(), labelMedium = base.labelMedium.f(), labelSmall = base.labelSmall.f(),
    )
}
