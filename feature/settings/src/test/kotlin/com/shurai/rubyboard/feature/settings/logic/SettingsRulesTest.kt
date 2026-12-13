// Tests for settings control rules. / Ayar denetimi kurallarının testleri.
package com.shurai.rubyboard.feature.settings.logic

import com.shurai.rubyboard.core.model.KeyboardBackground
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRulesTest {
    @Test
    fun cannotDisableLastLanguage() {
        val onlyTr = KeyboardSettings(languages = listOf(Language.TR), activeLanguage = Language.TR)
        assertEquals(onlyTr, SettingsRules.setLanguageEnabled(onlyTr, Language.TR, false))
    }

    @Test
    fun disablingActiveLanguageMovesActiveToRemaining() {
        val s = KeyboardSettings(languages = listOf(Language.TR, Language.EN), activeLanguage = Language.TR)
        val next = SettingsRules.setLanguageEnabled(s, Language.TR, false)
        assertEquals(listOf(Language.EN), next.languages)
        assertEquals(Language.EN, next.activeLanguage)
    }

    @Test
    fun enablingKeepsStableOrderAndActiveEnables() {
        val s = KeyboardSettings(languages = listOf(Language.EN), activeLanguage = Language.EN)
        assertEquals(listOf(Language.TR, Language.EN), SettingsRules.setLanguageEnabled(s, Language.TR, true).languages)
        val a = SettingsRules.setActiveLanguage(s, Language.TR)
        assertEquals(Language.TR, a.activeLanguage)
        assertEquals(listOf(Language.TR, Language.EN), a.languages)
    }

    @Test
    fun longPressSnapsToStepAndRange() {
        assertEquals(300, SettingsRules.snapLongPress(312))
        assertEquals(200, SettingsRules.snapLongPress(10))
        assertEquals(700, SettingsRules.snapLongPress(9_999))
    }

    @Test
    fun expiryChoiceKeepsNeverAndSnapsOthers() {
        assertEquals(SettingsRules.EXPIRY_NEVER, SettingsRules.expiryChoice(0))
        assertEquals(60, SettingsRules.expiryChoice(45))
        assertEquals(15, SettingsRules.expiryChoice(1))
        assertEquals(1_440, SettingsRules.expiryChoice(100_000))
        assertEquals(50, SettingsRules.nearest(40, SettingsRules.CLIPBOARD_MAX_ITEMS))
    }

    @Test
    fun strengthBuckets() {
        assertEquals(0, SettingsRules.strengthBucket(0))
        assertEquals(1, SettingsRules.strengthBucket(50))
        assertEquals(2, SettingsRules.strengthBucket(100))
    }

    @Test
    fun percentSnapsToStepInsideRange() {
        val r = SettingsRules.LABEL_SCALE_RANGE
        assertEquals(80, SettingsRules.snapPercent(60f, r))
        assertEquals(130, SettingsRules.snapPercent(200f, r))
        assertEquals(105, SettingsRules.snapPercent(103.4f, r))
        assertEquals(100, SettingsRules.snapPercent(101.9f, r))
        assertEquals(40, SettingsRules.snapPercent(41f, SettingsRules.KEY_OPACITY_RANGE))
        assertEquals(80, SettingsRules.snapPercent(79f, SettingsRules.BACKGROUND_DIM_RANGE))
    }

    @Test
    fun sliderStepsMatchFivePercentGrid() {
        assertEquals(9, SettingsRules.sliderSteps(80..130))
        assertEquals(15, SettingsRules.sliderSteps(0..80))
        assertEquals(11, SettingsRules.sliderSteps(40..100))
    }

    @Test
    fun backgroundSwitchingKeepsOrForgetsPath() {
        val withImage = KeyboardSettings(background = KeyboardBackground.IMAGE, backgroundImagePath = "/a.jpg")
        assertTrue(SettingsRules.hasImageBackground(withImage))

        val theme = SettingsRules.useThemeBackground(withImage)
        assertEquals(KeyboardBackground.THEME, theme.background)
        assertEquals("/a.jpg", theme.backgroundImagePath)
        assertFalse(SettingsRules.hasImageBackground(theme))

        assertEquals(withImage, SettingsRules.useImageBackground(theme))
        assertNull(SettingsRules.useImageBackground(KeyboardSettings()))

        val removed = SettingsRules.removeBackgroundImage(withImage)
        assertEquals(KeyboardBackground.THEME, removed.background)
        assertNull(removed.backgroundImagePath)
    }

    @Test
    fun sampleSizeIsLargestPowerOfTwoAboveRequest() {
        assertEquals(1, SettingsRules.sampleSize(800, 600, 1000, 1000))
        assertEquals(4, SettingsRules.sampleSize(4000, 3000, 900, 500))
        assertEquals(2, SettingsRules.sampleSize(2000, 2000, 900, 900))
        assertEquals(1, SettingsRules.sampleSize(0, 100, 10, 10))
    }
}
