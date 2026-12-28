# Standard libraries (libjccbas, libjcccol)

Compiled programs link against per-language native runtime libraries: **libjccbas**
for BASIC and **libjcccol** for COL. They are versioned independently of jcc
(`libjccbas.version`, `libjcccol.version` in the parent POM) and published as
GitHub release archives, one per OS/arch.

## How jcc calls library functions

jcc does **not** compile against the libraries' C headers. The code generators emit
calls to library symbols by name, and the linker resolves them at link time:

`Assembler` links the static archive `libjcc{bas,col}.a` via
`clang -L<dir> -l<stdlib>`.

The functions jcc knows about are declared in code, not discovered from the library:

- `jcc-basic/.../compiler/LibJccBasBuiltIns.java` (BASIC, ~50 functions)
- `jcc-col/.../compiler/LibJccColBuiltIns.java` (COL)

Each entry is a `LibraryFunction(internalName, argTypes, returnType,
new ExternalFunction(symbol))`. The `ExternalFunction` string is the **exact exported
symbol** jcc emits — for BASIC every symbol carries a `bas_` prefix and one lower-cased
type token per parameter (`bas_add_str_str`, `bas_instr_i64_str_str`, `bas_chr_i64`;
support functions such as `bas_gosub_push` get the prefix only), for COL every symbol carries a `col_` prefix
(`col_millis`) and overloadable functions add lower-cased type tokens
(`col_indexof_str_str`, `col_substr_str_i64_i64`). The collector is the
exception in both libraries: it keeps its `jcc_gc_*` names. A `LibraryFunction` does not name
its library; the LLVM backend links the language's single standard library.
Because resolution is purely by symbol name, renaming or removing an exported symbol
in a library breaks jcc — treat exported symbols as a stable ABI.

## Build-time acquisition (jcc-compiler/pom.xml)

`os-maven-plugin` sets `native.classifier` (e.g. `macos-arm64`) and
`native.archive.type` (`tar.gz` on Unix/macOS, `zip` on Windows) per OS/arch profile.
Then, in `jcc-compiler`:

1. **initialize** — antrun `check-and-install-native-libs[-col]`: if the archive is
   absent from `~/.m2/repository/se/dykstrom/jcc/libjcc{bas,col}/<version>/`, download
   it from `https://github.com/dykstrom/libjcc{bas,col}/releases/download/v<version>/`
   and `install:install-file` it into the local repo.
2. **generate-resources** — `maven-dependency-plugin:unpack` extracts both archives to
   `target/temp-extract`; antrun `unpack-native-libs` copies `libjccbas.*` /
   `libjcccol.*` into `target/`.
3. **package** — the resources block copies `libjccbas.a` and `libjcccol.a` into the distribution `bin/`.

Step 2 copies a library only when `target/` does not already hold one. After you change
`libjccbas.version` or `libjcccol.version`, you must run `mvn clean install`. Without
`clean`, `target/` keeps the old library. The integration tests, which link with
`--library-path target`, and the distribution then use it, and no step reports an error.

## Finding exported functions and their signatures

### A function already used by jcc

Look it up in jcc's own tables — `LibJccBasBuiltIns` / `LibJccColBuiltIns`. Each `JF_*`
constant gives the jcc-typed signature (arg types, return type) and the exact external
symbol (`new ExternalFunction(...)`). The matching language-level built-in — the name
written in source — is the corresponding `BF_*` constant in `BasicSymbols` /
`ColSymbols`. For the documented C signature, read the header in the downloaded archive
(below). When a header name and jcc's `ExternalFunction` symbol disagree (BASIC
mangling), the `ExternalFunction` string and `nm` output are ground truth.

### Adding a newly exported library function

When a library exports a function jcc does not yet expose, first confirm the symbol and
its C signature, then wire it through jcc.

Confirm the symbol and signature:

1. Read the header in the downloaded archive — extract
   `~/.m2/repository/se/dykstrom/jcc/libjcc{bas,col}/<version>/libjcc…-<classifier>.<type>`
   and look in `include/` (COL: `jcccol.h`, `jcccol/core.h`, `jcccol/strings.h`,
   `jcccol/jcc_gc.h`) or `inc/` (BASIC: per-function headers, e.g. `chr.h`, `mid.h`):
   ```
   tar xzf ~/.m2/repository/se/dykstrom/jcc/libjcccol/0.4.0/libjcccol-0.4.0-macos-arm64.tar.gz
   ```
