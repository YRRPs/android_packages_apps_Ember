package dev.yimura.ember.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorTest {
    @Test
    fun `adds and multiplies with precedence`() = assertEquals("14", Calculator.evaluate("2+3*4"))

    @Test
    fun `parentheses override precedence`() = assertEquals("20", Calculator.evaluate("(2+3)*4"))

    @Test
    fun `power is right associative`() = assertEquals("512", Calculator.evaluate("2^3^2"))

    @Test
    fun `unary minus works at the start and after an operator`() {
        assertEquals("-3", Calculator.evaluate("-1-2"))
        assertEquals("3", Calculator.evaluate("1--2"))
    }

    @Test
    fun `decimals trim trailing zeros`() = assertEquals("0.3", Calculator.evaluate("0.1+0.2"))

    @Test
    fun `typographic operators and a trailing equals sign are accepted`() = assertEquals("6", Calculator.evaluate("12 ÷ 2 ="))

    @Test
    fun `a bare number is not an expression`() = assertNull(Calculator.evaluate("42"))

    @Test
    fun `plain words are not an expression`() = assertNull(Calculator.evaluate("signal-desktop"))

    @Test
    fun `division by zero is not a result`() = assertNull(Calculator.evaluate("1/0"))

    @Test
    fun `unbalanced parentheses are rejected`() = assertNull(Calculator.evaluate("(1+2"))

    @Test
    fun `a dangling operator is rejected`() = assertNull(Calculator.evaluate("1+"))
}
