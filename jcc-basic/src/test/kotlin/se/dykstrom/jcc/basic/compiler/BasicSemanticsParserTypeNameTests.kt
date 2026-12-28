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

package se.dykstrom.jcc.basic.compiler

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.common.ast.Declaration
import se.dykstrom.jcc.common.ast.FunctionDefinitionStatement
import se.dykstrom.jcc.common.ast.VariableDeclarationStatement
import se.dykstrom.jcc.common.error.SemanticsException
import se.dykstrom.jcc.common.types.Arr
import se.dykstrom.jcc.common.types.F32
import se.dykstrom.jcc.common.types.F64
import se.dykstrom.jcc.common.types.FixedStr
import se.dykstrom.jcc.common.types.I32
import se.dykstrom.jcc.common.types.I64
import se.dykstrom.jcc.common.types.Str

/**
 * Tests class `BasicSemanticsParser`, especially functionality related to the type name
 * in an AS clause. The name is resolved here, not in the grammar, so that an unknown or
 * unsupported name can be named in the error message.
 *
 * @author Johan Dykstrom
 * @see BasicSemanticsParser
 */
class BasicSemanticsParserTypeNameTests : AbstractBasicSemanticsParserTests() {

    @Test
    fun shouldResolveTypeNames() {
        val program = parse("dim a as double, b as integer, c as string, d as single, e as long")
        val statement = program.statements[0] as VariableDeclarationStatement
        assertEquals(
            listOf(
                Declaration("a", F64.INSTANCE),
                Declaration("b", I64.INSTANCE),
                Declaration("c", Str.INSTANCE),
                Declaration("d", F32.INSTANCE),
                Declaration("e", I32.INSTANCE)
            ),
            statement.declarations
        )
    }

    @Test
    fun shouldResolveStringLengths() {
        assertEquals(
            listOf(FixedStr.from(1), FixedStr.from(5), FixedStr.from(32767), FixedStr.from(16), FixedStr.from(7)),
            declaredTypes("dim a as string * 1, b as STRING * 5, c as string * 32767, d as string * &H10, e as string * 7&")
        )
    }

    @Test
    fun shouldResolveStringLengthFromConstant() {
        assertEquals(
            listOf(FixedStr.from(5), FixedStr.from(10), FixedStr.from(5)),
            declaredTypes("const N = 5, M = N * 2, L& = 5 : dim a as string * N, b as string * M, c as string * L&", 1)
        )
        // The constants are used, but the variables are not
        assertEquals(
            listOf("unused variable: a", "unused variable: b", "unused variable: c"),
            errorListener.warnings.map { it.msg }
        )
    }

    @Test
    fun shouldResolveTypeNamesInAnyCase() {
        parse("dim a as DOUBLE, b as Integer, c as string")
        parse("dim arr(5) as INTEGER")
        parse("def FNfoo(x as Double) = x")
    }

    /**
     * DOUBLE, INTEGER and STRING are not reserved words, since any identifier is
     * accepted as a type name.
     */
    @Test
    fun shouldUseTypeNameAsVariableName() {
        parse("double = 5 : print double")
        parse("dim integer as integer : integer = 5 : print integer")
    }

    @Test
    fun shouldNotParseMisspelledTypeName() {
        parseAndExpectException("dim a as DOBLE", "unknown type 'DOBLE'; did you mean 'DOUBLE'?")
        parseAndExpectException("dim a as INTEGR", "unknown type 'INTEGR'; did you mean 'INTEGER'?")
        parseAndExpectException("dim a as strng", "unknown type 'strng'; did you mean 'STRING'?")
        parseAndExpectException("dim a as SINGL", "unknown type 'SINGL'; did you mean 'SINGLE'?")
        parseAndExpectException("dim a as LONNG", "unknown type 'LONNG'; did you mean 'LONG'?")
    }

    @Test
    fun shouldNotParseInvalidStringLength() {
        val text = """
            const F = 5.0, S = "5", BIG = 32768
            n = 5
            dim a as string * 0, b as string * 32768, c as string * 18446744073709551621
            dim d as string * F, e as string * S, g as string * BIG, h as string * n, i as string * undefined
            dim j as string * -1, k as string * 1.5, l as string * "5"
            """
        assertThrows(SemanticsException::class.java) { parse(text) }
        assertEquals(
            List(11) { "string length must be an integer constant between 1 and 32767" },
            errorListener.errors.map { it.msg }
        )
    }

