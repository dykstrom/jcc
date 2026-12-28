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
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_0_3
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_1_2
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_7_5_E10
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_M_3_14
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_F64_F
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_I64_A
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_I64_B
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_STR_S
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_10
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_255
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_3
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_4
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_5
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_M3
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_F64_F
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_F64_G
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_I64_A
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_I64_B
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_STR_S
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_A
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_B
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_C
import se.dykstrom.jcc.basic.ast.expression.EqvExpression
import se.dykstrom.jcc.basic.ast.expression.ImpExpression
import se.dykstrom.jcc.basic.ast.statement.*
import se.dykstrom.jcc.basic.type.SizedNamedType
import se.dykstrom.jcc.common.ast.*
import se.dykstrom.jcc.common.ast.IntegerLiteral.M_ONE
import se.dykstrom.jcc.common.ast.IntegerLiteral.ONE
import se.dykstrom.jcc.common.ast.IntegerLiteral.TWO
import se.dykstrom.jcc.common.ast.IntegerLiteral.ZERO
import se.dykstrom.jcc.common.symbols.Scope.GLOBAL
import se.dykstrom.jcc.common.types.Arr
import se.dykstrom.jcc.common.types.F32
import se.dykstrom.jcc.common.types.F64
import se.dykstrom.jcc.common.types.I32
import se.dykstrom.jcc.common.types.I64
import se.dykstrom.jcc.common.types.Identifier
import se.dykstrom.jcc.common.types.NamedType
import se.dykstrom.jcc.common.types.Str
import se.dykstrom.jcc.common.utils.FormatUtils.EOL

class BasicSyntaxVisitorTests : AbstractBasicSyntaxVisitorTests() {

    @Test
    fun testEmptyProgram() {
        parseAndAssert("", listOf())
    }

    @Test
    fun testGosub() {
        val expected = LabelledStatement("10", GosubStatement(0, 0, "20"))
        parseAndAssert("10 gosub 20", expected)
    }

    @Test
    fun testGosubLabel() {
        val expected = LabelledStatement("10", GosubStatement(0, 0, "sub"))
        parseAndAssert("10 gosub sub", expected)
    }

    @Test
    fun testReturn() {
        val expected = LabelledStatement("10", ReturnFromGosubStatement())
        parseAndAssert("10 RETURN", expected)
    }

    @Test
    fun testGoto() {
        val expected = LabelledStatement("10", GotoStatement(0, 0, "20"))
        parseAndAssert("10 goto 20", expected)
    }

    @Test
    fun testGotoLabel() {
        val expected = LabelledStatement("loop", GotoStatement(0, 0, "loop"))
        parseAndAssert("loop: goto loop", expected)
    }

    @Test
    fun testGotoLabelWithTypeSuffix() {
        parseAndAssert("done!: goto done!", LabelledStatement("done!", GotoStatement(0, 0, "done!")))
        parseAndAssert("done&: goto done&", LabelledStatement("done&", GotoStatement(0, 0, "done&")))
    }

    @Test
    fun testOnGosubOneNumber() {
        val expected = LabelledStatement("10", OnGosubStatement(0, 0, IDE_I64_A, listOf("20")))
        parseAndAssert("10 on a% gosub 20", expected)
    }

    @Test
    fun testOnGosubMultipleNumbers() {
        val expected = LabelledStatement("10", OnGosubStatement(0, 0, IDE_I64_A, listOf("20", "30", "40")))
        parseAndAssert("10 on a% gosub 20, 30, 40", expected)
    }

    @Test
    fun testOnGosubMultipleLabels() {
        val expected = LabelledStatement("10", OnGosubStatement(0, 0, IDE_I64_A, listOf("foo", "bar", "axe")))
        parseAndAssert("10 on a% gosub foo, bar, axe", expected)
    }

    @Test
    fun testOnGotoOneNumber() {
        val expected = LabelledStatement("my.line", OnGotoStatement(0, 0, IDE_I64_A, listOf("20")))
        parseAndAssert("my.line: on a% goto 20", expected)
    }

    @Test
    fun testOnGotoMultipleNumbers() {
        val expected = LabelledStatement("10", OnGotoStatement(0, 0, IDE_I64_A, listOf("20", "30", "40")))
        parseAndAssert("10 on a% goto 20, 30, 40", expected)
    }

    @Test
    fun testOnGotoMultipleLabels() {
        val expected = LabelledStatement("10", OnGotoStatement(0, 0, IDE_I64_A, listOf("one", "two", "three")))
        parseAndAssert("10 on a% goto one, two, three", expected)
    }

    @Test
    fun shouldParseLineNumber() {
        val expected = LabelledStatement("999", OnGotoStatement(0, 0, IDE_I64_A, listOf("1", "two", "3")))
        parseAndAssert("999 on a% goto 1, two, 3", expected)
    }

    @Test
    fun shouldParseLabel() {
        val expected = LabelledStatement("loop", OnGotoStatement(0, 0, IDE_I64_A, listOf("1", "two", "3")))
        parseAndAssert("loop: on a% goto 1, two, 3", expected)
    }

    @Test
    fun shouldParseCommentTrailingAStatement() {
        // The trailing comment becomes a statement of its own, after the statement it trails
        val ps = PrintStatement(0, 0, listOf(ONE))
        val cs = CommentStatement(0, 0)
        parseAndAssert("PRINT 1 ' why not", listOf(ps, cs))
    }

    @Test
    fun shouldParseLabelAloneOnItsLine() {
        // The label has no statement of its own, so it is attached to a comment
        val ls = LabelledStatement("loop", CommentStatement(0, 0))
        val es = EndStatement(0, 0)
        parseAndAssert("loop:\nEND", listOf(ls, es))
    }

    @Test
    fun shouldParseLineNumberAloneOnItsLine() {
        val ls = LabelledStatement("10", CommentStatement(0, 0))
        val es = LabelledStatement("20", EndStatement(0, 0))
        parseAndAssert("10\n20 END", listOf(ls, es))
    }

    @Test
    fun shouldNotAbsorbNextLineNumberIntoBarePrint() {
        // The first PRINT ends at the end of its line, so it must not print the line number 20
        val ps10 = LabelledStatement("10", PrintStatement(0, 0, listOf()))
        val ps20 = LabelledStatement("20", PrintStatement(0, 0, listOf()))
        parseAndAssert("10 PRINT\n20 PRINT", listOf(ps10, ps20))
    }

    @Test
    fun shouldParseLabelWithMultipleStatements() {
        val gs = LabelledStatement("loop", GotoStatement(0, 0, "foo"))
        val es = EndStatement(0, 0)
        val expected = listOf(gs, es)
        parseAndAssert("loop: goto foo : end", expected)
    }

    @Test
    fun testEnd() {
        val expected = LabelledStatement("10", EndStatement(0, 0))
        parseAndAssert("10 end", expected)
    }

