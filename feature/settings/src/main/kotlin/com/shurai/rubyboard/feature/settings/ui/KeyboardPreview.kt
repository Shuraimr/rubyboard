// Static keyboard picture for the Appearance screen (A05 "canlı önizleme") and the main list card (A02 "mini önizleme").
// Why not feature:keyboard: settings must not depend on the IME module; a token-only drawing is enough to judge
// theme, corners, borders, height, layout and one-handed width, and it follows every change instantly.
//
// Görünüm ekranı (A05 "canlı önizleme") ve ana liste kartı (A02 "mini önizleme") için durağan klavye resmi.
// Neden feature:keyboard değil: ayarlar IME modülüne bağlanmamalı; yalnız token'larla çizim tema, köşe, kenar,
// yükseklik, düzen ve tek el genişliğini görmeye yeter ve her değişikliği anında izler.
package com.shurai.rubyboard.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.RubyIcons
import com.shurai.rubyboard.core.designsystem.icon.SettingsIcons
import com.shurai.rubyboard.core.designsystem.theme.Inter
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.OneHandedMode
import com.shurai.rubyboard.core.model.TurkishLayout

/** Key height multiplier per height step (0 = very short … 4 = very tall). / Yükseklik adımına göre tuş çarpanı. */
internal val HEIGHT_FACTORS = floatArrayOf(0.82f, 0.91f, 1f, 1.1f, 1.2f)

private val ROWS_TR_Q = listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç")
private val ROWS_TR_F = listOf("fgğıodrnhpqw", "uieaütkmlyşx", "jövcçzsb")
private val ROWS_EN = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")

private fun rowsFor(s: KeyboardSettings): List<String> = when (s.activeLanguage) {
    Language.TR -> if (s.turkishLayout == TurkishLayout.F) ROWS_TR_F else ROWS_TR_Q
    Language.EN -> ROWS_EN
}

private enum class KeyKind { LETTER, FUNCTION, ENTER }

/**
 * @param mini tiny thumbnail (A02 card): no strip, no hints, fixed height. / küçük resim (A02 kartı): şerit ve ipucu yok.
 * @param spaceLabel label on the space bar (active language name). / boşluk tuşundaki etiket (etkin dil adı).
 */
@Composable
internal fun KeyboardPreview(
    settings: KeyboardSettings,
    spaceLabel: String,
    modifier: Modifier = Modifier,
    mini: Boolean = false,
) {
    val c = RubyTheme.colors
    val factor = if (mini) 1f else HEIGHT_FACTORS[settings.heightStep.coerceIn(0, HEIGHT_FACTORS.lastIndex)]
    val keyH: Dp = if (mini) 13.dp else 42.dp * factor
    val gap: Dp = if (mini) 2.dp else 5.dp
    val radius: Dp = if (mini) 3.dp else 8.dp
    val font: TextUnit = if (mini) 6.sp else 18.sp
    val rows = rowsFor(settings)
    val oneHanded = !mini && settings.oneHanded != OneHandedMode.OFF

    Column(
        modifier
            .clip(RubyTheme.corners.shape(if (mini) 8.dp else 24.dp))
            .background(c.yuzey1)
            .padding(horizontal = if (mini) 3.dp else 6.dp, vertical = if (mini) 3.dp else 6.dp),
    ) {
        if (!mini) SuggestionStrip(settings.activeLanguage)
        Box(
            Modifier.fillMaxWidth(),
            contentAlignment = when (settings.oneHanded) {
                OneHandedMode.RIGHT -> Alignment.CenterEnd
                else -> Alignment.CenterStart
            },
        ) {
            Column(
                Modifier.fillMaxWidth(if (oneHanded) 0.87f else 1f),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                val ctx = KeyCtx(keyH, gap, radius, font, settings.keyBorders, mini)
                if (settings.numberRow) {
                    KeyRow(ctx) { "1234567890".forEach { Key(ctx, it.toString()) } }
                }
                rows.forEachIndexed { i, row ->
                    val hints = !mini && !settings.numberRow && i == 0
                    KeyRow(ctx) {
                        if (i == 2) Key(ctx, icon = SettingsIcons.ShiftArrow, kind = KeyKind.FUNCTION, weight = 1.5f)
                        // Row 2 of a 9-key EN layout is centred with half-key spacers. / 9 tuşlu satır yarım boşlukla ortalanır.
                        val pad = if (i == 1 && row.length < rows[0].length) (rows[0].length - row.length) / 2f else 0f
                        if (pad > 0f) Spacer(Modifier.weight(pad))
                        row.forEachIndexed { k, ch ->
                            Key(ctx, ch.toString(), hint = if (hints && k < 10) ((k + 1) % 10).toString() else null)
                        }
                        if (pad > 0f) Spacer(Modifier.weight(pad))
                        if (i == 2) Key(ctx, icon = SettingsIcons.Backspace, kind = KeyKind.FUNCTION, weight = 1.5f)
                    }
                }
                KeyRow(ctx) {
                    Key(ctx, "?123", kind = KeyKind.FUNCTION, weight = 1.5f, small = true)
                    Key(ctx, ",")
                    if (settings.showEmojiKey) Key(ctx, icon = SettingsIcons.Mood, kind = KeyKind.FUNCTION)
                    if (settings.showLanguageKey) Key(ctx, icon = RubyIcons.Public, kind = KeyKind.FUNCTION)
                    Key(ctx, spaceLabel, weight = 5f, small = true, dim = true)
                    Key(ctx, ".")
                    Key(ctx, icon = SettingsIcons.KeyboardReturn, kind = KeyKind.ENTER, weight = 1.5f)
                }
            }
        }
    }
}

