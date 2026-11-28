# COL

COL is a small language that exists only in this project — a playground for
experimenting with language and compiler ideas. It is an imperative, statically
typed language with functional elements, inspired by BASIC, C, Go, and Rust.

Its guiding style is *words over symbols*: `and` instead of `&&`, `div` and `mod`
for integer division, and `if c then a else b` instead of `c ? a : b`. The
familiar arithmetic, relational, and bitwise operators stay symbolic. The LLVM
backend is the primary target for COL.

## Example

Recursion is one of COL's two loop mechanisms (the other is the `while` loop).
Because deep recursion must not grow the stack, COL provides `become`, which turns
a tail call into a guaranteed constant-stack call at every optimization level. The
program below computes factorials with both plain and tail recursion:

```
// Plain recursion
fun fac(n as i64) -> i64 :=
    if n <= 1 then 1 else n * fac(n - 1)

// Tail-recursion, made a language guarantee with become
fun fac_iter(n as i64) -> i64 :=
    become fac_iter(n, 1)

fun fac_iter(n as i64, result as i64) -> i64 :=
    if n <= 1 then result else become fac_iter(n - 1, n * result)

// Main
call println(fac(5))
call println(fac_iter(5))
```

## Language summary

- **Types** — `i32`, `i64`, `i128`, `f32`, `f64`, `bool`, `string`, and function types
  written `(i64, i64) -> i64`. Conversions are explicit except for lossless
  widening.
- **Opaque types** — `type Meters as f64` declares a distinct type over an
  existing one, so passing `Feet` where `Meters` is expected is a compile error.
  `Meters(x)` and `f64(m)` convert explicitly and cost nothing at runtime.
- **Functions** — `fun name(p as type, ...) -> rettype := expr` defines an
  expression function (the body is a single expression). Functions are
  first-class and may be overloaded by arity and parameter types.
- **Anonymous functions** — the same `fun` expression without a name, as in
  `fun(a as i64) := a + 1`, is a function value. The return type may be omitted
  and is then inferred from the body. Anonymous functions are not closures: the
  body sees only its own parameters and the global functions.
- **Values** — `val name [as type] := expr` declares an immutable value. COL has
  no mutable variables.
- **Constants** — `const NAME [as type] := expr` declares a constant, computed at
  compile time from literals, other constants, operators, casts, opaque type
  conversions and if-expressions. Unlike a value, a constant can be used inside functions.
- **Control flow** — `while cond do ... end` loops, and `if cond then a else b`
  as an expression.
- **Tail calls** — prefix a tail call with `become` to guarantee constant-stack
  recursion.
- **Strings** — double-quoted literals with the escapes `\n`, `\t`, `\r`, `\\`,
  `\"` and `\u{1F600}`. Text is UTF-8 and handled as bytes: `len` counts bytes, so
  `len("höstlöv")` is 9, and `substr` and `indexof` work on byte offsets. Strings
  are immutable — every operation returns a new one — and never null, so "nothing"
  is the empty string. `+` concatenates, `==` and `!=` compare content; `<` and `>`
  are deliberately not defined for strings. Memory is reclaimed automatically.
- **Built-ins** — casts (`i32`, `i64`, `i128`, `f32`, `f64`), math (`abs`, `sqrt`, `pow`,
  `sin`, `log`, ...), strings (`len`, `substr`, `indexof`, `strip`, `repeat`,
  `replace`, `string`), input (`readln`, `eof`), time (`millis()`, `sleep(ms)`),
  random numbers (`rnd()`, `randomize(seed)`), and `println(x)`. `println` and
  `string` take every numeric type, so an `i128` result prints in full:
  `println(170141183460469231731687303715884105727i128)`.
- **Parsing numbers** — `i64(s)` and `f64(s)` parse a string, ignoring whitespace
  around the number. Text that is not one number gives 0, so `i64("42abc")` is 0.
- **Random numbers** — `rnd()` returns an `f64` that is at least 0.0 and less
  than 1.0. `randomize(seed)` makes a run repeatable: the same seed gives the
  same numbers on every platform. `randomize` returns the seed, and `sleep`
  returns the milliseconds it actually slept, so that a function can call them.
  See `dice.col` and `countdown.col` in the examples.

## Opaque types

Two parameters of the same type are easy to swap at a call site. An opaque type
gives each meaning its own type, so the compiler catches the swap:

```
type Meters as f64
type Feet as f64

fun ascend(from as Meters, by as Feet) -> Meters := from + Meters(f64(by) * 0.3048)

val base := Meters(100.0)
val climb := Feet(50.0)

call println(string(ascend(base, climb)))    // prints 115.240000
call println(string(ascend(climb, base)))    // compile error: found no match for function call
call println(string(base - Meters(20.0)))    // same-type arithmetic needs no conversion
```

Two values of the same opaque type can be compared, added and subtracted, as far
as the underlying type allows. Everything else needs an explicit conversion. See
`units.col` in the examples for a complete program, and `bigint.col` for
integers of any size built on `type BigInt as string`.

## File extension and runtime

COL source files use the `.col` extension. COL executables require the COL
standard library, `libjcccol.a`, which is distributed together with JCC.
