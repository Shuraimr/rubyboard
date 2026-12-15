// Settings round-trip, defaults, enum fallback and clamping. / Ayar gidiş-dönüşü, varsayılanlar, enum geri dönüşü, sınırlama.
package com.shurai.rubyboard.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.shurai.rubyboard.core.model.ColorSchemeId
import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardFont
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.OneHandedMode
import com.shurai.rubyboard.core.model.ThemeMode
import com.shurai.rubyboard.core.model.TurkishLayout
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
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
class SettingsRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After fun tearDown() = scope.cancel()

    private fun store(file: File = File(tmp.root, "settings.preferences_pb")) =
        PreferenceDataStoreFactory.create(scope = scope) { file }

    @Test fun emptyStoreGivesDefaults() = runBlocking {
        assertEquals(KeyboardSettings(), DataStoreSettingsRepository(store()).settings.first())
    }

    @Test fun everyFieldRoundTrips() = runBlocking {
        val custom = KeyboardSettings(
            languages = listOf(Language.EN, Language.TR), activeLanguage = Language.EN,
            turkishLayout = TurkishLayout.F, showLanguageKey = true, numberRow = true, autoCapitalize = false,
            doubleSpacePeriod = false, keyPopup = false, longPressDelayMs = 450, showEmojiKey = false,
            themeMode = ThemeMode.DARK, dynamicColor = true, keyBorders = true, cornerPercent = 30, heightStep = 4,
            oneHanded = OneHandedMode.RIGHT, glideTyping = false, glideTrail = false, spaceCursorSlide = false,
            deleteSwipe = false, showSuggestions = false, autoCorrect = false, nextWordPrediction = false,
            learnWords = false, blockOffensive = false, haptics = false, hapticStrength = 80, keySound = true,
            soundVolume = 10, clipboardHistory = false, clipboardSuggestion = false, clipboardExpiryMinutes = 20,
            clipboardMaxItems = 20, alwaysIncognito = true,
            colorScheme = ColorSchemeId.LAVANTA, font = KeyboardFont.MAPLE_MONO, labelScalePercent = 120,
            background = KeyboardBackground.IMAGE, backgroundImagePath = "/data/user/0/x/files/bg/a.jpg",
            backgroundDimPercent = 60, keyOpacityPercent = 50, animations = false, adaptiveHitbox = true,
            keyHints = false, swipeUpHint = false,
        )
        val ds = store()
        DataStoreSettingsRepository(ds).update { custom }
        assertEquals(custom, DataStoreSettingsRepository(ds).settings.first())
    }

    @Test fun updateClampsValues() = runBlocking {
        val repo = DataStoreSettingsRepository(store())
        repo.update {
            it.copy(heightStep = 9, longPressDelayMs = 50, cornerPercent = 150, hapticStrength = -3, soundVolume = 101,
                clipboardMaxItems = 0, clipboardExpiryMinutes = -5)
        }
        val s = repo.settings.first()
        assertEquals(4, s.heightStep)
        assertEquals(200, s.longPressDelayMs)
        assertEquals(100, s.cornerPercent)
        assertEquals(0, s.hapticStrength)
        assertEquals(100, s.soundVolume)
        assertEquals(1, s.clipboardMaxItems)
        assertEquals(0, s.clipboardExpiryMinutes)
    }

    @Test fun updateClampsAppearanceValues() = runBlocking {
        val repo = DataStoreSettingsRepository(store())
        repo.update {
            it.copy(labelScalePercent = 10, backgroundDimPercent = 95, keyOpacityPercent = 5,
                background = KeyboardBackground.IMAGE, backgroundImagePath = "/x.png")
        }
        var s = repo.settings.first()
        assertEquals(80, s.labelScalePercent)
        assertEquals(80, s.backgroundDimPercent)
        assertEquals(40, s.keyOpacityPercent)
        repo.update { it.copy(labelScalePercent = 500, backgroundDimPercent = -1, keyOpacityPercent = 101) }
        s = repo.settings.first()
        assertEquals(130, s.labelScalePercent)
        assertEquals(0, s.backgroundDimPercent)
        assertEquals(100, s.keyOpacityPercent)
    }

    @Test fun imageWithoutPathFallsBackToTheme() = runBlocking {
        val repo = DataStoreSettingsRepository(store())
        repo.update { it.copy(background = KeyboardBackground.IMAGE, backgroundImagePath = "  ") }
        val s = repo.settings.first()
        assertEquals(KeyboardBackground.THEME, s.background)
        assertNull(s.backgroundImagePath)
    }

    @Test fun removingImageClearsStoredPath() = runBlocking {
        val ds = store()
        val repo = DataStoreSettingsRepository(ds)
        repo.update { it.copy(background = KeyboardBackground.IMAGE, backgroundImagePath = "/a.jpg") }
        repo.update { it.copy(background = KeyboardBackground.THEME, backgroundImagePath = null) }
        assertNull(ds.data.first()[SettingsKeys.backgroundImagePath])
        assertNull(DataStoreSettingsRepository(ds).settings.first().backgroundImagePath)
    }

    @Test fun brokenStoredValuesFallBack() = runBlocking {
        val ds = store()
        ds.edit {
            it[SettingsKeys.heightStep] = -7
            it[SettingsKeys.longPressDelayMs] = 5_000
            it[SettingsKeys.themeMode] = "PURPLE"
            it[SettingsKeys.languages] = "XX,EN"
            it[SettingsKeys.activeLanguage] = "TR"
            it[SettingsKeys.colorScheme] = "NEON"
            it[SettingsKeys.font] = "COMIC_SANS"
            it[SettingsKeys.background] = "VIDEO"
            it[SettingsKeys.labelScalePercent] = 999
            it[SettingsKeys.keyOpacityPercent] = 0
        }
        val s = DataStoreSettingsRepository(ds).settings.first()
        assertEquals(0, s.heightStep)
        assertEquals(700, s.longPressDelayMs)
        assertEquals(ThemeMode.SYSTEM, s.themeMode)
        assertEquals(listOf(Language.EN), s.languages)
        // Active language must be enabled. / Etkin dil açık olmalı.
        assertEquals(Language.EN, s.activeLanguage)
        assertEquals(ColorSchemeId.TELA, s.colorScheme)
        assertEquals(KeyboardFont.INTER, s.font)
        assertEquals(KeyboardBackground.THEME, s.background)
        assertEquals(130, s.labelScalePercent)
        assertEquals(40, s.keyOpacityPercent)
        assertEquals(false, s.adaptiveHitbox)
        assertEquals(true, s.animations)
    }

    @Test fun englishQwertyForTurkishRoundTrips() = runBlocking {
        val ds = store()
        DataStoreSettingsRepository(ds).update { it.copy(turkishLayout = TurkishLayout.EN_Q) }
        assertEquals("EN_Q", ds.data.first()[SettingsKeys.turkishLayout])
        assertEquals(TurkishLayout.EN_Q, DataStoreSettingsRepository(ds).settings.first().turkishLayout)
    }

    @Test fun unknownTurkishLayoutFallsBackToQ() = runBlocking {
        val ds = store()
        // A value written by a newer or older build must not crash the keyboard.
        // Daha yeni ya da eski sürümün yazdığı değer klavyeyi çökertmemeli.
        ds.edit { it[SettingsKeys.turkishLayout] = "DVORAK" }
        val s = DataStoreSettingsRepository(ds).settings.first()
        assertEquals(TurkishLayout.Q, s.turkishLayout)
        assertEquals(true, s.keyHints)
        assertEquals(true, s.swipeUpHint)
    }

    @Test fun updateIsAtomicAcrossConcurrentWriters() = runBlocking {
        val repo = DataStoreSettingsRepository(store())
        val jobs = (1..20).map {
            async(Dispatchers.IO) { repo.update { s -> s.copy(cornerPercent = s.cornerPercent - 1) } }
        }
        jobs.forEach { it.await() }
        assertEquals(80, repo.settings.first().cornerPercent)
    }
}
