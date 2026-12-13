// Settings entry (app icon and the system's keyboard settings link). For now: setup steps, a test field,
// version and the Updates row. The full settings list (Figma A01–A12) comes on top of this.
//
// Ayarlar girişi (uygulama simgesi ve sistemin klavye ayarları bağlantısı). Şimdilik: kurulum adımları,
// deneme alanı, sürüm ve Güncellemeler satırı. Tam ayar listesi (Figma A01–A12) bunun üstüne gelir.
package com.shurai.rubyboard.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.BuildConfig
import com.shurai.rubyboard.R
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            RubyTheme {
                SettingsScreen()
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val colors = RubyTheme.colors
    var trial by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.zemin)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.setup_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.yazi,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        SettingsRow(stringResource(R.string.setup_enable), stringResource(R.string.setup_enable_desc)) {
            context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        SettingsRow(stringResource(R.string.setup_choose), stringResource(R.string.setup_choose_desc)) {
            context.getSystemService(InputMethodManager::class.java).showInputMethodPicker()
        }
        OutlinedTextField(
            value = trial,
            onValueChange = { trial = it },
            label = { Text(stringResource(R.string.setup_try_hint)) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
        SettingsRow(
            title = stringResource(R.string.about_updates),
            description = stringResource(R.string.about_updates_desc),
        ) { openLauncherUpdates(context) }
        Text(
            text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall,
            color = colors.yazi2,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun SettingsRow(title: String, description: String, onClick: () -> Unit) {
    val colors = RubyTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RubyTheme.corners.shape(16.dp))
            .background(colors.yuzey2)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.yazi)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = colors.yazi2)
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
    val updates = Intent(ACTION_LAUNCHER_UPDATES).setPackage(LAUNCHER_PACKAGE)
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
