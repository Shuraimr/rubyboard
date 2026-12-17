// Pure decisions of the strip and panels, kept free of Compose so they are unit-tested.
// Şerit ve panellerin saf kararları; birim testli olsunlar diye Compose'dan bağımsız.
package com.shurai.rubyboard.feature.panels

import com.shurai.rubyboard.core.model.ClipItem
import com.shurai.rubyboard.core.model.KeyAction
import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Panel
import com.shurai.rubyboard.core.model.StripContent
import com.shurai.rubyboard.core.model.Suggestion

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

/**
 * Opacity of the strip bar's own background. Solid over a theme colour; over an image it is translucent but
 * never below 82 %, because text and icons on the strip must stay readable whatever the picture is.
 * Şerit çubuğunun kendi zemininin opaklığı. Tema renginde tam; resimde yarı saydam ama %82'nin altına inmez,
 * çünkü şeritteki yazı ve simgeler resim ne olursa olsun okunmalıdır.
 */
internal fun stripSurfaceAlpha(settings: KeyboardSettings?): Float =
    if (settings != null && settings.background == KeyboardBackground.IMAGE) {
        surfaceAlpha(settings).coerceIn(STRIP_MIN_IMAGE_ALPHA, STRIP_MAX_IMAGE_ALPHA)
    } else {
        1f
    }

internal const val STRIP_MIN_IMAGE_ALPHA = 0.82f
internal const val STRIP_MAX_IMAGE_ALPHA = 0.92f

/**
 * The search field's X: first clears the query (StartEmojiSearch resets it to ""), only an empty field closes.
 * Why: a mistyped query should not throw the user out of search.
 * Arama alanının X'i: önce sorguyu siler (StartEmojiSearch onu "" yapar), yalnız boş alan kapatır.
 * Neden: yanlış yazılan sorgu kullanıcıyı aramadan atmamalı.
 */
internal fun emojiSearchClearAction(query: String): KeyAction =
    if (query.isNotEmpty()) KeyAction.StartEmojiSearch else KeyAction.StopEmojiSearch

/**
 * Whether a clip card hides its text: sensitive clips stay masked until the user taps "show".
 * Kart metnini gizler mi: hassas kopyalar kullanıcı "göster"e dokunana dek maskeli kalır.
 */
internal fun isMasked(item: ClipItem, revealed: Boolean): Boolean = item.sensitive && !revealed

/** Fixed-length mask: the real length is not leaked. / Sabit uzunlukta maske: gerçek uzunluk sızmaz. */
internal const val CLIP_MASK = "••••••••"

/**
 * What the context-chip strip (Concept A) shows. Selection is a context of its own: when text is selected,
 * cut / copy / all are what the user needs, so it replaces the idle chips and suggestions. A clipboard offer
 * stays (it is time-bound and pasting over a selection is meaningful); a panel header always wins.
 * Bağlam çipli şeridin (Konsept A) gösterdiği. Seçim kendi başına bir bağlamdır: metin seçiliyken gereken
 * kes / kopyala / tümü'dür; boşta çiplerinin ve önerilerin yerini alır. Pano önerisi kalır (süreye bağlıdır,
 * seçimin üstüne yapıştırmak anlamlıdır); panel başlığı her zaman önce gelir.
 */
internal enum class StripMode { IDLE, SUGGESTIONS, OFFER, SELECTION, TOOLS, HEADER }

internal fun stripMode(strip: StripContent, hasSelection: Boolean, toolsOpen: Boolean): StripMode = when {
    strip is StripContent.PanelHeader -> StripMode.HEADER
    toolsOpen -> StripMode.TOOLS
    strip is StripContent.ClipboardOffer -> StripMode.OFFER
    hasSelection -> StripMode.SELECTION
    strip is StripContent.Suggestions && strip.items.isNotEmpty() -> StripMode.SUGGESTIONS
    else -> StripMode.IDLE
}

