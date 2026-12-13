// Emoji panel (Figma K21): scrolling grid with section headers (recents first) and a bottom bar with
// ABC, category tabs and delete. Long-press on a skin-tone emoji opens the tone picker in place.
// Emoji paneli (Figma K21): bölüm başlıklı kaydırılan ızgara (önce son kullanılanlar) ve altta ABC,
// kategori sekmeleri ve silme. Ten rengi alan emojiye uzun basınca ton seçici yerinde açılır.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.shurai.rubyboard.core.model.KeyboardSettings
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
    /** For surface opacity over an image background; null = opaque. / Resimli arka planda yüzey opaklığı. */
    settings: KeyboardSettings? = null,
) = ProvideSurfaceAlpha(settings) {
    EmojiPanelContent(recents, skinTone, onAction, onSkinTone, modifier)
}

@Composable
private fun EmojiPanelContent(
    recents: List<String>,
    skinTone: String?,
    onAction: (KeyAction) -> Unit,
    onSkinTone: (String?) -> Unit,
    modifier: Modifier,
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

    Column(modifier.fillMaxWidth().entrance()) {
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

/**
 * Tone picker that grows out of the long-pressed emoji (scale + fade from the anchor point).
 * Uzun basılan emojiden büyüyerek çıkan ton seçici (çapa noktasından ölçek + belirme).
 */
@Composable
private fun ToneOverlay(target: TonePicker?, skinTone: String?, onPick: (TonePicker, String?) -> Unit) {
    val overlay = rememberOverlay(target)
    overlay.shown?.let { t ->
        AnchoredOverlay(anchor = t.bounds, preferAbove = true, progress = overlay.progress) {
            SkinTonePicker(entry = t.entry, current = skinTone, onPick = { onPick(t, it) })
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
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val abcInteraction = remember { MutableInteractionSource() }
        val abcPressed by abcInteraction.collectIsPressedAsState()
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(36.dp)
                .pressScale(abcPressed)
                .clip(RubyTheme.corners.shape(8.dp))
                .background(colors.ton.asSurface())
                .clickable(interactionSource = abcInteraction, indication = null, role = Role.Button) {
                    onAction(KeyAction.ClosePanel)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.panel_emoji_abc),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Medium,
                color = colors.tonUstu,
            )
        }
        val tabs = remember(hasRecents) { EmojiTab.entries.filter { it != EmojiTab.RECENT || hasRecents } }
        CategoryTabs(tabs = tabs, current = current, onTab = onTab, modifier = Modifier.weight(1f))
        var backPressed by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(36.dp)
                .pressScale(backPressed)
                .clip(RubyTheme.corners.shape(8.dp))
                .background(colors.ton.asSurface())
                .repeatingPress(onPressedChange = { backPressed = it }) { onAction(KeyAction.Backspace) },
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

/**
 * Category tabs in equal slots with one tonal indicator that slides to the current tab (scrolling the
 * grid moves it too). The indicator position is read in the draw phase only.
 * Eşit yuvalarda kategori sekmeleri; tek tonlu gösterge geçerli sekmeye kayar (ızgarayı kaydırmak da
 * taşır). Gösterge konumu yalnız çizim aşamasında okunur.
 */
@Composable
private fun CategoryTabs(
    tabs: List<EmojiTab>,
    current: EmojiTab,
    onTab: (EmojiTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    var widthPx by remember { mutableIntStateOf(0) }
    val index = tabs.indexOf(current).coerceAtLeast(0)
    val pos by animateFloatAsState(index.toFloat(), moveSpec(Spring.StiffnessMedium), label = "tabIndicator")
    val indicatorW = 36.dp
    val indicatorWPx = with(LocalDensity.current) { indicatorW.toPx() }
    Box(modifier.height(48.dp).onSizeChanged { widthPx = it.width }, contentAlignment = Alignment.CenterStart) {
        if (widthPx > 0 && tabs.isNotEmpty()) {
            Box(
                Modifier
                    .graphicsLayer {
                        val slot = widthPx / tabs.size.toFloat()
                        translationX = pos * slot + (slot - indicatorWPx) / 2f
                    }
                    .size(width = indicatorW, height = 32.dp)
                    .clip(RubyTheme.corners.pill)
                    .background(colors.ton.asSurface()),
            )
        }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { tab ->
                val selected = tab == current
                val tint by animateColorAsState(if (selected) colors.tonUstu else colors.yazi2, fadeSpec(), label = "tabTint")
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(interactionSource = interaction, indication = null, role = Role.Tab) { onTab(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = tab.icon(),
                        contentDescription = stringResource(tab.label),
                        tint = tint,
                        modifier = Modifier.size(20.dp).pressScale(pressed, 0.88f),
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun EmojiPanelPreview() = PanelPreviewFrame {
    EmojiPanel(listOf("😂", "💛", "👍", "🙏", "😊", "🔥", "🎉", "😅"), null, {}, {}, Modifier.height(216.dp))
}
