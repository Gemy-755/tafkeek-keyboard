package com.tafkeek.keyboard.core

import java.text.BreakIterator
import java.util.Locale

enum class WordSpacingMode {
    SINGLE_SPACE,
    DOUBLE_SPACE
}

enum class SplitPatternMode(val labelAr: String) {
    ALL_SPLIT("كله مفكك"),
    FIRST_SOLID_REST_SPLIT("أول صريح + مفكك"),
    ALL_SPLIT_LAST_SOLID("مفكك + آخر صريح"),
    FIRST_SPLIT_REST_SOLID("أول مفكك + صريح")
}

data class TrailingWordMatch(
    val word: String,
    val trailingSpacesLength: Int
)

object TextSplitter {

    /**
     * Splits a sentence or word according to the selected [SplitPatternMode]:
     * - ALL_SPLIT: every word is split into grapheme clusters.
     * - FIRST_SOLID_REST_SPLIT: 1st word stays solid, remaining words are split.
     * - ALL_SPLIT_LAST_SOLID: all words before the last are split, last word stays solid.
     * - FIRST_SPLIT_REST_SOLID: 1st word is split, remaining words stay solid.
     */
    fun splitText(
        input: String,
        wordSpacingMode: WordSpacingMode = WordSpacingMode.SINGLE_SPACE,
        patternMode: SplitPatternMode = SplitPatternMode.ALL_SPLIT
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
                words.mapIndexed { index, word ->
                    val shouldSplit = when (patternMode) {
                        SplitPatternMode.ALL_SPLIT -> true
                        SplitPatternMode.FIRST_SOLID_REST_SPLIT -> index > 0
                        SplitPatternMode.ALL_SPLIT_LAST_SOLID -> index < words.lastIndex
                        SplitPatternMode.FIRST_SPLIT_REST_SOLID -> index == 0
                    }
                    if (shouldSplit) splitWord(word) else word
                }.joinToString(wordSeparator)
            }
        }
    }

    /**
     * Finds a trailing non-whitespace word followed by 1+ trailing spaces at the end of [line].
     * Used during live ALL_SPLIT_LAST_SOLID typing when a new word starts after a space.
     */
    fun findTrailingWordBeforeSpaces(line: String): TrailingWordMatch? {
        if (line.isEmpty() || !line.last().isWhitespace()) return null
        var idx = line.length
        while (idx > 0 && line[idx - 1].isWhitespace()) {
            if (line[idx - 1] == '\n') return null
            idx--
        }
        val spacesLen = line.length - idx
        if (spacesLen <= 0 || idx <= 0) return null
        val wordEnd = idx
        while (idx > 0 && !line[idx - 1].isWhitespace()) {
            idx--
        }
        val word = line.substring(idx, wordEnd)
        if (word.isEmpty()) return null
        return TrailingWordMatch(word = word, trailingSpacesLength = spacesLen)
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
