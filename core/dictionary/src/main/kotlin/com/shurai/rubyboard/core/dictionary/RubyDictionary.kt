// The on-device dictionary engine: suggestions, typo correction, next-word prediction, glide decoding, learning.
// Cihazdaki sözlük motoru: öneri, yazım düzeltme, sonraki kelime tahmini, kaydırma çözümü, öğrenme.
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.GlidePoint
import com.shurai.rubyboard.core.model.KeyCenter
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.LearnedData
import com.shurai.rubyboard.core.model.Suggestion
import com.shurai.rubyboard.core.model.SuggestionEngine
import com.shurai.rubyboard.core.model.TurkishLayout
import java.io.InputStream
import kotlin.math.ln

/**
 * Pure Kotlin, no Android types, no network. Every public method takes the same lock, because the trie search and
 * the glide decoder reuse scratch buffers; the IME calls it from one background dispatcher so the lock is uncontended.
 *
 * Learned data conventions (LearnedData):
 * - words[lang][word] = how often the user committed it; **-1 means "forgotten"**: hidden from suggestions,
 *   glide and next-word prediction even if it is a dictionary word, until the user commits it again.
 * - pairs[lang]["prev word"] = bigram count.
 * - userWords = personal dictionary, always valid, never autocorrected away.
 *
 * Saf Kotlin, Android türü yok, ağ yok. Trie araması ve kaydırma çözücüsü tampon paylaştığı için her açık
 * yöntem aynı kilidi alır; IME tek arka plan dağıtıcısından çağırdığından kilit çekişmesizdir.
 * Öğrenilen veri kuralları: words içinde **-1 "unutuldu"** demektir (sözlük kelimesi olsa bile gizlenir, yeniden
 * yazılıp girilene kadar); pairs "önceki kelime" ikili sayısı; userWords kişisel sözlük, hep geçerli.
 */
class RubyDictionary : SuggestionEngine {
    private val lock = Any()
    private val dicts = HashMap<Language, Loaded>()
    private val learned = HashMap<Language, LearnedStore>()
    private val blocklists = HashMap<Language, Blocklist>()
    private val glide = GlideDecoder()
    private var blockOffensive = true
    private var turkishLayout = TurkishLayout.Q
    private val prefixOut = FloatArray(1)

    private class Loaded(val list: WordList) {
        val sink = CandidateSink(list.size)
        val nextChar = NextCharIndex(list)
        /** ln(total corpus count): turns log counts into log probabilities comparable across languages. */
        val logTotal = ln(list.counts.sumOf { it.toDouble() } + 1.0).toFloat()
    }

    private val charMass = CharMass()

    /**
     * One scored candidate. [foldMatch]: the word equals the typed text up to diacritics and apostrophes
     * ("cok" → "çok", "istanbulda" → "istanbul'da"), the commonest "error" when typing Turkish on an English layout.
     * Puanlı aday. [foldMatch]: kelime yazılanla şapka ve kesme dışında aynı; İngilizce düzende Türkçe yazarken en sık "hata".
     */
    private class Cand(
        val word: String,
        val score: Float,
        val full: Boolean,
        val fullCost: Float,
        val lang: Language,
        val foldMatch: Boolean,
    ) {
        fun withScore(s: Float) = Cand(word, s, full, fullCost, lang, foldMatch)
    }

    /**
     * The typed text as seen by one language (lowercasing differs: TR "I" → "ı"), with that language's score offset.
     * Yazılanın bir dildeki hali (küçültme farklı: TR "I" → "ı") ve o dilin puan kaydırması.
     */
    private class Lane(val lang: Language, val d: Loaded, val typed: String, val prev: String?, val offset: Float) {
        val foldKey: String = TextRules.foldKey(typed)
    }

    // ---- Configuration / Yapılandırma ----

    /** Hide offensive words from suggestions, glide and predictions (default on). / Saldırgan kelimeleri gizle. */
    fun setBlockOffensive(enabled: Boolean) = synchronized(lock) { blockOffensive = enabled }

    /** Turkish key arrangement, for neighbour-key typo costs. / Komşu tuş maliyetleri için Türkçe diziliş. */
    fun setTurkishLayout(layout: TurkishLayout) = synchronized(lock) { turkishLayout = layout }

    /** Loads assets/dict/<tag>_block.txt. / assets/dict/<etiket>_block.txt dosyasını yükler. */
    fun loadBlocklist(language: Language, input: InputStream) {
        val b = Blocklist.read(language, input)
        synchronized(lock) { blocklists[language] = b }
    }

