package com.tafkeek.keyboard.core

enum class NumberTransformMode(val labelAr: String) {
    NONE("عادي"),
    REVERSE_ONLY("عكس"),
    SOLID_PLUS_REVERSE("عكس صريح"),
    PAIR_DOTS("خانتين ."),
    REPEAT_2("تدبيل ×2"),
    REPEAT_3("تدبيل ×3"),
    REPEAT_4("تدبيل ×4"),
    REPEAT_CUSTOM("تدبيل ×")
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

    /**
     * Repeats the full entered digits sequence [times] times:
     * e.g. repeatDigits("25", 2) -> "2525", repeatDigits("25", 3) -> "252525".
     */
    fun repeatDigits(digits: String, times: Int): String {
        val onlyDigits = digits.filter(::isSupportedDigit)
        if (onlyDigits.isEmpty()) return ""
        val count = times.coerceIn(1, 20)
        return onlyDigits.repeat(count)
    }

    fun transformDigits(
        rawDigits: String,
        mode: NumberTransformMode,
        customRepeatCount: Int = 5
    ): String {
        val onlyDigits = rawDigits.filter(::isSupportedDigit)
        return when (mode) {
            NumberTransformMode.NONE -> onlyDigits
            NumberTransformMode.REVERSE_ONLY -> reverseOnly(onlyDigits)
            NumberTransformMode.SOLID_PLUS_REVERSE -> solidPlusReverse(onlyDigits)
            NumberTransformMode.PAIR_DOTS -> formatPairDots(onlyDigits)
            NumberTransformMode.REPEAT_2 -> repeatDigits(onlyDigits, 2)
            NumberTransformMode.REPEAT_3 -> repeatDigits(onlyDigits, 3)
            NumberTransformMode.REPEAT_4 -> repeatDigits(onlyDigits, 4)
            NumberTransformMode.REPEAT_CUSTOM -> repeatDigits(onlyDigits, customRepeatCount)
        }
    }
}
