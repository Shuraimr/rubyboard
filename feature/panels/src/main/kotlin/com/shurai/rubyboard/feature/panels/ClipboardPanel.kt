// Clipboard panel (Figma K23): a search pill and quick filters on top, pinned cards, then history newest
// first, two columns. Tap pastes; long-press or ⋯ opens the card menu (paste, pin, edit, delete); a sideways
// swipe deletes. Deleting is undoable for 5 s. Each card shows its type (link, e-mail, phone, code, text),
// age and a 3-line preview; sensitive clips are masked.
// Pano paneli (Figma K23): üstte arama hapı ve hızlı süzgeçler, sabitlenen kartlar, sonra en yeni önce geçmiş,
// iki sütun. Dokunmak yapıştırır; uzun basma ya da ⋯ kart menüsünü açar (yapıştır, sabitle, düzenle, sil);
// yana kaydırmak siler. Silme 5 sn geri alınabilir. Her kart türünü (bağlantı, e-posta, telefon, kod, metin),
// yaşını ve 3 satır önizlemeyi gösterir; hassas kopyalar maskelidir.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.PanelIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.ClipItem
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardSettings
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sign

private const val COLUMNS = 2

/** Uniform card height so the two-column grid stays tidy. / İki sütunlu ızgara düzgün kalsın diye sabit kart yüksekliği. */
private val CardHeight = 116.dp

/** How long a deleted clip can be brought back. / Silinen kopyanın geri alınabildiği süre. */
private const val UNDO_MS = 5_000L

/** Long-press menu target: the item and its card bounds in panel coordinates. / Uzun basma menüsü hedefi. */
private data class MenuTarget(val item: ClipItem, val bounds: Rect)

