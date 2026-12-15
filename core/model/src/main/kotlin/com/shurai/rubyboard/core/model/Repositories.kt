// Storage contracts. core:data implements them (DataGraph); UI modules only see these interfaces,
// so settings screens and panels compile and test without Android storage.
// Depolama sözleşmeleri. core:data uygular (DataGraph); arayüz modülleri yalnız bu arayüzleri görür,
// böylece ayar ekranları ve paneller Android deposu olmadan derlenir ve test edilir.
package com.shurai.rubyboard.core.model

import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<KeyboardSettings>
    suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings)
}

interface ClipboardRepository {
    /** Newest first, pinned items included. / En yeni önce, sabitlenenler dahil. */
    val items: Flow<List<ClipItem>>
    /** Adds (or moves to top if identical text exists). Sensitive text is kept only briefly. / Ekler; aynı metin varsa en üste taşır. Hassas metin kısa süre tutulur. */
    suspend fun add(text: String, sensitive: Boolean = false)
    suspend fun setPinned(id: Long, pinned: Boolean)
    /**
     * Replaces a clip's text in place (same id; merges with a clip that already has that text). Default no-op so
     * existing fakes keep compiling.
     * Kopyanın metnini yerinde değiştirir (aynı kimlik; o metne sahip kopyayla birleşir). Varsayılan boş; mevcut
     * sahteler derlenmeye devam eder.
     */
    suspend fun edit(id: Long, text: String) {}
    suspend fun delete(id: Long)
    suspend fun clear(keepPinned: Boolean = true)
    /** Drops expired / overflow items according to [settings]. / Süresi dolan ve fazla öğeleri atar. */
    suspend fun prune(settings: KeyboardSettings, nowMs: Long = System.currentTimeMillis())
}

interface LearnedWordsRepository {
    val data: Flow<LearnedData>
    suspend fun save(data: LearnedData)
    suspend fun update(transform: (LearnedData) -> LearnedData)
    suspend fun clear()
    /** JSON export/import for the personal dictionary. / Kişisel sözlük için JSON dışa/içe aktarma. */
    suspend fun export(out: OutputStream)
    suspend fun import(input: InputStream)
}

interface EmojiRecentsRepository {
    /** Most recent first, at most 32. / En son kullanılan önce, en çok 32. */
    val recents: Flow<List<String>>
    suspend fun use(emoji: String)
    /** Fitzpatrick modifier ("🏽") or null for default. / Ten rengi değiştirici ya da varsayılan için null. */
    val skinTone: Flow<String?>
    suspend fun setSkinTone(modifier: String?)
}
