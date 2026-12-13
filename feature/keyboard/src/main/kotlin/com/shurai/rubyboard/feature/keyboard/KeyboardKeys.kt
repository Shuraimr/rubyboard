// The key area (Figma "Klavye · tuş alanı" 228:2261, screens K01–K29). Keys are placed by a custom
// Layout from precomputed geometry; one pointer handler drives every gesture; previews, popups and
// the glide trail are drawn on top and may overflow upward into the strip.
// Tuş alanı (Figma "Klavye · tuş alanı" 228:2261, K01–K29 ekranları). Tuşlar önceden hesaplanmış
// geometriden özel Layout ile yerleşir; tek işaretçi işleyicisi bütün hareketleri sürer; önizleme,
// açılır ve glide izi üstte çizilir ve yukarı, şeride taşabilir.
package com.shurai.rubyboard.feature.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import com.shurai.rubyboard.core.designsystem.icon.KeyboardIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.EnterKind
import com.shurai.rubyboard.core.model.FieldType
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.KeyboardState
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.OneHandedMode
import com.shurai.rubyboard.core.model.ShiftState
import com.shurai.rubyboard.feature.keyboard.layout.KeyKind
import com.shurai.rubyboard.feature.keyboard.layout.KeyboardLayouts
import com.shurai.rubyboard.feature.keyboard.layout.LayoutParams
import kotlin.math.roundToInt

/** Key heights per height step, 46 dp = Figma normal. / Yükseklik adımına göre tuş yüksekliği; 46 dp normal. */
internal val KEY_HEIGHTS_DP = floatArrayOf(38f, 42f, 46f, 50f, 56f)
internal const val H_GAP_DP = 4f
internal const val V_GAP_DP = 8f
internal const val PADDING_DP = 4f

/** Width of the keys in one-handed mode (Figma "TR-Q dar": 304 of 390). / Tek elde tuş genişliği. */
internal const val ONE_HANDED_FRACTION = 304f / 390f

/**
 * The keyboard's key area. Stateless: reads [state] and [settings], reports everything through [onAction]
 * (the IME controller owns the state). Height follows [KeyboardSettings.heightStep]; the navigation-bar
 * inset is the caller's job.
 *
 * Klavyenin tuş alanı. Durumsuz: [state] ve [settings]'i okur, her şeyi [onAction] ile bildirir (durum IME
 * denetleyicisindedir). Yükseklik [KeyboardSettings.heightStep]'e uyar; gezinme çubuğu boşluğu çağıranın işi.
 */
@Composable
fun KeyboardKeys(
    state: KeyboardState,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val currentOnAction by rememberUpdatedState(onAction)
    val upper = state.page == KeyPage.LETTERS && state.shift != ShiftState.OFF
    val params = LayoutParams(
        language = state.language,
        turkishLayout = settings.turkishLayout,
        page = state.page,
        field = state.fieldType,
        upper = upper,
        numberRow = settings.numberRow,
        emojiKey = settings.showEmojiKey,
        languageKey = settings.showLanguageKey || state.canSwitchIme,
    )
    val layout = remember(params) { KeyboardLayouts.build(params) }
    val overlay = remember { OverlayState() }
    val handler = remember { TouchHandler(overlay).also { h -> h.emit = { currentOnAction(it) } } }
    val density = LocalDensity.current

    BoxWithConstraints(modifier.fillMaxWidth().background(colors.yuzey1)) {
        val totalWidth = constraints.maxWidth.toFloat()
        val keyHeightDp = KEY_HEIGHTS_DP[settings.heightStep.coerceIn(0, KEY_HEIGHTS_DP.lastIndex)]
        val oneHanded = settings.oneHanded
        val geometry = remember(layout, totalWidth, keyHeightDp, oneHanded, density.density) {
            val regionWidth = if (oneHanded == OneHandedMode.OFF) totalWidth else totalWidth * ONE_HANDED_FRACTION
            KeyGeometry(
                layout = layout,
                totalWidth = totalWidth,
                regionLeft = if (oneHanded == OneHandedMode.RIGHT) totalWidth - regionWidth else 0f,
                regionWidth = regionWidth,
                keyHeight = keyHeightDp * density.density,
                hGap = H_GAP_DP * density.density,
                vGap = V_GAP_DP * density.density,
                padding = PADDING_DP * density.density,
            )
        }
        val pressed: Array<MutableState<Boolean>> = remember(geometry.keys.size) {
            Array(geometry.keys.size) { mutableStateOf(false) }
        }
        overlay.pressed = pressed
        SideEffect {
            handler.density = density.density
            handler.settings = settings
            handler.state = state
            handler.updateGeometry(geometry)
        }

        val heightDp = with(density) { geometry.totalHeight.toDp() }
        val widthDp = with(density) { totalWidth.toDp() }
        Box(
            Modifier
                .size(widthDp, heightDp)
                .pointerInput(handler) { with(handler) { run() } },
        ) {
            KeysLayout(geometry) {
                val texts = rememberKeyTexts()
                geometry.keys.forEachIndexed { i, keyDef ->
                    key(i, keyDef.kind) {
                        KeyView(
                            key = keyDef,
                            index = i,
                            pressed = pressed[i],
                            overlay = overlay,
                            shift = state.shift,
                            enterKind = state.enterKind,
                            page = state.page,
                            language = state.language,
                            keyBorders = settings.keyBorders,
                            texts = texts,
                            onA11yClick = {
                                currentOnAction(handler.tapAction(keyDef) ?: KeyAction.Shift)
                            },
                        )
                    }
                }
            }
            if (oneHanded != OneHandedMode.OFF) {
                OneHandedButtons(
                    mode = oneHanded,
                    freeWidth = with(density) { (totalWidth - geometry.regionWidth).toDp() },
                    totalWidth = widthDp,
                    height = heightDp,
                    onAction = { currentOnAction(it) },
                )
            }
            KeyOverlay(geometry = geometry, overlay = overlay, settings = settings, modifier = Modifier.size(widthDp, heightDp))
        }
    }
}