@Composable
fun ClipboardPanel(
    items: List<ClipItem>,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val act by rememberUpdatedState(onAction)
    // Relative times refresh every 30 s while the panel is open; no per-frame work.
    // Göreli zamanlar panel açıkken 30 sn'de bir yenilenir; kare başına iş yok.
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }
    var filter by remember { mutableStateOf(ClipFilter.ALL) }

    // Undoable delete: the card disappears at once, but DeleteClip is sent only after 5 s, when another clip is
    // deleted, or when the panel closes. Why in the panel: undo then needs no extra action or storage support.
    // Geri alınabilir silme: kart hemen kaybolur, DeleteClip ise 5 sn sonra, başka bir kopya silinince ya da panel
    // kapanınca gönderilir. Neden panelde: geri alma ek eylem ya da depo desteği gerektirmez.
    var pending by remember { mutableStateOf<ClipItem?>(null) }
    val pendingNow by rememberUpdatedState(pending)
    val requestDelete: (ClipItem) -> Unit = { item ->
        pending?.let { if (it.id != item.id) act(KeyAction.DeleteClip(it.id)) }
        pending = item
    }
    LaunchedEffect(pending) {
        val p = pending ?: return@LaunchedEffect
        delay(UNDO_MS)
        if (pending == p) {
            act(KeyAction.DeleteClip(p.id))
            pending = null
        }
    }
    DisposableEffect(Unit) {
        onDispose { pendingNow?.let { act(KeyAction.DeleteClip(it.id)) } }
    }

    val visible = remember(items, pending) { items.filter { it.id != pending?.id } }
    val pinned = remember(visible, filter) {
        filterClips(visible.filter { it.pinned }, filter).sortedByDescending { it.timeMs }
    }
    val recent = remember(visible, filter, settings.clipboardHistory) {
        if (settings.clipboardHistory) {
            filterClips(visible.filter { !it.pinned }, filter).sortedByDescending { it.timeMs }
        } else {
            emptyList()
        }
    }
    val anyVisible = visible.any { it.pinned } || (settings.clipboardHistory && visible.isNotEmpty())

    var menu by remember { mutableStateOf<MenuTarget?>(null) }
    // Close the menu if its item disappeared or changed (deleted elsewhere, expired).
    // Öğesi kaybolduysa ya da değiştiyse menüyü kapat (başka yerden silindi, süresi doldu).
    LaunchedEffect(visible) {
        val m = menu ?: return@LaunchedEffect
        val current = visible.firstOrNull { it.id == m.item.id }
        menu = if (current == null) null else m.copy(item = current)
    }
    var panelCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    // Item motion: cards fade in/out and glide to new places (pin moves a card between sections).
    // Öğe hareketi: kartlar belirir/kaybolur ve yeni yerine kayar (sabitlemek kartı bölümler arasında taşır).
    val animate = RubyTheme.animationsEnabled
    val fadeInSpec: FiniteAnimationSpec<Float>? = if (animate) tween(MotionMs.MEDIUM, easing = FastOutSlowInEasing) else null
    val fadeOutSpec: FiniteAnimationSpec<Float>? = if (animate) tween(MotionMs.FAST) else null
    val placementSpec: FiniteAnimationSpec<IntOffset>? = if (animate) {
        spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)
    } else {
        null
    }

    ProvideSurfaceAlpha(settings) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .onGloballyPositioned { panelCoords = it },
        ) {
            if (!anyVisible) {
                ClipEmptyState(historyOff = !settings.clipboardHistory, modifier = Modifier.fillMaxSize().entrance())
            } else {
                val openMenu: (ClipItem, LayoutCoordinates) -> Unit = { item, coords ->
                    val root = panelCoords
                    if (root != null && root.isAttached && coords.isAttached) {
                        val topLeft = root.localPositionOf(coords, Offset.Zero)
                        val size = coords.size
                        menu = MenuTarget(item, Rect(topLeft, Size(size.width.toFloat(), size.height.toFloat())))
                    }
                }
                Column(Modifier.fillMaxSize().entrance()) {
                    FilterBar(
                        filter = filter,
                        onFilter = { filter = it },
                        onSearch = { act(KeyAction.StartClipSearch) },
                    )
                    if (pinned.isEmpty() && recent.isEmpty() && settings.clipboardHistory) {
                        Text(
                            text = stringResource(R.string.panel_clip_filter_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = RubyTheme.colors.yazi2,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                        )
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(COLUMNS),
                        state = rememberLazyGridState(),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (pinned.isNotEmpty()) {
                            item(key = "h-pinned", span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
                                SectionHeader(
                                    stringResource(R.string.panel_clip_pinned),
                                    PanelIcons.PushPin,
                                    Modifier.animateItem(fadeInSpec, placementSpec, fadeOutSpec),
                                )
                            }
                            // Keyed by id only, so pinning glides the same card into the other section.
                            // Yalnız kimlikle anahtarlı; sabitlemek aynı kartı öbür bölüme kaydırır.
                            items(pinned, key = { it.id }, contentType = { "card" }) { item ->
                                ClipCard(
                                    item = item,
                                    now = now,
                                    onAction = { act(it) },
                                    onDelete = requestDelete,
                                    onMenu = openMenu,
                                    modifier = Modifier.animateItem(fadeInSpec, placementSpec, fadeOutSpec),
                                )
                            }
                        }
                        if (!settings.clipboardHistory) {
                            item(key = "h-off", span = { GridItemSpan(maxLineSpan) }, contentType = "notice") {
                                HistoryOffNotice(Modifier.animateItem(fadeInSpec, placementSpec, fadeOutSpec))
                            }
                        } else if (recent.isNotEmpty()) {
                            item(key = "h-recent", span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
                                SectionHeader(
                                    recentHeader(settings.clipboardExpiryMinutes),
                                    null,
                                    Modifier.animateItem(fadeInSpec, placementSpec, fadeOutSpec),
                                )
                            }
                            items(recent, key = { it.id }, contentType = { "card" }) { item ->
                                ClipCard(
                                    item = item,
                                    now = now,
                                    onAction = { act(it) },
                                    onDelete = requestDelete,
                                    onMenu = openMenu,
                                    modifier = Modifier.animateItem(fadeInSpec, placementSpec, fadeOutSpec),
                                )
                            }
                        }
                    }
                }
            }

            // Card menu drawn inside the panel: IME windows cannot reliably host popups.
            // It grows out of the card that was long-pressed.
            // Kart menüsü panelin içinde çizilir: IME pencereleri açılır pencereyi güvenle taşıyamaz.
            // Uzun basılan karttan büyüyerek çıkar.
            val target = menu
            if (target != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { menu = null },
                )
            }
            val overlay = rememberOverlay(target)
            overlay.shown?.let { t ->
                AnchoredOverlay(anchor = t.bounds, preferAbove = false, progress = overlay.progress) {
                    CardMenu(
                        item = t.item,
                        onDismiss = { menu = null },
                        onAction = { act(it) },
                        onDelete = requestDelete,
                    )
                }
            }

            // Snackbar-like undo bar at the bottom. / Altta snackbar benzeri geri alma çubuğu.
            AnimatedVisibility(
                visible = pending != null,
                enter = if (animate) fadeIn(tween(MotionMs.SHORT)) + slideInVertically(tween(MotionMs.MEDIUM)) { it / 2 } else fadeIn(tween(0)),
                exit = if (animate) fadeOut(tween(MotionMs.FAST)) + slideOutVertically(tween(MotionMs.SHORT)) { it / 2 } else fadeOut(tween(0)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            ) {
                UndoBar(onUndo = { pending = null })
            }
        }
    }
}

