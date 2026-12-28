/*
 * Copyright (C) 2026 Johan Dykstrom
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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.main.Language.BASIC

/**
 * Compile-and-run integration tests for BASIC, focusing on fixed-length strings. The expected
 * output is QuickBASIC 4.5's, as measured in issue #127, unless a test says otherwise.
 *
 * @author Johan Dykstrom
 */
class BasicCompileAndRunFixedStringsIT : AbstractIntegrationTests() {

    @Test
    fun shouldPadAndTruncate() {
        val source = listOf(
            "CONST N = 3",
            "DIM f AS STRING * 5, g AS STRING * N, h AS STRING * 1",
            "f = \"ab\" : PRINT \"[\"; f; \"]\"",
            "g = f : PRINT \"[\"; g; \"]\"",
            "f = \"abcdefgh\" : PRINT \"[\"; f; \"]\"",
            "g = f : PRINT \"[\"; g; \"]\"",
            "f = g : PRINT \"[\"; f; \"]\"",
            "f = f : PRINT \"[\"; f; \"]\"",
            "f = \"x\" + f : PRINT \"[\"; f; \"]\"",
            "h = f : PRINT \"[\"; h; \"]\"",
            "f = \"\" : PRINT \"[\"; f; \"]\"",
        )
        val expected = listOf("[ab   ]", "[ab ]", "[abcde]", "[abc]", "[abc  ]", "[abc  ]", "[xabc ]", "[x]", "[     ]")
        assertExactOutput(source, expected)
    }

    @Test
    fun shouldUseLongestString() {
        val source = listOf(
            "DIM f AS STRING * 32767",
            "f = \"ab\"",
            "v$ = f",
            "PRINT len(f); \" \"; len(v$); \" \"; len(rtrim$(f))",
        )
        assertExactOutput(source, listOf("32767 32767 2"))
    }

    /** QuickBASIC prints n NUL bytes for the initial value, but a NUL ends a string in JCC. */
    @Test
    fun shouldReadInitialValueAsEmptyString() {
        val source = listOf(
            "DIM f AS STRING * 5",
            "PRINT \"[\"; f; \"]\"",
            "PRINT len(f)",
        )
        assertExactOutput(source, listOf("[]", "5"))
    }

    @Test
    fun shouldUseFixedLengthStringInExpressions() {
        val source = listOf(
            "DIM f AS STRING * 5, g AS STRING * 3",
            "f = \"ab\" : g = \"ab\"",
            "PRINT len(f); \" \"; len(f + \"x\"); \" \"; len(g + f)",
            "PRINT f = \"ab\"; \" \"; f = \"ab   \"; \" \"; f = g; \" \"; f <> g",
            "PRINT \"[\"; left$(f, 3); \"]\"",
            "PRINT \"[\"; ucase$(f); \"]\"",
            "PRINT \"[\"; rtrim$(f); \"]\"",
            "PRINT instr(f, \"b\"); \" \"; asc(f)",
            "IF f = \"ab   \" THEN PRINT \"equal\"",
        )
        assertExactOutput(source, listOf("5 6 8", "0 -1 0 -1", "[ab ]", "[AB   ]", "[ab]", "2 97", "equal"))
    }

    @Test
    fun shouldNotChangeStoredCopies() {
        val source = listOf(
            "DIM f AS STRING * 5, a$(2)",
            "DEF FNid$(x AS STRING) = x",
            "DEF FNget$(x AS INTEGER) = f",
            "f = \"old\"",
            "v$ = f",
            "a$(1) = f",
            "w$ = FNid$(f)",
            "x$ = FNget$(1)",
            "f = \"new\"",
            "PRINT \"[\"; v$; a$(1); w$; x$; f; \"]\"",
            "PRINT len(v$)",
        )
        assertExactOutput(source, listOf("[old  old  old  old  new  ]", "5"))
    }

    /** Collects often, so that a copy that is not rooted, or a buffer that is freed, shows up. */
    @Test
    fun shouldSurviveGarbageCollection() {
        val source = listOf(
            "DIM f AS STRING * 5",
            "DEF FNid$(x AS STRING) = x + \"!\"",
            "f = \"ab\"",
            "v$ = f",
            "FOR i% = 1 TO 1000",
            "  w$ = FNid$(f)",
            "  f = \"n\" + str$(i%)",
            "NEXT i%",
            "PRINT \"[\"; v$; w$; f; \"]\"",
        )
        assertExactOutput(source, listOf("[ab   n 999!n 100]"), "-initial-gc-threshold", "1")
    }

