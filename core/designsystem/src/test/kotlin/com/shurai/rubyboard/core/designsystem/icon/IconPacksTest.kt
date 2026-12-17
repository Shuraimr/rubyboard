// Every glyph of every icon pack must parse and build, and packs must really differ.
// Her simge paketindeki her simge ayrıştırılıp kurulabilmeli ve paketler gerçekten farklı olmalı.
package com.shurai.rubyboard.core.designsystem.icon

import androidx.compose.ui.graphics.vector.PathParser
import com.shurai.rubyboard.core.model.IconPack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IconPacksTest {
    private fun path(pack: IconPack, glyph: RubyGlyph) = when (pack) {
        IconPack.MATERIAL_ROUNDED -> materialRoundedPath(glyph)
        IconPack.MATERIAL_SHARP -> materialSharpPath(glyph)
        IconPack.LUCIDE -> lucidePath(glyph)
        IconPack.PHOSPHOR -> phosphorPath(glyph)
    }

    @Test
    fun everyGlyphParsesInEveryPack() {
        IconPack.entries.forEach { pack ->
            RubyGlyph.entries.forEach { glyph ->
                val nodes = PathParser().parsePathString(path(pack, glyph)).toNodes()
                assertTrue("$pack $glyph is empty", nodes.size > 2)
            }
        }
    }

    @Test
    fun iconsAreBuiltOnceAndSized24() {
        IconPack.entries.forEach { pack ->
            RubyGlyph.entries.forEach { glyph ->
                val v = IconPacks.icon(pack, glyph)
                assertSame(v, IconPacks.icon(pack, glyph))
                assertEquals(24f, v.defaultWidth.value)
            }
        }
    }

    @Test
    fun packsUseTheirOwnArtwork() {
        RubyGlyph.entries.forEach { glyph ->
            val paths = IconPack.entries.map { path(it, glyph) }.toSet()
            // Rounded and Sharp may share a glyph whose shape has no corners to vary, but not all four.
            // Rounded ve Sharp köşesi olmayan bir simgede aynı olabilir, dördü birden aynı olamaz.
            assertTrue("$glyph identical in all packs", paths.size >= 3)
        }
        assertNotEquals(materialRoundedPath(RubyGlyph.SHIFT), materialSharpPath(RubyGlyph.SHIFT))
    }

    @Test
    fun activePackFollowsTheme() {
        ActiveIconPack.set(IconPack.LUCIDE)
        assertSame(IconPacks.icon(IconPack.LUCIDE, RubyGlyph.SHIFT), KeyboardIcons.ShiftOutline)
        assertSame(IconPacks.icon(IconPack.LUCIDE, RubyGlyph.PASTE), PanelIcons.ContentPaste)
        ActiveIconPack.set(IconPack.MATERIAL_ROUNDED)
        assertSame(IconPacks.icon(IconPack.MATERIAL_ROUNDED, RubyGlyph.SHIFT), KeyboardIcons.ShiftOutline)
    }
}
