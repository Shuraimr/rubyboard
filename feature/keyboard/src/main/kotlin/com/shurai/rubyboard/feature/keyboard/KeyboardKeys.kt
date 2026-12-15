// The key area (Figma "Klavye · tuş alanı" 228:2261, screens K01–K29). Keys are placed by a custom
// Layout from precomputed geometry; one pointer handler drives every gesture; previews, popups and
// the glide trail are drawn on top and may overflow upward into the strip.
// Tuş alanı (Figma "Klavye · tuş alanı" 228:2261, K01–K29 ekranları). Tuşlar önceden hesaplanmış
// geometriden özel Layout ile yerleşir; tek işaretçi işleyicisi bütün hareketleri sürer; önizleme,
// açılır ve glide izi üstte çizilir ve yukarı, şeride taşabilir.
package com.shurai.rubyboard.feature.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import com.shurai.rubyboard.core.designsystem.icon.KeyboardIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.designsystem.theme.fontFamily
import com.shurai.rubyboard.core.model.EnterKind
import com.shurai.rubyboard.core.model.FieldType
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.KeyboardState
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.OneHandedMode
import com.shurai.rubyboard.core.model.ShiftState
import com.shurai.rubyboard.feature.keyboard.layout.KeyKind
import com.shurai.rubyboard.feature.keyboard.layout.KeyboardLayouts
import com.shurai.rubyboard.feature.keyboard.layout.LayoutParams
import kotlin.math.roundToInt

/**
 * Key heights per height step (0 very short … 4 very tall). Round 2: keys felt small, so normal is 54 dp.
 * Yükseklik adımına göre tuş yüksekliği. 2. tur: tuşlar küçük geliyordu, normal artık 54 dp.
 */
internal val KEY_HEIGHTS_DP = floatArrayOf(44f, 49f, 54f, 59f, 65f)
internal const val NORMAL_KEY_HEIGHT_DP = 54f

// Narrower gaps and edges give the letters the width back. / Dar boşluk ve kenar genişliği harflere verir.
internal const val H_GAP_DP = 3.5f
internal const val V_GAP_DP = 6f
internal const val PADDING_DP = 3f

/** Width of the keys in one-handed mode (Figma "TR-Q dar": 304 of 390). / Tek elde tuş genişliği. */
internal const val ONE_HANDED_FRACTION = 304f / 390f

/** Base label sizes in sp before [KeyboardSettings.labelScalePercent]. / Ölçekten önce temel etiket boyları. */
internal const val LETTER_LABEL_SP = 24f
internal const val FUNCTION_LABEL_SP = 16f
internal const val SPACE_LABEL_SP = 14f
internal const val HINT_LABEL_SP = 10f

/**
 * The keyboard's key area. Stateless: reads [state] and [settings], reports everything through [onAction]
 * (the IME controller owns the state). Height follows [KeyboardSettings.heightStep]; the navigation-bar
 * inset is the caller's job. The root is transparent: the app paints the theme surface or the image.
 *
 * Klavyenin tuş alanı. Durumsuz: [state] ve [settings]'i okur, her şeyi [onAction] ile bildirir (durum IME
 * denetleyicisindedir). Yükseklik [KeyboardSettings.heightStep]'e uyar; gezinme çubuğu boşluğu çağıranın işi.
 * Kök saydamdır: tema yüzeyini ya da resmi uygulama boyar.
 */
