// Offensive-word filter: exact words plus "stem*" prefixes (Turkish needs prefixes because of suffixes).
// Saldırgan kelime süzgeci: tam kelimeler ve "gövde*" önekleri (Türkçe ekler yüzünden önek gerekir).
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.Language
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

internal class Blocklist(private val exact: Set<String>, private val prefixes: List<String>) {
    fun isBlocked(word: String): Boolean {
        if (word in exact) return true
        for (p in prefixes) if (word.startsWith(p)) return true
        return false
    }

    companion object {
        /** One entry per line, '#' comments. / Satır başına bir kayıt, '#' yorum. */
        fun read(language: Language, input: InputStream): Blocklist {
            val exact = HashSet<String>()
            val prefixes = ArrayList<String>()
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).useLines { lines ->
                for (line in lines) {
                    val s = line.trim()
                    if (s.isEmpty() || s.startsWith("#")) continue
                    val lower = TextRules.lower(s, language)
                    if (lower.endsWith("*")) {
                        if (lower.length > 1) prefixes += lower.dropLast(1)
                    } else {
                        exact += lower
                    }
                }
            }
            return Blocklist(exact, prefixes)
        }
    }
}