    /** Dictionary, personal or (2+ times) learned word, and not forgotten. / Bilinen kelime mi. */
    fun isKnownWord(language: Language, word: String): Boolean = synchronized(lock) {
        val w = TextRules.normalizeWord(word, language) ?: return false
        isKnown(language, w, minLearned = LearnedStore.VALID_AFTER)
    }

    fun addUserWord(language: Language, word: String): Unit = synchronized(lock) {
        val w = TextRules.normalizeWord(word, language) ?: return
        val s = store(language)
        s.userWords += w
        if (s.isForgotten(w)) s.words.remove(w)
    }

    fun removeUserWord(language: Language, word: String): Unit = synchronized(lock) {
        val w = TextRules.normalizeWord(word, language) ?: return
        store(language).userWords.remove(w)
    }

    // ---- SuggestionEngine ----

    override fun load(language: Language, frequencyList: InputStream) {
        // Build outside the lock: ~100-300 ms, and suggestions for the other language keep working meanwhile.
        // Kilit dışında kur: ~100-300 ms; bu sırada öbür dilin önerileri çalışmaya devam eder.
        val list = WordList.read(language, frequencyList)
        synchronized(lock) { dicts[language] = Loaded(list) }
    }

    override fun isLoaded(language: Language): Boolean = synchronized(lock) { dicts.containsKey(language) }

    override fun suggest(language: Language, prefix: String, previousWord: String?, limit: Int): List<Suggestion> =
        suggestMulti(listOf(language), language, prefix, previousWord, limit)

    /**
     * Gboard-style multilingual suggestions. Each language ranks the typed text in its own dictionary; scores are
     * turned into log probabilities (minus ln of the corpus total) so a 700M-word English list does not drown a
     * 200M-word Turkish one, and [primary] gets a mild prior. A word that is exact in any language stays as typed.
     * With one language this is exactly the single-language engine.
     * Gboard tarzı çok dilli öneri. Her dil yazılanı kendi sözlüğünde sıralar; puanlar log olasılığa çevrilir (derlem
     * toplamının ln'i çıkarılır), böylece 700 milyonluk İngilizce liste 200 milyonluk Türkçeyi boğmaz; [primary] hafif
     * önsel alır. Herhangi bir dilde tam olan kelime yazıldığı gibi kalır. Tek dilde tek dilli motorun aynısıdır.
     */
    override fun suggestMulti(
        languages: List<Language>,
        primary: Language,
        prefix: String,
        previousWord: String?,
        limit: Int,
    ): List<Suggestion> = synchronized(lock) {
        if (limit <= 0) return emptyList()
        if (prefix.isEmpty()) {
            val lang = laneOrder(languages, primary).firstOrNull { dicts.containsKey(it) } ?: return emptyList()
            val prev = previousWord?.let { TextRules.normalizeWord(it, lang) }
            return predictNext(lang, dicts.getValue(lang), prev, limit)
        }
        val lanes = lanes(languages, primary, prefix, previousWord)
        if (lanes.isEmpty()) return emptyList()
        val casing = TextRules.casingOf(prefix)
        fun show(w: String, lang: Language) = TextRules.applyCasing(TextRules.display(w, lang), casing, lang)
        val a = analyse(lanes, primary)
        val cands = a.cands
        val out = ArrayList<Suggestion>(limit)

        val typedLane = a.typedLane
        if (typedLane != null) {
            // A rare known word (often a corpus typo) yields to a far likelier near-identical word, without autocorrect.
            // Nadir bilinen kelime (çoğu derlem hatası) çok daha olası benzerine yer verir; otomatik düzeltme olmadan.
            // Same for a completion that context makes far likelier ("ka" after "sade" → "kahve").
            // Bağlamın çok daha olası kıldığı tamamlama için de aynısı ("sade"den sonra "ka" → "kahve").
            // The rival must come from the typed word's language or the primary one: a valid Turkish word should not
            // be upstaged by a frequent English near-miss ("kus" → "just").
            // Rakip, yazılan kelimenin dilinden ya da birincil dilden olmalı: geçerli Türkçe kelimenin önüne sık bir
            // İngilizce benzeri geçmesin ("kus" → "just").
            val rival = cands.firstOrNull {
                !a.isTyped(it.word) && (!it.full || it.fullCost <= 0.6f) && it.score > a.typedScore + RARE_MARGIN &&
                    (it.lang == typedLane.lang || it.lang == primary)
            }
            if (rival != null && !a.learnedOrUser) out += Suggestion(show(rival.word, rival.lang))
            val typed = typedLane.typed
            val shown = show(typed, typedLane.lang)
            out += Suggestion(
                shown,
                isAutoCorrect = shown != prefix && typedLane.lang == Language.EN && primary == Language.EN &&
                    typed.startsWith("i"),
            )
            for (c in cands) {
                if (out.size >= limit) break
                if (a.isTyped(c.word) || c === rival) continue
                out += Suggestion(show(c.word, c.lang))
            }
            return out.take(limit).distinctBy { it.text }
        }

        if (cands.isEmpty()) return emptyList()
        val top = cands[0]
        out += Suggestion(show(top.word, top.lang), isAutoCorrect = isConfident(prefix.length, cands))
        out += Suggestion(prefix, isVerbatim = true)
        for (i in 1 until cands.size) {
            if (out.size >= limit) break
            out += Suggestion(show(cands[i].word, cands[i].lang))
        }
        return out.take(limit).distinctBy { it.text }
    }

