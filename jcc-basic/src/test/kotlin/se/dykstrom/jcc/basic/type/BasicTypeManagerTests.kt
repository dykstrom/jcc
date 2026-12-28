package se.dykstrom.jcc.basic.type

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import se.dykstrom.jcc.common.ast.*
import se.dykstrom.jcc.common.error.SemanticsException
import se.dykstrom.jcc.common.functions.ExternalFunction
import se.dykstrom.jcc.common.functions.LibraryFunction
import se.dykstrom.jcc.common.symbols.SymbolTable
import se.dykstrom.jcc.common.types.*
import java.math.RoundingMode.HALF_EVEN
import java.util.*

class BasicTypeManagerTests {

    private val symbols = SymbolTable()

    private val typeManager = BasicTypeManager()

    @BeforeEach
    fun setUp() {
        // Define some functions for testing
        symbols.addFunction(FUN_IVAL_I64)
        symbols.addFunction(FUN_PAIR_F64_F64)
        symbols.addFunction(FUN_NOARGS)
        symbols.addFunction(FUN_FVAL_F64)
        symbols.addFunction(FUN_THREE_F64_I64_F64)
        // Function 'sum' is overloaded with different number of (and types of) arguments
        symbols.addFunction(FUN_SUM_F64)
        symbols.addFunction(FUN_SUM_I64)
        symbols.addFunction(FUN_SUM_I64_I64)
        symbols.addFunction(FUN_SUM_I64_I64_I64)
        // Function 'foo' is overloaded with different types of arguments
        symbols.addFunction(FUN_FOO_F64_I64)
        symbols.addFunction(FUN_FOO_I64_F64)
        // Function 'dims' takes a generic array as argument
        symbols.addFunction(FUN_DIMS_ARR)
    }

    @Test
    fun shouldBeAssignableFrom() {
        // You can assign any basic type to itself
        assertTrue(typeManager.isAssignableFrom(F64.INSTANCE, F64.INSTANCE))
        assertTrue(typeManager.isAssignableFrom(I64.INSTANCE, I64.INSTANCE))
        assertTrue(typeManager.isAssignableFrom(Str.INSTANCE, Str.INSTANCE))

        // You can assign numeric values even if they are not exactly the same type
        assertTrue(typeManager.isAssignableFrom(F64.INSTANCE, I64.INSTANCE))
        assertTrue(typeManager.isAssignableFrom(I64.INSTANCE, F64.INSTANCE))

        // You can assign strings of any fixed length, or of variable length, to each other
        assertTrue(typeManager.isAssignableFrom(FixedStr.from(5), FixedStr.from(5)))
        assertTrue(typeManager.isAssignableFrom(FixedStr.from(5), FixedStr.from(3)))
        assertTrue(typeManager.isAssignableFrom(FixedStr.from(5), Str.INSTANCE))
        assertTrue(typeManager.isAssignableFrom(Str.INSTANCE, FixedStr.from(5)))

        // You can assign any array to the generic array type
        assertTrue(typeManager.isAssignableFrom(Arr.INSTANCE, Arr.from(1, I64.INSTANCE)))
        assertTrue(typeManager.isAssignableFrom(Arr.INSTANCE, Arr.from(5, Str.INSTANCE)))
    }

    @Test
    fun shouldNotBeAssignableFrom() {
        assertFalse(typeManager.isAssignableFrom(F64.INSTANCE, ID_FUN_INTEGER.type()))
        assertFalse(typeManager.isAssignableFrom(F64.INSTANCE, Str.INSTANCE))
        assertFalse(typeManager.isAssignableFrom(I64.INSTANCE, ID_FUN_INTEGER.type()))
        assertFalse(typeManager.isAssignableFrom(I64.INSTANCE, Str.INSTANCE))
        assertFalse(typeManager.isAssignableFrom(Str.INSTANCE, F64.INSTANCE))
        assertFalse(typeManager.isAssignableFrom(Str.INSTANCE, ID_FUN_STRING.type()))
        assertFalse(typeManager.isAssignableFrom(Str.INSTANCE, I64.INSTANCE))
        assertFalse(typeManager.isAssignableFrom(FixedStr.from(5), I64.INSTANCE))
        assertFalse(typeManager.isAssignableFrom(F64.INSTANCE, FixedStr.from(5)))
        assertFalse(typeManager.isAssignableFrom(FixedStr.from(5), ID_FUN_STRING.type()))

        // You cannot assign the generic array type to any type of array
        assertFalse(typeManager.isAssignableFrom(Arr.from(5, Str.INSTANCE), Arr.INSTANCE))
        assertFalse(typeManager.isAssignableFrom(Arr.from(2, F64.INSTANCE), Arr.INSTANCE))

        // You cannot assign arrays of different types
        assertFalse(typeManager.isAssignableFrom(Arr.from(2, F64.INSTANCE), Arr.from(1, F64.INSTANCE)))
        assertFalse(typeManager.isAssignableFrom(Arr.from(2, F64.INSTANCE), Arr.from(2, I64.INSTANCE)))
    }

