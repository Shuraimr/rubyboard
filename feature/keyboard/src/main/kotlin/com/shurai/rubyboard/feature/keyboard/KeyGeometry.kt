// Pixel rectangles of every key plus hit testing. Pure Kotlin so tests can check "no dead gaps".
// Her tuşun piksel dikdörtgenleri ve isabet testi. Saf Kotlin; testler "ölü boşluk yok"u denetler.
package com.shurai.rubyboard.feature.keyboard

import com.shurai.rubyboard.core.model.KeyCenter
import com.shurai.rubyboard.feature.keyboard.layout.KeyDef
import com.shurai.rubyboard.feature.keyboard.layout.KeyLayout

/**
 * Key rectangles in key-area pixels, flattened row by row (index = position in [keys]).
 * Tuş alanı pikselinde tuş dikdörtgenleri, satır satır düzleştirilmiş (indeks = [keys] içindeki sıra).
 *
 * @param regionLeft left edge of the keys (one-handed mode moves them). / Tuşların sol kenarı (tek elde kayar).
 */
class KeyGeometry(
    val layout: KeyLayout,
    val totalWidth: Float,
    val regionLeft: Float,
    val regionWidth: Float,
    keyHeight: Float,
    /** Horizontal gap between keys. / Tuşlar arası yatay boşluk. */
    val hGap: Float,
    /** Vertical gap between rows. / Satırlar arası dikey boşluk. */
    val vGap: Float,
    padding: Float,
) {
    val keys: List<KeyDef> = layout.rows.flatMap { it.keys }
    val left = FloatArray(keys.size)
    val top = FloatArray(keys.size)
    val right = FloatArray(keys.size)
    val bottom = FloatArray(keys.size)

    /** First key index of each row, plus a final sentinel. / Her satırın ilk tuş indeksi, sonda bekçi. */
    private val rowStart = IntArray(layout.rows.size + 1)
    private val rowTop = FloatArray(layout.rows.size)
    private val rowBottom = FloatArray(layout.rows.size)

    val totalHeight: Float

    /** Width of one unit key (gap excluded), for gesture thresholds. / Bir birim tuş genişliği. */
    val unitKeyWidth: Float

    init {
        var y = padding
        var index = 0
        var minUnit = Float.MAX_VALUE
        layout.rows.forEachIndexed { r, row ->
            val h = keyHeight * row.heightFactor
            // One unit = key width + one gap, so N units of keys exactly fill the row with N-1 gaps.
            // Bir birim = tuş + bir boşluk; N birimlik tuşlar N-1 boşlukla satırı tam doldurur.
            val unit = (regionWidth - padding * 2 + hGap) / row.units
            if (unit < minUnit) minUnit = unit
            var x = regionLeft + padding + row.pad * unit
            rowStart[r] = index
            rowTop[r] = y
            rowBottom[r] = y + h
            row.keys.forEach { key ->
                val w = key.weight * unit
                left[index] = x
                right[index] = x + w - hGap
                top[index] = y
                bottom[index] = y + h
                x += w
                index++
            }
            y += h + vGap
        }
        rowStart[layout.rows.size] = index
        totalHeight = y - vGap + padding
        unitKeyWidth = if (minUnit == Float.MAX_VALUE) 0f else minUnit - hGap
    }

    val glideKeys: List<KeyCenter> = keys.indices.mapNotNull { i ->
        keys[i].glideChar?.let { KeyCenter(it, centerX(i), centerY(i)) }
    }

    fun centerX(i: Int): Float = (left[i] + right[i]) / 2f
    fun centerY(i: Int): Float = (top[i] + bottom[i]) / 2f
    fun width(i: Int): Float = right[i] - left[i]
    fun height(i: Int): Float = bottom[i] - top[i]

    val rowCount: Int get() = rowTop.size

    /** First key index of row [r]. / [r]. satırın ilk tuş indeksi. */
    fun rowFirst(r: Int): Int = rowStart[r]

    /** One past the last key index of row [r]. / [r]. satırın son tuş indeksinin bir fazlası. */
    fun rowEnd(r: Int): Int = rowStart[r + 1]

    /** Row of key [i]. / [i]. tuşun satırı. */
    fun rowOf(i: Int): Int {
        for (r in 0 until rowCount) if (i < rowStart[r + 1]) return r
        return rowCount - 1
    }

    /** True inside the keys' horizontal band (one-handed free side excluded). / Tuş bandının içinde mi. */
    fun inKeyRegion(x: Float): Boolean = x >= regionLeft && x <= regionLeft + regionWidth

    /**
     * Nearest key: rows split halfway through the vertical gaps, keys halfway through the horizontal
     * gaps; outside points clamp to the edge rows/keys. Never returns -1 for a non-empty layout.
     *
     * En yakın tuş: satırlar dikey boşlukların, tuşlar yatay boşlukların ortasından bölünür; dışarıdaki
     * noktalar kenar satıra/tuşa sıkışır. Boş olmayan düzende asla -1 dönmez.
     */
    fun hitTest(x: Float, y: Float): Int {
        val rows = rowTop.size
        if (rows == 0) return -1
        var r = rows - 1
        for (i in 0 until rows - 1) {
            if (y < (rowBottom[i] + rowTop[i + 1]) / 2f) {
                r = i
                break
            }
        }
        val start = rowStart[r]
        val end = rowStart[r + 1]
        for (i in start until end - 1) {
            if (x < (right[i] + left[i + 1]) / 2f) return i
        }
        return end - 1
    }
}
