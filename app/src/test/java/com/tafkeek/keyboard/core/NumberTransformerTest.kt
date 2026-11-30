package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberTransformerTest {

    @Test
    fun reversesTwoAndMultiDigitNumbersSolidAndSplit() {
        assertEquals("54", NumberTransformer.reverseSolid("45"))
        assertEquals("654", NumberTransformer.reverseSolid("456"))
        assertEquals("6 5 4", NumberTransformer.reverseSplit("456"))
        assertEquals("٥٤", NumberTransformer.reverseSolid("٤٥"))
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
        val eval = NumberTransformer.evaluateTrailingNumber("الرقم 124656")
        assertEquals("124656", eval?.sourceSpan)
        assertEquals("656421", eval?.reversedSolid)
        assertEquals("6 5 6 4 2 1", eval?.reversedSplit)
        assertEquals("12.46.56", eval?.pairDots)

        assertNull(NumberTransformer.evaluateTrailingNumber("رقم 5"))
    }
}
