package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordGameRepositoryTest {

    @Test
    fun allTwentyEightLettersHaveEntriesInEveryCategory() {
        assertEquals(28, WordGameRepository.allArabicLetters.size)
        val twoOfEach = GameCategory.values().associateWith { GameCategoryConfig(count = 2, split = false) }
        for (letter in WordGameRepository.allArabicLetters) {
            val sol = WordGameRepository.solve(letter, twoOfEach)
            assertNotNull("Missing solution for $letter", sol)
            for (cat in GameCategory.values()) {
                val items = sol!!.itemsByCategory[cat].orEmpty()
                assertEquals("Letter $letter category $cat should return 2 items", 2, items.size)
            }
        }
    }

    @Test
    fun outputContainsOnlyNamesWithoutCategoryLabels() {
        val cfg = mapOf(
            GameCategory.BOY to GameCategoryConfig(count = 2, split = false),
            GameCategory.GIRL to GameCategoryConfig(count = 1, split = false)
        )
        val sol = WordGameRepository.solve('م', cfg)
        assertNotNull(sol)
        assertFalse(sol!!.formattedText.contains("ولد"))
        assertFalse(sol.formattedText.contains("بنت"))
        assertFalse(sol.formattedText.contains(":"))
        assertEquals("محمد مصطفى مريم", sol.formattedText)
    }

    @Test
    fun supportsPerCategorySplitInConfigAndFreeTextRequest() {
        val defaults = mapOf(GameCategory.BOY to GameCategoryConfig(1, false))
        val sol = WordGameRepository.parseAndSolve("2 ولد مفكك وبنت و جماد مفكك م", defaults)
        assertNotNull(sol)
        assertEquals('م', sol?.letter)
        val boys = sol!!.itemsByCategory[GameCategory.BOY].orEmpty()
        val girls = sol.itemsByCategory[GameCategory.GIRL].orEmpty()
        val objects = sol.itemsByCategory[GameCategory.OBJECT].orEmpty()
        assertEquals(listOf("م ح م د", "م ص ط ف ى"), boys)
        assertEquals(listOf("مريم"), girls)
        assertEquals(listOf("م ف ت ا ح"), objects)
        assertEquals("م ح م د م ص ط ف ى مريم م ف ت ا ح", sol.formattedText)
    }

    @Test
    fun parsesGlobalSplitModifierAndVoiceLetterName() {
        val defaults = mapOf(
            GameCategory.BOY to GameCategoryConfig(1, false),
            GameCategory.GIRL to GameCategoryConfig(1, false)
        )
        val sol = WordGameRepository.parseAndSolve("ولد وبنت كلهم مفككين بحرف السين", defaults)
        assertNotNull(sol)
        assertEquals('س', sol?.letter)
        assertEquals("س ا م ي س ا ر ة", sol?.formattedText)
        assertTrue(sol!!.formattedText.contains("س ا م ي"))
    }

    @Test
    fun noCountryStartsWithAlDefiniteArticle() {
        val allCountriesCfg = mapOf(GameCategory.COUNTRY to GameCategoryConfig(count = 6, split = false))
        for (letter in WordGameRepository.allArabicLetters) {
            val sol = WordGameRepository.solve(letter, allCountriesCfg)
            assertNotNull("Missing country solution for $letter", sol)
            val countries = sol!!.itemsByCategory[GameCategory.COUNTRY].orEmpty()
            assertEquals("Letter $letter should have 6 countries", 6, countries.size)
            for (country in countries) {
                assertFalse(
                    "Country '$country' for letter '$letter' must not start with ال",
                    country.startsWith("ال")
                )
            }
        }
        val seen = WordGameRepository.solve('س', mapOf(GameCategory.COUNTRY to GameCategoryConfig(count = 1, split = false)))
        assertEquals("سوريا", seen?.formattedText)
    }
}
