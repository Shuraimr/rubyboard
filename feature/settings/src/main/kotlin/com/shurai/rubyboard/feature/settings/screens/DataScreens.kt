// Screens that also act on stored data: A10 Clipboard, A11 Privacy, A12 About.
// Destructive actions always go through a confirm dialog.
// Saklanan veriye de dokunan ekranlar: A10 Pano, A11 Gizlilik, A12 Hakkında. Yıkıcı işlemler hep onay ister.
package com.shurai.rubyboard.feature.settings.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.shurai.rubyboard.core.designsystem.icon.RubyIcons
import com.shurai.rubyboard.core.designsystem.icon.SettingsIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.ClipboardRepository
import com.shurai.rubyboard.core.model.LearnedWordsRepository
import com.shurai.rubyboard.feature.settings.R
import com.shurai.rubyboard.feature.settings.SettingsController
import com.shurai.rubyboard.feature.settings.logic.SettingsRules
import com.shurai.rubyboard.feature.settings.ui.ConfirmDialog
import com.shurai.rubyboard.feature.settings.ui.FootNote
import com.shurai.rubyboard.feature.settings.ui.GroupCard
import com.shurai.rubyboard.feature.settings.ui.GroupHeader
import com.shurai.rubyboard.feature.settings.ui.InfoCard
import com.shurai.rubyboard.feature.settings.ui.NavRow
import com.shurai.rubyboard.feature.settings.ui.RadioRow
import com.shurai.rubyboard.feature.settings.ui.Segmented
import com.shurai.rubyboard.feature.settings.ui.SettingRow
import com.shurai.rubyboard.feature.settings.ui.SettingsPage
import com.shurai.rubyboard.feature.settings.ui.SwitchRow
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// A10 Clipboard / Pano
// ---------------------------------------------------------------------------------------------

@Composable
internal fun ClipboardScreen(controller: SettingsController, clipboard: ClipboardRepository, onBack: () -> Unit) {
    val s = controller.current
    val scope = rememberCoroutineScope()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    SettingsPage(stringResource(R.string.set_clip_title), onBack) {
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_clip_history), s.clipboardHistory,
                        { v -> controller.set { it.copy(clipboardHistory = v) } },
                        SettingsIcons.ContentPaste, stringResource(R.string.set_clip_history_summary),
                    )
                }
                row {
                    SwitchRow(
                        stringResource(R.string.set_clip_suggestion), s.clipboardSuggestion,
                        { v -> controller.set { it.copy(clipboardSuggestion = v) } },
                        RubyIcons.History, stringResource(R.string.set_clip_suggestion_summary),
                    )
                }
                row {
                    // Not a switch on purpose: sensitive copies are never stored. / Bilerek anahtar değil: hassas kopyalar hiç saklanmaz.
                    SettingRow(
                        title = stringResource(R.string.set_clip_sensitive),
                        summary = stringResource(R.string.set_clip_sensitive_summary),
                        icon = RubyIcons.VisibilityOff,
                    )
                }
            }
        }
        item { GroupHeader(stringResource(R.string.set_clip_keep_header)) }
        item {
            val choice = SettingsRules.expiryChoice(s.clipboardExpiryMinutes)
            GroupCard(dividerInset = false) {
                for (m in SettingsRules.CLIPBOARD_EXPIRY_MINUTES) {
                    row {
                        RadioRow(
                            title = if (m == SettingsRules.EXPIRY_NEVER) {
                                stringResource(R.string.set_clip_keep_never)
                            } else {
                                stringResource(R.string.set_clip_delete_after, expiryLabel(m))
                            },
                            selected = choice == m,
                            onClick = { controller.set { it.copy(clipboardExpiryMinutes = m) } },
                        )
                    }
                }
            }
        }
        item { FootNote(stringResource(R.string.set_clip_pinned_note)) }
        item { GroupHeader(stringResource(R.string.set_clip_max_header)) }
        item {
            val options = SettingsRules.CLIPBOARD_MAX_ITEMS
            Segmented(
                options = options.map { it.toString() },
                selected = options.indexOf(SettingsRules.nearest(s.clipboardMaxItems, options)),
                onSelect = { i -> controller.set { it.copy(clipboardMaxItems = options[i]) } },
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
        item {
            GroupCard {
                row {
                    NavRow(
                        stringResource(R.string.set_clip_clear),
                        { confirmClear = true },
                        RubyIcons.Delete,
                        stringResource(R.string.set_clip_clear_summary),
                        chevron = false,
                    )
                }
            }
        }
    }
    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.set_clip_clear_confirm_title),
            text = stringResource(R.string.set_clip_clear_confirm_text),
            confirmLabel = stringResource(R.string.set_delete),
            onConfirm = { scope.launch { clipboard.clear(keepPinned = true) } },
            onDismiss = { confirmClear = false },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// A11 Privacy / Gizlilik
// ---------------------------------------------------------------------------------------------