    @Test
    fun shouldPadAndTruncateArrayElements() {
        val source = listOf(
            "CONST N = 3",
            "DIM a(2) AS STRING * 4, b(1) AS STRING * N, f AS STRING * 5",
            "a(0) = \"ab\" : a(2) = \"abcdefgh\"",
            "PRINT \"[\"; a(0); \"][\"; a(1); \"][\"; a(2); \"]\"",
            "a(1) = \"12345\"",
            "PRINT \"[\"; a(0); \"][\"; a(1); \"][\"; a(2); \"]\"",
            // Between elements and scalars of different lengths, and from an element to itself
            "b(1) = a(1) : f = a(1) : a(0) = b(1) : a(2) = a(2) : b(0) = f",
            "PRINT \"[\"; b(0); \"][\"; b(1); \"][\"; f; \"][\"; a(0); \"][\"; a(2); \"]\"",
            "a(2) = \"x\" + a(2) : PRINT \"[\"; a(2); \"]\"",
        )
        val expected = listOf("[ab  ][][abcd]", "[ab  ][1234][abcd]", "[123][123][1234 ][123 ][abcd]", "[xabc]")
        assertExactOutput(source, expected)
    }

    @Test
    fun shouldUseMultiDimensionalArrayOfFixedLengthStrings() {
        val source = listOf(
            "OPTION BASE 1",
            "DIM a(2, 3) AS STRING * 2",
            "FOR i% = 1 TO 2",
            "  FOR j% = 1 TO 3",
            "    s! = j%",
            "    a(i%, s!) = ltrim$(str$(i% * 10 + j%)) + \"!\"",
            "  NEXT j%",
            "NEXT i%",
            "FOR i% = lbound(a, 1) TO ubound(a, 1)",
            "  FOR j% = lbound(a, 2) TO ubound(a, 2)",
            "    PRINT a(i%, j%);",
            "  NEXT j%",
            "NEXT i%",
            "PRINT",
        )
        assertExactOutput(source, listOf("111213212223"))
    }

    @Test
    fun shouldUseFixedLengthArrayElementsInExpressions() {
        val source = listOf(
            "DIM a(2) AS STRING * 5, b(2) AS STRING * 3",
            "PRINT len(a(1))",
            "a(1) = \"ab\" : b(1) = \"ab\"",
            "PRINT len(a(1)); \" \"; len(a(1) + \"x\"); \" \"; len(b(1) + a(1))",
            "PRINT a(1) = \"ab\"; \" \"; a(1) = \"ab   \"; \" \"; a(1) = b(1); \" \"; a(1) <> b(1)",
            "PRINT \"[\"; left$(a(1), 3); \"][\"; ucase$(a(1)); \"][\"; rtrim$(a(1)); \"]\"",
            "PRINT instr(a(1), \"b\"); \" \"; asc(a(1))",
        )
        assertExactOutput(source, listOf("5", "5 6 8", "0 -1 0 -1", "[ab ][AB   ][ab]", "2 97"))
    }

    @Test
    fun shouldKeepScalarAndArrayWithSameNameApart() {
        val source = listOf(
            "DIM x AS STRING * 5, x(3) AS STRING * 2",
            "x = \"scalar\" : x(0) = \"array\"",
            "PRINT \"[\"; x; \"][\"; x(0); \"] \"; len(x); \" \"; len(x(0)); \" \"; ubound(x)",
        )
        assertExactOutput(source, listOf("[scala][ar] 5 2 3"))
    }

    /** Collects often, so that a copy that is not rooted, or a buffer that is freed, shows up. */
    @Test
    fun shouldNotChangeStoredCopiesOfArrayElements() {
        val source = listOf(
            "DIM a(2) AS STRING * 5, s$(2)",
            "a(1) = \"old\"",
            "v$ = a(1) : s$(1) = a(1)",
            "FOR i% = 1 TO 1000",
            "  a(1) = \"n\" + str$(i%)",
            "  s$(2) = a(1)",
            "NEXT i%",
            "a(1) = \"new\"",
            "PRINT \"[\"; v$; s$(1); s$(2); a(1); \"]\"",
        )
        val expected = listOf("[old  old  n 100new  ]")
        assertExactOutput(source, expected)
        assertExactOutput(source, expected, "-initial-gc-threshold", "1")
    }

