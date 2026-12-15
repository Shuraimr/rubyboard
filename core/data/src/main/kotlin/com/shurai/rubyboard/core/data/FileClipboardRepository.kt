// Clipboard history in filesDir/clipboard.json, mirrored in memory so the panel opens instantly.
// Why a file and not DataStore: the list is rewritten as a whole, can hold long texts, and we want
// sensitive clips to live in memory only, never touching disk.
// Pano geçmişi filesDir/clipboard.json'da, bellekte de tutulur ki panel anında açılsın.
// Neden DataStore değil dosya: liste bütün olarak yazılır, uzun metin tutabilir ve hassas kopyaların
// yalnız bellekte yaşamasını, diske hiç dokunmamasını istiyoruz.
package com.shurai.rubyboard.core.data

import com.shurai.rubyboard.core.model.ClipItem
import com.shurai.rubyboard.core.model.ClipboardRepository
import com.shurai.rubyboard.core.model.KeyboardSettings
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class FileClipboardRepository(
    private val file: File,
    /** Runs the delayed clean-up of sensitive clips. / Hassas kopyaların gecikmeli temizliğini çalıştırır. */
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : ClipboardRepository {

    /**
     * One history row; [sensitive] rows are memory-only and expire (never written to disk). item.sensitive is the
     * separate "show masked" flag: it survives pinning and is persisted, so a pinned password stays hidden.
     * Bir geçmiş satırı; [sensitive] satırlar yalnız bellekte yaşar ve süresi dolar (diske yazılmaz). item.sensitive
     * ayrı "maskeli göster" bayrağıdır: sabitlemeden sonra da kalır ve kaydedilir; sabitlenen şifre gizli kalır.
     */
    private data class Entry(val item: ClipItem, val sensitive: Boolean)

    private val mutex = Mutex()
    private var loaded = false
    private var entries: List<Entry> = emptyList()
    private var nextId = 1L
    /** Last settings seen via prune(); add() applies the same limits. / prune() ile gelen son ayarlar; add() aynı sınırları uygular. */
    @Volatile private var limits: KeyboardSettings = KeyboardSettings()
    private val state = MutableStateFlow<List<ClipItem>>(emptyList())

    override val items: Flow<List<ClipItem>> = flow {
        // First collector pays the disk read once (off the main thread); later ones get the cache.
        // İlk toplayıcı disk okumasını bir kez öder (ana iş parçacığı dışında); sonrakiler önbelleği alır.
        if (!loaded) mutex.withLock { ensureLoadedLocked() }
        emitAll(state)
    }

    override suspend fun add(text: String, sensitive: Boolean) {
        if (text.isBlank()) return
        val capped = capText(text)
        val now = clock()
        mutate(now) { list ->
            val index = list.indexOfFirst { it.item.text == capped }
            if (index >= 0) {
                // Same text again: move to top, keep id and pin; once stored normally it stays stored.
                // Aynı metin yine: en üste taşı, kimlik ve sabitleme kalsın; normal kaydedildiyse öyle kalır.
                val old = list.removeAt(index)
                // Seen as sensitive once → stays masked. / Bir kez hassas görüldüyse maskeli kalır.
                list.add(0, Entry(old.item.copy(timeMs = now, sensitive = old.item.sensitive || sensitive), old.sensitive && sensitive))
            } else {
                list.add(0, Entry(ClipItem(id = nextId++, text = capped, timeMs = now, sensitive = sensitive), sensitive))
            }
        }
        if (sensitive) {
            scope.launch {
                delay(SENSITIVE_LIFETIME_MS + 50)
                mutate(clock()) { }
            }
        }
    }

    override suspend fun setPinned(id: Long, pinned: Boolean) = mutate(clock()) { list ->
        val i = list.indexOfFirst { it.item.id == id }
        // A pinned sensitive clip becomes a normal one: pinning is an explicit "keep this".
        // Sabitlenen hassas kopya normale döner: sabitlemek açıkça "bunu tut" demektir.
        if (i >= 0) list[i] = Entry(list[i].item.copy(pinned = pinned), list[i].sensitive && !pinned)
    }

    /**
     * Replaces an existing clip's text in place while keeping its id and pin state. If another clip
     * already holds the same text, they are merged so history stays deduplicated.
     * Var olan bir kopyanın metnini kimlik ve sabitleme durumunu koruyarak yerinde günceller. Aynı metin
     * başka bir kopyada zaten varsa geçmişte yinelenme olmasın diye birleştirir.
     */
    override suspend fun edit(id: Long, text: String) {
        if (text.isBlank()) return
        val capped = capText(text)
        mutate(clock()) { list ->
            val i = list.indexOfFirst { it.item.id == id }
            if (i < 0) return@mutate
            val old = list[i]
            if (old.item.text == capped) return@mutate
            val dupIndex = list.indexOfFirst { it.item.id != id && it.item.text == capped }
            if (dupIndex >= 0) {
                val dup = list[dupIndex]
                val pinned = old.item.pinned || dup.item.pinned
                val masked = old.item.sensitive || dup.item.sensitive
                list[i] = Entry(
                    item = old.item.copy(text = capped, pinned = pinned, sensitive = masked),
                    sensitive = old.sensitive && dup.sensitive && !pinned,
                )
                list.removeAt(dupIndex)
            } else {
                list[i] = Entry(old.item.copy(text = capped), old.sensitive)
            }
        }
    }

    override suspend fun delete(id: Long) = mutate(clock()) { list -> list.removeAll { it.item.id == id } }

    override suspend fun clear(keepPinned: Boolean) = mutate(clock()) { list ->
        if (keepPinned) list.removeAll { !it.item.pinned } else list.clear()
    }

    override suspend fun prune(settings: KeyboardSettings, nowMs: Long) {
        limits = settings
        mutate(nowMs) { }
    }

    /** Applies [block], then limits, then persists if the stored part changed. / [block], sınırlar, sonra gerekirse kayıt. */
    private suspend fun mutate(nowMs: Long, block: (MutableList<Entry>) -> Unit) {
        mutex.withLock {
            ensureLoadedLocked()
            val before = entries
            val list = before.toMutableList()
            block(list)
            applyLimits(list, limits, nowMs)
            if (list == before) return
            entries = list
            state.value = list.map { it.item }
            if (persisted(list) != persisted(before)) writeLocked(list)
        }
    }

    private fun applyLimits(list: MutableList<Entry>, s: KeyboardSettings, nowMs: Long) {
        list.removeAll { it.sensitive && nowMs - it.item.timeMs >= SENSITIVE_LIFETIME_MS }
        val expiryMs = s.clipboardExpiryMinutes.coerceIn(CLIPBOARD_EXPIRY_RANGE) * 60_000L
        if (expiryMs > 0) list.removeAll { !it.item.pinned && nowMs - it.item.timeMs >= expiryMs }
        val max = s.clipboardMaxItems.coerceIn(CLIPBOARD_MAX_ITEMS_RANGE)
        var unpinned = 0
        // List is newest first, so the oldest unpinned rows are the ones dropped.
        // Liste en yeniden eskiye; atılanlar en eski sabitlenmemiş satırlardır.
        val it = list.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (!e.item.pinned && ++unpinned > max) it.remove()
        }
    }

    private fun persisted(list: List<Entry>) = list.filter { !it.sensitive }.map { it.item }

    private suspend fun ensureLoadedLocked() {
        if (loaded) return
        withContext(ioDispatcher) {
            val raw = file.readTextOrNull()
            if (raw != null) {
                try {
                    val root = JSONObject(raw)
                    val arr = root.optJSONArray("items") ?: JSONArray()
                    val read = ArrayList<Entry>(arr.length())
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val text = o.optString("text")
                        if (text.isBlank()) continue
                        read += Entry(
                            ClipItem(
                                o.getLong("id"),
                                capText(text),
                                o.optLong("time"),
                                o.optBoolean("pinned"),
                                sensitive = o.optBoolean("sensitive"),
                            ),
                            sensitive = false,
                        )
                    }
                    entries = read
                    nextId = maxOf(root.optLong("nextId", 1L), (read.maxOfOrNull { it.item.id } ?: 0L) + 1)
                } catch (_: Exception) {
                    file.quarantine()
                }
            }
        }
        loaded = true
        state.value = entries.map { it.item }
    }

    private suspend fun writeLocked(list: List<Entry>) = withContext(ioDispatcher) {
        val arr = JSONArray()
        for (item in persisted(list)) {
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("text", item.text)
                    .put("time", item.timeMs)
                    .put("pinned", item.pinned)
                    .put("sensitive", item.sensitive),
            )
        }
        val root = JSONObject().put("version", FORMAT_VERSION).put("nextId", nextId).put("items", arr)
        try {
            file.writeTextAtomically(root.toString())
        } catch (_: Exception) {
            // Disk full / IO error: keep the in-memory history, try again on next change.
            // Disk dolu / GÇ hatası: bellekteki geçmiş kalsın, sonraki değişiklikte yeniden denenir.
        }
    }

    companion object {
        const val MAX_TEXT_LENGTH = 10_000
        /** Sensitive clips (passwords, OTPs) vanish after this. / Hassas kopyalar (şifre, tek kullanımlık kod) bundan sonra silinir. */
        const val SENSITIVE_LIFETIME_MS = 20_000L
        private const val FORMAT_VERSION = 1

        /** Caps huge clips without splitting a surrogate pair. / Dev kopyaları vekil çifti bölmeden kırpar. */
        internal fun capText(text: String): String {
            if (text.length <= MAX_TEXT_LENGTH) return text
            val end = if (Character.isHighSurrogate(text[MAX_TEXT_LENGTH - 1])) MAX_TEXT_LENGTH - 1 else MAX_TEXT_LENGTH
            return text.substring(0, end)
        }
    }
}
