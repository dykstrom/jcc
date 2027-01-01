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

/**
 * Compile-and-run integration tests for BASIC, focusing on control structures.
 *
 * @author Johan Dykstrom
 */
class BasicCompileAndRunControlStructuresIT : AbstractIntegrationTests() {

    @Test
    fun whileLoops() {
        val source = listOf(
            "DIM a AS INTEGER, b AS INTEGER",
            "WHILE a < 5",
            "  PRINT a",
            "  a = a + 1",
            "WEND",
            // Nested
            "a = 0",
            "WHILE a < 3",
            "  b = 0",
            "  WHILE b < 3",
            "    PRINT a; b",
            "    b = b + 1",
            "  WEND",
            "  a = a + 1",
            "WEND",
        )
        val expected = listOf(
            "0", "1", "2", "3", "4",
            "00", "01", "02", "10", "11", "12", "20", "21", "22",
        )
        compileAndRun(BASIC, source, expected)
    }

    @Test
    fun whileAndIfWithAnyNumericCondition() {
        // A condition of any numeric type is true when it is non-zero, as in QuickBASIC
        val source = listOf(
            "x! = 1.5",
            "WHILE x!",
            "  PRINT x!",
            "  x! = x! - 0.5",
            "WEND",
            "n& = 2",
            "WHILE n&",
            "  PRINT n&",
            "  n& = n& - 1",
            "WEND",
            "d# = 0.25",
            "WHILE d#",
            "  PRINT d#",
            "  d# = 0",
            "WEND",
            "IF 0.5 THEN PRINT \"a\" ELSE PRINT \"b\"",
            "IF 0.0 THEN PRINT \"c\" ELSE PRINT \"d\"",
            "IF 0& THEN PRINT \"e\" ELSE PRINT \"f\"",
            "IF -1& THEN PRINT \"g\"",
            "IF x! THEN PRINT \"h\" ELSE PRINT \"i\"",
        )
        val expected = listOf(
            "1.500000", "1.000000", "0.500000",
            "2", "1",
            "0.250000",
            "a", "d", "f", "g", "i",
        )
        compileAndRunAtEachLevel(BASIC, source, expected)
    }

    @Test
    fun ifStatements() {
        val source = listOf(
            "DIM a AS INTEGER",
            "WHILE a < 5",
            "  IF a MOD 2 = 0 THEN",
            "    PRINT a",
            "  END IF",
            "  a = a + 1",
            "WEND",
            // Nested
            "IF 0 THEN",
            "  IF 1 THEN",
            "    PRINT 11",
            "  ELSE",
            "    PRINT 12",
            "  END IF",
            "ELSE",
            "  IF 3 THEN",
            "    PRINT 13",
            "  ELSE",
            "    PRINT 14",
            "  END IF",
            "END IF",
            // Floats
            "f# = 3.5",
            "IF f# > 0.0 AND f# < 10.0 THEN",
            "  PRINT \"between\"",
            "END IF",
            "IF f# > 10.0 THEN",
            "  PRINT \"greater\"",
            "END IF",
            "IF f# > 10.0 THEN",
            "  PRINT \"greater\"",
            "ELSE",
            "  PRINT \"not greater\"",
            "END IF",
            "IF f# <= 10.0 THEN",
            "  IF 7.0 > f# THEN",
            "    PRINT \"less than 7\"",
            "  ELSE",
            "    PRINT \"greater than 7\"",
            "  END IF",
            "END IF",
            // ELSEIF
            "x = 7",
            "IF x < 5 THEN",
            "  PRINT 5",
            "ELSEIF x < 10 THEN",
            "  PRINT 10",
            "  PRINT 10",
            "ELSE",
            "  PRINT \"else\"",
            "END IF",
        )
        val expected = listOf("0", "2", "4", "13", "between", "not greater", "less than 7", "10", "10")
        compileAndRun(BASIC, source, expected)
    }

    @Test
    fun shouldGotoLabel() {
        val source = listOf(
            "10 PRINT 10",
            "20 GOTO 40",
            "30 PRINT 30",
            "40 PRINT 40",
            // Dead code after GOTO
            "50 GOTO 60: PRINT \"dead\"",
            "60 PRINT 60",
            // The target is a comment
            "70 GOTO 90",
            "80 PRINT 80",
            "90 REM hi!",
            "100 PRINT 100",
            // The target is an assignment
            "110 GOTO 130",
            "120 PRINT 120",
            "130 x% = 130",
            "140 PRINT x%",
        )
        compileAndRun(BASIC, source, listOf("10", "40", "60", "100", "130"))
    }

