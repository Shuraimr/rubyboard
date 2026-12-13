// Emoji panel (Figma K21): scrolling grid with section headers (recents first) and a bottom bar with
// ABC, category tabs and delete. Long-press on a skin-tone emoji opens the tone picker in place.
// Emoji paneli (Figma K21): bölüm başlıklı kaydırılan ızgara (önce son kullanılanlar) ve altta ABC,
// kategori sekmeleri ve silme. Ten rengi alan emojiye uzun basınca ton seçici yerinde açılır.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.PanelIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.KeyAction
import kotlinx.coroutines.launch

/** Bottom-bar tabs; smileys and people share one tab like Gboard. / Alt çubuk sekmeleri; yüzler ve insanlar tek sekme. */
private enum class EmojiTab(val icon: () -> ImageVector, val label: Int, val categories: List<EmojiCategory>) {
    RECENT({ PanelIcons.Recent }, R.string.panel_emoji_cat_recent, emptyList()),
    SMILEYS({ PanelIcons.Mood }, R.string.panel_emoji_cat_smileys, listOf(EmojiCategory.SMILEYS, EmojiCategory.PEOPLE)),
    ANIMALS({ PanelIcons.Pets }, R.string.panel_emoji_cat_animals, listOf(EmojiCategory.ANIMALS)),
    FOOD({ PanelIcons.Restaurant }, R.string.panel_emoji_cat_food, listOf(EmojiCategory.FOOD)),
    TRAVEL({ PanelIcons.DirectionsCar }, R.string.panel_emoji_cat_travel, listOf(EmojiCategory.TRAVEL)),
    ACTIVITIES({ PanelIcons.EmojiEvents }, R.string.panel_emoji_cat_activities, listOf(EmojiCategory.ACTIVITIES)),
    OBJECTS({ PanelIcons.Lightbulb }, R.string.panel_emoji_cat_objects, listOf(EmojiCategory.OBJECTS)),
    SYMBOLS({ PanelIcons.Tag }, R.string.panel_emoji_cat_symbols, listOf(EmojiCategory.SYMBOLS)),
    FLAGS({ PanelIcons.Flag }, R.string.panel_emoji_cat_flags, listOf(EmojiCategory.FLAGS)),
}

private fun categoryLabel(c: EmojiCategory): Int = when (c) {
    EmojiCategory.SMILEYS -> R.string.panel_emoji_cat_smileys
    EmojiCategory.PEOPLE -> R.string.panel_emoji_cat_people
    EmojiCategory.ANIMALS -> R.string.panel_emoji_cat_animals
    EmojiCategory.FOOD -> R.string.panel_emoji_cat_food
    EmojiCategory.TRAVEL -> R.string.panel_emoji_cat_travel
    EmojiCategory.ACTIVITIES -> R.string.panel_emoji_cat_activities
    EmojiCategory.OBJECTS -> R.string.panel_emoji_cat_objects
    EmojiCategory.SYMBOLS -> R.string.panel_emoji_cat_symbols
    EmojiCategory.FLAGS -> R.string.panel_emoji_cat_flags
}

/** Flat grid model: section headers span the row. / Düz ızgara modeli: bölüm başlıkları satırı kaplar. */
private sealed interface GridCell {
    data class Header(val label: Int, val tab: EmojiTab) : GridCell
    data class Emoji(val text: String, val entry: EmojiEntry?) : GridCell
}

private data class TonePicker(val entry: EmojiEntry, val bounds: Rect)

