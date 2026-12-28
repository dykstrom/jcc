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

package se.dykstrom.jcc.col.compiler

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import se.dykstrom.jcc.common.ast.FloatLiteral.FL_F64_1_0
import se.dykstrom.jcc.common.ast.IntegerLiteral.M_ONE
import se.dykstrom.jcc.common.error.SyntaxException
import se.dykstrom.jcc.col.ast.expression.MalformedFloatLiteral
import se.dykstrom.jcc.col.ast.statement.FunCallStatement
import se.dykstrom.jcc.col.ast.statement.TypeDefStatement
import se.dykstrom.jcc.col.ColTests.Companion.FL_1_5
import se.dykstrom.jcc.col.ColTests.Companion.FL_1_5_F32
import se.dykstrom.jcc.col.ColTests.Companion.FL_17_0_F32
import se.dykstrom.jcc.col.ColTests.Companion.IDE_UNK_A
import se.dykstrom.jcc.col.ColTests.Companion.IDE_UNK_B
import se.dykstrom.jcc.col.ColTests.Companion.IL_17
import se.dykstrom.jcc.col.ColTests.Companion.IL_17_I32
import se.dykstrom.jcc.col.ColTests.Companion.IL_18
import se.dykstrom.jcc.col.ColTests.Companion.IL_1_000
import se.dykstrom.jcc.col.ColTests.Companion.IL_5
import se.dykstrom.jcc.col.ColTests.Companion.NT_BOOL
import se.dykstrom.jcc.col.ColTests.Companion.NT_F64
import se.dykstrom.jcc.col.ColTests.Companion.NT_I64
import se.dykstrom.jcc.col.ColTests.Companion.verify
import se.dykstrom.jcc.common.ast.*
import se.dykstrom.jcc.common.ast.BooleanLiteral.FALSE
import se.dykstrom.jcc.common.ast.BooleanLiteral.TRUE
import se.dykstrom.jcc.common.ast.IntegerLiteral.ONE
import se.dykstrom.jcc.common.ast.IntegerLiteral.ZERO
import se.dykstrom.jcc.common.types.F32
import se.dykstrom.jcc.common.types.F64
import se.dykstrom.jcc.common.types.Fun
import se.dykstrom.jcc.common.types.I32
import se.dykstrom.jcc.common.types.I64
import se.dykstrom.jcc.common.types.NamedType
import se.dykstrom.jcc.common.types.I128

class ColSyntaxParserTests : AbstractColSyntaxParserTests() {

    @Test
    fun shouldParseEmptyProgram() {
        assertTrue { parse("").statements.isEmpty() }
    }

    @Test
    fun shouldParseComment() {
        assertTrue { parse("// comment").statements.isEmpty() }
    }

    @Test
    fun shouldParseEmptyPrintln() {
        verify(parse("call println()"), printlnCall())
    }

    @Test
    fun shouldParseTabAsWhitespace() {
        verify(parse("call\tprintln(\t)"), printlnCall())
    }

    @Test
    fun shouldParsePrintlnAndComment() {
        verify(parse("call println() // comment"), printlnCall())
    }

    @Test
    fun shouldParseCallWithCallKeyword() {
        val statement = parse("call println(7)").statements[0] as FunCallStatement
        assertTrue(statement.hasCall())
    }

    @Test
    fun shouldParseBareCallWithoutCallKeyword() {
        val statement = parse("println(7)").statements[0] as FunCallStatement
        assertFalse(statement.hasCall())
        assertEquals("println", statement.expression().identifier.name())
    }

    @Test
    fun shouldParseLiterals() {
        // Decimal
        verify(parse("call println(1)"), printlnCall(ONE))
        verify(parse("call println(-1)"), printlnCall(M_ONE))
        verify(parse("call println(1_000)"), printlnCall(IL_1_000))

        // Binary
        verify(parse("call println(0b1)"), printlnCall(ONE))
        verify(parse("call println(0b101)"), printlnCall(IL_5))

        // Hexadecimal
        verify(parse("call println(0x05)"), printlnCall(IL_5))
        verify(parse("call println(0x11)"), printlnCall(IL_17))

        // Floating point
        verify(parse("call println(1.0)"), printlnCall(FL_F64_1_0))

        // Boolean
        verify(parse("call println(true)"), printlnCall(TRUE))
        verify(parse("call println(false)"), printlnCall(FALSE))
    }

    @Test
    fun shouldParseUppercaseHexLiteral() {
        verify(parse("call println(0xFE)"), printlnCall(IntegerLiteral(0, 0, "254", I64.INSTANCE)))
        verify(parse("call println(0xff)"), printlnCall(IntegerLiteral(0, 0, "255", I64.INSTANCE)))
    }