    @Test
    fun forLoopWithStep() {
        val source = listOf(
            "FOR i% = 1 TO 3",
            "  PRINT i%",
            "NEXT i%",
            "FOR i% = 3 TO 1 STEP -1",
            "  PRINT i%",
            "NEXT",
            // Non-constant step
            "s% = 2",
            "FOR i% = 1 TO 7 STEP s%",
            "  PRINT i%",
            "NEXT",
            "s% = -3",
            "FOR i% = 9 TO 1 STEP s%",
            "  PRINT i%",
            "NEXT",
            // Fractional step
            "FOR x# = 0 TO 1 STEP 0.25",
            "  PRINT x#",
            "NEXT x#",
            // The step is rounded to the counter's type: 3.3 to 3, and 2.5 to the even 2
            "DIM k AS INTEGER",
            "FOR k = 1 TO 5 STEP 3.3",
            "  PRINT k",
            "NEXT",
            "FOR k = 1 TO 5 STEP 2.5",
            "  PRINT k",
            "NEXT",
        )
        val expected = listOf(
            "1", "2", "3", "3", "2", "1",
            "1", "3", "5", "7", "9", "6", "3",
            "0.000000", "0.250000", "0.500000", "0.750000", "1.000000",
            "1", "4", "1", "3", "5",
        )
        compileAndRun(BASIC, source, expected)
    }

    @Test
    fun forLoopWithEachCounterType() {
        val source = listOf(
            "FOR x! = 0 TO 1 STEP 0.25",
            "  PRINT x!",
            "NEXT",
            "FOR x! = 1 TO 0 STEP -0.5",
            "  PRINT x!",
            "NEXT x!",
            "FOR n& = 1 TO 3",
            "  PRINT n&",
            "NEXT",
            // The bounds and the step are converted to the counter's type, so a LONG counter
            // rounds 1.5 to 2 and 4.5 to the even 4
            "FOR n& = 1.5 TO 4.5 STEP 1.5",
            "  PRINT n&",
            "NEXT n&",
            // Without STEP. A counter with no type suffix is SINGLE.
            "FOR i = 1 TO 3: PRINT i: NEXT",
            "FOR i! = 1.5 TO 3: PRINT i!: NEXT",
            "FOR i% = 1 TO 3: PRINT i%: NEXT",
            "FOR i& = 4 TO 6: PRINT i&: NEXT",
            "FOR i# = 0.25 TO 2: PRINT i#: NEXT",
        )
        val expected = listOf(
            "0.000000", "0.250000", "0.500000", "0.750000", "1.000000",
            "1.000000", "0.500000", "0.000000",
            "1", "2", "3",
            "2", "4",
            // Without STEP
            "1.000000", "2.000000", "3.000000",
            "1.500000", "2.500000",
            "1", "2", "3",
            "4", "5", "6",
            "0.250000", "1.250000",
        )
        compileAndRunAtEachLevel(BASIC, source, expected)
    }

    @Test
    fun forLoopCounter() {
        val source = listOf(
            // Zero iterations
            "FOR i% = 5 TO 1",
            "  PRINT \"never\"",
            "NEXT",
            "PRINT i%",
            "FOR i% = 1 TO 5 STEP -1",
            "  PRINT \"never\"",
            "NEXT",
            // After the loop
            "FOR i% = 1 TO 3",
            "NEXT",
            "PRINT i%",
            "FOR i% = 3 TO 1 STEP -1",
            "NEXT",
            "PRINT i%",
            "PRINT \"counter\"",
            // Changing the counter in the body changes the loop
            "FOR i% = 1 TO 5",
            "  PRINT i%",
            "  IF i% = 2 THEN i% = 4",
            "NEXT",
            "PRINT i%",
            "PRINT \"end and step\"",
            // Changing the end and the step in the body does not
            "n% = 3",
            "s% = 1",
            "FOR i% = 1 TO n% STEP s%",
            "  PRINT i%",
            "  n% = 100",
            "  s% = 10",
            "NEXT",
        )
        val expected = listOf(
            "5", "4", "0",
            "counter", "1", "2", "5", "6",
            "end and step", "1", "2", "3",
        )
        compileAndRun(BASIC, source, expected)
    }

