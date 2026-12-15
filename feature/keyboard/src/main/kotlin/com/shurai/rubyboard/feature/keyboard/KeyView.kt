// A single key (Figma "Tuş" 227:37), drawn in one drawWithCache block. Press state is read only while
// drawing, so a touch redraws this key without recomposing anything.
// Tek tuş (Figma "Tuş" 227:37), tek drawWithCache bloğunda çizilir. Basılı durum yalnız çizerken okunur;
// dokunuş hiçbir şeyi yeniden oluşturmadan bu tuşu yeniden çizer.
package com.shurai.rubyboard.feature.keyboard

import android.content.res.Resources
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.KeyboardIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyColors
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.EnterKind
import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.ShiftState
import com.shurai.rubyboard.feature.keyboard.layout.KeyDef
import com.shurai.rubyboard.feature.keyboard.layout.KeyKind
import com.shurai.rubyboard.feature.keyboard.layout.KeyStyle
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.min

/** Localised labels, resolved once per composition. / Yerelleştirilmiş etiketler, kompozisyonda bir kez. */
// Data class: equal texts compare equal, so keys skip recomposition when nothing changed.
// Veri sınıfı: aynı metinler eşit sayılır, hiçbir şey değişmeyince tuşlar yeniden oluşturulmaz.
@Immutable
internal data class KeyTexts(
    val shift: String,
    val shiftOn: String,
    val capsLock: String,
    val delete: String,
    val enter: String,
    val search: String,
    val send: String,
    val go: String,
    val next: String,
    val previous: String,
    val done: String,
    val space: String,
    val symbols: String,
    val moreSymbols: String,
    val letters: String,
    val emoji: String,
    val language: String,
    val cursor: String,
    val languageTr: String,
    val languageEn: String,
    val resources: Resources,
)

@Composable
internal fun rememberKeyTexts(): KeyTexts = KeyTexts(
    shift = stringResource(R.string.kb_key_shift),
    shiftOn = stringResource(R.string.kb_key_shift_on),
    capsLock = stringResource(R.string.kb_key_caps_lock),
    delete = stringResource(R.string.kb_key_delete),
    enter = stringResource(R.string.kb_key_enter),
    search = stringResource(R.string.kb_key_search),
    send = stringResource(R.string.kb_key_send),
    go = stringResource(R.string.kb_key_go),
    next = stringResource(R.string.kb_key_next),
    previous = stringResource(R.string.kb_key_previous),
    done = stringResource(R.string.kb_key_done),
    space = stringResource(R.string.kb_key_space),
    symbols = stringResource(R.string.kb_key_symbols),
    moreSymbols = stringResource(R.string.kb_key_more_symbols),
    letters = stringResource(R.string.kb_key_letters),
    emoji = stringResource(R.string.kb_key_emoji),
    language = stringResource(R.string.kb_key_language),
    cursor = stringResource(R.string.kb_cursor),
    languageTr = stringResource(R.string.kb_lang_tr),
    languageEn = stringResource(R.string.kb_lang_en),
    resources = LocalContext.current.resources,
)

internal fun enterIcon(kind: EnterKind): ImageVector = when (kind) {
    EnterKind.NEW_LINE -> KeyboardIcons.KeyboardReturn
    EnterKind.SEARCH -> KeyboardIcons.Search
    EnterKind.SEND -> KeyboardIcons.Send
    EnterKind.GO, EnterKind.NEXT -> KeyboardIcons.ArrowForward
    EnterKind.PREVIOUS -> KeyboardIcons.ArrowBack
    EnterKind.DONE -> KeyboardIcons.Done
}

private fun enterDescription(kind: EnterKind, t: KeyTexts): String = when (kind) {
    EnterKind.NEW_LINE -> t.enter
    EnterKind.SEARCH -> t.search
    EnterKind.SEND -> t.send
    EnterKind.GO -> t.go
    EnterKind.NEXT -> t.next
    EnterKind.PREVIOUS -> t.previous
    EnterKind.DONE -> t.done
}

/**
 * Function keys (shift, delete, ?123, emoji…) sit one tonal step from the letter keys, toward the outline token:
 * lighter in dark themes, darker in light ones, so the two groups separate without a new colour.
 * İşlev tuşları (shift, sil, ?123, emoji…) harf tuşlarından anahat token'ına doğru bir ton adım uzaktadır: koyu
 * temada açık, açık temada koyu; böylece iki grup yeni renk eklemeden ayrışır.
 */
