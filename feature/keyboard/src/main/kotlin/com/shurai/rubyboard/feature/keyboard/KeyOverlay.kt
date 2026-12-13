// Top layer: preview balloon (Figma 229:1422), long-press popup (229:1424 / 229:1439), delete-swipe
// bubble (K11) and glide trail (K09). Drawn last and unclipped, so it may rise above the key area.
// Üst katman: önizleme balonu (Figma 229:1422), uzun basma penceresi (229:1424 / 229:1439), silme
// kaydırması balonu (K11) ve glide izi (K09). En son ve kırpılmadan çizilir; tuş alanının üstüne taşabilir.
package com.shurai.rubyboard.feature.keyboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.KeyboardIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.KeyboardSettings
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

/** Trail segments older than this have faded out. / Bundan eski iz parçaları solmuştur. */
private const val TRAIL_FADE_MS = 320f

// Motion timings (TUR2 motion language: short tweens for fades, calm springs for scale/position).
// Hareket süreleri (TUR2 hareket dili: solmalar için kısa tween, ölçek/konum için sakin yay).
private const val PREVIEW_IN_MS = 100
private const val PREVIEW_OUT_MS = 90
private const val POPUP_OUT_MS = 90
private const val BUBBLE_OUT_MS = 100
private const val TRAIL_OUT_MS = 220

/**
 * All animation state lives here and is read only inside drawBehind, so every frame redraws this one
 * layer and never recomposes the keys.
 * Bütün animasyon durumu burada ve yalnız drawBehind içinde okunur; her kare yalnız bu katmanı yeniden çizer,
 * tuşları asla yeniden oluşturmaz.
 */
