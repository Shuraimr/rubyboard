// Builds every key page (Figma "Klavye · tuş alanı" 228:2261) from a few strings. Units follow Figma:
// a TR-Q letter is 1 unit, shift/delete/?123/enter 1.5, and space takes what is left of 12.
// Bütün tuş sayfalarını (Figma "Klavye · tuş alanı" 228:2261) birkaç dizgiden kurar. Birimler Figma'dan:
// TR-Q harfi 1 birim, shift/sil/?123/giriş 1,5; boşluk 12'den kalanı alır.
package com.shurai.rubyboard.feature.keyboard.layout

import com.shurai.rubyboard.core.model.FieldType
import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.TurkishLayout
import java.util.Locale

/** Everything a layout depends on; used as the memo key. / Düzenin bağlı olduğu her şey; önbellek anahtarı. */
data class LayoutParams(
    val language: Language = Language.TR,
    val turkishLayout: TurkishLayout = TurkishLayout.Q,
    val page: KeyPage = KeyPage.LETTERS,
    val field: FieldType = FieldType.TEXT,
    val upper: Boolean = false,
    val numberRow: Boolean = false,
    val emojiKey: Boolean = true,
    val languageKey: Boolean = false,
    /**
     * Turkish is one of the user's languages. On the English layout this puts ç ğ ı ö ş ü first on long-press
     * and in the corner hints, because Turkish users who type on English QWERTY reach them that way.
     * Türkçe kullanıcının dillerinden biri. İngilizce düzende ç ğ ı ö ş ü'yü uzun basmada ve köşe ipucunda öne
     * alır; İngilizce QWERTY ile Türkçe yazanlar onlara böyle ulaşır.
     */
    val turkishEnabled: Boolean = false,
    /** Corner hints drawn and offered first on long-press. / Köşe ipuçları çizilir ve uzun basmada önce sunulur. */
    val hints: Boolean = true,
) {
    /** English QWERTY letters (EN, or Turkish with [TurkishLayout.EN_Q]). / İngilizce QWERTY harfleri. */
    val englishLetters: Boolean
        get() = language == Language.EN || turkishLayout == TurkishLayout.EN_Q

    /**
     * English letters with Turkish letters on long-press. Always on for English letters: the user types Turkish on
     * an English layout, so long-press on c g i o s u must give ç ğ ı ö ş ü first even when Turkish is not enabled.
     * Uzun basmada Türkçe harfli İngilizce harfler. İngilizce harflerde hep açık: kullanıcı İngilizce düzende Türkçe
     * yazar; Türkçe etkin olmasa da c g i o s u uzun basması önce ç ğ ı ö ş ü vermeli.
     */
    val turkishOnLongPress: Boolean
        get() = englishLetters
}

object KeyboardLayouts {
    private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

    /** Bottom row total, same for every letters/symbols page (Figma). / Alt satır toplamı (Figma). */
    const val BOTTOM_UNITS = 12f
    private const val WIDE = 1.5f

    private val TR_Q = listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç")
    private val TR_F = listOf("fgğıodrnhpqw", "uieaütkmlyşx", "jövcçzsb.,")
    private val EN = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")

    // Hint symbols for the 2nd and 3rd letter rows, mirroring symbols page 1.
    // 2. ve 3. harf satırının ipucu sembolleri; Semboller 1 sayfasını yansıtır.
    private const val HINTS_ROW2 = "@#₺_&-+()/;:"
    private const val HINTS_ROW3 = "*\"':;!?<>"
    private const val DIGITS = "1234567890"

    /** Turkish casing for Turkish (i→İ, ı→I), root rules otherwise. / Türkçede Türkçe büyük harf (i→İ). */
    fun upper(text: String, language: Language): String =
        if (language == Language.TR) text.uppercase(TR_LOCALE) else text.uppercase(Locale.ROOT)

    fun build(p: LayoutParams): KeyLayout = when (p.page) {
        KeyPage.LETTERS -> letters(p)
        KeyPage.SYMBOLS_1 -> symbols1(p)
        KeyPage.SYMBOLS_2 -> symbols2(p)
        KeyPage.NUMBER -> numberPad()
        KeyPage.PHONE -> phonePad()
    }

    // ---- Letters / Harfler ----

