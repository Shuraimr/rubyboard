// Learned words (personal dictionary) in filesDir/learned.json.
// Why coalesced writes: the engine hands us a new snapshot after almost every word; writing each one
// would hit the disk dozens of times a minute. We write at most every [writeDelayMs] and on flush().
// Öğrenilen kelimeler (kişisel sözlük) filesDir/learned.json'da.
// Neden birleştirilmiş yazım: motor neredeyse her kelimeden sonra yeni anlık görüntü verir; her birini yazmak
// diske dakikada onlarca kez dokunur. En çok [writeDelayMs]'de bir ve flush() çağrılınca yazarız.
package com.shurai.rubyboard.core.data

import com.shurai.rubyboard.core.model.LearnedData
import com.shurai.rubyboard.core.model.LearnedWordsRepository
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class FileLearnedWordsRepository(
    private val file: File,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val writeDelayMs: Long = 2_000L,
) : LearnedWordsRepository {

    private val loadMutex = Mutex()
    private val writeMutex = Mutex()
    @Volatile private var loaded = false
    @Volatile private var dirty = false
    private var writeJob: Job? = null
    private val state = MutableStateFlow(LearnedData())

    override val data: Flow<LearnedData> = flow {
        ensureLoaded()
        emitAll(state)
    }

    /** Cheap: updates memory and schedules one coalesced write. / Ucuz: belleği günceller, tek birleşik yazım planlar. */
    override suspend fun save(data: LearnedData) {
        // The caller's snapshot is authoritative, so the old file need not be read first.
        // Çağıranın görüntüsü esas alınır; eski dosyayı önce okumaya gerek yok.
        loadMutex.withLock { loaded = true }
        state.value = data
        scheduleWrite()
    }

    override suspend fun update(transform: (LearnedData) -> LearnedData) {
        ensureLoaded()
        state.update(transform)
        scheduleWrite()
    }

    override suspend fun clear() {
        loadMutex.withLock { loaded = true }
        state.value = LearnedData()
        dirty = true
        flush()
    }

    override suspend fun export(out: OutputStream) {
        ensureLoaded()
        val json = encode(state.value).toString(2)
        withContext(ioDispatcher) {
            out.write(json.toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }

    /**
     * Merges an exported file into what we have: higher counts win, user words are united.
     * Dışa aktarılmış dosyayı eldekiyle birleştirir: büyük sayı kazanır, kullanıcı kelimeleri birleşir.
     * @throws IOException when the input is not a rubyboard dictionary. / Girdi rubyboard sözlüğü değilse.
     */
    override suspend fun import(input: InputStream) {
        val text = withContext(ioDispatcher) { input.readBytes().toString(Charsets.UTF_8) }
        val incoming = try {
            decode(JSONObject(text))
        } catch (e: Exception) {
            throw IOException("Not a rubyboard dictionary file", e)
        }
        ensureLoaded()
        state.update { merge(it, incoming) }
        dirty = true
        flush()
    }

    /** Writes pending changes now (call from onDestroy / on pause). / Bekleyen değişikliği hemen yazar (onDestroy'da çağır). */
    suspend fun flush() {
        synchronized(this) {
            writeJob?.cancel()
            writeJob = null
        }
        writePending()
    }

    private fun scheduleWrite() {
        dirty = true
        synchronized(this) {
            if (writeJob?.isActive == true) return
            writeJob = scope.launch {
                delay(writeDelayMs)
                // Detach before writing so a save() during the write schedules a fresh job.
                // Yazmadan önce ayrıl; yazım sırasında gelen save() yeni iş planlasın.
                synchronized(this@FileLearnedWordsRepository) { writeJob = null }
                writePending()
            }
        }
    }

    private suspend fun writePending() = writeMutex.withLock {
        if (!dirty) return@withLock
        dirty = false
        val json = encode(state.value).toString()
        withContext(ioDispatcher) {
            try {
                file.writeTextAtomically(json)
            } catch (_: Exception) {
                dirty = true
            }
        }
    }

    private suspend fun ensureLoaded() {
        if (loaded) return
        loadMutex.withLock {
            if (loaded) return
            val raw = withContext(ioDispatcher) { file.readTextOrNull() }
            if (raw != null) {
                try {
                    state.value = decode(JSONObject(raw))
                } catch (_: Exception) {
                    withContext(ioDispatcher) { file.quarantine() }
                }
            }
            loaded = true
        }
    }

    companion object {
        const val FORMAT_VERSION = 1

        internal fun encode(d: LearnedData): JSONObject {
            fun counts(m: Map<String, Map<String, Int>>) = JSONObject().apply {
                for ((lang, words) in m) put(lang, JSONObject().apply { for ((w, c) in words) put(w, c) })
            }
            return JSONObject()
                .put("version", FORMAT_VERSION)
                .put("app", "rubyboard")
                .put("words", counts(d.words))
                .put("pairs", counts(d.pairs))
                .put(
                    "userWords",
                    JSONObject().apply {
                        for ((lang, set) in d.userWords) put(lang, JSONArray().apply { set.sorted().forEach { put(it) } })
                    },
                )
        }

        internal fun decode(o: JSONObject): LearnedData {
            val version = o.optInt("version", FORMAT_VERSION)
            require(version in 1..FORMAT_VERSION) { "Unsupported version $version" }
            fun counts(key: String): Map<String, Map<String, Int>> {
                val src = o.optJSONObject(key) ?: return emptyMap()
                val out = HashMap<String, Map<String, Int>>()
                for (lang in src.keys()) {
                    val inner = src.optJSONObject(lang) ?: continue
                    val m = HashMap<String, Int>(inner.length())
                    for (w in inner.keys()) {
                        val c = inner.optInt(w, 0)
                        if (w.isNotBlank() && c > 0) m[w] = c
                    }
                    if (m.isNotEmpty()) out[lang] = m
                }
                return out
            }
            val userWords = HashMap<String, Set<String>>()
            o.optJSONObject("userWords")?.let { src ->
                for (lang in src.keys()) {
                    val arr = src.optJSONArray(lang) ?: continue
                    val set = (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }.toSet()
                    if (set.isNotEmpty()) userWords[lang] = set
                }
            }
            return LearnedData(words = counts("words"), pairs = counts("pairs"), userWords = userWords)
        }

        internal fun merge(a: LearnedData, b: LearnedData): LearnedData {
            fun mergeCounts(x: Map<String, Map<String, Int>>, y: Map<String, Map<String, Int>>) =
                (x.keys + y.keys).associateWith { lang ->
                    val mx = x[lang].orEmpty()
                    val my = y[lang].orEmpty()
                    (mx.keys + my.keys).associateWith { w -> maxOf(mx[w] ?: 0, my[w] ?: 0) }
                }
            return LearnedData(
                words = mergeCounts(a.words, b.words),
                pairs = mergeCounts(a.pairs, b.pairs),
                userWords = (a.userWords.keys + b.userWords.keys).associateWith { lang ->
                    a.userWords[lang].orEmpty() + b.userWords[lang].orEmpty()
                },
            )
        }
    }
}
