# COL language

COL is a toy language that exists only in this repo — it has no internet presence, so nothing about it can be assumed from outside knowledge. It is mostly a playground for humans. The source of truth for syntax is the grammar `jcc-col/src/main/antlr4/se/dykstrom/jcc/col/compiler/Col.g4`; for built-in functions it is `ColSymbols.java`. This file records the semantics neither of those can express.

COL is an imperative, statically typed language with functional elements, inspired by BASIC, C, Go, and others. Its guiding style is *words over symbols*: `and` instead of `&&`, `div`/`mod` for integer division, `if c then a else b` instead of `c ? a : b`. Exceptions are the familiar arithmetic, relational, and bitwise operators, which stay symbolic.

## Program structure

A program is a sequence of top-level statements. There are six; nothing else is implemented (no mutable variables, no structs). Strings are fully supported — literals, concatenation, equality, `println`, string-typed `val`s, and parameters and return values (see Types):

- `call f(args)` — call a function as a statement, discarding its return value. Top-level `call` statements run in order; they are the program's "main".
- `fun name(p as type, ...) -> rettype := expr` — define an expression function. The body is a single expression; there are no statement bodies. Functions may be defined before or after their uses. Overloading by arity and parameter types is allowed.
- `type Name as T` — define an opaque type, a distinct type over an existing one (see Opaque types under Types).
- `const NAME [as type] := expr` — declare a constant, evaluated at compile time and visible everywhere (see below).
- `val name [as type] := expr` — declare an immutable value (see below).
- `while cond do <statements> end` — loop while `cond` (which must be `bool` — no integer truthiness) holds (see below).

### While

`while cond do ... end` repeats its body while the boolean condition holds. The body grammar accepts any statement, but semantically only `call`, nested `while`, and `val` are allowed — `fun`/`type`/`const` in a body are errors. A while body is its own scope: a `val` declared inside the loop is invisible after it and may not shadow a name visible from the enclosing scope. Because COL has no mutable variables, a loop's condition can only change between iterations through a side-effecting call (notably `millis()`); a condition built only from `val`s or literals yields a loop that either never runs or never terminates. See `while.col`.

The check is the allowed list in `WhileSemanticsParser.bodyStatement`. Keep `fun`, `type` and `const` off it. Their work happens in pass 1 or pass 2, which visit only top-level statements, and `ColSemanticsParser` passes a statement with no pass-3 component through unchanged. On the list, a `type` in a body would compile without error and define nothing.

### Consts

`const LENGTH := Meters(7.3) + Meters(2.2)` declares a constant. The compiler evaluates the initializer during semantic analysis, at every `-O` level. Unlike a val, a const is visible in every `fun` body and in every top-level statement, wherever in the file it is declared. See `constants.col`.

- **Where.** A const is allowed only at the top level. A const in a `while` body reports *statement not allowed in while body*.
- **Types.** `i32`, `i64`, `i128`, `f32`, `f64`, `bool`, `string`, and opaque types over those. A function-typed const is rejected. A declared type works as for a val: the initializer must match it or widen implicitly.
- **Constant expressions.** An initializer can use literals, parentheses, every operator, the casts `i32`/`i64`/`i128`/`f32`/`f64`, opaque conversions in both directions (`Meters(x)`, `f64(m)`), if-expressions, and consts declared above it. Anything else is *defined with non-constant expression*, including user functions, `string(x)`, the parsing overloads `i64(s)` and `f64(s)`, math built-ins, `millis()` and vals.
- **Order.** Consts are parsed in pass 2 of `ColSemanticsParser`, after pass 1 and before pass 3. A const declared below its initializer's reference reports *undefined variable*, so cycles cannot occur. A val is defined in pass 3, so a val is undefined in a const initializer.
- **If-expressions.** Both branches must be constant, but only the branch the condition selects is evaluated. So `if B == 0 then 0 else A div B` compiles when `B` is 0.
- **Values.** The shared `ConstantEvaluator` (`jcc-base`, `se.dykstrom.jcc.common.evaluation`) gives the value the same expression has at runtime. `ColConstantEvaluator.create()` configures it for COL: comparisons give a `bool`, the `BF_*` casts written as calls are constant, and an opaque conversion is the identity. `i32` wraps at 32 bits, `i64` at 64 bits and `i128` at 128 bits. `f32` arithmetic is done in single precision. IEEE 754 applies, so `inf` and NaN are valid values. Integer `div` or `mod` by zero, `MIN div -1`, and a NaN or out-of-range float-to-integer cast are compile errors, because their runtime result is undefined.
- **Names.** A const must not share its name with another const, a val, or a function. A type name counts, because `type` defines a conversion function of that name. A function parameter can shadow a const.
- **Binding.** Only `:=` is accepted. `const X = 1` parses, and is rejected in `ConstSemanticsParser` with the same hint a val gets, using `ConstDeclarationStatement.usesEquals`. An unused const gets the unused-variable warning.

