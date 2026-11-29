package com.tafkeek.keyboard.core

import org.junit.Assert.assertTrue
import org.junit.Test

class UnscramblerEngineTest {

    @Test
    fun solvesSingleScrambledArabicWord() {
        val results = UnscramblerEngine.solve("( د ر م س ه )")
        assertTrue(
            "Expected مدرسة in results, got: ${results.map { it.text }}",
            results.any { it.text == "مدرسة" && it.wordCount == 1 }
        )
    }

    @Test
    fun solvesTwoWordScrambledPhrase() {
        val results = UnscramblerEngine.solve("( ا ا م د ش ل ر م )")
        assertTrue(
            "Expected دمار شامل in results, got: ${results.map { it.text }}",
            results.any { it.text == "دمار شامل" && it.wordCount == 2 }
        )
    }

    @Test
    fun solvesThreeWordScrambledLetters() {
        val results = UnscramblerEngine.solve("ق ب ت ل ي م ا ب ت ك")
        assertTrue(
            "Expected a 3-word solution, got: ${results.map { it.text }}",
            results.any { it.wordCount == 3 }
        )
    }

    @Test
    fun solvesWithoutSpacesOrParentheses() {
        val results = UnscramblerEngine.solve("درمسه")
        assertTrue(results.any { it.text == "مدرسة" })
    }

    @Test
    fun solvesChemicalEngineeringScrambledInput() {
        val results = UnscramblerEngine.solve("ك س ي ه م ن ا ي د ه ة ي ئ")
        assertTrue(
            "Expected هندسة كيميائية in results, got: ${results.map { it.text }}",
            results.any { it.text == "هندسة كيميائية" }
        )
    }

    @Test
    fun solvesComplexEverydayWordsFromExpanded25kCorpus() {
        // "مستشفيات" scrambled: ت س م ي ش ت ف ا
        val complexSingle = UnscramblerEngine.solve("ت س م ي ش ت ف ا")
        assertTrue(
            "Expected مستشفيات in results, got: ${complexSingle.map { it.text }}",
            complexSingle.any { it.text == "مستشفيات" }
        )

        // "جامعة الإسكندرية" scrambled (two-word phrase not hardcoded in commonPhrases)
        val complexTwo = UnscramblerEngine.solve("ج ا م ع ة ا ل إ س ك ن د ر ي ة")
        assertTrue(
            "Expected 2-word solution using جامعة and الإسكندرية, got: ${complexTwo.map { it.text }}",
            complexTwo.any { it.text.contains("جامعة") && it.text.contains("الإسكندرية") }
        )
    }

    @Test
    fun solvesLongSingleWordWithoutAlPrefix() {
        val results = UnscramblerEngine.solve("ط س غ ه ي ا م ك و ة ن ر ي")
        assertTrue(
            "Expected كهرومغناطيسية in results, got: ${results.map { it.text }}",
            results.any { it.text == "كهرومغناطيسية" && it.wordCount == 1 }
        )
    }

    @Test
    fun filtersStrictlyBySelectedWordCount() {
        val oneOnly = UnscramblerEngine.solve("ط س غ ه ي ا م ك و ة ن ر ي", wordCountFilter = UnscrambleWordCountFilter.ONE)
        assertTrue(oneOnly.isNotEmpty() && oneOnly.all { it.wordCount == 1 })

        val twoOnly = UnscramblerEngine.solve("ا ا م د ش ل ر م", wordCountFilter = UnscrambleWordCountFilter.TWO)
        assertTrue(twoOnly.isNotEmpty() && twoOnly.all { it.wordCount == 2 })

        val threeOnly = UnscramblerEngine.solve("ق ب ت ل ي م ا ب ت ك", wordCountFilter = UnscrambleWordCountFilter.THREE)
        assertTrue(threeOnly.isNotEmpty() && threeOnly.all { it.wordCount == 3 })
    }

    @Test
    fun solvesHistoricalAndArabizedTerms() {
        val twoWords = UnscramblerEngine.solve(
            "ط ع ا ر ث ة م ل ي ا ب و ن إ ا م ر ل ة ا",
            wordCountFilter = UnscrambleWordCountFilter.TWO
        )
        assertTrue(
            "Expected الإمبراطورة العثمانية in results, got: ${twoWords.map { it.text }}",
            twoWords.any { it.text == "الإمبراطورة العثمانية" && it.wordCount == 2 }
        )

        val arabized = UnscramblerEngine.solve("ش ا ك ي ك ل ي ت ا", wordCountFilter = UnscrambleWordCountFilter.ONE)
        assertTrue(arabized.isEmpty() || arabized.all { it.wordCount == 1 })

        val classics = UnscramblerEngine.solve("ك ل ا س ي ك ي ا ت", wordCountFilter = UnscrambleWordCountFilter.ONE)
        assertTrue(classics.any { it.text == "كلاسيكيات" && it.wordCount == 1 })
    }
}