    @Test
    fun forLoopEndsAtLimitOfCounterType() {
        val source = listOf(
            "FOR n& = 2147483646 TO 2147483647",
            "  PRINT n&",
            "NEXT",
            // The counter has wrapped around
            "PRINT n&",
            "FOR n& = -2147483647 TO -2147483647 - 1 STEP -1",
            "  PRINT n&",
            "NEXT",
            "PRINT \"integer\"",
            "FOR i% = 9223372036854775806 TO 9223372036854775807",
            "  PRINT i%",
            "NEXT",
            "FOR i% = -9223372036854775807 TO -9223372036854775807 - 1 STEP -1",
            "  PRINT i%",
            "NEXT",
            "PRINT \"step\"",
            // The next value would pass both the end and the limit
            "s& = 7",
            "FOR n& = 2147483630 TO 2147483645 STEP s&",
            "  PRINT n&",
            "NEXT",
            "s& = -7",
            "FOR n& = -2147483630 TO -2147483645 STEP s&",
            "  PRINT n&",
            "NEXT",
        )
        val expected = listOf(
            "2147483646", "2147483647", "-2147483648",
            "-2147483647", "-2147483648",
            "integer",
            "9223372036854775806", "9223372036854775807",
            "-9223372036854775807", "-9223372036854775808",
            "step",
            "2147483630", "2147483637", "2147483644",
            "-2147483630", "-2147483637", "-2147483644",
        )
        compileAndRun(BASIC, source, expected)
    }

    @Test
    fun nestedAndOneLineForLoops() {
        val source = listOf(
            "FOR i% = 1 TO 2",
            "  FOR j% = 1 TO 3",
            "    PRINT i% * 10 + j%",
            "  NEXT j%",
            "NEXT i%",
            "FOR i% = 1 TO 2",
            "  FOR j% = 1 TO 2",
            "    PRINT i% * 10 + j%",
            "NEXT j%, i%",
            "FOR i% = 1 TO 3: PRINT i%: NEXT: PRINT \"done\"",
        )
        val expected = listOf(
            "11", "12", "13", "21", "22", "23",
            "11", "12", "21", "22",
            "1", "2", "3", "done",
        )
        compileAndRun(BASIC, source, expected)
    }

    @Test
    fun forLoopWithGotoAndGosubInBody() {
        val source = listOf(
            "FOR i% = 1 TO 4",
            "  IF i% = 2 THEN GOTO 100",
            "  GOSUB 200",
            "100 NEXT i%",
            "END",
            "200 PRINT i%",
            "RETURN",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("1", "3", "4"))
    }

    @Test
    fun exitFor() {
        val source = listOf(
            "FOR i% = 1 TO 10",
            "  IF i% = 3 THEN EXIT FOR",
            "  PRINT i%",
            "NEXT",
            "PRINT i%",
            "FOR j% = 1 TO 10: PRINT j%: EXIT FOR: NEXT",
            "PRINT j%",
            "PRINT \"inner\"",
            "FOR i% = 1 TO 3",
            "  FOR j% = 1 TO 3",
            "    IF j% > i% THEN",
            "      EXIT FOR",
            "    END IF",
            "    PRINT i% * 10 + j%",
            "  NEXT j%",
            "NEXT i%",
            "PRINT \"while\"",
            "FOR i% = 1 TO 3",
            "  j% = 0",
            "  WHILE j% < 5",
            "    j% = j% + 1",
            "    IF i% = 2 AND j% = 2 THEN EXIT FOR",
            "    PRINT i% * 10 + j%",
            "  WEND",
            "NEXT",
            "PRINT \"after\"; i%; j%",
        )
        val expected = listOf(
            "1", "2", "3", "1", "1",
            "inner", "11", "21", "22", "31", "32", "33",
            "while", "11", "12", "13", "14", "15", "21", "after22",
        )
        compileAndRun(BASIC, source, expected)
    }

