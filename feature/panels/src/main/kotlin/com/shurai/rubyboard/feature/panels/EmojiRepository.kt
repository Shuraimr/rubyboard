// Loads the emoji catalogue once, lazily, off the main thread, and keeps it for the IME's lifetime.
// Why a process-wide singleton: the panel is recreated each time it opens; parsing ~1900 rows and probing
// the font for each glyph must happen only once.
// Emoji kataloğunu bir kez, tembelce, ana iş parçacığı dışında yükler ve IME ömrü boyunca tutar.
// Neden süreç geneli tekil nesne: panel her açılışta yeniden kurulur; ~1900 satırı okumak ve her glif için
// yazı tipini yoklamak yalnızca bir kez olmalı.
package com.shurai.rubyboard.feature.panels

import android.content.Context
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object EmojiRepository {
    private const val ASSET = "emoji/emoji.tsv"
    private val mutex = Mutex()

    @Volatile
    var index: EmojiIndex? = null
        private set

    /** Returns the catalogue, loading it on first use (Dispatchers.Default). / Kataloğu döndürür, ilk kullanımda yükler. */
    suspend fun load(context: Context): EmojiIndex {
        index?.let { return it }
        return mutex.withLock {
            index ?: withContext(Dispatchers.Default) {
                val paint = Paint()
                context.applicationContext.assets.open(ASSET).bufferedReader().use { reader ->
                    EmojiIndex.parse(reader) { paint.hasGlyph(it) }
                }
            }.also { index = it }
        }
    }

    /**
     * Last skin tone the emoji panel was given; the search strip API has no tone parameter.
     * Emoji paneline verilen son ten rengi; arama şeridi API'sinde ton parametresi yok.
     */
    @Volatile
    var skinTone: String? = null

    /** Search on the loaded catalogue; empty until loaded. / Yüklü katalogda arama; yüklenene dek boş. */
    fun searchEmoji(query: String, limit: Int = 40): List<EmojiEntry> =
        index?.searchEmoji(query, limit).orEmpty()
}

/** Compose helper: null while loading. / Compose yardımcısı: yüklenirken null. */
@Composable
internal fun rememberEmojiIndex(): State<EmojiIndex?> {
    val context = LocalContext.current
    return produceState(initialValue = EmojiRepository.index, context) {
        if (value == null) value = runCatching { EmojiRepository.load(context) }.getOrNull()
    }
}
