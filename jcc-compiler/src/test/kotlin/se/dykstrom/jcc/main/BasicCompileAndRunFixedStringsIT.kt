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
            // The longest string
            "DIM l AS STRING * 32767",
            "l = \"ab\" : v$ = l",
            "PRINT len(l); \" \"; len(v$); \" \"; len(rtrim$(l))",
        )
        val expected = listOf(
            "[ab   ]", "[ab ]", "[abcde]", "[abc]", "[abc  ]", "[abc  ]", "[xabc ]", "[x]", "[     ]",
            "32767 32767 2",
        )
        assertExactOutput(source, expected)
    }

    /**
     * The initial value of a fixed-length string is n NUL bytes, which QuickBASIC prints and moves
     * like any other bytes. A NUL ends a string in JCC, so it reads as an empty string.
     */
    @Test
    fun shouldEndStringAtNul() {
        val source = listOf(
            "DIM f AS STRING * 5",
            "PRINT \"[\"; f; \"] \"; len(f)",
            // SWAP
            "DIM g AS STRING * 3, h AS STRING * 5",
            "g = \"ab\" : v$ = \"cd\"",
            "SWAP f, g : PRINT \"[\"; f; \"][\"; g; \"]\"",
            "SWAP h, v$ : PRINT \"[\"; h; \"][\"; v$; \"]\"",
            // LSET and RSET
            "DIM i AS STRING * 5, j AS STRING * 5, s$(1)",
            "LSET i = \"ab\" : RSET j = \"ab\"",
            "LSET w$ = \"ab\" : RSET s$(1) = \"ab\"",
            "PRINT \"[\"; i; \"][\"; j; \"][\"; w$; \"][\"; s$(1); \"]\"",
            // The bytes after the first NUL of the value are lost
            "DIM k AS STRING * 8",
            "LSET k = mkd$(2)",
            "PRINT \"[\"; k; \"]\"",
        )
        val expected = listOf("[] 5", "[ab   ][   ]", "[cd   ][]", "[ab   ][   ab][][]", "[        ]")
        assertExactOutput(source, expected)
    }

    @Test
    fun shouldUseFixedLengthStringsInExpressions() {
        val source = listOf(
            "DIM f AS STRING * 5, g AS STRING * 3",
            "f = \"ab\" : g = \"ab\"",
            "PRINT len(f); \" \"; len(f + \"x\"); \" \"; len(g + f)",
            "PRINT f = \"ab\"; \" \"; f = \"ab   \"; \" \"; f = g; \" \"; f <> g",
            "PRINT \"[\"; left$(f, 3); \"][\"; ucase$(f); \"][\"; rtrim$(f); \"]\"",
            "PRINT instr(f, \"b\"); \" \"; asc(f)",
            "IF f = \"ab   \" THEN PRINT \"equal\"",
            // The same with array elements
            "DIM a(2) AS STRING * 5, b(2) AS STRING * 3",
            "PRINT len(a(1))",
            "a(1) = \"ab\" : b(1) = \"ab\"",
            "PRINT len(a(1)); \" \"; len(a(1) + \"x\"); \" \"; len(b(1) + a(1))",
            "PRINT a(1) = \"ab\"; \" \"; a(1) = \"ab   \"; \" \"; a(1) = b(1); \" \"; a(1) <> b(1)",
            "PRINT \"[\"; left$(a(1), 3); \"][\"; ucase$(a(1)); \"][\"; rtrim$(a(1)); \"]\"",
            "PRINT instr(a(1), \"b\"); \" \"; asc(a(1))",
        )
        val expected = listOf(
            "5 6 8", "0 -1 0 -1", "[ab ][AB   ][ab]", "2 97", "equal",
            "5", "5 6 8", "0 -1 0 -1", "[ab ][AB   ][ab]", "2 97",
        )
        assertExactOutput(source, expected)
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
            // A scalar and an array with the same name are different variables
            "DIM x AS STRING * 5, x(3) AS STRING * 2",
            "x = \"scalar\" : x(0) = \"array\"",
            "PRINT \"[\"; x; \"][\"; x(0); \"] \"; len(x); \" \"; len(x(0)); \" \"; ubound(x)",
        )
        val expected = listOf(
            "[ab  ][][abcd]", "[ab  ][1234][abcd]", "[123][123][1234 ][123 ][abcd]", "[xabc]",
            "[scala][ar] 5 2 3",
        )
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
            // Array elements
            "DIM a(2) AS STRING * 4, b(1) AS STRING * 2, s AS STRING * 3",
            "a(0) = \"abcd\" : a(1) = \"ef\" : b(1) = \"gh\" : s = \"xyz\" : i% = 1",
            "SWAP a(0), a(i%) : PRINT \"[\"; a(0); \"][\"; a(1); \"]\"",
            "SWAP a(1), b(i%) : PRINT \"[\"; a(1); \"][\"; b(1); \"]\"",
            "SWAP s, a(0) : PRINT \"[\"; s; \"][\"; a(0); \"]\"",
            "SWAP a(1), a(i%) : PRINT \"[\"; a(1); \"]\"",
        )
        val expected = listOf(
            "[xy   ][abc]", "[12   ][xy   ]", "[12   ]",
            "[ef  ][abcd]", "[gh  ][ab]", "[ef ][xyz ]", "[gh  ]",
        )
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
        assertExactOutput(source, expected, "-initial-gc-threshold", "1")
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
        assertExactOutput(source, expected, "-initial-gc-threshold", "1")
    }

    @Test
    fun shouldMakeIllegalCallToMidStatement() {
        val setup = listOf(
            "n& = 32768 : x = 0.5",
            "DIM f AS STRING * 5 : f = \"abcde\" : v$ = \"abcde\"",
            "big$ = string$(40000, \"a\")",
        )
        val arguments = listOf("0", "-1", "6", "7", "2, -1", "n&", "2, n&", "x")
        val statements = listOf("f", "v$").flatMap { target -> arguments.map { "MID$($target, $it) = \"X\"" } } +
            listOf(
                "MID$(empty$, 1) = \"X\"",
                "MID$(empty$, 1, 0) = \"X\"",
                "MID$(big$, n&) = \"X\"",
            )
        assertIllegalFunctionCalls(setup, statements.map { it to "mid$" })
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
