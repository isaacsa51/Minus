package com.serranoie.app.minus.domain.calculator

import java.math.BigDecimal
import java.math.RoundingMode

private const val DIVISION_SCALE = 2
const val EXPRESSION_SYMBOLS = "+-×÷()%"

internal fun evaluateExpression(input: String): String? {
    if (input.isBlank()) return null
    val normalized = input.trim().replace("×", "*").replace("÷", "/")
    return try {
        ExpressionParser(normalized).parse()?.let(::formatResult)
    } catch (_: ArithmeticException) {
        null
    }
}

private class Operand(val value: BigDecimal, val isPercent: Boolean)

private class ExpressionParser(private val text: String) {
    private var pos = 0

    fun parse(): BigDecimal? {
        val value = expression() ?: return null
        return value.takeIf { pos == text.length }
    }

    private fun peek(): Char? = text.getOrNull(pos)

    private fun expression(): BigDecimal? {
        var acc = term()?.value ?: return null
        while (peek() == '+' || peek() == '-') {
            val operator = text[pos++]
            val next = term() ?: return null
            val rhs = if (next.isPercent) acc.multiply(next.value) else next.value
            acc = if (operator == '+') acc.add(rhs) else acc.subtract(rhs)
        }
        return acc
    }

    private fun term(): Operand? {
        val first = factor() ?: return null
        var acc = first.value
        var isPercent = first.isPercent
        while (peek() == '*' || peek() == '/') {
            val operator = text[pos++]
            val next = factor()?.value ?: return null
            isPercent = false
            acc = if (operator == '*') {
                acc.multiply(next)
            } else {
                if (next.signum() == 0) return null
                acc.divide(next, DIVISION_SCALE, RoundingMode.HALF_UP)
            }
        }
        return Operand(acc, isPercent)
    }

    private fun factor(): Operand? {
        val sign = peek()
        if ((sign == '+' || sign == '-') && (pos == 0 || text[pos - 1] == '(')) {
            pos++
            val inner = factor() ?: return null
            return Operand(if (sign == '-') inner.value.negate() else inner.value, inner.isPercent)
        }
        var value = primary() ?: return null
        var isPercent = false
        while (peek() == '%') {
            pos++
            value = value.movePointLeft(2)
            isPercent = true
        }
        return Operand(value, isPercent)
    }

    private fun primary(): BigDecimal? {
        if (peek() == '(') {
            pos++
            val inner = expression() ?: return null
            when {
                peek() == ')' -> pos++
                pos != text.length -> return null
            }
            return inner
        }
        val start = pos
        while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
        return text.substring(start, pos).toBigDecimalOrNull()
    }
}

private fun formatResult(value: BigDecimal): String {
    val stripped = value.stripTrailingZeros()
    return if (stripped.scale() <= 0) {
        stripped.toPlainString()
    } else {
        value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }
}