Code generation reuses the shared `ConstDeclarationStatement` and `ConstDeclarationCodeGenerator`. Each const becomes an LLVM `private constant` global. A numeric or `bool` reference loads from the global. A string reference, opaque or not, uses the global's address (`IdentDerefCodeGenerator`). At `-O1` the optimizer replaces a reference to an integer, float or string const with its value. A reference to an opaque or `bool` const stays a load, and LLVM folds the load (ADR 0018, `code-generation.md`).

### Vals

`val limit as i64 := 10_000` declares an immutable top-level value; `val phi := 1.618` infers the type from the initializer. The initializer is required (its absence is a semantic, not syntactic, error) and is evaluated at runtime, in source order with the other top-level statements — so a val may be initialized from a function call (`val start := millis()`), and since functions are hoisted, the called function may be defined later in the file. A val must be declared above any top-level statement that references it, and vals are *not* visible inside `fun` bodies. Use a `const` for a value a function needs. Duplicate val names and vals sharing a name with any function are errors; function parameters may shadow vals. With a declared type, the initializer must match it exactly or widen implicitly (`i32` → `i64`, `f32` → `f64`); there is no implicit int→float conversion. Function-typed vals are supported: `val f as (i64) -> i64 := inc` uses the declared type to pick among overloads of `inc` (untyped form requires exactly one overload), and `f` is then callable like any function. See `values.col`.

Comments are `//` to end of line. Identifiers start with a letter, followed by letters, digits, or underscores.

COL has two ways to loop: the `while` loop and recursion. Deep recursion should use `become` (see Tail calls below) to guarantee constant-stack tail calls at every optimization level; without it, deep recursion relies on Clang's optimizer and overflows the stack at the default `-O0` (see `fac.col`, `fib.col`). Recursion is still the only way to carry a changing value across iterations, since there are no mutable variables.

## Types

`i32`, `i64`, `i128`, `f32`, `f64`, `bool`, `string`, function types written `(i64, i64) -> i64`, and opaque types declared with `type` (see Opaque types below). Integer literals default to `i64`, float literals to `f64`.

`i128` has the operators, casts and `abs`/`min`/`max` that `i32` has. `println` and `string` take an `i128` too. The other string built-ins and `millis` still take and return `i64`. Clang lowers `div` and `mod` on `i128` to calls to `__divti3` and `__modti3`, which it links without an extra flag.

Literals: decimal with optional `_` separators (`10_000`), binary `0b0010`, hex `0xfe` (digits in either case: `0xfe` ≡ `0xFE`), floats `0.99`, `1.5`, `1e9` (exponent marker `e` or `E`), booleans `true`/`false`. A decimal point must have digits on both sides: `.99` and `17.` are rejected — the compiler reports *a decimal point must have digits on both sides* — write `0.99` and `17.0`.

