/*
 * Copyright (C) 2017 Johan Dykstrom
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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_F32_X
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_I64_A
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_STR_S
import se.dykstrom.jcc.basic.compiler.BasicSymbols.*
import se.dykstrom.jcc.common.ast.IntegerLiteral.ONE
import se.dykstrom.jcc.common.ast.IntegerLiteral.TWO
import se.dykstrom.jcc.common.error.Warning.FLOAT_CONVERSION
import se.dykstrom.jcc.common.ast.AssignStatement
import se.dykstrom.jcc.common.ast.Expression
import se.dykstrom.jcc.common.ast.FunctionCallExpression
import se.dykstrom.jcc.common.ast.VariableDeclarationStatement
import se.dykstrom.jcc.common.symbols.Scope

/**
 * Tests class `BasicSemanticsParser`, especially functionality related to function calls.
 *
 * @author Johan Dykstrom
 * @see BasicSemanticsParser
 */
class BasicSemanticsParserFunctionTests : AbstractBasicSemanticsParserTests() {

    @BeforeEach
    fun setUp() {
        // Define some functions for testing
        defineFunction(BF_ABS_I64)
        defineFunction(BF_COMMAND)
        defineFunction(BF_INSTR_STR_STR)
        defineFunction(BF_INSTR_I64_STR_STR)
        // Function 'lbound' takes a generic array as argument
        defineFunction(BF_LBOUND_ARR)
        defineFunction(BF_LBOUND_ARR_I64)
        // Function 'sum' is overloaded with different number of arguments
        defineFunction(FUN_SUM1)
        defineFunction(FUN_SUM2)
        defineFunction(FUN_SUM3)
        defineFunction(FUN_TWO_F64_F64)
    }

    @Test
    fun shouldParseCall() {
        parse("let a% = abs(1)")
        parse("let c$ = command$()")
        parse("let f = two(1.0, 2.0)")
    }

    @Test
    fun shouldParseOverloadedFunctionCall() {
        parse("let a% = sum(1)")
        parse("let a% = sum(1, 2)")
        parse("let a% = sum(1, 2, 3)")
    }

    @Test
    fun shouldParseCallWithoutParens() {
        // Given
        val expression = FunctionCallExpression(0, 0, BF_COMMAND.identifier, listOf())
        val statement = AssignStatement(0, 0, INE_STR_S, expression)
        val expectedStatements = listOf(statement)

        // When
        val program = parse("let s$ = command$")

        // Then
        assertEquals(expectedStatements, program.statements)
        val parsedStatement = program.statements[0] as AssignStatement
        val parsedExpression = parsedStatement.rhsExpression as FunctionCallExpression
        assertEquals(BF_COMMAND, parsedExpression.function())
    }

    @Test
    fun shouldParseCallWithTypeCastArguments() {
        parse("let f = two(1.0, 2)")
        parse("let f = two(1, 2.0)")
        parse("let f = two(1, 2)")
    }

    @Test
    fun shouldParseCallWithTypeCastReturnValue() {
        parse("let a% = two(1.0, 2.0)")
        parse("dim b as integer : b = two(1.0, 2.0)")
        parse("let f# = abs(7)")
        parse("dim g as double : g = abs(7)")
    }

    @Test
    fun shouldParseFunctionCallAsFactor() {
        parse("let a% = sum(-1) * 55")
    }

    @Test
    fun shouldParseCallAndFindType() {
        // Given
        val expression = FunctionCallExpression(0, 0, BF_ABS_I64.identifier, listOf(ONE))
        val statement = AssignStatement(0, 0, INE_I64_A, expression)
        val expectedStatements = listOf(statement)

        // When
        val program = parse("a% = abs(1)")

        // Then
        assertEquals(expectedStatements, program.statements)
        val parsedStatement = program.statements[0] as AssignStatement
        val parsedExpression = parsedStatement.rhsExpression as FunctionCallExpression
        assertEquals(BF_ABS_I64, parsedExpression.function())
    }

    @Test
    fun shouldParseCallWithFunCallArgs() {
        // Given
        val fe1 = FunctionCallExpression(0, 0, BF_ABS_I64.identifier, listOf(ONE))
        val fe2 = FunctionCallExpression(0, 0, BF_ABS_I64.identifier, listOf<Expression>(fe1))
        val fe3 = FunctionCallExpression(0, 0, BF_ABS_I64.identifier, listOf<Expression>(fe2))
        val assignStatement = AssignStatement(0, 0, INE_I64_A, fe3)
        val expectedStatements = listOf(assignStatement)

        // When
        val program = parse("let a% = abs(abs(abs(1)))")

        // Then
        assertEquals(expectedStatements, program.statements)
    }

    @Test
    fun shouldParseFunctionCallWithUndefinedVariable() {
        parse("let a% = sum(b%)")
        parse("let a% = sum(h%, i%, j%)")
        parse("let f# = two(s#, t#)")
        parse("let f# = two(s, t)")
    }

    @Test
    fun shouldParseFunctionCallWithTypedVariable() {
        parse("defint b : let a% = sum(b)")
        parse("defint b-d : let a% = sum(b, c, d)")
        parse("defdbl s-u, v-z : let f = two(u, v)")
    }

    @Test
    fun shouldReplaceIdeWithIne() {
        // Given
        symbolTable.addArray(IDENT_ARR_I64_X, DECL_ARR_I64_X)
        val originalArgs = listOf(IDE_F32_X)

        // When
        val updatedArgs = semanticsParser.replaceIdesWithInesForArrays(originalArgs, symbolTable)

        // Then
        assertEquals(1, updatedArgs.size)
        assertEquals(INE_ARR_I64_X, updatedArgs[0])
    }

