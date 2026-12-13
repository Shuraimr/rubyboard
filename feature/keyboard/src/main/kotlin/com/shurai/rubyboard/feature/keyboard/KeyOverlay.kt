// Top layer: preview balloon (Figma 229:1422), long-press popup (229:1424 / 229:1439), delete-swipe
// bubble (K11) and glide trail (K09). Drawn last and unclipped, so it may rise above the key area.
// Üst katman: önizleme balonu (Figma 229:1422), uzun basma penceresi (229:1424 / 229:1439), silme
// kaydırması balonu (K11) ve glide izi (K09). En son ve kırpılmadan çizilir; tuş alanının üstüne taşabilir.
package com.shurai.rubyboard.feature.keyboard

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.KeyboardIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.KeyboardSettings

/** Trail segments older than this have faded out. / Bundan eski iz parçaları solmuştur. */
private const val TRAIL_FADE_MS = 320f

@Composable
internal fun KeyOverlay(
    geometry: KeyGeometry,
    overlay: OverlayState,
    settings: KeyboardSettings,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val fontFamily = MaterialTheme.typography.bodyLarge.fontFamily
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val resources = LocalContext.current.resources
    val chevron = rememberVectorPainter(KeyboardIcons.ChevronLeft)
    val previewStyle = remember(fontFamily) { TextStyle(fontFamily = fontFamily, fontSize = 30.sp) }
    val cellStyle = remember(fontFamily) { TextStyle(fontFamily = fontFamily, fontSize = 20.sp) }
    val smallCellStyle = remember(fontFamily) {
        TextStyle(fontFamily = fontFamily, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
    val bubbleStyle = remember(fontFamily) {
        TextStyle(fontFamily = fontFamily, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
    val tonTint = remember(colors.tonUstu) { ColorFilter.tint(colors.tonUstu) }
    val showTrail = settings.glideTrail

    Spacer(
        modifier.drawBehind {
            // Trail first, so balloons stay readable above it. / Önce iz, balonlar üstünde okunur kalsın.
            if (showTrail && overlay.glideActive.value) drawTrail(overlay.trail, colors.vurgu)

            val previewIndex = overlay.preview.intValue
            if (previewIndex in geometry.keys.indices) {
                val label = geometry.keys[previewIndex].label
                val keyW = geometry.width(previewIndex)
                val w = maxOf(44.dp.toPx(), keyW + 12.dp.toPx())
                val h = 62.dp.toPx() * geometry.height(previewIndex) / 46.dp.toPx()
                val left = (geometry.centerX(previewIndex) - w / 2f).coerceIn(0f, (size.width - w).coerceAtLeast(0f))
                val top = geometry.top[previewIndex] - 2.dp.toPx() - h
                drawRoundRect(
                    colors.ton,
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(corners.dp(14.dp).toPx()),
                )
                val text = measurer.measure(label, previewStyle)
                drawText(
                    text,
                    color = colors.tonUstu,
                    topLeft = Offset(left + (w - text.size.width) / 2f, top + (h - text.size.height) / 2f),
                )
            }

            overlay.popup?.let { popup ->
                drawRoundRect(
                    colors.ton,
                    topLeft = Offset(popup.left, popup.top),
                    size = Size(popup.width, popup.height),
                    cornerRadius = CornerRadius(corners.dp(14.dp).toPx()),
                )
                val selRow = overlay.popupRow.intValue
                val selCol = overlay.popupCol.intValue
                val cellRadius = CornerRadius(corners.dp(10.dp).toPx())
                popup.spec.rows.forEachIndexed { r, row ->
                    row.forEachIndexed { c, item ->
                        val x = popup.cellLeft(c)
                        val y = popup.cellTop(r)
                        val selected = r == selRow && c == selCol
                        if (selected) {
                            drawRoundRect(
                                colors.vurgu,
                                topLeft = Offset(x, y),
                                size = Size(popup.cellWidth, popup.cellHeight),
                                cornerRadius = cellRadius,
                            )
                        }
                        val text = measurer.measure(item, if (item.length > 2) smallCellStyle else cellStyle)
                        drawText(
                            text,
                            color = if (selected) colors.vurguUstu else colors.tonUstu,
                            topLeft = Offset(
                                x + (popup.cellWidth - text.size.width) / 2f,
                                y + (popup.cellHeight - text.size.height) / 2f,
                            ),
                        )
                    }
                }
            }

            val deleteIndex = overlay.deleteKey.intValue
            if (deleteIndex in geometry.keys.indices) {
                // "‹ 2 words" pill above-left of the delete key (Figma K11).
                // Sil tuşunun sol üstünde "‹ 2 kelime" hapı (Figma K11).
                val words = overlay.deleteWords.intValue
                val label = resources.getQuantityString(R.plurals.kb_delete_words, words, words)
                val text = measurer.measure(label, bubbleStyle)
                val h = 36.dp.toPx()
                val icon = 16.dp.toPx()
                val padStart = 12.dp.toPx()
                val padEnd = 14.dp.toPx()
                val iconGap = 6.dp.toPx()
                val w = padStart + icon + iconGap + text.size.width + padEnd
                val right = geometry.right[deleteIndex]
                val left = (right - w).coerceAtLeast(0f)
                val top = geometry.top[deleteIndex] - 6.dp.toPx() - h
                drawRoundRect(colors.ton, topLeft = Offset(left, top), size = Size(w, h), cornerRadius = CornerRadius(h / 2f * corners.scale))
                translate(left + padStart, top + (h - icon) / 2f) {
                    with(chevron) { draw(Size(icon, icon), colorFilter = tonTint) }
                }
                drawText(
                    text,
                    color = colors.tonUstu,
                    topLeft = Offset(left + padStart + icon + iconGap, top + (h - text.size.height) / 2f),
                )
            }
        },
    )
}

/**
 * Thin vurgu line whose tail thins and fades with age; plain drawLine calls, no Path or allocation.
 * Kuyruğu yaşla incelip solan ince vurgu çizgisi; düz drawLine çağrıları, Path ya da bellek ayırma yok.
 */
private fun DrawScope.drawTrail(trail: GlideTrail, color: androidx.compose.ui.graphics.Color) {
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
            color = color.copy(alpha = k),
            start = Offset(xs[i - 1], ys[i - 1]),
            end = Offset(xs[i], ys[i]),
            strokeWidth = maxWidth * (0.35f + 0.65f * k),
            cap = StrokeCap.Round,
        )
        i--
    }
}
