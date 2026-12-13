// Small building blocks shared by the strip and the panels: round icon buttons, auto-repeating press, preview frame.
// Şerit ve panellerin ortak küçük parçaları: yuvarlak simge düğmeleri, basılı tutunca yinelenen basış, önizleme çerçevesi.
package com.shurai.rubyboard.feature.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Strip height per Figma (Şerit 229:1415). / Figma'ya göre şerit yüksekliği. */
val StripHeight: Dp = 48.dp

/**
 * 44 dp round icon button of the strip. [selected] fills it with ton (Figma "Gizli mod" left button).
 * Şeridin 44 dp yuvarlak simge düğmesi. [selected] onu ton ile doldurur (Figma "Gizli mod" sol düğmesi).
 */
@Composable
internal fun StripIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(RubyTheme.corners.pill)
            .background(if (selected) colors.ton else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) colors.tonUstu else colors.yazi,
            modifier = Modifier.size(iconSize).alpha(if (enabled) 1f else 0.38f),
        )
    }
}

/**
 * Fires [onPress] on touch-down, then again every [intervalMs] after [initialDelayMs] while held
 * (arrow keys, backspace). Why our own gesture: clickable fires on release, which feels late on a keyboard.
 * Dokunuşta [onPress] çağırır; basılı tutuldukça [initialDelayMs] sonra her [intervalMs]'de yineler
 * (oklar, silme). Neden kendi hareketimiz: clickable bırakınca tetikler, klavyede geç hissettirir.
 */
internal fun Modifier.repeatingPress(
    enabled: Boolean = true,
    initialDelayMs: Long = 400,
    intervalMs: Long = 50,
    onPress: () -> Unit,
): Modifier = if (!enabled) this else this.pointerInput(initialDelayMs, intervalMs) {
    // Callers pass a lambda that reads rememberUpdatedState, so the key can stay constant.
    // Çağıranlar rememberUpdatedState okuyan bir lambda verir; böylece anahtar sabit kalabilir.
    val press = onPress
    coroutineScope {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            press()
            val job = launch {
                delay(initialDelayMs)
                while (true) {
                    press()
                    delay(intervalMs)
                }
            }
            waitForUpOrCancellation()
            job.cancel()
        }
    }
}

/**
 * Places [content] centred on [anchor] (panel coordinates), below or above it, clamped inside the parent.
 * Why not Popup: IME windows cannot reliably host extra windows, so overlays live inside the panel.
 * [content]'i [anchor]'a (panel koordinatları) ortalı, altına ya da üstüne, ebeveynin içinde tutarak yerleştirir.
 * Neden Popup değil: IME pencereleri ek pencereleri güvenle taşıyamaz; katmanlar panelin içinde yaşar.
 */
@Composable
internal fun AnchoredOverlay(anchor: Rect, preferAbove: Boolean, content: @Composable () -> Unit) {
    Layout(content = content, modifier = Modifier.fillMaxSize()) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val gap = 4.dp.roundToPx()
        val maxX = (constraints.maxWidth - placeable.width).coerceAtLeast(0)
        val maxY = (constraints.maxHeight - placeable.height).coerceAtLeast(0)
        val x = (anchor.center.x - placeable.width / 2f).roundToInt().coerceIn(0, maxX)
        val below = anchor.bottom.roundToInt() + gap
        val above = anchor.top.roundToInt() - gap - placeable.height
        val y = when {
            preferAbove && above >= 0 -> above
            !preferAbove && below + placeable.height <= constraints.maxHeight -> below
            preferAbove -> below.coerceIn(0, maxY)
            else -> above.coerceIn(0, maxY)
        }
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x, y) }
    }
}

/** Preview frame: theme + keyboard background. / Önizleme çerçevesi: tema + klavye zemini. */
@Composable
internal fun PanelPreviewFrame(dark: Boolean = true, content: @Composable () -> Unit) {
    RubyTheme(dark = dark) {
        Box(Modifier.background(RubyTheme.colors.yuzey1)) { content() }
    }
}
