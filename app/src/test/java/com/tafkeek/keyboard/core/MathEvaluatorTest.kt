package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MathEvaluatorTest {

    @Test
    fun evaluatesBasicOperationsAndPrecedence() {
        assertEquals("14", MathEvaluator.evaluateTrailingExpression("2+3*4")?.formattedResult)
        assertEquals("20", MathEvaluator.evaluateTrailingExpression("(2+3)*4")?.formattedResult)
        assertEquals("2.5", MathEvaluator.evaluateTrailingExpression("10/4")?.formattedResult)
        assertEquals("100", MathEvaluator.evaluateTrailingExpression("50%200")?.formattedResult)
    }

    @Test
    fun extractsTrailingExpressionFromSentenceText() {
        val res = MathEvaluator.evaluateTrailingExpression("السعر هو 150+75")
        assertNotNull(res)
        assertEquals("150+75", res?.expression)
        assertEquals("225", res?.formattedResult)
    }

    @Test
    fun supportsArabicIndicDigitsAndSymbols() {
        val res = MathEvaluator.evaluateTrailingExpression("٢٥×٤")
        assertNotNull(res)
        assertEquals("100", res?.formattedResult)
    }

    @Test
    fun ignoresPlainNumbersWithoutOperator() {
        assertNull(MathEvaluator.evaluateTrailingExpression("2026"))
        assertNull(MathEvaluator.evaluateTrailingExpression("10/0"))
    }
}
