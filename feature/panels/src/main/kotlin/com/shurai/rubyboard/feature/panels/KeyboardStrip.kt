// The 48 dp top strip (Figma Şerit 229:1415): toolbar, suggestions, incognito, clipboard offer, panel header.
// It only renders state.strip and emits KeyAction; the IME controller owns every state change.
// Its own bar: yuzey2 one tonal step above the keys with a hairline below (translucent over an image).
// 48 dp üst şerit (Figma Şerit 229:1415): araç çubuğu, öneriler, gizli mod, pano önerisi, panel başlığı.
// Yalnızca state.strip'i çizer ve KeyAction yayar; her durum değişikliği IME denetleyicisindedir.
// Kendi çubuğu: tuşlardan bir ton yukarıda yuzey2, altta ince çizgi (resimde yarı saydam).
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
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

@Composable
fun KeyboardStrip(
    state: KeyboardState,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strip = state.strip
    // The chevron swaps suggestions for the toolbar until the strip content changes (next keystroke).
    // Ok düğmesi, şerit içeriği değişene (sonraki tuş) dek önerilerin yerine araç çubuğunu koyar.
    var toolsOpen by remember(strip) { mutableStateOf(false) }
    val clipTracker = remember { NewClipTracker() }
    val newClip = clipTracker.update(strip, state.panel)
    val animate = RubyTheme.animationsEnabled

    ProvideSurfaceAlpha(settings) {
        AnimatedContent(
            targetState = if (toolsOpen) StripContent.Toolbar else strip,
            contentKey = { stripKey(it) },
            transitionSpec = {
                if (animate) {
                    // New content rises 1/8 of the strip (6 dp) while the old one leaves upwards.
                    // Yeni içerik şeridin 1/8'i (6 dp) yükselir, eskisi yukarı çıkar.
                    (
                        fadeIn(tween(MotionMs.SHORT, delayMillis = 40, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(MotionMs.SHORT, easing = FastOutSlowInEasing)) { it / 8 }
                        ) togetherWith (
                        fadeOut(tween(MotionMs.FAST)) +
                            slideOutVertically(tween(MotionMs.SHORT, easing = FastOutSlowInEasing)) { -it / 8 }
                        ) using SizeTransform(clip = false)
                } else {
                    EnterTransition.None togetherWith ExitTransition.None
                }
            },
            contentAlignment = Alignment.CenterStart,
            label = "strip",
            modifier = modifier
                .fillMaxWidth()
                .height(StripHeight)
                .stripSurface(settings)
                .padding(horizontal = 4.dp),
        ) { content ->
            Row(Modifier.fillMaxWidth().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                when (content) {
                    StripContent.Toolbar -> Toolbar(
                        state = state,
                        settings = settings,
                        onAction = onAction,
                        fromSuggestions = toolsOpen,
                        newClip = newClip,
                        onCloseTools = { toolsOpen = false },
                    )
                    is StripContent.Suggestions -> SuggestionsRow(
                        state = state,
                        items = content.items,
                        onAction = onAction,
                        onOpenTools = { toolsOpen = true },
                    )
                    is StripContent.ClipboardOffer -> ClipboardOfferRow(
                        state = state,
                        text = content.text,
                        onAction = onAction,
                        onOpenTools = { toolsOpen = true },
                    )
                    is StripContent.PanelHeader -> PanelHeaderRow(content.panel, onAction)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Shared pieces / Ortak parçalar

/** Chevron that opens the tools over suggestions / offer. / Öneri / pano üstünde araçları açan ok. */
@Composable
private fun ExpandToolsButton(onOpenTools: () -> Unit) {
    StripIconButton(
        icon = PanelIcons.ChevronRight,
        contentDescription = stringResource(R.string.panel_toolbar_show),
        onClick = onOpenTools,
    )
}

@Composable
private fun MicButton(onAction: (KeyAction) -> Unit) {
    StripIconButton(
        icon = PanelIcons.Mic,
        contentDescription = stringResource(R.string.panel_toolbar_voice),
        onClick = { onAction(KeyAction.Voice) },
    )
}

/**
 * Tonal "Gizli" badge: incognito must be obvious at a glance, not just a tinted icon.
 * Tonlu "Gizli" rozeti: gizli mod bir bakışta belli olmalı, yalnız renkli bir simge değil.
 */
@Composable
private fun IncognitoBadge(onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    val colors = RubyTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .height(30.dp)
            .pressScale(pressed, 0.95f)
            .clip(RubyTheme.corners.pill)
            .background(colors.ton.asSurface())
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(start = 8.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(PanelIcons.Incognito, contentDescription = null, tint = colors.tonUstu, modifier = Modifier.size(18.dp))
        Text(
            text = stringResource(R.string.panel_incognito_badge),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.tonUstu,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------- Toolbar / Araç çubuğu

@Composable
private fun RowScope.Toolbar(
    state: KeyboardState,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    fromSuggestions: Boolean,
    newClip: Boolean,
    onCloseTools: () -> Unit,
) {
    // Left chevron: back to suggestions when they were swapped out; otherwise it collapses (hides) the keyboard.
    // Sol ok: öneriler kaldırıldıysa onlara döner; değilse klavyeyi daraltır (gizler).
    if (fromSuggestions) {
        StripIconButton(PanelIcons.ChevronLeft, stringResource(R.string.panel_toolbar_hide), onCloseTools)
    } else {
        StripIconButton(
            PanelIcons.KeyboardArrowDown,
            stringResource(R.string.panel_toolbar_hide_keyboard),
            { onAction(KeyAction.HideKeyboard) },
        )
    }
    // Scrolls when the screen is narrow; the edges fade so nothing looks cut off.
    // Ekran darsa kayar; kenarlar solar, hiçbir şey kesik görünmez.
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .weight(1f)
            .fadingEdges(scroll)
            .horizontalScroll(scroll),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StripIconButton(
            PanelIcons.Mood,
            stringResource(R.string.panel_toolbar_emoji),
            { onAction(KeyAction.OpenPanel(Panel.EMOJI)) },
        )
        StripIconButton(
            PanelIcons.ContentPaste,
            stringResource(if (newClip) R.string.panel_toolbar_clipboard_new else R.string.panel_toolbar_clipboard),
            { onAction(KeyAction.OpenPanel(Panel.CLIPBOARD)) },
            badge = newClip,
        )
        StripIconButton(
            PanelIcons.TextFields,
            stringResource(R.string.panel_toolbar_text_edit),
            { onAction(KeyAction.OpenPanel(Panel.TEXT_EDIT)) },
        )
        val oneHanded = settings.oneHanded != OneHandedMode.OFF
        StripIconButton(
            PanelIcons.OneHanded,
            stringResource(R.string.panel_toolbar_one_handed),
            { onAction(KeyAction.SetOneHanded(if (oneHanded) OneHandedMode.OFF else OneHandedMode.RIGHT)) },
            selected = oneHanded,
        )
        if (settings.languages.size > 1) {
            StripIconButton(
                PanelIcons.Language,
                stringResource(R.string.panel_toolbar_languages),
                { onAction(KeyAction.OpenPanel(Panel.LANGUAGES)) },
            )
        }
        if (state.incognito) {
            IncognitoBadge(
                onClick = { onAction(KeyAction.ToggleIncognito) },
                contentDescription = stringResource(R.string.panel_toolbar_incognito_on),
            )
        } else {
            StripIconButton(
                PanelIcons.Incognito,
                stringResource(R.string.panel_toolbar_incognito_off),
                { onAction(KeyAction.ToggleIncognito) },
            )
        }
        StripIconButton(
            PanelIcons.Settings,
            stringResource(R.string.panel_toolbar_settings),
            { onAction(KeyAction.OpenSettings) },
        )
        StripIconButton(PanelIcons.Undo, stringResource(R.string.panel_toolbar_undo), { onAction(KeyAction.Undo) })
        StripIconButton(PanelIcons.Redo, stringResource(R.string.panel_toolbar_redo), { onAction(KeyAction.Redo) })
    }
    MicButton(onAction)
}

// ---------------------------------------------------------------- Suggestions / Öneriler

/**
 * Display order of the three cells: best (index 0) in the middle. / Üç hücrenin sırası: en iyisi ortada.
 */
internal fun <T> centreFirst(items: List<T>): List<T?> = listOf(items.getOrNull(1), items.getOrNull(0), items.getOrNull(2))

@Composable
private fun RowScope.SuggestionsRow(
    state: KeyboardState,
    items: List<Suggestion>,
    onAction: (KeyAction) -> Unit,
    onOpenTools: () -> Unit,
) {
    // Long-press asks before forgetting: a mis-hold must not silently erase a learned word.
    // Any new suggestion list (next keystroke) cancels the question.
    // Uzun basma unutmadan önce sorar: yanlışlıkla basılı tutmak öğrenilen kelimeyi sessizce silmemeli.
    // Yeni öneri listesi (sonraki tuş) soruyu iptal eder.
    var forget by remember(items) { mutableStateOf<Suggestion?>(null) }
    val animate = RubyTheme.animationsEnabled

    ExpandToolsButton(onOpenTools)
    if (state.incognito) {
        IncognitoBadge(onClick = onOpenTools, contentDescription = stringResource(R.string.panel_toolbar_incognito_on))
    }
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
        contentAlignment = Alignment.Center,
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
                centreFirst(items).forEachIndexed { i, s ->
                    if (i > 0) CellDivider()
                    SuggestionCell(
                        suggestion = s,
                        primary = i == 1,
                        onPick = { onAction(KeyAction.PickSuggestion(it)) },
                        onLongPress = { forget = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    MicButton(onAction)
}

@Composable
private fun CellDivider() {
    // Light outline-variant rule: separates the words without boxing them. / Hafif ayraç: kelimeleri kutulamadan ayırır.
    Box(Modifier.width(1.dp).height(24.dp).background(RubyTheme.colors.kenar))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SuggestionCell(
    suggestion: Suggestion?,
    primary: Boolean,
    onPick: (Suggestion) -> Unit,
    onLongPress: (Suggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressFill by animateColorAsState(
        targetValue = colors.yazi.copy(alpha = if (pressed) 0.14f else 0f),
        animationSpec = fadeSpec(MotionMs.FAST),
        label = "cellPress",
    )
    val animate = RubyTheme.animationsEnabled
    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .clip(RubyTheme.corners.shape(12.dp))
            .background(pressFill)
            .then(
                if (suggestion == null) {
                    Modifier
                } else {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = { onPick(suggestion) },
                        // Only learned words can be forgotten; the verbatim cell is what the user typed.
                        // Yalnız öğrenilen kelimeler unutulur; harfi harfine hücre kullanıcının yazdığıdır.
                        onLongClick = if (suggestion.isVerbatim) {
                            null
                        } else {
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPress(suggestion)
                            }
                        },
                    )
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Words crossfade in place: the cell keeps its size, so nothing jumps while typing.
        // Kelimeler yerinde çapraz geçer: hücre boyutu sabit, yazarken hiçbir şey zıplamaz.
        AnimatedContent(
            targetState = suggestion,
            contentKey = { it?.text to it?.isVerbatim },
            transitionSpec = {
                if (animate) {
                    fadeIn(tween(120, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(80)) using null
                } else {
                    EnterTransition.None togetherWith ExitTransition.None using null
                }
            },
            contentAlignment = Alignment.Center,
            label = "suggestion",
        ) { s ->
            if (s != null) SuggestionLabel(s, primary)
        }
    }
}

/**
 * The word; an autocorrect word sits in a tonal pill that grows in when the word becomes the correction.
 * The pill's padding is always there, so the text never shifts when it appears.
 * Kelime; otomatik düzeltme kelimesi, düzeltme olduğunda büyüyerek beliren tonlu bir hapın içindedir.
 * Hapın iç boşluğu hep vardır; belirdiğinde yazı kaymaz.
 */
@Composable
private fun SuggestionLabel(s: Suggestion, primary: Boolean) {
    val colors = RubyTheme.colors
    val auto = s.isAutoCorrect
    val pill by animateFloatAsState(if (auto) 1f else 0f, moveSpec(), label = "autoPill")
    val textColor by animateColorAsState(if (auto) colors.tonUstu else colors.yazi, fadeSpec(), label = "autoText")
    val pillColor = colors.ton.asSurface()
    val shape = RubyTheme.corners.pill
    val label = if (s.isVerbatim) stringResource(R.string.panel_suggestion_verbatim, s.text) else s.text
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
        fontWeight = if (primary || auto) FontWeight.SemiBold else FontWeight.Normal,
        color = textColor,
        maxLines = 1,
        softWrap = false,
        // Long words keep their start and end ("merhaba…ımız"), which is what the eye checks.
        // Uzun kelimeler başını ve sonunu korur; göz onlara bakar.
        overflow = TextOverflow.MiddleEllipsis,
        modifier = Modifier
            .drawBehind {
                if (pill > 0.001f) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val s2 = 0.85f + 0.15f * pill
                    scale(s2) { drawOutline(outline, pillColor.copy(alpha = pillColor.alpha * pill.coerceIn(0f, 1f))) }
                }
            }
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Inline "Forget “word”?" with cancel / forget. / Satır içi "“kelime” unutulsun mu?" onayı. */
@Composable
private fun ForgetConfirm(word: String, onCancel: () -> Unit, onConfirm: () -> Unit) {
    val colors = RubyTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 2.dp).entrance(dy = 0.dp, dx = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
private fun RowScope.ClipboardOfferRow(
    state: KeyboardState,
    text: String,
    onAction: (KeyAction) -> Unit,
    onOpenTools: () -> Unit,
) {
    val colors = RubyTheme.colors
    val info = remember(text) { detectClip(text) }
    // A one-time code inside an SMS is offered on its own: that is what the user wants to paste.
    // SMS'teki tek kullanımlık kod tek başına önerilir: kullanıcının yapıştırmak istediği odur.
    val isCode = info.type == ClipType.CODE
    val pasteText = if (isCode && info.value != null) info.value else text
    val preview = remember(pasteText) { clipPreview(pasteText, maxLines = 1, maxChars = 60) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pasteLabel = stringResource(R.string.panel_offer_paste, preview)

    ExpandToolsButton(onOpenTools)
    if (state.incognito) {
        IncognitoBadge(onClick = onOpenTools, contentDescription = stringResource(R.string.panel_toolbar_incognito_on))
    }
    Row(
        // The chip slides in from the chevron side each time a new clip is offered.
        // Her yeni kopya önerildiğinde hap ok tarafından kayarak gelir.
        modifier = Modifier.weight(1f).entrance(key = text, dx = (-16).dp, dy = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .padding(start = 4.dp)
                .weight(1f, fill = false)
                .widthIn(max = 280.dp)
                .height(36.dp)
                .pressScale(pressed, 0.97f)
                .clip(RubyTheme.corners.pill)
                .background(colors.yuzey3.asSurface())
                .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                    onAction(KeyAction.PasteClip(pasteText))
                }
                .semantics { contentDescription = pasteLabel }
                .padding(start = 10.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = clipTypeIcon(info.type) ?: PanelIcons.ShortText,
                contentDescription = null,
                tint = colors.vurgu,
                modifier = Modifier.size(18.dp),
            )
            if (isCode) {
                // The digits are the point: grouped, bold, on a tonal highlight.
                // Önemli olan rakamlar: gruplu, kalın, tonlu vurgu üstünde.
                Text(
                    text = otpDisplay(pasteText),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, letterSpacing = 1.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.tonUstu,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RubyTheme.corners.shape(6.dp))
                        .background(colors.ton.asSurface())
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            } else {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.Medium,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = if (info.type == ClipType.LINK) TextOverflow.MiddleEllipsis else TextOverflow.Ellipsis,
                )
            }
        }
        StripIconButton(
            icon = PanelIcons.Close,
            contentDescription = stringResource(R.string.panel_offer_dismiss),
            onClick = { onAction(KeyAction.DismissClipboardOffer) },
            iconSize = 20.dp,
        )
    }
    MicButton(onAction)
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
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .height(height.dp)
            .pressScale(pressed, 0.95f)
            .clip(RubyTheme.corners.pill)
            .background(if (filled) colors.vurgu else colors.yuzey3.asSurface())
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = if (filled) colors.vurguUstu else colors.yazi,
            maxLines = 1,
        )
    }
}

/** Figma K21: the strip of the emoji panel is a search pill. / Emoji panelinin şeridi bir arama hapı. */
@Composable
private fun EmojiSearchField(onAction: (KeyAction) -> Unit) {
    val colors = RubyTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .height(40.dp)
            .pressScale(pressed, 0.98f)
            .clip(RubyTheme.corners.pill)
            .background(colors.yuzey3.asSurface())
            .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                onAction(KeyAction.StartEmojiSearch)
            }
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(PanelIcons.Search, contentDescription = null, tint = colors.yazi2, modifier = Modifier.size(20.dp))
        Text(
            text = stringResource(R.string.panel_emoji_search),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = colors.yazi2,
        )
    }
}

// ---------------------------------------------------------------- Previews / Önizlemeler

private val previewSuggestions = StripContent.Suggestions(
    listOf(Suggestion("merhaba"), Suggestion("merh", isVerbatim = true), Suggestion("merhabalarımızdanmışsınız")),
)

@Preview(widthDp = 390)
@Composable
private fun StripToolbarPreview() = PanelPreviewFrame {
    KeyboardStrip(KeyboardState(), KeyboardSettings(), {})
}

@Preview(widthDp = 390)
@Composable
private fun StripToolbarIncognitoPreview() = PanelPreviewFrame(dark = false) {
    KeyboardStrip(KeyboardState(incognito = true), KeyboardSettings(), {})
}

@Preview(widthDp = 390)
@Composable
private fun StripSuggestionsPreview() = PanelPreviewFrame {
    KeyboardStrip(KeyboardState(strip = previewSuggestions), KeyboardSettings(), {})
}

@Preview(widthDp = 390)
@Composable
private fun StripAutoCorrectPreview() = PanelPreviewFrame {
    val s = StripContent.Suggestions(
        listOf(Suggestion("merhaba", isAutoCorrect = true), Suggestion("mrehaba", isVerbatim = true), Suggestion("merhabalar")),
    )
    KeyboardStrip(KeyboardState(strip = s), KeyboardSettings(), {})
}

@Preview(widthDp = 390)
@Composable
private fun StripIncognitoPreview() = PanelPreviewFrame {
    KeyboardStrip(KeyboardState(strip = previewSuggestions, incognito = true), KeyboardSettings(), {})
}

@Preview(widthDp = 390)
@Composable
private fun StripOfferPreview() = PanelPreviewFrame {
    KeyboardStrip(KeyboardState(strip = StripContent.ClipboardOffer("Toplantı 15:30'da")), KeyboardSettings(), {})
}

@Preview(widthDp = 390)
@Composable
private fun StripOfferCodePreview() = PanelPreviewFrame {
    KeyboardStrip(
        KeyboardState(strip = StripContent.ClipboardOffer("Doğrulama kodunuz 482913. Kimseyle paylaşmayın.")),
        KeyboardSettings(background = KeyboardBackground.IMAGE, keyOpacityPercent = 70),
        {},
    )
}

@Preview(widthDp = 390)
@Composable
private fun StripHeaderPreview() = PanelPreviewFrame(dark = false) {
    KeyboardStrip(KeyboardState(strip = StripContent.PanelHeader(Panel.CLIPBOARD)), KeyboardSettings(), {})
}
