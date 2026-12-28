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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.basic.BasicTests.Companion.IDENT_I64_A
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_3
import se.dykstrom.jcc.basic.BasicTests.Companion.assertLines
import se.dykstrom.jcc.basic.BasicTests.Companion.assertMessageContains
import se.dykstrom.jcc.basic.BasicTests.Companion.assertNoMessageContains
import se.dykstrom.jcc.basic.ast.statement.DefIntStatement
import se.dykstrom.jcc.basic.ast.statement.PrintStatement
import se.dykstrom.jcc.common.ast.AddExpression
import se.dykstrom.jcc.common.ast.AndExpression
import se.dykstrom.jcc.common.ast.AssignStatement
import se.dykstrom.jcc.common.ast.EqualExpression
import se.dykstrom.jcc.common.ast.FunctionDefinitionStatement
import se.dykstrom.jcc.common.ast.IdentifierDerefExpression
import se.dykstrom.jcc.common.ast.IdentifierNameExpression
import se.dykstrom.jcc.common.ast.IntegerLiteral.ONE
import se.dykstrom.jcc.common.ast.IntegerLiteral.ZERO
import se.dykstrom.jcc.common.ast.NotEqualExpression
import se.dykstrom.jcc.common.ast.StringLiteral
import se.dykstrom.jcc.common.ast.OrExpression
import se.dykstrom.jcc.common.error.CompilationError
import se.dykstrom.jcc.common.types.F32
import se.dykstrom.jcc.common.types.Fun
import se.dykstrom.jcc.common.types.I32
import se.dykstrom.jcc.common.types.Identifier
import se.dykstrom.jcc.common.types.Str

/**
 * Tests the mistakes `Basic.g4` accepts only so that [BasicSyntaxVisitor] can name them. The
 * grammar has to parse them: rejecting a mistake on a block header line costs the whole block,
 * because the parser gives up on the rule and orphans every terminator inside it.
 *
 * @author Johan Dykstrom
 */
class BasicSyntaxVisitorErrorTests : AbstractBasicSyntaxVisitorTests() {

    // ELSE IF written as two words:

    @Test
    fun shouldReportElseIfWrittenAsTwoWords() {
        val errors = parseCollectingErrors(
            """
                IF a THEN
                    PRINT 1
                ELSE IF b THEN
                    PRINT 2
                ELSEIF c THEN
                    PRINT 3
                ELSE
                    PRINT 4
                END IF
            """.trimIndent()
        )
        assertLines(errors, 3)
        assertMessageContains(errors, "'ELSE IF' is not 'ELSEIF'")
    }

    @Test
    fun shouldPointElseIfErrorAtTheElse() {
        // The ELSE is what has to change, so that is where the caret belongs
        val errors = parseCollectingErrors("IF a THEN\n    PRINT 1\n    ELSE IF b THEN\n    PRINT 2\nEND IF\n")
        assertLines(errors, 3)
        assertEquals(4, errors[0].column())
    }

    @Test
    fun shouldPointElseIfErrorAtTheElseAfterALineNumber() {
        val errors = parseCollectingErrors("10 IF a THEN\n20 PRINT 1\n30 ELSE IF b THEN\n40 PRINT 2\n50 END IF\n")
        assertLines(errors, 3)
        assertEquals(3, errors[0].column())
    }

    @Test
    fun shouldReportEveryElseIfWrittenAsTwoWords() {
        // visitIfThenBlock walks the ELSEIF blocks in reverse, so these reach the listener
        // bottom-up. CompilationMessage.compareTo is what puts them back in reading order, which
        // is the order they are printed in
        val errors = parseCollectingErrors("IF a THEN\nPRINT 1\nELSE IF b THEN\nPRINT 2\nELSE IF c THEN\nPRINT 3\nEND IF\n")
        assertLines(errors.sorted(), 3, 5)
    }

    @Test
    fun shouldNotReportElseIfWrittenAsOneWord() {
        // parse itself asserts that the visitor reported nothing
        parse("IF a THEN\nPRINT 1\nELSEIF b THEN\nPRINT 2\nEND IF\n")
    }

    @Test
    fun shouldNotReportSingleLineIfWithElseIf() {
        // Valid QuickBASIC: an ELSE holding a single-line IF, not the two-word ELSEIF mistake
        parse("IF a THEN PRINT 1 ELSE IF b THEN PRINT 2\n")
    }

    @Test
    fun shouldNotReportNestedIfOnItsOwnLineInsideElse() {
        parse("IF a THEN\nPRINT 1\nELSE\nIF b THEN\nPRINT 2\nEND IF\nEND IF\n")
    }

    // Unsupported QuickBASIC statements:

