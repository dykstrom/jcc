# Build and code quality

Maven multi-module build. Shared plugin declarations live in the parent POM's
`<build><plugins>` so every module — and any future one — inherits them
automatically. Child POMs declare only module-specific plugins:
`antlr4-maven-plugin` in the grammar modules (assembunny, basic, col, tiny), and
`maven-dependency-plugin` / `maven-antrun-plugin` / `maven-assembly-plugin` plus a
`maven-jar-plugin` `Main-Class` override in `jcc-compiler`. When adding a module,
do not re-declare the shared plugins.

## Enforcer

`maven-enforcer-plugin` runs on every module with seven rules:
`requireMavenVersion [3.9.0,)`, `requireJavaVersion [25,)`,
`banDuplicatePomDependencyVersions`, `reactorModuleConvergence`,
`requireProfileIdsExist`, `requireNoRepositories`, `dependencyConvergence`.

`reactorModuleConvergence` makes a phase-based build of a single module fail:
`mvn -pl jcc-compiler test` stops at "Rule 3 ... failed with message: Module
parents have been found which could not be found in the reactor", before
compiling anything. The message names neither the enforcer's constraint nor the
fix. Run phase builds from the root reactor (`mvn -Dtest=JccTests test`), or add
`-am` so the parent POM is in the reactor. Invoking a plugin goal directly is
unaffected — `mvn -pl jcc-compiler dependency:copy-dependencies` and
`mvn -pl jcc-compiler failsafe:integration-test ...` both work, because no
lifecycle phase runs, so the enforcer's `enforce` execution never fires.

## Use `install`, not `verify`

`install` runs everything `verify` does — failsafe's `integration-test` and `verify`
goals, `checkstyle:check` and `spotbugs:check` all bind at or before the `verify`
phase — and then writes each module's jar to `~/.m2`. That last step matters:
`jcc-compiler`'s integration tests resolve the other modules from `~/.m2`, and so does
the `dependency:copy-dependencies` refresh a hand-run `java -jar` needs. Stopping at
`verify` leaves both resolving the previous `install`'s jars, so the full test suite can
pass on a change the jar does not contain — seen as the compiler printing a diagnostic
that had already been reworded, immediately after `mvn clean verify` reported success.

The CI workflows run `mvn -B verify`, which does not hit this: a fresh checkout has no
earlier `install` to go stale against, and CI never runs the jar by hand.

## Checkstyle

