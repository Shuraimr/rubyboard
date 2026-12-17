// Long-press selection: the default until the finger moves, then the cell under the finger; right-edge popups mirror.
// Uzun basma seçimi: parmak kıpırdayana dek varsayılan, sonra parmağın altındaki hücre; sağ kenar pencereleri aynalanır.
package com.shurai.rubyboard.feature.keyboard

import com.shurai.rubyboard.feature.keyboard.layout.PopupSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class PopupSelectionTest {
    private val spec = PopupSpec(rows = listOf(listOf("ı", "8", "î", "ï", "í", "ì")))
    private fun ui(s: PopupSpec, left: Float = 0f) =
        PopupUi(s, keyIndex = 0, left = left, top = 0f, cellWidth = 100f, cellHeight = 100f, gap = 0f, padding = 0f)

    @Test fun stillReleaseTypesTheDefaultEvenWhenShifted() {
        // Popup shifted left: the finger sits over "ï", but it never moved. / Pencere kaydı, parmak hiç kıpırdamadı.
        assertEquals(0 to 0, ui(spec).cellFor(350f, 50f, moved = false))
    }

    @Test fun afterMovingTheCellUnderTheFingerIsSelected() {
        assertEquals(0 to 1, ui(spec).cellFor(150f, 50f, moved = true))
        assertEquals(0 to 4, ui(spec).cellFor(450f, 50f, moved = true))
        // Past the edges it clamps to the end cell, never to something unseen. / Kenar dışında uç hücre.
        assertEquals(0 to 5, ui(spec).cellFor(5000f, 50f, moved = true))
        assertEquals(0 to 0, ui(spec).cellFor(-500f, 50f, moved = true))
    }

    @Test fun mirroredKeepsTheDefaultLetter() {
        val m = spec.mirrored()
        assertEquals(listOf("ì", "í", "ï", "î", "8", "ı"), m.rows[0])
        assertEquals("ı", m.rows[m.defaultRow][m.defaultCol])
        val (r, c) = ui(m).cellFor(0f, 0f, moved = false)
        assertEquals("ı", m.rows[r][c])
    }
}