    @Test
    fun shouldCopyArrayElementsInFunctions() {
        val source = listOf(
            "DIM a(2) AS STRING * 5",
            "DEF FNid$(x AS STRING) = x",
            "DEF FNget$(i AS INTEGER) = a(i)",
            "a(1) = \"old\"",
            "v$ = FNid$(a(1)) : w$ = FNget$(1)",
            "FOR i% = 1 TO 100 : a(1) = str$(i%) + \"!\" : NEXT i%",
            "a(1) = \"new\"",
            "PRINT \"[\"; v$; \"][\"; w$; \"][\"; FNid$(a(1)); \"]\"",
        )
        val expected = listOf("[old  ][old  ][new  ]")
        assertExactOutput(source, expected)
        assertExactOutput(source, expected, "-initial-gc-threshold", "1")
    }

    @Test
    fun shouldSwapFixedLengthStrings() {
        val source = listOf(
            "DIM f AS STRING * 5, g AS STRING * 3, h AS STRING * 5",
            "f = \"abcde\" : g = \"xy\" : h = \"12\"",
            "SWAP f, g : PRINT \"[\"; f; \"][\"; g; \"]\"",
            "SWAP f, h : PRINT \"[\"; f; \"][\"; h; \"]\"",
            "SWAP f, f : PRINT \"[\"; f; \"]\"",
        )
        val expected = listOf("[xy   ][abc]", "[12   ][xy   ]", "[12   ]")
        assertExactOutput(source, expected)
    }

    @Test
    fun shouldSwapFixedLengthArrayElements() {
        val source = listOf(
            "DIM a(2) AS STRING * 4, b(1) AS STRING * 2, f AS STRING * 3",
            "a(0) = \"abcd\" : a(1) = \"ef\" : b(1) = \"gh\" : f = \"xyz\" : i% = 1",
            "SWAP a(0), a(i%) : PRINT \"[\"; a(0); \"][\"; a(1); \"]\"",
            "SWAP a(1), b(i%) : PRINT \"[\"; a(1); \"][\"; b(1); \"]\"",
            "SWAP f, a(0) : PRINT \"[\"; f; \"][\"; a(0); \"]\"",
            "SWAP a(1), a(i%) : PRINT \"[\"; a(1); \"]\"",
        )
        val expected = listOf("[ef  ][abcd]", "[gh  ][ab]", "[ef ][xyz ]", "[gh  ]")
        assertExactOutput(source, expected)
    }

    /** Collects often, so that a copy that is not rooted shows up. */
    @Test
    fun shouldSwapFixedAndVariableLengthStrings() {
        val source = listOf(
            "DIM f AS STRING * 5, a(1) AS STRING * 3, s$(1)",
            "f = \"ab\" : v$ = \"abcdefgh\"",
            "SWAP f, v$ : PRINT \"[\"; f; \"][\"; v$; \"]\"",
            "s$(1) = \"x\" + ltrim$(str$(1)) : a(1) = \"123\"",
            "SWAP s$(1), a(1) : PRINT \"[\"; s$(1); \"][\"; a(1); \"]\"",
            "SWAP a(1), v$ : PRINT \"[\"; a(1); \"][\"; v$; \"]\"",
            "SWAP s$(1), f : PRINT \"[\"; s$(1); \"][\"; f; \"]\"",
            "f = \"new\" : a(1) = \"new\"",
            "FOR i% = 1 TO 100 : w$ = str$(i%) + \"!\" : NEXT i%",
            "PRINT \"[\"; v$; \"][\"; s$(1); \"]\"",
            "SWAP f, u$ : PRINT \"[\"; f; \"][\"; u$; \"]\"",
        )
        val expected = listOf("[abcde][ab   ]", "[123][x1 ]", "[ab ][x1 ]", "[abcde][123  ]", "[x1 ][abcde]", "[     ][new  ]")
        assertExactOutput(source, expected)
        assertExactOutput(source, expected, "-initial-gc-threshold", "1")
    }

    /** QuickBASIC moves n NUL bytes, but a NUL ends a string in JCC. */
    @Test
    fun shouldSwapUnassignedFixedLengthString() {
        val source = listOf(
            "DIM f AS STRING * 5, g AS STRING * 3",
            "g = \"ab\" : v$ = \"cd\"",
            "SWAP f, g : PRINT \"[\"; f; \"][\"; g; \"]\"",
            "DIM h AS STRING * 5",
            "SWAP h, v$ : PRINT \"[\"; h; \"][\"; v$; \"]\"",
        )
        val expected = listOf("[ab   ][   ]", "[cd   ][]")
        assertExactOutput(source, expected)
    }

