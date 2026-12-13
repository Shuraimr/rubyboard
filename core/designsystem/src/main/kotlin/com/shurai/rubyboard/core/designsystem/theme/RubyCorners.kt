// Global UI corner radius scale driven by the keyboard corner setting (0..100%).
// Why centralized: scaling every card, sheet, menu and pill from one token supports sharp 0 px
// corners across the keyboard while leaving true circles (dots, avatars, icon buttons) untouched.
//
// the keyboard corner setting (0..%100) ile sürülen genel arayüz köşe ölçeği.
// Neden merkezî: tüm kart, alt sayfa, menü ve hapları tek token'dan ölçeklemek 0 px keskin
// köşeleri desteklerken gerçek dairelere (noktalar, avatarlar, tek-ikon düğmeler) dokunmaz.
package com.shurai.rubyboard.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Immutable
class RubyCorners(scale: Float) {
    val scale: Float = scale.coerceIn(0f, 1f)

    fun dp(base: Dp): Dp = base * scale

    fun shape(base: Dp): Shape = RoundedCornerShape(dp(base))

    fun shape(
        topStart: Dp = 0.dp,
        topEnd: Dp = 0.dp,
        bottomEnd: Dp = 0.dp,
        bottomStart: Dp = 0.dp,
    ): Shape = RoundedCornerShape(
        topStart = dp(topStart),
        topEnd = dp(topEnd),
        bottomEnd = dp(bottomEnd),
        bottomStart = dp(bottomStart),
    )

    val pill: Shape = RoundedCornerShape(percent = (50f * this.scale).roundToInt().coerceIn(0, 50))

    override fun equals(other: Any?): Boolean = other is RubyCorners && other.scale == scale

    override fun hashCode(): Int = scale.hashCode()
}

/**
 * Scales Material 3 default corner sizes (4/8/12/16/28 dp) by [RubyCorners.scale] so stock M3
 * surfaces (dialogs, dropdown menus) match RUBY's corner preference.
 *
 * Material 3 varsayılan köşe boyutlarını (4/8/12/16/28 dp) [RubyCorners.scale] ile çarpar;
 * böylece hazır M3 bileşenleri (iletişim kutusu, açılır menü) RUBY köşe ayarına uyar.
 */
internal fun RubyCorners.toMaterialShapes(): Shapes = Shapes(
    extraSmall = RoundedCornerShape(dp(4.dp)),
    small = RoundedCornerShape(dp(8.dp)),
    medium = RoundedCornerShape(dp(12.dp)),
    large = RoundedCornerShape(dp(16.dp)),
    extraLarge = RoundedCornerShape(dp(28.dp)),
)
