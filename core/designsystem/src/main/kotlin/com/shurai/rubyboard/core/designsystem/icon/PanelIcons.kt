// Icons of the top strip and the panels (emoji, clipboard, text editing, languages), resolved through the active
// icon pack (Figma T5-5). Why a separate object: RubyIcons is shared with the launcher family and the settings app.
// Üst şerit ve panellerin (emoji, pano, metin düzenleme, diller) simgeleri; etkin simge paketi (Figma T5-5) üzerinden
// çözülür. Neden ayrı nesne: RubyIcons launcher ailesi ve ayarlar uygulamasıyla ortak.
package com.shurai.rubyboard.core.designsystem.icon

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Property names are unchanged; each reads the active pack (see KeyboardIcons). Incognito stays a single Material
 * Design Icons path (Pictogrammers, Apache-2.0) because incognito mode is being removed and no pack needs it.
 * Özellik adları aynı; her biri etkin paketi okur (bkz. KeyboardIcons). Incognito tek bir Material Design Icons yolu
 * (Pictogrammers, Apache-2.0) olarak kalır, çünkü gizli mod kaldırılıyor ve hiçbir pakete gerekmiyor.
 */
object PanelIcons {
    val Settings: ImageVector get() = IconPacks.active(RubyGlyph.SETTINGS)
    val Mic: ImageVector get() = IconPacks.active(RubyGlyph.MIC)
    val Delete: ImageVector get() = IconPacks.active(RubyGlyph.DELETE)
    val Close: ImageVector get() = IconPacks.active(RubyGlyph.CLOSE)
    val Search: ImageVector get() = IconPacks.active(RubyGlyph.SEARCH)
    val Check: ImageVector get() = IconPacks.active(RubyGlyph.CHECK)
    val ArrowBack: ImageVector get() = IconPacks.active(RubyGlyph.ARROW_BACK)
    val GridView: ImageVector get() = IconPacks.active(RubyGlyph.GRID_VIEW)
    val Language: ImageVector get() = IconPacks.active(RubyGlyph.LANGUAGE)
    val Recent: ImageVector get() = IconPacks.active(RubyGlyph.HISTORY)
    val Phone: ImageVector get() = IconPacks.active(RubyGlyph.PHONE)
    val VisibilityOff: ImageVector get() = IconPacks.active(RubyGlyph.VISIBILITY_OFF)
    val Undo: ImageVector get() = IconPacks.active(RubyGlyph.UNDO)
    val Redo: ImageVector get() = IconPacks.active(RubyGlyph.REDO)
    val ContentPaste: ImageVector get() = IconPacks.active(RubyGlyph.PASTE)
    val ContentCopy: ImageVector get() = IconPacks.active(RubyGlyph.COPY)
    val ContentCut: ImageVector get() = IconPacks.active(RubyGlyph.CUT)
    val SelectAll: ImageVector get() = IconPacks.active(RubyGlyph.SELECT_ALL)
    val PushPin: ImageVector get() = IconPacks.active(RubyGlyph.PIN)
    val PushPinOutline: ImageVector get() = IconPacks.active(RubyGlyph.PIN_OUTLINE)
    val TextFields: ImageVector get() = IconPacks.active(RubyGlyph.TEXT_FIELDS)
    val Mood: ImageVector get() = IconPacks.active(RubyGlyph.MOOD)
    val OneHanded: ImageVector get() = IconPacks.active(RubyGlyph.ONE_HANDED)
    val ArrowLeft: ImageVector get() = IconPacks.active(RubyGlyph.CHEVRON_LEFT)
    val ArrowRight: ImageVector get() = IconPacks.active(RubyGlyph.CHEVRON_RIGHT)
    val ArrowUp: ImageVector get() = IconPacks.active(RubyGlyph.CHEVRON_UP)
    val KeyboardArrowDown: ImageVector get() = IconPacks.active(RubyGlyph.CHEVRON_DOWN)
    val FirstPage: ImageVector get() = IconPacks.active(RubyGlyph.FIRST_PAGE)
    val LastPage: ImageVector get() = IconPacks.active(RubyGlyph.LAST_PAGE)
    val Backspace: ImageVector get() = IconPacks.active(RubyGlyph.BACKSPACE)
    val Keyboard: ImageVector get() = IconPacks.active(RubyGlyph.KEYBOARD)
    val MoreHoriz: ImageVector get() = IconPacks.active(RubyGlyph.MORE_HORIZ)
    val DeleteSweep: ImageVector get() = IconPacks.active(RubyGlyph.DELETE_SWEEP)
    val Link: ImageVector get() = IconPacks.active(RubyGlyph.LINK)
    val Mail: ImageVector get() = IconPacks.active(RubyGlyph.MAIL)
    val Key: ImageVector get() = IconPacks.active(RubyGlyph.KEY)
    val Pets: ImageVector get() = IconPacks.active(RubyGlyph.PETS)
    val Restaurant: ImageVector get() = IconPacks.active(RubyGlyph.RESTAURANT)
    val DirectionsCar: ImageVector get() = IconPacks.active(RubyGlyph.CAR)
    val EmojiEvents: ImageVector get() = IconPacks.active(RubyGlyph.TROPHY)
    val Lightbulb: ImageVector get() = IconPacks.active(RubyGlyph.LIGHTBULB)
    val Tag: ImageVector get() = IconPacks.active(RubyGlyph.TAG)
    val Flag: ImageVector get() = IconPacks.active(RubyGlyph.FLAG)
    val ChevronLeft: ImageVector get() = IconPacks.active(RubyGlyph.CHEVRON_LEFT)
    val ChevronRight: ImageVector get() = IconPacks.active(RubyGlyph.CHEVRON_RIGHT)
    val ShortText: ImageVector get() = IconPacks.active(RubyGlyph.SHORT_TEXT)

    val Incognito: ImageVector by lazy {
        icon(
            "Incognito",
            "M17.06,13C15.2,13 13.64,14.33 13.24,16.1C12.29,15.69 11.42,15.8 10.76,16.09C10.35,14.31 " +
                "8.79,13 6.94,13C4.77,13 3,14.79 3,17C3,19.21 4.77,21 6.94,21C9,21 10.68,19.38 10.84,17.32" +
                "C11.18,17.08 12.07,16.63 13.16,17.34C13.34,19.39 15,21 17.06,21C19.23,21 21,19.21 21,17" +
                "C21,14.79 19.23,13 17.06,13M6.94,19.86C5.38,19.86 4.13,18.58 4.13,17C4.13,15.42 5.39,14.14 " +
                "6.94,14.14C8.5,14.14 9.75,15.42 9.75,17C9.75,18.58 8.5,19.86 6.94,19.86M17.06,19.86" +
                "C15.5,19.86 14.25,18.58 14.25,17C14.25,15.42 15.5,14.14 17.06,14.14C18.62,14.14 19.88,15.42 " +
                "19.88,17C19.88,18.58 18.61,19.86 17.06,19.86M22,10.5H2V12H22V10.5M15.53,2.63" +
                "C15.31,2.14 14.75,1.88 14.22,2.05L12,2.79L9.77,2.05L9.72,2.04C9.19,1.89 8.63,2.17 8.43,2.68" +
                "L6,9H18L15.56,2.68L15.53,2.63Z",
        )
    }
}
