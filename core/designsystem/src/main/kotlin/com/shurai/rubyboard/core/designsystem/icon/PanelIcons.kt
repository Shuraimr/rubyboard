// Icons of the top strip and the panels (emoji, clipboard, text editing, languages), as lazy ImageVectors.
// Why a separate object: RubyIcons is shared with the launcher family; panel-only glyphs live here.
// Üst şerit ve panellerin (emoji, pano, metin düzenleme, diller) simgeleri, tembel ImageVector olarak.
// Neden ayrı nesne: RubyIcons launcher ailesiyle ortak; yalnız panellerin simgeleri burada durur.
package com.shurai.rubyboard.core.designsystem.icon

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 24×24 Material icon paths (Apache-2.0); Incognito is Material Design Icons (Pictogrammers, Apache-2.0).
 * 24×24 Material simge yolları (Apache-2.0); Incognito, Material Design Icons (Pictogrammers, Apache-2.0).
 */
object PanelIcons {
    // Shared glyphs re-exported so panel code only imports one object.
    // Ortak simgeler yeniden verilir; panel kodu tek nesne içe aktarır.
    val Settings: ImageVector get() = RubyIcons.Settings
    val Mic: ImageVector get() = RubyIcons.Mic
    val Delete: ImageVector get() = RubyIcons.Delete
    val Close: ImageVector get() = RubyIcons.Close
    val Search: ImageVector get() = RubyIcons.Search
    val Check: ImageVector get() = RubyIcons.Check
    val ArrowBack: ImageVector get() = RubyIcons.ArrowBack
    val GridView: ImageVector get() = RubyIcons.GridView
    val Language: ImageVector get() = RubyIcons.Public
    val Recent: ImageVector get() = RubyIcons.History
    val Phone: ImageVector get() = RubyIcons.Call
    val VisibilityOff: ImageVector get() = RubyIcons.VisibilityOff

    val Undo: ImageVector by lazy {
        icon(
            "Undo",
            "M12.5,8c-2.65,0 -5.05,0.99 -6.9,2.6L2,7v9h9l-3.62,-3.62c1.39,-1.16 3.16,-1.88 5.12,-1.88 " +
                "3.54,0 6.55,2.31 7.6,5.5l2.37,-0.78C21.08,11.03 17.15,8 12.5,8z",
        )
    }

    val Redo: ImageVector by lazy {
        icon(
            "Redo",
            "M18.4,10.6C16.55,8.99 14.15,8 11.5,8c-4.65,0 -8.58,3.03 -9.96,7.22L3.9,16c1.05,-3.19 " +
                "4.05,-5.5 7.6,-5.5 1.95,0 3.73,0.72 5.12,1.88L13,16h9V7l-3.6,3.6z",
        )
    }

    val ContentPaste: ImageVector by lazy {
        icon(
            "ContentPaste",
            "M19,2h-4.18C14.4,0.84 13.3,0 12,0c-1.3,0 -2.4,0.84 -2.82,2H5c-1.1,0 -2,0.9 -2,2v16c0,1.1 " +
                "0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V4c0,-1.1 -0.9,-2 -2,-2zM12,2c0.55,0 1,0.45 1,1s-0.45,1 -1,1 " +
                "-1,-0.45 -1,-1 0.45,-1 1,-1zM19,20H5V4h2v3h10V4h2v16z",
        )
    }

    val ContentCopy: ImageVector by lazy {
        icon(
            "ContentCopy",
            "M16,1H4c-1.1,0 -2,0.9 -2,2v14h2V3h12V1zM19,5H8c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h11" +
                "c1.1,0 2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2zM19,21H8V7h11v14z",
        )
    }

    val ContentCut: ImageVector by lazy {
        icon(
            "ContentCut",
            "M9.64,7.64c0.23,-0.5 0.36,-1.05 0.36,-1.64 0,-2.21 -1.79,-4 -4,-4S2,3.79 2,6s1.79,4 4,4" +
                "c0.59,0 1.14,-0.13 1.64,-0.36L10,12l-2.36,2.36C7.14,14.13 6.59,14 6,14c-2.21,0 -4,1.79 " +
                "-4,4s1.79,4 4,4 4,-1.79 4,-4c0,-0.59 -0.13,-1.14 -0.36,-1.64L12,14l7,7h3v-1L9.64,7.64z" +
                "M6,8c-1.1,0 -2,-0.89 -2,-2s0.9,-2 2,-2 2,0.89 2,2 -0.9,2 -2,2zM6,20c-1.1,0 -2,-0.89 -2,-2" +
                "s0.9,-2 2,-2 2,0.89 2,2 -0.9,2 -2,2zM12,12.5c-0.28,0 -0.5,-0.22 -0.5,-0.5s0.22,-0.5 0.5,-0.5 " +
                "0.5,0.22 0.5,0.5 -0.22,0.5 -0.5,0.5zM19,3l-6,6 2,2 7,-7V3z",
        )
    }

