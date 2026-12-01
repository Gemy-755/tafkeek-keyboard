package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Test

class NumberTransformerTest {

    @Test
    fun reversesAndBuildsSolidPlusReverse() {
        assertEquals("65", NumberTransformer.transformDigits("56", NumberTransformMode.REVERSE_ONLY))
        assertEquals("654", NumberTransformer.transformDigits("456", NumberTransformMode.REVERSE_ONLY))
        assertEquals("4554", NumberTransformer.transformDigits("45", NumberTransformMode.SOLID_PLUS_REVERSE))
        assertEquals("456654", NumberTransformer.transformDigits("456", NumberTransformMode.SOLID_PLUS_REVERSE))
        assertEquals("٥٤", NumberTransformer.reverseOnly("٤٥"))
        assertEquals("٤٥٥٤", NumberTransformer.solidPlusReverse("٤٥"))
    }

    @Test
    fun formatsTwoDigitDotPairs() {
        assertEquals("12.46.56", NumberTransformer.transformDigits("124656", NumberTransformMode.PAIR_DOTS))
        assertEquals("12.34.5", NumberTransformer.formatPairDots("12345"))
        assertEquals("12", NumberTransformer.formatPairDots("12"))
        assertEquals("1", NumberTransformer.formatPairDots("1"))
    }

    @Test
    fun repeatsDigitsTwoThreeFourAndCustomTimes() {
        assertEquals("2525", NumberTransformer.transformDigits("25", NumberTransformMode.REPEAT_2))
        assertEquals("252525", NumberTransformer.transformDigits("25", NumberTransformMode.REPEAT_3))
        assertEquals("25252525", NumberTransformer.transformDigits("25", NumberTransformMode.REPEAT_4))
        assertEquals("2525252525", NumberTransformer.transformDigits("25", NumberTransformMode.REPEAT_CUSTOM, 5))
        assertEquals("٤٥٤٥", NumberTransformer.transformDigits("٤٥", NumberTransformMode.REPEAT_2))
        assertEquals("", NumberTransformer.repeatDigits("", 3))
    }
}
