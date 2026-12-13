// Android Studio previews of the settings UI in dark and light, backed by the in-memory fakes.
// Ayar arayüzünün koyu ve açık Android Studio önizlemeleri; bellekteki sahte depolarla.
package com.shurai.rubyboard.feature.settings.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.tooling.preview.Preview
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.ThemeMode
import com.shurai.rubyboard.feature.settings.RubyboardSettingsApp
import com.shurai.rubyboard.feature.settings.SettingsController
import com.shurai.rubyboard.feature.settings.SetupStatus
import com.shurai.rubyboard.feature.settings.screens.AboutScreen
import com.shurai.rubyboard.feature.settings.screens.AppearanceScreen
import com.shurai.rubyboard.feature.settings.screens.ClipboardScreen
import com.shurai.rubyboard.feature.settings.screens.DictionaryScreen

@Composable
private fun PreviewApp(setup: SetupStatus, theme: ThemeMode) {
    val settings = remember { FakeSettingsRepository(KeyboardSettings(themeMode = theme)) }
    val learned = remember { FakeLearnedWordsRepository() }
    val clipboard = remember { FakeClipboardRepository() }
    RubyboardSettingsApp(
        settingsRepository = settings,
        learnedWords = learned,
        clipboard = clipboard,
        setup = setup,
        onEnableIme = {},
        onChooseIme = {},
        onOpenLauncherUpdates = {},
        onExportDictionary = {},
        onImportDictionary = {},
        versionName = "0.1.0",
    )
}

@Preview(name = "A01 wizard · dark", widthDp = 390, heightDp = 844)
@Composable
private fun WizardDarkPreview() = PreviewApp(SetupStatus(imeEnabled = true, imeSelected = false), ThemeMode.DARK)

@Preview(name = "A01L wizard · light", widthDp = 390, heightDp = 844)
@Composable
private fun WizardLightPreview() = PreviewApp(SetupStatus(imeEnabled = false, imeSelected = false), ThemeMode.LIGHT)

@Preview(name = "A02 main · dark", widthDp = 390, heightDp = 844)
@Composable
private fun MainDarkPreview() = PreviewApp(SetupStatus(imeEnabled = true, imeSelected = true), ThemeMode.DARK)

@Preview(name = "A02L main · light", widthDp = 390, heightDp = 844)
@Composable
private fun MainLightPreview() = PreviewApp(SetupStatus(imeEnabled = true, imeSelected = true), ThemeMode.LIGHT)

/** Hosts one detail screen with a ready controller. / Tek ayrıntı ekranını hazır denetleyiciyle barındırır. */
@Composable
private fun ScreenPreview(dark: Boolean, content: @Composable (SettingsController) -> Unit) {
    val scope = rememberCoroutineScope()
    val repo = remember { FakeSettingsRepository() }
    val controller = remember { SettingsController(repo, scope).also { it.onStored(KeyboardSettings()) } }
    RubyTheme(dark = dark) { content(controller) }
}

@Preview(name = "A05 appearance · dark", widthDp = 390, heightDp = 1100)
@Composable
private fun AppearancePreview() = ScreenPreview(dark = true) { AppearanceScreen(it, onPickImage = {}, onBack = {}) }

@Preview(name = "A08L dictionary · light", widthDp = 390, heightDp = 1000)
@Composable
private fun DictionaryPreview() = ScreenPreview(dark = false) {
    DictionaryScreen(it, remember { FakeLearnedWordsRepository() }, onExport = {}, onImport = {}, onBack = {})
}

@Preview(name = "A10 clipboard · dark", widthDp = 390, heightDp = 900)
@Composable
private fun ClipboardPreview() = ScreenPreview(dark = true) { ClipboardScreen(it, remember { FakeClipboardRepository() }, onBack = {}) }

@Preview(name = "A12 about · dark", widthDp = 390, heightDp = 700)
@Composable
private fun AboutPreview() = ScreenPreview(dark = true) { AboutScreen("0.1.0", onOpenLauncherUpdates = {}, onBack = {}) }
