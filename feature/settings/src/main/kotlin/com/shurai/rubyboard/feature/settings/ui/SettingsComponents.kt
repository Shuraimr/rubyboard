// Building blocks of every settings screen, reproducing the launcher page-30 components the Figma screens use:
// "Ayar satırı" (setting row), group card + header, "Kaydırıcı kartı" (slider card), "Segment", chips, dialogs.
// Why one file: every screen shares the exact same paddings (16/72 dp grid) and token mapping, so they stay in sync.
//
// Her ayar ekranının yapı taşları; Figma ekranlarının kullandığı launcher sayfa 30 bileşenlerini yeniden üretir:
// "Ayar satırı", grup kartı + başlığı, "Kaydırıcı kartı", "Segment", çipler, iletişim kutuları.
// Neden tek dosya: her ekran aynı boşlukları (16/72 dp ızgarası) ve token eşlemesini paylaşır, uyumlu kalırlar.
package com.shurai.rubyboard.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.designsystem.icon.RubyIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.feature.settings.R

/** Horizontal page gutter (Figma: cards at x=16). / Yatay sayfa boşluğu (Figma: kartlar x=16'da). */
internal val Gutter = 16.dp

// ---------------------------------------------------------------------------------------------
// Page scaffold / Sayfa iskeleti
// ---------------------------------------------------------------------------------------------

/**
 * A titled settings page: top bar (back arrow + title, Figma "Üst çubuk" 56 dp) over a lazy column.
 * Why LazyColumn everywhere: the personal dictionary can hold thousands of rows; one pattern for all screens.
 *
 * Başlıklı ayar sayfası: üst çubuk (geri oku + başlık, Figma "Üst çubuk" 56 dp) ve altında tembel sütun.
 * Neden her yerde LazyColumn: kişisel sözlük binlerce satır tutabilir; tüm ekranlara tek kalıp.
 */
@Composable
internal fun SettingsPage(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    spacing: androidx.compose.ui.unit.Dp = 8.dp,
    content: LazyListScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(RubyTheme.colors.zemin),
    ) {
        SettingsTopBar(title = title, onBack = onBack)
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            state = state,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Gutter, end = Gutter, top = 8.dp, bottom = bottom + 24.dp),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
}

@Composable
internal fun SettingsTopBar(title: String, onBack: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(56.dp)
            .padding(start = 4.dp, end = Gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(RubyIcons.ArrowBack, contentDescription = stringResource(R.string.set_back), tint = RubyTheme.colors.yazi)
            }
            Spacer(Modifier.width(4.dp))
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = RubyTheme.colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Groups / Gruplar
// ---------------------------------------------------------------------------------------------

/** Accent group title above a card (Figma "grup başlığı"). / Kartın üstündeki vurgu renkli grup başlığı. */
@Composable
internal fun GroupHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(start = Gutter, top = 12.dp, bottom = 2.dp),
        style = MaterialTheme.typography.labelLarge,
        color = RubyTheme.colors.vurgu,
    )
}

/** Collects the rows of a [GroupCard] so dividers go only between them. / Ayraçlar yalnız aralarına gelsin diye satırları toplar. */
internal class GroupScope {
    val rows = ArrayList<@Composable () -> Unit>()
    fun row(content: @Composable () -> Unit) {
        rows += content
    }
}

/**
 * Rounded card of rows separated by hairlines starting at the text column (x = 72 dp), as in Figma "grup kartı".
 * Figma "grup kartı" gibi: metin sütununda (x = 72 dp) başlayan ince çizgilerle ayrılmış satırlardan yuvarlak kart.
 */
@Composable
internal fun GroupCard(modifier: Modifier = Modifier, dividerInset: Boolean = true, build: GroupScope.() -> Unit) {
    val scope = GroupScope().apply(build)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RubyTheme.corners.shape(24.dp))
            .background(RubyTheme.colors.yuzey1)
            .padding(vertical = 4.dp),
    ) {
        scope.rows.forEachIndexed { i, row ->
            if (i > 0) RowDivider(inset = dividerInset)
            row()
        }
    }
}

@Composable
internal fun RowDivider(inset: Boolean = true) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = if (inset) 72.dp else Gutter, end = Gutter)
            .height(1.dp)
            .background(RubyTheme.colors.kenar.copy(alpha = 0.6f)),
    )
}

/** Plain card with free content (slider cards, info cards). / Serbest içerikli düz kart. */
@Composable
internal fun PlainCard(modifier: Modifier = Modifier, color: Color = RubyTheme.colors.yuzey1, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RubyTheme.corners.shape(24.dp))
            .background(color),
        content = content,
    )
}

