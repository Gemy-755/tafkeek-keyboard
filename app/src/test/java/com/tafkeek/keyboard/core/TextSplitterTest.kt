package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSplitterTest {

    @Test
    fun splitsArabicSentenceWithSingleSpaces() {
        val result = TextSplitter.splitText("السلام عليكم ورحمه", WordSpacingMode.SINGLE_SPACE)
        assertEquals("ا ل س ل ا م ع ل ي ك م و ر ح م ه", result)
    }

    @Test
    fun splitsArabicSentenceWithDoubleSpacesBetweenWords() {
        val result = TextSplitter.splitText("السلام عليكم ورحمه", WordSpacingMode.DOUBLE_SPACE)
        assertEquals("ا ل س ل ا م  ع ل ي ك م  و ر ح م ه", result)
    }

    @Test
    fun splitsEnglishAndCollapsesExtraWhitespace() {
        val result = TextSplitter.splitText("  hello   world  ", WordSpacingMode.SINGLE_SPACE)
        assertEquals("h e l l o w o r l d", result)
    }

    @Test
    fun preservesNewlines() {
        val result = TextSplitter.splitText("مصر\nتونس", WordSpacingMode.SINGLE_SPACE)
        assertEquals("م ص ر\nت و ن س", result)
    }

    @Test
    fun emptyOrBlankReturnsEmpty() {
        assertEquals("", TextSplitter.splitText("   "))
    }

    @Test
    fun liveKeyFormattingAvoidsTrailingSpace() {
        assertEquals("ا", TextSplitter.formatKeyForLiveSplit(null, "ا"))
        assertEquals(" ل", TextSplitter.formatKeyForLiveSplit('ا', "ل"))
        assertEquals("ع", TextSplitter.formatKeyForLiveSplit(' ', "ع"))
        assertTrue(TextSplitter.formatKeyForLiveSplit('س', "ل").startsWith(" "))
        assertFalse(TextSplitter.formatKeyForLiveSplit(' ', "ع").startsWith(" "))
    }

    @Test
    fun phraseSplitPatternsWorkForArabicAndDoubleSpace() {
        val sample = "السلام عليكم ورحمه"

        assertEquals(
            "السلام ع ل ي ك م و ر ح م ه",
            TextSplitter.splitText(sample, WordSpacingMode.SINGLE_SPACE, SplitPatternMode.FIRST_SOLID_REST_SPLIT)
        )
        assertEquals(
            "ا ل س ل ا م ع ل ي ك م ورحمه",
            TextSplitter.splitText(sample, WordSpacingMode.SINGLE_SPACE, SplitPatternMode.ALL_SPLIT_LAST_SOLID)
        )
        assertEquals(
            "ا ل س ل ا م عليكم ورحمه",
            TextSplitter.splitText(sample, WordSpacingMode.SINGLE_SPACE, SplitPatternMode.FIRST_SPLIT_REST_SOLID)
        )
        assertEquals(
            "ا ل س ل ا م  عليكم  ورحمه",
            TextSplitter.splitText(sample, WordSpacingMode.DOUBLE_SPACE, SplitPatternMode.FIRST_SPLIT_REST_SOLID)
        )
        assertEquals(
            "السلام",
            TextSplitter.splitText("السلام", WordSpacingMode.SINGLE_SPACE, SplitPatternMode.ALL_SPLIT_LAST_SOLID)
        )
        assertEquals(
            TrailingWordMatch("السلام", 1),
            TextSplitter.findTrailingWordBeforeSpaces("السلام ")
        )
    }

    @Test
    fun phraseSplitPatternsRespectCustomWordCount() {
        val sample = "السلام عليكم ورحمه الله"

        // First 2 solid, rest split
        assertEquals(
            "السلام عليكم و ر ح م ه ا ل ل ه",
            TextSplitter.splitText(sample, WordSpacingMode.SINGLE_SPACE, SplitPatternMode.FIRST_SOLID_REST_SPLIT, 2)
        )
        // First 3 solid, rest split
        assertEquals(
            "السلام عليكم ورحمه ا ل ل ه",
            TextSplitter.splitText(sample, WordSpacingMode.SINGLE_SPACE, SplitPatternMode.FIRST_SOLID_REST_SPLIT, 3)
        )
        // All split except last 2 solid
        assertEquals(
            "ا ل س ل ا م ع ل ي ك م ورحمه الله",
            TextSplitter.splitText(sample, WordSpacingMode.SINGLE_SPACE, SplitPatternMode.ALL_SPLIT_LAST_SOLID, 2)
        )
        // All split except last 3 solid
        assertEquals(
            "ا ل س ل ا م عليكم ورحمه الله",
            TextSplitter.splitText(sample, WordSpacingMode.SINGLE_SPACE, SplitPatternMode.ALL_SPLIT_LAST_SOLID, 3)
        )
        // Edge case: sentence shorter than or equal to solid count stays fully solid
        assertEquals(
            "السلام عليكم",
            TextSplitter.splitText("السلام عليكم", WordSpacingMode.SINGLE_SPACE, SplitPatternMode.ALL_SPLIT_LAST_SOLID, 2)
        )
        // First 2 split, rest solid (double space)
        assertEquals(
            "ا ل س ل ا م  ع ل ي ك م  ورحمه  الله",
            TextSplitter.splitText(sample, WordSpacingMode.DOUBLE_SPACE, SplitPatternMode.FIRST_SPLIT_REST_SOLID, 2)
        )

        // Live-typing helpers
        assertEquals(0, TextSplitter.completedWordCount("السلام"))
        assertEquals(1, TextSplitter.completedWordCount("السلام "))
        assertEquals(1, TextSplitter.completedWordCount("السلام عليكم"))
        assertEquals(2, TextSplitter.completedWordCount("السلام عليكم "))

        assertEquals(null, TextSplitter.findNthTrailingWordBeforeSpaces("السلام ", 2))
        assertEquals(
            NthTrailingWordMatch("السلام", "السلام عليكم ".length, " عليكم "),
            TextSplitter.findNthTrailingWordBeforeSpaces("السلام عليكم ", 2)
        )
        assertEquals(
            NthTrailingWordMatch("عليكم", "عليكم ورحمه ".length, " ورحمه "),
            TextSplitter.findNthTrailingWordBeforeSpaces("ا ل س ل ا م عليكم ورحمه ", 2)
        )
        assertEquals(
            NthTrailingWordMatch("السلام", "السلام  عليكم  ".length, "  عليكم  "),
            TextSplitter.findNthTrailingWordBeforeSpaces("السلام  عليكم  ", 2)
        )
    }

    @Test
    fun solidAndSplitWritesSolidFollowedBySplit() {
        assertEquals(
            "مصر م ص ر",
            TextSplitter.splitText("مصر", WordSpacingMode.SINGLE_SPACE, SplitPatternMode.SOLID_AND_SPLIT)
        )
        assertEquals(
            "مصر  م ص ر",
            TextSplitter.splitText("مصر", WordSpacingMode.DOUBLE_SPACE, SplitPatternMode.SOLID_AND_SPLIT)
        )
        assertEquals(
            "السلام عليكم ا ل س ل ا م ع ل ي ك م",
            TextSplitter.splitText("السلام عليكم", WordSpacingMode.SINGLE_SPACE, SplitPatternMode.SOLID_AND_SPLIT)
        )
        assertEquals(
            "مصر م ص ر\nتونس ت و ن س",
            TextSplitter.splitText("مصر\nتونس", WordSpacingMode.SINGLE_SPACE, SplitPatternMode.SOLID_AND_SPLIT)
        )
    }

    @Test
    fun repeatsWordsWithSpacesForDoubleTripleAndQuad() {
        assertEquals("م م", TextSplitter.repeatWord("م", 2))
        assertEquals("مص مص", TextSplitter.repeatWord("مص", 2))
        assertEquals("مصر مصر", TextSplitter.repeatWord("مصر", 2))
        assertEquals("مصر مصر مصر", TextSplitter.repeatWord("مصر", 3))
        assertEquals("مصر مصر مصر مصر", TextSplitter.repeatWord("مصر", 4))
        assertEquals("مصر", TextSplitter.repeatWord("مصر", 1))
        assertEquals("مصر مصر حلوة حلوة", TextSplitter.repeatEachWord("مصر حلوة", 2))
    }
}
