package com.digitalbluebird.expr4k

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFailsWith

class PrinterTest {

    private fun parse(source: String): Node = Parser(Lexer(source).tokenize()).parse()

    private fun reprint(source: String): String = parse(source).toSource()

    @Test
    fun `prints only the parentheses precedence and associativity need`() {
        assertThat(reprint("(a - b) - c")).isEqualTo("a - b - c")
        assertThat(reprint("a - (b - c)")).isEqualTo("a - (b - c)")
        assertThat(reprint("(a * b) + c")).isEqualTo("a * b + c")
        assertThat(reprint("a * (b + c)")).isEqualTo("a * (b + c)")
        assertThat(reprint("!(a && b) || c")).isEqualTo("!(a && b) || c")
        assertThat(reprint("-(-x)")).isEqualTo("--x")
        assertThat(reprint("(a ? b : c) ? d : e")).isEqualTo("(a ? b : c) ? d : e")
        assertThat(reprint("a ? b : (c ? d : e)")).isEqualTo("a ? b : c ? d : e")
        assertThat(reprint("(a + b).c")).isEqualTo("(a + b).c")
    }

    @Test
    fun `prints literals, lists, members and calls`() {
        assertThat(reprint("[1, 'a', true, null]")).isEqualTo("[1.0, 'a', true, null]")
        assertThat(reprint("max(len(user.name), 3)")).isEqualTo("max(len(user.name), 3.0)")
        assertThat(reprint("f()")).isEqualTo("f()")
    }

    @Test
    fun `escapes strings and avoids exponent notation`() {
        assertThat(reprint("\"it's \\\\ a\\n\\\"test\\\"\"")).isEqualTo("'it\\'s \\\\ a\\n\"test\"'")
        assertThat(NumberLit(0.0001, POS).toSource()).isEqualTo("0.00010")
        assertThat(NumberLit(1.5e10, POS).toSource()).isEqualTo("15000000000")
        assertThat(parse(NumberLit(1.0e-7, POS).toSource())).isEqualTo(NumberLit(1.0e-7, Pos(1, 1, 0)))
    }

    @Test
    fun `a hand-built negative literal prints as a negation, and NaN has no source form`() {
        assertThat(NumberLit(-1.5, POS).toSource()).isEqualTo("(-1.5)")
        assertFailsWith<IllegalArgumentException> { NumberLit(Double.NaN, POS).toSource() }
    }

    /**
     * The round-trip property: for any tree the parser could produce, printing it and parsing the
     * text gives the same tree back (positions aside), and printing is stable from then on. Trees are
     * generated from a fixed seed, so a failure is reproducible; the message carries the printed source.
     */
    @Test
    fun `parse after print gives back the same tree, for thousands of generated trees`() {
        val random = Random(20261201)
        repeat(5_000) {
            val tree = TreeGen(random).node(depth = 5)
            val printed = tree.toSource()
            val reparsed = parse(printed)
            assertThat(withoutPositions(reparsed), name = printed).isEqualTo(withoutPositions(tree))
            assertThat(reparsed.toSource(), name = printed).isEqualTo(printed)
        }
    }

    /** Random trees shaped like the parser's output: non-negative finite literals, non-keyword names. */
    private class TreeGen(private val random: Random) {
        private val names = listOf("a", "b", "x", "total", "user", "_n1")
        private val strings = listOf("", "uk", "it's", "a\\b", "say \"hi\"", "tab\there", "line\nbreak", "ü😀")
        private val numbers = listOf(0.0, 1.0, 2.5, 42.0, 0.1, 1.0e-5, 1.0e16, 123.456)

        fun node(depth: Int): Node = if (depth == 0 || random.nextInt(4) == 0) leaf() else when (random.nextInt(7)) {
            0 -> Unary(UnaryOp.entries.random(random), node(depth - 1), POS)
            1, 2 -> Binary(BinaryOp.entries.random(random), node(depth - 1), node(depth - 1), POS)
            3 -> Ternary(node(depth - 1), node(depth - 1), node(depth - 1), POS)
            4 -> Member(node(depth - 1), names.random(random), POS)
            5 -> Call(names.random(random), List(random.nextInt(4)) { node(depth - 1) }, POS)
            else -> ListLit(List(random.nextInt(4)) { node(depth - 1) }, POS)
        }

        private fun leaf(): Node = when (random.nextInt(6)) {
            0 -> NumberLit(numbers.random(random), POS)
            1 -> StringLit(strings.random(random), POS)
            2 -> BoolLit(random.nextBoolean(), POS)
            3 -> NullLit(POS)
            else -> Identifier(names.random(random), POS)
        }
    }

    private companion object {
        val POS = Pos(0, 0, 0)

        /** The same tree with every position zeroed, so trees compare by shape and values alone. */
        fun withoutPositions(node: Node): Node = when (node) {
            is NumberLit -> node.copy(pos = POS)
            is StringLit -> node.copy(pos = POS)
            is BoolLit -> node.copy(pos = POS)
            is NullLit -> node.copy(pos = POS)
            is Identifier -> node.copy(pos = POS)
            is ListLit -> ListLit(node.elements.map(::withoutPositions), POS)
            is Call -> Call(node.name, node.args.map(::withoutPositions), POS)
            is Member -> Member(withoutPositions(node.target), node.name, POS)
            is Unary -> Unary(node.op, withoutPositions(node.operand), POS)
            is Binary -> Binary(node.op, withoutPositions(node.left), withoutPositions(node.right), POS)
            is Ternary -> Ternary(
                withoutPositions(node.condition),
                withoutPositions(node.ifTrue),
                withoutPositions(node.ifFalse),
                POS,
            )
        }
    }
}