2. Confirm the exact exported symbol with `nm libjcc….a` (e.g. `_col_millis`). The GitHub
   source repos `dykstrom/libjccbas` / `dykstrom/libjcccol` hold the same headers and
   design notes (libjcccol `docs/ARCHITECTURE.md`).

Wire it into jcc (worked example: `millis` in COL):

1. **Library function** — add a `JF_*` constant to `LibJcc{Bas,Col}BuiltIns`:
   `new LibraryFunction(".millis", List.of(), I64.INSTANCE, new ExternalFunction("col_millis"))`.
   The `ExternalFunction` string must equal the exported symbol; arg/return types must
   match the C signature. An `I128` parameter is the exception: on Windows x86-64 the C
   function takes a pointer to the value, so the call needs a second constant with a
   `Ptr` parameter. See "Windows x86-64 passes an i128 argument to C by pointer" in
   `build.md`.
2. **Language built-in** — add a `BF_*` constant to `BasicSymbols` / `ColSymbols`
   (`new BuiltInFunction("millis", List.of(), I64.INSTANCE)`) and register it with
   `addFunction(...)` so the source-level name is callable and type-checked.
3. **Backend mapping** — map `BF_* → JF_*` in the language's `LlvmFunctions`
   implementation: `ColFunctions` for COL, `BasicFunctions` for BASIC
   (e.g. `addToLibraryMap(BF_MILLIS, JF_MILLIS)`).
4. Cover the new function with tests, mirroring the existing `*Functions`/codegen tests.

**Do not register a `JF_*` or `CF_*` constant with `addFunction`.** Only the `BF_*` built-in
belongs in the symbol table (step 2). Library-function names start with a dot, so no source
program can name them. The code generators hold the constants directly, and the LLVM backend
collects its `declare` lines from the emitted calls
(`AbstractLlvmCodeGenerator.getCalledFunctions`), not from the symbol table.

**A new overload can make an existing call ambiguous.** In COL, overload resolution picks the
candidate that needs the fewest casts, and a tie is an error. Adding `string(i128)` made
`string(x)` on an `i32` a tie between the `i64` and `i128` overloads. Add an overload
for the narrower type too, and map it with `addToInlineMap` to a call of the wider
overload with an explicit cast (`BF_STRING_I32` in `ColFunctions`). `addToLibraryMap`
does not work for it: `FunctionCallCodeGenerator` passes the arguments to a library
function as they are, without widening them.

BASIC weighs each cast instead of counting it (`BasicTypeManager.castCost`), but a tie is
still an error. A float argument to an integer parameter is the costliest cast, and it costs
less for an `INTEGER` parameter than for a `LONG` one. Without that difference, the `LONG`
overloads of `hex$` and `oct$` would make `hex$(x!)` a tie with the `INTEGER` overloads.

**A COL built-in cannot map to a library function that returns nothing.** COL has no
void type, and `addToLibraryMap` does not work for a `void` function:
`FunctionCallCodeGenerator` names a result register for every call, and a `void` call
defines none, so the register numbering would skip one. libjcccol 0.4.0 made
`col_randomize_i64` and `col_sleep_i64` return a value for this reason. A new libjcccol
function that a COL built-in calls should return one too.

**A test fixture must not be a constant's only reference.** A `JF_*`/`CF_*` constant used
only by a test is dead in the product, and an audit that greps for references without
separating test sources from production sources reports it as live. When a test needs a
function with a given signature, build a local `LibraryFunction` — `BasicTypeManagerTests`
defines `FUN_ABS` and `FUN_SIN` that way.

**Memory ownership (`Str` results).** On the LLVM backend a `Str`-returning function's result
is passed to `jcc_gc_register`, which takes ownership of the pointer and eventually `free()`s
it. Such a function must return a freshly heap-allocated block — never a pointer into
static/read-only memory, a caller-supplied buffer, or a shared cache — or the collector will
free memory it does not own. See the fresh-block contract in `docs/GarbageCollection.md`.

### Math built-ins: LLVM intrinsics and direct libm

COL's math built-ins do not go through the JCC runtime library. Their backend
mapping in `ColFunctions` targets one of two sources:

- **LLVM intrinsic** (preferred) — an `LF_*` constant in `LlvmBuiltIns` wrapping
  `llvm.<name>.<f32|f64>` (e.g. `BF_SIN_F64 → LF_SIN_F64`).
- **Direct libm** — a `CF_*` constant in `LibcBuiltIns` calling the C symbol
  (e.g. `BF_CBRT_F64 → CF_CBRT_F64` → `cbrt`), used only when LLVM has no
  intrinsic. `cbrt` is the only one left.