    @Test
    fun shouldParseCls() {
        val expected = ClsStatement(0, 0)
        parseAndAssert("CLS", expected)
    }

    @Test
    fun testDefDblOneLetter() {
        val expectedStatements = listOf(DefDblStatement(0, 0, setOf('a')))
        parseAndAssert("defdbl a", expectedStatements)
    }

    @Test
    fun testDefDblTwoLetters() {
        val expectedStatements = listOf(DefDblStatement(0, 0, setOf('a', 'f')))
        parseAndAssert("defdbl a,f", expectedStatements)
    }

    @Test
    fun testDefDblOneInterval() {
        val expectedStatements = listOf(DefDblStatement(0, 0, setOf('a', 'b', 'c')))
        parseAndAssert("defdbl a-c", expectedStatements)
    }

    @Test
    fun testDefDblMixed() {
        val expectedStatements = listOf(DefDblStatement(0, 0, setOf('a', 'b', 'c', 'f')))
        parseAndAssert("defdbl a-c,f", expectedStatements)
    }

    @Test
    fun testDefInt() {
        val expectedStatements = listOf(DefIntStatement(0, 0, setOf('a', 'b', 'c', 'f')))
        parseAndAssert("defint f,a-c", expectedStatements)
    }

    @Test
    fun testDefLng() {
        val expectedStatements = listOf(DefLngStatement(0, 0, setOf('a', 'b', 'c', 'n')))
        parseAndAssert("deflng a-c,n", expectedStatements)
    }

    @Test
    fun testDefSng() {
        val expectedStatements = listOf(DefSngStatement(0, 0, setOf('a', 'b', 'c', 's')))
        parseAndAssert("DEFSNG s,a-c", expectedStatements)
    }

    @Test
    fun shouldTypeVariablesCoveredByDefLngAndDefSng() {
        val ineN = IdentifierNameExpression(0, 0, Identifier("n", I32.INSTANCE))
        val ineS = IdentifierNameExpression(0, 0, Identifier("s", F32.INSTANCE))
        parseAndAssert("deflng n : defsng s : n = 1 : s = 1", listOf(
            DefLngStatement(0, 0, setOf('n')),
            DefSngStatement(0, 0, setOf('s')),
            AssignStatement(0, 0, ineN, ONE),
            AssignStatement(0, 0, ineS, ONE)
        ))
    }

    @Test
    fun testDefStr() {
        val expectedStatements = listOf(DefIntStatement(0, 0, setOf('a', 'b', 'c', 'f')))
        parseAndAssert("defint a-b,c,f", expectedStatements)
    }

    /**
     * The type name in an AS clause is not resolved by the syntax visitor, but carried into the
     * AST as a named type, and resolved during semantic analysis.
     */
    @Test
    fun testDimSingle() {
        val declaration = Declaration("count", NamedType("integer"))
        val expectedStatements = listOf(VariableDeclarationStatement(listOf(declaration), GLOBAL))
        parseAndAssert("dim count as integer", expectedStatements)
    }

    @Test
    fun testDimMultiple() {
        val declaration1 = Declaration("int", NamedType("Integer"))
        val declaration2 = Declaration("flo", NamedType("Double"))
        val expectedStatements = listOf(VariableDeclarationStatement(listOf(declaration1, declaration2), GLOBAL))
        parseAndAssert("Dim int As Integer, flo As Double", expectedStatements)
    }

    @Test
    fun testDimAll() {
        val declaration1 = Declaration("i", NamedType("Integer"))
        val declaration2 = Declaration("d", NamedType("Double"))
        val declaration3 = Declaration("s", NamedType("String"))
        val expectedStatements = listOf(VariableDeclarationStatement(listOf(declaration1, declaration2, declaration3), GLOBAL))
        parseAndAssert("Dim i As Integer, d As Double, s As String", expectedStatements)
    }

    /**
     * The length is carried into the AST as it is written, like the type name in front of it.
     */
    @Test
    fun shouldParseDimWithLength() {
        val length = IdentifierDerefExpression(0, 0, Identifier("MAX", F32.INSTANCE))
        val declaration1 = Declaration("a", SizedNamedType(NamedType("String"), IL_5))
        val declaration2 = Declaration("b", SizedNamedType(NamedType("STRING"), length))
        val expectedStatements = listOf(VariableDeclarationStatement(listOf(declaration1, declaration2), GLOBAL))
        parseAndAssert("DIM a AS String * 5, b AS STRING * MAX", expectedStatements)
    }

    /**
     * An unknown type name parses like any other, and is reported during semantic analysis.
     */
    @Test
    fun shouldParseDimWithUnknownType() {
        val declaration = Declaration("a", NamedType("DOBLE"))
        val expectedStatements = listOf(VariableDeclarationStatement(listOf(declaration), GLOBAL))
        parseAndAssert("DIM a AS DOBLE", expectedStatements)
    }

    @Test
    fun shouldParseSingleConstStatement() {
        val declaration = DeclarationAssignment(0, 0, "foo", null, IntegerLiteral.ZERO)
        val declarations = listOf(declaration)
        val expectedStatement = ConstDeclarationStatement(0, 0, declarations)
        parseAndAssert("CONST foo = 0", expectedStatement)
    }

    @Test
    fun shouldParseSingleConstStatementWithTypeSpecifier() {
        val declaration = DeclarationAssignment(0, 0, "foo#", null, FL_0_3)
        val declarations = listOf(declaration)
        val expectedStatement = ConstDeclarationStatement(0, 0, declarations)
        parseAndAssert("CONST foo# = 0.3", expectedStatement)
    }

    @Test
    fun shouldParseConstStatementWithSingleAndLongTypeSpecifiers() {
        parseAndAssert("CONST foo! = 0.3", ConstDeclarationStatement(0, 0, listOf(DeclarationAssignment(0, 0, "foo!", null, FL_0_3))))
        parseAndAssert("CONST bar& = 3", ConstDeclarationStatement(0, 0, listOf(DeclarationAssignment(0, 0, "bar&", null, IL_3))))
    }

    @Test
    fun shouldParseSingleConstStatementWithComplexExpression() {
        val expression = AddExpression(
            0,
            0,
            IL_10,
            MulExpression(0, 0, IL_5, SubExpression(0, 0, ONE, ONE))
        )
        val declaration = DeclarationAssignment(0, 0, "foo", null, expression)
        val declarations = listOf(declaration)
        val expectedStatement = ConstDeclarationStatement(0, 0, declarations)
        parseAndAssert("CONST foo = 10 + 5 * (1 - 1)", expectedStatement)
    }

