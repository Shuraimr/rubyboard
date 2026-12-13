// Engine tests against the real bundled word lists. / Gerçek gömülü kelime listeleriyle motor testleri.
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.GlidePoint
import com.shurai.rubyboard.core.model.KeyCenter
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.LearnedData
import com.shurai.rubyboard.core.model.TurkishLayout
import java.io.File
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test

class RubyDictionaryTest {
    private lateinit var dict: RubyDictionary

    @Before
    fun setUp() {
        dict = shared
        dict.clearLearned()
        dict.setBlockOffensive(true)
        dict.setTurkishLayout(TurkishLayout.Q)
    }

    private fun texts(lang: Language, prefix: String, prev: String? = null, limit: Int = 3) =
        dict.suggest(lang, prefix, prev, limit).map { it.text }

    // ---- Corrections / Düzeltmeler ----

    @Test
    fun turkishDiacriticsAreCorrected() {
        val s = dict.suggest(Language.TR, "cok", null, 3)
        assertEquals("çok", s[0].text)
        assertTrue(s[0].isAutoCorrect)
        assertTrue(s.any { it.isVerbatim && it.text == "cok" })
        assertEquals("çok", dict.autoCorrect(Language.TR, "cok", null))
        assertEquals("günaydın", dict.autoCorrect(Language.TR, "gunaydin", null))
        assertEquals("teşekkürler", dict.autoCorrect(Language.TR, "tesekkurler", null))
        assertEquals("nasılsın", dict.autoCorrect(Language.TR, "nasilsin", null))
    }

    @Test
    fun englishTyposAreCorrected() {
        assertEquals("the", dict.autoCorrect(Language.EN, "teh", null))
        assertEquals("hello", texts(Language.EN, "helo")[0])
        assertEquals("don't", dict.autoCorrect(Language.EN, "dont", null))
        assertEquals("I'm", dict.autoCorrect(Language.EN, "im", null))
        assertEquals("I", dict.autoCorrect(Language.EN, "i", null))
        assertEquals("because", dict.autoCorrect(Language.EN, "becuase", null))
    }

    @Test
    fun neighbourKeyTypo() {
        // 'n' next to 'm' on TR-Q: "nerhaba" → "merhaba". / TR-Q'da n, m'nin komşusu.
        assertEquals("merhaba", dict.autoCorrect(Language.TR, "nerhaba", null))
        assertEquals("world", dict.autoCorrect(Language.EN, "wprld", null))
    }

    @Test
    fun autoCorrectLeavesSafeWordsAlone() {
        for (w in listOf("bas", "yas", "kus", "ben", "merhaba", "çok")) assertNull(w, dict.autoCorrect(Language.TR, w, null))
        for (w in listOf("the", "hello", "its", "well")) assertNull(w, dict.autoCorrect(Language.EN, w, null))
        for (w in listOf("123", "a1b2", "www.ornek.com", "ali@ornek.com", "NASA", "iPhone", "x", "Ankara'da")) {
            assertNull(w, dict.autoCorrect(Language.TR, w, null))
        }
        assertNull(dict.autoCorrect(Language.EN, "qzxv", null))
    }

    @Test
    fun personalWordsAreRespected() {
        assertEquals("çok", dict.autoCorrect(Language.TR, "cok", null))
        dict.addUserWord(Language.TR, "cok")
        assertNull(dict.autoCorrect(Language.TR, "cok", null))
        assertTrue(dict.isKnownWord(Language.TR, "cok"))
    }

    // ---- Prefix completion and casing / Önek tamamlama ve harf büyüklüğü ----

    @Test
    fun prefixCompletion() {
        assertTrue(texts(Language.TR, "merh").contains("merhaba"))
        assertTrue(texts(Language.TR, "tesek").any { it.startsWith("teşekkür") })
        assertTrue(texts(Language.EN, "hel").contains("hello"))
        assertEquals("bu", texts(Language.TR, "bu")[0]) // a known typed word stays in the middle
    }

    @Test
    fun casingFollowsTyping() {
        assertTrue(texts(Language.TR, "İstan").contains("İstanbul"))
        assertTrue(texts(Language.TR, "İst")[0].startsWith("İ"))
        assertEquals("Merhaba", texts(Language.TR, "Merh")[0])
        assertEquals("Çok", dict.autoCorrect(Language.TR, "Cok", null))
        assertEquals("MERHABA", texts(Language.TR, "MERH")[0])
        assertTrue(texts(Language.EN, "Hel").contains("Hello"))
    }

