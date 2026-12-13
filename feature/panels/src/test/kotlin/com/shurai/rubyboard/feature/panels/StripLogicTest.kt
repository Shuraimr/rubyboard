// Strip animation keys, new-clip dot, OTP grouping, surface opacity. / Şerit animasyon anahtarı, yeni kopya noktası,
// OTP gruplama, yüzey opaklığı.
package com.shurai.rubyboard.feature.panels

import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Panel
import com.shurai.rubyboard.core.model.StripContent
import com.shurai.rubyboard.core.model.Suggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StripLogicTest {
    @Test fun stripKeyIgnoresSuggestionData() {
        val a = StripContent.Suggestions(listOf(Suggestion("merhaba")))
        val b = StripContent.Suggestions(listOf(Suggestion("merhabalar"), Suggestion("mer", isVerbatim = true)))
        assertEquals(stripKey(a), stripKey(b))
        assertEquals(stripKey(StripContent.ClipboardOffer("a")), stripKey(StripContent.ClipboardOffer("b")))
    }

    @Test fun stripKeySeparatesKindsAndPanels() {
        val keys = listOf(
            StripContent.Toolbar,
            StripContent.Suggestions(emptyList()),
            StripContent.ClipboardOffer("x"),
            StripContent.PanelHeader(Panel.CLIPBOARD),
            StripContent.PanelHeader(Panel.TEXT_EDIT),
        ).map(::stripKey)
        assertEquals(keys.size, keys.toSet().size)
        assertNotEquals(stripKey(StripContent.PanelHeader(Panel.EMOJI)), stripKey(StripContent.PanelHeader(Panel.LANGUAGES)))
    }

    @Test fun newClipDotLifecycle() {
        val t = NewClipTracker()
        assertFalse(t.update(StripContent.Toolbar, null))
        assertTrue(t.update(StripContent.ClipboardOffer("kod 1234"), null))
        // Dismissed offer: the clip is still unseen. / Kapatılan öneri: kopya hâlâ görülmedi.
        assertTrue(t.update(StripContent.Toolbar, null))
        assertTrue(t.update(StripContent.Suggestions(emptyList()), null))
        // Opening the clipboard panel clears it. / Pano panelini açmak siler.
        assertFalse(t.update(StripContent.PanelHeader(Panel.CLIPBOARD), Panel.CLIPBOARD))
        assertFalse(t.update(StripContent.Toolbar, null))
        // The same offer shown again is not new; a different clip is. / Aynı öneri yeni değil; farklı kopya yeni.
        assertFalse(t.update(StripContent.ClipboardOffer("kod 1234"), null))
        assertTrue(t.update(StripContent.ClipboardOffer("başka"), null))
    }

    @Test fun otherPanelsDoNotClearDot() {
        val t = NewClipTracker()
        t.update(StripContent.ClipboardOffer("x"), null)
        assertTrue(t.update(StripContent.PanelHeader(Panel.EMOJI), Panel.EMOJI))
    }

    @Test fun otpGrouping() {
        assertEquals("482 913", otpDisplay("482913"))
        assertEquals("1234 5678", otpDisplay("12345678"))
        assertEquals("482 913", otpDisplay("482-913"))
        assertEquals("1234", otpDisplay("1234"))
        assertEquals("12345", otpDisplay("12345"))
        // Letter codes are shown as they are. / Harfli kodlar olduğu gibi gösterilir.
        assertEquals("AB12CD", otpDisplay("AB12CD"))
    }

    @Test fun surfaceAlphaOnlyForImage() {
        assertEquals(1f, surfaceAlpha(null), 0f)
        assertEquals(1f, surfaceAlpha(KeyboardSettings(keyOpacityPercent = 50)), 0f)
        assertEquals(0.5f, surfaceAlpha(KeyboardSettings(background = KeyboardBackground.IMAGE, keyOpacityPercent = 50)), 1e-6f)
        // Clamped to the setting's 40..100 range. / Ayarın 40..100 aralığına sıkıştırılır.
        assertEquals(0.4f, surfaceAlpha(KeyboardSettings(background = KeyboardBackground.IMAGE, keyOpacityPercent = 5)), 1e-6f)
        assertEquals(1f, surfaceAlpha(KeyboardSettings(background = KeyboardBackground.IMAGE, keyOpacityPercent = 140)), 0f)
    }

    @Test fun centreFirstPutsBestInMiddle() {
        assertEquals(listOf("b", "a", "c"), centreFirst(listOf("a", "b", "c")))
        assertEquals(listOf(null, "a", null), centreFirst(listOf("a")))
    }
}