    @Test
    fun shouldParseSingleConstStatementWithBitwiseExpression() {
        val expression = XorExpression(0, 0, IL_10, IL_4)
        val declaration = DeclarationAssignment(0, 0, "foo", null, expression)
        val declarations = listOf(declaration)
        val expectedStatement = ConstDeclarationStatement(0, 0, declarations)
        parseAndAssert("CONST foo = 10 XOR 4", expectedStatement)
    }

    @Test
    fun shouldParseSingleConstStatementWithStringExpression() {
        val expression = AddExpression(0, 0, SL_A, SL_B)
        val declaration = DeclarationAssignment(0, 0, "foo", null, expression)
        val declarations = listOf(declaration)
        val expectedStatement = ConstDeclarationStatement(0, 0, declarations)
        parseAndAssert("CONST foo = \"A\" + \"B\"", expectedStatement)
    }

    @Test
    fun shouldParseMultiConstStatement() {
        val xorExpression = XorExpression(0, 0, IL_10, IL_4)
        val xorDeclaration = DeclarationAssignment(0, 0, "foo", null, xorExpression)
        val subExpression = SubExpression(0, 0, ZERO, IL_4)
        val subDeclaration = DeclarationAssignment(0, 0, "bar", null, subExpression)
        val declarations = listOf(xorDeclaration, subDeclaration)
        val expectedStatement = ConstDeclarationStatement(0, 0, declarations)
        parseAndAssert("CONST foo = 10 XOR 4, bar = 0 - 4", expectedStatement)
    }

    @Test
    fun shouldParseMultiConstStatementWithDifferentTypes() {
        val subExpression = SubExpression(0, 0, ONE, FL_7_5_E10)
        val subDeclaration = DeclarationAssignment(0, 0, "foo", null, subExpression)
        val addExpression = AddExpression(0, 0, SL_B, SL_C)
        val addDeclaration = DeclarationAssignment(0, 0, "bar", null, addExpression)
        val declarations = listOf(subDeclaration, addDeclaration)
        val expectedStatement = ConstDeclarationStatement(0, 0, declarations)
        parseAndAssert("CONST foo = 1 - 7.5e+10, bar = \"B\" + \"C\"", expectedStatement)
    }

    @Test
    fun shouldParseConstStatementWithConstant() {
        val subExpression = SubExpression(0, 0, ONE, IL_4)
        val subDeclaration = DeclarationAssignment(0, 0, "foo", null, subExpression)
        // Since the syntax visitor does not know the type of foo, it will be assigned the default type F32
        val identifierExpression = IdentifierDerefExpression(0, 0, Identifier("foo", F32.INSTANCE))
        val addExpression = AddExpression(0, 0, identifierExpression, ZERO)
        val addDeclaration = DeclarationAssignment(0, 0, "bar", null, addExpression)
        val declarations = listOf(subDeclaration, addDeclaration)
        val expectedStatement = ConstDeclarationStatement(0, 0, declarations)
        parseAndAssert("CONST foo = 1 - 4, bar = foo + 0", expectedStatement)
    }

    @Test
    fun shouldParseSleepWithExpression() {
        val sleepStatement = SleepStatement(0, 0, AddExpression(0, 0, IDE_I64_A, IL_3))
        val expectedStatements = listOf(sleepStatement)

        parseAndAssert("SLEEP a% + 3", expectedStatements)
    }

    @Test
    fun shouldParseSleepAndAssign() {
        val sleepStatement = SleepStatement(0, 0, null)
        val assignStatement = AssignStatement(0, 0, INE_I64_A, IL_3)
        val expectedStatements = listOf(sleepStatement, assignStatement)

        parseAndAssert(
            """
            SLEEP
            a% = 3
            """.trimIndent(),
            expectedStatements
        )
    }

    @Test
    fun testIntAssignment() {
        val assignStatement = AssignStatement(0, 0, INE_I64_A, IL_3)
        val expectedStatements = listOf(assignStatement)

        parseAndAssert("let a% = 3", expectedStatements) // With LET
        parseAndAssert("a% = 3", expectedStatements) // Without LET
        parseAndAssert("a% = &H3", expectedStatements) // With hexadecimal
        parseAndAssert("a% = &O3", expectedStatements) // With octal
    }

    @Test
    fun testIntAssignmentToUntypedVariable() {
        // If the variable is untyped, the default type will be Single
        val name = IdentifierNameExpression(0, 0, Identifier("foo", F32.INSTANCE))
        val assignStatement = AssignStatement(0, 0, name, IL_3)
        val expectedStatements = listOf(assignStatement)

        parseAndAssert("let foo = 3", expectedStatements)
    }

    @Test
    fun testStringAssignment() {
        val assignStatement = AssignStatement(0, 0, INE_STR_S, SL_A)
        val expectedStatements = listOf(assignStatement)

        parseAndAssert("let s$ = \"A\"", expectedStatements) // With LET
        parseAndAssert("s$ = \"A\"", expectedStatements) // Without LET
    }

    @Test
    fun testFloatAssignment() {
        val assignStatement = AssignStatement(0, 0, INE_F64_F, FL_0_3)
        val expectedStatements = listOf(assignStatement)

        parseAndAssert("let f# = 0.3", expectedStatements) // With LET
        parseAndAssert("f# = 0.3", expectedStatements) // Without LET
    }

    @Test
    fun testSingleAssignment() {
        val ine = IdentifierNameExpression(0, 0, Identifier("x!", F32.INSTANCE))
        val expectedStatements = listOf(AssignStatement(0, 0, ine, FL_0_3))

        parseAndAssert("let x! = 0.3", expectedStatements)
        parseAndAssert("x!=0.3", expectedStatements) // Glued, as QuickBASIC reads it
        parseAndAssert("x ! = 0.3", expectedStatements) // With a space before the suffix
    }

    @Test
    fun testLongAssignment() {
        val ine = IdentifierNameExpression(0, 0, Identifier("n&", I32.INSTANCE))
        val expectedStatements = listOf(AssignStatement(0, 0, ine, IL_3))

        parseAndAssert("let n& = 3", expectedStatements)
        parseAndAssert("n&=3", expectedStatements) // Glued
        parseAndAssert("n& = &H3", expectedStatements) // With hexadecimal
    }

    @Test
    fun testTwoAssignments() {
        val as1 = AssignStatement(0, 0, INE_I64_A, IL_3)
        val as2 = AssignStatement(0, 0, INE_I64_B, IL_5)
        val expectedStatements = listOf(as1, as2)

        parseAndAssert("let a% = 3 : b% = 5", expectedStatements)
    }

    @Test
    fun testFloatDereference() {
        val assignStatement = AssignStatement(0, 0, INE_F64_G, IDE_F64_F)
        val expectedStatements = listOf(assignStatement)

        parseAndAssert("let g# = f#", expectedStatements)
    }

    @Test
    fun testIntDereference() {
        val assignStatement = AssignStatement(0, 0, INE_I64_B, IDE_I64_A)
        val expectedStatements = listOf(assignStatement)

        parseAndAssert("let b% = a%", expectedStatements)
    }