    @Test
    fun nextWordPrediction() {
        val cold = texts(Language.TR, "", "ve")
        assertEquals(3, cold.size)
        repeat(3) { dict.learn(Language.TR, "kahve", "sade") }
        assertEquals("kahve", texts(Language.TR, "", "sade")[0])
        assertEquals("kahve", texts(Language.TR, "ka", "sade")[0])
    }

    // ---- Learning / Öğrenme ----

    @Test
    fun learningAndForgetting() {
        assertFalse(texts(Language.TR, "rubyb").contains("rubyboard"))
        dict.learn(Language.TR, "rubyboard", null)
        dict.learn(Language.TR, "Rubyboard,", null)
        assertTrue(texts(Language.TR, "rubyb").contains("rubyboard"))
        assertNull(dict.autoCorrect(Language.TR, "rubyboard", null))

        dict.forget(Language.TR, "merhaba")
        assertFalse(texts(Language.TR, "merh", limit = 5).contains("merhaba"))
        val snap = dict.learnedSnapshot()
        assertEquals(-1, snap.words["tr"]?.get("merhaba"))
        assertEquals(2, snap.words["tr"]?.get("rubyboard"))

        dict.clearLearned()
        assertTrue(texts(Language.TR, "merh").contains("merhaba"))
        dict.restoreLearned(snap)
        assertFalse(texts(Language.TR, "merh", limit = 5).contains("merhaba"))
        // Typing it again un-forgets. / Yeniden yazmak unutmayı kaldırır.
        dict.learn(Language.TR, "merhaba", null)
        assertTrue(texts(Language.TR, "merh").contains("merhaba"))
    }

    @Test
    fun restoreReadsPairs() {
        dict.restoreLearned(LearnedData(pairs = mapOf("en" to mapOf("good morning" to 5))))
        assertEquals("morning", texts(Language.EN, "", "good")[0])
    }

    @Test
    fun offensiveWordsAreBlocked() {
        assertFalse(texts(Language.EN, "fuc", limit = 5).any { it.startsWith("fuck") })
        dict.setBlockOffensive(false)
        assertTrue(texts(Language.EN, "fuc", limit = 5).any { it.startsWith("fuck") })
    }

    // ---- Glide / Kaydırma ----

    @Test
    fun glideTurkishQ() {
        for (w in listOf("merhaba", "selam", "günaydın", "nasılsın", "teşekkürler", "evet", "bugün")) {
            val got = dict.decodeGlide(Language.TR, path(w, TR_Q), TR_Q, null, 4)
            assertEquals("$w → $got", w, got.firstOrNull())
        }
    }

    @Test
    fun glideTurkishF() {
        for (w in listOf("merhaba", "selam", "evet")) {
            val got = dict.decodeGlide(Language.TR, path(w, TR_F), TR_F, null, 4)
            assertEquals("$w → $got", w, got.firstOrNull())
        }
    }

    @Test
    fun glideEnglish() {
        for (w in listOf("hello", "world", "keyboard", "people", "thanks", "good")) {
            val got = dict.decodeGlide(Language.EN, path(w, QWERTY), QWERTY, null, 4)
            assertEquals("$w → $got", w, got.firstOrNull())
        }
    }

    @Test
    fun glideNeedsKeysForEveryLetter() {
        // "günaydın" cannot be glided on an English layout (no ü/ı keys). / İngilizce düzende ü/ı yok.
        val got = dict.decodeGlide(Language.TR, path("merhaba", QWERTY), QWERTY, null, 4)
        assertTrue(got.none { it.any { c -> c in "çğıöşü" } })
    }

    // ---- Speed / Hız ----

    @Test
    fun suggestIsFast() {
        val prefixes = listOf("m", "me", "mer", "merh", "merha", "gunaydin", "tesekkurler", "nasilsin", "k", "ka", "kal", "bugun")
        repeat(50) { for (p in prefixes) dict.suggest(Language.TR, p, "ve", 3) }
        val start = System.nanoTime()
        val rounds = 50
        repeat(rounds) { for (p in prefixes) dict.suggest(Language.TR, p, "ve", 3) }
        val avgMs = (System.nanoTime() - start) / 1e6 / (rounds * prefixes.size)
        println("suggest avg ms: $avgMs")
        assertTrue("avg $avgMs ms", avgMs < 20.0)
    }

