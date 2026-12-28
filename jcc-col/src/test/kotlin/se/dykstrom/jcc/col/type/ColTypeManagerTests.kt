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

package se.dykstrom.jcc.col.type

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import se.dykstrom.jcc.common.ast.FloatLiteral.FL_F64_1_0
import se.dykstrom.jcc.common.types.F64
import se.dykstrom.jcc.common.types.F32
import se.dykstrom.jcc.common.ast.FloatLiteral
import se.dykstrom.jcc.common.ast.DivExpression
import se.dykstrom.jcc.col.ColTests.Companion.FUN_F64_TO_I64
import se.dykstrom.jcc.col.ColTests.Companion.FUN_I64_TO_I64
import se.dykstrom.jcc.col.ColTests.Companion.FUN_TO_I64
import se.dykstrom.jcc.col.ColTests.Companion.IL_17
import se.dykstrom.jcc.col.ColTests.Companion.IL_18
import se.dykstrom.jcc.col.ColTests.Companion.IL_5
import se.dykstrom.jcc.col.compiler.ColSymbols.BF_ABS_I64
import se.dykstrom.jcc.common.ast.*
import se.dykstrom.jcc.common.ast.IntegerLiteral.*
import se.dykstrom.jcc.common.error.SemanticsException
import se.dykstrom.jcc.common.functions.ReferenceFunction
import se.dykstrom.jcc.common.functions.UserDefinedFunction
import se.dykstrom.jcc.common.symbols.SymbolTable
import se.dykstrom.jcc.common.types.*

class ColTypeManagerTests {

    private val symbols = SymbolTable()

    private val typeManager = ColTypeManager()

    private val stringA = StringLiteral(0, 0, "a")
    private val stringB = StringLiteral(0, 0, "b")
    private val oneI128 = IntegerLiteral(0, 0, "1", I128.INSTANCE)

    private val funFoo1 = UserDefinedFunction("foo", listOf("f"), listOf(FUN_I64_TO_I64), I64.INSTANCE)
    private val funFoo2 = UserDefinedFunction("foo", listOf("f"), listOf(I64.INSTANCE), I64.INSTANCE)
    private val funFoo3 = UserDefinedFunction("foo", listOf("f"), listOf(FUN_F64_TO_I64), I64.INSTANCE)

    @Test
    fun shouldGetTypeNameOfScalarTypes() {
        assertEquals("bool", typeManager.getTypeName(Bool.INSTANCE))
        assertEquals("f32", typeManager.getTypeName(F32.INSTANCE))
        assertEquals("f64", typeManager.getTypeName(F64.INSTANCE))
        assertEquals("i32", typeManager.getTypeName(I32.INSTANCE))
        assertEquals("i64", typeManager.getTypeName(I64.INSTANCE))
        assertEquals("i128", typeManager.getTypeName(I128.INSTANCE))
        assertEquals("string", typeManager.getTypeName(Str.INSTANCE))
    }

    @Test
    fun shouldFindPredefinedTypes() {
        assertEquals(Bool.INSTANCE, typeManager.getTypeFromName("bool").get())
        assertEquals(F32.INSTANCE, typeManager.getTypeFromName("f32").get())
        assertEquals(F64.INSTANCE, typeManager.getTypeFromName("f64").get())
        assertEquals(I64.INSTANCE, typeManager.getTypeFromName("i64").get())
        assertEquals(I32.INSTANCE, typeManager.getTypeFromName("i32").get())
        assertEquals(I128.INSTANCE, typeManager.getTypeFromName("i128").get())
        assertEquals(Str.INSTANCE, typeManager.getTypeFromName("string").get())
    }

    @Test
    fun shouldGetTypeFromIntegerLiteral() {
        assertEquals(I32.INSTANCE, typeManager.getType(ZERO_I32))
        assertEquals(I64.INSTANCE, typeManager.getType(ZERO))
        assertEquals(I128.INSTANCE, typeManager.getType(oneI128))
    }

