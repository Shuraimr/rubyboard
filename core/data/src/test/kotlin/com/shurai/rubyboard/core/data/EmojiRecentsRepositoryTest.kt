// Emoji recents order, cap and skin tone. / Son emojiler sırası, sınırı ve ten rengi.
package com.shurai.rubyboard.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EmojiRecentsRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After fun tearDown() = scope.cancel()

    private fun repo() = DataStoreEmojiRecentsRepository(
        PreferenceDataStoreFactory.create(scope = scope) { File(tmp.root, "emoji.preferences_pb") },
    )

    @Test fun mostRecentFirstWithoutDuplicates() = runBlocking {
        val r = repo()
        r.use("😀"); r.use("👍"); r.use("😀")
        assertEquals(listOf("😀", "👍"), r.recents.first())
    }

    @Test fun cappedAt32() = runBlocking {
        val r = repo()
        val all = (0 until 40).map { String(Character.toChars(0x1F600 + it)) }
        all.forEach { r.use(it) }
        val recents = r.recents.first()
        assertEquals(32, recents.size)
        assertEquals(all.last(), recents.first())
        assertEquals(all.reversed().take(32), recents)
    }

    @Test fun skinToneValidated() = runBlocking {
        val r = repo()
        assertNull(r.skinTone.first())
        r.setSkinTone("🏽")
        assertEquals("🏽", r.skinTone.first())
        r.setSkinTone("x")
        assertNull(r.skinTone.first())
    }
}
