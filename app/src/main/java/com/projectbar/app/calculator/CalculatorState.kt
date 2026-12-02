package com.projectbar.app.calculator

/**
 * Immutable calculator state. All input rules live here so the notification
 * layout never holds any logic.
 */
data class CalculatorState(
    val expression: String = "",
    val history: String = "",
    val justEvaluated: Boolean = false,
    val error: String? = null
) {
    val display: String get() = error ?: expression.ifEmpty { "0" }

    fun press(key: CalcKey): CalculatorState {
        if (error != null) {
            // Any key clears an error; digits / dot also start a fresh entry.
            return if (key.isDigit || key == CalcKey.DOT) CalculatorState().press(key) else CalculatorState()
        }
        return when (key) {
            CalcKey.AC -> CalculatorState()
            CalcKey.DEL -> delete()
            CalcKey.EQUALS -> evaluate()
            CalcKey.DOT -> appendDecimal()
            CalcKey.ADD, CalcKey.SUB, CalcKey.MUL, CalcKey.DIV -> appendOperator(key.token[0])
            else -> appendDigit(key.token[0])
        }
    }

    private fun delete(): CalculatorState =
        if (expression.isEmpty()) this
        else copy(expression = expression.dropLast(1), history = "", justEvaluated = false)

    private fun appendDigit(digit: Char): CalculatorState {
        val base = if (justEvaluated) "" else expression
        val segment = base.takeLastWhile { it !in OPERATORS }
        if (segment.replace(".", "").length >= MAX_DIGITS) return this
        val newSegment = if (segment == "0") digit.toString() else segment + digit
        val newExpression = base.dropLast(segment.length) + newSegment
        if (newExpression.length > MAX_LENGTH) return this
        return copy(expression = newExpression, history = "", justEvaluated = false)
    }

    private fun appendDecimal(): CalculatorState {
        val base = if (justEvaluated) "" else expression
        val segment = base.takeLastWhile { it !in OPERATORS }
        if ('.' in segment) return this
        val newExpression = if (segment.isEmpty()) base + "0." else "$base."
        if (newExpression.length > MAX_LENGTH) return this
        return copy(expression = newExpression, history = "", justEvaluated = false)
    }

    private fun appendOperator(op: Char): CalculatorState {
        if (expression.isEmpty()) {
            return if (op == '−') copy(expression = "−", history = "", justEvaluated = false) else this
        }
        if (expression == "−") return this
        val newExpression = if (expression.last() in OPERATORS) {
            expression.dropLast(1) + op
        } else {
            if (expression.length >= MAX_LENGTH) return this
            expression + op
        }
        return copy(expression = newExpression, history = "", justEvaluated = false)
    }

    private fun evaluate(): CalculatorState {
        if (expression.isEmpty() || justEvaluated) return this
        val cleaned = expression.trimEnd { it in OPERATORS || it == '.' }
        if (cleaned.isEmpty()) return this
        return try {
            val result = CalculatorEngine.evaluate(cleaned)
            CalculatorState(expression = result, history = "$cleaned =", justEvaluated = true)
        } catch (e: CalculatorException) {
            CalculatorState(error = e.message ?: "Error")
        } catch (e: ArithmeticException) {
            CalculatorState(error = "Error")
        }
    }

    companion object {
        private const val OPERATORS = "+−×÷"
        private const val MAX_DIGITS = 15
        private const val MAX_LENGTH = 40
    }
}
