package dev.yimura.ember.search

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.pow

/**
 * Evaluates a typed arithmetic expression for the search panel.
 *
 * Supports `+ - * / ^`, parentheses, unary minus and decimals. Returns null for
 * anything that is not a complete, finite expression, so ordinary search text
 * never turns into a calculator row.
 */
object Calculator {
    private const val SIGNIFICANT_DIGITS = 12
    private const val OPERATORS = "+-*/^×÷"

    fun evaluate(input: String): String? {
        val text = input.trim().removeSuffix("=").trim()
        if (text.none { it in OPERATORS }) return null
        val value = Parser(text).parse() ?: return null
        return format(value)
    }

    private fun format(value: Double): String? {
        if (!value.isFinite()) return null
        return BigDecimal(value).round(MathContext(SIGNIFICANT_DIGITS)).stripTrailingZeros().toPlainString()
    }

    /** Recursive-descent parser; every method returns null on malformed input. */
    private class Parser(source: String) {
        private val text = source.replace('×', '*').replace('÷', '/').filterNot(Char::isWhitespace)
        private var pos = 0

        fun parse(): Double? {
            val value = expression() ?: return null
            return value.takeIf { pos == text.length }
        }

        private fun expression(): Double? {
            var left = term() ?: return null
            while (peek() == '+' || peek() == '-') {
                val op = text[pos++]
                val right = term() ?: return null
                left = if (op == '+') left + right else left - right
            }
            return left
        }

        private fun term(): Double? {
            var left = power() ?: return null
            while (peek() == '*' || peek() == '/') {
                val op = text[pos++]
                val right = power() ?: return null
                left = if (op == '*') left * right else left / right
            }
            return left
        }

        private fun power(): Double? {
            val base = unary() ?: return null
            if (peek() != '^') return base
            pos++
            val exponent = power() ?: return null
            return base.pow(exponent)
        }

        private fun unary(): Double? {
            if (peek() != '-') return primary()
            pos++
            return unary()?.unaryMinus()
        }

        private fun primary(): Double? {
            if (peek() != '(') return number()
            pos++
            val inner = expression() ?: return null
            if (peek() != ')') return null
            pos++
            return inner
        }

        private fun number(): Double? {
            val start = pos
            while (pos < text.length && (text[pos].isDigit() || text[pos] == '.')) pos++
            return text.substring(start, pos).toDoubleOrNull()
        }

        private fun peek(): Char? = text.getOrNull(pos)
    }
}
