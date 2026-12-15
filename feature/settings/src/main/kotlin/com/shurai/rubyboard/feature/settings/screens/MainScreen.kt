// A02 main settings list: appearance card with a mini keyboard, then Typing / Experience / Privacy groups,
// and a "try it here" field at the bottom.
// A02 ana ayar listesi: mini klavyeli görünüm kartı, sonra Yazma / Deneyim / Gizlilik grupları ve en altta deneme alanı.
package com.shurai.rubyboard.feature.settings.screens

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.designsystem.icon.RubyIcons
import com.shurai.rubyboard.core.designsystem.icon.SettingsIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.LearnedWordsRepository
import com.shurai.rubyboard.core.model.TurkishLayout
import com.shurai.rubyboard.feature.settings.R
import com.shurai.rubyboard.feature.settings.Screen
import com.shurai.rubyboard.feature.settings.SettingsController
import com.shurai.rubyboard.feature.settings.logic.PersonalDictionary
import com.shurai.rubyboard.feature.settings.ui.GroupCard
import com.shurai.rubyboard.feature.settings.ui.GroupHeader
import com.shurai.rubyboard.feature.settings.ui.KeyboardPreview
import com.shurai.rubyboard.feature.settings.ui.NavRow
import com.shurai.rubyboard.feature.settings.ui.PlainCard
import com.shurai.rubyboard.feature.settings.ui.SettingsPage
import com.shurai.rubyboard.feature.settings.ui.TryItField

@Composable
internal fun MainScreen(
    controller: SettingsController,
    learnedWords: LearnedWordsRepository,
    versionName: String,
    onOpen: (Screen) -> Unit,
) {
    val s = controller.current
    val activity = LocalActivity.current
    val learned by learnedWords.data.collectAsState(initial = null)
    val wordCount = remember(learned) { learned?.let { PersonalDictionary.count(it) } }

    val trName = stringResource(
        when (s.turkishLayout) {
            TurkishLayout.Q -> R.string.set_layout_tr_q
            TurkishLayout.F -> R.string.set_layout_tr_f
            TurkishLayout.EN_Q -> R.string.set_layout_tr_en_q_name
        },
    )
    val enName = stringResource(R.string.set_lang_en)
    val langSummary = s.languages.joinToString(" · ") { l ->
        when (l) {
            Language.TR -> trName
            Language.EN -> enName
        }
    }
    val on = stringResource(R.string.set_on)
    val off = stringResource(R.string.set_off_lc)

    SettingsPage(
        title = stringResource(R.string.set_app_name),
        onBack = activity?.let { a -> { a.finish() } },
        modifier = Modifier.imePadding(),
    ) {
        item(key = "appearance-card") {
            AppearanceCard(controller, onClick = { onOpen(Screen.APPEARANCE) })
        }
        item(key = "h-typing") { GroupHeader(stringResource(R.string.set_group_typing)) }
        item(key = "typing") {
            GroupCard {
                row { NavRow(stringResource(R.string.set_languages_title), { onOpen(Screen.LANGUAGES) }, RubyIcons.Public, langSummary) }
                row {
                    NavRow(
                        stringResource(R.string.set_prefs_title),
                        { onOpen(Screen.PREFERENCES) },
                        SettingsIcons.TextFields,
                        stringResource(R.string.set_prefs_summary),
                    )
                }
                row {
                    NavRow(
                        stringResource(R.string.set_glide_title),
                        { onOpen(Screen.GLIDE) },
                        SettingsIcons.Gesture,
                        stringResource(R.string.set_glide_summary),
                    )
                }
                row {
                    NavRow(
                        stringResource(R.string.set_correction_title),
                        { onOpen(Screen.CORRECTION) },
                        SettingsIcons.Spellcheck,
                        stringResource(R.string.set_correction_summary, if (s.autoCorrect) on else off),
                    )
                }
                row {
                    NavRow(
                        stringResource(R.string.set_dictionary_title),
                        { onOpen(Screen.DICTIONARY) },
                        SettingsIcons.MenuBook,
                        wordCount?.let { pluralStringResource(R.plurals.set_words_count, it, it) },
                    )
                }
            }
        }
        item(key = "h-exp") { GroupHeader(stringResource(R.string.set_group_experience)) }
        item(key = "exp") {
            GroupCard {
                row {
                    NavRow(
                        stringResource(R.string.set_appearance_title),
                        { onOpen(Screen.APPEARANCE) },
                        SettingsIcons.Palette,
                        stringResource(R.string.set_appearance_summary),
                    )
                }
                row {
                    val haptic = if (s.haptics) stringResource(R.string.set_sound_summary_haptic, strengthLabel(s.hapticStrength)) else stringResource(R.string.set_sound_summary_haptic_off)
                    val sound = stringResource(if (s.keySound) R.string.set_sound_summary_sound_on else R.string.set_sound_summary_sound_off)
                    NavRow(stringResource(R.string.set_sound_title), { onOpen(Screen.SOUND) }, RubyIcons.Vibration, "$haptic · $sound")
                }
                row {
                    val summary = if (s.clipboardHistory) {
                        stringResource(R.string.set_clip_summary_on, expiryLabel(s.clipboardExpiryMinutes))
                    } else {
                        stringResource(R.string.set_clip_summary_off)
                    }
                    NavRow(stringResource(R.string.set_clip_title), { onOpen(Screen.CLIPBOARD) }, SettingsIcons.ContentPaste, summary)
                }
            }
        }
        item(key = "h-priv") { GroupHeader(stringResource(R.string.set_group_privacy)) }
        item(key = "priv") {
            GroupCard {
                row {
                    NavRow(
                        stringResource(R.string.set_privacy_title),
                        { onOpen(Screen.PRIVACY) },
                        SettingsIcons.Shield,
                        stringResource(if (s.alwaysIncognito) R.string.set_privacy_summary_incognito else R.string.set_privacy_summary),
                    )
                }
                row {
                    NavRow(
                        stringResource(R.string.set_about_title),
                        { onOpen(Screen.ABOUT) },
                        RubyIcons.Info,
                        stringResource(R.string.set_about_summary, versionName),
                    )
                }
            }
        }
        item(key = "try") {
            Column(Modifier.padding(top = 12.dp)) {
                TryItField()
            }
        }
    }
}

/** A02 "görünüm kartı": mini keyboard + theme summary. / A02 "görünüm kartı": mini klavye + tema özeti. */
@Composable
private fun AppearanceCard(controller: SettingsController, onClick: () -> Unit) {
    val s = controller.current
    val colour = if (s.dynamicColor) stringResource(R.string.set_colour_dynamic) else schemeLabel(s.colorScheme)
    PlainCard(Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            KeyboardPreview(
                settings = s,
                spaceLabel = languageName(s.activeLanguage),
                mini = true,
                modifier = Modifier.width(120.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.set_appearance_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = RubyTheme.colors.yazi,
                )
                Spacer(Modifier.height(4.dp))
                Text("$colour · ${themeLabel(s.themeMode)}", style = MaterialTheme.typography.bodySmall, color = RubyTheme.colors.yazi2)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.set_appearance_card_line2, heightLabel(s.heightStep), s.cornerPercent),
                    style = MaterialTheme.typography.bodySmall,
                    color = RubyTheme.colors.yazi2,
                )
            }
            Icon(RubyIcons.ChevronRight, null, tint = RubyTheme.colors.yazi2, modifier = Modifier.size(20.dp))
        }
    }
}
