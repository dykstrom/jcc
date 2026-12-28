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

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.basic.BasicTests.Companion.FUN_STR_TO_STR
import se.dykstrom.jcc.basic.BasicTests.Companion.IDENT_STR_S
import se.dykstrom.jcc.basic.BasicTests.Companion.IDE_I64_A
import se.dykstrom.jcc.basic.BasicTests.Companion.INE_STR_S
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_BAR
import se.dykstrom.jcc.basic.BasicTests.Companion.SL_FOO
import se.dykstrom.jcc.basic.ast.expression.CastToStrExpression
import se.dykstrom.jcc.basic.ast.statement.JustifyStatement
import se.dykstrom.jcc.basic.ast.statement.LineInputStatement
import se.dykstrom.jcc.basic.ast.statement.MidStatement
import se.dykstrom.jcc.basic.ast.statement.PrintStatement
import se.dykstrom.jcc.basic.ast.statement.SwapStatement
import se.dykstrom.jcc.common.ast.AddExpression
import se.dykstrom.jcc.common.ast.ArrayDeclaration
import se.dykstrom.jcc.common.ast.AssignStatement
import se.dykstrom.jcc.common.ast.Declaration
import se.dykstrom.jcc.common.ast.FunctionCallExpression
import se.dykstrom.jcc.common.ast.FunctionDefinitionStatement
import se.dykstrom.jcc.common.ast.IdentifierDerefExpression
import se.dykstrom.jcc.common.ast.IdentifierNameExpression
import se.dykstrom.jcc.common.ast.IntegerLiteral
import se.dykstrom.jcc.common.ast.VariableDeclarationStatement
import se.dykstrom.jcc.common.functions.UserDefinedFunction
import se.dykstrom.jcc.common.symbols.Scope.GLOBAL
import se.dykstrom.jcc.common.types.Arr
import se.dykstrom.jcc.common.types.FixedStr
import se.dykstrom.jcc.common.types.Identifier
import se.dykstrom.jcc.common.types.Str
import se.dykstrom.jcc.common.utils.GcOptions

/**
 * Tests the garbage-collector plumbing emitted by the LLVM backend (issue #63):
 * the shadow-stack frames pushed/popped around every function, the roots for string
 * parameters and global variables, the {@code @jcc.gc.global.roots} table, the initialization
 * sequence in main, and registration - {@code jcc_gc_register} for freshly-allocated string
 * results, rooted in synthetic {@code .gc.slot.N} locals, and the protect (root-only) path for
 * user-defined function results. As of phase 5 the {@code jcc_gc_*} symbols are ordinary
 * {@code declare}s resolved against the real runtime in libjccbas.
 *
 * These are IR-only tests (no clang). The GC options are a JVM-wide singleton, so each test
 * sets them explicitly and the original values are restored afterwards.
 */
internal class BasicCodeGeneratorGcTests : AbstractBasicCodeGeneratorTests() {

    private var savedPrintGc = false
    private var savedThreshold = 0

    @BeforeEach
    fun setUp() {
        savedPrintGc = GcOptions.INSTANCE.isPrintGc
        savedThreshold = GcOptions.INSTANCE.initialGcThreshold
        GcOptions.INSTANCE.isPrintGc = false
        GcOptions.INSTANCE.initialGcThreshold = 100
    }

    @AfterEach
    fun tearDown() {
        GcOptions.INSTANCE.isPrintGc = savedPrintGc
        GcOptions.INSTANCE.initialGcThreshold = savedThreshold
    }

    @Test
    fun shouldInitializeGcThenSetRootsThenPushFrameInMain() {
        val result = assembleProgram(cg, emptyList())

        // The three calls are all present in main...
        assertContains(result, listOf(
            "entry:",
            "call void @jcc_gc_init(i64 100, i64 0)",
            "call void @jcc_gc_set_global_roots(ptr @jcc.gc.global.roots)",
            "call void @jcc_gc_push_frame()",
        ))
        // ...and in that order: init must be the first jcc_gc_* call (jcc_gc.h contract).
        val text = result.toText()
        val init = text.indexOf("call void @jcc_gc_init(i64 100, i64 0)")
        val setRoots = text.indexOf("call void @jcc_gc_set_global_roots(ptr @jcc.gc.global.roots)")
        val pushFrame = text.indexOf("call void @jcc_gc_push_frame()")
        assertTrue(init < setRoots)
        assertTrue(setRoots < pushFrame)
        // Phase 5: the GC functions are declared (resolved against the real runtime in
        // libjccbas), not defined as in-module stubs.
        assertContains(result, listOf("declare void @jcc_gc_init(i64, i64)"))
        assertNotContains(result, listOf("define void @jcc_gc_init"))
    }