    override fun autoCorrect(language: Language, word: String, previousWord: String?): String? =
        autoCorrectMulti(listOf(language), language, word, previousWord)

    /**
     * Correction on space. A word valid in any of [languages] is kept, unless it is a rare ASCII spelling whose
     * diacritic form is overwhelmingly more common ("boyle" → "böyle"), and never for personal/learned words.
     * Boşlukta düzeltme. [languages]'ten birinde geçerli kelime korunur; yalnızca şapkalı biçimi ezici biçimde daha
     * yaygın olan nadir ASCII yazım ("boyle" → "böyle") düzeltilir, kişisel/öğrenilmiş kelimeler asla.
     */
    override fun autoCorrectMulti(
        languages: List<Language>,
        primary: Language,
        word: String,
        previousWord: String?,
    ): String? = synchronized(lock) {
        if (word.isEmpty() || word.length > TextRules.MAX_WORD) return null
        for (c in word) if (!TextRules.isWordChar(TextRules.normalizeApostrophe(c))) return null // digits, URLs, e-mail
        val casing = TextRules.casingOf(word)
        // ALL-CAPS words are usually acronyms; mixed case inside ("iPhone") is deliberate.
        // TAMAMI BÜYÜK kelimeler çoğu kısaltma; ortada büyük harf ("iPhone") bilinçli.
        if (casing == Casing.UPPER) return null
        if (word.drop(1).any { it.isUpperCase() }) return null
        val lanes = lanes(languages, primary, word, previousWord)
        if (lanes.isEmpty()) return null
        val first = lanes[0]
        if (first.lang == Language.EN && first.typed == "i") {
            return TextRules.applyCasing("I", casing, Language.EN).takeIf { it != word }
        }
        if (first.typed.length < 2) return null
        // Cheap path: known in some language and no diacritic variant could beat it. / Ucuz yol: bilinen ve şapkalı rakip olamaz.
        val knownLane = lanes.firstOrNull { isKnown(it.lang, it.typed, minLearned = 1) }
        if (knownLane != null && (lanes.none { mayHaveFoldVariant(it) } || learnedOrUser(knownLane))) {
            return keepKnown(knownLane, casing, word)
        }
        val a = analyse(lanes, primary)
        a.typedLane?.let { return keepKnown(it, casing, word) }
        if (a.cands.isEmpty() || !isConfident(first.typed.length, a.cands)) return null
        val top = a.cands[0]
        return TextRules.applyCasing(TextRules.display(top.word, top.lang), casing, top.lang)
    }

    private fun keepKnown(lane: Lane, casing: Casing, word: String): String? {
        val shown = TextRules.applyCasing(TextRules.display(lane.typed, lane.lang), casing, lane.lang)
        return if (shown != word) shown else null
    }

    private fun learnedOrUser(lane: Lane): Boolean =
        learned[lane.lang]?.let { it.count(lane.typed) > 0 || lane.typed in it.userWords } == true

    /** Only diacritic-bearing languages have fold variants. / Yalnız şapkalı harfli dillerde katlama rakibi olur. */
    private fun mayHaveFoldVariant(lane: Lane): Boolean =
        lane.lang == Language.TR && lane.typed.any { it == 'c' || it == 'g' || it == 'i' || it == 'o' || it == 's' || it == 'u' }

    private class Analysis(
        val cands: List<Cand>,
        /** Lane where the typed text is a valid word, or null when it should be corrected. / Geçerliyse dil şeridi. */
        val typedLane: Lane?,
        val typedScore: Float,
        val learnedOrUser: Boolean,
        private val typedWords: List<String>,
    ) {
        fun isTyped(w: String) = w in typedWords
    }

