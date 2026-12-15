// One loaded language: words, frequencies and an array-backed trie for bounded fuzzy search.
// Yüklü bir dil: kelimeler, sıklıklar ve sınırlı bulanık arama için dizi tabanlı trie.
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.Language
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.math.ln

/**
 * Immutable after construction except the search scratch buffers, so callers must not search it from two threads at once.
 * Why arrays and not node objects: 200k objects would cost several MB of headers and GC time on a phone.
 * Kurulumdan sonra arama tamponları dışında değişmez; aynı anda iki iş parçacığından aranmamalı.
 * Neden düğüm nesnesi değil dizi: 200 bin nesne telefonda MB'larca başlık ve GC süresi demek.
 */
internal class WordList private constructor(
    val language: Language,
    /** Lowercase words, sorted. / Küçük harfli, sıralı kelimeler. */
    val words: Array<String>,
    val counts: IntArray,
) {
    val size: Int get() = words.size
    /** ln(count + 1): the unigram prior. / Tek kelime önseli. */
    val logFreq = FloatArray(words.size) { ln(counts[it] + 1.0).toFloat() }
    private val index = HashMap<String, Int>(words.size * 2).also { m -> words.forEachIndexed { i, w -> m[w] = i } }

    /** Word indices by frequency, best first. / Sıklığa göre kelime sıraları, en iyi önce. */
    val byFrequency: IntArray = (0 until words.size).sortedByDescending { counts[it] }.toIntArray()

    /** First char → word indices by frequency (glide candidates). / İlk harf → sıklık sıralı kelimeler (kaydırma adayları). */
    val byFirstChar: Map<Char, IntArray> = byFrequency.groupBy { words[it][0] }.mapValues { it.value.toIntArray() }

    // Trie in parallel arrays; node 0 is the root. Nodes are created in pre-order because input is sorted.
    // Paralel dizilerde trie; 0 kök. Girdi sıralı olduğu için düğümler ön-sırada oluşur.
    private var nodeCount = 1
    private var nodeChar = CharArray(words.size * 4)
    private var firstChild = IntArray(words.size * 4) { -1 }
    private var nextSibling = IntArray(words.size * 4) { -1 }
    private var lastChild = IntArray(words.size * 4) { -1 }
    private var parent = IntArray(words.size * 4)
    private var nodeWord = IntArray(words.size * 4) { -1 }
    /** Best [TOP_K] word indices in each subtree, for prefix completion. / Her alt ağacın en iyi kelimeleri. */
    private lateinit var top: IntArray

    init {
        buildTrie()
        buildTop()
        // Shrink-free: arrays stay at build capacity; memory is a few MB. / Diziler kurulum boyutunda kalır.
        lastChild = IntArray(0)
    }

    fun indexOf(word: String): Int = index[word] ?: -1

    private fun newNode(c: Char, p: Int): Int {
        if (nodeCount == nodeChar.size) grow()
        val n = nodeCount++
        nodeChar[n] = c
        parent[n] = p
        if (lastChild[p] < 0) firstChild[p] = n else nextSibling[lastChild[p]] = n
        lastChild[p] = n
        return n
    }

    private fun grow() {
        val cap = nodeChar.size * 2
        nodeChar = nodeChar.copyOf(cap)
        firstChild = firstChild.copyOf(cap).also { it.fill(-1, nodeCount, cap) }
        nextSibling = nextSibling.copyOf(cap).also { it.fill(-1, nodeCount, cap) }
        lastChild = lastChild.copyOf(cap).also { it.fill(-1, nodeCount, cap) }
        parent = parent.copyOf(cap)
        nodeWord = nodeWord.copyOf(cap).also { it.fill(-1, nodeCount, cap) }
    }

    private fun buildTrie() {
        val path = IntArray(TextRules.MAX_WORD + 1)
        var prev = ""
        for (wi in words.indices) {
            val w = words[wi]
            var common = 0
            while (common < w.length && common < prev.length && w[common] == prev[common]) common++
            var node = path[common]
            for (d in common until w.length) {
                node = newNode(w[d], node)
                path[d + 1] = node
            }
            nodeWord[node] = wi
            prev = w
        }
    }

    private fun buildTop() {
        top = IntArray(nodeCount * TOP_K) { -1 }
        for (n in nodeCount - 1 downTo 1) {
            if (nodeWord[n] >= 0) offerTop(n, nodeWord[n])
            val p = parent[n]
            for (k in 0 until TOP_K) {
                val w = top[n * TOP_K + k]
                if (w < 0) break
                offerTop(p, w)
            }
        }
    }

    private fun offerTop(node: Int, w: Int) {
        val base = node * TOP_K
        var i = TOP_K - 1
        if (top[base + i] >= 0 && counts[top[base + i]] >= counts[w]) return
        while (i > 0 && (top[base + i - 1] < 0 || counts[top[base + i - 1]] < counts[w])) {
            top[base + i] = top[base + i - 1]
            i--
        }
        top[base + i] = w
    }

    // ---- Fuzzy search / Bulanık arama ----

    private val rows = Array(TextRules.MAX_WORD + 1) { FloatArray(TextRules.MAX_WORD + 1) }
    private val path = CharArray(TextRules.MAX_WORD + 1)
    private lateinit var typed: CharArray
    private var n = 0
    private lateinit var costs: EditCosts
    private var maxCost = 0f
    private var maxCompletion = 0f
    private lateinit var sink: CandidateSink

    /**
     * Walks the trie with one DP row per depth (Levenshtein automaton style), pruning branches whose best cell
     * exceeds [maxCost]. Reports whole-word matches and, where the typed text matches a node as a prefix,
     * that subtree's most frequent words as completions.
     * Trie'yi derinlik başına bir DP satırıyla gezer, en iyi hücresi [maxCost]'u aşan dalları budar. Tam kelime
     * eşleşmelerini ve yazılanın önek olarak eşleştiği düğümlerde alt ağacın en sık kelimelerini tamamlama olarak bildirir.
     */
    fun search(t: CharArray, len: Int, costs: EditCosts, maxCost: Float, maxCompletion: Float, sink: CandidateSink) {
        if (len == 0 || len > TextRules.MAX_WORD) return
        typed = t
        n = len
        this.costs = costs
        this.maxCost = maxCost
        this.maxCompletion = maxCompletion
        this.sink = sink
        val r0 = rows[0]
        r0[0] = 0f
        for (j in 1..n) r0[j] = r0[j - 1] + costs.del(t[j - 1], if (j > 1) t[j - 2] else '\u0000')
        var c = firstChild[0]
        while (c >= 0) {
            visit(c, 1)
            c = nextSibling[c]
        }
    }

    private fun visit(node: Int, d: Int) {
        val c = nodeChar[node]
        val t = typed
        val prevRow = rows[d - 1]
        val row = rows[d]
        val pc = if (d >= 2) path[d - 2] else '\u0000'
        path[d - 1] = c
        val insCost = costs.ins(c, pc)
        row[0] = prevRow[0] + insCost
        var minV = row[0]
        for (j in 1..n) {
            val tj = t[j - 1]
            var v = prevRow[j - 1] + costs.sub(tj, c)
            val a = prevRow[j] + insCost
            if (a < v) v = a
            val b = row[j - 1] + costs.del(tj, if (j > 1) t[j - 2] else '\u0000')
            if (b < v) v = b
            if (j > 1 && d > 1 && tj == pc && t[j - 2] == c && c != pc) {
                val x = rows[d - 2][j - 2] + EditCosts.TRANSPOSE
                if (x < v) v = x
            }
            row[j] = v
            if (v < minV) minV = v
        }
        val end = row[n]
        val w = nodeWord[node]
        if (w >= 0 && end <= maxCost) sink.offer(w, end, false)
        if (end <= maxCompletion) {
            val base = node * TOP_K
            for (k in 0 until TOP_K) {
                val tw = top[base + k]
                if (tw < 0) break
                if (tw != w) sink.offer(tw, end, true)
            }
        }
        if (minV <= maxCost && d < TextRules.MAX_WORD) {
            var ch = firstChild[node]
            while (ch >= 0) {
                visit(ch, d + 1)
                ch = nextSibling[ch]
            }
        }
    }

    companion object {
        const val TOP_K = 5

        /** Parses "word count" lines; duplicate words after lowercasing are merged. / "kelime sayı" satırlarını okur. */
        fun read(language: Language, input: InputStream): WordList {
            val merged = HashMap<String, Int>(65_536)
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).useLines { lines ->
                for (line in lines) {
                    val s = line.trim()
                    if (s.isEmpty() || s[0] == '#') continue
                    val sp = s.lastIndexOf(' ')
                    val raw = if (sp > 0) s.substring(0, sp) else s
                    val count = if (sp > 0) s.substring(sp + 1).toIntOrNull() ?: 1 else 1
                    val w = TextRules.normalizeWord(raw, language) ?: continue
                    if (w != TextRules.lower(raw, language)) continue
                    if (!Vocabulary.keep(w, language)) continue
                    merged[w] = (merged[w] ?: 0) + count.coerceAtLeast(1)
                }
            }
            val sorted = merged.keys.toTypedArray().also { it.sort() }
            return WordList(language, sorted, IntArray(sorted.size) { merged.getValue(sorted[it]) })
        }
    }
}

