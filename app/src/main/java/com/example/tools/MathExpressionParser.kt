package com.example.tools

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.*

sealed class CalcResult {
    data class Success(val value: Double, val formatted: String) : CalcResult()
    data class Error(val message: String, val isDivisionByZero: Boolean = false) : CalcResult()
}

/**
 * Full recursive-descent mathematical expression parser with smart contextual percentage semantics:
 *   1000 × 10% = 100
 *   1000 + 10% = 1100
 *   1000 - 10% = 900
 *   1000 ÷ 10% = 10000
 *   25000 × 18% = 4500
 *   (1000 + 500) × 10% = 150
 * Also supports powers (^), sqrt (√), factorial (!), reciprocal (inv/1/x), mod, sin, cos, tan,
 * asin, acos, atan, ln, log, exp, abs, π, e, parentheses, and negative numbers.
 */
object MathExpressionParser {

    private data class Operand(val value: Double, val isPercent: Boolean = false)

    fun evaluate(rawExpression: String): CalcResult {
        val cleaned = rawExpression
            .replace("×", "*")
            .replace("✕", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("–", "-")
            .replace("π", "pi")
            .replace("√", "sqrt")
            .replace(",", "")
            .trim()

        if (cleaned.isEmpty()) return CalcResult.Error("Empty expression")

        return try {
            val parser = Parser(cleaned)
            val result = parser.parseExpression()
            if (parser.hasRemaining()) {
                return CalcResult.Error("Unexpected token near '${parser.peekChar()}'")
            }
            val value = if (result.isPercent) result.value / 100.0 else result.value
            if (value.isNaN() || value.isInfinite()) {
                CalcResult.Error("Division by zero or undefined", isDivisionByZero = true)
            } else {
                CalcResult.Success(value, formatNumber(value))
            }
        } catch (e: ArithmeticException) {
            CalcResult.Error(e.message ?: "Division by zero", isDivisionByZero = true)
        } catch (e: Exception) {
            CalcResult.Error(e.message ?: "Invalid expression")
        }
    }

    fun formatNumber(value: Double): String {
        if (value == 0.0 || value == -0.0) return "0"
        if (abs(value) >= 1e12 || (abs(value) < 1e-8 && value != 0.0)) {
            return String.format(java.util.Locale.US, "%.6G", value)
        }
        val bd = BigDecimal.valueOf(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        val str = bd.toPlainString()
        return if (str == "-0") "0" else str
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun hasRemaining(): Boolean {
            skipWhitespace()
            return pos < input.length
        }

        fun peekChar(): Char = if (pos < input.length) input[pos] else '\u0000'

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun eat(ch: Char): Boolean {
            skipWhitespace()
            if (pos < input.length && input[pos] == ch) {
                pos++
                return true
            }
            return false
        }

        private fun matchWord(word: String): Boolean {
            skipWhitespace()
            if (input.regionMatches(pos, word, 0, word.length, ignoreCase = true)) {
                val nextIdx = pos + word.length
                if (nextIdx >= input.length || !input[nextIdx].isLetter()) {
                    pos = nextIdx
                    return true
                }
            }
            return false
        }

        fun parseExpression(): Operand {
            var left = parseTerm()
            while (true) {
                skipWhitespace()
                when {
                    eat('+') -> {
                        val right = parseTerm()
                        val leftVal = if (left.isPercent) left.value / 100.0 else left.value
                        val newVal = if (right.isPercent) {
                            leftVal + (leftVal * right.value / 100.0)
                        } else {
                            leftVal + right.value
                        }
                        left = Operand(newVal, isPercent = false)
                    }
                    eat('-') -> {
                        val right = parseTerm()
                        val leftVal = if (left.isPercent) left.value / 100.0 else left.value
                        val newVal = if (right.isPercent) {
                            leftVal - (leftVal * right.value / 100.0)
                        } else {
                            leftVal - right.value
                        }
                        left = Operand(newVal, isPercent = false)
                    }
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Operand {
            var left = parsePower()
            while (true) {
                skipWhitespace()
                when {
                    eat('*') -> {
                        val right = parsePower()
                        val leftVal = if (left.isPercent) left.value / 100.0 else left.value
                        val newVal = if (right.isPercent) {
                            leftVal * (right.value / 100.0)
                        } else {
                            leftVal * right.value
                        }
                        left = Operand(newVal, isPercent = false)
                    }
                    eat('/') -> {
                        val right = parsePower()
                        val leftVal = if (left.isPercent) left.value / 100.0 else left.value
                        val divisor = if (right.isPercent) right.value / 100.0 else right.value
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        left = Operand(leftVal / divisor, isPercent = false)
                    }
                    matchWord("mod") -> {
                        val right = parsePower()
                        val leftVal = if (left.isPercent) left.value / 100.0 else left.value
                        val divisor = if (right.isPercent) right.value / 100.0 else right.value
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        left = Operand(leftVal % divisor, isPercent = false)
                    }
                    else -> return left
                }
            }
        }

        private fun parsePower(): Operand {
            var base = parseUnary()
            skipWhitespace()
            if (eat('^')) {
                val exp = parsePower()
                val b = if (base.isPercent) base.value / 100.0 else base.value
                val e = if (exp.isPercent) exp.value / 100.0 else exp.value
                base = Operand(b.pow(e), isPercent = false)
            }
            return base
        }

        private fun parseUnary(): Operand {
            skipWhitespace()
            if (eat('+')) return parseUnary()
            if (eat('-')) {
                val op = parseUnary()
                return Operand(-op.value, op.isPercent)
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Operand {
            var operand = parsePrimary()
            while (true) {
                skipWhitespace()
                when {
                    eat('%') -> {
                        val v = if (operand.isPercent) operand.value / 100.0 else operand.value
                        operand = Operand(v, isPercent = true)
                    }
                    eat('!') -> {
                        val v = if (operand.isPercent) operand.value / 100.0 else operand.value
                        operand = Operand(factorial(v), isPercent = false)
                    }
                    else -> return operand
                }
            }
        }

        private fun parsePrimary(): Operand {
            skipWhitespace()
            if (eat('(')) {
                val expr = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Missing closing ')'")
                val v = if (expr.isPercent) expr.value / 100.0 else expr.value
                return Operand(v, isPercent = false)
            }

            // Functions & constants
            val startPos = pos
            if (pos < input.length && input[pos].isLetter()) {
                while (pos < input.length && input[pos].isLetter()) {
                    pos++
                }
                val name = input.substring(startPos, pos).lowercase()
                skipWhitespace()
                return when (name) {
                    "pi" -> Operand(PI)
                    "e" -> Operand(E)
                    else -> {
                        val argOp = if (eat('(')) {
                            val inside = parseExpression()
                            if (!eat(')')) throw IllegalArgumentException("Missing ')' after $name")
                            inside
                        } else {
                            parseUnary()
                        }
                        val x = if (argOp.isPercent) argOp.value / 100.0 else argOp.value
                        val res = when (name) {
                            "sqrt" -> {
                                if (x < 0) throw IllegalArgumentException("Square root of negative number")
                                sqrt(x)
                            }
                            "sin" -> sin(Math.toRadians(x))
                            "cos" -> cos(Math.toRadians(x))
                            "tan" -> tan(Math.toRadians(x))
                            "asin" -> Math.toDegrees(asin(x))
                            "acos" -> Math.toDegrees(acos(x))
                            "atan" -> Math.toDegrees(atan(x))
                            "ln" -> {
                                if (x <= 0) throw IllegalArgumentException("Logarithm domain error")
                                ln(x)
                            }
                            "log" -> {
                                if (x <= 0) throw IllegalArgumentException("Logarithm domain error")
                                log10(x)
                            }
                            "exp" -> exp(x)
                            "abs" -> abs(x)
                            "inv" -> {
                                if (x == 0.0) throw ArithmeticException("Division by zero")
                                1.0 / x
                            }
                            else -> throw IllegalArgumentException("Unknown function '$name'")
                        }
                        Operand(res)
                    }
                }
            }

            // Number literal
            val numStart = pos
            var hasDot = false
            while (pos < input.length && (input[pos].isDigit() || (!hasDot && input[pos] == '.'))) {
                if (input[pos] == '.') hasDot = true
                pos++
            }
            if (pos == numStart) {
                throw IllegalArgumentException("Expected number or '(' at position $pos")
            }
            val num = input.substring(numStart, pos).toDouble()
            return Operand(num)
        }

        private fun factorial(n: Double): Double {
            if (n < 0 || n != floor(n) || n > 170) {
                throw IllegalArgumentException("Factorial requires integer 0..170")
            }
            var acc = 1.0
            for (i in 2..n.toInt()) {
                acc *= i
            }
            return acc
        }
    }
}