    @Test
    fun shouldParseLowercaseExponentLiteral() {
        verify(parse("call println(1e9)"), printlnCall(FloatLiteral(0, 0, "1.0E+9", F64.INSTANCE)))
        verify(parse("call println(1E9)"), printlnCall(FloatLiteral(0, 0, "1.0E+9", F64.INSTANCE)))
        verify(parse("call println(1.5e-3)"), printlnCall(FloatLiteral(0, 0, "1.5E-3", F64.INSTANCE)))
    }

    @Test
    fun shouldParseIntegerLiteralsWithTypeSuffix() {
        verify(parse("call println(17i32)"), printlnCall(IL_17_I32))
        verify(parse("call println(17i64)"), printlnCall(IL_17))
        verify(parse("call println(-17i32)"), printlnCall(IntegerLiteral(0, 0, "-17", I32.INSTANCE)))
        verify(parse("call println(10_000i32)"), printlnCall(IntegerLiteral(0, 0, "10000", I32.INSTANCE)))
        verify(parse("call println(10_000i64)"), printlnCall(IntegerLiteral(0, 0, "10000", I64.INSTANCE)))
        verify(parse("call println(17i128)"), printlnCall(IntegerLiteral(0, 0, "17", I128.INSTANCE)))
        verify(parse("call println(10_000i128)"), printlnCall(IntegerLiteral(0, 0, "10000", I128.INSTANCE)))
        verify(parse("call println(170141183460469231731687303715884105727i128)"), printlnCall(IntegerLiteral(0, 0, "170141183460469231731687303715884105727", I128.INSTANCE)))
        verify(parse("call println(-170141183460469231731687303715884105728i128)"), printlnCall(IntegerLiteral(0, 0, "-170141183460469231731687303715884105728", I128.INSTANCE)))
    }

    @Test
    fun shouldParseFloatLiteralsWithTypeSuffix() {
        verify(parse("call println(1.5f32)"), printlnCall(FL_1_5_F32))
        verify(parse("call println(1.5f64)"), printlnCall(FL_1_5))
        verify(parse("call println(-1.5f32)"), printlnCall(FloatLiteral(0, 0, "-1.5", F32.INSTANCE)))
        verify(parse("call println(1E9f32)"), printlnCall(FloatLiteral(0, 0, "1.0E+9", F32.INSTANCE)))
        verify(parse("call println(1E9f64)"), printlnCall(FloatLiteral(0, 0, "1.0E+9", F64.INSTANCE)))
        verify(parse("call println(1_234.456_7f32)"), printlnCall(FloatLiteral(0, 0, "1234.4567", F32.INSTANCE)))
    }

    @Test
    fun shouldParseIntegerShapedFloatLiteralsWithTypeSuffix() {
        verify(parse("call println(17f32)"), printlnCall(FL_17_0_F32))
        verify(parse("call println(17f64)"), printlnCall(FloatLiteral(0, 0, "17.0", F64.INSTANCE)))
        verify(parse("call println(-17f32)"), printlnCall(FloatLiteral(0, 0, "-17.0", F32.INSTANCE)))
        verify(parse("call println(10_000f64)"), printlnCall(FloatLiteral(0, 0, "10000.0", F64.INSTANCE)))
    }

    @Test
    fun shouldNotParseFloatLiteralWithIntegerSuffix() {
        assertThrows<SyntaxException> { parse("call println(1.5i32)") }
        assertThrows<SyntaxException> { parse("call println(1.5i64)") }
        assertThrows<SyntaxException> { parse("call println(1.5i128)") }
    }

    @Test
    fun shouldNotParseHexOrBinaryLiteralWithTypeSuffix() {
        assertThrows<SyntaxException> { parse("call println(0x17i32)") }
        assertThrows<SyntaxException> { parse("call println(0b101i64)") }
        assertThrows<SyntaxException> { parse("call println(0x17i128)") }
    }

    @Test
    fun shouldParseLiteralsWiderThanTheirType() {
        // The range is checked in semantic analysis
        verify(parse("call println(9223372036854775808)"), printlnCall(IntegerLiteral(0, 0, "9223372036854775808", I64.INSTANCE)))
        verify(parse("call println(2147483648i32)"), printlnCall(IntegerLiteral(0, 0, "2147483648", I32.INSTANCE)))
        verify(parse("call println(170141183460469231731687303715884105728i128)"), printlnCall(IntegerLiteral(0, 0, "170141183460469231731687303715884105728", I128.INSTANCE)))
        verify(parse("call println(0xffff_ffff_ffff_ffff)"), printlnCall(IntegerLiteral(0, 0, "18446744073709551615", I64.INSTANCE)))
        verify(parse("call println(0b1${"0".repeat(64)})"), printlnCall(IntegerLiteral(0, 0, "18446744073709551616", I64.INSTANCE)))
    }