/**
 * Collects the best cost per word during a search without allocating per candidate.
 * Arama sırasında her aday için nesne üretmeden kelime başına en iyi maliyeti toplar.
 */
internal class CandidateSink(size: Int) {
    val cost = FloatArray(size) { Float.MAX_VALUE }
    /** True when the best cost came from a whole-word match. / En iyi maliyet tam kelime eşleşmesinden geldiyse true. */
    val full = BooleanArray(size)
    val fullCost = FloatArray(size) { Float.MAX_VALUE }
    var touched = IntArray(256)
    var touchedCount = 0
    /** Cost added to a completion so it ranks below an equally likely whole word. / Tamamlama cezası. */
    var completionPenalty = 0.3f

    fun offer(w: Int, c: Float, completion: Boolean) {
        if (cost[w] == Float.MAX_VALUE && fullCost[w] == Float.MAX_VALUE) {
            if (touchedCount == touched.size) touched = touched.copyOf(touched.size * 2)
            touched[touchedCount++] = w
        }
        if (!completion && c < fullCost[w]) fullCost[w] = c
        val effective = if (completion) c + completionPenalty else c
        if (effective < cost[w]) {
            cost[w] = effective
            full[w] = !completion
        }
    }

    fun reset() {
        for (i in 0 until touchedCount) {
            val w = touched[i]
            cost[w] = Float.MAX_VALUE
            fullCost[w] = Float.MAX_VALUE
            full[w] = false
        }
        touchedCount = 0
    }
}
