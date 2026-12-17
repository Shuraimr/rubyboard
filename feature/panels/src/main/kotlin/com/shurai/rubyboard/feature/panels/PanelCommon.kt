// Small building blocks shared by the strip and the panels: round icon buttons, auto-repeating press,
// anchored overlays, surface opacity over an image background, edge fade of scrolling rows, preview frame.
// Şerit ve panellerin ortak küçük parçaları: yuvarlak simge düğmeleri, basılı tutunca yinelenen basış,
// çapalı katmanlar, resimli arka planda yüzey opaklığı, kayan satırların kenar solması, önizleme çerçevesi.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.KeyboardSettings
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Strip height per Figma (Şerit 229:1415). / Figma'ya göre şerit yüksekliği. */
val StripHeight: Dp = 48.dp

// ---------------------------------------------------------------- Surface opacity / Yüzey opaklığı

private val LocalSurfaceAlpha = staticCompositionLocalOf { 1f }

/**
 * Sets the opacity of filled surfaces below from the settings (image background → keyOpacityPercent).
 * null keeps the inherited value. / Alttaki dolu yüzeylerin opaklığını ayarlardan belirler; null miras alır.
 */
@Composable
internal fun ProvideSurfaceAlpha(settings: KeyboardSettings?, content: @Composable () -> Unit) {
    if (settings == null) {
        content()
    } else {
        CompositionLocalProvider(LocalSurfaceAlpha provides surfaceAlpha(settings), content = content)
    }
}

/**
 * A surface colour token as painted on a panel/strip surface, so an image background shows through.
 * Popups (card menu, tone picker) do not use it: they float over content and must stay readable.
 * Panel/şerit yüzeyine boyanan renk token'ı; resimli arka plan görünsün diye. Açılır katmanlar kullanmaz:
 * içeriğin üstünde durur, okunaklı kalmalıdır.
 */
@Composable
@ReadOnlyComposable
internal fun Color.asSurface(): Color {
    val a = LocalSurfaceAlpha.current
    return if (a >= 1f) this else copy(alpha = alpha * a)
}

// ---------------------------------------------------------------- Icon button / Simge düğmesi

/**
 * Material 3 standard icon button of the strip: 48 dp touch target, 24 dp icon in full on-surface (yazi), and
 * the standard state layer (ripple, 40 dp circle) for press / focus / hover. [selected] fills the 40 dp
 * indicator with ton (tonal toggle). [badge] draws a small vurgu dot (e.g. a new clip).
 * Why full yazi: the strip read as faded ("silik"); the strongest text token keeps contrast everywhere.
 * Şeridin Material 3 standart simge düğmesi: 48 dp dokunma alanı, tam yazi renginde 24 dp simge ve basma /
 * odak / üzerine gelme için standart durum katmanı (dalga, 40 dp daire). [selected] 40 dp göstergeyi ton ile
 * doldurur (tonlu açma/kapama). [badge] küçük bir vurgu noktası çizer (ör. yeni kopya).
 * Neden tam yazi: şerit silik görünüyordu; en güçlü yazı token'ı her yerde kontrastı korur.
 * [iconTint] overrides it for secondary controls (e.g. the offer's ✕ in yazi2, Figma 272:15259).
 * [iconTint] ikincil denetimlerde bunu değiştirir (ör. pano önerisinin ✕'i yazi2, Figma 272:15259).
 */
@Composable
internal fun StripIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    badge: Boolean = false,
    iconTint: Color = Color.Unspecified,
) {
    val colors = RubyTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.ton.asSurface() else colors.ton.copy(alpha = 0f),
        animationSpec = fadeSpec(MotionMs.SHORT),
        label = "stripButtonBg",
    )
    val tint by animateColorAsState(
        targetValue = when {
            selected -> colors.tonUstu
            iconTint.isSpecified -> iconTint
            else -> colors.yazi
        },
        animationSpec = fadeSpec(MotionMs.SHORT),
        label = "stripButtonTint",
    )
    // State layer is a 40 dp circle inside the 48 dp target, as in M3 icon buttons.
    // Durum katmanı 48 dp hedefin içinde 40 dp dairedir, M3 simge düğmelerindeki gibi.
    val indicator = if (size > 40.dp) 40.dp else size
    Box(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = indicator / 2, color = tint),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(indicator)
                .clip(RubyTheme.corners.pill)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.38f),
                modifier = Modifier.size(iconSize),
            )
            val dot by animateFloatAsState(if (badge) 1f else 0f, moveSpec(), label = "badge")
            if (dot > 0f) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .offset(x = iconSize / 2, y = -iconSize / 2)
                        .size(8.dp)
                        .graphicsLayer {
                            scaleX = dot
                            scaleY = dot
                            alpha = dot.coerceIn(0f, 1f)
                        }
                        .background(colors.vurgu, CircleShape),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Strip surface / Şerit yüzeyi

/**
 * Background of the strip bars: yuzey2, one tonal step above the key area (yuzey1), with a kenar hairline at
 * the bottom so the bar reads as its own row. Over an image background it is a translucent yuzey2
 * ([stripSurfaceAlpha]) so text stays readable while the picture still shows.
 * Şerit çubuklarının zemini: tuş alanından (yuzey1) bir ton yukarıda yuzey2, altta kenar ince çizgisi; çubuk
 * kendi satırı gibi okunur. Resimli arka planda yarı saydam yuzey2 ([stripSurfaceAlpha]): yazı okunur, resim
 * yine görünür.
 */