/**
 * Animation key of a strip view: the mode, plus the panel for headers. Same idea as [stripKey].
 * Şerit görünümünün animasyon anahtarı: kip, başlıkta panel de. [stripKey] ile aynı fikir.
 */
internal fun stripModeKey(mode: StripMode, strip: StripContent): String =
    if (mode == StripMode.HEADER) stripKey(strip) else mode.name

/**
 * Count on the "Clipboard · N" chip; null hides the count (history off or empty), so the chip never says "· 0".
 * "Pano · N" çipindeki sayı; null sayıyı gizler (geçmiş kapalı ya da boş), çip hiç "· 0" demez.
 */
internal fun clipChipCount(count: Int, historyOn: Boolean): Int? = if (historyOn && count > 0) count else null

/**
 * Order of the suggestion chips, left-aligned (Figma 272:15259): the autocorrect word first (it is what space
 * will commit), the others as ranked, the verbatim word last (it is the fallback). Duplicates and blanks dropped.
 * Öneri çiplerinin sırası, sola hizalı (Figma 272:15259): önce otomatik düzeltme (boşluk onu yazar), diğerleri
 * sıralandığı gibi, harfi harfine kelime en sonda (yedek seçenek). Tekrarlar ve boşlar atılır.
 */
internal fun suggestionChipOrder(items: List<Suggestion>): List<Suggestion> {
    val clean = items.filter { it.text.isNotBlank() }.distinctBy { it.text to it.isVerbatim }
    return clean.filter { it.isAutoCorrect } +
        clean.filter { !it.isAutoCorrect && !it.isVerbatim } +
        clean.filter { !it.isAutoCorrect && it.isVerbatim }
}

/**
 * Figma "T5 · Şerit çipi" variants: NEUTRAL = a tool (yuzey3), TONAL = primary (autocorrect, the clip to
 * paste), OUTLINED = secondary (other suggestions).
 * Figma "T5 · Şerit çipi" türleri: NEUTRAL = araç (yuzey3), TONAL = birincil (otomatik düzeltme, yapıştırılacak
 * kopya), OUTLINED = ikincil (diğer öneriler).
 */
internal enum class ChipStyle { NEUTRAL, TONAL, OUTLINED }

internal fun suggestionChipStyle(s: Suggestion): ChipStyle = if (s.isAutoCorrect) ChipStyle.TONAL else ChipStyle.OUTLINED

/**
 * Text weight class of a word in the compact landscape bar (Concept C, Figma 275:20022): autocorrect is a
 * tonal pill, ranked words plain, the verbatim word dimmed (yazi2) and without quotes, as in the design.
 * Kompakt yatay çubukta kelimenin türü (Konsept C): düzeltme tonlu hap, sıralı kelimeler düz, harfi harfine
 * kelime soluk (yazi2) ve tırnaksız, tasarımdaki gibi.
 */
internal enum class CompactWord { AUTOCORRECT, PLAIN, VERBATIM }

internal fun compactWord(s: Suggestion): CompactWord = when {
    s.isAutoCorrect -> CompactWord.AUTOCORRECT
    s.isVerbatim -> CompactWord.VERBATIM
    else -> CompactWord.PLAIN
}

/**
 * Clipboard search X: clears the query first (StartClipSearch resets it), closes only when already empty.
 * Pano araması X'i: önce sorguyu siler (StartClipSearch sıfırlar), yalnız zaten boşsa kapatır.
 */
internal fun clipSearchClearAction(query: String): KeyAction =
    if (query.isNotEmpty()) KeyAction.StartClipSearch else KeyAction.StopClipInput

/**
 * One-line view of an edited clip: line breaks shown as ⏎ so the user sees them while typing at the end.
 * Düzenlenen kopyanın tek satırlık görünümü: satır sonları ⏎ olarak görünür; kullanıcı sonda yazarken görür.
 */
internal fun editLine(text: String): String = text.replace("\r\n", "\n").replace('\n', '⏎')
