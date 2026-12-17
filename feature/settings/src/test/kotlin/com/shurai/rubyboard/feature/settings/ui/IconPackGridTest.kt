// The icon pack tiles show the design's six glyphs, and every pack can draw them.
// Simge paketi kutucukları tasarımın altı simgesini gösterir ve her paket bunları çizebilir.
package com.shurai.rubyboard.feature.settings.ui

import com.shurai.rubyboard.core.designsystem.icon.IconPacks
import com.shurai.rubyboard.core.designsystem.icon.RubyGlyph
import com.shurai.rubyboard.core.model.IconPack
import com.shurai.rubyboard.core.model.KeyboardSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IconPackGridTest {
    @Test
    fun sampleMatchesDesign() {
        assertEquals(
            listOf(RubyGlyph.SHIFT, RubyGlyph.BACKSPACE, RubyGlyph.RETURN, RubyGlyph.MOOD, RubyGlyph.PASTE, RubyGlyph.SETTINGS),
            ICON_PACK_SAMPLE.flatten(),
        )
    }

    @Test
    fun everyPackDrawsTheSample() {
        IconPack.entries.forEach { pack ->
            ICON_PACK_SAMPLE.flatten().forEach { glyph ->
                assertTrue(IconPacks.icon(pack, glyph).root.size > 0)
            }
        }
    }

    @Test
    fun licencesAreGplCompatible() {
        val allowed = setOf("Apache-2.0", "ISC", "MIT")
        IconPack.entries.forEach { assertTrue(IconPacks.licence(it) in allowed) }
    }

    @Test
    fun defaultPackIsMaterialRounded() {
        assertEquals(IconPack.MATERIAL_ROUNDED, KeyboardSettings().iconPack)
    }
}
