// Assembles the keyboard window: strip on top, then either the key area or a panel of the same height.
// Why the key-area height is remembered: panels replace the keys and must not make the keyboard jump.
//
// Klavye penceresini birleştirir: üstte şerit, altında tuş alanı ya da aynı yükseklikte bir panel.
// Neden tuş alanı yüksekliği hatırlanır: paneller tuşların yerine geçer ve klavyeyi zıplatmamalı.
package com.shurai.rubyboard.ime

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.shurai.rubyboard.core.model.KeyboardBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import com.shurai.rubyboard.feature.panels.ClipInputStrip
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
        scheme = settings.colorScheme,
        font = settings.font,
        animations = settings.animations,
    ) {
        val density = LocalDensity.current
        // Fallback until the key area has been measured once (4 rows of ~52 dp). / Ölçülene kadar yedek yükseklik.
        var keyAreaPx by remember { mutableIntStateOf(with(density) { 216.dp.roundToPx() }) }
        val panelHeight = with(density) { keyAreaPx.toDp() }
        val search = state.emojiSearchQuery

        val colors = RubyTheme.colors
        val image = if (settings.background == KeyboardBackground.IMAGE) {
            rememberBackground(settings.backgroundImagePath)
        } else {
            null
        }
        val animate = RubyTheme.animationsEnabled

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.yuzey1),
        ) {
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                // Darkening with the theme's base colour keeps keys readable on any picture.
                // Temanın zemin rengiyle karartma, tuşları her resimde okunaklı tutar.
                Box(
                    Modifier
                        .matchParentSize()
                        .background(colors.zemin.copy(alpha = settings.backgroundDimPercent / 100f)),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                val clipInput = state.clipInput
                if (clipInput != null) {
                    ClipInputStrip(input = clipInput, items = clips, onAction = onAction, modifier = Modifier.fillMaxWidth(), settings = settings)
                } else if (search != null) {
                    EmojiSearchStrip(query = search, onAction = onAction, modifier = Modifier.fillMaxWidth(), settings = settings)
                } else {
                    KeyboardStrip(state = state, settings = settings, onAction = onAction, modifier = Modifier.fillMaxWidth())
                }
                val panelModifier = Modifier.fillMaxWidth().height(panelHeight)
                val shown = if (search != null || state.clipInput != null) null else state.panel
                AnimatedContent(
                    targetState = shown,
                    transitionSpec = {
                        if (animate) {
                            (fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 24 }) togetherWith fadeOut(tween(90))
                        } else {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        }
                    },
                    label = "panel",
                ) { panel ->
                    when (panel) {
                        Panel.EMOJI -> EmojiPanel(
                            recents = emojiRecents,
                            skinTone = skinTone,
                            onAction = onAction,
                            onSkinTone = onSkinTone,
                            modifier = panelModifier,
                            settings = settings,
                        )
                        Panel.CLIPBOARD -> ClipboardPanel(items = clips, settings = settings, onAction = onAction, modifier = panelModifier)
                        Panel.TEXT_EDIT -> TextEditPanel(state = state, onAction = onAction, modifier = panelModifier, settings = settings)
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
    }
}

/**
 * Decodes the copied background picture once per path, off the main thread, at most ~1440 px wide.
 * Kopyalanan arka plan resmini yol başına bir kez, ana iş parçacığı dışında, en çok ~1440 px genişlikte çözer.
 */
@Composable
private fun rememberBackground(path: String?): ImageBitmap? {
    val image by produceState<ImageBitmap?>(initialValue = null, path) {
        value = if (path == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(path, bounds)
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= 1440) sample *= 2
                    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return image
}
