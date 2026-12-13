// Tests for the personal dictionary list logic (A08). / Kişisel sözlük liste mantığının testleri (A08).
package com.shurai.rubyboard.feature.settings.logic

import com.shurai.rubyboard.core.model.Language
import com.shurai.rubyboard.core.model.LearnedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalDictionaryTest {
    private val data = LearnedData(
        words = mapOf(
            "tr" to mapOf("merhabalar" to 12, "ışık" to 3, "tela" to 5),
            "en" to mapOf("standup" to 5),
            "xx" to mapOf("ignored" to 1),
        ),
        pairs = mapOf("tr" to mapOf("iyi akşamlar" to 4, "tela rengi" to 2, "merhaba dünya" to 1)),
        userWords = mapOf("tr" to setOf("RUBY", "tela"), "en" to setOf("Kotlin")),
    )

    @Test
    fun entriesMergeUserAndLearnedOnceAndSkipUnknownLanguages() {
        val e = PersonalDictionary.entries(data)
        assertEquals(6, e.size)
        val tela = e.single { it.word == "tela" }
        assertTrue(tela.userAdded)
        assertEquals(5, tela.count)
        assertFalse(e.any { it.word == "ignored" })
        assertEquals(6, PersonalDictionary.count(data))
    }

    @Test
    fun sortPutsUserWordsFirstThenByCountThenAlphabetically() {
        val sorted = PersonalDictionary.filterAndSort(PersonalDictionary.entries(data), "", null).map { it.word }
        // user: tela(5), then RUBY/Kotlin (0) alphabetical; learned: merhabalar(12), standup(5), ışık(3)
        assertEquals(listOf("tela", "Kotlin", "RUBY", "merhabalar", "standup", "ışık"), sorted)
    }

    @Test
    fun filterIsCaseInsensitiveWithTurkishCasing() {
        val all = PersonalDictionary.entries(data)
        // "IŞ" lowercases to "ış" in Turkish and must match "ışık".
        assertEquals(listOf("ışık"), PersonalDictionary.filterAndSort(all, "IŞ", Language.TR).map { it.word })
        assertEquals(listOf("RUBY"), PersonalDictionary.filterAndSort(all, "rub", null).map { it.word })
        assertEquals(listOf("Kotlin", "standup"), PersonalDictionary.filterAndSort(all, "", Language.EN).map { it.word })
        assertTrue(PersonalDictionary.filterAndSort(all, "zzz", null).isEmpty())
    }

    @Test
    fun addNormalisesAndIgnoresDuplicatesAndInvalid() {
        val added = PersonalDictionary.add(data, Language.EN, "  Compose ")
        assertTrue("Compose" in added.userWords.getValue("en"))
        assertSame(added, PersonalDictionary.add(added, Language.EN, "Compose"))
        assertSame(data, PersonalDictionary.add(data, Language.EN, "two words"))
        assertSame(data, PersonalDictionary.add(data, Language.EN, "   "))
        assertNull(PersonalDictionary.normalize("a b"))
        val newLang = PersonalDictionary.add(LearnedData(), Language.TR, "çay")
        assertEquals(setOf("çay"), newLang.userWords["tr"])
    }

    @Test
    fun deleteRemovesWordCountsAndPairsContainingIt() {
        val d = PersonalDictionary.delete(data, Language.TR, "tela")
        assertFalse("tela" in d.userWords.getValue("tr"))
        assertFalse("tela" in d.words.getValue("tr"))
        assertEquals(setOf("iyi akşamlar", "merhaba dünya"), d.pairs.getValue("tr").keys)
        // Other language untouched. / Öbür dil etkilenmez.
        assertEquals(data.words["en"], d.words["en"])
        assertFalse(PersonalDictionary.entries(d).any { it.word == "tela" })
    }

    @Test
    fun clearLearnedKeepsUserWords() {
        val d = PersonalDictionary.clearLearned(data)
        assertTrue(d.words.isEmpty())
        assertTrue(d.pairs.isEmpty())
        assertEquals(data.userWords, d.userWords)
    }
}
