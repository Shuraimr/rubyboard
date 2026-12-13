// Safety rules of the predictive hitbox, checked on the real TR-Q geometry at the round-2 sizes.
// Tahmine dayalı dokunma alanının güvenlik kuralları, 2. tur boyutlarında gerçek TR-Q geometrisiyle sınanır.
package com.shurai.rubyboard.feature.keyboard

import com.shurai.rubyboard.feature.keyboard.layout.KeyboardLayouts
import com.shurai.rubyboard.feature.keyboard.layout.LayoutParams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveHitboxTest {
    private val g = KeyGeometry(
        KeyboardLayouts.build(LayoutParams()),
        390f, 0f, 390f,
        NORMAL_KEY_HEIGHT_DP, H_GAP_DP, V_GAP_DP, PADDING_DP,
    )
    private val letters = g.keys.mapNotNull { it.glideChar }

    private fun idx(c: Char) = g.keys.indexOfFirst { it.glideChar == c }

    /** Calls [f] on a 0.5 px grid covering the key area and a margin. / Alanı 0,5 px ızgarayla tarar. */
    private inline fun scan(f: (Float, Float) -> Unit) {
        var y = -10f
        while (y < g.totalHeight + 10f) {
            var x = -5f
            while (x < 395f) {
                f(x, y)
                x += 0.5f
            }
            y += 0.5f
        }
    }

    @Test
    fun emptyWeights_isExactlyBaseline() {
        scan { x, y -> assertEquals(g.hitTest(x, y), AdaptiveHitbox.hitTest(g, x, y, emptyMap())) }
    }

    @Test
    fun flatWeights_isExactlyBaseline() {
        val flat = letters.associateWith { 1f / letters.size }
        scan { x, y -> assertEquals(g.hitTest(x, y), AdaptiveHitbox.hitTest(g, x, y, flat)) }
        // Just under the threshold too. / Eşiğin hemen altı da.
        val almost = mapOf('w' to 0.249f, 'q' to 0.01f)
        scan { x, y -> assertEquals(g.hitTest(x, y), AdaptiveHitbox.hitTest(g, x, y, almost)) }
    }

    @Test
    fun core_alwaysWins() {
        // Every letter in turn is extremely likely; every other key's core must still map to itself.
        // Her harf sırayla çok olası; diğer her tuşun çekirdeği yine kendine gitmeli.
        for (likely in letters) {
            val w = mapOf(likely to 0.99f)
            for (i in g.keys.indices) {
                // A hair inside the boundary so float rounding cannot step out of the core.
                // Kayan nokta yuvarlaması çekirdekten taşmasın diye sınırın kılı kadar içi.
                val hw = g.width(i) * 0.65f / 2f - 0.01f
                val hh = g.height(i) * 0.65f / 2f - 0.01f
                var y = g.centerY(i) - hh
                while (y <= g.centerY(i) + hh) {
                    var x = g.centerX(i) - hw
                    while (x <= g.centerX(i) + hw) {
                        assertEquals("$likely key $i", i, AdaptiveHitbox.hitTest(g, x, y, w))
                        x += 1f
                    }
                    y += 1f
                }
            }
        }
    }

    @Test
    fun border_biasesTowardLikelyLetter() {
        val q = idx('q')
        val w = idx('w')
        // Inside q, in its right border zone (outside the 65 % core). / q içinde, sağ sınır bölgesinde.
        val x = g.right[q] - g.width(q) * 0.1f
        val y = g.centerY(q)
        assertEquals(q, g.hitTest(x, y))
        assertEquals(w, AdaptiveHitbox.hitTest(g, x, y, mapOf('w' to 0.9f, 'q' to 0.01f)))
        assertEquals(q, AdaptiveHitbox.hitTest(g, x, y, mapOf('q' to 0.9f, 'w' to 0.01f)))
        // In the gap itself, too. / Boşluğun kendisinde de.
        val gapX = g.right[q] + g.hGap * 0.25f
        assertEquals(w, AdaptiveHitbox.hitTest(g, gapX, y, mapOf('w' to 0.9f)))
    }

    @Test
    fun neverMovesTowardLessLikelyLetter() {
        val q = idx('q')
        val w = idx('w')
        val weights = mapOf('q' to 0.6f, 'w' to 0.3f)
        val y = g.centerY(q)
        // The outer edge of w's border goes to the much more likely q … / w'nin sınır dışı çok daha olası q'ya …
        assertEquals(q, AdaptiveHitbox.hitTest(g, g.left[w] + g.width(w) * 0.03f, y, mapOf('q' to 0.9f, 'w' to 0.05f)))
        // … while a 2:1 prior is too weak to take a point that deep. / … 2:1 öncel o kadar derini alamaz.
        assertEquals(w, AdaptiveHitbox.hitTest(g, g.left[w] + g.width(w) * 0.1f, y, weights))
        // … but q's right border never goes to the less likely w. / … ama q'nun sağ sınırı daha az olası w'ye asla.
        assertEquals(q, AdaptiveHitbox.hitTest(g, g.right[q] - g.width(q) * 0.1f, y, weights))
        // General invariant: the result is the baseline or a strictly more likely letter.
        // Genel değişmez: sonuç ya temel tuş ya da kesinlikle daha olası bir harf.
        val ws = mapOf('e' to 0.5f, 'a' to 0.2f, 'k' to 0.15f, 'z' to 0.1f)
        scan { x, yy ->
            val base = g.hitTest(x, yy)
            val got = AdaptiveHitbox.hitTest(g, x, yy, ws)
            if (got != base) {
                val pb = g.keys[base].glideChar?.let { ws[it] } ?: 0f
                val pg = ws[g.keys[got].glideChar!!] ?: 0f
                assertTrue(pg > pb)
            }
        }
    }

    @Test
    fun cap_isRespected() {
        // Tiny core and a wide sigma so only the growth cap limits w. / Küçük çekirdek, geniş sigma: w'yi yalnız sınır keser.
        val p = AdaptiveHitbox.Params(coreFraction = 0.1f, sigma = 3f)
        val q = idx('q')
        val w = idx('w')
        val weights = mapOf('w' to 0.95f, 'q' to 0.01f)
        val limit = g.left[w] - g.hGap / 2f - g.width(w) * p.maxGrowth
        val y = g.centerY(q)
        assertEquals(w, AdaptiveHitbox.hitTest(g, limit + 0.5f, y, weights, p))
        assertEquals(q, AdaptiveHitbox.hitTest(g, limit - 0.5f, y, weights, p))
        // Nowhere in the area does any key reach further than the cap. / Hiçbir tuş sınırdan öteye uzanmaz.
        scan { x, yy ->
            val got = AdaptiveHitbox.hitTest(g, x, yy, weights, p)
            if (got != g.hitTest(x, yy)) assertTrue(AdaptiveHitbox.withinGrowth(g, got, x, yy, p.maxGrowth))
        }
    }

    @Test
    fun functionKeys_neverAffected() {
        // Letters next to shift, delete and space are very likely. / Shift, sil ve boşluğun komşu harfleri çok olası.
        val weights = mapOf('z' to 0.3f, 'ç' to 0.3f, 'v' to 0.3f, 'b' to 0.05f)
        scan { x, y ->
            val base = g.hitTest(x, y)
            val got = AdaptiveHitbox.hitTest(g, x, y, weights)
            if (g.keys[base].glideChar == null) assertEquals(base, got)
            if (g.keys[got].glideChar == null) assertEquals(base, got)
        }
    }

    @Test
    fun verticalBorder_biasesTowardLikelyRow() {
        val d = idx('d')
        val x = g.centerX(d)
        val y = g.top[d] - g.vGap / 2f - 1f
        val base = g.hitTest(x, y)
        assertTrue(base < 12) // a top-row key / üst satır tuşu
        assertEquals(d, AdaptiveHitbox.hitTest(g, x, y, mapOf('d' to 0.9f)))
    }

    @Test
    fun strength_growsSmoothlyWithConfidence() {
        val q = idx('q')
        val w = idx('w')
        val y = g.centerY(q)
        fun wCount(peak: Float): Int {
            var n = 0
            var x = g.centerX(q)
            while (x <= g.centerX(w)) {
                if (AdaptiveHitbox.hitTest(g, x, y, mapOf('w' to peak, 'q' to 0.02f)) == w) n++
                x += 0.25f
            }
            return n
        }
        val counts = listOf(0.25f, 0.3f, 0.35f, 0.4f, 0.5f, 0.9f).map(::wCount)
        val baseline = run {
            var n = 0
            var x = g.centerX(q)
            while (x <= g.centerX(w)) {
                if (g.hitTest(x, y) == w) n++
                x += 0.25f
            }
            n
        }
        assertEquals(baseline, counts.first())
        for (i in 1 until counts.size) assertTrue("$counts", counts[i] >= counts[i - 1])
        assertTrue("$counts", counts.last() > baseline)
    }
}
