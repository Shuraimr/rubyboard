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
import com.shurai.rubyboard.core.designsystem.icon.PanelIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.designsystem.theme.fontFamily
import com.shurai.rubyboard.core.model.Direction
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
import com.shurai.rubyboard.feature.keyboard.layout.KeyLayout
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

// Landscape, Figma T5-4. Variant 1 (full width, compact): 34 dp keys and 4 dp gaps in a block of at most
// 720 dp, centred: 4 × 34 + 3 × 4 + 2 × 3 = 154 dp, with the 28 dp strip 182 dp = 44 % of a 412 dp screen.
// Variant 2 (split): 38 dp keys in two 312 dp halves at the edges: 4 × 38 + 3 × 4 + 2 × 6 = 176 dp = 43 %;
// the strip moves into the centre gap as the suggestion island, so nothing is added on top.
// Yatay, Figma T5-4. Varyant 1 (tam genişlik, kompakt): en çok 720 dp'lik ortalı blokta 34 dp tuş, 4 dp
// boşluk: 154 dp, 28 dp şeritle 182 dp = 412 dp ekranın %44'ü. Varyant 2 (bölünmüş): kenarlarda iki 312 dp
// yarıda 38 dp tuş: 176 dp = %43; şerit orta boşluğa öneri adası olarak taşınır, üste bir şey eklenmez.
internal const val LANDSCAPE_KEY_HEIGHT_DP = 34f
internal const val LANDSCAPE_GAP_DP = 4f
internal const val LANDSCAPE_PADDING_DP = 3f
internal const val LANDSCAPE_MAX_WIDTH_DP = 720f
internal const val SPLIT_KEY_HEIGHT_DP = 38f
internal const val SPLIT_GAP_DP = 4f
internal const val SPLIT_PADDING_DP = 6f
internal const val SPLIT_HALF_WIDTH_DP = 312f

/** The suggestion island (176 dp in Figma) always fits between the halves. / Öneri adası yarıların arasına hep sığar. */
internal const val SPLIT_MIN_GAP_DP = 176f

/** Landscape side buttons (undo, cursor, hide). / Yatay yan düğmeler (geri al, imleç, gizle). */
private val SIDE_BUTTON_SIZE = 40.dp
private val SIDE_ICON_SIZE = 20.dp

/** Pages that split; the number and phone pads stay whole. / Bölünen sayfalar; sayı ve telefon takımı bütün kalır. */
internal fun splitsPage(page: KeyPage): Boolean =
    page == KeyPage.LETTERS || page == KeyPage.SYMBOLS_1 || page == KeyPage.SYMBOLS_2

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
 *
 * @param landscape compact landscape keys (Figma T5-4 Variant 1): 34 dp keys in a centred block of at most
 *   720 dp, undo / cursor / hide buttons at the sides. Height step, number row setting and one-handed mode are
 *   ignored. / Kompakt yatay tuşlar (Varyant 1): en çok 720 dp ortalı blokta 34 dp tuş, yanlarda geri al /
 *   imleç / gizle. Yükseklik adımı, sayı satırı ayarı ve tek el yok sayılır.
 * @param split split keyboard (Variant 2): letters and symbols in two 38 dp thumb halves at the edges; implies
 *   the compact landscape rules. The number and phone pads stay whole (Variant 1). / Bölünmüş klavye
 *   (Varyant 2): harf ve semboller kenarlarda iki 38 dp başparmak yarısında; kompakt yatay kuralları da
 *   geçerli. Sayı ve telefon takımı bütün kalır (Varyant 1).
 * @param centre drawn in the empty centre between the split halves, full key-area height (the suggestion
 *   island); only shown while the page is split. Touches there never reach the keys. / Bölünmüş yarıların
 *   arasındaki boş ortaya, tuş alanı yüksekliğinde çizilir (öneri adası); yalnız sayfa bölünmüşken görünür.
 *   Oradaki dokunuşlar tuşlara gitmez.
 */
