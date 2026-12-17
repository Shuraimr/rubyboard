// The top strip, Concept A "context chips" (Figma 272:15259): no fixed icon row; the 2–4 actions that matter
// right now appear as labelled chips (idle: clipboard / edit; typing: word-width suggestions; a new clip: paste /
// pin / dismiss; a selection: cut / copy / all), every other tool sits behind the single "⋯" on the right.
// Landscape uses [compact]: Concept C, a 28 dp suggestions-only bar (Figma 275:20022).
// It only renders state and emits KeyAction; the IME controller owns every state change.
// Üst şerit, Konsept A "bağlam çipleri" (Figma 272:15259): sabit simge sırası yok; o an işe yarayan 2–4 eylem
// etiketli çip olarak görünür (boşta: pano / düzenle; yazarken: kelime genişliğinde öneriler; yeni kopya:
// yapıştır / sabitle / kapat; seçim: kes / kopyala / tümü), diğer her araç sağdaki tek "⋯"nin arkasındadır.
// Yatayda [compact]: Konsept C, yalnız öneri gösteren 28 dp çubuk (Figma 275:20022).
// Yalnızca durumu çizer ve KeyAction yayar; her durum değişikliği IME denetleyicisindedir.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.PanelIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.KeyboardState
import com.shurai.rubyboard.core.model.OneHandedMode
import com.shurai.rubyboard.core.model.Panel
import com.shurai.rubyboard.core.model.StripContent
import com.shurai.rubyboard.core.model.Suggestion

/** Height of the compact landscape bar (Concept C). / Kompakt yatay çubuğun yüksekliği (Konsept C). */
val CompactStripHeight: Dp = 28.dp

/**
 * @param clipCount number of clips in the history, shown on the "Clipboard · N" chip (0 hides the count).
 * @param compact landscape: a 28 dp suggestions-only bar; panel headers still use the full strip, since a
 *   panel needs its back / search row.
 * @param clipCount geçmişteki kopya sayısı, "Pano · N" çipinde (0 sayıyı gizler).
 * @param compact yatay: yalnız öneri gösteren 28 dp çubuk; panel başlıkları yine tam şeridi kullanır, çünkü
 *   panelin geri / arama satırına ihtiyacı var.
 */
