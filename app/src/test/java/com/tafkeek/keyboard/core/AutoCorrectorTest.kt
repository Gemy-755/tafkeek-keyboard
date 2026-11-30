package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoCorrectorTest {

    @Test
    fun fixesCommonArabicTyposAndHamza() {
        assertEquals("هذا", AutoCorrector.autoCorrectWord("هاذا"))
        assertEquals("لكن", AutoCorrector.autoCorrectWord("لاكن"))
        assertEquals("إلى", AutoCorrector.autoCorrectWord("الي"))
        assertEquals("شكراً", AutoCorrector.autoCorrectWord("شكرا"))
    }

    @Test
    fun fixesFuzzyArabicMisspelling() {
        assertEquals("السلام", AutoCorrector.autoCorrectWord("السلاام"))
        assertEquals("برنامج", AutoCorrector.autoCorrectWord("برنامح"))
    }

    @Test
    fun fixesCommonEnglishTyposAndPreservesCase() {
        assertEquals("the", AutoCorrector.autoCorrectWord("teh"))
        assertEquals("The", AutoCorrector.autoCorrectWord("Teh"))
        assertEquals("receive", AutoCorrector.autoCorrectWord("recieve"))
        assertEquals("don't", AutoCorrector.autoCorrectWord("dont"))
    }

    @Test
    fun validWordsAreNotReplaced() {
        assertNull(AutoCorrector.autoCorrectWord("مصر"))
        assertNull(AutoCorrector.autoCorrectWord("السلام"))
        assertNull(AutoCorrector.autoCorrectWord("hello"))
    }

    @Test
    fun suggestsCompletionsForPrefix() {
        val result = AutoCorrector.suggest("السل")
        assertTrue(result.suggestions.contains("السلام"))
        assertTrue(result.suggestions.size >= 2)
    }

    @Test
    fun predictsNextWordsInArabicAndEnglish() {
        val afterSalam = AutoCorrector.predictNextWords("السلام ")
        assertTrue(afterSalam.contains("عليكم"))

        val afterSalamAlaykum = AutoCorrector.predictNextWords("السلام عليكم ")
        assertTrue(afterSalamAlaykum.contains("ورحمة"))

        val afterSabah = AutoCorrector.predictNextWords("صباح ")
        assertTrue(afterSabah.contains("الخير"))

        val afterHow = AutoCorrector.predictNextWords("how ", preferEnglish = true)
        assertTrue(afterHow.contains("are"))

        AutoCorrector.recordBigram("مشروع", "ناجح")
        val learned = AutoCorrector.predictNextWords("مشروع ")
        assertEquals("ناجح", learned.first())
    }
}
