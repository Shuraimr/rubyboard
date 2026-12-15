// Watcher against Robolectric's clipboard: history, offer, sensitive, incognito. / Robolectric panosuyla izleyici testleri.
package com.shurai.rubyboard.core.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import org.robolectric.RuntimeEnvironment
import com.shurai.rubyboard.core.model.KeyboardSettings
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClipboardWatcherTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val context: Context = RuntimeEnvironment.getApplication()
    private val cm = context.getSystemService(ClipboardManager::class.java)
    private val settings = MutableStateFlow(KeyboardSettings())
    private var incognito = false
    private val repo by lazy { FileClipboardRepository(File(tmp.root, "clipboard.json"), scope) }
    private val watcher by lazy { ClipboardWatcher(context, repo, settings, scope, incognito = { incognito }) }

    @After fun tearDown() {
        watcher.stop()
        scope.cancel()
    }

    private fun copy(text: String, sensitive: Boolean = false) {
        val clip = ClipData.newPlainText("t", text)
        if (sensitive) clip.description.extras = PersistableBundle().apply { putBoolean(ClipboardWatcher.EXTRA_IS_SENSITIVE, true) }
        cm.setPrimaryClip(clip)
    }

    private fun waitUntil(check: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!check() && System.currentTimeMillis() < deadline) Thread.sleep(20)
        assertTrue("condition not met in time", check())
    }

    private fun texts() = runBlocking { repo.items.first().map { it.text } }

    @Test fun newClipIsStoredAndOffered() {
        watcher.start()
        copy("hello world")
        waitUntil { watcher.offer.value == "hello world" }
        waitUntil { texts() == listOf("hello world") }
        watcher.dismissOffer()
        assertNull(watcher.offer.value)
    }

    @Test fun sensitiveClipOfferedButNotPersisted() {
        watcher.start()
        copy("s3cret!", sensitive = true)
        waitUntil { watcher.offer.value == "s3cret!" }
        val f = File(tmp.root, "clipboard.json")
        assertTrue(!f.exists() || !f.readText().contains("s3cret!"))
    }

    @Test fun markedAndGuessedClipsAreFlaggedSensitive() {
        watcher.start()
        copy("s3cret!", sensitive = true)
        waitUntil { runBlocking { repo.items.first().any { it.text == "s3cret!" && it.sensitive } } }
        // Unmarked one-time code: guessed. / İşaretsiz tek kullanımlık kod: tahmin edilir.
        copy("482913")
        waitUntil { runBlocking { repo.items.first().any { it.text == "482913" && it.sensitive } } }
        copy("hello world")
        waitUntil { runBlocking { repo.items.first().any { it.text == "hello world" && !it.sensitive } } }
        // Writes are coalesced, so the file may not exist yet; either way the code must not be on disk.
        // Yazmalar birleştirilir, dosya henüz olmayabilir; her durumda kod diskte olmamalı.
        val f = File(tmp.root, "clipboard.json")
        assertTrue(!f.exists() || !f.readText().contains("482913"))
    }

    @Test fun incognitoAndDisabledHistorySkipStorage() {
        incognito = true
        watcher.start()
        copy("private")
        waitUntil { watcher.offer.value == "private" }
        assertTrue(texts().isEmpty())
        incognito = false
        settings.value = KeyboardSettings(clipboardHistory = false, clipboardSuggestion = false)
        Thread.sleep(100)
        copy("also private")
        Thread.sleep(300)
        assertTrue(texts().isEmpty())
        assertNull(watcher.offer.value)
    }

    @Test fun ownCopyIsRecorded() {
        watcher.start()
        watcher.recordOwnCopy("from keyboard")
        waitUntil { texts() == listOf("from keyboard") }
    }
}