    val SelectAll: ImageVector by lazy {
        icon(
            "SelectAll",
            "M3,5h2V3c-1.1,0 -2,0.9 -2,2zM3,13h2v-2H3v2zM7,21h2v-2H7v2zM3,9h2V7H3v2zM13,3h-2v2h2V3z" +
                "M19,3v2h2c0,-1.1 -0.9,-2 -2,-2zM5,21v-2H3c0,1.1 0.9,2 2,2zM3,17h2v-2H3v2zM9,3H7v2h2V3z" +
                "M11,21h2v-2h-2v2zM19,13h2v-2h-2v2zM19,21c1.1,0 2,-0.9 2,-2h-2v2zM19,9h2V7h-2v2zM19,17h2v-2h-2v2z" +
                "M15,21h2v-2h-2v2zM15,5h2V3h-2v2zM7,17h10V7H7v10zM9,9h6v6H9V9z",
        )
    }

    val PushPin: ImageVector by lazy {
        icon(
            "PushPin",
            "M16,9V4l1,0c0.55,0 1,-0.45 1,-1v0c0,-0.55 -0.45,-1 -1,-1H7C6.45,2 6,2.45 6,3v0c0,0.55 " +
                "0.45,1 1,1l1,0v5c0,1.66 -1.34,3 -3,3h0v2h5.97v7l1,1l1,-1v-7H19v-2h0C17.34,12 16,10.66 16,9z",
        )
    }

    val PushPinOutline: ImageVector by lazy {
        icon(
            "PushPinOutline",
            "M14,4v5c0,1.12 0.37,2.16 1,3H9c0.65,-0.86 1,-1.9 1,-3V4H14M17,2H7C6.45,2 6,2.45 6,3" +
                "c0,0.55 0.45,1 1,1l1,0v5c0,1.66 -1.34,3 -3,3v2h5.97v7l1,1l1,-1v-7H19v-2c-1.66,0 -3,-1.34 " +
                "-3,-3V4l1,0c0.55,0 1,-0.45 1,-1C18,2.45 17.55,2 17,2L17,2z",
        )
    }

    val TextFields: ImageVector by lazy {
        icon("TextFields", "M2.5,4v3h5v12h3V7h5V4H2.5zM21.5,9h-9v3h3v7h3v-7h3V9z")
    }

    val Mood: ImageVector by lazy {
        icon(
            "Mood",
            "M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2z" +
                "M12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8zM15.5,11c0.83,0 " +
                "1.5,-0.67 1.5,-1.5S16.33,8 15.5,8 14,8.67 14,9.5s0.67,1.5 1.5,1.5zM8.5,11c0.83,0 1.5,-0.67 " +
                "1.5,-1.5S9.33,8 8.5,8 7,8.67 7,9.5 7.67,11 8.5,11zM12,17.5c2.33,0 4.31,-1.46 " +
                "5.11,-3.5L6.89,14c0.8,2.04 2.78,3.5 5.11,3.5z",
        )
    }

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

    /** One-handed mode (Material VerticalSplit, as in Figma). / Tek el kipi (Figma'daki gibi VerticalSplit). */
    val OneHanded: ImageVector by lazy {
        icon("OneHanded", "M3,15h8v-2H3v2zM3,19h8v-2H3v2zM3,11h8V9H3v2zM3,5v2h8V5H3zM13,5h8v14h-8z")
    }

    val ArrowLeft: ImageVector by lazy {
        icon("ArrowLeft", "M15.41,16.59L10.83,12l4.58,-4.59L14,6l-6,6 6,6 1.41,-1.41z")
    }

    val ArrowRight: ImageVector by lazy {
        icon("ArrowRight", "M8.59,16.59L13.17,12 8.59,7.41 10,6l6,6 -6,6 -1.41,-1.41z")
    }

    val ArrowUp: ImageVector by lazy {
        icon("ArrowUp", "M7.41,15.41L12,10.83l4.59,4.58L18,14l-6,-6 -6,6z")
    }

    val KeyboardArrowDown: ImageVector by lazy {
        icon("KeyboardArrowDown", "M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6 -6,-6 1.41,-1.41z")
    }