// ---------------------------------------------------------------- Filter bar / Süzgeç çubuğu

/**
 * Search pill (opens typing over the letters) and Material-style filter chips. Scrolls on narrow screens.
 * Arama hapı (harflerin üstünde yazmayı açar) ve Material tarzı süzgeç hapları. Dar ekranda kayar.
 */
@Composable
private fun FilterBar(filter: ClipFilter, onFilter: (ClipFilter) -> Unit, onSearch: () -> Unit) {
    val colors = RubyTheme.colors
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .fadingEdges(scroll)
            .horizontalScroll(scroll)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val searchLabel = stringResource(R.string.panel_clip_search)
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(RubyTheme.corners.pill)
                .background(colors.yuzey3.asSurface())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = colors.yazi),
                    role = Role.Button,
                    onClick = onSearch,
                )
                .padding(start = 10.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(PanelIcons.Search, contentDescription = null, tint = colors.yazi, modifier = Modifier.size(18.dp))
            Text(searchLabel, style = MaterialTheme.typography.labelLarge, color = colors.yazi, maxLines = 1)
        }
        ClipFilter.entries.forEach { f ->
            FilterChipPill(
                label = stringResource(filterLabel(f)),
                selected = f == filter,
                onClick = { onFilter(f) },
            )
        }
    }
}

private fun filterLabel(f: ClipFilter): Int = when (f) {
    ClipFilter.ALL -> R.string.panel_clip_filter_all
    ClipFilter.PINNED -> R.string.panel_clip_filter_pinned
    ClipFilter.LINKS -> R.string.panel_clip_filter_links
    ClipFilter.CODES -> R.string.panel_clip_filter_codes
}

/** M3 filter chip from theme tokens: outlined at rest, tonal with a check when selected. / M3 süzgeç hapı. */
@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = RubyTheme.colors
    val shape = RubyTheme.corners.pill
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(colors.ton.asSurface())
                } else {
                    Modifier.border(1.dp, colors.kenar, shape)
                },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = if (selected) colors.tonUstu else colors.yazi),
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(start = if (selected) 8.dp else 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) Icon(PanelIcons.Check, contentDescription = null, tint = colors.tonUstu, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.tonUstu else colors.yazi,
            maxLines = 1,
        )
    }
}

/** "Clip deleted · Undo". / "Kopya silindi · Geri al". */
@Composable
private fun UndoBar(onUndo: () -> Unit) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RubyTheme.corners.shape(12.dp))
            .background(colors.ton)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.panel_clip_deleted),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.tonUstu,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .height(40.dp)
                .clip(RubyTheme.corners.pill)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = colors.tonUstu),
                    role = Role.Button,
                    onClick = onUndo,
                )
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.panel_clip_undo),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.vurgu,
            )
        }
    }
}

// ---------------------------------------------------------------- Cards / Kartlar

@Composable
private fun recentHeader(expiryMinutes: Int): String = when {
    expiryMinutes <= 0 -> stringResource(R.string.panel_clip_recent)
    expiryMinutes % 60 == 0 -> stringResource(
        R.string.panel_clip_recent_expiry,
        stringResource(R.string.panel_clip_hours_long, expiryMinutes / 60),
    )
    else -> stringResource(
        R.string.panel_clip_recent_expiry,
        stringResource(R.string.panel_clip_minutes_long, expiryMinutes),
    )
}

