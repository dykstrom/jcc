/*
 * Copyright (C) 2019 Johan Dykstrom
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

package se.dykstrom.jcc.basic.optimization

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_I64_A
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_STR_S
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_A
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_B
import se.dykstrom.jcc.basic.ast.statement.JustifyStatement
import se.dykstrom.jcc.basic.ast.statement.MidStatement
import se.dykstrom.jcc.basic.ast.statement.PrintStatement
import se.dykstrom.jcc.basic.ast.statement.RandomizeStatement
import se.dykstrom.jcc.basic.ast.statement.SleepStatement
import se.dykstrom.jcc.basic.compiler.BasicSymbols
import se.dykstrom.jcc.basic.type.BasicTypeManager
import se.dykstrom.jcc.common.ast.AddExpression
import se.dykstrom.jcc.common.ast.AstProgram
import se.dykstrom.jcc.common.ast.IntegerLiteral.ONE
import se.dykstrom.jcc.common.ast.IntegerLiteral.TWO
import se.dykstrom.jcc.common.ast.IntegerLiteral.ZERO
import se.dykstrom.jcc.common.ast.MulExpression
import se.dykstrom.jcc.common.ast.NotEqualExpression
import se.dykstrom.jcc.common.ast.StringLiteral
import se.dykstrom.jcc.common.ast.WhileStatement
import se.dykstrom.jcc.common.utils.OptimizationOptions

/**
 * Tests class `BasicAstOptimizer`.
 *
 * @author Johan Dykstrom
 * @see BasicAstOptimizer
 */
class BasicAstOptimizerTests {

    private val symbolTable = BasicSymbols()
    private val typeManager = BasicTypeManager()

    private val optimizer = BasicAstOptimizer(typeManager, symbolTable)

    @BeforeEach
    fun init() {
        OptimizationOptions.INSTANCE.level = 1
    }

    @AfterEach
    fun tearDown() {
        OptimizationOptions.INSTANCE.level = 0
    }

    @Test
    fun shouldReplaceExprNotEqualToZeroWithJustExprInWhile() {
        val expression = NotEqualExpression(0, 0, ZERO, IDE_I64_A)
        val whileStatement = WhileStatement(0, 0, expression, listOf(PrintStatement(0, 0, listOf(ONE))))

        val optimizedProgram = optimizer.program(AstProgram(0, 0, listOf(whileStatement)))

        assertEquals(IDE_I64_A, (optimizedProgram.statements[0] as WhileStatement).expression)
    }

    @Test
    fun shouldOptimizeJustifyStatement() {
        val statement = JustifyStatement(0, 0, JustifyStatement.Side.RIGHT, INE_STR_S, AddExpression(0, 0, SL_A, SL_B))

        val optimizedProgram = optimizer.program(AstProgram(0, 0, listOf(statement)))

        assertEquals(statement.withValue(StringLiteral(0, 0, "AB")), optimizedProgram.statements[0])
    }

    @Test
    fun shouldOptimizeMidStatement() {
        val sum = AddExpression(0, 0, ONE, ONE)
        val value = AddExpression(0, 0, SL_A, SL_B)
        val withLength = MidStatement(0, 0, INE_STR_S, sum, sum, value)
        val withoutLength = MidStatement(0, 0, INE_STR_S, sum, null, value)

        val optimizedProgram = optimizer.program(AstProgram(0, 0, listOf(withLength, withoutLength)))

        val expectedValue = StringLiteral(0, 0, "AB")
        assertEquals(MidStatement(0, 0, INE_STR_S, TWO, TWO, expectedValue), optimizedProgram.statements[0])
        assertEquals(MidStatement(0, 0, INE_STR_S, TWO, null, expectedValue), optimizedProgram.statements[1])
    }

    @Test
    fun shouldOptimizePrintStatement() {
        // Given
        val addExpression = AddExpression(0, 0, ONE, ONE)
        val mulExpression = MulExpression(0, 0, IDE_I64_A, ZERO)
        val printStatement = PrintStatement(0, 0, listOf(addExpression, mulExpression))
        val program = AstProgram(0, 0, listOf(printStatement))

        val expectedStatement = PrintStatement(0, 0, listOf(TWO, ZERO))

        // When
        val optimizedProgram = optimizer.program(program)
        val optimizedStatements = optimizedProgram.statements

        // Then
        assertEquals(1, optimizedStatements.size)
        assertEquals(expectedStatement, optimizedStatements[0])
    }

    @Test
    fun shouldOptimizePrintStatementWithTrailingSeparator() {
        // Given
        val printStatement = PrintStatement(0, 0, listOf(AddExpression(0, 0, ONE, ONE), null))
        val program = AstProgram(0, 0, listOf(printStatement))

        // When
        val optimizedProgram = optimizer.program(program)

        // Then
        assertEquals(PrintStatement(0, 0, listOf(TWO, null)), optimizedProgram.statements[0])
    }

    @Test
    fun shouldOptimizeRandomizeStatement() {
        // Given
        val addExpression = AddExpression(0, 0, ONE, ONE)
        val randomizeStatement = RandomizeStatement(0, 0, addExpression)
        val program = AstProgram(0, 0, listOf(randomizeStatement))

        val expectedStatement = RandomizeStatement(0, 0, TWO)

        // When
        val optimizedProgram = optimizer.program(program)
        val optimizedStatements = optimizedProgram.statements

        // Then
        assertEquals(1, optimizedStatements.size)
        assertEquals(expectedStatement, optimizedStatements[0])
    }

    @Test
    fun shouldOptimizeSleepStatement() {
        // Given
        val addExpression = AddExpression(ONE, ONE)
        val sleepStatement = SleepStatement(0, 0, addExpression)
        val program = AstProgram(0, 0, listOf(sleepStatement))

        val expectedStatement = SleepStatement(0, 0, TWO)

        // When
        val optimizedProgram = optimizer.program(program)
        val optimizedStatements = optimizedProgram.statements

        // Then
        assertEquals(1, optimizedStatements.size)
        assertEquals(expectedStatement, optimizedStatements[0])
    }
}