Decimal literals take an optional Rust-style type suffix naming one of the scalar numeric types: `17i32`, `17i64`, `17i128`, `1.5f32`, `1E9f64`, `10_000i32`. A float suffix on an integer-shaped literal is allowed (`17f32` ≡ `17.0f32`); the reverse is a syntax error (`1.5i32`). Hex and binary literals take no suffix (`0x17i32` and `0b101i64` are syntax errors; note `f` is a hex digit, so `0x17f32` is just a hex number), so they are always `i64` and there is no hex or binary `i128` literal. A literal that does not fit its type reports *integer out of range*, whatever its base: `0xffff_ffff_ffff_ffff` is out of range, because a hex literal is a value and not a bit pattern. An `i128` value needs the suffix, since an unsuffixed literal is an `i64`. A value outside the suffixed type's range is a compile-time error (`5000000000i32`, `3.5E39f32`); boundary values like `-2147483648i32` are accepted. A suffixed literal behaves like any other expression of that type — implicit widening still applies (`17i32 + 1` is `i64`), and mixed int/float arithmetic still errors.

**Strings.** A string literal is delimited by double quotes and may not span a line: `"hello"`. The escapes are the C-style `\n`, `\t`, `\r`, `\\`, `\"` plus the Rust-style codepoint escape `\u{1F600}`, which the front end decodes to the codepoint itself. There is deliberately no `\0`: COL strings are NUL-terminated, so `\u{0}` — the only way to write one — is a compile error, as are an unknown escape, a malformed `\u{...}`, a codepoint that is not a unicode scalar value (above `0x10FFFF`, or a surrogate), and an unterminated literal. Source files are read as UTF-8 (`Antlr4Utils`), so non-ASCII text inside a literal passes through unchanged; identifiers stay ASCII.

`+` on two strings concatenates them (`col_concat_str_str` in libjcccol), and `==`/`!=` compare them by content (`strcmp`). The ordering operators `<`, `>`, `<=`, `>=` reject strings — *cannot order strings: only == and != are defined for strings* — ordering is deliberately not in v1 (`ColOperandTypeRules.NOT_STRINGS`, composed into the ordering operators ahead of the numeric rule). No implicit conversion involves `string` in either direction, and the numeric cast built-ins `i32`/`i128`/`f32` have no overload taking one. `i64(s)` and `f64(s)` take a string, but they parse it at runtime (see Built-in functions). Strings are never null, so there is no null literal.

Every string operation is byte-oriented; there are no codepoint semantics anywhere in the language. `len` counts bytes and `substr`/`indexof` take byte offsets, so `len("höstlöv")` is 9 rather than 7 and `len("\u{1F600}")` is 4. The terminal does the decoding.

Strings are never null, so a function with nothing to return returns the empty string, and `indexof` reports "not found" as `-1` rather than as a null. `substr` clamps instead of failing: a negative start, or a start at or past the end, yields `""`; a non-positive length yields `""`; a length running past the end is truncated. The clamping is what makes `substr(s, indexof(s, needle), n)` yield `""` when the needle is absent, rather than the first `n` bytes.

Strings are COL's only heap type, and they are garbage collected: COL wires the same `RuntimeGcCodeGenerator` BASIC does, so a concatenation is registered with the collector and rooted, and `-print-gc`/`-initial-gc-threshold` work as they do for BASIC (see `docs/GarbageCollection.md` and `code-generation.md`). Nothing in the language exposes this — there is no free and no scope rule. Concatenation allocates, with one exception: at `-O1` two string literals inside a statement the AST optimizer descends into are folded to a single literal (see `code-generation.md`).

Immutability is a permanent design choice, not a consequence of COL currently lacking mutable variables: every operation returns a new string, and no in-place mutation is planned. That is what lets a pointer be shared freely between rooted slots, and what keeps a string a leaf object with no interior pointers for the collector to trace (its `jcc_gc_type_t` descriptor is `NULL`). See `docs/adr/0004-col-string-representation.md`.

Not in v1: trim, case conversion, replace, split/join, `starts_with`/`ends_with`, repeat, string→number parsing, printf-style formatting, regular expressions, ordering comparisons, string arrays, and any codepoint-aware operation. The byte model is the v1 contract, so a future codepoint API must be additive and explicitly named rather than a change to `len`.

COL is explicit about types: only conversions guaranteed lossless are implicit — integer widening (`i32` → `i64` → `i128`) and float widening (`f32` → `f64`), per `AbstractTypeManager.canPromote` and `BinarySemanticsParser`. Everything else, including `i64` → `f64`, requires an explicit cast via the built-in cast functions `i32()`, `i64()`, `i128()`, `f32()`, `f64()`. Mixed int/float arithmetic like `1 + 2.0` is a semantics error.

