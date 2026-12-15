// Emoji search above the letters (Figma K22): a row of matches, then the query pill with a blinking cursor.
// The app routes typed letters into state.emojiSearchQuery; this only shows results and emits PickEmoji.
// Harflerin üstünde emoji arama (Figma K22): eşleşen emojiler satırı, sonra yanıp sönen imleçli sorgu hapı.
// Uygulama yazılan harfleri state.emojiSearchQuery'ye yönlendirir; burası yalnız sonuçları gösterir.
package com.shurai.rubyboard.feature.panels

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.PanelIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyboardSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Total height: results row + query row. / Toplam yükseklik: sonuç satırı + sorgu satırı. */
val EmojiSearchStripHeight = StripHeight * 2

@Composable
fun EmojiSearchStrip(
    query: String,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
    /** For surface opacity over an image background; null = opaque. / Resimli arka planda yüzey opaklığı. */
    settings: KeyboardSettings? = null,
) = ProvideSurfaceAlpha(settings) { EmojiSearchContent(query, onAction, modifier.stripSurface(settings)) }

@Composable
private fun EmojiSearchContent(query: String, onAction: (KeyAction) -> Unit, modifier: Modifier) {
    val colors = RubyTheme.colors
    val animate = RubyTheme.animationsEnabled
    val index by rememberEmojiIndex()
    // Searching ~1900 entries is cheap but still kept off the main thread so typing never stutters.
    // ~1900 girdide arama ucuz ama yazma hiç takılmasın diye yine ana iş parçacığı dışında.
    val results by produceState(emptyList<String>(), index, query) {
        val idx = index ?: return@produceState
        val tone = EmojiRepository.skinTone
        value = withContext(Dispatchers.Default) { idx.searchEmoji(query, 40).map { it.withTone(tone) } }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(results) { if (results.isNotEmpty()) listState.scrollToItem(0) }

    Column(modifier.fillMaxWidth().entrance()) {
        Box(Modifier.fillMaxWidth().height(StripHeight), contentAlignment = Alignment.CenterStart) {
            if (results.isEmpty() && query.isNotBlank() && index != null) {
                Text(
                    text = stringResource(R.string.panel_emoji_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.yazi2,
                    modifier = Modifier.padding(start = 16.dp),
                )
            } else {
                LazyRow(state = listState, modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    items(results, key = { it }) { e ->
                        Box(
                            modifier = Modifier
                                // Results that stay glide to their new slot; new ones fade in.
                                // Kalan sonuçlar yeni yerine kayar; yeniler belirir.
                                .animateItem(
                                    fadeInSpec = if (animate) tween(MotionMs.SHORT) else null,
                                    placementSpec = if (animate) {
                                        spring(0.85f, Spring.StiffnessMediumLow, IntOffset.VisibilityThreshold)
                                    } else {
                                        null
                                    },
                                    fadeOutSpec = null,
                                )
                                .size(48.dp)
                                .clip(RubyTheme.corners.pill)
                                .clickable(role = Role.Button) { onAction(KeyAction.PickEmoji(e)) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(e, fontSize = 26.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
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
                    contentDescription = stringResource(R.string.panel_emoji_search_close),
                    onClick = { onAction(KeyAction.StopEmojiSearch) },
                    size = 44.dp,
                )
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    if (query.isEmpty()) {
                        Cursor()
                        Text(
                            text = stringResource(R.string.panel_emoji_search),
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
                // X clears a typed query first; on an empty field it closes search.
                // X önce yazılan sorguyu siler; boş alanda aramayı kapatır.
                StripIconButton(
                    icon = PanelIcons.Close,
                    contentDescription = stringResource(
                        if (query.isEmpty()) R.string.panel_emoji_search_close else R.string.panel_emoji_search_clear,
                    ),
                    onClick = { onAction(emojiSearchClearAction(query)) },
                    size = 44.dp,
                )
            }
        }
    }
}

/** Blinking text cursor; solid when animations are off. / Yanıp sönen imleç; animasyon kapalıysa sabit. */
@Composable
internal fun Cursor() {
    if (!RubyTheme.animationsEnabled) {
        Box(Modifier.padding(horizontal = 2.dp).width(2.dp).height(20.dp).background(RubyTheme.colors.vurgu))
        return
    }
    val t = rememberInfiniteTransition(label = "cursor")
    val a by t.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 1000
                1f at 0 using LinearEasing
                1f at 500
                0f at 501
                0f at 1000
            },
            RepeatMode.Restart,
        ),
        label = "cursorAlpha",
    )
    Box(
        Modifier
            .padding(horizontal = 2.dp)
            .width(2.dp)
            .height(20.dp)
            .alpha(a)
            .background(RubyTheme.colors.vurgu),
    )
}

@Preview(widthDp = 390)
@Composable
private fun EmojiSearchStripPreview() = PanelPreviewFrame {
    EmojiSearchStrip("kalp", {})
}

