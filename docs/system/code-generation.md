# Code generation

JCC generates LLVM IR with a component-based design. Each AST node type maps to a code-generator component; the main generator dispatches by node class via a map lookup, and components recurse into child nodes and emit target operations.

`AbstractLlvmCodeGenerator` (`jcc-llvm`) produces a `TargetProgram` whose `toText()` is written to a `.ll` file, which `Assembler` then compiles with clang. Cross-platform; requires a user-installed Clang 20+, except 22 (see `build.md`).

## Component registration

`AbstractLlvmCodeGenerator` builds `statementDictionary`/`expressionDictionary` maps (node class → component), and `statement()`/`expression()` dispatch by `getClass()`.

Language modules extend the base generator and merge their entries via `putAll` after calling `super(...)`: `BasicCodeGenerator` registers BASIC statements (PRINT, GOSUB, DEF***, etc.) and overrides `FunctionCallExpression`/`IdentifierDerefExpression`.

The base generator pre-registers components for the shared statement nodes defined in `jcc-base` — control flow and declarations such as `WhileStatement`, `ForStatement`, `IfStatement`, and `FunctionDefinitionStatement` (`buildStatementDictionary` maps `WhileStatement` → `WhileCodeGenerator`). A language that reuses one of these nodes inherits its code generator with no per-language wiring — this is why COL `while` (which reuses the shared `WhileStatement`) needs only grammar, a syntax-visitor case, and a semantics component in the COL module. A language-specific node type — e.g. COL's `ValDeclarationStatement`, absent from the base map — must be registered by its language module; where it isn't, `statement()` throws `IllegalArgumentException: unknown statement: <Class>`. Omitting a registration is therefore rejection-by-omission only for language-specific nodes, not shared ones.

## Synthesized top-level functions

`ColCodeGenerator.defineFunctions` and `BasicCodeGenerator.defineFunctions` walk the top-level statements and register every `FunctionDefinitionStatement` in the symbol table before generating `main`, so order within the statement list does not matter. COL's lambda lifting still prepends the `lambda.<n>` definitions it lifted from anonymous functions (see `col-language.md`) rather than appending them.

## Type conversions

By the time code generation runs, every numeric conversion, and every read of a BASIC fixed-length string, is an explicit cast node in the AST, inserted by the semantics parsers (see `type-system.md`). A new implicit-conversion site must insert its cast in semantic analysis, not in a code generator.