    @Test
    fun shouldReportDoLoop() {
        val errors = parseCollectingErrors("i% = 0\nDO\nPRINT i%\nLOOP WHILE i% < 3\n")
        assertLines(errors, 2)
        assertMessageContains(errors, "'DO ... LOOP' is not supported by JCC; use 'WHILE ... WEND'")
    }

    @Test
    fun shouldReportSelectCase() {
        // Every CASE belongs to the block SELECT opened, and so does END SELECT
        val errors = parseCollectingErrors("SELECT CASE a%\nCASE 1\nPRINT 1\nCASE ELSE\nPRINT 2\nEND SELECT\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'SELECT CASE' is not supported by JCC; use 'IF ... ELSEIF ... END IF'")
    }

    @Test
    fun shouldReportSub() {
        val errors = parseCollectingErrors("SUB greet\nPRINT \"hi\"\nEND SUB\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'SUB' is not supported by JCC; use 'GOSUB ... RETURN'")
    }

    @Test
    fun shouldReportFunction() {
        val errors = parseCollectingErrors("FUNCTION twice(x)\ntwice = 2 * x\nEND FUNCTION\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'FUNCTION' is not supported by JCC; use 'DEF FN' to define a function")
    }

    @Test
    fun shouldReportType() {
        // The member declarations a TYPE block holds are not statements, and are not parsed;
        // the block header is what carries the message
        val errors = parseCollectingErrors("TYPE person\nEND TYPE\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'TYPE' is not supported by JCC")
    }

    @Test
    fun shouldReportExitOutsideItsBlock() {
        mapOf(
            "EXIT DO\n" to "'DO ... LOOP' is not supported by JCC",
            "EXIT SUB\n" to "'SUB' is not supported by JCC",
            "EXIT FUNCTION\n" to "'FUNCTION' is not supported by JCC",
        ).forEach { (text, message) ->
            val errors = parseCollectingErrors(text)
            assertLines(errors, 1)
            assertMessageContains(errors, message)
        }
    }

    @Test
    fun shouldNotReportExitInsideAReportedBlock() {
        listOf("DO\nEXIT DO\nLOOP\n", "SUB s\nEXIT SUB\nEND SUB\n", "FUNCTION f\nEXIT FUNCTION\nEND FUNCTION\n").forEach { text ->
            val errors = parseCollectingErrors(text)
            assertLines(errors, 1)
        }
    }

    @Test
    fun shouldReportExitWithoutFor() {
        listOf("EXIT\n", "EXIT DEF\n", "EXIT x\n", "EXIT 1 + 2\n").forEach { text ->
            val errors = parseCollectingErrors(text)
            assertEquals(1, errors.size, "$text: ${errors.map { it.msg() }}")
            assertMessageContains(errors, "expected FOR after EXIT")
            assertEquals(0, errors[0].column())
        }
    }

    @Test
    fun shouldReportExitWithoutForBetweenStatements() {
        val errors = parseCollectingErrors("PRINT 1: EXIT: PRINT 2\n")
        assertLines(errors, 1)
        assertEquals(9, errors[0].column())
    }

    @Test
    fun shouldReportPlainInput() {
        val errors = parseCollectingErrors("INPUT n%\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'INPUT' is not supported by JCC; use 'LINE INPUT'")
    }

    @Test
    fun shouldReportPrintUsing() {
        val errors = parseCollectingErrors("PRINT USING \"###\"; 42\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'PRINT USING' is not supported by JCC")
    }

    @Test
    fun shouldReportFileStatements() {
        val errors = parseCollectingErrors("OPEN \"f.txt\" FOR INPUT AS #1\nCLOSE #1\n")
        assertLines(errors, 1, 2)
        assertMessageContains(errors, "'OPEN' and 'CLOSE' are not supported by JCC; file I/O is not available")
    }

    @Test
    fun shouldReportScreenStatements() {
        val errors = parseCollectingErrors("LOCATE 1, 1\nCOLOR 7\n")
        assertLines(errors, 1, 2)
        assertMessageContains(errors, "'LOCATE' and 'COLOR' are not supported by JCC")
    }

    @Test
    fun shouldReportRedim() {
        val errors = parseCollectingErrors("REDIM a(20) AS INTEGER\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'REDIM' and 'ERASE' are not supported by JCC; arrays are static, use 'DIM'")
    }

    @Test
    fun shouldReportData() {
        val errors = parseCollectingErrors("DATA 1, 2, 3\nREAD a%\n")
        assertLines(errors, 1, 2)
        assertMessageContains(errors, "'DATA' and 'READ' are not supported by JCC; assign the values in code")
    }

    @Test
    fun shouldReportUnsupportedStatementAfterColon() {
        // The tail of an unsupported statement stops at COLON, so what follows it is still parsed
        val errors = parseCollectingErrors("PRINT 1 : LOCATE 1, 1 : PRINT 2\n")
        assertLines(errors, 1)
        assertEquals(10, errors[0].column())
    }