@Composable
fun KeyboardKeys(
    state: KeyboardState,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnAction by rememberUpdatedState(onAction)
    val animate = RubyTheme.animationsEnabled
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
        turkishEnabled = Language.TR in settings.languages,
        hints = settings.keyHints,
    )
    val layout = remember(params) { KeyboardLayouts.build(params) }
    val overlay = remember { OverlayState() }
    val handler = remember { TouchHandler(overlay).also { h -> h.emit = { currentOnAction(it) } } }
    val density = LocalDensity.current
    val fontFamily = remember(settings.font) { settings.font.fontFamily() }
    val labelScale = settings.labelScalePercent.coerceIn(50, 200) / 100f
    // Over an image the key surfaces let it show through. / Resim üstünde tuş yüzeyleri onu gösterir.
    val surfaceAlpha = if (settings.background == KeyboardBackground.IMAGE) {
        settings.keyOpacityPercent.coerceIn(0, 100) / 100f
    } else {
        1f
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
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

        val pageFade = rememberPageFade(state.page, animate)
        val regionMotion = rememberRegionMotion(oneHanded, geometry, animate)

        val heightDp = with(density) { geometry.totalHeight.toDp() }
        val widthDp = with(density) { totalWidth.toDp() }
        Box(
            Modifier
                .size(widthDp, heightDp)
                .pointerInput(handler) { with(handler) { run() } },
        ) {
            KeysLayout(
                geometry = geometry,
                // Page fade and one-handed resize are layer transforms: no relayout per frame.
                // Sayfa geçişi ve tek el boyutlanması katman dönüşümü: karede yeniden yerleşim yok.
                modifier = Modifier.graphicsLayer {
                    alpha = pageFade.value
                    val q = regionMotion.progress.value
                    if (q < 1f) {
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        scaleX = regionMotion.startScale + (1f - regionMotion.startScale) * q
                        translationX = regionMotion.startTranslation * (1f - q)
                    } else {
                        scaleX = 1f
                        translationX = 0f
                    }
                },
            ) {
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
                            fontFamily = fontFamily,
                            labelScale = labelScale,
                            surfaceAlpha = surfaceAlpha,
                            animate = animate,
                            onA11yClick = {
                                currentOnAction(handler.tapAction(keyDef) ?: KeyAction.Shift)
                            },
                        )
                    }
                }
            }
            OneHandedSide(
                mode = oneHanded,
                freeWidth = with(density) { (totalWidth - geometry.regionWidth).toDp() },
                totalWidth = widthDp,
                height = heightDp,
                surfaceAlpha = surfaceAlpha,
                animate = animate,
                onAction = { currentOnAction(it) },
            )
            KeyOverlay(
                geometry = geometry,
                overlay = overlay,
                settings = settings,
                fontFamily = fontFamily,
                labelScale = labelScale,
                animate = animate,
                modifier = Modifier.size(widthDp, heightDp),
            )
        }
    }
}

/**
 * Quick fade-in of a new page (letters ↔ symbols ↔ numbers). A fresh Animatable per page starts dim in the
 * same frame the new keys appear, so there is no one-frame flash.
 * Yeni sayfanın hızlı belirişi (harf ↔ sembol ↔ sayı). Her sayfaya yeni Animatable, yeni tuşlarla aynı karede
 * soluk başlar; tek karelik parlama olmaz.
 */
@Composable
private fun rememberPageFade(page: KeyPage, animate: Boolean): Animatable<Float, AnimationVector1D> {
    val last = remember { arrayOf(page) }
    val fade = remember(page) { Animatable(if (animate && last[0] != page) PAGE_FADE_FROM else 1f) }
    SideEffect { last[0] = page }
    LaunchedEffect(fade) {
        if (fade.value < 1f) fade.animateTo(1f, tween(PAGE_FADE_MS, easing = LinearOutSlowInEasing))
    }
    return fade
}

private const val PAGE_FADE_FROM = 0.25f
private const val PAGE_FADE_MS = 120

/** Layer transform that morphs the old key band into the new one. / Eski tuş bandını yenisine dönüştüren katman. */
private class RegionMotion(
    val startScale: Float,
    val startTranslation: Float,
    val progress: Animatable<Float, AnimationVector1D>,
)

/**
 * One-handed on/off/swap: the keys are laid out once at the target band, then a graphicsLayer scale and
 * translation start them where the old band was and spring to identity.
 * Tek el aç/kapa/değiştir: tuşlar hedef banda bir kez yerleşir; graphicsLayer ölçek ve kaydırması onları eski
 * bandın yerinden başlatıp yaylanarak kimliğe getirir.
 */