    @Test
    fun shouldGosubLabel() {
        val source = listOf(
            "10 PRINT 10",
            "20 GOSUB 100",
            "30 PRINT 30",
            "40 GOSUB 200",
            "50 PRINT 50",
            // In WHILE and IF
            "DIM a AS INTEGER",
            "WHILE a < 4",
            "  IF a MOD 2 <> 0 THEN",
            "    GOSUB 100",
            "    GOSUB 100",
            "  ELSE",
            "    GOSUB 200",
            "  END IF",
            "  LET a = a + 1",
            "60 WEND",
            // The target is an assignment
            "GOSUB 300",
            "PRINT x%; y$",
            // Labels with type suffix
            "GOSUB sub$",
            "GOTO done%",
            "PRINT \"skipped\"",
            "done%: PRINT \"done\"",
            "END",
            "",
            "100 PRINT 100",
            "110 RETURN",
            // Dead code after RETURN
            "200 PRINT 200: RETURN: PRINT \"dead\"",
            "300 x% = 10",
            "310 y$ = \"Hello!\"",
            "320 RETURN",
            "sub$: PRINT \"in sub\"",
            "RETURN",
        )
        val expected = listOf(
            "10", "100", "30", "200", "50",
            "200", "100", "100", "200", "100", "100",
            "10Hello!",
            "in sub", "done",
        )
        compileAndRun(BASIC, source, expected)
    }

    @Test
    fun shouldOnGotoWithSourceLabelNamedLikeAGeneratedOne() {
        // ON GOTO generates labels called L0, L1, ...; a source label of the same name used to
        // collide with them and clang rejected the module.
        val source = listOf(
            "10 DIM a AS INTEGER",
            "20 a = 2",
            "30 ON a GOTO L0, L1",
            "40 END",
            "",
            "L0: PRINT \"at L0\"",
            "50 GOTO 40",
            "L1: PRINT \"at L1\"",
            "60 GOTO 40",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        // ON ... GOTO is 1-based, so a = 2 selects the second target.
        runAndAssertSuccess(listOf(), listOf("at L1"))
    }

    @Test
    fun shouldOnGoto() {
        val source = listOf(
            "10 DIM a AS INTEGER",
            "20 a = 0",
            "30 ON a GOTO 100, 200, 300",
            "40 PRINT 40",
            "50 a = a + 1",
            "60 ON a GOTO 100, 200, 300",
            "70 PRINT 70",
            "80 END",
            "",
            "100 PRINT 100",
            "110 GOTO 50",
            "200 PRINT 200",
            "210 GOTO 50",
            "300 PRINT 300",
            "310 GOTO 50",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "40",
                "100",
                "200",
                "300",
                "70",
            ),
        )
    }

    @Test
    fun shouldOnGosub() {
        val source = listOf(
            "10 DIM a AS INTEGER",
            "20 a = 0",
            "30 ON a GOSUB 100, 200, 300",
            "40 PRINT 40",
            "50 a = a + 1",
            "60 ON a GOSUB 100, 200, 300",
            "61 a = a + 1",
            "62 ON a GOSUB 100, 200, 300",
            "70 PRINT 70",
            "80 END",
            "",
            "100 PRINT 100",
            "110 RETURN",
            "200 PRINT 200",
            "210 RETURN",
            "300 PRINT 300",
            "310 RETURN",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(
            listOf(),
            listOf(
                "40",
                "100",
                "200",
                "70",
            ),
        )
    }

    @Test
    fun shouldEndInThenClause() {
        val source = listOf(
            "x = 3",
            "print \"before\"",
            "if x < 5 then",
            "  end",
            "end if",
            "print \"after\"",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("before"))
    }

    @Test
    fun shouldRunOneLineIfs() {
        val source = listOf(
            "10 x% = 7",
            "20 if x% = 5 then 30 else print 20 : goto 40",
            "30 print 30",
            "40 print 40",
            "50 if x% <> 5 goto 60 else 70",
            "60 print 60",
            "70 print 70",
            "80 end",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("20", "40", "60", "70"))
    }

    @Test
    fun shouldExitAfterGosub() {
        val source = listOf(
            "10 gosub 20",
            "20 print 17",
            "30 end",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("17"))
    }

    @Test
    fun shouldExitAfterGosubWithRWGB() {
        val source = listOf(
            "10 gosub 20",
            "15 return",
            "20 print 17",
            "30 end",
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        runAndAssertSuccess(listOf(), listOf("17"))
    }

    @Test
    fun shouldReturnWithoutGosub() {
        val source = listOf(
            "10 print 1",
            "20 return", // RETURN without GOSUB
        )
        val sourcePath = createSourceFile(source, BASIC)
        compileAndAssertSuccess(sourcePath, BASIC)
        // The error message goes to stderr, which is read before the buffered stdout.
        // Note that both message and exit value differ from QuickBASIC 4.5, which
        // prints 'Error: RETURN without GOSUB' to stdout and exits with 0.
        runAndAssertSuccess(
            listOf(),
            listOf("Error: GOSUB stack underflow (RETURN without GOSUB)", "1"),
            1,
        )
    }
}
