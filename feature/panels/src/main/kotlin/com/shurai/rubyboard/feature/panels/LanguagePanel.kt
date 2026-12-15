// Language list opened by long-pressing space (Figma K20): a tonal card with each enabled language and its
// layout, the active one filled with vurgu; then language settings and, if any, other keyboards.
// Boşluğa uzun basınca açılan dil listesi (Figma K20): her etkin dil ve düzeniyle tonlu bir kart, etkin olan
// vurgu ile dolu; ardından dil ayarları ve varsa diğer klavyeler.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.TurkishLayout

@Composable
fun LanguagePanel(
    state: KeyboardState,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    ProvideSurfaceAlpha(settings) { LanguageContent(state, settings, onAction, modifier) }
}

@Composable
private fun LanguageContent(
    state: KeyboardState,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier,
) {
    val colors = RubyTheme.colors
    // Tapping outside the card closes the list, like dismissing a popup.
    // Kartın dışına dokunmak listeyi kapatır, açılır pencereyi kapatır gibi.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                onAction(KeyAction.ClosePanel)
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(8.dp)
                // The card scales in from its bottom edge: it was opened from the space bar below.
                // Kart alt kenarından ölçeklenerek gelir: alttaki boşluk tuşundan açıldı.
                .entrance(dy = 12.dp, fromScale = 0.92f, origin = TransformOrigin(0.5f, 1f))
                .widthIn(min = 220.dp, max = 320.dp)
                .clip(RubyTheme.corners.shape(16.dp))
                .background(colors.ton.asSurface())
                // Swallow taps on the card's padding so they do not close the panel.
                // Kartın kenar boşluğuna dokunuşları yut ki panel kapanmasın.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            settings.languages.forEach { lang ->
                val active = lang == state.language
                LanguageRow(
                    icon = if (active) PanelIcons.Check else PanelIcons.Language,
                    title = stringResource(languageName(lang)),
                    subtitle = stringResource(layoutName(lang, settings.turkishLayout)),
                    selected = active,
                    onClick = { onAction(KeyAction.SwitchLanguage(lang)) },
                )
            }
            LanguageRow(
                icon = PanelIcons.Settings,
                title = stringResource(R.string.panel_lang_settings),
                subtitle = null,
                selected = false,
                onClick = { onAction(KeyAction.OpenSettings) },
            )
            if (state.canSwitchIme) {
                LanguageRow(
                    icon = PanelIcons.Keyboard,
                    title = stringResource(R.string.panel_lang_other_ime),
                    subtitle = null,
                    selected = false,
                    onClick = { onAction(KeyAction.SwitchIme) },
                )
            }
        }
    }
}

private fun languageName(lang: Language): Int = when (lang) {
    Language.TR -> R.string.panel_lang_tr
    Language.EN -> R.string.panel_lang_en
}

private fun layoutName(lang: Language, turkish: TurkishLayout): Int = when (lang) {
    Language.TR -> when (turkish) {
        TurkishLayout.F -> R.string.panel_lang_layout_f
        TurkishLayout.EN_Q -> R.string.panel_lang_layout_en_q
        TurkishLayout.Q -> R.string.panel_lang_layout_q
    }
    Language.EN -> R.string.panel_lang_layout_qwerty
}

@Composable
private fun LanguageRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val fg by animateColorAsState(if (selected) colors.vurguUstu else colors.tonUstu, fadeSpec(), label = "langFg")
    val bg by animateColorAsState(
        if (selected) colors.vurgu else colors.tonUstu.copy(alpha = 0f),
        fadeSpec(),
        label = "langBg",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressFill by animateColorAsState(
        colors.tonUstu.copy(alpha = if (pressed && !selected) 0.10f else 0f),
        fadeSpec(MotionMs.FAST),
        label = "langPress",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (subtitle != null) 52.dp else 44.dp)
            .pressScale(pressed, 0.97f)
            .clip(RubyTheme.corners.shape(12.dp))
            .background(bg)
            .background(pressFill)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = fg,
                    maxLines = 1,
                )
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun LanguagePanelPreview() = PanelPreviewFrame {
    LanguagePanel(
        KeyboardState(language = Language.EN, canSwitchIme = true),
        KeyboardSettings(),
        {},
        Modifier.fillMaxSize().height(216.dp),
    )
}
