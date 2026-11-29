package com.tafkeek.keyboard.core

import java.text.BreakIterator
import java.util.Locale

enum class WordSpacingMode {
    SINGLE_SPACE,
    DOUBLE_SPACE
}

object TextSplitter {

    /**
     * Splits a sentence or word so every character/grapheme is separated by a space.
     * Example: "السلام عليكم ورحمه" -> "ا ل س ل ا م ع ل ي ك م و ر ح م ه" (SINGLE_SPACE)
     * or with DOUBLE_SPACE between words: "ا ل س ل ا م  ع ل ي ك م  و ر ح م ه"
     */
    fun splitText(
        input: String,
        wordSpacingMode: WordSpacingMode = WordSpacingMode.SINGLE_SPACE
    ): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""

        val lines = trimmed.split('\n')
        val wordSeparator = if (wordSpacingMode == WordSpacingMode.DOUBLE_SPACE) "  " else " "

        return lines.joinToString("\n") { line ->
            val cleanLine = line.trim()
            if (cleanLine.isEmpty()) {
                ""
            } else {
                val words = cleanLine.split(Regex("\\s+")).filter { it.isNotEmpty() }
                words.joinToString(wordSeparator) { word ->
                    splitWord(word)
                }
            }
        }
    }

    /**
     * Splits a single word (no internal whitespace) into grapheme clusters separated by single spaces.
     */
    fun splitWord(word: String): String {
        if (word.isEmpty()) return ""
        val iterator = BreakIterator.getCharacterInstance(Locale.getDefault())
        iterator.setText(word)
        val graphemes = mutableListOf<String>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            val part = word.substring(start, end)
            if (part.isNotBlank()) {
                graphemes.add(part)
            }
            start = end
            end = iterator.next()
        }
        return graphemes.joinToString(" ")
    }

    /**
     * Used during live key-by-key typing in Split Mode.
     * Inserts a leading space before the typed character when the previous character is non-whitespace,
     * keeping zero trailing spaces and clean separation between letters.
     */
    fun formatKeyForLiveSplit(charBeforeCursor: Char?, keyText: String): String {
        if (keyText.isEmpty()) return ""
        return if (charBeforeCursor != null && !charBeforeCursor.isWhitespace()) {
            " $keyText"
        } else {
            keyText
        }
    }
}