    /** The last LINE INPUT reads at the end of the input. */
    @Test
    fun shouldLineInputFixedLengthString() {
        val source = listOf(
            "DIM f AS STRING * 5",
            "LINE INPUT f : PRINT \"[\"; f; \"]\"",
            "LINE INPUT f : PRINT \"[\"; f; \"]\" : v$ = f",
            "LINE INPUT f : PRINT \"[\"; f; \"]\"",
            "LINE INPUT \"? \"; f : PRINT \"[\"; f; \"][\"; v$; \"]\"",
            "LINE INPUT f : PRINT \"[\"; f; \"]\"",
        )
        val expected = listOf("[ab   ]", "[abcde]", "[     ]", "? [x y  ][abcde]", "[     ]")
        val input = listOf("ab", "abcdefgh", "", "x y")
        assertExactOutput(source, expected, input = input)
        assertExactOutput(source, expected, "-initial-gc-threshold", "1", input = input)
    }

    /** The results are the same for all targets, as measured in QuickBASIC 4.5. */
    @Test
    fun shouldJustifyStrings() {
        val cases = listOf(
            "LSET %s = \"ab\"" to "ab   ",
            "LSET %s = \"vwxyz\"" to "vwxyz",
            "LSET %s = \"vwxyz12\"" to "vwxyz",
            "LSET %s = \"\"" to "     ",
            "LSET %s = g" to "xyz  ",
            "RSET %s = \"ab\"" to "   ab",
            "RSET %s = \"vwxyz\"" to "vwxyz",
            "RSET %s = \"vwxyz12\"" to "vwxyz",
            "RSET %s = \"\"" to "     ",
            "RSET %s = g" to "  xyz",
        )
        assertUpdates(cases)
    }

    /** The results are the same for all targets, as measured in QuickBASIC 4.5. */
    @Test
    fun shouldReplaceCharactersWithMidStatement() {
        val cases = listOf(
            "MID$(%s, 2, 2) = \"XY\"" to "aXYde",
            "MID$(%s, 2, 3) = \"XY\"" to "aXYde",
            "MID$(%s, 2, 1) = \"XYZ\"" to "aXcde",
            "MID$(%s, 2) = \"XY\"" to "aXYde",
            "MID$(%s, 4) = \"XYZ\"" to "abcXY",
            "MID$(%s, 4, 3) = \"XYZ\"" to "abcXY",
            "MID$(%s, 5) = \"XY\"" to "abcdX",
            "MID$(%s, 2, 0) = \"XY\"" to "abcde",
            "MID$(%s, 2, 1) = \"\"" to "abcde",
            "MID$(%s, 2, 32767) = \"XY\"" to "aXYde",
            "n& = 32767 : MID$(%s, 2, n&) = \"XY\"" to "aXYde",
            "MID$(%s, 2.4, 1) = \"X\"" to "aXcde",
            "MID$(%s, 2.5, 1) = \"X\"" to "aXcde",
            "MID$(%s, 3.5, 1) = \"X\"" to "abcXe",
            "x = 2.5 : MID$(%s, x, 1) = \"X\"" to "aXcde",
            "x = 3.5 : MID$(%s, x, 1) = \"X\"" to "abcXe",
            "MID$(%s, 2, 1.5) = \"XYZ\"" to "aXYde",
            "mid$(%s, 1, 2) = mid$(\"12345\", 4)" to "45cde",
        )
        assertUpdates(cases)
    }

    /** Runs each statement on a target of each kind that holds "abcde". */
    private fun assertUpdates(cases: List<Pair<String, String>>) {
        val targets = listOf("f", "a(i%)", "v$", "s$(i%)")
        val source = listOf("DIM f AS STRING * 5, g AS STRING * 3, a(2) AS STRING * 5, s$(2)", "g = \"xyz\" : i% = 1") +
            targets.flatMap { target ->
                cases.map { (statement, _) ->
                    "$target = \"abcde\" : ${statement.replace("%s", target)} : PRINT \"[\"; $target; \"]\""
                }
            }
        val expected = targets.flatMap { cases.map { (_, result) -> "[$result]" } }
        assertExactOutput(source, expected)
    }