@Composable
internal fun PrivacyScreen(controller: SettingsController, learnedWords: LearnedWordsRepository, onBack: () -> Unit) {
    val s = controller.current
    val scope = rememberCoroutineScope()
    var confirm by rememberSaveable { mutableStateOf(false) }
    SettingsPage(stringResource(R.string.set_privacy_title), onBack) {
        item {
            InfoCard(
                icon = RubyIcons.Lock,
                title = stringResource(R.string.set_no_internet_title),
                text = stringResource(R.string.set_no_internet_text),
            )
        }
        item { GroupHeader(stringResource(R.string.set_learning_header)) }
        item {
            GroupCard {
                row {
                    SwitchRow(
                        stringResource(R.string.set_learn_words), s.learnWords, { v -> controller.set { it.copy(learnWords = v) } },
                        RubyIcons.Person, stringResource(R.string.set_learn_words_summary),
                    )
                }
                row {
                    SettingRow(
                        title = stringResource(R.string.set_password_no_suggestions),
                        summary = stringResource(R.string.set_always_on),
                        icon = RubyIcons.Lock,
                    )
                }
            }
        }
        item {
            GroupCard {
                row {
                    NavRow(
                        stringResource(R.string.set_delete_learned),
                        { confirm = true },
                        RubyIcons.Delete,
                        stringResource(R.string.set_delete_learned_summary),
                        chevron = false,
                    )
                }
            }
        }
    }
    if (confirm) {
        ConfirmDialog(
            title = stringResource(R.string.set_delete_learned_confirm_title),
            text = stringResource(R.string.set_delete_learned_confirm_text),
            confirmLabel = stringResource(R.string.set_delete),
            onConfirm = { scope.launch { learnedWords.clear() } },
            onDismiss = { confirm = false },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// A12 About / Hakkında
// ---------------------------------------------------------------------------------------------

internal const val SOURCE_URL = "https://github.com/Shuraimr/rubyboard"
internal const val LICENSE_URL = "https://github.com/Shuraimr/rubyboard/blob/main/LICENSE"

/**
 * Opens a web page in the user's browser. The keyboard has no INTERNET permission; the browser does the fetching.
 * Web sayfasını kullanıcının tarayıcısında açar. Klavyenin INTERNET izni yok; indirmeyi tarayıcı yapar.
 */
internal fun Context.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No browser installed: nothing sensible to do. / Tarayıcı yok: yapılacak anlamlı bir şey yok.
    }
}

@Composable
internal fun AboutScreen(versionName: String, onOpenLauncherUpdates: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var showLicences by rememberSaveable { mutableStateOf(false) }
    SettingsPage(stringResource(R.string.set_about_title), onBack) {
        item {
            GroupCard {
                row { SettingRow(stringResource(R.string.set_version), icon = RubyIcons.Info, summary = versionName) }
                row {
                    NavRow(
                        stringResource(R.string.set_updates),
                        onOpenLauncherUpdates,
                        RubyIcons.SystemUpdate,
                        stringResource(R.string.set_updates_summary),
                    )
                }
                row {
                    NavRow(
                        stringResource(R.string.set_source_code),
                        { context.openUrl(SOURCE_URL) },
                        RubyIcons.OpenInNew,
                        stringResource(R.string.set_source_code_summary),
                    )
                }
                row {
                    NavRow(
                        stringResource(R.string.set_licence),
                        { context.openUrl(LICENSE_URL) },
                        RubyIcons.Description,
                        stringResource(R.string.set_licence_summary),
                    )
                }
                row {
                    NavRow(
                        stringResource(R.string.set_oss_licences),
                        { showLicences = true },
                        RubyIcons.Description,
                        stringResource(R.string.set_oss_licences_summary),
                    )
                }
            }
        }
    }
    if (showLicences) {
        OssLicencesDialog(onDismiss = { showLicences = false })
    }
}

@Composable
private fun OssLicencesDialog(onDismiss: () -> Unit) {
    val items = listOf(
        R.string.set_oss_material_icons to R.string.set_oss_material_icons_licence,
        R.string.set_oss_material_symbols to R.string.set_oss_material_symbols_licence,
        R.string.set_oss_lucide to R.string.set_oss_lucide_licence,
        R.string.set_oss_phosphor to R.string.set_oss_phosphor_licence,
        R.string.set_oss_inter to R.string.set_oss_inter_licence,
        R.string.set_oss_atkinson to R.string.set_oss_atkinson_licence,
        R.string.set_oss_maple to R.string.set_oss_maple_licence,
        R.string.set_oss_frequencywords to R.string.set_oss_frequencywords_licence,
        R.string.set_oss_unicode to R.string.set_oss_unicode_licence,
        R.string.set_oss_androidx to R.string.set_oss_androidx_licence,
    )
    // Licences that require their notice in every copy. / Bildiriminin her kopyada bulunmasını isteyen lisanslar.
    val fullTexts = mapOf(
        R.string.set_oss_lucide to R.string.set_oss_lucide_text,
        R.string.set_oss_phosphor to R.string.set_oss_phosphor_text,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RubyTheme.colors.yuzey2,
        titleContentColor = RubyTheme.colors.yazi,
        title = { Text(stringResource(R.string.set_oss_licences)) },
        text = {
            // Scrolls because the ISC and MIT notices must be shown in full. / ISC ve MIT metinleri tam gösterilmeli, kaydırılır.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                items.forEachIndexed { i, (name, licence) ->
                    if (i > 0) Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(name),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = RubyTheme.colors.yazi,
                    )
                    Text(stringResource(licence), style = MaterialTheme.typography.bodySmall, color = RubyTheme.colors.yazi2)
                    fullTexts[name]?.let { text ->
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(text), style = MaterialTheme.typography.labelSmall, color = RubyTheme.colors.yazi2)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.set_close), color = RubyTheme.colors.vurgu) }
        },
    )
}
