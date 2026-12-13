package com.shurai.rubyboard.ime

import com.shurai.rubyboard.core.model.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextOpsTest {
    @Test fun deletesWholeWordsWithTrailingSpace() {
        assertEquals("dünya ".length, TextOps.charsForWords("merhaba dünya ", 1))
        assertEquals("merhaba dünya".length, TextOps.charsForWords("merhaba dünya", 2))
        assertEquals("ok.".length - 2, TextOps.charsForWords("ok.", 1))
    }

    @Test fun deletingMoreWordsThanExistTakesAll() {
        assertEquals(5, TextOps.charsForWords("selam", 3))
    }

    @Test fun previousWordSkipsSpaces() {
        assertEquals("nasılsın", TextOps.previousWord("merhaba nasılsın "))
        assertNull(TextOps.previousWord("   "))
    }

    @Test fun sentenceStartAfterPeriodSpace() {
        assertTrue(TextOps.sentenceStart(""))
        assertTrue(TextOps.sentenceStart("Bitti. "))
        assertFalse(TextOps.sentenceStart("Bitti."))
        assertFalse(TextOps.sentenceStart("kelime "))
    }

    @Test fun turkishCapitalize() {
        assertEquals("İstanbul", TextOps.capitalize("istanbul", Language.TR))
        assertEquals("Istanbul", TextOps.capitalize("istanbul", Language.EN))
    }
}
