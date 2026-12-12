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
import se.dykstrom.jcc.main.Language.BASIC
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Compile-and-run integration tests for BASIC.
 *
 * @author Johan Dykstrom
 */
class BasicCompileAndRunIT : AbstractIntegrationTests() {

    @Test
    fun shouldPrintLiterals() {
        val source = listOf(
            "REM Print literals!",
            "PRINT 7",
            "PRINT -7",
            "PRINT 5.3",
            "PRINT -5.3",
            "PRINT 1; 3.14; 1000",
            "PRINT \"foo\"",
            // No newline if expression list ends with a semicolon
            "PRINT 1; 2;",
            "PRINT 3",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "7",
                "-7",
                "5.300000",
                "-5.300000",
                "13.1400001000",
                "foo",
                "123",
            ),
        )
    }

    @Test
    fun shouldPrintRadixLiteralsWithTopBitSet() {
        // Hex and octal literals are two's complement bit patterns, see issue #112
        compileAndRun(
            BASIC,
            listOf(
                "PRINT &H8000000000000000",
                "PRINT &HFFFFFFFFFFFFFFFF",
                "PRINT &O1000000000000000000000",
                "PRINT &O1777777777777777777777",
                "PRINT hex$(&H8000000000000001)",
                "PRINT -&HFFFFFFFFFFFFFFFF",
                "PRINT -(-5)",
            ),
            listOf(
                "-9223372036854775808",
                "-1",
                "-9223372036854775808",
                "-1",
                "8000000000000001",
                "1",
                "5",
            ),
        )
    }

    @Test
    fun shouldPrintBlankLine() {
        // A bare PRINT should output a blank line, see issue #77
        compileAndRun(
            BASIC,
            listOf(
                "PRINT 1",
                "PRINT",
                "PRINT 2",
            ),
            listOf(
                "1",
                "",
                "2",
            ),
        )
    }

    @Test
    fun shouldPrintArithmeticIntExpressions() {
        val source = listOf(
            "PRINT 8 + 7",
            "PRINT 8 - 7",
            "PRINT 8 * 7",
            "PRINT 8 \\ 7",
            "PRINT 8 MOD 7",
            "PRINT -(8 * 7)",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "15",
                "1",
                "56",
                "1",
                "1",
                "-56",
            ),
        )
    }

    @Test
    fun shouldPrintBitwiseIntExpressions() {
        val source = listOf(
            "PRINT 5 AND 7",
            "PRINT 5 EQV 5",
            "PRINT 5 IMP 5",
            "PRINT 5 OR 7",
            "PRINT 5 XOR 7",
            "PRINT NOT 0",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "5",
                "-1",
                "-1",
                "7",
                "2",
                "-1",
            ),
        )
    }

    @Test
    fun shouldPrintTruthTable() {
        val source = listOf(
            "DIM F AS INTEGER, T AS INTEGER",
            "LET F = 0 : LET T = NOT(F)",
            "PRINT \"T AND T = \"; T AND T",
            "PRINT \"T AND F = \"; T AND F",
            "PRINT \"F AND T = \"; F AND T",
            "PRINT \"F AND F = \"; F AND F",
            "PRINT \"T EQV T = \"; T EQV T",
            "PRINT \"T EQV F = \"; T EQV F",
            "PRINT \"F EQV T = \"; F EQV T",
            "PRINT \"F EQV F = \"; F EQV F",
            "PRINT \"T IMP T = \"; T IMP T",
            "PRINT \"T IMP F = \"; T IMP F",
            "PRINT \"F IMP T = \"; F IMP T",
            "PRINT \"F IMP F = \"; F IMP F",
            "PRINT \"T OR T  = \"; T OR T",
            "PRINT \"T OR F  = \"; T OR F",
            "PRINT \"F OR T  = \"; F OR T",
            "PRINT \"F OR F  = \"; F OR F",
            "PRINT \"T XOR T = \"; T XOR T",
            "PRINT \"T XOR F = \"; T XOR F",
            "PRINT \"F XOR T = \"; F XOR T",
            "PRINT \"F XOR F = \"; F XOR F",
            "PRINT \"NOT F   = \"; NOT F",
            "PRINT \"NOT T   = \"; NOT T"
        )
        val sourceFile = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourceFile, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "T AND T = -1",
                "T AND F = 0",
                "F AND T = 0",
                "F AND F = 0",
                "T EQV T = -1",
                "T EQV F = 0",
                "F EQV T = 0",
                "F EQV F = -1",
                "T IMP T = -1",
                "T IMP F = 0",
                "F IMP T = -1",
                "F IMP F = -1",
                "T OR T  = -1",
                "T OR F  = -1",
                "F OR T  = -1",
                "F OR F  = 0",
                "T XOR T = 0",
                "T XOR F = -1",
                "F XOR T = -1",
                "F XOR F = 0",
                "NOT F   = -1",
                "NOT T   = 0"
            )
        )
    }

    @Test
    fun shouldPrintRelationalIntExpressions() {
        val source = listOf(
            "PRINT 5 = 7",
            "PRINT 5 <> 7",
            "PRINT 5 < 7",
            "PRINT 5 <= 7",
            "PRINT 5 > 7",
            "PRINT 5 >= 7",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "0",
                "-1",
                "-1",
                "-1",
                "0",
                "0",
            ),
        )
    }

    @Test
    fun shouldPrintArithmeticFloatExpressions() {
        val source = listOf(
            "PRINT 8.1 + 7.9",
            "PRINT 8.1 - 7.9",
            "PRINT 8.0 * 7.0",
            "PRINT 8.0 / 16.0",
            "PRINT 8.0 MOD 7.0",
            "PRINT 8.0 ^ 2.0",
            "PRINT -(8.0 * 7.0)",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "16.000000",
                "0.200000",
                "56.000000",
                "0.500000",
                "1",
                "64.000000",
                "-56.000000",
            ),
        )
    }

    @Test
    fun shouldPrintRelationalFloatExpressions() {
        val source = listOf(
            "PRINT 5.0 = 7.0",
            "PRINT 5.0 <> 7.0",
            "PRINT 5.0 < 7.0",
            "PRINT 5.0 <= 7.0",
            "PRINT 5.0 > 7.0",
            "PRINT 5.0 >= 7.0",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "0",
                "-1",
                "-1",
                "-1",
                "0",
                "0",
            ),
        )
    }

    @Test
    fun shouldAssignAndPrintSingleAndLong() {
        compileAndRun(BASIC, SINGLE_AND_LONG_ASSIGNMENTS, SINGLE_AND_LONG_OUTPUT)
    }

    @Test
    fun shouldPrintSingleAndLongLiterals() {
        compileAndRun(BASIC, SINGLE_AND_LONG_LITERALS, SINGLE_AND_LONG_LITERALS_OUTPUT)
    }

    @Test
    fun shouldComputeOperatorsInQuickBasicTypes() {
        compileAndRun(BASIC, SINGLE_AND_LONG_OPERATORS, SINGLE_AND_LONG_OPERATORS_OUTPUT)
    }

    @Test
    fun shouldDefineSingleAndLongConstants() {
        compileAndRun(BASIC, SINGLE_AND_LONG_CONSTANTS, SINGLE_AND_LONG_CONSTANTS_OUTPUT)
    }

    @Test
    fun shouldCallBuiltInsWithSingleAndLong() {
        compileAndRun(BASIC, SINGLE_AND_LONG_BUILT_INS, SINGLE_AND_LONG_BUILT_INS_OUTPUT)
    }

    @Test
    fun shouldPrintArithmeticStringExpressions() {
        val source = listOf(
            "PRINT \"ba\" + \"na\" + \"na\"",
            "PRINT \"Hello!\" + \"\"",
            "PRINT \"abc\" + ucase$(\"abc\")",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "banana",
                "Hello!",
                "abcABC",
            ),
        )
    }

    @Test
    fun shouldPrintRelationalStringExpressions() {
        val source = listOf(
            "PRINT \"abc\" =  \"abc\"; \" \"; \"abc\" =  \"def\"",
            "PRINT \"abc\" <> \"abc\"; \" \"; \"abc\" <> \"def\"",
            "PRINT \"abc\" <  \"abc\"; \" \"; \"abc\" <  \"def\"; \" \"; \"def\" <  \"abc\"",
            "PRINT \"abc\" <= \"abc\"; \" \"; \"abc\" <= \"def\"; \" \"; \"def\" <= \"abc\"",
            "PRINT \"abc\" >  \"abc\"; \" \"; \"abc\" >  \"def\"; \" \"; \"def\" >  \"abc\"",
            "PRINT \"abc\" >= \"abc\"; \" \"; \"abc\" >= \"def\"; \" \"; \"def\" >= \"abc\"",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                // EQ
                "-1 0",
                // NE
                "0 -1",
                // LT
                "0 -1 0",
                // LE
                "-1 -1 0",
                // GT
                "0 0 -1",
                // GE
                "-1 0 -1",
            ),
        )
    }

    @Test
    fun shouldCallLlvmIntrinsicFunctions() {
        val source = listOf(
            // Rounding
            "PRINT cdbl(5)",
            "PRINT cdbl(5.9)",
            "PRINT cint(5.1)",
            "PRINT cint(5.9)",
            "PRINT cint(4)",
            "PRINT fix(2.5)",
            "PRINT fix(-2.5)",
            "PRINT int(2.5)",
            "PRINT int(-2.5)",
            // Math
            "PRINT abs(-5)",
            "PRINT abs(-3.3)",
            "PRINT atn(1.0)",
            "PRINT cos(0.0)",
            "PRINT exp(0.0)",
            "PRINT log(2.71828183)",
            "PRINT sin(0.0)",
            "PRINT sqr(4.0)",
            "PRINT tan(0.78539816)",
            // Not really LLVM intrinsics, but functions inlined to a few instructions
            "PRINT asc(\"A\")",
            "PRINT asc(\"a\")",
            "PRINT sgn(3.0)",
            "PRINT sgn(-3.0)",
            "PRINT sgn(0.0)",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                // Rounding
                "5.000000",
                "5.900000",
                "5",
                "6",
                "4",
                "2.000000",
                "-2.000000",
                "2.000000",
                "-3.000000",
                // Math
                "5",
                "3.300000",
                "0.785398",
                "1.000000",
                "1.000000",
                "1.000000",
                "0.000000",
                "2.000000",
                "1.000000",
                // Inlined functions
                "65",
                "97",
                "1",
                "-1",
                "0",
            ),
        )
    }

    @Test
    fun shouldCallLibcIntrinsicFunctions() {
        val source = listOf(
            "PRINT len(\"\")",
            "PRINT len(\"hello\")",
            "PRINT val(\"7\")",
            "PRINT val(\"3.14\")",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "0",
                "5",
                "7.000000",
                "3.140000",
            ),
        )
    }

    @Test
    fun shouldCallLibJccBasIntrinsicFunctions() {
        val expectedDate = DateTimeFormatter.ofPattern("MM-dd-yyyy").format(LocalDate.now())

        val source = listOf(
            "PRINT chr$(65)",
            "PRINT cvd(mkd$(2.77))",
            "PRINT cvi(mki$(4711))",
            "PRINT date$()",
            "PRINT hex$(255)",
            "PRINT instr(\"banana\", \"na\")",
            "PRINT instr(4, \"banana\", \"na\")",
            "PRINT lcase$(\"BaNaNa\")",
            "PRINT left$(\"strawberry\", 5)",
            "PRINT ltrim$(\"   banana\")",
            "PRINT mid$(\"strawberry\", 6)",
            "PRINT mid$(\"strawberry\", 4, 2)",
            "PRINT oct$(27)",
            "PRINT right$(\"strawberry\", 5)",
            "PRINT rtrim$(\"banana \t \")",
            "PRINT space$(5)",
            "PRINT string$(3, 97)",
            "PRINT string$(3, \"u\")",
            "PRINT str$(7)",
            "PRINT str$(-7)",
            "PRINT str$(7.0)",
            "PRINT ucase$(\"BaNaNa\")",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "A",
                "2.770000",
                "4711",
                expectedDate,
                "FF",
                "3",
                "5",
                "banana",
                "straw",
                "banana",
                "berry",
                "aw",
                "33",
                "berry",
                "banana",
                "     ",
                "aaa",
                "uuu",
                " 7",
                "-7",
                " 7.000000",
                "BANANA",
            ),
        )
    }

    @Test
    fun shouldCallLibJccBasFunctionsWithSingleAndLong() {
        val source = listOf(
            "x! = 2.5 : n& = -1 : m& = -70000",
            "PRINT str$(x!)",
            "PRINT str$(m&)",
            "PRINT hex$(n&)",
            "PRINT oct$(n&)",
            "PRINT cvs(mks$(x!))",
            "PRINT cvl(mkl$(m&))",
            // A SINGLE argument converts to INTEGER, not to LONG
            "PRINT hex$(255.4!)",
            "PRINT hex$(-x!)",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                " 2.500000",
                "-70000",
                "FFFFFFFF",
                "37777777777",
                "2.500000",
                "-70000",
                "FF",
                "FFFFFFFFFFFFFFFE",
            ),
        )
    }

    @Test
    fun shouldPrintCommandLineArguments() {
        // As in QuickBASIC, command$ leaves out the program name and returns the arguments in upper case
        val source = listOf("PRINT command$()")
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf("FOO BAR"),
            programArgs = listOf("foo", "Bar"),
        )
    }

    @Test
    fun userVariablesMayBeNamedArgcAndArgv() {
        // The main function has parameters argc and argv; those parameters must not
        // shadow user variables (or arrays) with the same names.
        val source = listOf(
            "DIM argc AS INTEGER",
            "DIM argv(10) AS STRING",
            "argc = 17",
            "argv(1) = mid$(command$(), 1, 3)",
            "PRINT argc; \" \"; argv(1)",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("17 "))
    }

    @Test
    fun shouldCallRandomizeRnd() {
        val source = listOf(
            "DEFDBL f, s, t",
            "RANDOMIZE timer()",
            "LET first = rnd(-1.0)",
            "LET second = rnd(0.0)",
            "LET third = rnd(1.0)",
            "IF first = second THEN",
            "  PRINT \"PASS\"",
            "ELSE",
            "  PRINT \"FAIL\"",
            "END IF",
            "IF first <> third THEN",
            "  PRINT \"PASS\"",
            "ELSE",
            "  PRINT \"FAIL\"",
            "END IF",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "PASS",
                "PASS",
            ),
        )
    }

    @Test
    fun shouldPrintQuickBasicRandomNumbers() {
        // The expected numbers come from the QuickBASIC 4.5 generator
        val source = listOf(
            "PRINT rnd(1.0)",
            "PRINT rnd(1.0)",
            "x = rnd(-1.0)",
            "RANDOMIZE 10",
            "PRINT rnd(1.0)",
            "PRINT rnd(1.0)",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("0.705548", "0.533424", "0.143695", "0.200305"))
    }

    @Test
    fun shouldRandomizeWithoutExpression() {
        val source = listOf(
            // As in QuickBASIC, RANDOMIZE keeps part of the old seed, so rnd(-1.0)
            // must restart the sequence before RANDOMIZE can repeat it
            "DEFDBL f, s, t, x",
            "x = rnd(-1.0)",
            "RANDOMIZE",
            "LET first = rnd(1.0)",
            "x = rnd(-1.0)",
            "RANDOMIZE",
            "LET second = rnd(1.0)",
            "x = rnd(-1.0)",
            "RANDOMIZE",
            "LET third = rnd(1.0)",
            "IF first = second THEN",
            "  PRINT \"PASS\"",
            "ELSE",
            "  PRINT \"FAIL\"",
            "END IF",
            "IF first <> third THEN",
            "  PRINT \"PASS\"",
            "ELSE",
            "  PRINT \"FAIL\"",
            "END IF",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        val prompt = "Random Number Seed (-32768 to 32767)? "
        runAndAssertSuccess(
            listOf("1000", "1000", "2000"),
            listOf(
                // Piped input is not echoed and no newline is printed after input,
                // so all three prompts and the first result stay on one line
                prompt + prompt + prompt + "PASS",
                "PASS",
            ),
        )
    }

    @Test
    fun shouldMakeIllegalCallToLeft() {
        val source = listOf("print left$(\"\", -1)")
        val sourceFile = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourceFile, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf("Error: Illegal function call: left$"),
            1,
        )
    }

    @Test
    fun shouldPrintUndefinedVariables() {
        val source = listOf(
            "PRINT a%",
            "PRINT f#",
            "PRINT s$",
            "LET a% = 17",
            "LET f# = 123.456789",
            "LET s$ = \"Hello, world!\"",
            "PRINT a%",
            "PRINT f#",
            "PRINT s$",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "0",
                "0.000000",
                "",
                "17",
                "123.456789",
                "Hello, world!",
            ),
        )
    }

    @Test
    fun shouldPrintDefinedVariables() {
        val source = listOf(
            "DIM a% AS INTEGER, f# AS DOUBLE, s$ AS STRING",
            "PRINT a%",
            "PRINT f#",
            "PRINT s$",
            "LET a% = 17",
            "LET f# = 123.456789",
            "LET s$ = \"Hello, world!\"",
            "PRINT a%",
            "PRINT f#",
            "PRINT s$",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "0",
                "0.000000",
                "",
                "17",
                "123.456789",
                "Hello, world!",
            ),
        )
    }

    @Test
    fun shouldPrintConstants() {
        val source = listOf(
            "CONST a = 10 * 5, f = 6.0 / 3.0, s = \"abc\"",
            "PRINT a",
            "PRINT f",
            "PRINT s",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "50",
                "2.000000",
                "abc",
            ),
        )
    }

    @Test
    fun shouldSwapVariables() {
        val source = listOf(
            "DIM a AS INTEGER, b AS INTEGER",
            "DIM f AS DOUBLE, g AS DOUBLE",
            "DIM s AS STRING, t AS STRING",
            "LET a = 17 : LET b = -5",
            "LET f = 1E10 : LET g = 3.14",
            "LET s = \"foo\" : LET t = \"bar\"",
            "PRINT a; \" \"; b",
            "PRINT f; \" \"; g",
            "PRINT s; \" \"; t",
            "SWAP a, b",
            "SWAP f, g",
            "SWAP s, t",
            "PRINT a; \" \"; b",
            "PRINT f; \" \"; g",
            "PRINT s; \" \"; t",
            // Swap integer and float
            "SWAP a, f",
            "SWAP g, b",
            "PRINT a; \" \"; b",
            "PRINT f; \" \"; g",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "17 -5",
                "10000000000.000000 3.140000",
                "foo bar",
                "-5 17",
                "3.140000 10000000000.000000",
                "bar foo",
                // Swap integer and float
                "3 10000000000",
                "-5.000000 17.000000",
            ),
        )
    }

    @Test
    fun shouldSwapSingleAndLongVariables() {
        val source = listOf(
            "DIM x AS SINGLE, y AS SINGLE",
            "DIM m AS LONG, n AS LONG",
            "x = 1.5 : y = -2.25",
            "m = 100000 : n = -3",
            "SWAP x, y",
            "SWAP m, n",
            "PRINT x; \" \"; y",
            "PRINT m; \" \"; n",
        )
        compileAndRun(BASIC, source, listOf("-2.250000 1.500000", "-3 100000"))
    }

    /**
     * Pins QuickBASIC 4.5 round-half-to-even for the float→int direction of a mixed-type SWAP
     * (issue #52, phase 4). The .5 ties discriminate rounding from truncation: 3.5→4 and 2.5→2
     * (even neighbour), whereas truncation would yield 3 and 2. jcc previously truncated here.
     */
    @Test
    fun shouldRoundWhenSwappingIntAndFloat() {
        val source = listOf(
            "DIM i AS INTEGER",
            "DIM f AS DOUBLE",
            "LET f = 3.5",
            "SWAP i, f",           // i <- round(3.5) -> 4
            "PRINT i",
            "LET i = 0 : LET f = 2.5",
            "SWAP i, f",           // i <- round(2.5) -> 2 (even)
            "PRINT i",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf("4", "2"),
        )
    }

    @Test
    fun shouldSwapSingleAndLongWithOtherTypes() {
        val source = listOf(
            "DIM x AS SINGLE, n AS LONG, i AS INTEGER, d AS DOUBLE",
            "x = 2.5 : n = 7",
            "SWAP x, n",           // n <- round(2.5) -> 2 (even)
            "PRINT x; \" \"; n",
            "n = -5 : i = 9",
            "SWAP n, i",
            "PRINT n; \" \"; i",
            "x = 0.75 : d = 3.5",
            "SWAP x, d",
            "PRINT x; \" \"; d",
        )
        compileAndRun(BASIC, source, listOf("7.000000 2", "9 -5", "3.500000 0.750000"))
    }

    @Test
    fun defType() {
        val source = listOf(
            "DEFINT a-c",
            "DEFDBL d-f",
            "DEFSTR g-i",
            "PRINT a; \" \"; b; \" \"; c",
            "PRINT d; \" \"; e; \" \"; f",
            "PRINT g; \" \"; h; \" \"; i",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "0 0 0",
                "0.000000 0.000000 0.000000",
                "  ",
            ),
        )
    }

    @Test
    fun defTypeSingleAndLong() {
        val source = listOf(
            "DEFSNG s",
            "DEFLNG l",
            "PRINT s; \" \"; l",
            "s = 0.1",
            "l = 70000.5",         // rounds half-to-even
            "PRINT s; \" \"; l",
        )
        compileAndRun(BASIC, source, listOf("0.000000 0", "0.100000 70000"))
    }

    @Test
    fun shouldInputString() {
        val source = listOf(
            "DIM msg AS STRING",
            "LINE INPUT msg",
            "PRINT \"-\"; msg; \"-\""
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf("HELLO!"),
            listOf("-HELLO!-"),
        )
    }

    @Test
    fun shouldInputEmptyString() {
        val source = listOf(
            "DIM msg AS STRING",
            "LINE INPUT msg",
            "PRINT \"-\"; msg; \"-\""
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(""),
            listOf("--"),
        )
    }

    @Test
    fun shouldInputStringWithPrompt() {
        val source = listOf(
            "DIM msg AS STRING",
            "LINE INPUT \"What? \"; msg",
            "PRINT \"-\"; msg; \"-\""
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf("HELLO!"),
            // No newline is printed after input, so the prompt and result stay on one line
            listOf("What? -HELLO!-"),
        )
    }

    @Test
    fun shouldInputWithInhibitedNewline() {
        val source = listOf(
            "DIM msg AS STRING",
            "LINE INPUT; msg",
            "PRINT \"-\"; msg; \"-\""
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf("HELLO!"),
            // The leading semicolon is accepted; it has no effect on output
            listOf("-HELLO!-"),
        )
    }

    /**
     * Pins the QuickBASIC 4.5 value semantics of implicit float→int conversion: round half-to-even
     * (banker's rounding), not truncation and not round-half-away-from-zero (issue #52). The
     * discriminating cases are the .5 ties: 2.5→2 and 0.5→0 round to the even neighbour, while
     * 3.5→4. CINT must agree, and int→float (LET f# = 5) must widen.
     */
    @Test
    fun shouldConvertBetweenIntAndFloat() {
        val source = listOf(
            "LET a% = 2.5",        // tie -> even -> 2
            "PRINT a%",
            "LET b% = 3.5",        // tie -> even -> 4
            "PRINT b%",
            "LET c% = 0.5",        // tie -> even -> 0
            "PRINT c%",
            "LET d% = -2.5",       // tie -> even -> -2
            "PRINT d%",
            "LET e% = 2.4",        // nearest -> 2
            "PRINT e%",
            "PRINT cint(3.5)",     // CINT rounds half-to-even -> 4
            "DIM f# AS DOUBLE",
            "LET f# = 5",          // int -> float
            "PRINT f#",
            "PRINT 2 + 3.5",       // mixed binary: integer operand promoted -> 5.5
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf("2", "4", "0", "-2", "2", "4", "5.000000", "5.500000"),
        )
    }

    @Test
    fun shouldInputTwoStrings() {
        val source = listOf(
            "DIM a AS STRING",
            "DIM b AS STRING",
            "LINE INPUT a",
            "LINE INPUT b",
            "PRINT a; \"/\"; b"
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf("a", "b"),
            listOf("a/b"),
        )
    }

    @Test
    fun shouldCallSystem() {
        val source = listOf(
            "PRINT 17",
            "SYSTEM",
            "PRINT 23",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("17"))
    }

    @Test
    fun shouldCallTime() {
        val source = listOf(
            "print time$()",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        // Output is matched by prefix, so only the hour is compared
        runAndAssertSuccess(listOf(), listOf(DateTimeFormatter.ofPattern("HH").format(LocalTime.now())))
    }

    @Test
    fun shouldMakeIllegalCallToChr() {
        var source = listOf("print chr$(-1)")
        var sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: chr$"), 1)
        source = listOf("print chr$(256)")
        sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: chr$"), 1)
    }

    @Test
    fun shouldMakeIllegalCallToMid2() {
        val source = listOf("print mid$(\"\", 0)")
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: mid$"), 1)
    }

    @Test
    fun shouldMakeIllegalCallToMid3() {
        var source = listOf("print mid$(\"\", 0, 5)") // Start less than 1
        var sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: mid$"), 1)
        source = listOf("print mid$(\"\", 1, -1)") // Number less than 0
        sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: mid$"), 1)
    }

    @Test
    fun shouldMakeIllegalCallToRight() {
        val source = listOf("print right$(\"\", -1)")
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: right$"), 1)
    }

    @Test
    fun shouldMakeIllegalCallToStringInt() {
        var source = listOf("print string$(-1, 32)")
        var sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: string$"), 1)
        source = listOf("print string$(5, -1)")
        sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: string$"), 1)
        source = listOf("print string$(5, 256)")
        sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: string$"), 1)
    }

    @Test
    fun shouldMakeIllegalCallToStringStr() {
        var source = listOf("print string$(-1, \"-\")")
        var sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: string$"), 1)
        source = listOf("print string$(5, \"\")")
        sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: string$"), 1)
    }

    /**
     * SLEEP is the one BASIC statement this suite compiles but deliberately never runs, so it is
     * the only test here with no `runAndAssertSuccess` call.
     *
     * `sleep_F64` returns early only on a key press, and the POSIX libjccbas build needs a real
     * console for that: with a non-tty stdin it never returns, so running the executable hangs the
     * suite instead of failing it. That is confirmed for libjccbas 2.2.0 — `< /dev/null` and
     * `< /dev/zero` both hang, the same binary under a pty returns on time. Do not add a
     * `runAndAssertSuccess` call here while that holds; see docs/system/standard-libraries.md.
     *
     * Compiling and linking is therefore all this suite can check for SLEEP — but it is worth
     * checking, and it is more than any unit test covers. `compileAndAssertSuccess` asserts that
     * clang accepted the emitted IR and that the executable linked, which means the module's
     * `sleep_F64` declaration matches the symbol libjccbas exports. Every argument form is included
     * because they lower differently: none (defaults to 0.0), a float literal (passed straight
     * through), an integer literal and an integer variable (promoted with sitofp by the semantics
     * pass). The emitted call itself is asserted in BasicCodeGeneratorTests.
     */
    @Test
    fun shouldCompileSleepWithoutRunningIt() {
        val source = listOf(
            "LET a% = 1",
            "SLEEP",
            "SLEEP 0.5",
            "SLEEP 5",
            "SLEEP a%",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
    }

    companion object {
        /** Assignments to SINGLE and LONG variables, run at -O0 here and at -O1 in [BasicCompileAndRunOptimizationIT]. */
        val SINGLE_AND_LONG_ASSIGNMENTS = listOf(
            "x! = 16777217",       // 2^24 + 1 is not a single
            "PRINT x!",
            "y! = 1.25",
            "PRINT y!",
            "n& = 2.5",            // float to long rounds half-to-even
            "PRINT n&",
            "n& = 3.5",
            "PRINT n&",
            "n& = -2.5",
            "PRINT n&",
            "z! = 2.5",
            "m& = z!",
            "PRINT m&",
            "big& = 2147483648",   // integer to long wraps
            "PRINT big&",
            "h! = 0.5",
            "d# = h!",
            "PRINT d#",
            "k& = -7",
            "i% = k&",
            "PRINT i%",
            "a!=1.5",              // read as a! = 1.5, as in QuickBASIC
            "PRINT a!",
            "b&=-3",
            "PRINT b&",
        )

        val SINGLE_AND_LONG_OUTPUT = listOf(
            "16777216.000000",
            "1.250000",
            "2",
            "4",
            "-2",
            "2",
            "-2147483648",
            "0.500000",
            "-7",
            "1.500000",
            "-3",
        )

        /** Typed literals, run at -O0 here and at -O1 in [BasicCompileAndRunOptimizationIT]. */
        val SINGLE_AND_LONG_LITERALS = listOf(
            "PRINT 100000&",
            "PRINT -2147483648&",
            "PRINT &HFF&",
            "PRINT &HFFFFFFFF&",       // a 32-bit bit pattern
            "PRINT 16777217!",         // 2^24 + 1 is not a single
            "PRINT 123456.7",          // 7 digits: SINGLE
            "PRINT 1234567.8",         // 8 digits: DOUBLE
            "PRINT 7.5D1",             // D exponent: DOUBLE
            "PRINT 0.1 + 0.2 = 0.3",   // true in SINGLE
            "PRINT 0.1# + 0.2# = 0.3#", // false in DOUBLE
        )

        val SINGLE_AND_LONG_LITERALS_OUTPUT = listOf(
            "100000",
            "-2147483648",
            "255",
            "-1",
            "16777216.000000",
            "123456.703125",
            "1234567.800000",
            "75.000000",
            "-1",
            "0",
        )

        /** Operators with SINGLE and LONG operands, run at -O0 here and at -O1 in [BasicCompileAndRunOptimizationIT]. */
        val SINGLE_AND_LONG_OPERATORS = listOf(
            "x! = 16777216 : y! = 1 : n& = 2147483647 : m& = 70000 : a% = 70000 : i% = 1",
            "PRINT x! + y!",           // SINGLE + SINGLE is SINGLE
            "PRINT x! + 1",            // a SINGLE holds 1, so the literal is SINGLE
            "PRINT x! + i%",           // SINGLE + INTEGER is DOUBLE
            "PRINT 16777216! + 1!",
            "PRINT n& + 1&",           // LONG + LONG wraps at 32 bits
            "PRINT 2147483647& + 1&",
            "PRINT m& * m&",
            "PRINT m& * 70000",        // a LONG holds 70000, so LONG * LONG wraps
            "PRINT m& * a%",           // LONG * INTEGER is INTEGER
            "PRINT 7.5 MOD 2",         // float operands round to even
            "PRINT 2.5 \\ 1",
            "PRINT 3.5 AND 7",
            "PRINT NOT 0.4",
            "PRINT -7& MOD 3&",
            "PRINT 2 ^ 10",
            "PRINT 1.5 ^ 2",
            "PRINT 1 / 4",
            "PRINT n& < 2147483648",   // LONG and INTEGER compare as INTEGER
        )

        val SINGLE_AND_LONG_OPERATORS_OUTPUT = listOf(
            "16777216.000000",
            "16777216.000000",
            "16777217.000000",
            "16777216.000000",
            "-2147483648",
            "-2147483648",
            "605032704",
            "605032704",
            "4900000000",
            "0",
            "2",
            "4",
            "-1",
            "-1",
            "1024.000000",
            "2.250000",
            "0.250000",
            "-1",
        )

        /** Constants of SINGLE and LONG type, run at -O0 here and at -O1 in [BasicCompileAndRunOptimizationIT]. */
        val SINGLE_AND_LONG_CONSTANTS = listOf(
            "CONST N& = 5, H& = 2.5, BIG& = 2147483648, S! = 3, PI# = 3.14159, L = 70000&",
            "PRINT N&; \" \"; H&; \" \"; BIG&; \" \"; L",
            "PRINT S!",
            "PRINT PI#",               // the DOUBLE holds the SINGLE value of 3.14159
            "PRINT N& * 1000000000&",  // LONG * LONG wraps
        )

        val SINGLE_AND_LONG_CONSTANTS_OUTPUT = listOf(
            "5 2 -2147483648 70000",
            "3.000000",
            "3.141590",
            "705032704",
        )

        /** Built-ins with SINGLE and LONG arguments, run at -O0 here and at -O1 in [BasicCompileAndRunOptimizationIT]. */
        val SINGLE_AND_LONG_BUILT_INS = listOf(
            "x! = -2.5 : n& = -7",
            "PRINT abs(x!); \" \"; abs(n&)",
            "PRINT sgn(x!); \" \"; sgn(n&); \" \"; sgn(0&)",
            "PRINT cint(x!); \" \"; clng(2.5); \" \"; clng(3.5!); \" \"; clng(&HFFFFFFFF)",
            "PRINT csng(16777217); \" \"; cdbl(n&)",
            "PRINT int(x!); \" \"; fix(x!)",
            "PRINT sqr(16!); \" \"; sqr(4)",
            "PRINT sin(0!); \" \"; cos(0!); \" \"; tan(0!); \" \"; atn(0!); \" \"; exp(0!); \" \"; log(1!)",
            "PRINT str$(1.5); str$(n&)",
            "RANDOMIZE 5&",
            "RANDOMIZE 1.5!",
        )

        val SINGLE_AND_LONG_BUILT_INS_OUTPUT = listOf(
            "2.500000 7",
            "-1 -1 0",
            "-2 2 4 -1",
            "16777216.000000 -7.000000",
            "-3.000000 -2.000000",
            "4.000000 2.000000",
            "0.000000 1.000000 0.000000 0.000000 1.000000 0.000000",
            " 1.500000-7",
        )
    }
}