// ---------------------------------------------------------------------------------------------
// Rows / Satırlar
// ---------------------------------------------------------------------------------------------

/** 40 dp circle behind a row icon. / Satır simgesinin arkasındaki 40 dp daire. */
@Composable
internal fun IconBubble(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    container: Color = RubyTheme.colors.yuzey3,
    tint: Color = RubyTheme.colors.yazi,
    size: Int = 40,
) {
    Box(
        modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((size / 2).dp))
    }
}

/**
 * Figma "Ayar satırı": optional icon bubble, title, optional summary and a trailing slot. 64 dp minimum height.
 * Figma "Ayar satırı": isteğe bağlı simge dairesi, başlık, isteğe bağlı özet ve sağ yuva. En az 64 dp yükseklik.
 */
@Composable
internal fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    summary: String? = null,
    enabled: Boolean = true,
    titleColor: Color = RubyTheme.colors.yazi,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = Gutter, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBubble(icon)
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = titleColor,
            )
            if (!summary.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(summary, style = MaterialTheme.typography.bodySmall, color = RubyTheme.colors.yazi2)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** Row that navigates or acts: chevron on the right. / Gezinen ya da iş yapan satır: sağda ok. */
@Composable
internal fun NavRow(
    title: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    summary: String? = null,
    chevron: Boolean = true,
    enabled: Boolean = true,
    titleColor: Color = RubyTheme.colors.yazi,
) {
    SettingRow(
        title = title,
        icon = icon,
        summary = summary,
        enabled = enabled,
        titleColor = titleColor,
        modifier = Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        trailing = if (chevron) {
            { Icon(RubyIcons.ChevronRight, null, tint = RubyTheme.colors.yazi2, modifier = Modifier.size(20.dp)) }
        } else {
            null
        },
    )
}

@Composable
internal fun rubySwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = RubyTheme.colors.vurguUstu,
    checkedTrackColor = RubyTheme.colors.vurgu,
    checkedBorderColor = RubyTheme.colors.vurgu,
    uncheckedThumbColor = RubyTheme.colors.yazi2,
    uncheckedTrackColor = RubyTheme.colors.yuzey3,
    uncheckedBorderColor = RubyTheme.colors.kenar,
)

/** Row with a switch; the whole row toggles (bigger touch target). / Anahtarlı satır; tüm satır değiştirir. */
@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    summary: String? = null,
    enabled: Boolean = true,
) {
    SettingRow(
        title = title,
        icon = icon,
        summary = summary,
        enabled = enabled,
        modifier = Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        trailing = { Switch(checked = checked, onCheckedChange = null, enabled = enabled, colors = rubySwitchColors()) },
    )
}

/** Row with a radio button (single choice lists). / Radyo düğmeli satır (tek seçim listeleri). */
@Composable
internal fun RadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    summary: String? = null,
) {
    SettingRow(
        title = title,
        icon = icon,
        summary = summary,
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        trailing = {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = RubyTheme.colors.vurgu,
                    unselectedColor = RubyTheme.colors.yazi2,
                ),
            )
        },
    )
}

// ---------------------------------------------------------------------------------------------
// Slider card / Kaydırıcı kartı
// ---------------------------------------------------------------------------------------------

/**
 * Figma "Kaydırıcı kartı": title + accent value, M3 slider (thick track, line thumb), start/end labels.
 * The value lives locally while dragging ([onLive] for instant previews) and is committed once on release,
 * so the store is not written on every frame.
 *
 * Figma "Kaydırıcı kartı": başlık + vurgu renkli değer, M3 kaydırıcı (kalın iz, çizgi tutamaç), uç etiketleri.
 * Sürüklerken değer yerelde tutulur (anlık önizleme için [onLive]) ve bırakınca bir kez kaydedilir;
 * böylece depo her karede yazılmaz.
 */