    // Type names:

    @Test
    fun shouldGetTypeNameOfScalarTypes() {
        assertEquals("double", typeManager.getTypeName(F64.INSTANCE))
        assertEquals("integer", typeManager.getTypeName(I64.INSTANCE))
        assertEquals("long", typeManager.getTypeName(I32.INSTANCE))
        assertEquals("single", typeManager.getTypeName(F32.INSTANCE))
        assertEquals("string", typeManager.getTypeName(Str.INSTANCE))
        assertEquals("string * 5", typeManager.getTypeName(FixedStr.from(5)))
    }

    @Test
    fun shouldGetTypeFromTypeName() {
        assertEquals(F64.INSTANCE, typeManager.getTypeFromName("double").get())
        assertEquals(I64.INSTANCE, typeManager.getTypeFromName("integer").get())
        assertEquals(I32.INSTANCE, typeManager.getTypeFromName("long").get())
        assertEquals(F32.INSTANCE, typeManager.getTypeFromName("single").get())
        assertEquals(Str.INSTANCE, typeManager.getTypeFromName("string").get())
    }

    @Test
    fun shouldGetTypeNameOfFunctionTypes() {
        assertEquals("function(integer)->double", typeManager.getTypeName(ID_FUN_FLOAT.type()))
        assertEquals("function(string)->integer", typeManager.getTypeName(ID_FUN_INTEGER.type()))
        assertEquals("function(integer, double)->string", typeManager.getTypeName(ID_FUN_STRING.type()))
    }

    @Test
    fun shouldGetTypeNameOfArrayTypes() {
        assertEquals("double[]", typeManager.getTypeName(Arr.from(1, F64.INSTANCE)))
        assertEquals("integer[]", typeManager.getTypeName(Arr.from(1, I64.INSTANCE)))
        assertEquals("string[]", typeManager.getTypeName(Arr.from(1, Str.INSTANCE)))
        assertEquals("string[][]", typeManager.getTypeName(Arr.from(2, Str.INSTANCE)))
        assertEquals("integer[][][]", typeManager.getTypeName(Arr.from(3, I64.INSTANCE)))
        assertEquals("T[]", typeManager.getTypeName(Arr.INSTANCE))
    }

    // Type by initial character:

    @Test
    fun shouldGetTypeByName() {
        // Variables starting with a, b, and c are floats
        typeManager.defineTypeByName(setOf('a', 'b', 'c'), F64.INSTANCE)
        // Variables starting with d and e are strings
        typeManager.defineTypeByName(setOf('d', 'e'), Str.INSTANCE)

        assertEquals(F64.INSTANCE, typeManager.getTypeByName("alfa").get())
        assertEquals(F64.INSTANCE, typeManager.getTypeByName("beta").get())
        assertEquals(F64.INSTANCE, typeManager.getTypeByName("charlie").get())
        assertEquals(Str.INSTANCE, typeManager.getTypeByName("delta").get())
        assertEquals(Str.INSTANCE, typeManager.getTypeByName("echo").get())

        assertFalse(typeManager.getTypeByName("foxtrot").isPresent)
    }

    @Test
    fun shouldGetTypeBySpecifier() {
        assertEquals(F64.INSTANCE, typeManager.getTypeByTypeSpecifier("foo#").get())
        assertEquals(I64.INSTANCE, typeManager.getTypeByTypeSpecifier("foo%").get())
        assertEquals(Str.INSTANCE, typeManager.getTypeByTypeSpecifier("foo$").get())
        assertEquals(F32.INSTANCE, typeManager.getTypeByTypeSpecifier("foo!").get())
        assertEquals(I32.INSTANCE, typeManager.getTypeByTypeSpecifier("foo&").get())

        assertFalse(typeManager.getTypeByTypeSpecifier("foo").isPresent)
    }

