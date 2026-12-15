// Pure helpers of the clipboard panel: what a clip is (link, e-mail, phone, one-time code) and how old it is.
// Why pure: both are unit-tested and run per card, so they must be cheap and free of Android types.
// Pano panelinin saf yardımcıları: bir kopyanın ne olduğu (bağlantı, e-posta, telefon, tek kullanımlık kod) ve yaşı.
// Neden saf: ikisi de birim testli ve her kartta çalışır; ucuz ve Android türsüz olmalı.
package com.shurai.rubyboard.feature.panels

import com.shurai.rubyboard.core.model.ClipItem

enum class ClipType { TEXT, LINK, EMAIL, PHONE, CODE }

/**
 * @param value the useful part to paste on its own (the bare code of an SMS, the URL), or null if it is
 * the whole text. / Tek başına yapıştırılacak yararlı kısım (SMS'teki kod, URL); metnin tamamıysa null.
 */
data class ClipInfo(val type: ClipType, val value: String? = null)

private val EMAIL = Regex("""^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$""")
private val URL_SCHEME = Regex("""^(https?|ftp)://\S+$""", RegexOption.IGNORE_CASE)
private val URL_BARE = Regex("""^(www\.)?[A-Za-z0-9\-]+(\.[A-Za-z0-9\-]+)*\.[A-Za-z]{2,}(:\d+)?(/\S*)?$""")
private val URL_INSIDE = Regex("""(https?://|www\.)\S+""", RegexOption.IGNORE_CASE)
private val PHONE = Regex("""^\+?[\d\s().\-]{7,20}$""")
private val CODE_ONLY = Regex("""^[0-9]{4,8}$|^[0-9]{3}[\s\-][0-9]{3}$""")
private val CODE_ALNUM = Regex("""^(?=.*\d)[A-Z0-9]{5,8}$""")
private val CODE_IN_TEXT = Regex("""(?<!\d)(?<!\d[.,:/])(\d{4,8}|\d{3}[\s\-]\d{3})(?!\d)(?![.,:/]\d)""")

// Words that mark an SMS / e-mail as carrying a one-time code (TR + EN, folded).
// Bir SMS'in / e-postanın tek kullanımlık kod taşıdığını gösteren kelimeler (TR + EN, katlanmış).
private val CODE_WORDS = listOf(
    "kod", "sifre", "dogrulama", "onay kodu", "tek kullanimlik", "otp",
    "code", "passcode", "verification", "pin",
)

/** Classifies a clip. / Bir kopyayı sınıflandırır. */
fun detectClip(text: String): ClipInfo {
    val t = text.trim()
    if (t.isEmpty()) return ClipInfo(ClipType.TEXT)
    val singleLine = '\n' !in t

    if (singleLine && ' ' !in t) {
        if (EMAIL.matches(t)) return ClipInfo(ClipType.EMAIL)
        if (URL_SCHEME.matches(t)) return ClipInfo(ClipType.LINK)
        if (CODE_ONLY.matches(t)) return ClipInfo(ClipType.CODE)
        if (URL_BARE.matches(t) && !t.first().isDigit() && looksLikeHost(t)) return ClipInfo(ClipType.LINK)
        if (CODE_ALNUM.matches(t)) return ClipInfo(ClipType.CODE)
    }
    if (singleLine && CODE_ONLY.matches(t)) return ClipInfo(ClipType.CODE, t.filter { it.isDigit() })
    if (singleLine && PHONE.matches(t)) {
        val digits = t.count { it.isDigit() }
        if (digits in 7..15) return ClipInfo(ClipType.PHONE)
    }

    // A message that contains a one-time code: offer the bare code.
    // Tek kullanımlık kod içeren mesaj: yalnız kodu öner.
    val folded = foldForSearch(t)
    if (t.length <= 400 && CODE_WORDS.any { it in folded }) {
        val m = CODE_IN_TEXT.findAll(t).map { it.value }.filterNot { looksLikeYearOrTime(it) }.toList()
        if (m.size == 1) return ClipInfo(ClipType.CODE, m[0].filter { it.isDigit() })
    }
    // Text that carries a single link: label it, keep the whole text as the paste.
    // Tek bağlantı taşıyan metin: etiketle, yapıştırılan yine metnin tamamı.
    val links = URL_INSIDE.findAll(t).toList()
    if (links.size == 1 && links[0].value.length >= t.length * 0.6) {
        return ClipInfo(ClipType.LINK, links[0].value.trimEnd('.', ',', ')', '!', '?'))
    }
    return ClipInfo(ClipType.TEXT)
}