    @Test
    fun testStringDereference() {
        val ps = PrintStatement(0, 0, listOf(IDE_STR_S))
        val expectedStatements = listOf(ps)

        parseAndAssert("print s$", expectedStatements)
    }

    @Test
    fun testTwoDereferences() {
        val ps = PrintStatement(0, 0, listOf(IDE_I64_A, IL_10, IDE_STR_S))
        val expectedStatements = listOf(ps)

        parseAndAssert("print a%; 10; s$", expectedStatements)
    }

    @Test
    fun testTwoDereferencesInExpression() {
        val ae = AddExpression(0, 0, IDE_I64_A, IDE_I64_B)
        val assignStatement = AssignStatement(0, 0, INE_F64_F, ae)
        val expectedStatements = listOf(assignStatement)

        parseAndAssert("let f# = a% + b%", expectedStatements)
    }

    @Test
    fun testRandomize() {
        val randomizeStatement = RandomizeStatement(0, 0)
        val expectedStatements = listOf(randomizeStatement)

        parseAndAssert("RANDOMIZE", expectedStatements)
    }

    @Test
    fun testRandomizeWithExpression() {
        val randomizeStatement = RandomizeStatement(0, 0, IL_M3)
        val expectedStatements = listOf(randomizeStatement)

        parseAndAssert("RANDOMIZE -3", expectedStatements)
    }

    @Test
    fun testRandomizeWithExpressionAndPrint() {
        val randomizeStatement = RandomizeStatement(0, 0, IL_5)
        val printStatement = PrintStatement(0, 0, listOf())
        val expectedStatements = listOf(randomizeStatement, printStatement)

        parseAndAssert(
            """
            RANDOMIZE 5
            PRINT
            """.trimIndent(),
            expectedStatements
        )
    }

    @Test
    fun testRandomizeAndAssign() {
        val randomizeStatement = RandomizeStatement(0, 0)
        val assignStatement = AssignStatement(0, 0, INE_I64_A, TWO)
        val expectedStatements = listOf(randomizeStatement, assignStatement)

        parseAndAssert(
            """
            RANDOMIZE
            a% = 2
            """.trimIndent(),
            expectedStatements
        )
    }

    @Test
    fun testSwap() {
        val swapStatement = SwapStatement(0, 0, INE_I64_A, INE_I64_B)
        val expectedStatements = listOf(swapStatement)

        parseAndAssert("swap a%, b%", expectedStatements)
    }

    @Test
    fun testSwapSingleAndLong() {
        val ineX = IdentifierNameExpression(0, 0, Identifier("x!", F32.INSTANCE))
        val ineN = IdentifierNameExpression(0, 0, Identifier("n&", I32.INSTANCE))
        parseAndAssert("swap x!, n&", SwapStatement(0, 0, ineX, ineN))
    }

    @Test
    fun testLsetAndRset() {
        parseAndAssert("lset s$ = \"A\"", JustifyStatement(0, 0, JustifyStatement.Side.LEFT, INE_STR_S, SL_A))
        parseAndAssert("RSET s$ = \"A\"", JustifyStatement(0, 0, JustifyStatement.Side.RIGHT, INE_STR_S, SL_A))
    }

    @Test
    fun testLsetArrayElement() {
        val element = ArrayAccessExpression(0, 0, Identifier("s$", Arr.from(1, Str.INSTANCE)), listOf(IL_3))
        parseAndAssert("LSET s$(3) = \"A\"", JustifyStatement(0, 0, JustifyStatement.Side.LEFT, element, SL_A))
    }

    @Test
    fun testMidStatement() {
        listOf("MID$", "Mid$", "mid$").forEach { word ->
            parseAndAssert("$word(s$, 3) = \"A\"", MidStatement(0, 0, INE_STR_S, IL_3, null, SL_A))
            parseAndAssert("$word(s$, 3, 4) = \"A\"", MidStatement(0, 0, INE_STR_S, IL_3, IL_4, SL_A))
        }
    }

    @Test
    fun testMidStatementAfterThen() {
        val mid = MidStatement(0, 0, INE_STR_S, IL_3, null, SL_A)
        val statement = parse("IF a% THEN MID$(s$, 3) = \"A\"").statements.single() as IfStatement
        assertEquals(listOf(mid), statement.thenStatements)
    }

    @Test
    fun testMidFunctionInCondition() {
        val statement = parse("IF mid$(s$, 3) = \"A\" THEN PRINT").statements.single() as IfStatement
        val call = (statement.expression as EqualExpression).left as FunctionCallExpression
        assertEquals("mid$", call.identifier.name())
    }

    @Test
    fun testRem() {
        val cs = CommentStatement(0, 0)
        val expectedStatements = listOf(cs)

        parseAndAssert("rem", expectedStatements)
    }

    @Test
    fun testRemWithComment() {
        val cs = LabelledStatement("10", CommentStatement(0, 0))
        val expectedStatements = listOf(cs)

        parseAndAssert("10 rem foo", expectedStatements)
    }

    @Test
    fun testApostropheWithCommentWithLineNumber() {
        val cs = LabelledStatement("10", CommentStatement(0, 0))
        val expectedStatements = listOf(cs)

        parseAndAssert("10 'foo", expectedStatements)
    }

    @Test
    fun testApostropheWithComment() {
        val cs = CommentStatement(0, 0)
        val expectedStatements = listOf(cs)

        parseAndAssert("'foo", expectedStatements)
    }

    @Test
    fun testPrintAndRem() {
        val ps = PrintStatement(0, 0, listOf(ONE))
        val cs = CommentStatement(0, 0, null)
        val expectedStatements = listOf(ps, cs)

        parseAndAssert("PRINT 1 : REM PRINT 1", expectedStatements)
    }

    @Test
    fun testTwoGotosOneLine() {
        val gs0 = LabelledStatement("10", GotoStatement(0, 0, "20"))
        val gs1 = GotoStatement(0, 0, "10")
        val expectedStatements = listOf(gs0, gs1)

        parseAndAssert("10 goto 20 : goto 10", expectedStatements)
    }

    @Test
    fun testTwoGotosTwoLines() {
        val gs0 = LabelledStatement("10", GotoStatement(0, 0, "20"))
        val gs1 = LabelledStatement("20", GotoStatement(0, 0, "10"))
        val expectedStatements = listOf(gs0, gs1)

        parseAndAssert("10 goto 20" + EOL + "20 goto 10", expectedStatements)
    }

    @Test
    fun testPrintWithoutExpression() {
        val ps = PrintStatement(0, 0, listOf())
        val expectedStatements = listOf(ps)

        parseAndAssert("print", expectedStatements)
    }

