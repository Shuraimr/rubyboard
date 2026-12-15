// Detail screens that are only rows, switches and sliders: A03 Languages, A04 Preferences, A06 Glide,
// A07 Correction, A09 Sound & vibration.
// Yalnız satır, anahtar ve kaydırıcıdan oluşan ayrıntı ekranları: A03 Diller, A04 Tercihler, A06 Kaydırarak yazma,
// A07 Düzeltme, A09 Ses ve titreşim.
package com.shurai.rubyboard.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.shurai.rubyboard.core.designsystem.icon.RubyIcons
import com.shurai.rubyboard.core.designsystem.icon.SettingsIcons
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.TurkishLayout
import com.shurai.rubyboard.feature.settings.R
import com.shurai.rubyboard.feature.settings.SettingsController
import com.shurai.rubyboard.feature.settings.logic.SettingsRules
import com.shurai.rubyboard.feature.settings.ui.FootNote
import com.shurai.rubyboard.feature.settings.ui.GroupCard
import com.shurai.rubyboard.feature.settings.ui.GroupHeader
import com.shurai.rubyboard.feature.settings.ui.RadioRow
import com.shurai.rubyboard.feature.settings.ui.SettingRow
import com.shurai.rubyboard.feature.settings.ui.SettingsPage
import com.shurai.rubyboard.feature.settings.ui.SliderCard
import com.shurai.rubyboard.feature.settings.ui.SwitchRow
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------------------------
// A03 Languages / Diller ve düzenler
// ---------------------------------------------------------------------------------------------

@Composable
internal fun LanguagesScreen(controller: SettingsController, onBack: () -> Unit) {
    val s = controller.current
    SettingsPage(stringResource(R.string.set_languages_title), onBack) {
        item { GroupHeader(stringResource(R.string.set_lang_enabled_header)) }
        item {
            GroupCard {
                for (l in Language.entries) {
                    row {
                        val enabled = l in s.languages
                        val layout = when (l) {
                            Language.TR -> stringResource(
                                when (s.turkishLayout) {
                                    TurkishLayout.Q -> R.string.set_layout_q_short
                                    TurkishLayout.F -> R.string.set_layout_f_short
                                    TurkishLayout.EN_Q -> R.string.set_layout_en_q_short
                                },
                            )
                            Language.EN -> stringResource(R.string.set_layout_qwerty)
                        }
                        // The last enabled language cannot be switched off. / Son etkin dil kapatılamaz.
                        SwitchRow(
                            title = languageName(l),
                            summary = layout,
                            icon = RubyIcons.Public,
                            checked = enabled,
                            enabled = !(enabled && s.languages.size == 1),
                            onCheckedChange = { on -> controller.set { SettingsRules.setLanguageEnabled(it, l, on) } },
                        )
                    }
                }
            }
        }
        if (s.languages.size > 1) {
            item { GroupHeader(stringResource(R.string.set_lang_active_header)) }
            item {
                GroupCard {
                    for (l in s.languages) {
                        row {
                            RadioRow(
                                title = languageName(l),
                                selected = s.activeLanguage == l,
                                onClick = { controller.set { SettingsRules.setActiveLanguage(it, l) } },
                            )
                        }
                    }
                }
            }
        }
        if (Language.TR in s.languages) {
            item { GroupHeader(stringResource(R.string.set_lang_tr_layout_header)) }
            item {
                GroupCard {
                    row {
                        RadioRow(
                            title = stringResource(R.string.set_layout_tr_q),
                            summary = "qwertyuıopğü",
                            icon = SettingsIcons.Keyboard,
                            selected = s.turkishLayout == TurkishLayout.Q,
                            onClick = { controller.set { it.copy(turkishLayout = TurkishLayout.Q) } },
                        )
                    }
                    row {
                        RadioRow(
                            title = stringResource(R.string.set_layout_tr_f),
                            summary = "fgğıodrnhpqw",
                            icon = SettingsIcons.Keyboard,
                            selected = s.turkishLayout == TurkishLayout.F,
                            onClick = { controller.set { it.copy(turkishLayout = TurkishLayout.F) } },
                        )
                    }
                    row {
                        RadioRow(
                            title = stringResource(R.string.set_layout_tr_en_q),
                            summary = "qwertyuiop · c→ç g→ğ i→ı o→ö s→ş u→ü",
                            icon = SettingsIcons.Keyboard,
                            selected = s.turkishLayout == TurkishLayout.EN_Q,
                            onClick = { controller.set { it.copy(turkishLayout = TurkishLayout.EN_Q) } },
                        )
                    }
                }
            }
        }
        item { GroupHeader(stringResource(R.string.set_lang_switch_header)) }
        item {
            GroupCard {
                row {
                    SettingRow(
                        title = stringResource(R.string.set_lang_longpress_space),
                        summary = stringResource(R.string.set_always_on),
                    )
                }
                row {
                    SwitchRow(
                        title = stringResource(R.string.set_lang_key),
                        summary = stringResource(R.string.set_lang_key_summary),
                        checked = s.showLanguageKey,
                        onCheckedChange = { v -> controller.set { it.copy(showLanguageKey = v) } },
                    )
                }
            }
        }
        item { FootNote(stringResource(R.string.set_lang_footnote)) }
    }
}