    @Test
    fun shouldReportEveryUnsupportedStatementInOneCompile() {
        // The parse succeeds, so one unsupported statement does not hide the next
        val errors = parseCollectingErrors("INPUT n%\nSELECT CASE n%\nEND SELECT\nLOCATE 1, 1\n")
        assertLines(errors, 1, 2, 4)
    }

    @Test
    fun shouldReportUnsupportedStatementInsideBlock() {
        val errors = parseCollectingErrors("IF a THEN\nDO\nLOOP\nEND IF\n")
        assertLines(errors, 2)
    }

    // Reserved words used as variable names:

    @Test
    fun shouldReportReservedWordAsAssignmentTarget() {
        val errors = parseCollectingErrors("print = 5\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'print' is a reserved word and cannot be used as a variable name")
    }

    @Test
    fun shouldReportForLoopKeywordsAsReservedWords() {
        for (word in listOf("for", "to", "step", "next")) {
            val errors = parseCollectingErrors("$word = 5\n")
            assertLines(errors, 1)
            assertMessageContains(errors, "'$word' is a reserved word and cannot be used as a variable name")
        }
    }

    @Test
    fun shouldReportDefTypeKeywordsAsReservedWords() {
        for (word in listOf("defdbl", "defint", "deflng", "defsng", "defstr")) {
            val errors = parseCollectingErrors("$word = 5\n")
            assertLines(errors, 1)
            assertMessageContains(errors, "'$word' is a reserved word and cannot be used as a variable name")
        }
    }

    @Test
    fun shouldReportExitAsReservedWord() {
        listOf("exit = 5\n", "DIM exit AS INTEGER\n", "FOR exit = 1 TO 2: NEXT\n").forEach { text ->
            val errors = parseCollectingErrors(text)
            assertEquals(1, errors.size, "$text: ${errors.map { it.msg() }}")
            assertMessageContains(errors, "'exit' is a reserved word and cannot be used as a variable name")
        }
    }

    @Test
    fun shouldReportReservedWordInDim() {
        val errors = parseCollectingErrors("DIM goto AS INTEGER\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'goto' is a reserved word and cannot be used as a variable name")
    }

    @Test
    fun shouldPointReservedWordErrorAtTheWord() {
        val errors = parseCollectingErrors("DIM goto AS INTEGER\n")
        assertEquals(4, errors[0].column())
    }

    // Names that start with FN used as variable names (issue #114):

    @Test
    fun shouldReportFnNameWhereVariableIsNamed() {
        listOf(
            "fnx = 5\n",
            "fnx(3) = 7\n",
            "DIM fnx\n",
            "DIM fnx(10)\n",
            "DIM fnx AS INTEGER\n",
            "FOR fnx = 1 TO 2: NEXT\n",
            "SWAP fnx, y\n",
            "SWAP y, fnx\n",
            "LINE INPUT fnx\n",
            "CONST fnx = 5\n",
            "DEF FNa(fnx) = 1\n",
        ).forEach { text ->
            val errors = parseCollectingErrors(text)
            assertEquals(1, errors.size, "$text: ${errors.map { it.msg() }}")
            assertMessageContains(errors, "'fnx' starts with FN and cannot be used as a variable name")
        }
    }

    @Test
    fun shouldReportFnNameInAnyCase() {
        listOf("FNX", "Fnx", "fNx").forEach { name ->
            val errors = parseCollectingErrors("$name = 5\n")
            assertEquals(1, errors.size, "$name: ${errors.map { it.msg() }}")
            assertMessageContains(errors, "'$name' starts with FN and cannot be used as a variable name")
        }
    }

    @Test
    fun shouldReportFnNameWithTypeSpecifier() {
        val errors = parseCollectingErrors("LINE INPUT fnx$\n")
        assertMessageContains(errors, "'fnx$' starts with FN and cannot be used as a variable name")
    }

    @Test
    fun shouldPointFnNameErrorAtTheName() {
        listOf("DIM a, fnx AS INTEGER\n" to 7, "SWAP y, fnx\n" to 8, "DEF FNa(b, fnx) = 1\n" to 11).forEach { (text, column) ->
            val errors = parseCollectingErrors(text)
            assertEquals(column, errors[0].column(), text)
        }
    }

    @Test
    fun shouldNotReportFnNameInDefFn() {
        val errors = parseCollectingErrors("DEF FNx(a) = a\n")
        assertTrue(errors.isEmpty(), errors.map { it.msg() }.toString())
    }

    @Test
    fun shouldReportReservedWordAfterLet() {
        val errors = parseCollectingErrors("LET while = 5\n")
        assertMessageContains(errors, "'while' is a reserved word and cannot be used as a variable name")
    }