    @Test
    fun testPrintThatEndsWithSeparator() {
        val ps = PrintStatement(listOf(
            IL_3,
            null
        ))
        val expectedStatements = listOf(ps)

        parseAndAssert(
            """
            PRINT 3;
            """.trimIndent(),
            expectedStatements
        )
    }

    @Test
    fun testMultiExpressionPrintThatEndsWithSeparator() {
        val ps = PrintStatement(listOf(
            IL_3,
            IL_4,
            null
        ))
        val expectedStatements = listOf(ps)

        parseAndAssert(
            """
            PRINT 3; 4;
            """.trimIndent(),
            expectedStatements
        )
    }

    @Test
    fun testMultiExpressionPrintThatEndsWithNumber() {
        val ps0 = PrintStatement(listOf(
            IL_3,
            IL_4,
            IL_10,
        ))
        val ps1 = PrintStatement(listOf(
            IL_3,
        ))
        val expectedStatements = listOf(ps0, ps1)

        parseAndAssert(
            """
            PRINT 3; 4; 10
            PRINT 3
            """.trimIndent(),
            expectedStatements
        )
    }

    @Test
    fun testString() = testPrintOneExpression("\"A\"", SL_A)

    @Test
    fun testInteger() = testPrintOneExpression("3", IL_3)

    @Test
    fun shouldTypeIntegerLiteralsBySuffix() {
        testPrintOneExpression("3%", IL_3)
        testPrintOneExpression("70000&", IntegerLiteral(0, 0, "70000", I32.INSTANCE))
        testPrintOneExpression("-5&", IntegerLiteral(0, 0, "-5", I32.INSTANCE))
        // An unsuffixed literal stays INTEGER, even if it fits in a LONG
        testPrintOneExpression("70000", IntegerLiteral(0, 0, "70000", I64.INSTANCE))
    }

    @Test
    fun testHexadecimalInteger() = testPrintOneExpression("&HFF", IL_255)

    @Test
    fun testOctalInteger() = testPrintOneExpression("&O12", IL_10)

    @Test
    fun shouldTypeRadixLiteralsBySuffix() {
        testPrintOneExpression("&HFF%", IL_255)
        testPrintOneExpression("&HFF&", IntegerLiteral(0, 0, 255, I32.INSTANCE))
        testPrintOneExpression("&O17&", IntegerLiteral(0, 0, 15, I32.INSTANCE))
        // With the '&' suffix, the digits are a 32-bit two's complement bit pattern
        testPrintOneExpression("&HFFFFFFFF&", IntegerLiteral(0, 0, -1, I32.INSTANCE))
        testPrintOneExpression("&H80000000&", IntegerLiteral(0, 0, Int.MIN_VALUE.toLong(), I32.INSTANCE))
    }

    @Test
    fun testLowerCaseRadixIntegers() {
        // The radix letter and the hexadecimal digits are case insensitive, as in QuickBASIC
        testPrintOneExpression("&hff", IL_255)
        testPrintOneExpression("&HFf", IL_255)
        testPrintOneExpression("&o12", IL_10)
    }

    @Test
    fun testRadixIntegersWithTopBitSet() {
        // As in QuickBASIC, the digits are a two's complement bit pattern
        val min = IntegerLiteral(0, 0, Long.MIN_VALUE)
        val minusOne = IntegerLiteral(0, 0, -1)
        testPrintOneExpression("&H8000000000000000", min)
        testPrintOneExpression("&O1000000000000000000000", min)
        testPrintOneExpression("&HFFFFFFFFFFFFFFFF", minusOne)
        testPrintOneExpression("&O1777777777777777777777", minusOne)
    }

    @Test
    fun testNegativeInteger() = testPrintOneExpression("-3", IL_M3)

    @Test
    fun testNegatedNegativeLiterals() {
        testPrintOneExpression("-(-5)", IntegerLiteral(0, 0, 5))
        testPrintOneExpression("- -5", IntegerLiteral(0, 0, 5))
        testPrintOneExpression("-&HFFFFFFFFFFFFFFFF", ONE)
        testPrintOneExpression("-(-1.5)", FloatLiteral(0, 0, "1.5", F32.INSTANCE))
    }

    @Test
    fun testFloats() {
        testPrintOneExpression("1.2", FL_1_2)
        testPrintOneExpression(".3", FL_0_3)
        testPrintOneExpression("0.3", FL_0_3)
        testPrintOneExpression("17.", FloatLiteral(0, 0, "17.0", F32.INSTANCE))
        testPrintOneExpression("-17.5", FloatLiteral(0, 0, "-17.5", F32.INSTANCE))

        testPrintOneExpression("7.5e+10", FL_7_5_E10)
        testPrintOneExpression("7.5E10", FL_7_5_E10)
        // A D exponent makes a DOUBLE
        testPrintOneExpression("7.5d10", FL_7_5_E10.withType(F64.INSTANCE))
        testPrintOneExpression("7.5D+10", FL_7_5_E10.withType(F64.INSTANCE))

        testPrintOneExpression("1.2#", FL_1_2.withType(F64.INSTANCE))
        testPrintOneExpression(".3#", FL_0_3.withType(F64.INSTANCE))
        testPrintOneExpression("7.5e10#", FL_7_5_E10.withType(F64.INSTANCE))
    }

    @Test
    fun shouldTypeFloatLiteralsBySignificantDigits() {
        testPrintOneExpression("1.234567", FloatLiteral(0, 0, "1.234567", F32.INSTANCE))
        testPrintOneExpression("1.2345678", FloatLiteral(0, 0, "1.2345678", F64.INSTANCE))
        testPrintOneExpression("12345678.", FloatLiteral(0, 0, "12345678.0", F64.INSTANCE))
        // Leading zeros are not significant, trailing zeros are
        testPrintOneExpression("0.0001234567", FloatLiteral(0, 0, "0.0001234567", F32.INSTANCE))
        testPrintOneExpression("1.0000000", FloatLiteral(0, 0, "1.0000000", F64.INSTANCE))
    }

    @Test
    fun shouldTypeFloatLiteralsWithBangAsSingle() {
        testPrintOneExpression("1.5!", FloatLiteral(0, 0, "1.5", F32.INSTANCE))
        testPrintOneExpression("3!", FloatLiteral(0, 0, "3.0", F32.INSTANCE))
        testPrintOneExpression("1.23456789!", FloatLiteral(0, 0, "1.23456789", F32.INSTANCE))
        testPrintOneExpression("1E5!", FloatLiteral(0, 0, "1.0e+5", F32.INSTANCE))
    }

    @Test
    fun shouldTypeFloatLiteralsOutsideSingleRangeAsDouble() {
        testPrintOneExpression("1E39", FloatLiteral(0, 0, "1.0e+39", F64.INSTANCE))
        testPrintOneExpression("1E-50", FloatLiteral(0, 0, "1.0e-50", F64.INSTANCE))
        testPrintOneExpression("0.0", FloatLiteral(0, 0, "0.0", F32.INSTANCE))
    }

