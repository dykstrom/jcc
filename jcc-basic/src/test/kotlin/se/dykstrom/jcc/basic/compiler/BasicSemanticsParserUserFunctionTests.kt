/*
 * Copyright (C) 2023 Johan Dykstrom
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

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_2_0
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_3_14
import se.dykstrom.jcc.basic.BasicTests.Companion.FUN_F32_TO_F32
import se.dykstrom.jcc.basic.BasicTests.Companion.FUN_F64_TO_F32
import se.dykstrom.jcc.basic.BasicTests.Companion.FUN_I64_F64_TO_F32
import se.dykstrom.jcc.basic.BasicTests.Companion.FUN_STR_TO_STR
import se.dykstrom.jcc.basic.BasicTests.Companion.FUN_TO_F32
import se.dykstrom.jcc.basic.BasicTests.Companion.FUN_TO_STR
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_STR_X
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_A
import se.dykstrom.jcc.basic.ast.statement.PrintStatement
import se.dykstrom.jcc.basic.compiler.BasicSymbols.BF_ABS_I64
import se.dykstrom.jcc.common.ast.CastToFloatExpression
import se.dykstrom.jcc.common.ast.Declaration
import se.dykstrom.jcc.common.ast.FunctionCallExpression
import se.dykstrom.jcc.common.ast.FunctionDefinitionStatement
import se.dykstrom.jcc.common.ast.IntegerLiteral.ONE
import se.dykstrom.jcc.common.ast.VariableDeclarationStatement
import se.dykstrom.jcc.common.error.Warning.UNDEFINED_VARIABLE
import se.dykstrom.jcc.common.symbols.Scope
import se.dykstrom.jcc.common.types.*

/**
 * Tests class `BasicSemanticsParser`, especially functionality related to function definitions.
 *
 * @author Johan Dykstrom
 * @see BasicSemanticsParser
 */
class BasicSemanticsParserUserFunctionTests : AbstractBasicSemanticsParserTests() {

    @BeforeEach
    fun setUp() {
        // Define some functions for testing
        defineFunction(BF_ABS_I64)
    }

    @Test
    fun shouldParseNoArgDefFnExpression() {
        // Given
        val ident = Identifier("FNbar", FUN_TO_F32)
        // The integer body is promoted to the function's single return type (issue #52)
        val fds = FunctionDefinitionStatement(0, 0, ident, listOf(), CastToFloatExpression(0, 0, ONE, F32.INSTANCE))
        val expectedStatements = listOf(fds)

        // When
        val program = parse("DEF FNbar() = 1")

        // Then
        assertEquals(expectedStatements, program.statements)
    }

    @Test
    fun shouldParseNoArgDefFnExpressionWithTypeSpecifier() {
        // Given
        val ident = Identifier("FNbar$", FUN_TO_STR)
        val fds = FunctionDefinitionStatement(0, 0, ident, listOf(), SL_A)
        val expectedStatements = listOf(fds)

        // When
        val program = parse("DEF FNbar$() = \"A\"")

        // Then
        assertEquals(expectedStatements, program.statements)
    }

    @Test
    fun shouldParseOneArgDefaultDefFnExpression() {
        // Given
        val ident = Identifier("FNfoo", FUN_F32_TO_F32)
        val args = listOf(Declaration(0, 0, "f", F32.INSTANCE))
        // The integer body is promoted to the function's single return type (issue #52)
        val fds = FunctionDefinitionStatement(0, 0, ident, args, CastToFloatExpression(0, 0, ONE, F32.INSTANCE))
        val expectedStatements = listOf(fds)

        // When
        val program = parse("DEF FNfoo(f) = 1")

        // Then
        assertEquals(expectedStatements, program.statements)
    }

    @Test
    fun shouldParseDefFnExpressionWithStringArg() {
        // Given
        val ident = Identifier("FNbar$", FUN_STR_TO_STR)
        val fds = FunctionDefinitionStatement(0, 0, ident, listOf(DECL_STR_X), IDE_STR_X)
        val expectedStatements = listOf(fds)

        // When
        val program = parse("DEF FNbar$(x AS STRING) = x")

        // Then
        assertEquals(expectedStatements, program.statements)
        // Function parameter should not have been added to the global symbol table
        assertFalse { symbolTable.contains("x") }
        // Function should have been added to the global symbol table
        assertTrue { symbolTable.containsFunction("FNbar$") }
    }

