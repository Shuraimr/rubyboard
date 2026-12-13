// Process-wide storage singletons. The IME service and the settings activity run in the same process,
// so both get the very same repositories and see each other's changes live through the flows.
// Why singletons are mandatory: DataStore forbids two instances on one file, and two clipboard caches
// would overwrite each other's JSON.
// Süreç genelinde depo tekilleri. IME hizmeti ve ayar etkinliği aynı süreçte; ikisi de aynı depoları alır
// ve birbirinin değişikliğini akışlardan canlı görür.
// Neden tekil şart: DataStore aynı dosyada iki örneğe izin vermez; iki pano önbelleği de birbirinin JSON'unu ezer.
package com.shurai.rubyboard.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.shurai.rubyboard.core.model.ClipboardRepository
import com.shurai.rubyboard.core.model.EmojiRecentsRepository
import com.shurai.rubyboard.core.model.SettingsRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object DataGraph {
    /** Lives as long as the process; storage work only. / Süreç boyunca yaşar; yalnız depo işi. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var settingsRepo: DataStoreSettingsRepository? = null
    @Volatile private var clipboardRepo: FileClipboardRepository? = null
    @Volatile private var learnedRepo: FileLearnedWordsRepository? = null
    @Volatile private var emojiRepo: DataStoreEmojiRecentsRepository? = null

    fun settings(context: Context): SettingsRepository = settingsImpl(context.applicationContext)

    fun clipboard(context: Context): ClipboardRepository {
        clipboardRepo?.let { return it }
        val app = context.applicationContext
        return synchronized(this) {
            clipboardRepo ?: FileClipboardRepository(File(app.filesDir, "clipboard.json"), scope).also { repo ->
                clipboardRepo = repo
                // Re-apply expiry / max size whenever the user changes them, also on start.
                // Kullanıcı süre / en çok öğe ayarını değiştirince, başlangıçta da yeniden uygula.
                scope.launch { settingsImpl(app).settings.collect { repo.prune(it) } }
            }
        }
    }

    /** Returns the concrete type so callers can flush() on destroy. / onDestroy'da flush() için somut türü döner. */
    fun learnedWords(context: Context): FileLearnedWordsRepository {
        learnedRepo?.let { return it }
        val app = context.applicationContext
        return synchronized(this) {
            learnedRepo ?: FileLearnedWordsRepository(File(app.filesDir, "learned.json"), scope).also { learnedRepo = it }
        }
    }

    fun emojiRecents(context: Context): EmojiRecentsRepository {
        emojiRepo?.let { return it }
        val app = context.applicationContext
        return synchronized(this) {
            emojiRepo ?: DataStoreEmojiRecentsRepository(
                PreferenceDataStoreFactory.create(scope = scope) { app.preferencesDataStoreFile("emoji") },
            ).also { emojiRepo = it }
        }
    }

    private fun settingsImpl(app: Context): DataStoreSettingsRepository {
        settingsRepo?.let { return it }
        return synchronized(this) {
            settingsRepo ?: DataStoreSettingsRepository(
                PreferenceDataStoreFactory.create(scope = scope) { app.preferencesDataStoreFile("settings") },
            ).also { settingsRepo = it }
        }
    }
}