@Composable
private fun SectionHeader(text: String, icon: ImageVector?, modifier: Modifier = Modifier) {
    val colors = RubyTheme.colors
    Row(
        modifier = modifier.padding(start = 4.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = colors.yazi2, modifier = Modifier.size(14.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = colors.yazi2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun clipTypeIcon(type: ClipType): ImageVector = when (type) {
    ClipType.LINK -> PanelIcons.Link
    ClipType.EMAIL -> PanelIcons.Mail
    ClipType.PHONE -> PanelIcons.Phone
    ClipType.CODE -> PanelIcons.Key
    ClipType.TEXT -> PanelIcons.ShortText
}

@Composable
private fun clipTypeLabel(type: ClipType): String = when (type) {
    ClipType.LINK -> stringResource(R.string.panel_clip_type_link)
    ClipType.EMAIL -> stringResource(R.string.panel_clip_type_email)
    ClipType.PHONE -> stringResource(R.string.panel_clip_type_phone)
    ClipType.CODE -> stringResource(R.string.panel_clip_type_code)
    ClipType.TEXT -> stringResource(R.string.panel_clip_type_text)
}

@Composable
internal fun relativeTimeLabel(rt: RelativeTime): String = when (rt) {
    RelativeTime.Now -> stringResource(R.string.panel_clip_now)
    is RelativeTime.Minutes -> stringResource(R.string.panel_clip_minutes, rt.n)
    is RelativeTime.Hours -> stringResource(R.string.panel_clip_hours, rt.n)
    is RelativeTime.Days -> stringResource(R.string.panel_clip_days, rt.n)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClipCard(
    item: ClipItem,
    now: Long,
    onAction: (KeyAction) -> Unit,
    onDelete: (ClipItem) -> Unit,
    onMenu: (ClipItem, LayoutCoordinates) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val haptic = LocalHapticFeedback.current
    // Sensitive clips count as codes for the label, whatever their text looks like.
    // Hassas kopyalar, metinleri neye benzerse benzesin etikette kod sayılır.
    val info = remember(item.text, item.sensitive) {
        detectClip(item.text).let { if (item.sensitive && it.type == ClipType.TEXT) ClipInfo(ClipType.CODE) else it }
    }
    val preview = remember(item.text) { clipPreview(item.text) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var width by remember { mutableIntStateOf(1) }
    var offsetX by remember(item.id) { mutableFloatStateOf(0f) }
    val dragState = rememberDraggableState { delta -> offsetX += delta }
    val animate = RubyTheme.animationsEnabled
    val shape = RubyTheme.corners.shape(12.dp)
    // Pin badge grows in when the card gets pinned (no animation on first show).
    // Kart sabitlenince iğne rozeti büyüyerek belirir (ilk gösterimde animasyon yok).
    val pinScale by animateFloatAsState(if (item.pinned) 1f else 0f, moveSpec(Spring.StiffnessMedium), label = "pin")
    // Sensitive clips (password, code) are masked; "show" reveals for a short while, then they hide again,
    // so a panel left open does not keep a secret on screen.
    // Hassas kopyalar (şifre, kod) maskelidir; "göster" kısa süre açar, sonra yeniden gizlenir; açık kalan
    // panel sırrı ekranda tutmaz.
    var revealed by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(revealed) {
        if (revealed) {
            delay(REVEAL_MS)
            revealed = false
        }
    }
    val masked = isMasked(item, revealed)
    val hiddenLabel = stringResource(R.string.panel_clip_hidden)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(CardHeight)
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .onGloballyPositioned { coords = it }
            // Sideways swipe deletes: a quick flick or dragging past 40 % of the card; otherwise it springs back.
            // Yana kaydırma siler: hızlı fiske ya da kartın %40'ını geçen sürükleme; yoksa yaylanarak geri döner.
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                onDragStopped = { velocity ->
                    val fling = abs(velocity) > 1800f && (offsetX == 0f || sign(velocity) == sign(offsetX))
                    val gone = abs(offsetX) > width * 0.4f || fling
                    if (gone) {
                        val dir = if (offsetX + velocity * 0.05f >= 0) 1f else -1f
                        if (animate) {
                            animate(offsetX, dir * width * 1.1f, velocity, tween(160, easing = FastOutLinearInEasing)) { v, _ ->
                                offsetX = v
                            }
                        }
                        onDelete(item)
                        offsetX = 0f
                    } else if (animate) {
                        animate(offsetX, 0f, velocity, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)) { v, _ ->
                            offsetX = v
                        }
                    } else {
                        offsetX = 0f
                    }
                },
            )
            .graphicsLayer {
                val f = (abs(offsetX) / (width * 1.1f)).coerceIn(0f, 1f)
                translationX = offsetX
                alpha = 1f - f * 0.85f
                val s = 1f - 0.04f * f
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(colors.yuzey3.asSurface())
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.yazi),
                role = Role.Button,
                onClick = { onAction(KeyAction.PasteClip(item.text)) },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    coords?.let { onMenu(item, it) }
                },
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ClipHeader(
                item = item,
                type = info.type,
                now = now,
                pinScale = pinScale,
                onMore = { coords?.let { onMenu(item, it) } },
            )
            Text(
                text = if (masked) CLIP_MASK else preview,
                style = if (masked) {
                    MaterialTheme.typography.bodyMedium.copy(letterSpacing = 2.sp)
                } else {
                    MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp)
                },
                color = colors.yazi,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
                    .then(if (masked) Modifier.semantics { contentDescription = hiddenLabel } else Modifier),
            )
            if (item.sensitive && (masked || info.value == null)) {
                RevealChip(revealed = !masked, onToggle = { revealed = !revealed })
            } else if (info.type == ClipType.CODE && info.value != null && info.value != item.text.trim()) {
                // A code found inside a longer message: one tap pastes just the digits.
                // Uzun mesajda bulunan kod: tek dokunuş yalnız rakamları yapıştırır.
                val pasteCode = stringResource(R.string.panel_clip_paste_code, info.value)
                Row(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RubyTheme.corners.pill)
                        .background(colors.ton.asSurface())
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = colors.tonUstu),
                            role = Role.Button,
                        ) { onAction(KeyAction.PasteClip(info.value)) }
                        .semantics(mergeDescendants = true) { contentDescription = pasteCode }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(PanelIcons.Key, contentDescription = null, tint = colors.tonUstu, modifier = Modifier.size(14.dp))
                    Text(
                        text = otpDisplay(info.value),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.tonUstu,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Card top row: type icon + "Link · 2 min ago", pin badge, ⋯ button (opens the same menu as long-press).
 * Kart üst satırı: tür simgesi + "Bağlantı · 2 dk önce", iğne rozeti, ⋯ düğmesi (uzun basmayla aynı menü).
 */
@Composable
private fun ClipHeader(item: ClipItem, type: ClipType, now: Long, pinScale: Float, onMore: () -> Unit) {
    val colors = RubyTheme.colors
    val typeLabel = clipTypeLabel(type)
    val time = if (item.pinned) null else relativeTimeLabel(relativeTime(now, item.timeMs))
    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(clipTypeIcon(type), contentDescription = null, tint = colors.vurgu, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = listOfNotNull(typeLabel, time).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = colors.yazi2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (pinScale > 0.01f) {
            Icon(
                imageVector = PanelIcons.PushPin,
                contentDescription = stringResource(R.string.panel_clip_pinned_badge),
                tint = colors.vurgu,
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        scaleX = pinScale
                        scaleY = pinScale
                        rotationZ = (1f - pinScale) * -45f
                        alpha = pinScale.coerceIn(0f, 1f)
                    },
            )
        }
        StripIconButton(
            icon = PanelIcons.MoreHoriz,
            contentDescription = stringResource(R.string.panel_clip_more),
            onClick = onMore,
            size = 36.dp,
            iconSize = 20.dp,
        )
    }
}

/** How long a revealed sensitive clip stays visible. / Açılan hassas kopyanın görünür kaldığı süre. */
private const val REVEAL_MS = 15_000L

/**
 * "Show" / "Hide" pill of a sensitive card. A separate target, not the card: tapping the card still pastes.
 * Hassas kartın "Göster" / "Gizle" hapı. Kart değil ayrı hedef: karta dokunmak yine yapıştırır.
 */
@Composable
private fun RevealChip(revealed: Boolean, onToggle: () -> Unit) {
    val colors = RubyTheme.colors
    val label = stringResource(if (revealed) R.string.panel_clip_hide else R.string.panel_clip_reveal)
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RubyTheme.corners.pill)
            .background(colors.ton.asSurface())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.tonUstu),
                role = Role.Button,
                onClick = onToggle,
            )
            .semantics(mergeDescendants = true) { contentDescription = label }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = if (revealed) PanelIcons.VisibilityOff else PanelIcons.Key,
            contentDescription = null,
            tint = colors.tonUstu,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.tonUstu,
            maxLines = 1,
        )
    }
}