// Bare "name.ext" is a link only with www., a path, or a common TLD ("rapor.pdf" is not a link).
// Çıplak "ad.uzantı" yalnız www., yol ya da yaygın bir TLD ile bağlantıdır ("rapor.pdf" değildir).
private val COMMON_TLDS = setOf(
    "com", "org", "net", "tr", "io", "dev", "app", "edu", "gov", "co", "me", "info", "de", "uk", "eu",
    "ai", "fr", "nl", "us", "tv", "ly", "gl", "gg", "xyz", "site", "online", "shop", "blog", "news",
)

private fun looksLikeHost(t: String): Boolean {
    if (t.startsWith("www.", ignoreCase = true) || '/' in t) return true
    val host = t.substringBefore(':')
    return host.substringAfterLast('.').lowercase() in COMMON_TLDS
}

private fun looksLikeYearOrTime(s: String): Boolean {
    if (s.length != 4) return false
    val n = s.toIntOrNull() ?: return false
    return n in 1900..2099
}

/** How old a clip is, for "şimdi", "3 dk", "2 sa", "dün". / Kopyanın yaşı. */
sealed interface RelativeTime {
    data object Now : RelativeTime
    data class Minutes(val n: Int) : RelativeTime
    data class Hours(val n: Int) : RelativeTime
    data class Days(val n: Int) : RelativeTime
}

fun relativeTime(nowMs: Long, timeMs: Long): RelativeTime {
    val sec = ((nowMs - timeMs).coerceAtLeast(0)) / 1000
    return when {
        sec < 60 -> RelativeTime.Now
        sec < 3600 -> RelativeTime.Minutes((sec / 60).toInt())
        sec < 86_400 -> RelativeTime.Hours((sec / 3600).toInt())
        else -> RelativeTime.Days((sec / 86_400).toInt())
    }
}

/**
 * Short preview: whitespace runs collapsed (but line breaks kept up to [maxLines]), capped length so a
 * 1 MB paste does not get laid out in full.
 * Kısa önizleme: boşluklar sıkıştırılır (satır sonları [maxLines]'a kadar korunur), uzunluk sınırlanır ki
 * 1 MB'lık yapıştırma baştan sona yerleştirilmesin.
 */
fun clipPreview(text: String, maxLines: Int = 3, maxChars: Int = 300): String {
    val head = if (text.length > maxChars * 2) text.substring(0, maxChars * 2) else text
    val lines = head.lineSequence().map { it.trim().replace(Regex("\\s+"), " ") }.filter { it.isNotEmpty() }
        .take(maxLines).toList()
    val joined = lines.joinToString("\n")
    return if (joined.length > maxChars) joined.substring(0, maxChars) + "…" else joined
}

/** Quick filters of the clipboard panel. / Pano panelinin hızlı süzgeçleri. */
enum class ClipFilter { ALL, PINNED, LINKS, CODES }

/**
 * Applies a quick filter and a search query (case- and Turkish-accent-insensitive, so "sifre" finds "Şifre").
 * Sensitive clips are only matched on their type, never on their hidden text, so a search cannot reveal them.
 * Order is kept: the caller already sorts.
 * Hızlı süzgeç ve arama sorgusu uygular (büyük/küçük harf ve Türkçe işaretten bağımsız; "sifre" "Şifre"yi bulur).
 * Hassas kopyalar gizli metinleriyle değil, yalnız türleriyle eşleşir; arama onları açığa çıkaramaz.
 * Sıra korunur: çağıran zaten sıralar.
 */
fun filterClips(
    items: List<ClipItem>,
    filter: ClipFilter = ClipFilter.ALL,
    query: String = "",
    classify: (String) -> ClipInfo = ::detectClip,
): List<ClipItem> {
    val q = foldForSearch(query.trim())
    return items.filter { item ->
        val typeOk = when (filter) {
            ClipFilter.ALL -> true
            ClipFilter.PINNED -> item.pinned
            ClipFilter.LINKS -> classify(item.text).type == ClipType.LINK
            ClipFilter.CODES -> item.sensitive || classify(item.text).type == ClipType.CODE
        }
        typeOk && (q.isEmpty() || (!item.sensitive && q in foldForSearch(item.text)))
    }
}
