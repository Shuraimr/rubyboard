// A05 Appearance: live keyboard preview, icon pack tiles, theme segment, colour scheme swatches + dynamic colour, key
// font and label size, background (theme or picture with dim and key opacity), height and corner sliders, key borders,
// one-handed default, landscape split, motion. Sliders preview while dragging (the whole page re-themes) and save once
// on release. Round 5 (Figma T5-5, T5-4) added the icon pack tiles and the landscape split switch.
// A05 Görünüm: canlı klavye önizlemesi, simge paketi kutucukları, tema segmenti, renk şeması örnekleri + dinamik renk,
// tuş yazı tipi ve yazı boyutu, arka plan (tema ya da karartma ve tuş opaklığıyla resim), yükseklik ve köşe
// kaydırıcıları, tuş kenarı, tek el varsayılanı, yatay bölünme, hareket. Kaydırıcılar sürüklerken önizler (tüm sayfa
// yeniden temalanır), bırakınca bir kez kaydeder. 5. tur (Figma T5-5, T5-4) simge paketi ve yatay bölünmeyi ekledi.
package com.shurai.rubyboard.feature.settings.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.RubyIcons
import com.shurai.rubyboard.core.designsystem.icon.SettingsIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyColorSchemes
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.designsystem.theme.fontFamily
import com.shurai.rubyboard.core.model.ColorSchemeId
import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardFont
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.OneHandedMode
import com.shurai.rubyboard.core.model.ThemeMode
import com.shurai.rubyboard.feature.settings.R
import com.shurai.rubyboard.feature.settings.SettingsController
import com.shurai.rubyboard.feature.settings.logic.SettingsRules
import com.shurai.rubyboard.feature.settings.ui.BackgroundBitmap
import com.shurai.rubyboard.feature.settings.ui.FootNote
import com.shurai.rubyboard.feature.settings.ui.IconPackGrid
import com.shurai.rubyboard.feature.settings.ui.GroupCard
import com.shurai.rubyboard.feature.settings.ui.GroupHeader
import com.shurai.rubyboard.feature.settings.ui.KeyboardPreview
import com.shurai.rubyboard.feature.settings.ui.PlainCard
import com.shurai.rubyboard.feature.settings.ui.Segmented
import com.shurai.rubyboard.feature.settings.ui.SettingsPage
import com.shurai.rubyboard.feature.settings.ui.SliderCard
import com.shurai.rubyboard.feature.settings.ui.SwitchRow
import com.shurai.rubyboard.feature.settings.ui.rememberBackgroundBitmap
import kotlin.math.roundToInt

/**
 * @param onPickImage opens the system photo picker; the app copies the picture and stores background = IMAGE + path.
 *   Sistem fotoğraf seçicisini açar; uygulama resmi kopyalar ve arka plan = IMAGE + yol olarak kaydeder.
 */
