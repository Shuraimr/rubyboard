// Icon pack tiles of Appearance (Figma T5-5 "Simge paketi"): 2×2 tiles, each with six icons drawn from its own pack.
// Why real icons in the tile: the styles differ in stroke and corners, which a name alone cannot convey.
// Görünüm'ün simge paketi kutucukları (Figma T5-5 "Simge paketi"): 2×2 kutucuk, her birinde kendi paketinden altı simge.
// Neden kutucukta gerçek simgeler: üsluplar çizgi ve köşede ayrışır; bunu yalnız ad anlatamaz.
package com.shurai.rubyboard.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.IconPacks
import com.shurai.rubyboard.core.designsystem.icon.RubyGlyph
import com.shurai.rubyboard.core.designsystem.icon.RubyIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.IconPack
import com.shurai.rubyboard.feature.settings.R

/** The six glyphs of the design's preview, in rows of three. / Tasarım önizlemesinin altı simgesi, üçerli satır. */
internal val ICON_PACK_SAMPLE: List<List<RubyGlyph>> = listOf(
    listOf(RubyGlyph.SHIFT, RubyGlyph.BACKSPACE, RubyGlyph.RETURN),
    listOf(RubyGlyph.MOOD, RubyGlyph.PASTE, RubyGlyph.SETTINGS),
)

@Composable
internal fun IconPackGrid(selected: IconPack, onSelect: (IconPack) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconPack.entries.chunked(2).forEach { pair ->
            // Intrinsic height: both tiles of a row match the taller one, as in Figma.
            // İçsel yükseklik: satırdaki iki kutucuk Figma'daki gibi uzun olana eşitlenir.
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { pack ->
                    IconPackTile(pack, pack == selected, { onSelect(pack) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun IconPackTile(pack: IconPack, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = RubyTheme.colors
    val shape = RubyTheme.corners.shape(20.dp)
    val name = stringResource(packName(pack))
    val selectedText = stringResource(R.string.set_selected)
    val iconTint = if (selected) c.tonUstu else c.yazi
    Box(
        modifier
            .clip(shape)
            .background(if (selected) c.ton else c.yuzey2)
            .then(if (selected) Modifier.border(BorderStroke(2.dp, c.vurgu), shape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { if (selected) contentDescription = "$name, $selectedText" },
    ) {
        Column(
            Modifier.padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ICON_PACK_SAMPLE.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        row.forEach { glyph ->
                            Icon(IconPacks.icon(pack, glyph), null, tint = iconTint, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = if (selected) c.tonUstu else c.yazi,
                )
                Text(
                    stringResource(packSummary(pack)),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal),
                    color = if (selected) c.tonUstu else c.yazi2,
                )
            }
        }
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(c.vurgu),
                contentAlignment = Alignment.Center,
            ) {
                Icon(RubyIcons.Check, null, tint = c.vurguUstu, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private fun packName(pack: IconPack): Int = when (pack) {
    IconPack.MATERIAL_ROUNDED -> R.string.set_icon_pack_material_rounded
    IconPack.MATERIAL_SHARP -> R.string.set_icon_pack_material_sharp
    IconPack.LUCIDE -> R.string.set_icon_pack_lucide
    IconPack.PHOSPHOR -> R.string.set_icon_pack_phosphor
}

private fun packSummary(pack: IconPack): Int = when (pack) {
    IconPack.MATERIAL_ROUNDED -> R.string.set_icon_pack_material_rounded_summary
    IconPack.MATERIAL_SHARP -> R.string.set_icon_pack_material_sharp_summary
    IconPack.LUCIDE -> R.string.set_icon_pack_lucide_summary
    IconPack.PHOSPHOR -> R.string.set_icon_pack_phosphor_summary
}
