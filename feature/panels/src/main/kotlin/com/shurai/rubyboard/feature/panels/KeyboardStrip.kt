// The 48 dp top strip (Figma Şerit 229:1415): toolbar, suggestions, incognito, clipboard offer, panel header.
// It only renders state.strip and emits KeyAction; the IME controller owns every state change.
// 48 dp üst şerit (Figma Şerit 229:1415): araç çubuğu, öneriler, gizli mod, pano önerisi, panel başlığı.
// Yalnızca state.strip'i çizer ve KeyAction yayar; her durum değişikliği IME denetleyicisindedir.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.PanelIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.KeyAction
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
    // The grid button swaps suggestions for the toolbar until the strip content changes (next keystroke).
    // Izgara düğmesi, şerit içeriği değişene (sonraki tuş) dek önerilerin yerine araç çubuğunu koyar.
    var toolsOpen by remember(strip) { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(StripHeight)
            .background(RubyTheme.colors.yuzey1)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = if (toolsOpen) StripContent.Toolbar else strip,
            contentKey = { it::class },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "strip",
            modifier = Modifier.weight(1f),
        ) { content ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (content) {
                    StripContent.Toolbar -> Toolbar(
                        state = state,
                        settings = settings,
                        onAction = onAction,
                        fromSuggestions = toolsOpen,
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

/** Left button: tonal incognito badge when incognito, otherwise the tools grid. / Sol düğme. */
@Composable
private fun LeadingButton(state: KeyboardState, onAction: (KeyAction) -> Unit, onOpenTools: () -> Unit) {
    if (state.incognito) {
        StripIconButton(
            icon = PanelIcons.Incognito,
            contentDescription = stringResource(R.string.panel_toolbar_incognito_on),
            onClick = { onAction(KeyAction.ToggleIncognito) },
            selected = true,
        )
    } else {
        StripIconButton(
            icon = PanelIcons.GridView,
            contentDescription = stringResource(R.string.panel_toolbar_show),
            onClick = onOpenTools,
        )
    }
}

@Composable
private fun MicButton(onAction: (KeyAction) -> Unit) {
    StripIconButton(
        icon = PanelIcons.Mic,
        contentDescription = stringResource(R.string.panel_toolbar_voice),
        onClick = { onAction(KeyAction.Voice) },
    )
}

// ---------------------------------------------------------------- Toolbar / Araç çubuğu

@Composable
private fun Toolbar(
    state: KeyboardState,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    fromSuggestions: Boolean,
    onCloseTools: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        when {
            fromSuggestions -> StripIconButton(
                icon = PanelIcons.GridView,
                contentDescription = stringResource(R.string.panel_toolbar_hide),
                onClick = onCloseTools,
                selected = true,
            )
            state.incognito -> StripIconButton(
                icon = PanelIcons.Incognito,
                contentDescription = stringResource(R.string.panel_toolbar_incognito_on),
                onClick = { onAction(KeyAction.ToggleIncognito) },
                selected = true,
            )
        }
        // Figma order first (clipboard, text edit, one-handed, settings), then FlorisBoard extras; scrolls
        // if the screen is narrow so nothing is ever cut.
        // Önce Figma sırası (pano, metin düzenleme, tek el, ayarlar), sonra FlorisBoard ekleri; ekran darsa
        // kayar, hiçbir şey kesilmez.
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StripIconButton(
                PanelIcons.ContentPaste,
                stringResource(R.string.panel_toolbar_clipboard),
                { onAction(KeyAction.OpenPanel(Panel.CLIPBOARD)) },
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
            if (!settings.showEmojiKey) {
                StripIconButton(
                    PanelIcons.Mood,
                    stringResource(R.string.panel_toolbar_emoji),
                    { onAction(KeyAction.OpenPanel(Panel.EMOJI)) },
                )
            }
            StripIconButton(PanelIcons.Undo, stringResource(R.string.panel_toolbar_undo), { onAction(KeyAction.Undo) })
            StripIconButton(PanelIcons.Redo, stringResource(R.string.panel_toolbar_redo), { onAction(KeyAction.Redo) })
            if (settings.languages.size > 1) {
                StripIconButton(
                    PanelIcons.Language,
                    stringResource(R.string.panel_toolbar_languages),
                    { onAction(KeyAction.OpenPanel(Panel.LANGUAGES)) },
                )
            }
            if (!state.incognito || fromSuggestions) {
                StripIconButton(
                    PanelIcons.Incognito,
                    stringResource(
                        if (state.incognito) R.string.panel_toolbar_incognito_on else R.string.panel_toolbar_incognito_off,
                    ),
                    { onAction(KeyAction.ToggleIncognito) },
                    selected = state.incognito,
                )
            }
            StripIconButton(
                PanelIcons.Settings,
                stringResource(R.string.panel_toolbar_settings),
                { onAction(KeyAction.OpenSettings) },
            )
        }
        MicButton(onAction)
    }
}

// ---------------------------------------------------------------- Suggestions / Öneriler

/**
 * Display order of the three cells: best (index 0) in the middle. / Üç hücrenin sırası: en iyisi ortada.
 */
internal fun <T> centreFirst(items: List<T>): List<T?> = listOf(items.getOrNull(1), items.getOrNull(0), items.getOrNull(2))

@Composable
private fun SuggestionsRow(
    state: KeyboardState,
    items: List<Suggestion>,
    onAction: (KeyAction) -> Unit,
    onOpenTools: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LeadingButton(state, onAction, onOpenTools)
        val cells = centreFirst(items)
        Row(Modifier.weight(1f).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            cells.forEachIndexed { i, s ->
                if (i > 0) Divider()
                SuggestionCell(
                    suggestion = s,
                    primary = i == 1,
                    onAction = onAction,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        MicButton(onAction)
    }
}

@Composable
private fun Divider() {
    Box(Modifier.width(1.dp).height(20.dp).background(RubyTheme.colors.kenar))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SuggestionCell(
    suggestion: Suggestion?,
    primary: Boolean,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(
                if (suggestion == null) {
                    Modifier
                } else {
                    Modifier.combinedClickable(
                        role = Role.Button,
                        onClick = { onAction(KeyAction.PickSuggestion(suggestion)) },
                        // Only learned words can be forgotten; the verbatim cell is what the user typed.
                        // Yalnız öğrenilen kelimeler unutulur; harfi harfine hücre kullanıcının yazdığıdır.
                        onLongClick = if (suggestion.isVerbatim) null else {
                            { onAction(KeyAction.ForgetSuggestion(suggestion)) }
                        },
                    )
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (suggestion != null) {
            val label = if (suggestion.isVerbatim) {
                stringResource(R.string.panel_suggestion_verbatim, suggestion.text)
            } else {
                suggestion.text
            }
            val auto = suggestion.isAutoCorrect
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                fontWeight = if (primary || auto) FontWeight.SemiBold else FontWeight.Normal,
                color = if (auto) colors.tonUstu else colors.yazi,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .then(
                        if (auto) {
                            Modifier.clip(RubyTheme.corners.pill).background(colors.ton)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }
}

// ---------------------------------------------------------------- Clipboard offer / Pano önerisi

@Composable
private fun ClipboardOfferRow(
    state: KeyboardState,
    text: String,
    onAction: (KeyAction) -> Unit,
    onOpenTools: () -> Unit,
) {
    val colors = RubyTheme.colors
    val info = remember(text) { detectClip(text) }
    // A one-time code inside an SMS is offered on its own: that is what the user wants to paste.
    // SMS'teki tek kullanımlık kod tek başına önerilir: kullanıcının yapıştırmak istediği odur.
    val pasteText = if (info.type == ClipType.CODE && info.value != null) info.value else text
    val preview = remember(pasteText) { clipPreview(pasteText, maxLines = 1, maxChars = 60) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LeadingButton(state, onAction, onOpenTools)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .padding(start = 4.dp)
                .weight(1f, fill = false)
                .widthIn(max = 280.dp)
                .height(36.dp)
                .clip(RubyTheme.corners.pill)
                .background(colors.yuzey3)
                .clickable(role = Role.Button) { onAction(KeyAction.PasteClip(pasteText)) }
                .padding(start = 12.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = clipTypeIcon(info.type) ?: PanelIcons.ContentPaste,
                contentDescription = null,
                tint = colors.yazi,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = preview,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Medium,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        StripIconButton(
            icon = PanelIcons.Close,
            contentDescription = stringResource(R.string.panel_offer_dismiss),
            onClick = { onAction(KeyAction.DismissClipboardOffer) },
            size = 40.dp,
            iconSize = 18.dp,
        )
        }
        MicButton(onAction)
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
    if (confirmClear) {
        ClearConfirmRow(
            onCancel = { confirmClear = false },
            onConfirm = {
                confirmClear = false
                onAction(KeyAction.ClearClipboard)
            },
        )
        return
    }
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
        Modifier.fillMaxWidth().padding(start = 12.dp),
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
internal fun PillButton(label: String, onClick: () -> Unit, filled: Boolean, modifier: Modifier = Modifier) {
    val colors = RubyTheme.colors
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RubyTheme.corners.pill)
            .background(if (filled) colors.vurgu else colors.yuzey3)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .height(40.dp)
            .clip(RubyTheme.corners.pill)
            .background(colors.yuzey3)
            .clickable(role = Role.Button) { onAction(KeyAction.StartEmojiSearch) }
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
    listOf(Suggestion("merhaba"), Suggestion("merh", isVerbatim = true), Suggestion("merhabalar")),
)

@Preview(widthDp = 390)
@Composable
private fun StripToolbarPreview() = PanelPreviewFrame {
    KeyboardStrip(KeyboardState(), KeyboardSettings(), {})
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
private fun StripHeaderPreview() = PanelPreviewFrame(dark = false) {
    KeyboardStrip(KeyboardState(strip = StripContent.PanelHeader(Panel.CLIPBOARD)), KeyboardSettings(), {})
}