@Composable
private fun rememberRegionMotion(mode: OneHandedMode, g: KeyGeometry, animate: Boolean): RegionMotion {
    val last = remember { floatArrayOf(-1f, -1f, -1f) } // mode ordinal, left, width
    val motion = remember(mode) {
        val oldLeft = last[1]
        val oldWidth = last[2]
        val changed = animate && last[0] >= 0f && last[0].toInt() != mode.ordinal && oldWidth > 0f
        if (changed) {
            // x' = s·x + t maps the new band [L1, L1+W1] onto the old [L0, L0+W0].
            // x' = s·x + t yeni bandı [L1, L1+W1] eskisinin [L0, L0+W0] üstüne eşler.
            val s = oldWidth / g.regionWidth
            RegionMotion(s, oldLeft - s * g.regionLeft, Animatable(0f))
        } else {
            RegionMotion(1f, 0f, Animatable(1f))
        }
    }
    SideEffect {
        last[0] = mode.ordinal.toFloat()
        last[1] = g.regionLeft
        last[2] = g.regionWidth
    }
    LaunchedEffect(motion) {
        if (motion.progress.value < 1f) {
            motion.progress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    return motion
}

/** Places each key at its precomputed rectangle. / Her tuşu önceden hesaplanmış dikdörtgenine yerleştirir. */
@Composable
private fun KeysLayout(geometry: KeyGeometry, modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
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

/**
 * Free-side buttons of one-handed mode (Figma K25); fade and grow in after the keys start moving, fade out
 * fast. The last mode/width are kept so the exit animation still has something to draw.
 * Tek el modunun boş taraf düğmeleri (Figma K25); tuşlar kaymaya başlayınca belirip büyür, hızla söner. Çıkış
 * animasyonu çizebilsin diye son mod/genişlik saklanır.
 */
@Composable
private fun OneHandedSide(
    mode: OneHandedMode,
    freeWidth: Dp,
    totalWidth: Dp,
    height: Dp,
    surfaceAlpha: Float,
    animate: Boolean,
    onAction: (KeyAction) -> Unit,
) {
    val lastMode = remember { arrayOf(OneHandedMode.RIGHT) }
    val lastWidth = remember { arrayOf(0.dp) }
    if (mode != OneHandedMode.OFF) {
        lastMode[0] = mode
        lastWidth[0] = freeWidth
    }
    AnimatedVisibility(
        visible = mode != OneHandedMode.OFF,
        enter = if (animate) {
            fadeIn(tween(160, delayMillis = 60)) + scaleIn(tween(200, delayMillis = 60), initialScale = 0.8f)
        } else {
            EnterTransition.None
        },
        exit = if (animate) fadeOut(tween(90)) + scaleOut(tween(90), targetScale = 0.9f) else ExitTransition.None,
    ) {
        OneHandedButtons(lastMode[0], lastWidth[0], totalWidth, height, surfaceAlpha, onAction)
    }
}

@Composable
private fun OneHandedButtons(
    mode: OneHandedMode,
    freeWidth: Dp,
    totalWidth: Dp,
    height: Dp,
    surfaceAlpha: Float,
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
        SideButton(KeyboardIcons.OpenInFull, stringResource(R.string.kb_one_handed_full), surfaceAlpha) {
            onAction(KeyAction.KeyDownFeedback)
            onAction(KeyAction.SetOneHanded(OneHandedMode.OFF))
        }
        SideButton(KeyboardIcons.SwapHoriz, stringResource(R.string.kb_one_handed_switch), surfaceAlpha) {
            onAction(KeyAction.KeyDownFeedback)
            onAction(KeyAction.SetOneHanded(other))
        }
    }
}

@Composable
private fun SideButton(icon: ImageVector, description: String, surfaceAlpha: Float, onClick: () -> Unit) {
    val colors = RubyTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.yuzey3.copy(alpha = colors.yuzey3.alpha * surfaceAlpha))
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.yazi, modifier = Modifier.size(22.dp))
    }
}

// ---- Previews / Önizlemeler ----

@Preview(widthDp = 390, heightDp = 320, name = "TR-Q")
@Composable
private fun KeyboardKeysPreview() {
    RubyTheme(dark = true) {
        Box(Modifier.background(RubyTheme.colors.yuzey1)) {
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
        Box(Modifier.background(RubyTheme.colors.yuzey1)) {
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
