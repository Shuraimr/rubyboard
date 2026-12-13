// Pure emoji catalogue: parses assets/emoji/emoji.tsv, applies skin tones and searches TR/EN keywords.
// Why pure Kotlin (no Android types): search folding and ranking are unit-tested on the JVM.
// Saf emoji kataloğu: assets/emoji/emoji.tsv'yi okur, ten rengini uygular, TR/EN anahtar kelimelerde arar.
// Neden saf Kotlin (Android türü yok): arama katlaması ve sıralaması JVM'de birim testiyle sınanır.
package com.shurai.rubyboard.feature.panels

import java.io.BufferedReader
import java.util.Locale

/** Panel categories in tab order. / Sekme sırasıyla panel kategorileri. */
enum class EmojiCategory(val code: Char) {
    SMILEYS('S'), PEOPLE('P'), ANIMALS('A'), FOOD('F'), TRAVEL('T'),
    ACTIVITIES('C'), OBJECTS('O'), SYMBOLS('Y'), FLAGS('G');

    companion object {
        fun of(code: Char): EmojiCategory? = entries.firstOrNull { it.code == code }
    }
}

class EmojiEntry(
    val emoji: String,
    val category: EmojiCategory,
    /** Uniform light-tone variant (U+1F3FB), null if no skin tones. / Tek tip açık ton varyantı; ten rengi yoksa null. */
    val toneTemplate: String?,
    /** Folded keywords, TR first. / Katlanmış anahtar kelimeler, önce TR. */
    val keywords: List<String>,
) {
    val supportsSkinTone: Boolean get() = toneTemplate != null

    /** The emoji with [tone] applied (null = default yellow). / [tone] uygulanmış emoji (null = varsayılan sarı). */
    fun withTone(tone: String?): String =
        if (tone == null || toneTemplate == null) emoji else toneTemplate.replace(LIGHT_TONE, tone)

    override fun toString(): String = emoji
}

/**
 * Everyday emoji, most used first (after Unicode's published emoji frequency); used only to break ties.
 * Gündelik emojiler, en çok kullanılan önce (Unicode'un yayımladığı sıklığa göre); yalnız eşitlik bozmak için.
 */
private val POPULAR = listOf(
    "😂", "❤", "🤣", "👍", "😭", "🙏", "😘", "🥰", "😍", "😊", "🎉", "😁", "💕", "🥺", "😅", "🔥",
    "☺", "🤦", "♥", "🤷", "🙄", "😆", "🤗", "😉", "🎂", "🤔", "👏", "🙂", "😳", "🥳", "😎", "👌",
    "💜", "😔", "💪", "✨", "💖", "👀", "😋", "😏", "😢", "👉", "💗", "😩", "💯", "🌹", "💞", "🎈",
    "💙", "😃", "😡", "💐", "😜", "🙈", "🤞", "😄", "🤤", "🙌", "🤪", "❣", "😀", "💋", "💀", "👇",
    "💔", "😌", "💓", "🤩", "🙃", "😬", "😱", "😴", "🤭", "😐", "🌞", "😒", "😇", "🌸", "😈", "🎶",
    "✌", "🎊", "🥵", "😞", "💚", "☀", "🖤", "💰", "😚", "👑", "🎁", "💥", "🙋", "☹", "😑", "🥴",
    "👈", "💩", "✅", "👋", "🤝", "🌙", "⭐", "🍕", "☕", "🎵",
)

private val popularBoost: Map<String, Int> =
    POPULAR.withIndex().associate { (i, e) -> e to (15 - i * 15 / POPULAR.size).coerceAtLeast(1) }

const val LIGHT_TONE = "🏻"

/** The five Fitzpatrick modifiers, light → dark. / Beş Fitzpatrick değiştiricisi, açıktan koyuya. */
val SKIN_TONES: List<String> = listOf(
    "🏻", "🏼", "🏽", "🏾", "🏿",
)

private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

/**
 * Lower-cases with Turkish rules and strips Turkish/Latin diacritics, so "Kalp", "KALP", "kâlp" and
 * "kalp" match, and so do "ı"/"i", "ş"/"s", "ğ"/"g", "ç"/"c", "ö"/"o", "ü"/"u".
 * Türkçe kurallarla küçültür ve Türkçe/Latin aksanlarını atar; "ı"/"i", "ş"/"s" gibi çiftler eşleşir.
 */
fun foldForSearch(text: String): String {
    val lower = text.lowercase(TR_LOCALE)
    val sb = StringBuilder(lower.length)
    for (ch in lower) {
        sb.append(
            when (ch) {
                'ı', 'î', 'ì', 'í', 'ï' -> 'i'
                'ş' -> 's'
                'ğ' -> 'g'
                'ç' -> 'c'
                'ö', 'ô', 'ò', 'ó' -> 'o'
                'ü', 'û', 'ù', 'ú' -> 'u'
                'â', 'à', 'á', 'ä', 'ã' -> 'a'
                'é', 'è', 'ê', 'ë' -> 'e'
                'ñ' -> 'n'
                '̇' -> continue // combining dot left by "İ".lowercase() in non-TR paths
                '’', '\'' -> continue
                else -> ch
            },
        )
    }
    return sb.toString()
}

class EmojiIndex(val entries: List<EmojiEntry>) {

    val byCategory: Map<EmojiCategory, List<EmojiEntry>> = entries.groupBy { it.category }

    private val byEmoji: Map<String, EmojiEntry> = HashMap<String, EmojiEntry>(entries.size * 2).also { map ->
        for (e in entries) {
            map[e.emoji] = e
            map[e.emoji.replace("️", "")] = e
        }
    }

