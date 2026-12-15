// Contract of the on-device dictionary engine (core:dictionary). No network, no Android types.
// Cihazdaki sözlük motorunun sözleşmesi (core:dictionary). Ağ yok, Android türü yok.
package com.shurai.rubyboard.core.model

import java.io.InputStream

interface SuggestionEngine {
    /**
     * Loads the bundled frequency list ("word count" per line) for [language]. Call off the main thread.
     * [language] için gömülü sıklık listesini ("kelime sayı" satırları) yükler. Ana iş parçacığı dışında çağır.
     */
    fun load(language: Language, frequencyList: InputStream)

    fun isLoaded(language: Language): Boolean

    /**
     * Up to [limit] suggestions for the word being typed ([prefix], may be empty) after [previousWord].
     * Middle (index 0) = best. Empty prefix = next-word prediction.
     * [previousWord]'den sonra yazılan kelime ([prefix], boş olabilir) için en çok [limit] öneri.
     * Ortadaki (0. sıra) en iyisi. Boş prefix = sonraki kelime tahmini.
     */
    fun suggest(language: Language, prefix: String, previousWord: String?, limit: Int = 3): List<Suggestion>

    /** Correction to apply on space, or null to keep [word]. / Boşlukta uygulanacak düzeltme ya da null. */
    fun autoCorrect(language: Language, word: String, previousWord: String?): String?

    /**
     * Like [suggest], but blends the dictionaries of every language in [languages] (Gboard-style multilingual typing):
     * an exact word of any of them is kept, and [primary] gets a mild prior. Engines without multilingual support
     * fall back to [primary] alone.
     * [suggest] gibi, ama [languages] içindeki her dilin sözlüğünü harmanlar (Gboard tarzı çok dilli yazım): herhangi
     * birinin tam kelimesi korunur, [primary] hafif bir önsel alır. Çok dil desteği olmayan motor yalnız [primary]'ye döner.
     */
    fun suggestMulti(
        languages: List<Language>,
        primary: Language,
        prefix: String,
        previousWord: String?,
        limit: Int = 3,
    ): List<Suggestion> = suggest(primary, prefix, previousWord, limit)

    /**
     * Multilingual [autoCorrect]: a word that is valid in any of [languages] is never corrected into another language.
     * Çok dilli [autoCorrect]: [languages]'ten herhangi birinde geçerli kelime başka bir dile düzeltilmez.
     */
    fun autoCorrectMulti(languages: List<Language>, primary: Language, word: String, previousWord: String?): String? =
        autoCorrect(primary, word, previousWord)

    /** Ranked words for a glide path. / Kaydırma izi için sıralı kelimeler. */
    fun decodeGlide(
        language: Language,
        path: List<GlidePoint>,
        keys: List<KeyCenter>,
        previousWord: String?,
        limit: Int = 4,
    ): List<String>

    /**
     * Probability distribution of the next letter after [prefix] (lowercase keys, sums to ~1), from word frequencies,
     * learned words and the bigram with [previousWord]. Used for adaptive hit areas. Must be fast (< 1 ms).
     * [prefix]'ten sonraki harfin olasılık dağılımı (küçük harf anahtarlar, toplamı ~1); sıklık, öğrenilenler ve
     * [previousWord] ikilisinden. Uyarlanır dokunma alanı için. Hızlı olmalı (< 1 ms).
     */
    fun nextCharProbabilities(language: Language, prefix: String, previousWord: String?): Map<Char, Float> = emptyMap()

    /** Learn a committed word (and the pair with [previousWord]). / Yazılan kelimeyi (ve öncekiyle ikilisini) öğren. */
    fun learn(language: Language, word: String, previousWord: String?)

    fun forget(language: Language, word: String)

    /** User's learned words for persistence/export. / Kalıcılık/dışa aktarma için öğrenilenler. */
    fun learnedSnapshot(): LearnedData

    fun restoreLearned(data: LearnedData)

    fun clearLearned()
}

data class LearnedData(
    /** language tag → word → count */
    val words: Map<String, Map<String, Int>> = emptyMap(),
    /** language tag → "prev word" → count */
    val pairs: Map<String, Map<String, Int>> = emptyMap(),
    /** User-added dictionary words (Kişisel sözlük). */
    val userWords: Map<String, Set<String>> = emptyMap(),
)
