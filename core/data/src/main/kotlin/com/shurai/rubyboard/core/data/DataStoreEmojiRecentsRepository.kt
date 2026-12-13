// Recently used emoji and the default skin tone, in their own small DataStore ("emoji").
// Why a separate store: emoji taps are frequent; keeping them out of "settings" means the settings
// flow (which the whole keyboard observes) does not re-emit on every emoji.
// Son kullanılan emojiler ve varsayılan ten rengi, kendi küçük DataStore'unda ("emoji").
// Neden ayrı depo: emoji dokunuşları sıktır; "settings" dışında tutulunca bütün klavyenin izlediği
// ayar akışı her emojide yeniden yayılmaz.
package com.shurai.rubyboard.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.shurai.rubyboard.core.model.EmojiRecentsRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.json.JSONArray

class DataStoreEmojiRecentsRepository(private val dataStore: DataStore<Preferences>) : EmojiRecentsRepository {

    private val safeData = dataStore.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    override val recents: Flow<List<String>> = safeData.map { decode(it[RECENTS]) }.distinctUntilChanged()

    override val skinTone: Flow<String?> = safeData.map { it[SKIN_TONE]?.takeIf { t -> t in SKIN_TONES } }
        .distinctUntilChanged()

    override suspend fun use(emoji: String) {
        if (emoji.isBlank()) return
        dataStore.edit { prefs ->
            val list = decode(prefs[RECENTS])
            val next = (listOf(emoji) + list.filter { it != emoji }).take(MAX_RECENTS)
            if (next != list) prefs[RECENTS] = JSONArray(next).toString()
        }
    }

    override suspend fun setSkinTone(modifier: String?) {
        dataStore.edit { prefs ->
            if (modifier != null && modifier in SKIN_TONES) prefs[SKIN_TONE] = modifier else prefs.remove(SKIN_TONE)
        }
    }

    companion object {
        const val MAX_RECENTS = 32
        /** Fitzpatrick modifiers 1-2 … 6. / Fitzpatrick değiştiricileri 1-2 … 6. */
        val SKIN_TONES = setOf("🏻", "🏼", "🏽", "🏾", "🏿")
        private val RECENTS = stringPreferencesKey("recents")
        private val SKIN_TONE = stringPreferencesKey("skin_tone")

        private fun decode(raw: String?): List<String> {
            if (raw.isNullOrEmpty()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.distinct().take(MAX_RECENTS)
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