Implicit widening applies to a val initializer with a declared type, to a function argument, and to a function's or anonymous function's declared return type — the body is then wrapped in the cast. It does not apply to `become`, which requires the callee's return type to equal the enclosing function's exactly (see Tail calls).

Functions are first-class: pass them by name, accept them as function-typed parameters, return them, and call the parameter (`function_types.col`). A function value may also be written inline as an anonymous function (see below). A named function type is declared with `type`, as in `type Cmp as (i64, i64) -> i64`. Only *user-defined* functions can be used as a function value, though — referencing a built-in or library function by name (e.g. passing `max` rather than calling it) is a semantic error, because only user-defined functions are emitted as addressable globals. Calling a built-in directly is of course fine.


### Opaque types

`type Meters as f64` declares an opaque type: a new type with the same representation as its underlying type, but a distinct identity. It catches swapped arguments, as in `ascend(climb, base)` when `ascend` takes `Meters` and then `Feet`. See `units.col`. The compiler internals are in `type-system.md`. ADR 0008 records why `type` replaced the transparent `alias`.

**Declaration.** The underlying type must be `i32`, `i64`, `i128`, `f32`, `f64`, `bool`, `string` or a function type. An opaque type over another opaque type is rejected. A `type` statement is allowed only at the top level, so a `type` in a `while` body is an error. Redefining an existing type name reports `cannot redefine type`. The declaration also defines a conversion function named after the type, so it clashes with any function of the same name and parameter type. `type sqrt as f64` is rejected, because `sqrt(f64)` already exists.

**Identity.** An opaque type equals only itself. `Meters` is neither `f64` nor `Feet`, and no implicit conversion reaches into or out of an opaque type. This includes the `i32` to `i64` and `f32` to `f64` widening.

**Conversions.** `Meters(x)` converts an `f64` to `Meters`, and `f64(m)` converts it back. Neither conversion emits code. A conversion is an ordinary function call, so the usual argument rules apply to it. `Id(3i32)` widens its argument for `type Id as i64`, and `Meters(3)` is an error, because an integer never converts to a float implicitly.

**Operators.** An opaque type inherits an operator only when both operands are the same opaque type. `Meters + Meters` is `Meters`, but `Meters + f64`, `Meters + Feet` and `Meters * 2.0` are rejected.

| Operator | Over a numeric type | Over `string` | Over `bool` |
|----------|---------------------|---------------|-------------|
| `==` `!=` | `bool` | `bool` | `bool` |
| `<` `<=` `>` `>=` | `bool` | rejected | rejected |
| `+` | the opaque type | the opaque type (concatenation) | rejected |
| `-` | the opaque type | rejected | rejected |
| any other operator, unary `-` included | rejected | rejected | rejected |

Built-in functions such as `abs`, `sqrt` and `len` take no opaque value. Unwrap it first, as in `abs(f64(m))`.

**`string(n)`.** Every opaque type over a scalar gets a `string` overload, which formats the value exactly as `string` formats the underlying value. `println(n)` is rejected, so write `println(string(n))`.

**Function types.** `type Cmp as (i64, i64) -> i64` declares an opaque function type. `Cmp(larger)` wraps a user-defined or anonymous function, and an overloaded `larger` is narrowed to the underlying type. A built-in function cannot be wrapped. No conversion unwraps a `Cmp`, so a `Cmp` cannot be passed where `(i64, i64) -> i64` is expected. A `Cmp` value is called directly, as in `c(a, b)`, with the underlying parameter and return types. No operator accepts a `Cmp`, not even `==`.

## Expressions

Precedence, lowest to highest (from the grammar):

1. `or`, `xor`, `|`, `^`
2. `and`, `&`
3. relational `==` `!=` `<` `<=` `>` `>=` (non-associative — no chaining)
4. `+`, `-`
5. `*`, `/`, `div`, `mod`
6. unary `-`, `~`, `not`
7. literals, identifiers, function calls, `(expr)`, if-expressions