    // ---- Next-letter distribution / Sonraki harf dağılımı ----

    private fun next(lang: Language, prefix: String, prev: String? = null) = dict.nextCharProbabilities(lang, prefix, prev)

    private fun assertDistribution(m: Map<Char, Float>) {
        assertTrue(m.isNotEmpty())
        assertTrue(m.size <= 12)
        assertEquals(1f, m.values.sum(), 0.001f)
        for ((c, p) in m) {
            assertTrue("$c", c.isLetter() && c == c.lowercaseChar())
            assertTrue("$c $p", p >= 0.01f)
        }
    }

    @Test
    fun nextCharFollowsFrequentWords() {
        val merh = next(Language.TR, "merh")
        println("merh: $merh")
        assertDistribution(merh)
        assertTrue(merh.getValue('a') > 0.9f)
        // Turkish-aware lowercasing of the prefix. / Önek Türkçe kurallarla küçültülür.
        assertEquals(merh, next(Language.TR, "MERH"))

        val gu = next(Language.TR, "gü")
        println("gü: $gu")
        assertDistribution(gu)
        assertEquals('n', gu.maxByOrNull { it.value }!!.key)
        assertTrue(gu.getValue('n') > 0.3f)

        val th = next(Language.EN, "th")
        assertEquals('e', th.maxByOrNull { it.value }!!.key)
    }

    @Test
    fun nextCharEmptyPrefixIsFirstLetters() {
        val tr = next(Language.TR, "")
        println("tr first: $tr")
        assertDistribution(tr)
        assertTrue(tr.size >= 8)
        assertTrue(tr.values.max() < 0.4f)
        for (c in "bkg") assertTrue("$c", (tr[c] ?: 0f) > 0.03f)
        val en = next(Language.EN, "")
        assertDistribution(en)
        assertTrue((en['t'] ?: 0f) > 0.05f)
    }

    @Test
    fun nextCharUnknownOrSymbolsIsEmpty() {
        assertTrue(next(Language.TR, "qxzq").isEmpty())
        assertTrue(next(Language.EN, "zzqx").isEmpty())
        assertTrue(next(Language.TR, "mer1").isEmpty())
        assertTrue(next(Language.TR, "a.b").isEmpty())
        assertTrue(next(Language.TR, "merhaba ").isEmpty())
    }

    @Test
    fun nextCharRespectsLearningAndForgetting() {
        // A learned word that the dictionary lacks opens its path. / Sözlükte olmayan öğrenilmiş kelime yolunu açar.
        assertTrue(next(Language.TR, "rubyb").isEmpty())
        repeat(3) { dict.learn(Language.TR, "rubyboard", null) }
        assertEquals(1f, next(Language.TR, "rubyb")['o'] ?: 0f, 0.001f)

        // Forgetting "merhaba" removes most of 'a' after "merh". / "merhaba" unutulunca "merh"ten sonra 'a' düşer.
        val before = next(Language.TR, "merh")['a'] ?: 0f
        dict.forget(Language.TR, "merhaba")
        val after = next(Language.TR, "merh")['a'] ?: 0f
        println("merh a: $before -> $after")
        assertTrue(after < before)
    }

    @Test
    fun nextCharBigramBoost() {
        val base = next(Language.TR, "k", "sade")['a'] ?: 0f
        repeat(4) { dict.learn(Language.TR, "kahve", "sade") }
        // Remove the unigram effect by comparing against no previous word. / Tekli etkiyi ayırmak için öncesiz kıyas.
        val noPrev = next(Language.TR, "k")['a'] ?: 0f
        val withPrev = next(Language.TR, "k", "sade")['a'] ?: 0f
        println("k a: base=$base noPrev=$noPrev withPrev=$withPrev")
        assertTrue(withPrev > noPrev + 0.1f)
        assertTrue(withPrev > base)
        // Empty prefix: first letters after "sade" lean to 'k'. / Boş önek: "sade"den sonra ilk harf 'k'ye kayar.
        val first = next(Language.TR, "", "sade")
        assertEquals('k', first.maxByOrNull { it.value }!!.key)
    }

