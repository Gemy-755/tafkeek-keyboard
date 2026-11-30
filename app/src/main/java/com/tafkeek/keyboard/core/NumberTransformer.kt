package com.tafkeek.keyboard.core

enum class NumberTransformMode(val labelAr: String, val shortChipAr: String) {
    NONE("عادي", "🔢 عادي"),
    REVERSE_ONLY("عكس رقم", "🔁 عكس"),
    SOLID_PLUS_REVERSE("عكس صريح", "🔀 صريح+عكس"),
    REVERSE_SPLIT("عكس مفكك", "✂ عكس مفكك"),
    PAIR_DOTS("فواصل خانتين", "🔹 12.46")
}

data class NumberTransformResult(
    val sourceSpan: String,
    val digits: String,
    val reversedOnly: String,
    val solidPlusReverse: String,
    val reversedSplit: String,
    val pairDots: String
)

object NumberTransformer {

    fun isSupportedDigit(ch: Char): Boolean {
        return ch in '0'..'9' || ch in '٠'..'٩'
    }

    /**
     * Reverses digits: e.g. "45" -> "54", "456" -> "654".
     */
    fun reverseOnly(digits: String): String {
        val onlyDigits = digits.filter(::isSupportedDigit)
        return onlyDigits.reversed()
    }

    /**
     * Appends the reverse right after the original digits ("رقم عكس صريح"):
     * e.g. "45" -> "4554", "456" -> "456654".
     */
    fun solidPlusReverse(digits: String): String {
        val onlyDigits = digits.filter(::isSupportedDigit)
        if (onlyDigits.isEmpty()) return ""
        return onlyDigits + onlyDigits.reversed()
    }

    /**
     * Reverses digits with spaces between each digit: e.g. "456" -> "6 5 4".
     */
    fun reverseSplit(digits: String): String {
        val rev = reverseOnly(digits)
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
            NumberTransformMode.REVERSE_ONLY -> reverseOnly(onlyDigits)
            NumberTransformMode.SOLID_PLUS_REVERSE -> solidPlusReverse(onlyDigits)
            NumberTransformMode.REVERSE_SPLIT -> reverseSplit(onlyDigits)
            NumberTransformMode.PAIR_DOTS -> formatPairDots(onlyDigits)
        }
    }

    /**
     * Evaluates a trailing contiguous digit run before the cursor (at least 2 digits)
     * so the Number Pad can offer 1-tap reverse, solid+reverse & 2-digit dot transforms.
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
            reversedOnly = reverseOnly(digits),
            solidPlusReverse = solidPlusReverse(digits),
            reversedSplit = reverseSplit(digits),
            pairDots = formatPairDots(digits)
        )
    }
}