`and`/`or`/`xor`/`not` are logical operators on `bool`; `and` and `or` short-circuit. `&`/`|`/`^`/`~` are bitwise operators on integers. `/` is float division; `div` and `mod` are the integer operations.

The if-expression `if cond then expr else expr` is COL's ternary; `cond` must be `bool` — there is no integer truthiness.

Evaluation order is defined: function-call arguments evaluate left to right, and a binary operator's left operand evaluates before its right (except where `and`/`or` short-circuit). Pinned by codegen tests in `ColCodeGeneratorTests` and by `ColCompileAndRunIT#shouldEvaluateLeftToRight`.

Integer overflow and division by zero are whatever LLVM does.

Floating-point arithmetic follows IEEE 754, with no traps and no fast-math relaxations: division by zero yields `±inf`, `0.0 / 0.0` yields NaN, overflow yields `±inf`. Every comparison with NaN is false except `!=`, which is true (`==` lowers to `fcmp oeq`, `!=` to `fcmp une`, relationals to ordered predicates). One deliberate exception, Go-style: division by a *literal* zero is a compile-time error — a literal zero divisor is almost surely a mistake. Pinned by `ColCompileAndRunIT#shouldFollowIeee754Semantics`.

### Anonymous functions

`fun(a as i64, b as i64) -> i64 := a + b` is an anonymous function: a `fun` expression with no name, of type `(i64, i64) -> i64`. Parameter types are required, exactly as for a named function, but the return type may be omitted and is then inferred from the body: `fun(a as i64) := a + 1`. An explicit return type is still checked against the body, and still allows implicit widening. Anonymous functions are first-class wherever a named function is: passed as an argument, bound to a `val`, or returned from a function. See `anonymous_functions.col`.

**Not closures.** The body is type-checked in a scope built from the *global* symbol table, the same way a named function body is. An enclosing function's parameters, an enclosing anonymous function's parameters, and top-level `val`s are therefore simply not in scope, and referencing one is an *undefined variable* error at any nesting depth. This is deliberate: with nothing captured, there is no environment to heap-allocate and no need for a stronger GC.

**Greedy body.** The body is a full expression, so it extends as far right as it can. Inside an argument list the trailing `,` or `)` ends it, so `apply(fun(a as i64) := a + 1, 5)` is a call with two arguments. To use an anonymous function as an operand of a larger expression, parenthesize it. There is no IIFE: `functionCall` still requires an identifier callee, so a lambda must be bound to a `val` (or received as a parameter) before it can be called.

**Lifting.** Semantic analysis replaces each anonymous function with a synthesized top-level function named `lambda.<n>` plus a reference to it, and prepends those definitions to the program's statement list, which is where the code generator looks for the functions to emit. A user identifier cannot contain a `.`, so the synthesized name can never collide with a user function, before or after mangling. That is what `@lambda.0_I64` in generated IR is. No node of the anonymous-function AST class survives into code generation, so lambdas go through the machinery already there for named functions.

**`become`.** A `become` in an anonymous function body is checked by the same tail-position rules as in a named function; errors name it "the anonymous function" rather than a function name.

## Tail calls (`become`)

Recursion is COL's only loop, so a tail call must not grow the stack. Prefixing a function call with `become` makes the tail call a language guarantee: it is emitted as `musttail`, which is honored at every optimization level (including the default `-O0`). A plain tail call has no such guarantee and overflows the stack at `-O0` on deep recursion. Clang 22 miscompiles `musttail` calls with stack-passed arguments on x86-64, so `Assembler` warns when it compiles a program containing `musttail` with Clang 22 (see `build.md`).

```
fun fac_iter(n as i64, result as i64) -> i64 :=
    if n <= 1 then result else become fac_iter(n - 1, n * result)
```

`become` is explicit so the compiler can reject false beliefs about tail recursion. The wrapped call **must be in tail position** — the function's final action. Tail position is small, because a function body is a single expression: the body itself, the `then`/`else` branches of an if-expression that is itself in tail position, and parenthesized forms of those. Nothing else — not operands of any operator (`n * become f(...)` is rejected), not call arguments, not the if-condition. A `become` outside tail position is a compile error that names the construct consuming its result, which effectively teaches the accumulator rewrite.