    @Test
    fun shouldParseDefFnExpressionWithManyArgs() {
        // Given
        val functionType = Fun.from(listOf(Str.INSTANCE, F64.INSTANCE, I64.INSTANCE), Str.INSTANCE)
        val ident = Identifier("FNbar$", functionType)
        val declarations = listOf(
            Declaration(0, 0, "x", Str.INSTANCE),
            Declaration(0, 0, "y", F64.INSTANCE),
            Declaration(0, 0, "z", I64.INSTANCE)
        )
        val fds = FunctionDefinitionStatement(0, 0, ident, declarations, IDE_STR_X)
        val expectedStatements = listOf(fds)

        // When
        val program = parse("DEF FNbar$(x AS STRING, y AS DOUBLE, z AS INTEGER) = x")

        // Then
        assertEquals(expectedStatements, program.statements)
    }

    @Test
    fun shouldParseDefFnExpressionThatReturnsGlobalVariable() {
        // Given
        val vds = VariableDeclarationStatement(listOf(DECL_STR_X), Scope.GLOBAL)
        val ident = Identifier("FNbar$", FUN_TO_STR)
        val fds = FunctionDefinitionStatement(0, 0, ident, listOf(), IDE_STR_X)
        val expectedStatements = listOf(vds, fds)

        // When
        val program = parse("""
            DIM x AS STRING
            DEF FNbar$() = x
            """)

        // Then
        assertEquals(expectedStatements, program.statements)
        // Variable should have been added to the global symbol table
        assertTrue { symbolTable.contains("x") }
        // Function should have been added to the global symbol table
        assertTrue { symbolTable.containsFunction("FNbar$") }
    }

    @Test
    fun shouldParseCallToDefFnExpression() {
        // Given
        val ident = Identifier("FNbar", FUN_TO_F32)
        // The integer body is promoted to the function's single return type (issue #52)
        val fds = FunctionDefinitionStatement(0, 0, ident, listOf(), CastToFloatExpression(0, 0, ONE, F32.INSTANCE))
        val fce = FunctionCallExpression(0, 0, ident, listOf())
        // PRINT widens the single result to double
        val ps = PrintStatement(0, 0, listOf(CastToFloatExpression(0, 0, fce, F64.INSTANCE)))
        val expectedStatements = listOf(fds, ps)

        // When
        val program = parse("""
            DEF FNbar() = 1
            PRINT FNbar()
            """)

        // Then
        assertEquals(expectedStatements, program.statements)
    }

    @Test
    fun oneExpressionFunctionCanCallAnother() {
        // Given
        val identBar = Identifier("FNbar", FUN_TO_F32)
        // The integer body is promoted to FNbar's single return type (issue #52)
        val fdsBar = FunctionDefinitionStatement(0, 0, identBar, listOf(), CastToFloatExpression(0, 0, ONE, F32.INSTANCE))
        val fce = FunctionCallExpression(0, 0, identBar, listOf())
        val identFoo = Identifier("FNfoo", FUN_TO_F32)
        // FNbar() already returns single, so FNfoo's body needs no cast
        val fdsFoo = FunctionDefinitionStatement(0, 0, identFoo, listOf(), fce)
        val expectedStatements = listOf(fdsBar, fdsFoo)

        // When
        val program = parse("""
            DEF FNbar() = 1
            DEF FNfoo() = FNbar()
            """)

        // Then
        assertEquals(expectedStatements, program.statements)
        // Functions should have been added to the global symbol table
        assertTrue { symbolTable.containsFunction("FNbar") }
        assertTrue { symbolTable.containsFunction("FNfoo") }
    }

