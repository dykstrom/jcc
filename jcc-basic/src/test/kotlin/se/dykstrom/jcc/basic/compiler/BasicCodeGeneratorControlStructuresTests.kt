package se.dykstrom.jcc.basic.compiler

import org.junit.jupiter.api.Test
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_0_5
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_0_5_F64
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_0
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_3
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_5
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_I64_A
import se.dykstrom.jcc.basic.ast.statement.*
import se.dykstrom.jcc.common.ast.*
import se.dykstrom.jcc.common.ast.BooleanLiteral.FALSE
import se.dykstrom.jcc.common.types.I32
import se.dykstrom.jcc.common.utils.FormatUtils.EOL

internal class BasicCodeGeneratorControlStructuresTests : AbstractBasicCodeGeneratorTests() {

    @Test
    fun whileLoopWithIntCondition() {
        val result = assembleProgram(cg, listOf(
            WhileStatement(IL_5, listOf(PrintStatement(listOf(IL_3))))
        ))
        assertContains(result, listOf(
            "L0:",
            "%4 = icmp ne i64 5, 0",
            "br i1 %4, label %L1, label %L2",
            "L1:",
            "L2:",
        ))
    }

    @Test
    fun whileLoopWithFloatCondition() {
        val result = assembleProgram(cg, listOf(
            WhileStatement(FL_0_5_F64, listOf(PrintStatement(listOf(IL_3))))
        ))
        assertContains(result, listOf(
            "%4 = fcmp one double 0.5, 0.0",
        ))
    }

    @Test
    fun whileLoopWithSingleCondition() {
        val result = assembleProgram(cg, listOf(
            WhileStatement(FL_0_5, listOf(PrintStatement(listOf(IL_3))))
        ))
        assertContains(result, listOf(
            "%4 = fcmp one float 0.5, 0.0",
        ))
    }

    @Test
    fun whileLoopWithLongCondition() {
        val result = assembleProgram(cg, listOf(
            WhileStatement(IntegerLiteral(0, 0, "5", I32.INSTANCE), listOf(PrintStatement(listOf(IL_3))))
        ))
        assertContains(result, listOf(
            "%4 = icmp ne i32 5, 0",
        ))
    }

    @Test
    fun nestedWhileLoops() {
        val result = assembleProgram(cg, listOf(
            WhileStatement(FL_0_5_F64, listOf(
                WhileStatement(IL_5, listOf(
                    PrintStatement(listOf(IL_3))
                ))
            ))
        ))
        assertContains(result, listOf(
            "%4 = fcmp one double 0.5, 0.0",
            "%5 = icmp ne i64 5, 0",
        ))
    }

    @Test
    fun forLoopDefinesCounterAsGlobal() {
        // The counter has not been assigned before the loop, so the loop must define it
        val result = assembleProgram(cg, listOf(
            ForStatement(INE_I64_A, IL_3, IL_5, null, listOf(PrintStatement(listOf(IL_3))))
        ))
        assertContains(result, listOf(
            "@_a.pe = private global i64 0",
            "store i64 3, ptr @_a.pe",
        ))
    }

    @Test
    fun exitFromWhileLoop() {
        // Fails unless the BASIC WHILE generator pushes its loop on the shared loop stack
        val result = assembleProgram(cg, listOf(
            WhileStatement(IL_5, listOf(LoopExitStatement(WhileStatement::class.java)))
        ))
        assertContains(result, listOf(
            "L1:",
            "; EXIT WhileStatement",
            "br label %L2",
            "L2:",
        ))
    }

    @Test
    fun exitForFromWhileInFor() {
        // FOR labels: L0 = init, L1 = test, L2 = body, L3 = increment, L4 = after
        // WHILE labels: L5 = before, L6 = inside, L7 = after
        val result = assembleProgram(cg, listOf(
            ForStatement(INE_I64_A, IL_3, IL_5, null, listOf(
                WhileStatement(IL_5, listOf(LoopExitStatement(ForStatement::class.java)))
            ))
        ))
        assertContains(result, listOf(
            "L6:",
            "; EXIT ForStatement",
            "br label %L4",
            "L7:",
        ))
    }

    @Test
    fun ifWithIntCondition() {
        val result = assembleProgram(cg, listOf(
            IfStatement.builder(IL_5, PrintStatement(listOf(IL_3)))
                .elseStatements(PrintStatement(listOf(IL_0)))
                .build(),
        ))
        assertContains(result, listOf(
            "%4 = icmp ne i64 5, 0",
            "br i1 %4, label %L1, label %L2",
        ))
    }