Three further rules:

- **Exact return type.** The callee's return type must *equal* the enclosing function's declared return type — implicit widening is disallowed here (it is allowed for an ordinary return). A widening `i32`→`i64` would be a `sext` *after* the call, which destroys tail position at the IR level, so `become` is stricter than a plain call and the error says why.
- **User-defined callees only** (v1). `become` to an external/library/built-in function (e.g. `println`) is rejected; those keep the C calling convention, whereas COL-internal functions are compiled with `tailcc` (the convention built for guaranteed tail calls), which is what makes cross-overload and mutual tail recursion valid. `become` on a function-typed parameter is deferred.

Self-recursion, cross-overload recursion (`fac_iter(n)` tail-calling the two-arg `fac_iter`), and mutual recursion all work. Pinned by `ColSemanticsParserBecomeTests`, `ColCodeGeneratorBecomeTests`, and `ColCompileAndRunIT` (deep and mutual recursion at `-O0`).

## Built-in functions

Defined in `ColSymbols.java` (the authoritative list, with exact overloads):

- Casts: `i32`, `i64`, `i128`, `f32`, `f64` — each accepts all five numeric types, including its own. A same-type cast is the identity: `ColFunctions` inlines it to its argument and emits nothing.
- Rounding: `ceil`, `floor`, `round`, `trunc` — `f32`/`f64`, return the same type as their argument.
- Math: `abs` (all five numeric types), `min`/`max` (same-type pairs), `sqrt` (`f32`/`f64`). Float-only (`f32`/`f64`): `pow`, `cbrt`, `fmod` (each two same-type args / one for `cbrt`), `fma` and `muladd` (three args, `a*b + c`), `sin`, `cos`, `tan`, `atan`, `exp`, `exp2`, `log`, `log2`, `log10`. Most are LLVM intrinsics; `cbrt` is the one direct libm call. `fmod` is inlined to `frem`, which is defined to produce the value libm `fmod` does, minus the `errno` side effect nothing in COL reads. `fma` always fuses — a single rounding — whereas `muladd` fuses only where the target makes it profitable, so the two can differ in the last bit; on jcc's SSE4.1 x86-64 baseline (ADR 0005) `muladd` is a multiply and an add. LLVM-backend only.
- Time: `millis() -> i64` — milliseconds since some epoch, implemented in `libjcccol`. `sleep(ms as i64) -> i64` pauses for `ms` milliseconds and returns the milliseconds actually slept, rounded down. It returns 0 at once when `ms` is zero or negative. The value is usually a little more than `ms`, but can be less on Windows, which can wake a sleeper a fraction of a timer tick early, so a test must not pin it.
- Random numbers: `rnd() -> f64` returns a number that is at least 0.0 and less than 1.0. `randomize(seed as i64) -> i64` seeds it and returns the seed unchanged. libjcccol has its own generator, so a seed gives the same sequence on every platform, and `ColCompileAndRunIT` pins exact values. Without a call to `randomize`, the first `rnd()` seeds the generator from the clock. See `dice.col`.
- COL has no void type, and a function body is one expression, so a function can only call a built-in that returns a value. That is why `sleep` and `randomize` return one. Adding the result to another operand sequences the call, as with `println` (see `countdown.col`). Passing it as an argument that the callee ignores also works, and does not change any value (see `dice.col`).
- Strings: `len(s) -> i64` (libc `strlen`); `substr(s, start, length) -> string`; `indexof(s, needle) -> i64`, `-1` when absent; `string(x) -> string`, overloaded for `i32`, `i64`, `i128`, `f64` and `bool`. An `f32` argument widens to the `f64` overload. An `i32` argument has its own overload, because widening would be ambiguous between `string(i64)` and `string(i128)`. `ColFunctions` inlines it as `string(i64(x))`; `readln() -> string`; `eof() -> bool`; `strip(s) -> string` removes leading and trailing whitespace, which means the six ASCII bytes space, `\t`, `\n`, `\v`, `\f` and `\r`; `repeat(s, n) -> string` joins `n` copies of `s`, and yields `""` when `n` is not positive; `replace(s, old, new) -> string` replaces every occurrence of `old`, left to right without overlap, and an empty `old` changes nothing. `i64(s) -> i64` and `f64(s) -> f64` parse a string. They are overloads of the casts, but they call libjcccol and are not constant expressions. Parsing is strict: apart from surrounding whitespace, the whole string must be one number, so `i64("42abc")`, `i64("1.5")` and an out-of-range value all give 0. A 0 therefore does not tell `"0"` apart from invalid input. `i32`, `i128` and `f32` have no string overload. All byte-oriented (see Types). The source string is the first argument throughout, deliberately, so that a future method-call sugar — `"hello".indexof("ll")` meaning `indexof("hello", "ll")` — stays available; `indexof` is spelled without an underscore to sit alongside the equally terse `substr`. `len` maps straight to libc and allocates nothing; the rest are `col_*` symbols in libjcccol, and every `string`-returning one hands its fresh block to the collector (see `standard-libraries.md`). LLVM-backend only, like `millis`.
- `println(x) -> i32` — overloaded for `bool`, `f32`, `f64`, `i32`, `i64`, `i128`, `string`, and `(i64) -> i64`. The `string` overload prints the UTF-8 bytes verbatim. Provisional: the signature is expected to become printf-like eventually, but the current form will be around for a while. It returns `i32` — the number of characters printed, since it forwards `printf`'s return value — which can be exploited to sequence side effects in expression functions (see `fib.col`).

