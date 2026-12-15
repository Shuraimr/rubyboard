// Measures suggestion and autocorrect quality on a realistic corpus: Turkish typed on an English QWERTY layout (often
// without ç ğ ı ö ş ü), typos, partial words and English words mixed in. Prints the numbers; asserts only floors so
// that a regression is caught without making tuning brittle.
// Gerçekçi bir derlemle öneri ve otomatik düzeltme kalitesini ölçer: İngilizce QWERTY'de (çoğu zaman ç ğ ı ö ş ü
// olmadan) yazılan Türkçe, yazım hataları, yarım kelimeler ve araya giren İngilizce kelimeler. Sayıları yazdırır;
// ayar kırılgan olmasın diye yalnızca alt sınırları doğrular, böylece gerileme yine yakalanır.
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.Suggestion
import com.shurai.rubyboard.core.model.TurkishLayout
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass
import org.junit.Test

class SuggestionQualityEvalTest {

    private enum class Kind { FOLD, TYPO, SUFFIX, EN_TYPO, PARTIAL, KEEP_TR, KEEP_EN }

    /** [expected] null means "keep what was typed". / null: yazılan kalsın. */
    private class Case(val kind: Kind, val typed: String, val expected: String, val prev: String? = null)

    private class Mode(
        val name: String,
        val suggest: (String, String?) -> List<Suggestion>,
        val autoCorrect: (String, String?) -> String?,
    )

    private class Score {
        var n = 0
        var top1 = 0
        var top3 = 0
        /** Cases where a correction was expected. / Düzeltme beklenen durumlar. */
        var fixN = 0
        var fixRight = 0
        var fixWrong = 0
        /** Cases where the typed word is already right. / Yazılanın zaten doğru olduğu durumlar. */
        var keepN = 0
        var keepBroken = 0

        fun add(o: Score) {
            n += o.n; top1 += o.top1; top3 += o.top3
            fixN += o.fixN; fixRight += o.fixRight; fixWrong += o.fixWrong
            keepN += o.keepN; keepBroken += o.keepBroken
        }

        private fun pct(a: Int, b: Int) = if (b == 0) "   -  " else "%5.1f%%".format(100.0 * a / b)

        fun line(label: String) = "%-9s n=%3d top1=%s top3=%s ac-fix=%s ac-wrong=%s false-ac=%s (%d/%d)".format(
            label, n, pct(top1, n), pct(top3, n), pct(fixRight, fixN), pct(fixWrong, fixN),
            pct(keepBroken, keepN), keepBroken, keepN,
        )
    }

    private fun evaluate(mode: Mode, verbose: Boolean): Score {
        val total = Score()
        val failures = ArrayList<String>()
        println("== ${mode.name} ==")
        for (kind in Kind.entries) {
            val s = Score()
            for (c in CASES.filter { it.kind == kind }) {
                val sug = mode.suggest(c.typed, c.prev).map { it.text.lowercase() }
                val firstReal = mode.suggest(c.typed, c.prev).firstOrNull { !it.isVerbatim }?.text?.lowercase()
                val keep = kind == Kind.KEEP_TR || kind == Kind.KEEP_EN
                val want = c.expected
                s.n++
                val ok1 = (if (keep) sug.firstOrNull() else firstReal) == want
                if (ok1) s.top1++
                if (want in sug.take(3)) s.top3++
                if (kind != Kind.PARTIAL) {
                    val ac = mode.autoCorrect(c.typed, c.prev)?.lowercase()
                    // A suffix form typed correctly is a "keep" case for autocorrect. / Doğru yazılmış ekli biçim "kalsın" sayılır.
                    if (keep || want == c.typed) {
                        s.keepN++
                        if (ac != null && ac != c.typed) {
                            s.keepBroken++
                            failures += "FALSE-AC $kind ${c.typed} → $ac"
                        }
                    } else {
                        s.fixN++
                        when (ac) {
                            want -> s.fixRight++
                            null -> failures += "NO-AC    $kind ${c.typed} (want $want) sug=$sug"
                            else -> { s.fixWrong++; failures += "WRONG-AC $kind ${c.typed} → $ac (want $want)" }
                        }
                    }
                }
                if (!ok1 && !keep) failures += "TOP1     $kind ${c.typed} → $sug (want $want)"
                if (!ok1 && keep) failures += "TOP1     $kind ${c.typed} → $sug"
            }
            println(s.line(kind.name))
            total.add(s)
        }
        println(total.line("TOTAL"))
        if (verbose) failures.forEach { println("  $it") }
        return total
    }