@Composable
fun KeyboardStrip(
    state: KeyboardState,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
    clipCount: Int = 0,
    compact: Boolean = false,
) {
    val strip = state.strip
    // "⋯" swaps the context chips for every tool until the strip content changes (next keystroke, new clip).
    // "⋯", şerit içeriği değişene (sonraki tuş, yeni kopya) dek bağlam çiplerinin yerine tüm araçları koyar.
    var toolsOpen by remember(strip) { mutableStateOf(false) }
    val clipTracker = remember { NewClipTracker() }
    val newClip = clipTracker.update(strip, state.panel)
    val mode = stripMode(strip, state.hasSelection, toolsOpen && !compact)
    val animate = RubyTheme.animationsEnabled

    if (compact && mode != StripMode.HEADER) {
        CompactStrip(
            items = (strip as? StripContent.Suggestions)?.items.orEmpty(),
            onAction = onAction,
            modifier = modifier,
        )
        return
    }

    ProvideSurfaceAlpha(settings) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(StripHeight)
                .stripSurface(settings),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = mode to strip,
                contentKey = { (m, s) -> stripModeKey(m, s) },
                transitionSpec = {
                    if (animate) {
                        // M3 fade-through: the old chips fade out quickly, then the new ones fade in while growing
                        // from 92 %. Why not a slide: the contexts are unrelated, so nothing should travel.
                        // M3 solarak geçiş: eski çipler hızla solar, yenileri %92'den büyüyerek belirir. Neden
                        // kaydırma değil: bağlamlar ilgisizdir; hiçbir şey yol almamalı.
                        (
                            fadeIn(tween(210, delayMillis = MotionMs.FAST, easing = FastOutSlowInEasing)) +
                                scaleIn(tween(210, delayMillis = MotionMs.FAST, easing = FastOutSlowInEasing), initialScale = 0.92f)
                            ) togetherWith fadeOut(tween(MotionMs.FAST)) using SizeTransform(clip = false)
                    } else {
                        EnterTransition.None togetherWith ExitTransition.None
                    }
                },
                contentAlignment = Alignment.CenterStart,
                label = "strip",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) { (m, content) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(start = if (m == StripMode.HEADER || m == StripMode.TOOLS) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (m) {
                        StripMode.IDLE -> IdleChips(clipCount, settings, newClip, onAction)
                        StripMode.SUGGESTIONS -> SuggestionChips(
                            items = (content as? StripContent.Suggestions)?.items.orEmpty(),
                            onAction = onAction,
                        )
                        StripMode.OFFER -> OfferChips((content as? StripContent.ClipboardOffer)?.text.orEmpty(), onAction)
                        StripMode.SELECTION -> SelectionChips(onAction)
                        StripMode.TOOLS -> ToolsRow(settings, newClip, onAction)
                        StripMode.HEADER -> (content as? StripContent.PanelHeader)?.let { PanelHeaderRow(it.panel, onAction) }
                    }
                }
            }
            // The single way to every other tool; it stays in place so the thumb always finds it.
            // Diğer her araca tek yol; yeri sabit, başparmak hep bulur.
            if (mode != StripMode.HEADER) {
                StripIconButton(
                    icon = PanelIcons.MoreHoriz,
                    contentDescription = stringResource(if (toolsOpen) R.string.panel_strip_close_tools else R.string.panel_strip_all_tools),
                    onClick = { toolsOpen = !toolsOpen },
                    selected = toolsOpen,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Chip / Çip

/**
 * Figma "T5 · Şerit çipi" (270:15203): 32 dp pill, 10/12 dp side padding, 18 dp icon, 14 sp Medium label.
 * NEUTRAL yuzey3 + yazi, TONAL ton + tonUstu, OUTLINED 1 dp kenar line + yazi2.
 * Figma "T5 · Şerit çipi": 32 dp hap, 10/12 dp yan boşluk, 18 dp simge, 14 sp Medium etiket.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StripChip(
    label: String,
    style: ChipStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onLongClick: (() -> Unit)? = null,
    contentDescription: String? = null,
    maxWidth: Dp = 220.dp,
    code: Boolean = false,
) {
    val colors = RubyTheme.colors
    val fg = when (style) {
        ChipStyle.NEUTRAL -> colors.yazi
        ChipStyle.TONAL -> colors.tonUstu
        ChipStyle.OUTLINED -> colors.yazi2
    }
    val shape = RubyTheme.corners.pill
    Row(
        modifier = modifier
            .widthIn(max = maxWidth)
            .height(32.dp)
            .clip(shape)
            .then(
                when (style) {
                    ChipStyle.NEUTRAL -> Modifier.background(colors.yuzey3.asSurface())
                    ChipStyle.TONAL -> Modifier.background(colors.ton.asSurface())
                    ChipStyle.OUTLINED -> Modifier.border(1.dp, colors.kenar, shape)
                },
            )
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = fg),
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            // A one-time code is the point of its chip: grouped digits, bold, slightly spaced.
            // Tek kullanımlık kod çipinin özüdür: gruplu rakamlar, kalın, hafif aralıklı.
            style = if (code) MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp) else MaterialTheme.typography.labelLarge,
            fontWeight = if (code) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            softWrap = false,
            // Long words keep their start and end, which is what the eye checks.
            // Uzun kelimeler başını ve sonunu korur; göz onlara bakar.
            overflow = TextOverflow.MiddleEllipsis,
        )
    }
}

/** Chips that may outgrow a narrow screen scroll, with faded edges. / Dar ekranda taşan çipler kayar, kenarları solar. */
@Composable
private fun RowScope.ChipRow(content: @Composable RowScope.() -> Unit) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .weight(1f)
            .fadingEdges(scroll)
            .horizontalScroll(scroll),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

// ---------------------------------------------------------------- Idle / Boşta

/**
 * Idle chips: Clipboard · N and Edit. The design's "Shortcuts" chip is left out: there is no shortcuts
 * feature yet, and a chip must never lead nowhere.
 * Boşta çipleri: Pano · N ve Düzenle. Tasarımdaki "Kısayollar" çipi yok: henüz kısayol özelliği yok, bir çip
 * hiçbir yere çıkmamalı.
 */
@Composable
private fun RowScope.IdleChips(clipCount: Int, settings: KeyboardSettings, newClip: Boolean, onAction: (KeyAction) -> Unit) {
    val count = clipChipCount(clipCount, settings.clipboardHistory)
    val clipLabel = if (count != null) {
        stringResource(R.string.panel_chip_clipboard_count, count)
    } else {
        stringResource(R.string.panel_chip_clipboard)
    }
    ChipRow {
        StripChip(
            label = clipLabel,
            style = ChipStyle.NEUTRAL,
            icon = PanelIcons.ContentPaste,
            onClick = { onAction(KeyAction.OpenPanel(Panel.CLIPBOARD)) },
            contentDescription = if (newClip) stringResource(R.string.panel_toolbar_clipboard_new) else null,
        )
        StripChip(
            label = stringResource(R.string.panel_chip_edit),
            style = ChipStyle.NEUTRAL,
            icon = PanelIcons.TextFields,
            onClick = { onAction(KeyAction.OpenPanel(Panel.TEXT_EDIT)) },
        )
    }
}

// ---------------------------------------------------------------- Suggestions / Öneriler

@Composable
private fun RowScope.SuggestionChips(items: List<Suggestion>, onAction: (KeyAction) -> Unit) {
    // Long-press asks before forgetting: a mis-hold must not silently erase a learned word.
    // Any new suggestion list (next keystroke) cancels the question.
    // Uzun basma unutmadan önce sorar: yanlışlıkla basılı tutmak öğrenilen kelimeyi sessizce silmemeli.
    // Yeni öneri listesi (sonraki tuş) soruyu iptal eder.
    var forget by remember(items) { mutableStateOf<Suggestion?>(null) }
    val haptic = LocalHapticFeedback.current
    val animate = RubyTheme.animationsEnabled
    val ordered = remember(items) { suggestionChipOrder(items) }
    AnimatedContent(
        targetState = forget,
        contentKey = { it != null },
        transitionSpec = {
            if (animate) {
                fadeIn(tween(MotionMs.SHORT)) togetherWith fadeOut(tween(MotionMs.FAST))
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        contentAlignment = Alignment.CenterStart,
        label = "forget",
        modifier = Modifier.weight(1f).fillMaxHeight(),
    ) { candidate ->
        if (candidate != null) {
            ForgetConfirm(
                word = candidate.text,
                onCancel = { forget = null },
                onConfirm = {
                    forget = null
                    onAction(KeyAction.ForgetSuggestion(candidate))
                },
            )
        } else {
            Row(Modifier.fillMaxWidth().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                ChipRow {
                    ordered.forEach { s ->
                        StripChip(
                            label = if (s.isVerbatim) stringResource(R.string.panel_suggestion_verbatim, s.text) else s.text,
                            style = suggestionChipStyle(s),
                            // The check mark says "space will put this in". / Onay işareti "boşluk bunu yazacak" der.
                            icon = if (s.isAutoCorrect) PanelIcons.Check else null,
                            onClick = { onAction(KeyAction.PickSuggestion(s)) },
                            // Only learned words can be forgotten; the verbatim chip is what the user typed.
                            // Yalnız öğrenilen kelimeler unutulur; harfi harfine çip kullanıcının yazdığıdır.
                            onLongClick = if (s.isVerbatim) {
                                null
                            } else {
                                {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    forget = s
                                }
                            },
                            maxWidth = 200.dp,
                        )
                    }
                }
            }
        }
    }
}

/** Inline "Forget “word”?" with cancel / forget. / Satır içi "“kelime” unutulsun mu?" onayı. */
@Composable
private fun ForgetConfirm(word: String, onCancel: () -> Unit, onConfirm: () -> Unit) {
    val colors = RubyTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp).entrance(dy = 0.dp, dx = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.panel_suggestion_forget_question, word),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis,
            modifier = Modifier.weight(1f),
        )
        PillButton(stringResource(R.string.panel_clip_cancel), onCancel, filled = false, height = 32)
        PillButton(stringResource(R.string.panel_suggestion_forget), onConfirm, filled = true, height = 32)
    }
}

// ---------------------------------------------------------------- Clipboard offer / Pano önerisi

@Composable
private fun RowScope.OfferChips(text: String, onAction: (KeyAction) -> Unit) {
    val info = remember(text) { detectClip(text) }
    // A one-time code inside an SMS is offered on its own: that is what the user wants to paste.
    // SMS'teki tek kullanımlık kod tek başına önerilir: kullanıcının yapıştırmak istediği odur.
    val isCode = info.type == ClipType.CODE && info.value != null
    val pasteText = if (isCode) info.value else text
    val preview = remember(pasteText) { clipPreview(pasteText, maxLines = 1, maxChars = 60) }
    Row(
        // The chips slide in from the left each time a new clip is offered.
        // Her yeni kopya önerildiğinde çipler soldan kayarak gelir.
        modifier = Modifier.weight(1f).entrance(key = text, dx = (-16).dp, dy = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StripChip(
            label = if (isCode) otpDisplay(pasteText) else preview,
            style = ChipStyle.TONAL,
            icon = PanelIcons.ContentPaste,
            onClick = { onAction(KeyAction.PasteClip(pasteText)) },
            contentDescription = stringResource(R.string.panel_offer_paste, preview),
            code = isCode,
            modifier = Modifier.weight(1f, fill = false),
        )
        StripChip(
            label = stringResource(R.string.panel_chip_pin),
            style = ChipStyle.NEUTRAL,
            icon = PanelIcons.PushPin,
            onClick = { onAction(KeyAction.PinClipboardOffer) },
        )
        StripIconButton(
            icon = PanelIcons.Close,
            contentDescription = stringResource(R.string.panel_offer_dismiss),
            onClick = { onAction(KeyAction.DismissClipboardOffer) },
            size = 40.dp,
            iconSize = 20.dp,
            iconTint = RubyTheme.colors.yazi2,
        )
    }
}

// ---------------------------------------------------------------- Selection / Seçim

@Composable
private fun RowScope.SelectionChips(onAction: (KeyAction) -> Unit) {
    ChipRow {
        StripChip(stringResource(R.string.panel_chip_cut), ChipStyle.NEUTRAL, { onAction(KeyAction.Cut) }, icon = PanelIcons.ContentCut)
        StripChip(stringResource(R.string.panel_chip_copy), ChipStyle.NEUTRAL, { onAction(KeyAction.Copy) }, icon = PanelIcons.ContentCopy)
        StripChip(stringResource(R.string.panel_chip_select_all), ChipStyle.NEUTRAL, { onAction(KeyAction.SelectAll) }, icon = PanelIcons.SelectAll)
    }
}

// ---------------------------------------------------------------- All tools / Tüm araçlar

/**
 * Behind "⋯": every tool as an icon button in one scrolling row, in place of the chips. Why a row and not a
 * tray: the design gives no tray for Concept A, and a row keeps the keys where they are.
 * "⋯"nin arkası: her araç, çiplerin yerinde tek kayan satırda simge düğmesi. Neden tepsi değil satır: Konsept A
 * için tasarımda tepsi yok; satır tuşları yerinde tutar.
 */
@Composable
private fun RowScope.ToolsRow(settings: KeyboardSettings, newClip: Boolean, onAction: (KeyAction) -> Unit) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .weight(1f)
            .fadingEdges(scroll)
            .horizontalScroll(scroll),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StripIconButton(PanelIcons.Mood, stringResource(R.string.panel_toolbar_emoji), { onAction(KeyAction.OpenPanel(Panel.EMOJI)) })
        StripIconButton(
            PanelIcons.ContentPaste,
            stringResource(if (newClip) R.string.panel_toolbar_clipboard_new else R.string.panel_toolbar_clipboard),
            { onAction(KeyAction.OpenPanel(Panel.CLIPBOARD)) },
            badge = newClip,
        )
        StripIconButton(PanelIcons.TextFields, stringResource(R.string.panel_toolbar_text_edit), { onAction(KeyAction.OpenPanel(Panel.TEXT_EDIT)) })
        val oneHanded = settings.oneHanded != OneHandedMode.OFF
        StripIconButton(
            PanelIcons.OneHanded,
            stringResource(R.string.panel_toolbar_one_handed),
            { onAction(KeyAction.SetOneHanded(if (oneHanded) OneHandedMode.OFF else OneHandedMode.RIGHT)) },
            selected = oneHanded,
        )
        if (settings.languages.size > 1) {
            StripIconButton(PanelIcons.Language, stringResource(R.string.panel_toolbar_languages), { onAction(KeyAction.OpenPanel(Panel.LANGUAGES)) })
        }
        StripIconButton(PanelIcons.Undo, stringResource(R.string.panel_toolbar_undo), { onAction(KeyAction.Undo) })
        StripIconButton(PanelIcons.Redo, stringResource(R.string.panel_toolbar_redo), { onAction(KeyAction.Redo) })
        StripIconButton(PanelIcons.Settings, stringResource(R.string.panel_toolbar_settings), { onAction(KeyAction.OpenSettings) })
        StripIconButton(PanelIcons.KeyboardArrowDown, stringResource(R.string.panel_toolbar_hide_keyboard), { onAction(KeyAction.HideKeyboard) })
    }
}