    private fun letters(p: LayoutParams): KeyLayout {
        val turkishF = p.language == Language.TR && p.turkishLayout == TurkishLayout.F
        val rows = when {
            p.englishLetters -> EN
            turkishF -> TR_F
            else -> TR_Q
        }
        // Passwords get the number row too: digits are common there and long-press slows typing.
        // Şifre alanında da sayı satırı: orada rakam sık, uzun basma yazmayı yavaşlatır.
        val numberRow = p.numberRow || p.field == FieldType.PASSWORD
        val result = ArrayList<KeyRow>(5)
        if (numberRow) {
            result += KeyRow(DIGITS.map { charKey(it.toString(), p, hint = null) }, heightFactor = NUMBER_ROW_HEIGHT)
        }
        // Row 1: digit hints when there is no number row. / 1. satır: sayı satırı yoksa rakam ipuçları.
        result += KeyRow(
            rows[0].mapIndexed { i, c ->
                letterKey(c, p, hint = if (numberRow) null else DIGITS.getOrNull(i)?.toString())
            },
        )
        // Row 2: TR-Q and EN are inset by half a key, TR-F fills the row.
        // 2. satır: TR-Q ve EN yarım tuş içeride, TR-F satırı doldurur.
        result += KeyRow(
            rows[1].mapIndexed { i, c -> letterKey(c, p, hint = HINTS_ROW2.getOrNull(i)?.toString()) },
            pad = if (turkishF) 0f else 0.5f,
        )
        // Row 3: shift + letters + delete. TR-F's row is full, so its shift/delete are 1 unit.
        // 3. satır: shift + harfler + sil. TR-F'de satır dolu, shift/sil 1 birim.
        val sideWeight = if (turkishF) 1f else WIDE
        result += KeyRow(
            buildList {
                add(KeyDef(KeyKind.SHIFT, KeyStyle.FUNCTION, weight = sideWeight))
                rows[2].forEachIndexed { i, c ->
                    add(letterKey(c, p, hint = HINTS_ROW3.getOrNull(i)?.toString()?.takeIf { c.isLetter() }))
                }
                add(KeyDef(KeyKind.DELETE, KeyStyle.FUNCTION, weight = sideWeight))
            },
        )
        result += bottomRow(p, modeKey = KeyDef(KeyKind.SYMBOLS, KeyStyle.FUNCTION, label = "?123", weight = WIDE))
        return KeyLayout(KeyPage.LETTERS, result)
    }

    private fun letterKey(c: Char, p: LayoutParams, hint: String?): KeyDef {
        if (!c.isLetter()) return charKey(c.toString(), p, hint)
        val lower = c.toString()
        val shown = if (p.upper) upper(lower, p.language) else lower
        // On English letters with Turkish on long-press, c g i o s u show and offer their Turkish letter
        // first: it replaces the digit/symbol as the corner hint and is the popup's default cell, so
        // long-press + release (or swipe up) types it with no slide.
        // Uzun basmada Türkçeli İngilizce harflerde c g i o s u Türkçe harfini önce gösterir ve sunar: köşe
        // ipucunda rakam/sembolün yerini alır ve açılırın varsayılan hücresidir; uzun basıp bırakmak (ya da
        // yukarı kaydırmak) kaydırmadan onu yazar.
        val turkish = if (p.turkishOnLongPress) Popups.TURKISH_ON[c] else null
        val shownTurkish = turkish?.let { if (p.upper) upper(it.toString(), p.language) else it.toString() }
        val mainHint = shownTurkish ?: hint
        return KeyDef(
            kind = KeyKind.CHAR,
            style = KeyStyle.LETTER,
            label = shown,
            text = shown,
            hint = mainHint?.takeIf { p.hints },
            popup = Popups.forLetter(
                c = c,
                // Hidden hints stay reachable on long-press. / Gizli ipuçları uzun basmada erişilebilir kalır.
                hint = hint,
                language = if (p.turkishOnLongPress) Language.TR else p.language,
                upper = p.upper,
                first = shownTurkish,
                casing = p.language,
            ),
            glideChar = c,
        )
    }

    private fun charKey(text: String, p: LayoutParams, hint: String?, weight: Float = 1f): KeyDef = KeyDef(
        kind = KeyKind.CHAR,
        style = KeyStyle.LETTER,
        label = text,
        text = text,
        hint = hint?.takeIf { p.hints },
        popup = Popups.forSymbol(text, p.page),
        weight = weight,
    )

    /**
     * ?123/ABC, comma (or the field key), emoji, globe, space, period, .com, enter. Space takes the rest
     * of [BOTTOM_UNITS], so hiding emoji or globe widens space instead of the other keys.
     *
     * ?123/ABC, virgül (ya da alan tuşu), emoji, küre, boşluk, nokta, .com, giriş. Boşluk [BOTTOM_UNITS]'tan
     * kalanı alır; emoji ya da küre gizlenince diğer tuşlar değil boşluk genişler.
     */
    private fun bottomRow(
        p: LayoutParams,
        modeKey: KeyDef,
        left: String? = null,
        right: String? = null,
    ): KeyRow {
        val letters = p.page == KeyPage.LETTERS
        val leftText = left ?: when {
            letters && p.field == FieldType.EMAIL -> "@"
            letters && p.field == FieldType.URL -> "/"
            else -> ","
        }
        val rightText = right ?: "."
        val domainKey = letters && (p.field == FieldType.EMAIL || p.field == FieldType.URL)
        val before = buildList {
            add(modeKey)
            add(charKey(leftText, p, hint = null))
            if (p.emojiKey) add(KeyDef(KeyKind.EMOJI, KeyStyle.FUNCTION))
            if (p.languageKey) add(KeyDef(KeyKind.LANGUAGE, KeyStyle.FUNCTION))
        }
        val after = buildList {
            add(
                KeyDef(
                    kind = KeyKind.CHAR,
                    style = KeyStyle.LETTER,
                    label = rightText,
                    text = rightText,
                    popup = if (rightText == ".") Popups.PUNCTUATION else Popups.forSymbol(rightText, p.page),
                ),
            )
            if (domainKey) {
                add(
                    KeyDef(
                        kind = KeyKind.CHAR,
                        style = KeyStyle.FUNCTION,
                        label = ".com",
                        text = ".com",
                        popup = Popups.DOMAINS,
                        weight = WIDE,
                    ),
                )
            }
            add(KeyDef(KeyKind.ENTER, KeyStyle.ENTER, weight = WIDE))
        }
        val used = (before + after).sumOf { it.weight.toDouble() }.toFloat()
        val space = KeyDef(KeyKind.SPACE, KeyStyle.SPACE, weight = (BOTTOM_UNITS - used).coerceAtLeast(2f))
        return KeyRow(before + space + after)
    }

