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

package se.dykstrom.jcc.basic.type;

import se.dykstrom.jcc.common.ast.CastToFloatExpression;
import se.dykstrom.jcc.common.ast.CastToIntExpression;
import se.dykstrom.jcc.common.ast.Expression;
import se.dykstrom.jcc.common.ast.RelationalExpression;
import se.dykstrom.jcc.common.ast.RoundExpression;
import se.dykstrom.jcc.common.compiler.AbstractTypeManager;
import se.dykstrom.jcc.common.types.*;

import java.util.*;
import java.util.stream.IntStream;

import static java.math.RoundingMode.HALF_EVEN;
import static java.util.stream.Collectors.joining;

/**
 * Manages the types in the Basic language.
 *
 * @author Johan Dykstrom
 */
public class BasicTypeManager extends AbstractTypeManager {

    private final Map<Character, Type> identifierTypes = new HashMap<>();

    public BasicTypeManager() {
        typeToName.put(F32.INSTANCE, "single");
        typeToName.put(F64.INSTANCE, "double");
        typeToName.put(I32.INSTANCE, "long");
        typeToName.put(I64.INSTANCE, "integer");
        typeToName.put(Str.INSTANCE, "string");
        typeToName.forEach((key, value) -> nameToType.put(value, key));
    }
    
    @Override
    public String getTypeName(final Type type) {
        if (type.isUnknown()) {
            return type.getName();
        } else if (typeToName.containsKey(type)) {
            return typeToName.get(type);
        } else if (type instanceof FixedStr fixedStr) {
            return getTypeName(Str.INSTANCE) + " * " + fixedStr.getLength();
        } else if (type instanceof Arr array) {
            if (array == Arr.INSTANCE) {
                return "T[]";
            } else {
                return getTypeName(array.getElementType()) + getBrackets(array.getDimensions());
            }
        } else if (type instanceof Fun function) {
            return "function(" + getArgTypeNames(function.getArgTypes()) + ")->" + getTypeName(function.getReturnType());
        }
        throw new IllegalArgumentException("unknown type: " + type.getName());
    }

    private String getBrackets(int dimensions) {
        return IntStream.range(0, dimensions).mapToObj(i -> "[]").collect(joining());
    }

    private String getArgTypeNames(List<Type> argTypes) {
        return argTypes.stream().map(this::getTypeName).collect(joining(", "));
    }

    @Override
    protected boolean isKnownAssignableFrom(final Type thisType, final Type thatType) {
        if (thatType instanceof Fun) {
            return false;
        } else if (thisType == Arr.INSTANCE && thatType instanceof Arr) {
            // All arrays are assignable to an array of the generic array type
            return true;
        } else if (isString(thisType) && isString(thatType)) {
            // A value is padded or truncated to the length of a fixed-length string
            return true;
        }
        return thisType.equals(thatType) || thisType instanceof NumericType && thatType instanceof NumericType;
    }

    private static boolean isString(final Type type) {
        return type instanceof Str || type instanceof FixedStr;
    }

    /**
     * Returns the cost of converting an argument to a numeric parameter, so that overload
     * resolution picks the conversion that loses the least. From cheapest: a wider type of the
     * same kind, an integer to DOUBLE, an integer to SINGLE, a narrower type of the same kind, a
     * float to INTEGER, and a float to LONG.
     */
    @Override
    protected int castCost(final Type formalType, final Type actualType) {
        if (formalType instanceof NumericType formal && actualType instanceof NumericType actual) {
            if (formal.isInteger() == actual.isInteger()) {
                return (formal.bits() > actual.bits()) ? 1 : 4;
            } else if (actual.isInteger()) {
                return (formal instanceof F64) ? 2 : 3;
            } else {
                return (formal instanceof I64) ? 5 : 6;
            }
        }
        return super.castCost(formalType, actualType);
    }

    @Override
    public Type getType(final Expression expression) {
        if (expression instanceof RelationalExpression) {
            return I64.INSTANCE;
        } else {
            return super.getType(expression);
        }
    }

    /**
     * Returns true if converting a value from the source type to the target type can lose information:
     * a float to an integer, or a number to a narrower number of the same kind.
     */
    public boolean isLossyConversion(final Type sourceType, final Type targetType) {
        if (sourceType instanceof NumericType source && targetType instanceof NumericType target) {
            if (source.isFloat() && target.isInteger()) {
                return true;
            }
            return source.isInteger() == target.isInteger() && source.bits() > target.bits();
        }
        return false;
    }

    /**
     * Returns true if {@code type} holds the integer {@code value} exactly.
     */
    public static boolean holdsExactly(final Type type, final long value) {
        if (type instanceof F32) {
            return (long) (float) value == value;
        } else if (type instanceof I32) {
            return value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE;
        }
        return type instanceof I64 || type instanceof F64;
    }

    /**
     * Returns {@code expression} converted from {@code sourceType} to {@code destinationType}, by an
     * explicit cast node, so that code generation only has to lower the cast it sees (issue #52).
     * A float becomes an integer by rounding to nearest, ties to even, as in QuickBASIC 4.5. A
     * narrower integer type wraps. Returns {@code expression} unchanged when no conversion is needed.
     */
    public static Expression castTo(final Expression expression, final Type sourceType, final Type destinationType) {
        if (sourceType.equals(destinationType) || !sourceType.isNumber() || !destinationType.isNumber()) {
            return expression;
        }
        final int line = expression.line();
        final int column = expression.column();
        if (destinationType.isFloat()) {
            return new CastToFloatExpression(line, column, expression, destinationType);
        }
        if (sourceType.isFloat()) {
            return new CastToIntExpression(line, column, new RoundExpression(expression, HALF_EVEN), destinationType);
        }
        return new CastToIntExpression(line, column, expression, destinationType);
    }

    /**
     * Defines identifiers starting with one of {@code letters} to be of the given type.
     *
     * @param letters A set of letters that start identifiers of the given type.
     * @param type The type to associate with the letters.
     */
    public void defineTypeByName(Set<Character> letters, Type type) {
        letters.forEach(c -> identifierTypes.put(c, type));
    }

    /**
     * Returns the type of the identifier with the given name,
     * or an empty optional if the identifier name does not imply
     * a specific type.
     */
    public Optional<Type> getTypeByName(final String name) {
        return Optional.ofNullable(identifierTypes.get(name.charAt(0)));
    }

    /**
     * Returns the optional type of the identifier with the given name,
     * using only the type specifier to determine the type. If there is no
     * type specifier, this method will return an empty optional. You cannot
     * use this method to reliably find out the identifier type, only to
     * find out what the type specifier says.
     */
    public Optional<Type> getTypeByTypeSpecifier(final String name) {
        if (name.endsWith("%")) {
            return Optional.of(I64.INSTANCE);
        } else if (name.endsWith("$")) {
            return Optional.of(Str.INSTANCE);
        } else if (name.endsWith("#")) {
            return Optional.of(F64.INSTANCE);
        } else if (name.endsWith("!")) {
            return Optional.of(F32.INSTANCE);
        } else if (name.endsWith("&")) {
            return Optional.of(I32.INSTANCE);
        } else {
            return Optional.empty();
        }
    }
}