    // Casts:

    @Test
    fun shouldCastIntegerToFloat() {
        assertEquals(CastToFloatExpression(0, 0, I64_IDE, F32.INSTANCE), BasicTypeManager.castTo(I64_IDE, I64.INSTANCE, F32.INSTANCE))
        assertEquals(CastToFloatExpression(0, 0, I32_IDE, F64.INSTANCE), BasicTypeManager.castTo(I32_IDE, I32.INSTANCE, F64.INSTANCE))
    }

    @Test
    fun shouldCastFloatToIntegerWithRoundingOfSourceWidth() {
        assertEquals(
            CastToIntExpression(0, 0, RoundExpression(F64_IDE, HALF_EVEN), I32.INSTANCE),
            BasicTypeManager.castTo(F64_IDE, F64.INSTANCE, I32.INSTANCE)
        )
        assertEquals(
            CastToIntExpression(0, 0, RoundExpression(F32_IDE, HALF_EVEN), I64.INSTANCE),
            BasicTypeManager.castTo(F32_IDE, F32.INSTANCE, I64.INSTANCE)
        )
    }

    @Test
    fun shouldCastBetweenFloatWidths() {
        assertEquals(CastToFloatExpression(0, 0, F64_IDE, F32.INSTANCE), BasicTypeManager.castTo(F64_IDE, F64.INSTANCE, F32.INSTANCE))
        assertEquals(CastToFloatExpression(0, 0, F32_IDE, F64.INSTANCE), BasicTypeManager.castTo(F32_IDE, F32.INSTANCE, F64.INSTANCE))
    }

    @Test
    fun shouldCastBetweenIntegerWidths() {
        assertEquals(CastToIntExpression(0, 0, I64_IDE, I32.INSTANCE), BasicTypeManager.castTo(I64_IDE, I64.INSTANCE, I32.INSTANCE))
        assertEquals(CastToIntExpression(0, 0, I32_IDE, I64.INSTANCE), BasicTypeManager.castTo(I32_IDE, I32.INSTANCE, I64.INSTANCE))
    }

    @Test
    fun shouldNotCastWhenNoConversionIsNeeded() {
        assertEquals(F32_IDE, BasicTypeManager.castTo(F32_IDE, F32.INSTANCE, F32.INSTANCE))
        assertEquals(I32_IDE, BasicTypeManager.castTo(I32_IDE, I32.INSTANCE, I32.INSTANCE))
        assertEquals(STRING_IDE, BasicTypeManager.castTo(STRING_IDE, Str.INSTANCE, F64.INSTANCE))
        assertEquals(F64_IDE, BasicTypeManager.castTo(F64_IDE, F64.INSTANCE, Unknown.INSTANCE))
    }

    // Literals:

    @Test
    fun shouldGetStringFromStringLiteral() {
        assertEquals(Str.INSTANCE, typeManager.getType(STRING_LITERAL))
    }

    @Test
    fun shouldGetFloatFromFloatLiteral() {
        assertEquals(F64.INSTANCE, typeManager.getType(FLOAT_LITERAL))
    }

    @Test
    fun shouldGetIntegerFromIntegerLiteral() {
        assertEquals(I64.INSTANCE, typeManager.getType(INTEGER_LITERAL))
    }

    // Identifiers:

    @Test
    fun shouldGetStringFromStringIdentExpr() {
        assertEquals(Str.INSTANCE, typeManager.getType(STRING_IDE))
    }

    @Test
    fun shouldGetFloatFromFloatIdentExpr() {
        assertEquals(F64.INSTANCE, typeManager.getType(FLOAT_IDE))
    }

    @Test
    fun shouldGetIntegerFromIntegerIdentExpr() {
        assertEquals(I64.INSTANCE, typeManager.getType(INTEGER_IDE))
    }

    // Expressions:

    @Test
    fun testAddStrings() {
        assertEquals(Str.INSTANCE, typeManager.getType(ADD_STRINGS))
    }

    @Test
    fun testAddFloats() {
        assertEquals(F64.INSTANCE, typeManager.getType(ADD_FLOATS))
    }

    @Test
    fun testAddIntegers() {
        assertEquals(I64.INSTANCE, typeManager.getType(ADD_INTEGERS))
    }

