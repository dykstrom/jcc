package se.dykstrom.jcc.basic.compiler

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_0_5
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_0_5_F64
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_1_2_F64
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_2_0
import se.dykstrom.jcc.basic.BasicTests.Companion.FL_2_0_F64
import se.dykstrom.jcc.basic.BasicTests.Companion.IDENT_F64_F
import se.dykstrom.jcc.basic.BasicTests.Companion.IDENT_F64_G
import se.dykstrom.jcc.basic.BasicTests.Companion.IDENT_I64_A
import se.dykstrom.jcc.basic.BasicTests.Companion.IDENT_I64_B
import se.dykstrom.jcc.basic.BasicTests.Companion.IDENT_STR_S
import se.dykstrom.jcc.basic.BasicTests.Companion.IDENT_STR_X
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_F64_F
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_I64_A
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_STR_S
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_3
import se.dykstrom.jcc.basic.BasicTests.Companion.IL_5
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_F64_F
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_F64_G
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_I64_A
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_I64_B
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_STR_S
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_STR_X
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_BAR
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_FOO
import se.dykstrom.jcc.basic.ast.expression.EqvExpression
import se.dykstrom.jcc.basic.ast.expression.ImpExpression
import se.dykstrom.jcc.basic.ast.statement.*
import se.dykstrom.jcc.basic.compiler.BasicSymbols.*
import se.dykstrom.jcc.common.ast.*
import se.dykstrom.jcc.common.functions.UserDefinedFunction
import se.dykstrom.jcc.common.symbols.Scope.GLOBAL
import se.dykstrom.jcc.common.types.F32
import se.dykstrom.jcc.common.types.I32
import se.dykstrom.jcc.common.types.Identifier
import se.dykstrom.jcc.common.types.Str

internal class BasicCodeGeneratorTests : AbstractBasicCodeGeneratorTests() {

    @BeforeEach
    fun setUp() {
        symbols.addFunction(BF_ASC_STR)
        symbols.addFunction(BF_CINT_F64)
        symbols.addFunction(BF_LEN_STR)
    }

    @Test
    fun sleepFloatArgumentEmitsValidCall() {
        // SLEEP 0.5 : a double argument already matches sleep_F64's parameter. SleepCodeGenerator
        // references JF_SLEEP_F64 directly, so the call is emitted without sleep_F64 being
        // registered in BasicSymbols. SLEEP is compiled but never run by the ITs, because
        // sleep_F64 does not return without a console - see BasicCompileAndRunIT.
        val result = assembleProgram(cg, listOf(SleepStatement(0, 0, FL_0_5_F64)))
        assertContains(result, listOf("call void @bas_sleep_f64(double 0.5)"))
    }

    @Test
    fun emptyProgram() {
        val result = assembleProgram(cg, listOf())
        assertContains(result, listOf("ret i32 0"))
    }