    /**
     * Ranks all lanes and decides whether the typed text counts as a valid word. A known word loses that status only
     * when an exact diacritic/apostrophe variant is [FOLD_DOMINANCE] log points likelier: the ASCII spelling is then
     * a corpus artefact of people typing without Turkish keys. When the typed text is not valid, exact fold matches
     * get [FOLD_BONUS], because on an English layout a missing diacritic is far likelier than any other typo.
     * Tüm şeritleri sıralar ve yazılanın geçerli kelime sayılıp sayılmayacağına karar verir. Bilinen kelime bu durumunu
     * yalnızca şapka/kesme farkıyla aynı bir biçim [FOLD_DOMINANCE] log puan daha olasıysa kaybeder: ASCII yazım o zaman
     * Türkçe tuşsuz yazanların derlemdeki izidir. Yazılan geçerli değilse tam katlama eşleşmeleri [FOLD_BONUS] alır;
     * İngilizce düzende eksik şapka başka her hatadan çok daha olasıdır.
     */
    private fun analyse(lanes: List<Lane>, primary: Language): Analysis {
        val costs = layoutCosts(primary)
        val all = ArrayList<Cand>()
        for (lane in lanes) rank(lane, costs, all)
        all.sortByDescending { it.score }
        val seen = HashSet<String>()
        var cands: List<Cand> = all.filter { seen.add(it.word) }
        val typedWords = lanes.map { it.typed }
        var typedLane = lanes.firstOrNull { isKnown(it.lang, it.typed, minLearned = 1) }
        var typedScore = Float.NEGATIVE_INFINITY
        val lou = lanes.any { learnedOrUser(it) }
        if (typedLane != null) {
            typedScore = cands.firstOrNull { it.word in typedWords }?.score ?: Float.NEGATIVE_INFINITY
            if (!lou) {
                val v = cands.firstOrNull { it.foldMatch && it.word !in typedWords }
                if (v != null && v.score - typedScore >= FOLD_DOMINANCE) typedLane = null
            }
        }
        if (typedLane == null) {
            var any = false
            for (c in cands) if (c.foldMatch && c.word !in typedWords) { any = true; break }
            if (any) {
                cands = cands.map { if (it.foldMatch && it.word !in typedWords) it.withScore(it.score + FOLD_BONUS) else it }
                    .sortedByDescending { it.score }
            }
        }
        return Analysis(cands, typedLane, typedScore, lou, typedWords)
    }

    /** [primary] first, then the others, without duplicates. / Önce [primary], sonra ötekiler, tekrarsız. */
    private fun laneOrder(languages: List<Language>, primary: Language): List<Language> {
        if (languages.size == 1 && languages[0] == primary) return languages
        val out = ArrayList<Language>(languages.size + 1)
        out += primary
        for (l in languages) if (l !in out) out += l
        return out
    }

    private fun lanes(languages: List<Language>, primary: Language, raw: String, previousWord: String?): List<Lane> {
        val order = laneOrder(languages, primary)
        val multi = order.count { dicts.containsKey(it) } > 1
        val out = ArrayList<Lane>(order.size)
        for (l in order) {
            val d = dicts[l] ?: continue
            val typed = cleanTyped(raw, l) ?: continue
            val prev = previousWord?.let { TextRules.normalizeWord(it, l) }
            val prior = if (multi && l == primary) PRIMARY_PRIOR else 0f
            out += Lane(l, d, typed, prev, prior - d.logTotal)
        }
        return out
    }


    override fun decodeGlide(
        language: Language,
        path: List<GlidePoint>,
        keys: List<KeyCenter>,
        previousWord: String?,
        limit: Int,
    ): List<String> = synchronized(lock) {
        val d = dicts[language] ?: return emptyList()
        val prev = previousWord?.let { TextRules.normalizeWord(it, language) }
        val s = store(language)
        val extra = extraWords(language, d)
        val result = glide.decode(d.list, extra, path, keys, language, { w, idx ->
            if (!allowed(language, w)) null
            else GLIDE_FREQ_W * baseLogFreq(d, w, idx) + contextBoost(s, w, prev)
        }, limit)
        result.map { TextRules.display(it.word, language) }
    }

