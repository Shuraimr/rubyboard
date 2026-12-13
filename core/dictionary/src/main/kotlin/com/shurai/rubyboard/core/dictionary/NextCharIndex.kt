// Next-letter distribution over the static word list, for adaptive key hit areas.
// Uyarlanır tuş dokunma alanları için statik kelime listesi üzerinde sonraki harf dağılımı.
package com.shurai.rubyboard.core.dictionary

import kotlin.math.pow

/**
 * The word list is sorted, so all words with a given prefix form one contiguous index range, and inside it the words
 * sharing the next letter form contiguous sub-ranges. With a prefix sum of damped counts, the mass of every
 * sub-range costs one binary search plus a subtraction: O(letters · log n) per query, no per-prefix cache and no
 * allocation besides the result. Two prefix sums: one over all words, one (built lazily) without blocklisted words.
 *
 * Kelime listesi sıralı olduğundan aynı öneki taşıyan kelimeler tek bir bitişik aralıktır; içinde aynı sonraki
 * harfi paylaşanlar da bitişik alt aralıklardır. Sönümlü sayıların önek toplamıyla her alt aralığın kütlesi bir ikili
 * arama ve bir çıkarma demektir: sorgu başına O(harf · log n), önek önbelleği yok, sonuç dışında bellek ayırma yok.
 * İki önek toplamı var: tüm kelimeler ve (tembel kurulan) engelli kelimeler hariç.
 */
internal class NextCharIndex(private val list: WordList) {
    /** cumAll[i] = sum of damped counts of words[0 until i]. / words[0 until i] sönümlü sayılarının toplamı. */
    private val cumAll = DoubleArray(list.size + 1).also { c ->
        for (i in 0 until list.size) c[i + 1] = c[i] + damp(list.counts[i].toDouble())
    }
    private var cumClean: DoubleArray? = null
    private var cleanFor: Blocklist? = null

    /**
     * Damped weight of an imagined learned word used once: like the ~2000th most frequent dictionary word.
     * Bir kez kullanılmış öğrenilmiş kelimenin ağırlık tabanı: yaklaşık 2000. en sık sözlük kelimesi gibi.
     */
    val learnedRefCount: Double =
        if (list.size == 0) 1000.0 else list.counts[list.byFrequency[minOf(2000, list.size - 1)]].toDouble().coerceAtLeast(10.0)

    fun weightOf(index: Int): Double = cumAll[index + 1] - cumAll[index]

    private fun sums(blocklist: Blocklist?): DoubleArray {
        if (blocklist == null) return cumAll
        cumClean?.let { if (cleanFor === blocklist) return it }
        val c = DoubleArray(list.size + 1)
        for (i in 0 until list.size) {
            c[i + 1] = c[i] + if (blocklist.isBlocked(list.words[i])) 0.0 else weightOf(i)
        }
        cumClean = c
        cleanFor = blocklist
        return c
    }

    /**
     * Adds the dictionary mass of every next letter after [prefix] into [acc]. Returns false when no dictionary word
     * extends the prefix. Non-letter next chars (apostrophe) are skipped.
     * [prefix]'ten sonraki her harfin sözlük kütlesini [acc]'a ekler. Öneki uzatan sözlük kelimesi yoksa false döner.
     */
    fun accumulate(prefix: String, blocklist: Blocklist?, acc: CharMass): Boolean {
        val words = list.words
        val len = prefix.length
        var lo = lowerBound(words, prefix, 0, words.size)
        val hi = if (len == 0) words.size else lowerBound(words, prefix + Char.MAX_VALUE, lo, words.size)
        // The exact word itself sorts first; it has no next letter. / Tam kelime en başta gelir; sonraki harfi yok.
        while (lo < hi && words[lo].length == len) lo++
        if (lo >= hi) return false
        val cum = sums(blocklist)
        var any = false
        var start = lo
        while (start < hi) {
            val c = words[start][len]
            val end = if (c == Char.MAX_VALUE) hi else lowerBound(words, prefix + (c + 1), start, hi)
            val mass = cum[end] - cum[start]
            if (c.isLetter() && mass > 0.0) {
                acc.add(c, mass)
                any = true
            }
            start = end
        }
        return any
    }

    companion object {
        const val DAMP_EXP = 0.6

        fun damp(count: Double): Double = if (count <= 0.0) 0.0 else count.pow(DAMP_EXP)

        /** First index in [from, to) whose word is >= [key]. / [key]'e eşit ya da büyük ilk kelime. */
        fun lowerBound(words: Array<String>, key: String, from: Int, to: Int): Int {
            var l = from
            var h = to
            while (l < h) {
                val m = (l + h) ushr 1
                if (words[m] < key) l = m + 1 else h = m
            }
            return l
        }
    }
}

/**
 * Tiny char → mass accumulator with linear lookup; an alphabet has ~30 letters, so this beats a HashMap.
 * Doğrusal aramalı küçük harf → kütle toplayıcı; alfabe ~30 harf olduğundan HashMap'ten hızlı.
 */
internal class CharMass {
    val chars = CharArray(64)
    val mass = DoubleArray(64)
    var size = 0
        private set

    fun clear() {
        size = 0
    }

    fun add(c: Char, m: Double) {
        for (i in 0 until size) {
            if (chars[i] == c) {
                mass[i] += m
                return
            }
        }
        if (size == chars.size) return
        chars[size] = c
        mass[size] = m
        size++
    }
}