/** Places each key at its precomputed rectangle. / Her tuşu önceden hesaplanmış dikdörtgenine yerleştirir. */
@Composable
private fun KeysLayout(geometry: KeyGeometry, content: @Composable () -> Unit) {
    Layout(content = content) { measurables, constraints ->
        val placeables = measurables.mapIndexed { i, m ->
            val l = geometry.left[i].roundToInt()
            val t = geometry.top[i].roundToInt()
            val w = (geometry.right[i].roundToInt() - l).coerceAtLeast(0)
            val h = (geometry.bottom[i].roundToInt() - t).coerceAtLeast(0)
            m.measure(Constraints.fixed(w, h))
        }
        layout(constraints.maxWidth, geometry.totalHeight.roundToInt()) {
            placeables.forEachIndexed { i, p ->
                p.place(geometry.left[i].roundToInt(), geometry.top[i].roundToInt())
            }
        }
    }
}

/** Free-side buttons of one-handed mode (Figma K25). / Tek el modunun boş taraf düğmeleri (Figma K25). */
@Composable
private fun OneHandedButtons(
    mode: OneHandedMode,
    freeWidth: androidx.compose.ui.unit.Dp,
    totalWidth: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    onAction: (KeyAction) -> Unit,
) {
    val x = if (mode == OneHandedMode.RIGHT) 0.dp else totalWidth - freeWidth
    Column(
        modifier = Modifier
            .offset { IntOffset(x.roundToPx(), 0) }
            .size(freeWidth, height),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val other = if (mode == OneHandedMode.LEFT) OneHandedMode.RIGHT else OneHandedMode.LEFT
        SideButton(KeyboardIcons.OpenInFull, stringResource(R.string.kb_one_handed_full)) {
            onAction(KeyAction.KeyDownFeedback)
            onAction(KeyAction.SetOneHanded(OneHandedMode.OFF))
        }
        SideButton(KeyboardIcons.SwapHoriz, stringResource(R.string.kb_one_handed_switch)) {
            onAction(KeyAction.KeyDownFeedback)
            onAction(KeyAction.SetOneHanded(other))
        }
    }
}

@Composable
private fun SideButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    val colors = RubyTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.yuzey3)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.yazi, modifier = Modifier.size(20.dp))
    }
}

// ---- Previews / Önizlemeler ----

@Preview(widthDp = 390, heightDp = 320, name = "TR-Q")
@Composable
private fun KeyboardKeysPreview() {
    RubyTheme(dark = true) {
        Box(Modifier.background(RubyTheme.colors.zemin)) {
            KeyboardKeys(
                state = KeyboardState(language = Language.TR),
                settings = KeyboardSettings(),
                onAction = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 320, name = "E-posta · tek el sağ · açık")
@Composable
private fun KeyboardKeysEmailPreview() {
    RubyTheme(dark = false) {
        Box(Modifier.background(RubyTheme.colors.zemin)) {
            KeyboardKeys(
                state = KeyboardState(
                    language = Language.TR,
                    fieldType = FieldType.EMAIL,
                    enterKind = EnterKind.SEND,
                    shift = ShiftState.ONCE,
                ),
                settings = KeyboardSettings(oneHanded = OneHandedMode.RIGHT, numberRow = true),
                onAction = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