    @Test
    fun testAddIntegersComplex() {
        assertEquals(I64.INSTANCE, typeManager.getType(ADD_INTEGERS_COMPLEX))
    }

    @Test
    fun testSubIntegers() {
        assertEquals(I64.INSTANCE, typeManager.getType(SUB_INTEGERS))
    }

    @Test
    fun testSubIntegersComplex() {
        assertEquals(I64.INSTANCE, typeManager.getType(SUB_INTEGERS_COMPLEX))
    }

    @Test
    fun shouldGetIntegerFromIntegerDivision() {
        assertEquals(I64.INSTANCE, typeManager.getType(IDIV_INTEGERS))
    }

    @Test
    fun shouldGetIntegerFromModulo() {
        assertEquals(I64.INSTANCE, typeManager.getType(MOD_INTEGERS))
    }

    @Test
    fun shouldGetIntegerFromAnd() {
        assertEquals(I64.INSTANCE, typeManager.getType(AND_INTEGERS))
    }

    @Test
    fun shouldGetIntegerFromXor() {
        assertEquals(I64.INSTANCE, typeManager.getType(XOR_INTEGERS))
    }

    @Test
    fun shouldGetIntegerFromComplexAnd() {
        assertEquals(I64.INSTANCE, typeManager.getType(AND_INTEGERS_COMPLEX))
    }

    @Test
    fun shouldGetIntegerFromIntegerRelational() {
        assertEquals(I64.INSTANCE, typeManager.getType(REL_INTEGERS))
    }

    @Test
    fun shouldGetIntegerFromStringRelational() {
        assertEquals(I64.INSTANCE, typeManager.getType(REL_STRINGS))
    }

    @Test
    fun shouldGetIntegerFromComplexRelational() {
        assertEquals(I64.INSTANCE, typeManager.getType(REL_COMPLEX))
    }

    @Test
    fun shouldGetIntegerFromNegativeIntegerExpression() {
        assertEquals(I64.INSTANCE, typeManager.getType(NEG_INTEGER))
    }

    @Test
    fun shouldGetFloatFromNegativeFloatExpression() {
        assertEquals(F64.INSTANCE, typeManager.getType(NEG_FLOAT))
    }

    @Test
    fun shouldGetFloatFromFloatFunction() {
        assertEquals(F64.INSTANCE, typeManager.getType(FLOAT_FCE))
    }

    @Test
    fun shouldGetIntegerFromIntegerFunction() {
        assertEquals(I64.INSTANCE, typeManager.getType(INTEGER_FCE))
    }

    @Test
    fun shouldGetStringFromStringFunction() {
        assertEquals(Str.INSTANCE, typeManager.getType(STRING_FCE))
    }

    @Test
    fun shouldGetIntegerFromAddIntegerWithFunction() {
        assertEquals(I64.INSTANCE, typeManager.getType(ADD_INTEGERS_FUNCTION))
    }

    // Type conversion integer -> float

    @Test
    fun shouldGetFloatFromAddIntegerFloat() {
        assertEquals(F64.INSTANCE, typeManager.getType(ADD_INTEGER_FLOAT))
    }

    @Test
    fun shouldGetFloatFromAddFloatInteger() {
        assertEquals(F64.INSTANCE, typeManager.getType(ADD_FLOAT_INTEGER))
    }

    // Resolving functions

    @Test
    fun shouldResolveFunctionWithExactArgs() {
        assertEquals(
            FUN_IVAL_I64,
            typeManager.resolveFunction(FUN_IVAL_I64.name, FUN_IVAL_I64.argTypes, symbols)
        )
        assertEquals(
            FUN_PAIR_F64_F64,
            typeManager.resolveFunction(FUN_PAIR_F64_F64.name, FUN_PAIR_F64_F64.argTypes, symbols)
        )
        assertEquals(
            FUN_NOARGS,
            typeManager.resolveFunction(FUN_NOARGS.name, FUN_NOARGS.argTypes, symbols)
        )
        assertEquals(FUN_SUM_F64, typeManager.resolveFunction("sum", FUN_SUM_F64.argTypes, symbols))
        assertEquals(FUN_SUM_I64, typeManager.resolveFunction("sum", FUN_SUM_I64.argTypes, symbols))
        assertEquals(FUN_SUM_I64_I64, typeManager.resolveFunction("sum", FUN_SUM_I64_I64.argTypes, symbols))
        assertEquals(FUN_SUM_I64_I64_I64, typeManager.resolveFunction("sum", FUN_SUM_I64_I64_I64.argTypes, symbols))
        assertEquals(FUN_FOO_F64_I64, typeManager.resolveFunction("foo", FUN_FOO_F64_I64.argTypes, symbols))
        assertEquals(FUN_FOO_I64_F64, typeManager.resolveFunction("foo", FUN_FOO_I64_F64.argTypes, symbols))
    }