    @Test
    fun twoFunctionsWithSameNameDifferentSignature() {
        // Given
        val ident1 = Identifier("FNbar", FUN_F64_TO_F32)
        val declarations1 = listOf(Declaration(0, 0, "x", F64.INSTANCE))
        val fds1 = FunctionDefinitionStatement(0, 0, ident1, declarations1, FL_2_0)

        val ident2 = Identifier("FNbar", FUN_I64_F64_TO_F32)
        val declarations2 = listOf(
            Declaration(0, 0, "x", I64.INSTANCE),
            Declaration(0, 0, "y", F64.INSTANCE)
        )
        val fds2 = FunctionDefinitionStatement(0, 0, ident2, declarations2, FL_3_14)
        val expectedStatements = listOf(fds1, fds2)

        // When
        val program = parse(
            """
            DEF FNbar(x AS DOUBLE) = 2.0
            DEF FNbar(x AS INTEGER, y AS DOUBLE) = 3.14
            """
        )

        // Then
        assertEquals(expectedStatements, program.statements)
        // Functions should have been added to the global symbol table
        assertTrue { symbolTable.containsFunction("FNbar", listOf(F64.INSTANCE)) }
        assertTrue { symbolTable.containsFunction("FNbar", listOf(I64.INSTANCE, F64.INSTANCE)) }
    }

    @Test
    fun userDefinedFunctionNamesAreCaseSensitive() {
        parseAndExpectException("""
            DEF FNbar() = 0
            PRINT FNBar()
            """,
            "undefined function: FNBar")
    }

    @Test
    fun shouldAlsoValidateDefFnExpression() {
        parseAndExpectException("DEF FNbar() = abs(\"\")", "function call: abs(string)")
    }

    @Test
    fun shouldNotReturnExpressionWithInvalidType() {
        parseAndExpectException("DEF FNbar() = \"\"", "function 'FNbar' with return type single")
    }

    @Test
    fun shouldNotDefineFunctionThatExists() {
        parseAndExpectException("""
            DEF FNbar(x AS STRING) = 0
            DEF FNbar(y AS STRING) = 1
            """,
            "function 'FNbar(Str) -> F32'")
    }

    @Test
    fun argumentsCannotHaveSameNames() {
        parseAndExpectException("DEF FNbar(x AS DOUBLE, x AS INTEGER) = 1.0", "parameter 'x' is already defined")
    }

    @Test
    fun argumentsCannotBeFixedLengthStrings() {
        parseAndExpectOneException(
            "DEF FNbar$(x AS STRING * 5) = x + \"y\"",
            "parameter 'x' cannot be a fixed-length string; use 'AS STRING'"
        )
    }

    // Calls to FN functions that are not defined (issue #114):

    @Test
    fun shouldNotDefineImplicitArrayForCallToFunctionDefinedBelow() {
        parseAndExpectOneException("""
            DEF FNbar%(y AS INTEGER) = FNfoo%(y)
            DEF FNfoo%(x AS INTEGER) = x
            PRINT FNbar%(7)
            """,
            "undefined function: FNfoo%")
        assertFalse(symbolTable.containsArray("FNfoo%"))
    }

    @Test
    fun shouldNotDefineImplicitArrayForCallToUndefinedStringFunction() {
        parseAndExpectOneException("DEF FNbar$(y AS INTEGER) = FNfoo$(y)", "undefined function: FNfoo$")
    }

    @Test
    fun shouldNotDefineImplicitArrayForLowerCaseFnName() {
        parseAndExpectOneException("PRINT fnfoo%(1, 2.5)", "undefined function: fnfoo%")
    }

    @Test
    fun shouldReportReadOfUndefinedFunctionWithoutParentheses() {
        parseAndExpectOneException("PRINT FNfoo% + 1", "undefined function: FNfoo%")
        assertFalse(symbolTable.contains("FNfoo%"))
    }

    @Test
    fun shouldStillDefineImplicitArrayForOtherNames() {
        parseAndExpectWarning("PRINT foo(3)", "undefined array: foo", UNDEFINED_VARIABLE)
    }

    @Test
    fun shouldCallFunctionDefinedAbove() {
        parse("""
            DEF FNfoo%(x AS INTEGER) = x
            DEF FNbar% = 7
            PRINT FNfoo%(FNbar%) + FNbar%()
            """)
        assertFalse(errorListener.hasErrors())
        assertFalse(symbolTable.containsArray("FNfoo%"))
    }
}