internal const val FUNCTION_TONE_STEP = 0.55f

internal fun functionKeyColor(colors: RubyColors): Color = lerp(colors.yuzey3, colors.kenar, FUNCTION_TONE_STEP)

/**
 * The 1 dp lip under each key gives depth without a shadow: the darkest token in dark themes, the outline in light.
 * Her tuşun altındaki 1 dp kenar gölgesiz derinlik verir: koyu temada en koyu token, açık temada anahat.
 */
internal fun keyEdgeColor(colors: RubyColors, dark: Boolean): Color = if (dark) colors.zemin else colors.kenar

internal val KEY_EDGE = 1.dp

/**
 * Share of the font size used to centre a label optically: the cap height for capitals, digits and symbols, a
 * little less for single lower-case letters, whose ink sits between x-height and cap height.
 * Etiketi gözle ortalamak için yazı boyunun payı: büyük harf, rakam ve sembolde büyük harf yüksekliği, tek küçük
 * harfte biraz az, çünkü mürekkebi x-yüksekliği ile büyük harf yüksekliği arasındadır.
 */
internal fun opticalBand(label: String): Float =
    if (label.length == 1 && label[0].isLowerCase()) 0.62f else 0.72f

/** Press scale (≈0.96) and the most a wide key may shrink. / Basış ölçeği (≈0,96) ve geniş tuşun en çok küçülmesi. */
private const val PRESS_SCALE = 0.04f
private val MAX_PRESS_SHRINK = 4.dp