Output formatting: floats print with six decimals (`5.3` → `5.300000`); booleans print `true`/`false`, because `println(bool)` is inlined as `println(string(b))` in `ColFunctions` and so shares `col_string_bool` with the `string` built-in — the two can no longer disagree. Printing a boolean therefore allocates a string, which the collector registers and roots like any other. No `printf` specifier covers 128 bits, so `println(i128)` is inlined the same way, as `println(string(n))`, and calls `col_string_i128` in libjcccol. On Windows x86-64 that call passes a pointer to the value, not the value. `ColFunctionCallCodeGenerator` does that, and `docs/system/build.md` explains why.

## Examples

Every file in `jcc-compiler/src/examples/col/` is a real program that must compile. (The folder used to also hold non-compiling design sketches — `design.col`, `test.col`, `hello.col` — which have been removed.)

`letter_frequency.col` counts letters read from stdin. It is the worked example for two things the language has no primitive for:

- **Indexed state lives in a string.** There are no arrays, so the 26 counts sit in one string as fixed-width decimal fields: count `i` occupies bytes `[i * 6, i * 6 + 6)`. `substr` reads a field, and `+` splices a new one back in. The string has the opaque type `Counts`, so a call that swaps it with an input line is a compile error.
- **`indexof` against a literal is the character test.** There is no character type and no character class. `indexof("abcdefghijklmnopqrstuvwxyz", ch)` is both the "is `ch` a letter" test and the index of that letter, because `indexof` returns `-1` when the needle is absent. `bigint.col` uses the same lookup for digits: `indexof("0123456789", d)` is the value of digit `d`.

It reads a count field with `i64(s)`, and builds the zero-filled fields and the padding with `repeat`.

`bigint.col` builds signed arbitrary-precision integers on `type BigInt as string`, holding the decimal text of the value. It shows three things about opaque types:

- **Overloads next to the conversion.** `fun BigInt(n as i64) -> BigInt` sits beside the generated `BigInt(string)`, and `fun println(n as BigInt) -> i32` overloads the built-in `println`. Only a clash on the same parameter types is an error.
- **`+` is concatenation.** An opaque type over `string` inherits `+` as concatenation, so `a + b` on two BigInts compiles and glues the digits together. COL has no user-defined operators, so the arithmetic is the functions `add`, `sub` and `mul`.
- **Sign and magnitude.** The digit loops (`add_unsigned` and the others) take unsigned digit strings, right to left, carrying through `become`. `add`, `sub` and `mul` choose between them from the signs.

`echo.col` reads until EOF but keeps nothing. `letter_frequency.col` runs the same loop carrying an accumulator, which `while` cannot do.
