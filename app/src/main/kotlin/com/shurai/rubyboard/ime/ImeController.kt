// The keyboard's brain: owns KeyboardState, turns KeyActions into InputConnection edits, keeps the word being
// typed as composing text, asks the dictionary for suggestions off the main thread and learns committed words.
// Why one class: every action depends on the same moving parts (composing word, shift, last auto-correction),
// so splitting them would scatter that shared state.
//
// Klavyenin beyni: KeyboardState'in sahibi; KeyAction'ları InputConnection düzenlemelerine çevirir, yazılan kelimeyi
// composing metni olarak tutar, sözlükten ana iş parçacığı dışında öneri ister ve yazılan kelimeleri öğrenir.
// Neden tek sınıf: her eylem aynı parçalara (yazılan kelime, büyük harf, son otomatik düzeltme) dayanır;
// bölmek bu ortak durumu dağıtırdı.
package com.shurai.rubyboard.ime

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.shurai.rubyboard.core.model.ClipboardRepository
import com.shurai.rubyboard.core.model.Direction
import com.shurai.rubyboard.core.model.EmojiRecentsRepository
import com.shurai.rubyboard.core.model.EnterKind
import com.shurai.rubyboard.core.model.FieldType
import com.shurai.rubyboard.core.model.ClipInput
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.KeyboardState
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.LearnedWordsRepository
import com.shurai.rubyboard.core.model.Panel
import com.shurai.rubyboard.core.model.SettingsRepository
import com.shurai.rubyboard.core.model.ShiftState
import com.shurai.rubyboard.core.model.StripContent
import com.shurai.rubyboard.core.model.Suggestion
import com.shurai.rubyboard.core.model.SuggestionEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the controller needs from the service (kept as an interface so it stays testable). / Servisten gerekenler. */
internal interface ImeHost {
    val inputConnection: InputConnection?
    val editorInfo: EditorInfo?
    fun sendKey(keyCode: Int, metaState: Int = 0)
    fun performEditorAction(action: Int)
    fun hideKeyboard()
    fun switchIme()
    fun openSettings()
    fun feedback()
    fun canSwitchIme(): Boolean
    fun recordOwnCopy(text: String)
    fun dismissClipboardOffer()
}

