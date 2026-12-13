// Text editing panel (Figma K24): 3×3 cursor pad on the left, select all / cut / copy / paste on the right.
// Arrows and delete repeat while held; "Seç" is highlighted while selection mode is on.
// Metin düzenleme paneli (Figma K24): solda 3×3 imleç tuşları, sağda tümünü seç / kes / kopyala / yapıştır.
// Oklar ve silme basılı tutulunca yinelenir; seçim kipi açıkken "Seç" vurgulu.
package com.shurai.rubyboard.feature.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.core.designsystem.icon.PanelIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.Direction
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyboardState

private enum class EditKeyStyle { NORMAL, ACTIVE, TONAL }

@Composable
fun TextEditPanel(
    state: KeyboardState,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val act by rememberUpdatedState(onAction)
    val gap = 8.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(RubyTheme.colors.yuzey1)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        Column(Modifier.weight(254f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                EditKey(PanelIcons.FirstPage, R.string.panel_edit_line_start, repeat = true) { act(KeyAction.LineStart) }
                EditKey(PanelIcons.ArrowUp, R.string.panel_edit_up, repeat = true) { act(KeyAction.Arrow(Direction.UP)) }
                EditKey(PanelIcons.LastPage, R.string.panel_edit_line_end, repeat = true) { act(KeyAction.LineEnd) }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                EditKey(PanelIcons.ArrowLeft, R.string.panel_edit_left, repeat = true) { act(KeyAction.Arrow(Direction.LEFT)) }
                EditKey(
                    icon = null,
                    labelRes = R.string.panel_edit_select,
                    style = if (state.selectionMode) EditKeyStyle.ACTIVE else EditKeyStyle.NORMAL,
                ) { act(KeyAction.ToggleSelectionMode) }
                EditKey(PanelIcons.ArrowRight, R.string.panel_edit_right, repeat = true) { act(KeyAction.Arrow(Direction.RIGHT)) }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                EditKey(PanelIcons.Undo, R.string.panel_toolbar_undo) { act(KeyAction.Undo) }
                EditKey(PanelIcons.KeyboardArrowDown, R.string.panel_edit_down, repeat = true) {
                    act(KeyAction.Arrow(Direction.DOWN))
                }
                EditKey(PanelIcons.Backspace, R.string.panel_edit_backspace, style = EditKeyStyle.TONAL, repeat = true) {
                    act(KeyAction.Backspace)
                }
            }
        }
        Column(Modifier.weight(120f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
            EditKey(null, R.string.panel_edit_select_all) { act(KeyAction.SelectAll) }
            EditKey(null, R.string.panel_edit_cut, enabled = state.hasSelection) { act(KeyAction.Cut) }
            EditKey(null, R.string.panel_edit_copy, enabled = state.hasSelection) { act(KeyAction.Copy) }
            EditKey(null, R.string.panel_edit_paste) { act(KeyAction.Paste) }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.EditKey(
    icon: ImageVector?,
    labelRes: Int,
    style: EditKeyStyle = EditKeyStyle.NORMAL,
    enabled: Boolean = true,
    repeat: Boolean = false,
    onPress: () -> Unit,
) = EditKeyBox(icon, labelRes, style, enabled, repeat, onPress, Modifier.weight(1f).fillMaxHeight())

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.EditKey(
    icon: ImageVector?,
    labelRes: Int,
    style: EditKeyStyle = EditKeyStyle.NORMAL,
    enabled: Boolean = true,
    repeat: Boolean = false,
    onPress: () -> Unit,
) = EditKeyBox(icon, labelRes, style, enabled, repeat, onPress, Modifier.weight(1f).fillMaxWidth())

@Composable
private fun EditKeyBox(
    icon: ImageVector?,
    labelRes: Int,
    style: EditKeyStyle,
    enabled: Boolean,
    repeat: Boolean,
    onPress: () -> Unit,
    modifier: Modifier,
) {
    val colors = RubyTheme.colors
    val (bg, fg) = when (style) {
        EditKeyStyle.NORMAL -> colors.yuzey3 to colors.yazi
        EditKeyStyle.ACTIVE -> colors.vurgu to colors.vurguUstu
        EditKeyStyle.TONAL -> colors.ton to colors.tonUstu
    }
    val label = stringResource(labelRes)
    val press by rememberUpdatedState(onPress)
    val base = modifier
        .clip(RubyTheme.corners.shape(8.dp))
        .background(bg)
    val interactive = when {
        !enabled -> base
        // Held keys fire on touch-down and repeat; others act on tap like normal buttons.
        // Basılı tutulan tuşlar dokununca tetikler ve yinelenir; diğerleri normal düğme gibi dokununca.
        repeat -> base
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .repeatingPress { press() }
        else -> base.clickable(role = Role.Button) { press() }
    }
    Box(interactive, contentAlignment = Alignment.Center) {
        val a = if (enabled) 1f else 0.38f
        if (icon != null) {
            Icon(icon, contentDescription = if (repeat) null else label, tint = fg, modifier = Modifier.size(24.dp).alpha(a))
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Medium,
                color = fg.copy(alpha = fg.alpha * a),
                maxLines = 1,
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun TextEditPanelPreview() = PanelPreviewFrame {
    TextEditPanel(KeyboardState(selectionMode = true, hasSelection = true), {}, Modifier.height(216.dp))
}

@Preview(widthDp = 390, heightDp = 216)
@Composable
private fun TextEditPanelLightPreview() = PanelPreviewFrame(dark = false) {
    TextEditPanel(KeyboardState(), {}, Modifier.fillMaxSize().height(216.dp))
}