Google-based config at `config/checkstyle/checkstyle.xml` (120-column lines,
4-space indentation). Bound to the `verify` phase and **blocking**
(`failOnViolation=true`): error-severity violations fail the build. Warning-severity
checks are only reported (the plugin's `violationSeverity` defaults to `error`).

Most checks are warning severity. A few are error severity: `NeedBraces`,
`OneStatementPerLine`, `CyclomaticComplexity` (max 10), `EmptyCatchBlock`,
`RedundantImport`, `UnusedImports`. `NeedBraces` is suppressed inside `equals()` methods
(IntelliJ generates brace-less guard clauses there).

The two import checks are error severity while `AvoidStarImport` is only a warning: an
unused or duplicated import is unambiguous and mechanical to remove, whereas the star
imports are deliberate (`CompilerFactory` resolves `CodeGenerator` through one). Note
what they do *not* cover: `includeTestSourceDirectory=false`, and Checkstyle reads Java
only, so unused imports in the Kotlin test sources are caught by neither. `UnusedImports`
leaves `processJavadoc` at its default of `true`, so an import referenced only from a
`{@link}` counts as used.

`CyclomaticComplexity` errors in dispatch-heavy methods are fixed by replacing
`instanceof` chains with map dispatch keyed by exact class
(`BasicSemanticsParser.statementParsers`, `ColFunctions`,
`DefaultAstExpressionOptimizer.components`) or by extracting
helper methods. A pattern-matching `switch` does not reduce the score by
itself: checkstyle counts each `case` label as a decision point
(`switchBlockAsSingleDecisionPoint` is not set), so a 15-case switch scores 16.
Switches only fixed methods with few branches (`BasicCodeGenerator.containsReturn`,
`BasicCodeGenerator.updateStatement`). Class-keyed maps match exact
classes only: register every concrete subclass (e.g. all three
`Def*Statement` classes), since an unregistered type falls through to the
default behavior without an error.

The plugin resolves the config via
`${maven.multiModuleProjectDirectory}/config/checkstyle/checkstyle.xml`. The empty
`.mvn/` directory at the repo root exists only to anchor that property so the path
resolves from any module — do not delete it.

## SpotBugs

`spotbugs-maven-plugin` runs the `check` goal at the `verify` phase on every module,
with `effort=Max`, `threshold=Medium`, core detectors only. It is **blocking**
(`failOnError=true`): any finding not suppressed by the exclude filter fails the build.
`includeTests=false`, so only main classes (all Java; Kotlin is test-only) are analyzed.

Because the build is blocking, the exclude filter at `config/spotbugs/exclude.xml`
(wired via `excludeFilterFile` in the parent POM) carries the project's accepted
exceptions. Adding hand-written code that trips a new pattern will fail the build until
the bug is fixed or the pattern is deliberately added to the filter. Current exclusions:

- All findings in the ANTLR-generated lexers/parsers/visitors
  (`<Grammar>Lexer/Parser/Visitor/BaseVisitor` under `target/generated-sources`) —
  not hand-written source.
- `OBL_UNSATISFIED_OBLIGATION` on `CompilerFactory` — the source stream's ownership is
  transferred to the returned compiler; `create` only guards the construction-failure
  path, and SpotBugs cannot follow the transfer.
- `EQ_DOESNT_OVERRIDE_EQUALS` on `ArrayDeclaration` — declarations are intentionally
  identified by name+type; subscripts are rewritten across compiler phases, so they are
  not part of identity.
- `EI_EXPOSE_REP` / `EI_EXPOSE_REP2` (project-wide) — AST nodes, symbol tables, code
  containers, and function metadata pass collection/array references around rather than
  defensively copying them. Intentional in a single-threaded compiler; copying at every
  getter/constructor would add cost and churn for no real safety benefit.
- `ME_ENUM_FIELD_SETTER` (project-wide) — the global-options singletons (`GcOptions`,
  `OptimizationOptions`) expose setters that mutate their fields, by design.
- `EQ_COMPARETO_USE_OBJECT_EQUALS` on `se.dykstrom.jcc.common.types.*` — the numeric
  type classes (`F32`, `F64`, `I8`, `I32`, `I64`, `I128`) are field-less singletons whose
  inherited `compareTo` (from `FloatType`/`IntegerType`) orders by `bits()`, family-scoped
  with unique widths, so identity `equals` is already consistent with it.
- `CT_CONSTRUCTOR_THROW` (project-wide) — constructors that validate their arguments
  can throw. SpotBugs 4.10 reported 82 of these. Finalization is deprecated for removal
  (JEP 421), and jcc never loads untrusted subclasses.

These exclusions took the analysis from a ~155-finding baseline to zero, after which the
build was switched from report-only to blocking.

## Releases

Releases are cut by pushing a `v<version>` tag (e.g. `v0.11.0`) on `master`.
`.github/workflows/release.yml` then runs a `verify-branch` guard (the tag must be
an ancestor of `origin/master`), builds the distribution on all six platforms with
`mvn -B package`, runs a smoke test on each unpacked archive, and publishes a GitHub Release named with the version only
(leading `v` stripped), attaching one archive per platform (`.zip` for Windows,
`.tar.gz` for Linux/macOS).

The release build uses `mvn package`, not `verify`. Failsafe binds to
`integration-test`, which runs after `package`, so the release runners never compile
or run a test program and need no Clang. For the same reason, the release smoke test
runs only `jcc --version` and `jcc -S examples/basic/hello.bas`, because `-S` does not
call Clang. The smoke test in `linux.yml`, `macos.yml` and `windows.yml` also compiles
and runs `hello.bas` with the job's Clang.

Two couplings fail silently if broken:
- The maven-release-plugin `<tagNameFormat>v@{project.version}</tagNameFormat>` in
  the parent POM must match the workflow's `v*` trigger. Change one without the
  other and `release:perform` produces a tag that never triggers a release.
- Tag-triggered workflows run the workflow file as it exists at the tagged commit.
  `release.yml` must be present on `master` for a release to fire.

## The distribution bundles a jlink Java runtime

Users install only Clang. Each archive carries a Java runtime in `runtime/`, so the
archive works only on the OS and CPU it was built on. The `jlink-runtime` execution of
`maven-antrun-plugin` in `jcc-compiler/pom.xml` builds it in `prepare-package`, before
the assembly in `package` reads `target/runtime`. It runs the `jlink` of the JDK that
runs Maven, so the runtime has that JDK's version, vendor and platform. On Windows
arm64 that is Microsoft OpenJDK (see below).

The runtime contains only `java.base`, because `jdeps --print-module-deps` on the
distribution's `lib/` jars prints only `java.base`. A new dependency on another JDK
module, such as `java.logging`, must be added to `--add-modules`. The build does not
fail without it: `jcc` fails at run time with `NoClassDefFoundError`. The smoke test
step in CI runs the unpacked distribution and catches this if the code path runs.

The `maven-jlink-plugin` is not used, because it needs modular jars, and the JCC jars
have no `module-info`. The assembly sets no `fileMode` on `runtime/`, so the archiver
keeps the file modes from disk. On Linux and macOS, `runtime/lib/jspawnhelper` must
stay executable, because the JVM uses it to start Clang.

The `jcc` and `jcc.bat` launchers always run `runtime/bin/java` and ignore `JAVA_HOME`
and `java` on the path. A hand-run `java -jar` of `jcc-compiler/target/jcc-compiler-*.jar`
still uses the JDK on the path.

## A same-repo pull request's checks are skipped by design

`linux.yml`, `macos.yml` and `windows.yml` trigger on `push` to every branch and on
`pull_request` to `master` and `dev`. Each build job then guards itself with

    if: github.event_name != 'pull_request' || github.event.pull_request.head.repo.full_name != github.repository

so a pull request from a branch in this repository builds once, on the push, not twice.
The `pull_request` run still appears, and completes with conclusion `skipped`.

So `gh run list --branch <branch>` shows six rows per commit: three `push` runs carrying
the result, and three `pull_request` runs that are always `skipped`. Read the `push` rows.
Filter on `event == "push"` when waiting for a branch to go green, or the three skipped
runs answer first and look like a finished build. A pull request from a fork is the
opposite case: it has no push run in this repository, and its `pull_request` runs are the
result.

## Clang is required from the integration-test phase on

Failsafe runs every integration test, in every build. There is no tag and no profile
gating them — the `LLVM` JUnit tag and the `llvm-tests` profile existed to separate
the LLVM tests from the Windows-only FASM ones, and went with the FASM backend. So
`mvn verify` and `mvn install` need Clang 20+, except 22, on the path, while `mvn test` and
`mvn package` do not.

Surefire has no `groups`/`excludedGroups` configuration, so a unit test that must not
need Clang has to avoid the assembler step itself. `JccTests` drives the full
`Jcc.run()` pipeline, so every one of its tests passes `-fsyntax-only`, which stops
after semantic analysis and invokes no external tool. Its assertions are JCC
diagnostics (from the semantics parser) and JCC's own CLI output, none of which
need a toolchain. Keep it that way: no test in `JccTests` may run `clang`.

`-S` also invokes no external tool: `Assembler.assemble` writes the `.ll` file and
returns when `compileOnly` is set. A CLI test that genuinely needs the toolchain
belongs in `JccIT` (see `JccIT.optionOutputFilename`, which covers `-o` end to end).

## Windows needs a UCRT mingw-w64 Clang

An MSVC-targeting Clang — what Chocolatey's `llvm` package and
`egor-tensin/setup-clang` install — cannot link jcc's output, and says so
unhelpfully: `lld-link: error: could not open 'jccbas.lib'` (under MSVC
`-ljccbas` means `jccbas.lib`, but the published archive is `libjccbas.a`) and
`lld-link: error: undefined symbol: scanf` (the UCRT provides `scanf` as a
header inline, not an exported symbol, and jcc emits a bare `declare`).

The mingw environment must also be UCRT-based, not msvcrt. Since 3.0.0,
libjccbas ships only a UCRT-built `libjccbas.a` on Windows; the msvcrt-linked
`.dll` that FASM used is gone. On MSYS2 `MINGW64`, `printf`
writes `1.#INF00` where C99 says `inf`.

CI downloads a pinned llvm-mingw ucrt release (`LLVM_MINGW_RELEASE` in
`windows.yml`) for x86-64 and arm64, and puts its `bin` on the path; the
directory also holds the runtime DLLs the test programs load. CI used
`msys2/setup-msys2` until MSYS2 moved to Clang 22, which miscompiles `become`
(next section) and has no older Clang to pin. `docs/LLVM.md` points users at
the same llvm-mingw releases.

## Intel macOS CI takes Clang from conda-forge

Homebrew ships no Intel macOS bottles for any LLVM formula, so `brew install llvm@20`
on `macos-15-intel` builds LLVM from source and runs until the job times out. The
log shows nothing meanwhile, because the `grep` that filters brew's output buffers it.
`macos.yml` therefore installs Clang 20 from conda-forge with
`mamba-org/setup-micromamba` on x86_64, and keeps Homebrew on arm64. The conda-forge
Clang has no default sysroot, so the job sets `SDKROOT` to the Xcode SDK; without it
the link fails to find `libSystem`.

## Clang 22 miscompiles musttail calls with stack arguments

Clang 22 (verified on 22.1.8) emits no store for a stack-passed argument of a
`musttail` call on x86-64: the callee reads whatever the caller was passed in
that slot. COL's `become` is lowered to `musttail`, so a `become` callee with
more than 4 parameters on Win64, or more than 6 on SysV, silently computes
garbage. `bigint.col` hit it on Windows x86-64: every digit loop came back empty.
Clang 20, 21 and 23 are correct, and arm64 has 8 register arguments.

A plain `tail call` under `tailcc` is unaffected and still runs in constant
stack, so lowering `become` to `tail` would work around it; that would amend ADR
0001 and was not done. Instead `Assembler` runs `clang --version` when the IR
contains `musttail call`, and prints a warning if the major version is 22.
Apple clang is skipped, since its version numbers do not follow LLVM's.

## Clang miscompiles an i128 argument of a tailcc call

Two Clang bugs break an `i128` argument of a `tailcc` call, and every supported
Clang has at least one of them:

- On arm64 Linux and Windows at `-O0`, a `tailcc` tail call puts the halves of
  each `i128` in registers `x0`, `x2`, `x4` and `x6`, and the callee reads
  `x0` to `x3`. A `become` with `i128` arguments then computes garbage. The fix,
  llvm-project pull request 213811, is not merged.
- On x86-64, a `tailcc` call with an `i128` argument on the stack leaves the
  stack pointer 16 bytes off (llvm-project issue 105223). The fix is in LLVM 24.

jcc avoids both by passing an `i128` to a `tailcc` function as two `i64` values,
see ADR 0019 and the calling convention section of `code-generation.md`.
`ColCompileAndRunIT.shouldComputeWithI128` covers the register case and
`shouldPassI128ArgsOnStack` the stack case. The first bug does not show on an
arm64 Mac. To see it there, compile the `.ll` file with
`clang --target=aarch64-linux-gnu -O0 -S` and read the registers that the tail
call loads.

## Windows x86-64 passes an i128 argument to C by pointer

On Windows x86-64, a C function takes an `__int128` argument as a pointer to the
value. The caller stores the value in memory and passes the address in one
register. An `i128` argument in LLVM IR is not lowered that way: Clang puts it in
two registers, `RCX` and `RDX`. A call such as
`call ptr @col_string_i128(i128 %x)` therefore links, runs, and makes the callee
read a garbage address. Every other supported platform, Windows arm64 included,
passes the value itself, and the IR call is correct there.

`col_string_i128` in libjcccol is the only C function that jcc calls with an
`i128`. `ColFunctionCallCodeGenerator` handles it. When
`OsUtils.isWindows() && OsUtils.isX86_64()` is true, it stores the argument in
one `i128` stack slot per function, and calls `JF_STRING_I128_PTR`, which
declares the parameter as `ptr`. The slot is a local in the symbol table, so
its `alloca` is at function entry, and a call in a loop does not grow the stack.
`ColCodeGenerator` has a constructor that takes the choice as a boolean, so a
unit test on any platform can check both forms.

A new library function with an `i128` parameter needs the same treatment. The
shared `FunctionCallCodeGenerator` does not apply it. A library function that
returns an `i128` follows a different Windows x86-64 rule, which jcc does not
handle, and nothing in libjcccol returns one.

To see the Windows IR on another platform, run the compiler with
`java -Dos.name=Windows -Dos.arch=amd64 -jar ... -S program.col`, and read the
assembly as the section on reproducing x86-64 code generation describes.

## Windows arm64 uses Microsoft OpenJDK

Temurin publishes no JDK 25 for Windows arm64. The Windows arm64 matrix entries in
`windows.yml` and `release.yml` set `java-distribution: microsoft`, and the
`Set up JDK 25` step reads `${{ matrix.java-distribution || 'temurin' }}`. Every other
platform uses Temurin. A pull request never runs `release.yml`, so a mistake in its
copy shows up only when a release tag is pushed. See
[ADR 0013](../adr/0013-java-25-minimum-jdk.md).

## Reproducing x86-64 code generation on an arm64 Mac

Clang can show Win64 assembly for any `.ll` file that `-S` writes:
`clang -S --target=x86_64-w64-windows-gnu -o - program.ll`. To run x86-64 code,
compile with `--target=x86_64-apple-macos13 -isysroot "$(xcrun --show-sdk-path)"`
and start the binary with `arch -x86_64`, which runs it under Rosetta. Without
`-isysroot`, the link fails with `library 'System' not found`. This only works for
IR that needs neither runtime library, because the `libjccbas.a` and `libjcccol.a`
that the build downloads on an arm64 Mac contain arm64 code only.

## Running the build on Linux from a Mac

The full build runs in a Linux container, for example under colima. On an arm64 Mac,
this covers linux-arm64 only. Use the `maven:3-eclipse-temurin-25` image, and set up
the container as follows:

- Install Clang 20 with `apt-get install clang-20`, and link `/usr/bin/clang-20` as
  `clang`. The package installs only the versioned name.
- Mount the repo read-only, and copy it into the container without the `target`
  folders. The container build then leaves the Mac's build output alone.
- Give the container its own Maven repository, such as a named volume at `/root/.m2`.
  Otherwise the container's `install` replaces the module jars in the Mac's `~/.m2`.

```
docker run --rm -i --entrypoint bash -v "$PWD":/src:ro -v jcc-linux-m2:/root/.m2 \
    maven:3-eclipse-temurin-25 -s < linux-build.sh
```

Here `linux-build.sh` installs Clang, runs `rsync -a --exclude target /src/ /work/`,
and runs `mvn -B clean install` in `/work`.

## Global options leak between tests in a shared JVM

`OptimizationOptions` and `GcOptions` are enum singletons (`INSTANCE`) with mutable fields.
`OptimizationOptions.INSTANCE.level` defaults to 0 and gates the whole AST optimizer:
`DefaultAstOptimizer.program` returns the program unchanged unless the level is at least 1.

Two kinds of test set it. A few set the field directly in `@BeforeEach`
(`DefaultAstOptimizerTests`, `BasicAstOptimizerTests`, `BasicCodeGeneratorOptimizationTests`,
`BasicCodeGeneratorOptimizationTests`). The ones that matter more set it *indirectly*: `Jcc`
itself assigns the level from the `-O` flag while parsing arguments, so every integration test that
compiles with `-O1`, for example through `compileAndRunAtEachLevel`, leaves the
optimizer enabled behind it. Each of those classes now resets the level in an `@AfterEach`; for the
integration tests the reset lives once in `AbstractIntegrationTests`, so it also covers any future
IT that passes an `-O` flag.

Maven hides the leak either way. Surefire forks a JVM per module, and its default includes
(`**/*Tests.java`) leave the `*IT` classes to failsafe, which forks again — so a level set by a
`jcc-compiler` IT can never reach a `jcc-basic` unit test. IntelliJ IDEA runs a whole-project
selection in one JVM and includes the `*IT` classes. A test that depends on the optimizer being off
therefore passed under `mvn clean verify` and failed in IDEA on identical code: that is how
`AssembunnyCompilerTests.shouldCompileOk` failed, because the optimizer rewrites `cpy` (see
`code-generation.md`). `mvn` cannot reproduce it; one JVM over all modules' test classpaths can.

So a green `mvn test` does not mean the suite is order-independent, and a test that reaches a global
option through `Jcc` rather than by assignment leaks it just the same.

## Failsafe reports outlive the run that wrote them

`target/failsafe-reports/<class>.txt` is written only when that class is selected and runs, and no
run deletes an earlier file. A scoped run — `-Dit.test=...` — therefore leaves the reports of every
class it did not select in place, so a green build without `clean` can sit next to failing reports
from an earlier run. Take the result from Maven's summary, not from aggregating the report files.

## Syntax tests belong in the visitor test classes

A `*SyntaxVisitorTests` class runs the generated parser and then compares the AST, so a parser test
with the same input adds nothing. Test valid syntax there. Use a `*ParserTests` class in
`jcc-basic` or `jcc-assembunny` for input that must be rejected, for error messages and recovery,
and for valid syntax that no visitor test covers. COL has no visitor test classes. Its
`ColSyntaxParser*Tests` compare the AST themselves.

## Integration tests run in parallel

Failsafe runs the IT classes in several JVMs at once: `forkCount` is `0.5C`, one JVM for every two
cores. Most of the time of an IT goes to the first launch of a newly linked executable, about 140 ms
on macOS against about 50 ms for Clang and the linker, and that parallelizes well.

The tests share the `target` folder, so an IT must not write to a fixed path there.
`AbstractIntegrationTests` puts the process id in the name of the compiled program, and
`createSourceFile` creates a unique source file. Tests in one class still run one at a time, since
`OptimizationOptions` is global to the JVM. The slowest class therefore sets the lower bound for the
whole run.

The same cost is a reason to compile few programs. Put related cases in one program, and run one
executable with different input or arguments, as `assertIllegalFunctionCalls` does. Keep a separate
program for a test that depends on the state of the whole program, such as the first use of a
variable, an exit value, or the garbage collector.

To run the ITs again without a build, run
`mvn -pl jcc-compiler failsafe:integration-test failsafe:verify` after a `mvn clean install`. Add
`-DforkCount=1` to run one class at a time.

## Integration-test process harness

`ProcessUtils.setUpProcess` (in `jcc-base`) starts each compiled test program,
then drains its combined stdout/stderr on a background daemon thread while
`waitFor` blocks; `readOutput` returns the captured buffer afterward. The
draining must stay concurrent. If a change reads output only after `waitFor`
returns, a program that writes more than the OS pipe buffer (~4 KB on Windows
anonymous pipes) blocks on `write` and never exits, so `waitFor` times out and
the test fails with "Process is still alive". This surfaces only on the
IT paths, not on CI, and depends on output volume — e.g. a `-print-gc` GC log
crossing 4 KB. The same harness backs `Assembler`.

A timeout in that harness must not be silent. `startAndWait` bounds the wait at
`PROCESS_TIMEOUT_MILLIS` (30 s); on expiry it destroys the process *and its
descendants* — a hung tool may itself be blocked on a child, and
`destroyForcibly` alone does not reach one — drops the output capture, and throws
`TimeoutException`. Cleanup happens there because no `Process` is returned, so the
caller's `finally { tearDownProcess }` never runs. `Assembler`
translates it into a `JccException` naming the configured executable
and the bound (`clang timed out after 30 seconds`), reported as `jcc: error: …` with
exit code 1. `readOutput` keeps a separate, shorter `DRAIN_TIMEOUT_MILLIS` (10 s)
join bound, which is safe because the process has provably exited by then, so EOF
arrives at once.

A `Process` returned by `setUpProcess` is thus guaranteed to have exited, and callers
rely on that: they call `exitValue()` directly, with no liveness check. Do not
discard the `waitFor` result (issue #90).

`AbstractIntegrationTests.assertOutput` compares line by line after
`dropLastWhile { it.isEmpty() }`, so trailing empty lines are invisible to it: a test whose
program's last output is a blank line fails with "Number of lines differ" no matter what it
expects. Order the program's output so a blank line is never last. Each comparison is
`startsWith`, not equality, so an expected line matches any longer actual line with that prefix.

`runAndAssertSuccess(input, …)` writes its stdin with `Files.write(path, List<String>)`, which
newline-terminates every element, so it cannot express input whose final line has no trailing
newline. A read-loop test written with it never exercises the unterminated-final-line case, and
passes regardless. Use `runAndAssertSuccessWithRawInput`, which takes the whole stdin as one
string written with `Files.writeString`.

## Examples are packaged, and almost none are compiled

`jcc-compiler/pom.xml` copies `src/examples` into the distribution as a resource
(`<directory>src/examples</directory>`, target path `../examples`). Almost nothing compiles them:
`./regression_test` is broken until it is rewritten to diff `.ll` files, and `ColExamplesIT` runs
only ten COL examples: `letter_frequency.col`, `units.col`, `other_units.col`, `constants.col`,
`bigint.col`, `i128_factorials.col`, `strings.col`, `dice.col`, `sum.col` and `countdown.col`. It compiles and runs each at the default `-O0` and again at `-O1`, because the AST
optimizer runs only at `-O1` and above. So `docs/system/col-language.md`'s
claim that every example "must compile" is a convention, not something enforced — an example can rot
without any build failing. Verify a changed or added example by hand with the `Run compiler` command
in `AGENTS.md`. The only BASIC examples that a test runs are `fixed_strings.bas` and
`title_case.bas`, in `BasicExamplesIT`, also at both levels. The COL example `echo.col` is the most exposed, being the
uncovered example that depends on libjcccol's string functions.

Add coverage for another example in `ColExamplesIT` or `BasicExamplesIT`. Both read the shipped file
and hand the lines to `createSourceFile`, so the compiler writes its `.ll` into
`target` rather than beside the source, where `src/examples` is not gitignored. A new test must wrap
its body in `forEachLevel`, so that the example is tested at both levels.

An example can show a compile error only as a commented-out line, because every example must
compile. `units.col` writes the failing call as `// <code>  // error: <message>`.
`ColCompilerTests.shouldRejectTransposedArgumentsInUnitsExample` removes the comment from that line,
compiles the file and checks that the error contains `<message>`. The quoted message therefore
cannot drift from what the compiler reports. Follow the same pattern for another example that
quotes an error.

## Kotlin incremental compilation is disabled

The parent POM pins `kotlin.compiler.incremental` to `false`. When it was enabled,
scoped `mvn -pl ...` runs repeatedly left stale, partial test-classes behind
(tests failing with `NoClassDefFoundError` for a test base class, or test runs
silently discovering no tests at all). Do not re-enable it.