The one exception is `SWAP`, which carries no cast node: `SwapCodeGenerator` inserts the conversion casts itself, wrapping the float→int source in a `RoundExpression` so it rounds half-to-even like QuickBASIC 4.5 (issue #52). For a BASIC fixed-length string, `SwapCodeGenerator` reads the buffer directly and copies the value itself.

Code-generation unit tests bypass semantic analysis, so they must build the cast nodes themselves; `BasicTests` provides `castToInt`/`castToFloat` helpers that mirror what the BASIC semantics parser inserts, for code generator and semantics tests alike.

A COL code generator test can also start from source code. `AbstractColCodeGeneratorTests.compileSource` runs the syntax and semantics parsers first, but not the AST optimizer. Use it for anything semantic analysis adds to the AST, such as casts and the unique names of repeated vals. A hand-built AST does not contain them.

Shared code generators in jcc-llvm are tested with `TestLlvmCodeGenerator`, a code generator in `jcc-llvm/src/test`. It wraps the statements in `main`, and variables are global. If the last statement is a `ReturnStatement`, it replaces the default `return 0`. A generator that expects a variable to exist, such as `ForCodeGenerator` for its counter, needs the test to add that variable to the symbol table first. The harness uses `DefaultTypeManager`, whose `getType` returns I64 for every expression, even for an I32 literal. So a generator that asks the type manager for a type, such as `BinaryCodeGenerator` for an `AddExpression`, emits i64 code in the harness, which is invalid IR when the operands are I32. Tests take their literals, identifiers, labels and helpers from `LlvmTests` in `jcc-llvm/src/test`. Examples are `assertContainsInOrder`, and `generate`, which runs a list of statements through a `TestLlvmCodeGenerator` and returns the IR text. A new shared constant or helper belongs there too.

## Assignment evaluation order

`AssignCodeGenerator` (which handles scalar and array-element targets) computes the element address — evaluating the subscripts — before the right-hand side, i.e. left-to-right.

## AST optimization

`DefaultAstExpressionOptimizer` (`jcc-base`, shared by all languages) simplifies expressions before code generation. It does no arithmetic of its own (ADR 0017). Each built-in component first asks `ConstantEvaluator.fold` for the value of a node whose operands are all literals. Only if the evaluator cannot fold the node does the component apply its own rewrite, such as `x + 0` to `x`. A component that a language registers for a class replaces the built-in one, including its folding.

`ConstantEvaluator` (`se.dykstrom.jcc.common.evaluation`) gives a literal the value it has at runtime. Integer values are computed as `BigInteger` and wrapped to `IntegerType.bits()` of the literal's type, so one code path serves every width: two `I32` literals fold to an `I32` that wraps at 32 bits, and two `I128` literals to an `I128` that wraps at 128. `ExpressionUtils.fits` range-checks a literal against the same width. `IntegerSemanticsParser` and BASIC's `checkInteger` both call it, so a new range check must not parse the value itself. `IntegerLiteral.asBigInteger()` is the only way to read a literal's value. A caller that needs a `long`, such as the one that reads array sizes, converts with `longValueExact()`. Two `F32` literals fold to an `F32` rounded to single precision. A `RoundExpression` folds to an integer value in its operand's type, rounded by its `RoundingMode`, the same mode `LlvmBuiltIns.round` maps to an intrinsic, so BASIC's float-to-integer casts and `CONST N& = 2.5` fold. The evaluator never widens an operand, so semantic analysis must make every implicit widening explicit. BASIC's `promoteBinaryOperands` and COL's `BinarySemanticsParser` do this. A node whose operands have different types is left unfolded. A comparison of two literals folds to a `BooleanLiteral` when the type manager types the comparison as `Bool`, as COL's does, and otherwise to the integer `-1` or `0`, as BASIC's `I64` comparisons need. Float comparisons use the primitive operators, so `-0.0 == 0.0` folds to true and every comparison with NaN except `!=` to false. Strings compare like the `strcmp` that the generated code calls: byte by byte in UTF-8, so a character above U+FFFF sorts after U+FFFD.

`ConstantEvaluator.evaluate` computes `CONST` initializers and BASIC's static array sizes during semantic analysis, which replaces them with literals. BASIC's evaluator gives -1 or 0 for a comparison (`ConstantEvaluator::integerBoolean`). The optimizer's `ConstDeclarationStatement` component only adds the constants to its own symbol table.

A node whose runtime value is undefined is left unchanged, and the optimizer never throws. That covers integer `div` and `mod` by zero, the smallest value of the type divided by `-1`, and a float cast to an integer it does not fit in, for which LLVM's `fptosi` gives poison. A divisor that only becomes zero after folding therefore compiles at `-O1` as it does at `-O0`. Division by a literal zero in the source is still rejected by semantic analysis (`InvalidValueException`) — deliberate, Go-style; see `col-language.md`. A float division that overflows or divides by zero folds to an infinite or NaN literal, which `LlvmUtils.floatToLlvm` writes in hexadecimal. An `F32` literal's text is a decimal number, not the float value, so it is read with `Float.parseFloat`.

A rewrite must preserve IEEE 754 semantics: it may not change the result for NaN, ±inf, or signed-zero inputs. This is why `0.0 / x` is not folded to `0.0`. A rewrite that replaces an expression with one of its operands must also preserve the expression's static type: the zero rewrites (`0 * x` → `0`, `0 + x` → `x`, `x mod 1` → `0`) apply only to integer-typed expressions, because a float `ModExpression`, which COL's `fmod` is inlined to, is `frem`, and `x mod 1.0` is the fractional part of `x`. BASIC's `MOD` rounds a float operand first, so it is always an integer `ModExpression`. The identity rewrites (`1 * x` → `x`, `x / 1` → `x`, `x - 0` → `x`) require the operand to have the same type as the expression — notably, an integer divided by a float is float-typed. A rewrite that discards an operand, such as `0 * x` or `x mod 1` to `0`, applies only if the operand contains no function call, which may have side effects. A rewrite that does not compute a value takes the expression's type from the type manager, and the shift that replaces a multiplication by a power of two has the type of that power of two.

`DefaultAstOptimizer` takes an optional condition strategy, a `UnaryOperator<Expression>` that it applies to the condition of every `if` and `while` after optimizing it as an expression. The default is the identity. `BasicAstOptimizer` passes a strategy that rewrites `x != 0` to `x`, which is valid only because a BASIC condition is a number of any type that `BasicConditionCodeGenerator` tests against zero. A COL condition must be `bool`, so COL passes none.

The whole pass is gated on the optimization level: `DefaultAstOptimizer.program` returns the program unchanged unless `-O1` or higher was passed, and the default level is 0. A default build therefore folds nothing — `val s := "a" + "b"` emits a `col_concat_str_str` call at `-O0` and a folded `"ab"` literal at `-O1`.

The AST optimizer runs only on a program that passed semantic analysis. `GenericCompiler` runs it after the semantics parser, and the BASIC, COL and Tiny semantics parsers throw a `SemanticsException` at the end of `parse` when any error was reported. A fold can therefore rely on the semantic checks, for example that an `IfExpression` has an else branch, which `IfSemanticsParser` requires. Code that runs during semantic analysis, such as `ConstantEvaluator.evaluate`, cannot: it can see a node that has already been reported as an error. The evaluator treats an operand of the wrong type, as in `-true` or `"a" < "b"`, as such a node and gives no value, so the const reports no second error.

`ConstantEvaluator` has a second entry point, `fold`, for the optimizer. It folds one unary expression, binary expression or function call whose operands are already literals, and never looks up a constant. Where `evaluate` throws, because the expression is not constant or its value is undefined, `fold` returns an empty optional and the node stays as it is.

The shared optimizers are built from components, and a language does not subclass them (ADR 0016). `DefaultAstExpressionOptimizer.expression` optimizes the operand of a unary expression, both operands of a binary expression, the condition and both branches of an `IfExpression`, and the arguments of a function call. It then applies the fold registered for the node's exact class. It optimizes no other subexpressions by itself. A fold for another node with subexpressions gets the optimizer as its third argument and must optimize them itself. Nothing does that yet for array subscripts, COL's chained comparisons `a < b < c`, or BASIC's `ASC`, `SGN`, `LBOUND` and `UBOUND`, so those are not folded.

The built-in folds cover:

- the arithmetic, bitwise and comparison operators
- the casts, negation and `NotExpression`
- `IdentifierDerefExpression`, where a reference to a constant is replaced with the constant's value. `DefaultAstOptimizer` optimizes a function body in a local symbol table that holds the parameters, so a parameter that shadows a constant is left alone. `SymbolTable.addVariable` throws for a function-typed name, because `Fun` has no default value
- an `IfExpression` whose condition is a `BooleanLiteral`, which becomes the branch the condition selects

The logical operators `and`, `or`, `xor` and `not` have no fold, and LLVM folds them instead. A language passes `ExpressionComponent`s to the constructor to replace a built-in fold or add one for another class. A language fold cannot call the built-in fold it replaces. Because the lookup is by exact class, a subclass such as `ArrayAccessExpression` gets no fold unless one is registered for it.

COL runs the pass through `ColAstOptimizer`, which keeps the built-in fold for `IdentifierDerefExpression` (ADR 0018). That fold has no case for an opaque or `bool` constant, so a reference to one stays a load from its global.

`ColAstOptimizer` does not fold an opaque conversion such as `Meters(1.0)` to its literal argument. That would change the expression's type from `Meters` to `f64`, and `ColTypeManager` types an opaque `+` or `-` only when both operands have the opaque type, so `m + Meters(1.0)` would have no type and code generation would throw. `Name("a") + Name("b")` therefore stays a `col_concat_str_str` call.

A COL fold for `BecomeExpression` optimizes the arguments of the tail call. `ColAstOptimizer` also has statement components for `ValDeclarationStatement`, which optimizes the initializer, and `FunCallStatement`, which optimizes the arguments. COL-specific folding belongs in a fold component in jcc-col, not in the shared class.

Even at `-O1` the pass reaches only the statement types that a component in `DefaultAstOptimizer` matches. `DefaultAstOptimizer.statement` checks its components in order with `isInstance`, so a component also matches every subtype of its statement type. A language's own components, passed to the constructor as `StatementComponent`s, come first. The built-in ones follow: `AssignStatement`, `FunctionDefinitionStatement`, `IfStatement`, `LabelledStatement`, `ConstDeclarationStatement`, `WhileStatement`, `ForStatement`, and finally any other `BlockStatement` (see ADR 0009). That last one optimizes the nested statements only, not the block's own expressions. A statement that no component matches is returned unchanged, so expressions inside it are never folded. BASIC's `ON ... GOTO` and Tiny's `WRITE` are examples, but their expressions are numeric, and LLVM folds those. A new language-specific statement that should be optimized needs a component. This includes a new `BlockStatement` whose own expressions must be folded. `BasicAstOptimizer` shows the pattern: it implements `AstOptimizer` by delegating to a `DefaultAstOptimizer` built with components for `PRINT`, `RANDOMIZE` and `SLEEP`, and does not extend it.

The pass rebuilds every statement it visits, and the shared copy methods construct the *base* class: `AssignStatement.withRhsExpression` returns `new AssignStatement(...)`, silently downgrading any subclass that does not override it. The generator dispatches on the node's class, so a downgraded node stops matching its language's handler and falls through to the shared one. `CpyStatement` — Assembunny's `cpy`, and the only subclass of `AssignStatement` — overrides `withRhsExpression` and `withLhsExpression` for that reason: without them, at `-O1` the generic assign path lowered a copy to a memory variable named after the Assembunny register instead of to the CPU register `inc`/`dec`/`jnz` read, and added that register to the symbol table, where it reached the data section. A new subclass of a shared AST node must override the `with*` methods it inherits; `UnaryExpression.withExpression` sidesteps the problem by locating the subclass constructor reflectively, but it only finds a `(int, int, Expression)` constructor. A unary subclass with another field, such as `RoundExpression`'s rounding mode, must override `withExpression`, or the optimizer throws when it rebuilds the node. `ForCodeGenerator` runs the optimizer on the step even at `-O0`, so an integer `FOR` counter with a fractional `STEP` reached that crash.

## FOR loops

`ForCodeGenerator` generates the shared `ForStatement`. It has no language-specific logic. It expects start, end and step to have the counter's type. Its `Scope` argument decides what happens to a counter that is not in the symbol table, as in `AssignCodeGenerator`: `GLOBAL` adds a global, `LOCAL` adds a local, and `NONE` throws `IllegalStateException`. The base generator registers it with `NONE`. `BasicCodeGenerator` registers its own instance with `GLOBAL`, because a BASIC loop can be the first statement to assign its counter. The generator also throws `IllegalStateException` if no function encloses the loop.

The generated loop evaluates start, end and step once, in that order, and only then stores start in the counter. It keeps end and step in two synthetic locals, `.for.<label>.end` and `.for.<label>.step`, where `<label>` is the loop's first label. The generator adds them to the function's symbol table, and `FunDefCodeGenerator` emits their `alloca`s in the `entry` block, as it does for `.gc.slot.N`. The slots are never SSA values from the loop setup, so a `GOTO` into the loop body still produces valid IR.

When the step is absent, or the expression optimizer folds it to a literal, the generator picks the comparison at compile time. The generator folds the step itself, so this also works at `-O0`. Otherwise the loop tests the step's sign at run time and branches to one of two comparisons. A step >= 0 continues while the counter is <= end, and a step < 0 while the counter is >= end. When `inclusive` is false, the comparisons are < and > instead.

The step is added before the counter is tested, so the addition can wrap around when the end is near the limit of an integer type. The increment block therefore compares the new counter with the old one, and leaves the loop if the counter moved against the step's direction. With a runtime step, it compares `step < 0` with `new < old`. The `add` must not get the `nsw` flag, because the check depends on defined wrapping. After such an exit, the counter holds the wrapped value. A float counter gets no check.

## Loop exits

`LoopExitStatement` (`jcc-base`) leaves the innermost enclosing loop of a given kind. The kind is the class of a loop statement, such as `ForStatement.class`. It matches any loop whose class is assignable to it, so an interface that several loop classes implement means "any of these loops". An exit from a `FOR` therefore passes through a `WHILE` nested inside that `FOR`.

`AbstractLlvmCodeGenerator` owns one `LoopStack` and passes it to the constructors of `ForCodeGenerator`, `WhileCodeGenerator` and `LoopExitCodeGenerator`, as it does with the GC code generator. `ForCodeGenerator` and `WhileCodeGenerator` generate their body inside `LoopStack.withLoop`, which pushes the loop's class and after-loop label, and pops them again afterwards. A language that registers its own instance of one of these generators, as `BasicCodeGenerator` does for `WhileCodeGenerator`, must pass it the protected `loopStack()`. A generator built with a new `LoopStack` pushes its loops where no exit can find them. A new loop generator must generate its body through `withLoop` in the same way, or exits inside it go to the wrong loop.

`LoopExitCodeGenerator` emits a branch to the innermost matching loop's after-loop label. If no loop matches, it throws `IllegalStateException`. Each language's semantics phase must report an exit outside its loop as a user error before code generation runs. BASIC does this in `BasicSemanticsParser.loopExitStatement`, for `EXIT FOR`.

## Dead code after a jump

Before `AbstractLlvmCodeGenerator.statement()` generates a statement, it checks whether the last emitted instruction ends a basic block (`br`, `indirectbr` or `ret`, ignoring comments). If it does, it first emits a fresh label, so the dead statement gets a basic block of its own. Without the label, Clang rejects the IR with "instruction expected to be numbered". This covers code after `GOTO`, BASIC `RETURN` and a loop exit. A `LabelledStatement` gets no extra label, because it opens its own block. The check runs only when a statement follows, so a jump at the end of a body or function adds nothing. `LlvmUtils.endsWithTerminator` makes this check, and `addBranchIfNeeded` uses it as well.

## Floating-point constants

LLVM's IR parser reads a decimal FP constant as a 64-bit double; for a
`float`-typed constant it additionally requires the double→float conversion to
be lossless. `double 5.3` is valid IR, `float 5.3` is rejected ("floating point
constant invalid for type"). `LlvmUtils.floatToLlvm`, which `LiteralCodeGenerator`
and `ConstOperation` both call, therefore writes an F32 value as
`Double.toString(Float.parseFloat(value))`: `Float.parseFloat`
rounds the decimal to float in one step (C/Rust f32 literal semantics), and
`Double.toString` prints the float's exact double value, which LLVM accepts.
`Float.toString` cannot be used — its shortest-form output (`"5.3"` for
`(float) 5.3`) is precisely the form LLVM rejects. LLVM has no decimal form for
infinity or NaN, so `floatToLlvm` writes a non-finite value in hexadecimal, as
the bits of the equal double (`0x7FF0000000000000`). Route any new code path
that emits a float constant through `floatToLlvm`.

## String constants

`ConstOperation` renders a string constant as `c"…"` bytes plus a trailing NUL, with the array
length counted from the *raw* UTF-8 bytes — multi-byte sequences are passed through untouched, which
is what makes non-ASCII text byte-transparent. LLVM's `c"…"` syntax has exactly one escape, `\XX`
for a single byte, and three characters need it: a control character, the `"` that would otherwise
end the constant, and the `\` that would otherwise start an escape. Escaping does not change the
byte count, so the declared length stays correct. Only the control-character case was handled until
COL grew string escapes (`"say \"hi\""` emitted `c"say "hi"…"`, which Clang rejects with
*constant expression type mismatch*); a BASIC literal containing a backslash had the same latent
fault. Any new path that emits a string constant should go through `ConstOperation` rather than
building the `c"…"` text itself.

A string constant is a `[N x i8]` global, so a reference to it needs no `load`:
`IdentDerefCodeGenerator` returns the global's address for a constant that has a value and whose type,
after `Opaque.unwrap`, is `Str`. Every other constant reference loads from its global. `ConstOperation`
unwraps an opaque type the same way, so a COL `const` over `string` is written as a byte array.
BASIC never reaches this path, because `BasicSemanticsParser` replaces string constant references with
literals.

## x86-64 baseline

`Assembler` passes `-msse4.1` to clang on x86-64 hosts. BASIC rounds half-to-even
(issue #52), which jcc emits as `llvm.roundeven.f64`. LLVM lowers that to the SSE4.1
`roundsd` instruction when SSE4.1 is available, and to a libm call to `roundeven`
otherwise. glibc and the macOS libm export `roundeven`; mingw-w64's libm does not, so
a default-baseline build fails to link on Windows with `undefined reference to
'roundeven'`. The flag raises the x86-64 baseline to SSE4.1 (Penryn, 2008). AArch64
needs nothing — it has a native `frintn`.

## Calling convention

Each LLVM function definition (`DefineOperation`) and call site (`CallOperation`) carries a calling convention derived from its `Function` by `CallingConvention.of` (`jcc-llvm`). User-defined functions use `tailcc` — the convention built for guaranteed tail calls — except the synthesized `main`, which the C runtime calls and so stays the default C convention. External, library, and built-in functions stay C convention (emitted as empty text). A function-typed value (`ReferenceFunction`) only ever points to a user-defined function, so indirect calls use `tailcc` too.

`tailcc` is what lets a `musttail` call (COL's `become`, see `col-language.md`) stay valid across mismatched prototypes, enabling cross-overload and mutual tail recursion. The convention must match between a function's definition and every call site targeting it; deriving both from the same `Function` keeps them in sync. This applies to all languages, not only COL.

A `tailcc` function takes an `i128` parameter as two `i64` parameters, the low half first (ADR 0019). `I128Halves` (`jcc-llvm`) holds the rule, which also covers an opaque type over `i128`. `FunDefCodeGenerator` rebuilds the value at function entry and stores it in the parameter's slot, so the function body sees an ordinary `i128`. `FunctionCallCodeGenerator` splits each `i128` argument of a direct call, an indirect call and a `musttail` call. `DefineOperation` prints the parameters it is given, so its operand list has two `i64` operands for each `i128` parameter. The return value stays an `i128`, and a call to a C function passes an `i128` unchanged. See `build.md` for the Clang bugs behind this.

## Parameter attributes

jcc emits no LLVM parameter or return attributes. `DeclareOperation.toText` and
`CallOperation.toText` render every type through `Type.llvmName()`, which yields the bare type
name, so a declare, a call site and a definition all agree with each other but not with what Clang
would write for the same signature. Two instances exist today, both benign:

- **`zeroext` on a C `_Bool`.** Clang lowers `_Bool` as `i1 zeroext` in every position — see
  `declare zeroext i1 @col_eof()` and `declare ptr @col_string_bool(i1 noundef zeroext)`. jcc emits
  `declare i1 @col_eof()` and `declare ptr @col_string_bool(i1)`. COL's `eof` and `string(bool)`
  (`JF_EOF`, `JF_STRING_BOOL`) are the only C boundaries carrying a `Bool` in either direction.
- **`immarg` on `llvm.abs`.** LLVM documents the second argument of `llvm.abs.*` as
  `i1 immarg` (`is_int_min_poison`); jcc emits `declare i64 @llvm.abs.i64(i64, i1)`. LLVM accepts it.

**The `zeroext` omission is safe, and was measured rather than assumed** — do not re-derive it from
first principles. Passing a bool generates byte-identical machine code with and without the
attribute on arm64, x86-64 Linux and x86-64 Windows, because LLVM's ABI lowering already masks an
`i1` argument down to bit 0 (`and w0, w8, #0x1` / `andq $1, %rdi` / `andq $1, %rcx`), even when the
value is a `trunc` of a wider integer with dirty upper bits. Receiving a bool is identical on
x86-64 and costs one redundant instruction on arm64 (`and` then `ands`, where Clang emits a single
`ands`), because jcc's caller masks the returned byte defensively instead of trusting the callee's
guarantee. jcc is therefore *more* conservative than Clang here, never less.

Should the attributes ever be emitted, they cannot come from the type. `Bool.llvmName()` returning
`"i1 zeroext"` would leak into `alloca`/`store`/`load`/`phi`/`select` and into COL's own
`define tailcc i1 @negate_Bool(i1 %0)`, which is a `tailcc` internal call rather than a C boundary;
the syntax position differs between the two ends of a signature (a return attribute *precedes* the
type, a parameter attribute *follows* it); and the same `i1` needs `zeroext` at a C boundary but
`immarg` in `llvm.abs`, so no blanket rule keyed on the type — or on being a `LibraryFunction` —
is correct. It has to be opt-in per signature, rendered in `DeclareOperation` and `CallOperation`,
with the latter zipping the operand list against `function.getArgTypes()` positionally (minding
varargs, whose formal list is shorter and holds a `Varargs` slot, and `ReferenceFunction`, which is
never a C boundary) plus a separate hook for the return position.

## Built-in / standard-library functions

Built-ins are resolved through a function table in each language's `compiler/` package. `BasicFunctions` maps each BASIC built-in to an LLVM intrinsic, a C function, or a `libjccbas` function, and may instead return an inline expression. COL has the same, in `ColFunctions`.

Inlining follows one pattern in both `BasicFunctions` and `ColFunctions`: two maps keyed by function identifier — a library map (built-in → library function) and an inline map (built-in → lambda building an AST expression from the call's arguments). `getInlineExpression` is a plain lookup, with one exception in `ColFunctions`. A COL `type` declaration creates its own conversion functions, so they have no fixed identifier to key a map on, and `ColFunctions` checks for `OpaqueConversionFunction` and `OpaqueStringFunction` by class before the lookup. The signature of `getInlineExpression` carries only the function and its arguments — no symbol table, no output lines — so an inline lowering that needs either is expressed as a dedicated AST node plus a code generator registered in the expression dictionary (`AscExpression`, `SgnExpression`, `LboundExpression`, `UboundExpression` in BASIC; `PrintlnExpression` in COL). New inlined built-ins should follow this shape rather than intercepting calls by name in a `FunctionCallExpression` code generator.

An inline builder must use each argument **exactly once**. What it returns goes straight to code generation, so an argument used twice is emitted twice: `SGN` written in the builder as `(x > 0) - (x < 0)` would make `SGN(RND)` draw two random numbers. A lowering that needs its argument more than once gets a dedicated AST node with one child, which its code generator evaluates once — that is what `SgnExpression` is for. Nothing enforces this, so the rule is stated on both `InlineBuilder` interfaces.

A library mapping must preserve the built-in's return type: `FunctionCallCodeGenerator` types the call result from the built-in, so mapping an I64-returning built-in to a double-returning intrinsic emits invalid IR that only Clang rejects — and only when a test exercises the function. When no library function has the right signature, use an inline mapping with a cast instead: `CINT` and `CLNG` wrap `llvm.roundeven` in a `CastToIntExpression`, while `INT` and `FIX` return the type of their argument (issue #62) and so map straight to `llvm.floor` and `llvm.trunc`. The BASIC built-ins with a `SINGLE` overload use the `f32` intrinsic of the same name. `SgnCodeGenerator` compares against a zero of its operand's type, with `fcmp` for a float and `icmp` for an integer.

Linking emits `declare` operations for the `LibraryFunction`s actually called, and links via `clang -L<libraryPath> -l<stdlib>` (`-lm` added on Linux).

## Injected identifiers

The generated BASIC `main` always takes the program arguments as parameters and passes them to `bas_init_command_line`, on every OS, so `command$` can return them. libjccbas 3.0.0 builds `command$` only from these arguments. Compiler-injected identifiers like these are named with a leading dot (`.argc`/`.argv` in `InitCommandLineCodeGenerator`) — no BASIC identifier can start with a dot, so they can never shadow user variables. The shadowing is silent otherwise: `SymbolTable.mapName` resolves global-vs-local by plain name lookup, so an injected local named like a user variable turns the user's global references into undefined locals that only Clang rejects. Future injected symbols should follow the dot convention.

## Variable values in the symbol table

`CompilerFactory` gives the semantics parser and the code generator separate `SymbolTable` instances. In the semantics parser's table a variable has no value: `addVariable(Identifier)` stores null, and only a constant has one.

In the code generator's table the value of a global variable is its LLVM initializer. `AbstractLlvmCodeGenerator.generateGlobal` emits a global only when the value is a non-null string. A global added with a null value is never defined, and nothing reports it until Clang rejects the reference. Add a variable with `LlvmUtils.addVariable`, which passes the type's `llvmDefaultValue()`.

## Dynamic string memory

As of issue #63 phase 4 there is one ownership model for dynamic strings: every freshly-allocated string is handed to the garbage collector, and nothing is ever freed at a call site. The old eager-`free`/leak split (and its `LlvmUtils.allocatesTransientDynamicMemory` predicate) is gone.

A string that a runtime/library function or a string operation just allocated is registered with `jcc_gc_register` and rooted, through the `GcCodeGenerator` strategy (`register*` methods; §"Garbage collector plumbing" below). There are three cases:

- **Register and root in a synthetic slot** (`registerResult`) — for a fresh allocation whose result flows on as an expression value: string concatenation (`BasicAddCodeGenerator`, `ColAddCodeGenerator`) and the result of a built-in/library function call (`FunctionCallCodeGenerator`). The register call is chained onto the producing call, and the returned pointer is stored into a synthetic `.gc.slot.N` string local so it survives the next registration (which may collect). The slot's `alloca`, null-init, and `jcc_gc_add_root` come for free from the function prologue, which allocates and roots every non-parameter string local after the body is generated.
- **Root only** (`protectResult`) — for the result of a *user-defined* function call. The callee registered its own result inside its body (it may return an argument, a literal, or a global it does not own), so the caller only roots it in a synthetic slot; registering it again would be a double registration.
- **Register without a slot** (`register`) — when the result is stored immediately into a slot that is already a root (`LineInputCodeGenerator` writing into its `STRING` destination variable), or is transient and provably dead before the next registration (`RandomizeCodeGenerator`'s seed line, consumed by `atof` at once, and the line that `LineInputCodeGenerator` copies into a fixed-length string).

Function *arguments* need no per-call handling: a string-producing argument was already registered and rooted by its own code generator, so it stays reachable across the call. This is what makes a callee that stashes or returns an argument safe (requirement 4) — the old post-call argument free that broke this is deleted. `PrintCodeGenerator` likewise frees nothing; its operands are already rooted by the code generators that produced them.

A BASIC fixed-length string (`FixedStr`) is not a dynamic string. It is a global buffer, so it is neither registered nor rooted, and `BasicSemanticsParser` copies its value with `left$` before it is stored in a dynamic string variable. `SwapCodeGenerator` makes the same copy itself. `StringUpdater` copies the value of a dynamic string before `LSET`, `RSET` or `MID$` changes it. These copies are registered like any other library result. See `basic-language.md`.

The registered pointer keeps the value's own type (e.g. `Str`), not `Ptr` — both render as `ptr` in the IR, but downstream consumers (a `PRINT` format string, say) still see it as a string. The API and semantics are specified in `docs/GarbageCollection.md` and ADR 0003.

## Garbage collector plumbing

The GC design is in `docs/GarbageCollection.md` and ADR 0003. The backend knows the `jcc_gc_*` runtime API (`JccGcBuiltIns` in `jcc-llvm`, constants prefixed `GF_`) and emits both the shadow-stack plumbing and registration. The plumbing: a `jcc_gc_push_frame`/`jcc_gc_pop_frame` frame around every function, `jcc_gc_add_root` for each string parameter and (null-initialized) string local, and — for `main` only — `jcc_gc_init(threshold, flags)` then `jcc_gc_set_global_roots` then the frame push, in that order, because `init` must be the first `jcc_gc_*` call. `threshold` is `-initial-gc-threshold`; `flags` carries the `JCC_GC_DEBUG` bit (1) when `-print-gc` is set. The `@jcc.gc.global.roots` table (`GcRootsOperation`) lists every non-constant string scalar (count 1) and string array (element count), null-terminated. Registration (`jcc_gc_register`) of freshly-allocated strings and the deletion of the old eager frees are covered in §"Dynamic string memory" above.

A "string" in this plumbing means `Str` or an `Opaque` over `Str`. The four checks that decide whether to root a value unwrap the type with `Opaque.unwrap` first. They are the parameter and local checks in `RuntimeGcCodeGenerator.rootVariables`, the result check in `FunctionCallCodeGenerator.toLlvm`, and the scalar filter in `AbstractLlvmCodeGenerator.generateGlobalRoots`. A new check that tests `instanceof Str` directly leaves a COL `type Name as string` value unrooted, and the collector frees it while it is still in use. Nothing reports this at compile time: `ColCompileAndRunOpaqueTypeIT` catches it only by printing an empty string.

The frame pop is emitted before control leaves the function, not after. `ReturnCodeGenerator` evaluates the return expression, emits `jcc_gc_pop_frame`, then `ret`. A guaranteed tail call pops the same way: `FunctionCallCodeGenerator.toLlvmTailCall` evaluates the arguments, emits `jcc_gc_pop_frame`, then the `musttail` call — a `musttail` call admits no post-call plumbing. This is safe only because no allocation, hence no collection, can occur between the pop and the callee's prologue re-rooting its parameters; a string argument is register-resident and unrooted across that window, so emitting any allocating operation between the pop and the `musttail` call would break it. The tail path roots no result — the frame is gone and the callee already registered its result, which propagates up the chain of `ret`s.

A code generator that emits its own `ret` must emit the pop itself, because `ReturnCodeGenerator` is the only place the return path pops. `ColFunDefCodeGenerator.generateTail` does exactly that for the non-`become` leaf of a tail if-expression (COL's accumulator idiom `if n == 0 then acc else become f(...)`); it did not before COL wired the runtime collector, and the omission would have leaked one shadow-stack frame per call in every COL function using that shape, string-typed or not.

GC emission is gated by composition, not inheritance: a `GcCodeGenerator` strategy is injected into the shared `AbstractLlvmCodeGenerator` (which exposes it to subclasses via a `protected gc()` accessor, so they can thread it into the string-producing code generators they wire up), `FunDefCodeGenerator`, and `ReturnCodeGenerator`. `NoOpGcCodeGenerator` (the default via the three-argument `AbstractLlvmCodeGenerator` constructor) emits nothing and its `register*` methods return their argument unchanged, so Tiny and Assembunny — which have no heap type — produce no `jcc_gc_*` calls; `BasicCodeGenerator` and `ColCodeGenerator` pass `RuntimeGcCodeGenerator`, which owns `main`'s init sequence, all frame/root emission, and registration. A language enables the collector by wiring in that strategy — no subclass, no flag (requirement 7, which COL exercised when it grew strings: the only jcc-llvm change needed was none).

A language whose own code generators construct shared components must thread `gc()` into them, or those components silently keep the no-op default. `ColFunDefCodeGenerator` builds its own `FunctionCallCodeGenerator` for the `become` path and takes the strategy as a constructor argument for exactly this reason; wiring `RuntimeGcCodeGenerator` into `ColCodeGenerator` alone would not have reached it.

`AbstractLlvmCodeGenerator.generateDeclares` emits an ordinary `declare` for every called GC function, like any other library function; the symbols resolve at link time against the language's standard library, where the runtime ships (linked via the single `-l<stdlib>` — there is no separate `libjccgc` library). `libjccbas` holds the canonical copy and `libjcccol` vendors an identical one, so BASIC resolves them from `-ljccbas` and COL from `-ljcccol`. The runtime versions are `libjccbas.version` 4.1.0 and `libjcccol.version` 0.4.0 in the root `pom.xml`.

## PRINT newline encoding

`PrintStatement` holds the print arguments as a list encoding three source forms, and
`PrintCodeGenerator` derives the trailing-newline flag from it. `PRINT x`
is `[x]` (prints a newline). `PRINT x;` is `[x, null]` — the trailing `null`, added by
`BasicSyntaxVisitor.visitPrintStmt`, suppresses the newline. Bare `PRINT` is the empty list `[]`
and must still print a newline. The flag is
`eol = expressions.isEmpty() || expressions.getLast() != null`; the earlier
`!expressions.isEmpty() && ...` form dropped the newline for bare `PRINT` and shipped as a bug
(issue #77). The `null` sentinel is filtered out before building the printf arguments
(`filter(Objects::nonNull)`).

## COL vals

COL `val` declarations span semantics and codegen:

- **Semantics**: `ColSemanticsParser` runs pass 3 inside a discardable top-level scope (`withLocalSymbolTable`); `ValSemanticsParser` registers vals there via `SymbolTable.addValue` (current scope, `isConstant` — unlike `addConstant`, which climbs to the root table). `FunBodySemanticsParser` builds function scopes with `withGlobalSymbolTable` (parented on the root table), which is what makes vals invisible inside `fun` bodies. The top-level scope is discarded after parsing, so the symbol table handed to codegen contains no vals.
- **Codegen**: vals become locals of the synthesized `main`. `ValCodeGenerator` only evaluates the initializer, registers the identifier in the local symbol table, and emits the `store` — the `alloca` comes from `FunDefCodeGenerator.generateLocals`, which allocates every non-argument identifier registered during statement generation and places those lines before the statements. A statement component that emits its own `alloca` for a registered local would duplicate it.
- **Repeated names**: a val in a loop body goes out of scope after the loop, so later code can declare the same name again with another type. Code generation has one symbol table for all of `main`, keyed by name, so two vals with one name would share a slot that has the type of the last one. `ValNames` therefore gives each repeated name a unique name during semantic analysis: `i`, then `.val.i.1`, `.val.i.2`. `ValSemanticsParser` stores that identifier under the source name with `SymbolTable.addValue(sourceName, identifier)`, so every lookup returns the identifier with the unique name. Use the name of the identifier found, not the name looked up, when building AST nodes.
- **GC**: because a val is a local, a *string*-typed val needs no special rooting — `RuntimeGcCodeGenerator.rootVariables` null-inits and roots every non-parameter string local of the enclosing function, which for a top-level val (and for one declared in a `while` body, since `WhileCodeGenerator` reuses the same symbol table) is `main`. COL therefore has no global string roots at all: `@jcc.gc.global.roots` is emitted, because `main`'s `jcc_gc_set_global_roots` call references it unconditionally, but holds only the `{null, 0}` terminator. A val in a loop body is one static slot reused every iteration, so the loop retains at most one dead value.

## BASIC coverage

Coverage is exactly the set of components registered in `BasicCodeGenerator` merged with the base dictionaries, including the nodes the shared `DefaultAstOptimizer` emits at `-O1` (`ShiftLeftExpression`) — a node the optimizer emits must be registered. `AssignCodeGenerator` takes a `Scope`: the base dictionary registers it with `NONE` (declared-variable languages), `BasicCodeGenerator` re-registers it with `GLOBAL`, because an assignment can be a variable's first use.

`IncStatement`/`DecStatement` and their generators exist for Assembunny's `inc`/`dec` only; the base dictionary registers them with `NONE` because `AssembunnyCodeGenerator` pre-declares every register as a global. `DefaultAstOptimizer` used to rewrite `a = a + 1` into them, and `a = a + 7` into now-deleted `Add/Sub/Mul/IDivAssignStatement` nodes; those rewrites emitted byte-identical IR to the plain assignment (LLVM IR has no compound assignment — both paths are load/op/store) and were removed. `DefaultAstExpressionOptimizer` still folds constants, and for strings that is a real optimization rather than a restatement: folding `"a" + "b"` removes a `bas_add_str_str` call, a `jcc_gc_register` call and the result's shadow-stack slot, none of which `clang -O2` can eliminate on its own. The dividing line is what the operation lowers to — an IR instruction LLVM reasons about, or an opaque call into `libjccbas`/`libjcccol`. See ADR 0007.

`RETURN` without `GOSUB` prints `Error: GOSUB stack underflow (RETURN without GOSUB)` to stderr and exits 1 (pinned by `BasicCompileAndRunControlStructuresIT`). `LBOUND`/`UBOUND` with an out-of-range dimension is an unchecked read of the dims global — deliberately untested because the output is not stable.

Arrays are covered for integer/float/string elements, single- and multi-dimensional, with `OPTION BASE`, `LBOUND`/`UBOUND`, `SWAP` of elements, and arbitrary-expression subscripts (`BasicCompileAndRunArrayIT`). Each array is a private `[N x T]` global with a separate `[D x i64]` dimension-size metadata global, `LBOUND`/`UBOUND` are lowered inline (`LibJccBasBuiltIns` declares no constants for the `libjccbas` lbound, ubound and option_base symbols, so nothing can call them), and `OPTION BASE` is consumed at compile time. See `docs/Arrays.md` and ADR 0002.
