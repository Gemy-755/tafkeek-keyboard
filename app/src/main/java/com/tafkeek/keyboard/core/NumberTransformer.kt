package com.tafkeek.keyboard.core

enum class NumberTransformMode(val labelAr: String, val shortChipAr: String) {
    NONE("عادي", "🔢 عادي"),
    REVERSE_SOLID("عكس صريح", "🔁 عكس صريح"),
    REVERSE_SPLIT("عكس مفكك", "✂ عكس مفكك"),
    PAIR_DOTS("فواصل خانتين", "🔹 12.46")
}

data class NumberTransformResult(
    val sourceSpan: String,
    val digits: String,
    val reversedSolid: String,
    val reversedSplit: String,
    val pairDots: String
)

object NumberTransformer {

    fun isSupportedDigit(ch: Char): Boolean {
        return ch in '0'..'9' || ch in '٠'..'٩'
    }

    /**
     * Reverses digits without spaces: e.g. "45" -> "54", "456" -> "654".
     */
    fun reverseSolid(digits: String): String {
        val onlyDigits = digits.filter(::isSupportedDigit)
        return onlyDigits.reversed()
    }

    /**
     * Reverses digits with spaces between each digit: e.g. "456" -> "6 5 4".
     */
    fun reverseSplit(digits: String): String {
        val rev = reverseSolid(digits)
        if (rev.isEmpty()) return ""
        return rev.toCharArray().joinToString(" ")
    }

    /**
     * Formats digits into 2-digit groups separated by ".": e.g. "124656" -> "12.46.56".
     */
    fun formatPairDots(digits: String): String {
        val onlyDigits = digits.filter(::isSupportedDigit)
        if (onlyDigits.isEmpty()) return ""
        return onlyDigits.chunked(2).joinToString(".")
    }

    fun transformDigits(rawDigits: String, mode: NumberTransformMode): String {
        val onlyDigits = rawDigits.filter(::isSupportedDigit)
        return when (mode) {
            NumberTransformMode.NONE -> onlyDigits
            NumberTransformMode.REVERSE_SOLID -> reverseSolid(onlyDigits)
            NumberTransformMode.REVERSE_SPLIT -> reverseSplit(onlyDigits)
            NumberTransformMode.PAIR_DOTS -> formatPairDots(onlyDigits)
        }
    }

    /**
     * Evaluates a trailing contiguous digit run before the cursor (at least 2 digits)
     * so the Number Pad can offer 1-tap reverse & 2-digit dot transforms.
     */
    fun evaluateTrailingNumber(textBeforeCursor: String): NumberTransformResult? {
        if (textBeforeCursor.isEmpty()) return null
        var idx = textBeforeCursor.length - 1
        while (idx >= 0 && (isSupportedDigit(textBeforeCursor[idx]) || textBeforeCursor[idx] == '.')) {
            idx--
        }
        val span = textBeforeCursor.substring(idx + 1)
        val digits = span.filter(::isSupportedDigit)
        if (digits.length < 2) return null
        return NumberTransformResult(
            sourceSpan = span,
            digits = digits,
            reversedSolid = reverseSolid(digits),
            reversedSplit = reverseSplit(digits),
            pairDots = formatPairDots(digits)
        )
    }
}
