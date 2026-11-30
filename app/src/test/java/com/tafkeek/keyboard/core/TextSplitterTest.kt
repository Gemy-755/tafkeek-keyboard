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
}