    @Test
    fun shouldReportEveryReservedWordInOneCompile() {
        // The parse succeeds, so one reserved word does not hide the next
        val errors = parseCollectingErrors("print = 1\nif = 2\nand = 3\n")
        assertLines(errors, 1, 2, 3)
    }

    @Test
    fun shouldReportOperatorKeywordAsVariableName() {
        val errors = parseCollectingErrors("mod = 5\n")
        assertMessageContains(errors, "'mod' is a reserved word and cannot be used as a variable name")
    }

    // The keywords above are soft keywords, so they are still identifiers everywhere else:

    @Test
    fun shouldParseSoftKeywordAsVariableName() {
        val assignStatement = AssignStatement(0, 0, IdentifierNameExpression(0, 0, Identifier("data", F32.INSTANCE)), IL_3)
        parseAndAssert("data = 3", assignStatement)
    }

    @Test
    fun shouldParseSoftKeywordAsLabel() {
        val errors = parseCollectingErrors("select: GOTO select\n")
        assertEquals(emptyList<Any>(), errors)
    }

    @Test
    fun shouldParseSoftKeywordInExpression() {
        val assignStatement = AssignStatement(0, 0, IdentifierNameExpression(0, 0, Identifier("case", F32.INSTANCE)),
            AddExpression(0, 0, IdentifierDerefExpression(0, 0, Identifier("loop", F32.INSTANCE)), ONE))
        parseAndAssert("case = loop + 1", assignStatement)
    }

    // AS, BASE, INPUT and LINE are reserved, as in QuickBASIC, but only mean something in one place:

    @Test
    fun shouldReportContextualKeywordAsAssignmentTarget() {
        listOf("as", "base", "input", "line").forEach { word ->
            val errors = parseCollectingErrors("$word = 3\n")
            assertMessageContains(errors, "'$word' is a reserved word and cannot be used as a variable name")
        }
    }

    @Test
    fun shouldReportLsetMidAndRsetAsVariables() {
        listOf("lset", "mid$", "rset").forEach { word ->
            listOf("$word = 3\n", "DIM $word AS INTEGER\n", "FOR $word = 1 TO 2 : NEXT\n").forEach { text ->
                val errors = parseCollectingErrors(text)
                assertMessageContains(errors, "'$word' is a reserved word and cannot be used as a variable name")
            }
        }
    }

    @Test
    fun shouldStillParseTheStatementsThoseKeywordsBelongTo() {
        assertEquals(emptyList<Any>(), parseCollectingErrors("LINE INPUT \"Name: \"; n$\n"))
        assertEquals(emptyList<Any>(), parseCollectingErrors("OPTION BASE 1\n"))
        assertEquals(emptyList<Any>(), parseCollectingErrors("DIM a AS INTEGER\n"))
    }

    // The C-style operators ==, !=, && and ||:

