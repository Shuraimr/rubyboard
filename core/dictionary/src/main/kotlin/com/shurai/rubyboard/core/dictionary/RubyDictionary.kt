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
    }

    private val charMass = CharMass()

    private class Cand(val word: String, val score: Float, val full: Boolean, val fullCost: Float)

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
        synchronized(lock) {
            if (limit <= 0) return emptyList()
            val d = dicts[language] ?: return emptyList()
            val prev = previousWord?.let { TextRules.normalizeWord(it, language) }
            if (prefix.isEmpty()) return predictNext(language, d, prev, limit)
            val typed = cleanTyped(prefix, language) ?: return emptyList()
            val casing = TextRules.casingOf(prefix)
            val cands = rank(language, d, typed, prev)
            val known = isKnown(language, typed, minLearned = 1)
            val out = ArrayList<Suggestion>(limit)
            fun show(w: String) = TextRules.applyCasing(TextRules.display(w, language), casing, language)

            if (known) {
                val typedScore = cands.firstOrNull { it.word == typed }?.score ?: Float.NEGATIVE_INFINITY
                val learnedOrUser = store(language).let { it.count(typed) > 0 || typed in it.userWords }
                // A rare known word (often a corpus typo) yields to a far likelier near-identical word, without autocorrect.
                // Nadir bilinen kelime (çoğu derlem hatası) çok daha olası benzerine yer verir; otomatik düzeltme olmadan.
                // Same for a completion that context makes far likelier ("ka" after "sade" → "kahve").
                // Bağlamın çok daha olası kıldığı tamamlama için de aynısı ("sade"den sonra "ka" → "kahve").
                val rival = cands.firstOrNull {
                    it.word != typed && (!it.full || it.fullCost <= 0.6f) && it.score > typedScore + RARE_MARGIN
                }
                if (rival != null && !learnedOrUser) out += Suggestion(show(rival.word))
                val shown = show(typed)
                out += Suggestion(shown, isAutoCorrect = shown != prefix && language == Language.EN && typed.startsWith("i"))
                for (c in cands) {
                    if (out.size >= limit) break
                    if (c.word == typed || c === rival) continue
                    out += Suggestion(show(c.word))
                }
                return out.take(limit).distinctBy { it.text }
            }

            if (cands.isEmpty()) return emptyList()
            val top = cands[0]
            val confident = isConfident(typed, cands)
            out += Suggestion(show(top.word), isAutoCorrect = confident)
            out += Suggestion(prefix, isVerbatim = true)
            for (i in 1 until cands.size) {
                if (out.size >= limit) break
                out += Suggestion(show(cands[i].word))
            }
            return out.take(limit).distinctBy { it.text }
        }

    override fun autoCorrect(language: Language, word: String, previousWord: String?): String? = synchronized(lock) {
        val d = dicts[language] ?: return null
        if (word.isEmpty() || word.length > TextRules.MAX_WORD) return null
        for (c in word) if (!TextRules.isWordChar(TextRules.normalizeApostrophe(c))) return null // digits, URLs, e-mail
        val casing = TextRules.casingOf(word)
        // ALL-CAPS words are usually acronyms; mixed case inside ("iPhone") is deliberate.
        // TAMAMI BÜYÜK kelimeler çoğu kısaltma; ortada büyük harf ("iPhone") bilinçli.
        if (casing == Casing.UPPER) return null
        if (word.drop(1).any { it.isUpperCase() }) return null
        val typed = cleanTyped(word, language) ?: return null
        if (language == Language.EN && typed == "i") return TextRules.applyCasing("I", casing, language).takeIf { it != word }
        if (typed.length < 2) return null
        if (isKnown(language, typed, minLearned = 1)) {
            val shown = TextRules.applyCasing(TextRules.display(typed, language), casing, language)
            return if (shown != word) shown else null
        }
        val prev = previousWord?.let { TextRules.normalizeWord(it, language) }
        val cands = rank(language, d, typed, prev)
        if (cands.isEmpty() || !isConfident(typed, cands)) return null
        return TextRules.applyCasing(TextRules.display(cands[0].word, language), casing, language)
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

    private fun costs(language: Language) = when {
        language == Language.EN -> EN_COSTS
        turkishLayout == TurkishLayout.F -> TR_F_COSTS
        else -> TR_Q_COSTS
    }

    /** Lowercased typed text, or null when it should not be corrected/completed. / Küçültülmüş yazılan ya da null. */
    private fun cleanTyped(raw: String, language: Language): String? {
        val t = TextRules.lower(raw, language)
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
    private fun rank(language: Language, d: Loaded, typed: String, prev: String?): List<Cand> {
        val t = typed.toCharArray()
        val n = t.size
        val maxCost = maxCost(n)
        val maxCompletion = minOf(maxCost, 1.0f)
        val costs = costs(language)
        val sink = d.sink
        val list = d.list
        val s = learned[language]
        sink.completionPenalty = COMPLETION_COST
        sink.reset()
        list.search(t, n, costs, maxCost, maxCompletion, sink)
        val out = ArrayList<Cand>(sink.touchedCount + 8)
        for (i in 0 until sink.touchedCount) {
            val w = sink.touched[i]
            val word = list.words[w]
            if (!allowed(language, word)) continue
            val full = sink.full[w]
            var score = list.logFreq[w] - EDIT_W * sink.cost[w] + contextBoost(s, word, prev)
            if (!full) score -= LENGTH_W * (word.length - n).coerceAtLeast(0)
            out += Cand(word, score, full, sink.fullCost[w])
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
            var score = base - EDIT_W * cost + contextBoost(s, word, prev)
            if (!full) score -= LENGTH_W * (word.length - n).coerceAtLeast(0)
            out += Cand(word, score, full, if (fullCost <= maxCost) fullCost else Float.MAX_VALUE)
        }
        out.sortByDescending { it.score }
        return out
    }

    /**
     * Autocorrect only when the best candidate is a whole-word match, close enough for the word length, and clearly
     * ahead of the runner-up. Wrong autocorrect is worse than none.
     * Yalnızca en iyi aday tam kelime eşleşmesiyse, uzunluğa göre yeterince yakınsa ve ikinciden açıkça öndeyse
     * otomatik düzelt. Yanlış düzeltme, hiç düzeltmemekten kötüdür.
     */
    private fun isConfident(typed: String, cands: List<Cand>): Boolean {
        val top = cands.firstOrNull() ?: return false
        if (!top.full || top.fullCost > autoCorrectMax(typed.length)) return false
        val second = cands.getOrNull(1) ?: return true
        // A tiny diacritic-only fix ("cok" → "çok") is safe even with a close runner-up.
        // Yalnız şapka düzeltmesi ("cok" → "çok") ikinci yakın olsa da güvenli.
        if (top.fullCost <= 2 * EditCosts.FOLD + 0.01f && TextRules.foldAll(top.word) == TextRules.foldAll(typed)) return true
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
        const val RARE_MARGIN = 3f
        const val GLIDE_FREQ_W = 0.5f
        const val MIN_CHAR_P = 0.01
        const val MAX_CHARS = 12
        const val PAIR_SHARE_MAX = 0.7
        const val PAIR_SHARE_PER_LN = 0.3
    }
}
