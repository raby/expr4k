package com.digitalbluebird.expr4k

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test
import kotlin.test.assertFailsWith

class DescribeTest {

    private fun rendered(source: String, schema: Map<String, Type> = emptyMap()): String =
        assertFailsWith<Expr4kException> { Expr.compile(source, schema).eval() }.describe(source)

    @Test
    fun `shows the reason, the line and a caret under the column`() {
        assertThat(rendered("max(1, 'two')")).isEqualTo(
            """
            error: argument 2 of 'max' must be a number but got string at 1:8
              |
            1 | max(1, 'two')
              |        ^
            """.trimIndent(),
        )
    }

    @Test
    fun `points at the right line of a multi-line source, widening the gutter`() {
        val source = (1..9).joinToString("") { "a$it &&\n" } + "1 +"
        assertThat(rendered(source)).isEqualTo(
            """
            error: Unexpected end of input at 10:4
               |
            10 | 1 +
               |    ^
            """.trimIndent(),
        )
    }

    @Test
    fun `keeps tabs before the caret so it still lines up`() {
        assertThat(rendered("\t\tmissing")).isEqualTo(
            "error: Undefined variable 'missing' at 1:3\n  |\n1 | \t\tmissing\n  | \t\t^",
        )
    }

    @Test
    fun `works for lexing errors and ignores a Windows line ending`() {
        assertThat(rendered("1 +\r\n2 @ 3")).isEqualTo(
            "error: Unexpected character '@' at 2:3\n  |\n2 | 2 @ 3\n  |   ^",
        )
    }

    @Test
    fun `reason is the message without its position`() {
        val e = assertFailsWith<Expr4kException> { Expr.compile("missing").eval() }
        assertThat(e.reason).isEqualTo("Undefined variable 'missing'")
        assertThat(e.message).isEqualTo("Undefined variable 'missing' at 1:1")
    }
}
