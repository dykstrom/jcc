/*
 * Copyright (C) 2016 Johan Dykstrom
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
import se.dykstrom.jcc.basic.BasicTests.Companion.castToInt
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_3_14
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_FIXED_F
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_F64_F
import se.dykstrom.jcc.basic.ast.expression.CastToStrExpression
import se.dykstrom.jcc.basic.ast.statement.MidStatement
import se.dykstrom.jcc.basic.ast.statement.PrintStatement
import se.dykstrom.jcc.basic.compiler.BasicSymbols.BF_LEFT_STR_I64
import se.dykstrom.jcc.basic.compiler.BasicSymbols.BF_LEN_STR
import se.dykstrom.jcc.basic.compiler.BasicSymbols.BF_MID_STR_I64
import se.dykstrom.jcc.basic.compiler.BasicSymbols.BF_MKL_I32
import se.dykstrom.jcc.basic.compiler.BasicSymbols.BF_MKS_F32
import se.dykstrom.jcc.common.ast.*
import se.dykstrom.jcc.common.ast.IntegerLiteral.M_ONE
import se.dykstrom.jcc.common.ast.IntegerLiteral.ZERO
import se.dykstrom.jcc.common.error.InvalidValueException
import se.dykstrom.jcc.common.error.SemanticsException
import se.dykstrom.jcc.common.error.Warning.*
import se.dykstrom.jcc.common.types.Arr
import se.dykstrom.jcc.common.types.F32
import se.dykstrom.jcc.common.types.F64
import se.dykstrom.jcc.common.types.FixedStr
import se.dykstrom.jcc.common.types.I32
import se.dykstrom.jcc.common.types.I64
import se.dykstrom.jcc.common.types.Identifier
import se.dykstrom.jcc.common.types.Str
import se.dykstrom.jcc.common.types.Type
import se.dykstrom.jcc.common.utils.FormatUtils.EOL

class BasicSemanticsParserTests : AbstractBasicSemanticsParserTests() {

    @BeforeEach
    fun setUp() {
        defineFunction(FUN_SUM1)
    }

    @Test
    fun shouldPrintNothing() {
        parse("10 print")
    }

    @Test
    fun shouldPrintMaxI64() {
        parse("10 print 9223372036854775807")
        parse("20 print &H7FFFFFFFFFFFFFFF")
    }

    @Test
    fun shouldPrintMinI64() {
        parse("10 print -9223372036854775808")
    }

    @Test
    fun shouldPrintMaxF64() {
        parse("10 print 1.7976931348623157E308")
    }

    @Test
    fun shouldPrintMinF64() {
        parse("10 print 2.2250738585072014E-308")
    }

    @Test
    fun shouldPrintValueFollowedBySeparator() {
        parse("10 PRINT 1;")
    }

    @Test
    fun shouldPrintOneString() {
        parse("10 print \"One\"")
        parse("20 print \"\"")
    }

    @Test
    fun shouldPrintTwoStrings() {
        parse("10 print \"One\",\"Two\"")
        parse("20 print \"\",\"\"")
    }

    @Test
    fun shouldPrintStringAddition() {
        parse("print \"A\" + \"B\"")
        parse("print \"\" + \"\"")
        parse("print \"1234567890\" + \"abcdefghijk\"")
    }

    @Test
    fun shouldPrintOneIntegerExpression() {
        parse("10 print 5 + 6")
        parse("15 print &H5 + &O6")
        parse("20 print 1 - 3")
        parse("25 print &H10 - &O01")
        parse("30 print 4 * 5")
        parse("40 print 100 / 10")
        parse("50 print 100 \\ 10")
        parse("60 print 100 MOD 10")
    }

    @Test
    fun shouldPrintOneFloatExpression() {
        parse("print 3.14")
        parse("print .7D+10")
        parse("print 1.2 + 2.1#")
        parse("print 7. - 8.8000")
        parse("print 10E+10 / 12.34")
        parse("print 0.33# * 3.0")
        parse("print 5.3 MOD 4.0")
        parse("print 5.3 ^ 4.0")
    }

    @Test
    fun shouldPrintLongAndSingleLiterals() {
        parse("print -2147483648&")
        parse("print 2147483647&")
        parse("print 3.4028234E38!")
    }

    @Test
    fun shouldNotParseLiteralsOutOfRange() {
        parseAndExpectException("print 2147483648&", "integer out of range: 2147483648")
        parseAndExpectException("print -2147483649&", "integer out of range: -2147483649")
        parseAndExpectException("print 1E39!", "float out of range: 1.0e+39")
    }

    @Test
    fun shouldPrintFloatIntegerExpression() {
        parse("print 1.2 + 2")
        parse("print 1 + 2#")
        parse("print 7 - 8.8000")
        parse("print 10E+10 / 12")
        parse("print 0.33 * 3")
        parse("print 5.3 MOD 4")
        parse("print 4 MOD 5.3")
    }

    @Test
    fun shouldPrintRelationalIntegerExpression() {
        parse("10 print 5 = 6")
        parse("20 print 1 <> 3")
        parse("30 print 4 > 5")
        parse("40 print 100 >= 10")
        parse("50 print 100 < 100")
        parse("60 print 100 <= 10")
    }

    @Test
    fun shouldPrintRelationalFloatExpression() {
        parse("print 3.4 = 6.7")
        parse("print 1.0E10 <> -0.1D10")
        parse("print 0.1 > 100000.99")
        parse("print -.4 >= .7")
        parse("print 1e+33 < -6.7d-100")
        parse("print 3.4 <= 6.7")
    }

    @Test
    fun shouldPrintRelationalFloatIntegerExpression() {
        parse("print 3.4 = 6")
        parse("print .1 <> -4711")
    }

    @Test
    fun shouldPrintRelationalStringExpression() {
        parse("10 print \"foo\" = \"bar\"")
        parse("20 print \"one\" <> \"two\"")
        parse("30 print \"\" < \"three\"")
        parse("40 print \"50\" <= \"70\"")
        parse("50 print \"foo\" > \"bar\"")
        parse("60 print \"one\" >= \"two\"")
    }

    @Test
    fun testPrintWithOneConditionalExpression() {
        parse("print 5 AND 5")
        parse("print 1 and 0")
        parse("print 4 AND 0")
        parse("print 4 EQV 3")
        parse("print -1 IMP 3")
        parse("print 10 OR 100")
        parse("print 1 or 0")
        parse("print 1 xor 0")
        parse("print NOT 1 AND NOT 1")
        parse("dim foo as integer : let foo = 1 : print foo xor not foo")
        parse("dim bar as integer : print bar eqv 17")
    }

    @Test
    fun testPrintWithTwoIntegerExpressions() {
        parse("10 print 5 + 6 + 7")
        parse("20 print 1 - 3 + 3")
        parse("30 print 4 * 5 + 8")
        parse("40 print 1 - 100 / 10")
        parse("50 print 1 - 100 MOD 10")
        parse("60 print 8 * 9 \\ 4")
        parse("70 print 2 ^ 5 * 2")
    }

    @Test
    fun testPrintWithMultipleConditionalExpressions() {
        parse("10 print 5 AND 5 AND 6 AND 6")
        parse("20 print 1 and 0 or 0 and 1")
        parse("30 print 0 and (7 or 8)")
        parse("40 print 0 and (0 or 1)")
        parse("50 print 1 or 1 xor 0 or 0")
        parse("60 print not 0 or 1 xor not 0 or 0")
    }

    @Test
    fun testPrintWithComplexIntegerExpressions() {
        parse("10 print (1 - 100) / (10 + 2)")
        parse("20 print 3 * (100 / 2) + (10 - 2) * (0 + 1 + 2)")
        parse("30 print (1 - 100) \\ (10 + 2)")
        parse("40 print -(&H1 - &O100) * -(10 + &H02)")
    }

    @Test
    fun testPrintWithMixedExpressions() {
        parse("10 print (1 - 100); -3.14; \"foo\"")
        parse("20 print 2 - 1 > 3 - 4")
        parse("30 print \"\"; 2 - 1; 5 AND 6; &HFFFF")
        parse("40 print 2.0 * 1 = .3 - 4.01e+10")
        parse("50 print 1 + 2 + 3 + 4 AND (1 \\ 1)")
    }

    @Test
    fun shouldPrintAndGosub() {
        parse("10 print \"One\"" + EOL + "20 gosub 10")
    }

    @Test
    fun shouldPrintAndGoto() {
        parse("10 print \"One\"" + EOL + "20 goto 10")
    }

    @Test
    fun shouldParseMultiplePrintAndGotos() {
        parse("10 goto 40" + EOL
                + "20 print \"A\"" + EOL
                + "30 goto 60" + EOL
                + "40 print \"B\"" + EOL
                + "50 goto 20" + EOL
                + "60 print \"C\"")
    }

    @Test
    fun shouldParseVariableDefinedInSubroutine() {
        parse("""
            10 GOSUB 100
            20 PRINT x
            30 END
            100 LET x = 1
            110 RETURN
        """)
    }

    @Test
    fun shouldGotoLabel() {
        parse(
            """
            line10: GOTO loop 
            loop: GOTO foo.bar 
            foo.bar: GOTO line10
            """.trimIndent()
        )
    }

    @Test
    fun shouldGotoLabelStartingWithRem() {
        parse(
            """
            remember: GOTO remember 
            """.trimIndent()
        )
    }

    @Test
    fun shouldGosubLabel() {
        parse("""
            line10: GOSUB line20
            line20: GOSUB line10
        """)
    }

    @Test
    fun shouldGosubLabelAloneOnItsLine() {
        // A label on a line of its own is still a valid GOSUB target, as in the examples
        parse("""
            GOSUB printIt
            END

            printIt:
            PRINT 1
            RETURN
        """)
    }

    @Test
    fun shouldParseOnGosub() {
        parse("10 on 1 gosub 10")
    }

    @Test
    fun shouldParseOnGosubMultipleLabels() {
        parse("""
            10 LET a% = 1
            20 ON a% GOSUB 10, 20
        """)
    }

    @Test
    fun shouldParseOnGoto() {
        parse("10 on 1 goto 10")
    }

    @Test
    fun shouldParseOnGotoMultipleLabels() {
        parse("""
            10 LET a% = 1
            20 ON a% GOTO 10, 20
        """)
    }

    @Test
    fun shouldParseOnGotoMixedLabels() {
        parse("""
            10 LET a% = 1
            loop: ON a% GOTO 10, loop
            last.line: ON a% GOTO loop, last.line
        """)
    }

    @Test
    fun shouldDefineDblVariable() {
        parse("defdbl d : d = 4.5")
        parse("dim x as double : x = 0.0")
        parse("p# = 1.23")
        parse("s = 0.01")
    }

    @Test
    fun shouldDefineIntVariable() {
        parse("defint i : i = 4")
        parse("dim x as integer : x = 0")
        parse("j% = 1")
        parse("s = 0")
    }

    @Test
    fun shouldDefineStrVariable() {
        parse("defstr h : h = \"string\"")
        parse("dim x as string : x = \"string\"")
        parse("j$ = \"string\"")
    }

    @Test
    fun shouldDimVariables() {
        parse("dim foo as integer, boo as double, moo as string, zoo as string : foo = 0 : boo = 0.0 : moo = zoo")
    }

    @Test
    fun shouldDimVariablesWithTypeSpecifier() {
        parse("dim foo% as integer, boo# as double, moo$ as string, zoo$ as string : foo% = 0 : boo# = 0.0 : moo$ = zoo$")
    }

    @Test
    fun shouldRespectTypePrecedence() {
        parse("""
            DEFINT a-c
            DIM amount AS DOUBLE
            LET amount = 1.1
            LET account = 17
            LET a$ = "string"
            LET b% = 0
            LET c# = 1.2
        """)
        parse("""
            DEFSTR f, g
            LET go = "go"
            LET f% = 4711
            LET g# = 3.14
        """)
    }

    @Test
    fun shouldDifferBetweenVariablesWithTypeSpecifiers() {
        parse("""
            let i% = 5
            let i# = 8.9
            let i$ = "foo"
            print i% ; i# ; i$
            """)
    }

    @Test
    fun shouldAssignIntegerToFloatVariable() {
        parse("let a# = 17")
        parse("dim b as double : let b = 17")
    }

    @Test
    fun shouldAssignFloatToIntegerVariable() {
        parse("let a% = 17.3")
        parse("dim b as integer : let b = -0.1")
    }

    @Test
    fun shouldAssignToUntypedVariable() {
        parse("let a = 17.3")
        parse("let b = 89")
    }

    @Test
    fun shouldAssignFromUntypedVariable() {
        parse("let a# = foo")
        parse("let b% = bar")
    }

    @Test
    fun shouldWarnAboutUndefinedIdentifierInPrint() {
        parseAndExpectWarning("PRINT foo", "undefined variable: foo", UNDEFINED_VARIABLE)
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutUndefinedIdentifierInAssignment() {
        parseAndExpectWarning("LET a% = b%", "undefined variable: b%", UNDEFINED_VARIABLE)
        assertEquals(2, errorListener.warnings.size) // Both a% and b% are undefined
    }

    @Test
    fun shouldNotWarnAboutDefinedIdentifier() {
        parse("DIM foo AS INTEGER : PRINT foo")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldWarnAboutImplicitFloatToIntConversionInAssignmentVariable() {
        parseAndExpectWarning(
            """
            DIM a% AS INTEGER
            DIM f# AS DOUBLE
            LET a% = f#
            """.trimIndent(),
            "implicit conversion turns floating-point number into integer",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutImplicitFloatToIntConversionInAssignmentLiteral() {
        parseAndExpectWarning(
            """
            DIM a% AS INTEGER
            LET a% = 3.14
            """.trimIndent(),
            "implicit conversion turns floating-point number into integer",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }


    @Test
    fun shouldWarnAboutImplicitSingleToLongConversionInAssignment() {
        parseAndExpectWarning(
            "DIM n& AS LONG : DIM x! AS SINGLE : LET n& = x!",
            "implicit conversion turns floating-point number into integer: single to long",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutImplicitDoubleToSingleConversionInAssignment() {
        parseAndExpectWarning(
            "DIM x! AS SINGLE : DIM f# AS DOUBLE : LET x! = f#",
            "implicit conversion loses floating-point precision: double to single",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutImplicitIntegerToLongConversionInAssignment() {
        parseAndExpectWarning(
            "DIM n& AS LONG : DIM a% AS INTEGER : LET n& = a%",
            "implicit conversion loses integer precision: integer to long",
            INTEGER_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutIntegerLiteralThatLongDoesNotHold() {
        parseAndExpectWarning(
            "DIM n& AS LONG : LET n& = 3000000000",
            "implicit conversion loses integer precision: integer to long",
            INTEGER_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldNotWarnAboutIntegerLiteralOrConstantThatTheTargetHolds() {
        parse(
            """
            CONST K = 10
            DIM n& AS LONG
            DIM x! AS SINGLE
            LET n& = 5
            LET n& = K
            LET n& = n& + 1
            LET n& = n& * K
            LET x! = x! * 2
            LET x! = x! / 2
            LET x! = 16777216
            """.trimIndent()
        )
        assertTrue(errorListener.warnings.isEmpty(), errorListener.warnings.toString())
    }

    @Test
    fun shouldNotWarnAboutWideningConversions() {
        parse(
            """
            DIM a% AS INTEGER
            DIM n& AS LONG
            DIM x! AS SINGLE
            DIM f# AS DOUBLE
            LET a% = n&
            LET f# = x!
            LET f# = a%
            LET x! = a%
            """.trimIndent()
        )
        assertTrue(errorListener.warnings.isEmpty(), errorListener.warnings.toString())
    }

    @Test
    fun shouldWarnAboutImplicitFloatToIntConversionInSwap() {
        parseAndExpectWarning(
            """
            DIM a% AS INTEGER
            DIM f# AS DOUBLE
            SWAP a%, f#
            """.trimIndent(),
            "implicit conversion turns floating-point number into integer",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }


    @Test
    fun shouldWarnAboutImplicitIntegerToLongConversionInSwap() {
        parseAndExpectWarning(
            "DIM n& AS LONG : DIM a% AS INTEGER : SWAP n&, a%",
            "implicit conversion loses integer precision: integer to long",
            INTEGER_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutImplicitFloatToIntConversionInFunctionCall() {
        parseAndExpectWarning(
            """
            DIM f# AS DOUBLE
            PRINT sum(f#)
            """.trimIndent(),
            "implicit conversion turns floating-point number into integer",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }


    @Test
    fun shouldWarnAboutImplicitDoubleToSingleConversionInFunctionCall() {
        defineFunction(BF_MKS_F32)
        parseAndExpectWarning(
            "DIM f# AS DOUBLE : PRINT mks$(f#)",
            "implicit conversion loses floating-point precision: double to single",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutImplicitIntegerToLongConversionInFunctionCall() {
        defineFunction(BF_MKL_I32)
        parseAndExpectWarning(
            "DIM a% AS INTEGER : PRINT mkl$(a%) : PRINT mkl$(5)",
            "implicit conversion loses integer precision: integer to long",
            INTEGER_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutImplicitFloatToIntConversionInFunctionReturn() {
        parseAndExpectWarning(
            """
            DEF FNfoo%() = 1.0
            """.trimIndent(),
            "implicit conversion turns floating-point number into integer",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }


    @Test
    fun shouldWarnAboutImplicitIntegerToLongConversionInFunctionReturn() {
        parseAndExpectWarning(
            "DEF FNfoo&(a%) = a%",
            "implicit conversion loses integer precision: integer to long",
            INTEGER_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutImplicitFloatToIntConversionInArrayAccess() {
        parseAndExpectWarning(
            """
            DIM foo(10) AS INTEGER
            PRINT foo(3.14)
            """.trimIndent(),
            "implicit conversion turns floating-point number into integer",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }


    @Test
    fun shouldWarnAboutImplicitFloatToIntConversionInConst() {
        parseAndExpectWarning(
            "CONST A% = 1.5, B& = 5 : PRINT A%; B&",
            "implicit conversion turns floating-point number into integer: single to integer",
            FLOAT_CONVERSION
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutUnusedVariable() {
        parseAndExpectWarning("DIM foo AS INTEGER", "unused variable: foo", UNUSED_VARIABLE)
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutUnusedArrayVariable() {
        parseAndExpectWarning("DIM arr(10) AS INTEGER", "unused variable: arr", UNUSED_VARIABLE)
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutMultipleUnusedVariables() {
        parseAndExpectWarning(
            """
            DIM foo AS INTEGER
            DIM bar AS STRING
            """.trimIndent(),
            "unused variable: foo",
            UNUSED_VARIABLE
        )
        assertEquals(2, errorListener.warnings.size)
    }

    @Test
    fun shouldNotWarnAboutUsedVariable() {
        parse("DIM foo AS INTEGER : PRINT foo")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldNotWarnAboutUsedArrayVariable() {
        parse("DIM arr(10) AS INTEGER : PRINT arr(0)")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldNotWarnAboutUsedStringConstant() {
        parse("CONST GREETING$ = \"hello\" : PRINT GREETING$")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldNotWarnAboutUsedStringConstantWithoutTypeSpecifier() {
        parse("CONST GREETING = \"hello\" : PRINT GREETING")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldNotWarnAboutStringConstantUsedInExpression() {
        parse("CONST GREETING$ = \"hello\" : PRINT GREETING$ + \"!\"")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldWarnAboutUnusedStringConstant() {
        parseAndExpectWarning("CONST GREETING$ = \"hello\"", "unused variable: GREETING$", UNUSED_VARIABLE)
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldWarnAboutUnusedFunctionParameter() {
        parseAndExpectWarning("DEF FNfoo%(x%) = 1", "unused variable: x%", UNUSED_VARIABLE)
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldNotWarnAboutUsedFunctionParameter() {
        parse("DEF FNfoo%(x%) = x%")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldWarnAboutOneUnusedOfTwoFunctionParameters() {
        parseAndExpectWarning("DEF FNfoo%(x%, y%) = x%", "unused variable: y%", UNUSED_VARIABLE)
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldNotWarnAboutGlobalVariableUsedInFunction() {
        parse("DIM g% AS INTEGER : DEF FNfoo%() = g%")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldWarnAboutGlobalVariableShadowedByParameter() {
        // Global g% is not used outside the function, parameter g% shadows it inside the function
        parseAndExpectWarning(
            "DIM g% AS INTEGER : DEF FNfoo%(g%) = g%",
            "unused variable: g%",
            UNUSED_VARIABLE
        )
        assertEquals(1, errorListener.warnings.size)
    }

    @Test
    fun shouldNotWarnWhenGlobalUsedOutsideAndParameterShadowsInside() {
        // Global g% is used in PRINT, parameter g% is used inside function - no warnings
        parse("DIM g% AS INTEGER : DEF FNfoo%(g%) = g% : PRINT g%")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun shouldNotWarnAboutGlobalUsedInMainProgramWithFunction() {
        // Issue #78: global x is used in the main program after a function definition;
        // it must not be reported unused just because it is not used inside the function.
        parse("DIM x AS INTEGER : DEF FNfoo%(y AS INTEGER) = y : LET x = 7 : PRINT FNfoo%(x)")
        assertTrue(errorListener.warnings.isEmpty())
    }

    @Test
    fun testAssignment() {
        parse("10 let a = 5")
        parse("20 b = 5")
        parse("30 let a% = 5")
        parse("40 b% = 5")
        parse("50 let a$ = \"B\"")
        parse("60 b$ = \"B\"")
        parse("70 f = 3.14")
        parse("80 f# = 3.14")
    }

    @Test
    fun testReAssignment() {
        parse("10 let a% = 5" + EOL + "20 let a% = 7")
        parse("30 let s$ = \"A\"" + EOL + "40 let s$ = \"B\"")
        parse("50 let foo = 5" + EOL + "60 let foo = 7")
        parse("90 let float# = 1.0" + EOL + "100 let float# = 2.0")
    }

    @Test
    fun shouldParseAssignmentOfModWithFloats() {
        val program = parse("10 let f# = 3.14 MOD 2.0")
        val statements = program.statements
        assertEquals(1, statements.size)
        val labelledStatement = statements[0] as LabelledStatement
        val assignStatement = labelledStatement.statement() as AssignStatement
        val lhsExpression = assignStatement.lhsExpression as IdentifierNameExpression
        assertEquals(INE_F64_F, lhsExpression)
        // MOD rounds its float operands to INTEGER, and the result is converted to DOUBLE
        val rhsExpression = (assignStatement.rhsExpression as CastToFloatExpression).expression as ModExpression
        assertEquals(castToInt(FL_3_14), rhsExpression.left)
        assertEquals(castToInt(FL_2_0), rhsExpression.right)
    }

    @Test
    fun testAssignmentWithExpression() {
        parse("10 let a = 5 + 2")
        parse("20 let a% = 10 * 10")
        parse("30 let float = 10 / (10 - 5)")
        parse("35 let float# = 10 / (10 - 5)")
    }

    @Test
    fun shouldParseSingleConstAssignment() {
        parse("CONST foo = 1")
        parse("CONST bar = 1 + 99 \\ 23 * 1")
        parse("CONST tee = 3.14 / 1.0")
        parse("CONST moo = \"hello\" + \"world\"")
    }

    @Test
    fun shouldParseSingleConstAssignmentWithTypeSpecifier() {
        parse("CONST foo% = 1")
        parse("CONST bar% = 1 + 99 \\ 23 * 1")
        parse("CONST tee# = 3.14 / 1.0")
        parse("CONST moo$ = \"hello\" + \"world\"")
    }

    @Test
    fun shouldParseMultiConstAssignment() {
        parse("CONST foo = 1, bar = 9.99 + 99.9, tee = 1 AND 0 OR 1 XOR 0, moo = \"moo\"")
        parse("CONST foo% = 1, bar# = 9.99 + 99.9, tee% = 1 AND 0 OR 1 XOR 0, moo$ = \"moo\"")
    }

    @Test
    fun shouldParseConstAssignmentFromIntegerConstant() {
        // When
        parse("CONST foo = 1, bar = foo + 1")

        // Then
        assertConstant("foo", I64.INSTANCE, "1")
        assertConstant("bar", I64.INSTANCE, "2")
    }

    @Test
    fun shouldParseConstAssignmentFromIntegerConstantWithBitwiseOperation() {
        // When
        val program = parse("CONST FALSE = 0, TRUE = NOT FALSE")

        // Then
        assertConstant("FALSE", I64.INSTANCE, "0")
        assertConstant("TRUE", I64.INSTANCE, "-1")
        val constStatement = program.statements[0] as ConstDeclarationStatement
        assertEquals(DeclarationAssignment(0, 0, "FALSE", I64.INSTANCE, ZERO), constStatement.declarations[0])
        // The semantics parser should have reduced the not expression to an integer literal
        assertEquals(DeclarationAssignment(0, 0, "TRUE", I64.INSTANCE, M_ONE), constStatement.declarations[1])
    }

    @Test
    fun shouldParseConstAssignmentFromFloatConstant() {
        // When
        parse("CONST foo = 1.0, bar = foo + 1")

        // Then
        assertConstant("foo", F32.INSTANCE, "1.0")
        // A SINGLE holds the literal 1, so SINGLE + 1 is SINGLE
        assertConstant("bar", F32.INSTANCE, "2.0")
    }

    @Test
    fun shouldParseConstAssignmentFromTypedLiterals() {
        // When
        parse("CONST a = 1.5, b = 70000&, c = 1.5#")

        // Then
        assertConstant("a", F32.INSTANCE, "1.5")
        assertConstant("b", I32.INSTANCE, "70000")
        assertConstant("c", F64.INSTANCE, "1.5")
    }

    @Test
    fun shouldConvertConstValueToTypeSpecifier() {
        // When
        parse("CONST n& = 5, h& = 2.5, s! = 3, pi# = 3.14159, big& = 2147483648")

        // Then
        assertConstant("n&", I32.INSTANCE, "5")
        // Rounded to even, as in an assignment
        assertConstant("h&", I32.INSTANCE, "2")
        assertConstant("s!", F32.INSTANCE, "3.0")
        // 3.14159 is a SINGLE, so the DOUBLE holds the SINGLE's value
        assertConstant("pi#", F64.INSTANCE, "3.141590118408203")
        // Narrowing to LONG wraps
        assertConstant("big&", I32.INSTANCE, "-2147483648")
    }

    @Test
    fun shouldNotConvertConstValueBetweenStringAndNumber() {
        parseAndExpectException("CONST s$ = 5", "constant 's$' is defined with type specifier string and an expression of type integer")
        parseAndExpectException("CONST n& = \"5\"", "constant 'n&' is defined with type specifier long and an expression of type string")
    }

    @Test
    fun shouldParseConstAssignmentFromStringConstant() {
        // When
        parse("CONST foo = \"foo\", bar = foo + \"bar\"")

        // Then
        assertConstant("foo", Str.INSTANCE, "foo")
        assertConstant("bar", Str.INSTANCE, "foobar")
    }

    @Test
    fun shouldParseConstAssignmentFromComparison() {
        // When
        parse("CONST foo = 1 < 2, bar = \"b\" < \"a\"")

        // Then
        assertConstant("foo", I64.INSTANCE, "-1")
        assertConstant("bar", I64.INSTANCE, "0")
    }

    @Test
    fun shouldNotInitializeConstantWithUndefinedValue() {
        parseAndExpectException("CONST a = 1 \\ (1 - 1)", "cannot evaluate constant 'a'")
    }

    private fun assertConstant(name: String, type: Type, value: String) {
        assertTrue(symbolTable.contains(name))
        assertTrue(symbolTable.isConstant(name))
        assertEquals(type, symbolTable.getIdentifier(name).type())
        assertEquals(value, symbolTable.getValue(name))
    }

    @Test
    fun testDereference() {
        parse("10 let a = 5" + EOL + "20 print a")
        parse("30 let a% = 17" + EOL + "40 print -a% + 1")
        parse("50 let s$ = \"foo\"" + EOL + "60 print s$")
        parse("90 let float = 1.2 / 7.8" + EOL + "100 print float")
        // CONST dereference
        parse("110 const foo = 9" + EOL + "120 print foo")
        parse("130 const bar = \"hello\" + \"world\"" + EOL + "140 print bar")
    }

    @Test
    fun testDereferenceInExpression() {
        parse("10 let a = 5" + EOL + "20 let b = a * a")
        parse("30 let a% = 17" + EOL + "40 print a% + 1; a% / a%; a% \\ a%")
        parse("50 let s$ = \"foo\"" + EOL + "60 print s$; s$; s$; s$ = s$; s$ <> \"bar\"")
        parse("70 a = 23 : a = a + 1")
        parse("100 f = 1.7 : float = f + f")
        parse("110 f# = 1.7# : float# = f# + f#")
    }

    @Test
    fun shouldParseTwoDereferences() {
        parse("10 a = 1 : b = 2" + EOL + "20 c = a + b : d = a + b + c" + EOL + "30 print d")
    }

    @Test
    fun shouldParseDereferenceOfUndefined() {
        parse("print x")
        parse("print y$")
        parse("let a = b")
        parse("let a# = b") // The default type of an undefined identifier is F32
        parse("defstr z : let b$ = zoo") // Identifier 'zoo' is defined to have type string
        parse("dim cool as double : let b# = cool") // Identifier 'cool' is defined to have type F64
    }

    @Test
    fun shouldSleepWithoutExpression() {
        parse("SLEEP")
    }

    @Test
    fun shouldSleepWithExpression() {
        parse("SLEEP 1")
        parse("SLEEP a%")
        parse("SLEEP f# * 3.14 - a%")
    }

    @Test
    fun shouldRandomizeWithoutExpression() {
        parse("randomize")
    }

    @Test
    fun shouldRandomizeWithExpression() {
        parse("randomize 1")
        parse("randomize a%")
        parse("randomize f# * 3.14 - a%")
    }

    @Test
    fun shouldNotRandomizeWithString() {
        // RANDOMIZE requires a numeric seed (QuickBASIC 4.5: a string is a type mismatch)
        parseAndExpectException("randomize \"Hello!\"", "seed must be a numerical expression")
    }

    @Test
    fun shouldSwapIntegers() {
        parse("swap a%, b%")
        parse("swap a%, u")
        parse("swap u, b%")
    }

    @Test
    fun shouldSwapFloats() {
        parse("swap a#, b#")
        parse("swap a#, u")
        parse("swap u, b#")
    }

    @Test
    fun shouldSwapStrings() {
        parse("swap a$, b$")
        parse("dim u as string : swap u, b$")
    }

    @Test
    fun shouldSwapIntegerAndFloat() {
        parse("swap a#, b%")
        parse("swap b%, a#")
    }

    @Test
    fun shouldParseIfThenElse() {
        parse("10 if 5 > 0 then 10 else 20" + EOL + "20 end")
        parse("30 if 4711 then print 4711")
        parse("50 if 0 then print \"false\" : goto 60 else print \"true\" : goto 60" + EOL + "60 end")
    }

    @Test
    fun shouldParseIfWithAnyNumericCondition() {
        parse("if 0.5 then print 1")
        parse("if 2.5# then print 1")
        parse("if 7& then print 1")
        parse("x! = 1" + EOL + "if x! then print x!")
    }

    @Test
    fun shouldParseIfElseAndGoto() {
        parse("""
            10 if 5 > 0 then
            15   goto 20
            20 else
            25   goto 30
            30 end if
            """)
    }

    @Test
    fun shouldParseIfWithElseIfAndGoto() {
        parse("""
            10 if 5 > 0 then
            15   goto 20
            20 elseif 0 > 5 then
            25   goto 40
            30 else
            35   goto 30
            40 end if
            """)
    }

    @Test
    fun shouldParseWhile() {
        parse("10 while -1" + EOL + "20 wend")
        parse("30 while 0 = 0" + EOL + "40 print 0" + EOL + "50 wend")
        parse("while 1 > 0" + EOL + "a% = 0" + EOL + "print a%" + EOL + "wend")
    }

    @Test
    fun shouldParseWhileWithAnyNumericCondition() {
        parse("while 0.5" + EOL + "wend")
        parse("while 2.5#" + EOL + "wend")
        parse("n& = 3" + EOL + "while n&" + EOL + "n& = n& - 1" + EOL + "wend")
        parse("x! = 1" + EOL + "while x!" + EOL + "x! = x! - 0.5" + EOL + "wend")
    }

    @Test
    fun shouldParseWhileGotoWend() {
        parse("""
            10 WHILE 0
            15 GOTO 20
            20 WEND
        """)
    }

    @Test
    fun shouldNotParseWhileWithStringExpression() {
        parseAndExpectException("""
            WHILE "foo"
            WEND
        """, "expression of type string")
    }

    @Test
    fun shouldNotParseWhileWithSemanticsError() {
        parseAndExpectException("""
            10 WHILE 5 > 0
            20   PRINT 17 + "17"
            30 WEND
        """, "cannot add integer and string")
    }

    @Test
    fun shouldNotParseWhileWithDuplicateLineNumbers() {
        parseAndExpectException("""
            10 WHILE 5 > 0
            10   PRINT 17
            30 WEND
        """, "duplicate line")
    }

    @Test
    fun shouldNotParseIfWithStringExpression() {
        parseAndExpectException("10 if \"foo\" then 10", "expression of type string")
    }

    @Test
    fun shouldNotParseIfThenWithSemanticsError() {
        parseAndExpectException("""
            10 IF 5 > 0 THEN
            20   PRINT 17 + "17"
            30 END IF
        """, "cannot add integer and string")
    }

    @Test
    fun shouldNotParseIfThenWithDuplicateLineNumbers() {
        parseAndExpectException("""
            10 if 5 > 0 then
            10   print 17
            30 end if
            """,
            "duplicate line")
    }

    @Test
    fun shouldNotParseIfElseWithDuplicateLineNumbers() {
        parseAndExpectException("""
            10 if 5 > 0 then
            20   print 17
            30 else
            20   print 18
            40 end if
            """,
            "duplicate line")
    }

    @Test
    fun testAssignmentWithInvalidExpression() {
        parseAndExpectException("10 let a = \"A\" + 7", "cannot add string and integer")
        parseAndExpectException("20 let a = \"A\" + 0.1", "cannot add string and single")
        parseAndExpectException("30 let a = &HFF + \"A\"", "cannot add integer and string")
        parseAndExpectException("60 let b = \"A\" OR 5 > 2", "cannot bitwise-or string and integer")
        parseAndExpectException("70 print -\"A\"", "cannot negate string")
        parseAndExpectException("100 let b = NOT \"\"", "cannot bitwise-not string")
    }

    @Test
    fun testAssignmentWithTypeError() {
        parseAndExpectException("10 let a% = \"A\"", "you cannot assign a value of type string")
        parseAndExpectException("20 let f# = \"A\"", "you cannot assign a value of type string")
        parseAndExpectException("30 let b$ = 0", "you cannot assign a value of type integer")
        parseAndExpectException("40 c$ = 7 * 13", "you cannot assign a value of type integer")
        parseAndExpectException("50 let b$ = &O123", "you cannot assign a value of type integer")
        parseAndExpectException("60 let b$ = 1.", "you cannot assign a value of type single")
    }

    @Test
    fun shouldUseFixedLengthStrings() {
        defineFunction(BF_LEN_STR)
        parse("""
            DIM f AS STRING * 5, g AS STRING * 3
            f = "abc"
            g = f
            v$ = f
            f = v$
            PRINT f; len(f)
            """)
        assertFalse(errorListener.hasErrors())
    }

    @Test
    fun shouldConvertFixedLengthStringOnRead() {
        val program = parse("DIM f AS STRING * 5 : PRINT f; f + \"x\"")
        val print = program.statements.filterIsInstance<PrintStatement>().single()
        assertEquals(CastToStrExpression(0, 0, IDE_FIXED_F), print.expressions[0])
        assertEquals(CastToStrExpression(0, 0, IDE_FIXED_F), (print.expressions[1] as AddExpression).left)
    }

    @Test
    fun shouldConvertFixedLengthArrayElementOnReadOnly() {
        val program = parse("DIM a(2) AS STRING * 5 : a(1) = a(2) : v$ = a(2)")
        val (toElement, toVariable) = program.statements.filterIsInstance<AssignStatement>()
        val identifier = Identifier("a", Arr.from(1, FixedStr.from(5)))
        val read = CastToStrExpression(0, 0, ArrayAccessExpression(0, 0, identifier, listOf(IntegerLiteral(0, 0, 2))))
        assertEquals(ArrayAccessExpression(0, 0, identifier, listOf(IntegerLiteral(0, 0, 1))), toElement.lhsExpression)
        assertEquals(read, toElement.rhsExpression)
        val copy = FunctionCallExpression(0, 0, BF_LEFT_STR_I64.identifier, listOf(read, IntegerLiteral(0, 0, 5)))
        assertEquals(copy, toVariable.rhsExpression)
    }

    @Test
    fun shouldCopyFixedLengthStringStoredInVariableLengthString() {
        val program = parse("""
            DIM f AS STRING * 5, g AS STRING * 3, a$(3)
            v$ = f
            a$(1) = f
            g = f
            """)
        val values = program.statements.filterIsInstance<AssignStatement>().map { it.rhsExpression }
        assertEquals(COPY_OF_F, values[0])
        assertEquals(COPY_OF_F, values[1])
        // Writing to a fixed-length string copies the value anyway
        assertEquals(CastToStrExpression(0, 0, IDE_FIXED_F), values[2])
    }

    @Test
    fun shouldCopyFixedLengthStringPassedToOrReturnedFromUserFunction() {
        val program = parse("""
            DIM f AS STRING * 5
            DEF FNid$(x AS STRING) = x
            DEF FNget$(x AS STRING) = f
            v$ = FNid$(f)
            """)
        val functions = program.statements.filterIsInstance<FunctionDefinitionStatement>()
        assertEquals(COPY_OF_F, functions[1].expression())
        val call = program.statements.filterIsInstance<AssignStatement>().single().rhsExpression as FunctionCallExpression
        assertEquals(listOf(COPY_OF_F), call.args)
    }

    @Test
    fun shouldFoldLengthOfFixedLengthString() {
        defineFunction(BF_LEN_STR)
        val program = parse("DIM f AS STRING * 5, a(2) AS STRING * 4 : PRINT len(f); len(f + \"x\"); len(a(1))")
        val print = program.statements.filterIsInstance<PrintStatement>().single()
        assertEquals(IntegerLiteral(0, 0, 5), print.expressions[0])
        assertTrue(print.expressions[1] is FunctionCallExpression)
        assertEquals(IntegerLiteral(0, 0, 4), print.expressions[2])
    }

    @Test
    fun shouldSwapFixedLengthStrings() {
        parse("DIM f AS STRING * 5, g AS STRING * 3 : SWAP f, g")
        parse("DIM h AS STRING * 5 : SWAP h, v$ : SWAP v$, h")
    }

    @Test
    fun shouldSwapFixedLengthArrayElements() {
        parse("DIM a(2) AS STRING * 5, f AS STRING * 3 : SWAP a(0), a(1) : SWAP a(0), f : SWAP a(0), v$")
    }

    @Test
    fun shouldNotSwapFixedLengthStringAndInteger() {
        val msg = "cannot swap variables with types string * 5 and integer"
        parseAndExpectOneException("DIM f AS STRING * 5 : SWAP f, n%", msg)
    }

    @Test
    fun shouldJustifyStrings() {
        parse("DIM f AS STRING * 5, a(2) AS STRING * 3, s$(2) : LSET f = \"x\" : RSET a(1) = f : LSET s$(1) = a(1) : RSET v$ = s$(1)")
    }

    @Test
    fun shouldNotJustifyInvalidTypes() {
        parseAndExpectExactly(
            "DIM f AS STRING * 5 : LSET n% = \"x\" : RSET v$ = 1 : LSET f = 1",
            "expected variable of type string in LSET, not integer",
            "expected value of type string in RSET, not integer",
            "expected value of type string in LSET, not integer",
        )
    }

    @Test
    fun shouldNotChangeConstantInPlace() {
        parseAndExpectExactly(
            "CONST C$ = \"abc\", N = 1 : LSET C$ = \"x\" : MID$(C$, 1) = \"x\" : RSET N = \"x\"",
            "you cannot assign a new value to constant 'C$'",
            "you cannot assign a new value to constant 'C$'",
            "you cannot assign a new value to constant 'N'",
        )
    }

    @Test
    fun shouldParseMidStatement() {
        defineFunction(BF_MID_STR_I64)
        parse("DIM f AS STRING * 5, s$(2) : MID$(f, 2) = \"x\" : MID$(s$(1), 1, 32767) = f : mid$(v$, 1) = mid$(v$, 2)")
    }

    @Test
    fun shouldRoundArgumentsOfMidStatement() {
        val program = parse("MID$(v$, x, n&) = \"x\"")
        val mid = program.statements.single() as MidStatement
        assertEquals(castToInt(IdentifierDerefExpression(0, 0, Identifier("x", F32.INSTANCE))), mid.start())
        assertEquals(I64.INSTANCE, (mid.length() as CastToIntExpression).type())
        parseAndExpectWarning("MID$(v$, 2.5) = \"x\"", "implicit conversion turns floating-point number into integer", FLOAT_CONVERSION)
    }

    @Test
    fun shouldNotParseInvalidMidStatement() {
        parseAndExpectExactly(
            "MID$(n%, 1) = \"x\" : MID$(v$, 1) = 5 : MID$(v$, \"a\") = \"x\" : MID$(v$, 1, \"a\") = \"x\"",
            "expected variable of type string in MID$, not integer",
            "expected value of type string in MID$, not integer",
            "start in MID$ must be numeric, not string",
            "length in MID$ must be numeric, not string",
        )
    }

    @Test
    fun shouldLimitConstantArgumentsOfMidStatement() {
        val values = listOf("32768", "32768&", "32767.5", "1E30", "N")
        val statements = values.map { "MID$(v$, $it) = \"x\" : MID$(v$, 1, $it) = \"x\"" }
        val messages = values.flatMap {
            listOf("start in MID$ must be at most 32767", "length in MID$ must be at most 32767")
        }
        parseAndExpectExactly("CONST N = 32768 : " + statements.joinToString(" : "), *messages.toTypedArray())
    }

    private fun parseAndExpectExactly(text: String, vararg expectedMessages: String) {
        assertThrows(SemanticsException::class.java) { parse(text) }
        assertEquals(expectedMessages.toList(), errorListener.errors.map { it.msg })
    }

    /** A name with and without its type suffix are two variables, unlike in QuickBASIC (issue #133). */
    @Test
    fun shouldKeepNameWithSuffixApartFromFixedLengthString() {
        parse("DIM f AS STRING * 5 : f$ = \"x\"")
        assertEquals(FixedStr.from(5), symbolTable.getType("f"))
        assertEquals(Str.INSTANCE, symbolTable.getType("f$"))
    }

    @Test
    fun shouldNotAssignNumberToFixedLengthString() {
        parseAndExpectOneException(
            "DIM f AS STRING * 5 : f = 1",
            "you cannot assign a value of type integer to a variable of type string * 5"
        )
    }

    @Test
    fun shouldNotDeclareFixedLengthStringWithTypeSpecifier() {
        parseAndExpectOneException(
            "DIM s$ AS STRING * 5",
            "variable 's$' is defined with type specifier string and type string * 5"
        )
    }

    @Test
    fun shouldNotRedeclareFixedLengthString() {
        parseAndExpectOneException(
            "DIM f AS STRING * 5 : DIM f AS STRING * 5",
            "variable 'f' is already defined, with type string * 5"
        )
    }

    @Test
    fun shouldNotRedeclareFixedLengthStringWithAnotherLength() {
        parseAndExpectOneException(
            "DIM f AS STRING * 5 : DIM f AS STRING * 6",
            "variable 'f' is already defined, with type string * 5"
        )
    }

    @Test
    fun testReAssignmentWithDifferentType() {
        parseAndExpectException("10 let a% = 5" + EOL + "20 let a% = \"foo\"", "a value of type string")
        parseAndExpectException("70 let f$ = \"foo\"" + EOL + "80 let f$ = 0 <> 1", "a value of type integer")
    }

    @Test
    fun testDuplicateLineNumber() {
        parseAndExpectException("10 goto 10" + EOL + "10 print", "duplicate line")
    }

    @Test
    fun testDuplicateLineLabel() {
        parseAndExpectException("foo: goto foo" + EOL + "foo: print", "duplicate line")
    }

    @Test
    fun shouldNotParseUndefinedGosubLine() {
        parseAndExpectException("10 gosub 20", "undefined line number: 20")
    }

    @Test
    fun shouldNotParseUndefinedGotoLine() {
        parseAndExpectException("10 goto 20", "undefined line number: 20")
    }

    @Test
    fun shouldNotParseUndefinedGotoLabel() {
        parseAndExpectException("10 goto foo", "undefined line number: foo")
    }

    @Test
    fun shouldNotParseOnGosubInvalidExpression() {
        parseAndExpectException("10 on \"foo\" gosub 10", "expression of type string")
        parseAndExpectException("20 on 1.0 gosub 20", "expression of type single")
    }

    @Test
    fun shouldNotParseOnGotoInvalidExpression() {
        parseAndExpectException("10 on \"foo\" goto 10", "expression of type string")
        parseAndExpectException("20 on 1.0 goto 20", "expression of type single")
    }

    @Test
    fun shouldNotParseOnGosubUnknownLabel() {
        parseAndExpectException("10 on 5 gosub 100", "undefined line number/label: 100")
        parseAndExpectException("""
            20 a% = 1
            30 ON a% GOSUB 20, 30, 40
        """, "undefined line number/label: 40")
    }

    @Test
    fun shouldNotParseOnGotoUnknownLabel() {
        parseAndExpectException("10 on 5 goto 100", "undefined line number/label: 100")
        parseAndExpectException("""
            20 a% = 1
            30 ON a% GOTO 20, 30, 40
        """, "undefined line number/label: 40")
    }

    /**
     * Invalid integer -> overflow.
     */
    @Test
    fun testOverflowI64() {
        val value = "9223372036854775808"
        try {
            parse("10 print $value")
            fail("Expected SemanticsException")
        } catch (se: SemanticsException) {
            val ive = errorListener.errors[0].exception as InvalidValueException
            assertEquals(value, ive.value())
        }
    }

    /**
     * Negating the most negative integer -> overflow, as in QuickBASIC.
     */
    @Test
    fun testNegatedMinI64Overflow() {
        try {
            parse("10 print -&H8000000000000000")
            fail("Expected SemanticsException")
        } catch (se: SemanticsException) {
            val ive = errorListener.errors[0].exception as InvalidValueException
            assertEquals("9223372036854775808", ive.value())
        }
    }

    /**
     * Invalid integer -> underflow.
     */
    @Test
    fun testUnderflowI64() {
        val value = "-9223372036854775809"
        try {
            parse("10 print $value")
            fail("Expected SemanticsException")
        } catch (se: SemanticsException) {
            val ive = errorListener.errors[0].exception as InvalidValueException
            assertEquals(value, ive.value())
        }
    }

    /**
     * Invalid float -> overflow.
     */
    @Test
    fun testOverflowF64() {
        val value = "1.7976931348623157e+309"
        try {
            parse("10 print $value")
            fail("Expected SemanticsException")
        } catch (se: SemanticsException) {
            val ive = errorListener.errors[0].exception as InvalidValueException
            assertEquals(value, ive.value())
        }
    }

    @Test
    fun testSubtractingStrings() {
        parseAndExpectException("10 print \"A\" - \"B\"", "cannot subtract string and string")
    }

    @Test
    fun testMultiplyingStrings() {
        parseAndExpectException("10 print \"A\" * \"B\"", "cannot multiply string and string")
    }

    @Test
    fun testDividingStrings() {
        parseAndExpectException("10 print \"A\" / \"B\"", "cannot divide string and string")
    }

    @Test
    fun testIntegerDivisionOnStrings() {
        parseAndExpectException("10 print \"A\" \\ \"B\"", "cannot divide string and string")
    }

    @Test
    fun testModuloOnStrings() {
        parseAndExpectException("10 print \"A\" MOD \"B\"", "cannot mod string and string")
    }

    @Test
    fun testAddingStringAndInteger() {
        parseAndExpectException("10 print \"A\" + 17", "cannot add string and integer")
    }

    @Test
    fun testAddingStringAndFloat() {
        parseAndExpectException("10 print \"A\" + 17.17", "cannot add string and single")
    }

    @Test
    fun testSimpleDivisionByZero() {
        parseAndExpectException("print 1 / 0", "division by zero")
        parseAndExpectException("print 1 / 0.", "division by zero")
        parseAndExpectException("print 1 / 0.0", "division by zero")
        parseAndExpectException("print 1 / 0.00", "division by zero")
        parseAndExpectException("print 1 / 0.000", "division by zero")
        parseAndExpectException("print 1 / .0", "division by zero")
        parseAndExpectException("print 1 / .00", "division by zero")
        parseAndExpectException("print 1 / .000", "division by zero")
    }

    @Test
    fun testComparingDifferentTypes() {
        parseAndExpectException("10 print 1 <> \"one\"", "cannot compare integer and string")
        parseAndExpectException("20 print \"two\" = 2", "cannot compare string and integer")
        parseAndExpectException("30 print \"three\" = 2.2", "cannot compare string and single")
    }

    @Test
    fun testAndingStrings() {
        parseAndExpectException("10 print \"A\" AND \"B\"", "cannot bitwise-and string and string")
    }

    @Test
    fun shouldNotExponentiateString() {
        parseAndExpectException("10 print \"A\" ^ 2", "cannot exponentiate string and integer")
    }

    @Test
    fun shouldNotEqvOrImpStrings() {
        parseAndExpectException("10 print \"A\" EQV 1", "cannot bitwise-eqv string and integer")
        parseAndExpectException("20 print \"A\" IMP 1", "cannot bitwise-imp string and integer")
    }

    @Test
    fun shouldNotEchoTheExpressionInAnOperandMessage() {
        // The message names the operator and the operand types. Rendering the expression would
        // print the AST's spelling rather than the programmer's, turning MOD into '%'
        parseAndExpectException("10 print \"A\" MOD 2", "cannot mod string and integer")
        assertTrue(errorListener.errors.none { it.msg.contains("%") }, errorListener.errors.toString())
    }

    @Test
    fun testNottingString() {
        parseAndExpectException("10 print NOT \"B\"", "cannot bitwise-not string")
    }

    @Test
    fun shouldNotParseInvalidAssignmentToDefinedType() {
        parseAndExpectException("defstr s : s = 5", "a value of type integer")
        parseAndExpectException("defstr s : s = 1.0", "a value of type single")
        parseAndExpectException("defint i : i = \"...\"", "a value of type string")
        parseAndExpectException("defdbl d : d = \"...\"", "a value of type string")
    }

    @Test
    fun shouldNotParseInvalidAssignmentToDefaultType() {
        // The default type is Single
        parseAndExpectException("let d = \"...\"", "a value of type string")
    }

    @Test
    fun shouldNotParseInvalidAssignmentFromDefaultType() {
        // The default type is Single
        parseAndExpectException("defstr s : s = foo", "a value of type single")
    }

    @Test
    fun shouldNotParseInvalidAssignmentToDimmedType() {
        parseAndExpectException("dim s1 as string : s1 = 5", "a value of type integer")
        parseAndExpectException("dim s2 as string : s2 = 1.0", "a value of type single")
        parseAndExpectException("dim i2 as integer : i2 = \"...\"", "a value of type string")
        parseAndExpectException("dim d2 as double : d2 = \"...\"", "a value of type string")
    }

    @Test
    fun shouldNotParseDimOfDefinedVariable() {
        parseAndExpectException("let a = 0 : dim a as integer", "variable 'a' is already defined")
        parseAndExpectException("let foo = bar : dim bar as integer", "variable 'bar' is already defined")
        parseAndExpectException("let foo = bar : dim tee as integer, bar as string", "variable 'bar' is already defined")
        parseAndExpectException("dim a as integer : dim a as integer", "variable 'a' is already defined")
        parseAndExpectException("dim a as integer, a as integer", "variable 'a' is already defined")
    }

    @Test
    fun shouldNotParseDimOfVariableWithNonMatchingTypeSpecifier() {
        parseAndExpectException("dim bar# as integer", "variable 'bar#' is defined")
        parseAndExpectException("dim tee$ as integer, bar$ as string", "variable 'tee$' is defined")
        parseAndExpectException("dim foo% as double", "variable 'foo%' is defined")
    }

    @Test
    fun shouldNotSleepWithString() {
        parseAndExpectException("SLEEP a$", "seconds must be a numerical expression")
    }

    @Test
    fun shouldNotSwapIntegerAndString() {
        parseAndExpectException("swap a%, b$", "variables with types integer and string")
    }

    @Test
    fun shouldNotSwapFloatAndString() {
        parseAndExpectException("swap a#, b$", "variables with types double and string")
    }

    @Test
    fun shouldNotRandomizeWithIllegalExpression() {
        parseAndExpectException("randomize 1 + \"2\"", "cannot add integer and string")
    }

    @Test
    fun shouldNotInitializeConstantWithFunctionCall() {
        parseAndExpectException("CONST a = sum(1)", "non-constant expression: sum(1)")
    }

    @Test
    fun shouldNotInitializeConstantWithVariableDereference() {
        parseAndExpectException("DIM foo AS INTEGER : CONST a = foo", "non-constant expression: foo")
    }

    @Test
    fun shouldNotParseConstantWithInvalidTypeSpecifier() {
        parseAndExpectException("CONST a$ = 1", "type specifier string and an expression of type integer")
    }

    @Test
    fun shouldNotInitializeConstantWithUnknownIdentifier() {
        parseAndExpectException("CONST a = foo", "non-constant expression: foo")
    }

    @Test
    fun shouldNotAssignToConstant() {
        parseAndExpectException("CONST a = 1 : LET a = 2", "cannot assign a new value to constant")
    }

    companion object {
        private val COPY_OF_F = FunctionCallExpression(
            0, 0, BF_LEFT_STR_I64.identifier,
            listOf(CastToStrExpression(0, 0, IDE_FIXED_F), IntegerLiteral(0, 0, 5))
        )
    }
}
