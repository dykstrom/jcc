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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.col.ColTests.Companion.CAST_0_I32
import se.dykstrom.jcc.col.ColTests.Companion.CAST_1_0_F32
import se.dykstrom.jcc.col.ColTests.Companion.CAST_1_I32
import se.dykstrom.jcc.col.ColTests.Companion.CAST_5_I32
import se.dykstrom.jcc.col.ColTests.Companion.FL_17_0_F32
import se.dykstrom.jcc.col.ColTests.Companion.FL_1_5
import se.dykstrom.jcc.col.ColTests.Companion.FL_1_5_F32
import se.dykstrom.jcc.col.ColTests.Companion.FUN_SUM1
import se.dykstrom.jcc.col.ColTests.Companion.IL_17
import se.dykstrom.jcc.col.ColTests.Companion.IL_17_I32
import se.dykstrom.jcc.col.ColTests.Companion.IL_18
import se.dykstrom.jcc.col.ColTests.Companion.IL_5
import se.dykstrom.jcc.col.ColTests.Companion.verify
import se.dykstrom.jcc.col.compiler.ColSymbols.*
import se.dykstrom.jcc.common.ast.*
import se.dykstrom.jcc.common.ast.BooleanLiteral.FALSE
import se.dykstrom.jcc.common.ast.BooleanLiteral.TRUE
import se.dykstrom.jcc.common.ast.FloatLiteral.FL_F64_1_0
import se.dykstrom.jcc.common.ast.IntegerLiteral.ONE
import se.dykstrom.jcc.common.ast.IntegerLiteral.ZERO
import se.dykstrom.jcc.common.error.Warning.UNUSED_VARIABLE
import se.dykstrom.jcc.common.types.*

class ColSemanticsParserTests : AbstractColSemanticsParserTests() {

    @BeforeEach
    fun setUp() {
        symbolTable.addFunction(FUN_SUM1)
    }

    @Test
    fun shouldParsePrintlnLiteral() {
        verify(parse("call println(1)"), funCall(BF_PRINTLN_I64, ONE))
    }