    @Test
    fun shouldResolveFunctionWithOneCast() {
        assertEquals(FUN_FVAL_F64, typeManager.resolveFunction(FUN_FVAL_F64.name, listOf(I64.INSTANCE), symbols))
        assertEquals(
            FUN_IVAL_I64,
            typeManager.resolveFunction(FUN_IVAL_I64.name, listOf(F64.INSTANCE), symbols)
        )
        assertEquals(
            FUN_THREE_F64_I64_F64,
            typeManager.resolveFunction(FUN_THREE_F64_I64_F64.name, listOf(F64.INSTANCE, F64.INSTANCE, F64.INSTANCE), symbols)
        )
    }

    @Test
    fun shouldResolveFunctionWithTwoCasts() {
        assertEquals(
            FUN_PAIR_F64_F64,
            typeManager.resolveFunction(FUN_PAIR_F64_F64.name, listOf(I64.INSTANCE, I64.INSTANCE), symbols)
        )
        assertEquals(
            FUN_THREE_F64_I64_F64,
            typeManager.resolveFunction(FUN_THREE_F64_I64_F64.name, listOf(I64.INSTANCE, I64.INSTANCE, I64.INSTANCE), symbols)
        )
        assertEquals(
            FUN_SUM_I64_I64,
            typeManager.resolveFunction(FUN_SUM_I64_I64.name, listOf(F64.INSTANCE, F64.INSTANCE), symbols)
        )
    }

    @Test
    fun shouldResolveOverloadWithCheapestConversion() {
        // sum has a DOUBLE and an INTEGER overload: each needs one cast for a SINGLE or LONG argument
        assertEquals(FUN_SUM_F64, typeManager.resolveFunction("sum", listOf(F32.INSTANCE), symbols))
        assertEquals(FUN_SUM_I64, typeManager.resolveFunction("sum", listOf(I32.INSTANCE), symbols))
        // An integer converts to DOUBLE before SINGLE
        symbols.addFunction(FUN_FVAL_F32)
        assertEquals(FUN_FVAL_F64, typeManager.resolveFunction("fval", listOf(I64.INSTANCE), symbols))
        assertEquals(FUN_FVAL_F64, typeManager.resolveFunction("fval", listOf(I32.INSTANCE), symbols))
        assertEquals(FUN_FVAL_F32, typeManager.resolveFunction("fval", listOf(F32.INSTANCE), symbols))
    }

    @Test
    fun shouldResolveFloatArgumentToIntegerBeforeLong() {
        symbols.addFunction(FUN_IVAL_I32)
        assertEquals(FUN_IVAL_I64, typeManager.resolveFunction("ival", listOf(F32.INSTANCE), symbols))
        assertEquals(FUN_IVAL_I64, typeManager.resolveFunction("ival", listOf(F64.INSTANCE), symbols))
        assertEquals(FUN_IVAL_I32, typeManager.resolveFunction("ival", listOf(I32.INSTANCE), symbols))
    }

    @Test
    fun shouldResolveFunctionWithGenericArrayArg() {
        // Using the generic array type
        assertEquals(
            FUN_DIMS_ARR,
            typeManager.resolveFunction(FUN_DIMS_ARR.name, FUN_DIMS_ARR.argTypes, symbols)
        )
        // Using a specific array type
        assertEquals(
            FUN_DIMS_ARR,
            typeManager.resolveFunction(FUN_DIMS_ARR.name, listOf(Arr.from(1, F64.INSTANCE)), symbols)
        )
    }

    // Negative tests:

    @Test
    fun shouldNotResolveFloatFloatFunctionWithFloatString() {
        assertThrows<SemanticsException> {
            typeManager.resolveFunction(FUN_PAIR_F64_F64.name, listOf(F64.INSTANCE, Str.INSTANCE), symbols)
        }
    }