@Composable
internal fun SliderCard(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    startLabel: String,
    endLabel: String,
    valueLabel: @Composable (Float) -> String,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
    onLive: ((Float) -> Unit)? = null,
) {
    // Local slider state; resynced from the stored value whenever it changes outside a drag.
    // Yerel kaydırıcı durumu; sürükleme dışında saklanan değer değişince yeniden eşitlenir.
    val state = remember(range, steps) { SliderState(value, steps, range) }
    LaunchedEffect(value, state) {
        if (!state.isDragging) state.value = value
    }
    PlainCard(modifier.alpha(if (enabled) 1f else 0.45f)) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = RubyTheme.colors.yazi,
                )
                Text(
                    valueLabel(state.value),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = RubyTheme.colors.vurgu,
                )
            }
            Slider(
                state = state,
                onValueChange = {
                    state.value = it
                    onLive?.invoke(it)
                },
                onValueChangeFinished = { onCommit(state.value) },
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = RubyTheme.colors.vurgu,
                    activeTrackColor = RubyTheme.colors.vurgu,
                    inactiveTrackColor = RubyTheme.colors.yuzey3,
                    activeTickColor = RubyTheme.colors.vurguUstu,
                    inactiveTickColor = RubyTheme.colors.yazi2,
                ),
                modifier = Modifier.padding(vertical = 4.dp),
            )
            Row {
                Text(startLabel, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = RubyTheme.colors.yazi2)
                Text(endLabel, style = MaterialTheme.typography.bodySmall, color = RubyTheme.colors.yazi2)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Segment and chips / Segment ve çipler
// ---------------------------------------------------------------------------------------------

/**
 * Figma "Segment": outlined pill with equal options; the selected one is a filled tone pill.
 * Figma "Segment": eşit seçenekli çerçeveli hap; seçili olan dolu ton hapı.
 */
@Composable
internal fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val pill = RubyTheme.corners.pill
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(pill)
            .background(RubyTheme.colors.yuzey1)
            .border(1.dp, RubyTheme.colors.kenar, pill)
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val isSel = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(pill)
                    .background(if (isSel) RubyTheme.colors.ton else Color.Transparent)
                    .selectable(selected = isSel, role = Role.Tab, onClick = { onSelect(i) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal),
                    color = if (isSel) RubyTheme.colors.tonUstu else RubyTheme.colors.yazi2,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Single-select chip row (Figma "Renk": Tela / Duvar kâğıdından). / Tek seçimli çip sırası. */
@Composable
internal fun ChoiceChips(options: List<String>, selected: Set<Int>, onToggle: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, label ->
            val isSel = i in selected
            Surface(
                shape = RubyTheme.corners.pill,
                color = if (isSel) RubyTheme.colors.ton else Color.Transparent,
                border = if (isSel) null else BorderStroke(1.dp, RubyTheme.colors.kenar),
                modifier = Modifier
                    .height(36.dp)
                    .clip(RubyTheme.corners.pill)
                    .selectable(selected = isSel, role = Role.Checkbox, onClick = { onToggle(i) }),
            ) {
                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium),
                        color = if (isSel) RubyTheme.colors.tonUstu else RubyTheme.colors.yazi,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Misc / Diğer
// ---------------------------------------------------------------------------------------------

/** Small explanatory text under a group. / Grubun altındaki küçük açıklama. */
@Composable
internal fun FootNote(text: String) {
    Text(
        text,
        modifier = Modifier.padding(horizontal = Gutter, vertical = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = RubyTheme.colors.yazi2,
    )
}

/**
 * Highlighted info card (Figma "İnternet izni yok"): tone circle with icon, title, text.
 * Vurgulu bilgi kartı (Figma "İnternet izni yok"): simgeli ton dairesi, başlık, metin.
 */
@Composable
internal fun InfoCard(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier) {
    PlainCard(modifier) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            IconBubble(icon, container = RubyTheme.colors.ton, tint = RubyTheme.colors.tonUstu)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = RubyTheme.colors.yazi)
                Spacer(Modifier.height(4.dp))
                Text(text, style = MaterialTheme.typography.bodySmall, color = RubyTheme.colors.yazi2)
            }
        }
    }
}

/**
 * "Try it here" field: lets the user test the keyboard without leaving settings (like FlorisBoard).
 * "Burada dene" alanı: ayarlardan çıkmadan klavyeyi denemeyi sağlar (FlorisBoard gibi).
 */
@Composable
internal fun TryItField(modifier: Modifier = Modifier) {
    val text = rememberTextFieldState()
    val shape = RubyTheme.corners.shape(16.dp)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(RubyTheme.colors.yuzey1)
            .border(1.dp, RubyTheme.colors.kenar.copy(alpha = 0.5f), shape)
            .padding(horizontal = Gutter, vertical = 15.dp),
    ) {
        if (text.text.isEmpty()) {
            Text(stringResource(R.string.set_try_hint), style = MaterialTheme.typography.bodyMedium, color = RubyTheme.colors.yazi2)
        }
        BasicTextField(
            state = text,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = RubyTheme.colors.yazi),
            cursorBrush = SolidColor(RubyTheme.colors.vurgu),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Confirmation dialog for destructive actions. / Yıkıcı işlemler için onay iletişim kutusu. */
@Composable
internal fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RubyTheme.colors.yuzey2,
        titleContentColor = RubyTheme.colors.yazi,
        textContentColor = RubyTheme.colors.yazi2,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) { Text(confirmLabel, color = RubyTheme.colors.vurgu) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.set_cancel), color = RubyTheme.colors.yazi2) }
        },
    )
}
