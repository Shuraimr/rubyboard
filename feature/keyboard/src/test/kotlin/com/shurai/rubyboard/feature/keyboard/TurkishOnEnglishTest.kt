// English QWERTY for Turkish (EN_Q) and Turkish letters on long-press of English keys.
// Türkçe için İngilizce QWERTY (EN_Q) ve İngilizce tuşlarda uzun basmada Türkçe harfler.
package com.shurai.rubyboard.feature.keyboard

import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.TurkishLayout
import com.shurai.rubyboard.feature.keyboard.layout.KeyKind
import com.shurai.rubyboard.feature.keyboard.layout.KeyboardLayouts
import com.shurai.rubyboard.feature.keyboard.layout.LayoutParams
import com.shurai.rubyboard.feature.keyboard.layout.Popups
import com.shurai.rubyboard.feature.keyboard.layout.PopupSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TurkishOnEnglishTest {
    private val enQ = LayoutParams(language = Language.TR, turkishLayout = TurkishLayout.EN_Q)

    private fun letters(p: LayoutParams) = KeyboardLayouts.build(p).rows.map { r -> r.keys.filter { it.kind == KeyKind.CHAR } }

    private fun PopupSpec.default(): String = rows[defaultRow][defaultCol]

    @Test
    fun enQ_isTheEnglishTenColumnLayout() {
        val en = KeyboardLayouts.build(LayoutParams(language = Language.EN))
        val tr = KeyboardLayouts.build(enQ)
        assertEquals(en.rows.map { it.keys.size }, tr.rows.map { it.keys.size })
        assertEquals(en.rows.map { it.units }, tr.rows.map { it.units })
        val rows = letters(enQ)
        assertEquals("qwertyuiop", rows[0].joinToString("") { it.text })
        assertEquals("asdfghjkl", rows[1].joinToString("") { it.text })
        assertEquals("zxcvbnm", rows[2].joinToString("") { it.text })
        // Row 2 is inset by half a key, as on EN. / 2. satır EN'deki gibi yarım tuş içeride.
        assertEquals(0.5f, tr.rows[1].pad, 0f)
        assertEquals(10f, tr.rows[0].units, 0.001f)
        // Glide sees exactly the 26 English letters. / Glide tam 26 İngilizce harf görür.
        val g = KeyGeometry(tr, 390f, 0f, 390f, 54f, 3.5f, 6f, 3f)
        assertEquals(26, g.glideKeys.size)
    }

    @Test
    fun enQ_usesTurkishCasing() {
        val up = letters(enQ.copy(upper = true)).flatten()
        val i = up.first { it.glideChar == 'i' }
        assertEquals("İ", i.text)
        // Long-press i → ı, upper-cased the Turkish way to I. / Uzun basma i → ı, Türkçe büyütmeyle I.
        assertEquals("I", i.popup!!.default())
        assertEquals("I", i.hint)
        val en = letters(LayoutParams(language = Language.EN, upper = true, turkishEnabled = true)).flatten()
        assertEquals("I", en.first { it.glideChar == 'i' }.text)
    }

    @Test
    fun turkishLetterIsTheDefaultPopupCellAndHint() {
        val expected = mapOf('c' to "ç", 'g' to "ğ", 'i' to "ı", 'o' to "ö", 's' to "ş", 'u' to "ü")
        for (p in listOf(enQ, LayoutParams(language = Language.EN, turkishEnabled = true))) {
            val keys = letters(p).flatten().associateBy { it.glideChar }
            for ((c, tr) in expected) {
                val key = keys.getValue(c)
                assertEquals("$p $c", tr, key.popup!!.default())
                assertEquals("$p $c", tr, key.hint)
            }
            // The digit hint moves into the popup, right after the Turkish letter. / Rakam ipucu açılıra geçer.
            val o = keys.getValue('o')
            assertEquals(listOf("ö", "9"), o.popup!!.rows.last().take(2))
            // Other keys keep their digit hints. / Diğer tuşlar rakam ipucunu korur.
            assertEquals("1", keys.getValue('q').hint)
            assertEquals("1", keys.getValue('q').popup!!.default())
        }
        val upper = letters(enQ.copy(upper = true)).flatten().associateBy { it.glideChar }
        assertEquals("Ş", upper.getValue('s').popup!!.default())
        assertEquals("Ç", upper.getValue('c').hint)
    }

    @Test
    fun plainEnglishAlwaysOffersTurkishFirst() {
        // The user types Turkish on English letters, so Turkish comes first even when Turkish is not enabled.
        // Kullanıcı İngilizce harflerle Türkçe yazar; Türkçe etkin olmasa da Türkçe harf önce gelir.
        val keys = letters(LayoutParams(language = Language.EN)).flatten().associateBy { it.glideChar }
        assertEquals("ö", keys.getValue('o').hint)
        assertEquals("ö", keys.getValue('o').popup!!.default())
        assertEquals("ı", keys.getValue('i').popup!!.default())
        assertEquals("ğ", keys.getValue('g').popup!!.default())
        assertEquals("ş", keys.getValue('s').popup!!.default())
        // Turkish Q is unaffected by the flag. / Türkçe Q bu bayraktan etkilenmez.
        val trq = letters(LayoutParams(turkishEnabled = true)).flatten()
        assertEquals(32, trq.count { it.glideChar != null })
    }

    @Test
    fun hiddenHintsStayOnLongPress() {
        val keys = letters(enQ.copy(hints = false)).flatten().associateBy { it.glideChar }
        assertNull(keys.getValue('q').hint)
        assertNull(keys.getValue('s').hint)
        assertEquals("1", keys.getValue('q').popup!!.default())
        assertEquals("ş", keys.getValue('s').popup!!.default())
        assertTrue(keys.getValue('s').popup!!.rows.flatten().contains("#"))
    }

    @Test
    fun forLetterFirstCellIsDefaultAndUnique() {
        val spec = Popups.forLetter('i', hint = "8", language = Language.TR, upper = false, first = "ı")!!
        assertEquals("ı", spec.default())
        val items = spec.rows.flatten()
        assertEquals(items.size, items.distinct().size)
        assertFalse(items.isEmpty())
    }
}