@Composable
internal fun KeyOverlay(
    geometry: KeyGeometry,
    overlay: OverlayState,
    settings: KeyboardSettings,
    fontFamily: FontFamily,
    labelScale: Float,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val resources = LocalContext.current.resources
    val chevron = rememberVectorPainter(KeyboardIcons.ChevronLeft)
    val previewStyle = remember(fontFamily, labelScale) { TextStyle(fontFamily = fontFamily, fontSize = (32f * labelScale).sp) }
    val cellScale = min(labelScale, 1.15f)
    val cellStyle = remember(fontFamily, cellScale) { TextStyle(fontFamily = fontFamily, fontSize = (22f * cellScale).sp) }
    val smallCellStyle = remember(fontFamily, cellScale) {
        TextStyle(fontFamily = fontFamily, fontSize = (16f * cellScale).sp, fontWeight = FontWeight.Medium)
    }
    val bubbleStyle = remember(fontFamily) {
        TextStyle(fontFamily = fontFamily, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
    val tonTint = remember(colors.tonUstu) { ColorFilter.tint(colors.tonUstu) }
    val showTrail = settings.glideTrail

    // ---- Preview balloon: a current and a leaving slot, so fast typing cross-fades two balloons. ----
    // ---- Önizleme balonu: geçerli ve çıkan iki yuva; hızlı yazarken iki balon birbirine geçer. ----
    val previewShown = remember { mutableIntStateOf(-1) }
    val previewLeaving = remember { mutableIntStateOf(-1) }
    val previewIn = remember { Animatable(0f) }
    val previewOut = remember { Animatable(0f) }
    LaunchedEffect(overlay, animate) {
        snapshotFlow { overlay.preview.intValue }.collect { next ->
            val prev = previewShown.intValue
            if (prev == next) return@collect
            if (prev >= 0) {
                previewLeaving.intValue = prev
                val from = previewIn.value
                launch {
                    previewOut.snapTo(from)
                    if (animate) previewOut.animateTo(0f, tween(PREVIEW_OUT_MS, easing = FastOutLinearInEasing))
                    else previewOut.snapTo(0f)
                    if (previewLeaving.intValue == prev) previewLeaving.intValue = -1
                }
            }
            previewShown.intValue = next
            if (next >= 0) {
                launch {
                    if (animate) {
                        previewIn.snapTo(0f)
                        previewIn.animateTo(1f, tween(PREVIEW_IN_MS, easing = FastOutSlowInEasing))
                    } else {
                        previewIn.snapTo(1f)
                    }
                }
            }
        }
    }

    // ---- Long-press popup: grows from the key; the highlight glides between cells. ----
    // ---- Uzun basma penceresi: tuştan büyür; vurgu hücreler arasında kayar. ----
    var popupShown by remember { mutableStateOf<PopupUi?>(null) }
    val popupIn = remember { Animatable(0f) }
    val selX = remember { Animatable(0f) }
    val selY = remember { Animatable(0f) }
    LaunchedEffect(overlay, animate) {
        var last: PopupUi? = null
        snapshotFlow { Triple(overlay.popup, overlay.popupRow.intValue, overlay.popupCol.intValue) }
            .collect { (popup, row, col) ->
                if (popup == null) {
                    last = null
                    val closing = popupShown
                    if (closing != null) {
                        launch {
                            if (animate) popupIn.animateTo(0f, tween(POPUP_OUT_MS, easing = FastOutLinearInEasing))
                            else popupIn.snapTo(0f)
                            if (popupShown === closing) popupShown = null
                        }
                    }
                    return@collect
                }
                val r = row.coerceIn(0, popup.spec.rows.lastIndex)
                val c = col.coerceIn(0, popup.spec.rows[r].lastIndex)
                val tx = popup.cellLeft(c)
                val ty = popup.cellTop(r)
                if (popup !== last) {
                    last = popup
                    popupShown = popup
                    launch { selX.snapTo(tx) }
                    launch { selY.snapTo(ty) }
                    launch {
                        if (animate) {
                            popupIn.snapTo(0f)
                            popupIn.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 1400f))
                        } else {
                            popupIn.snapTo(1f)
                        }
                    }
                } else if (animate) {
                    launch { selX.animateTo(tx, spring(dampingRatio = 0.85f, stiffness = 1600f)) }
                    launch { selY.animateTo(ty, spring(dampingRatio = 0.85f, stiffness = 1600f)) }
                } else {
                    launch { selX.snapTo(tx) }
                    launch { selY.snapTo(ty) }
                }
            }
    }

    // ---- Delete-swipe bubble: pops from the delete key, keeps its last text while leaving. ----
    // ---- Silme kaydırması balonu: sil tuşundan çıkar, giderken son metnini korur. ----
    val bubbleKey = remember { mutableIntStateOf(-1) }
    val bubbleWords = remember { mutableIntStateOf(0) }
    val bubbleIn = remember { Animatable(0f) }
    LaunchedEffect(overlay, animate) {
        var active = false
        snapshotFlow { overlay.deleteKey.intValue to overlay.deleteWords.intValue }.collect { (key, words) ->
            if (key >= 0) {
                bubbleWords.intValue = words
                if (!active) {
                    active = true
                    bubbleKey.intValue = key
                    launch {
                        if (animate) {
                            bubbleIn.snapTo(0f)
                            bubbleIn.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 1200f))
                        } else {
                            bubbleIn.snapTo(1f)
                        }
                    }
                }
            } else if (active) {
                active = false
                launch {
                    if (animate) bubbleIn.animateTo(0f, tween(BUBBLE_OUT_MS, easing = FastOutLinearInEasing))
                    else bubbleIn.snapTo(0f)
                    if (!active) bubbleKey.intValue = -1
                }
            }
        }
    }

    // ---- Glide trail: on release it fades out, then the points are dropped. ----
    // ---- Glide izi: bırakınca söner, sonra noktalar atılır. ----
    val trailAlpha = remember { Animatable(0f) }
    LaunchedEffect(overlay, animate) {
        snapshotFlow { overlay.glideActive.value }.collectLatest { active ->
            if (active) {
                trailAlpha.snapTo(1f)
            } else {
                if (animate && trailAlpha.value > 0f) trailAlpha.animateTo(0f, tween(TRAIL_OUT_MS))
                else trailAlpha.snapTo(0f)
                // collectLatest cancels this if a new stroke starts first. / Yeni çizgi başlarsa iptal olur.
                overlay.trail.reset()
            }
        }
    }

    Spacer(
        modifier.drawBehind {
            // Trail first, so balloons stay readable above it. / Önce iz, balonlar üstünde okunur kalsın.
            val trailK = if (overlay.glideActive.value) 1f else trailAlpha.value
            if (showTrail && trailK > 0f) drawTrail(overlay.trail, colors.vurgu, trailK)

            fun preview(index: Int, k: Float) {
                if (index !in geometry.keys.indices || k <= 0f) return
                val label = geometry.keys[index].label
                val keyW = geometry.width(index)
                val w = max(48.dp.toPx(), keyW + 14.dp.toPx())
                val h = 70.dp.toPx() * geometry.height(index) / NORMAL_KEY_HEIGHT_DP.dp.toPx()
                val left = (geometry.centerX(index) - w / 2f).coerceIn(0f, (size.width - w).coerceAtLeast(0f))
                val top = geometry.top[index] - 3.dp.toPx() - h
                // Grows up out of the key's top edge. / Tuşun üst kenarından yukarı büyür.
                val s = 0.6f + 0.4f * k
                withTransform({ scale(s, s, Offset(geometry.centerX(index), geometry.top[index])) }) {
                    drawRoundRect(
                        colors.ton,
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(corners.dp(16.dp).toPx()),
                        alpha = k,
                    )
                    val text = measurer.measure(label, previewStyle)
                    drawText(
                        text,
                        color = colors.tonUstu,
                        alpha = k,
                        topLeft = Offset(left + (w - text.size.width) / 2f, top + (h - text.size.height) / 2f),
                    )
                }
            }
            val leaving = previewLeaving.intValue
            val shown = previewShown.intValue
            if (leaving != shown) preview(leaving, previewOut.value)
            preview(shown, previewIn.value)

            popupShown?.let { popup ->
                val k = popupIn.value
                if (k <= 0f) return@let
                val alpha = k.coerceIn(0f, 1f)
                val s = 0.82f + 0.18f * k
                val pivot = Offset(
                    geometry.centerX(popup.keyIndex).coerceIn(popup.left, popup.left + popup.width),
                    popup.top + popup.height,
                )
                withTransform({ scale(s, s, pivot) }) {
                    drawRoundRect(
                        colors.ton,
                        topLeft = Offset(popup.left, popup.top),
                        size = Size(popup.width, popup.height),
                        cornerRadius = CornerRadius(corners.dp(16.dp).toPx()),
                        alpha = alpha,
                    )
                    val cellRadius = CornerRadius(corners.dp(10.dp).toPx())
                    val hx = selX.value
                    val hy = selY.value
                    drawRoundRect(
                        colors.vurgu,
                        topLeft = Offset(hx, hy),
                        size = Size(popup.cellWidth, popup.cellHeight),
                        cornerRadius = cellRadius,
                        alpha = alpha,
                    )
                    val cellArea = popup.cellWidth * popup.cellHeight
                    popup.spec.rows.forEachIndexed { r, row ->
                        row.forEachIndexed { c, item ->
                            val x = popup.cellLeft(c)
                            val y = popup.cellTop(r)
                            // Text colour follows how much of the gliding highlight covers the cell.
                            // Yazı rengi kayan vurgunun hücreyi ne kadar örttüğünü izler.
                            val ox = (min(x + popup.cellWidth, hx + popup.cellWidth) - max(x, hx)).coerceAtLeast(0f)
                            val oy = (min(y + popup.cellHeight, hy + popup.cellHeight) - max(y, hy)).coerceAtLeast(0f)
                            val cover = if (cellArea > 0f) (ox * oy / cellArea).coerceIn(0f, 1f) else 0f
                            val text = measurer.measure(item, if (item.length > 2) smallCellStyle else cellStyle)
                            drawText(
                                text,
                                color = lerp(colors.tonUstu, colors.vurguUstu, cover),
                                alpha = alpha,
                                topLeft = Offset(
                                    x + (popup.cellWidth - text.size.width) / 2f,
                                    y + (popup.cellHeight - text.size.height) / 2f,
                                ),
                            )
                        }
                    }
                }
            }

            val deleteIndex = bubbleKey.intValue
            val bk = bubbleIn.value
            if (deleteIndex in geometry.keys.indices && bk > 0f) {
                // "‹ 2 words" pill above-left of the delete key (Figma K11), growing from the key's corner.
                // Sil tuşunun sol üstünde "‹ 2 kelime" hapı (Figma K11), tuşun köşesinden büyür.
                val words = bubbleWords.intValue
                val label = resources.getQuantityString(R.plurals.kb_delete_words, words, words)
                val text = measurer.measure(label, bubbleStyle)
                val h = 38.dp.toPx()
                val icon = 16.dp.toPx()
                val padStart = 12.dp.toPx()
                val padEnd = 14.dp.toPx()
                val iconGap = 6.dp.toPx()
                val w = padStart + icon + iconGap + text.size.width + padEnd
                val right = geometry.right[deleteIndex]
                val left = (right - w).coerceAtLeast(0f)
                val top = geometry.top[deleteIndex] - 6.dp.toPx() - h
                val alpha = bk.coerceIn(0f, 1f)
                val s = 0.8f + 0.2f * bk
                withTransform({ scale(s, s, Offset(right, top + h)) }) {
                    drawRoundRect(
                        colors.ton,
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(h / 2f * corners.scale),
                        alpha = alpha,
                    )
                    translate(left + padStart, top + (h - icon) / 2f) {
                        with(chevron) { draw(Size(icon, icon), alpha = alpha, colorFilter = tonTint) }
                    }
                    drawText(
                        text,
                        color = colors.tonUstu,
                        alpha = alpha,
                        topLeft = Offset(left + padStart + icon + iconGap, top + (h - text.size.height) / 2f),
                    )
                }
            }
        },
    )
}

/**
 * Thin vurgu line whose tail thins and fades with age; plain drawLine calls, no Path or allocation.
 * Kuyruğu yaşla incelip solan ince vurgu çizgisi; düz drawLine çağrıları, Path ya da bellek ayırma yok.
 */
private fun DrawScope.drawTrail(trail: GlideTrail, color: Color, fade: Float) {
    trail.version.intValue // read so the layer redraws on every point / her noktada yeniden çizilsin
    val n = trail.count
    if (n < 2) return
    val xs = trail.xs
    val ys = trail.ys
    val ts = trail.ts
    val now = ts[n - 1]
    val maxWidth = 3.dp.toPx()
    var i = n - 1
    while (i > 0) {
        val age = (now - ts[i]).toFloat()
        if (age > TRAIL_FADE_MS) break
        val k = 1f - age / TRAIL_FADE_MS
        drawLine(
            color = color,
            alpha = k * fade,
            start = Offset(xs[i - 1], ys[i - 1]),
            end = Offset(xs[i], ys[i]),
            strokeWidth = maxWidth * (0.35f + 0.65f * k),
            cap = StrokeCap.Round,
        )
        i--
    }
}
