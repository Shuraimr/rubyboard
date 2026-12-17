// Snapshot state that only the draw phase reads (pressed key, preview, popup, trail, slide feedback),
// so a touch redraws a key or two and never recomposes the key area.
// Yalnız çizim aşamasının okuduğu anlık durum (basılı tuş, önizleme, açılır, iz, kaydırma geri bildirimi);
// böylece dokunuş bir iki tuşu yeniden çizer, tuş alanını asla yeniden oluşturmaz.
package com.shurai.rubyboard.feature.keyboard

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shurai.rubyboard.core.model.GlidePoint
import com.shurai.rubyboard.feature.keyboard.layout.PopupSpec

/** Open long-press popup, in key-area pixels. / Açık uzun basma penceresi, tuş alanı pikselinde. */
internal class PopupUi(
    val spec: PopupSpec,
    val keyIndex: Int,
    val left: Float,
    val top: Float,
    val cellWidth: Float,
    val cellHeight: Float,
    val gap: Float,
    val padding: Float,
) {
    val columns: Int = spec.columns
    val width: Float = columns * cellWidth + (columns - 1) * gap + padding * 2
    val height: Float = spec.rows.size * cellHeight + (spec.rows.size - 1) * gap + padding * 2

    fun cellLeft(col: Int): Float = left + padding + col * (cellWidth + gap)
    fun cellTop(row: Int): Float = top + padding + row * (cellHeight + gap)

    /**
     * Cell for a finger moved by ([dx], [dy]) since the popup opened. Relative, not absolute: releasing without
     * moving always types the default, even when the popup had to shift to fit; half a cell of wobble is ignored.
     * Pencere açıldıktan sonra ([dx], [dy]) kayan parmağın hücresi. Mutlak değil göreli: kıpırdamadan bırakmak,
     * pencere sığmak için kaysa bile hep varsayılanı yazar; yarım hücrelik titreme yok sayılır.
     */
    fun cellFor(dx: Float, dy: Float): Pair<Int, Int> {
        val row = (spec.defaultRow + Math.round(dy / (cellHeight + gap))).coerceIn(0, spec.rows.lastIndex)
        val col = (spec.defaultCol + Math.round(dx / (cellWidth + gap))).coerceIn(0, spec.rows[row].lastIndex)
        return row to col
    }

    /** Row/column under the finger, clamped so any position selects something. / Parmağın altındaki hücre. */
    fun rowAt(y: Float): Int =
        ((y - top - padding + gap / 2f) / (cellHeight + gap)).toInt().coerceIn(0, spec.rows.lastIndex)

    fun colAt(x: Float, row: Int): Int =
        ((x - left - padding + gap / 2f) / (cellWidth + gap)).toInt().coerceIn(0, spec.rows[row].lastIndex)
}

/**
 * Growable point buffer for the glide trail. Plain arrays: drawing walks them without allocating.
 * Kaydırma izi için büyüyebilen nokta tamponu. Düz diziler: çizim bellek ayırmadan dolaşır.
 */
internal class GlideTrail {
    var xs = FloatArray(256)
        private set
    var ys = FloatArray(256)
        private set
    var ts = LongArray(256)
        private set
    var count = 0
        private set

    /** Bumped on every change so the overlay redraws. / Her değişimde artar ki katman yeniden çizilsin. */
    val version = mutableIntStateOf(0)

    fun reset() {
        count = 0
        version.intValue++
    }

    fun add(x: Float, y: Float, t: Long) {
        if (count == xs.size) {
            xs = xs.copyOf(count * 2)
            ys = ys.copyOf(count * 2)
            ts = ts.copyOf(count * 2)
        }
        xs[count] = x
        ys[count] = y
        ts[count] = t
        count++
    }

    fun commit() {
        version.intValue++
    }

    fun toPoints(): List<GlidePoint> = List(count) { GlidePoint(xs[it], ys[it], ts[it]) }
}

@Stable
internal class OverlayState {
    /** One state per key, so pressing redraws just that key. / Tuş başına bir durum; basış yalnız onu çizer. */
    var pressed: Array<MutableState<Boolean>> = emptyArray()

    /** Key whose preview balloon shows, -1 none. / Önizleme balonu gösterilen tuş, -1 yok. */
    val preview = mutableIntStateOf(-1)

    var popup by mutableStateOf<PopupUi?>(null)
    val popupRow = mutableIntStateOf(0)
    val popupCol = mutableIntStateOf(0)

    /** Space key in cursor-slide mode, -1 none. / İmleç kaydırma kipindeki boşluk tuşu, -1 yok. */
    val cursorKey = mutableIntStateOf(-1)

    /** Delete key being swiped, -1 none; [deleteWords] is the live count. / Kaydırılan sil tuşu, -1 yok. */
    val deleteKey = mutableIntStateOf(-1)
    val deleteWords = mutableIntStateOf(0)

    val trail = GlideTrail()
    val glideActive = mutableStateOf(false)

    fun setPressed(index: Int, value: Boolean) {
        val p = pressed
        if (index in p.indices && p[index].value != value) p[index].value = value
    }

    fun clearAll() {
        pressed.forEach { if (it.value) it.value = false }
        preview.intValue = -1
        popup = null
        cursorKey.intValue = -1
        deleteKey.intValue = -1
        deleteWords.intValue = 0
        glideActive.value = false
        trail.reset()
    }
}