@Composable
fun KeyboardKeys(
    state: KeyboardState,
    settings: KeyboardSettings,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
    landscape: Boolean = false,
    split: Boolean = false,
    centre: @Composable () -> Unit = {},
) {
    val currentOnAction by rememberUpdatedState(onAction)
    val animate = RubyTheme.animationsEnabled
    val upper = state.page == KeyPage.LETTERS && state.shift != ShiftState.OFF
    val compact = landscape || split
    val splitActive = split && splitsPage(state.page)
    val params = LayoutParams(
        language = state.language,
        turkishLayout = settings.turkishLayout,
        page = state.page,
        field = state.fieldType,
        upper = upper,
        // Landscape has no room for the optional number row (passwords still get it).
        // Yatayda isteğe bağlı sayı satırına yer yok (şifre alanı yine alır).
        numberRow = settings.numberRow && !compact,
        emojiKey = settings.showEmojiKey,
        split = splitActive,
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
        val oneHanded = if (compact) OneHandedMode.OFF else settings.oneHanded
        val geometry = remember(layout, totalWidth, keyHeightDp, oneHanded, compact, density.density) {
            keyGeometry(layout, totalWidth, keyHeightDp, oneHanded, compact, density.density)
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
            if (geometry.split) {
                Box(
                    Modifier
                        .offset { IntOffset(geometry.gapLeft.roundToInt(), 0) }
                        .size(with(density) { geometry.gapWidth.toDp() }, heightDp),
                ) { centre() }
            } else if (compact) {
                LandscapeSides(
                    sideWidth = with(density) { geometry.regionLeft.toDp() },
                    totalWidth = widthDp,
                    height = heightDp,
                    surfaceAlpha = surfaceAlpha,
                    onAction = { currentOnAction(it) },
                )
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
 * Key rectangles for the current mode: portrait (height step, one-handed band), compact landscape (34 dp keys in
 * a centred block of at most 720 dp) or split (38 dp keys in two edge halves around the suggestion island).
 * Geçerli kipin tuş dikdörtgenleri: dikey (yükseklik adımı, tek el bandı), kompakt yatay (en çok 720 dp ortalı
 * blokta 34 dp tuş) ya da bölünmüş (öneri adasının iki yanında kenar yarılarında 38 dp tuş).
 */
internal fun keyGeometry(
    layout: KeyLayout,
    totalWidth: Float,
    keyHeightDp: Float,
    oneHanded: OneHandedMode,
    compact: Boolean,
    density: Float,
): KeyGeometry = when {
    layout.isSplit -> {
        val half = minOf(SPLIT_HALF_WIDTH_DP * density, (totalWidth - SPLIT_MIN_GAP_DP * density) / 2f)
            .coerceAtLeast(totalWidth / 4f)
        KeyGeometry(
            layout = layout,
            totalWidth = totalWidth,
            regionLeft = 0f,
            regionWidth = totalWidth,
            keyHeight = SPLIT_KEY_HEIGHT_DP * density,
            hGap = SPLIT_GAP_DP * density,
            vGap = SPLIT_GAP_DP * density,
            padding = SPLIT_PADDING_DP * density,
            splitGap = totalWidth - half * 2f,
        )
    }
    compact -> {
        val width = minOf(totalWidth, LANDSCAPE_MAX_WIDTH_DP * density)
        KeyGeometry(
            layout = layout,
            totalWidth = totalWidth,
            regionLeft = (totalWidth - width) / 2f,
            regionWidth = width,
            keyHeight = LANDSCAPE_KEY_HEIGHT_DP * density,
            hGap = LANDSCAPE_GAP_DP * density,
            vGap = LANDSCAPE_GAP_DP * density,
            padding = LANDSCAPE_PADDING_DP * density,
        )
    }
    else -> {
        val regionWidth = if (oneHanded == OneHandedMode.OFF) totalWidth else totalWidth * ONE_HANDED_FRACTION
        KeyGeometry(
            layout = layout,
            totalWidth = totalWidth,
            regionLeft = if (oneHanded == OneHandedMode.RIGHT) totalWidth - regionWidth else 0f,
            regionWidth = regionWidth,
            keyHeight = keyHeightDp * density,
            hGap = H_GAP_DP * density,
            vGap = V_GAP_DP * density,
            padding = PADDING_DP * density,
        )
    }
}

/**
 * Side buttons of the compact landscape keys (Figma T5-4 Variant 1): undo over cursor-left on the left, hide
 * over cursor-right on the right, centred in the free side bands. Hidden when the sides are too narrow.
 * Kompakt yatay tuşların yan düğmeleri (Figma T5-4 Varyant 1): solda geri al ve imleç sola, sağda gizle ve
 * imleç sağa; boş yan bantlarda ortalı. Yanlar dar ise gizlenir.
 */
@Composable
private fun LandscapeSides(
    sideWidth: Dp,
    totalWidth: Dp,
    height: Dp,
    surfaceAlpha: Float,
    onAction: (KeyAction) -> Unit,
) {
    if (sideWidth < SIDE_BUTTON_SIZE + 8.dp) return
    fun tap(action: KeyAction): () -> Unit = {
        onAction(KeyAction.KeyDownFeedback)
        onAction(action)
    }
    @Composable
    fun column(x: Dp, content: @Composable () -> Unit) {
        Column(
            modifier = Modifier
                .offset { IntOffset(x.roundToPx(), 0) }
                .size(sideWidth, height),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { content() }
    }
    column(0.dp) {
        SideButton(PanelIcons.Undo, stringResource(R.string.kb_side_undo), surfaceAlpha, SIDE_BUTTON_SIZE, SIDE_ICON_SIZE, tap(KeyAction.Undo))
        SideButton(
            KeyboardIcons.ChevronLeft, stringResource(R.string.kb_side_cursor_left), surfaceAlpha,
            SIDE_BUTTON_SIZE, SIDE_ICON_SIZE, tap(KeyAction.Arrow(Direction.LEFT)),
        )
    }
    column(totalWidth - sideWidth) {
        SideButton(
            PanelIcons.KeyboardArrowDown, stringResource(R.string.kb_side_hide), surfaceAlpha,
            SIDE_BUTTON_SIZE, SIDE_ICON_SIZE, tap(KeyAction.HideKeyboard),
        )
        SideButton(
            KeyboardIcons.ChevronRight, stringResource(R.string.kb_side_cursor_right), surfaceAlpha,
            SIDE_BUTTON_SIZE, SIDE_ICON_SIZE, tap(KeyAction.Arrow(Direction.RIGHT)),
        )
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
private fun SideButton(
    icon: ImageVector,
    description: String,
    surfaceAlpha: Float,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = Modifier
            .size(size)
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
        Icon(icon, contentDescription = null, tint = colors.yazi, modifier = Modifier.size(iconSize))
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

@Preview(widthDp = 915, heightDp = 182, name = "Yatay · kompakt (T5-4 Varyant 1)")
@Composable
private fun KeyboardKeysLandscapePreview() {
    RubyTheme(dark = true) {
        Box(Modifier.background(RubyTheme.colors.yuzey1)) {
            KeyboardKeys(
                state = KeyboardState(language = Language.EN),
                settings = KeyboardSettings(),
                onAction = {},
                modifier = Modifier.align(Alignment.BottomCenter),
                landscape = true,
            )
        }
    }
}

@Preview(widthDp = 915, heightDp = 176, name = "Yatay · bölünmüş (T5-4 Varyant 2) · açık")
@Composable
private fun KeyboardKeysSplitPreview() {
    RubyTheme(dark = false) {
        Box(Modifier.background(RubyTheme.colors.yuzey1)) {
            KeyboardKeys(
                state = KeyboardState(language = Language.EN),
                settings = KeyboardSettings(),
                onAction = {},
                modifier = Modifier.align(Alignment.BottomCenter),
                landscape = true,
                split = true,
            )
        }
    }
}
