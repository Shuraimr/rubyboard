// Settings entry (app icon and the system's keyboard settings link). Hosts feature:settings and does the
// Android-only parts: setup status, IME picker, document picker for dictionary export/import, launcher updates.
//
// Ayarlar girişi (uygulama simgesi ve sistemin klavye ayarları bağlantısı). feature:settings'i barındırır ve
// Android'e özgü işleri yapar: kurulum durumu, IME seçici, sözlük dışa/içe aktarma için belge seçici, launcher güncellemesi.
package com.shurai.rubyboard.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.shurai.rubyboard.core.model.KeyboardBackground
import java.io.File
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.shurai.rubyboard.BuildConfig
import com.shurai.rubyboard.R
import com.shurai.rubyboard.core.data.DataGraph
import com.shurai.rubyboard.feature.settings.RubyboardSettingsApp
import com.shurai.rubyboard.feature.settings.SetupStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : ComponentActivity() {

    private var setup by mutableStateOf(SetupStatus(imeEnabled = false, imeSelected = false))

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val learned = DataGraph.learnedWords(this)
        setContent {
            val scope = rememberCoroutineScope()
            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri != null) scope.launch {
                    withContext(Dispatchers.IO) {
                        contentResolver.openOutputStream(uri)?.use { learned.export(it) }
                    }
                }
            }
            val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) scope.launch {
                    withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.use { learned.import(it) }
                    }
                }
            }
            val settingsRepo = DataGraph.settings(this)
            val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null) scope.launch {
                    val path = withContext(Dispatchers.IO) { copyBackground(uri) }
                    if (path != null) {
                        settingsRepo.update { it.copy(background = KeyboardBackground.IMAGE, backgroundImagePath = path) }
                        withContext(Dispatchers.IO) { cleanOldBackgrounds(keep = path) }
                    }
                }
            }
            RubyboardSettingsApp(
                settingsRepository = DataGraph.settings(this),
                learnedWords = learned,
                clipboard = DataGraph.clipboard(this),
                setup = setup,
                onEnableIme = { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                onChooseIme = { getSystemService(InputMethodManager::class.java).showInputMethodPicker() },
                onOpenLauncherUpdates = { openLauncherUpdates(this) },
                onExportDictionary = { exportLauncher.launch("rubyboard-sozluk.json") },
                onImportDictionary = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                versionName = BuildConfig.VERSION_NAME,
                onPickBackgroundImage = {
                    imageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSetup()
    }

    // The IME picker closes without resuming us, so focus changes refresh too. / IME seçici kapanınca da yenile.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) refreshSetup()
    }

    /**
     * Copies the picked photo into app storage, downscaled to ~1440 px, so the keyboard never needs a
     * permission or the original file. A new file name per pick makes the keyboard reload it.
     * Seçilen fotoğrafı ~1440 px'e küçültüp uygulama deposuna kopyalar; klavye izin ya da asıl dosya istemez.
     * Her seçimde yeni dosya adı, klavyenin resmi yeniden yüklemesini sağlar.
     */
    private fun copyBackground(uri: Uri): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 1440) sample *= 2
        val bitmap = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val file = File(filesDir, "background-${System.currentTimeMillis()}.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        file.absolutePath
    }.getOrNull()

    private fun cleanOldBackgrounds(keep: String) {
        filesDir.listFiles { f -> f.name.startsWith("background-") && f.absolutePath != keep }?.forEach { it.delete() }
    }

    private fun refreshSetup() {
        lifecycleScope.launch {
            val imm = getSystemService(InputMethodManager::class.java)
            val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
            val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
            setup = SetupStatus(imeEnabled = enabled, imeSelected = current.startsWith("$packageName/"))
        }
    }
}

/**
 * The keyboard has no INTERNET permission, so RUBY launcher checks, downloads and installs its releases
 * (same signing key). Opens the launcher's update screen; falls back to the launcher itself.
 *
 * Klavyenin INTERNET izni yok; sürümlerini RUBY launcher denetler, indirir ve kurar (aynı imza anahtarı).
 * Launcher'ın güncelleme ekranını açar; olmazsa launcher'ın kendisini açar.
 */
private fun openLauncherUpdates(context: Context) {
    val updates = Intent(ACTION_LAUNCHER_UPDATES).setPackage(LAUNCHER_PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(updates)
    } catch (_: ActivityNotFoundException) {
        val main = context.packageManager.getLaunchIntentForPackage(LAUNCHER_PACKAGE)
        if (main != null) {
            context.startActivity(main)
        } else {
            Toast.makeText(context, R.string.about_updates_missing, Toast.LENGTH_SHORT).show()
        }
    }
}

// Contract with ruby-launcher: it must export an activity for this action. / ruby-launcher ile sözleşme: bu eylem için etkinlik dışa açmalı.
const val ACTION_LAUNCHER_UPDATES = "com.shurai.ruby.action.SHOW_UPDATES"
private const val LAUNCHER_PACKAGE = "com.shurai.ruby"
