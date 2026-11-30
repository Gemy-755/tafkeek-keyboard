package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberTransformerTest {

    @Test
    fun reversesAndBuildsSolidPlusReverse() {
        assertEquals("54", NumberTransformer.reverseOnly("45"))
        assertEquals("654", NumberTransformer.reverseOnly("456"))
        assertEquals("4554", NumberTransformer.solidPlusReverse("45"))
        assertEquals("456654", NumberTransformer.solidPlusReverse("456"))
        assertEquals("6 5 4", NumberTransformer.reverseSplit("456"))
        assertEquals("٥٤", NumberTransformer.reverseOnly("٤٥"))
        assertEquals("٤٥٥٤", NumberTransformer.solidPlusReverse("٤٥"))
    }

    @Test
    fun formatsTwoDigitDotPairs() {
        assertEquals("12.46.56", NumberTransformer.formatPairDots("124656"))
        assertEquals("12.34.5", NumberTransformer.formatPairDots("12345"))
        assertEquals("12", NumberTransformer.formatPairDots("12"))
        assertEquals("1", NumberTransformer.formatPairDots("1"))
    }

    @Test
    fun evaluatesTrailingNumberRunBeforeCursor() {
        val eval = NumberTransformer.evaluateTrailingNumber("الرقم 456")
        assertEquals("456", eval?.sourceSpan)
        assertEquals("654", eval?.reversedOnly)
        assertEquals("456654", eval?.solidPlusReverse)
        assertEquals("6 5 4", eval?.reversedSplit)
        assertEquals("45.6", eval?.pairDots)

        val dots = NumberTransformer.evaluateTrailingNumber("124656")
        assertEquals("12.46.56", dots?.pairDots)

        assertNull(NumberTransformer.evaluateTrailingNumber("رقم 5"))
    }
}
