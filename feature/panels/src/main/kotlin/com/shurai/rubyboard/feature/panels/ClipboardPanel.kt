// Clipboard panel (Figma K23): pinned cards on top, then history newest first, two columns.
// Tap pastes, long-press opens a small card menu, a sideways swipe deletes. Links, e-mails, phone numbers
// and one-time codes get a type label; a code inside an SMS can be pasted on its own.
// Pano paneli (Figma K23): üstte sabitlenen kartlar, sonra en yeni önce geçmiş, iki sütun.
// Dokunmak yapıştırır, uzun basmak küçük kart menüsünü açar, yana kaydırmak siler. Bağlantı, e-posta,
// telefon ve tek kullanımlık kodlar tür etiketi alır; SMS içindeki kod tek başına yapıştırılabilir.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.PanelIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.ClipItem
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyboardSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val COLUMNS = 2

/** Long-press menu target: the item and its card bounds in panel coordinates. / Uzun basma menüsü hedefi. */
private data class MenuTarget(val item: ClipItem, val bounds: Rect)

@Composable
fun ClipboardPanel(
    items: List<ClipItem>,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val act by rememberUpdatedState(onAction)
    // Relative times refresh every 30 s while the panel is open; no per-frame work.
    // Göreli zamanlar panel açıkken 30 sn'de bir yenilenir; kare başına iş yok.
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }
    val pinned = remember(items) { items.filter { it.pinned }.sortedByDescending { it.timeMs } }
    val recent = remember(items, settings.clipboardHistory) {
        if (settings.clipboardHistory) items.filter { !it.pinned }.sortedByDescending { it.timeMs } else emptyList()
    }
    var menu by remember { mutableStateOf<MenuTarget?>(null) }
    // Close the menu if its item disappeared or changed (deleted elsewhere, expired).
    // Öğesi kaybolduysa ya da değiştiyse menüyü kapat (başka yerden silindi, süresi doldu).
    LaunchedEffect(items) {
        val m = menu ?: return@LaunchedEffect
        val current = items.firstOrNull { it.id == m.item.id }
        menu = if (current == null) null else m.copy(item = current)
    }
    var panelCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.yuzey1)
            .onGloballyPositioned { panelCoords = it },
    ) {
        if (pinned.isEmpty() && recent.isEmpty()) {
            ClipEmptyState(historyOff = !settings.clipboardHistory, modifier = Modifier.fillMaxSize())
        } else {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val onLongPress: (ClipItem, LayoutCoordinates) -> Unit = { item, coords ->
                    val root = panelCoords
                    if (root != null && root.isAttached && coords.isAttached) {
                        val topLeft = root.localPositionOf(coords, Offset.Zero)
                        val size = coords.size
                        menu = MenuTarget(
                            item,
                            Rect(topLeft, androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())),
                        )
                    }
                }
                if (pinned.isNotEmpty()) {
                    item(key = "h-pinned", contentType = "header") {
                        SectionHeader(stringResource(R.string.panel_clip_pinned), PanelIcons.PushPin, Modifier.animateItem())
                    }
                    cardRows(pinned, "p", now, onAction = { act(it) }, onLongPress = onLongPress)
                }
                if (!settings.clipboardHistory) {
                    item(key = "h-off", contentType = "notice") {
                        HistoryOffNotice(Modifier.animateItem())
                    }
                } else if (recent.isNotEmpty()) {
                    item(key = "h-recent", contentType = "header") {
                        SectionHeader(recentHeader(settings.clipboardExpiryMinutes), null, Modifier.animateItem())
                    }
                    cardRows(recent, "r", now, onAction = { act(it) }, onLongPress = onLongPress)
                }
            }
        }

        // Card menu drawn inside the panel: IME windows cannot reliably host popups.
        // Kart menüsü panelin içinde çizilir: IME pencereleri açılır pencereyi güvenle taşıyamaz.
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
        AnimatedVisibility(
            visible = target != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
        ) {
            val shown = remember { mutableStateOf<MenuTarget?>(null) }
            if (target != null) shown.value = target
            shown.value?.let { t ->
                AnchoredOverlay(anchor = t.bounds, preferAbove = false) {
                    CardMenu(
                        item = t.item,
                        onDismiss = { menu = null },
                        onAction = { act(it) },
                    )
                }
            }
        }
    }
}