    /**
     * Next-letter distribution: damped dictionary mass (count^0.6, so frequent words lead without drowning the rest),
     * plus the user's learned and personal words, plus a share for learned successors of [previousWord]. Forgotten
     * and (when enabled) blocklisted words carry no mass. Empty map when nothing extends the prefix or it holds
     * digits/symbols, so the keyboard simply falls back to plain hit areas.
     * Sonraki harf dağılımı: sönümlü sözlük kütlesi (sayı^0,6; sık kelimeler öne geçer ama ötekileri boğmaz), artı
     * kullanıcının öğrenilmiş ve kişisel kelimeleri, artı [previousWord]'ün öğrenilmiş ardıllarına bir pay. Unutulan ve
     * (açıksa) engelli kelimelerin kütlesi yok. Öneki uzatan bir şey yoksa ya da rakam/simge varsa boş harita;
     * klavye o zaman düz dokunma alanlarına döner.
     */
    override fun nextCharProbabilities(language: Language, prefix: String, previousWord: String?): Map<Char, Float> =
        synchronized(lock) {
            val d = dicts[language] ?: return emptyMap()
            if (prefix.length >= TextRules.MAX_WORD) return emptyMap()
            val p = TextRules.lower(prefix, language)
            for (c in p) if (!TextRules.isWordChar(c)) return emptyMap()
            val len = p.length
            val acc = charMass
            acc.clear()
            val blocklist = if (blockOffensive) blocklists[language] else null
            val nc = d.nextChar
            nc.accumulate(p, blocklist, acc)
            val s = learned[language]
            if (s != null) {
                // Forgotten dictionary words lose their mass. / Unutulan sözlük kelimeleri kütlesini kaybeder.
                for ((w, c) in s.words) {
                    if (w.length <= len || !w.startsWith(p) || !w[len].isLetter()) continue
                    if (c == LearnedStore.FORGOTTEN) {
                        if (w in s.userWords || blocklist?.isBlocked(w) == true) continue
                        val idx = d.list.indexOf(w)
                        if (idx >= 0) acc.add(w[len], -nc.weightOf(idx))
                    } else if (c > 0 && allowed(language, w)) {
                        acc.add(w[len], NextCharIndex.damp(nc.learnedRefCount * c))
                    }
                }
                for (w in s.userWords) {
                    if (w.length <= len || !w.startsWith(p) || !w[len].isLetter() || s.count(w) > 0) continue
                    acc.add(w[len], NextCharIndex.damp(nc.learnedRefCount))
                }
            }
            var total = positiveTotal(acc)
            if (total <= 0.0) return emptyMap()

            // Bigram: successors of the previous word get a share of the total that grows with evidence.
            // İkili: önceki kelimenin ardılları, kanıtla büyüyen bir toplam payı alır.
            val prev = previousWord?.let { TextRules.normalizeWord(it, language) }
            val succ = if (prev != null && s != null) s.next[prev] else null
            if (succ != null) {
                var pairTotal = 0
                for ((w, c) in succ) {
                    if (c > 0 && w.length > len && w.startsWith(p) && w[len].isLetter() && allowed(language, w)) pairTotal += c
                }
                if (pairTotal > 0) {
                    val share = minOf(PAIR_SHARE_MAX, PAIR_SHARE_PER_LN * ln(1.0 + pairTotal))
                    // Mass so that the bigram part ends up as [share] of the new total. / İkili kısım yeni toplamın [share] payı olsun.
                    val bigramMass = total * share / (1.0 - share)
                    for ((w, c) in succ) {
                        if (c > 0 && w.length > len && w.startsWith(p) && w[len].isLetter() && allowed(language, w)) {
                            acc.add(w[len], bigramMass * c / pairTotal)
                        }
                    }
                    total = positiveTotal(acc)
                }
            }

            // Normalise, drop crumbs, keep the top 12, renormalise. / Normalleştir, kırıntıları at, ilk 12, yeniden normalleştir.
            val idx = (0 until acc.size).filter { acc.mass[it] / total >= MIN_CHAR_P }
                .sortedByDescending { acc.mass[it] }.take(MAX_CHARS)
            if (idx.isEmpty()) return emptyMap()
            var kept = 0.0
            for (i in idx) kept += acc.mass[i]
            val out = LinkedHashMap<Char, Float>(idx.size * 2)
            for (i in idx) out[acc.chars[i]] = (acc.mass[i] / kept).toFloat()
            out
        }

    private fun positiveTotal(acc: CharMass): Double {
        var t = 0.0
        for (i in 0 until acc.size) {
            if (acc.mass[i] < 0.0) acc.mass[i] = 0.0 // float noise after subtracting forgotten words
            t += acc.mass[i]
        }
        return t
    }

    override fun learn(language: Language, word: String, previousWord: String?): Unit = synchronized(lock) {
        val w = TextRules.normalizeWord(word, language) ?: return
        if (w.any { it.isDigit() }) return
        val prev = previousWord?.let { TextRules.normalizeWord(it, language) }
        store(language).learn(w, prev)
    }

    override fun forget(language: Language, word: String): Unit = synchronized(lock) {
        val w = TextRules.normalizeWord(word, language) ?: return
        store(language).forget(w)
    }

    override fun learnedSnapshot(): LearnedData = synchronized(lock) {
        LearnedData(
            words = learned.entries.associate { (l, s) -> l.tag to HashMap(s.words) },
            pairs = learned.entries.associate { (l, s) -> l.tag to s.pairsFlat() },
            userWords = learned.entries.associate { (l, s) -> l.tag to HashSet(s.userWords) },
        )
    }

