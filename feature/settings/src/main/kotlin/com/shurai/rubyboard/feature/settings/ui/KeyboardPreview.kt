// Static keyboard picture for the Appearance screen (A05 "canlı önizleme") and the main list card (A02 "mini önizleme").
// Why not feature:keyboard: settings must not depend on the IME module; a token-only drawing is enough to judge
// theme, corners, borders, height, layout and one-handed width, and it follows every change instantly.
// Round 2: also colour scheme (via RubyTheme), key font, label size and the background image with dim/key opacity.
// Round 5: icons come from the chosen icon pack, bottom row ?123 · , · emoji · space · . · enter (no globe), strip
// with context chips (Konsept A) instead of the microphone.
//
// Görünüm ekranı (A05 "canlı önizleme") ve ana liste kartı (A02 "mini önizleme") için durağan klavye resmi.
// Neden feature:keyboard değil: ayarlar IME modülüne bağlanmamalı; yalnız token'larla çizim tema, köşe, kenar,
// yükseklik, düzen ve tek el genişliğini görmeye yeter ve her değişikliği anında izler.
// 2. tur: renk şeması (RubyTheme ile), tuş yazı tipi, yazı boyutu ve karartma/tuş opaklığıyla arka plan resmi de.
// 5. tur: simgeler seçilen simge paketinden, alt sıra ?123 · , · emoji · boşluk · . · giriş (küre yok), mikrofon yerine
// bağlam çipli şerit (Konsept A).
package com.shurai.rubyboard.feature.settings.ui

import androidx.compose.foundation.Image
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.shurai.rubyboard.core.designsystem.icon.IconPacks
import com.shurai.rubyboard.core.designsystem.icon.RubyGlyph
import com.shurai.rubyboard.core.model.IconPack
import com.shurai.rubyboard.feature.settings.R
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.designsystem.theme.fontFamily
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
    Language.TR -> when (s.turkishLayout) {
        TurkishLayout.Q -> ROWS_TR_Q
        TurkishLayout.F -> ROWS_TR_F
        TurkishLayout.EN_Q -> ROWS_EN
    }
    Language.EN -> ROWS_EN
}

/**
 * Same rule as the keyboard: English letters with Turkish enabled show ç ğ ı ö ş ü as the corner hint of c g i o s u.
 * Klavyeyle aynı kural: Türkçe açıkken İngilizce harflerde c g i o s u köşesinde ç ğ ı ö ş ü görünür.
 */
private val TURKISH_HINTS = mapOf('c' to "ç", 'g' to "ğ", 'i' to "ı", 'o' to "ö", 's' to "ş", 'u' to "ü")

private fun turkishHints(s: KeyboardSettings): Boolean = when (s.activeLanguage) {
    Language.TR -> s.turkishLayout == TurkishLayout.EN_Q
    Language.EN -> Language.TR in s.languages
}

/** Mirrors the keyboard's function-key tone step and key lip. / Klavyenin işlev tuşu ton adımını ve tuş kenarını yansıtır. */
private const val FUNCTION_TONE_STEP = 0.55f

private enum class KeyKind { LETTER, FUNCTION, ENTER }

/**
 * @param mini tiny thumbnail (A02 card): no strip, no hints, fixed height. / küçük resim (A02 kartı): şerit ve ipucu yok.
 * @param spaceLabel label on the space bar (active language name). / boşluk tuşundaki etiket (etkin dil adı).
 * @param backgroundImage decoded background picture, drawn only when non-null (the caller decodes off the main thread).
 *   Çözülmüş arka plan resmi; yalnız null değilse çizilir (çağıran ana iş parçacığı dışında çözer).
 */
