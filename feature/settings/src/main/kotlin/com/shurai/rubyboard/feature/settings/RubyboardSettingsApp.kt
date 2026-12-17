// Entry point of the settings UI: theme from live settings, setup wizard gate and a tiny in-module back stack.
// Why no navigation library: ten flat screens, one level deep; a saveable list + BackHandler is enough and adds nothing.
//
// Ayar arayüzünün giriş noktası: canlı ayarlardan tema, kurulum sihirbazı kapısı ve modül içi küçük geri yığını.
// Neden gezinme kütüphanesi yok: on düz ekran, tek seviye derin; kaydedilebilir liste + BackHandler yeter, ek yük yok.
package com.shurai.rubyboard.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.shurai.rubyboard.core.designsystem.theme.RubyTheme
import com.shurai.rubyboard.core.model.ClipboardRepository
import com.shurai.rubyboard.core.model.LearnedWordsRepository
import com.shurai.rubyboard.core.model.SettingsRepository
import com.shurai.rubyboard.core.model.ThemeMode
import com.shurai.rubyboard.feature.settings.screens.AboutScreen
import com.shurai.rubyboard.feature.settings.screens.AppearanceScreen
import com.shurai.rubyboard.feature.settings.screens.ClipboardScreen
import com.shurai.rubyboard.feature.settings.screens.CorrectionScreen
import com.shurai.rubyboard.feature.settings.screens.DictionaryScreen
import com.shurai.rubyboard.feature.settings.screens.GlideScreen
import com.shurai.rubyboard.feature.settings.screens.LanguagesScreen
import com.shurai.rubyboard.feature.settings.screens.MainScreen
import com.shurai.rubyboard.feature.settings.screens.PreferencesScreen
import com.shurai.rubyboard.feature.settings.screens.PrivacyScreen
import com.shurai.rubyboard.feature.settings.screens.SetupWizardScreen
import com.shurai.rubyboard.feature.settings.screens.SoundScreen

/** Destinations of the in-module back stack. / Modül içi geri yığınının hedefleri. */
internal enum class Screen { MAIN, LANGUAGES, PREFERENCES, APPEARANCE, GLIDE, CORRECTION, DICTIONARY, SOUND, CLIPBOARD, PRIVACY, ABOUT }

/**
 * The whole settings UI (Figma A01–A12). The host activity owns system intents and SAF; everything else is here.
 * Bütün ayar arayüzü (Figma A01–A12). Sistem niyetleri ve SAF ana etkinlikte; geri kalan her şey burada.
 */
@Composable
fun RubyboardSettingsApp(
    settingsRepository: SettingsRepository,
    learnedWords: LearnedWordsRepository,
    clipboard: ClipboardRepository,
    setup: SetupStatus,
    onEnableIme: () -> Unit,
    onChooseIme: () -> Unit,
    onOpenLauncherUpdates: () -> Unit,
    onExportDictionary: () -> Unit,
    onImportDictionary: () -> Unit,
    versionName: String,
    modifier: Modifier = Modifier,
    onPickBackgroundImage: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val controller = remember(settingsRepository) { SettingsController(settingsRepository, scope) }
    LaunchedEffect(controller) {
        settingsRepository.settings.collect { controller.onStored(it) }
    }
    val s = controller.current
    RubyTheme(
        dark = when (s.themeMode) {
            ThemeMode.SYSTEM -> null
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
        },
        dynamic = s.dynamicColor,
        cornerPercent = s.cornerPercent,
        scheme = s.colorScheme,
        font = s.font,
        animations = s.animations,
        iconPack = s.iconPack,
    ) {
        Box(
            modifier
                .fillMaxSize()
                .background(RubyTheme.colors.zemin),
        ) {
            // Render nothing but the background until the first read, so defaults never flash.
            // İlk okumaya dek yalnız zemin; böylece varsayılanlar bir an görünüp kaybolmaz.
            if (controller.loaded) {
                SettingsNavHost(
                    controller = controller,
                    learnedWords = learnedWords,
                    clipboard = clipboard,
                    setup = setup,
                    onEnableIme = onEnableIme,
                    onChooseIme = onChooseIme,
                    onOpenLauncherUpdates = onOpenLauncherUpdates,
                    onExportDictionary = onExportDictionary,
                    onImportDictionary = onImportDictionary,
                    onPickBackgroundImage = onPickBackgroundImage,
                    versionName = versionName,
                )
            }
        }
    }
}