    @Test
    fun gotoLabel() {
        val result = assembleProgram(cg, listOf(
            LabelledStatement("foo", GotoStatement("bar"))
        ))
        assertContains(result, listOf(
            ".foo:",
            "br label %.bar",
        ))
    }

    @Test
    fun deadCodeAfterGotoStartsNewBlock() {
        val result = assembleProgram(cg, listOf(
            GotoStatement("bar"),
            PrintStatement(listOf(IL_3)),
            LabelledStatement("bar", EndStatement()),
        ))
        assertContains(result, listOf(
            "br label %.bar" + EOL + "L0:" + EOL,
            ".bar:",
        ))
    }

    @Test
    fun deadCodeAfterReturnFromGosubStartsNewBlock() {
        val result = assembleProgram(cg, listOf(
            GosubStatement("sub").withNextLabel("ret"),
            LabelledStatement("ret", EndStatement()),
            LabelledStatement("sub", ReturnFromGosubStatement()),
            PrintStatement(listOf(IL_3)),
        ))
        assertContains(result, listOf(
            "[label %.ret]" + EOL + "L0:" + EOL,
        ))
    }

    @Test
    fun gotoInWhile() {
        val ws = WhileStatement(FALSE, listOf(GotoStatement("foo")))
        val result = assembleProgram(cg, listOf(
            ws,
            EndStatement(),
            LabelledStatement("foo", EndStatement()),
        ))
        // What we really want to test is that the branch to label %.foo
        // is not directly followed by a branch to label %L0...
        assertContains(result, listOf(
            "br label %L0",
            "br label %.foo",
        ))
    }

    @Test
    fun onGoto() {
        val result = assembleProgram(cg, listOf(
            OnGotoStatement(AddExpression(IL_3, IL_0), listOf("10", "20", "30")),
            LabelledStatement("10", EndStatement()),
            LabelledStatement("20", EndStatement()),
            LabelledStatement("30", EndStatement()),
        ))
        assertContains(result, listOf(
            "%4 = add i64 3, 0",
            "%5 = icmp eq i64 %4, 1",
            "br i1 %5, label %.10, label %L0",
            "L0:",
        ))
    }

    @Test
    fun onGotoWithSourceLabelNamedLikeAGeneratedOne() {
        // A source label called L0 must not land on the generated label of the same name:
        // generated labels are unprefixed, source labels are prefixed. See Label.getMappedName.
        val result = assembleProgram(cg, listOf(
            OnGotoStatement(AddExpression(IL_3, IL_0), listOf("L0", "20")),
            LabelledStatement("L0", EndStatement()),
            LabelledStatement("20", EndStatement()),
        ))
        assertContains(result, listOf(
            "br i1 %5, label %.L0, label %L0",
            "L0:",
            ".L0:",
        ))
    }

    @Test
    fun gosubLabel() {
        val result = assembleProgram(cg, listOf(
            GosubStatement("sub"),
            EndStatement(),
            LabelledStatement("sub", ReturnFromGosubStatement()),
        ))
        assertContains(result, listOf(
            "call void @bas_gosub_push(ptr blockaddress(@main, %.after.gosub.0))",
            "br label %.sub",
            ".after.gosub.0:",
            ".sub:",
            "%5 = call ptr @bas_gosub_pop()",
            "indirectbr ptr %5, [label %.after.gosub.0]",
        ))
    }

    @Test
    fun gosubTwoTimes() {
        val result = assembleProgram(
            cg, listOf(
                GosubStatement("sub"),
                PrintStatement(listOf()),
                GosubStatement("sub"),
                LabelledStatement("lab", EndStatement()),
                LabelledStatement("sub", ReturnFromGosubStatement()),
            )
        )
        assertContains(result, listOf(
            "call void @bas_gosub_push(ptr blockaddress(@main, %.after.gosub.0))",
            "br label %.sub",
            ".after.gosub.0:",
            "call void @bas_gosub_push(ptr blockaddress(@main, %.lab))",
            "br label %.sub",
            ".lab:",
            ".sub:",
            "%6 = call ptr @bas_gosub_pop()",
            "indirectbr ptr %6, [label %.after.gosub.0, label %.lab]",
        ))
    }

    @Test
    fun gosubInWhile() {
        val ws = WhileStatement(FALSE, listOf(GosubStatement("sub")))
        val result = assembleProgram(cg, listOf(
            ws,
            EndStatement(),
            LabelledStatement("sub", ReturnFromGosubStatement()),
        ))
        assertContains(result, listOf(
            "call void @bas_gosub_push(ptr blockaddress(@main, %.after.gosub.0))",
            "br label %.sub",
            ".after.gosub.0:",
            ".sub:",
            "%6 = call ptr @bas_gosub_pop()",
            "indirectbr ptr %6, [label %.after.gosub.0]",
        ))
    }