// ---------------------------------------------------------------------------------------------
// A04 Preferences / Tercihler
// ---------------------------------------------------------------------------------------------

@Composable
internal fun PreferencesScreen(controller: SettingsController, onBack: () -> Unit) {
    val s = controller.current
    SettingsPage(stringResource(R.string.set_prefs_title), onBack) {
        item { GroupHeader(stringResource(R.string.set_prefs_keys_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_number_row), s.numberRow, { v -> controller.set { it.copy(numberRow = v) } },
                        SettingsIcons.Dialpad, stringResource(R.string.set_number_row_summary),
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_emoji_key), s.showEmojiKey, { v -> controller.set { it.copy(showEmojiKey = v) } },
                        SettingsIcons.Mood, stringResource(R.string.set_emoji_key_summary),
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_key_popup), s.keyPopup, { v -> controller.set { it.copy(keyPopup = v) } },
                        RubyIcons.TouchApp, stringResource(R.string.set_key_popup_summary),
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_key_hints), s.keyHints, { v -> controller.set { it.copy(keyHints = v) } },
                        SettingsIcons.Tag, stringResource(R.string.set_key_hints_summary),
                    )
                }
            }
        }
        item { GroupHeader(stringResource(R.string.set_prefs_typing_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_auto_cap), s.autoCapitalize, { v -> controller.set { it.copy(autoCapitalize = v) } },
                        SettingsIcons.TextFields, stringResource(R.string.set_auto_cap_summary),
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_double_space), s.doubleSpacePeriod,
                        { v -> controller.set { it.copy(doubleSpacePeriod = v) } },
                        SettingsIcons.Tag, stringResource(R.string.set_double_space_summary),
                    )
                }
            }
        }
        item { GroupHeader(stringResource(R.string.set_prefs_longpress_header)) }
        item {
            val r = KeyboardSettings.LONG_PRESS_RANGE
            SliderCard(
                title = stringResource(R.string.set_long_press_delay),
                value = s.longPressDelayMs.toFloat(),
                range = r.first.toFloat()..r.last.toFloat(),
                steps = (r.last - r.first) / SettingsRules.LONG_PRESS_STEP_MS - 1,
                startLabel = stringResource(R.string.set_short),
                endLabel = stringResource(R.string.set_long),
                valueLabel = { stringResourceMs(it.roundToInt()) },
                onCommit = { v -> controller.set { it.copy(longPressDelayMs = SettingsRules.snapLongPress(v.roundToInt())) } },
            )
        }
        item {
            GroupCard {
                row {
                    // Without hints there is nothing in the corner to swipe to. / İpucu yoksa köşede kaydırılacak bir şey yok.
                    SwitchRow(
                        stringResource(R.string.set_swipe_up_hint), s.swipeUpHint,
                        { v -> controller.set { it.copy(swipeUpHint = v) } },
                        SettingsIcons.Gesture, stringResource(R.string.set_swipe_up_hint_summary),
                        enabled = s.keyHints,
                    )
                }
            }
        }
    }
}

@Composable
private fun stringResourceMs(ms: Int): String = stringResource(R.string.set_ms, ms)

// ---------------------------------------------------------------------------------------------
// A06 Glide / Kaydırarak yazma
// ---------------------------------------------------------------------------------------------