    @Test
    fun testNegativeFloat() = testPrintOneExpression("-3.14", FL_M_3_14)

    @Test
    fun testNegativeDereference() = testPrintOneExpression("-a%", NegateExpression(0, 0, IDE_I64_A))

    @Test
    fun testNegativeSubExpr() = testPrintOneExpression("-(1+a%)", NegateExpression(0, 0, AddExpression(0, 0, ONE, IDE_I64_A)))

    @Test
    fun testNegativeHexadecimalExpr() = testPrintOneExpression("-(&HFF + -&H3)", NegateExpression(0, 0, AddExpression(0, 0, IL_255, IL_M3)))

    @Test
    fun testAdd() = testPrintOneExpression("3 + 4", AddExpression(0, 0, IL_3, IL_4))

    @Test
    fun testAddWithStrings() = testPrintOneExpression("\"A\" + \"B\"", AddExpression(0, 0, SL_A, SL_B))

    @Test
    fun testAddWithHexadecimal() = testPrintOneExpression("3 + &H04", AddExpression(0, 0, IL_3, IL_4))

    @Test
    fun testAddWithOctal() = testPrintOneExpression("3 + &H03", AddExpression(0, 0, IL_3, IL_3))

    @Test
    fun testSub() = testPrintOneExpression("1-4", SubExpression(0, 0, ONE, IL_4))

    @Test
    fun testSubFromNegativeNumber() = testPrintOneExpression("-1-4", SubExpression(0, 0, M_ONE, IL_4))

    @Test
    fun testMul() = testPrintOneExpression("1*2", MulExpression(0, 0, ONE, TWO))

    @Test
    fun testMulWithFloat() = testPrintOneExpression("1*.3", MulExpression(0, 0, ONE, FL_0_3))

    @Test
    fun testExpWithFloat() = testPrintOneExpression("1^.3", PowExpression(0, 0, ONE, FL_0_3))

    @Test
    fun testDiv() = testPrintOneExpression("10/5", DivExpression(0, 0, IL_10, IL_5))

    @Test
    fun testDivWithFloat() = testPrintOneExpression("10/0.3", DivExpression(0, 0, IL_10, FL_0_3))

    @Test
    fun testIDiv() = testPrintOneExpression("10\\5", IDivExpression(0, 0, IL_10, IL_5))

    @Test
    fun testMod() = testPrintOneExpression("10 MOD 5", ModExpression(0, 0, IL_10, IL_5))

    @Test
    fun testAddAndSub() {
        val ae = AddExpression(0, 0, ONE, TWO)
        val se = SubExpression(0, 0, ae, IL_3)
        testPrintOneExpression("1 + 2 - 3", se)
    }

    @Test
    fun testAddAndMul() {
        val me = MulExpression(0, 0, IL_10, TWO)
        val ae = AddExpression(0, 0, IL_5, me)
        testPrintOneExpression("5 + 10 * 2", ae)
    }

    @Test
    fun testAddAndMulWitFloat() {
        val me = MulExpression(0, 0, IL_10, TWO)
        val ae = AddExpression(0, 0, FL_7_5_E10, me)
        testPrintOneExpression("7.5E10 + 10 * 2", ae)
    }

    @Test
    fun testAddAndMod() {
        val me = ModExpression(0, 0, IL_10, TWO)
        val ae = AddExpression(0, 0, IL_5, me)
        testPrintOneExpression("5 + 10 MOD 2", ae)
    }

    @Test
    fun testMulAndIDiv() {
        val me = MulExpression(0, 0, IL_5, IL_10)
        val ie = IDivExpression(0, 0, me, TWO)
        testPrintOneExpression("5 * 10 \\ 2", ie)
    }

    // Integer division binds looser than * and /: 10 \ 4 * 2 == 10 \ (4 * 2)
    @Test
    fun testIDivAndMul() {
        val me = MulExpression(0, 0, IL_4, TWO)
        val ie = IDivExpression(0, 0, IL_10, me)
        testPrintOneExpression("10 \\ 4 * 2", ie)
    }

    // MOD binds looser than integer division: 10 MOD 4 \ 2 == 10 MOD (4 \ 2)
    @Test
    fun testModAndIDiv() {
        val ie = IDivExpression(0, 0, IL_4, TWO)
        val me = ModExpression(0, 0, IL_10, ie)
        testPrintOneExpression("10 MOD 4 \\ 2", me)
    }

    // MOD binds looser than *: 5 MOD 4 * 2 == 5 MOD (4 * 2)
    @Test
    fun testModAndMul() {
        val mul = MulExpression(0, 0, IL_4, TWO)
        val mod = ModExpression(0, 0, IL_5, mul)
        testPrintOneExpression("5 MOD 4 * 2", mod)
    }

    @Test
    fun testAddAndMulWithPar() {
        val ae = AddExpression(0, 0, IL_5, IL_10)
        val me = MulExpression(0, 0, ae, TWO)
        testPrintOneExpression("(5 + 10) * 2", me)
    }

    @Test
    fun testMulAndAddWithPar() {
        val ae = AddExpression(0, 0, IL_5, IL_10)
        val me = MulExpression(0, 0, TWO, ae)
        testPrintOneExpression("2 * (5 + 10)", me)
    }

    @Test
    fun testAddAndMulAndSubWithPar() {
        val ae = AddExpression(0, 0, IL_5, IL_10)
        val se = SubExpression(0, 0, ONE, TWO)
        val me = MulExpression(0, 0, ae, se)
        testPrintOneExpression("(5 + 10) * (1 - 2)", me)
    }

    @Test
    fun testExpAndSub() {
        val ee = PowExpression(0, 0, ONE, TWO)
        val se = SubExpression(0, 0, ee, IL_3)
        testPrintOneExpression("1 ^ 2 - 3", se)
    }

    @Test
    fun testExpWithNegativeExponent() {
        val ee = PowExpression(0, 0, ONE, IL_M3)
        testPrintOneExpression("1^-3", ee) // This is 1^(-3)
    }

    @Test
    fun testNegatedExponentiationExpression() {
        val ee = PowExpression(0, 0, IL_5, TWO)
        val ne = NegateExpression(0, 0, ee)
        testPrintOneExpression("-5^2", ne) // This is -(5^2)
    }

    @Test
    fun testNegatedExponentiationExpressionWithVariables() {
        val innerNe = NegateExpression(0, 0, IDE_I64_B)
        val ee = PowExpression(0, 0, IDE_I64_A, innerNe)
        val outerNe = NegateExpression(0, 0, ee)
        testPrintOneExpression("-a%^-b%", outerNe) // This is -(a%^(-b%))
    }

