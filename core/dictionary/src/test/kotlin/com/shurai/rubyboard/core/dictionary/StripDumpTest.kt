// Simulates typing everyday Turkish chat letter by letter and records what the 3-slot strip shows at each step, so a
// human can read it. Also counts obvious nonsense automatically and asserts a ceiling on it.
// Gündelik Türkçe yazışmayı harf harf yazar ve her adımda 3 yuvalı şeridin gösterdiğini kaydeder; insan okuyabilsin
// diye. Bariz saçmalıkları da otomatik sayar ve üst sınırını doğrular.
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.TurkishLayout
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass
import org.junit.Test

class StripDumpTest {
    private val both = listOf(Language.TR, Language.EN)

    @Test
    fun dumpStrip() {
        assumeTrue("bundled dictionaries missing", loaded)
        dict.clearLearned()
        val sb = StringBuilder()
        var steps = 0
        var shortJunk = 0
        val shortJunkSamples = ArrayList<String>()
        for (sentence in SENTENCES) {
            sb.append("### ").append(sentence).append('\n')
            var prev: String? = null
            for (word in sentence.split(' ')) {
                for (i in 1..word.length) {
                    val p = word.substring(0, i)
                    val s = dict.suggestMulti(both, Language.TR, p, prev, 3)
                    steps++
                    // Strip: left = s[1], middle = s[0], right = s[2]. / Şerit: sol s[1], orta s[0], sağ s[2].
                    val mid = s.getOrNull(0)?.let { (if (it.isAutoCorrect) "*" else "") + it.text } ?: ""
                    val left = s.getOrNull(1)?.let { (if (it.isVerbatim) "\"" + it.text + "\"" else it.text) } ?: ""
                    val right = s.getOrNull(2)?.text ?: ""
                    sb.append("  %-14s [ %-16s | %-18s | %-16s ]\n".format(p, left, mid, right))
                    // 1-2 letter items that are not real Turkish short words nor the typed text: fragments.
                    // Gerçek kısa Türkçe kelime ya da yazılan olmayan 1-2 harfli öğeler: parça.
                    for (x in s) {
                        val t = x.text.lowercase()
                        if (!x.isVerbatim && t.length <= 2 && t != p.lowercase() && t !in Vocabulary.TR_SHORT) {
                            shortJunk++
                            if (shortJunkSamples.size < 40) shortJunkSamples += "$p→${x.text}"
                        }
                    }
                }
                val ac = dict.autoCorrectMulti(both, Language.TR, word, prev)
                if (ac != null) sb.append("  => autocorrect '").append(word).append("' → '").append(ac).append("'\n")
                prev = ac ?: word
            }
        }
        val out = File("build/strip_dump.txt")
        out.parentFile.mkdirs()
        out.writeText(sb.toString())
        println("strip dump: ${out.absolutePath} ($steps steps), short fragments shown: $shortJunk $shortJunkSamples")
        assertTrue("short fragments $shortJunk", shortJunk <= steps / 100)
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
            dict.setTurkishLayout(TurkishLayout.EN_Q)
            loaded = true
        }

        val SENTENCES = listOf(
            "nasılsın bugün ne yapıyorsun",
            "nasilsin bugun ne yapiyorsun",
            "akşam eve geç geleceğim",
            "aksam eve gec gelecegim",
            "tamam görüşürüz",
            "tamam gorusuruz",
            "yarın toplantı var mı",
            "yarin toplanti var mi",
            "günaydın canım iyi uykular",
            "gunaydin canim iyi uykular",
            "ne zaman geliyorsun",
            "şimdi çıkıyorum yoldayım",
            "simdi cikiyorum yoldayim",
            "çok teşekkür ederim",
            "cok tesekkur ederim",
            "bir şey sormak istiyorum",
            "bir sey sormak istiyorum",
            "annem seni çok özledi",
            "annem seni cok ozledi",
            "yemek yedin mi",
            "biraz bekler misin",
            "kusura bakma geç gördüm",
            "kusura bakma gec gordum",
            "hafta sonu ne yapıyoruz",
            "hafta sonu ne yapiyoruz",
            "bu akşam maç var",
            "bu aksam mac var",
            "doğum günün kutlu olsun",
            "dogum gunun kutlu olsun",
            "okay yarın meeting var",
            "thanks çok iyi oldu",
            "weekend planı ne",
            "toplantı saat kaçta başlıyor",
            "toplanti saat kacta basliyor",
            "evdeyim gelirsen haber ver",
            "telefonumun şarjı bitti",
            "telefonumun sarji bitti",
            "merhaba nasıl gidiyor",
            "merhaba nasil gidiyor",
            "iyi geceler görüşmek üzere",
            "iyi geceler gorusmek uzere",
            "sana bir şey söyleyeceğim",
            "sana bir sey soyleyecegim",
            "otobüs geldi mi",
            "otobus geldi mi",
        )
    }
}
