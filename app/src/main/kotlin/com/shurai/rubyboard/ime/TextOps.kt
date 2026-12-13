// Pure text helpers for the controller (word boundaries, casing). No Android types, so they are unit-tested.
// Denetleyici için saf metin yardımcıları (kelime sınırları, harf durumu). Android türü yok; birim test edilir.
package com.shurai.rubyboard.ime

import com.shurai.rubyboard.core.model.Language
import java.util.Locale

internal object TextOps {
    private val TURKISH: Locale = Locale.forLanguageTag("tr-TR")

    fun locale(language: Language): Locale = if (language == Language.TR) TURKISH else Locale.ENGLISH

    /** Letters, digits and in-word apostrophes/hyphens belong to a word. / Harf, rakam ve kelime içi kesme/tire. */
    fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '\'' || c == '’' || c == '-'

    /**
     * Number of chars to delete so that [count] whole words (plus the spaces after them) before the cursor go.
     * İmleçten önceki [count] tam kelimenin (ve arkalarındaki boşlukların) silinmesi için gereken karakter sayısı.
     */
    fun charsForWords(before: CharSequence, count: Int): Int {
        var i = before.length
        repeat(count) {
            while (i > 0 && before[i - 1].isWhitespace()) i--
            if (i > 0 && !isWordChar(before[i - 1])) {
                // A punctuation run counts as one "word". / Noktalama dizisi bir "kelime" sayılır.
                while (i > 0 && !isWordChar(before[i - 1]) && !before[i - 1].isWhitespace()) i--
            } else {
                while (i > 0 && isWordChar(before[i - 1])) i--
            }
            if (i == 0) return before.length
        }
        return before.length - i
    }

    /** The last complete word before the cursor, used for next-word prediction. / İmleçten önceki son tam kelime. */
    fun previousWord(before: CharSequence): String? {
        var end = before.length
        while (end > 0 && before[end - 1].isWhitespace()) end--
        var start = end
        while (start > 0 && isWordChar(before[start - 1])) start--
        if (start == end) return null
        // A sentence end resets the context. / Cümle sonu bağlamı sıfırlar.
        return before.substring(start, end)
    }

    /** True when a sentence just ended (". ", "! ", "? ", start of text). / Cümle yeni bittiyse true. */
    fun sentenceStart(before: CharSequence): Boolean {
        var i = before.length
        while (i > 0 && before[i - 1] == ' ') i--
        if (i == 0) return true
        return before[i - 1] in ".!?\n" && i < before.length
    }

    fun capitalize(word: String, language: Language): String =
        if (word.isEmpty()) word else word.substring(0, 1).uppercase(locale(language)) + word.substring(1)

    fun isAllUpper(word: String): Boolean = word.length > 1 && word.any { it.isLetter() } && word.none { it.isLowerCase() }
}
