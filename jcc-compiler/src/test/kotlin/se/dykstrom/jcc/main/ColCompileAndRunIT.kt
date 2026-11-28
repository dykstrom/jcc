/*
 * Copyright (C) 2025 Johan Dykstrom
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package se.dykstrom.jcc.main

import org.junit.jupiter.api.Test
import se.dykstrom.jcc.main.Language.COL

/**
 * Compile-and-run integration tests for COL.
 *
 * @author Johan Dykstrom
 */
class ColCompileAndRunIT : AbstractIntegrationTests() {

    @Test
    fun shouldPrintlnLiteral() {
        val source = listOf(
            "call println(7)",
            "call println(-7)",
            "call println(5.3)",
            "call println(-5.3)",
            "call println(true)",
            "call println(false)",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "7",
                "-7",
                "5.300000",
                "-5.300000",
                "true",
                "false",
            ),
        )
    }

    @Test
    fun shouldPrintlnLiteralsWithTypeSuffix() {
        val source = listOf(
            "call println(17i32)",
            "call println(17i64)",
            "call println(-2147483648i32)",
            "call println(10_000i32)",
            "call println(17f32)",
            "call println(17f64)",
            "call println(1.5f32)",
            "call println(1.5f64)",
            // 5.3 is not exactly representable in single precision, so the compiler
            // must round it to the nearest float (5.30000019...) to emit a valid LLVM
            // constant. The expected output still reads "5.300000" because printf's
            // %f prints six decimals, which hides the rounding error.
            "call println(5.3f32)",
            "call println(1E9f32)",
            "call println(1E9f64)",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "17",
                "17",
                "-2147483648",
                "10000",
                "17.000000",
                "17.000000",
                "1.500000",
                "1.500000",
                "5.300000",
                "1000000000.000000",
                "1000000000.000000",
            ),
        )
    }

    @Test
    fun shouldPassLiteralsWithTypeSuffixToFunctions() {
        val source = listOf(
            "fun sumI32(a as i32, b as i32) -> i32 := a + b",
            "fun sumF32(a as f32, b as f32) -> f32 := a + b",
            "call println(sumI32(17i32, 18i32))",
            "call println(sumF32(1.5f32, 5.3f32))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "35",
                "6.800000",
            ),
        )
    }

    @Test
    fun shouldPrintlnExpressions() {
        val source = listOf(
            // Arithmetic operators
            "call println(1 + 2 + 3)",
            "call println(7 - 3 - 10)",
            "call println(10_000 - 1_000)",
            "call println(0b00010)",
            "call println(0xfe)",
            "call println(0.99)",
            "call println(1E9)",
            "call println(1 * 2 * 3)",
            "call println(10.0 / 2.0)",
            "call println(10 div 3)",
            "call println(10 mod 3)",
            "call println(10 * -(10 - 2))",
            // Bitwise operators
            "call println(6 & 3)",
            "call println(6 | 3)",
            "call println(6 ^ 3)",
            "call println(~0)",
            // Relational operators
            "call println(0 == 1)",
            "call println(24 == 24)",
            "call println(2.345 == 2.345)",
            "call println(0 != 1)",
            "call println(0 < 1)",
            "call println(0 <= 1)",
            "call println(0 > 1)",
            "call println(0 >= 1)",
            "call println(1.0 >= 1.0)",
            "call println(true == false)",
            "call println(true != false)",
            // Logical operators
            "call println(true and false)",
            "call println(false and true)",
            "call println(0 > -1 and -1 > -2)",
            "call println(true or false)",
            "call println(false or true)",
            "call println(false xor false)",
            "call println(false xor 1 != 0)",
            "call println(not false)",
            "call println(not (1.0 > 0.5))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            // Arithmetic operators
            "6",
            "-6",
            "9000",
            "2",
            "254",
            "0.990000",
            "1000000000.000000",
            "6",
            "5.000000",
            "3",
            "1",
            "-80",
            // Bitwise operators
            "2",
            "7",
            "5",
            "-1",
            // Relational operators
            "false",
            "true",
            "true",
            "true",
            "true",
            "true",
            "false",
            "false",
            "true",
            "false",
            "true",
            // Logical operators
            "false",
            "false",
            "true",
            "true",
            "true",
            "false",
            "true",
            "true",
            "false",
        ))
    }

    @Test
    fun shouldPrintlnNestedLogicalAnd() {
        val source = listOf(
            "call println(foo(3, i32(0)))",
            "",
            "fun foo(a as i64, dummy as i32) -> i64 :=",
            "  if (a > 0 and true) and (if a < 3 then true else false) then",
            "    if a == 1 then",
            "      foo(a - 1, println(10))",
            "    else",
            "      foo(a - 1, println(20))",
            "  else",
            "    if a == 0 and 0 == a then",
            "      -1",
            "    else",
            "      foo(a - 1, println(30))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "30",
            "20",
            "10",
            "-1"
        ))
    }

    @Test
    fun shouldPrintlnNestedLogicalOr() {
        val source = listOf(
            "call println(bar(4, i32(0)))",
            "",
            "fun bar(a as i64, dummy as i32) -> i64 :=",
            "  if a == 0 then",
            "    -1",
            "  else if (a < 2 or  false) or (a > 3 or false) then",
            "    if a == 1 then",
            "      bar(a - 1, println(10))",
            "    else",
            "      bar(a - 1, println(40))",
            "  else if a == 3 or a == 3 then",
            "    bar(a - 1, println(30))",
            "  else",
            "    bar(a - 1, println(20))"
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "40",
            "30",
            "20",
            "10",
            "-1"
        ))
    }

    @Test
    fun shouldCallIntrinsicFunctions() {
        val source = listOf(
            // Rounding
            "call println(ceil(3.7))",
            "call println(ceil(f32(3.7)))",
            "call println(floor(3.7))",
            "call println(floor(f32(3.7)))",
            "call println(round(3.7))",
            "call println(round(f32(3.7)))",
            "call println(round(-3.7))",
            "call println(round(f32(-3.7)))",
            "call println(trunc(3.7))",
            "call println(trunc(f32(3.7)))",
            "call println(trunc(-3.7))",
            "call println(trunc(f32(-3.7)))",
            // Math
            "call println(abs(-5))",
            "call println(abs(i32(-5)))",
            "call println(abs(-3.3))",
            "call println(abs(f32(-3.3)))",
            "call println(max(3, 9))",
            "call println(min(3, 9))",
            "call println(max(3.88, 3.87))",
            "call println(min(-0.3, -0.7))",
            "call println(sqrt(4.0))",
            "call println(sqrt(f32(4.0)))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(
            listOf(),
            listOf(
                // Rounding
                "4.000000",
                "4.000000",
                "3.000000",
                "3.000000",
                "4.000000",
                "4.000000",
                "-4.000000",
                "-4.000000",
                "3.000000",
                "3.000000",
                "-3.000000",
                "-3.000000",
                // Math
                "5",
                "5",
                "3.300000",
                "3.300000",
                "9",
                "3",
                "3.880000",
                "-0.700000",
                "2.000000",
                "2.000000",
            ),
        )
    }

    @Test
    fun shouldCallMathFunctions() {
        val source = listOf(
            // Group 1 + 2 intrinsics
            "call println(pow(2.0, 10.0))",
            "call println(pow(f32(2.0), f32(10.0)))",
            "call println(sin(0.0))",
            "call println(cos(0.0))",
            "call println(tan(0.0))",
            "call println(atan(0.0))",
            "call println(exp(0.0))",
            "call println(log(1.0))",
            "call println(exp2(3.0))",
            "call println(log2(8.0))",
            "call println(log10(1000.0))",
            "call println(fma(2.0, 3.0, 4.0))",
            "call println(muladd(2.0, 3.0, 4.0))",
            "call println(muladd(f32(2.0), f32(3.0), f32(4.0)))",
            // Group 3 libm
            "call println(cbrt(27.0))",
            "call println(cbrt(f32(27.0)))",
            // fmod is inlined to frem, not a libm call, but its value is fmod's
            "call println(fmod(10.0, 3.0))",
            "call println(fmod(f32(10.0), f32(3.0)))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "1024.000000",
                "1024.000000",
                "0.000000",
                "1.000000",
                "0.000000",
                "0.000000",
                "1.000000",
                "0.000000",
                "8.000000",
                "3.000000",
                "3.000000",
                "10.000000",
                "10.000000",
                "10.000000",
                "3.000000",
                "3.000000",
                "1.000000",
                "1.000000",
            ),
        )
    }

    @Test
    fun shouldCallFmaWithRuntimeArguments() {
        // fma is the one math built-in whose arguments must be opaque to the compiler.
        // llvm.fma with constant arguments is constant-folded by SelectionDAG even at
        // -O0, so a literal call never reaches libm's fma or fmaf — which x86-64 does
        // need, having no FMA instruction in jcc's SSE4.1 baseline (ADR 0005). Reading
        // the operand lengths off stdin keeps the call opaque at every -O level while
        // keeping the expected output fixed: fma(2, 3, 4) == 2 * 3 + 4.
        val source = listOf(
            "val a := f64(len(readln()))",
            "val b := f64(len(readln()))",
            "val c := f64(len(readln()))",
            "call println(fma(a, b, c))",
            "val x := f32(len(readln()))",
            "val y := f32(len(readln()))",
            "val z := f32(len(readln()))",
            "call println(fma(x, y, z))",
            "call println(muladd(a, b, c))",
            "call println(muladd(x, y, z))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(
            listOf("ab", "abc", "abcd", "ab", "abc", "abcd"),
            listOf("10.000000", "10.000000", "10.000000", "10.000000"),
        )
    }

    @Test
    fun shouldPrintlnIfExpression() {
        val source = listOf(
            "call println(if true then 7 else 13)",
            "call println(if false then 7 else 13)",
            "call println(if 0 != 1 then 7 else 13)",
            "call println(if 0 == 1 then 7 else 13)",
            "call println(if floor(3.9) < 4.0 then ceil(3.9) else trunc(3.9))",
            "call println(if true then (if false then 1 else 2) else (if false then 3 else 4))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "7",
                "13",
                "7",
                "13",
                "4.000000",
                "2",
            ),
        )
    }

    @Test
    fun shouldPrintlnNestedIfExpressionInFunction() {
        val source = listOf(
            "call println(foo(3, i32(0)))",
            "",
            "fun foo(a as i64, dummy as i32) -> i64 :=",
            "  if a < 0 then",
            "    -1",
            "  else if a < 2 then",
            "    if a == 0 then",
            "      foo(a - 1, println(10))",
            "    else",
            "      foo(a - 1, println(11))",
            "  else",
            "    if a == 2 then",
            "      foo(a - 1, println(12))",
            "    else",
            "      foo(a - 1, println(13))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "13",
            "12",
            "11",
            "10",
            "-1"
        ))
    }

    @Test
    fun shouldFoldComparisonsToBool() {
        // At -O1 a comparison of two literals is folded, which must give a bool, and a
        // while condition 'n != 0' must stay a comparison
        val source = listOf(
            "fun lt() -> bool := 1 < 2",
            "fun ge() -> bool := 1 >= 2",
            "fun zeros() -> bool := -0.0 == 0.0",
            "fun strs() -> bool := \"a\" != \"b\"",
            "fun pick() -> i64 := if 3 > 2 then 10 else 20",
            "fun both() -> bool := 1 < 2 and 2.5 > 1.5",
            "call println(lt())",
            "call println(ge())",
            "call println(zeros())",
            "call println(strs())",
            "call println(pick())",
            "call println(both())",
            "val n := 0",
            "while n != 0 do",
            "  call println(n)",
            "end",
        )
        val expected = listOf("true", "false", "true", "true", "10", "true")
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, COL)
        runAndAssertSuccess(listOf(), expected)
        compileAndAssertSuccess(sourcePath, COL, "-O1")
        runAndAssertSuccess(listOf(), expected)
    }

    @Test
    fun shouldFoldI32ArithmeticToI32() {
        // At -O1 the literal operations are folded, which must keep the literal i32 and wrap at 32 bits
        val source = listOf(
            "fun quotient() -> i32 := 5i32 div 2i32",
            "fun wrap() -> i32 := 2147483647i32 + 1i32",
            "fun bits() -> i32 := (12i32 & 10i32) | 1i32 ^ 3i32",
            "fun neg() -> i32 := -(5i32 * 3i32)",
            "fun times4(x as i32) -> i32 := x * 4i32",
            "fun modOne(x as i32) -> i32 := x mod 1i32",
            "call println(quotient())",
            "call println(wrap())",
            "call println(bits())",
            "call println(neg())",
            "call println(times4(5i32))",
            "call println(modOne(7i32))",
        )
        val expected = listOf("2", "-2147483648", "10", "-15", "20", "0")
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, COL)
        runAndAssertSuccess(listOf(), expected)
        compileAndAssertSuccess(sourcePath, COL, "-O1")
        runAndAssertSuccess(listOf(), expected)
    }

    @Test
    fun shouldDivideF32InSinglePrecision() {
        val source = listOf(
            "fun div32(a as f32, b as f32) -> f32 := a / b",
            "fun div64(a as f32, b as f64) -> f64 := a / b",
            // Folded at -O1, which must keep the literal f32
            "fun third() -> f32 := 1.0f32 / 3.0f32",
            "fun sum() -> f32 := 0.1f32 + 0.2f32 * 3.0f32",
            "call println(div32(1.0f32, 4.0f32))",
            "call println(div64(1.0f32, 4.0))",
            "call println(third() == div32(1.0f32, 3.0f32))",
            "call println(sum())",
        )
        val expected = listOf("0.250000", "0.250000", "true", "0.700000")
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, COL)
        runAndAssertSuccess(listOf(), expected)
        compileAndAssertSuccess(sourcePath, COL, "-O1")
        runAndAssertSuccess(listOf(), expected)
    }

    @Test
    fun shouldCompileDivisorThatFoldsToZero() {
        // Issue #120: at -O1 the divisor folds to zero, which must not fail the compilation
        val source = listOf(
            "call println(if false then 1 div (1 - 1) else 2)",
            "call println(1.0 / (1.0 - 1.0))",
        )
        val expected = listOf("2", "inf")
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, COL)
        runAndAssertSuccess(listOf(), expected)
        compileAndAssertSuccess(sourcePath, COL, "-O1")
        runAndAssertSuccess(listOf(), expected)
    }

    @Test
    fun shouldFollowIeee754Semantics() {
        val source = listOf(
            // Computing values via functions prevents constant folding;
            // literal division by zero is a compile-time error
            "fun zero() -> f64 := 0.0",
            "fun nan() -> f64 := 0.0 / zero()",
            "call println(1.0 / zero())",
            "call println(-1.0 / zero())",
            "call println(1.0 / zero() > 1E308)",
            // All comparisons with NaN are false, except != which is true
            "call println(nan() == nan())",
            "call println(nan() != nan())",
            "call println(nan() < 0.0)",
            "call println(nan() >= 0.0)",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "inf",
            "-inf",
            "true",
            "false",
            "true",
            "false",
            "false",
        ))
    }

    @Test
    fun shouldEvaluateLeftToRight() {
        val source = listOf(
            // Function call arguments evaluate left to right
            "call min(println(1), println(2))",
            // Binary operands evaluate left to right; println returns the
            // number of characters printed, so the sum is 2 + 2 = 4
            "call println(println(3) + println(4))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "1",
            "2",
            "3",
            "4",
            "4",
        ))
    }

    @Test
    fun shouldPrintlnVal() {
        val source = listOf(
            "val limit as i64 := 10_000",
            "val phi := 1.618",
            "val yes := true",
            "call println(limit)",
            "call println(phi)",
            "call println(yes)",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "10000",
            "1.618000",
            "true",
        ))
    }

    @Test
    fun shouldUseValInExpressionsAndArguments() {
        val source = listOf(
            "val a := 17",
            "val b := a + 1",
            "call println(a + b)",
            "call println(max(a, b))",
            "call println(if a < b then a else b)",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "35",
            "18",
            "17",
        ))
    }

    @Test
    fun shouldInitializeValFromFunctionCall() {
        val source = listOf(
            // Functions are hoisted, so a val initializer may call a function defined later
            "val seventeen := bump(16)",
            "call println(seventeen)",
            "val elapsed := millis() - millis()",
            "call println(elapsed <= 0)",
            "fun bump(n as i64) -> i64 := n + 1",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "17",
            "true",
        ))
    }

    @Test
    fun shouldCallFunctionTypedVal() {
        val source = listOf(
            "fun inc(n as i64) -> i64 := n + 1",
            "fun inc(x as f64) -> f64 := x + 1.0",
            // The declared type resolves the overloaded function reference
            "val incI as (i64) -> i64 := inc",
            "val incF as (f64) -> f64 := inc",
            "call println(incI(16))",
            "call println(incF(0.5))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "17",
            "1.500000",
        ))
    }

    @Test
    fun shouldSkipWhileBodyWhenConditionIsFalse() {
        val source = listOf(
            "while false do",
            "    call println(999)",
            "end",
            "call println(1)",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        // The body never runs, so only the statement after the loop prints
        runAndAssertSuccess(listOf(), listOf("1"))
    }

    @Test
    fun shouldRunWhileLoopUntilDeadline() {
        // COL has no mutable state, so a terminating loop needs a side-effecting
        // condition. millis() advances on every call, so the loop ends once 50 ms
        // have passed. The body prints nothing (the call result is discarded), so the
        // output is deterministic: the loop must terminate and the trailing println run.
        val source = listOf(
            "fun nop(x as i64) -> i64 := x",
            "val start := millis()",
            "while millis() - start < 50 do",
            "    call nop(1)",
            "end",
            "call println(1)",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf("1"))
    }

    @Test
    fun shouldSleep() {
        // sleep returns the milliseconds slept, so a function body can call it, and an i32
        // argument widens. Windows can wake a sleeper a fraction of a timer tick early.
        val source = listOf(
            "fun pause(ms as i64) -> i64 := sleep(ms) + sleep(-1)",
            "val start := millis()",
            "val slept := pause(50)",
            "call println(slept >= 30 and slept < 1000)",
            "call println(sleep(0))",
            "call println(sleep(-1))",
            "call sleep(i32(50))",
            "call println(millis() - start >= 100)",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf("true", "0", "0", "true"))
    }

    @Test
    fun shouldRepeatRandomSequenceForSameSeed() {
        // libjcccol has its own generator, so a seed gives the same numbers on every platform
        val source = listOf(
            "call println(randomize(42))",
            "call println(rnd())",
            "call println(rnd())",
            "call println(rnd())",
            "call randomize(i32(42))",
            "call println(rnd())",
            "call randomize(43)",
            "call println(rnd() == 0.08386297105988216)",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf("42", "0.083863", "0.378980", "0.680043", "0.083863", "false"))
    }

    @Test
    fun shouldKeepUnseededRandomNumbersInRange() {
        val source = listOf(
            "fun in_range(x as f64) -> bool := x >= 0.0 and x < 1.0",
            "call println(in_range(rnd()) and in_range(rnd()))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf("true"))
    }

    @Test
    fun shouldRunDeepTailRecursionAtDefaultOptimization() {
        // Without become this overflows the stack at the default -O0; become guarantees the tail
        // call (musttail), turning the recursion into a loop that runs in constant stack
        val source = listOf(
            "fun count(n as i64, acc as i64) -> i64 :=",
            "    if n <= 0 then acc else become count(n - 1, acc + 1)",
            "fun count(n as i64) -> i64 :=",
            "    become count(n, 0)",
            "call println(count(100000000))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "100000000",
        ))
    }

    @Test
    fun shouldRunMutualTailRecursionAtDepth() {
        // even/odd tail-call each other; tailcc on COL-internal functions makes the cross-function
        // musttail valid, and it runs in constant stack at the default -O0
        val source = listOf(
            "fun even(n as i64) -> bool := if n == 0 then true else become odd(n - 1)",
            "fun odd(n as i64) -> bool := if n == 0 then false else become even(n - 1)",
            "call println(even(10000000))",
            "call println(odd(10000000))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "true",
            "false",
        ))
    }

    @Test
    fun shouldRunBecomeInNestedIfExpressions() {
        // become appears in the branches of nested (else-if) if-expressions; each branch must
        // terminate with its own musttail + ret, so tail context has to thread through the nesting
        val source = listOf(
            "fun classify(n as i64, acc as i64) -> i64 :=",
            "    if n <= 0 then acc",
            "    else if n mod 2 == 0 then become classify(n - 1, acc + 2)",
            "    else if n mod 3 == 0 then become classify(n - 1, acc + 3)",
            "    else become classify(n - 1, acc + 1)",
            "fun classify(n as i64) -> i64 :=",
            "    become classify(n, 0)",
            "call println(classify(10))",
            // Deep enough to overflow the stack without guaranteed tail calls
            "call println(classify(100000000))",
        )
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, language = COL)
        runAndAssertSuccess(listOf(), listOf(
            "19",
            "183333334",
        ))
    }

    @Test
    fun shouldFoldInValsCallsIfExpressionsAndBecome() {
        // At -O1 these concatenations are folded, and the if-expression in picked is replaced
        // by its then branch, leaving a bare become as the function body
        val source = listOf(
            "fun branch(c as bool) -> string := if c then \"a\" + \"b\" else \"x\"",
            "fun tail(n as i64, s as string) -> string := if n <= 0 then s else become tail(n - 1, \"c\" + \"d\")",
            "fun count(n as i64) -> i64 := if n <= 0 then n else become count(n - 1)",
            "fun picked(n as i64) -> i64 := if 1 < 2 then become count(n) else 7",
            "val v := \"e\" + \"f\"",
            "call println(\"g\" + \"h\")",
            "call println(branch(true))",
            "call println(branch(false))",
            "call println(tail(1, \"\"))",
            "call println(v)",
            "call println(picked(3))",
        )
        val expected = listOf("gh", "ab", "x", "cd", "ef", "0")
        val sourcePath = createSourceFile(source, COL)
        compileAndAssertSuccess(sourcePath, COL)
        runAndAssertSuccess(listOf(), expected)
        compileAndAssertSuccess(sourcePath, COL, "-O1")
        runAndAssertSuccess(listOf(), expected)
    }

    @Test
    fun shouldPrintI128() {
        // INT128_MIN and INT128_MAX use every bit, so an argument passed the wrong way shows.
        // The loop prints once per input line: a stack slot per call would add up there.
        val source = listOf(
            "val big := 170141183460469231731687303715884105727i128",
            "val small := -170141183460469231731687303715884105728i128",
            "call println(big)",
            "call println(small)",
            "call println(string(big))",
            "call println(string(small))",
            "call println(0i128)",
            "call println(big div 3i128 - big)",
            """call println("[" + string(small + 1i128) + "]")""",
            "while not eof() do",
            "    call println(i128(len(readln())) * 100000000000000000000i128)",
            "end",
        )
        val sourcePath = createSourceFile(source, COL)
        listOf(arrayOf(), arrayOf("-O1")).forEach { args ->
            compileAndAssertSuccess(sourcePath, COL, *args)
            runAndAssertSuccess(
                listOf("a", "abc"),
                listOf(
                    "170141183460469231731687303715884105727",
                    "-170141183460469231731687303715884105728",
                    "170141183460469231731687303715884105727",
                    "-170141183460469231731687303715884105728",
                    "0",
                    "-113427455640312821154458202477256070485",
                    "[-170141183460469231731687303715884105727]",
                    "100000000000000000000",
                    "300000000000000000000",
                )
            )
        }
    }

    @Test
    fun shouldComputeWithI128() {
        // The results are cast or compared, which also shows that the casts are correct
        val source = listOf(
            "fun fac(n as i128, acc as i128) -> i128 :=",
            "    if n <= 1i128 then acc else become fac(n - 1i128, acc * n)",
            "val big as i128 := 170141183460469231731687303715884105727i128",
            "val f30 := fac(30, 1)",
            "val w as i128 := 7i32",
            "call println(i64(big mod 1000000i128))",
            "call println(i64(f30 mod 1000000000000i128))",
            "call println(i64(f30 div 1000000000000000000i128))",
            "call println(f30 > i128(9223372036854775807))",
            "call println(i64(abs(-5i128) + max(1i128, 2i128) + min(w, 100i128)))",
            "call println(i64((big & 255i128) | 256i128 ^ 1i128))",
            "call println(i64(~big + big))",
            "call println(i64(-big mod 1000i128))",
            "call println(i64(f30 * 4i128 div f30))",
            "call println(big + 1i128 < 0i128)",
            "call println(big == 170141183460469231731687303715884105727i128 and big != f30)",
        )
        val sourcePath = createSourceFile(source, COL)
        listOf(arrayOf(), arrayOf("-O1")).forEach { args ->
            compileAndAssertSuccess(sourcePath, COL, *args)
            runAndAssertSuccess(
                listOf(),
                listOf("105727", "308480000000", "265252859812191", "true", "14", "510", "-1", "-727", "4", "true", "true")
            )
        }
    }

    @Test
    fun shouldPassI128ArgsOnStack() {
        // Five i128 parameters do not fit in registers on any platform
        val source = listOf(
            "fun rotate(n as i64, a as i128, b as i128, c as i128, d as i128, e as i128) -> i128 :=",
            "    if n <= 0 then a - b - c - d - e else become rotate(n - 1, b, c, d, e, a + 1i128)",
            "val big as i128 := 100000000000000000000i128",
            "call println(rotate(0, big, 2i128, 3i128, 4i128, 5i128))",
            "call println(rotate(7, big, 2i128, 3i128, 4i128, 5i128))",
        )
        val sourcePath = createSourceFile(source, COL)
        listOf(arrayOf(), arrayOf("-O1")).forEach { args ->
            compileAndAssertSuccess(sourcePath, COL, *args)
            runAndAssertSuccess(listOf(), listOf("99999999999999999986", "-100000000000000000013"))
        }
    }
}