    override fun restoreLearned(data: LearnedData) = synchronized(lock) {
        learned.clear()
        for (lang in Language.entries) {
            val s = LearnedStore()
            data.words[lang.tag]?.forEach { (w, c) ->
                val n = TextRules.normalizeWord(w, lang) ?: return@forEach
                if (c > 0 || c == LearnedStore.FORGOTTEN) s.words[n] = c
            }
            data.pairs[lang.tag]?.forEach { (k, c) -> s.putPair(k, c) }
            data.userWords[lang.tag]?.forEach { w -> TextRules.normalizeWord(w, lang)?.let { s.userWords += it } }
            if (s.words.isNotEmpty() || s.next.isNotEmpty() || s.userWords.isNotEmpty()) learned[lang] = s
        }
    }

    override fun clearLearned() = synchronized(lock) { learned.clear() }

    // ---- Internals / İç işler ----

    private fun store(language: Language) = learned.getOrPut(language) { LearnedStore() }

    /**
     * Neighbour-key costs follow the physical layout under the fingers, which is the primary language's: English words
     * typed while Turkish-Q is shown still slip to Turkish-Q neighbours. EN_Q (Turkish on the 10-column English QWERTY)
     * and any future layout use plain QWERTY; diacritics there come from long-press, so missing them is a fold, not a slip.
     * Komşu tuş maliyetleri parmak altındaki fiziksel dizilişi, yani birincil dilinkini izler: Türkçe-Q açıkken yazılan
     * İngilizce de Türkçe-Q komşularına kayar. EN_Q (10 sütunlu İngilizce QWERTY'de Türkçe) ve gelecekteki dizilişler
     * düz QWERTY kullanır; orada şapkalı harf uzun basmayla gelir, eksik olması kayma değil katlamadır.
     */
    private fun layoutCosts(primary: Language): EditCosts = when (primary) {
        Language.EN -> EN_COSTS
        else -> when (turkishLayout) {
            TurkishLayout.Q -> TR_Q_COSTS
            TurkishLayout.F -> TR_F_COSTS
            else -> EN_COSTS
        }
    }

    /** Lowercased typed text, or null when it should not be corrected/completed. / Küçültülmüş yazılan ya da null. */
    private fun cleanTyped(raw: String, language: Language): String? {
        // On the English QWERTY the I key is the dotted i; ı comes from long-press. So a typed capital I means İ there,
        // not the Turkish-locale ı ("Istanbul" → "İstanbul").
        // İngilizce QWERTY'de I tuşu noktalı i'dir; ı uzun basmayla gelir. Orada büyük I, Türkçe yerel ayardaki ı değil
        // İ demektir ("Istanbul" → "İstanbul").
        val src = if (language == Language.TR && turkishLayout == TurkishLayout.EN_Q) raw.replace('I', 'İ') else raw
        val t = TextRules.lower(src, language)
        if (t.isEmpty() || t.length > TextRules.MAX_WORD) return null
        for (c in t) if (!TextRules.isWordChar(c)) return null
        // Turkish apostrophe separates a proper noun from its suffix ("Ankara'da"): keep it as typed.
        // Türkçede kesme özel adı ekinden ayırır ("Ankara'da"): yazıldığı gibi kalır.
        if (language == Language.TR && t.contains('\'')) return null
        return t
    }

    private fun isKnown(language: Language, w: String, minLearned: Int): Boolean {
        val s = learned[language]
        if (s != null) {
            if (w in s.userWords) return true
            if (s.isForgotten(w)) return false
            if (s.count(w) >= minLearned) return true
        }
        return (dicts[language]?.list?.indexOf(w) ?: -1) >= 0
    }

    private fun allowed(language: Language, w: String): Boolean {
        val s = learned[language]
        if (s != null) {
            if (w in s.userWords) return true
            if (s.isForgotten(w)) return false
        }
        if (blockOffensive && blocklists[language]?.isBlocked(w) == true) return false
        return true
    }

    /** Learned-only and personal words that the static trie does not contain. / Trie'de olmayan öğrenilmiş/kişisel kelimeler. */
    private fun extraWords(language: Language, d: Loaded): List<String> {
        val s = learned[language] ?: return emptyList()
        val out = ArrayList<String>()
        for (w in s.userWords) if (d.list.indexOf(w) < 0) out += w
        for ((w, c) in s.words) if (c >= LearnedStore.VALID_AFTER && d.list.indexOf(w) < 0 && w !in s.userWords) out += w
        return out
    }