@Composable
internal fun KeyView(
    key: KeyDef,
    index: Int,
    pressed: State<Boolean>,
    overlay: OverlayState,
    shift: ShiftState,
    enterKind: EnterKind,
    page: KeyPage,
    language: Language,
    keyBorders: Boolean,
    texts: KeyTexts,
    fontFamily: FontFamily,
    labelScale: Float,
    surfaceAlpha: Float,
    animate: Boolean,
    onA11yClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val dark = RubyTheme.isDark
    val measurer = rememberTextMeasurer(cacheSize = 4)

    val icon: ImageVector? = when (key.kind) {
        KeyKind.SHIFT -> when (shift) {
            ShiftState.OFF -> KeyboardIcons.ShiftOutline
            ShiftState.ONCE -> KeyboardIcons.ShiftFilled
            ShiftState.CAPS_LOCK -> KeyboardIcons.CapsLock
        }
        KeyKind.DELETE -> KeyboardIcons.Backspace
        KeyKind.ENTER -> enterIcon(enterKind)
        KeyKind.EMOJI -> KeyboardIcons.Mood
        KeyKind.LANGUAGE -> KeyboardIcons.Language
        KeyKind.SPACE -> if (key.style == KeyStyle.FUNCTION) KeyboardIcons.SpaceBar else null
        else -> null
    }
    val painter = icon?.let { rememberVectorPainter(it) }

    // Icon crossfade/morph (shift states, enter kind). A new Animatable per icon starts at 0 in the very
    // frame the icon changes, so the new icon never flashes at full strength first.
    // Simge geçişi (shift durumları, giriş türü). Her simgeye yeni Animatable, simgenin değiştiği karede 0'dan
    // başlar; yeni simge önce tam görünüp sönmez.
    val lastIcon = remember { arrayOfNulls<ImageVector>(1).also { it[0] = icon } }
    val previousIcon = remember(icon) { lastIcon[0].takeIf { it != icon } }
    SideEffect { lastIcon[0] = icon }
    val previousPainter = previousIcon?.let { rememberVectorPainter(it) }
    val iconMorph = remember(icon) { Animatable(if (animate && previousIcon != null) 0f else 1f) }
    LaunchedEffect(iconMorph) {
        if (iconMorph.value < 1f) iconMorph.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
    }

    val isSpaceBar = key.kind == KeyKind.SPACE && key.style == KeyStyle.SPACE
    val chevronLeft = if (isSpaceBar) rememberVectorPainter(KeyboardIcons.ChevronLeft) else null
    val chevronRight = if (isSpaceBar) rememberVectorPainter(KeyboardIcons.ChevronRight) else null

    val label = when {
        isSpaceBar && page == KeyPage.LETTERS ->
            if (language == Language.TR) texts.languageTr else texts.languageEn
        isSpaceBar -> ""
        else -> key.label
    }
    val description = when (key.kind) {
        KeyKind.CHAR -> key.label
        KeyKind.SHIFT -> when (shift) {
            ShiftState.OFF -> texts.shift
            ShiftState.ONCE -> texts.shiftOn
            ShiftState.CAPS_LOCK -> texts.capsLock
        }
        KeyKind.DELETE -> texts.delete
        KeyKind.ENTER -> enterDescription(enterKind, texts)
        KeyKind.SPACE -> if (label.isEmpty()) texts.space else "${texts.space}, $label"
        KeyKind.SYMBOLS -> texts.symbols
        KeyKind.SYMBOLS_2 -> texts.moreSymbols
        KeyKind.LETTERS -> texts.letters
        KeyKind.EMOJI -> texts.emoji
        KeyKind.LANGUAGE -> texts.language
    }

    // Colours: letters on yuzey3, function keys one neutral tonal step away, enter and one-shot shift in the
    // accent container (ton), caps lock in the full accent. A press always lands on the accent container (or the
    // accent for keys already on it). Over a background image the key surfaces take the user's opacity; text and
    // icons stay solid.
    // Renkler: harfler yuzey3'te, işlev tuşları bir nötr ton adım ötede, giriş ve tek seferlik shift vurgu
    // kabında (ton), Caps Lock tam vurguda. Basış hep vurgu kabına (zaten oradaysa vurguya) düşer. Resim arka
    // planında tuş yüzeyleri kullanıcının opaklığını alır; yazı ve simgeler tam kalır.
    val capsActive = key.kind == KeyKind.SHIFT && shift == ShiftState.CAPS_LOCK
    val shiftOnce = key.kind == KeyKind.SHIFT && shift == ShiftState.ONCE
    val bgTarget: Color
    val fgTarget: Color
    val bgPressed: Color
    val fgPressed: Color
    when {
        capsActive -> { bgTarget = colors.vurgu; fgTarget = colors.vurguUstu; bgPressed = colors.ton; fgPressed = colors.tonUstu }
        shiftOnce -> { bgTarget = colors.ton; fgTarget = colors.tonUstu; bgPressed = colors.vurgu; fgPressed = colors.vurguUstu }
        key.style == KeyStyle.LETTER -> { bgTarget = colors.yuzey3; fgTarget = colors.yazi; bgPressed = colors.ton; fgPressed = colors.tonUstu }
        key.style == KeyStyle.FUNCTION -> { bgTarget = functionKeyColor(colors); fgTarget = colors.yazi; bgPressed = colors.ton; fgPressed = colors.tonUstu }
        key.style == KeyStyle.ENTER -> { bgTarget = colors.ton; fgTarget = colors.tonUstu; bgPressed = colors.vurgu; fgPressed = colors.vurguUstu }
        else -> { bgTarget = colors.yuzey3; fgTarget = colors.yazi2; bgPressed = colors.ton; fgPressed = colors.tonUstu }
    }
    // Only shift changes its resting colours at runtime (caps lock), so only it animates them.
    // Dinlenme rengini çalışırken yalnız shift değiştirir (Caps Lock); yalnız o canlandırır.
    val colorSpec: AnimationSpec<Color> = if (animate) tween(180) else snap()
    val bgState: State<Color>? = if (key.kind == KeyKind.SHIFT) animateColorAsState(bgTarget, colorSpec, label = "shiftBg") else null
    val fgState: State<Color>? = if (key.kind == KeyKind.SHIFT) animateColorAsState(fgTarget, colorSpec, label = "shiftFg") else null
    val hintColor = colors.yazi2
    val border = colors.kenar
    val edge = keyEdgeColor(colors, dark)
    val showBorder = keyBorders
    val ton = colors.ton
    val tonUstu = colors.tonUstu
    val vurgu = colors.vurgu
    val vurguUstu = colors.vurguUstu

    // Press motion: colour comes on with the touch (same frame), fades out on release; the scale dips
    // with a stiff spring and springs back softly. Only this key's layer/draw updates per frame.
    // Basış hareketi: renk dokunuşla aynı karede gelir, bırakınca söner; ölçek sert yayla iner, yumuşak yayla
    // döner. Karede yalnız bu tuşun katmanı/çizimi güncellenir.
    val press = remember { Animatable(0f) }
    LaunchedEffect(pressed, animate) {
        snapshotFlow { pressed.value }.collectLatest { down ->
            when {
                !animate -> press.snapTo(if (down) 1f else 0f)
                down -> press.animateTo(1f, spring(dampingRatio = 1f, stiffness = 3800f))
                else -> press.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 700f))
            }
        }
    }

    // Space cursor-slide / delete-swipe look fades in and out. / Boşluk imleci / silme kaydırması görünümü süzülür.
    val hasMode = isSpaceBar || key.kind == KeyKind.DELETE
    val mode: Animatable<Float, AnimationVector1D>? = if (hasMode) remember { Animatable(0f) } else null
    if (mode != null) {
        LaunchedEffect(index, animate, isSpaceBar) {
            snapshotFlow {
                if (isSpaceBar) overlay.cursorKey.intValue == index else overlay.deleteKey.intValue == index
            }.collectLatest { on ->
                val target = if (on) 1f else 0f
                if (animate) mode.animateTo(target, tween(if (on) 140 else 120)) else mode.snapTo(target)
            }
        }
    }

    val labelStyle = remember(key.style, label, fontFamily, labelScale) {
        val (size: Float, weight: FontWeight) = when {
            key.style == KeyStyle.SPACE -> SPACE_LABEL_SP to FontWeight.Medium
            key.style == KeyStyle.FUNCTION -> FUNCTION_LABEL_SP to FontWeight.Medium
            label.length > 2 -> FUNCTION_LABEL_SP to FontWeight.Medium
            // Medium reads crisper than Normal at key size without looking bold. / Medium, Normal'dan net, kalın değil.
            else -> LETTER_LABEL_SP to FontWeight.Medium
        }
        TextStyle(fontFamily = fontFamily, fontSize = (size * labelScale).sp, fontWeight = weight)
    }
    // Hints follow the scale only half-way so they stay small. / İpuçları ölçeği yarı izler, küçük kalır.
    val hintScale = 1f + (labelScale - 1f) / 2f
    val hintStyle = remember(fontFamily, hintScale) {
        TextStyle(fontFamily = fontFamily, fontSize = (HINT_LABEL_SP * hintScale).sp, fontWeight = FontWeight.Medium)
    }
    val cursorStyle = remember(fontFamily, labelScale) {
        TextStyle(fontFamily = fontFamily, fontSize = (SPACE_LABEL_SP * labelScale).sp, fontWeight = FontWeight.Medium)
    }

    Spacer(
        Modifier
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick { onA11yClick(); true }
            }
            .graphicsLayer {
                val p = press.value
                val w = size.width
                val shrinkX = if (w > 0f) min(PRESS_SCALE, MAX_PRESS_SHRINK.toPx() / w) else PRESS_SCALE
                scaleX = 1f - shrinkX * p
                scaleY = 1f - PRESS_SCALE * p
            }
            .drawWithCache {
                val radius = if (key.style == KeyStyle.ENTER) {
                    min(size.width, size.height) / 2f * corners.scale
                } else {
                    corners.dp(9.dp).toPx()
                }
                val cornerRadius = CornerRadius(radius)
                // Body above, 1 dp lip below; content is centred on the body. The lip is the full shape minus the
                // body, so translucent keys over an image do not double up their alpha.
                // Gövde üstte, 1 dp kenar altta; içerik gövdeye ortalanır. Kenar, tam şekilden gövde çıkarılarak
                // bulunur; resim üstündeki yarı saydam tuşlarda opaklık iki kat olmaz.
                val edgePx = KEY_EDGE.toPx()
                val bodySize = Size(size.width, (size.height - edgePx).coerceAtLeast(0f))
                val bodyH = bodySize.height
                val edgePath = Path().apply {
                    val full = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), cornerRadius)) }
                    val body = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, bodySize), cornerRadius)) }
                    op(full, body, PathOperation.Difference)
                }
                val labelLayout = if (label.isNotEmpty()) measurer.measure(label, labelStyle) else null
                val hintLayout = key.hint?.let { measurer.measure(it, hintStyle) }
                val cursorLayout = if (isSpaceBar) measurer.measure(texts.cursor, cursorStyle) else null
                val iconSize = (24.dp * hintScale).toPx()
                val chevronSize = 20.dp.toPx()
                val hintInset = 3.5.dp.toPx()
                val labelShift = if (key.hint != null) 1.5.dp.toPx() else 0f
                val chevronTravel = 6.dp.toPx()
                val stroke = Stroke(width = 1.dp.toPx())
                fun surface(c: Color) = c.copy(alpha = c.alpha * surfaceAlpha)
                val bgPressedS = surface(bgPressed)
                val tonS = surface(ton)
                val vurguS = surface(vurgu)
                val borderS = surface(border)
                val edgeS = surface(edge)
                val labelTop = labelLayout?.let { l ->
                    // Optical centring: the ink band (cap height, or less for lower case) is centred, not the line box.
                    // Gözle ortalama: satır kutusu değil mürekkep bandı (büyük harf yüksekliği ya da küçükte daha az) ortalanır.
                    val band = labelStyle.fontSize.toPx() * opticalBand(label)
                    bodyH / 2f + band / 2f - l.firstBaseline + labelShift
                }
                onDrawBehind {
                    val bg = surface(bgState?.value ?: bgTarget)
                    val fg = fgState?.value ?: fgTarget
                    // Touch-down shows at once; release fades with the spring. / Basış hemen, bırakış yayla söner.
                    val p = if (pressed.value) 1f else press.value.coerceIn(0f, 1f)
                    val m = mode?.value?.coerceIn(0f, 1f) ?: 0f
                    val modeBg = if (key.kind == KeyKind.DELETE) vurguS else tonS
                    val modeFg = if (key.kind == KeyKind.DELETE) vurguUstu else tonUstu
                    val background = lerp(lerp(bg, bgPressedS, p), modeBg, m)
                    val content = lerp(lerp(fg, fgPressed, p), modeFg, m)
                    val filter = ColorFilter.tint(content)
                    drawPath(edgePath, edgeS)
                    drawRoundRect(background, size = bodySize, cornerRadius = cornerRadius)
                    if (showBorder) drawRoundRect(borderS, cornerRadius = cornerRadius, style = stroke)

                    val normalAlpha = if (isSpaceBar) 1f - m else 1f
                    if (isSpaceBar && m > 0f && cursorLayout != null && chevronLeft != null && chevronRight != null) {
                        // "‹ Cursor ›" while sliding the space bar (Figma K10); chevrons slide out from the centre.
                        // Boşlukta kaydırırken "‹ İmleç ›" (Figma K10); oklar ortadan dışa kayar.
                        val cy = (bodyH - chevronSize) / 2f
                        val side = 10.dp.toPx() + chevronTravel * (1f - m)
                        translate(side, cy) { with(chevronLeft) { draw(Size(chevronSize, chevronSize), alpha = m, colorFilter = filter) } }
                        translate(size.width - side - chevronSize, cy) {
                            with(chevronRight) { draw(Size(chevronSize, chevronSize), alpha = m, colorFilter = filter) }
                        }
                        drawText(
                            cursorLayout,
                            color = content,
                            alpha = m,
                            topLeft = Offset(
                                (size.width - cursorLayout.size.width) / 2f,
                                (bodyH - cursorLayout.size.height) / 2f,
                            ),
                        )
                    }
                    if (normalAlpha <= 0f) return@onDrawBehind
                    if (painter != null) {
                        val k = iconMorph.value
                        val cx = size.width / 2f
                        val cy = bodyH / 2f
                        if (previousPainter != null && k < 1f) {
                            // Old icon shrinks away while the new one grows in. / Eski simge küçülerek, yenisi büyüyerek.
                            val s = 1f - 0.2f * k
                            withTransform({ scale(s, s, Offset(cx, cy)) }) {
                                translate(cx - iconSize / 2f, cy - iconSize / 2f) {
                                    with(previousPainter) { draw(Size(iconSize, iconSize), alpha = 1f - k, colorFilter = filter) }
                                }
                            }
                        }
                        val s = 0.8f + 0.2f * k
                        withTransform({ scale(s, s, Offset(cx, cy)) }) {
                            translate(cx - iconSize / 2f, cy - iconSize / 2f) {
                                with(painter) { draw(Size(iconSize, iconSize), alpha = k * normalAlpha, colorFilter = filter) }
                            }
                        }
                    }
                    if (labelLayout != null) {
                        drawText(
                            labelLayout,
                            color = content,
                            alpha = normalAlpha,
                            topLeft = Offset((size.width - labelLayout.size.width) / 2f, labelTop ?: 0f),
                        )
                    }
                    if (hintLayout != null) {
                        drawText(
                            hintLayout,
                            color = lerp(hintColor, content, p),
                            topLeft = Offset(size.width - hintLayout.size.width - hintInset, hintInset),
                        )
                    }
                }
            },
    )
}
