// What the keyboard shows right now. Owned by the IME controller (app), read by the UI modules.
// Klavyenin şu an gösterdiği durum. IME denetleyicisinin (app) elinde, arayüz modülleri okur.
package com.shurai.rubyboard.core.model

enum class ShiftState { OFF, ONCE, CAPS_LOCK }

/** Which key page is visible. / Hangi tuş sayfası görünür. */
enum class KeyPage { LETTERS, SYMBOLS_1, SYMBOLS_2, NUMBER, PHONE }

/** Kind of the focused text field, from EditorInfo. / Odaktaki metin alanının türü, EditorInfo'dan. */
enum class FieldType { TEXT, EMAIL, URL, NUMBER, PHONE, PASSWORD, DATETIME }

/** What the enter key does in this field. / Giriş tuşunun bu alandaki işi. */
enum class EnterKind { NEW_LINE, SEARCH, SEND, GO, NEXT, PREVIOUS, DONE }

enum class Panel { EMOJI, CLIPBOARD, TEXT_EDIT, LANGUAGES }

data class Suggestion(
    val text: String,
    /** Will replace the typed word on space. / Boşlukta yazılan kelimenin yerine geçer. */
    val isAutoCorrect: Boolean = false,
    /** Exactly what was typed (shown so the user can keep it). / Tam yazılan (korunabilsin diye gösterilir). */
    val isVerbatim: Boolean = false,
)

/** Top strip content. / Üst şerit içeriği. */
sealed interface StripContent {
    data object Toolbar : StripContent
    data class Suggestions(val items: List<Suggestion>) : StripContent
    data class ClipboardOffer(val text: String) : StripContent
    data class PanelHeader(val panel: Panel) : StripContent
}

data class KeyboardState(
    val page: KeyPage = KeyPage.LETTERS,
    val shift: ShiftState = ShiftState.OFF,
    val language: Language = Language.TR,
    val fieldType: FieldType = FieldType.TEXT,
    val enterKind: EnterKind = EnterKind.NEW_LINE,
    val incognito: Boolean = false,
    val panel: Panel? = null,
    val strip: StripContent = StripContent.Toolbar,
    /** Text-edit panel: arrows extend the selection. / Metin düzenleme paneli: oklar seçimi genişletir. */
    val selectionMode: Boolean = false,
    val hasSelection: Boolean = false,
    /** True when another IME exists, so the globe/switch key makes sense. / Başka IME varsa küre tuşu anlamlı. */
    val canSwitchIme: Boolean = false,
    /**
     * Non-null while the emoji search field is active: typed keys go into this query, not the app.
     * Emoji arama alanı açıkken null değil: yazılan tuşlar uygulamaya değil bu sorguya gider.
     */
    val emojiSearchQuery: String? = null,
    /** Clipboard search or edit typed over the letters, null when off. / Harflerin üstünde pano araması ya da düzenleme. */
    val clipInput: ClipInput? = null,
    /**
     * Probability of each next letter (lowercase) for the word being typed; empty when unknown or the feature is off.
     * Yazılan kelime için her sonraki harfin (küçük harf) olasılığı; bilinmiyorsa ya da özellik kapalıysa boş.
     */
    val nextCharWeights: Map<Char, Float> = emptyMap(),
)
