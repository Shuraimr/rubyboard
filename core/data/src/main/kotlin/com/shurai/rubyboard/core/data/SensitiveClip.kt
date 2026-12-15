// Guesses whether a clip is a one-time code or a password when the source app did not mark it
// (EXTRA_IS_SENSITIVE exists only from API 33 and many apps never set it).
// Why so strict: a false positive makes a normal clip vanish from history after 20 s, so only clips that
// look like nothing else count: a bare 4–8 digit code, or a single token mixing all four character classes.
// Kaynak uygulama işaretlemediğinde bir kopyanın tek kullanımlık kod ya da şifre olup olmadığını tahmin eder
// (EXTRA_IS_SENSITIVE yalnız API 33'ten beri var ve çoğu uygulama hiç koymaz).
// Neden bu kadar sıkı: yanlış pozitif, normal bir kopyayı 20 sn sonra geçmişten siler; bu yüzden yalnız başka
// hiçbir şeye benzemeyenler sayılır: çıplak 4–8 haneli kod ya da dört karakter sınıfını da karıştıran tek parça.
package com.shurai.rubyboard.core.data

internal object SensitiveClip {
    private val OTP = Regex("""^\d{4,8}$|^\d{3}[\s\-]\d{3}$""")
    private val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[A-Za-z]{2,}$""")

    fun looksSensitive(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return false
        if (OTP.matches(t)) return !looksLikeYear(t)
        return looksLikePassword(t)
    }

    private fun looksLikeYear(t: String): Boolean = t.length == 4 && t.toInt() in 1900..2099

    private fun looksLikePassword(t: String): Boolean {
        if (t.length !in 8..64 || t.any { it.isWhitespace() }) return false
        // Links, e-mails and paths are tokens with symbols too, but not secrets.
        // Bağlantı, e-posta ve yollar da simgeli tek parçadır ama sır değildir.
        if ("://" in t || t.startsWith("www.", ignoreCase = true) || EMAIL.matches(t) || t.count { it == '/' } > 1) return false
        val lower = t.any { it.isLowerCase() }
        val upper = t.any { it.isUpperCase() }
        val digit = t.any { it.isDigit() }
        val symbol = t.any { !it.isLetterOrDigit() }
        return lower && upper && digit && symbol
    }
}