@Composable
private fun SettingsNavHost(
    controller: SettingsController,
    learnedWords: LearnedWordsRepository,
    clipboard: ClipboardRepository,
    setup: SetupStatus,
    onEnableIme: () -> Unit,
    onChooseIme: () -> Unit,
    onOpenLauncherUpdates: () -> Unit,
    onExportDictionary: () -> Unit,
    onImportDictionary: () -> Unit,
    onPickBackgroundImage: () -> Unit,
    versionName: String,
) {
    // The wizard stays until the user taps "Done" on step 3, and comes back if the keyboard gets disabled.
    // Sihirbaz, kullanıcı 3. adımda "Bitti"ye basana dek kalır; klavye kapatılırsa geri gelir.
    var wizardDone by rememberSaveable { mutableStateOf(setup.complete) }
    val showWizard = !setup.complete || !wizardDone

    // Stack of screen names (saveable as strings across process death). / Ekran adları yığını (süreç ölümünde korunur).
    var stack by rememberSaveable { mutableStateOf(listOf(Screen.MAIN.name)) }
    val stateHolder = rememberSaveableStateHolder()

    fun push(screen: Screen) {
        stack = stack + screen.name
    }

    fun pop() {
        if (stack.size > 1) {
            stateHolder.removeState(stack.last())
            stack = stack.dropLast(1)
        }
    }

    BackHandler(enabled = !showWizard && stack.size > 1) { pop() }

    // Key: wizard vs. top screen, plus depth so the animation knows push vs. pop.
    // Anahtar: sihirbaz ya da üst ekran, ayrıca derinlik; animasyon ileri mi geri mi anlasın.
    val animate = RubyTheme.animationsEnabled
    val target = if (showWizard) NavTarget(null, 0) else NavTarget(Screen.valueOf(stack.last()), stack.size)
    AnimatedContent(
        targetState = target,
        transitionSpec = {
            val forward = targetState.depth >= initialState.depth
            val dir = if (forward) 1 else -1
            // Animations off (in-app or system): switch screens instantly. / Animasyon kapalı: ekran anında değişir.
            if (!animate) {
                ContentTransform(fadeIn(tween(0)), fadeOut(tween(0)))
            } else {
                ContentTransform(
                    targetContentEnter = slideInHorizontally(tween(280)) { w -> dir * w / 4 } + fadeIn(tween(220, delayMillis = 40)),
                    initialContentExit = slideOutHorizontally(tween(280)) { w -> -dir * w / 4 } + fadeOut(tween(160)),
                ).apply { targetContentZIndex = if (forward) 1f else 0f }
            }
        },
        label = "settings-nav",
    ) { t ->
        val screen = t.screen
        if (screen == null) {
            SetupWizardScreen(
                controller = controller,
                setup = setup,
                onEnableIme = onEnableIme,
                onChooseIme = onChooseIme,
                onDone = { wizardDone = true },
            )
            return@AnimatedContent
        }
        stateHolder.SaveableStateProvider(screen.name) {
            when (screen) {
                Screen.MAIN -> MainScreen(controller, learnedWords, versionName, onOpen = ::push)
                Screen.LANGUAGES -> LanguagesScreen(controller, onBack = ::pop)
                Screen.PREFERENCES -> PreferencesScreen(controller, onBack = ::pop)
                Screen.APPEARANCE -> AppearanceScreen(controller, onPickImage = onPickBackgroundImage, onBack = ::pop)
                Screen.GLIDE -> GlideScreen(controller, onBack = ::pop)
                Screen.CORRECTION -> CorrectionScreen(controller, onBack = ::pop)
                Screen.DICTIONARY -> DictionaryScreen(
                    controller = controller,
                    learnedWords = learnedWords,
                    onExport = onExportDictionary,
                    onImport = onImportDictionary,
                    onBack = ::pop,
                )
                Screen.SOUND -> SoundScreen(controller, onBack = ::pop)
                Screen.CLIPBOARD -> ClipboardScreen(controller, clipboard, onBack = ::pop)
                Screen.PRIVACY -> PrivacyScreen(controller, learnedWords, onBack = ::pop)
                Screen.ABOUT -> AboutScreen(versionName, onOpenLauncherUpdates, onBack = ::pop)
            }
        }
    }
}

private data class NavTarget(val screen: Screen?, val depth: Int)