    // ---- Symbols / Semboller ----

    private fun symbols1(p: LayoutParams): KeyLayout = KeyLayout(
        KeyPage.SYMBOLS_1,
        listOf(
            KeyRow(DIGITS.map { charKey(it.toString(), p, null) }),
            KeyRow("@#₺_&-+()/".map { charKey(it.toString(), p, null) }),
            KeyRow(
                buildList {
                    add(KeyDef(KeyKind.SYMBOLS_2, KeyStyle.FUNCTION, label = "=\\<", weight = WIDE))
                    "*\"':;!?".forEach { add(charKey(it.toString(), p, null)) }
                    add(KeyDef(KeyKind.DELETE, KeyStyle.FUNCTION, weight = WIDE))
                },
            ),
            bottomRow(p, modeKey = KeyDef(KeyKind.LETTERS, KeyStyle.FUNCTION, label = "ABC", weight = WIDE)),
        ),
    )

    private fun symbols2(p: LayoutParams): KeyLayout = KeyLayout(
        KeyPage.SYMBOLS_2,
        listOf(
            KeyRow("~`|•√π÷×¶∆".map { charKey(it.toString(), p, null) }),
            KeyRow("£€$¢^°={}\\".map { charKey(it.toString(), p, null) }),
            KeyRow(
                buildList {
                    add(KeyDef(KeyKind.SYMBOLS, KeyStyle.FUNCTION, label = "?123", weight = WIDE))
                    "%©®™✓[]".forEach { add(charKey(it.toString(), p, null)) }
                    add(KeyDef(KeyKind.DELETE, KeyStyle.FUNCTION, weight = WIDE))
                },
            ),
            bottomRow(
                p,
                modeKey = KeyDef(KeyKind.LETTERS, KeyStyle.FUNCTION, label = "ABC", weight = WIDE),
                left = "<",
                right = ">",
            ),
        ),
    )

    // ---- Number & phone pads / Sayı ve telefon tuş takımı ----

    /** Function column width relative to a digit (80 vs 96.7 dp in Figma). / Figma'da 80'e 96,7 dp. */
    private const val PAD_FN = 0.83f
    const val NUMBER_ROW_HEIGHT = 0.85f

    private fun padKey(text: String, popup: PopupSpec? = null) =
        KeyDef(KeyKind.CHAR, KeyStyle.LETTER, label = text, text = text, popup = popup)

    private fun padRows(r1: List<KeyDef>, r4: List<KeyDef>, topFn: KeyDef): List<KeyRow> = listOf(
        KeyRow(r1 + topFn),
        KeyRow(listOf(padKey("4"), padKey("5"), padKey("6"), KeyDef(KeyKind.SPACE, KeyStyle.FUNCTION, weight = PAD_FN))),
        KeyRow(listOf(padKey("7"), padKey("8"), padKey("9"), KeyDef(KeyKind.DELETE, KeyStyle.FUNCTION, weight = PAD_FN))),
        KeyRow(r4 + KeyDef(KeyKind.ENTER, KeyStyle.ENTER, weight = PAD_FN)),
    )

    private fun numberPad(): KeyLayout = KeyLayout(
        KeyPage.NUMBER,
        padRows(
            r1 = listOf(padKey("1"), padKey("2"), padKey("3")),
            r4 = listOf(padKey(","), padKey("0"), padKey(".")),
            topFn = KeyDef(KeyKind.CHAR, KeyStyle.FUNCTION, label = "−", text = "-", weight = PAD_FN),
        ),
    )

    private fun phonePad(): KeyLayout = KeyLayout(
        KeyPage.PHONE,
        padRows(
            r1 = listOf(padKey("1"), padKey("2"), padKey("3")),
            r4 = listOf(padKey("*"), padKey("0", PopupSpec(listOf(listOf("+")))), padKey("#")),
            topFn = KeyDef(KeyKind.CHAR, KeyStyle.FUNCTION, label = "+", text = "+", weight = PAD_FN),
        ),
    )
}