    @Test
    fun nextCharRespectsBlocklist() {
        val blockedFirst = next(Language.TR, "am")
        dict.setBlockOffensive(false)
        val open = next(Language.TR, "am")
        println("am blocked=$blockedFirst open=$open")
        // "amı*" style stems are blocked: their letters lose mass. / Engelli gövdelerin harfleri kütle kaybeder.
        assertTrue(blockedFirst.values.sum() > 0.99f)
        assertTrue((blockedFirst['ı'] ?: 0f) < (open['ı'] ?: 0f))
    }

    @Test
    fun nextCharIsFast() {
        val prefixes = listOf("", "m", "me", "mer", "merh", "g", "gü", "gün", "k", "ka", "kal", "bu", "te", "s", "ol")
        repeat(200) { for (p in prefixes) dict.nextCharProbabilities(Language.TR, p, "ve") }
        val rounds = 500
        val start = System.nanoTime()
        repeat(rounds) { for (p in prefixes) dict.nextCharProbabilities(Language.TR, p, "ve") }
        val avgMs = (System.nanoTime() - start) / 1e6 / (rounds * prefixes.size)
        println("nextChar avg ms: $avgMs")
        assertTrue("avg $avgMs ms", avgMs < 1.0)
    }

    companion object {
        private lateinit var shared: RubyDictionary
        private val ASSETS = File("../../app/src/main/assets/dict")

        @BeforeClass
        @JvmStatic
        fun loadAll() {
            shared = RubyDictionary()
            val t0 = System.nanoTime()
            File(ASSETS, "tr.txt").inputStream().use { shared.load(Language.TR, it) }
            File(ASSETS, "en.txt").inputStream().use { shared.load(Language.EN, it) }
            println("load ms: ${(System.nanoTime() - t0) / 1e6}")
            File(ASSETS, "tr_block.txt").inputStream().use { shared.loadBlocklist(Language.TR, it) }
            File(ASSETS, "en_block.txt").inputStream().use { shared.loadBlocklist(Language.EN, it) }
        }

        /** Key centres of a phone-like layout: 100 px wide, 150 px tall keys. / Telefon benzeri düzenin tuş merkezleri. */
        private fun layout(rows: List<String>, offsets: List<Float>): List<KeyCenter> =
            rows.flatMapIndexed { r, row ->
                row.mapIndexed { i, c -> KeyCenter(c, (offsets[r] + i) * 100f + 50f, r * 150f + 75f) }
            }

        val TR_Q = layout(listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç"), listOf(0f, 0.5f, 1.5f))
        val TR_F = layout(listOf("fgğıodrnhpqw", "uieaütkmlyşx", "jövcçzsb"), listOf(0f, 0f, 1f))
        val QWERTY = layout(listOf("qwertyuiop", "asdfghjkl", "zxcvbnm"), listOf(0f, 0.5f, 1.5f))

        /**
         * A human-ish path: straight strokes between key centres sampled every 8 px, with a smooth wobble and
         * corners that miss the key centre a little.
         * İnsana benzer iz: tuş merkezleri arasında 8 px'te bir örneklenen düz çizgiler, yumuşak dalga ve
         * köşelerde merkezi biraz ıskalama.
         */
        fun path(word: String, keys: List<KeyCenter>): List<GlidePoint> {
            val pts = ArrayList<GlidePoint>()
            var t = 0L
            val centres = word.map { c -> keys.first { it.char == c } }
            for (i in 0 until centres.size - 1) {
                val a = centres[i]
                val b = centres[i + 1]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val len = kotlin.math.sqrt(dx * dx + dy * dy)
                val steps = maxOf(1, (len / 8f).toInt())
                for (s in 0 until steps) {
                    val f = s.toFloat() / steps
                    val wob = 12f * sin((pts.size * 0.21).toFloat())
                    pts += GlidePoint(a.x + dx * f + wob, a.y + dy * f + wob * 0.7f + 15f, t)
                    t += 5
                }
            }
            val last = centres.last()
            pts += GlidePoint(last.x + 10f, last.y + 15f, t)
            return pts
        }
    }
}