// ---------------------------------------------------------------- Compact (landscape) / Kompakt (yatay)

/**
 * Concept C bar for landscape (Figma 275:20022): 28 dp, suggestions only, centred. The autocorrect word is a
 * 24 dp tonal pill, ranked words plain, the verbatim word dimmed. Nothing else: in landscape every dp of height
 * goes to the app (a game), and tools stay reachable in portrait and settings.
 * Yatay için Konsept C çubuğu: 28 dp, yalnız öneri, ortalı. Düzeltme kelimesi 24 dp tonlu hap, sıralı kelimeler
 * düz, harfi harfine kelime soluk. Başka bir şey yok: yatayda her dp yükseklik uygulamaya (oyuna) gider.
 */
@Composable
private fun CompactStrip(items: List<Suggestion>, onAction: (KeyAction) -> Unit, modifier: Modifier = Modifier) {
    val ordered = remember(items) { suggestionChipOrder(items) }
    val scroll = rememberScrollState()
    Box(
        modifier = modifier.fillMaxWidth().height(CompactStripHeight),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fadingEdges(scroll).horizontalScroll(scroll),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ordered.forEach { s -> CompactWordCell(s) { onAction(KeyAction.PickSuggestion(s)) } }
        }
    }
}

@Composable
private fun CompactWordCell(s: Suggestion, onClick: () -> Unit) {
    val colors = RubyTheme.colors
    val kind = compactWord(s)
    val fg = when (kind) {
        CompactWord.AUTOCORRECT -> colors.tonUstu
        CompactWord.PLAIN -> colors.yazi
        CompactWord.VERBATIM -> colors.yazi2
    }
    Box(
        modifier = Modifier
            .height(24.dp)
            .widthIn(max = 200.dp)
            .clip(RubyTheme.corners.pill)
            .then(if (kind == CompactWord.AUTOCORRECT) Modifier.background(colors.ton.asSurface()) else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = fg),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = if (kind == CompactWord.AUTOCORRECT) 12.dp else 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = s.text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (kind == CompactWord.AUTOCORRECT) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.MiddleEllipsis,
        )
    }
}