    @Test
    fun evaluateQuality() {
        assumeTrue("bundled dictionaries missing", loaded)
        println("corpus size: ${CASES.size}")
        dict.clearLearned()
        val single = evaluate(
            Mode(
                "single TR (EN QWERTY layout)",
                { p, prev -> dict.suggest(Language.TR, p, prev, 3) },
                { w, prev -> dict.autoCorrect(Language.TR, w, prev) },
            ),
            verbose = false,
        )
        val multi = evaluate(
            Mode(
                "multi TR+EN, primary TR (EN QWERTY layout)",
                { p, prev -> dict.suggestMulti(LANGS, Language.TR, p, prev, 3) },
                { w, prev -> dict.autoCorrectMulti(LANGS, Language.TR, w, prev) },
            ),
            verbose = true,
        )
        // Floors measured after tuning, with some slack. / Ayardan sonra ölçülen alt sınırlar, biraz paylı.
        assertTrue("multi top1", multi.top1 >= multi.n * 0.85)
        assertTrue("multi top3", multi.top3 >= multi.n * 0.93)
        assertTrue("multi false autocorrect", multi.keepBroken <= 1)
        assertTrue("multi wrong autocorrect", multi.fixWrong <= 3)
        assertTrue("single false autocorrect on Turkish", single.keepBroken <= 30)
    }