@Composable
internal fun GlideScreen(controller: SettingsController, onBack: () -> Unit) {
    val s = controller.current
    SettingsPage(stringResource(R.string.set_glide_title), onBack) {
        item { GroupHeader(stringResource(R.string.set_glide_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_glide_typing), s.glideTyping, { v -> controller.set { it.copy(glideTyping = v) } },
                        SettingsIcons.Gesture, stringResource(R.string.set_glide_typing_summary),
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_glide_trail), s.glideTrail, { v -> controller.set { it.copy(glideTrail = v) } },
                        SettingsIcons.Palette, stringResource(R.string.set_glide_trail_summary), enabled = s.glideTyping,
                    )
                }
            }
        }
        item { GroupHeader(stringResource(R.string.set_gestures_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_space_cursor), s.spaceCursorSlide,
                        { v -> controller.set { it.copy(spaceCursorSlide = v) } },
                        SettingsIcons.KeyboardArrowRight, stringResource(R.string.set_space_cursor_summary),
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_delete_swipe), s.deleteSwipe, { v -> controller.set { it.copy(deleteSwipe = v) } },
                        SettingsIcons.Backspace, stringResource(R.string.set_delete_swipe_summary),
                    )
                }
            }
        }
        item { FootNote(stringResource(R.string.set_glide_footnote)) }
    }
}

// ---------------------------------------------------------------------------------------------
// A07 Correction / Düzeltme ve öneriler
// ---------------------------------------------------------------------------------------------

@Composable
internal fun CorrectionScreen(controller: SettingsController, onBack: () -> Unit) {
    val s = controller.current
    SettingsPage(stringResource(R.string.set_correction_title), onBack) {
        item { GroupHeader(stringResource(R.string.set_suggestions_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_show_suggestions), s.showSuggestions,
                        { v -> controller.set { it.copy(showSuggestions = v) } }, RubyIcons.History,
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_next_word), s.nextWordPrediction,
                        { v -> controller.set { it.copy(nextWordPrediction = v) } },
                        SettingsIcons.KeyboardArrowRight, stringResource(R.string.set_next_word_summary), enabled = s.showSuggestions,
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_learn_words), s.learnWords, { v -> controller.set { it.copy(learnWords = v) } },
                        RubyIcons.Person, stringResource(R.string.set_learn_words_summary),
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_block_offensive), s.blockOffensive,
                        { v -> controller.set { it.copy(blockOffensive = v) } }, SettingsIcons.Block,
                    )
                }
            }
        }
        item { GroupHeader(stringResource(R.string.set_correction_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_auto_correct), s.autoCorrect, { v -> controller.set { it.copy(autoCorrect = v) } },
                        SettingsIcons.Spellcheck, stringResource(R.string.set_auto_correct_summary),
                    )
                }
            }
        }
        item { FootNote(stringResource(R.string.set_correction_footnote)) }
        item { GroupHeader(stringResource(R.string.set_touch_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_adaptive_hitbox), s.adaptiveHitbox,
                        { v -> controller.set { it.copy(adaptiveHitbox = v) } },
                        RubyIcons.TouchApp, stringResource(R.string.set_adaptive_hitbox_summary),
                    )
                }
            }
        }
        item { FootNote(stringResource(R.string.set_adaptive_hitbox_footnote)) }
    }
}

// ---------------------------------------------------------------------------------------------
// A09 Sound & vibration / Ses ve titreşim
// ---------------------------------------------------------------------------------------------

@Composable
internal fun SoundScreen(controller: SettingsController, onBack: () -> Unit) {
    val s = controller.current
    SettingsPage(stringResource(R.string.set_sound_title), onBack) {
        item { GroupHeader(stringResource(R.string.set_vibration_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_haptics), s.haptics, { v -> controller.set { it.copy(haptics = v) } },
                        RubyIcons.Vibration,
                    )
                }
            }
        }
        item {
            SliderCard(
                title = stringResource(R.string.set_haptic_strength),
                value = s.hapticStrength.toFloat(),
                range = 0f..100f,
                startLabel = stringResource(R.string.set_strength_light),
                endLabel = stringResource(R.string.set_strength_strong),
                valueLabel = { strengthLabel(it.roundToInt()) },
                enabled = s.haptics,
                onCommit = { v -> controller.set { it.copy(hapticStrength = v.roundToInt().coerceIn(0, 100)) } },
            )
        }
        item { GroupHeader(stringResource(R.string.set_sound_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_key_sound), s.keySound, { v -> controller.set { it.copy(keySound = v) } },
                        SettingsIcons.VolumeUp,
                    )
                }
            }
        }
        item {
            SliderCard(
                title = stringResource(R.string.set_sound_volume),
                value = s.soundVolume.toFloat(),
                range = 0f..100f,
                startLabel = stringResource(R.string.set_quiet),
                endLabel = stringResource(R.string.set_loud),
                valueLabel = { percentLabel(it.roundToInt()) },
                enabled = s.keySound,
                onCommit = { v -> controller.set { it.copy(soundVolume = v.roundToInt().coerceIn(0, 100)) } },
            )
        }
        item { FootNote(stringResource(R.string.set_sound_footnote)) }
    }
}