@Composable
internal fun KeyboardPreview(
    settings: KeyboardSettings,
    spaceLabel: String,
    modifier: Modifier = Modifier,
    mini: Boolean = false,
    backgroundImage: ImageBitmap? = null,
) {
    val c = RubyTheme.colors
    val factor = if (mini) 1f else HEIGHT_FACTORS[settings.heightStep.coerceIn(0, HEIGHT_FACTORS.lastIndex)]
    val keyH: Dp = if (mini) 13.dp else 42.dp * factor
    val gap: Dp = if (mini) 2.dp else 5.dp
    val radius: Dp = if (mini) 3.dp else 8.dp
    val labelScale = settings.labelScalePercent.coerceIn(80, 130) / 100f
    val font: TextUnit = (if (mini) 6.sp else 18.sp) * labelScale
    val family = settings.font.fontFamily()
    // Key surfaces become see-through only over a picture; on the theme background they stay solid.
    // Tuş yüzeyleri yalnız resim üstünde saydamlaşır; tema arka planında dolu kalır.
    val keyAlpha = if (backgroundImage != null) settings.keyOpacityPercent.coerceIn(40, 100) / 100f else 1f
    val rows = rowsFor(settings)
    val oneHanded = !mini && settings.oneHanded != OneHandedMode.OFF
    // Read the pack from the settings value, not the theme, so the preview follows a tap on a pack tile at once.
    // Paket temadan değil ayar değerinden okunur; önizleme paket kutucuğuna dokunmayı hemen izler.
    val pack = settings.iconPack
    fun icon(glyph: RubyGlyph) = IconPacks.icon(pack, glyph)

    Box(
        modifier
            .clip(RubyTheme.corners.shape(if (mini) 8.dp else 24.dp))
            .background(c.yuzey1),
    ) {
        if (backgroundImage != null) {
            Image(backgroundImage, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            // Same dimming as the keyboard: theme base colour over the picture. / Klavyeyle aynı karartma: zemin rengi.
            Box(
                Modifier
                    .matchParentSize()
                    .background(c.zemin.copy(alpha = settings.backgroundDimPercent.coerceIn(0, 80) / 100f)),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = if (mini) 3.dp else 6.dp, vertical = if (mini) 3.dp else 6.dp),
        ) {
            if (!mini) SuggestionStrip(settings.activeLanguage, family, pack)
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
                    val ctx = KeyCtx(keyH, gap, radius, font, settings.keyBorders, mini, family, keyAlpha)
                    if (settings.numberRow) {
                        KeyRow(ctx) { "1234567890".forEach { Key(ctx, it.toString()) } }
                    }
                    val turkish = turkishHints(settings)
                    rows.forEachIndexed { i, row ->
                        val hints = !mini && settings.keyHints
                        KeyRow(ctx) {
                            if (i == 2) Key(ctx, icon = icon(RubyGlyph.SHIFT), kind = KeyKind.FUNCTION, weight = 1.5f)
                            // Row 2 of a 9-key EN layout is centred with half-key spacers. / 9 tuşlu satır yarım boşlukla ortalanır.
                            val pad = if (i == 1 && row.length < rows[0].length) (rows[0].length - row.length) / 2f else 0f
                            if (pad > 0f) Spacer(Modifier.weight(pad))
                            row.forEachIndexed { k, ch ->
                                val hint = when {
                                    !hints -> null
                                    turkish && ch in TURKISH_HINTS -> TURKISH_HINTS[ch]
                                    i == 0 && !settings.numberRow && k < 10 -> ((k + 1) % 10).toString()
                                    else -> null
                                }
                                Key(ctx, ch.toString(), hint = hint)
                            }
                            if (pad > 0f) Spacer(Modifier.weight(pad))
                            if (i == 2) Key(ctx, icon = icon(RubyGlyph.BACKSPACE), kind = KeyKind.FUNCTION, weight = 1.5f)
                        }
                    }
                    KeyRow(ctx) {
                        Key(ctx, "?123", kind = KeyKind.FUNCTION, weight = 1.5f, small = true)
                        Key(ctx, ",")
                        if (settings.showEmojiKey) Key(ctx, icon = icon(RubyGlyph.MOOD), kind = KeyKind.FUNCTION)
                        Key(ctx, spaceLabel, weight = 5f, small = true, dim = true)
                        Key(ctx, ".")
                        Key(ctx, icon = icon(RubyGlyph.RETURN), kind = KeyKind.ENTER, weight = 1.5f)
                    }
                }
            }
        }
    }
}

private class KeyCtx(
    val h: Dp,
    val gap: Dp,
    val radius: Dp,
    val font: TextUnit,
    val borders: Boolean,
    val mini: Boolean,
    val family: FontFamily,
    val keyAlpha: Float,
)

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
        KeyKind.FUNCTION -> lerp(c.yuzey3, c.kenar, FUNCTION_TONE_STEP) to c.yazi
        KeyKind.ENTER -> c.ton to c.tonUstu
    }
    val edge = if (RubyTheme.isDark) c.zemin else c.kenar
    val shape = if (kind == KeyKind.ENTER) RubyTheme.corners.pill else RubyTheme.corners.shape(ctx.radius)
    Box(
        Modifier
            .weight(weight)
            .fillMaxHeight()
            .clip(shape)
            // 1 dp lip under the key, as on the keyboard. / Klavyedeki gibi tuşun altında 1 dp kenar.
            .background(edge.copy(alpha = edge.alpha * ctx.keyAlpha))
            .padding(bottom = if (ctx.mini) 0.5.dp else 1.dp)
            .clip(shape)
            // Enter keeps its full colour so the main action stays obvious. / Giriş tam renkte kalır, ana eylem belli olsun.
            .background(if (kind == KeyKind.ENTER) bg else bg.copy(alpha = bg.alpha * ctx.keyAlpha))
            .then(if (ctx.borders && kind != KeyKind.ENTER) Modifier.border(1.dp, c.kenar, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(if (ctx.mini) 7.dp else 20.dp))
        } else if (label != null) {
            Text(
                label,
                style = TextStyle(
                    fontFamily = ctx.family,
                    fontSize = if (small) ctx.font * 0.7f else ctx.font,
                    fontWeight = FontWeight.Medium,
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
                style = TextStyle(fontFamily = ctx.family, fontSize = 9.sp, color = c.yazi2),
            )
        }
    }
}

/**
 * Strip as in Figma T5-5 (Konsept A): a tonal autocorrect chip, a neutral clipboard chip and the settings button.
 * Figma T5-5'teki şerit (Konsept A): tonlu otomatik düzeltme çipi, nötr pano çipi ve ayarlar düğmesi.
 */
@Composable
private fun SuggestionStrip(language: Language, family: FontFamily, pack: IconPack) {
    val c = RubyTheme.colors
    val word = if (language == Language.TR) "merhaba" else "hello"
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(start = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StripChip(IconPacks.icon(pack, RubyGlyph.CHECK), word, c.ton, c.tonUstu, family)
        StripChip(IconPacks.icon(pack, RubyGlyph.PASTE), stringResource(R.string.set_preview_clip_chip, 3), c.yuzey3, c.yazi, family)
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Icon(IconPacks.icon(pack, RubyGlyph.SETTINGS), null, tint = c.yazi, modifier = Modifier.size(24.dp))
        }
    }
    // Hairline under the strip, as on the keyboard. / Klavyedeki gibi şeridin altında ince çizgi.
    Box(Modifier.fillMaxWidth().height(1.dp).background(c.kenar))
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun StripChip(icon: ImageVector, text: String, bg: Color, fg: Color, family: FontFamily) {
    Row(
        Modifier
            .height(32.dp)
            .clip(RubyTheme.corners.pill)
            .background(bg)
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
        Text(text, style = TextStyle(fontFamily = family, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = fg), maxLines = 1)
    }
}