    @Test
    fun gosubInWhileInIfElse() {
        val ws = WhileStatement(FALSE, listOf(GosubStatement("sub")))
        val ifs = IfStatement.builder(FALSE, listOf(PrintStatement(listOf(IL_3))))
            .elseStatements(listOf(ws))
            .build()
        val result = assembleProgram(cg, listOf(
            ifs,
            EndStatement(),
            LabelledStatement("sub", ReturnFromGosubStatement()),
        ))
        assertContains(result, listOf(
            "call void @bas_gosub_push(ptr blockaddress(@main, %.after.gosub.0))",
            "br label %.sub",
            ".after.gosub.0:",
            "[label %.after.gosub.0]",
        ))
    }

    @Test
    fun gosubInIfThen() {
        val ifs = IfStatement.builder(FALSE, listOf(GosubStatement("sub")))
            .build()
        val result = assembleProgram(
            cg, listOf(
                ifs,
                EndStatement(),
                LabelledStatement("sub", ReturnFromGosubStatement()),
            )
        )
        assertContains(
            result, listOf(
                "call void @bas_gosub_push(ptr blockaddress(@main, %.after.gosub.0))",
                "br label %.sub",
                ".after.gosub.0:",
                ".sub:",
                "%6 = call ptr @bas_gosub_pop()",
                "indirectbr ptr %6, [label %.after.gosub.0]",
            )
        )
    }

    @Test
    fun gosubInIfThenElse() {
        val ifs = IfStatement.builder(FALSE, listOf(GosubStatement("sub")))
            .elseStatements(GosubStatement("sub"))
            .build()
        val result = assembleProgram(
            cg, listOf(
                ifs,
                EndStatement(),
                LabelledStatement("sub", ReturnFromGosubStatement()),
            )
        )
        assertContains(
            result, listOf(
                "call void @bas_gosub_push(ptr blockaddress(@main, %.after.gosub.0))",
                "br label %.sub",
                ".after.gosub.0:",
                "call void @bas_gosub_push(ptr blockaddress(@main, %.after.gosub.1))",
                "br label %.sub",
                ".after.gosub.1:",
                ".sub:",
                "%6 = call ptr @bas_gosub_pop()",
                "indirectbr ptr %6, [label %.after.gosub.0, label %.after.gosub.1]",
            )
        )
    }

    @Test
    fun gosubInIfThenElseWithLabelTargets() {
        val ifs = IfStatement.builder(
            FALSE,
            GosubStatement("sub"),
            LabelledStatement("thenRet", PrintStatement(listOf(IL_3))),
            )
            .elseStatements(
                GosubStatement("sub"),
                LabelledStatement("elseRet", PrintStatement(listOf(IL_5))),
            )
            .build()
        val result = assembleProgram(
            cg, listOf(
                ifs,
                EndStatement(),
                LabelledStatement("sub", ReturnFromGosubStatement()),
            )
        )
        assertContains(
            result, listOf(
                "call void @bas_gosub_push(ptr blockaddress(@main, %.thenRet))",
                "br label %.sub",
                ".thenRet:",
                "call void @bas_gosub_push(ptr blockaddress(@main, %.elseRet))",
                "br label %.sub",
                ".elseRet:",
                ".sub:",
                "indirectbr ptr %8, [label %.thenRet, label %.elseRet]",
            )
        )
    }

    @Test
    fun onGosub() {
        val result = assembleProgram(cg, listOf(
            OnGosubStatement(AddExpression(IL_3, IL_0), listOf("10", "20", "30")).withNextLabel("00"),
            LabelledStatement("00", EndStatement()),
            LabelledStatement("10", ReturnFromGosubStatement()),
            LabelledStatement("20", ReturnFromGosubStatement()),
            LabelledStatement("30", ReturnFromGosubStatement()),
        ))
        assertContains(result, listOf(
            "%4 = add i64 3, 0",
            "%5 = icmp eq i64 %4, 1",
            "br i1 %5, label %L0, label %L1",
            "call void @bas_gosub_push(ptr blockaddress(@main, %.00))",
            "%6 = icmp eq i64 %4, 2",
            "br i1 %6, label %L2, label %L3",
            "%9 = call ptr @bas_gosub_pop()",
            "indirectbr ptr %9, [label %.00]", // Return from GOSUB
        ))
    }
}
