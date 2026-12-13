// Long-press choices: hint first, then accents (Figma "Uzun basma harf" 229:1424 and "noktalama" 229:1439).
// Uzun basma seçenekleri: önce ipucu, sonra aksanlar (Figma "Uzun basma harf" 229:1424 ve "noktalama" 229:1439).
package com.shurai.rubyboard.feature.keyboard.layout

import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.Language

object Popups {
    /** Cells per popup row before it wraps. / Satır kaymadan önceki hücre sayısı. */
    const val MAX_COLUMNS = 8

    // Turkish letters come first for Turkish so the common choice is nearest the finger.
    // Türkçede Türkçe harfler önce gelir ki sık seçenek parmağa en yakın olsun.
    private val TR_ACCENTS = mapOf(
        'a' to "âàáäãåæ",
        'c' to "çćč",
        'e' to "éèêë€",
        'g' to "ğ",
        'ı' to "iî",
        'i' to "îıïíì",
        'n' to "ñń",
        'o' to "öôóòõøœ",
        's' to "şßśš",
        'u' to "üûúùū",
        'y' to "ýÿ",
        'z' to "žźż",
        'ç' to "c",
        'ğ' to "g",
        'ö' to "o",
        'ş' to "s",
        'ü' to "u",
    )

    private val EN_ACCENTS = mapOf(
        'a' to "àáâäæãåā",
        'c' to "çćč",
        'e' to "èéêëēę€",
        'g' to "ğ",
        'i' to "ìíîïīı",
        'n' to "ñń",
        'o' to "òóôöõøœō",
        's' to "ßşśš",
        'u' to "ùúûüū",
        'y' to "ýÿ",
        'z' to "žźż",
    )

    private val SYMBOLS = mapOf(
        "1" to listOf("¹", "½", "⅓", "¼", "⅛"),
        "2" to listOf("²", "⅔"),
        "3" to listOf("³", "¾", "⅜"),
        "4" to listOf("⁴"),
        "5" to listOf("⅝"),
        "7" to listOf("⅞"),
        "0" to listOf("ⁿ", "∅"),
        "-" to listOf("–", "—", "_", "·"),
        "+" to listOf("±"),
        "(" to listOf("[", "{", "<"),
        ")" to listOf("]", "}", ">"),
        "₺" to listOf("$", "€", "£", "¥", "¢"),
        "$" to listOf("₺", "€", "£", "¥", "¢"),
        "€" to listOf("₺", "$", "£", "¥"),
        "!" to listOf("¡"),
        "?" to listOf("¿"),
        "\"" to listOf("“", "”", "„", "«", "»"),
        "'" to listOf("‘", "’", "‚", "‹", "›"),
        "%" to listOf("‰"),
        "*" to listOf("†", "‡", "★"),
        "/" to listOf("\\"),
        "=" to listOf("≠", "≈", "∞"),
        "<" to listOf("≤", "«", "‹"),
        ">" to listOf("≥", "»", "›"),
        "&" to listOf("§"),
        "#" to listOf("№"),
        "," to listOf(";", ":", "!", "?"),
    )

    /** Period long-press grid, exactly as Figma; "." in the bottom row is the default. / Figma'daki gibi. */
    val PUNCTUATION = PopupSpec(
        rows = listOf(
            listOf("&", "%", "+", "\"", "-", ":", "'"),
            listOf("@", ";", "/", "(", ")", "#", "!"),
            listOf(",", "?", "…", "!", ".", "·", "*"),
        ),
        defaultRow = 2,
        defaultCol = 4,
    )

    val DOMAINS = PopupSpec(rows = listOf(listOf(".com", ".com.tr", ".net", ".org", ".tr", ".edu.tr")))

    fun forLetter(c: Char, hint: String?, language: Language, upper: Boolean): PopupSpec? {
        val table = if (language == Language.TR) TR_ACCENTS else EN_ACCENTS
        val accents = table[c].orEmpty().map { ch ->
            val s = ch.toString()
            // ß has no single capital: keep it lower-case rather than typing "SS".
            // ß'nin tek büyük harfi yok: "SS" yazmak yerine küçük bırak.
            if (upper && ch != 'ß') KeyboardLayouts.upper(s, language) else s
        }
        val items = buildList {
            if (hint != null) add(hint)
            addAll(accents)
        }
        return toSpec(items)
    }

    fun forSymbol(text: String, page: KeyPage): PopupSpec? {
        // The comma popup only on letters, where symbols are a page away.
        // Virgül penceresi yalnız harflerde; orada semboller bir sayfa uzakta.
        if (text == "," && page != KeyPage.LETTERS) return null
        return toSpec(SYMBOLS[text] ?: return null)
    }

    /**
     * Splits [items] into rows of at most [MAX_COLUMNS]; the first chunk is the bottom row, next to
     * the finger, and its first cell is the default.
     *
     * [items]'ı en çok [MAX_COLUMNS]'lık satırlara böler; ilk parça parmağa en yakın alt satırdır,
     * ilk hücresi varsayılandır.
     */
    internal fun toSpec(items: List<String>): PopupSpec? {
        if (items.isEmpty()) return null
        val rows = items.chunked(MAX_COLUMNS).reversed()
        return PopupSpec(rows = rows, defaultRow = rows.lastIndex, defaultCol = 0)
    }
}
