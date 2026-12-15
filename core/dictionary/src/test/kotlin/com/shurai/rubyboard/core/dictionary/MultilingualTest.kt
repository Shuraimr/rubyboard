// Multilingual blending (Turkish typed on an English QWERTY with English mixed in) and its speed.
// Çok dilli harmanlama (İngilizce QWERTY'de Türkçe, araya İngilizce) ve hızı.
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.TurkishLayout
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test

class MultilingualTest {
    private val both = listOf(Language.TR, Language.EN)

    @Before
    fun setUp() {
        assumeTrue("bundled dictionaries missing", loaded)
        dict.clearLearned()
        dict.setBlockOffensive(true)
        dict.setTurkishLayout(TurkishLayout.EN_Q)
    }

    private fun multi(prefix: String, primary: Language = Language.TR, prev: String? = null) =
        dict.suggestMulti(both, primary, prefix, prev, 3).map { it.text }

    private fun ac(word: String, primary: Language = Language.TR, prev: String? = null) =
        dict.autoCorrectMulti(both, primary, word, prev)

    @Test
    fun englishWordsAreNotCorrectedIntoTurkish() {
        for (w in listOf("meeting", "office", "dinner", "lunch", "check", "sure", "work", "is", "weekend", "tomorrow")) {
            assertNull(w, ac(w))
            assertEquals(w, w, multi(w)[0])
        }
    }

    @Test
    fun turkishWordsAreNotCorrectedIntoEnglish() {
        for (w in listOf("ben", "sen", "ama", "gel", "git", "kim", "isim", "musun", "su", "kus")) {
            assertNull(w, ac(w, primary = Language.EN))
            assertNull(w, ac(w))
        }
    }

    @Test
    fun diacriticsAreNearlyFree() {
        assertEquals("çok", ac("cok"))
        assertEquals("günaydın", ac("gunaydin"))
        assertEquals("şimdi", ac("simdi"))
        assertEquals("değil", ac("degil"))
        assertEquals("öğretmen", ac("ogretmen"))
        assertEquals("çalışıyorum", ac("calisiyorum"))
        // A rare ASCII spelling in the corpus yields to its overwhelming diacritic form. / Nadir ASCII yazım şapkalıya yer verir.
        assertEquals("böyle", ac("boyle"))
        val s = dict.suggestMulti(both, Language.TR, "cok", null, 3)
        assertEquals("çok", s[0].text)
        assertTrue(s[0].isAutoCorrect)
        // Capital I on an English layout lowercases to Turkish ı; folding still finds İstanbul. / I → ı, katlama yine bulur.
        assertEquals("İstanbul", multi("Istanbul")[0])
    }

    @Test
    fun frequentAsciiWordsStay() {
        for (w in listOf("isim", "su", "bas", "yas", "kus", "musun", "oldu")) assertNull(w, ac(w))
        assertTrue(multi("isim").contains("işim"))
    }

    @Test
    fun englishTyposWhileTurkishIsActive() {
        assertEquals("thanks", ac("thnaks"))
        assertEquals("meeting", ac("meetign"))
        assertEquals("because", ac("becuase"))
        assertEquals("weekend", multi("weeke")[0])
    }

    @Test
    fun primaryPriorBreaksTies() {
        // Learned words and personal words still win in their own language. / Öğrenilenler kendi dilinde kazanır.
        repeat(3) { dict.learn(Language.EN, "rubyboard", null) }
        assertNull(ac("rubyboard"))
        assertTrue(multi("rubyb").contains("rubyboard"))
        dict.addUserWord(Language.TR, "cok")
        assertNull(ac("cok"))
    }

    @Test
    fun englishPrimaryKeepsEnglishBehaviour() {
        assertEquals("I", ac("i", primary = Language.EN))
        assertNull(ac("i"))
        assertEquals("the", ac("teh", primary = Language.EN))
        assertEquals("hello", multi("helo", primary = Language.EN)[0])
    }

    @Test
    fun bigramContextInMulti() {
        repeat(3) { dict.learn(Language.TR, "kahve", "sade") }
        assertEquals("kahve", multi("ka", prev = "sade")[0])
        assertEquals("kahve", multi("", prev = "sade")[0])
    }

    @Test
    fun suggestMultiIsFast() {
        val prefixes = listOf(
            "m", "me", "mer", "merh", "merha", "gunaydin", "tesekkurler", "nasilsin", "k", "ka", "kal", "bugun",
            "meeting", "thnaks", "calisiyorum", "o", "ok", "oka", "okay", "wee", "weeke",
        )
        repeat(30) { for (p in prefixes) dict.suggestMulti(both, Language.TR, p, "ve", 3) }
        val rounds = 40
        var worst = 0L
        val start = System.nanoTime()
        repeat(rounds) {
            for (p in prefixes) {
                val t = System.nanoTime()
                dict.suggestMulti(both, Language.TR, p, "ve", 3)
                dict.autoCorrectMulti(both, Language.TR, p, "ve")
                worst = maxOf(worst, System.nanoTime() - t)
            }
        }
        val avgMs = (System.nanoTime() - start) / 1e6 / (rounds * prefixes.size)
        println("suggestMulti+autoCorrectMulti avg ms: $avgMs, worst ms: ${worst / 1e6}")
        assertTrue("avg $avgMs ms", avgMs < 5.0)
    }

    companion object {
        private val dict = RubyDictionary()
        private var loaded = false
        private val ASSETS = File("../../app/src/main/assets/dict")

        @BeforeClass
        @JvmStatic
        fun load() {
            val names = listOf("tr.txt", "en.txt", "tr_block.txt", "en_block.txt")
            if (names.any { !File(ASSETS, it).isFile }) return
            File(ASSETS, "tr.txt").inputStream().use { dict.load(Language.TR, it) }
            File(ASSETS, "en.txt").inputStream().use { dict.load(Language.EN, it) }
            File(ASSETS, "tr_block.txt").inputStream().use { dict.loadBlocklist(Language.TR, it) }
            File(ASSETS, "en_block.txt").inputStream().use { dict.loadBlocklist(Language.EN, it) }
            loaded = true
        }
    }
}
