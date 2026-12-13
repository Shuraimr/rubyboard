// Assembles the keyboard window: strip on top, then either the key area or a panel of the same height.
// Why the key-area height is remembered: panels replace the keys and must not make the keyboard jump.
//
// Klavye penceresini birleştirir: üstte şerit, altında tuş alanı ya da aynı yükseklikte bir panel.
// Neden tuş alanı yüksekliği hatırlanır: paneller tuşların yerine geçer ve klavyeyi zıplatmamalı.
package com.shurai.rubyboard.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.ClipItem
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.KeyboardState
import com.shurai.rubyboard.core.model.Panel
import com.shurai.rubyboard.core.model.ThemeMode
import com.shurai.rubyboard.feature.keyboard.KeyboardKeys
import com.shurai.rubyboard.feature.panels.ClipboardPanel
import com.shurai.rubyboard.feature.panels.EmojiPanel
import com.shurai.rubyboard.feature.panels.EmojiSearchStrip
import com.shurai.rubyboard.feature.panels.KeyboardStrip
import com.shurai.rubyboard.feature.panels.LanguagePanel
import com.shurai.rubyboard.feature.panels.TextEditPanel

@Composable
internal fun KeyboardRoot(
    state: KeyboardState,
    settings: KeyboardSettings,
    clips: List<ClipItem>,
    emojiRecents: List<String>,
    skinTone: String?,
    onSkinTone: (String?) -> Unit,
    onAction: (KeyAction) -> Unit,
) {
    RubyTheme(
        dark = when (settings.themeMode) {
            ThemeMode.SYSTEM -> null
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
        },
        dynamic = settings.dynamicColor,
        cornerPercent = settings.cornerPercent,
    ) {
        val density = LocalDensity.current
        // Fallback until the key area has been measured once (4 rows of ~52 dp). / Ölçülene kadar yedek yükseklik.
        var keyAreaPx by remember { mutableIntStateOf(with(density) { 216.dp.roundToPx() }) }
        val panelHeight = with(density) { keyAreaPx.toDp() }
        val search = state.emojiSearchQuery

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(RubyTheme.colors.yuzey1)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            if (search != null) {
                EmojiSearchStrip(query = search, onAction = onAction, modifier = Modifier.fillMaxWidth())
            } else {
                KeyboardStrip(state = state, settings = settings, onAction = onAction, modifier = Modifier.fillMaxWidth())
            }
            val panelModifier = Modifier.fillMaxWidth().height(panelHeight)
            when (if (search != null) null else state.panel) {
                Panel.EMOJI -> EmojiPanel(
                    recents = emojiRecents,
                    skinTone = skinTone,
                    onAction = onAction,
                    onSkinTone = onSkinTone,
                    modifier = panelModifier,
                )
                Panel.CLIPBOARD -> ClipboardPanel(items = clips, settings = settings, onAction = onAction, modifier = panelModifier)
                Panel.TEXT_EDIT -> TextEditPanel(state = state, onAction = onAction, modifier = panelModifier)
                Panel.LANGUAGES -> LanguagePanel(state = state, settings = settings, onAction = onAction, modifier = panelModifier)
                null -> KeyboardKeys(
                    state = state,
                    settings = settings,
                    onAction = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { if (it.height > 0) keyAreaPx = it.height },
                )
            }
        }
    }
}
