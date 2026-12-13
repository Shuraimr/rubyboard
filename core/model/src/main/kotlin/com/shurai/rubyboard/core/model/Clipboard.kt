// Clipboard history item. / Pano geçmişi öğesi.
package com.shurai.rubyboard.core.model

data class ClipItem(
    val id: Long,
    val text: String,
    val timeMs: Long,
    val pinned: Boolean = false,
)
