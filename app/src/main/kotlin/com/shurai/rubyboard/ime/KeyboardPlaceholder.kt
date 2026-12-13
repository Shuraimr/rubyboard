// Temporary TR-Q key area: proves the IME, theme and InputConnection wiring end to end.
// The real keyboard (Figma page "31 · RUBY klavye": Tuş set, strip, panels) replaces it.
//
// Geçici TR-Q tuş alanı: IME, tema ve InputConnection bağlantısını uçtan uca kanıtlar.
// Gerçek klavye (Figma sayfası "31 · RUBY klavye": Tuş seti, şerit, paneller) bunun yerini alır.
package com.shurai.rubyboard.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.rubyboard.R
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import java.util.Locale

sealed interface KeyAction {
    data class Text(val text: String) : KeyAction
    data object Backspace : KeyAction
    data object Enter : KeyAction
}

private val TrQRows = listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç")

// Turkish locale so i → İ and ı → I. / i → İ ve ı → I olsun diye Türkçe yerel ayar.
private val Turkish = Locale.forLanguageTag("tr-TR")

@Composable
fun KeyboardPlaceholder(onKey: (KeyAction) -> Unit) {
    var shift by remember { mutableStateOf(false) }
    val colors = RubyTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.yuzey1)
            .navigationBarsPadding()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TrQRows.forEachIndexed { index, row ->
            KeyRow {
                if (index == 2) {
                    FunctionKey(
                        label = "⇧",
                        description = stringResource(R.string.key_shift),
                        active = shift,
                        weight = 1.5f,
                    ) { shift = !shift }
                }
                row.forEach { ch ->
                    val text = if (shift) ch.toString().uppercase(Turkish) else ch.toString()
                    LetterKey(text) {
                        onKey(KeyAction.Text(text))
                        shift = false
                    }
                }
                if (index == 2) {
                    FunctionKey(label = "⌫", description = stringResource(R.string.key_backspace), weight = 1.5f) {
                        onKey(KeyAction.Backspace)
                    }
                }
            }
        }
        KeyRow {
            LetterKey(",") { onKey(KeyAction.Text(",")) }
            Key(
                label = "",
                description = stringResource(R.string.key_space),
                background = colors.yuzey3,
                content = colors.yazi,
                weight = 6f,
            ) { onKey(KeyAction.Text(" ")) }
            LetterKey(".") { onKey(KeyAction.Text(".")) }
            Key(
                label = "↵",
                description = stringResource(R.string.key_enter),
                background = colors.vurgu,
                content = colors.vurguUstu,
                weight = 1.5f,
            ) { onKey(KeyAction.Enter) }
        }
    }
}

@Composable
private fun KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

@Composable
private fun RowScope.LetterKey(text: String, onClick: () -> Unit) {
    Key(text, text, RubyTheme.colors.yuzey3, RubyTheme.colors.yazi, 1f, onClick)
}

@Composable
private fun RowScope.FunctionKey(
    label: String,
    description: String,
    active: Boolean = false,
    weight: Float,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    Key(
        label = label,
        description = description,
        background = if (active) colors.vurgu else colors.ton,
        content = if (active) colors.vurguUstu else colors.tonUstu,
        weight = weight,
        onClick = onClick,
    )
}

@Composable
private fun RowScope.Key(
    label: String,
    description: String,
    background: Color,
    content: Color,
    weight: Float,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .height(48.dp)
            .clip(RubyTheme.corners.shape(8.dp))
            .background(background)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = content, fontSize = 20.sp, fontWeight = FontWeight.Medium)
    }
}
