// Inter (same files as ruby-launcher) and the Material typography built from it.
// Inter (ruby-launcher ile aynı dosyalar) ve ondan kurulan Material tipografisi.
package com.shurai.rubyboard.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.shurai.rubyboard.core.designsystem.R

// latin + latin-ext subsets (Turkish included), OFL 1.1: docs/yazi-tipleri/.
// latin + latin-ext alt kümeleri (Türkçe dahil), OFL 1.1: docs/yazi-tipleri/.
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/**
 * Material's default type scale switched to Inter, so text without a style still follows the family.
 * Material'ın varsayılan yazı ölçeği Inter'e çevrilmiş; stil verilmeyen metin de aileyi izler.
 */
internal fun rubyTypography(): Typography {
    val base = Typography()
    fun TextStyle.f() = copy(fontFamily = Inter)
    return Typography(
        displayLarge = base.displayLarge.f(), displayMedium = base.displayMedium.f(), displaySmall = base.displaySmall.f(),
        headlineLarge = base.headlineLarge.f(), headlineMedium = base.headlineMedium.f(), headlineSmall = base.headlineSmall.f(),
        titleLarge = base.titleLarge.f(), titleMedium = base.titleMedium.f(), titleSmall = base.titleSmall.f(),
        bodyLarge = base.bodyLarge.f(), bodyMedium = base.bodyMedium.f(), bodySmall = base.bodySmall.f(),
        labelLarge = base.labelLarge.f(), labelMedium = base.labelMedium.f(), labelSmall = base.labelSmall.f(),
    )
}
