package com.projectbar.app.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

class CalculatorException(message: String) : Exception(message)

/**
 * Small, predictable arithmetic evaluator (no scripting, no eval).
 * Supports + − × ÷, decimals, a leading unary minus and normal precedence.
 */
object CalculatorEngine {

    private val NUMBER = Regex("""\d+\.?\d*|\.\d+""")
    private val LIMIT = BigDecimal("1E14")

    /** Evaluates [expression] and returns the formatted result string. */
    fun evaluate(expression: String): String = format(compute(expression))

    private fun compute(expression: String): BigDecimal {
        val tokens = mutableListOf<Any>()
        val buffer = StringBuilder()
        var negate = false

        fun flushNumber() {
            val text = buffer.toString()
            if (!NUMBER.matches(text)) throw CalculatorException("Invalid expression")
            var value = BigDecimal(text)
            if (negate) value = value.negate()
            negate = false
            buffer.setLength(0)
            tokens.add(value)
        }

        for (c in expression) {
            when {
                c.isDigit() || c == '.' -> buffer.append(c)
                c == '+' || c == '−' || c == '-' || c == '×' || c == '*' || c == '÷' || c == '/' -> {
                    val op = when (c) {
                        '-' -> '−'
                        '*' -> '×'
                        '/' -> '÷'
                        else -> c
                    }
                    if (buffer.isEmpty()) {
                        if (tokens.isEmpty() && !negate && op == '−') negate = true
                        else throw CalculatorException("Invalid expression")
                    } else {
                        flushNumber()
                        tokens.add(op)
                    }
                }
                else -> throw CalculatorException("Invalid expression")
            }
        }
        if (buffer.isEmpty()) throw CalculatorException("Invalid expression")
        flushNumber()

        // Pass 1: × and ÷ (left to right), collecting +/− terms.
        val terms = ArrayList<BigDecimal>()
        val ops = ArrayList<Char>()
        var current = tokens[0] as BigDecimal
        var i = 1
        while (i < tokens.size) {
            val op = tokens[i] as Char
            val next = tokens[i + 1] as BigDecimal
            when (op) {
                '×' -> current = current.multiply(next).round(MathContext(30, RoundingMode.HALF_EVEN))
                '÷' -> {
                    if (next.signum() == 0) throw CalculatorException("Can't divide by 0")
                    current = current.divide(next, MathContext(30, RoundingMode.HALF_EVEN))
                }
                else -> {
                    terms.add(current)
                    ops.add(op)
                    current = next
                }
            }
            i += 2
        }
        terms.add(current)

        // Pass 2: + and −.
        var result = terms[0]
        for (k in ops.indices) {
            result = if (ops[k] == '+') result.add(terms[k + 1]) else result.subtract(terms[k + 1])
        }
        return result
    }

    private fun format(value: BigDecimal): String {
        if (value.abs() >= LIMIT) throw CalculatorException("Number too large")
        val rounded = value.round(MathContext(12, RoundingMode.HALF_EVEN))
        var text = if (rounded.signum() == 0) "0" else rounded.stripTrailingZeros().toPlainString()
        if (text.length > 14) {
            val scaled = rounded.setScale(8, RoundingMode.HALF_EVEN)
            text = if (scaled.signum() == 0) "0" else scaled.stripTrailingZeros().toPlainString()
        }
        return text.replace('-', '−')
    }
}
