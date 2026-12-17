// Layouts are plain data: rows of key definitions with widths in "units", so one renderer and one
// touch handler serve every page and tests can check them without Android.
// Düzenler düz veri: birim genişlikli tuş tanımlarından satırlar; böylece tek çizici ve tek dokunma
// işleyicisi her sayfaya yeter, testler de Android olmadan denetler.
package com.shurai.rubyboard.feature.keyboard.layout

import androidx.compose.runtime.Immutable
import com.shurai.rubyboard.core.model.KeyPage

/** What pressing the key does. / Tuşa basınca ne olur. */
enum class KeyKind {
    /** Types [KeyDef.text]. / [KeyDef.text] yazar. */
    CHAR,
    SHIFT,
    DELETE,
    ENTER,
    SPACE,
    /** Opens symbols page 1 (?123). / Semboller 1'i açar. */
    SYMBOLS,
    /** Opens symbols page 2 (=\<). / Semboller 2'yi açar. */
    SYMBOLS_2,
    /** Back to letters (ABC). / Harflere dön (ABC). */
    LETTERS,
    EMOJI,
}

/** How the key is painted (Figma "Tuş" variants). / Tuşun boyanışı (Figma "Tuş" türleri). */
enum class KeyStyle {
    /** yuzey3, big label (Harf). */
    LETTER,
    /** ton / tonUstu (İşlev, İşlev metin). */
    FUNCTION,
    /** vurgu pill (Giriş). */
    ENTER,
    /** yuzey3, small yazi2 label (Boşluk). */
    SPACE,
}

/**
 * Long-press choices. [rows] top to bottom; the popup opens with [defaultRow]/[defaultCol] selected
 * and centred over the key, so a plain release types the most likely choice.
 *
 * Uzun basma seçenekleri. [rows] yukarıdan aşağı; açılır pencere [defaultRow]/[defaultCol] seçili ve tuşun
 * üstünde ortalı açılır, böylece hiç kaydırmadan bırakmak en olası seçeneği yazar.
 */
@Immutable
data class PopupSpec(
    val rows: List<List<String>>,
    val defaultRow: Int = rows.lastIndex,
    val defaultCol: Int = 0,
) {
    val columns: Int get() = rows.maxOf { it.size }

    /**
     * Same cells with every row reversed, for keys near the right edge: the default stays nearest the finger.
     * Her satırı ters çevrilmiş aynı hücreler, sağ kenardaki tuşlar için: varsayılan parmağa en yakın kalır.
     */
    fun mirrored(): PopupSpec = PopupSpec(
        rows = rows.map { it.reversed() },
        defaultRow = defaultRow,
        defaultCol = rows[defaultRow].lastIndex - defaultCol,
    )
}

@Immutable
data class KeyDef(
    val kind: KeyKind,
    val style: KeyStyle,
    /** Drawn label; empty when the key draws an icon. / Çizilen etiket; simgeli tuşta boş. */
    val label: String = "",
    /** Typed text for CHAR keys. / CHAR tuşlarında yazılan metin. */
    val text: String = "",
    /** Small corner hint (digit / symbol). / Köşedeki küçük ipucu (rakam / sembol). */
    val hint: String? = null,
    val popup: PopupSpec? = null,
    /** Width in units; one unit includes one key gap. / Birim cinsinden genişlik; bir birim bir boşluk içerir. */
    val weight: Float = 1f,
    /** Lower-case letter for the glide decoder, null for non-letters. / Kaydırma çözücüsü için küçük harf. */
    val glideChar: Char? = null,
    /**
     * Draw no label (the left half of the split space bar: the language name sits once, on the right half).
     * Etiket çizme (bölünmüş boşluğun sol yarısı: dil adı bir kez, sağ yarıda durur).
     */
    val bare: Boolean = false,
)

/**
 * A row. [pad] units of empty space sit on each side (e.g. the a–l row), but touches there still go
 * to the nearest key. [heightFactor] makes the number row a little shorter, as in Figma.
 *
 * Bir satır. Her iki yanda [pad] birim boşluk durur (ör. a–l satırı), ama oraya dokunuş en yakın tuşa gider.
 * [heightFactor] sayı satırını Figma'daki gibi biraz kısaltır.
 */
@Immutable
data class KeyRow(
    val keys: List<KeyDef>,
    val pad: Float = 0f,
    val heightFactor: Float = 1f,
    /**
     * Split keyboard (landscape, Figma T5-4 Variant 2): index of the first key of the right half; -1 = one
     * piece. Each half fills its own band, so the two halves are measured separately.
     * Bölünmüş klavye (yatay, Figma T5-4 Varyant 2): sağ yarının ilk tuşunun indeksi; -1 = tek parça. Her yarı
     * kendi bandını doldurur; iki yarı ayrı ölçülür.
     */
    val splitAt: Int = -1,
) {
    val units: Float get() = keys.sumOf { it.weight.toDouble() }.toFloat() + pad * 2
    val isSplit: Boolean get() = splitAt >= 0
    val leftUnits: Float get() = keys.take(splitAt.coerceAtLeast(0)).sumOf { it.weight.toDouble() }.toFloat()
    val rightUnits: Float get() = keys.drop(splitAt.coerceAtLeast(0)).sumOf { it.weight.toDouble() }.toFloat()
}

@Immutable
data class KeyLayout(
    val page: KeyPage,
    val rows: List<KeyRow>,
) {
    val keyCount: Int get() = rows.sumOf { it.keys.size }
    val isSplit: Boolean get() = rows.any { it.isSplit }
}
