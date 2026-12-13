// Tests for settings control rules. / Ayar denetimi kurallarının testleri.
package com.shurai.rubyboard.feature.settings.logic

import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.Language
import org.junit.Assert.assertEquals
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
}