    @Test
    fun shouldReportEqEqAsEquality() {
        val errors = parseCollectingErrors("IF a% == 1 THEN PRINT \"yes\"\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "BASIC uses '=' for equality, not '==': write 'a% = 1'")
    }

    @Test
    fun shouldReportBangEqAsInequality() {
        val errors = parseCollectingErrors("IF a% != 1 THEN PRINT \"yes\"\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "BASIC uses '<>' for inequality, not '!=': write 'a% <> 1'")
    }

    @Test
    fun shouldPointCStyleOperatorErrorAtTheOperator() {
        // The operator is what has to change, so that is where the caret belongs
        val errors = parseCollectingErrors("IF a% == 1 THEN PRINT \"yes\"\n")
        assertEquals(6, errors[0].column())
    }

    @Test
    fun shouldSuggestRewriteInTheUsersOwnText() {
        val errors = parseCollectingErrors("IF foo(x) + 1 == bar THEN PRINT 1\n")
        assertMessageContains(errors, "write 'foo(x) + 1 = bar'")
    }

    @Test
    fun shouldReadGluedBangEqAsSuffixAndEquality() {
        // QuickBASIC reads a!=1 as the single-precision suffix followed by '='
        val expression = EqualExpression(0, 0, IdentifierDerefExpression(0, 0, Identifier("a!", F32.INSTANCE)), ONE)
        val program = parseIgnoringErrors("PRINT a!=1")
        assertEquals(listOf(PrintStatement(0, 0, listOf(expression))), program.statements)
        assertEquals(emptyList<CompilationError>(), parseCollectingErrors("IF a!=1 THEN PRINT \"yes\"\n"))
    }

    @Test
    fun shouldReportSpacedBangEqAsInequality() {
        // A space rules the suffix out, since a suffix binds to its name
        val errors = parseCollectingErrors("IF a !=1 THEN PRINT \"yes\"\n")
        assertLines(errors, 1)
        assertEquals("BASIC uses '<>' for inequality, not '!=': write 'a <>1'", errors[0].msg())
    }

    @Test
    fun shouldReportBangEqAfterParenthesisAsInequality() {
        // Only a name takes a suffix, so '!=' glued to anything else is the C-style operator
        val errors = parseCollectingErrors("IF (a)!=1 THEN PRINT \"yes\"\n")
        assertLines(errors, 1)
        assertEquals("BASIC uses '<>' for inequality, not '!=': write '(a)<>1'", errors[0].msg())
    }

    @Test
    fun shouldOmitRewriteWhenExpressionSpansLines() {
        val errors = parseCollectingErrors("IF a% _\n== 1 THEN PRINT \"yes\"\n")
        assertLines(errors, 2)
        assertEquals("BASIC uses '=' for equality, not '=='", errors[0].msg())
    }

    @Test
    fun shouldReportAmpAmpAsAnd() {
        val errors = parseCollectingErrors("IF a && b THEN PRINT 1\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "BASIC uses 'AND', not '&&': write 'a AND b'")
    }

    @Test
    fun shouldReportGluedAmpAmpAsAnd() {
        // '&' is a token of its own, so '&&' still wins over the long suffix after a name
        val errors = parseCollectingErrors("IF a&&b THEN PRINT 1\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "BASIC uses 'AND', not '&&'")
    }

    @Test
    fun shouldReportPipePipeAsOr() {
        val errors = parseCollectingErrors("IF a || b THEN PRINT 1\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "BASIC uses 'OR', not '||': write 'a OR b'")
    }

    @Test
    fun shouldGiveAmpAmpTheSamePrecedenceAsAnd() {
        // && binds tighter than ||, as AND does than OR, so the AST is the one C would build too
        val expression = OrExpression(0, 0,
            IdentifierDerefExpression(0, 0, Identifier("a", F32.INSTANCE)),
            AndExpression(0, 0,
                IdentifierDerefExpression(0, 0, Identifier("b", F32.INSTANCE)),
                IdentifierDerefExpression(0, 0, Identifier("c", F32.INSTANCE))))
        val program = parseIgnoringErrors("PRINT a || b && c")
        assertEquals(listOf(PrintStatement(0, 0, listOf(expression))), program.statements)
    }

    @Test
    fun shouldReportEveryCStyleOperatorInOneCompile() {
        // The parse succeeds, so one wrong operator does not hide the next
        val errors = parseCollectingErrors(
            "IF a == 1 THEN PRINT 1\nIF b != 2 THEN PRINT 2\nIF c && d THEN PRINT 3\nIF e || f THEN PRINT 4\n"
        )
        assertLines(errors, 1, 2, 3, 4)
    }

    @Test
    fun shouldReportBothOperatorsOfOneExpression() {
        val errors = parseCollectingErrors("IF a == 1 && b == 2 THEN PRINT 1\n")
        assertLines(errors, 1, 1, 1)
    }

    @Test
    fun shouldParseIntendedExpressionAfterReporting() {
        // The expression the programmer meant is returned, so analysis carries on
        val expression = EqualExpression(0, 0, IdentifierDerefExpression(0, 0, Identifier("a", F32.INSTANCE)), ONE)
        val program = parseIgnoringErrors("PRINT a == 1")
        assertEquals(listOf(PrintStatement(0, 0, listOf(expression))), program.statements)
    }

    @Test
    fun shouldParseIntendedNotEqualExpressionAfterReporting() {
        val expression = NotEqualExpression(0, 0, IdentifierDerefExpression(0, 0, Identifier("a", F32.INSTANCE)), ONE)
        val program = parseIgnoringErrors("PRINT a != 1")
        assertEquals(listOf(PrintStatement(0, 0, listOf(expression))), program.statements)
    }

    // DEFDBL, DEFINT and DEFSTR letter intervals:

    @Test
    fun shouldReportLetterIntervalOfMoreThanOneLetter() {
        val errors = parseCollectingErrors("defdbl abc\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'abc' is not a single letter; defdbl takes single letters and letter ranges: write 'defdbl a-n'")
    }

    @Test
    fun shouldReportEachEndOfALetterInterval() {
        val errors = parseCollectingErrors("DEFINT abc-de\n")
        assertLines(errors, 1, 1)
        assertMessageContains(errors, "'abc' is not a single letter")
        assertMessageContains(errors, "'de' is not a single letter")
    }

    @Test
    fun shouldReportTypeSuffixAsLetter() {
        val errors = parseCollectingErrors("DEFINT a%\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'a%' is not a single letter")
    }

    @Test
    fun shouldPointLetterErrorAtTheLetter() {
        val errors = parseCollectingErrors("DEFSTR a, bc\n")
        assertEquals(10, errors[0].column())
    }

    @Test
    fun shouldReportEveryBadLetterInOneCompile() {
        // A reported interval contributes no letters, so the statement carries on to the next
        val errors = parseCollectingErrors("DEFINT ab, cd\n")
        assertLines(errors, 1, 1)
    }

    @Test
    fun shouldDefineTheGoodLettersAfterReporting() {
        val program = parseIgnoringErrors("DEFINT ab, c\n")
        assertEquals(listOf(DefIntStatement(0, 0, setOf('c'))), program.statements)
    }

    @Test
    fun shouldReportReversedLetterRange() {
        // QuickBASIC requires the range to run in alphabetical order
        val errors = parseCollectingErrors("DEFINT n-a\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "'n-a' is a reversed letter range; DEFINT takes ranges in alphabetical order: write 'DEFINT a-n'")
    }

    @Test
    fun shouldAcceptRangeOfOneLetter() {
        val program = parseIgnoringErrors("DEFINT a-a\n")
        assertEquals(listOf(DefIntStatement(0, 0, setOf('a'))), program.statements)
    }

    // Function names without the FN prefix:

    @Test
    fun shouldReportFunctionNameWithoutFnPrefix() {
        val errors = parseCollectingErrors("DEF foo(x) = x + 1\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "user-defined function names must start with 'FN': write 'DEF FNfoo'")
    }

    @Test
    fun shouldPointFunctionNameErrorAtTheName() {
        val errors = parseCollectingErrors("DEF foo(x) = x + 1\n")
        assertEquals(4, errors[0].column())
    }

    @Test
    fun shouldDefineFunctionUnderFnNameAfterReporting() {
        // The function is defined under the name the message asks for, so the body is analysed
        val ident = Identifier("FNfoo", Fun.from(listOf(), F32.INSTANCE))
        val program = parseIgnoringErrors("DEF foo() = 1\n")
        assertEquals(listOf(FunctionDefinitionStatement(0, 0, ident, listOf(), ONE)), program.statements)
    }

    @Test
    fun shouldAcceptFnPrefixInAnyCase() {
        assertEquals(emptyList<CompilationError>(), parseCollectingErrors("DEF fnfoo() = 1\n"))
        assertEquals(emptyList<CompilationError>(), parseCollectingErrors("DEF Fnfoo() = 1\n"))
    }

    @Test
    fun shouldReportEveryFunctionNameInOneCompile() {
        val errors = parseCollectingErrors("DEF foo() = 1\nDEF bar() = 2\n")
        assertLines(errors, 1, 2)
    }

    // Type suffixes:

    @Test
    fun shouldReportNameWithTwoTypeSuffixes() {
        val errors = parseCollectingErrors("a%! = 1\n")
        assertLines(errors, 1)
        assertEquals("'a%!' has two type suffixes; a name takes at most one of '%', '&', '!', '#' and '$'", errors[0].msg())
    }

    @Test
    fun shouldPointTwoSuffixesErrorAtTheSecondSuffix() {
        val errors = parseCollectingErrors("PRINT a!&\n")
        assertEquals(8, errors[0].column())
    }

    @Test
    fun shouldCarryOnWithTypeOfLastSuffix() {
        val ine = IdentifierNameExpression(0, 0, Identifier("a$&", I32.INSTANCE))
        val program = parseIgnoringErrors("a$& = 1")
        assertEquals(listOf(AssignStatement(0, 0, ine, ONE)), program.statements)
    }

    @Test
    fun shouldReportTwoSuffixesOnConstNameAndLabel() {
        val errors = parseCollectingErrors("CONST c#& = 1\nGOTO done%!\ndone%!:\nPRINT 1\n")
        assertLines(errors, 1, 2, 3)
        assertMessageContains(errors, "has two type suffixes")
    }

    @Test
    fun shouldNotTakeAmpAmpOrRadixLiteralAsASuffix() {
        assertNoMessageContains(parseCollectingErrors("IF a && b THEN PRINT 1\n"), "type suffix")
        assertEquals(emptyList<CompilationError>(), parseCollectingErrors("PRINT a, &HFF\n"))
    }

    // Names with an underscore:

    @Test
    fun shouldReportNameWithUnderscore() {
        val errors = parseCollectingErrors("const BACK_RANK = \"rnbqkbnr\"\n")
        assertLines(errors, 1)
        assertEquals(6, errors[0].column())
        assertEquals(
            "'BACK_RANK' is not a valid name: QuickBASIC names cannot contain '_'; write 'BACKRANK'",
            errors[0].msg()
        )
    }

    @Test
    fun shouldReportNameWithUnderscoreOnlyOnce() {
        val errors = parseCollectingErrors("my_var = 1\nprint my_var\n")
        assertLines(errors, 1)
        assertEquals(0, errors[0].column())
        assertMessageContains(errors, "'my_var' is not a valid name")
    }

    @Test
    fun shouldReportLabelWithUnderscoreOnlyOnce() {
        // The 'do' of 'do_it' is a keyword, but the longer name wins the match
        val errors = parseCollectingErrors("gosub do_it\nend\ndo_it:\nprint 1\nreturn\n")
        assertLines(errors, 1)
        assertEquals(6, errors[0].column())
        assertMessageContains(errors, "write 'doit'")
    }

    @Test
    fun shouldReportNameWithUnderscoreAndTypeSuffix() {
        val errors = parseCollectingErrors("dim x_y% as integer\n")
        assertLines(errors, 1)
        assertEquals(4, errors[0].column())
        assertMessageContains(errors, "'x_y%' is not a valid name: QuickBASIC names cannot contain '_'; write 'xy%'")
    }

    @Test
    fun shouldReportEveryNameWithUnderscore() {
        val errors = parseCollectingErrors("a_b = print_it\nfor i_1 = 1 to 2\nnext i_1\n")
        assertLines(errors, 1, 1, 2)
    }

    @Test
    fun shouldNotReportContinuationDirectlyAfterName() {
        assertEquals(parse("x = price + 1").statements, parse("x = price_\n+ 1").statements)
    }

    // Radix literals:

    @Test
    fun shouldAcceptRadixLiteralsInAnyCase() {
        // Lower case is valid QuickBASIC, and there is nothing to report about it
        assertEquals(emptyList<CompilationError>(), parseCollectingErrors("PRINT &hff, &HFf, &o17\n"))
    }

    @Test
    fun shouldReportRadixLiteralWithoutDigits() {
        val errors = parseCollectingErrors("PRINT &H\n")
        assertLines(errors, 1)
        assertEquals(6, errors[0].column())
        assertMessageContains(
            errors,
            "malformed hexadecimal literal '&H'; expected at least one hexadecimal digit (0-9, A-F)"
        )
    }

    @Test
    fun shouldReportRadixLiteralWithInvalidDigits() {
        assertMessageContains(parseCollectingErrors("PRINT &HGG\n"), "malformed hexadecimal literal '&HGG'")
        assertMessageContains(
            parseCollectingErrors("PRINT &O88\n"),
            "malformed octal literal '&O88'; expected at least one octal digit (0-7)"
        )
    }

    @Test
    fun shouldReportInvalidDigitAfterValidOnes() {
        // The valid rule stops at the 'G', and the malformed one wins the longer match
        assertMessageContains(parseCollectingErrors("PRINT &H1G\n"), "malformed hexadecimal literal '&H1G'")
    }

    @Test
    fun shouldReportBinaryLiteralWithHexadecimalReplacement() {
        val errors = parseCollectingErrors("PRINT &B1010\n")
        assertLines(errors, 1)
        assertEquals(6, errors[0].column())
        assertMessageContains(errors, "binary literals are not supported in QuickBASIC; use hexadecimal: '&HA'")
        assertMessageContains(parseCollectingErrors("PRINT &b11111111\n"), "use hexadecimal: '&HFF'")
    }

    @Test
    fun shouldReportBinaryLiteralWithoutValidValue() {
        val msg = "binary literals are not supported in QuickBASIC; use hexadecimal ('&H') or octal ('&O')"
        assertMessageContains(parseCollectingErrors("PRINT &B123\n"), msg)
        assertMessageContains(parseCollectingErrors("PRINT &B\n"), msg)
        assertMessageContains(parseCollectingErrors("PRINT &B" + "1".repeat(65) + "\n"), msg)
    }

    @Test
    fun shouldReportBinaryLiteralWithTopBitSetWithHexadecimalReplacement() {
        val errors = parseCollectingErrors("PRINT &B1" + "0".repeat(63) + "\n")
        assertMessageContains(errors, "use hexadecimal: '&H8000000000000000'")
    }

    @Test
    fun shouldCarryOnWithZeroAfterMalformedRadixLiteral() {
        val ine = IdentifierNameExpression(0, 0, IDENT_I64_A)
        val program = parseIgnoringErrors("a% = &H")
        assertEquals(listOf(AssignStatement(0, 0, ine, ZERO)), program.statements)
    }

    @Test
    fun shouldReportRadixLiteralOutOfRange() {
        // The radix is gone by the time the literal reaches semantics, so the digits are
        // checked here, in the same words semantics uses for a decimal literal
        val errors = parseCollectingErrors("PRINT &HFFFFFFFFFFFFFFFFF\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "integer out of range: &HFFFFFFFFFFFFFFFFF")
    }

    @Test
    fun shouldReportRadixLiteralWith65BitsOutOfRange() {
        val errors = parseCollectingErrors("PRINT &H10000000000000000\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "integer out of range: &H10000000000000000")
        assertMessageContains(parseCollectingErrors("PRINT &O2000000000000000000000\n"),
            "integer out of range: &O2000000000000000000000")
    }

    @Test
    fun shouldReportLongRadixLiteralOutOfRange() {
        // With the '&' suffix, the digits must fit in 32 bits
        val errors = parseCollectingErrors("PRINT &H1FFFFFFFF&\n")
        assertLines(errors, 1)
        assertMessageContains(errors, "integer out of range: &H1FFFFFFFF&")
        assertMessageContains(parseCollectingErrors("PRINT &O40000000000&\n"), "integer out of range: &O40000000000&")
    }

    @Test
    fun shouldReportFloatLiteralWithDoubleExponentAndSingleSuffix() {
        val errors = parseCollectingErrors("PRINT 1D2!\n")
        assertLines(errors, 1)
        assertEquals(6, errors[0].column())
        assertMessageContains(errors, "literal '1D2!' has both a 'D' exponent, which makes it DOUBLE, and the '!' suffix")
    }

    // Unterminated strings:

    @Test
    fun shouldReportUnterminatedString() {
        val errors = parseCollectingErrors("PRINT \"hello\n")
        assertLines(errors, 1)
        assertEquals(6, errors[0].column())
        assertMessageContains(errors, "unterminated string literal; add the closing '\"'")
    }

    @Test
    fun shouldCarryOnWithTextOfUnterminatedString() {
        val ine = IdentifierNameExpression(0, 0, Identifier("s$", Str.INSTANCE))
        val program = parseIgnoringErrors("s$ = \"hello")
        assertEquals(listOf(AssignStatement(0, 0, ine, StringLiteral(0, 0, "hello"))), program.statements)
    }

    // A missing THEN:

    @Test
    fun shouldReportMissingThenInSingleLineIf() {
        val errors = parseCollectingErrors("IF a% = 1 PRINT 1\n")
        assertLines(errors, 1)
        // The caret points at the token THEN belongs in front of
        assertEquals(10, errors[0].column())
        assertMessageContains(errors, "'THEN' is missing after the IF condition")
    }

    @Test
    fun shouldReportMissingThenInBlockIfOnlyOnce() {
        // The parser keeps the block open after the header line, so its END IF is not orphaned
        val errors = parseCollectingErrors("IF a% = 1\n    PRINT 1\nEND IF\n")
        assertLines(errors, 1)
        assertNoMessageContains(errors, "without matching")
    }

    @Test
    fun shouldReportMissingThenInElseIf() {
        val errors = parseCollectingErrors("IF a% = 1 THEN\n    PRINT 1\nELSEIF a% = 2\n    PRINT 2\nEND IF\n")
        assertLines(errors, 3)
        assertMessageContains(errors, "'THEN' is missing after the ELSEIF condition")
    }

    @Test
    fun shouldCarryOnWithTheIfTheProgrammerMeant() {
        // The statement is the one THEN would have given, so the rest of the program is analysed
        val program = parseIgnoringErrors("IF a% = 1 PRINT 1")
        assertEquals(parseIgnoringErrors("IF a% = 1 THEN PRINT 1").statements, program.statements)
    }

    @Test
    fun shouldNotTakeIfGotoAsAMissingThen() {
        // IF ... GOTO is a statement of its own in QuickBASIC, and needs no THEN
        assertEquals(emptyList<CompilationError>(), parseCollectingErrors("IF a% = 1 GOTO 10\n10 PRINT 1\n"))
    }

    // Explicit array lower bounds:

    @Test
    fun shouldReportExplicitArrayLowerBound() {
        val errors = parseCollectingErrors("DIM a(1 TO 10) AS INTEGER\n")
        assertLines(errors, 1)
        assertEquals(8, errors[0].column())
        assertMessageContains(errors, "explicit array lower bounds are not supported by JCC")
    }

    @Test
    fun shouldCarryOnWithTheUpperBound() {
        // The upper bound is the array the rest of the program expects, whatever the lower one
        val program = parseIgnoringErrors("DIM a%(1 TO 10)")
        assertEquals(parseIgnoringErrors("DIM a%(10)").statements, program.statements)
    }

    @Test
    fun shouldReportEveryLowerBoundInOneCompile() {
        val errors = parseCollectingErrors("DIM a%(1 TO 10), b%(2 TO 20)\nDIM c%(3 TO 30)\n")
        assertLines(errors, 1, 1, 2)
    }

    @Test
    fun shouldNotReportPlainSubscripts() {
        assertEquals(emptyList<CompilationError>(), parseCollectingErrors("DIM a%(10), b%(2, 3)\n"))
    }

    @Test
    fun shouldReportEveryMalformedLiteralInOneCompile() {
        // The unterminated string is reported on its own line, not on the line after it
        val errors = parseCollectingErrors("PRINT \"hello\nPRINT &H\nPRINT 1\n")
        assertLines(errors, 1, 2)
    }
}