    val FirstPage: ImageVector by lazy {
        icon("FirstPage", "M18.41,16.59L13.82,12l4.59,-4.59L17,6l-6,6 6,6zM6,6h2v12H6z")
    }

    val LastPage: ImageVector by lazy {
        icon("LastPage", "M5.59,7.41L10.18,12l-4.59,4.59L7,18l6,-6 -6,-6zM16,6h2v12h-2z")
    }

    val Backspace: ImageVector by lazy {
        icon(
            "Backspace",
            "M22,3H7c-0.69,0 -1.23,0.35 -1.59,0.88L0,12l5.41,8.11c0.36,0.53 0.9,0.89 1.59,0.89h15" +
                "c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM19,15.59L17.59,17 14,13.41 10.41,17 9,15.59 " +
                "12.59,12 9,8.41 10.41,7 14,10.59 17.59,7 19,8.41 15.41,12 19,15.59z",
        )
    }

    val Keyboard: ImageVector by lazy {
        icon(
            "Keyboard",
            "M20,5H4c-1.1,0 -1.99,0.9 -1.99,2L2,17c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V7c0,-1.1 " +
                "-0.9,-2 -2,-2zM11,8h2v2h-2V8zM11,11h2v2h-2v-2zM8,8h2v2H8V8zM8,11h2v2H8v-2zM7,13H5v-2h2v2z" +
                "M7,10H5V8h2v2zM16,17H8v-2h8v2zM16,13h-2v-2h2v2zM16,10h-2V8h2v2zM19,13h-2v-2h2v2zM19,10h-2V8h2v2z",
        )
    }

    val MoreHoriz: ImageVector by lazy {
        icon(
            "MoreHoriz",
            "M6,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM18,10c-1.1,0 -2,0.9 -2,2" +
                "s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM12,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2z",
        )
    }

    val DeleteSweep: ImageVector by lazy {
        icon(
            "DeleteSweep",
            "M15,16h4v2h-4zM15,8h7v2h-7zM15,12h6v2h-6zM3,18c0,1.1 0.9,2 2,2h6c1.1,0 2,-0.9 2,-2V8H3v10z" +
                "M14,5h-3l-1,-1H6L5,5H2v2h12z",
        )
    }

    val Link: ImageVector by lazy {
        icon(
            "Link",
            "M3.9,12c0,-1.71 1.39,-3.1 3.1,-3.1h4V7H7c-2.76,0 -5,2.24 -5,5s2.24,5 5,5h4v-1.9H7" +
                "c-1.71,0 -3.1,-1.39 -3.1,-3.1zM8,13h8v-2H8v2zM17,7h-4v1.9h4c1.71,0 3.1,1.39 3.1,3.1" +
                "s-1.39,3.1 -3.1,3.1h-4V17h4c2.76,0 5,-2.24 5,-5s-2.24,-5 -5,-5z",
        )
    }

    val Mail: ImageVector by lazy {
        icon(
            "Mail",
            "M20,4H4c-1.1,0 -1.99,0.9 -1.99,2L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V6c0,-1.1 " +
                "-0.9,-2 -2,-2zM20,8l-8,5 -8,-5V6l8,5 8,-5v2z",
        )
    }

    /** One-time code / OTP. / Tek kullanımlık kod. */
    val Key: ImageVector by lazy {
        icon(
            "Key",
            "M12.65,10C11.83,7.67 9.61,6 7,6c-3.31,0 -6,2.69 -6,6s2.69,6 6,6c2.61,0 4.83,-1.67 " +
                "5.65,-4H17v4h4v-4h2v-4H12.65zM7,14c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2 2,0.9 2,2 -0.9,2 -2,2z",
        )
    }

    // Emoji categories / Emoji kategorileri