private fun LazyListScope.cardRows(
    list: List<ClipItem>,
    prefix: String,
    now: Long,
    onAction: (KeyAction) -> Unit,
    onLongPress: (ClipItem, LayoutCoordinates) -> Unit,
) {
    val rows = list.chunked(COLUMNS)
    rows.forEach { row ->
        item(key = prefix + row.joinToString("-") { it.id.toString() }, contentType = "row") {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).animateItem(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { item ->
                    ClipCard(
                        item = item,
                        now = now,
                        onAction = onAction,
                        onLongPress = onLongPress,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (row.size < COLUMNS) Spacer(Modifier.weight((COLUMNS - row.size).toFloat()))
            }
        }
    }
}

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
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            fontWeight = FontWeight.Medium,
            color = colors.yazi2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun clipTypeIcon(type: ClipType): ImageVector? = when (type) {
    ClipType.LINK -> PanelIcons.Link
    ClipType.EMAIL -> PanelIcons.Mail
    ClipType.PHONE -> PanelIcons.Phone
    ClipType.CODE -> PanelIcons.Key
    ClipType.TEXT -> null
}

@Composable
private fun clipTypeLabel(type: ClipType): String? = when (type) {
    ClipType.LINK -> stringResource(R.string.panel_clip_type_link)
    ClipType.EMAIL -> stringResource(R.string.panel_clip_type_email)
    ClipType.PHONE -> stringResource(R.string.panel_clip_type_phone)
    ClipType.CODE -> stringResource(R.string.panel_clip_type_code)
    ClipType.TEXT -> null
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
    onLongPress: (ClipItem, LayoutCoordinates) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val haptic = LocalHapticFeedback.current
    val info = remember(item.text) { detectClip(item.text) }
    val preview = remember(item.text) { clipPreview(item.text) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var width by remember { mutableStateOf(1) }
    val offsetX = remember(item.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val dragState = rememberDraggableState { delta -> scope.launch { offsetX.snapTo(offsetX.value + delta) } }
    val shape = RubyTheme.corners.shape(12.dp)

    Column(
        modifier = modifier
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .onGloballyPositioned { coords = it }
            // Sideways swipe deletes: a quick flick or dragging past 40 % of the card.
            // Yana kaydırma siler: hızlı fiske ya da kartın %40'ını geçen sürükleme.
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                onDragStopped = { velocity ->
                    val gone = abs(offsetX.value) > width * 0.4f || abs(velocity) > 2500f
                    if (gone) {
                        val dir = if (offsetX.value + velocity * 0.05f >= 0) 1 else -1
                        offsetX.animateTo(dir * width * 1.2f)
                        onAction(KeyAction.DeleteClip(item.id))
                    } else {
                        offsetX.animateTo(0f)
                    }
                },
            )
            .graphicsLayer {
                translationX = offsetX.value
                alpha = 1f - (abs(offsetX.value) / (width * 1.2f)).coerceIn(0f, 0.85f)
            }
            .clip(shape)
            .background(colors.yuzey3)
            .combinedClickable(
                role = Role.Button,
                onClick = { onAction(KeyAction.PasteClip(item.text)) },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    coords?.let { onLongPress(item, it) }
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = preview,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
            color = colors.yazi,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        // A code found inside a longer message: one tap pastes just the digits.
        // Uzun mesajda bulunan kod: tek dokunuş yalnız rakamları yapıştırır.
        if (info.type == ClipType.CODE && info.value != null && info.value != item.text.trim()) {
            Row(
                modifier = Modifier
                    .clip(RubyTheme.corners.pill)
                    .background(colors.ton)
                    .clickable(role = Role.Button) { onAction(KeyAction.PasteClip(info.value)) }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(PanelIcons.Key, contentDescription = null, tint = colors.tonUstu, modifier = Modifier.size(14.dp))
                Text(
                    text = stringResource(R.string.panel_clip_paste_code, info.value),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.tonUstu,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        ClipMeta(item, info.type, now)
    }
}

/** Footer: type icon + label, relative time (history only). / Alt satır: tür simgesi + etiket, göreli zaman. */
@Composable
private fun ClipMeta(item: ClipItem, type: ClipType, now: Long) {
    val colors = RubyTheme.colors
    val typeLabel = clipTypeLabel(type)
    val time = if (item.pinned) null else relativeTimeLabel(relativeTime(now, item.timeMs))
    if (typeLabel == null && time == null) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        clipTypeIcon(type)?.let {
            Icon(it, contentDescription = null, tint = colors.vurgu, modifier = Modifier.size(12.dp))
        }
        val text = listOfNotNull(typeLabel, time).joinToString(" · ")
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = colors.yazi2,
            maxLines = 1,
        )
    }
}

@Composable
private fun CardMenu(item: ClipItem, onDismiss: () -> Unit, onAction: (KeyAction) -> Unit) {
    val colors = RubyTheme.colors
    val info = remember(item.text) { detectClip(item.text) }
    Column(
        modifier = Modifier
            .widthIn(min = 140.dp, max = 240.dp)
            .width(IntrinsicSize.Max)
            .clip(RubyTheme.corners.shape(12.dp))
            .background(colors.ton)
            .padding(6.dp),
    ) {
        MenuRow(PanelIcons.ContentPaste, stringResource(R.string.panel_clip_paste)) {
            onAction(KeyAction.PasteClip(item.text))
            onDismiss()
        }
        if (info.type == ClipType.CODE && info.value != null && info.value != item.text.trim()) {
            MenuRow(PanelIcons.Key, stringResource(R.string.panel_clip_paste_code, info.value)) {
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
        MenuRow(PanelIcons.Delete, stringResource(R.string.panel_clip_delete)) {
            onAction(KeyAction.DeleteClip(item.id))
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
            .height(40.dp)
            .clip(RubyTheme.corners.shape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.tonUstu, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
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
            .background(colors.yuzey2)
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
)

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun ClipboardPanelPreview() = PanelPreviewFrame {
    ClipboardPanel(previewClips(System.currentTimeMillis()), KeyboardSettings(), {}, Modifier.height(216.dp))
}

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun ClipboardPanelLightPreview() = PanelPreviewFrame(dark = false) {
    ClipboardPanel(previewClips(System.currentTimeMillis()), KeyboardSettings(), {}, Modifier.height(216.dp))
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