    @Test
    fun shouldParseFloatLiteralInDifferentFormats() {
        assertEquals("1.0", extractFloat("call println(1.0)"))
        assertEquals("17.5", extractFloat("call println(17.5)"))
        assertEquals("0.99", extractFloat("call println(0.99)"))
        assertEquals("1.0E+2", extractFloat("call println(1E2)"))
        assertEquals("5.678E+9", extractFloat("call println(5.678E+9)"))
        assertEquals("0.3E-10", extractFloat("call println(0.3E-10)"))
        assertEquals("1234.4567", extractFloat("call println(1_234.456_7)"))
    }

    @Test
    fun shouldParseFloatLiteralWithoutWholePartAsMarker() {
        // '.99' lexes as a malformed-float token; the error is caught in semantic analysis (see ColSemanticsParserTests)
        verify(parse("call println(.99)"), printlnCall(MalformedFloatLiteral(0, 0, ".99")))
    }

    @Test
    fun shouldParseFloatLiteralWithoutFractionAsMarker() {
        // '17.' lexes as a malformed-float token; the error is caught in semantic analysis (see ColSemanticsParserTests)
        verify(parse("call println(17.)"), printlnCall(MalformedFloatLiteral(0, 0, "17.")))
    }

    @Test
    fun shouldNotParseFloatLiteralWithoutWholePart() {
        // A trailing exponent still leaves a stray token, so this stays a syntax error
        assertThrows<SyntaxException> { parse("call println(.3E-10)") }
    }

    @Test
    fun shouldNotParseFloatLiteralWithoutFraction() {
        assertThrows<SyntaxException> { parse("call println(17.E5)") }
    }

    @Test
    fun shouldParseArithmeticExpression() {
        verify(parse("call println(1 + 0)"), printlnCall(AddExpression(0, 0, ONE, ZERO)))
        verify(parse("call println(1 - 0)"), printlnCall(SubExpression(0, 0, ONE, ZERO)))
        verify(parse("call println(1 * 0)"), printlnCall(MulExpression(0, 0, ONE, ZERO)))
        verify(parse("call println(1 / 1.0)"), printlnCall(DivExpression(0, 0, ONE, FL_F64_1_0)))
        verify(parse("call println(1 div 5)"), printlnCall(IDivExpression(0, 0, ONE, IL_5)))
        verify(parse("call println(1 mod 5)"), printlnCall(ModExpression(0, 0, ONE, IL_5)))
    }