    /**
     * Words the trie's top-K completion lists may miss: personal and learned-only words, plus dictionary words the
     * user has typed (same first letter, ignoring diacritics) and the learned successors of [prev].
     * Trie'nin ilk-K tamamlama listelerinin kaçırabileceği kelimeler: kişisel ve yalnız öğrenilmiş kelimeler, ayrıca
     * kullanıcının yazdığı sözlük kelimeleri (aynı ilk harf, şapkasız) ve [prev]'in öğrenilmiş ardılları.
     */
    private fun personalCandidates(language: Language, d: Loaded, first: Char, prev: String?): Collection<String> {
        val s = learned[language] ?: return emptyList()
        val out = LinkedHashSet<String>(extraWords(language, d))
        val f = TextRules.fold(first)
        for ((w, c) in s.words) if (c > 0 && TextRules.fold(w[0]) == f) out += w
        if (prev != null) s.next[prev]?.keys?.let { out += it }
        return out
    }

    private fun baseLogFreq(d: Loaded, w: String, idx: Int): Float = when {
        idx >= 0 -> d.list.logFreq[idx]
        else -> EXTRA_LOG_FREQ
    }

    private fun contextBoost(s: LearnedStore?, w: String, prev: String?): Float {
        if (s == null) return 0f
        var b = 0f
        val c = s.count(w)
        if (c > 0) b += LEARN_W * ln(1f + c)
        if (w in s.userWords) b += USER_W
        val p = s.pairCount(prev, w)
        if (p > 0) b += PAIR_W * ln(1f + p)
        return b
    }

    /**
     * Candidates for typed text, best first: trie search + learned words, scored as
     * log-frequency − edit cost − completion length + learning + bigram context.
     * Yazılan için adaylar, en iyi önce: trie araması + öğrenilenler; puan = log sıklık − düzeltme maliyeti −
     * tamamlama uzunluğu + öğrenme + ikili bağlam.
     */
    private fun rank(lane: Lane, costs: EditCosts, out: MutableList<Cand>) {
        val language = lane.lang
        val d = lane.d
        val prev = lane.prev
        val off = lane.offset
        val t = lane.typed.toCharArray()
        val n = t.size
        val maxCost = maxCost(n)
        val maxCompletion = minOf(maxCost, 1.0f)
        val sink = d.sink
        val list = d.list
        val s = learned[language]
        sink.completionPenalty = COMPLETION_COST
        sink.reset()
        list.search(t, n, costs, maxCost, maxCompletion, sink)
        for (i in 0 until sink.touchedCount) {
            val w = sink.touched[i]
            val word = list.words[w]
            if (!allowed(language, word)) continue
            val full = sink.full[w]
            var score = off + list.logFreq[w] - EDIT_W * sink.cost[w] + contextBoost(s, word, prev)
            if (!full) score -= completionLengthCost(word.length - n)
            val fc = sink.fullCost[w]
            out += Cand(word, score, full, fc, language, isFoldMatch(lane, word, full, fc))
        }
        for (word in personalCandidates(language, d, t[0], prev)) {
            val idx = list.indexOf(word)
            if (idx >= 0 && sink.cost[idx] != Float.MAX_VALUE) continue // already scored by the trie
            if (!allowed(language, word)) continue
            val fullCost = costs.distance(t, n, word, prefixOut)
            val prefixCost = prefixOut[0]
            val full = fullCost <= maxCost && fullCost <= prefixCost + COMPLETION_COST
            val cost = if (full) fullCost else prefixCost + COMPLETION_COST
            if (!full && prefixCost > maxCompletion) continue
            val base = if (idx >= 0) list.logFreq[idx] else EXTRA_LOG_FREQ
            var score = off + base - EDIT_W * cost + contextBoost(s, word, prev)
            if (!full) score -= completionLengthCost(word.length - n)
            val fc = if (fullCost <= maxCost) fullCost else Float.MAX_VALUE
            out += Cand(word, score, full, fc, language, isFoldMatch(lane, word, full, fc))
        }
    }

    /**
     * Each letter still to type costs a little, so among equally likely completions the shorter (fewer keystrokes
     * saved, but likelier to be meant) wins; capped so long frequent words are not buried.
     * Yazılacak her harf biraz maliyetlidir; eşit olası tamamlamalarda kısa olan kazanır; uzun sık kelimeler gömülmesin diye sınırlı.
     */
    private fun completionLengthCost(extra: Int): Float = LENGTH_W * extra.coerceIn(0, MAX_LENGTH_PENALTY_CHARS)

    private fun isFoldMatch(lane: Lane, word: String, full: Boolean, fullCost: Float): Boolean {
        if (!full || fullCost > FOLD_MATCH_MAX_COST || word == lane.typed) return false
        val k = lane.foldKey
        if (word.length < k.length || word.length > k.length + 1) return false
        return TextRules.foldKey(word) == k
    }