    @Test
    fun shouldNotParseExpressionAsStringLength() {
        val text = "const N = 5 : dim a as string * 2 + 3, b as string * N * 2, c as string * -N, d as string * foo(1)"
        assertThrows(SemanticsException::class.java) { parse(text) }
        assertEquals(
            List(4) { "string length cannot be an expression; use an integer literal or a constant" },
            errorListener.errors.map { it.msg }
        )
    }

    @Test
    fun shouldReportInvalidStringLengthAtTheLength() {
        parseAndExpectOneException("dim a as string * 0", "string length must be an integer constant")
        assertEquals(18, errorListener.errors[0].column)
    }

    @Test
    fun shouldNotReportStringLengthFromConstantThatHasBeenReported() {
        parseAndExpectOneException("const N = x : dim a as string * N", "constant 'N' is defined with")
    }

    @Test
    fun shouldKeepStringTypeAfterInvalidStringLength() {
        parseAndExpectOneException("dim a as string * 0 : a = \"x\" : print a + \"y\"", "string length must be")
    }

    @Test
    fun shouldNotParseLengthOfOtherTypes() {
        parseAndExpectOneException("dim a as INTEGER * 5", "type 'INTEGER' cannot have a length; only STRING can")
    }

    @Test
    fun shouldNotParseUnknownTypeNameWithLength() {
        parseAndExpectOneException("dim a$ as STRNG * 0", "unknown type 'STRNG'; did you mean 'STRING'?")
    }

    @Test
    fun shouldNotParseUnknownTypeName() {
        parseAndExpectException("dim a as FOO", "unknown type 'FOO'")
        parseAndExpectException("dim a as PERSON", "unknown type 'PERSON'")
    }

    @Test
    fun shouldResolveSingleAndLongArrayElementTypes() {
        val program = parse("dim arr(5) as SINGLE, brr(5) as LONG")
        val statement = program.statements[0] as VariableDeclarationStatement
        assertEquals(
            listOf(Arr.from(1, F32.INSTANCE), Arr.from(1, I32.INSTANCE)),
            statement.declarations.map { it.type() }
        )
    }

    @Test
    fun shouldNotParseUnknownArrayElementType() {
        parseAndExpectException("dim arr(5) as DOBLE", "unknown type 'DOBLE'; did you mean 'DOUBLE'?")
    }

    @Test
    fun shouldResolveSingleAndLongParameterTypes() {
        val program = parse("def FNfoo(x as SINGLE, n as Long) = 1")
        val statement = program.statements[0] as FunctionDefinitionStatement
        assertEquals(listOf(F32.INSTANCE, I32.INSTANCE), statement.declarations().map { it.type() })
    }

    @Test
    fun shouldNotParseUnknownParameterType() {
        parseAndExpectException("def FNfoo(x as DOBLE) = x", "unknown type 'DOBLE'; did you mean 'DOUBLE'?")
    }

    /**
     * A bad type name does not stop the analysis, so several of them are reported in one compile.
     */
    @Test
    fun shouldReportAllBadTypeNames() {
        assertThrows(SemanticsException::class.java) { parse("dim a as SINGL, b as DOBLE, c as LONNG") }
        assertEquals(
            listOf(
                "unknown type 'SINGL'; did you mean 'SINGLE'?",
                "unknown type 'DOBLE'; did you mean 'DOUBLE'?",
                "unknown type 'LONNG'; did you mean 'LONG'?"
            ),
            errorListener.errors.map { it.msg }
        )
    }

    /**
     * A declaration whose type name is unknown carries on with the unknown type, so nothing it is
     * used for afterwards is reported against a type the compiler picked for it.
     */
    @Test
    fun shouldNotReportUsesOfAVariableWithAnUnknownTypeName() {
        parseAndExpectException("dim arr(5) as STRONG : arr(0) = \"a\"", "unknown type 'STRONG'")
        assertEquals(1, errorListener.errors.size, errorListener.errors.toString())
    }

    @Test
    fun shouldNotReportUsesOfAScalarWithAnUnknownTypeName() {
        parseAndExpectException("dim a as STRONG : a = \"x\" : print a", "unknown type 'STRONG'")
        assertEquals(1, errorListener.errors.size, errorListener.errors.toString())
    }

    @Test
    fun shouldKeepTheTypeTheNameImpliesAfterAnUnknownTypeName() {
        // The suffix and DEFtype are the programmer's own statements about the type, unlike the
        // default type, so the checks that follow still have something true to work with
        parseAndExpectException("dim a$ as STRONG : a$ = 1", "you cannot assign a value of type integer")
        assertEquals(2, errorListener.errors.size, errorListener.errors.toString())
    }

    private fun declaredTypes(text: String, index: Int = 0) =
        (parse(text).statements[index] as VariableDeclarationStatement).declarations.map { it.type() }
}
