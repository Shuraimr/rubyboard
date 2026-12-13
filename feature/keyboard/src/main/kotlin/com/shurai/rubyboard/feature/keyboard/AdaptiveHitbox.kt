// Predictive touch targets (settings.adaptiveHitbox). A wrong guess must never make typing harder than
// a normal keyboard, so the design is deliberately conservative:
//  * every key keeps an untouchable core (inner 65 %) that always maps to itself;
//  * only letters compete, and only with direct neighbours (same row ±1, adjacent rows);
//  * a touch moves away from the normal key only toward a letter that is MORE likely than it;
//  * a key can grow at most 25 % of its own size past the normal border;
//  * flat or empty predictions (peak < 0.25) give exactly the normal result; above that the prior
//    fades in smoothly up to full strength at peak 0.5, so there is no sudden jump.
// Tahmine dayalı dokunma alanı (settings.adaptiveHitbox). Yanlış tahmin yazmayı normal klavyeden asla
// zorlaştırmamalı; bu yüzden tasarım bilerek temkinli:
//  * her tuşun dokunulmaz bir çekirdeği (içteki %65) vardır, orası hep o tuşa gider;
//  * yalnız harfler ve yalnız doğrudan komşular yarışır (aynı satır ±1, bitişik satırlar);
//  * dokunuş normal tuştan yalnız ondan DAHA olası bir harfe kayar;
//  * bir tuş normal sınırın ötesine en çok kendi boyunun %25'i kadar büyür;
//  * düz ya da boş tahmin (tepe < 0,25) tam olarak normal sonucu verir; üstünde öncel yumuşakça devreye
//    girer, 0,5 tepede tam güce ulaşır; ani sıçrama olmaz.
package com.shurai.rubyboard.feature.keyboard

import kotlin.math.abs
import kotlin.math.ln

internal object AdaptiveHitbox {

    /**
     * Tuning knobs, separate so tests can isolate each rule. / Ayar düğmeleri; testler her kuralı ayrı sınasın diye ayrı.
     *
     * @param coreFraction inner part of a key (width and height) that always maps to it. / Tuşun hep kendine giden iç payı.
     * @param maxGrowth how far (fraction of the key's own width/height) a key may grow past the normal border.
     *   / Tuşun normal sınırın ötesine (kendi en/boyunun oranı) en çok ne kadar büyüyebileceği.
     * @param minPeak below this top probability the prediction is ignored. / Tepe olasılık bunun altındaysa tahmin yok sayılır.
     * @param fullPeak top probability where the prior reaches full strength. / Öncelin tam güce ulaştığı tepe olasılık.
     * @param sigma spread of the touch distribution, in key sizes. / Dokunuş dağılımının yayılımı, tuş boyu cinsinden.
     * @param eps keeps log() finite for letters the model gives 0. / Modelin 0 verdiği harflerde log()'u sonlu tutar.
     */
    data class Params(
        val coreFraction: Float = 0.65f,
        val maxGrowth: Float = 0.25f,
        val minPeak: Float = 0.25f,
        val fullPeak: Float = 0.5f,
        val sigma: Float = 0.36f,
        val eps: Float = 0.01f,
    )

    val DEFAULT = Params()

    /**
     * Key under ([x], [y]) with the border zones between letters biased by [weights] (lowercase letter →
     * probability). Returns [KeyGeometry.hitTest] unchanged whenever the rules above say so.
     *
     * Sınır bölgeleri [weights] (küçük harf → olasılık) ile eğilmiş, ([x], [y]) altındaki tuş. Yukarıdaki
     * kurallar gerektirdiğinde [KeyGeometry.hitTest]'i aynen döndürür.
     */
    fun hitTest(g: KeyGeometry, x: Float, y: Float, weights: Map<Char, Float>, p: Params = DEFAULT): Int {
        val base = g.hitTest(x, y)
        if (base < 0 || weights.isEmpty()) return base
        // Only letters take part; space, shift, delete, enter and function keys never move.
        // Yalnız harfler katılır; boşluk, shift, sil, giriş ve işlev tuşları asla kaymaz.
        val baseChar = g.keys[base].glideChar ?: return base
        var peak = 0f
        for (v in weights.values) if (v > peak) peak = v
        val confidence = ((peak - p.minPeak) / (p.fullPeak - p.minPeak)).coerceIn(0f, 1f)
        if (confidence <= 0f) return base
        if (inCore(g, base, x, y, p.coreFraction)) return base

        val pBase = weights[baseChar] ?: 0f
        var best = base
        var bestScore = score(g, base, x, y, pBase, confidence, p)
        val row = g.rowOf(base)
        for (r in (row - 1)..(row + 1)) {
            if (r < 0 || r >= g.rowCount) continue
            for (i in g.rowFirst(r) until g.rowEnd(r)) {
                if (i == base) continue
                val c = g.keys[i].glideChar ?: continue
                val pc = weights[c] ?: 0f
                // Never move a touch toward a letter that is not more likely. / Daha olası olmayan harfe asla kaydırma.
                if (pc <= pBase) continue
                if (!withinGrowth(g, i, x, y, p.maxGrowth)) continue
                val s = score(g, i, x, y, pc, confidence, p)
                if (s < bestScore) {
                    best = i
                    bestScore = s
                }
            }
        }
        return best
    }

    /** Inner [fraction] of key [i]. / [i]. tuşun içteki [fraction] payı. */
    fun inCore(g: KeyGeometry, i: Int, x: Float, y: Float, fraction: Float): Boolean =
        abs(x - g.centerX(i)) <= g.width(i) * fraction / 2f &&
            abs(y - g.centerY(i)) <= g.height(i) * fraction / 2f

    /**
     * Inside key [i]'s rectangle grown to the normal border (half gap) plus [growth] of its own size.
     * [i]. tuşun normal sınıra (yarım boşluk) ve kendi boyunun [growth] payına büyütülmüş dikdörtgeninde mi.
     */
    fun withinGrowth(g: KeyGeometry, i: Int, x: Float, y: Float, growth: Float): Boolean {
        val gx = g.hGap / 2f + g.width(i) * growth
        val gy = g.vGap / 2f + g.height(i) * growth
        return x >= g.left[i] - gx && x <= g.right[i] + gx && y >= g.top[i] - gy && y <= g.bottom[i] + gy
    }

    /**
     * Lower is better: squared distance to the key centre in key sizes over sigma², minus the log prior
     * scaled by [confidence]. / Düşük iyidir: tuş boyu cinsinden merkeze uzaklığın karesi bölü sigma², eksi
     * [confidence] ile ölçeklenmiş log öncel.
     */
    private fun score(g: KeyGeometry, i: Int, x: Float, y: Float, prob: Float, confidence: Float, p: Params): Float {
        val dx = (x - g.centerX(i)) / g.width(i)
        val dy = (y - g.centerY(i)) / g.height(i)
        return (dx * dx + dy * dy) / (p.sigma * p.sigma) - confidence * ln(prob + p.eps)
    }
}