// ---------------------------------------------------------------- Panel header / Panel başlığı

@Composable
private fun PanelHeaderRow(panel: Panel, onAction: (KeyAction) -> Unit) {
    if (panel == Panel.EMOJI) {
        EmojiSearchField(onAction)
        return
    }
    var confirmClear by remember(panel) { mutableStateOf(false) }
    val animate = RubyTheme.animationsEnabled
    AnimatedContent(
        targetState = confirmClear,
        transitionSpec = {
            if (animate) {
                fadeIn(tween(MotionMs.SHORT)) togetherWith fadeOut(tween(MotionMs.FAST))
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        label = "clearConfirm",
        modifier = Modifier.fillMaxWidth(),
    ) { confirming ->
        if (confirming) {
            ClearConfirmRow(
                onCancel = { confirmClear = false },
                onConfirm = {
                    confirmClear = false
                    onAction(KeyAction.ClearClipboard)
                },
            )
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                StripIconButton(PanelIcons.ArrowBack, stringResource(R.string.panel_back), { onAction(KeyAction.ClosePanel) })
                Text(
                    text = stringResource(panelTitle(panel)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = RubyTheme.colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 4.dp).weight(1f),
                )
                when (panel) {
                    Panel.CLIPBOARD -> StripIconButton(
                        PanelIcons.DeleteSweep,
                        stringResource(R.string.panel_clip_clear_all),
                        { confirmClear = true },
                    )
                    Panel.TEXT_EDIT -> StripIconButton(
                        PanelIcons.Redo,
                        stringResource(R.string.panel_toolbar_redo),
                        { onAction(KeyAction.Redo) },
                    )
                    else -> Unit
                }
                StripIconButton(PanelIcons.Keyboard, stringResource(R.string.panel_back), { onAction(KeyAction.ClosePanel) })
            }
        }
    }
}

private fun panelTitle(panel: Panel): Int = when (panel) {
    Panel.EMOJI -> R.string.panel_title_emoji
    Panel.CLIPBOARD -> R.string.panel_title_clipboard
    Panel.TEXT_EDIT -> R.string.panel_title_text_edit
    Panel.LANGUAGES -> R.string.panel_title_languages
}

/**
 * Inline confirm instead of a dialog: IME windows cannot host normal dialogs.
 * İletişim kutusu yerine satır içi onay: IME pencereleri normal iletişim kutusu açamaz.
 */
@Composable
private fun ClearConfirmRow(onCancel: () -> Unit, onConfirm: () -> Unit) {
    val colors = RubyTheme.colors
    Row(
        Modifier.fillMaxWidth().height(StripHeight).padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.panel_clip_clear_confirm),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.yazi,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        PillButton(stringResource(R.string.panel_clip_cancel), onCancel, filled = false)
        PillButton(stringResource(R.string.panel_clip_clear_yes), onConfirm, filled = true)
    }
}

