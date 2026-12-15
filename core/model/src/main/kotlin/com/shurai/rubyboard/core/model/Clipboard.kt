// Clipboard history item. / Pano geçmişi öğesi.
package com.shurai.rubyboard.core.model

data class ClipItem(
    val id: Long,
    val text: String,
    val timeMs: Long,
    val pinned: Boolean = false,
    /**
     * Password / one-time code: the panel shows it masked until the user reveals it. Why a flag on the item
     * and not only in storage: a sensitive clip the user pins is kept, but must still not be shown openly.
     * Şifre / tek kullanımlık kod: panel, kullanıcı gösterene dek maskeli gösterir. Neden öğede bayrak, yalnız
     * depoda değil: kullanıcının sabitlediği hassas kopya saklanır ama yine açıkça gösterilmemelidir.
     */
    val sensitive: Boolean = false,
)

/**
 * Text the user is typing for the clipboard panel instead of the app: a search query or an edited clip.
 * Why the keyboard routes keys here: a text field inside the IME window cannot get its own keyboard, so while
 * this is active the controller sends Text / Space / Backspace into [text] (like emojiSearchQuery).
 * Kullanıcının uygulama yerine pano paneli için yazdığı metin: arama sorgusu ya da düzenlenen kopya.
 * Neden klavye tuşları buraya yönlendirir: IME penceresindeki metin alanı kendi klavyesini alamaz; bu etkinken
 * denetleyici Text / Space / Backspace'i [text]'e yollar (emojiSearchQuery gibi).
 */
sealed interface ClipInput {
    val text: String

    data class Search(override val text: String = "") : ClipInput
    data class Edit(val id: Long, override val text: String) : ClipInput

    fun withText(text: String): ClipInput = when (this) {
        is Search -> copy(text = text)
        is Edit -> copy(text = text)
    }

    /** Appends typed text (letters, space, newline, emoji). / Yazılan metni ekler. */
    fun type(typed: String): ClipInput = withText(text + typed)

    /** Deletes the last character without splitting a surrogate pair. / Son karakteri vekil çifti bölmeden siler. */
    fun backspace(): ClipInput {
        if (text.isEmpty()) return this
        val cut = if (text.length >= 2 && Character.isSurrogatePair(text[text.length - 2], text[text.length - 1])) 2 else 1
        return withText(text.dropLast(cut))
    }
}
