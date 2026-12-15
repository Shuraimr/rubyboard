// Clipboard history: dedupe, pins, expiry, max items, sensitive clips, persistence. / Pano geçmişi testleri.
package com.shurai.rubyboard.core.data

import com.shurai.rubyboard.core.model.KeyboardSettings
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClipboardRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var now = 1_000_000L
    private val file get() = File(tmp.root, "clipboard.json")

    @After fun tearDown() = scope.cancel()

    private fun repo() = FileClipboardRepository(file, scope, clock = { now })
    private suspend fun FileClipboardRepository.texts() = items.first().map { it.text }

    @Test fun newestFirstAndDedupeMovesToTopKeepingPin() = runBlocking {
        val r = repo()
        r.add("a"); now += 10
        r.add("b"); now += 10
        val idA = r.items.first().first { it.text == "a" }.id
        r.setPinned(idA, true)
        r.add("c"); now += 10
        r.add("a")
        assertEquals(listOf("a", "c", "b"), r.texts())
        val a = r.items.first().first()
        assertEquals(idA, a.id)
        assertTrue(a.pinned)
        assertEquals(now, a.timeMs)
    }

    @Test fun blankIgnoredAndLongTextCapped() = runBlocking {
        val r = repo()
        r.add("   \n")
        assertTrue(r.texts().isEmpty())
        r.add("x".repeat(20_000))
        assertEquals(FileClipboardRepository.MAX_TEXT_LENGTH, r.texts().single().length)
    }

    @Test fun idsIncreaseAndSurviveReload() = runBlocking {
        val r = repo()
        r.add("a"); r.add("b")
        val ids = r.items.first().map { it.id }
        assertTrue(ids[0] > ids[1])
        val r2 = repo()
        assertEquals(listOf("b", "a"), r2.texts())
        r2.add("c")
        assertTrue(r2.items.first().first().id > ids.max())
    }

    @Test fun deletedIdIsNotReused() = runBlocking {
        val r = repo()
        r.add("a"); r.add("b")
        val top = r.items.first().first().id
        r.delete(top)
        val r2 = repo()
        r2.add("c")
        assertTrue(r2.items.first().first().id > top)
    }

    @Test fun expiryDropsOldUnpinnedOnly() = runBlocking {
        val r = repo()
        r.add("old"); r.add("pinned")
        r.setPinned(r.items.first().first { it.text == "pinned" }.id, true)
        now += 30 * 60_000L
        r.add("fresh")
        r.prune(KeyboardSettings(clipboardExpiryMinutes = 20), now)
        assertEquals(listOf("fresh", "pinned"), r.texts())
        // 0 = never expire. / 0 = hiç silinmez.
        r.prune(KeyboardSettings(clipboardExpiryMinutes = 0), now + 10_000 * 60_000L)
        assertEquals(listOf("fresh", "pinned"), r.texts())
    }

    @Test fun maxItemsCountsUnpinnedOnly() = runBlocking {
        val r = repo()
        r.prune(KeyboardSettings(clipboardMaxItems = 3), now)
        r.add("p")
        r.setPinned(r.items.first().first().id, true)
        for (i in 1..5) { now += 1; r.add("t$i") }
        assertEquals(listOf("t5", "t4", "t3", "p"), r.texts())
    }

    @Test fun clearKeepsPinnedUnlessAsked() = runBlocking {
        val r = repo()
        r.add("a"); r.add("b")
        r.setPinned(r.items.first().first().id, true)
        r.clear()
        assertEquals(listOf("b"), r.texts())
        r.clear(keepPinned = false)
        assertTrue(r.texts().isEmpty())
        assertTrue(repo().texts().isEmpty())
    }

    @Test fun sensitiveClipIsMemoryOnlyAndForgotten() = runBlocking {
        val r = repo()
        r.add("normal")
        r.add("hunter2", sensitive = true)
        assertEquals(listOf("hunter2", "normal"), r.texts())
        assertFalse(file.readText().contains("hunter2"))
        // Another instance (= process restart) never sees it. / Başka örnek (= süreç yeniden başlangıcı) görmez.
        assertEquals(listOf("normal"), repo().texts())
        r.prune(KeyboardSettings(), now + FileClipboardRepository.SENSITIVE_LIFETIME_MS)
        assertEquals(listOf("normal"), r.texts())
    }

    @Test fun pinningSensitiveClipKeepsIt() = runBlocking {
        val r = repo()
        r.add("otp 1234", sensitive = true)
        r.setPinned(r.items.first().first().id, true)
        r.prune(KeyboardSettings(), now + 60_000)
        assertEquals(listOf("otp 1234"), r.texts())
        assertTrue(file.readText().contains("otp 1234"))
    }

    @Test fun sensitiveFlagIsExposedAndSurvivesPinAndReload() = runBlocking {
        val r = repo()
        r.add("normal")
        r.add("hunter2", sensitive = true)
        val items = r.items.first()
        assertTrue(items.first { it.text == "hunter2" }.sensitive)
        assertFalse(items.first { it.text == "normal" }.sensitive)
        r.setPinned(items.first { it.text == "hunter2" }.id, true)
        // Pinned → stored, but still masked after a restart. / Sabitlendi → saklanır ama yeniden başlayınca da maskeli.
        val reloaded = repo().items.first().first { it.text == "hunter2" }
        assertTrue(reloaded.pinned)
        assertTrue(reloaded.sensitive)
    }

    @Test fun normalCopyOfSensitiveTextStaysMasked() = runBlocking {
        val r = repo()
        r.add("hunter2", sensitive = true)
        r.add("hunter2")
        assertTrue(r.items.first().single().sensitive)
    }

    @Test fun editReplacesTextKeepsIdAndPersists() = runBlocking {
        val r = repo()
        r.add("helo")
        val id = r.items.first().single().id
        r.edit(id, "hello")
        assertEquals(listOf("hello"), r.texts())
        assertEquals(id, r.items.first().single().id)
        assertEquals(listOf("hello"), repo().texts())
    }

    @Test fun editIntoExistingTextMergesKeepingPin() = runBlocking {
        val r = repo()
        r.add("a"); now += 10
        r.add("b")
        val items = r.items.first()
        val idA = items.first { it.text == "a" }.id
        r.setPinned(idA, true)
        val idB = items.first { it.text == "b" }.id
        r.edit(idB, "a")
        val after = r.items.first().single()
        assertEquals(idB, after.id)
        assertTrue(after.pinned)
        // Blank edit is ignored. / Boş düzenleme yok sayılır.
        r.edit(idB, "  ")
        assertEquals(listOf("a"), r.texts())
    }

    @Test fun corruptFileStartsEmptyAndIsKeptAside() = runBlocking {
        file.writeText("{not json")
        val r = repo()
        assertTrue(r.texts().isEmpty())
        assertTrue(File(tmp.root, "clipboard.json.bad").exists())
        r.add("a")
        assertEquals(listOf("a"), repo().texts())
    }
}
