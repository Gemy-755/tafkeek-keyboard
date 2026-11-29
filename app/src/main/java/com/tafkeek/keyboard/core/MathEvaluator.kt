package com.tafkeek.keyboard.core

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

data class MathEvalResult(
    val expression: String,
    val formattedResult: String
)

object MathEvaluator {

    private val TRAILING_EXPR_REGEX = Regex("([0-9٠-٩.,()+\\-*/×÷%^\\s]+)$")
    private val HAS_OPERATOR_REGEX = Regex("[+\\-*/×÷%^]")

    /**
     * Extracts a trailing arithmetic expression from text before the cursor and evaluates it.
     * Requires at least one arithmetic operator so plain numbers like "2026" are left untouched.
     */
    fun evaluateTrailingExpression(textBeforeCursor: String): MathEvalResult? {
        if (textBeforeCursor.isBlank()) return null
        val match = TRAILING_EXPR_REGEX.find(textBeforeCursor) ?: return null
        val raw = match.groupValues[1].trimStart()
        if (raw.isBlank() || !HAS_OPERATOR_REGEX.containsMatchIn(raw)) return null
        // Avoid triggering on a lone trailing operator with nothing after it if incomplete,
        // except '%' (percentage like 50% -> 0.5)
        val trimmed = raw.trim()
        if (trimmed.length < 2) return null

        val value = evaluate(trimmed) ?: return null
        return MathEvalResult(trimmed, formatNumber(value))
    }

    /**
     * Evaluates a full arithmetic expression supporting +, -, *, ×, /, ÷, %, parentheses, and Arabic-Indic digits.
     */
    fun evaluate(input: String): Double? {
        val normalized = normalizeDigitsAndOps(input).replace("\\s+".toRegex(), "")
        if (normalized.isEmpty()) return null
        return runCatching {
            val parser = Parser(normalized)
            val result = parser.parseExpression()
            if (parser.pos != normalized.length || result.isNaN() || result.isInfinite()) {
                null
            } else {
                result
            }
        }.getOrNull()
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return ""
        val roundedInt = kotlin.math.round(value)
        if (abs(value - roundedInt) < 1e-9 && abs(roundedInt) < 1e15) {
            return roundedInt.toLong().toString()
        }
        return BigDecimal.valueOf(value)
            .setScale(6, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    private fun normalizeDigitsAndOps(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                '٠' -> sb.append('0')
                '١' -> sb.append('1')
                '٢' -> sb.append('2')
                '٣' -> sb.append('3')
                '٤' -> sb.append('4')
                '٥' -> sb.append('5')
                '٦' -> sb.append('6')
                '٧' -> sb.append('7')
                '٨' -> sb.append('8')
                '٩' -> sb.append('9')
                '×' -> sb.append('*')
                '÷' -> sb.append('/')
                '،' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private class Parser(private val s: String) {
        var pos = 0

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> {
                        pos++
                        x += parseTerm()
                    }
                    '-' -> {
                        pos++
                        x -= parseTerm()
                    }
                    else -> return x
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> {
                        pos++
                        x *= parsePower()
                    }
                    '/' -> {
                        pos++
                        val d = parsePower()
                        if (abs(d) < 1e-15) throw ArithmeticException("Division by zero")
                        x /= d
                    }
                    '%' -> {
                        pos++
                        // Support both "50%200" (50% of 200 = 100) or "50%" (0.5) if end/operator
                        if (pos < s.length && (s[pos].isDigit() || s[pos] == '(' || s[pos] == '.')) {
                            val rhs = parsePower()
                            x = (x / 100.0) * rhs
                        } else {
                            x /= 100.0
                        }
                    }
                    else -> return x
                }
            }
            return x
        }

        private fun parsePower(): Double {
            var x = parseFactor()
            while (pos < s.length && s[pos] == '^') {
                pos++
                x = Math.pow(x, parseFactor())
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (pos < s.length && s[pos] == '-') {
                pos++
                return -parseFactor()
            }

            if (pos >= s.length) throw IllegalArgumentException("Unexpected end")

            return if (s[pos] == '(') {
                pos++
                val x = parseExpression()
                if (pos >= s.length || s[pos] != ')') {
                    throw IllegalArgumentException("Missing closing parenthesis")
                }
                pos++
                x
            } else {
                val start = pos
                var hasDot = false
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) {
                    if (s[pos] == '.') {
                        if (hasDot) throw IllegalArgumentException("Multiple dots")
                        hasDot = true
                    }
                    pos++
                }
                if (pos == start) throw IllegalArgumentException("Expected number at $pos")
                s.substring(start, pos).toDouble()
            }
        }
    }
}
