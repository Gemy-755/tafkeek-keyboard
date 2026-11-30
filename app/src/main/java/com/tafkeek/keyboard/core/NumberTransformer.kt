package com.tafkeek.keyboard.core

enum class NumberTransformMode(val labelAr: String) {
    NONE("عادي"),
    REVERSE_ONLY("عكس"),
    SOLID_PLUS_REVERSE("عكس صريح"),
    PAIR_DOTS("خانتين .")
}

object NumberTransformer {

    fun isSupportedDigit(ch: Char): Boolean {
        return ch in '0'..'9' || ch in '٠'..'٩'
    }

    /**
     * Reverses digits: e.g. "56" -> "65", "456" -> "654".
     */
    fun reverseOnly(digits: String): String {
        val onlyDigits = digits.filter(::isSupportedDigit)
        return onlyDigits.reversed()
    }

    /**
     * Appends the reverse right after the original digits ("عكس صريح"):
     * e.g. "45" -> "4554", "456" -> "456654".
     */
    fun solidPlusReverse(digits: String): String {
        val onlyDigits = digits.filter(::isSupportedDigit)
        if (onlyDigits.isEmpty()) return ""
        return onlyDigits + onlyDigits.reversed()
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
            NumberTransformMode.PAIR_DOTS -> formatPairDots(onlyDigits)
        }
    }
}
