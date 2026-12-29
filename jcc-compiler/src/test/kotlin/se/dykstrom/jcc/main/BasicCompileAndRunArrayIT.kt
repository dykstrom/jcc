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

import org.junit.jupiter.api.Test
import se.dykstrom.jcc.main.Language.BASIC

/**
 * Compile-and-run integration tests for BASIC, specifically for arrays.
 *
 * @author Johan Dykstrom
 */
class BasicCompileAndRunArrayIT : AbstractIntegrationTests() {

    @Test
    fun shouldDefineArrays() {
        compileAndRun(
            BASIC,
            listOf(
                "dim a%(10) as integer, f#(10) as double, s$(10) as string",
                "a%(3) = 9 : f#(4) = 9.7 : s$(9) = \"foo\"",
                "print a%(0); \" \"; a%(3); \" \"; f#(4); \" \"; s$(9)",
                // Without AS clause
                "dim b%(10), c$(10), d(10)",
                "b%(0) = 17 : c$(0) = \"foo\" : d(0) = 1.5",
                "print b%(0); \" \"; c$(0); \" \"; d(0)",
                // With the type from a DEFtype statement
                "defint e",
                "dim e(10)",
                "e(3) = 7 \\ 2",
                "print e(3)",
                // With a constant as the upper bound, which is inclusive
                "const MAX = 100",
                "dim g%(MAX) as integer",
                "print g%(MAX)",
                // With several dimensions
                "dim h%(10, 5, 2) as integer",
                "print h%(3, 2, 1)",
            ),
            listOf("0 9 9.700000 foo", "17 foo 1.500000", "3", "0", "0")
        )
    }

    /**
     * An undefined array is defined implicitly, with the inclusive upper bound 10 in every dimension,
     * just like in QuickBASIC. It gets its element type from the type specifier, from a DEFtype
     * statement, or from the default type, which is single.
     */
    @Test
    fun shouldDefineUndefinedArraysImplicitly() {
        compileAndRun(
            BASIC,
            listOf(
                // Read before writing
                "print a%(3)",
                // The first and last elements
                "b%(0) = 1 : b%(10) = 2",
                "print b%(0) + b%(10)",
                // Several dimensions
                "c%(2, 3) = 5 : c%(10, 10) = 6",
                "print c%(2, 3); \" \"; c%(10, 10)",
                // Other types
                "d(3) = 1.5 : e$(3) = \"foo\"",
                "print d(3); \" \"; e$(3)",
            ),
            listOf("0", "3", "5 6", "1.500000 foo")
        )
    }

    @Test
    fun shouldSetAndGetAllArrayElementsWithOptionBase1() {
        compileAndRun(
            BASIC,
            listOf(
                "option base 1",
                "dim a(7) as integer",
                "for i% = 1 to 7 : a(i%) = 10 - i% : next",
                "for i% = lbound(a) to ubound(a) : print i%; \"=\"; a(i%) : next",
                "swap a(1), a(7)",
                "print a(1); \"-\"; a(7)",
                // Two dimensions
                "dim b(2, 3) as integer",
                "for x% = 1 to 2 : for y% = 1 to 3 : b(x%, y%) = 10 * x% + y% : next : next",
                "for x% = 1 to 2",
                "  for y% = 1 to 3 : print b(x%, y%); \" \"; : next",
                "  print",
                "next",
                // Setting an element does not affect adjacent arrays
                "dim a1(1) as integer, a2(1) as integer, a3(2) as integer",
                "a1(1) = 11 : a2(1) = 21 : a3(1) = 31 : a3(2) = 32",
                "print a1(1); \" \"; a2(1); \" \"; a3(1); \" \"; a3(2)",
                // The implicit declaration is added to the start of the program, before any
                // OPTION BASE, but the base still applies to the implicitly defined array
                "c%(3) = 7",
                "print c%(3); \" \"; lbound(c%); \" \"; ubound(c%)",
            ),
            listOf(
                "1=9", "2=8", "3=7", "4=6", "5=5", "6=4", "7=3",
                "3-9",
                "11 12 13", "21 22 23",
                "11 21 31 32",
                "7 1 10",
            )
        )
    }

    @Test
    fun arraySubscriptsCanBeExpressions() {
        compileAndRun(
            BASIC,
            listOf(
                "dim a%(10, 5) as integer, b as integer",
                "let b = 1 + 4",
                "a%(4, 2) = 5",
                "print a%(b - 1, abs(-2))",
                // Function calls
                "a%(abs(-3), cint(2.2)) = val(\"77\")",
                "print a%(cint(1.7 + 1.3), cint(val(\"2\")))",
                // Floats are rounded half-to-even to integers, on both sides of an assignment
                "a%(abs(-6.1), 2.2) = val(\"78\")",
                "print a%(4.6 + 1.3, val(\"2\"))",
                "dim c%(10) as integer",
                "c%(1.7) = 7",
                "print c%(2); \" \"; c%(2.4)",
                // Array elements
                "dim d%(10, 5) as integer",
                "d%(7, 1) = 7",
                "d%(7, 2) = 1",
                "d%(d%(7, 1), d%(7, 2)) = d%(d%(7, 1), 2) + 13",
                "print d%(d%(0, 0) + 7, d%(7, 2))",
            ),
            listOf("5", "77", "78", "7 7", "14")
        )
    }