@Composable
internal fun AppearanceScreen(controller: SettingsController, onPickImage: () -> Unit, onBack: () -> Unit) {
    val s = controller.current
    // One sampled decode serves both the live preview and the thumbnail. / Tek örneklemeli çözme hem önizlemeye hem küçük resme.
    val decoded by rememberBackgroundBitmap(s.backgroundImagePath)
    val bitmap = (decoded as? BackgroundBitmap.Ready)?.bitmap
    val previewImage = if (SettingsRules.hasImageBackground(s)) bitmap else null

    // The "Image" segment can be chosen before a picture exists (picker cancelled); it is UI state until then.
    // "Resim" segmenti resim yokken de seçilebilir (seçici iptal edildi); o zamana dek yalnız arayüz durumudur.
    var imageMode by rememberSaveable { mutableStateOf(s.background == KeyboardBackground.IMAGE) }
    LaunchedEffect(s.background) {
        if (s.background == KeyboardBackground.IMAGE) imageMode = true
    }

    SettingsPage(stringResource(R.string.set_appearance_title), onBack) {
        item(key = "preview") {
            KeyboardPreview(
                settings = s,
                spaceLabel = languageName(s.activeLanguage),
                modifier = Modifier.fillMaxWidth(),
                backgroundImage = previewImage,
            )
        }

        // Icon pack / Simge paketi
        item { GroupHeader(stringResource(R.string.set_icon_pack_header)) }
        item(key = "icon-packs") {
            IconPackGrid(selected = s.iconPack, onSelect = { p -> controller.set { it.copy(iconPack = p) } })
        }
        item { FootNote(stringResource(R.string.set_icon_pack_note)) }

        // Theme / Tema
        item { GroupHeader(stringResource(R.string.set_theme_header)) }
        item {
            val modes = listOf(ThemeMode.SYSTEM, ThemeMode.DARK, ThemeMode.LIGHT)
            Segmented(
                options = modes.map { themeLabel(it) },
                selected = modes.indexOf(s.themeMode),
                onSelect = { i -> controller.set { it.copy(themeMode = modes[i]) } },
            )
        }

        // Colour / Renk
        item { GroupHeader(stringResource(R.string.set_colour_header)) }
        item {
            PlainCard {
                SchemeSwatches(
                    selected = s.colorScheme,
                    dynamic = s.dynamicColor,
                    // Picking a swatch means "this colour", so it also leaves wallpaper colours.
                    // Bir renge dokunmak "bu renk" demektir; duvar kâğıdı renginden de çıkar.
                    onSelect = { id -> controller.set { it.copy(colorScheme = id, dynamicColor = false) } },
                )
            }
        }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_dynamic_colour), s.dynamicColor,
                        { v -> controller.set { it.copy(dynamicColor = v) } },
                        RubyIcons.Wallpaper, stringResource(R.string.set_dynamic_colour_summary),
                    )
                }
            }
        }

        // Font / Yazı tipi
        item { GroupHeader(stringResource(R.string.set_font_header)) }
        item {
            FontGrid(selected = s.font, onSelect = { f -> controller.set { it.copy(font = f) } })
        }
        item {
            val range = SettingsRules.LABEL_SCALE_RANGE
            SliderCard(
                title = stringResource(R.string.set_label_size),
                value = s.labelScalePercent.toFloat(),
                range = range.first.toFloat()..range.last.toFloat(),
                steps = SettingsRules.sliderSteps(range),
                startLabel = stringResource(R.string.set_small),
                endLabel = stringResource(R.string.set_large),
                valueLabel = { percentLabel(SettingsRules.snapPercent(it, range)) },
                onLive = { v -> controller.preview { it.copy(labelScalePercent = SettingsRules.snapPercent(v, range)) } },
                onCommit = { v -> controller.set { it.copy(labelScalePercent = SettingsRules.snapPercent(v, range)) } },
            )
        }

        // Background / Arka plan
        item { GroupHeader(stringResource(R.string.set_background_header)) }
        item {
            Segmented(
                options = listOf(stringResource(R.string.set_background_theme), stringResource(R.string.set_background_image)),
                selected = if (imageMode) 1 else 0,
                onSelect = { i ->
                    if (i == 0) {
                        imageMode = false
                        controller.set(SettingsRules::useThemeBackground)
                    } else {
                        imageMode = true
                        val next = SettingsRules.useImageBackground(s)
                        if (next != null) controller.set { SettingsRules.useImageBackground(it) ?: it } else onPickImage()
                    }
                },
            )
        }
        if (imageMode) {
            item(key = "bg-image") {
                ImageCard(
                    hasPath = !s.backgroundImagePath.isNullOrBlank(),
                    state = decoded,
                    bitmap = bitmap,
                    onPick = onPickImage,
                    onRemove = {
                        imageMode = false
                        controller.set(SettingsRules::removeBackgroundImage)
                    },
                )
            }
            item(key = "bg-dim") {
                val range = SettingsRules.BACKGROUND_DIM_RANGE
                SliderCard(
                    title = stringResource(R.string.set_background_dim),
                    value = s.backgroundDimPercent.toFloat(),
                    range = range.first.toFloat()..range.last.toFloat(),
                    steps = SettingsRules.sliderSteps(range),
                    startLabel = stringResource(R.string.set_none),
                    endLabel = stringResource(R.string.set_strong),
                    valueLabel = { percentLabel(SettingsRules.snapPercent(it, range)) },
                    enabled = previewImage != null,
                    onLive = { v -> controller.preview { it.copy(backgroundDimPercent = SettingsRules.snapPercent(v, range)) } },
                    onCommit = { v -> controller.set { it.copy(backgroundDimPercent = SettingsRules.snapPercent(v, range)) } },
                )
            }
            item(key = "bg-opacity") {
                val range = SettingsRules.KEY_OPACITY_RANGE
                SliderCard(
                    title = stringResource(R.string.set_key_opacity),
                    value = s.keyOpacityPercent.toFloat(),
                    range = range.first.toFloat()..range.last.toFloat(),
                    steps = SettingsRules.sliderSteps(range),
                    startLabel = stringResource(R.string.set_transparent),
                    endLabel = stringResource(R.string.set_opaque),
                    valueLabel = { percentLabel(SettingsRules.snapPercent(it, range)) },
                    enabled = previewImage != null,
                    onLive = { v -> controller.preview { it.copy(keyOpacityPercent = SettingsRules.snapPercent(v, range)) } },
                    onCommit = { v -> controller.set { it.copy(keyOpacityPercent = SettingsRules.snapPercent(v, range)) } },
                )
            }
        }

        // Size and shape / Boyut ve biçim
        item { Spacer(Modifier.height(4.dp)) }
        item {
            SliderCard(
                title = stringResource(R.string.set_height),
                value = s.heightStep.toFloat(),
                range = 0f..(KeyboardSettings.HEIGHT_STEPS - 1).toFloat(),
                steps = KeyboardSettings.HEIGHT_STEPS - 2,
                startLabel = stringResource(R.string.set_short),
                endLabel = stringResource(R.string.set_tall),
                valueLabel = { heightLabel(it.roundToInt()) },
                onLive = { v -> controller.preview { it.copy(heightStep = v.roundToInt()) } },
                onCommit = { v -> controller.set { it.copy(heightStep = v.roundToInt().coerceIn(0, KeyboardSettings.HEIGHT_STEPS - 1)) } },
            )
        }
        item {
            SliderCard(
                title = stringResource(R.string.set_corners),
                value = s.cornerPercent.toFloat(),
                range = 0f..100f,
                startLabel = stringResource(R.string.set_sharp),
                endLabel = stringResource(R.string.set_round),
                valueLabel = { percentLabel(it.roundToInt()) },
                onLive = { v -> controller.preview { it.copy(cornerPercent = v.roundToInt()) } },
                onCommit = { v -> controller.set { it.copy(cornerPercent = v.roundToInt().coerceIn(0, 100)) } },
            )
        }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_key_borders), s.keyBorders, { v -> controller.set { it.copy(keyBorders = v) } },
                        SettingsIcons.BorderStyle, stringResource(R.string.set_key_borders_summary),
                    )
                }
            }
        }

        // One-handed / Tek el
        item { GroupHeader(stringResource(R.string.set_one_handed_header)) }
        item {
            val modes = listOf(OneHandedMode.OFF, OneHandedMode.LEFT, OneHandedMode.RIGHT)
            Segmented(
                options = listOf(
                    stringResource(R.string.set_off),
                    stringResource(R.string.set_one_handed_left),
                    stringResource(R.string.set_one_handed_right),
                ),
                selected = modes.indexOf(s.oneHanded),
                onSelect = { i -> controller.set { it.copy(oneHanded = modes[i]) } },
            )
        }

        // Landscape / Yatay ekran
        item { GroupHeader(stringResource(R.string.set_landscape_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_landscape_split), s.landscapeSplitInFullscreen,
                        { v -> controller.set { it.copy(landscapeSplitInFullscreen = v) } },
                        SettingsIcons.Smartphone, stringResource(R.string.set_landscape_split_summary),
                    )
                }
            }
        }

        // Motion / Hareket
        item { GroupHeader(stringResource(R.string.set_motion_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_animations), s.animations, { v -> controller.set { it.copy(animations = v) } },
                        SettingsIcons.Animation, stringResource(R.string.set_animations_summary),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Colour swatches / Renk örnekleri
// ---------------------------------------------------------------------------------------------

/**
 * Five round swatches, each the scheme's accent for the current light/dark mode; the chosen one gets a ring and a
 * check. Faded while wallpaper colours are on, since the scheme is then not in use.
 * Beş yuvarlak örnek, her biri şemanın o anki açık/koyu vurgusu; seçilene halka ve onay işareti. Duvar kâğıdı
 * renkleri açıkken şema kullanılmadığı için soluk görünür.
 */
@Composable
private fun SchemeSwatches(selected: ColorSchemeId, dynamic: Boolean, onSelect: (ColorSchemeId) -> Unit) {
    val c = RubyTheme.colors
    val dark = RubyTheme.isDark
    val selectedText = stringResource(R.string.set_selected)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 14.dp)
            .alpha(if (dynamic) 0.38f else 1f),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        ColorSchemeId.entries.forEach { id ->
            val pair = RubyColorSchemes.getValue(id)
            val scheme = if (dark) pair.first else pair.second
            val isSel = id == selected && !dynamic
            val name = schemeLabel(id)
            Column(
                Modifier
                    .weight(1f)
                    .clip(RubyTheme.corners.shape(16.dp))
                    .selectable(selected = isSel, role = Role.RadioButton, onClick = { onSelect(id) })
                    .semantics { if (isSel) contentDescription = "$name, $selectedText" }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .then(if (isSel) Modifier.border(2.dp, c.yazi, CircleShape) else Modifier)
                        .padding(if (isSel) 5.dp else 0.dp)
                        .clip(CircleShape)
                        .background(scheme.vurgu),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSel) Icon(RubyIcons.Check, null, tint = scheme.vurguUstu, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal),
                    color = if (isSel) c.yazi else c.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Font tiles / Yazı tipi kutucukları
// ---------------------------------------------------------------------------------------------

/** 2×2 tiles, each sample rendered in its own font so the choice is seen, not read. / Her örnek kendi yazı tipinde. */
@Composable
private fun FontGrid(selected: KeyboardFont, onSelect: (KeyboardFont) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KeyboardFont.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { font ->
                    FontTile(font, font == selected, { onSelect(font) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FontTile(font: KeyboardFont, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = RubyTheme.colors
    val shape = RubyTheme.corners.shape(20.dp)
    Column(
        modifier
            .heightIn(min = 88.dp)
            .clip(shape)
            .background(if (selected) c.ton else c.yuzey1)
            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) c.vurgu else c.kenar.copy(alpha = 0.6f)), shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(R.string.set_font_sample),
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = font.fontFamily(), fontSize = 20.sp),
            color = if (selected) c.tonUstu else c.yazi,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            fontLabel(font),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            color = if (selected) c.tonUstu else c.yazi2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Background image card / Arka plan resmi kartı
// ---------------------------------------------------------------------------------------------

@Composable
private fun ImageCard(
    hasPath: Boolean,
    state: BackgroundBitmap,
    bitmap: ImageBitmap?,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = RubyTheme.colors
    PlainCard {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val thumbShape = RubyTheme.corners.shape(12.dp)
            Box(
                Modifier
                    .width(104.dp)
                    .height(68.dp)
                    .clip(thumbShape)
                    .background(c.yuzey3),
                contentAlignment = Alignment.Center,
            ) {
                if (hasPath && bitmap != null) {
                    Image(bitmap, null, Modifier.fillMaxWidth().height(68.dp), contentScale = ContentScale.Crop)
                } else {
                    Icon(RubyIcons.PhotoLibrary, null, tint = c.yazi2, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                val note = when {
                    !hasPath -> stringResource(R.string.set_no_image)
                    state == BackgroundBitmap.Missing -> stringResource(R.string.set_image_missing)
                    else -> null
                }
                if (note != null) {
                    Text(note, style = MaterialTheme.typography.bodySmall, color = c.yazi2)
                    Spacer(Modifier.height(8.dp))
                }
                Button(
                    onClick = onPick,
                    modifier = Modifier.height(40.dp),
                    shape = RubyTheme.corners.pill,
                    colors = ButtonDefaults.buttonColors(containerColor = c.vurgu, contentColor = c.vurguUstu),
                ) {
                    Text(
                        stringResource(if (hasPath) R.string.set_change_image else R.string.set_pick_image),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center,
                    )
                }
                if (hasPath) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRemove,
                        modifier = Modifier.height(40.dp),
                        shape = RubyTheme.corners.pill,
                        border = BorderStroke(1.dp, c.kenar),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.yazi),
                    ) {
                        Icon(RubyIcons.Delete, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.set_remove_image), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