    @Test
    fun shouldPopFrameBeforeMainReturns() {
        val result = assembleProgram(cg, emptyList())

        val text = result.toText()
        assertContains(result, listOf("call void @jcc_gc_pop_frame()"))
        // pop_frame comes before the trailing "ret i32 0" (the full call string only occurs at
        // the call site in main, not in the stub definition).
        assertTrue(text.indexOf("call void @jcc_gc_pop_frame()") < text.indexOf("ret i32 0"))
    }

    @Test
    fun shouldPassThresholdFromOptions() {
        GcOptions.INSTANCE.initialGcThreshold = 5

        val result = assembleProgram(cg, emptyList())

        assertContains(result, listOf("call void @jcc_gc_init(i64 5, i64 0)"))
    }

    @Test
    fun shouldEnableDebugFlagWhenPrintGc() {
        GcOptions.INSTANCE.isPrintGc = true

        val result = assembleProgram(cg, emptyList())

        // -print-gc passes the JCC_GC_DEBUG flag (1) to jcc_gc_init; the runtime does the logging.
        assertContains(result, listOf("call void @jcc_gc_init(i64 100, i64 1)"))
        // No stub scaffolding: the compiler emits no logging of its own (no puts, no message globals).
        assertNotContains(result, listOf("@puts("))
        assertNotContains(result, listOf(".str.gc."))
    }

    @Test
    fun shouldEmitTerminatorOnlyRootsTableForEmptyProgram() {
        val result = assembleProgram(cg, emptyList())

        // No string globals, so the table holds just the null terminator.
        assertContains(result, listOf(
            "@jcc.gc.global.roots = private global [1 x { ptr, i64 }] [{ ptr, i64 } { ptr null, i64 0 }]",
        ))
    }

    @Test
    fun shouldEmitGlobalRootRangeForStringVariable() {
        // s$ = "foo"  ->  s$ is a global string variable, one root slot of count 1.
        val result = assembleProgram(cg, listOf(AssignStatement(INE_STR_S, SL_FOO)))

        assertContains(result, listOf(
            "@jcc.gc.global.roots = private global [2 x { ptr, i64 }] " +
                    "[{ ptr, i64 } { ptr @_s.do, i64 1 }, { ptr, i64 } { ptr null, i64 0 }]",
        ))
    }

    @Test
    fun shouldNotEmitGlobalRootForFixedLengthString() {
        // dim f as string * 5 : f = "foo"  ->  f is a buffer outside the heap, written in place
        val identifier = Identifier("f", FixedStr.from(5))
        val dim = VariableDeclarationStatement(0, 0, listOf(Declaration(0, 0, "f", identifier.type())), GLOBAL)
        val assign = AssignStatement(IdentifierNameExpression(0, 0, identifier), SL_FOO)
        val print = PrintStatement(0, 0, listOf(CastToStrExpression(0, 0, IdentifierDerefExpression(0, 0, identifier))))

        val result = assembleProgram(cg, listOf(dim, assign, print))

        assertContains(result, listOf(
            "@_f = private global [6 x i8] zeroinitializer",
            "@jcc.gc.global.roots = private global [1 x { ptr, i64 }] [{ ptr, i64 } { ptr null, i64 0 }]",
            "call void @bas_lset(ptr @_f, i64 5, ptr @",
        ))
        // Reading uses the address of the buffer
        assertNotContains(result, listOf("load [6 x i8]", "load ptr, ptr @_f"))
    }

    @Test
    fun shouldEmitGlobalRootRangeForStringArray() {
        // dim sa$(3)  ->  a string array's element region is one range spanning all elements.
        val identStrArr = Identifier("sa$", Arr.from(1, Str.INSTANCE))
        val dim = VariableDeclarationStatement(
            0, 0,
            listOf(ArrayDeclaration(0, 0, identStrArr.name(), identStrArr.type() as Arr, listOf(IntegerLiteral(0, 0, 3)))),
            GLOBAL
        )

        val result = assembleProgram(cg, listOf(dim))

        assertContains(result, listOf("{ ptr, i64 } { ptr @_sa.do_arr, i64 3 }"))
    }

