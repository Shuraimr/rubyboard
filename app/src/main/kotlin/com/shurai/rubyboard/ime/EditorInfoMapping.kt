// Turns Android's EditorInfo into the keyboard's own field/enter/incognito model.
// Android'in EditorInfo'sunu klavyenin kendi alan/giriş/gizli mod modeline çevirir.
package com.shurai.rubyboard.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.shurai.rubyboard.core.model.EnterKind
import com.shurai.rubyboard.core.model.FieldType
import com.shurai.rubyboard.core.model.KeyPage

internal fun EditorInfo.fieldType(): FieldType {
    val cls = inputType and InputType.TYPE_MASK_CLASS
    val variation = inputType and InputType.TYPE_MASK_VARIATION
    return when (cls) {
        InputType.TYPE_CLASS_NUMBER ->
            if (variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD) FieldType.PASSWORD else FieldType.NUMBER
        InputType.TYPE_CLASS_PHONE -> FieldType.PHONE
        InputType.TYPE_CLASS_DATETIME -> FieldType.DATETIME
        InputType.TYPE_CLASS_TEXT -> when (variation) {
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> FieldType.EMAIL
            InputType.TYPE_TEXT_VARIATION_URI -> FieldType.URL
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD -> FieldType.PASSWORD
            else -> FieldType.TEXT
        }
        else -> FieldType.TEXT
    }
}

internal fun FieldType.startPage(): KeyPage = when (this) {
    FieldType.NUMBER, FieldType.DATETIME -> KeyPage.NUMBER
    FieldType.PHONE -> KeyPage.PHONE
    else -> KeyPage.LETTERS
}

internal fun EditorInfo.enterKind(): EnterKind {
    if (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) return EnterKind.NEW_LINE
    // Multi-line fields keep a real new line even if they declare an action.
    // Çok satırlı alanlar bir eylem bildirse de gerçek yeni satırı korur.
    val multiLine = inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
    return when (imeOptions and EditorInfo.IME_MASK_ACTION) {
        EditorInfo.IME_ACTION_SEARCH -> EnterKind.SEARCH
        EditorInfo.IME_ACTION_SEND -> if (multiLine) EnterKind.NEW_LINE else EnterKind.SEND
        EditorInfo.IME_ACTION_GO -> EnterKind.GO
        EditorInfo.IME_ACTION_NEXT -> EnterKind.NEXT
        EditorInfo.IME_ACTION_PREVIOUS -> EnterKind.PREVIOUS
        EditorInfo.IME_ACTION_DONE -> if (multiLine) EnterKind.NEW_LINE else EnterKind.DONE
        else -> EnterKind.NEW_LINE
    }
}

/**
 * Fields where the app asks for no learning (private tabs) or that hold secrets.
 * Uygulamanın öğrenme istemediği (gizli sekmeler) ya da sır tutan alanlar.
 */
internal fun EditorInfo.wantsIncognito(): Boolean =
    imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0 || fieldType() == FieldType.PASSWORD

/** Apps that ask for no suggestions (e.g. code editors, terminals). / Öneri istemeyen uygulamalar. */
internal fun EditorInfo.noSuggestions(): Boolean {
    val cls = inputType and InputType.TYPE_MASK_CLASS
    if (cls != InputType.TYPE_CLASS_TEXT) return true
    return inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS != 0 &&
        inputType and InputType.TYPE_TEXT_FLAG_AUTO_CORRECT == 0
}