    @Test
    fun shouldGetBoolFromRelationalExpression() {
        assertEquals(Bool.INSTANCE, typeManager.getType(LessExpression(IL_5, IL_5)))
    }

    @Test
    fun shouldGetSameTypeFromAddition() {
        assertEquals(F64.INSTANCE, typeManager.getType(AddExpression(FL_F64_1_0, FL_F64_1_0)))
        assertEquals(I32.INSTANCE, typeManager.getType(AddExpression(ZERO_I32, ZERO_I32)))
        assertEquals(I64.INSTANCE, typeManager.getType(AddExpression(ZERO, ZERO)))
        assertEquals(I128.INSTANCE, typeManager.getType(AddExpression(oneI128, oneI128)))
    }

    @Test
    fun shouldGetStringFromConcatenation() {
        assertEquals(Str.INSTANCE, typeManager.getType(AddExpression(stringA, stringB)))
    }

    @Test
    fun shouldAssignStringOnlyFromString() {
        assertTrue { typeManager.isAssignableFrom(Str.INSTANCE, Str.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(Str.INSTANCE, I64.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(Str.INSTANCE, F64.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(Str.INSTANCE, Bool.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(I64.INSTANCE, Str.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(F64.INSTANCE, Str.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(Bool.INSTANCE, Str.INSTANCE) }
    }

    @Test
    fun shouldAssignIntegerOnlyFromNarrowerInteger() {
        val integers = listOf(I32.INSTANCE, I64.INSTANCE, I128.INSTANCE)
        integers.forEachIndexed { to, target ->
            integers.forEachIndexed { from, source ->
                // Widening and the same type are assignable, and narrowing is not
                assertEquals(from <= to, typeManager.isAssignableFrom(target, source), "$target from $source")
            }
            // No implicit conversion crosses between integers and floats in either direction
            assertFalse { typeManager.isAssignableFrom(target, F32.INSTANCE) }
            assertFalse { typeManager.isAssignableFrom(target, F64.INSTANCE) }
            assertFalse { typeManager.isAssignableFrom(F64.INSTANCE, target) }
        }
    }

    @Test
    fun shouldAssignFloatOnlyFromNarrowerFloat() {
        // Float widening is assignable, exactly as integer widening is
        assertTrue { typeManager.isAssignableFrom(F64.INSTANCE, F32.INSTANCE) }
        assertTrue { typeManager.isAssignableFrom(F64.INSTANCE, F64.INSTANCE) }
        assertTrue { typeManager.isAssignableFrom(F32.INSTANCE, F32.INSTANCE) }
        // Narrowing loses data, so it stays an error
        assertFalse { typeManager.isAssignableFrom(F32.INSTANCE, F64.INSTANCE) }
        // No implicit conversion crosses between integers and floats in either direction
        assertFalse { typeManager.isAssignableFrom(F64.INSTANCE, I32.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(I64.INSTANCE, F32.INSTANCE) }
    }

    @Test
    fun shouldGetTypeNameOfOpaqueType() {
        assertEquals("Meters", typeManager.getTypeName(Opaque("Meters", F64.INSTANCE)))
    }

    @Test
    fun shouldAssignOpaqueTypeOnlyFromSameOpaqueType() {
        val meters = Opaque("Meters", F64.INSTANCE)
        val feet = Opaque("Feet", F64.INSTANCE)
        val id = Opaque("Id", I64.INSTANCE)

        assertTrue { typeManager.isAssignableFrom(meters, meters) }
        assertTrue { typeManager.isAssignableFrom(meters, Opaque("Meters", F64.INSTANCE)) }
        // An opaque type and its underlying type are distinct in both directions
        assertFalse { typeManager.isAssignableFrom(meters, F64.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(F64.INSTANCE, meters) }
        // Two opaque types over the same underlying type are distinct
        assertFalse { typeManager.isAssignableFrom(meters, feet) }
        assertFalse { typeManager.isAssignableFrom(feet, meters) }
        // Widening does not reach into an opaque type
        assertFalse { typeManager.isAssignableFrom(meters, F32.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(id, I32.INSTANCE) }
        assertFalse { typeManager.isAssignableFrom(I64.INSTANCE, id) }
    }

    @Test
    fun shouldGetTypeOfInheritedOpaqueOperators() {
        val meters = Opaque("Meters", F64.INSTANCE)
        val name = Opaque("Name", Str.INSTANCE)
        val m = IdentifierDerefExpression(0, 0, Identifier("m", meters))
        val n = IdentifierDerefExpression(0, 0, Identifier("n", name))

        assertEquals(meters, typeManager.getType(AddExpression(m, m)))
        assertEquals(meters, typeManager.getType(SubExpression(m, m)))
        assertEquals(name, typeManager.getType(AddExpression(n, n)))
        assertEquals(Bool.INSTANCE, typeManager.getType(LessExpression(m, m)))
        assertEquals(Bool.INSTANCE, typeManager.getType(EqualExpression(n, n)))
    }

    @Test
    fun shouldGetUnknownTypeOfRejectedOpaqueOperators() {
        val meters = Opaque("Meters", F64.INSTANCE)
        val m = IdentifierDerefExpression(0, 0, Identifier("m", meters))
        val n = IdentifierDerefExpression(0, 0, Identifier("n", Opaque("Name", Str.INSTANCE)))
        val b = IdentifierDerefExpression(0, 0, Identifier("b", Opaque("Flag", Bool.INSTANCE)))
        val f = IdentifierDerefExpression(0, 0, Identifier("f", Opaque("Feet", F64.INSTANCE)))

        assertEquals(Unknown.INSTANCE, typeManager.getType(MulExpression(m, m)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(AddExpression(b, b)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(SubExpression(n, n)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(AddExpression(m, f)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(AddExpression(m, FL_F64_1_0)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(AddExpression(FL_F64_1_0, m)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(NegateExpression(m)))
    }

    @Test
    fun shouldDivideInLargerFloatType() {
        val f32 = FloatLiteral(0, 0, "1.0", F32.INSTANCE)
        assertEquals(F32.INSTANCE, typeManager.getType(DivExpression(f32, f32)))
        assertEquals(F64.INSTANCE, typeManager.getType(DivExpression(f32, FL_F64_1_0)))
        assertEquals(F64.INSTANCE, typeManager.getType(DivExpression(FL_F64_1_0, FL_F64_1_0)))
    }

    @Test
    fun shouldGetUnknownTypeOfRejectedNumericOperands() {
        // COL rejects mixed integer and float operands, and '/' on integers
        assertEquals(Unknown.INSTANCE, typeManager.getType(AddExpression(ONE, FL_F64_1_0)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(MulExpression(FL_F64_1_0, ONE)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(DivExpression(ONE, ONE)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(DivExpression(ONE, FL_F64_1_0)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(AddExpression(oneI128, FL_F64_1_0)))
        assertEquals(Unknown.INSTANCE, typeManager.getType(DivExpression(oneI128, oneI128)))
    }

    @Test
    fun shouldPromoteToWiderInteger() {
        assertEquals(I64.INSTANCE, typeManager.getType(AddExpression(ZERO, ZERO_I32)))
        assertEquals(I64.INSTANCE, typeManager.getType(IDivExpression(ONE, ONE_I32)))
        assertEquals(I128.INSTANCE, typeManager.getType(AddExpression(ONE, oneI128)))
        assertEquals(I128.INSTANCE, typeManager.getType(IDivExpression(oneI128, ONE_I32)))
    }

    @Test
    fun shouldDefineType() {
        // Given
        assertTrue { typeManager.getTypeFromName("foo").isEmpty }

        // When
        typeManager.defineTypeName("foo", I64.INSTANCE)

        // Then
        assertEquals(I64.INSTANCE, typeManager.getTypeFromName("foo").get())
    }

    @Test
    fun shouldResolveFunctionWithFunctionArg() {
        // Given
        symbols.addFunction(funFoo1)
        symbols.addFunction(funFoo2)

        // When
        val resolvedFunction = typeManager.resolveFunction(funFoo1.name, funFoo1.argTypes, symbols)

        // Then
        assertEquals(funFoo1, resolvedFunction)
    }

    @Test
    fun shouldResolveFunctionWithFunctionArgUsingTypeInference() {
        // Given
        symbols.addFunction(funFoo1)
        symbols.addFunction(funFoo2)
        val argTypes = listOf(AmbiguousType(setOf(FUN_F64_TO_I64, FUN_I64_TO_I64)))

        // When
        val resolvedFunction = typeManager.resolveFunction(funFoo1.name, argTypes, symbols)

        // Then
        assertEquals(funFoo1, resolvedFunction)
    }

    @Test
    fun shouldNotResolveFunctionWithAmbiguousFunctionTypes() {
        // Given
        symbols.addFunction(funFoo1) // Possible match: foo(f as (i64) -> i64) -> i64
        symbols.addFunction(funFoo2)
        symbols.addFunction(funFoo3) // Possible match: foo(f as (f64) -> i64) -> i64
        val argTypes = listOf(AmbiguousType(setOf(FUN_F64_TO_I64, FUN_I64_TO_I64)))

        // When
        val exception = assertThrows<SemanticsException> {
            typeManager.resolveFunction(funFoo1.name, argTypes, symbols)
        }

        // Then
        assertTrue(exception.message?.contains("ambiguous function call") ?: false)
    }

    @Test
    fun shouldResolveFunctionStoredInParameter() {
        // Given
        val name = "foo"
        val funFoo4 = ReferenceFunction(name, FUN_I64_TO_I64.argTypes, FUN_I64_TO_I64.returnType)
        val varFoo = Identifier(name, FUN_I64_TO_I64)
        symbols.addFunction(funFoo1)
        // Do not add funFoo4 itself, just a parameter that matches with it
        symbols.addParameter(varFoo)

        // When
        val resolvedFunFoo = typeManager.resolveFunction(name, funFoo1.argTypes, symbols)
        val resolvedVarFoo = typeManager.resolveFunction(name, funFoo4.argTypes, symbols)

        // Then
        assertEquals(funFoo1, resolvedFunFoo)
        assertEquals(funFoo4, resolvedVarFoo)
    }

    @Test
    fun shouldResolveArguments() {
        // Given
        val funCallAbs = FunctionCallExpression(0, 0, BF_ABS_I64.identifier, listOf(IL_18))
        val ideAbs = IdentifierDerefExpression(0, 0, BF_ABS_I64.identifier)
        val atSum = AmbiguousType(setOf(FUN_TO_I64, FUN_I64_TO_I64))
        val ideAmbiguousSum = IdentifierDerefExpression(0, 0, Identifier("sum", atSum))
        val ideResolvedSum = IdentifierDerefExpression(0, 0, Identifier("sum", FUN_TO_I64))

        val originalArgs = listOf(IL_17, FL_F64_1_0, funCallAbs, ideAbs, ideAmbiguousSum)
        val formalArgTypes = listOf(I64.INSTANCE, F64.INSTANCE, I64.INSTANCE, FUN_I64_TO_I64, FUN_TO_I64)
        val expectedArgs = listOf(IL_17, FL_F64_1_0, funCallAbs, ideAbs, ideResolvedSum)

        // When
        val resolvedArgs = typeManager.resolveArgs(originalArgs, formalArgTypes)

        // Then
        assertEquals(expectedArgs, resolvedArgs)
    }
}