    @Test
    fun testOnePrintTwoStrings() {
        val expressions = listOf(SL_A, SL_B)
        val ps = PrintStatement(0, 0, expressions)
        val expectedStatements = listOf(ps)

        parseAndAssert("print \"A\"; \"B\"", expectedStatements)
    }

    @Test
    fun testTwoPrintsOneLine() {
        val ps0 = PrintStatement(0, 0, listOf(SL_A))
        val ps1 = PrintStatement(0, 0, listOf(SL_B))
        val expectedStatements = listOf(ps0, ps1)

        parseAndAssert("print \"A\" : print \"B\"", expectedStatements)
    }

    @Test
    fun testTwoPrintsTwoLines() {
        val ps0 = PrintStatement(0, 0, listOf(SL_A))
        val ps1 = PrintStatement(0, 0, listOf(SL_B))
        val expectedStatements = listOf(ps0, ps1)

        parseAndAssert("print \"A\"" + EOL + "print \"B\"", expectedStatements)
    }

    @Test
    fun testPrintAndGotoOneLine() {
        val ps = LabelledStatement("10", PrintStatement(0, 0, listOf(SL_A)))
        val gs = GotoStatement(0, 0, "10")
        val expectedStatements = listOf(ps, gs)

        parseAndAssert("10 print \"A\":goto 10", expectedStatements)
    }

    @Test
    fun testPrintAndGotoTwoLines() {
        val ps = LabelledStatement("10", PrintStatement(0, 0, listOf(SL_A)))
        val gs = LabelledStatement("20", GotoStatement(0, 0, "10"))
        val expectedStatements = listOf(ps, gs)

        parseAndAssert("10 print \"A\"" + EOL + "20 goto 10", expectedStatements)
    }

    @Test
    fun testMultiplePrintAndGotos() {
        val gs10 = LabelledStatement("10", GotoStatement(0, 0, "40"))
        val ps20 = LabelledStatement("20", PrintStatement(0, 0, listOf(SL_A)))
        val gs30 = LabelledStatement("30", GotoStatement(0, 0, "60"))
        val ps40 = LabelledStatement("40", PrintStatement(0, 0, listOf(SL_B)))
        val gs50 = LabelledStatement("50", GotoStatement(0, 0, "20"))
        val ps60 = LabelledStatement("60", PrintStatement(0, 0, listOf(SL_C)))
        val expectedStatements = listOf(gs10, ps20, gs30, ps40, gs50, ps60)

        parseAndAssert("10 goto 40" + EOL
                + "20 print \"A\"" + EOL
                + "30 goto 60" + EOL
                + "40 print \"B\"" + EOL
                + "50 goto 20" + EOL
                + "60 print \"C\"", expectedStatements)
    }

    @Test
    fun testAssignRelationalExpressionValue() {
        val ee = EqualExpression(0, 0, IL_5, IL_10)
        val assignStatement = AssignStatement(0, 0, INE_I64_B, ee)
        val expectedStatements = listOf(assignStatement)

        parseAndAssert("let b% = 5 = 10", expectedStatements)
    }

    @Test
    fun testEqual() = testPrintOneExpression("1 = 4", EqualExpression(0, 0, ONE, IL_4))

    @Test
    fun testNotEqual() = testPrintOneExpression("1 <> 4", NotEqualExpression(0, 0, ONE, IL_4))

    @Test
    fun testGreaterThan() = testPrintOneExpression("1 > 4", GreaterExpression(0, 0, ONE, IL_4))

    @Test
    fun testGreaterThanOrEqual() = testPrintOneExpression("1 >= 4", GreaterOrEqualExpression(0, 0, ONE, IL_4))

    @Test
    fun testLessThan() = testPrintOneExpression("1 < 4", LessExpression(0, 0, ONE, IL_4))

    @Test
    fun testLessThanOrEqual() = testPrintOneExpression("1 <= 4", LessOrEqualExpression(0, 0, ONE, IL_4))

    @Test
    fun testEqualStrings() = testPrintOneExpression("\"A\" = \"B\"", EqualExpression(0, 0, SL_A, SL_B))

    @Test
    fun testNotEqualStrings() = testPrintOneExpression("\"A\" <> \"C\"", NotEqualExpression(0, 0, SL_A, SL_C))

    @Test
    fun testAnd() {
        val e1 = EqualExpression(0, 0, ONE, ONE)
        val e2 = EqualExpression(0, 0, ONE, TWO)
        testPrintOneExpression("1 = 1 AND 1 = 2", AndExpression(0, 0, e1, e2))
    }

    @Test
    fun testOr() {
        val e1 = EqualExpression(0, 0, ONE, ONE)
        val e2 = EqualExpression(0, 0, ONE, TWO)
        testPrintOneExpression("1 = 1 OR 1 = 2", OrExpression(0, 0, e1, e2))
    }

    @Test
    fun testXor() {
        val e1 = EqualExpression(0, 0, ONE, ONE)
        val e2 = EqualExpression(0, 0, ONE, TWO)
        testPrintOneExpression("1 = 1 XOR 1 = 2", XorExpression(0, 0, e1, e2))
    }

    @Test
    fun testNot() {
        val e1 = EqualExpression(0, 0, ONE, ONE)
        testPrintOneExpression("NOT 1 = 1", NotExpression(0, 0, e1))
    }

    @Test
    fun testOrXor() {
        val e1 = EqualExpression(0, 0, ONE, ONE)
        val e2 = EqualExpression(0, 0, ONE, TWO)
        val e3 = NotEqualExpression(0, 0, ONE, IL_3)
        testPrintOneExpression("1 = 1 OR 1 = 2 XOR 1 <> 3", XorExpression(0, 0, OrExpression(0, 0, e1, e2), e3))
    }

    @Test
    fun testOrAnd() {
        val e1 = EqualExpression(0, 0, SL_A, SL_B)
        val e2 = EqualExpression(0, 0, ONE, TWO)
        val e3 = NotEqualExpression(0, 0, ONE, IL_3)
        testPrintOneExpression("\"A\" = \"B\" OR 1 = 2 AND 1 <> 3", OrExpression(0, 0, e1, AndExpression(0, 0, e2, e3)))
    }

    @Test
    fun testNotAnd() {
        val e1 = EqualExpression(0, 0, ONE, TWO)
        val e2 = NotEqualExpression(0, 0, ONE, IL_3)
        testPrintOneExpression("NOT 1 = 2 AND 1 <> 3", AndExpression(0, 0, NotExpression(0, 0, e1), e2))
    }

    // OR binds tighter than XOR: 1 XOR 2 OR 3 == 1 XOR (2 OR 3)
    @Test
    fun testXorAndOr() {
        val or = OrExpression(0, 0, TWO, IL_3)
        testPrintOneExpression("1 XOR 2 OR 3", XorExpression(0, 0, ONE, or))
    }

