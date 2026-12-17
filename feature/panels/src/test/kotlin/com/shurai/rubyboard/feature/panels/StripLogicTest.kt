// Strip animation keys, new-clip dot, OTP grouping, surface opacity, search X, clip masking. / Şerit animasyon anahtarı, yeni kopya noktası,
// OTP gruplama, yüzey opaklığı.
package com.shurai.rubyboard.feature.panels

import com.shurai.rubyboard.core.model.ClipItem
import com.shurai.rubyboard.core.model.KeyAction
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


    @Test fun stripSurfaceSolidOnThemeTranslucentButReadableOnImage() {
        assertEquals(1f, stripSurfaceAlpha(null), 0f)
        assertEquals(1f, stripSurfaceAlpha(KeyboardSettings(keyOpacityPercent = 40)), 0f)
        val img = { p: Int -> stripSurfaceAlpha(KeyboardSettings(background = KeyboardBackground.IMAGE, keyOpacityPercent = p)) }
        assertEquals(STRIP_MIN_IMAGE_ALPHA, img(40), 1e-6f)
        assertEquals(0.85f, img(85), 1e-6f)
        // Never fully opaque over a picture. / Resmin üstünde hiç tam opak değil.
        assertEquals(STRIP_MAX_IMAGE_ALPHA, img(100), 1e-6f)
    }

    @Test fun searchXClearsFirstThenCloses() {
        assertEquals(KeyAction.StartEmojiSearch, emojiSearchClearAction("kalp"))
        assertEquals(KeyAction.StartEmojiSearch, emojiSearchClearAction(" "))
        assertEquals(KeyAction.StopEmojiSearch, emojiSearchClearAction(""))
    }

    @Test fun onlySensitiveUnrevealedClipsAreMasked() {
        val normal = ClipItem(1, "a", 0)
        val secret = ClipItem(2, "hunter2", 0, sensitive = true)
        assertFalse(isMasked(normal, revealed = false))
        assertTrue(isMasked(secret, revealed = false))
        assertFalse(isMasked(secret, revealed = true))
        assertFalse(CLIP_MASK.contains("h"))
    }

    @Test fun stripModePriorities() {
        val sug = StripContent.Suggestions(listOf(Suggestion("merhaba")))
        val offer = StripContent.ClipboardOffer("x")
        val header = StripContent.PanelHeader(Panel.CLIPBOARD)
        assertEquals(StripMode.IDLE, stripMode(StripContent.Toolbar, hasSelection = false, toolsOpen = false))
        assertEquals(StripMode.SUGGESTIONS, stripMode(sug, hasSelection = false, toolsOpen = false))
        // An empty list is idle, not a blank row. / Boş liste boş satır değil, boşta.
        assertEquals(StripMode.IDLE, stripMode(StripContent.Suggestions(emptyList()), hasSelection = false, toolsOpen = false))
        assertEquals(StripMode.OFFER, stripMode(offer, hasSelection = false, toolsOpen = false))
        // Selection replaces idle chips and suggestions, not a clip offer. / Seçim boşta ve önerilerin yerini alır, pano önerisinin değil.
        assertEquals(StripMode.SELECTION, stripMode(StripContent.Toolbar, hasSelection = true, toolsOpen = false))
        assertEquals(StripMode.SELECTION, stripMode(sug, hasSelection = true, toolsOpen = false))
        assertEquals(StripMode.OFFER, stripMode(offer, hasSelection = true, toolsOpen = false))
        // "⋯" wins over every context, a panel header over everything. / "⋯" her bağlamı geçer, panel başlığı her şeyi.
        assertEquals(StripMode.TOOLS, stripMode(offer, hasSelection = true, toolsOpen = true))
        assertEquals(StripMode.HEADER, stripMode(header, hasSelection = true, toolsOpen = true))
    }

    @Test fun stripModeKeySeparatesHeaders() {
        val h1 = stripModeKey(StripMode.HEADER, StripContent.PanelHeader(Panel.CLIPBOARD))
        val h2 = stripModeKey(StripMode.HEADER, StripContent.PanelHeader(Panel.TEXT_EDIT))
        assertNotEquals(h1, h2)
        assertEquals(
            stripModeKey(StripMode.SUGGESTIONS, StripContent.Suggestions(listOf(Suggestion("a")))),
            stripModeKey(StripMode.SUGGESTIONS, StripContent.Suggestions(listOf(Suggestion("b")))),
        )
    }

    @Test fun clipChipCountHidesZeroAndOff() {
        assertEquals(3, clipChipCount(3, historyOn = true))
        assertEquals(null, clipChipCount(0, historyOn = true))
        assertEquals(null, clipChipCount(3, historyOn = false))
    }

    @Test fun suggestionChipOrderAutocorrectFirstVerbatimLast() {
        val auto = Suggestion("merhaba", isAutoCorrect = true)
        val verb = Suggestion("merh", isVerbatim = true)
        val other = Suggestion("merhabalar")
        assertEquals(listOf(auto, other, verb), suggestionChipOrder(listOf(verb, other, auto)))
        assertEquals(listOf(other, verb), suggestionChipOrder(listOf(verb, other, Suggestion(" "), other)))
        assertTrue(suggestionChipOrder(emptyList()).isEmpty())
    }

    @Test fun chipStyles() {
        assertEquals(ChipStyle.TONAL, suggestionChipStyle(Suggestion("merhaba", isAutoCorrect = true)))
        assertEquals(ChipStyle.OUTLINED, suggestionChipStyle(Suggestion("merhabalar")))
        assertEquals(ChipStyle.OUTLINED, suggestionChipStyle(Suggestion("merh", isVerbatim = true)))
        assertEquals(CompactWord.AUTOCORRECT, compactWord(Suggestion("merhaba", isAutoCorrect = true)))
        assertEquals(CompactWord.PLAIN, compactWord(Suggestion("merhabalar")))
        assertEquals(CompactWord.VERBATIM, compactWord(Suggestion("merh", isVerbatim = true)))
    }

    @Test fun clipSearchXClearsFirstThenGoesBack() {
        assertEquals(KeyAction.StartClipSearch, clipSearchClearAction("rap"))
        assertEquals(KeyAction.StopClipInput, clipSearchClearAction(""))
    }

    @Test fun editLineShowsLineBreaks() {
        assertEquals("a⏎b⏎c", editLine("a\nb\r\nc"))
    }
}