    @Test
    fun shouldPrintAllElementsOfUnassignedArrays() {
        compileAndRun(
            BASIC,
            listOf(
                "dim a%(3) as integer, a#(3) as double, a$(3) as string",
                "dim index as integer",
                "while index <= 3",
                "  print a%(index); \" \"; a#(index); \" [\"; a$(index); \"]\"",
                "  index = index + 1",
                "wend"
            ),
            List(4) { "0 0.000000 []" }
        )
    }

    @Test
    fun shouldDefineLargeStringArray() {
        // String elements are emitted with an explicit per-element initializer,
        // so this proves that Clang copes with a large one.
        compileAndRun(
            BASIC,
            listOf(
                "dim a$(10000) as string",
                "a$(10000) = \"foo\"",
                "print \"[\"; a$(0); \"]\"; a$(10000)"
            ),
            listOf("[]foo")
        )
    }

    @Test
    fun shouldDefineSingleAndLongArrays() {
        compileAndRun(
            BASIC,
            listOf(
                "dim a!(3)",
                "dim b(3) as long",
                "a!(1) = 1.5",
                "b(2) = 70000",
                "c!(2) = 2.25",        // implicitly defined
                "d&(3) = -9",          // implicitly defined
                "k& = 2",
                "x! = 1.5",            // rounds to 2
                "print a!(1); \" \"; b(k&); \" \"; c!(x!); \" \"; d&(3)",
                "print lbound(a!); \" \"; ubound(a!); \" \"; lbound(b); \" \"; ubound(b); \" \"; ubound(c!); \" \"; ubound(d&)",
            ),
            listOf("1.500000 70000 2.250000 -9", "0 3 0 3 10 10")
        )
    }

    @Test
    fun shouldSetAndGetAllArrayElements() {
        compileAndRun(
            BASIC,
            listOf(
                "dim a(7) as integer",
                "for i% = 0 to 7 : a(i%) = 10 - i% : next",
                "for i% = 0 to 7 : print i%; \"=\"; a(i%) : next",
                // Two dimensions
                "dim b(2, 3) as integer",
                "for x% = 0 to 2 : for y% = 0 to 3 : b(x%, y%) = 10 * x% + y% : next : next",
                "for x% = 0 to 2",
                "  for y% = 0 to 3 : print b(x%, y%); \" \"; : next",
                "  print",
                "next",
                // Setting an element does not affect adjacent arrays
                "dim a1(1) as integer, a2(1) as integer, a3(2) as integer",
                "a1(0) = 10 : a1(1) = 11 : a2(0) = 20 : a2(1) = 21 : a3(0) = 30 : a3(1) = 31 : a3(2) = 32",
                "print a1(0); \" \"; a1(1); \" \"; a2(0); \" \"; a2(1); \" \"; a3(0); \" \"; a3(1); \" \"; a3(2)",
            ),
            listOf(
                "0=10", "1=9", "2=8", "3=7", "4=6", "5=5", "6=4", "7=3",
                "0 1 2 3", "10 11 12 13", "20 21 22 23",
                "10 11 20 21 30 31 32",
            )
        )
    }

    @Test
    fun shouldSetAndGetAllStringArrayElements() {
        compileAndRun(
            BASIC,
            listOf(
                "dim s(7) as string",
                "dim i as integer",
                "",
                "i = 0",
                "while i <= 7",
                "  s(i) = \"i=\" + ltrim$(str$(i))",
                "  i = i + 1",
                "wend",
                "i = 0",
                "while i <= 7",
                "  print s(i)",
                "  i = i + 1",
                "wend",
                "",
                "i = 0",
                "while i <= 7",
                "  s(i) = \"i=\" + ltrim$(str$(i * 10))",
                "  i = i + 1",
                "wend",
                "i = 0",
                "while i <= 7",
                "  print s(i)",
                "  i = i + 1",
                "wend"
            ),
            listOf(
                "i=0", "i=1", "i=2", "i=3", "i=4", "i=5", "i=6", "i=7",
                "i=0", "i=10", "i=20", "i=30", "i=40", "i=50", "i=60", "i=70"
            )
        )
    }

    @Test
    fun shouldSwapArrayElements() {
        compileAndRun(
            BASIC,
            listOf(
                "dim a%(10) as integer, b%(5) as integer, c% as integer, f#(5) as double, s$(2) as string",
                // An element and a variable
                "a%(3) = 9 : c% = 4",
                "swap a%(3), c%",
                "print a%(3); \"-\"; c%",
                // Elements in different arrays
                "b%(1) = 5",
                "swap a%(3), b%(1)",
                "print a%(3); \"-\"; b%(1)",
                // Elements in the same array
                "a%(7) = 3",
                "swap a%(3), a%(7)",
                "print a%(3); \"-\"; a%(7)",
                "s$(0) = \"foo\" : s$(1) = \"bar\"",
                "swap s$(0), s$(1)",
                "print s$(0); \"-\"; s$(1)",
                // Elements of different types
                "a%(3) = 9 : f#(1) = 3.14",
                "swap a%(3), f#(1)",
                "print a%(3); \"-\"; f#(1)",
            ),
            listOf("4-9", "5-4", "3-5", "bar-foo", "3-9.000000")
        )
    }
}
