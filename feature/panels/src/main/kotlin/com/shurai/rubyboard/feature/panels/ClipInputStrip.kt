// Clipboard search and clip editing above the letters, the same pattern as emoji search: the app routes typed
// keys into a ClipInput, this only shows it. Search: matching clips (tap pastes) + query pill. Edit: title with
// Cancel / Save + the text being edited.
// Harflerin üstünde pano araması ve kopya düzenleme, emoji aramasıyla aynı kalıp: uygulama yazılan tuşları bir
// ClipInput'a yönlendirir, burası yalnız gösterir. Arama: eşleşen kopyalar (dokunmak yapıştırır) + sorgu hapı.
// Düzenleme: İptal / Kaydet'li başlık + düzenlenen metin.
package com.shurai.rubyboard.feature.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.designsystem.icon.PanelIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.ClipInput
import com.shurai.rubyboard.core.model.ClipItem
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyboardSettings

/** Total height: two strip rows. / Toplam yükseklik: iki şerit satırı. */
val ClipInputStripHeight = StripHeight * 2

@Composable
fun ClipInputStrip(
    input: ClipInput,
    items: List<ClipItem>,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
    /** For surface opacity over an image background; null = opaque. / Resimli arka planda yüzey opaklığı. */
    settings: KeyboardSettings? = null,
) = ProvideSurfaceAlpha(settings) {
    Column(modifier.fillMaxWidth().stripSurface(settings).entrance()) {
        when (input) {
            is ClipInput.Search -> {
                SearchResults(input.text, items, onAction)
                SearchField(input.text, onAction)
            }
            is ClipInput.Edit -> {
                EditHeader(input, onAction)
                EditField(input.text)
            }
        }
    }
}

@Composable
private fun SearchResults(query: String, items: List<ClipItem>, onAction: (KeyAction) -> Unit) {
    val colors = RubyTheme.colors
    // Pinned first, then newest, like the panel. / Panel gibi önce sabitlenenler, sonra en yeni.
    val results = remember(items, query) {
        filterClips(
            items.sortedWith(compareByDescending<ClipItem> { it.pinned }.thenByDescending { it.timeMs }),
            query = query,
        )
    }
    Box(Modifier.fillMaxWidth().height(StripHeight), contentAlignment = Alignment.CenterStart) {
        if (results.isEmpty()) {
            Text(
                text = stringResource(R.string.panel_clip_no_match),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.yazi2,
                modifier = Modifier.padding(start = 16.dp),
            )
        } else {
            LazyRow(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
            ) {
                items(results, key = { it.id }) { item -> ResultChip(item, onAction) }
            }
        }
    }
}

/** One matching clip; sensitive ones stay masked here too. / Eşleşen bir kopya; hassaslar burada da maskeli. */
@Composable
private fun ResultChip(item: ClipItem, onAction: (KeyAction) -> Unit) {
    val colors = RubyTheme.colors
    val info = remember(item.text) { detectClip(item.text) }
    val label = remember(item.text, item.sensitive) {
        if (item.sensitive) CLIP_MASK else clipPreview(item.text, maxLines = 1, maxChars = 40)
    }
    Row(
        modifier = Modifier
            .height(36.dp)
            .widthIn(max = 220.dp)
            .clip(RubyTheme.corners.pill)
            .background(colors.yuzey3.asSurface())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.yazi),
                role = Role.Button,
            ) { onAction(KeyAction.PasteClip(item.text)) }
            .padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = if (item.pinned) PanelIcons.PushPin else clipTypeIcon(info.type),
            contentDescription = null,
            tint = colors.vurgu,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchField(query: String, onAction: (KeyAction) -> Unit) {
    val colors = RubyTheme.colors
    Box(Modifier.fillMaxWidth().height(StripHeight).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RubyTheme.corners.pill)
                .background(colors.yuzey3.asSurface()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StripIconButton(
                icon = PanelIcons.ArrowBack,
                contentDescription = stringResource(R.string.panel_clip_search_close),
                onClick = { onAction(KeyAction.StopClipInput) },
                size = 44.dp,
            )
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                if (query.isEmpty()) {
                    Cursor()
                    Text(
                        text = stringResource(R.string.panel_clip_search),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.yazi2,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                } else {
                    Text(
                        text = query,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.StartEllipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Cursor()
                }
            }
            // X clears a typed query first; on an empty field it goes back. / X önce sorguyu siler; boşsa geri döner.
            StripIconButton(
                icon = PanelIcons.Close,
                contentDescription = stringResource(
                    if (query.isEmpty()) R.string.panel_clip_search_close else R.string.panel_clip_search_clear,
                ),
                onClick = { onAction(clipSearchClearAction(query)) },
                size = 44.dp,
            )
        }
    }
}

@Composable
private fun EditHeader(input: ClipInput.Edit, onAction: (KeyAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(StripHeight).padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(PanelIcons.TextFields, contentDescription = null, tint = RubyTheme.colors.vurgu, modifier = Modifier.size(20.dp))
        Text(
            text = stringResource(R.string.panel_clip_editing),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = RubyTheme.colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        PillButton(stringResource(R.string.panel_clip_cancel), { onAction(KeyAction.StopClipInput) }, filled = false)
        // Save = store the text (EditClip), then leave edit mode. Blank text cannot be saved (the repository
        // ignores it), so Save just closes then.
        // Kaydet = metni sakla (EditClip), sonra düzenlemeden çık. Boş metin kaydedilmez (depo yok sayar).
        PillButton(
            stringResource(R.string.panel_clip_save),
            {
                if (input.text.isNotBlank()) onAction(KeyAction.EditClip(input.id, input.text))
                onAction(KeyAction.StopClipInput)
            },
            filled = true,
        )
    }
}

@Composable
private fun EditField(text: String) {
    val colors = RubyTheme.colors
    val line = remember(text) { editLine(text) }
    Box(Modifier.fillMaxWidth().height(StripHeight).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RubyTheme.corners.pill)
                .background(colors.yuzey3.asSurface())
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Typing happens at the end, so the end is what stays visible. / Yazma sonda olur; görünen son kısım.
            Text(
                text = line,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.StartEllipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Cursor()
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun ClipSearchPreview() = PanelPreviewFrame {
    ClipInputStrip(
        ClipInput.Search("rap"),
        listOf(ClipItem(1, "Haftalık rapor her cuma", 0, pinned = true), ClipItem(2, "https://ornek.org/rapor", 0)),
        {},
    )
}

@Preview(widthDp = 390)
@Composable
private fun ClipEditPreview() = PanelPreviewFrame(dark = false) {
    ClipInputStrip(ClipInput.Edit(1, "Toplantı 15:30'da\nKadıköy"), emptyList(), {})
}