    val Pets: ImageVector by lazy {
        icon(
            "Pets",
            "M4.5,9.5m-2.5,0a2.5,2.5 0,1 1,5 0a2.5,2.5 0,1 1,-5 0" +
                "M9,5.5m-2.5,0a2.5,2.5 0,1 1,5 0a2.5,2.5 0,1 1,-5 0" +
                "M15,5.5m-2.5,0a2.5,2.5 0,1 1,5 0a2.5,2.5 0,1 1,-5 0" +
                "M19.5,9.5m-2.5,0a2.5,2.5 0,1 1,5 0a2.5,2.5 0,1 1,-5 0" +
                "M17.34,14.86c-0.87,-1.02 -1.6,-1.89 -2.48,-2.91 -0.46,-0.54 -1.05,-1.08 -1.75,-1.32 " +
                "-0.11,-0.04 -0.22,-0.07 -0.33,-0.09 -0.25,-0.04 -0.52,-0.04 -0.78,-0.04s-0.53,0 -0.79,0.05" +
                "c-0.11,0.02 -0.22,0.05 -0.33,0.09 -0.7,0.24 -1.28,0.78 -1.75,1.32 -0.87,1.02 -1.6,1.89 " +
                "-2.48,2.91 -1.31,1.31 -2.92,2.76 -2.62,4.79 0.29,1.02 1.02,2.03 2.33,2.32 0.73,0.15 " +
                "3.06,-0.44 5.54,-0.44h0.18c2.48,0 4.81,0.58 5.54,0.44 1.31,-0.29 2.04,-1.31 2.33,-2.32 " +
                "0.31,-2.04 -1.3,-3.49 -2.61,-4.8z",
        )
    }

    val Restaurant: ImageVector by lazy {
        icon(
            "Restaurant",
            "M11,9H9V2H7v7H5V2H3v7c0,2.12 1.66,3.84 3.75,3.97V22h2.5v-9.03C11.34,12.84 13,11.12 13,9V2h-2v7z" +
                "M16,6v8h2.5v8H21V2c-2.76,0 -5,2.24 -5,4z",
        )
    }

    val DirectionsCar: ImageVector by lazy {
        icon(
            "DirectionsCar",
            "M18.92,6.01C18.72,5.42 18.16,5 17.5,5h-11c-0.66,0 -1.21,0.42 -1.42,1.01L3,12v8c0,0.55 " +
                "0.45,1 1,1h1c0.55,0 1,-0.45 1,-1v-1h12v1c0,0.55 0.45,1 1,1h1c0.55,0 1,-0.45 1,-1v-8l-2.08,-5.99z" +
                "M6.5,16c-0.83,0 -1.5,-0.67 -1.5,-1.5S5.67,13 6.5,13s1.5,0.67 1.5,1.5S7.33,16 6.5,16z" +
                "M17.5,16c-0.83,0 -1.5,-0.67 -1.5,-1.5s0.67,-1.5 1.5,-1.5 1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5z" +
                "M5,11l1.5,-4.5h11L19,11H5z",
        )
    }

    val EmojiEvents: ImageVector by lazy {
        icon(
            "EmojiEvents",
            "M19,5h-2V3H7v2H5C3.9,5 3,5.9 3,7v1c0,2.55 1.92,4.63 4.39,4.94c0.63,1.5 1.98,2.63 " +
                "3.61,2.96V19H7v2h10v-2h-4v-3.1c1.63,-0.33 2.98,-1.46 3.61,-2.96C19.08,12.63 21,10.55 21,8V7" +
                "C21,5.9 20.1,5 19,5zM5,8V7h2v3.82C5.84,10.4 5,9.3 5,8zM19,8c0,1.3 -0.84,2.4 -2,2.82V7h2V8z",
        )
    }

    val Lightbulb: ImageVector by lazy {
        icon(
            "Lightbulb",
            "M9,21c0,0.55 0.45,1 1,1h4c0.55,0 1,-0.45 1,-1v-1H9v1zM12,2C8.14,2 5,5.14 5,9c0,2.38 " +
                "1.19,4.47 3,5.74V17c0,0.55 0.45,1 1,1h6c0.55,0 1,-0.45 1,-1v-2.26c1.81,-1.27 3,-3.36 " +
                "3,-5.74 0,-3.86 -3.14,-7 -7,-7z",
        )
    }

    val Tag: ImageVector by lazy {
        icon(
            "Tag",
            "M20,10V8h-4V4h-2v4h-4V4H8v4H4v2h4v4H4v2h4v4h2v-4h4v4h2v-4h4v-2h-4v-4H20zM14,14h-4v-4h4V14z",
        )
    }

    val Flag: ImageVector by lazy {
        icon("Flag", "M14.4,6L14,4H5v17h2v-7h5.6l0.4,2h7V6z")
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft", "M15.41,7.41L14,6l-6,6 6,6 1.41,-1.41L10.83,12z")
    }

    val ChevronRight: ImageVector get() = RubyIcons.ChevronRight

    /** Plain-text clip (Material "short_text"). / Düz metin kopya. */
    val ShortText: ImageVector by lazy {
        icon("ShortText", "M4,9h16v2H4zM4,13h10v2H4z")
    }
}