@Composable
private fun CardMenu(
    item: ClipItem,
    onDismiss: () -> Unit,
    onAction: (KeyAction) -> Unit,
    onDelete: (ClipItem) -> Unit,
) {
    val colors = RubyTheme.colors
    val info = remember(item.text) { detectClip(item.text) }
    Column(
        modifier = Modifier
            .widthIn(min = 160.dp, max = 240.dp)
            .width(IntrinsicSize.Max)
            .clip(RubyTheme.corners.shape(12.dp))
            .background(colors.ton)
            .padding(vertical = 6.dp),
    ) {
        MenuRow(PanelIcons.ContentPaste, stringResource(R.string.panel_clip_paste)) {
            onAction(KeyAction.PasteClip(item.text))
            onDismiss()
        }
        if (info.type == ClipType.CODE && info.value != null && info.value != item.text.trim()) {
            // Masked clips do not show the code in the menu either. / Maskeli kopyalar menüde de kodu göstermez.
            MenuRow(PanelIcons.Key, stringResource(R.string.panel_clip_paste_code, if (item.sensitive) CLIP_MASK else info.value)) {
                onAction(KeyAction.PasteClip(info.value))
                onDismiss()
            }
        }
        MenuRow(
            if (item.pinned) PanelIcons.PushPinOutline else PanelIcons.PushPin,
            stringResource(if (item.pinned) R.string.panel_clip_unpin else R.string.panel_clip_pin),
        ) {
            onAction(KeyAction.PinClip(item.id, !item.pinned))
            onDismiss()
        }
        MenuRow(PanelIcons.TextFields, stringResource(R.string.panel_clip_edit)) {
            onAction(KeyAction.StartClipEdit(item.id, item.text))
            onDismiss()
        }
        MenuRow(PanelIcons.Delete, stringResource(R.string.panel_clip_delete)) {
            onDelete(item)
            onDismiss()
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.tonUstu),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.tonUstu, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.tonUstu,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ClipEmptyState(historyOff: Boolean, modifier: Modifier = Modifier) {
    val colors = RubyTheme.colors
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = if (historyOff) PanelIcons.VisibilityOff else PanelIcons.ContentPaste,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(32.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(if (historyOff) R.string.panel_clip_off_title else R.string.panel_clip_empty_title),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            fontWeight = FontWeight.SemiBold,
            color = colors.yazi,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(if (historyOff) R.string.panel_clip_off_body else R.string.panel_clip_empty_body),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = colors.yazi2,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HistoryOffNotice(modifier: Modifier = Modifier) {
    val colors = RubyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RubyTheme.corners.shape(12.dp))
            .background(colors.yuzey2.asSurface())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(PanelIcons.VisibilityOff, contentDescription = null, tint = colors.yazi2, modifier = Modifier.size(18.dp))
        Column {
            Text(
                text = stringResource(R.string.panel_clip_off_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
            )
            Text(
                text = stringResource(R.string.panel_clip_off_body),
                style = MaterialTheme.typography.bodySmall,
                color = colors.yazi2,
            )
        }
    }
}

// ---------------------------------------------------------------- Previews / Önizlemeler

private fun previewClips(now: Long) = listOf(
    ClipItem(1, "Kadıköy, Moda Cd. No: 12 D: 4", now - 86_400_000, pinned = true),
    ClipItem(2, "Haftalık rapor her cuma 17:00", now - 7_200_000, pinned = true),
    ClipItem(3, "Toplantı 15:30'da", now - 20_000),
    ClipItem(4, "https://ornek.org/rapor/2026", now - 180_000),
    ClipItem(5, "Doğrulama kodunuz 482913. Kimseyle paylaşmayın.", now - 60_000),
    ClipItem(6, "Çarşamba akşamı uygunum", now - 3_000_000),
    ClipItem(7, "+90 532 123 45 67", now - 5_000_000),
    ClipItem(8, "Hunter2!xyz", now - 10_000, sensitive = true),
)

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun ClipboardPanelPreview() = PanelPreviewFrame {
    ClipboardPanel(previewClips(System.currentTimeMillis()), KeyboardSettings(), {}, Modifier.height(216.dp))
}

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun ClipboardPanelLightPreview() = PanelPreviewFrame(dark = false) {
    ClipboardPanel(
        previewClips(System.currentTimeMillis()),
        KeyboardSettings(background = KeyboardBackground.IMAGE, keyOpacityPercent = 70),
        {},
        Modifier.height(216.dp),
    )
}

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun ClipboardPanelEmptyPreview() = PanelPreviewFrame {
    ClipboardPanel(emptyList(), KeyboardSettings(), {}, Modifier.height(216.dp))
}

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun ClipboardPanelOffPreview() = PanelPreviewFrame {
    ClipboardPanel(emptyList(), KeyboardSettings(clipboardHistory = false), {}, Modifier.height(216.dp))
}
