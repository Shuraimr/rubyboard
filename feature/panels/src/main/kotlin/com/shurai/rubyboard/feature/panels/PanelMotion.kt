// Motion language of the strip and panels: short tweens for fades, calm springs for scale and position.
// Every spec collapses to snap() when RubyTheme.animationsEnabled is false (user or system turned motion off).
// All motion runs in graphicsLayer (alpha / scale / translation) so nothing relayouts per frame.
// Şerit ve panellerin hareket dili: solmalar için kısa tween, ölçek ve konum için sakin yay.
// RubyTheme.animationsEnabled false ise (kullanıcı ya da sistem kapattı) her tanım snap()'e döner.
// Tüm hareket graphicsLayer'da (alfa / ölçek / kaydırma) çalışır; kare başına yeniden yerleşim yok.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme

/** Durations in ms (TUR2 motion language: 90–220 ms). / Süreler, ms. */
internal object MotionMs {
    const val FAST = 90
    const val SHORT = 150
    const val MEDIUM = 200
}

/** Tween for fades and colour. / Solma ve renk için tween. */
@Composable
internal fun <T> fadeSpec(durationMs: Int = MotionMs.SHORT): FiniteAnimationSpec<T> =
    if (RubyTheme.animationsEnabled) tween(durationMs, easing = FastOutSlowInEasing) else snap()

/** Calm spring for scale / position (damping 0.8, medium-low stiffness). / Ölçek / konum için sakin yay. */
@Composable
internal fun <T> moveSpec(stiffness: Float = Spring.StiffnessMediumLow): FiniteAnimationSpec<T> =
    if (RubyTheme.animationsEnabled) spring(dampingRatio = 0.8f, stiffness = stiffness) else snap()

/**
 * Plays once when this node enters (or [key] changes): fades in and slides from ([dx], [dy]) to rest,
 * optionally growing from [fromScale]. Used for panel entrance (8 dp up), the offer chip, the language card.
 * Bu düğüm girdiğinde (ya da [key] değişince) bir kez oynar: belirir ve ([dx], [dy])'den yerine kayar,
 * istenirse [fromScale]'den büyür. Panel girişi (8 dp yukarı), pano hapı, dil kartı için.
 */
@Composable
internal fun Modifier.entrance(
    key: Any? = Unit,
    dx: Dp = 0.dp,
    dy: Dp = 8.dp,
    fromScale: Float = 1f,
    origin: TransformOrigin = TransformOrigin.Center,
    durationMs: Int = MotionMs.MEDIUM,
): Modifier {
    val enabled = RubyTheme.animationsEnabled
    val progress = remember(key) { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(key, enabled) {
        if (enabled) progress.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing)) else progress.snapTo(1f)
    }
    val density = LocalDensity.current
    val dxPx = with(density) { dx.toPx() }
    val dyPx = with(density) { dy.toPx() }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        translationX = (1f - p) * dxPx
        translationY = (1f - p) * dyPx
        if (fromScale != 1f) {
            val s = fromScale + (1f - fromScale) * p
            scaleX = s
            scaleY = s
            transformOrigin = origin
        }
    }
}

/**
 * Subtle press feedback: shrinks to [pressedScale] while [pressed]. / Basılıyken [pressedScale]'e küçülür.
 */
@Composable
internal fun Modifier.pressScale(pressed: Boolean, pressedScale: Float = 0.94f): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = moveSpec(Spring.StiffnessMedium),
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Keeps an overlay (card menu, tone picker) on screen while it animates out, and drives its 0..1 progress.
 * Bir katmanı (kart menüsü, ton seçici) çıkış animasyonu bitene dek ekranda tutar ve 0..1 ilerlemesini sürer.
 */
internal class OverlayState<T>(val shown: T?, val progress: () -> Float)

@Composable
internal fun <T : Any> rememberOverlay(target: T?): OverlayState<T> {
    val enabled = RubyTheme.animationsEnabled
    // The last non-null target, kept so the exit animation still has something to draw.
    // Son null olmayan hedef; çıkış animasyonu çizecek bir şey bulsun diye tutulur.
    var last by remember { mutableStateOf(target) }
    val progress = remember { Animatable(if (target != null) 1f else 0f) }
    SideEffect { if (target != null) last = target }
    LaunchedEffect(target, enabled) {
        when {
            !enabled -> {
                progress.snapTo(if (target != null) 1f else 0f)
                if (target == null) last = null
            }
            target != null -> progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium))
            else -> {
                progress.animateTo(0f, tween(MotionMs.FAST))
                last = null
            }
        }
    }
    return OverlayState(target ?: last) { progress.value }
}
