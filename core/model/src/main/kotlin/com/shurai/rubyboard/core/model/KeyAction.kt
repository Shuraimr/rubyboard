// Everything a key, gesture, strip button or panel can ask the IME to do. The UI never touches InputConnection.
// Bir tuşun, hareketin, şerit düğmesinin ya da panelin IME'den isteyebileceği her şey. Arayüz InputConnection'a dokunmaz.
package com.shurai.rubyboard.core.model

/** A point of a glide path in key-area pixels. / Kaydırma izinin tuş alanı pikselinde bir noktası. */
data class GlidePoint(val x: Float, val y: Float, val timeMs: Long)

/** Centre of a letter key in key-area pixels, for the glide decoder. / Harf tuşunun merkezi, kaydırma çözücüsü için. */
data class KeyCenter(val char: Char, val x: Float, val y: Float)

sealed interface KeyAction {
    // Typing / Yazma
    data class Text(val text: String) : KeyAction
    data object Space : KeyAction
    data object Backspace : KeyAction
    /** Delete swipe released: delete this many words before the cursor. / Silme kaydırması: imleçten önce bu kadar kelime sil. */
    data class DeleteWords(val count: Int) : KeyAction
    /** Live preview while sliding on backspace (0 = none). / Geri tuşunda kaydırırken canlı önizleme (0 = yok). */
    data class PreviewDeleteWords(val count: Int) : KeyAction
    data object Enter : KeyAction
    data class Glide(val path: List<GlidePoint>, val keys: List<KeyCenter>) : KeyAction

    // Modes / Kipler
    data object Shift : KeyAction
    data object CapsLock : KeyAction
    data class ShowPage(val page: KeyPage) : KeyAction
    data class SwitchLanguage(val language: Language?) : KeyAction // null = next / null = sonraki
    data object SwitchIme : KeyAction
    data object HideKeyboard : KeyAction
    data object Voice : KeyAction
    data object OpenSettings : KeyAction
    data object ToggleIncognito : KeyAction
    data class SetOneHanded(val mode: OneHandedMode) : KeyAction

    // Panels / Paneller
    data class OpenPanel(val panel: Panel) : KeyAction
    data object ClosePanel : KeyAction
    /** Opens the search field above the letters (emoji panel). / Harflerin üstünde arama alanını açar (emoji paneli). */
    data object StartEmojiSearch : KeyAction
    data object StopEmojiSearch : KeyAction
    /** Emoji chosen from panel or search: typed and remembered as recent. / Panelden ya da aramadan seçilen emoji. */
    data class PickEmoji(val emoji: String) : KeyAction

    // Cursor & editing / İmleç ve düzenleme
    /** Space slide: move the cursor by characters. / Boşluk kaydırma: imleci karakter karakter taşı. */
    data class MoveCursor(val delta: Int) : KeyAction
    data class Arrow(val direction: Direction) : KeyAction
    data object LineStart : KeyAction
    data object LineEnd : KeyAction
    data object ToggleSelectionMode : KeyAction
    data object SelectAll : KeyAction
    data object Cut : KeyAction
    data object Copy : KeyAction
    data object Paste : KeyAction
    data object Undo : KeyAction
    data object Redo : KeyAction

    // Suggestions / Öneriler
    data class PickSuggestion(val suggestion: Suggestion) : KeyAction
    /** Long press on a suggestion: forget the learned word. / Öneriye uzun basma: öğrenilen kelimeyi unut. */
    data class ForgetSuggestion(val suggestion: Suggestion) : KeyAction

    // Clipboard / Pano
    data class PasteClip(val text: String) : KeyAction
    data class PinClip(val id: Long, val pinned: Boolean) : KeyAction
    data class DeleteClip(val id: Long) : KeyAction
    /** Update an existing clip's text in place (inline edit). / Var olan kopyanın metnini yerinde günceller. */
    data class EditClip(val id: Long, val text: String) : KeyAction
    data object ClearClipboard : KeyAction
    data object DismissClipboardOffer : KeyAction
    /**
     * "Pin" on the strip's clipboard offer: pin the offered clip (the strip only knows its text, not its id).
     * Şeritteki pano önerisinde "Sabitle": önerilen kopyayı sabitle (şerit yalnız metnini bilir, kimliğini değil).
     */
    data object PinClipboardOffer : KeyAction
    /** Clipboard panel search: start typing a query over the letters (resets it to ""). / Pano araması: harflerin üstünde sorgu yazmaya başla. */
    data object StartClipSearch : KeyAction
    /** Start editing a clip over the letters; [text] is its current text. Saving sends EditClip. / Kopyayı düzenlemeye başla; kaydetmek EditClip yollar. */
    data class StartClipEdit(val id: Long, val text: String) : KeyAction
    /** Leave clipboard search / edit and return to the clipboard panel. / Pano arama/düzenlemeden çık, panele dön. */
    data object StopClipInput : KeyAction

    // Feedback hook: UI calls it on every key down. / Geri bildirim: arayüz her tuş basışında çağırır.
    data object KeyDownFeedback : KeyAction
}

enum class Direction { LEFT, RIGHT, UP, DOWN }