internal class ImeController(
    private val host: ImeHost,
    private val scope: CoroutineScope,
    private val engine: SuggestionEngine,
    private val engineDispatcher: CoroutineDispatcher,
    private val settingsRepository: SettingsRepository,
    private val clipboard: ClipboardRepository,
    private val learnedWords: LearnedWordsRepository,
    private val emojiRecents: EmojiRecentsRepository,
) {
    private val _state = MutableStateFlow(KeyboardState())
    val state: StateFlow<KeyboardState> = _state.asStateFlow()

    var settings: KeyboardSettings = KeyboardSettings()
        private set

    // The word being typed, mirrored as composing text in the editor. / Yazılan kelime; düzenleyicide composing metni.
    private val composing = StringBuilder()

    // Last auto-correction, so an immediate backspace can undo it. / Son otomatik düzeltme; hemen geri tuşu geri alır.
    private var lastCorrection: Pair<String, String>? = null

    // The word committed by glide; next glide adds a space first. / Kaydırmayla yazılan kelime; sonraki kaydırma önce boşluk ekler.
    private var lastWasGlide = false
    private var lastSpaceAt = 0L
    private var suggestJob: Job? = null
    private var noSuggestionsField = false
    private var appIncognito = false
    private var clipOffer: String? = null
    private var learnedDirty = false

    // Cursor the controller expects after its own edits; other moves come from the user tapping. / Beklenen imleç.
    private var expectedCursor = -1

    fun onSettings(new: KeyboardSettings) {
        val languageChanged = new.activeLanguage != settings.activeLanguage
        settings = new
        _state.update {
            it.copy(
                language = new.activeLanguage,
                incognito = incognito(),
            )
        }
        if (languageChanged) refreshSuggestions() else refreshNextChars()
    }

    fun onStartInput(info: EditorInfo, restarting: Boolean) {
        composing.clear()
        lastCorrection = null
        lastWasGlide = false
        val field = info.fieldType()
        noSuggestionsField = info.noSuggestions()
        appIncognito = info.wantsIncognito()
        _state.update {
            it.copy(
                page = field.startPage(),
                fieldType = field,
                enterKind = info.enterKind(),
                panel = null,
                emojiSearchQuery = null,
                clipInput = null,
                selectionMode = false,
                hasSelection = info.initialSelStart != info.initialSelEnd,
                canSwitchIme = host.canSwitchIme(),
                incognito = incognito(),
                language = settings.activeLanguage,
            )
        }
        expectedCursor = info.initialSelEnd
        updateAutoShift()
        refreshStrip()
    }

    fun onFinishInput() {
        commitComposing(learn = true)
        persistLearned()
    }

    fun onClipboardOffer(text: String?) {
        clipOffer = if (settings.clipboardSuggestion) text else null
        refreshStrip()
    }

    /** Selection moved; if the user moved the cursor themselves, drop the composing word. / Seçim değişti. */
    fun onUpdateSelection(newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        _state.update { it.copy(hasSelection = newSelStart != newSelEnd) }
        val userMoved = newSelEnd != expectedCursor &&
            (composing.isNotEmpty() && (candidatesEnd != newSelEnd || candidatesStart < 0))
        expectedCursor = newSelEnd
        if (userMoved) {
            host.inputConnection?.finishComposingText()
            composing.clear()
            lastCorrection = null
            refreshStrip()
        }
        if (composing.isEmpty()) updateAutoShift()
    }

    fun handle(action: KeyAction) {
        when (action) {
            KeyAction.KeyDownFeedback -> host.feedback()
            is KeyAction.Text -> typeText(action.text)
            KeyAction.Space -> space()
            KeyAction.Backspace -> backspace()
            is KeyAction.DeleteWords -> deleteWords(action.count)
            is KeyAction.PreviewDeleteWords -> previewDeleteWords(action.count)
            KeyAction.Enter -> enter()
            is KeyAction.Glide -> glide(action)
            KeyAction.Shift -> _state.update {
                it.copy(shift = if (it.shift == ShiftState.OFF) ShiftState.ONCE else ShiftState.OFF)
            }
            KeyAction.CapsLock -> _state.update { it.copy(shift = ShiftState.CAPS_LOCK) }
            is KeyAction.ShowPage -> {
                _state.update { it.copy(page = action.page) }
                refreshNextChars()
            }
            is KeyAction.SwitchLanguage -> switchLanguage(action.language)
            KeyAction.SwitchIme -> host.switchIme()
            KeyAction.HideKeyboard -> host.hideKeyboard()
            // Voice typing and the incognito toggle were removed at the user's request; nothing sends these any more.
            // Sesle yazma ve gizli mod düğmesi kullanıcının isteğiyle kaldırıldı; artık bunları gönderen yok.
            KeyAction.Voice, KeyAction.ToggleIncognito -> Unit
            KeyAction.OpenSettings -> host.openSettings()
            is KeyAction.SetOneHanded -> scope.launch { settingsRepository.update { it.copy(oneHanded = action.mode) } }
            is KeyAction.OpenPanel -> openPanel(action.panel)
            KeyAction.ClosePanel -> closePanel()
            KeyAction.StartEmojiSearch -> {
                _state.update { it.copy(emojiSearchQuery = "", page = KeyPage.LETTERS) }
            }
            KeyAction.StopEmojiSearch -> _state.update { it.copy(emojiSearchQuery = null) }
            // Clipboard search/edit is typed over the letters, like emoji search. / Pano arama/düzenleme harflerin üstünde yazılır.
            KeyAction.StartClipSearch -> startClipInput(ClipInput.Search(""))
            is KeyAction.StartClipEdit -> startClipInput(ClipInput.Edit(action.id, action.text))
            KeyAction.StopClipInput -> {
                _state.update { it.copy(clipInput = null, panel = Panel.CLIPBOARD) }
                refreshStrip()
            }
            is KeyAction.EditClip -> scope.launch { clipboard.edit(action.id, action.text) }
            is KeyAction.PickEmoji -> pickEmoji(action.emoji)
            is KeyAction.MoveCursor -> moveCursor(action.delta)
            is KeyAction.Arrow -> arrow(action.direction)
            KeyAction.LineStart -> lineEdge(KeyEvent.KEYCODE_MOVE_HOME)
            KeyAction.LineEnd -> lineEdge(KeyEvent.KEYCODE_MOVE_END)
            KeyAction.ToggleSelectionMode -> _state.update { it.copy(selectionMode = !it.selectionMode) }
            KeyAction.SelectAll -> contextMenu(android.R.id.selectAll)
            KeyAction.Cut -> copyOrCut(cut = true)
            KeyAction.Copy -> copyOrCut(cut = false)
            KeyAction.Paste -> {
                commitComposing(learn = true)
                contextMenu(android.R.id.paste)
            }
            KeyAction.Undo -> ctrlKey(KeyEvent.KEYCODE_Z, shift = false)
            KeyAction.Redo -> ctrlKey(KeyEvent.KEYCODE_Z, shift = true)
            is KeyAction.PickSuggestion -> pickSuggestion(action.suggestion)
            is KeyAction.ForgetSuggestion -> forget(action.suggestion)
            is KeyAction.PasteClip -> pasteClip(action.text)
            is KeyAction.PinClip -> scope.launch { clipboard.setPinned(action.id, action.pinned) }
            is KeyAction.DeleteClip -> scope.launch { clipboard.delete(action.id) }
            KeyAction.ClearClipboard -> scope.launch { clipboard.clear(keepPinned = true) }
            KeyAction.PinClipboardOffer -> {
                val text = clipOffer
                if (text != null) scope.launch {
                    clipboard.items.first().firstOrNull { it.text == text }?.let { clipboard.setPinned(it.id, true) }
                }
                host.dismissClipboardOffer()
                clipOffer = null
                refreshStrip()
            }
            KeyAction.DismissClipboardOffer -> {
                host.dismissClipboardOffer()
                clipOffer = null
                refreshStrip()
            }
        }
    }

    // ---- Typing / Yazma -------------------------------------------------------------------------------

    private fun typeText(text: String) {
        if (clipType { it.type(text) }) return
        val search = _state.value.emojiSearchQuery
        if (search != null) {
            _state.update { it.copy(emojiSearchQuery = search + text) }
            return
        }
        val ic = host.inputConnection ?: return
        lastCorrection = null
        val isWordText = text.isNotEmpty() && text.all { TextOps.isWordChar(it) } && !text.all { it == '-' }
        if (isWordText && canCompose()) {
            if (lastWasGlide && composing.isNotEmpty()) {
                // Typing right after a glide starts a new word. / Kaydırmanın hemen ardından yazmak yeni kelime başlatır.
                commitComposing(learn = true)
                commit(" ")
            }
            lastWasGlide = false
            composing.append(text)
            ic.setComposingText(composing, 1)
            expectedCursor += text.length
            afterLetter()
            refreshSuggestions()
        } else {
            lastWasGlide = false
            commitComposing(learn = true)
            // Punctuation right after an auto-space: drop the space (e.g. "word ." → "word."). / Otomatik boşluğu kaldır.
            if (text.length == 1 && text[0] in ".,!?;:" ) {
                val before = ic.getTextBeforeCursor(1, 0)
                if (before == " " && System.currentTimeMillis() - lastSpaceAt < 1500) {
                    ic.deleteSurroundingText(1, 0)
                    expectedCursor -= 1
                }
            }
            commit(text)
            if (_state.value.shift == ShiftState.ONCE && text.any { it.isLetter() }) {
                _state.update { it.copy(shift = ShiftState.OFF) }
            }
            updateAutoShift()
            refreshStrip()
        }
    }

    private fun afterLetter() {
        if (_state.value.shift == ShiftState.ONCE) _state.update { it.copy(shift = ShiftState.OFF) }
    }

    private fun space() {
        if (clipType { it.type(" ") }) return
        if (_state.value.emojiSearchQuery != null) {
            _state.update { it.copy(emojiSearchQuery = it.emojiSearchQuery + " ") }
            return
        }
        val ic = host.inputConnection ?: return
        val now = System.currentTimeMillis()
        // Double space → ". " when it follows a word. / Kelimeden sonra çift boşluk → ". ".
        if (settings.doubleSpacePeriod && composing.isEmpty() && now - lastSpaceAt < 700 && _state.value.fieldType == FieldType.TEXT) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            if (before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
                ic.endBatchEdit()
                expectedCursor += 1
                lastSpaceAt = 0
                updateAutoShift()
                refreshStrip()
                return
            }
        }
        val typed = composing.toString()
        val correction = currentAutoCorrection(typed)
        if (correction != null) {
            ic.beginBatchEdit()
            ic.setComposingText(correction, 1)
            ic.finishComposingText()
            ic.commitText(" ", 1)
            ic.endBatchEdit()
            expectedCursor += correction.length - typed.length + 1
            learnWord(correction)
            composing.clear()
            lastCorrection = typed to correction
        } else {
            commitComposing(learn = true)
            commit(" ")
            lastCorrection = null
        }
        lastWasGlide = false
        lastSpaceAt = now
        // Symbols page returns to letters after a space (FlorisBoard habit). / Sembol sayfası boşluktan sonra harflere döner.
        if (_state.value.page == KeyPage.SYMBOLS_1 || _state.value.page == KeyPage.SYMBOLS_2) {
            _state.update { it.copy(page = KeyPage.LETTERS) }
        }
        updateAutoShift()
        refreshSuggestions()
    }

    private fun currentAutoCorrection(typed: String): String? {
        if (typed.isEmpty() || !settings.autoCorrect || noSuggestionsField) return null
        if (_state.value.fieldType != FieldType.TEXT) return null
        val strip = _state.value.strip as? StripContent.Suggestions ?: return null
        val pick = strip.items.firstOrNull { it.isAutoCorrect } ?: return null
        return pick.text.takeIf { !it.equals(typed, ignoreCase = false) }
    }

    private fun backspace() {
        if (clipType { it.backspace() }) return
        val search = _state.value.emojiSearchQuery
        if (search != null) {
            _state.update { it.copy(emojiSearchQuery = search.dropLast(1)) }
            return
        }
        val ic = host.inputConnection ?: return
        val correction = lastCorrection
        if (correction != null && composing.isEmpty()) {
            // Undo the auto-correction: "corrected " → "typed". / Otomatik düzeltmeyi geri al.
            val (typed, corrected) = correction
            val before = ic.getTextBeforeCursor(corrected.length + 1, 0)?.toString()
            lastCorrection = null
            if (before == "$corrected ") {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(corrected.length + 1, 0)
                composing.append(typed)
                ic.setComposingText(composing, 1)
                ic.endBatchEdit()
                expectedCursor += typed.length - corrected.length - 1
                engineLaunch { engine.forget(settings.activeLanguage, corrected) }
                refreshSuggestions()
                return
            }
        }
        lastCorrection = null
        if (composing.isNotEmpty()) {
            if (lastWasGlide) {
                // Backspace after glide removes the whole glided word. / Kaydırmadan sonra geri tuşu kelimeyi siler.
                expectedCursor -= composing.length
                composing.clear()
                ic.commitText("", 1)
                lastWasGlide = false
            } else {
                val cp = composing.codePointBefore(composing.length)
                composing.setLength(composing.length - Character.charCount(cp))
                expectedCursor -= Character.charCount(cp)
                ic.setComposingText(composing, 1)
            }
            if (composing.isEmpty()) updateAutoShift()
            refreshSuggestions()
            return
        }
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            host.sendKey(KeyEvent.KEYCODE_DEL)
            expectedCursor -= 1
        }
        updateAutoShift()
        refreshStrip()
    }

    private var deletePreviewChars = 0

    // Cursor and text captured when a delete swipe starts; the live selection would change both.
    // Silme kaydırması başlarken alınan imleç ve metin; canlı seçim ikisini de değiştirirdi.
    private var previewAnchor = -1
    private var previewBefore: CharSequence = ""

    private fun previewDeleteWords(count: Int) {
        val ic = host.inputConnection ?: return
        if (previewAnchor < 0) {
            commitComposing(learn = false)
            previewAnchor = cursorPosition() ?: return
            previewBefore = ic.getTextBeforeCursor(1000, 0) ?: ""
        }
        val chars = if (count <= 0) 0 else TextOps.charsForWords(previewBefore, count)
        deletePreviewChars = chars
        // Select the words that will go, so the user sees them. / Silinecek kelimeleri seç ki kullanıcı görsün.
        ic.setSelection(previewAnchor - chars, previewAnchor)
        if (count <= 0) previewAnchor = -1
    }

    private fun deleteWords(count: Int) {
        val ic = host.inputConnection ?: return
        commitComposing(learn = false)
        val selected = ic.getSelectedText(0)
        if (deletePreviewChars > 0 && !selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            val before = ic.getTextBeforeCursor(1000, 0) ?: return
            val chars = TextOps.charsForWords(before, count)
            if (chars > 0) ic.deleteSurroundingText(chars, 0)
        }
        deletePreviewChars = 0
        previewAnchor = -1
        expectedCursor = cursorPosition() ?: expectedCursor
        updateAutoShift()
        refreshStrip()
    }

    private fun enter() {
        // New line only while editing a clip; search ignores enter. / Yalnız düzenlemede yeni satır; arama enter'ı yok sayar.
        if (clipType { if (it is ClipInput.Edit) it.type("\n") else it }) return
        val search = _state.value.emojiSearchQuery
        if (search != null) {
            _state.update { it.copy(emojiSearchQuery = null) }
            return
        }
        val info = host.editorInfo
        commitComposing(learn = true)
        when (_state.value.enterKind) {
            EnterKind.NEW_LINE -> {
                host.sendKey(KeyEvent.KEYCODE_ENTER)
                expectedCursor += 1
            }
            else -> host.performEditorAction(info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_DONE)
        }
        updateAutoShift()
        refreshStrip()
    }

    private fun glide(action: KeyAction.Glide) {
        if (!settings.glideTyping) return
        val ic = host.inputConnection ?: return
        val language = settings.activeLanguage
        val previous = previousWordForContext()
        val shift = _state.value.shift
        scope.launch {
            val words = withContext(engineDispatcher) {
                engine.decodeGlide(language, action.path, action.keys, previous, limit = 4)
            }
            if (words.isEmpty()) return@launch
            val cased = words.map { applyShift(it, shift) }
            // A previous composing/glided word is committed with a space. / Önceki kelime boşlukla yazılır.
            if (composing.isNotEmpty()) {
                commitComposing(learn = true)
                commit(" ")
            } else {
                val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
                if (before.isNotEmpty() && !before[0].isWhitespace() && before[0] !in "([{\"'") commit(" ")
            }
            composing.append(cased.first())
            ic.setComposingText(composing, 1)
            expectedCursor += cased.first().length
            lastWasGlide = true
            if (shift == ShiftState.ONCE) _state.update { it.copy(shift = ShiftState.OFF) }
            showSuggestions(
                listOf(Suggestion(cased.first())) + cased.drop(1).map { Suggestion(it) },
            )
        }
    }

    private fun applyShift(word: String, shift: ShiftState): String = when (shift) {
        ShiftState.OFF -> word
        ShiftState.ONCE -> TextOps.capitalize(word, settings.activeLanguage)
        ShiftState.CAPS_LOCK -> word.uppercase(TextOps.locale(settings.activeLanguage))
    }

    private fun pickSuggestion(s: Suggestion) {
        val ic = host.inputConnection ?: return
        if (_state.value.strip !is StripContent.Suggestions) return
        val typedLength = composing.length
        ic.beginBatchEdit()
        ic.setComposingText(s.text, 1)
        ic.finishComposingText()
        ic.commitText(" ", 1)
        ic.endBatchEdit()
        expectedCursor += s.text.length - typedLength + 1
        // Picking even the verbatim word teaches it: the user chose it on purpose. / Bilerek seçildiği için öğrenilir.
        learnWord(s.text)
        composing.clear()
        lastCorrection = null
        lastWasGlide = false
        lastSpaceAt = System.currentTimeMillis()
        updateAutoShift()
        refreshSuggestions()
    }

    private fun forget(s: Suggestion) {
        val language = settings.activeLanguage
        engineLaunch {
            engine.forget(language, s.text)
            learnedDirty = true
        }
        refreshSuggestions()
    }

    private fun pickEmoji(emoji: String) {
        commitComposing(learn = true)
        commit(emoji)
        scope.launch { emojiRecents.use(emoji) }
        if (_state.value.emojiSearchQuery != null) _state.update { it.copy(emojiSearchQuery = null) }
    }

    private fun pasteClip(text: String) {
        if (_state.value.clipInput != null) _state.update { it.copy(clipInput = null) }
        commitComposing(learn = true)
        commit(text)
        host.dismissClipboardOffer()
        clipOffer = null
        if (_state.value.panel == Panel.CLIPBOARD) closePanel() else refreshStrip()
    }

    // ---- Cursor & editing / İmleç ve düzenleme ---------------------------------------------------------

    private fun moveCursor(delta: Int) {
        val ic = host.inputConnection ?: return
        commitComposing(learn = true)
        val pos = cursorPosition() ?: return
        val before = if (delta < 0) ic.getTextBeforeCursor(-delta, 0)?.length ?: 0 else 0
        val after = if (delta > 0) ic.getTextAfterCursor(delta, 0)?.length ?: 0 else 0
        val target = (pos + if (delta < 0) -before else after).coerceAtLeast(0)
        ic.setSelection(target, target)
        expectedCursor = target
    }

    private fun arrow(direction: Direction) {
        commitComposing(learn = true)
        val code = when (direction) {
            Direction.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
            Direction.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
            Direction.UP -> KeyEvent.KEYCODE_DPAD_UP
            Direction.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
        }
        host.sendKey(code, if (_state.value.selectionMode) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0)
        expectedCursor = -1
    }

    private fun lineEdge(code: Int) {
        commitComposing(learn = true)
        host.sendKey(code, if (_state.value.selectionMode) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0)
        expectedCursor = -1
    }

    private fun ctrlKey(code: Int, shift: Boolean) {
        commitComposing(learn = true)
        var meta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (shift) meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        host.sendKey(code, meta)
        expectedCursor = -1
    }

    private fun contextMenu(id: Int) {
        host.inputConnection?.performContextMenuAction(id)
        expectedCursor = -1
    }

    private fun copyOrCut(cut: Boolean) {
        val ic = host.inputConnection ?: return
        commitComposing(learn = true)
        val selected = ic.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) host.recordOwnCopy(selected)
        contextMenu(if (cut) android.R.id.cut else android.R.id.copy)
    }

    // ---- Panels & language / Paneller ve dil -------------------------------------------------------------

    private fun startClipInput(input: ClipInput) {
        commitComposing(learn = true)
        _state.update { it.copy(clipInput = input, panel = null, emojiSearchQuery = null, page = KeyPage.LETTERS) }
        refreshStrip()
    }

    /**
     * Routes a key into the clipboard search/edit text instead of the app's field. Returns true when it did.
     * Tuşu uygulamanın alanı yerine pano arama/düzenleme metnine yönlendirir; yönlendirdiyse true döner.
     */
    private inline fun clipType(change: (ClipInput) -> ClipInput): Boolean {
        val input = _state.value.clipInput ?: return false
        _state.update { it.copy(clipInput = change(input)) }
        return true
    }

    private fun openPanel(panel: Panel) {
        commitComposing(learn = true)
        _state.update { it.copy(panel = panel, emojiSearchQuery = null, clipInput = null) }
        if (panel == Panel.CLIPBOARD) scope.launch { clipboard.prune(settings) }
        refreshStrip()
    }

    private fun closePanel() {
        _state.update { it.copy(panel = null, emojiSearchQuery = null, clipInput = null) }
        refreshStrip()
    }

    private fun switchLanguage(target: Language?) {
        commitComposing(learn = true)
        val langs = settings.languages.ifEmpty { listOf(Language.TR) }
        val next = target ?: langs[(langs.indexOf(settings.activeLanguage) + 1).mod(langs.size)]
        settings = settings.copy(activeLanguage = next)
        _state.update { it.copy(language = next, panel = if (it.panel == Panel.LANGUAGES) null else it.panel) }
        scope.launch { settingsRepository.update { it.copy(activeLanguage = next) } }
        refreshStrip()
    }

    // ---- Strip & suggestions / Şerit ve öneriler -------------------------------------------------------

    private fun refreshStrip() {
        val st = _state.value
        val panel = st.panel
        val strip = when {
            panel != null && panel != Panel.LANGUAGES -> StripContent.PanelHeader(panel)
            composing.isEmpty() && clipOffer != null && st.fieldType != FieldType.PASSWORD ->
                StripContent.ClipboardOffer(clipOffer!!)
            composing.isEmpty() && st.strip is StripContent.Suggestions && !predictionsAllowed() -> StripContent.Toolbar
            composing.isEmpty() && st.strip !is StripContent.Suggestions -> StripContent.Toolbar
            else -> st.strip
        }
        _state.update { it.copy(strip = strip) }
        if (composing.isEmpty() && st.panel == null && predictionsAllowed()) refreshSuggestions() else refreshNextChars()
    }

    private fun suggestionsAllowed(): Boolean =
        settings.showSuggestions && !noSuggestionsField && _state.value.fieldType == FieldType.TEXT

    private fun predictionsAllowed(): Boolean = suggestionsAllowed() && settings.nextWordPrediction && !incognito()

    private var nextCharJob: Job? = null

    /**
     * Adaptive hit areas: next-letter probabilities for the keyboard, computed off the main thread after each change.
     * Uyarlanır dokunma alanı: klavye için sonraki harf olasılıkları, her değişiklikten sonra ana iş parçacığı dışında.
     */
    private fun refreshNextChars() {
        nextCharJob?.cancel()
        val st = _state.value
        val enabled = settings.adaptiveHitbox && st.page == KeyPage.LETTERS && st.panel == null &&
            st.emojiSearchQuery == null && st.clipInput == null && canCompose()
        if (!enabled) {
            if (st.nextCharWeights.isNotEmpty()) _state.update { it.copy(nextCharWeights = emptyMap()) }
            return
        }
        val prefix = composing.toString()
        val language = settings.activeLanguage
        val previous = previousWordForContext()
        nextCharJob = scope.launch {
            val weights = withContext(engineDispatcher) {
                if (!engine.isLoaded(language)) emptyMap() else engine.nextCharProbabilities(language, prefix, previous)
            }
            if (prefix == composing.toString()) _state.update { it.copy(nextCharWeights = weights) }
        }
    }

    private fun refreshSuggestions() {
        refreshNextChars()
        suggestJob?.cancel()
        if (!suggestionsAllowed() || _state.value.panel != null) {
            if (_state.value.panel == null) _state.update { it.copy(strip = stripWhenIdle()) }
            return
        }
        val prefix = composing.toString()
        if (prefix.isEmpty() && !predictionsAllowed()) {
            _state.update { it.copy(strip = stripWhenIdle()) }
            return
        }
        val language = settings.activeLanguage
        // Every enabled language is blended (Gboard-like): Turkish typing with English words mixed in.
        // Etkin tüm diller harmanlanır (Gboard gibi): arada İngilizce kelime geçen Türkçe yazı.
        val languages = (listOf(language) + settings.languages).distinct()
        val previous = previousWordForContext()
        val shift = _state.value.shift
        suggestJob = scope.launch {
            val list = withContext(engineDispatcher) {
                val loaded = languages.filter { engine.isLoaded(it) }
                when {
                    language !in loaded -> emptyList()
                    loaded.size == 1 -> engine.suggest(language, prefix, previous, 3)
                    else -> engine.suggestMulti(loaded, language, prefix, previous, 3)
                }
            }
            if (prefix != composing.toString()) return@launch
            val cased = if (prefix.isEmpty() && shift != ShiftState.OFF) {
                list.map { it.copy(text = applyShift(it.text, shift)) }
            } else {
                list
            }
            if (cased.isEmpty()) {
                _state.update { it.copy(strip = stripWhenIdle()) }
            } else {
                showSuggestions(cased)
            }
        }
    }

    private fun stripWhenIdle(): StripContent =
        if (composing.isEmpty() && clipOffer != null) StripContent.ClipboardOffer(clipOffer!!) else StripContent.Toolbar

    private fun showSuggestions(items: List<Suggestion>) {
        if (_state.value.panel != null) return
        _state.update { it.copy(strip = StripContent.Suggestions(items)) }
    }

    // ---- Helpers / Yardımcılar ------------------------------------------------------------------------

    // Only fields that ask for it (passwords, the app's no-learning flag) are private now. / Yalnız isteyen alanlar gizli.
    private fun incognito(): Boolean = appIncognito

    private fun canCompose(): Boolean {
        val field = _state.value.fieldType
        return field == FieldType.TEXT || field == FieldType.EMAIL || field == FieldType.URL
    }

    private fun commit(text: String) {
        host.inputConnection?.commitText(text, 1)
        expectedCursor += text.length
    }

    private fun commitComposing(learn: Boolean) {
        if (composing.isEmpty()) return
        val word = composing.toString()
        host.inputConnection?.finishComposingText()
        composing.clear()
        lastWasGlide = false
        if (learn) learnWord(word)
    }

    private fun learnWord(word: String) {
        if (!settings.learnWords || incognito() || _state.value.fieldType != FieldType.TEXT) return
        if (word.length < 2 || word.any { it.isDigit() }) return
        val language = settings.activeLanguage
        val previous = previousWordForContext()
        engineLaunch {
            engine.learn(language, word, previous)
            learnedDirty = true
        }
    }

    private fun previousWordForContext(): String? {
        val before = host.inputConnection?.getTextBeforeCursor(64, 0) ?: return null
        val beforeComposing = if (composing.isNotEmpty() && before.length >= composing.length) {
            before.subSequence(0, before.length - composing.length)
        } else {
            before
        }
        if (TextOps.sentenceStart(beforeComposing)) return null
        return TextOps.previousWord(beforeComposing)
    }

    private fun updateAutoShift() {
        if (_state.value.shift == ShiftState.CAPS_LOCK) return
        val info = host.editorInfo ?: return
        val auto = settings.autoCapitalize && _state.value.fieldType == FieldType.TEXT &&
            (host.inputConnection?.getCursorCapsMode(info.inputType) ?: 0) != 0
        _state.update { it.copy(shift = if (auto) ShiftState.ONCE else ShiftState.OFF) }
    }

    private fun cursorPosition(): Int? {
        val ic = host.inputConnection ?: return null
        val extracted = ic.getExtractedText(android.view.inputmethod.ExtractedTextRequest(), 0) ?: return null
        return extracted.startOffset + extracted.selectionEnd
    }

    private fun engineLaunch(block: () -> Unit) {
        scope.launch(engineDispatcher) { block() }
    }

    /** Writes learned words when something changed (called on finish input and periodically). / Öğrenilenleri yazar. */
    fun persistLearned() {
        if (!learnedDirty) return
        scope.launch { persistLearnedNow() }
    }

    /** Snapshot + save in order; used on shutdown before flushing. / Sırayla anlık görüntü + kayıt; kapanışta kullanılır. */
    suspend fun persistLearnedNow() {
        if (!learnedDirty) return
        learnedDirty = false
        val snapshot = withContext(engineDispatcher) { engine.learnedSnapshot() }
        learnedWords.save(snapshot)
    }
}
