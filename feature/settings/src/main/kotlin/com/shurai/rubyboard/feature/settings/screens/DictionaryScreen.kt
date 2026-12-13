// A08 Personal dictionary: add, search, filter by language, delete words; export/import; clear learned words.
// Filtering and sorting run on Dispatchers.Default because learned data can hold thousands of words.
// A08 Kişisel sözlük: kelime ekle, ara, dile göre süz, sil; dışa/içe aktar; öğrenilenleri sil.
// Süzme ve sıralama Dispatchers.Default'ta çalışır; öğrenilen veri binlerce kelime tutabilir.
package com.shurai.rubyboard.feature.settings.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.designsystem.icon.RubyIcons
import com.shurai.rubyboard.core.designsystem.icon.SettingsIcons
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.LearnedData
import com.shurai.rubyboard.core.model.LearnedWordsRepository
import com.shurai.rubyboard.feature.settings.R
import com.shurai.rubyboard.feature.settings.SettingsController
import com.shurai.rubyboard.feature.settings.logic.DictionaryEntry
import com.shurai.rubyboard.feature.settings.logic.PersonalDictionary
import com.shurai.rubyboard.feature.settings.ui.ChoiceChips
import com.shurai.rubyboard.feature.settings.ui.ConfirmDialog
import com.shurai.rubyboard.feature.settings.ui.FootNote
import com.shurai.rubyboard.feature.settings.ui.Gutter
import com.shurai.rubyboard.feature.settings.ui.GroupCard
import com.shurai.rubyboard.feature.settings.ui.GroupHeader
import com.shurai.rubyboard.feature.settings.ui.NavRow
import com.shurai.rubyboard.feature.settings.ui.RowDivider
import com.shurai.rubyboard.feature.settings.ui.Segmented
import com.shurai.rubyboard.feature.settings.ui.SettingsPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun DictionaryScreen(
    controller: SettingsController,
    learnedWords: LearnedWordsRepository,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onBack: () -> Unit,
) {
    val s = controller.current
    val scope = rememberCoroutineScope()
    val data by learnedWords.data.collectAsState(initial = null)
    val queryState = rememberTextFieldState()
    val query by remember { derivedStateOf { queryState.text.toString() } }
    // -1 = all languages, otherwise Language ordinal. / -1 = tüm diller, yoksa Language sırası.
    var filter by rememberSaveable { mutableStateOf(-1) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<DictionaryEntry?>(null) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    val all by produceState<List<DictionaryEntry>?>(null, data) {
        val d = data ?: return@produceState
        value = withContext(Dispatchers.Default) { PersonalDictionary.entries(d) }
    }
    val shown by produceState<List<DictionaryEntry>>(emptyList(), all, query, filter) {
        val list = all ?: return@produceState
        val lang = Language.entries.getOrNull(filter)
        value = withContext(Dispatchers.Default) { PersonalDictionary.filterAndSort(list, query, lang) }
    }
    val presentLanguages = remember(all) { all.orEmpty().map { it.language }.toSet() }

    fun update(transform: (LearnedData) -> LearnedData) {
        scope.launch { learnedWords.update(transform) }
    }

    // Zero spacing so word slices touch; other items carry their own padding.
    // Sıfır boşluk ki kelime dilimleri birleşsin; diğer öğeler kendi boşluğunu taşır.
    SettingsPage(stringResource(R.string.set_dictionary_title), onBack, modifier = Modifier.imePadding(), spacing = 0.dp) {
        item(key = "add") {
            GroupCard {
                row { NavRow(stringResource(R.string.set_dict_add), { adding = true }, RubyIcons.Add, chevron = false) }
            }
        }
        item(key = "search") { Box(Modifier.padding(top = 8.dp)) { SearchField(queryState) } }
        if (presentLanguages.size > 1) {
            item(key = "filter") {
                val opts = listOf(stringResource(R.string.set_all)) + Language.entries.map { languageName(it) }
                ChoiceChips(
                    options = opts,
                    selected = setOf(filter + 1),
                    onToggle = { i -> filter = i - 1 },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        item(key = "words-h") {
            GroupHeader(stringResource(R.string.set_dict_words_header, all?.size ?: 0), Modifier.padding(top = 8.dp, bottom = 8.dp))
        }
        if (all != null && shown.isEmpty()) {
            item(key = "empty") {
                FootNote(stringResource(if (all.isNullOrEmpty()) R.string.set_dict_empty else R.string.set_dict_no_match))
            }
        }
        itemsIndexed(shown, key = { _, it -> "w:${it.language.tag}:${it.word}" }) { i, e ->
            WordRow(e, first = i == 0, last = i == shown.lastIndex, onClick = { selected = e })
        }
        item(key = "backup-h") { GroupHeader(stringResource(R.string.set_dict_backup_header), Modifier.padding(top = 8.dp, bottom = 8.dp)) }
        item(key = "backup") {
            GroupCard {
                row { NavRow(stringResource(R.string.set_dict_export), onExport, SettingsIcons.Upload, stringResource(R.string.set_dict_export_summary)) }
                row { NavRow(stringResource(R.string.set_dict_import), onImport, RubyIcons.Download, stringResource(R.string.set_dict_import_summary)) }
                row {
                    NavRow(
                        stringResource(R.string.set_dict_clear_learned),
                        { confirmClear = true },
                        RubyIcons.Delete,
                        stringResource(R.string.set_dict_clear_learned_summary),
                        chevron = false,
                    )
                }
            }
        }
    }

    if (adding) {
        AddWordDialog(
            languages = s.languages,
            initial = if (s.activeLanguage in s.languages) s.activeLanguage else s.languages.first(),
            onAdd = { lang, word -> update { PersonalDictionary.add(it, lang, word) } },
            onDismiss = { adding = false },
        )
    }
    selected?.let { e ->
        WordDialog(
            entry = e,
            onDelete = { update { PersonalDictionary.delete(it, e.language, e.word) } },
            onDismiss = { selected = null },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.set_dict_clear_confirm_title),
            text = stringResource(R.string.set_dict_clear_confirm_text),
            confirmLabel = stringResource(R.string.set_delete),
            onConfirm = { update { PersonalDictionary.clearLearned(it) } },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun SearchField(query: TextFieldState) {
    val shape = RubyTheme.corners.pill
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(RubyTheme.colors.yuzey1)
            .border(1.dp, RubyTheme.colors.kenar.copy(alpha = 0.5f), shape)
            .padding(start = Gutter, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(RubyIcons.Search, null, tint = RubyTheme.colors.yazi2, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            if (query.text.isEmpty()) {
                Text(stringResource(R.string.set_dict_search), style = MaterialTheme.typography.bodyMedium, color = RubyTheme.colors.yazi2)
            }
            BasicTextField(
                state = query,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = RubyTheme.colors.yazi),
                cursorBrush = SolidColor(RubyTheme.colors.vurgu),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.text.isNotEmpty()) {
            IconButton(onClick = { query.clearText() }) {
                Icon(RubyIcons.Close, stringResource(R.string.set_clear), tint = RubyTheme.colors.yazi2)
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
    }
}

/**
 * A word as one slice of a visual card: rounded on top for the first row and at the bottom for the last.
 * Why slices: rows stay lazy items (thousands of words) yet look like Figma's single "grup kartı".
 *
 * Görsel kartın bir dilimi olarak kelime: ilk satırda üstte, son satırda altta yuvarlak.
 * Neden dilim: satırlar tembel öğe kalır (binlerce kelime) ama Figma'daki tek "grup kartı" gibi görünür.
 */
@Composable
private fun WordRow(e: DictionaryEntry, first: Boolean, last: Boolean, onClick: () -> Unit) {
    val r = 24.dp
    val shape = RubyTheme.corners.shape(
        topStart = if (first) r else 0.dp,
        topEnd = if (first) r else 0.dp,
        bottomEnd = if (last) r else 0.dp,
        bottomStart = if (last) r else 0.dp,
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(RubyTheme.colors.yuzey1)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = Gutter, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(e.word, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = RubyTheme.colors.yazi)
                Text(entrySummary(e), style = MaterialTheme.typography.bodySmall, color = RubyTheme.colors.yazi2)
            }
            Icon(RubyIcons.ChevronRight, null, tint = RubyTheme.colors.yazi2, modifier = Modifier.size(20.dp))
        }
        if (!last) RowDivider(inset = false)
    }
}

@Composable
private fun entrySummary(e: DictionaryEntry): String {
    val lang = languageName(e.language)
    return if (e.userAdded) lang else stringResource(R.string.set_dict_learned_in, lang)
}

@Composable
private fun WordDialog(entry: DictionaryEntry, onDelete: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RubyTheme.colors.yuzey2,
        titleContentColor = RubyTheme.colors.yazi,
        textContentColor = RubyTheme.colors.yazi2,
        title = { Text(entry.word) },
        text = {
            Text(
                if (entry.count > 0) {
                    stringResource(R.string.set_dict_word_detail_count, entrySummary(entry), entry.count)
                } else {
                    entrySummary(entry)
                },
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onDelete()
                onDismiss()
            }) { Text(stringResource(R.string.set_delete), color = RubyTheme.colors.vurgu) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.set_close), color = RubyTheme.colors.yazi2) }
        },
    )
}

@Composable
private fun AddWordDialog(
    languages: List<Language>,
    initial: Language,
    onAdd: (Language, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var lang by rememberSaveable { mutableStateOf(initial) }
    val valid = PersonalDictionary.normalize(text) != null
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RubyTheme.colors.yuzey2,
        titleContentColor = RubyTheme.colors.yazi,
        title = { Text(stringResource(R.string.set_dict_add)) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.set_dict_word)) },
                    isError = text.isNotBlank() && !valid,
                    supportingText = if (text.isNotBlank() && !valid) {
                        { Text(stringResource(R.string.set_dict_word_invalid)) }
                    } else {
                        null
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RubyTheme.colors.vurgu,
                        focusedLabelColor = RubyTheme.colors.vurgu,
                        cursorColor = RubyTheme.colors.vurgu,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (languages.size > 1) {
                    Spacer(Modifier.height(12.dp))
                    Segmented(
                        options = languages.map { languageName(it) },
                        selected = languages.indexOf(lang).coerceAtLeast(0),
                        onSelect = { lang = languages[it] },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onAdd(lang, text)
                    onDismiss()
                },
            ) { Text(stringResource(R.string.set_add), color = if (valid) RubyTheme.colors.vurgu else RubyTheme.colors.yazi2) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.set_cancel), color = RubyTheme.colors.yazi2) }
        },
    )
}
