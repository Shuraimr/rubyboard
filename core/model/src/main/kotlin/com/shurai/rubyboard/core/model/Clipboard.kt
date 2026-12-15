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