    @Test
    fun shouldReplaceSeveralIdesWithInes() {
        // Given
        symbolTable.addArray(IDENT_ARR_I64_X, DECL_ARR_I64_X)
        val originalArgs = listOf(IDE_F32_X, TWO, INE_ARR_I64_X)

        // When
        val updatedArgs = semanticsParser.replaceIdesWithInesForArrays(originalArgs, symbolTable)

        // Then
        assertEquals(3, updatedArgs.size)
        assertEquals(INE_ARR_I64_X, updatedArgs[0])
        assertEquals(TWO, updatedArgs[1])
        assertEquals(INE_ARR_I64_X, updatedArgs[2])
    }

    @Test
    fun shouldParseCallWithArrayArgument() {
        // Given
        val dimStatement = VariableDeclarationStatement(listOf(DECL_ARR_I64_X), Scope.GLOBAL)
        val functionCallExpression = FunctionCallExpression(0, 0, BF_LBOUND_ARR.identifier, listOf(INE_ARR_I64_X))
        val assignStatement = AssignStatement(0, 0, INE_I64_A, functionCallExpression)
        val expectedStatements = listOf(dimStatement, assignStatement)

        // When
        val program = parse(
            """
            dim x(3) as integer
            a% = lbound(x)
            """
        )

        // Then
        assertEquals(expectedStatements, program.statements)
    }

    @Test
    fun shouldParseCallWithArrayArgumentWithNameClash() {
        // Given
        val dimStatement0 = VariableDeclarationStatement(listOf(DECL_STR_X), Scope.GLOBAL)
        val dimStatement1 = VariableDeclarationStatement(listOf(DECL_ARR_I64_X), Scope.GLOBAL)
        val functionCallExpression = FunctionCallExpression(0, 0, BF_LBOUND_ARR.identifier, listOf(INE_ARR_I64_X))
        val assignStatement = AssignStatement(0, 0, INE_I64_A, functionCallExpression)
        val expectedStatements = listOf(dimStatement0, dimStatement1, assignStatement)

        // When
        val program = parse(
            """
            dim x as string
            dim x(3) as integer
            a% = lbound(x)
            """
        )

        // Then
        assertEquals(expectedStatements, program.statements)
    }

    @Test
    fun shouldParseCallWithArrayWhenFixedLengthStringHasSameName() {
        val program = parse(
            """
            dim x as string * 5
            dim x(3) as integer
            a% = lbound(x)
            """
        )

        val call = (program.statements.last() as AssignStatement).rhsExpression as FunctionCallExpression
        assertEquals(listOf(INE_ARR_I64_X), call.args)
    }

    @Test
    fun shouldParseCallWithArrayAndIntegerArguments() {
        // Given
        val dimStatement0 = VariableDeclarationStatement(listOf(DECL_STR_X), Scope.GLOBAL)
        val dimStatement1 = VariableDeclarationStatement(listOf(DECL_ARR_I64_X), Scope.GLOBAL)
        val functionCallExpression = FunctionCallExpression(0, 0, BF_LBOUND_ARR_I64.identifier, listOf(INE_ARR_I64_X, ONE))
        val assignStatement = AssignStatement(0, 0, INE_I64_A, functionCallExpression)
        val expectedStatements = listOf(dimStatement0, dimStatement1, assignStatement)

        // When
        val program = parse(
            """
            dim x as string
            dim x(3) as integer
            a% = lbound(x, 1)
            """
        )

        // Then
        assertEquals(expectedStatements, program.statements)
    }

    @Test
    fun shouldNotParseCallToUndefined() {
        // With only numeric arguments this would be an implicitly defined array instead
        parseAndExpectException("print foo(\"1\", 2, 3)", "undefined function")
    }

    @Test
    fun shouldNotParseCallToVariable() {
        parseAndExpectException("""
            LET a = 5
            PRINT a()
        """, "undefined function")
    }

    @Test
    fun shouldNotParseCallWithWrongReturnType() {
        parseAndExpectException("let number% = command$", "a value of type string")
    }

    @Test
    fun shouldNotParseCallWithWrongNumberOfArgs() {
        parseAndExpectException("print abs(1, 2)", "found no match for function call: abs(integer, integer)")
        parseAndExpectException("print command$(1)", "found no match for function call: command$(integer)")
        parseAndExpectException("print sum()", "found no match for function call: sum()")
    }

    @Test
    fun shouldNotParseCallWithWrongArgTypes() {
        parseAndExpectException("print abs(\"-1\")", "found no match for function call: abs(string)")
        parseAndExpectException("print two(\"-1\", 1.0)", "found no match for function call: two(string, single)")
        parseAndExpectException("print sum(1, \"\", 0)", "found no match for function call: sum(integer, string, integer)")
    }

    @Test
    fun shouldNotParseCallWithDefaultWrongArgTypes() {
        parseAndExpectException("foo = instr(x, y)", "found no match for function call: instr(single, single)")
    }

    @Test
    fun shouldNotWarnAboutTheGuessedTypeOfACallThatDidNotResolve() {
        parseAndExpectException("a% = abs(\"banan\")", "found no match for function call: abs(string)")
        assertTrue(
            errorListener.warnings.none { it.warning == FLOAT_CONVERSION },
            errorListener.warnings.toString()
        )
    }
}
