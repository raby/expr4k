package com.digitalbluebird.expr4k

/**
 * Base type for every error expr4k raises, each carrying the source [pos] it refers to.
 *
 * Sealed, so a caller can catch [Expr4kException] to handle any failure — lexing, parsing, type
 * checking or evaluation — uniformly, or catch a specific subtype ([LexException], [ParseException],
 * [TypeException], [EvalException]) when they need to tell them apart.
 *
 * [message] is the [reason] followed by the position ("… at 1:8"); [describe] renders it against the
 * source with the offending line and a caret.
 */
public sealed class Expr4kException(
    /** What went wrong, without the position, e.g. "Undefined variable 'age'". */
    public val reason: String,
    public val pos: Pos,
) : Exception("$reason at $pos")

/**
 * Render this error against the [source] it came from: the reason and position, then the offending
 * line with a caret under the column, in the style of a compiler error.
 *
 * ```
 * error: argument 2 of 'max' must be a number but got string at 1:8
 *   |
 * 1 | max(1, 'two')
 *   |        ^
 * ```
 *
 * Tabs before the column are kept in the caret line, so the caret still lines up. Pass the same
 * source that was compiled; with any other string the snippet will point at the wrong text.
 */
public fun Expr4kException.describe(source: String): String {
    val lines = source.split('\n')
    val text = lines.getOrElse(pos.line - 1) { "" }.removeSuffix("\r")
    val gutter = pos.line.toString()
    val pad = " ".repeat(gutter.length)
    val beforeCaret = text.take(pos.col - 1).map { if (it == '\t') '\t' else ' ' }.joinToString("")
    return buildString {
        append("error: ").append(message).append('\n')
        append(pad).append(" |\n")
        append(gutter).append(" | ").append(text).append('\n')
        append(pad).append(" | ").append(beforeCaret).append('^')
    }
}
