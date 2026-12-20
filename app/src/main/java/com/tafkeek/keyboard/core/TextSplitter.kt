package com.tafkeek.keyboard.core

import java.text.BreakIterator
import java.util.Locale

enum class WordSpacingMode {
    SINGLE_SPACE,
    DOUBLE_SPACE
}

enum class SplitPatternMode(val labelAr: String) {
    ALL_SPLIT("كله مفكك"),
    SOLID_AND_SPLIT("صريح ومفكك"),
    FIRST_SOLID_REST_SPLIT("أول صريح + مفكك"),
    ALL_SPLIT_LAST_SOLID("مفكك + آخر صريح"),
    FIRST_SPLIT_REST_SOLID("أول مفكك + صريح");

    val usesWordCount: Boolean
        get() = this != ALL_SPLIT && this != SOLID_AND_SPLIT

    fun displayLabel(wordCount: Int): String {
        val n = wordCount.coerceIn(1, 10)
        return when (this) {
            ALL_SPLIT, SOLID_AND_SPLIT -> labelAr
            FIRST_SOLID_REST_SPLIT -> if (n == 1) "أول صريح + مفكك" else "أول $n صريح + مفكك"
            ALL_SPLIT_LAST_SOLID -> if (n == 1) "مفكك + آخر صريح" else "مفكك + آخر $n صريح"
            FIRST_SPLIT_REST_SOLID -> if (n == 1) "أول مفكك + صريح" else "أول $n مفكك + صريح"
        }
    }
}

data class TrailingWordMatch(
    val word: String,
    val trailingSpacesLength: Int
)

data class NthTrailingWordMatch(
    val word: String,
    val replaceLength: Int,
    val suffixAfterWord: String
)

object TextSplitter {

    /**
     * Splits a sentence or word according to the selected [SplitPatternMode] and [wordCount]:
     * - ALL_SPLIT: every word is split into grapheme clusters.
     * - FIRST_SOLID_REST_SPLIT: first [wordCount] words stay solid, remaining words are split.
     * - ALL_SPLIT_LAST_SOLID: all words before the last [wordCount] words are split, last [wordCount] stay solid.
     * - FIRST_SPLIT_REST_SOLID: first [wordCount] words are split, remaining words stay solid.
     */
    fun splitText(
        input: String,
        wordSpacingMode: WordSpacingMode = WordSpacingMode.SINGLE_SPACE,
        patternMode: SplitPatternMode = SplitPatternMode.ALL_SPLIT,
        wordCount: Int = 1
    ): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""

        val n = wordCount.coerceAtLeast(1)
        val lines = trimmed.split('\n')
        val wordSeparator = if (wordSpacingMode == WordSpacingMode.DOUBLE_SPACE) "  " else " "

        return lines.joinToString("\n") { line ->
            val cleanLine = line.trim()
            if (cleanLine.isEmpty()) {
                ""
            } else {
                val words = cleanLine.split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (patternMode == SplitPatternMode.SOLID_AND_SPLIT) {
                    val solidPart = words.joinToString(wordSeparator)
                    val splitPart = words.joinToString(wordSeparator) { splitWord(it) }
                    "$solidPart$wordSeparator$splitPart"
                } else {
                    words.mapIndexed { index, word ->
                        val shouldSplit = when (patternMode) {
                            SplitPatternMode.ALL_SPLIT -> true
                            SplitPatternMode.SOLID_AND_SPLIT -> false
                            SplitPatternMode.FIRST_SOLID_REST_SPLIT -> index >= n
                            SplitPatternMode.ALL_SPLIT_LAST_SOLID -> index < words.size - n
                            SplitPatternMode.FIRST_SPLIT_REST_SOLID -> index < n
                        }
                        if (shouldSplit) splitWord(word) else word
                    }.joinToString(wordSeparator)
                }
            }
        }
    }

    /**
     * Counts completed (whitespace-terminated) words in [line] for live FIRST_SOLID_REST_SPLIT typing.
     */
    fun completedWordCount(line: String): Int {
        val trimmedStart = line.trimStart()
        if (trimmedStart.isEmpty()) return 0
        val endsWithSpace = trimmedStart.last().isWhitespace()
        val tokens = trimmedStart.trimEnd().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return if (endsWithSpace) tokens.size else (tokens.size - 1).coerceAtLeast(0)
    }

    /**
     * Finds the [n]-th word from the end of [line] right before trailing whitespace.
     * Used during live ALL_SPLIT_LAST_SOLID typing when a new word starts after a space,
     * so the oldest word beyond the last [n] solid words gets split cleanly.
     */
    fun findNthTrailingWordBeforeSpaces(line: String, n: Int): NthTrailingWordMatch? {
        val count = n.coerceAtLeast(1)
        if (line.isEmpty() || !line.last().isWhitespace()) return null

        var idx = line.length
        while (idx > 0 && line[idx - 1].isWhitespace()) {
            if (line[idx - 1] == '\n') return null
            idx--
        }
        if (idx <= 0) return null

        var targetStart = -1
        var targetEnd = -1
        for (step in 1..count) {
            if (idx <= 0) return null
            val wordEnd = idx
            while (idx > 0 && !line[idx - 1].isWhitespace()) {
                idx--
            }
            val wordStart = idx
            if (wordStart == wordEnd) return null
            if (step == count) {
                targetStart = wordStart
                targetEnd = wordEnd
            } else {
                var hadSpace = false
                while (idx > 0 && line[idx - 1].isWhitespace()) {
                    if (line[idx - 1] == '\n') return null
                    hadSpace = true
                    idx--
                }
                if (!hadSpace) return null
            }
        }

        if (targetStart < 0 || targetEnd <= targetStart) return null
        return NthTrailingWordMatch(
            word = line.substring(targetStart, targetEnd),
            replaceLength = line.length - targetStart,
            suffixAfterWord = line.substring(targetEnd)
        )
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

    /**
     * Repeats a single [word] [repeatCount] times separated by single spaces.
     * e.g. repeatWord("مصر", 2) -> "مصر مصر", repeatWord("مصر", 3) -> "مصر مصر مصر".
     */
    fun repeatWord(word: String, repeatCount: Int): String {
        if (word.isEmpty() || repeatCount <= 1) return word
        return List(repeatCount) { word }.joinToString(" ")
    }

    /**
     * Repeats each whitespace-separated word in [text] [repeatCount] times separated by spaces.
     */
    fun repeatEachWord(text: String, repeatCount: Int): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || repeatCount <= 1) return text
        return trimmed.split(Regex("\\s+")).joinToString(" ") { repeatWord(it, repeatCount) }
    }
}