@Composable
internal fun Modifier.stripSurface(settings: KeyboardSettings?): Modifier {
    val colors = RubyTheme.colors
    val fill = colors.yuzey2.copy(alpha = colors.yuzey2.alpha * stripSurfaceAlpha(settings))
    val line = colors.kenar
    return this
        .background(fill)
        .drawWithContent {
            drawContent()
            val h = 1.dp.toPx()
            drawRect(line, topLeft = Offset(0f, size.height - h), size = Size(size.width, h))
        }
}

// ---------------------------------------------------------------- Repeating press / Yinelenen basış

/**
 * Fires [onPress] on touch-down, then again every [intervalMs] after [initialDelayMs] while held
 * (arrow keys, backspace). Why our own gesture: clickable fires on release, which feels late on a keyboard.
 * [onPressedChange] reports down/up so the key can show press feedback.
 * Dokunuşta [onPress] çağırır; basılı tutuldukça [initialDelayMs] sonra her [intervalMs]'de yineler
 * (oklar, silme). Neden kendi hareketimiz: clickable bırakınca tetikler, klavyede geç hissettirir.
 * [onPressedChange] basma/bırakmayı bildirir; tuş basış geri bildirimi gösterebilir.
 */
@Composable
internal fun Modifier.repeatingPress(
    enabled: Boolean = true,
    initialDelayMs: Long = 400,
    intervalMs: Long = 50,
    onPressedChange: (Boolean) -> Unit = {},
    onPress: () -> Unit,
): Modifier {
    val press by rememberUpdatedState(onPress)
    val pressedChange by rememberUpdatedState(onPressedChange)
    return if (!enabled) this else this.pointerInput(initialDelayMs, intervalMs) {
        coroutineScope {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                pressedChange(true)
                press()
                val job = launch {
                    delay(initialDelayMs)
                    while (true) {
                        press()
                        delay(intervalMs)
                    }
                }
                try {
                    waitForUpOrCancellation()
                } finally {
                    job.cancel()
                    pressedChange(false)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Anchored overlay / Çapalı katman

/**
 * Places [content] centred on [anchor] (panel coordinates), below or above it, clamped inside the parent.
 * [progress] 0..1 scales and fades it from the anchor point, so a menu grows out of the card / emoji it belongs to.
 * Why not Popup: IME windows cannot reliably host extra windows, so overlays live inside the panel.
 * [content]'i [anchor]'a (panel koordinatları) ortalı, altına ya da üstüne, ebeveynin içinde tutarak yerleştirir.
 * [progress] 0..1 onu çapa noktasından büyütüp belirginleştirir; menü ait olduğu karttan / emojiden doğar.
 * Neden Popup değil: IME pencereleri ek pencereleri güvenle taşıyamaz; katmanlar panelin içinde yaşar.
 */
@Composable
internal fun AnchoredOverlay(
    anchor: Rect,
    preferAbove: Boolean,
    progress: () -> Float = { 1f },
    content: @Composable () -> Unit,
) {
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
        // Grow from the point of the overlay nearest the anchor's centre.
        // Katmanın çapa merkezine en yakın noktasından büyü.
        val w = placeable.width.coerceAtLeast(1).toFloat()
        val h = placeable.height.coerceAtLeast(1).toFloat()
        val origin = TransformOrigin(
            ((anchor.center.x - x) / w).coerceIn(0f, 1f),
            ((anchor.center.y - y) / h).coerceIn(0f, 1f),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeWithLayer(x, y) {
                val p = progress()
                val s = 0.6f + 0.4f * p
                scaleX = s
                scaleY = s
                alpha = p.coerceIn(0f, 1f)
                transformOrigin = origin
            }
        }
    }
}

// ---------------------------------------------------------------- Edge fade / Kenar solması

/**
 * Fades the content out at the edge(s) it can still scroll towards, so a scrolling toolbar reads as
 * "there is more" instead of looking cut off. The black/transparent pair is an alpha mask (DstIn), not a
 * visible colour. Reads scroll position only in the draw phase: no recomposition while scrolling.
 * İçeriği hâlâ kaydırılabilen kenar(lar)da soldurur; kayan araç çubuğu kesik değil "devamı var" gibi okunur.
 * Siyah/saydam çifti görünür bir renk değil, alfa maskesidir (DstIn). Kaydırma konumunu yalnız çizimde
 * okur: kayarken yeniden oluşturma yok.
 */
internal fun Modifier.fadingEdges(state: ScrollState, edge: Dp = 20.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val e = edge.toPx()
        if (e <= 0f) return@drawWithContent
        val start = (state.value / e).coerceIn(0f, 1f)
        val end = ((state.maxValue - state.value) / e).coerceIn(0f, 1f)
        if (start > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 1f - start),
                    1f to Color.Black,
                    startX = 0f,
                    endX = e,
                ),
                topLeft = Offset.Zero,
                size = Size(e, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
        if (end > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black,
                    1f to Color.Black.copy(alpha = 1f - end),
                    startX = size.width - e,
                    endX = size.width,
                ),
                topLeft = Offset(size.width - e, 0f),
                size = Size(e, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
    }

// ---------------------------------------------------------------- Preview / Önizleme

/** Preview frame: theme + keyboard background. / Önizleme çerçevesi: tema + klavye zemini. */
@Composable
internal fun PanelPreviewFrame(dark: Boolean = true, content: @Composable () -> Unit) {
    RubyTheme(dark = dark) {
        Box(Modifier.background(RubyTheme.colors.yuzey1)) { content() }
    }
}
