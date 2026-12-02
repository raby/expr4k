# Changelog

All notable changes to expr4k are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project aims to follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.2.0] - 2026-12-02

### Added

- Function calls, with seven type-checked built-ins: `min` and `max` (two or more numbers), `abs`,
  `round` (halves away from zero), `len` (a string or a list), `lower` and `upper`. The type checker
  rejects an unknown function, the wrong number of arguments or an argument of the wrong type at
  compile time, pointing at the argument; the evaluator checks the same at runtime. There are no
  user-defined functions, so a call still cannot run arbitrary code.
- `Expr4kException.describe(source)` renders an error with the offending line and a caret under the
  column. The CLI and REPL now print errors this way. `Expr4kException.reason` is the message without
  its position.
- `Node.toSource()` prints a tree back as source with only the parentheses it needs. A property test
  checks that parsing the printed text gives back the same tree, over 5,000 generated trees.

### Changed

- **Breaking for exhaustive `when`s over `Node`:** the sealed `Node` hierarchy gains `Call`. Code
  that switches over every node type needs a `Call` branch.
- A name followed by `(` is now a call, so `x (1)` is a call to `x` (an unknown function) rather
  than a parse error, and calling anything but a bare name (`user.max(1)`) is a parse error with its
  own message.

## [0.1.0] - 2026-09-19

### Added

- Hand-written lexer with source positions and clear tokenisation errors.
- Precedence-climbing recursive-descent parser producing a sealed `Node` AST, with a recursion-depth
  cap so untrusted input cannot overflow the stack.
- Static type checker with gradual typing (an optional variable schema; unknown names are `ANY`).
- Tree-walking evaluator: short-circuiting `&&` / `||`, lazy `?:`, list membership, member access,
  and context-number coercion to the single `Double` number type.
- Public `Expr.compile(...)` facade with `eval` / `evalBoolean` / `evalNumber` / `evalString`.
- Unified, sealed `Expr4kException` hierarchy; every failure carries its source position.
- A REPL and one-shot CLI.
- Kotlin Multiplatform: the same library compiles to the JVM and to JavaScript (a ~64KB browser
  bundle with a JSON-in / JSON-out `evaluate` entry point).
- GitHub Actions CI (build + test), and a JMH microbenchmark (in the `:benchmark` module).
- Maven Central (Central Portal) publishing configuration — see [PUBLISHING.md](PUBLISHING.md).

[Unreleased]: https://github.com/raby/expr4k/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/raby/expr4k/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/raby/expr4k/releases/tag/v0.1.0
