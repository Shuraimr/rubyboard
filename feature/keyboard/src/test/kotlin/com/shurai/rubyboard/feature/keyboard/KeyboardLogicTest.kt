// Pure logic of the key area: layout data, geometry/hit testing, gesture maths.
// Tuş alanının saf mantığı: düzen verisi, geometri/isabet testi, hareket hesapları.
package com.shurai.rubyboard.feature.keyboard

import com.shurai.rubyboard.core.model.FieldType
import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.TurkishLayout
import com.shurai.rubyboard.feature.keyboard.layout.KeyKind
import com.shurai.rubyboard.feature.keyboard.layout.KeyboardLayouts
import com.shurai.rubyboard.feature.keyboard.layout.LayoutParams
import com.shurai.rubyboard.feature.keyboard.layout.Popups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLogicTest {
    private fun geometry(p: LayoutParams, width: Float = 390f, regionLeft: Float = 0f, regionWidth: Float = width) =
        KeyGeometry(KeyboardLayouts.build(p), width, regionLeft, regionWidth, 46f, 4f, 8f, 4f)

    @Test
    fun trQ_matchesFigmaSizes() {
        val g = geometry(LayoutParams())
        // q key: x 4, width ≈ 28.17 (Figma 228:7). / q tuşu: Figma ile aynı.
        assertEquals(4f, g.left[0], 0.01f)
        assertEquals(28.17f, g.width(0), 0.02f)
        // Row 2 starts half a key in (a at 4 + 16.08). / 2. satır yarım tuş içeride.
        val a = g.keys.indexOfFirst { it.text == "a" }
        assertEquals(20.08f, g.left[a], 0.05f)
        // Bottom row: space 189 wide, enter at the right edge. / Alt satır: boşluk 189, giriş sağda.
        val space = g.keys.indexOfFirst { it.kind == KeyKind.SPACE }
        assertEquals(189f, g.width(space), 0.05f)
        val enter = g.keys.indexOfFirst { it.kind == KeyKind.ENTER }
        assertEquals(386f, g.right[enter], 0.05f)
        assertEquals(216f, g.totalHeight, 0.01f)
    }

    @Test
    fun round2Sizes_keysAreBigger() {
        // Heights per step 44…65 dp, normal (step 2) 54 dp. / Adım başına 44…65 dp, normal 54 dp.
        assertEquals(listOf(44f, 49f, 54f, 59f, 65f), KEY_HEIGHTS_DP.toList())
        assertEquals(NORMAL_KEY_HEIGHT_DP, KEY_HEIGHTS_DP[2], 0f)
        val g = KeyGeometry(
            KeyboardLayouts.build(LayoutParams()), 390f, 0f, 390f,
            KEY_HEIGHTS_DP[2], H_GAP_DP, V_GAP_DP, PADDING_DP,
        )
        // 12-key Turkish top row: wider than the old 28.17 dp. / 12 tuşlu üst satır eski 28,17'den geniş.
        assertEquals((390f - 2 * PADDING_DP + H_GAP_DP) / 12f - H_GAP_DP, g.width(0), 0.01f)
        assertTrue(g.width(0) > 28.17f)
        assertEquals(54f, g.height(0), 0.01f)
        // 4 rows · 54 + 3 gaps · 6 + 2 · 3 padding. / 4 satır + 3 boşluk + 2 kenar.
        assertEquals(4 * 54f + 3 * V_GAP_DP + 2 * PADDING_DP, g.totalHeight, 0.01f)
        assertTrue(LETTER_LABEL_SP >= 24f && HINT_LABEL_SP < FUNCTION_LABEL_SP)
    }

    @Test
    fun everyLetterLayoutRowFillsWidth() {
        for (lang in Language.entries) for (tl in TurkishLayout.entries) for (page in KeyPage.entries) {
            for (field in listOf(FieldType.TEXT, FieldType.EMAIL, FieldType.URL)) {
                val g = geometry(LayoutParams(language = lang, turkishLayout = tl, page = page, field = field))
                var i = 0
                g.layout.rows.forEach { row ->
                    val first = i
                    val last = i + row.keys.size - 1
                    val padUnit = row.pad * (382f + 4f) / row.units
                    assertEquals("$lang $tl $page $field", 4f + padUnit, g.left[first], 0.05f)
                    assertEquals("$lang $tl $page $field", 386f - padUnit, g.right[last], 0.05f)
                    i += row.keys.size
                }
            }
        }
    }

    @Test
    fun hitTest_hasNoDeadGaps() {
        val g = geometry(LayoutParams())
        // Every point of the area maps to a key, and gap points go to a neighbour.
        // Alanın her noktası bir tuşa gider, boşluk noktaları komşuya.
        var y = 0f
        while (y < g.totalHeight) {
            var x = 0f
            while (x < 390f) {
                val k = g.hitTest(x, y)
                assertTrue(k >= 0)
                x += 1f
            }
            y += 1f
        }
        val q = 0
        val w = 1
        assertEquals(q, g.hitTest(g.right[q] + 1.9f, g.centerY(q)))
        assertEquals(w, g.hitTest(g.right[q] + 2.1f, g.centerY(q)))
        // Left of "a" (row inset) still hits "a". / "a"nın solu yine "a".
        val a = g.keys.indexOfFirst { it.text == "a" }
        assertEquals(a, g.hitTest(1f, g.centerY(a)))
        // Above the keyboard → top row. / Klavyenin üstü → üst satır.
        assertEquals(q, g.hitTest(5f, -30f))
    }

    @Test
    fun oneHandedRegion() {
        val g = geometry(LayoutParams(), regionLeft = 390f - 304f, regionWidth = 304f)
        assertFalse(g.inKeyRegion(20f))
        assertTrue(g.inKeyRegion(200f))
        assertEquals(390f - 304f + 4f, g.left[0], 0.01f)
    }

    @Test
    fun turkishUpperCase() {
        val l = KeyboardLayouts.build(LayoutParams(language = Language.TR, upper = true))
        val labels = l.rows.flatMap { r -> r.keys.map { it.label } }
        assertTrue("İ" in labels)
        assertTrue("I" in labels) // ı → I
        assertFalse("i" in labels)
        val en = KeyboardLayouts.build(LayoutParams(language = Language.EN, upper = true))
        assertTrue("I" in en.rows.flatMap { r -> r.keys.map { it.text } })
    }

    @Test
    fun hintsAndPopups() {
        val l = KeyboardLayouts.build(LayoutParams())
        val q = l.rows[0].keys[0]
        assertEquals("1", q.hint)
        val popup = assertNotNull(q.popup).let { q.popup!! }
        assertEquals("1", popup.rows.last()[0])
        val a = l.rows[1].keys.first { it.text == "a" }
        assertEquals(listOf("@", "â"), a.popup!!.rows.last().take(2))
        val i = l.rows[1].keys.first { it.text == "i" }
        assertTrue(i.popup!!.rows.flatten().containsAll(listOf("î", "ı")))
        // Number row removes top-row hints. / Sayı satırı üst satır ipuçlarını kaldırır.
        val withRow = KeyboardLayouts.build(LayoutParams(numberRow = true))
        assertEquals(5, withRow.rows.size)
        assertEquals(null, withRow.rows[1].keys[0].hint)
        // Period long-press is the Figma grid with "." default. / Nokta: Figma ızgarası, "." varsayılan.
        val period = l.rows.last().keys.first { it.text == "." }
        assertEquals(Popups.PUNCTUATION, period.popup)
        val spec = Popups.PUNCTUATION
        assertEquals(".", spec.rows[spec.defaultRow][spec.defaultCol])
    }

    @Test
    fun fieldVariants() {
        val email = KeyboardLayouts.build(LayoutParams(field = FieldType.EMAIL)).rows.last().keys
        assertTrue(email.any { it.text == "@" })
        assertTrue(email.any { it.text == ".com" })
        val url = KeyboardLayouts.build(LayoutParams(field = FieldType.URL)).rows.last().keys
        assertTrue(url.any { it.text == "/" })
        val noEmoji = KeyboardLayouts.build(LayoutParams(emojiKey = false, languageKey = true)).rows.last().keys
        assertFalse(noEmoji.any { it.kind == KeyKind.EMOJI })
        assertTrue(noEmoji.any { it.kind == KeyKind.LANGUAGE })
        assertEquals(12f, noEmoji.sumOf { it.weight.toDouble() }.toFloat(), 0.001f)
        val phone = KeyboardLayouts.build(LayoutParams(page = KeyPage.PHONE))
        assertEquals(listOf("*", "0", "#"), phone.rows.last().keys.take(3).map { it.text })
    }

    @Test
    fun glideKeysAreLowerCaseLetters() {
        val g = geometry(LayoutParams(upper = true))
        assertEquals(32, g.glideKeys.size) // 12 + 11 + 9 Turkish letters
        assertTrue(g.glideKeys.all { it.char.isLowerCase() })
        val e = g.glideKeys.first { it.char == 'e' }
        assertEquals(g.centerX(2), e.x, 0.001f)
    }

    @Test
    fun deleteSwipeWordMapping() {
        val step = 24f
        assertEquals(0, Gestures.deleteWords(0f, step))
        assertEquals(0, Gestures.deleteWords(-50f, step))
        assertEquals(0, Gestures.deleteWords(11f, step))
        assertEquals(1, Gestures.deleteWords(13f, step))
        assertEquals(1, Gestures.deleteWords(30f, step))
        assertEquals(2, Gestures.deleteWords(40f, step))
        assertEquals(4, Gestures.deleteWords(96f, step))
    }

    @Test
    fun cursorStepsAndRepeat() {
        assertEquals(0, Gestures.cursorSteps(11f, 12f))
        assertEquals(2, Gestures.cursorSteps(25f, 12f))
        assertEquals(-3, Gestures.cursorSteps(-36f, 12f))
        assertEquals(100L, Gestures.repeatIntervalMs(1))
        assertTrue(Gestures.repeatIntervalMs(15) < Gestures.repeatIntervalMs(2))
        assertTrue(Gestures.repeatIntervalMs(19) >= 40L)
        assertFalse(Gestures.isWordRepeat(20))
        assertTrue(Gestures.isWordRepeat(21))
    }
}
