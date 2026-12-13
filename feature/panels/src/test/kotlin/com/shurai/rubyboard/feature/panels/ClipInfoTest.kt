// Clipboard type detection, preview and relative time. / Pano tür algılama, önizleme ve göreli zaman.
package com.shurai.rubyboard.feature.panels

import org.junit.Assert.assertEquals
import org.junit.Test

class ClipInfoTest {
    private fun type(s: String) = detectClip(s).type

    @Test fun links() {
        assertEquals(ClipType.LINK, type("https://ornek.org/rapor/2026"))
        assertEquals(ClipType.LINK, type("ornek.org/rapor/2026"))
        assertEquals(ClipType.LINK, type("www.ornek.com"))
        assertEquals(ClipType.LINK, type("github.com"))
        assertEquals(ClipType.TEXT, type("rapor.pdf"))
        assertEquals(ClipType.LINK, type("Bak: https://ornek.org/a"))
    }

    @Test fun emails() {
        assertEquals(ClipType.EMAIL, type("ali.veli@ornek.com.tr"))
        assertEquals(ClipType.TEXT, type("ali@"))
    }

    @Test fun phones() {
        assertEquals(ClipType.PHONE, type("+90 532 123 45 67"))
        assertEquals(ClipType.PHONE, type("0532 123 45 67"))
        assertEquals(ClipType.PHONE, type("(212) 555-0100"))
    }

    @Test fun codes() {
        assertEquals(ClipInfo(ClipType.CODE), detectClip("482913"))
        assertEquals(ClipInfo(ClipType.CODE, "482913"), detectClip("482 913"))
        assertEquals(
            ClipInfo(ClipType.CODE, "482913"),
            detectClip("Doğrulama kodunuz 482913. Kimseyle paylaşmayın."),
        )
        assertEquals(
            ClipInfo(ClipType.CODE, "7731"),
            detectClip("Your verification code is 7731"),
        )
        // A year next to a code word is not the code. / Kod kelimesinin yanındaki yıl kod değildir.
        assertEquals(ClipType.TEXT, type("Kod 2026 yılında yazıldı"))
        assertEquals(ClipType.TEXT, type("Toplantı 15:30'da"))
    }

    @Test fun plainText() {
        assertEquals(ClipType.TEXT, type("Çarşamba akşamı uygunum"))
        assertEquals(ClipType.TEXT, type(""))
        assertEquals(ClipType.TEXT, type("3.14159"))
    }

    @Test fun relativeTimes() {
        val now = 10_000_000_000L
        assertEquals(RelativeTime.Now, relativeTime(now, now - 5_000))
        assertEquals(RelativeTime.Now, relativeTime(now, now + 5_000)) // clock skew / saat kayması
        assertEquals(RelativeTime.Minutes(3), relativeTime(now, now - 3 * 60_000 - 10_000))
        assertEquals(RelativeTime.Hours(2), relativeTime(now, now - 2 * 3_600_000L))
        assertEquals(RelativeTime.Days(1), relativeTime(now, now - 86_400_000L))
    }

    @Test fun preview() {
        assertEquals("a b\nc\nd", clipPreview("  a   b \n\n c\nd\ne"))
        assertEquals(301, clipPreview("x".repeat(1000)).length)
    }

    @Test fun centreFirstOrder() {
        assertEquals(listOf("b", "a", "c"), centreFirst(listOf("a", "b", "c")))
        assertEquals(listOf(null, "a", null), centreFirst(listOf("a")))
    }
}