@Composable
internal fun PillButton(
    label: String,
    onClick: () -> Unit,
    filled: Boolean,
    modifier: Modifier = Modifier,
    height: Int = 36,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = modifier
            .height(height.dp)
            .clip(RubyTheme.corners.pill)
            .background(if (filled) colors.vurgu else colors.yuzey3.asSurface())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = if (filled) colors.vurguUstu else colors.yazi),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (filled) colors.vurguUstu else colors.yazi,
            maxLines = 1,
        )
    }
}

/** Figma K21: the strip of the emoji panel is a search pill. / Emoji panelinin şeridi bir arama hapı. */
@Composable
private fun EmojiSearchField(onAction: (KeyAction) -> Unit) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .height(40.dp)
            .clip(RubyTheme.corners.pill)
            .background(colors.yuzey3.asSurface())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.yazi),
                role = Role.Button,
            ) {
                onAction(KeyAction.StartEmojiSearch)
            }
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(PanelIcons.Search, contentDescription = null, tint = colors.yazi2, modifier = Modifier.size(24.dp))
        Text(
            text = stringResource(R.string.panel_emoji_search),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.yazi2,
        )
    }
}

// ---------------------------------------------------------------- Previews / Önizlemeler

private val previewSuggestions = StripContent.Suggestions(
    listOf(Suggestion("merhaba", isAutoCorrect = true), Suggestion("merh", isVerbatim = true), Suggestion("merhabalar")),
)