    @Test
    fun shouldNotEmitGlobalRootForFixedLengthStringArray() {
        // dim fs(2) as string * 5  ->  the elements are buffers outside the heap
        val type = Arr.from(1, FixedStr.from(5))
        val declaration = ArrayDeclaration(0, 0, "fs", type, listOf(IntegerLiteral(0, 0, 3)))

        val result = assembleProgram(cg, listOf(VariableDeclarationStatement(0, 0, listOf(declaration), GLOBAL)))

        assertContains(result, listOf(
            "@_fs_arr = private global [3 x [6 x i8]] zeroinitializer",
            "@jcc.gc.global.roots = private global [1 x { ptr, i64 }] [{ ptr, i64 } { ptr null, i64 0 }]",
        ))
    }

    @Test
    fun shouldPushFrameAndRootStringParameterInUserFunction() {
        // FNid$(x$) = "foo"  ->  the string parameter x$ is rooted in the callee's own frame.
        val ident = Identifier("FNid$", FUN_STR_TO_STR)
        val declarations = listOf(Declaration(0, 0, "x$", Str.INSTANCE))
        val fds = FunctionDefinitionStatement(0, 0, ident, declarations, SL_FOO)

        val result = assembleProgram(cg, listOf(fds))

        assertContains(result, listOf(
            "call void @jcc_gc_push_frame()",
            "call void @jcc_gc_add_root(ptr %_x.do)",
            "call void @jcc_gc_pop_frame()",
        ))
    }

    @Test
    fun shouldNotRegisterPlainStringAssignment() {
        // s$ = "foo"  ->  storing a string literal allocates nothing, so there is no registration.
        val result = assembleProgram(cg, listOf(AssignStatement(INE_STR_S, SL_FOO)))

        assertNotContains(result, listOf("jcc_gc_register"))
    }

    @Test
    fun shouldRegisterAndRootFreshlyAllocatedResult() {
        // PRINT "foo" + "bar"  ->  the concatenation is a fresh allocation: register it, then root
        // it in a synthetic .gc.slot.0 that the prologue allocates, null-inits, and adds as a root.
        val result = assembleProgram(cg, listOf(PrintStatement(listOf(AddExpression(SL_FOO, SL_BAR)))))

        assertContains(result, listOf(
            "%4 = call ptr @bas_add_str_str(ptr @_.str.0, ptr @_.str.1)",
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "store ptr %5, ptr %_.gc.slot.0",
            // The synthetic slot is allocated, null-initialized, and rooted by the prologue.
            "%_.gc.slot.0 = alloca ptr",
            "store ptr null, ptr %_.gc.slot.0",
            "call void @jcc_gc_add_root(ptr %_.gc.slot.0)",
        ))
    }

    @Test
    fun shouldProtectUserFunctionResultWithoutRegistering() {
        // PRINT FNid$("foo") where DEF FNid$(x$) = x$  ->  the user function registered its own
        // result in the callee, so the call site only roots it (protect) - no second register.
        val function = UserDefinedFunction("FNid$", listOf("x"), listOf(Str.INSTANCE), Str.INSTANCE)
        val call = FunctionCallExpression(function.identifier, listOf(SL_FOO), function)

        val result = assembleProgram(cg, listOf(PrintStatement(listOf(call))))

        // The result is rooted in a synthetic slot...
        assertContains(result, listOf("store ptr %4, ptr %_.gc.slot.0"))
        // ...but this identity function allocates nothing, so no jcc_gc_register is emitted at all.
        assertNotContains(result, listOf("jcc_gc_register"))
    }

    @Test
    fun shouldRegisterLineInputResultIntoRootedVariableWithoutSlot() {
        // LINE INPUT s$  ->  the read line is registered, then stored straight into the already
        // rooted global s$; no synthetic slot is needed for this register-into-destination path.
        val result = assembleProgram(cg, listOf(LineInputStatement.builder(IDENT_STR_S).build()))

        assertContains(result, listOf(
            "%4 = call ptr @bas_read_line()",
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "store ptr %5, ptr @_s.do",
        ))
        // The register-into-rooted-destination variant creates no .gc.slot.
        assertNotContains(result, listOf(".gc.slot"))
    }

    @Test
    fun shouldWriteLineInputResultIntoFixedLengthString() {
        val identifier = Identifier("f", FixedStr.from(5))

        val result = assembleProgram(cg, listOf(dimFixed("f", 5), LineInputStatement.builder(identifier).build()))

        assertContains(result, listOf(
            "%4 = call ptr @bas_read_line()",
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "call void @bas_lset(ptr @_f, i64 5, ptr %5)",
        ))
        assertNotContains(result, listOf(".gc.slot", "ptr %5, ptr @_f"))
    }

