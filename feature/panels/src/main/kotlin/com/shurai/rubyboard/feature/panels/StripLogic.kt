// Pure decisions of the strip and panels, kept free of Compose so they are unit-tested.
// Şerit ve panellerin saf kararları; birim testli olsunlar diye Compose'dan bağımsız.
package com.shurai.rubyboard.feature.panels

import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Panel
import com.shurai.rubyboard.core.model.StripContent

/**
 * Animation key of the strip: the kind of content, not its data. Why: a new suggestion list must update in
 * place (crossfading words), while toolbar ↔ suggestions ↔ offer ↔ header is a real transition.
 * Şeridin animasyon anahtarı: içeriğin türü, verisi değil. Neden: yeni öneri listesi yerinde güncellenmeli
 * (kelimeler çapraz geçişle), araç çubuğu ↔ öneri ↔ pano ↔ başlık ise gerçek bir geçiştir.
 */
internal fun stripKey(content: StripContent): String = when (content) {
    StripContent.Toolbar -> "toolbar"
    is StripContent.Suggestions -> "suggestions"
    is StripContent.ClipboardOffer -> "offer"
    is StripContent.PanelHeader -> "header-" + content.panel.name
}

/**
 * Remembers whether a clip arrived that the user has not looked at yet (dot on the toolbar's clipboard icon).
 * The strip only sees StripContent, so a ClipboardOffer is the signal of a new clip; opening the clipboard
 * panel clears it. Dismissing the offer does not: the clip is still unseen.
 * Kullanıcının henüz bakmadığı bir kopya gelip gelmediğini hatırlar (araç çubuğundaki pano simgesinde nokta).
 * Şerit yalnız StripContent görür; yeni kopyanın işareti ClipboardOffer'dır, pano panelini açmak onu siler.
 * Öneriyi kapatmak silmez: kopya hâlâ görülmedi.
 */
internal class NewClipTracker {
    private var unseen: String? = null
    private var seenText: String? = null

    /** @return true while there is an unseen clip. / Görülmemiş kopya varken true. */
    fun update(strip: StripContent, panel: Panel?): Boolean {
        val clipboardOpen = panel == Panel.CLIPBOARD ||
            (strip is StripContent.PanelHeader && strip.panel == Panel.CLIPBOARD)
        when {
            clipboardOpen -> {
                seenText = unseen ?: seenText
                unseen = null
            }
            // The same offer shown again after the panel was opened is not new.
            // Panel açıldıktan sonra yeniden gösterilen aynı öneri yeni değildir.
            strip is StripContent.ClipboardOffer && strip.text != seenText -> unseen = strip.text
        }
        return unseen != null
    }
}

/**
 * Groups a one-time code for reading at a glance: "482913" → "482 913", "12345678" → "1234 5678".
 * Letter codes stay as they are. Only for display; the paste is always the bare code.
 * Tek kullanımlık kodu bir bakışta okunacak şekilde gruplar; harfli kodlar olduğu gibi kalır. Yalnız gösterim;
 * yapıştırılan her zaman çıplak kod.
 */
internal fun otpDisplay(code: String): String {
    val c = code.filterNot { it.isWhitespace() || it == '-' }
    if (!c.all { it.isDigit() }) return c
    return when (c.length) {
        6 -> c.substring(0, 3) + " " + c.substring(3)
        8 -> c.substring(0, 4) + " " + c.substring(4)
        else -> c
    }
}

/**
 * Opacity of panel surfaces (cards, keys, chips): over an image background they let it show through.
 * Panel yüzeylerinin (kart, tuş, hap) opaklığı: resimli arka planda resmin görünmesine izin verir.
 */
internal fun surfaceAlpha(settings: KeyboardSettings?): Float =
    if (settings != null && settings.background == KeyboardBackground.IMAGE) {
        settings.keyOpacityPercent.coerceIn(40, 100) / 100f
    } else {
        1f
    }