Prefer an intrinsic; fall back to direct libm only when none exists. A plain IR
instruction beats both where one has the right semantics: `fmod` is inlined to
`frem` rather than called (issue #99). These built-ins are LLVM-backend only, and
the available intrinsic set depends on the LLVM version (the project requires
Clang 20+).

## SINGLE and LONG in libjccbas 4.0.0

libjccbas 4.0.0 added the `SINGLE` (`float`) and `LONG` (`int32_t`) functions that BASIC calls:

| BASIC | Symbol |
|-------|--------|
| `str$` | `bas_str_f32`, `bas_str_i32` |
| `hex$`, `oct$` | `bas_hex_i32`, `bas_oct_i32` |
| `mks$`, `cvs` | `bas_mks_f32`, `bas_cvs_str` |
| `mkl$`, `cvl` | `bas_mkl_i32`, `bas_cvl_str` |

4.0.0 also changed three signatures in place. `bas_rnd` and `bas_timer` return `float`, and
`bas_rnd_f64(double)` became `bas_rnd_f32(float)`. So `rnd` and `timer` return `SINGLE`, as
in QuickBASIC. `bas_randomize_f64` and `bas_sleep_f64` still take a `double`.

## Functions that write in place in libjccbas 4.1.0

libjccbas 4.1.0 added `bas_lset`, `bas_rset` and `bas_mid_set`. They return nothing and write into a
buffer that the caller owns, unlike the other string functions, which return a new block. JCC calls
`bas_lset(dst, len, src)` (`JF_LSET`) to write to a fixed-length string, in an assignment, `SWAP` and `LINE INPUT`. It writes exactly `len` bytes
and no NUL, and `src` can be the same buffer as `dst`.

The `LSET`, `RSET` and `MID$` statements call `bas_lset`, `bas_rset` (`JF_RSET`) and `bas_mid_set`
(`JF_MID_SET`). `bas_mid_set(dst, dst_len, start, length, src)` stops the program with "Illegal function
call" when `start` is less than 1 or greater than `dst_len`, or when `length` is negative. It has no upper limit of 32767, so
`MidCodeGenerator` checks that limit. See "Statements that change a string in place" in `basic-language.md`.

## Strings with a zero byte

A BASIC string is a C string, so it ends at the first zero byte, and `len` calls `strlen`.
The strings that `mki$`, `mkl$`, `mks$` and `mkd$` return hold the raw bytes of the number,
so they often contain a zero byte. `len` and the other string functions stop at that byte,
so `len(mki$(0%))` is 0, not 8. `cvi`, `cvl`, `cvs` and `cvd` copy a fixed number of bytes
from the string, so `cvd(mkd$(2.77))` still returns 2.77, as `BasicCompileAndRunIT` checks.

## bas_read_line and console input (LINE INPUT)

`bas_read_line` (BASIC, `JF_READ_LINE`) reads one line from stdin and returns it with the
trailing newline stripped. Neither backend's `LINE INPUT` code generator prints a
newline after the call: when stdin is an interactive terminal the terminal echoes the
newline as the user types, so emitting one would produce a blank line. A consequence is
that the `LINE INPUT;` form's `inhibitNewline` flag has no effect — the terminal's echo
can't be suppressed from the generated program. Honoring it would require `bas_read_line` in
libjccbas to take over echo via terminal raw mode (`termios` / console mode), which is
not implemented.

## bas_sleep_f64 and SLEEP

`bas_sleep_f64` (BASIC `SLEEP`, `JF_SLEEP_F64`) suspends for the given number of seconds or
until a key is pressed. The keypress wait requires a real console: in the POSIX
libjccbas build (observed with 2.1.0 and re-confirmed with 2.2.0 on macOS) the call hangs
without one, regardless of what stdin is connected to — `< /dev/null` and `< /dev/zero`
both hang, while the same binary run under a pty returns on time. SLEEP therefore has no
integration test that *runs* the executable — it would hang the suite, not fail. Do not add
one while this holds.

What is covered instead: `BasicCompileAndRunIT.shouldCompileSleepWithoutRunningIt` compiles
and links every SLEEP argument form without running the result, which checks that clang
accepts the emitted IR and that the `bas_sleep_f64` declaration matches the exported symbol. It
is the one test in that suite with no `runAndAssertSuccess` call. The emitted call itself is
asserted in `BasicCodeGeneratorTests`.
