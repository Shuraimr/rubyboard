// Pure personal-dictionary logic (A08): flattening LearnedData into rows, search, sort, add and delete.
// Kept free of Compose and Android so it is unit-tested on the JVM and can run off the main thread.
// Saf kişisel sözlük mantığı (A08): LearnedData'yı satırlara açma, arama, sıralama, ekleme ve silme.
// Compose ve Android'den bağımsız; böylece JVM'de test edilir ve ana iş parçacığı dışında çalışabilir.
package com.shurai.rubyboard.feature.settings.logic

import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.LearnedData
import java.text.Collator
import java.util.Locale

/** One row of the personal dictionary list. / Kişisel sözlük listesinin bir satırı. */
data class DictionaryEntry(
    val word: String,
    val language: Language,
    /** Added by the user by hand. / Kullanıcı elle ekledi. */
    val userAdded: Boolean,
    /** Learned usage count (0 if only user-added). / Öğrenilen kullanım sayısı (yalnız elle eklendiyse 0). */
    val count: Int,
)

object PersonalDictionary {
    private val turkish: Locale = Locale.forLanguageTag("tr-TR")

    /** Locale for a language's casing rules (Turkish i/İ, ı/I). / Dilin büyük-küçük harf kuralları için yerel ayar. */
    fun localeOf(language: Language): Locale = when (language) {
        Language.TR -> turkish
        Language.EN -> Locale.ENGLISH
    }

    private fun languageOf(tag: String): Language? = Language.entries.firstOrNull { it.tag == tag }

    /**
     * Every word in [data] as rows; a word both added and learned appears once as user-added.
     * [data] içindeki her kelime satır olarak; hem eklenmiş hem öğrenilmiş kelime bir kez, elle eklenmiş olarak görünür.
     */
    fun entries(data: LearnedData): List<DictionaryEntry> {
        val out = ArrayList<DictionaryEntry>()
        val tags = (data.userWords.keys + data.words.keys)
        for (tag in tags) {
            val language = languageOf(tag) ?: continue
            val user = data.userWords[tag].orEmpty()
            val learned = data.words[tag].orEmpty()
            for (w in user) out += DictionaryEntry(w, language, userAdded = true, count = learned[w] ?: 0)
            for ((w, c) in learned) if (w !in user) out += DictionaryEntry(w, language, userAdded = false, count = c)
        }
        return out
    }

    /** Total number of distinct rows. / Ayrı satır sayısı. */
    fun count(data: LearnedData): Int {
        var n = 0
        for (tag in data.userWords.keys + data.words.keys) {
            if (languageOf(tag) == null) continue
            val user = data.userWords[tag].orEmpty()
            n += user.size + data.words[tag].orEmpty().keys.count { it !in user }
        }
        return n
    }

    /**
     * Filters by [query] (case-insensitive, per-language casing) and [language] (null = all), then sorts:
     * user-added first, then by count (most used first), then alphabetically with the language's collator.
     *
     * [query] (dile göre büyük-küçük harf duyarsız) ve [language] (null = hepsi) ile süzer, sonra sıralar:
     * önce elle eklenenler, sonra kullanım sayısı (çoktan aza), sonra dilin harf sıralamasıyla alfabetik.
     */
    fun filterAndSort(entries: List<DictionaryEntry>, query: String, language: Language?): List<DictionaryEntry> {
        val q = query.trim()
        val filtered = entries.filter { e ->
            (language == null || e.language == language) &&
                (q.isEmpty() || e.word.lowercase(localeOf(e.language)).contains(q.lowercase(localeOf(e.language))))
        }
        val collator = Collator.getInstance(turkish).apply { strength = Collator.SECONDARY }
        return filtered.sortedWith(
            compareByDescending<DictionaryEntry> { it.userAdded }
                .thenByDescending { it.count }
                .thenComparator { a, b -> collator.compare(a.word, b.word) },
        )
    }

    /**
     * Normalises a typed word: trimmed, single token. Returns null if unusable.
     * Yazılan kelimeyi düzenler: kırpılmış, tek parça. Kullanılamıyorsa null.
     */
    fun normalize(input: String): String? {
        val w = input.trim()
        if (w.isEmpty() || w.length > 48 || w.any { it.isWhitespace() }) return null
        return w
    }

    /** Adds [word] as a user word of [language]. / [word]'ü [language] için kullanıcı kelimesi olarak ekler. */
    fun add(data: LearnedData, language: Language, word: String): LearnedData {
        val w = normalize(word) ?: return data
        val set = data.userWords[language.tag].orEmpty()
        if (w in set) return data
        return data.copy(userWords = data.userWords + (language.tag to (set + w)))
    }

    /**
     * Removes [word] of [language] everywhere: user words, learned counts and every pair that contains it,
     * so the engine cannot suggest it again from a bigram.
     *
     * [language] dilindeki [word]'ü her yerden siler: kullanıcı kelimeleri, öğrenilen sayılar ve onu içeren
     * her ikili; böylece motor onu bir ikiliden yeniden öneremez.
     */
    fun delete(data: LearnedData, language: Language, word: String): LearnedData {
        val tag = language.tag
        val user = data.userWords[tag]
        val words = data.words[tag]
        val pairs = data.pairs[tag]
        return data.copy(
            userWords = if (user == null) data.userWords else data.userWords + (tag to (user - word)),
            words = if (words == null) data.words else data.words + (tag to (words - word)),
            pairs = if (pairs == null) {
                data.pairs
            } else {
                data.pairs + (tag to pairs.filterKeys { key -> key.split(' ').none { it == word } })
            },
        )
    }

    /**
     * Forgets learned counts and pairs but keeps the words the user added by hand.
     * Öğrenilen sayıları ve ikilileri unutur, kullanıcının elle eklediği kelimeleri tutar.
     */
    fun clearLearned(data: LearnedData): LearnedData = data.copy(words = emptyMap(), pairs = emptyMap())
}