    companion object {
        private val LANGS = listOf(Language.TR, Language.EN)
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

        private fun pairs(kind: Kind, s: String) = s.trim().split(Regex("\\s+")).map {
            val (a, b) = it.split('>')
            Case(kind, a, b)
        }

        private fun keep(kind: Kind, s: String) = s.trim().split(Regex("\\s+")).map { Case(kind, it, it) }

        private val CASES: List<Case> = buildList {
            // Turkish typed without diacritics. / Şapkasız yazılan Türkçe.
            addAll(
                pairs(
                    Kind.FOLD,
                    """
                    gunaydin>günaydın cok>çok simdi>şimdi degil>değil nasilsin>nasılsın tesekkurler>teşekkürler
                    icin>için guzel>güzel bugun>bugün sey>şey cunku>çünkü boyle>böyle ogretmen>öğretmen
                    hayir>hayır ozur>özür oyle>öyle aksam>akşam nasil>nasıl gorusuruz>görüşürüz sevdigim>sevdiğim
                    cikis>çıkış ogrenci>öğrenci gidecegim>gideceğim yapacagim>yapacağım ozledim>özledim
                    nasilsiniz>nasılsınız tesekkur>teşekkür kardesim>kardeşim arkadasim>arkadaşım
                    calisiyorum>çalışıyorum konusalim>konuşalım yarin>yarın dun>dün simdilik>şimdilik
                    baslangic>başlangıç guzellik>güzellik dusunuyorum>düşünüyorum anladim>anladım kac>kaç
                    kirmizi>kırmızı cocuk>çocuk ucak>uçak agir>ağır sicak>sıcak soguk>soğuk ilginc>ilginç hic>hiç
                    acik>açık kapali>kapalı dogru>doğru yanlis>yanlış buyuk>büyük kucuk>küçük cikti>çıktı
                    sagol>sağol insallah>inşallah hosgeldin>hoşgeldin lutfen>lütfen tamamdir>tamamdır
                    cikiyorum>çıkıyorum uzgunum>üzgünüm goruyorum>görüyorum yasam>yaşam toplanti>toplantı
                    universite>üniversite gorusme>görüşme ogle>öğle kis>kış kiz>kız agac>ağaç calis>çalış
                    """,
                ),
            )
            // Typos on the 10-column QWERTY: neighbour key, transposition, missing or doubled letter.
            // 10 sütunlu QWERTY'de hatalar: komşu tuş, yer değiştirme, eksik ya da çift harf.
            addAll(
                pairs(
                    Kind.TYPO,
                    """
                    merhana>merhaba nerhaba>merhaba tamsm>tamam evrt>evet selan>selam gelyorum>geliyorum
                    tammam>tamam neredw>nerede bilmiyroum>bilmiyorum nasilsn>nasılsın tesekurler>teşekkürler
                    kardesm>kardeşim merhabaa>merhaba geliyorm>geliyorum gidiyroum>gidiyorum biliyorm>biliyorum
                    istiyroum>istiyorum tmam>tamam evett>evet sonar>sonra yarim>yarın telefin>telefon kahvr>kahve
                    gecw>gece sabsh>sabah arkdasim>arkadaşım lutfrn>lütfen hayit>hayır
                    """,
                ),
            )
            // Turkish suffix forms. / Türkçe ekli biçimler.
            addAll(
                pairs(
                    Kind.SUFFIX,
                    """
                    yapiyorum>yapıyorum gidiyorsun>gidiyorsun gelecegim>geleceğim okulda>okulda evden>evden
                    arabamla>arabamla gelmisti>gelmişti kitaplarimi>kitaplarımı evlerimiz>evlerimiz
                    gorustuk>görüştük sevdigimiz>sevdiğimiz konusmak>konuşmak calismak>çalışmak
                    ogrencilerin>öğrencilerin dusundum>düşündüm cikariyorum>çıkarıyorum yapamadim>yapamadım
                    gelemiyorum>gelemiyorum ozledim>özledim gormedim>görmedim
                    """,
                ),
            )
            // English typos while Turkish is the active language. / Türkçe etkinken İngilizce yazım hataları.
            addAll(
                pairs(
                    Kind.EN_TYPO,
                    """
                    thnaks>thanks meetign>meeting weekedn>weekend becuase>because plese>please tomorow>tomorrow
                    realy>really definately>definitely tommorow>tomorrow beacuse>because helo>hello
                    """,
                ),
            )
            // Partial words: the intended word must be in the top 3. / Yarım kelimeler: hedef ilk 3'te olmalı.
            addAll(
                pairs(
                    Kind.PARTIAL,
                    """
                    merh>merhaba gunay>günaydın simd>şimdi tama>tamam lutf>lütfen gorusu>görüşürüz hosg>hoşgeldin
                    arkada>arkadaş ogretm>öğretmen kahv>kahve telef>telefon bilgis>bilgisayar meeti>meeting
                    weeke>weekend tomor>tomorrow beca>because toplant>toplantı universi>üniversite tesekkurl>teşekkürler
                    nasils>nasılsın cunk>çünkü bugu>bugün degi>değil
                    """,
                ),
            )
            // Correct Turkish words, including ASCII forms that are words themselves.
            // Doğru Türkçe kelimeler; kendisi de kelime olan ASCII biçimler dahil.
            addAll(
                keep(
                    Kind.KEEP_TR,
                    """
                    ben sen bu su ve ama gibi isim musun misin bas yas kus oldu sonra tamam evet merhaba selam var
                    yok kim gel git iyi uzun ucuz kar yasa gun okul ev araba kitap masa kalem para zaman insan
                    hayat dünya gece sabah kahve telefon geliyorum gidiyorum biliyorum istiyorum seni sevgi
                    çok şimdi değil güzel için bugün
                    """,
                ),
            )
            // English words typed while Turkish is active: keep them. / Türkçe etkinken yazılan İngilizce: kalsın.
            addAll(
                keep(
                    Kind.KEEP_EN,
                    """
                    okay thanks meeting weekend tomorrow actually maybe sorry please today schedule deadline
                    awesome really because office project email call later check update team feedback laptop
                    coffee lunch dinner movie cool nice yes hello love what why how where when good morning night
                    party birthday happy sure fine great thank you the and is it ok lol work home online download
                    """,
                ),
            )
        }
    }
}