private class KeyCtx(val h: Dp, val gap: Dp, val radius: Dp, val font: TextUnit, val borders: Boolean, val mini: Boolean)

@Composable
private fun KeyRow(ctx: KeyCtx, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(ctx.h),
        horizontalArrangement = Arrangement.spacedBy(ctx.gap),
        content = content,
    )
}

@Composable
private fun RowScope.Key(
    ctx: KeyCtx,
    label: String? = null,
    icon: ImageVector? = null,
    kind: KeyKind = KeyKind.LETTER,
    weight: Float = 1f,
    hint: String? = null,
    small: Boolean = false,
    dim: Boolean = false,
) {
    val c = RubyTheme.colors
    val (bg, fg) = when (kind) {
        KeyKind.LETTER -> c.yuzey3 to (if (dim) c.yazi2 else c.yazi)
        KeyKind.FUNCTION -> c.ton to c.tonUstu
        KeyKind.ENTER -> c.vurgu to c.vurguUstu
    }
    val shape = if (kind == KeyKind.ENTER) RubyTheme.corners.pill else RubyTheme.corners.shape(ctx.radius)
    Box(
        Modifier
            .weight(weight)
            .fillMaxHeight()
            .clip(shape)
            .background(bg)
            .then(if (ctx.borders && kind == KeyKind.LETTER) Modifier.border(1.dp, c.kenar, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(if (ctx.mini) 7.dp else 20.dp))
        } else if (label != null) {
            Text(
                label,
                style = TextStyle(
                    fontFamily = Inter,
                    fontSize = if (small) ctx.font * 0.7f else ctx.font,
                    fontWeight = if (small) FontWeight.Medium else FontWeight.Normal,
                    color = fg,
                ),
                maxLines = 1,
            )
        }
        if (hint != null) {
            Text(
                hint,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp),
                style = TextStyle(fontFamily = Inter, fontSize = 9.sp, color = c.yazi2),
            )
        }
    }
}

/** Suggestion strip as in A05 (apps icon, three words with the middle one bold, mic). / A05'teki öneri şeridi. */
@Composable
private fun SuggestionStrip(language: Language) {
    val c = RubyTheme.colors
    val words = if (language == Language.TR) listOf("merh", "merhaba", "merhabalar") else listOf("hell", "hello", "help")
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(RubyIcons.GridView, null, tint = c.yazi2, modifier = Modifier.size(20.dp))
        words.forEachIndexed { i, w ->
            if (i > 0) Box(Modifier.width(1.dp).height(16.dp).background(c.kenar))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    w,
                    style = TextStyle(
                        fontFamily = Inter,
                        fontSize = 15.sp,
                        fontWeight = if (i == 1) FontWeight.SemiBold else FontWeight.Normal,
                        color = c.yazi,
                    ),
                    maxLines = 1,
                )
            }
        }
        Icon(RubyIcons.Mic, null, tint = c.yazi2, modifier = Modifier.size(20.dp))
    }
    Spacer(Modifier.height(4.dp).background(Color.Transparent))
}
