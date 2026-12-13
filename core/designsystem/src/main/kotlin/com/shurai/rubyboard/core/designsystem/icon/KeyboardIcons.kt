// Icons of the key area (Figma KB1), as 24×24 ImageVectors built once, like RubyIcons.
// Tuş alanının simgeleri (Figma KB1); RubyIcons gibi bir kez kurulan 24×24 ImageVector'lar.
package com.shurai.rubyboard.core.designsystem.icon

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Material icon paths (Apache-2.0) plus three hand-drawn shift shapes. Shared icons point at RubyIcons
 * so the same vector is not built twice.
 *
 * Material simge yolları (Apache-2.0) ve elle çizilmiş üç büyük harf şekli. Ortak simgeler RubyIcons'a
 * yönlenir ki aynı vektör iki kez kurulmasın.
 */
object KeyboardIcons {
    val Backspace: ImageVector by lazy {
        icon(
            "Backspace",
            "M22,3H7c-0.69,0 -1.23,0.35 -1.59,0.88L0,12l5.41,8.11c0.36,0.53 0.9,0.89 1.59,0.89h15" +
                "c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM19,15.59L17.59,17 14,13.41 10.41,17 9,15.59 " +
                "12.59,12 9,8.41 10.41,7 14,10.59 17.59,7 19,8.41 15.41,12 19,15.59z",
        )
    }

    // Outline arrow: the inner contour runs the other way, so non-zero filling leaves it hollow.
    // Çerçeve ok: iç kontur ters yönde döner, böylece sıfırdan farklı dolgu içini boş bırakır.
    val ShiftOutline: ImageVector by lazy {
        icon(
            "ShiftOutline",
            "M12,3L22,13L16.5,13L16.5,21L7.5,21L7.5,13L2,13Z" +
                "M12,5.12L5.62,11.5L9,11.5L9,19.5L15,19.5L15,11.5L18.38,11.5Z",
        )
    }

    val ShiftFilled: ImageVector by lazy {
        icon("ShiftFilled", "M12,3L22,13L16.5,13L16.5,21L7.5,21L7.5,13L2,13Z")
    }

    val CapsLock: ImageVector by lazy {
        icon("CapsLock", "M12,3L22,12.5L16.5,12.5L16.5,17L7.5,17L7.5,12.5L2,12.5Z M7.5,19L16.5,19L16.5,21L7.5,21Z")
    }

    val KeyboardReturn: ImageVector by lazy {
        icon("KeyboardReturn", "M19,7v4H5.83l3.58,-3.59L8,6l-6,6 6,6 1.41,-1.41L5.83,13H21V7z")
    }

    val Search: ImageVector get() = RubyIcons.Search

    val Send: ImageVector by lazy {
        icon("Send", "M2.01,21L23,12 2.01,3 2,10l15,2 -15,2z")
    }

    val ArrowForward: ImageVector by lazy {
        icon("ArrowForward", "M12,4l-1.41,1.41L16.17,11H4v2h12.17l-5.58,5.59L12,20l8,-8z")
    }

    val ArrowBack: ImageVector get() = RubyIcons.ArrowBack

    val Done: ImageVector get() = RubyIcons.Check

    val Mood: ImageVector by lazy {
        icon(
            "Mood",
            "M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2z" +
                "M12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8z" +
                "M15.5,11c0.83,0 1.5,-0.67 1.5,-1.5S16.33,8 15.5,8 14,8.67 14,9.5s0.67,1.5 1.5,1.5z" +
                "M8.5,11c0.83,0 1.5,-0.67 1.5,-1.5S9.33,8 8.5,8 7,8.67 7,9.5 7.67,11 8.5,11z" +
                "M12,17.5c2.33,0 4.31,-1.46 5.11,-3.5L6.89,14c0.8,2.04 2.78,3.5 5.11,3.5z",
        )
    }

    val Language: ImageVector by lazy {
        icon(
            "Language",
            "M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2z" +
                "M18.92,8h-2.95c-0.32,-1.25 -0.78,-2.45 -1.38,-3.56 1.84,0.63 3.37,1.91 4.33,3.56z" +
                "M12,4.04c0.83,1.2 1.48,2.53 1.91,3.96h-3.82c0.43,-1.43 1.08,-2.76 1.91,-3.96z" +
                "M4.26,14C4.1,13.36 4,12.69 4,12s0.1,-1.36 0.26,-2h3.38c-0.08,0.66 -0.14,1.32 -0.14,2 " +
                "0,0.68 0.06,1.34 0.14,2L4.26,14z" +
                "M5.08,16h2.95c0.32,1.25 0.78,2.45 1.38,3.56 -1.84,-0.63 -3.37,-1.9 -4.33,-3.56z" +
                "M8.03,8L5.08,8c0.96,-1.66 2.49,-2.93 4.33,-3.56C8.81,5.55 8.35,6.75 8.03,8z" +
                "M12,19.96c-0.83,-1.2 -1.48,-2.53 -1.91,-3.96h3.82c-0.43,1.43 -1.08,2.76 -1.91,3.96z" +
                "M14.34,14L9.66,14c-0.09,-0.66 -0.16,-1.32 -0.16,-2 0,-0.68 0.07,-1.35 0.16,-2h4.68" +
                "c0.09,0.65 0.16,1.32 0.16,2 0,0.68 -0.07,1.34 -0.16,2z" +
                "M14.59,19.56c0.6,-1.11 1.06,-2.31 1.38,-3.56h2.95c-0.96,1.65 -2.49,2.93 -4.33,3.56z" +
                "M16.36,14c0.08,-0.66 0.14,-1.32 0.14,-2 0,-0.68 -0.06,-1.34 -0.14,-2h3.38" +
                "c0.16,0.64 0.26,1.31 0.26,2s-0.1,1.36 -0.26,2h-3.38z",
        )
    }

    val KeyboardHide: ImageVector by lazy {
        icon(
            "KeyboardHide",
            "M20,3H4c-1.1,0 -1.99,0.9 -1.99,2L2,15c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V5" +
                "c0,-1.1 -0.9,-2 -2,-2zM11,6h2v2h-2V6zM11,9h2v2h-2V9zM8,6h2v2H8V6zM8,9h2v2H8V9z" +
                "M7,11H5V9h2v2zM7,8H5V6h2v2zM16,15H8v-2h8v2zM16,11h-2V9h2v2zM16,8h-2V6h2v2z" +
                "M19,11h-2V9h2v2zM19,8h-2V6h2v2zM12,23l4,-4H8l4,4z",
        )
    }

    val Mic: ImageVector get() = RubyIcons.Mic

    val SpaceBar: ImageVector by lazy {
        icon("SpaceBar", "M18,9v4H6V9H4v6h16V9z")
    }

    val OpenInFull: ImageVector by lazy {
        icon("OpenInFull", "M21,11V3h-8l3.29,3.29 -10,10L3,13v8h8l-3.29,-3.29 10,-10z")
    }

    val SwapHoriz: ImageVector by lazy {
        icon("SwapHoriz", "M6.99,11L3,15l3.99,4v-3H14v-2H6.99v-3zM21,9l-3.99,-4v3H10v2h7.01v3L21,9z")
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft", "M15.41,7.41L14,6l-6,6 6,6 1.41,-1.41L10.83,12z")
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight", "M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z")
    }
}