    @Test
    fun shouldNotResolveFunctionWithAmbiguousOverload() {
        assertThrows<SemanticsException> {
            typeManager.resolveFunction("foo", listOf(I64.INSTANCE, I64.INSTANCE), symbols)
        }
    }

    @Test
    fun shouldGetUnknownTypeFromOperandsThatDoNotFit() {
        assertEquals(Unknown.INSTANCE, typeManager.getType(ADD_STRING_FLOAT))
        assertEquals(Unknown.INSTANCE, typeManager.getType(ADD_STRING_INTEGER))
        assertEquals(Unknown.INSTANCE, typeManager.getType(ADD_INTEGER_STRING))
        assertEquals(Unknown.INSTANCE, typeManager.getType(SUB_STRINGS))
        assertEquals(Unknown.INSTANCE, typeManager.getType(SUB_STRING_INTEGER))
        assertEquals(Unknown.INSTANCE, typeManager.getType(IDIV_STRING_INTEGER))
        assertEquals(Unknown.INSTANCE, typeManager.getType(MOD_STRING_INTEGER))
    }

    companion object {

        private fun libraryFunction(name: String, argTypes: List<Type>, returnType: Type) =
            LibraryFunction(name, argTypes, returnType, ExternalFunction(""))

        private val ID_INTEGER = Identifier("integer", I64.INSTANCE)
        private val ID_FLOAT = Identifier("float", F64.INSTANCE)
        private val ID_STRING = Identifier("string", Str.INSTANCE)

        private val FUN_NOARGS = libraryFunction("noargs$", listOf(), Str.INSTANCE)
        private val FUN_IVAL_I32 = libraryFunction("ival", listOf(I32.INSTANCE), I32.INSTANCE)
        private val FUN_IVAL_I64 = libraryFunction("ival", listOf(I64.INSTANCE), I64.INSTANCE)
        private val FUN_FVAL_F32 = libraryFunction("fval", listOf(F32.INSTANCE), F32.INSTANCE)
        private val FUN_FVAL_F64 = libraryFunction("fval", listOf(F64.INSTANCE), F64.INSTANCE)
        private val FUN_PAIR_F64_F64 = libraryFunction("pair", listOf(F64.INSTANCE, F64.INSTANCE), F64.INSTANCE)
        private val FUN_SUM_F64 = libraryFunction("sum", listOf(F64.INSTANCE), F64.INSTANCE)
        private val FUN_SUM_I64 = libraryFunction("sum", listOf(I64.INSTANCE), I64.INSTANCE)
        private val FUN_SUM_I64_I64 = libraryFunction("sum", listOf(I64.INSTANCE, I64.INSTANCE), I64.INSTANCE)
        private val FUN_SUM_I64_I64_I64 = libraryFunction("sum", listOf(I64.INSTANCE, I64.INSTANCE, I64.INSTANCE), I64.INSTANCE)
        private val FUN_FOO_F64_I64 = libraryFunction("foo", listOf(F64.INSTANCE, I64.INSTANCE), I64.INSTANCE)
        private val FUN_FOO_I64_F64 = libraryFunction("foo", listOf(I64.INSTANCE, F64.INSTANCE), I64.INSTANCE)
        private val FUN_THREE_F64_I64_F64 = libraryFunction("three", listOf(F64.INSTANCE, I64.INSTANCE, F64.INSTANCE), I64.INSTANCE)
        private val FUN_DIMS_ARR = libraryFunction("dims", listOf(Arr.INSTANCE), I64.INSTANCE)

        private val ID_FUN_FLOAT = Identifier("floatf", Fun.from(listOf(I64.INSTANCE), F64.INSTANCE))
        private val ID_FUN_INTEGER = Identifier("integerf", Fun.from(listOf(Str.INSTANCE), I64.INSTANCE))
        private val ID_FUN_STRING = Identifier("stringf", Fun.from(listOf(I64.INSTANCE, F64.INSTANCE), Str.INSTANCE))

        private val FLOAT_LITERAL = FloatLiteral(0, 0, "5.7")
        private val INTEGER_LITERAL = IntegerLiteral(0, 0, "5")
        private val STRING_LITERAL = StringLiteral(0, 0, "value")

        private val FLOAT_IDE = IdentifierDerefExpression(0, 0, ID_FLOAT)
        private val INTEGER_IDE = IdentifierDerefExpression(0, 0, ID_INTEGER)
        private val F32_IDE = IdentifierDerefExpression(0, 0, Identifier("x!", F32.INSTANCE))
        private val F64_IDE = IdentifierDerefExpression(0, 0, Identifier("x#", F64.INSTANCE))
        private val I32_IDE = IdentifierDerefExpression(0, 0, Identifier("n&", I32.INSTANCE))
        private val I64_IDE = IdentifierDerefExpression(0, 0, Identifier("n%", I64.INSTANCE))

        private val STRING_IDE = IdentifierDerefExpression(0, 0, ID_STRING)

        private val FLOAT_FCE = FunctionCallExpression(0, 0, ID_FUN_FLOAT, Collections.emptyList())
        private val INTEGER_FCE = FunctionCallExpression(0, 0, ID_FUN_INTEGER, Collections.emptyList())
        private val STRING_FCE = FunctionCallExpression(0, 0, ID_FUN_STRING, Collections.emptyList())

        private val ADD_FLOATS = AddExpression(0, 0, FLOAT_LITERAL, FLOAT_IDE)

        private val ADD_INTEGERS = AddExpression(0, 0, INTEGER_LITERAL, INTEGER_IDE)
        private val ADD_INTEGERS_COMPLEX =
            AddExpression(0, 0, INTEGER_LITERAL, AddExpression(0, 0, INTEGER_IDE, INTEGER_IDE))
        private val ADD_INTEGERS_FUNCTION =
            AddExpression(0, 0, INTEGER_FCE, AddExpression(0, 0, INTEGER_IDE, INTEGER_FCE))

        private val ADD_STRINGS = AddExpression(0, 0, STRING_LITERAL, STRING_IDE)

        private val ADD_FLOAT_INTEGER = AddExpression(0, 0, FLOAT_LITERAL, INTEGER_LITERAL)
        private val ADD_INTEGER_FLOAT = AddExpression(0, 0, INTEGER_LITERAL, FLOAT_LITERAL)
        private val ADD_STRING_INTEGER = AddExpression(0, 0, STRING_LITERAL, INTEGER_LITERAL)
        private val ADD_STRING_FLOAT = AddExpression(0, 0, STRING_LITERAL, FLOAT_LITERAL)
        private val ADD_INTEGER_STRING = AddExpression(0, 0, INTEGER_LITERAL, STRING_LITERAL)

        private val SUB_INTEGERS = SubExpression(0, 0, INTEGER_LITERAL, INTEGER_IDE)
        private val SUB_INTEGERS_COMPLEX =
            SubExpression(0, 0, INTEGER_LITERAL, SubExpression(0, 0, INTEGER_IDE, INTEGER_IDE))

        private val SUB_STRINGS = SubExpression(0, 0, STRING_IDE, STRING_LITERAL)
        private val SUB_STRING_INTEGER = SubExpression(0, 0, STRING_IDE, INTEGER_IDE)

        private val IDIV_INTEGERS = IDivExpression(0, 0, INTEGER_LITERAL, INTEGER_IDE)
        private val IDIV_STRING_INTEGER = IDivExpression(0, 0, STRING_IDE, INTEGER_IDE)

        private val MOD_INTEGERS = ModExpression(0, 0, INTEGER_LITERAL, INTEGER_IDE)
        private val MOD_STRING_INTEGER = ModExpression(0, 0, STRING_IDE, INTEGER_IDE)

        private val AND_INTEGERS = AndExpression(0, 0, INTEGER_LITERAL, INTEGER_IDE)
        private val AND_INTEGERS_COMPLEX =
            AndExpression(0, 0, INTEGER_LITERAL, AndExpression(0, 0, INTEGER_IDE, INTEGER_IDE))
        private val XOR_INTEGERS = XorExpression(0, 0, INTEGER_LITERAL, INTEGER_IDE)

        private val REL_INTEGERS = EqualExpression(0, 0, INTEGER_IDE, INTEGER_LITERAL)
        private val REL_STRINGS = NotEqualExpression(0, 0, STRING_IDE, STRING_LITERAL)
        private val REL_COMPLEX = AndExpression(0, 0, EqualExpression(0, 0, INTEGER_IDE, INTEGER_LITERAL), INTEGER_IDE)

        private val NEG_INTEGER = NegateExpression(0, 0, AddExpression(0, 0, INTEGER_IDE, INTEGER_LITERAL))
        private val NEG_FLOAT = NegateExpression(0, 0, FLOAT_IDE)
    }
}