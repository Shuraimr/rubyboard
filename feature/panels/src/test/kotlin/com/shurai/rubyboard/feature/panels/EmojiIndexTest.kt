// Emoji search over the real generated asset: Turkish folding, TR + EN keywords, tones, flags.
// Gerçek üretilmiş dosya üzerinde emoji arama: Türkçe katlama, TR + EN anahtar kelimeler, tonlar, bayraklar.
package com.shurai.rubyboard.feature.panels

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class EmojiIndexTest {
    companion object {
        lateinit var index: EmojiIndex

        @BeforeClass
        @JvmStatic
        fun load() {
            // Gradle runs unit tests with the module directory as working directory.
            // Gradle birim testlerini modül klasöründe çalıştırır.
            val file = File("src/main/assets/emoji/emoji.tsv")
            index = file.bufferedReader().use { EmojiIndex.parse(it) }
        }
    }

    private fun search(q: String) = index.searchEmoji(q, 40).map { it.emoji }

    @Test fun assetIsComplete() {
        assertTrue(index.entries.size > 1800)
        assertTrue(index.byCategory.keys.containsAll(EmojiCategory.entries))
    }

    @Test fun foldingIsTurkishInsensitive() {
        assertEquals("isik", foldForSearch("IŞIK"))
        assertEquals("istanbul", foldForSearch("İSTANBUL"))
        assertEquals("cicek", foldForSearch("Çiçek"))
        assertEquals("gunes", foldForSearch("güneş"))
        assertEquals("kalp", foldForSearch("KÂLP"))
    }

    @Test fun turkishKeywordFindsHeart() {
        val r = search("kalp")
        assertTrue(r.isNotEmpty())
        assertTrue("❤️ in top 5: $r", r.take(5).any { it.startsWith("❤") })
    }

    @Test fun searchWithoutTurkishLettersMatches() {
        assertEquals(search("güneş"), search("gunes"))
        assertTrue(search("gunes").isNotEmpty())
        assertTrue(search("CICEK").isNotEmpty())
    }

    @Test fun englishKeywordWorks() {
        assertTrue(search("thumbs up").first().startsWith("👍"))
        assertTrue(search("thumbs").take(2).contains("👍"))
        assertTrue(search("pizza").toString(), search("pizza").contains("🍕"))
    }

    @Test fun multiWordAndPrefix() {
        assertTrue(search("kırmızı ka").any { it.startsWith("❤") })
        assertTrue(search("piz").contains("🍕"))
        assertTrue(search("").isEmpty())
        assertTrue(search("zzzxq").isEmpty())
    }

    @Test fun flagsHaveCountryNames() {
        assertTrue(search("türkiye").toString() + index.find("🇹🇷")?.keywords, search("türkiye").contains("🇹🇷"))
        assertTrue(search("turkiye").contains("🇹🇷"))
        assertTrue(search("almanya").contains("🇩🇪"))
        assertTrue(search("germany").contains("🇩🇪"))
    }

    @Test fun skinTonesApply() {
        val thumbs = index.find("👍")
        assertNotNull(thumbs)
        assertTrue(thumbs!!.supportsSkinTone)
        assertEquals("👍🏽", thumbs.withTone("🏽"))
        assertEquals("👍", thumbs.withTone(null))
        assertEquals(thumbs, index.find("👍🏿"))
        val pizza = index.find("🍕")!!
        assertTrue(!pizza.supportsSkinTone)
        assertEquals("🍕", pizza.withTone("🏽"))
    }

    @Test fun canRenderFilterDropsEntries() {
        val small = File("src/main/assets/emoji/emoji.tsv").bufferedReader().use {
            EmojiIndex.parse(it) { e -> e != "😀" }
        }
        assertTrue(small.find("😀") == null)
    }
}
