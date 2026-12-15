// Weighted Damerau edit costs: neighbouring keys and Turkish diacritics are cheap mistakes, so they cost less.
// Ağırlıklı Damerau düzeltme maliyetleri: komşu tuş ve Türkçe şapka hataları sık yapılır, bu yüzden ucuzdur.
package com.shurai.rubyboard.core.dictionary

import kotlin.math.sqrt

/**
 * Which keys touch each other on a layout. Rows are centred like on a phone; the third row starts after shift.
 * Bir dizilişte hangi tuşların komşu olduğu. Satırlar telefondaki gibi ortalı; üçüncü satır shift'ten sonra başlar.
 */
internal class KeyProximity(rows: List<String>, rowOffsets: FloatArray) {
    private val index = IntArray(0x200) { -1 }
    private val near: BooleanArray
    private val size: Int

    init {
        val chars = ArrayList<Char>()
        val xs = ArrayList<Float>()
        val ys = ArrayList<Float>()
        rows.forEachIndexed { r, row ->
            row.forEachIndexed { i, c ->
                index[c.code] = chars.size
                chars += c
                xs += rowOffsets[r] + i
                ys += r.toFloat()
            }
        }
        size = chars.size
        near = BooleanArray(size * size)
        for (a in 0 until size) for (b in 0 until size) {
            val dx = xs[a] - xs[b]
            val dy = ys[a] - ys[b]
            // 1.3 key widths: same-row neighbours and the two keys touching from the row above/below.
            // 1,3 tuş genişliği: aynı satırdaki komşular ve üst/alt satırdan değen iki tuş.
            near[a * size + b] = a != b && sqrt(dx * dx + dy * dy) <= 1.3f
        }
    }

    fun isNear(a: Char, b: Char): Boolean {
        if (a.code >= 0x200 || b.code >= 0x200) return false
        val ia = index[a.code]
        val ib = index[b.code]
        return ia >= 0 && ib >= 0 && near[ia * size + ib]
    }

    companion object {
        val TR_Q = KeyProximity(
            listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç"),
            floatArrayOf(0f, 0.5f, 1.5f),
        )
        val TR_F = KeyProximity(
            listOf("fgğıodrnhpqw", "uieaütkmlyşx", "jövcçzsb"),
            floatArrayOf(0f, 0f, 1f),
        )
        val QWERTY = KeyProximity(
            listOf("qwertyuiop", "asdfghjkl", "zxcvbnm"),
            floatArrayOf(0f, 0.5f, 1.5f),
        )
    }
}

internal class EditCosts(private val proximity: KeyProximity) {
    /** Typed [t] where the word has [d]. / Kelimede [d] varken [t] yazılmış. */
    fun sub(t: Char, d: Char): Float = when {
        t == d -> 0f
        // Typing the plain letter for an accented one is the expected shortcut on an English layout and nearly free;
        // typing an accented letter (long-press, deliberate) where the word has the plain one is a real difference.
        // Şapkalı harf yerine düz harf yazmak İngilizce düzende beklenen kısayoldur, neredeyse bedava; kelimede düz harf
        // varken şapkalı (uzun basma, bilinçli) yazmak gerçek bir farktır.
        TextRules.fold(t) == TextRules.fold(d) -> if (TextRules.fold(t) == t) FOLD else REVERSE_FOLD
        proximity.isNear(t, d) -> NEAR
        else -> 1f
    }

    /**
     * Word char [d] missing from the typed text. A missed double letter or apostrophe is a very common slip.
     * Kelimedeki [d] yazılmamış. Atlanan çift harf ya da kesme işareti çok yaygın bir kayma.
     */
    fun ins(d: Char, prevD: Char): Float = when {
        d == '\'' -> 0.15f
        d == prevD -> 0.35f
        else -> INS
    }

    /** Extra typed char [t] not in the word (a repeated key is cheap). / Kelimede olmayan fazla [t]. */
    fun del(t: Char, prevT: Char): Float = when {
        t == '\'' -> 0.3f
        t == prevT -> 0.4f
        else -> 1f
    }

    /**
     * Full and best-prefix weighted distance between typed text and one word, for the few learned words outside the trie.
     * Returns full cost; best prefix cost goes to [prefixOut][0].
     * Trie dışındaki az sayıdaki öğrenilmiş kelime için tam ve en iyi önek uzaklığı.
     */
    fun distance(t: CharArray, n: Int, w: String, prefixOut: FloatArray): Float {
        val m = w.length
        val cols = n + 1
        val dp = FloatArray((m + 1) * cols)
        for (j in 1..n) dp[j] = dp[j - 1] + del(t[j - 1], if (j > 1) t[j - 2] else '\u0000')
        var bestPrefix = dp[n]
        for (i in 1..m) {
            val c = w[i - 1]
            val pc = if (i > 1) w[i - 2] else '\u0000'
            val base = i * cols
            val prev = (i - 1) * cols
            dp[base] = dp[prev] + ins(c, pc)
            for (j in 1..n) {
                var v = dp[prev + j - 1] + sub(t[j - 1], c)
                val a = dp[prev + j] + ins(c, pc)
                if (a < v) v = a
                val b = dp[base + j - 1] + del(t[j - 1], if (j > 1) t[j - 2] else '\u0000')
                if (b < v) v = b
                if (i > 1 && j > 1 && t[j - 1] == pc && t[j - 2] == c && c != pc) {
                    val x = dp[(i - 2) * cols + j - 2] + TRANSPOSE
                    if (x < v) v = x
                }
                dp[base + j] = v
            }
            if (dp[base + n] < bestPrefix) bestPrefix = dp[base + n]
        }
        prefixOut[0] = bestPrefix
        return dp[m * cols + n]
    }

    companion object {
        const val FOLD = 0.1f
        const val REVERSE_FOLD = 0.5f
        const val NEAR = 0.6f
        const val TRANSPOSE = 0.6f
        const val INS = 0.85f
    }
}
