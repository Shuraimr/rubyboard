// Language-aware casing, diacritic folding and word normalisation shared by the whole engine.
// Motorun her yerinde kullanılan dile duyarlı büyük/küçük harf, şapka katlama ve kelime normalleştirme.
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.Language
import java.util.Locale

/** How the user typed the word, so suggestions can follow it. / Kullanıcının kelimeyi nasıl yazdığı. */
internal enum class Casing { LOWER, CAPITALIZED, UPPER }

internal object TextRules {
    val TR: Locale = Locale.forLanguageTag("tr-TR")
    val EN: Locale = Locale.ENGLISH

    fun locale(language: Language): Locale = if (language == Language.TR) TR else EN

    // Fold table for chars below 0x200 (all Turkish letters fit), so the DP inner loop does no branching on maps.
    // 0x200 altındaki karakterler için katlama tablosu (tüm Türkçe harfler sığar); DP iç döngüsü harita aramaz.
    private val foldTable = CharArray(0x200) { it.toChar() }.also {
        val from = "çğıöşüâîûÇĞİÖŞÜI"
        val to = "cgiosuaiucgiosui"
        for (i in from.indices) it[from[i].code] = to[i]
    }

    /** Diacritic-insensitive form of a lowercase char: ç→c, ğ→g, ı→i, ö→o, ş→s, ü→u. */
    fun fold(c: Char): Char = if (c.code < 0x200) foldTable[c.code] else c

    fun foldAll(s: String): String {
        val a = CharArray(s.length) { fold(s[it]) }
        return String(a)
    }

    /**
     * Diacritic- and apostrophe-insensitive key: "istanbul'da" and "istanbulda" share it, as do "çok" and "cok".
     * Şapka ve kesmeye duyarsız anahtar: "istanbul'da" ile "istanbulda", "çok" ile "cok" aynı anahtarı paylaşır.
     */
    fun foldKey(s: String): String {
        val sb = StringBuilder(s.length)
        for (c in s) if (c != '\'') sb.append(fold(c))
        return sb.toString()
    }

    /** Lowercases one char with the language's rules (TR: I→ı, İ→i). / Tek karakteri dilin kurallarıyla küçültür. */
    fun lower(c: Char, language: Language): Char {
        if (language == Language.TR) {
            if (c == 'I') return 'ı'
            if (c == 'İ') return 'i'
        }
        return c.lowercaseChar()
    }

    fun lower(s: String, language: Language): String {
        val sb = StringBuilder(s.length)
        for (c in s) sb.append(lower(normalizeApostrophe(c), language))
        return sb.toString()
    }

    /** Curly/typographic apostrophes become ASCII '. / Kıvrık kesme işaretleri ASCII ' olur. */
    fun normalizeApostrophe(c: Char): Char = if (c == '’' || c == 'ʼ' || c == '`') '\'' else c

    fun casingOf(typed: String): Casing {
        if (typed.isEmpty() || !typed[0].isUpperCase()) return Casing.LOWER
        var letters = 0
        for (c in typed) {
            if (c.isLetter()) {
                letters++
                if (!c.isUpperCase()) return Casing.CAPITALIZED
            }
        }
        return if (letters >= 2) Casing.UPPER else Casing.CAPITALIZED
    }

    fun applyCasing(word: String, casing: Casing, language: Language): String = when (casing) {
        Casing.LOWER -> word
        Casing.CAPITALIZED -> if (word.isEmpty()) word else word.substring(0, 1).uppercase(locale(language)) + word.substring(1)
        Casing.UPPER -> word.uppercase(locale(language))
    }

    /**
     * Form shown to the user for a lowercase dictionary word. English "i", "i'm", "i'll" are always capital.
     * Küçük harfli sözlük kelimesinin kullanıcıya gösterilen biçimi. İngilizce "I" her zaman büyük.
     */
    fun display(word: String, language: Language): String =
        if (language == Language.EN && (word == "i" || word.startsWith("i'"))) "I" + word.substring(1) else word

    /** True for chars a dictionary word may contain. / Sözlük kelimesinde olabilecek karakterler. */
    fun isWordChar(c: Char): Boolean = c.isLetter() || c == '\''

    /**
     * Lowercase word for learning/lookup, with surrounding punctuation stripped; null if it is not a word.
     * Öğrenme/arama için küçük harfli kelime, çevresindeki noktalama atılmış; kelime değilse null.
     */
    fun normalizeWord(raw: String, language: Language): String? {
        var start = 0
        var end = raw.length
        while (start < end && !raw[start].isLetter()) start++
        while (end > start && !raw[end - 1].isLetter()) end--
        if (start >= end || end - start > MAX_WORD) return null
        val s = lower(raw.substring(start, end), language)
        for (c in s) if (!isWordChar(c)) return null
        return s
    }

    const val MAX_WORD = 32
}
