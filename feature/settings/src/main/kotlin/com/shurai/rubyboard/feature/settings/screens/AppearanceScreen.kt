// A05 Appearance: live keyboard preview, theme segment, colour source, height and corner sliders, key borders,
// one-handed default. Sliders preview while dragging (the whole page re-themes) and save once on release.
// A05 Görünüm: canlı klavye önizlemesi, tema segmenti, renk kaynağı, yükseklik ve köşe kaydırıcıları, tuş kenarı,
// tek el varsayılanı. Kaydırıcılar sürüklerken önizler (tüm sayfa yeniden temalanır), bırakınca bir kez kaydeder.
package com.shurai.rubyboard.feature.settings.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.shurai.rubyboard.core.designsystem.icon.SettingsIcons
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.OneHandedMode
import com.shurai.rubyboard.core.model.ThemeMode
import com.shurai.rubyboard.feature.settings.R
import com.shurai.rubyboard.feature.settings.SettingsController
import com.shurai.rubyboard.feature.settings.ui.ChoiceChips
import com.shurai.rubyboard.feature.settings.ui.GroupCard
import com.shurai.rubyboard.feature.settings.ui.GroupHeader
import com.shurai.rubyboard.feature.settings.ui.KeyboardPreview
import com.shurai.rubyboard.feature.settings.ui.Segmented
import com.shurai.rubyboard.feature.settings.ui.SettingsPage
import com.shurai.rubyboard.feature.settings.ui.SliderCard
import com.shurai.rubyboard.feature.settings.ui.SwitchRow
import kotlin.math.roundToInt

@Composable
internal fun AppearanceScreen(controller: SettingsController, onBack: () -> Unit) {
    val s = controller.current
    SettingsPage(stringResource(R.string.set_appearance_title), onBack) {
        item(key = "preview") {
            KeyboardPreview(settings = s, spaceLabel = languageName(s.activeLanguage), modifier = Modifier.fillMaxWidth())
        }
        item { GroupHeader(stringResource(R.string.set_theme_header)) }
        item {
            val modes = listOf(ThemeMode.SYSTEM, ThemeMode.DARK, ThemeMode.LIGHT)
            Segmented(
                options = modes.map { themeLabel(it) },
                selected = modes.indexOf(s.themeMode),
                onSelect = { i -> controller.set { it.copy(themeMode = modes[i]) } },
            )
        }
        item { GroupHeader(stringResource(R.string.set_colour_header)) }
        item {
            ChoiceChips(
                options = listOf(stringResource(R.string.set_colour_tela), stringResource(R.string.set_colour_dynamic)),
                selected = setOf(if (s.dynamicColor) 1 else 0),
                onToggle = { i -> controller.set { it.copy(dynamicColor = i == 1) } },
            )
        }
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
    }
}