    // XOR binds tighter than EQV: 1 EQV 2 XOR 3 == 1 EQV (2 XOR 3)
    @Test
    fun testEqvAndXor() {
        val xor = XorExpression(0, 0, TWO, IL_3)
        testPrintOneExpression("1 EQV 2 XOR 3", EqvExpression(0, 0, ONE, xor))
    }

    // EQV binds tighter than IMP: 1 IMP 2 EQV 3 == 1 IMP (2 EQV 3)
    @Test
    fun testImpAndEqv() {
        val eqv = EqvExpression(0, 0, TWO, IL_3)
        testPrintOneExpression("1 IMP 2 EQV 3", ImpExpression(0, 0, ONE, eqv))
    }

    // Full logical cascade: 1 IMP 2 OR 3 AND 4 == 1 IMP (2 OR (3 AND 4))
    @Test
    fun testImpOrAnd() {
        val and = AndExpression(0, 0, IL_3, IL_4)
        val or = OrExpression(0, 0, TWO, and)
        testPrintOneExpression("1 IMP 2 OR 3 AND 4", ImpExpression(0, 0, ONE, or))
    }

    // Relational operators are left-associative and chain: 1 = 2 = 3 == (1 = 2) = 3
    @Test
    fun testChainedEqual() {
        val inner = EqualExpression(0, 0, ONE, TWO)
        testPrintOneExpression("1 = 2 = 3", EqualExpression(0, 0, inner, IL_3))
    }

    // Mixed chained comparison: 5 < 4 = 1 == (5 < 4) = 1
    @Test
    fun testChainedLessAndEqual() {
        val inner = LessExpression(0, 0, IL_5, IL_4)
        testPrintOneExpression("5 < 4 = 1", EqualExpression(0, 0, inner, ONE))
    }

    @Test
    fun testAndNot() {
        val e1 = EqualExpression(0, 0, ONE, TWO)
        val e2 = NotEqualExpression(0, 0, ONE, IL_3)
        testPrintOneExpression("1 = 2 AND NOT 1 <> 3", AndExpression(0, 0, e1, NotExpression(0, 0, e2)))
    }

    @Test
    fun testOrOr() {
        val e1 = EqualExpression(0, 0, ONE, TWO)
        val e2 = EqualExpression(0, 0, ONE, IL_3)
        val e3 = EqualExpression(0, 0, ONE, ONE)
        testPrintOneExpression("1 = 2 OR 1 = 3 OR 1 = 1", OrExpression(0, 0, OrExpression(0, 0, e1, e2), e3))
    }

    @Test
    fun testOrAndWithPar() {
        val e1 = EqualExpression(0, 0, ONE, ONE)
        val e2 = EqualExpression(0, 0, ONE, TWO)
        val e3 = NotEqualExpression(0, 0, ONE, IL_3)
        testPrintOneExpression("(1 = 1 OR 1 = 2) AND 1 <> 3", AndExpression(0, 0, OrExpression(0, 0, e1, e2), e3))
    }

    @Test
    fun testMultipleOrAndAnd() {
        val le = LessExpression(0, 0, IDE_I64_B, ONE)
        val ge = GreaterExpression(0, 0, IDE_I64_B, IL_4)
        val oe1 = OrExpression(0, 0, le, ge)
        val ae1 = AndExpression(0, 0, M_ONE, oe1)
        val ee = EqualExpression(0, 0, TWO, TWO)
        val ae2 = AndExpression(0, 0, ee, ZERO)
        val oe2 = OrExpression(0, 0, ae1, ae2)
        testPrintOneExpression("-1 AND (b% < 1 OR b% > 4) OR (2 = 2 AND 0)", oe2)
    }

    @Test
    fun testMultipleAnd() {
        val le = LessExpression(0, 0, IDE_I64_A, ONE)
        val ge = GreaterExpression(0, 0, IDE_I64_A, IL_4)
        val ae1 = AndExpression(0, 0, M_ONE, le)
        val ae2 = AndExpression(0, 0, ae1, ge)
        val ae3 = AndExpression(0, 0, ae2, ZERO)
        testPrintOneExpression("-1 AND a% < 1 AND a% > 4 AND 0", ae3)
    }

    @Test
    fun testMultipleOr() {
        val le = LessExpression(0, 0, IDE_I64_B, ONE)
        val ge = GreaterExpression(0, 0, IDE_I64_B, IL_4)
        val oe1 = OrExpression(0, 0, M_ONE, le)
        val oe2 = OrExpression(0, 0, oe1, ge)
        val oe3 = OrExpression(0, 0, oe2, ZERO)
        testPrintOneExpression("-1 OR b% < 1 OR b% > 4 OR 0", oe3)
    }

    @Test
    fun testMixedExpressions() {
        val ae1 = AddExpression(0, 0, IDE_I64_B, ONE)
        val ae2 = AddExpression(0, 0, IDE_I64_B, TWO)
        val ge = GreaterExpression(0, 0, ae1, ae2)
        val se = SubExpression(0, 0, IL_5, FL_1_2)
        val nee = NotEqualExpression(0, 0, se, ONE)
        val ande = AndExpression(0, 0, ge, nee)
        testPrintOneExpression("b% + 1 > b% + 2 and 5 - 1.2 <> 1", ande)
    }

    @Test
    fun testNoStatementAfterColon() {
        assertThrows<IllegalStateException> { parse("10 print :") }
    }

    @Test
    fun testNoTermAfterPlus() {
        assertThrows<IllegalStateException> { parse("10 print 5 +") }
    }

    @Test
    fun testNoFactorAfterMul() {
        assertThrows<IllegalStateException> { parse("10 print 5 *") }
    }

    @Test
    fun testNoExpressionInAssignment() {
        assertThrows<IllegalStateException> { parse("10 cool =") }
    }

    @Test
    fun testNoEqualsInAssignment() {
        assertThrows<IllegalStateException> { parse("10 let a 5") }
    }

    @Test
    fun testNoExpressionAfterOr() {
        assertThrows<IllegalStateException> { parse("10 print 7 or") }
    }

    @Test
    fun testNoExpressionAfterAnd() {
        assertThrows<IllegalStateException> { parse("10 PRINT 8 AND") }
    }

    @Test
    fun testNoExpressionBeforeAnd() {
        assertThrows<IllegalStateException> { parse("10 PRINT AND 15") }
    }

    @Test
    fun testNoExpressionBetweenAnds() {
        assertThrows<IllegalStateException> { parse("10 PRINT 7 AND AND 8") }
    }

    @Test
    fun testNoRelationalOperator() {
        assertThrows<IllegalStateException> { parse("10 print 5 6") }
    }

    @Test
    fun testNoLetterList() {
        assertThrows<IllegalStateException> { parse("defdbl") }
    }

    @Test
    fun testInvalidLetters() {
        assertThrows<IllegalStateException> { parse("defdbl 1-2") }
    }
}