    /** Finds the entry of an emoji, also for a toned variant. / Ton uygulanmış hâli için de girdiyi bulur. */
    fun find(emoji: String): EmojiEntry? {
        byEmoji[emoji]?.let { return it }
        var base = emoji
        for (t in SKIN_TONES) base = base.replace(t, "")
        return byEmoji[base] ?: byEmoji[base.replace("️", "")]
    }

    /**
     * Emoji whose keywords match every word of [query], best first. Ranking: a keyword equal to the query,
     * then a keyword starting with it, then any keyword word starting with each query word; ties keep
     * the Unicode order (which is what people expect on a keyboard).
     * Sorgunun her kelimesine uyan emojiler, en iyisi önce. Sıralama: sorguya eşit anahtar kelime, sonra
     * onunla başlayan, sonra her sorgu kelimesiyle başlayan kelime; eşitlikte Unicode sırası korunur.
     */
    fun searchEmoji(query: String, limit: Int = 40): List<EmojiEntry> {
        val q = foldForSearch(query).trim()
        if (q.isEmpty()) return emptyList()
        val words = q.split(' ').filter { it.isNotEmpty() }
        val scored = ArrayList<Pair<Int, Int>>() // score, index
        entries.forEachIndexed { index, entry ->
            val score = score(entry, q, words)
            if (score > 0) scored += score to index
        }
        scored.sortWith(compareByDescending<Pair<Int, Int>> { it.first }.thenBy { it.second })
        return scored.asSequence().take(limit).map { entries[it.second] }.toList()
    }

    private fun score(entry: EmojiEntry, q: String, words: List<String>): Int {
        var best = 0
        for ((i, kw) in entry.keywords.withIndex()) {
            // The first two keywords are the TR and EN CLDR names: a small bonus for naming the emoji.
            // İlk iki anahtar kelime TR ve EN CLDR adları: emojiyi adlandırana küçük bir artı.
            val nameBonus = if (i < 2) 5 else 0
            val s = when {
                kw == q -> 100
                kw.startsWith(q) -> 60
                words.all { w -> kw.split(' ', '-', ':', ',').any { it.startsWith(w) } } -> 30
                else -> 0
            }
            if (s > 0 && s + nameBonus > best) best = s + nameBonus
        }
        if (best == 0 && words.size > 1) {
            // Words may be spread over several keywords ("kırmızı kalp" vs "kalp", "kırmızı").
            // Kelimeler birden çok anahtar kelimeye dağılmış olabilir.
            val all = entry.keywords.flatMap { it.split(' ', '-', ':', ',') }
            if (words.all { w -> all.any { it.startsWith(w) } }) best = 20
        }
        // Among equally good matches the everyday emoji wins ("kalp" → ❤️, "thumbs" → 👍).
        // Eşit iyi eşleşmelerde gündelik emoji kazanır ("kalp" → ❤️, "thumbs" → 👍).
        if (best > 0) best += popularBoost[entry.emoji.replace("\uFE0F", "")] ?: 0
        return best
    }

    companion object {
        /**
         * Parses emoji.tsv. [canRender] drops emoji the device font lacks (no tofu boxes).
         * emoji.tsv'yi okur. [canRender] cihaz yazı tipinde olmayan emojileri atar (kutucuk olmasın).
         */
        fun parse(reader: BufferedReader, canRender: (String) -> Boolean = { true }): EmojiIndex {
            val out = ArrayList<EmojiEntry>(2000)
            reader.forEachLine { line ->
                if (line.isEmpty() || line[0] == '#') return@forEachLine
                val cols = line.split('\t')
                if (cols.size < 5) return@forEachLine
                val category = EmojiCategory.of(cols[0][0]) ?: return@forEachLine
                val emoji = cols[1]
                if (!canRender(emoji)) return@forEachLine
                val template = cols[2].ifEmpty { null }?.takeIf { canRender(it) }
                val tr = if (cols[3].isEmpty()) emptyList() else cols[3].split('|')
                val en = if (cols[4].isEmpty()) emptyList() else cols[4].split('|')
                // Names first (TR, EN), then the rest; flags get country names from Locale.
                // Önce adlar (TR, EN), sonra kalanlar; bayraklar ülke adını Locale'den alır.
                val kws = LinkedHashSet<String>()
                if (category == EmojiCategory.FLAGS) countryNames(emoji).mapTo(kws) { foldForSearch(it) }
                tr.firstOrNull()?.let { kws += foldForSearch(it) }
                en.firstOrNull()?.let { kws += foldForSearch(it) }
                tr.drop(1).mapTo(kws) { foldForSearch(it) }
                en.drop(1).mapTo(kws) { foldForSearch(it) }
                out += EmojiEntry(emoji, category, template, kws.toList())
            }
            return EmojiIndex(out)
        }

        /**
         * Flag emoji have no Turkish CLDR keywords; derive "Türkiye"/"Turkey" from the regional indicators.
         * Bayrakların Türkçe CLDR anahtar kelimesi yok; bölge göstergelerinden "Türkiye"/"Turkey" çıkar.
         */
        internal fun countryNames(emoji: String): List<String> {
            val cps = emoji.codePoints().toArray()
            if (cps.size != 2 || cps.any { it !in 0x1F1E6..0x1F1FF }) return listOf("bayrak", "flag")
            val region = String(charArrayOf('A' + (cps[0] - 0x1F1E6), 'A' + (cps[1] - 0x1F1E6)))
            val loc = Locale.Builder().setRegion(region).build()
            val tr = loc.getDisplayCountry(TR_LOCALE)
            val en = loc.getDisplayCountry(Locale.ENGLISH)
            return listOfNotNull(
                tr.takeIf { it.isNotEmpty() && it != region },
                en.takeIf { it.isNotEmpty() && it != region },
                region.lowercase(Locale.ROOT),
                "bayrak",
            )
        }
    }
}