    @Test
    fun shouldPrintMaxI64() {
        // Given
        val statement = funCall(BF_PRINTLN_I64, IntegerLiteral(0, 0, "9223372036854775807"))

        // When
        val program = parse("call println(9223372036854775807)")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldPrintMaxI64WithUnderscores() {
        // Given
        val statement = funCall(BF_PRINTLN_I64, IntegerLiteral(0, 0, "9223372036854775807"))

        // When
        val program = parse("call println(9_223_372_036_854_775_807)")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldPrintMaxF64() {
        // Given
        val statement = funCall(BF_PRINTLN_F64, FloatLiteral(0, 0, "1.7976931348623157E+308"))

        // When
        val program = parse("call println(1.7976931348623157E+308)")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParsePrintlnLongExpression() {
        // Given
        val ae = AddExpression(ONE, ZERO)
        val ide = IDivExpression(IL_17, IL_5)
        val me = MulExpression(ide, IL_18)
        val se = SubExpression(ae, me)
        val statement = funCall(BF_PRINTLN_I64, se)

        // When
        val program = parse("call println(1 + 0 - 17 div 5 * 18)")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParseArithmeticExpression() {
        // F64
        verify(parse("call println(1.0 + 1.0)"), funCall(BF_PRINTLN_F64, AddExpression(FL_F64_1_0, FL_F64_1_0)))
        verify(parse("call println(1.0 - 1.0)"), funCall(BF_PRINTLN_F64, SubExpression(FL_F64_1_0, FL_F64_1_0)))
        verify(parse("call println(1.0 * 1.0)"), funCall(BF_PRINTLN_F64, MulExpression(FL_F64_1_0, FL_F64_1_0)))
        verify(parse("call println(1.0 / 1.0)"), funCall(BF_PRINTLN_F64, DivExpression(FL_F64_1_0, FL_F64_1_0)))
        // I32
        verify(parse("call println(i32(1) + i32(0))"), funCall(BF_PRINTLN_I32, AddExpression(CAST_1_I32, CAST_0_I32)))
        verify(parse("call println(i32(1) - i32(0))"), funCall(BF_PRINTLN_I32, SubExpression(CAST_1_I32, CAST_0_I32)))
        verify(parse("call println(i32(1) * i32(0))"), funCall(BF_PRINTLN_I32, MulExpression(CAST_1_I32, CAST_0_I32)))
        verify(parse("call println(i32(1) div i32(0))"), funCall(BF_PRINTLN_I32, IDivExpression(CAST_1_I32, CAST_0_I32)))
        verify(parse("call println(i32(1) mod i32(0))"), funCall(BF_PRINTLN_I32, ModExpression(CAST_1_I32, CAST_0_I32)))
        // I64
        verify(parse("call println(1 + 0)"), funCall(BF_PRINTLN_I64, AddExpression(ONE, ZERO)))
        verify(parse("call println(1 - 0)"), funCall(BF_PRINTLN_I64, SubExpression(ONE, ZERO)))
        verify(parse("call println(1 * 0)"), funCall(BF_PRINTLN_I64, MulExpression(ONE, ZERO)))
        verify(parse("call println(1 div 1)"), funCall(BF_PRINTLN_I64, IDivExpression(ONE, ONE)))
        verify(parse("call println(1 mod 1)"), funCall(BF_PRINTLN_I64, ModExpression(ONE, ONE)))
    }

    @Test
    fun shouldParseBitwiseExpression() {
        // I32
        verify(parse("call println(i32(1) & i32(1))"), funCall(BF_PRINTLN_I32, AndExpression(CAST_1_I32, CAST_1_I32)))
        verify(parse("call println(i32(1) | i32(0))"), funCall(BF_PRINTLN_I32, OrExpression(CAST_1_I32, CAST_0_I32)))
        verify(parse("call println(i32(0) ^ i32(0))"), funCall(BF_PRINTLN_I32, XorExpression(CAST_0_I32, CAST_0_I32)))
        verify(parse("call println(~i32(1))"), funCall(BF_PRINTLN_I32, NotExpression(CAST_1_I32)))
        // I64
        verify(parse("call println(1 & 1)"), funCall(BF_PRINTLN_I64, AndExpression(ONE, ONE)))
        verify(parse("call println(1 | 0)"), funCall(BF_PRINTLN_I64, OrExpression(ONE, ZERO)))
        verify(parse("call println(0 ^ 0)"), funCall(BF_PRINTLN_I64, XorExpression(ZERO, ZERO)))
        verify(parse("call println(~1)"), funCall(BF_PRINTLN_I64, NotExpression(ONE)))
    }

    @Test
    fun shouldParseLogicalExpression() {
        verify(parse("call println(true and false)"), funCall(BF_PRINTLN_BOOL, LogicalAndExpression(0, 0, TRUE, FALSE)))
        verify(parse("call println(true or false)"), funCall(BF_PRINTLN_BOOL, LogicalOrExpression(0, 0, TRUE, FALSE)))
        verify(parse("call println(true xor false)"), funCall(BF_PRINTLN_BOOL, LogicalXorExpression(0, 0, TRUE, FALSE)))
        verify(parse("call println(not false)"), funCall(BF_PRINTLN_BOOL, LogicalNotExpression(0, 0, FALSE)))
    }

    @Test
    fun shouldParseRelationalExpression() {
        // Bool
        val le = LessExpression(ONE, ONE)
        verify(parse("call println((1 < 1) == (1 < 1))"), funCall(BF_PRINTLN_BOOL, EqualExpression(le, le)))
        verify(parse("call println((1 < 1) != (1 < 1))"), funCall(BF_PRINTLN_BOOL, NotEqualExpression(le, le)))
        // F64
        verify(parse("call println(1.0 == 1.0)"), funCall(BF_PRINTLN_BOOL, EqualExpression(FL_F64_1_0, FL_F64_1_0)))
        verify(parse("call println(1.0 != 1.0)"), funCall(BF_PRINTLN_BOOL, NotEqualExpression(FL_F64_1_0, FL_F64_1_0)))
        verify(parse("call println(1.0 < 1.0)"), funCall(BF_PRINTLN_BOOL, LessExpression(FL_F64_1_0, FL_F64_1_0)))
        verify(parse("call println(1.0 <= 1.0)"), funCall(BF_PRINTLN_BOOL, LessOrEqualExpression(FL_F64_1_0, FL_F64_1_0)))
        verify(parse("call println(1.0 > 1.0)"), funCall(BF_PRINTLN_BOOL, GreaterExpression(FL_F64_1_0, FL_F64_1_0)))
        verify(parse("call println(1.0 >= 1.0)"), funCall(BF_PRINTLN_BOOL, GreaterOrEqualExpression(FL_F64_1_0, FL_F64_1_0)))
        // I32
        verify(parse("call println(i32(1) == i32(5))"), funCall(BF_PRINTLN_BOOL, EqualExpression(CAST_1_I32, CAST_5_I32)))
        verify(parse("call println(i32(1) != i32(5))"), funCall(BF_PRINTLN_BOOL, NotEqualExpression(CAST_1_I32, CAST_5_I32)))
        verify(parse("call println(i32(1) < i32(5))"), funCall(BF_PRINTLN_BOOL, LessExpression(CAST_1_I32, CAST_5_I32)))
        verify(parse("call println(i32(1) <= i32(5))"), funCall(BF_PRINTLN_BOOL, LessOrEqualExpression(CAST_1_I32, CAST_5_I32)))
        verify(parse("call println(i32(1) > i32(5))"), funCall(BF_PRINTLN_BOOL, GreaterExpression(CAST_1_I32, CAST_5_I32)))
        verify(parse("call println(i32(1) >= i32(5))"), funCall(BF_PRINTLN_BOOL, GreaterOrEqualExpression(CAST_1_I32, CAST_5_I32)))
        // I64
        verify(parse("call println(1 == 5)"), funCall(BF_PRINTLN_BOOL, EqualExpression(ONE, IL_5)))
        verify(parse("call println(1 != 5)"), funCall(BF_PRINTLN_BOOL, NotEqualExpression(ONE, IL_5)))
        verify(parse("call println(1 < 5)"), funCall(BF_PRINTLN_BOOL, LessExpression(ONE, IL_5)))
        verify(parse("call println(1 <= 5)"), funCall(BF_PRINTLN_BOOL, LessOrEqualExpression(ONE, IL_5)))
        verify(parse("call println(1 > 5)"), funCall(BF_PRINTLN_BOOL, GreaterExpression(ONE, IL_5)))
        verify(parse("call println(1 >= 5)"), funCall(BF_PRINTLN_BOOL, GreaterOrEqualExpression(ONE, IL_5)))
    }

    @Test
    fun shouldParsePrintlnIfExpression() {
        // Given
        val ide = IDivExpression(IL_17, IL_5)
        val ae = AddExpression(ONE, ZERO)
        val ne = NotEqualExpression(IL_5, ZERO)
        val ie = IfExpression(ne, ide, ae)
        val statement = funCall(BF_PRINTLN_I64, ie)

        // When
        val program = parse("call println(if 5 != 0 then 17 div 5 else 1 + 0)")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldParsePrintlnIfExpressionWithCast() {
        // Given
        val ne = NotEqualExpression(IL_5, ZERO)
        val ie = IfExpression(ne, CastToFloatExpression(CAST_1_0_F32, F64.INSTANCE), FL_F64_1_0)
        val statement = funCall(BF_PRINTLN_F64, ie)

        // When
        val program = parse("call println(if 5 != 0 then f32(1.0) else 1.0)")

        // Then
        verify(program, statement)
    }

    @Test
    fun shouldWarnAboutUnusedFunctionParameter() {
        parseAndExpectWarning("fun foo(a as i64) -> i64 := 1", "unused variable: a", UNUSED_VARIABLE)
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldNotWarnAboutUsedFunctionParameter() {
        parse("fun foo(a as i64) -> i64 := a")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldNotParseIntegerOverflow() {
        val value = "9223372036854775808"
        parseAndExpectError("call println($value)", "integer out of range: $value")
    }

    @Test
    fun shouldNotParseHexOrBinaryLiteralWiderThanI64() {
        // A hex or binary literal is a value, not a bit pattern
        parseAndExpectError("call println(0xffff_ffff_ffff_ffff)", "integer out of range: 18446744073709551615")
        parseAndExpectError("call println(0b1${"0".repeat(63)})", "integer out of range: 9223372036854775808")
    }

    @Test
    fun shouldNotParseFloatOverflow() {
        val value = "1.7976931348623157E+309"
        parseAndExpectError("call println($value)", "float out of range: $value")
    }

    @Test
    fun shouldParseTypedIntegerLiterals() {
        verify(parse("call println(17i32)"), funCall(BF_PRINTLN_I32, IL_17_I32))
        verify(parse("call println(17i64)"), funCall(BF_PRINTLN_I64, IL_17))
        verify(parse("call println(2147483647i32)"), funCall(BF_PRINTLN_I32, IntegerLiteral(0, 0, "2147483647", I32.INSTANCE)))
        verify(parse("call println(-2147483648i32)"), funCall(BF_PRINTLN_I32, IntegerLiteral(0, 0, "-2147483648", I32.INSTANCE)))
        // There is no println(i128)
        verify(parse("call println(i64(170141183460469231731687303715884105727i128))"), funCall(BF_PRINTLN_I64, funCallExpr(BF_I64_I128, IntegerLiteral(0, 0, "170141183460469231731687303715884105727", I128.INSTANCE))))
        verify(parse("call println(i64(-170141183460469231731687303715884105728i128))"), funCall(BF_PRINTLN_I64, funCallExpr(BF_I64_I128, IntegerLiteral(0, 0, "-170141183460469231731687303715884105728", I128.INSTANCE))))
    }

    @Test
    fun shouldParseTypedFloatLiterals() {
        verify(parse("call println(1.5f32)"), funCall(BF_PRINTLN_F32, FL_1_5_F32))
        verify(parse("call println(1.5f64)"), funCall(BF_PRINTLN_F64, FL_1_5))
        verify(parse("call println(17f32)"), funCall(BF_PRINTLN_F32, FL_17_0_F32))
        verify(parse("call println(3.4028235E38f32)"), funCall(BF_PRINTLN_F32, FloatLiteral(0, 0, "3.4028235E+38", F32.INSTANCE)))
    }

    @Test
    fun shouldPromoteTypedLiteralsLikeOtherExpressions() {
        verify(
            parse("call println(17i32 + 1)"),
            funCall(BF_PRINTLN_I64, AddExpression(CastToIntExpression(0, 0, IL_17_I32, I64.INSTANCE), ONE))
        )
        verify(
            parse("call println(1.5f32 + 1.5)"),
            funCall(BF_PRINTLN_F64, AddExpression(CastToFloatExpression(0, 0, FL_1_5_F32, F64.INSTANCE), FL_1_5))
        )
        verify(
            parse("call println(i64(17i128 + 1))"),
            funCall(BF_PRINTLN_I64, funCallExpr(BF_I64_I128, AddExpression(IntegerLiteral(0, 0, "17", I128.INSTANCE), CastToIntExpression(0, 0, ONE, I128.INSTANCE))))
        )
    }

    @Test
    fun shouldNotParseAddTypedIntAndFloat() {
        parseAndExpectError("call println(17i32 + 1.5)", "cannot add i32 and f64")
        parseAndExpectError("call println(i64(17i128 + 1.5))", "cannot add i128 and f64")
    }

    @Test
    fun shouldNotParseI32IntegerOverflow() {
        val value = "5000000000"
        parseAndExpectError("call println(${value}i32)", "integer out of range: $value")
    }

    @Test
    fun shouldNotParseNegativeI32IntegerOverflow() {
        parseAndExpectError("call println(-2147483649i32)", "integer out of range: -2147483649")
    }

    @Test
    fun shouldNotParseI128IntegerOverflow() {
        val value = "170141183460469231731687303715884105728"
        parseAndExpectError("call println(i64(${value}i128))", "integer out of range: $value")
    }

    @Test
    fun shouldNotParseNegativeI128IntegerOverflow() {
        val value = "-170141183460469231731687303715884105729"
        parseAndExpectError("call println(i64(${value}i128))", "integer out of range: $value")
    }

    @Test
    fun shouldNotParseF32FloatOverflow() {
        parseAndExpectError("call println(3.5E39f32)", "float out of range: 3.5E+39")
    }

    @Test
    fun shouldNotParseIDivFloatAndInt() {
        parseAndExpectError("call println(1.0 div 5)", "cannot divide f64 and i64: both operands must be integers")
    }

    @Test
    fun shouldNotParseIDivFloatAndFloat() {
        parseAndExpectError("call println(1.0 div 5.0)", "cannot divide f64 and f64: both operands must be integers")
    }

    @Test
    fun shouldNotParseIDivByZero() {
        parseAndExpectError("call println(1 div 0)", "division by zero")
    }

    @Test
    fun shouldNotParseModuloByZero() {
        parseAndExpectError("call println(1 mod 0)", "division by zero")
    }

    @Test
    fun shouldNotParseFloatModuloByZero() {
        parseAndExpectError("call println(1 mod 0.0)", "division by zero")
    }

    @Test
    fun shouldNotParseModuloByZeroInFunctionCall() {
        parseAndExpectError("call println(sum(1 mod 0))", "division by zero")
    }

    @Test
    fun shouldNotParseAddIntAndBool() {
        parseAndExpectError("call println(1 + (3 == 2))", "cannot add i64 and bool")
    }

    @Test
    fun shouldNotParseSubIntAndFloat() {
        parseAndExpectError("call println(1 - 1.0)", "cannot subtract i64 and f64")
    }

    @Test
    fun shouldNotParseFloatDivOfIntAndFloat() {
        parseAndExpectError("call println(1 / 1.0)", "cannot divide i64 and f64: both operands must be floating point")
    }

    @Test
    fun shouldNotParseFloatDivOfIntAndInt() {
        parseAndExpectError("call println(1 / 1)", "cannot divide i64 and i64: both operands must be floating point")
    }

    @Test
    fun shouldNotParseMulIntAndFloat() {
        parseAndExpectError("call println(1 * 1.0)", "cannot multiply i64 and f64")
    }

    @Test
    fun shouldNotParseMulI32AndFloat() {
        parseAndExpectError("call println(i32(1) * 1.0)", "cannot multiply i32 and f64")
    }

    @Test
    fun shouldNotParseDivIntAndBool() {
        parseAndExpectError("call println(1 div false)", "cannot divide i64 and bool: both operands must be integers")
    }

    @Test
    fun shouldNotParseModIntAndFloat() {
        parseAndExpectError("call println(1 mod 1.0)", "cannot mod i64 and f64: both operands must be integers")
    }

    @Test
    fun shouldNotParseBitwiseAndFloat() {
        parseAndExpectError("call println(1.0 & 5)", "cannot bitwise-and f64 and i64: both operands must be integers")
    }

    @Test
    fun shouldNotParseBitwiseOrFloat() {
        parseAndExpectError("call println(1.0 | 5)", "cannot bitwise-or f64 and i64: both operands must be integers")
    }

    @Test
    fun shouldNotParseBitwiseXorFloat() {
        parseAndExpectError("call println(1 ^ 5.0)", "cannot bitwise-xor i64 and f64: both operands must be integers")
    }

    @Test
    fun shouldNotParseBitwiseNotFloat() {
        parseAndExpectError("call println(~1.0)", "cannot bitwise-not f64: the operand must be an integer")
    }

    @Test
    fun shouldNotParseBitwiseNotBoolean() {
        parseAndExpectError("call println(~true)", "cannot bitwise-not bool: the operand must be an integer")
    }

    @Test
    fun shouldNotParseNegatedNonNumeric() {
        // negate uses the widest operand rule, so the message appends no requirement clause
        parseAndExpectError("call println(-true)", "cannot negate bool")
        assertEquals(1, errorListener.errors.size, "expected a single error, found: " + errorListener.errors)
    }

    @Test
    fun shouldNotParseEqualIntAndFloat() {
        parseAndExpectError("call println(10 == 7.5)", "cannot compare i64 and f64")
    }

    @Test
    fun shouldNotParseGreaterThanFloatAndInt() {
        parseAndExpectError("call println(10.0 > 7)", "cannot compare f64 and i64")
    }

    @Test
    fun shouldNotParseLessThanBoolAndInt() {
        parseAndExpectError("call println((10.0 == 3.0) < 7)", "cannot compare bool and i64")
    }

    @Test
    fun shouldNotParseLessThanBoolAndBool() {
        parseAndExpectError("call println((10.0 == 3.0) < (7 == 0))", "cannot compare bool and bool")
    }

    @Test
    fun shouldNotParseAddBoolAndBool() {
        parseAndExpectError("call println((10.0 == 3.0) + (7 == 0))", "cannot add bool and bool")
        parseAndExpectError("call println(true + false)", "cannot add bool and bool")
    }

    @Test
    fun shouldNotParseIDivBoolAndBool() {
        parseAndExpectError("call println((10.0 == 3.0) div (7 == 0))", "cannot divide bool and bool: both operands must be integers")
    }

    @Test
    fun shouldNotParseLogicalAndInt() {
        parseAndExpectError("call println(1 and 2)", "cannot logical-and i64 and i64: both operands must be boolean")
    }

    @Test
    fun shouldNotParseLogicalOrFloat() {
        parseAndExpectError("call println(1.0 or 2.0)", "cannot logical-or f64 and f64: both operands must be boolean")
    }

    @Test
    fun shouldNotParseLogicalXorFloat() {
        parseAndExpectError("call println(1.0 xor 2.0)", "cannot logical-xor f64 and f64: both operands must be boolean")
    }

    @Test
    fun shouldNotParseLogicalNotFloat() {
        parseAndExpectError("call println(not 1.0)", "cannot logical-not f64: the operand must be boolean")
    }

    @Test
    fun shouldNotParseLogicalXorBoolAndFloat() {
        parseAndExpectError("call println(true xor 2.0)", "cannot logical-xor bool and f64: both operands must be boolean")
    }

    @Test
    fun shouldNotParseNonBooleanIfCondition() {
        parseAndExpectError("call println(if 1 then 0 else 0)", "expected boolean expression, found: 1")
        parseAndExpectError("call println(if 2.0 then 0 else 0)", "expected boolean expression, found: 2.0")
    }

    @Test
    fun shouldNotParseIfWithIncompatibleBranches() {
        parseAndExpectError("call println(if true then 0 else 1.0)", "both branches of an if expression must have the same type")
    }

    @Test
    fun shouldNotParseBareTopLevelCall() {
        parseAndExpectError("println(7)", "top-level function calls must be invoked with 'call': write 'call println(7)'")
    }

    @Test
    fun shouldNotParseIfExpressionWithoutElse() {
        parseAndExpectError("call println(if true then 1)", "if-expression requires an 'else' branch")
    }

    @Test
    fun shouldNotParseIfExpressionWithoutElseInFunctionBody() {
        // A function body is walked for become expressions after it is type checked, and that
        // walk must not be handed the branch that is not there. One error, not a crash.
        parseAndExpectError(
            "fun go(a as i64, b as bool) -> i64 := if b then a",
            "if-expression requires an 'else' branch"
        )
        assertEquals(1, errorListener.errors.size, "expected a single error, found: " + errorListener.errors)
    }

    @Test
    fun shouldNotReportIfExpressionAfterRejectedBranch() {
        // A branch that has already been reported agrees with the other one: what it should have
        // returned is not the mistake
        parseAndExpectOneError(
            "fun go(b as bool) -> i64 := if b then 1 + \"x\" else 2",
            "cannot add i64 and string"
        )
    }

    @Test
    fun shouldNotReportIfConditionAfterRejectedCondition() {
        parseAndExpectOneError(
            "fun go() -> i64 := if 1 + \"x\" then 1 else 2",
            "cannot add i64 and string"
        )
    }

    @Test
    fun shouldReportIntegerDivisionOnlyOnce() {
        // A rejected division has no type, so neither an i64 nor an f64 declaration disagrees with it
        parseAndExpectOneError("val x as i64 := 1 / 2", "cannot divide i64 and i64")
    }

    @Test
    fun shouldReportIntegerDivisionInFloatDeclarationOnlyOnce() {
        parseAndExpectOneError("val x as f64 := 1 / 2", "cannot divide i64 and i64")
    }

    @Test
    fun shouldReportMixedOperandsOnlyOnce() {
        parseAndExpectOneError("val x as i64 := 1 + 2.0", "cannot add i64 and f64")
    }

    @Test
    fun shouldNotReportUseOfValWithRejectedInitializer() {
        parseAndExpectOneError(
            """
            val x := 2.0 * 3
            call println(x + 1)
            """.trimIndent(),
            "cannot multiply f64 and i64"
        )
    }

    @Test
    fun shouldReportUnresolvedCallUsedAsAnOperandOnlyOnce() {
        // A call that did not resolve has no return type, and a null type reached the arithmetic
        // rules as a NullPointerException out of the compiler
        parseAndExpectOneError("call println(sqrt(\"x\") + 1)", "found no match for function call: sqrt(string)")
    }

    @Test
    fun shouldReportUnresolvedCallInAnIfBranchOnlyOnce() {
        parseAndExpectOneError(
            "fun go(b as bool) -> f64 := if b then sqrt(\"x\") else 1.0",
            "found no match for function call: sqrt(string)"
        )
    }

    @Test
    fun shouldReportUndefinedFunctionUsedAsAnOperandOnlyOnce() {
        parseAndExpectOneError("call println(1 + nosuch(1))", "undefined function: nosuch")
    }

    @Test
    fun shouldReportInnerCallOnlyWhenNestedCallDoesNotResolve() {
        // The outer call cannot resolve either, because its argument has no type - but that is the
        // inner failure travelling outwards, and reporting it buries the real one under a list of
        // every println overload
        parseAndExpectError(
            """
            fun go(n as i64) -> i64 := n
            call println(go(1.5))
            """.trimIndent(),
            "found no match for function call: go(f64)"
        )
        assertEquals(1, errorListener.errors.size, "expected a single error, found: " + errorListener.errors)
    }

    @Test
    fun shouldReportOperandTypeErrorOnlyOnce() {
        // The operand rule rejects, so promotion has nothing left to say: a second sentence
        // worded differently would slip past the dedup.
        parseAndExpectError("call println(\"a\" - \"b\")", "cannot subtract string and string")
        assertEquals(1, errorListener.errors.size, "expected a single error, found: " + errorListener.errors)
    }

    @Test
    fun shouldReportOperandTypeErrorOnlyOnceForBooleanOperands() {
        parseAndExpectError("call println(true + true)", "cannot add bool and bool")
        assertEquals(1, errorListener.errors.size, "expected a single error, found: " + errorListener.errors)
    }

    @Test
    fun shouldReportOperandTypeErrorOnlyOnceForIntegerDivision() {
        parseAndExpectError("call println(1 div 2.0)", "cannot divide i64 and f64: both operands must be integers")
        assertEquals(1, errorListener.errors.size, "expected a single error, found: " + errorListener.errors)
    }

    @Test
    fun shouldStillReportPromotionErrorWhenOperandsPassTheirRules() {
        // == has no operand type rules, so promoteOperands is the only reporter here. Skipping
        // promotion after an operand error must not silence this case.
        parseAndExpectError("call println(\"a\" == 1)", "cannot compare string and i64")
        assertEquals(1, errorListener.errors.size, "expected a single error, found: " + errorListener.errors)
    }

    @Test
    fun shouldNotParseChainedRelationalOperators() {
        parseAndExpectError("call println(1 < 2 < 3)", "relational operators cannot be chained: write '1 < 2 and 2 < 3'")
        parseAndExpectError("call println(1 == 2 == 3)", "relational operators cannot be chained")
    }

    @Test
    fun shouldNotParseFloatWithMissingDigits() {
        parseAndExpectError("call println(.99)", "a decimal point must have digits on both sides: write '0.99'")
        parseAndExpectError("call println(17.)", "a decimal point must have digits on both sides")
    }

    @Test
    fun shouldReportSeveralIndependentErrorsInOneCompile() {
        parseAndExpectErrors(
            """
            println(7)
            call println(if true then 1)
            call println(1 < 2 < 3)
            """.trimIndent(),
            "top-level function calls must be invoked with 'call'",
            "if-expression requires an 'else' branch",
            "relational operators cannot be chained"
        )
    }
}
