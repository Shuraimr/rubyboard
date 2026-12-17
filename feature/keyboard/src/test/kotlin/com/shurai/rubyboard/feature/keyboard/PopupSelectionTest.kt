// Long-press selection is relative to where the finger was when the popup opened, and right-edge popups mirror.
// Uzun basma seçimi, pencere açıldığında parmağın olduğu yere göredir; sağ kenar pencereleri aynalanır.
package com.shurai.rubyboard.feature.keyboard

import com.shurai.rubyboard.feature.keyboard.layout.PopupSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class PopupSelectionTest {
    private val spec = PopupSpec(rows = listOf(listOf("ı", "8", "î", "ï", "í", "ì")))
    private fun ui(s: PopupSpec) = PopupUi(s, keyIndex = 0, left = 0f, top = 0f, cellWidth = 100f, cellHeight = 100f, gap = 0f, padding = 0f)

    @Test fun releasingWithoutMovingTypesTheDefault() {
        assertEquals(0 to 0, ui(spec).cellFor(0f, 0f))
        // Wobble under half a cell keeps the default. / Yarım hücreden az titreme varsayılanı korur.
        assertEquals(0 to 0, ui(spec).cellFor(40f, -30f))
    }

    @Test fun movingOneCellSelectsTheNeighbour() {
        assertEquals(0 to 1, ui(spec).cellFor(100f, 0f))
        assertEquals(0 to 5, ui(spec).cellFor(900f, 0f))
        assertEquals(0 to 0, ui(spec).cellFor(-300f, 0f))
    }

    @Test fun mirroredKeepsTheDefaultLetter() {
        val m = spec.mirrored()
        assertEquals(listOf("ì", "í", "ï", "î", "8", "ı"), m.rows[0])
        assertEquals("ı", m.rows[m.defaultRow][m.defaultCol])
        val u = ui(m)
        val (r, c) = u.cellFor(0f, 0f)
        assertEquals("ı", m.rows[r][c])
        // Moving left now walks into the other choices. / Sola gitmek artık diğer seçeneklere geçer.
        val (r2, c2) = u.cellFor(-100f, 0f)
        assertEquals("8", m.rows[r2][c2])
    }
}
