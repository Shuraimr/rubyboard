// A01 setup wizard: 1) enable in Android settings 2) choose as current keyboard 3) language & layout, then Done.
// Steps follow the SetupStatus the app re-reads on resume, so returning from system screens advances by itself.
// A01 kurulum sihirbazı: 1) Android ayarlarında etkinleştir 2) geçerli klavye yap 3) dil ve düzen, sonra Bitti.
// Adımlar uygulamanın devam ederken yeniden okuduğu SetupStatus'u izler; sistem ekranından dönünce kendiliğinden ilerler.
package com.shurai.rubyboard.feature.settings.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.designsystem.icon.RubyIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.TurkishLayout
import com.shurai.rubyboard.feature.settings.R
import com.shurai.rubyboard.feature.settings.SettingsController
import com.shurai.rubyboard.feature.settings.SetupStatus
import com.shurai.rubyboard.feature.settings.logic.SettingsRules
import com.shurai.rubyboard.feature.settings.ui.ChoiceChips
import com.shurai.rubyboard.feature.settings.ui.InfoCard
import com.shurai.rubyboard.feature.settings.ui.Segmented
import com.shurai.rubyboard.feature.settings.ui.TryItField

private enum class StepState { DONE, ACTIVE, PENDING }

@Composable
internal fun SetupWizardScreen(
    controller: SettingsController,
    setup: SetupStatus,
    onEnableIme: () -> Unit,
    onChooseIme: () -> Unit,
    onDone: () -> Unit,
) {
    val s = controller.current
    val step1 = if (setup.imeEnabled) StepState.DONE else StepState.ACTIVE
    val step2 = when {
        !setup.imeEnabled -> StepState.PENDING
        setup.imeSelected -> StepState.DONE
        else -> StepState.ACTIVE
    }
    val step3 = if (setup.complete) StepState.ACTIVE else StepState.PENDING

    Column(
        Modifier
            .fillMaxSize()
            .background(RubyTheme.colors.zemin)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.padding(start = 4.dp, top = 32.dp, bottom = 8.dp)) {
            Text(
                stringResource(R.string.set_app_name),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = RubyTheme.colors.yazi,
            )
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.set_wizard_subtitle), style = MaterialTheme.typography.bodyMedium, color = RubyTheme.colors.yazi2)
        }

        StepCard(
            number = 1,
            state = step1,
            title = stringResource(if (step1 == StepState.DONE) R.string.set_wizard_step1_done else R.string.set_wizard_step1_title),
            text = stringResource(if (step1 == StepState.DONE) R.string.set_wizard_step1_done_text else R.string.set_wizard_step1_text),
        ) {
            StepButton(stringResource(R.string.set_wizard_step1_action), onEnableIme)
        }
        StepCard(
            number = 2,
            state = step2,
            title = stringResource(if (step2 == StepState.DONE) R.string.set_wizard_step2_done else R.string.set_wizard_step2_title),
            text = stringResource(R.string.set_wizard_step2_text),
        ) {
            StepButton(stringResource(R.string.set_wizard_step2_action), onChooseIme)
        }
        StepCard(
            number = 3,
            state = step3,
            title = stringResource(R.string.set_wizard_step3_title),
            text = stringResource(R.string.set_wizard_step3_text),
        ) {
            Spacer(Modifier.height(4.dp))
            val langs = Language.entries
            ChoiceChips(
                options = langs.map { languageName(it) },
                selected = langs.indices.filter { langs[it] in s.languages }.toSet(),
                onToggle = { i ->
                    val l = langs[i]
                    controller.set { SettingsRules.setLanguageEnabled(it, l, l !in it.languages) }
                },
            )
            if (Language.TR in s.languages) {
                Spacer(Modifier.height(10.dp))
                // Order on screen = enum order: Q, F, English Q. / Ekrandaki sıra = enum sırası: Q, F, İngilizce Q.
                Segmented(
                    options = listOf(
                        stringResource(R.string.set_layout_tr_q),
                        stringResource(R.string.set_layout_tr_f),
                        stringResource(R.string.set_layout_en_q_short),
                    ),
                    selected = s.turkishLayout.ordinal,
                    onSelect = { i -> controller.set { it.copy(turkishLayout = TurkishLayout.entries[i]) } },
                )
            }
            StepButton(stringResource(R.string.set_wizard_done), onDone)
        }

        InfoCard(
            icon = RubyIcons.Lock,
            title = stringResource(R.string.set_no_internet_title),
            text = stringResource(R.string.set_wizard_no_internet_text),
        )
        TryItField()
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * One wizard step; the active one is a tone card with its actions, done steps show a check, pending ones are dimmed.
 * Bir sihirbaz adımı; etkin olan eylemleriyle ton kartı, biten adımda onay işareti, bekleyenler soluk.
 */
@Composable
private fun StepCard(
    number: Int,
    state: StepState,
    title: String,
    text: String,
    actions: @Composable ColumnScope.() -> Unit,
) {
    val c = RubyTheme.colors
    val active = state == StepState.ACTIVE
    val bg by animateColorAsState(if (active) c.ton else c.yuzey1, label = "step-bg")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RubyTheme.corners.shape(24.dp))
            .background(bg)
            .alpha(if (state == StepState.PENDING) 0.55f else 1f)
            .padding(16.dp),
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (state == StepState.PENDING) c.yuzey3 else c.vurgu),
            contentAlignment = Alignment.Center,
        ) {
            if (state == StepState.DONE) {
                Icon(RubyIcons.Check, null, tint = c.vurguUstu, modifier = Modifier.size(18.dp))
            } else {
                Text(
                    number.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (state == StepState.PENDING) c.yazi2 else c.vurguUstu,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) c.tonUstu else c.yazi,
            )
            Spacer(Modifier.height(4.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = if (active) c.tonUstu else c.yazi2)
            AnimatedVisibility(active) {
                Column { actions() }
            }
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.padding(top = 10.dp).height(40.dp),
        shape = RubyTheme.corners.pill,
        colors = ButtonDefaults.buttonColors(containerColor = RubyTheme.colors.vurgu, contentColor = RubyTheme.colors.vurguUstu),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
    }
}
