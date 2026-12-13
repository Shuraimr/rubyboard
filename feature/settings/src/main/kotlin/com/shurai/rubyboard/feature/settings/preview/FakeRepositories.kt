// In-memory repositories for @Previews (and handy for UI tests). Nothing is persisted.
// @Preview'lar için bellekte depolar (UI testlerinde de işe yarar). Hiçbir şey kalıcı değildir.
package com.shurai.rubyboard.feature.settings.preview

import com.shurai.rubyboard.core.model.ClipItem
import com.shurai.rubyboard.core.model.ClipboardRepository
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.LearnedData
import com.shurai.rubyboard.core.model.LearnedWordsRepository
import com.shurai.rubyboard.core.model.SettingsRepository
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class FakeSettingsRepository(initial: KeyboardSettings = KeyboardSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: StateFlow<KeyboardSettings> = state
    override suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings) = state.update(transform)
}

class FakeLearnedWordsRepository(initial: LearnedData = SAMPLE_LEARNED) : LearnedWordsRepository {
    private val state = MutableStateFlow(initial)
    override val data: StateFlow<LearnedData> = state
    override suspend fun save(data: LearnedData) {
        state.value = data
    }
    override suspend fun update(transform: (LearnedData) -> LearnedData) = state.update(transform)
    override suspend fun clear() {
        state.value = LearnedData()
    }
    override suspend fun export(out: OutputStream) = Unit
    override suspend fun import(input: InputStream) = Unit

    companion object {
        val SAMPLE_LEARNED = LearnedData(
            words = mapOf(
                "tr" to mapOf("merhabalar" to 12, "kadıköy" to 3, "toplantı" to 7),
                "en" to mapOf("standup" to 5, "deploy" to 2),
            ),
            pairs = mapOf("tr" to mapOf("iyi akşamlar" to 4)),
            userWords = mapOf("tr" to setOf("RUBY", "Kadıköy", "tela")),
        )
    }
}

class FakeClipboardRepository(initial: List<ClipItem> = emptyList()) : ClipboardRepository {
    private val state = MutableStateFlow(initial)
    override val items: StateFlow<List<ClipItem>> = state
    override suspend fun add(text: String, sensitive: Boolean) {
        if (sensitive) return
        state.update { list ->
            listOf(ClipItem(id = (list.maxOfOrNull { it.id } ?: 0) + 1, text = text, timeMs = System.currentTimeMillis())) +
                list.filter { it.text != text }
        }
    }
    override suspend fun setPinned(id: Long, pinned: Boolean) = state.update { l -> l.map { if (it.id == id) it.copy(pinned = pinned) else it } }
    override suspend fun delete(id: Long) = state.update { l -> l.filter { it.id != id } }
    override suspend fun clear(keepPinned: Boolean) = state.update { l -> if (keepPinned) l.filter { it.pinned } else emptyList() }
    override suspend fun prune(settings: KeyboardSettings, nowMs: Long) = Unit
}
