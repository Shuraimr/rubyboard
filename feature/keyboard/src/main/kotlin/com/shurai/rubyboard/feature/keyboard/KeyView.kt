// A single key (Figma "Tuş" 227:37), drawn in one drawWithCache block. Press state is read only while
// drawing, so a touch redraws this key without recomposing anything.
// Tek tuş (Figma "Tuş" 227:37), tek drawWithCache bloğunda çizilir. Basılı durum yalnız çizerken okunur;
// dokunuş hiçbir şeyi yeniden oluşturmadan bu tuşu yeniden çizer.
package com.shurai.rubyboard.feature.keyboard

import android.content.res.Resources
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.KeyboardIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.EnterKind
import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.ShiftState
import com.shurai.rubyboard.feature.keyboard.layout.KeyDef
import com.shurai.rubyboard.feature.keyboard.layout.KeyKind
import com.shurai.rubyboard.feature.keyboard.layout.KeyStyle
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
    onA11yClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val fontFamily = MaterialTheme.typography.bodyLarge.fontFamily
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

    // Colours by Figma variant; caps lock uses the active (vurgu) look.
    // Renkler Figma türüne göre; Caps Lock etkin (vurgu) görünümü kullanır.
    val capsActive = key.kind == KeyKind.SHIFT && shift == ShiftState.CAPS_LOCK
    val bg: Color
    val fg: Color
    val bgPressed: Color
    val fgPressed: Color
    when {
        capsActive -> { bg = colors.vurgu; fg = colors.vurguUstu; bgPressed = colors.ton; fgPressed = colors.tonUstu }
        key.style == KeyStyle.LETTER -> { bg = colors.yuzey3; fg = colors.yazi; bgPressed = colors.ton; fgPressed = colors.tonUstu }
        key.style == KeyStyle.FUNCTION -> { bg = colors.ton; fg = colors.tonUstu; bgPressed = colors.vurgu; fgPressed = colors.vurguUstu }
        key.style == KeyStyle.ENTER -> { bg = colors.vurgu; fg = colors.vurguUstu; bgPressed = colors.ton; fgPressed = colors.tonUstu }
        else -> { bg = colors.yuzey3; fg = colors.yazi2; bgPressed = colors.ton; fgPressed = colors.tonUstu }
    }
    val hintColor = colors.yazi2
    val border = colors.kenar
    val showBorder = keyBorders
    val ton = colors.ton
    val tonUstu = colors.tonUstu
    val vurgu = colors.vurgu
    val vurguUstu = colors.vurguUstu

    val labelStyle = remember(key.style, label, fontFamily) {
        val (size: TextUnit, weight: FontWeight) = when {
            key.style == KeyStyle.SPACE -> 13.sp to FontWeight.Medium
            key.style == KeyStyle.FUNCTION -> 15.sp to FontWeight.Medium
            label.length > 2 -> 15.sp to FontWeight.Medium
            else -> 21.sp to FontWeight.Normal
        }
        TextStyle(fontFamily = fontFamily, fontSize = size, fontWeight = weight)
    }
    val hintStyle = remember(fontFamily) { TextStyle(fontFamily = fontFamily, fontSize = 9.sp, fontWeight = FontWeight.Medium) }
    val cursorStyle = remember(fontFamily) { TextStyle(fontFamily = fontFamily, fontSize = 13.sp, fontWeight = FontWeight.Medium) }

    Spacer(
        Modifier
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick { onA11yClick(); true }
            }
            .drawWithCache {
                val radius = if (key.style == KeyStyle.ENTER) {
                    min(size.width, size.height) / 2f * corners.scale
                } else {
                    corners.dp(8.dp).toPx()
                }
                val cornerRadius = CornerRadius(radius)
                val labelLayout = if (label.isNotEmpty()) measurer.measure(label, labelStyle) else null
                val hintLayout = key.hint?.let { measurer.measure(it, hintStyle) }
                val cursorLayout = if (isSpaceBar) measurer.measure(texts.cursor, cursorStyle) else null
                val iconSize = 22.dp.toPx()
                val chevronSize = 18.dp.toPx()
                val hintInset = 3.dp.toPx()
                val labelShift = if (key.hint != null) 2.dp.toPx() else 0f
                val stroke = Stroke(width = 1.dp.toPx())
                val tintNormal = ColorFilter.tint(fg)
                val tintPressed = ColorFilter.tint(fgPressed)
                val tintActive = ColorFilter.tint(vurguUstu)
                val tintTon = ColorFilter.tint(tonUstu)
                onDrawBehind {
                    val isPressed = pressed.value
                    val cursorMode = isSpaceBar && overlay.cursorKey.intValue == index
                    val deleting = key.kind == KeyKind.DELETE && overlay.deleteKey.intValue == index
                    val background: Color
                    val content: Color
                    val filter: ColorFilter
                    when {
                        deleting -> { background = vurgu; content = vurguUstu; filter = tintActive }
                        cursorMode -> { background = ton; content = tonUstu; filter = tintTon }
                        isPressed -> { background = bgPressed; content = fgPressed; filter = tintPressed }
                        else -> { background = bg; content = fg; filter = tintNormal }
                    }
                    drawRoundRect(background, cornerRadius = cornerRadius)
                    if (showBorder) drawRoundRect(border, cornerRadius = cornerRadius, style = stroke)

                    if (cursorMode && cursorLayout != null && chevronLeft != null && chevronRight != null) {
                        // "‹ Cursor ›" while sliding the space bar (Figma K10).
                        // Boşlukta kaydırırken "‹ İmleç ›" (Figma K10).
                        val cy = (size.height - chevronSize) / 2f
                        val side = 10.dp.toPx()
                        translate(side, cy) { with(chevronLeft) { draw(Size(chevronSize, chevronSize), colorFilter = filter) } }
                        translate(size.width - side - chevronSize, cy) {
                            with(chevronRight) { draw(Size(chevronSize, chevronSize), colorFilter = filter) }
                        }
                        drawText(
                            cursorLayout,
                            color = content,
                            topLeft = Offset(
                                (size.width - cursorLayout.size.width) / 2f,
                                (size.height - cursorLayout.size.height) / 2f,
                            ),
                        )
                        return@onDrawBehind
                    }
                    if (painter != null) {
                        translate((size.width - iconSize) / 2f, (size.height - iconSize) / 2f) {
                            with(painter) { draw(Size(iconSize, iconSize), colorFilter = filter) }
                        }
                    }
                    if (labelLayout != null) {
                        drawText(
                            labelLayout,
                            color = content,
                            topLeft = Offset(
                                (size.width - labelLayout.size.width) / 2f,
                                (size.height - labelLayout.size.height) / 2f + labelShift,
                            ),
                        )
                    }
                    if (hintLayout != null) {
                        drawText(
                            hintLayout,
                            color = if (isPressed) content else hintColor,
                            topLeft = Offset(size.width - hintLayout.size.width - hintInset, hintInset),
                        )
                    }
                }
            },
    )
}
