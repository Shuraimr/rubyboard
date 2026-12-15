// Clipboard quick filters and search. / Pano hızlı süzgeçleri ve arama.
package com.shurai.rubyboard.feature.panels

import com.shurai.rubyboard.core.model.ClipItem
import org.junit.Assert.assertEquals
import org.junit.Test

class ClipFilterTest {
    private val clips = listOf(
        ClipItem(1, "Haftalık rapor her cuma", 50, pinned = true),
        ClipItem(2, "https://ornek.org/rapor", 40),
        ClipItem(3, "Doğrulama kodunuz 482913.", 30),
        ClipItem(4, "Şifre: Hunter2!", 20, sensitive = true),
        ClipItem(5, "ali@ornek.com", 10),
    )
    private fun ids(list: List<ClipItem>) = list.map { it.id }

    @Test fun quickFilters() {
        assertEquals(listOf(1L, 2, 3, 4, 5), ids(filterClips(clips)))
        assertEquals(listOf(1L), ids(filterClips(clips, ClipFilter.PINNED)))
        assertEquals(listOf(2L), ids(filterClips(clips, ClipFilter.LINKS)))
        // Codes: detected OTPs and every sensitive clip. / Kodlar: algılanan OTP'ler ve tüm hassas kopyalar.
        assertEquals(listOf(3L, 4), ids(filterClips(clips, ClipFilter.CODES)))
    }

    @Test fun searchFoldsCaseAndTurkishLetters() {
        assertEquals(listOf(1L, 2), ids(filterClips(clips, query = "RAPOR")))
        assertEquals(listOf(1L), ids(filterClips(clips, query = "haftalik")))
        assertEquals(listOf(3L), ids(filterClips(clips, query = "dogrulama")))
        assertEquals(listOf(1L, 2, 3, 4, 5), ids(filterClips(clips, query = "  ")))
    }

    @Test fun searchNeverMatchesHiddenText() {
        assertEquals(emptyList<Long>(), ids(filterClips(clips, query = "hunter")))
        assertEquals(emptyList<Long>(), ids(filterClips(clips, query = "sifre")))
    }

    @Test fun filterAndQueryCombine() {
        assertEquals(listOf(2L), ids(filterClips(clips, ClipFilter.LINKS, "rapor")))
        assertEquals(emptyList<Long>(), ids(filterClips(clips, ClipFilter.PINNED, "ornek")))
    }
}