@Preview(widthDp = 412)
@Composable
private fun StripIdlePreview() = PanelPreviewFrame {
    KeyboardStrip(KeyboardState(), KeyboardSettings(), {}, clipCount = 3)
}

@Preview(widthDp = 412)
@Composable
private fun StripIdleLightPreview() = PanelPreviewFrame(dark = false) {
    KeyboardStrip(KeyboardState(), KeyboardSettings(), {}, clipCount = 3)
}

@Preview(widthDp = 412)
@Composable
private fun StripSuggestionsPreview() = PanelPreviewFrame {
    KeyboardStrip(KeyboardState(strip = previewSuggestions), KeyboardSettings(), {})
}

@Preview(widthDp = 412)
@Composable
private fun StripSuggestionsLightPreview() = PanelPreviewFrame(dark = false) {
    KeyboardStrip(KeyboardState(strip = previewSuggestions), KeyboardSettings(), {})
}

@Preview(widthDp = 412)
@Composable
private fun StripOfferPreview() = PanelPreviewFrame {
    KeyboardStrip(KeyboardState(strip = StripContent.ClipboardOffer("Toplantı 15:30'da")), KeyboardSettings(), {})
}

@Preview(widthDp = 412)
@Composable
private fun StripOfferCodePreview() = PanelPreviewFrame {
    KeyboardStrip(
        KeyboardState(strip = StripContent.ClipboardOffer("Doğrulama kodunuz 482913. Kimseyle paylaşmayın.")),
        KeyboardSettings(background = KeyboardBackground.IMAGE, keyOpacityPercent = 70),
        {},
    )
}

@Preview(widthDp = 412)
@Composable
private fun StripSelectionPreview() = PanelPreviewFrame(dark = false) {
    KeyboardStrip(KeyboardState(hasSelection = true), KeyboardSettings(), {})
}

@Preview(widthDp = 915)
@Composable
private fun StripCompactPreview() = PanelPreviewFrame {
    KeyboardStrip(KeyboardState(strip = previewSuggestions), KeyboardSettings(), {}, compact = true)
}

@Preview(widthDp = 412)
@Composable
private fun StripHeaderPreview() = PanelPreviewFrame(dark = false) {
    KeyboardStrip(KeyboardState(strip = StripContent.PanelHeader(Panel.CLIPBOARD)), KeyboardSettings(), {})
}
