// Icons of the key area (Figma KB1), resolved through the active icon pack (Figma T5-5).
// Tuş alanının simgeleri (Figma KB1); etkin simge paketi (Figma T5-5) üzerinden çözülür.
package com.shurai.rubyboard.core.designsystem.icon

import androidx.compose.ui.graphics.vector.ImageVector
import com.shurai.rubyboard.core.model.IconPack

/**
 * Every property reads the active pack, which RubyTheme(iconPack = …) sets; read inside composition, a pack change
 * recomposes the caller. Property names are unchanged so feature modules need no edits. For a specific pack use
 * [get] or [IconPacks.icon].
 *
 * Her özellik RubyTheme(iconPack = …) ile ayarlanan etkin paketi okur; kompozisyonda okunursa paket değişince çağıran
 * yeniden çizilir. Özellik adları aynı kaldı, özellik modüllerinde değişiklik gerekmez. Belirli bir paket için [get]
 * ya da [IconPacks.icon].
 */
object KeyboardIcons {
    val Backspace: ImageVector get() = IconPacks.active(RubyGlyph.BACKSPACE)

    /** Shift off: outline arrow. / Shift kapalı: çerçeve ok. */
    val ShiftOutline: ImageVector get() = IconPacks.active(RubyGlyph.SHIFT)

    /** Shift for one letter: solid arrow. / Tek harf için shift: dolu ok. */
    val ShiftFilled: ImageVector get() = IconPacks.active(RubyGlyph.SHIFT_ONCE)

    val CapsLock: ImageVector get() = IconPacks.active(RubyGlyph.CAPS_LOCK)

    val KeyboardReturn: ImageVector get() = IconPacks.active(RubyGlyph.RETURN)

    val Search: ImageVector get() = IconPacks.active(RubyGlyph.SEARCH)

    val Send: ImageVector get() = IconPacks.active(RubyGlyph.SEND)

    val ArrowForward: ImageVector get() = IconPacks.active(RubyGlyph.ARROW_FORWARD)

    val ArrowBack: ImageVector get() = IconPacks.active(RubyGlyph.ARROW_BACK)

    val Done: ImageVector get() = IconPacks.active(RubyGlyph.CHECK)

    val Mood: ImageVector get() = IconPacks.active(RubyGlyph.MOOD)

    val Language: ImageVector get() = IconPacks.active(RubyGlyph.LANGUAGE)

    val KeyboardHide: ImageVector get() = IconPacks.active(RubyGlyph.KEYBOARD_HIDE)

    val Mic: ImageVector get() = IconPacks.active(RubyGlyph.MIC)

    val SpaceBar: ImageVector get() = IconPacks.active(RubyGlyph.SPACE_BAR)

    val OpenInFull: ImageVector get() = IconPacks.active(RubyGlyph.OPEN_IN_FULL)

    val SwapHoriz: ImageVector get() = IconPacks.active(RubyGlyph.SWAP_HORIZ)

    val ChevronLeft: ImageVector get() = IconPacks.active(RubyGlyph.CHEVRON_LEFT)

    val ChevronRight: ImageVector get() = IconPacks.active(RubyGlyph.CHEVRON_RIGHT)

    /** Same glyphs from an explicit pack (previews). / Aynı simgeler, belirli bir paketten (önizlemeler). */
    fun get(pack: IconPack): PackIcons = PackIcons(pack)

    class PackIcons internal constructor(private val pack: IconPack) {
        private fun g(glyph: RubyGlyph) = IconPacks.icon(pack, glyph)
        val Backspace: ImageVector get() = g(RubyGlyph.BACKSPACE)
        val ShiftOutline: ImageVector get() = g(RubyGlyph.SHIFT)
        val ShiftFilled: ImageVector get() = g(RubyGlyph.SHIFT_ONCE)
        val CapsLock: ImageVector get() = g(RubyGlyph.CAPS_LOCK)
        val KeyboardReturn: ImageVector get() = g(RubyGlyph.RETURN)
        val Search: ImageVector get() = g(RubyGlyph.SEARCH)
        val Send: ImageVector get() = g(RubyGlyph.SEND)
        val ArrowForward: ImageVector get() = g(RubyGlyph.ARROW_FORWARD)
        val ArrowBack: ImageVector get() = g(RubyGlyph.ARROW_BACK)
        val Done: ImageVector get() = g(RubyGlyph.CHECK)
        val Mood: ImageVector get() = g(RubyGlyph.MOOD)
        val Language: ImageVector get() = g(RubyGlyph.LANGUAGE)
        val SpaceBar: ImageVector get() = g(RubyGlyph.SPACE_BAR)
        val ChevronLeft: ImageVector get() = g(RubyGlyph.CHEVRON_LEFT)
        val ChevronRight: ImageVector get() = g(RubyGlyph.CHEVRON_RIGHT)
    }
}