    @Test
    fun shouldSwapFixedLengthStringsThroughRootedCopy() {
        val swap = SwapStatement(ineFixed("f", 5), ineFixed("g", 3))

        val result = assembleProgram(cg, listOf(dimFixed("f", 5), dimFixed("g", 3), swap))

        assertContains(result, listOf(
            "%4 = call ptr @bas_left_str_i64(ptr @_f, i64 5)",
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "store ptr %5, ptr %_.gc.slot.0",
            "call void @bas_lset(ptr @_f, i64 5, ptr @_g)",
            "call void @bas_lset(ptr @_g, i64 3, ptr %5)",
        ))
    }

    @Test
    fun shouldSwapFixedAndVariableLengthStrings() {
        assertSwapsFixedAndVariable(SwapStatement(ineFixed("f", 5), INE_STR_S))
    }

    @Test
    fun shouldSwapVariableAndFixedLengthStrings() {
        assertSwapsFixedAndVariable(SwapStatement(INE_STR_S, ineFixed("f", 5)))
    }

    private fun assertSwapsFixedAndVariable(swap: SwapStatement) {
        val result = assembleProgram(cg, listOf(dimFixed("f", 5), swap))

        assertContains(result, listOf(
            "%4 = call ptr @bas_left_str_i64(ptr @_f, i64 5)",
            "%5 = call ptr @jcc_gc_register(ptr %4)",
            "%6 = load ptr, ptr @_s.do",
            "call void @bas_lset(ptr @_f, i64 5, ptr %6)",
            "store ptr %5, ptr @_s.do",
        ))
    }

    @Test
    fun shouldJustifyFixedLengthStringInPlace() {
        val rset = JustifyStatement(0, 0, JustifyStatement.Side.RIGHT, ineFixed("f", 5), SL_FOO)

        val result = assembleProgram(cg, listOf(dimFixed("f", 5), rset))

        assertContains(result, listOf("call void @bas_rset(ptr @_f, i64 5, ptr @"))
        assertNotContains(result, listOf("@bas_left_str_i64", ".gc.slot"))
    }

    @Test
    fun shouldJustifyRootedCopyOfVariableLengthString() {
        val lset = JustifyStatement(0, 0, JustifyStatement.Side.LEFT, INE_STR_S, SL_FOO)

        val result = assembleProgram(cg, listOf(lset))

        assertContains(result, listOf(
            "%4 = load ptr, ptr @_s.do",
            "%5 = call i64 @strlen(ptr %4)",
            "%6 = call ptr @bas_left_str_i64(ptr %4, i64 %5)",
            "%7 = call ptr @jcc_gc_register(ptr %6)",
            "store ptr %7, ptr %_.gc.slot.0",
            "call void @bas_lset(ptr %7, i64 %5, ptr @",
            "store ptr %7, ptr @_s.do",
        ))
    }

    @Test
    fun shouldLimitArgumentsOfMidStatement() {
        val mid = MidStatement(0, 0, ineFixed("f", 5), IDE_I64_A, IntegerLiteral(0, 0, 2), SL_FOO)

        val result = assembleProgram(cg, listOf(dimFixed("f", 5), mid))

        assertContains(result, listOf(
            "%5 = icmp sgt i64 %4, 32767",
            "%6 = select i1 %5, i64 -1, i64 %4",
            "call void @bas_mid_set(ptr @_f, i64 5, i64 %6, i64 2, ptr @",
        ))
    }

    @Test
    fun shouldPassLengthOfTargetInMidStatementWithoutLength() {
        val mid = MidStatement(0, 0, INE_STR_S, IntegerLiteral(0, 0, 2), null, SL_FOO)

        val result = assembleProgram(cg, listOf(mid))

        assertContains(result, listOf("call void @bas_mid_set(ptr %7, i64 %5, i64 2, i64 %5, ptr @"))
        assertNotContains(result, listOf("select"))
    }

    private fun ineFixed(name: String, length: Int) =
        IdentifierNameExpression(0, 0, Identifier(name, FixedStr.from(length)))

    private fun dimFixed(name: String, length: Int) =
        VariableDeclarationStatement(0, 0, listOf(Declaration(0, 0, name, FixedStr.from(length))), GLOBAL)
}