    /**
     * Autocorrect only when the best candidate is a whole-word match, close enough for the word length, and clearly
     * ahead of the runner-up. Wrong autocorrect is worse than none.
     * Yalnızca en iyi aday tam kelime eşleşmesiyse, uzunluğa göre yeterince yakınsa ve ikinciden açıkça öndeyse
     * otomatik düzelt. Yanlış düzeltme, hiç düzeltmemekten kötüdür.
     */
    private fun isConfident(typedLength: Int, cands: List<Cand>): Boolean {
        val top = cands.firstOrNull() ?: return false
        if (!top.full || top.fullCost > autoCorrectMax(typedLength)) return false
        val second = cands.getOrNull(1) ?: return true
        // A diacritic/apostrophe-only fix ("cok" → "çok") is safe even with a close runner-up, unless the runner-up is
        // another such variant ("isim"/"işim" style ambiguity).
        // Yalnız şapka/kesme düzeltmesi ("cok" → "çok") ikinci yakın olsa da güvenli; ikinci de böyle bir biçimse değil.
        if (top.foldMatch && !(second.foldMatch && top.score - second.score < CONFIDENCE_MARGIN)) return true
        return top.score - second.score >= CONFIDENCE_MARGIN
    }

    private fun predictNext(language: Language, d: Loaded, prev: String?, limit: Int): List<Suggestion> {
        val s = learned[language]
        val seen = HashSet<String>()
        val out = ArrayList<Suggestion>(limit)
        if (prev != null && s != null) {
            s.next[prev]?.entries?.sortedByDescending { it.value }?.forEach { (w, _) ->
                if (out.size < limit && allowed(language, w) && seen.add(w)) out += Suggestion(TextRules.display(w, language))
            }
        }
        // Fallback: the most frequent words, which are mostly function words that fit almost anywhere.
        // Yedek: en sık kelimeler; çoğu hemen her yere uyan işlev kelimeleri.
        for (idx in d.list.byFrequency) {
            if (out.size >= limit) break
            val w = d.list.words[idx]
            if (w == prev || w.length < 2 && !(language == Language.EN && w == "i")) continue
            if (allowed(language, w) && seen.add(w)) out += Suggestion(TextRules.display(w, language))
        }
        return out
    }

    private fun maxCost(n: Int): Float = when {
        n <= 1 -> 0.3f
        n == 2 -> 0.7f
        n == 3 -> 1.0f
        n == 4 -> 1.4f
        n <= 6 -> 1.8f
        else -> 2.2f
    }

    private fun autoCorrectMax(n: Int): Float = when {
        n <= 2 -> 0.31f
        n == 3 -> 0.75f
        n == 4 -> 1.0f
        n <= 6 -> 1.4f
        else -> 1.8f
    }

    private companion object {
        val TR_Q_COSTS = EditCosts(KeyProximity.TR_Q)
        val TR_F_COSTS = EditCosts(KeyProximity.TR_F)
        val EN_COSTS = EditCosts(KeyProximity.QWERTY)

        /** Log-frequency points per unit of edit cost. / Düzeltme maliyeti birimi başına log sıklık puanı. */
        const val EDIT_W = 4f
        const val COMPLETION_COST = 0.3f
        const val LENGTH_W = 0.08f
        const val LEARN_W = 1.5f
        const val USER_W = 2f
        const val PAIR_W = 2.5f
        /** Prior of a learned/personal word missing from the bundled list (≈ count 1000). / Listede olmayan öğrenilmiş kelime önseli. */
        const val EXTRA_LOG_FREQ = 7f
        const val CONFIDENCE_MARGIN = 0.8f
        /** Mild prior for the active language when blending. / Harmanlamada etkin dile hafif önsel. */
        const val PRIMARY_PRIOR = 0.7f
        /** Bonus for an exact diacritic/apostrophe variant of an unknown typed word. / Şapka/kesme biçimine ödül. */
        const val FOLD_BONUS = 1.5f
        /** A known ASCII word yields to its diacritic form when this much likelier (≈ e^3.5 = 33×). */
        const val FOLD_DOMINANCE = 3.5f
        const val FOLD_MATCH_MAX_COST = 0.9f
        const val MAX_LENGTH_PENALTY_CHARS = 8
        const val RARE_MARGIN = 3f
        const val GLIDE_FREQ_W = 0.5f
        const val MIN_CHAR_P = 0.01
        const val MAX_CHARS = 12
        const val PAIR_SHARE_MAX = 0.7
        const val PAIR_SHARE_PER_LN = 0.3
    }
}
