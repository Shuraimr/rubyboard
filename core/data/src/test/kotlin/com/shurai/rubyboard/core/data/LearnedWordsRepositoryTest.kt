// Learned words: coalesced writes, export/import merge. / Öğrenilen kelimeler: birleşik yazım, dışa/içe aktarma.
package com.shurai.rubyboard.core.data

import com.shurai.rubyboard.core.model.LearnedData
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LearnedWordsRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val file get() = File(tmp.root, "learned.json")

    @After fun tearDown() = scope.cancel()

    private fun repo(delayMs: Long = 60_000) = FileLearnedWordsRepository(file, scope, writeDelayMs = delayMs)

    private val sample = LearnedData(
        words = mapOf("tr" to mapOf("merhaba" to 3, "ışık" to 1)),
        pairs = mapOf("tr" to mapOf("iyi günler" to 2)),
        userWords = mapOf("tr" to setOf("Shurai")),
    )

    @Test fun saveIsCoalescedUntilFlush() = runBlocking {
        val r = repo()
        r.save(sample)
        r.save(sample.copy(userWords = emptyMap()))
        assertFalse(file.exists())
        r.flush()
        assertEquals(sample.copy(userWords = emptyMap()), repo().data.first())
    }

    @Test fun scheduledWriteHappens() = runBlocking {
        val r = repo(delayMs = 50)
        r.save(sample)
        val deadline = System.currentTimeMillis() + 5_000
        while (!file.exists() && System.currentTimeMillis() < deadline) Thread.sleep(20)
        assertEquals(sample, repo().data.first())
    }

    @Test fun updateAndClear() = runBlocking {
        val r = repo()
        r.save(sample); r.flush()
        val r2 = repo()
        r2.update { it.copy(userWords = mapOf("en" to setOf("rubyboard"))) }
        r2.flush()
        assertEquals(mapOf("en" to setOf("rubyboard")), repo().data.first().userWords)
        r2.clear()
        assertEquals(LearnedData(), repo().data.first())
    }

    @Test fun exportHasVersionAndImportMerges() = runBlocking {
        val a = repo()
        a.save(sample)
        val out = ByteArrayOutputStream()
        a.export(out)
        val json = JSONObject(out.toString("UTF-8"))
        assertEquals(FileLearnedWordsRepository.FORMAT_VERSION, json.getInt("version"))

        val b = FileLearnedWordsRepository(File(tmp.root, "other.json"), scope, writeDelayMs = 60_000)
        b.save(
            LearnedData(
                words = mapOf("tr" to mapOf("merhaba" to 7, "ışık" to 0 + 0), "en" to mapOf("hello" to 2)),
                userWords = mapOf("tr" to setOf("Ruby")),
            ),
        )
        b.import(ByteArrayInputStream(out.toByteArray()))
        val merged = b.data.first()
        assertEquals(7, merged.words["tr"]!!["merhaba"])
        assertEquals(1, merged.words["tr"]!!["ışık"])
        assertEquals(2, merged.words["en"]!!["hello"])
        assertEquals(2, merged.pairs["tr"]!!["iyi günler"])
        assertEquals(setOf("Ruby", "Shurai"), merged.userWords["tr"])
        // Import is written immediately. / İçe aktarma hemen yazılır.
        assertTrue(File(tmp.root, "other.json").exists())
    }

    @Test fun importRejectsGarbage() = runBlocking {
        try {
            repo().import(ByteArrayInputStream("hello".toByteArray()))
            fail()
        } catch (_: IOException) {
        }
        try {
            repo().import(ByteArrayInputStream("""{"version":99}""".toByteArray()))
            fail()
        } catch (_: IOException) {
        }
    }
}