    @Test
    fun shouldParseNegatedAdd() {
        // Given
        val ae = AddExpression(0, 0, IL_5, IL_17)
        val ne = NegateExpression(0, 0, ae)
        val statement = printlnCall(ne)

        // When
        val program = parse("call println(-(5 + 17))")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseDivSubMod() {
        // Given
        val de = IDivExpression(0, 0, IL_17, IL_5)
        val me = ModExpression(0, 0, IL_17, IL_5)
        val ae = AddExpression(0, 0, de, me)
        val statement = printlnCall(ae)

        // When
        val program = parse("call println(17 div 5 + 17 mod 5)")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseBitwiseExpression() {
        verify(parse("call println(1 & 5)"), printlnCall(AndExpression(ONE, IL_5)))
        verify(parse("call println(1 | 5)"), printlnCall(OrExpression(ONE, IL_5)))
        verify(parse("call println(1 ^ 5)"), printlnCall(XorExpression(ONE, IL_5)))
        verify(parse("call println(~5)"), printlnCall(NotExpression(IL_5)))
        verify(parse("call println(~5 | 17)"), printlnCall(OrExpression(NotExpression(IL_5), IL_17)))
        verify(parse("call println(5 | 17 & 1)"), printlnCall(OrExpression(IL_5, AndExpression(IL_17, ONE))))
    }

    @Test
    fun shouldParseRelationalExpression() {
        verify(parse("call println(1 == 5)"), printlnCall(EqualExpression(ONE, IL_5)))
        verify(parse("call println(1 != 5)"), printlnCall(NotEqualExpression(ONE, IL_5)))
        verify(parse("call println(1 < 5)"), printlnCall(LessExpression(ONE, IL_5)))
        verify(parse("call println(1 <= 5)"), printlnCall(LessOrEqualExpression(ONE, IL_5)))
        verify(parse("call println(1 > 5)"), printlnCall(GreaterExpression(0, 0, ONE, IL_5)))
        verify(parse("call println(1 >= 5)"), printlnCall(GreaterOrEqualExpression(0, 0, ONE, IL_5)))
    }

    @Test
    fun shouldParseLogicalExpression() {
        verify(parse("call println(true and false)"), printlnCall(LogicalAndExpression(0, 0, TRUE, FALSE)))
        verify(parse("call println(true or false)"), printlnCall(LogicalOrExpression(0, 0, TRUE, FALSE)))
        verify(parse("call println(true xor false)"), printlnCall(LogicalXorExpression(0, 0, TRUE, FALSE)))
        verify(parse("call println(not true)"), printlnCall(LogicalNotExpression(0, 0, TRUE)))
    }

    @Test
    fun shouldParseIfExpression() {
        // Given
        val ie = IfExpression(TRUE, IL_5, IL_17)
        val statement = printlnCall(ie)

        // When
        val program = parse("call println(if true then 5 else 17)")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseNestedIfExpression() {
        // Given
        val ie0 = IfExpression(EqualExpression(IDE_UNK_A, ZERO), IL_5, IL_17)
        val ie1 = IfExpression(EqualExpression(IDE_UNK_A, IDE_UNK_B), IL_18, M_ONE)
        val ie2 = IfExpression(EqualExpression(IDE_UNK_B, ZERO), ie0, ie1)
        val statement = printlnCall(ie2)

        // When
        val program = parse("call println(if b == 0 then if a == 0 then 5 else 17 else if a == b then 18 else -1)")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTwoStatements() {
        // Given
        val statement0 = printlnCall(ZERO)
        val statement1 = printlnCall(ONE)

        // When
        val program = parse(
            """
            call println(0)
            call println(1)
            """)

        // Then
        verify(program, statement0, statement1)
    }

    @Test
    fun shouldParseTwoStatementsWithoutArgs() {
        // Given
        val statement0 = printlnCall()
        val statement1 = printlnCall()

        // When
        val program = parse(
            """
            call println()
            call println()
            """)

        // Then
        verify(program, statement0, statement1)
    }

    @Test
    fun shouldParseTypeDefinitionOverI64() {
        // Given
        val statement = TypeDefStatement("Foo", NT_I64)

        // When
        val program = parse("type Foo as i64")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTypeDefinitionOverBool() {
        // Given
        val statement = TypeDefStatement("Foo", NT_BOOL)

        // When
        val program = parse("type Foo as bool")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTypeDefinitionOverFunctionTypeNoArgs() {
        // Given
        val statement = TypeDefStatement("Foo", Fun.from(listOf(), NT_I64))

        // When
        val program = parse("type Foo as () -> i64")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTypeDefinition() {
        // Given
        val statement = TypeDefStatement("Meters", NT_F64)

        // When
        val program = parse("type Meters as f64")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTypeDefinitionOverString() {
        // Given
        val statement = TypeDefStatement("Name", NamedType("string"))

        // When
        val program = parse("type Name as string")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTypeDefinitionOverFunctionTypeOneArg() {
        // Given
        val statement = TypeDefStatement("Foo", Fun.from(listOf(NT_I64), NT_I64))

        // When
        val program = parse("type Foo as (i64) -> i64")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTypeDefinitionOverFunctionTypeTwoArgs() {
        // Given
        val statement = TypeDefStatement("Foo", Fun.from(listOf(NT_F64, NT_I64), NT_F64))

        // When
        val program = parse("type Foo as (f64, i64) -> f64")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTypeDefinitionOverFunctionTypeWithFunctionTypeReturn() {
        // Given
        val type = Fun.from(listOf(NT_I64), Fun.from(listOf(NT_F64), NT_F64))
        val statement = TypeDefStatement("Foo", type)

        // When
        val program = parse("type Foo as (i64) -> (f64) -> f64")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTypeDefinitionOverFunctionTypeWithFunctionTypeArg() {
        // Given
        val type = Fun.from(listOf(Fun.from(listOf(NT_F64), NT_F64)), NT_I64)
        val statement = TypeDefStatement("Foo", type)

        // When
        val program = parse("type Foo as ((f64) -> f64) -> i64")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseTypeDefinitionOverFunctionTypeWithSeveralFunctionTypes() {
        // Given
        val argTypes = listOf(NT_I64, Fun.from(listOf(NT_F64), NT_F64), NT_I64)
        val returnType = Fun.from(listOf(NT_I64), NT_F64)
        val type = Fun.from(argTypes, returnType)
        val statement = TypeDefStatement("Foo", type)

        // When
        val program = parse("type Foo as (i64, (f64) -> f64, i64) -> (i64) -> f64")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldNotParseAlias() {
        assertThrows<SyntaxException> { parse("alias foo as i64") }
    }

    private fun extractFloat(text: String): String =
        ((parse(text).statements[0] as FunCallStatement).expression().args[0] as FloatLiteral).value
}
