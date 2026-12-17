// Round 5 layouts: the bottom row without globe/IME keys (Figma T5-2) and the landscape compact and split
// keyboards (Figma T5-4).
// 5. tur düzenleri: küre/klavye tuşu olmayan alt satır (Figma T5-2), yatay kompakt ve bölünmüş klavye (T5-4).
package com.shurai.rubyboard.feature.keyboard

import com.shurai.rubyboard.core.model.FieldType
import com.shurai.rubyboard.core.model.KeyPage
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.OneHandedMode
import com.shurai.rubyboard.core.model.TurkishLayout
import com.shurai.rubyboard.feature.keyboard.layout.KeyKind
import com.shurai.rubyboard.feature.keyboard.layout.KeyLayout
import com.shurai.rubyboard.feature.keyboard.layout.KeyboardLayouts
import com.shurai.rubyboard.feature.keyboard.layout.LayoutParams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LandscapeAndBottomRowTest {
    private val pages = listOf(KeyPage.LETTERS, KeyPage.SYMBOLS_1, KeyPage.SYMBOLS_2)
    private val fields = listOf(FieldType.TEXT, FieldType.EMAIL, FieldType.URL, FieldType.PASSWORD)

    private fun allParams(split: Boolean) = sequence {
        for (lang in Language.entries) for (tl in TurkishLayout.entries) for (page in pages) for (field in fields) {
            for (emoji in listOf(true, false)) {
                yield(LayoutParams(language = lang, turkishLayout = tl, page = page, field = field, emojiKey = emoji, split = split))
            }
        }
    }

    // ---- Bottom row (T5-2) / Alt satır ----

    @Test
    fun bottomRow_isModeCommaEmojiSpacePeriodEnter() {
        val row = KeyboardLayouts.build(LayoutParams()).rows.last().keys
        assertEquals(
            listOf(KeyKind.SYMBOLS, KeyKind.CHAR, KeyKind.EMOJI, KeyKind.SPACE, KeyKind.CHAR, KeyKind.ENTER),
            row.map { it.kind },
        )
        assertEquals(listOf(",", "."), row.filter { it.kind == KeyKind.CHAR }.map { it.text })
        // Figma 228:5: 44.94 · 28.79 · 28.79 · 190.25 · 28.79 · 44.94 dp → 1.5 · 1 · 1 · 6 · 1 · 1.5 units.
        assertEquals(listOf(1.5f, 1f, 1f, 6f, 1f, 1.5f), row.map { it.weight })
    }

    @Test
    fun bottomRow_hasNoGlobeOrSwitchKey_andAlwaysFillsTwelveUnits() {
        val bottomKinds = setOf(
            KeyKind.SYMBOLS, KeyKind.LETTERS, KeyKind.CHAR, KeyKind.EMOJI, KeyKind.SPACE, KeyKind.ENTER,
        )
        for (p in allParams(split = false)) {
            val row = KeyboardLayouts.build(p).rows.last()
            assertTrue("$p", row.keys.all { it.kind in bottomKinds })
            assertEquals("$p", 1, row.keys.count { it.kind == KeyKind.SPACE })
            assertEquals("$p", KeyboardLayouts.BOTTOM_UNITS, row.units, 0.001f)
            assertEquals("$p", p.emojiKey, row.keys.any { it.kind == KeyKind.EMOJI })
        }
        // Hiding emoji widens only space (6 → 7). / Emoji gizlenince yalnız boşluk genişler.
        val noEmoji = KeyboardLayouts.build(LayoutParams(emojiKey = false)).rows.last().keys
        assertEquals(7f, noEmoji.first { it.kind == KeyKind.SPACE }.weight, 0.001f)
    }

    @Test
    fun portraitGeometry_bottomRowMatchesFigma() {
        // Figma T5-2 (412 dp, 3 dp edges, 3.5 dp gaps): space 212.25 dp. / Boşluk 212,25 dp.
        val g = KeyGeometry(KeyboardLayouts.build(LayoutParams()), 412f, 0f, 412f, 54f, H_GAP_DP, V_GAP_DP, PADDING_DP)
        val space = g.keys.indexOfFirst { it.kind == KeyKind.SPACE }
        val unit = (412f - 2 * PADDING_DP + H_GAP_DP) / 12f
        assertEquals(6 * unit - H_GAP_DP, g.width(space), 0.01f)
        assertEquals(409f, g.right[g.keys.lastIndex], 0.01f)
    }

    // ---- Split (T5-4 Variant 2) / Bölünmüş ----

    private fun halves(layout: KeyLayout, row: Int): Pair<List<String>, List<String>> {
        val r = layout.rows[row]
        fun name(k: com.shurai.rubyboard.feature.keyboard.layout.KeyDef) =
            if (k.kind == KeyKind.CHAR) k.text else k.kind.name
        return r.keys.take(r.splitAt).map(::name) to r.keys.drop(r.splitAt).map(::name)
    }

    @Test
    fun splitEnglish_matchesFigmaKeySets() {
        val l = KeyboardLayouts.build(LayoutParams(language = Language.EN, split = true))
        assertTrue(l.isSplit)
        assertTrue(l.rows.all { it.isSplit })
        assertEquals(listOf("q", "w", "e", "r", "t") to listOf("y", "u", "i", "o", "p"), halves(l, 0))
        assertEquals(listOf("a", "s", "d", "f", "g") to listOf("h", "j", "k", "l", "'"), halves(l, 1))
        assertEquals(listOf("SHIFT", "z", "x", "c", "v") to listOf("b", "n", "m", "DELETE"), halves(l, 2))
        assertEquals(listOf("SYMBOLS", ",", "EMOJI", "SPACE") to listOf("SPACE", ".", "ENTER"), halves(l, 3))
        // Every half is 5 units, like Figma (unit = 56.8 dp key + 4 dp gap). / Her yarı 5 birim.
        l.rows.forEach { r ->
            assertEquals(5f, r.leftUnits, 0.001f)
            assertEquals(5f, r.rightUnits, 0.001f)
        }
        // Only the right space shows the language. / Dili yalnız sağ boşluk gösterir.
        val spaces = l.rows.last().keys.filter { it.kind == KeyKind.SPACE }
        assertEquals(listOf(true, false), spaces.map { it.bare })
    }

    @Test
    fun splitTurkish_keepsEveryLetterAndBalancesHalves() {
        for (tl in TurkishLayout.entries) {
            val p = LayoutParams(language = Language.TR, turkishLayout = tl)
            val whole = KeyboardLayouts.build(p)
            val split = KeyboardLayouts.build(p.copy(split = true))
            val wholeLetters = whole.rows.flatMap { r -> r.keys.filter { it.glideChar != null }.map { it.text } }
            val splitLetters = split.rows.flatMap { r -> r.keys.filter { it.glideChar != null }.map { it.text } }
            assertEquals("$tl", wholeLetters, splitLetters)
            split.rows.forEach { r -> assertEquals("$tl", r.leftUnits, r.rightUnits, 0.001f) }
        }
        val q = KeyboardLayouts.build(LayoutParams(language = Language.TR, split = true))
        assertEquals(listOf("q", "w", "e", "r", "t", "y") to listOf("u", "ı", "o", "p", "ğ", "ü"), halves(q, 0))
    }

    @Test
    fun split_everyPageKeepsItsKeysAndPadsStayWhole() {
        for (p in allParams(split = true)) {
            val whole = KeyboardLayouts.build(p.copy(split = false))
            val split = KeyboardLayouts.build(p)
            assertTrue("$p", split.rows.all { it.isSplit })
            val wholeTexts = whole.rows.flatMap { r -> r.keys.filter { it.kind == KeyKind.CHAR }.map { it.text } }
            val splitTexts = split.rows.flatMap { r -> r.keys.filter { it.kind == KeyKind.CHAR }.map { it.text } }
                .let { if (p.page == KeyPage.LETTERS) it - "'" else it }
            assertEquals("$p", wholeTexts, splitTexts)
            assertFalse("$p", split.rows.flatMap { it.keys }.any { it.weight <= 0f })
        }
        for (page in listOf(KeyPage.NUMBER, KeyPage.PHONE)) {
            assertFalse(KeyboardLayouts.build(LayoutParams(page = page, split = true)).isSplit)
        }
    }

    @Test
    fun splitGeometry_halvesAtEdges_centreFree() {
        val layout = KeyboardLayouts.build(LayoutParams(language = Language.EN, split = true))
        val g = keyGeometry(layout, 915f, 54f, OneHandedMode.OFF, compact = true, density = 1f)
        assertTrue(g.split)
        assertEquals(312f, g.gapLeft, 0.01f)
        assertEquals(291f, g.gapWidth, 0.01f)
        // Figma: q at 6, 56.8 dp keys, 38 dp tall, right half starts at 603 + 6. / Figma ölçüleri.
        assertEquals(6f, g.left[0], 0.01f)
        assertEquals(56.8f, g.width(0), 0.01f)
        assertEquals(38f, g.height(0), 0.01f)
        val y = g.keys.indexOfFirst { it.text == "y" }
        assertEquals(609f, g.left[y], 0.01f)
        assertEquals(176f, g.totalHeight, 0.01f)
        // The island takes the centre's touches; both halves still hit keys everywhere.
        // Orta dokunuşları ada alır; iki yarı her yerde tuşa düşer.
        assertFalse(g.inKeyRegion(457f))
        assertTrue(g.inKeyRegion(100f))
        assertTrue(g.inKeyRegion(800f))
        for (k in g.keys.indices) {
            assertEquals(k, g.hitTest(g.centerX(k), g.centerY(k)))
            assertTrue(g.right[k] <= 312f + 0.01f || g.left[k] >= 603f - 0.01f)
        }
        // A narrow landscape keeps room for the island. / Dar yatay ekran adaya yer bırakır.
        val narrow = keyGeometry(layout, 640f, 54f, OneHandedMode.OFF, compact = true, density = 1f)
        assertTrue(narrow.gapWidth >= SPLIT_MIN_GAP_DP - 0.01f)
    }

    // ---- Landscape heights / Yatay yükseklikler ----

    @Test
    fun landscapeCompact_heightAndCentredBlock() {
        val layout = KeyboardLayouts.build(LayoutParams(language = Language.EN))
        val d = 2.625f
        val g = keyGeometry(layout, 915f * d, 65f, OneHandedMode.RIGHT, compact = true, density = d)
        // Height step and one-handed are ignored: 34 dp keys, 720 dp centred block (Figma 275:20030).
        // Yükseklik adımı ve tek el yok sayılır: 34 dp tuş, 720 dp ortalı blok.
        assertEquals(34f * d, g.height(0), 0.01f)
        assertEquals(720f * d, g.regionWidth, 0.01f)
        assertEquals((915f - 720f) / 2f * d, g.regionLeft, 0.01f)
        assertEquals(154f * d, g.totalHeight, 0.01f)
        val withStrip = g.totalHeight / d + 28f
        assertEquals(182f, withStrip, 0.01f)
        assertTrue(withStrip <= 0.45f * 412f)
        assertFalse(g.inKeyRegion(20f * d))
    }

    @Test
    fun landscapeSplit_heightUnderLimit() {
        for (lang in Language.entries) for (tl in TurkishLayout.entries) for (page in pages) {
            val layout = KeyboardLayouts.build(LayoutParams(language = lang, turkishLayout = tl, page = page, split = true))
            val g = keyGeometry(layout, 915f, 54f, OneHandedMode.OFF, compact = true, density = 1f)
            // The strip is the centre island in split mode, so 176 dp is the whole keyboard.
            // Bölünmüşte şerit orta adadır; 176 dp klavyenin tamamı.
            assertEquals(176f, g.totalHeight, 0.01f)
            assertTrue(g.totalHeight <= 0.45f * 412f)
        }
        // Password fields keep the number row even in landscape: the one case above 45 %.
        // Şifre alanı yatayda da sayı satırını tutar: %45'i aşan tek durum.
        val pw = keyGeometry(
            KeyboardLayouts.build(LayoutParams(field = FieldType.PASSWORD)), 915f, 54f, OneHandedMode.OFF,
            compact = true, density = 1f,
        )
        assertEquals(5, pw.rowCount)
    }
}
