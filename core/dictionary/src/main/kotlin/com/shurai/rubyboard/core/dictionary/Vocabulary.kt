// Load-time cleanup of the bundled frequency lists, which come from subtitle/chat corpora and carry junk tokens.
// Altyazı/sohbet derlemlerinden gelen ve çöp parçalar taşıyan gömülü sıklık listelerinin yükleme anında temizliği.
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.Language

/**
 * Why at load time and not in the build script: the lists ship as plain assets, so filtering here fixes every
 * installed list without regenerating it, and costs a few ms once. What goes: suffix fragments split off at
 * apostrophes ("nin", "yi", "ın" → 1–2 letter tokens), vowelless abbreviations and interjections ("tv", "hmm",
 * "shh"), and stretched spellings ("çoook"). Such tokens otherwise surface as nonsense in the strip for short prefixes.
 * Neden yüklemede, derleme betiğinde değil: listeler düz varlık olarak gelir; burada süzmek kurulu her listeyi yeniden
 * üretmeden düzeltir ve bir kez birkaç ms sürer. Atılanlar: kesmede kopan ek parçaları (1–2 harfli "yi", "ın"), ünlüsüz
 * kısaltma ve ünlemler ("tv", "hmm"), uzatılmış yazımlar ("çoook"). Bunlar yoksa kısa öneklerde şeritte saçmalık olur.
 */
internal object Vocabulary {
    /** Real Turkish words of one or two letters (plus chat "bi" for "bir"). / Gerçek 1–2 harfli Türkçe kelimeler. */
    val TR_SHORT: Set<String> = (
        "o a e bu ne ve mi mı mu mü de da ki ya en şu et ol iş al üç an un az ye ah ha ay su be ev aç on el iç at ön " +
            "iz oy er eş öz öp ok ip ek af uç öl ağ ad il üs aş us öç oh of ot av bi ay ne"
        ).split(' ').toHashSet()

    private const val TR_VOWELS = "aeıioöuüâîû"
    private const val EN_VOWELS = "aeiouy"

    fun keep(word: String, language: Language): Boolean {
        var run = 1
        for (i in 1 until word.length) {
            run = if (word[i] == word[i - 1]) run + 1 else 1
            if (run >= 3) return false
        }
        return when (language) {
            Language.TR -> (word.length > 2 || word in TR_SHORT) && word.any { it in TR_VOWELS }
            else -> word.any { it in EN_VOWELS }
        }
    }
}