    @Test
    fun shouldJustifyUnassignedStrings() {
        val source = listOf(
            "DIM f AS STRING * 5, g AS STRING * 5, s$(1)",
            "LSET f = \"ab\" : RSET g = \"ab\"",
            "LSET v$ = \"ab\" : RSET s$(1) = \"ab\"",
            "PRINT \"[\"; f; \"][\"; g; \"][\"; v$; \"][\"; s$(1); \"]\"",
        )
        assertExactOutput(source, listOf("[ab   ][   ab][][]"))
    }

    /** Collects often, so that a copy that is not rooted shows up. */
    @Test
    fun shouldNotChangeOtherStringsInPlace() {
        val source = listOf(
            "DIM f AS STRING * 5, s$(1)",
            "f = \"abcde\" : a$ = f : LSET f = \"x\" : b$ = f : RSET f = \"y\" : c$ = f : MID$(f, 1) = \"z\"",
            "PRINT \"[\"; a$; \"][\"; b$; \"][\"; c$; \"][\"; f; \"]\"",
            "v$ = \"12\" + \"345\" : a$ = v$ : LSET v$ = \"x\" : b$ = v$ : RSET v$ = \"y\" : c$ = v$ : MID$(v$, 1) = \"z\"",
            "PRINT \"[\"; a$; \"][\"; b$; \"][\"; c$; \"][\"; v$; \"]\"",
            "a$ = \"same\" : s$(1) = \"same\" : MID$(s$(1), 1) = \"g\" : PRINT a$; s$(1); \"same\"",
            "a$ = \"abc\" : LSET a$ = \"x\" + a$ : PRINT \"[\"; a$; \"]\"",
            "RSET a$ = a$ : MID$(a$, 2) = a$ : PRINT \"[\"; a$; \"]\"",
            "FOR i% = 1 TO 100",
            "  LSET a$ = str$(i%) + \"!\" : RSET s$(1) = str$(i%) + \"!\" : MID$(v$, 2, 3) = str$(i%) + \"!\"",
            "NEXT i%",
            "FOR i% = 1 TO 100 : w$ = str$(i%) + \"?\" : NEXT i%",
            "PRINT \"[\"; a$; \"][\"; s$(1); \"][\"; v$; \"]\"",
        )
        val expected = listOf(
            "[abcde][x    ][    y][z   y]",
            "[12345][x    ][    y][z   y]",
            "samegamesame",
            "[xab]",
            "[xxa]",
            "[ 10][ 100][z 10y]",
        )
        assertExactOutput(source, expected)
        assertExactOutput(source, expected, "-initial-gc-threshold", "1")
    }

    @Test
    fun shouldMakeIllegalCallToMidStatement() {
        val cases = listOf("0", "-1", "6", "7", "2, -1", "n&", "2, n&", "x")
        val targets = listOf("DIM f AS STRING * 5 : f = \"abcde\"" to "f", "v$ = \"abcde\"" to "v$")
        targets.forEach { (setup, target) ->
            cases.forEach { args -> assertIllegalCall("$setup : MID$($target, $args) = \"X\"") }
        }
        assertIllegalCall("MID$(v$, 1) = \"X\"")
        assertIllegalCall("MID$(v$, 1, 0) = \"X\"")
        assertIllegalCall("v$ = string$(40000, \"a\") : MID$(v$, n&) = \"X\"")
    }

    private fun assertIllegalCall(line: String) {
        val sourcePath = createSourceFile(listOf("n& = 32768 : x = 0.5", line, "PRINT \"not reached\""), BASIC)
        listOf("-O0", "-O1").forEach { level ->
            compileAndAssertSuccess(sourcePath, BASIC, level)
            runAndAssertSuccess(listOf(), listOf("Error: Illegal function call: mid$"), 1)
        }
    }

    /** A NUL ends a string in JCC, so the bytes after the first NUL of the value are lost. */
    @Test
    fun shouldStopAtNulInValue() {
        val source = listOf(
            "DIM f AS STRING * 8",
            "LSET f = mkd$(2)",
            "PRINT \"[\"; f; \"]\"",
        )
        assertExactOutput(source, listOf("[        ]"))
    }

    /**
     * Compiles and runs the program at -O0 and at -O1. Compares whole lines, unlike
     * [assertOutput], which accepts extra characters at the end.
     */
    private fun assertExactOutput(
        source: List<String>,
        expected: List<String>,
        vararg extraArgs: String,
        input: List<String> = emptyList(),
    ) {
        listOf("-O0", "-O1").forEach { level ->
            val output = compileAndRunReturningOutput(BASIC, source, input, level, *extraArgs)
            assertEquals(expected, output.trimEnd().lines(), "Output differs at $level")
        }
    }
}
