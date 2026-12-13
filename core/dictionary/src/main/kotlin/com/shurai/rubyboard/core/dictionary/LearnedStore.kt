// What the user taught the keyboard for one language: word counts, word pairs, personal words, forgotten words.
// Kullanıcının bir dil için klavyeye öğrettikleri: kelime sayıları, kelime ikilileri, kişisel kelimeler, unutulanlar.
package com.shurai.rubyboard.core.dictionary

/**
 * Forgotten words are kept as count [FORGOTTEN] (-1) in [words] so the hide survives persistence through
 * LearnedData without a contract change. Unforgotten by typing and committing the word again ([learn]).
 * Unutulan kelimeler [words] içinde [FORGOTTEN] (-1) sayısıyla tutulur; böylece gizleme sözleşme değişmeden
 * LearnedData ile kalıcı olur. Kelime yeniden yazılıp girilince ([learn]) unutma kalkar.
 */
internal class LearnedStore {
    val words = HashMap<String, Int>()
    /** prev → (next → count). Persisted as "prev next" keys. / Kalıcıda "önceki sonraki" anahtarı. */
    val next = HashMap<String, HashMap<String, Int>>()
    val userWords = HashSet<String>()

    fun count(word: String): Int = words[word] ?: 0
    fun isForgotten(word: String): Boolean = words[word] == FORGOTTEN
    fun pairCount(prev: String?, word: String): Int = if (prev == null) 0 else next[prev]?.get(word) ?: 0

    fun learn(word: String, prev: String?) {
        val c = words[word] ?: 0
        words[word] = if (c < 0) 1 else c + 1
        if (prev != null) {
            val m = next.getOrPut(prev) { HashMap() }
            m[word] = (m[word] ?: 0) + 1
        }
        trim()
    }

    fun forget(word: String) {
        words[word] = FORGOTTEN
        userWords.remove(word)
        next.remove(word)
        val it = next.values.iterator()
        while (it.hasNext()) {
            val m = it.next()
            m.remove(word)
            if (m.isEmpty()) it.remove()
        }
    }

    fun pairsFlat(): Map<String, Int> {
        val out = HashMap<String, Int>()
        for ((p, m) in next) for ((w, c) in m) out["$p $w"] = c
        return out
    }

    fun putPair(key: String, count: Int) {
        val sp = key.indexOf(' ')
        if (sp <= 0 || sp == key.length - 1 || count <= 0) return
        next.getOrPut(key.substring(0, sp)) { HashMap() }[key.substring(sp + 1)] = count
    }

    /**
     * Keeps memory bounded: when too big, drop the rarest half (forgotten marks stay).
     * Belleği sınırlı tutar: çok büyüyünce en nadir yarıyı at (unutma işaretleri kalır).
     */
    private fun trim() {
        if (words.size > MAX_WORDS) {
            val keep = words.entries.filter { it.value != FORGOTTEN }.sortedByDescending { it.value }
                .take(MAX_WORDS / 2).associate { it.key to it.value }
            words.entries.removeAll { it.value != FORGOTTEN && it.key !in keep }
        }
        val pairs = next.values.sumOf { it.size }
        if (pairs > MAX_PAIRS) {
            for (m in next.values) m.entries.removeAll { it.value <= 1 }
            next.entries.removeAll { it.value.isEmpty() }
        }
    }

    companion object {
        const val FORGOTTEN = -1
        const val MAX_WORDS = 20_000
        const val MAX_PAIRS = 50_000
        /** A learned word outside the dictionary counts as valid from this many uses. / Sözlük dışı öğrenilen kelime bu kadar kullanımdan sonra geçerli. */
        const val VALID_AFTER = 2
    }
}
