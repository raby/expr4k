package com.digitalbluebird.expr4k

/**
 * Print this tree back as expr4k source, with only the parentheses that precedence and
 * associativity need: `a - (b - c)` keeps its parentheses, `(a - b) - c` prints as `a - b - c`.
 *
 * Parsing the result gives back the same tree, apart from source positions; the round-trip tests
 * check this over thousands of generated trees. Strings print single-quoted with escapes, and numbers
 * as plain decimals (the language has no exponent syntax). A tree built by hand can hold a value the
 * parser never produces: a negative number literal prints as a parenthesised negation, `(-1.5)`,
 * which parses back as a [Unary]; a NaN or infinite literal has no source form and throws
 * [IllegalArgumentException].
 */
public fun Node.toSource(): String = Printer.print(this, LOOSEST)

private const val LOOSEST = 0
private const val TERNARY = 1
private const val UNARY = 8
private const val POSTFIX = 9

private object Printer {
    fun print(node: Node, context: Int): String = when (node) {
        is NumberLit -> number(node.value)
        is StringLit -> string(node.value)
        is BoolLit -> node.value.toString()
        is NullLit -> "null"
        is Identifier -> node.name
        is ListLit -> node.elements.joinToString(", ", "[", "]") { print(it, LOOSEST) }
        is Call -> node.args.joinToString(", ", "${node.name}(", ")") { print(it, LOOSEST) }
        is Member -> "${print(node.target, POSTFIX)}.${node.name}"
        is Unary -> wrap(UNARY, context) {
            (if (node.op == UnaryOp.NOT) "!" else "-") + print(node.operand, UNARY)
        }
        is Binary -> {
            val level = precedence(node.op)
            // left-associative: the left operand may sit at the same level, the right may not
            wrap(level, context) {
                "${print(node.left, level)} ${node.op.symbol} ${print(node.right, level + 1)}"
            }
        }
        // the condition is parsed one level tighter than a ternary; the branches are full expressions
        is Ternary -> wrap(TERNARY, context) {
            "${print(node.condition, TERNARY + 1)} ? ${print(node.ifTrue, LOOSEST)} : ${print(node.ifFalse, LOOSEST)}"
        }
    }

    private inline fun wrap(level: Int, context: Int, body: () -> String): String =
        if (level < context) "(${body()})" else body()

    /** Binding strength of each operator, matching the levels in [Parser]: higher binds tighter. */
    private fun precedence(op: BinaryOp): Int = when (op) {
        BinaryOp.OR -> 2
        BinaryOp.AND -> 3
        BinaryOp.EQ, BinaryOp.NEQ -> 4
        BinaryOp.LT, BinaryOp.LTE, BinaryOp.GT, BinaryOp.GTE, BinaryOp.IN -> 5
        BinaryOp.ADD, BinaryOp.SUB -> 6
        BinaryOp.MUL, BinaryOp.DIV, BinaryOp.MOD -> 7
    }

    private fun string(value: String): String = buildString {
        append('\'')
        for (c in value) {
            when (c) {
                '\\' -> append("\\\\")
                '\'' -> append("\\'")
                '\n' -> append("\\n")
                '\t' -> append("\\t")
                '\r' -> append("\\r")
                else -> append(c)
            }
        }
        append('\'')
    }

    private fun number(value: Double): String {
        require(!value.isNaN() && !value.isInfinite()) { "$value has no expr4k source form" }
        if (value < 0) return "(-${plainDecimal(-value)})"
        return plainDecimal(value)
    }

    /**
     * Format a non-negative finite double without exponent notation, which both the JVM ("1.0E-4")
     * and JavaScript ("1e-7", "1e+21") use for very small or large values but the lexer cannot read.
     */
    private fun plainDecimal(value: Double): String {
        val text = value.toString()
        val e = text.indexOfFirst { it == 'e' || it == 'E' }
        if (e < 0) return text
        val mantissa = text.substring(0, e)
        val exponent = text.substring(e + 1).removePrefix("+").toInt()
        val point = mantissa.indexOf('.').let { if (it < 0) mantissa.length else it }
        val digits = mantissa.replace(".", "")
        val newPoint = point + exponent
        val plain = when {
            newPoint <= 0 -> "0." + "0".repeat(-newPoint) + digits
            newPoint >= digits.length -> digits + "0".repeat(newPoint - digits.length)
            else -> digits.substring(0, newPoint) + "." + digits.substring(newPoint)
        }
        return plain
    }
}
