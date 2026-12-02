package com.digitalbluebird.expr4k

import kotlin.math.abs
import kotlin.math.floor

/**
 * One built-in function: its name, how many arguments it takes, which [Type]s those arguments may
 * have (every argument shares the same set), what it returns, and its implementation.
 *
 * The [impl] receives arguments already checked against [accepts], so it can cast without guarding.
 */
internal class Builtin(
    val name: String,
    val arity: IntRange,
    val accepts: Set<Type>,
    val returns: Type,
    /** The argument list in words for error messages, e.g. "two or more numbers". */
    private val takes: String,
    /** One argument in words, with its article, e.g. "a number" or "a string or a list". */
    private val each: String,
    val impl: (List<Any?>) -> Any?,
) {
    /** Whether a runtime [value] is one of the types this function accepts. */
    fun acceptsValue(value: Any?): Boolean = when (value) {
        is Double -> Type.NUMBER in accepts
        is String -> Type.STRING in accepts
        is List<*> -> Type.LIST in accepts
        else -> false // null, booleans and objects are accepted by no built-in
    }

    fun arityError(got: Int): String =
        "'$name' expects $takes but got $got argument${if (got == 1) "" else "s"}"

    fun argumentError(index: Int, got: String): String =
        "argument ${index + 1} of '$name' must be $each but got $got"
}

/**
 * The fixed set of built-in functions a [Call] can name. Deliberately small and pure: every one is
 * total over the types it accepts, has no side effects and touches nothing outside its arguments.
 */
internal object Builtins {
    private val all: Map<String, Builtin> = listOf(
        numbers("min") { args -> args.minOf { it as Double } },
        numbers("max") { args -> args.maxOf { it as Double } },
        Builtin("abs", 1..1, setOf(Type.NUMBER), Type.NUMBER, "one number", "a number") { args ->
            abs(args[0] as Double)
        },
        Builtin("round", 1..1, setOf(Type.NUMBER), Type.NUMBER, "one number", "a number") { args ->
            roundHalfAwayFromZero(args[0] as Double)
        },
        Builtin(
            "len", 1..1, setOf(Type.STRING, Type.LIST), Type.NUMBER,
            "one string or list", "a string or a list",
        ) { args ->
            when (val v = args[0]) {
                is String -> v.length.toDouble()
                else -> (v as List<*>).size.toDouble()
            }
        },
        Builtin("lower", 1..1, setOf(Type.STRING), Type.STRING, "one string", "a string") { args ->
            (args[0] as String).lowercase()
        },
        Builtin("upper", 1..1, setOf(Type.STRING), Type.STRING, "one string", "a string") { args ->
            (args[0] as String).uppercase()
        },
    ).associateBy { it.name }

    /** The built-in called [name], or `null` if there is none. */
    operator fun get(name: String): Builtin? = all[name]

    /** The error for a call to a function that does not exist, listing the ones that do. */
    fun unknown(name: String): String =
        "Unknown function '$name'; the built-ins are ${all.keys.sorted().joinToString(", ")}"

    private fun numbers(name: String, impl: (List<Any?>) -> Any?): Builtin =
        Builtin(name, 2..Int.MAX_VALUE, setOf(Type.NUMBER), Type.NUMBER, "two or more numbers", "a number", impl)

    /** Round to the nearest whole number, halves away from zero: 2.5 → 3, -2.5 → -3 (not banker's rounding). */
    private fun roundHalfAwayFromZero(x: Double): Double {
        if (x.isNaN() || x.isInfinite()) return x
        val magnitude = abs(x)
        val down = floor(magnitude)
        val rounded = if (magnitude - down >= 0.5) down + 1 else down
        // never -0.0: it prints oddly and, boxed, is not equal to 0.0
        return if (x < 0 && rounded != 0.0) -rounded else rounded
    }
}