    @Test
    fun printLiteral() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(IL_5))))
        assertContains(result, listOf(
            "@_.printf.fmt.I64.nl = private constant [6 x i8] c\"%lld\\0A\\00\"", // With EOL
            "%4 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.I64.nl, i64 5)"),
        )
    }

    @Test
    fun printLiteralFollowedBySeparator() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(IL_5, null))))
        assertContains(result, listOf(
            "@_.printf.fmt.I64 = private constant [5 x i8] c\"%lld\\00\"", // Without EOL
            "%4 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.I64, i64 5)",
        ))
    }

    @Test
    fun printNoExpression() {
        // Bare PRINT (empty expression list) should print a newline, see issue #77
        val result = assembleProgram(cg, listOf(PrintStatement(listOf())))
        assertContains(result, listOf(
            "@_.printf.fmt..nl = private constant [2 x i8] c\"\\0A\\00\"", // Newline only
            "%4 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt..nl)"),
        )
    }

    @Test
    fun printTwoLiterals() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(IL_5, FL_2_0_F64))))
        assertContains(result, listOf("%4 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.I64.F64.nl, i64 5, double 2.0)"))
    }

    @Test
    fun printStringLiterals() {
        val result = assembleProgram(cg, listOf(
            PrintStatement(listOf(SL_FOO)),
            PrintStatement(listOf(SL_BAR)),
            PrintStatement(listOf(SL_FOO)),
        ))
        assertContains(result, listOf(
            "@_.str.0 = private constant [4 x i8] c\"foo\\00\"",
            "@_.str.1 = private constant [4 x i8] c\"bar\\00\"",
            "%4 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.Str.nl, ptr @_.str.0)",
            "%5 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.Str.nl, ptr @_.str.1)",
            "%6 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.Str.nl, ptr @_.str.0)",
        ))
    }

    @Test
    fun arithmeticIntExpressions() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            AddExpression(IL_5, IL_3),
            SubExpression(IL_5, IL_3),
            MulExpression(IL_5, IL_3),
            IDivExpression(IL_5, IL_3),
            ModExpression(IL_5, IL_3),
            NegateExpression(ModExpression(IL_5, IL_3)),
        ))))
        assertContains(result, listOf(
            "%4 = add i64 5, 3",
            "%5 = sub i64 5, 3",
            "%6 = mul i64 5, 3",
            "%7 = sdiv i64 5, 3",
            "%8 = srem i64 5, 3",
            "%9 = srem i64 5, 3",
            "%10 = sub i64 0, %9",
        ))
    }

    @Test
    fun bitwiseIntExpressions() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            AndExpression(IL_5, IL_3),
            EqvExpression(IL_5, IL_3),
            ImpExpression(IL_5, IL_3),
            OrExpression(IL_5, IL_3),
            XorExpression(IL_5, IL_3),
            NotExpression(IL_5),
        ))))
        assertContains(result, listOf(
            // a AND b
            "%4 = and i64 5, 3",
            // a EQV b == NOT(a XOR b)
            "%5 = xor i64 5, 3",
            "%6 = xor i64 %5, -1",
            // a IMP b == NOT(a) OR b
            "%7 = xor i64 5, -1",
            "%8 = or i64 %7, 3",
            // a OR b
            "%9 = or i64 5, 3",
            // a XOR b
            "%10 = xor i64 5, 3",
            // NOT a
            "%11 = xor i64 5, -1",
        ))
    }

    @Test
    fun relationalIntExpressions() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            EqualExpression(IL_5, IL_3),
            NotEqualExpression(IL_5, IL_3),
            LessExpression(IL_5, IL_3),
            LessOrEqualExpression(IL_5, IL_3),
            GreaterExpression(IL_5, IL_3),
            GreaterOrEqualExpression(IL_5, IL_3),
        ))))
        assertContains(result, listOf(
            "%4 = icmp eq i64 5, 3",
            "%5 = zext i1 %4 to i64",
            "%6 = sub i64 0, %5",
            "%7 = icmp ne i64 5, 3",
            "%8 = zext i1 %7 to i64",
            "%9 = sub i64 0, %8",
            "%10 = icmp slt i64 5, 3",
            "%11 = zext i1 %10 to i64",
            "%12 = sub i64 0, %11",
            "%13 = icmp sle i64 5, 3",
            "%14 = zext i1 %13 to i64",
            "%15 = sub i64 0, %14",
            "%16 = icmp sgt i64 5, 3",
            "%17 = zext i1 %16 to i64",
            "%18 = sub i64 0, %17",
            "%19 = icmp sge i64 5, 3",
            "%20 = zext i1 %19 to i64",
            "%21 = sub i64 0, %20",
        ))
    }

    @Test
    fun arithmeticFloatExpressions() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            AddExpression(FL_0_5_F64, FL_1_2_F64),
            SubExpression(FL_0_5_F64, FL_1_2_F64),
            MulExpression(FL_0_5_F64, FL_1_2_F64),
            DivExpression(FL_0_5_F64, FL_1_2_F64),
            ModExpression(FL_0_5_F64, FL_1_2_F64),
            PowExpression(FL_0_5_F64, FL_1_2_F64),
            NegateExpression(AddExpression(FL_0_5_F64, FL_1_2_F64)),
        ))))
        assertContains(result, listOf(
            "%4 = fadd double 0.5, 1.2",
            "%5 = fsub double 0.5, 1.2",
            "%6 = fmul double 0.5, 1.2",
            "%7 = fdiv double 0.5, 1.2",
            "%8 = frem double 0.5, 1.2",
            "%9 = call double @llvm.pow.f64(double 0.5, double 1.2)",
            "%10 = fadd double 0.5, 1.2",
            "%11 = fneg double %10",
        ))
    }

    @Test
    fun arithmeticStringExpressions() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            AddExpression(SL_FOO, SL_BAR),
        ))))
        assertContains(result, listOf(
            "%4 = call ptr @bas_add_str_str(ptr @_.str.0, ptr @_.str.1)",
            // The concatenation result is registered with the GC and rooted in a synthetic slot,
            // not freed (issue #63 phase 4)
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "store ptr %5, ptr %_.gc.slot.0",
        ))
        assertNotContains(result, listOf("@free"))
    }

    @Test
    fun relationalStringExpressions() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            EqualExpression(SL_FOO, SL_BAR),
        ))))
        assertContains(result, listOf(
            "declare i32 @strcmp(ptr, ptr)",
            "%4 = call i32 @strcmp(ptr @_.str.0, ptr @_.str.1)",
            "%5 = icmp eq i32 %4, 0",
        ))
    }

    @Test
    fun callFunctionCint() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            FunctionCallExpression(BF_CINT_F64.identifier, listOf(FL_0_5_F64), BF_CINT_F64),
        ))))
        assertContains(result, listOf(
            // CINT rounds half-to-even (QuickBASIC 4.5): llvm.roundeven, not llvm.round (issue #52)
            "%4 = call double @llvm.roundeven.f64(double 0.5)",
            "%5 = fptosi double %4 to i64",
        ))
    }

    @Test
    fun callFunctionSgn() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            FunctionCallExpression(BF_SGN_F64.identifier, listOf(FL_0_5_F64), BF_SGN_F64),
        ))))
        assertContains(result, listOf(
            // SGN is inlined to (x > 0) - (x < 0) (issue #99)
            "%4 = fcmp ogt double 0.5, 0.0",
            "%5 = zext i1 %4 to i64",
            "%6 = fcmp olt double 0.5, 0.0",
            "%7 = zext i1 %6 to i64",
            "%8 = sub i64 %5, %7",
        ))
    }

    @Test
    fun callFunctionSgnWithSingleLongAndInteger() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            FunctionCallExpression(BF_SGN_F32.identifier, listOf(FL_0_5), BF_SGN_F32),
            FunctionCallExpression(BF_SGN_I32.identifier, listOf(IntegerLiteral(0, 0, "5", I32.INSTANCE)), BF_SGN_I32),
            FunctionCallExpression(BF_SGN_I64.identifier, listOf(IL_5), BF_SGN_I64),
        ))))
        assertContains(result, listOf(
            // A SINGLE compares with a float zero, and a LONG or INTEGER with an integer compare
            "%4 = fcmp ogt float 0.5, 0.0",
            "%6 = fcmp olt float 0.5, 0.0",
            "%9 = icmp sgt i32 5, 0",
            "%11 = icmp slt i32 5, 0",
            "%14 = icmp sgt i64 5, 0",
            "%16 = icmp slt i64 5, 0",
        ))
    }

    @Test
    fun callFunctionClngAndCsng() {
        val ineSingle = IdentifierNameExpression(0, 0, Identifier("x!", F32.INSTANCE))
        val result = assembleProgram(cg, listOf(
            PrintStatement(listOf(FunctionCallExpression(BF_CLNG_F64.identifier, listOf(FL_0_5_F64), BF_CLNG_F64))),
            AssignStatement(ineSingle, FunctionCallExpression(BF_CSNG_I64.identifier, listOf(IL_5), BF_CSNG_I64)),
        ))
        assertContains(result, listOf(
            // CLNG rounds half-to-even, like CINT, but to a LONG
            "%4 = call double @llvm.roundeven.f64(double 0.5)",
            "%5 = fptosi double %4 to i32",
            "sitofp i64 5 to float",
        ))
    }

    @Test
    fun callFunctionIntAndFix() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            FunctionCallExpression(BF_INT_F64.identifier, listOf(FL_0_5_F64), BF_INT_F64),
            FunctionCallExpression(BF_FIX_F64.identifier, listOf(FL_0_5_F64), BF_FIX_F64),
        ))))
        assertContains(result, listOf(
            // INT and FIX return a double, as in QuickBASIC 4.5, so no fptosi follows (issue #62)
            "%4 = call double @llvm.floor.f64(double 0.5)",
            "%5 = call double @llvm.trunc.f64(double 0.5)",
        ))
    }

    @Test
    fun callFunctionRndAndTimer() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            FunctionCallExpression(BF_RND.identifier, listOf(), BF_RND),
            FunctionCallExpression(BF_RND_F32.identifier, listOf(FL_0_5), BF_RND_F32),
            FunctionCallExpression(BF_TIMER.identifier, listOf(), BF_TIMER),
        ))))
        assertContains(result, listOf(
            "declare float @bas_rnd()",
            "declare float @bas_rnd_f32(float)",
            "declare float @bas_timer()",
            "%4 = call float @bas_rnd()",
            "%5 = call float @bas_rnd_f32(float 0.5)",
            "%6 = call float @bas_timer()",
        ))
    }

    @Test
    fun callFunctionAsc() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            FunctionCallExpression(BF_ASC_STR.identifier, listOf(SL_BAR), BF_ASC_STR),
        ))))
        assertContains(result, listOf(
            "%4 = getelementptr i8, ptr @_.str.0, i64 0",
        ))
    }

    @Test
    fun callFunctionLen() {
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            FunctionCallExpression(BF_LEN_STR.identifier, listOf(AddExpression(SL_FOO, SL_BAR)), BF_LEN_STR),
        ))))
        assertContains(result, listOf(
            // The concatenated argument is registered and rooted, then LEN reads the registered
            // pointer; nothing is freed (issue #63 phase 4)
            "%4 = call ptr @bas_add_str_str(ptr @_.str.0, ptr @_.str.1)",
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "store ptr %5, ptr %_.gc.slot.0",
            "%6 = call i64 @strlen(ptr %5)",
        ))
        assertNotContains(result, listOf("@free"))
    }

    @Test
    fun shouldRegisterPrintedResultOfBuiltInFunction() {
        // PRINT ucase$("foo") : a built-in function returns freshly allocated memory, which is
        // registered with the GC (and rooted in a synthetic slot), not freed (issue #63 phase 4)
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            FunctionCallExpression(BF_UCASE_STR.identifier, listOf(SL_FOO), BF_UCASE_STR),
        ))))
        assertContains(result, listOf(
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "store ptr %5, ptr %_.gc.slot.0",
        ))
        assertNotContains(result, listOf("@free"))
    }

    @Test
    fun shouldProtectButNotRegisterPrintedResultOfUserDefinedFunction() {
        // DEF FNid$(x AS STRING) = x : PRINT FNid$("foo") : a user-defined function registers its
        // own result in the callee (it may return a string it does not own), so the caller only
        // roots the result in a synthetic slot - it must not register it again or free it
        val function = UserDefinedFunction("FNid$", listOf("x"), listOf(Str.INSTANCE), Str.INSTANCE)
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(
            FunctionCallExpression(function.identifier, listOf(SL_FOO), function),
        ))))
        assertContains(result, listOf("store ptr %4, ptr %_.gc.slot.0"))
        assertNotContains(result, listOf("@free", "jcc_gc_register"))
    }

    @Test
    fun printUndefinedVariables() {
        val result = assembleProgram(cg, listOf(
            PrintStatement(listOf(IDE_I64_A)),
            PrintStatement(listOf(IDE_F64_F)),
            PrintStatement(listOf(IDE_STR_S)),
        ))
        assertContains(result, listOf(
            "@_a.pe = private global i64 0",
            "@_f.ha = private global double 0.0",
            "@_s.do = private global ptr @_.str.empty",
            "%4 = load i64, ptr @_a.pe",
            "%5 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.I64.nl, i64 %4)",
            "%6 = load double, ptr @_f.ha",
            "%7 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.F64.nl, double %6)",
            "%8 = load ptr, ptr @_s.do",
            "%9 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.Str.nl, ptr %8)",
        ))
    }

    @Test
    fun assignUndefinedVariables() {
        val result = assembleProgram(cg, listOf(
            AssignStatement(INE_I64_A, IL_3),
            AssignStatement(INE_F64_F, FL_1_2_F64),
            AssignStatement(INE_STR_S, SL_FOO),
        ))
        assertContains(result, listOf(
            "@_a.pe = private global i64 0",
            "@_f.ha = private global double 0.0",
            "@_s.do = private global ptr @_.str.empty",
            "store i64 3, ptr @_a.pe",
            "store double 1.2, ptr @_f.ha",
            "store ptr @_.str.0, ptr @_s.do",
        ))
    }

    @Test
    fun defineStringVariable() {
        val ds = Declaration(IDENT_STR_S.name(), IDENT_STR_S.type())
        val result = assembleProgram(cg, listOf(
            VariableDeclarationStatement(listOf(ds), GLOBAL)
        ))
        assertContains(result, listOf(
            "@_s.do = private global ptr @_.str.empty",
        ))
    }

    @Test
    fun defineVariables() {
        val da = Declaration(IDENT_I64_A.name(), IDENT_I64_A.type())
        val df = Declaration(IDENT_F64_F.name(), IDENT_F64_F.type())
        val ds = Declaration(IDENT_STR_S.name(), IDENT_STR_S.type())
        val result = assembleProgram(cg, listOf(
            VariableDeclarationStatement(listOf(da, df), GLOBAL),
            VariableDeclarationStatement(listOf(ds), GLOBAL)
        ))
        assertContains(result, listOf(
            "@_a.pe = private global i64 0",
            "@_f.ha = private global double 0.0",
            "@_s.do = private global ptr @_.str.empty",
        ))
    }

    @Test
    fun defineConstants() {
        val da = DeclarationAssignment(IDENT_I64_A.name(), IDENT_I64_A.type(), IL_3)
        val df = DeclarationAssignment(IDENT_F64_F.name(), IDENT_F64_F.type(), FL_2_0)
        val ds = DeclarationAssignment(IDENT_STR_S.name(), IDENT_STR_S.type(), SL_FOO)
        val result = assembleProgram(cg, listOf(
            ConstDeclarationStatement(listOf(da, df, ds)),
        ))
        assertContains(result, listOf(
            "@_a.pe = private constant i64 3",
            "@_f.ha = private constant double 2.0",
            "@_s.do = private constant [4 x i8] c\"foo\\00\"",
        ))
    }

    @Test
    fun swapVariables() {
        val da = Declaration(IDENT_I64_A.name(), IDENT_I64_A.type())
        val db = Declaration(IDENT_I64_B.name(), IDENT_I64_B.type())
        val df = Declaration(IDENT_F64_F.name(), IDENT_F64_F.type())
        val dg = Declaration(IDENT_F64_G.name(), IDENT_F64_G.type())
        val ds = Declaration(IDENT_STR_S.name(), IDENT_STR_S.type())
        val dx = Declaration(IDENT_STR_X.name(), IDENT_STR_X.type())
        val result = assembleProgram(cg, listOf(
            VariableDeclarationStatement(listOf(da, db), GLOBAL),
            VariableDeclarationStatement(listOf(df, dg), GLOBAL),
            VariableDeclarationStatement(listOf(ds, dx), GLOBAL),
            SwapStatement(INE_I64_A, INE_I64_B),
            SwapStatement(INE_F64_F, INE_F64_G),
            SwapStatement(INE_STR_S, INE_STR_X),
            SwapStatement(INE_I64_A, INE_F64_F),
            SwapStatement(INE_F64_G, INE_I64_B)
        ))
        // For the mixed SWAP a% <-> f#, float->int rounds half-to-even (llvm.roundeven then fptosi),
        // matching QuickBASIC 4.5 — see
        // BasicCodeGeneratorTests.shouldSwapIntegerAndFloat. The two backends are reconciled (issue #52).
        assertContains(result, listOf(
            "%10 = load i64, ptr @_a.pe",
            "%11 = sitofp i64 %10 to double",
            "%12 = load double, ptr @_f.ha",
            "%13 = call double @llvm.roundeven.f64(double %12)",
            "%14 = fptosi double %13 to i64",
            "store i64 %14, ptr @_a.pe",
            "store double %11, ptr @_f.ha",
        ))
    }

    @Test
    fun swapSingleAndLongVariables() {
        val identX = Identifier("x!", F32.INSTANCE)
        val identY = Identifier("y!", F32.INSTANCE)
        val identM = Identifier("m&", I32.INSTANCE)
        val identN = Identifier("n&", I32.INSTANCE)
        val result = assembleProgram(cg, listOf(
            VariableDeclarationStatement(listOf(identX, identY, identM, identN).map { Declaration(it.name(), it.type()) }, GLOBAL),
            SwapStatement(IdentifierNameExpression(0, 0, identX), IdentifierNameExpression(0, 0, identY)),
            SwapStatement(IdentifierNameExpression(0, 0, identM), IdentifierNameExpression(0, 0, identN))
        ))
        assertContains(result, listOf(
            "@_x.ex = private global float 0.0",
            "@_m.am = private global i32 0",
            "%4 = load float, ptr @_x.ex",
            "%5 = load float, ptr @_y.ex",
            "store float %5, ptr @_x.ex",
            "store float %4, ptr @_y.ex",
            "%6 = load i32, ptr @_m.am",
            "%7 = load i32, ptr @_n.am",
            "store i32 %7, ptr @_m.am",
            "store i32 %6, ptr @_n.am",
        ))
    }

    @Test
    fun swapSingleAndLongWithOtherTypes() {
        val identX = Identifier("x!", F32.INSTANCE)
        val identN = Identifier("n&", I32.INSTANCE)
        val result = assembleProgram(cg, listOf(
            VariableDeclarationStatement(listOf(identX, identN, IDENT_I64_A, IDENT_F64_F).map { Declaration(it.name(), it.type()) }, GLOBAL),
            SwapStatement(IdentifierNameExpression(0, 0, identX), IdentifierNameExpression(0, 0, identN)),
            SwapStatement(IdentifierNameExpression(0, 0, identN), INE_I64_A),
            SwapStatement(IdentifierNameExpression(0, 0, identX), INE_F64_F)
        ))
        assertContains(result, listOf(
            // SINGLE <-> LONG: the single rounds in single precision
            "%4 = load float, ptr @_x.ex",
            "%5 = call float @llvm.roundeven.f32(float %4)",
            "%6 = fptosi float %5 to i32",
            "%7 = load i32, ptr @_n.am",
            "%8 = sitofp i32 %7 to float",
            "store float %8, ptr @_x.ex",
            "store i32 %6, ptr @_n.am",
            // LONG <-> INTEGER: sign extend and truncate, no rounding
            "%10 = sext i32 %9 to i64",
            "%12 = trunc i64 %11 to i32",
            // SINGLE <-> DOUBLE: extend and truncate
            "%14 = fpext float %13 to double",
            "%16 = fptrunc double %15 to float",
        ))
    }

    @Test
    fun callCls() {
        val result = assembleProgram(cg, listOf(ClsStatement()))
        assertContains(result, listOf(
            "@_.cls.ansi.codes = private constant",
        ))
    }

    @Test
    fun inputWithoutPrompt() {
        val result = assembleProgram(cg, listOf(LineInputStatement.builder(IDENT_STR_S).build()))
        assertContains(result, listOf(
            "%4 = call ptr @bas_read_line()",
            // The line is registered with the GC, then stored into the (already rooted) variable
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "store ptr %5, ptr @_s.do"
        ))
        // No newline is printed after input
        assertNotContains(result, listOf("@_.printf.fmt..nl"))
    }

    @Test
    fun inputWithPrompt() {
        val result = assembleProgram(cg, listOf(LineInputStatement.builder(IDENT_STR_S).prompt("PROMPT").build()))
        assertContains(result, listOf(
            "@_.str.0 = private constant [7 x i8] c\"PROMPT\\00\"",
            // Prompt printed before reading the line
            "%4 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.Str, ptr @_.str.0)",
            "%5 = call ptr @bas_read_line()",
            "%6 = call ptr @jcc_gc_register(ptr %5)",
            "store ptr %6, ptr @_s.do"
        ))
    }

    @Test
    fun inputWithInhibitedNewline() {
        // The inhibitNewline flag has no effect: no newline is printed in either case
        val result = assembleProgram(cg, listOf(LineInputStatement.builder(IDENT_STR_S).inhibitNewline(true).build()))
        assertContains(result, listOf(
            "%4 = call ptr @bas_read_line()",
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "store ptr %5, ptr @_s.do"
        ))
        assertNotContains(result, listOf("@_.printf.fmt..nl"))
    }

    @Test
    fun randomizeWithExpression() {
        val result = assembleProgram(cg, listOf(RandomizeStatement(0, 0, FL_2_0_F64)))
        assertContains(result, listOf("call void @bas_randomize_f64(double 2.0)"))
    }

    @Test
    fun randomizeWithoutExpression() {
        val result = assembleProgram(cg, listOf(RandomizeStatement(0, 0)))
        assertContains(result, listOf(
            "c\"Random Number Seed (-32768 to 32767)? \\00\"",
            // Prompt printed before reading the seed
            "%4 = call i32 (ptr, ...) @printf(ptr @_.printf.fmt.Str, ptr @_.str.0)",
            "%5 = call ptr @bas_read_line()",
            // The line is registered with the GC (not freed); atof reads the registered pointer
            "%6 = call ptr @jcc_gc_register(ptr %5)",
            "%7 = call double @atof(ptr %6)",
            "call void @bas_randomize_f64(double %7)",
        ))
        assertNotContains(result, listOf("@free"))
    }
}
