// Clipboard search / edit text routing. / Pano arama / düzenleme metin yönlendirmesi.
package com.shurai.rubyboard.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ClipInputTest {
    @Test fun typeAndBackspaceKeepKind() {
        val s = ClipInput.Search().type("ka").type("lp")
        assertEquals(ClipInput.Search("kalp"), s)
        assertEquals(ClipInput.Search("kal"), s.backspace())
        val e = ClipInput.Edit(7, "abc").type(" d").backspace().backspace()
        assertEquals(ClipInput.Edit(7, "abc"), e)
    }

    @Test fun backspaceOnEmptyAndSurrogates() {
        assertEquals(ClipInput.Search(""), ClipInput.Search("").backspace())
        assertEquals(ClipInput.Search("a"), ClipInput.Search("a😀").backspace())
    }
}