@Composable
fun EmojiPanel(
    recents: List<String>,
    skinTone: String?,
    onAction: (KeyAction) -> Unit,
    onSkinTone: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val act by rememberUpdatedState(onAction)
    val tone by rememberUpdatedState(onSkinTone)
    val index by rememberEmojiIndex()
    // The search strip has no tone parameter; it reads the last tone the panel showed.
    // Arama şeridinin ton parametresi yok; panelin son gösterdiği tonu okur.
    SideEffect { EmojiRepository.skinTone = skinTone }

    val cells = remember(index, recents) { buildCells(index, recents) }
    val tabStarts = remember(cells) {
        buildMap {
            cells.forEachIndexed { i, c -> if (c is GridCell.Header && c.tab !in this) put(c.tab, i) }
        }
    }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val currentTab by remember(tabStarts) {
        derivedStateOf {
            val first = gridState.firstVisibleItemIndex
            tabStarts.entries.filter { it.value <= first }.maxByOrNull { it.value }?.key ?: EmojiTab.RECENT
        }
    }
    var picker by remember { mutableStateOf<TonePicker?>(null) }
    var panelCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Column(modifier.fillMaxWidth().background(colors.yuzey1)) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .onGloballyPositioned { panelCoords = it },
        ) {
            if (index == null) {
                Text(
                    text = stringResource(R.string.panel_emoji_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.yazi2,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(44.dp),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    items(
                        count = cells.size,
                        key = { i -> cellKey(cells[i], i) },
                        span = { i -> if (cells[i] is GridCell.Header) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
                        contentType = { i -> if (cells[i] is GridCell.Header) 0 else 1 },
                    ) { i ->
                        when (val c = cells[i]) {
                            is GridCell.Header -> Text(
                                text = stringResource(c.label),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                fontWeight = FontWeight.Medium,
                                color = colors.yazi2,
                                modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 4.dp),
                            )
                            is GridCell.Emoji -> EmojiCell(
                                text = if (c.entry != null && c.text == c.entry.emoji) c.entry.withTone(skinTone) else c.text,
                                entry = c.entry,
                                onPick = { act(KeyAction.PickEmoji(it)) },
                                onLongPress = { entry, coords ->
                                    val root = panelCoords
                                    if (root != null && root.isAttached && coords.isAttached) {
                                        val topLeft = root.localPositionOf(coords, Offset.Zero)
                                        picker = TonePicker(
                                            entry,
                                            Rect(topLeft, Size(coords.size.width.toFloat(), coords.size.height.toFloat())),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }

            val target = picker
            if (target != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            picker = null
                        },
                )
            }
            ToneOverlay(
                target = target,
                skinTone = skinTone,
                onPick = { t, chosen ->
                    picker = null
                    tone(chosen)
                    act(KeyAction.PickEmoji(t.entry.withTone(chosen)))
                },
            )
        }
        EmojiBottomBar(
            current = currentTab,
            hasRecents = recents.isNotEmpty(),
            onTab = { tab -> tabStarts[tab]?.let { scope.launch { gridState.scrollToItem(it) } } },
            onAction = { act(it) },
        )
    }
}

private fun cellKey(c: GridCell, i: Int): Any = when (c) {
    is GridCell.Header -> "h${c.label}"
    is GridCell.Emoji -> if (i < 64) "r$i" else c.text
}

private fun buildCells(index: EmojiIndex?, recents: List<String>): List<GridCell> {
    if (index == null) return emptyList()
    val out = ArrayList<GridCell>(index.entries.size + 16)
    if (recents.isNotEmpty()) {
        out += GridCell.Header(R.string.panel_emoji_cat_recent, EmojiTab.RECENT)
        recents.take(32).forEach { out += GridCell.Emoji(it, index.find(it)) }
    }
    for (tab in EmojiTab.entries) {
        for (cat in tab.categories) {
            val list = index.byCategory[cat] ?: continue
            out += GridCell.Header(categoryLabel(cat), tab)
            list.forEach { out += GridCell.Emoji(it.emoji, it) }
        }
    }
    return out
}

/** Kept out of the Column so AnimatedVisibility is the unscoped one. / Column dışında: kapsamsız AnimatedVisibility. */
@Composable
private fun ToneOverlay(target: TonePicker?, skinTone: String?, onPick: (TonePicker, String?) -> Unit) {
    AnimatedVisibility(
        visible = target != null,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
    ) {
        val shown = remember { mutableStateOf<TonePicker?>(null) }
        if (target != null) shown.value = target
        shown.value?.let { t ->
            AnchoredOverlay(anchor = t.bounds, preferAbove = true) {
                SkinTonePicker(entry = t.entry, current = skinTone, onPick = { onPick(t, it) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmojiCell(
    text: String,
    entry: EmojiEntry?,
    onPick: (String) -> Unit,
    onLongPress: (EmojiEntry, LayoutCoordinates) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(
        modifier = Modifier
            .height(40.dp)
            .fillMaxWidth()
            .onGloballyPositioned { coords = it }
            .clip(RubyTheme.corners.shape(8.dp))
            .combinedClickable(
                role = Role.Button,
                onClick = { onPick(text) },
                onLongClick = if (entry?.supportsSkinTone == true) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        coords?.let { onLongPress(entry, it) }
                    }
                } else {
                    null
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, fontSize = 26.sp, maxLines = 1, color = RubyTheme.colors.yazi)
    }
}

@Composable
private fun SkinTonePicker(entry: EmojiEntry, current: String?, onPick: (String?) -> Unit) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .clip(RubyTheme.corners.shape(12.dp))
            .background(colors.ton)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        (listOf<String?>(null) + SKIN_TONES).forEach { t ->
            val selected = t == current
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RubyTheme.corners.shape(10.dp))
                    .background(if (selected) colors.vurgu else colors.ton)
                    .clickable(role = Role.Button) { onPick(t) },
                contentAlignment = Alignment.Center,
            ) {
                Text(entry.withTone(t), fontSize = 24.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun EmojiBottomBar(
    current: EmojiTab,
    hasRecents: Boolean,
    onTab: (EmojiTab) -> Unit,
    onAction: (KeyAction) -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(36.dp)
                .clip(RubyTheme.corners.shape(8.dp))
                .background(colors.ton)
                .clickable(role = Role.Button) { onAction(KeyAction.ClosePanel) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.panel_emoji_abc),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Medium,
                color = colors.tonUstu,
            )
        }
        EmojiTab.entries.forEach { tab ->
            if (tab == EmojiTab.RECENT && !hasRecents) return@forEach
            StripIconButton(
                icon = tab.icon(),
                contentDescription = stringResource(tab.label),
                onClick = { onTab(tab) },
                selected = tab == current,
                size = 32.dp,
                iconSize = 20.dp,
            )
        }
        val press by rememberUpdatedState { onAction(KeyAction.Backspace) }
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(36.dp)
                .clip(RubyTheme.corners.shape(8.dp))
                .background(colors.ton)
                .repeatingPress { press() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                PanelIcons.Backspace,
                contentDescription = stringResource(R.string.panel_emoji_backspace),
                tint = colors.tonUstu,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun EmojiPanelPreview() = PanelPreviewFrame {
    EmojiPanel(listOf("😂", "💛", "👍", "🙏", "😊", "🔥", "🎉", "😅"), null, {}, {}, Modifier.height(216.dp))
}
