// SHARK2-style glide decoder: compares the finger path with each candidate word's ideal path through key centres.
// SHARK2 tarzı kaydırma çözücüsü: parmak izini her aday kelimenin tuş merkezlerinden geçen ideal iziyle karşılaştırır.
package com.shurai.rubyboard.core.dictionary

import com.shurai.rubyboard.core.model.GlidePoint
import com.shurai.rubyboard.core.model.KeyCenter
import com.shurai.rubyboard.core.model.Language
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Not thread-safe (reuses scratch arrays); the engine calls it under its lock.
 * Pipeline: resample path → cheap filters (start/end key, every letter's key near the path, path length) →
 * location + shape distance on the survivors → add language prior.
 * İş parçacığı güvenli değil (tamponları yeniden kullanır); motor kilit altında çağırır.
 * Akış: izi yeniden örnekle → ucuz eleme (ilk/son tuş, her harfin tuşu ize yakın, iz uzunluğu) →
 * kalanlarda konum + şekil uzaklığı → dil önselini ekle.
 */
internal class GlideDecoder {
    private val ux = FloatArray(N)
    private val uy = FloatArray(N)
    private val sx = FloatArray(N)
    private val sy = FloatArray(N)
    private val wx = FloatArray(N)
    private val wy = FloatArray(N)
    private val ws = FloatArray(N)
    private val wt = FloatArray(N)
    private val kx = FloatArray(0x200)
    private val ky = FloatArray(0x200)
    private val has = BooleanArray(0x200)
    private val keyDist = FloatArray(0x200)
    private val px = FloatArray(TextRules.MAX_WORD)
    private val py = FloatArray(TextRules.MAX_WORD)
    private var keyW = 1f
    private var pathLen = 0f

    class Scored(val word: String, val score: Float)

    /**
     * [prior] gives the language score (frequency + learning + context) of a candidate word.
     * [prior] aday kelimenin dil puanını (sıklık + öğrenme + bağlam) verir.
     */
    fun decode(
        dict: WordList,
        extraWords: Collection<String>,
        path: List<GlidePoint>,
        keys: List<KeyCenter>,
        language: Language,
        prior: (String, Int) -> Float?,
        limit: Int,
    ): List<Scored> {
        if (path.size < 2 || keys.isEmpty() || limit <= 0) return emptyList()
        if (!prepareKeys(keys, language)) return emptyList()
        resample(path.map { it.x }, path.map { it.y }, ux, uy)
        pathLen = polyLength(path)
        if (pathLen < keyW * 0.6f) return emptyList()
        normalizeShape(ux, uy, sx, sy)
        for (i in has.indices) if (has[i]) keyDist[i] = minDistToPath(kx[i], ky[i])

        val best = ArrayList<Scored>(limit + 1)
        fun consider(word: String, idx: Int) {
            val s = scoreWord(word) ?: return
            val p = prior(word, idx) ?: return
            val total = s + p
            if (best.size == limit && total <= best[limit - 1].score) return
            var i = best.size
            while (i > 0 && best[i - 1].score < total) i--
            best.add(i, Scored(word, total))
            if (best.size > limit) best.removeAt(limit)
        }

        val startRadius = keyW * START_RADIUS
        for (i in has.indices) {
            if (!has[i]) continue
            val dx = kx[i] - ux[0]
            val dy = ky[i] - uy[0]
            if (sqrt(dx * dx + dy * dy) > startRadius) continue
            val list = dict.byFirstChar[i.toChar()] ?: continue
            for (wi in list) consider(dict.words[wi], wi)
        }
        for (w in extraWords) if (w.isNotEmpty() && w[0].code < 0x200 && has[w[0].code]) {
            val dx = kx[w[0].code] - ux[0]
            val dy = ky[w[0].code] - uy[0]
            if (sqrt(dx * dx + dy * dy) <= startRadius) consider(w, -1)
        }
        return best
    }

    private fun prepareKeys(keys: List<KeyCenter>, language: Language): Boolean {
        has.fill(false)
        for (k in keys) {
            val c = TextRules.lower(k.char, language)
            if (c.code >= 0x200) continue
            has[c.code] = true
            kx[c.code] = k.x
            ky[c.code] = k.y
        }
        // Key pitch = median distance to the nearest other key; all thresholds scale with it.
        // Tuş aralığı = en yakın başka tuşa uzaklıkların ortancası; tüm eşikler buna göre ölçeklenir.
        val nearest = ArrayList<Float>()
        for (a in keys) {
            var m = Float.MAX_VALUE
            for (b in keys) if (a !== b) {
                val dx = a.x - b.x
                val dy = a.y - b.y
                val d = sqrt(dx * dx + dy * dy)
                if (d > 0f && d < m) m = d
            }
            if (m < Float.MAX_VALUE) nearest += m
        }
        if (nearest.isEmpty()) return false
        nearest.sort()
        keyW = nearest[nearest.size / 2]
        return keyW > 0f
    }

    /** Distance from a key to the resampled path. / Bir tuşun yeniden örneklenmiş ize uzaklığı. */
    private fun minDistToPath(x: Float, y: Float): Float {
        var m = Float.MAX_VALUE
        for (i in 0 until N - 1) {
            val d = segDist(x, y, ux[i], uy[i], ux[i + 1], uy[i + 1])
            if (d < m) m = d
        }
        return m
    }

    private fun scoreWord(word: String): Float? {
        // Build the ideal polyline; a doubled letter is one key, so it collapses to one point.
        // İdeal çoklu çizgiyi kur; çift harf tek tuştur, tek noktaya iner.
        var count = 0
        var prev = '\u0000'
        for (c in word) {
            if (c == prev) continue
            if (c.code >= 0x200 || !has[c.code]) return null
            if (keyDist[c.code] > keyW * PASS_RADIUS) return null
            if (count >= px.size) return null
            px[count] = kx[c.code]
            py[count] = ky[c.code]
            count++
            prev = c
        }
        val last = word[word.length - 1].code
        val ex = kx[last] - ux[N - 1]
        val ey = ky[last] - uy[N - 1]
        if (sqrt(ex * ex + ey * ey) > keyW * END_RADIUS) return null
        var idealLen = 0f
        for (i in 1 until count) {
            val dx = px[i] - px[i - 1]
            val dy = py[i] - py[i - 1]
            idealLen += sqrt(dx * dx + dy * dy)
        }
        if (count == 1) {
            // Single-key word: only a short wiggle on that key matches. / Tek tuşlu kelime: yalnız o tuşta kısa iz.
            if (pathLen > keyW * 1.5f) return null
        } else {
            val ratio = pathLen / max(idealLen, keyW * 0.5f)
            if (ratio < 0.55f || ratio > 2.6f) return null
        }
        resamplePoly(count)
        var loc = 0f
        for (i in 0 until N) {
            val dx = wx[i] - ux[i]
            val dy = wy[i] - uy[i]
            loc += sqrt(dx * dx + dy * dy)
        }
        loc /= N * keyW
        normalizeShape(wx, wy, ws, wt)
        var shape = 0f
        for (i in 0 until N) {
            val dx = ws[i] - sx[i]
            val dy = wt[i] - sy[i]
            shape += sqrt(dx * dx + dy * dy)
        }
        shape /= N
        // Short paths have little shape information, so lean on location for them.
        // Kısa izlerde şekil bilgisi az, bu yüzden konuma dayan.
        val shapeWeight = if (idealLen < keyW * 2f) SHAPE_W * 0.4f else SHAPE_W
        return -(LOC_W * loc + shapeWeight * shape)
    }

    private fun resamplePoly(count: Int) {
        if (count == 1) {
            wx.fill(px[0]); wy.fill(py[0]); return
        }
        var total = 0f
        for (i in 1 until count) total += dist(px[i - 1], py[i - 1], px[i], py[i])
        val step = total / (N - 1)
        var seg = 1
        var segStart = 0f
        var segLen = dist(px[0], py[0], px[1], py[1])
        for (k in 0 until N) {
            val target = step * k
            while (seg < count - 1 && target > segStart + segLen) {
                segStart += segLen
                seg++
                segLen = dist(px[seg - 1], py[seg - 1], px[seg], py[seg])
            }
            val f = if (segLen > 0f) ((target - segStart) / segLen).coerceIn(0f, 1f) else 0f
            wx[k] = px[seg - 1] + (px[seg] - px[seg - 1]) * f
            wy[k] = py[seg - 1] + (py[seg] - py[seg - 1]) * f
        }
    }

    private fun resample(xs: List<Float>, ys: List<Float>, outX: FloatArray, outY: FloatArray) {
        val m = xs.size
        var total = 0f
        for (i in 1 until m) total += dist(xs[i - 1], ys[i - 1], xs[i], ys[i])
        if (total <= 0f) {
            outX.fill(xs[0]); outY.fill(ys[0]); return
        }
        val step = total / (N - 1)
        var seg = 1
        var segStart = 0f
        var segLen = dist(xs[0], ys[0], xs[1], ys[1])
        for (k in 0 until N) {
            val target = step * k
            while (seg < m - 1 && target > segStart + segLen) {
                segStart += segLen
                seg++
                segLen = dist(xs[seg - 1], ys[seg - 1], xs[seg], ys[seg])
            }
            val f = if (segLen > 0f) ((target - segStart) / segLen).coerceIn(0f, 1f) else 0f
            outX[k] = xs[seg - 1] + (xs[seg] - xs[seg - 1]) * f
            outY[k] = ys[seg - 1] + (ys[seg] - ys[seg - 1]) * f
        }
    }

    /** Centroid to origin, longest bounding-box side to 1. / Ağırlık merkezi orijine, en uzun kenar 1'e. */
    private fun normalizeShape(xs: FloatArray, ys: FloatArray, outX: FloatArray, outY: FloatArray) {
        var cx = 0f
        var cy = 0f
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (i in 0 until N) {
            cx += xs[i]; cy += ys[i]
            if (xs[i] < minX) minX = xs[i]
            if (xs[i] > maxX) maxX = xs[i]
            if (ys[i] < minY) minY = ys[i]
            if (ys[i] > maxY) maxY = ys[i]
        }
        cx /= N; cy /= N
        // Never scale tiny shapes up past one key, or a near-tap would look like any word.
        // Çok küçük şekiller bir tuştan fazla büyütülmez; yoksa dokunuşa yakın iz her kelimeye benzer.
        val s = max(max(maxX - minX, maxY - minY), keyW)
        for (i in 0 until N) {
            outX[i] = (xs[i] - cx) / s
            outY[i] = (ys[i] - cy) / s
        }
    }

    private fun polyLength(path: List<GlidePoint>): Float {
        var t = 0f
        for (i in 1 until path.size) t += dist(path[i - 1].x, path[i - 1].y, path[i].x, path[i].y)
        return t
    }

    private fun dist(ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = ax - bx
        val dy = ay - by
        return sqrt(dx * dx + dy * dy)
    }

    private fun segDist(x: Float, y: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val vx = bx - ax
        val vy = by - ay
        val l2 = vx * vx + vy * vy
        val t = if (l2 > 0f) (((x - ax) * vx + (y - ay) * vy) / l2).coerceIn(0f, 1f) else 0f
        return dist(x, y, ax + vx * t, ay + vy * t)
    }

    companion object {
        const val N = 48
        const val START_RADIUS = 1.1f
        const val END_RADIUS = 1.1f
        /** Every letter's key must be this close (key widths) to the path. / Her harfin tuşu ize bu kadar yakın olmalı. */
        const val PASS_RADIUS = 0.9f
        const val LOC_W = 6f
        const val SHAPE_W = 10f
    }
}
