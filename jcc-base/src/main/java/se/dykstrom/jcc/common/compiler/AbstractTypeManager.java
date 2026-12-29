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

package se.dykstrom.jcc.common.compiler;

import se.dykstrom.jcc.common.ast.*;
import se.dykstrom.jcc.common.error.AmbiguousException;
import se.dykstrom.jcc.common.error.SemanticsException;
import se.dykstrom.jcc.common.error.UndefinedException;
import se.dykstrom.jcc.common.functions.Function;
import se.dykstrom.jcc.common.functions.ReferenceFunction;
import se.dykstrom.jcc.common.symbols.SymbolTable;
import se.dykstrom.jcc.common.types.*;

import java.util.*;

import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toList;

/**
 * Abstract base class for all type managers.
 *
 * @author Johan Dykstrom
 */
public abstract class AbstractTypeManager implements TypeManager {

    protected final Map<Type, String> typeToName = new HashMap<>();
    protected final Map<String, Type> nameToType = new HashMap<>();

    /**
     * Returns true if actualType can be promoted to expectedType without any data loss.
     */
    public static boolean canPromote(final Type actualType, final Type expectedType) {
        if ((actualType instanceof IntegerType at) && (expectedType instanceof IntegerType et)) {
            return at.bits() < et.bits();
        }
        if ((actualType instanceof FloatType at) && (expectedType instanceof FloatType et)) {
            return at.bits() < et.bits();
        }
        return false;
    }

    /**
     * Returns the given expression wrapped in a cast expression that casts the original expression
     * to the given destination type.
     */
    public static Expression promote(final Expression expression, final Type destinationType) {
        if (destinationType.isFloat()) {
            return new CastToFloatExpression(expression.line(), expression.column(), expression, destinationType);
        }
        if (destinationType.isInteger()) {
            return new CastToIntExpression(expression.line(), expression.column(), expression, destinationType);
        }
        throw new IllegalArgumentException("cannot promote expression '" + expression + "' to type " + destinationType);
    }

    /**
     * Returns the given expression wrapped in a cast to expectedType if its type merely widens to
     * that type, and unchanged otherwise. This makes an implicit widening explicit in the AST, which
     * is what the code generators need: they lower whatever operand an expression evaluates to, so a
     * value left at its own narrower type would be emitted where the wider type is required.
     *
     * @param expression The expression to promote.
     * @param actualType The type of {@code expression}.
     * @param expectedType The type the expression is required to have.
     */
    public static Expression promoteIfPossible(final Expression expression,
                                               final Type actualType,
                                               final Type expectedType) {
        return canPromote(actualType, expectedType) ? promote(expression, expectedType) : expression;
    }

    /**
     * Accepts an assignment involving a type that could not be determined, and asks the language
     * about every other one. An unknown type means the expression has already been reported, and
     * a second message about the type the compiler fell back to would name a mistake the program
     * does not contain.
     */
    @Override
    public final boolean isAssignableFrom(final Type thisType, final Type thatType) {
        // A null type is the failed call that has no type at all, and is left to the language:
        // no overload can match it, which is what keeps the inner failure the only message
        return isUnknown(thisType) || isUnknown(thatType) || isKnownAssignableFrom(thisType, thatType);
    }

    private static boolean isUnknown(final Type type) {
        return type != null && type.isUnknown();
    }

    /**
     * Returns whether the given type is missing, that is, whether the expression it came from was
     * reported and has no type to compare with. A null type is what an unresolved node is left
     * with until its component replaces it with {@link Unknown}.
     */
    private static boolean isMissing(final Type type) {
        return type == null || type.isUnknown();
    }

    /**
     * Returns whether a value of {@code thatType} can be assigned to an identifier of
     * {@code thisType}. Neither type is {@link Unknown}.
     */
    protected abstract boolean isKnownAssignableFrom(Type thisType, Type thatType);

    @Override
    public Optional<Type> getTypeFromName(final String typeName) {
        return Optional.ofNullable(nameToType.get(typeName));
    }

    @Override
    public Set<String> getTypeNames() {
        return Set.copyOf(nameToType.keySet());
    }

    @Override
    public void defineTypeName(final String typeName, final Type type) {
        nameToType.put(typeName, type);
    }

    @Override
    public Type getType(final Expression expression) {
        if (expression instanceof TypedExpression typedExpression) {
            return typedExpression.type();
        } else if (expression instanceof IfExpression ifExpression) {
            return ifExpression(ifExpression);
        } else if (expression instanceof BinaryExpression binaryExpression) {
            return binaryExpression(binaryExpression);
        } else if (expression instanceof UnaryExpression unaryExpression) {
            return getType(unaryExpression.getExpression());
        }
        throw new IllegalArgumentException("unknown expression: " + expression.getClass().getSimpleName());
    }

    private Type ifExpression(final IfExpression expression) {
        final var tt = getType(expression.thenExpr());
        if (expression.elseExpr() == null) {
            // A missing else branch is reported by IfSemanticsParser; fall back to the then type here
            return tt;
        }
        final var et = getType(expression.elseExpr());

        // A branch with no type at all has been reported already, and the expression has no type
        if (isMissing(tt) || isMissing(et)) {
            return Unknown.INSTANCE;
        }

        if (tt.equals(et)) {
            return tt;
        }
        if (canPromote(tt, et)) {
            return et;
        }
        if (canPromote(et, tt)) {
            return tt;
        }

        // Branches that agree on no type are reported by IfSemanticsParser, like a missing else
        // above; fall back to the then type so a caller asking for the type of an already-rejected
        // expression does not report the same malformed if a second time
        return tt;
    }

    private Type binaryExpression(final BinaryExpression expression) {
        final Type left = getType(expression.getLeft());
        final Type right = getType(expression.getRight());

        // An operand with no type at all - a call that did not resolve - says nothing about this
        // expression, and has been reported already
        if (isMissing(left) || isMissing(right)) {
            return Unknown.INSTANCE;
        }
        // If expression is a string concatenation, the result is a string
        if (expression instanceof AddExpression && left instanceof Str && right instanceof Str) {
            return Str.INSTANCE;
        }
        return promoteNumeric(left, right);
    }

    /**
     * Returns the result type of a numeric binary expression with operands of the given types,
     * or {@link Unknown} if the operands are not both numeric.
     *
     * <p>An expression the operands do not fit is not this method's to report: it knows the types
     * but not what the operator is called. Every language states what its operators demand as
     * {@code OperandTypeRule}s and reports the violation itself, naming the operator and the
     * operand types; this method is then asked for a type the expression does not have, and
     * says so.
     */
    private Type promoteNumeric(final Type left, final Type right) {
        // If both subexpressions are integers, the result is an integer of the biggest type
        if ((left instanceof IntegerType lt) && (right instanceof IntegerType rt)) {
            return promoteInteger(lt, rt);
        }
        // If both subexpressions are floats, the result is a float of the biggest type
        if ((left instanceof FloatType lt) && (right instanceof FloatType rt)) {
            return promoteFloat(lt, rt);
        }
        // If one of the subexpressions is a float, and the other is an integer, the result is a float
        if (left.isNumber() && right.isNumber()) {
            return F64.INSTANCE;
        }
        return Unknown.INSTANCE;
    }

    private Type promoteFloat(final FloatType left, final FloatType right) {
        return (left.bits() >= right.bits()) ? left : right;
    }

    private Type promoteInteger(final IntegerType left, final IntegerType right) {
        return (left.bits() >= right.bits()) ? left : right;
    }

    @SuppressWarnings("java:S6204")
    @Override
    public Function resolveFunction(String name, List<Type> actualArgTypes, SymbolTable symbols) {
        // First, we try to find an exact match
        try {
            return symbols.getFunction(name, actualArgTypes);
        } catch (IllegalArgumentException ignore) {
            // Ignore
        }

        // Find all functions with the right name and number of arguments
        List<Function> functions = symbols.getFunctions(name).stream()
                .filter(f -> f.getArgTypes().size() == actualArgTypes.size())
                .collect(toList());
        // Possibly add variable of function type with the right number of arguments
        final var optionalFunction = getReferenceFunction(name, actualArgTypes, symbols);
        optionalFunction.ifPresent(functions::add);

        // For each function, add up the cost of the casts required to make it fit the actual args
        Map<Integer, List<Function>> functionsByCost = mapFunctionsByCost(functions, actualArgTypes);

        // If we found no matching functions after casting args
        if (functionsByCost.isEmpty()) {
            throw new UndefinedException(detailMessage("found no match for function call: ", name, actualArgTypes, symbols), name);
        }

        // Find the function with the cheapest casts
        int minCost = Collections.min(functionsByCost.keySet());
        List<Function> matchingFunctions = functionsByCost.get(minCost);

        // If there are more than one of these, we cannot choose between them
        if (matchingFunctions.size() > 1) {
            throw new AmbiguousException(detailMessage("ambiguous function call: ", name, actualArgTypes, symbols), name);
        }

        return matchingFunctions.getFirst();
    }

    /**
     * Returns an optional {@link ReferenceFunction} that represents a variable with the given
     * name, and a type that is a function of the same number of arguments as actualArgsTypes.
     */
    private Optional<Function> getReferenceFunction(final String name,
                                                    final List<Type> actualArgTypes,
                                                    final SymbolTable symbols) {
        if (symbols.contains(name)) {
            final var identifier = symbols.getIdentifier(name);
            // A value of an opaque function type is called like a value of its underlying type
            if ((Opaque.unwrap(identifier.type()) instanceof Fun funType) &&
                    (funType.getArgTypes().size() == actualArgTypes.size())) {
                // The identifier can have another name than the one used in the source code
                return Optional.of(new ReferenceFunction(identifier.name(), funType.getArgTypes(), funType.getReturnType()));
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the cost of casting an argument of type {@code actualType} to a parameter of type
     * {@code formalType}, which is assignable from it but not equal to it. Overload resolution
     * picks the function with the lowest total cost. The default cost is 1, so that the function
     * with the fewest casts wins.
     */
    protected int castCost(final Type formalType, final Type actualType) {
        return 1;
    }

    /**
     * Maps all functions in {@code functions} by the total cost of the casts needed to make the
     * function match, as {@link #castCost(Type, Type)} defines it. Functions that are not
     * applicable to the given arguments are not included in the map.
     *
     * @param functions List of functions to map.
     * @param actualArgTypes List of actual argument types that we want to apply the function to.
     * @return A map of cost to lists of functions.
     */
    private Map<Integer, List<Function>> mapFunctionsByCost(List<Function> functions, List<Type> actualArgTypes) {
        Map<Integer, List<Function>> map = new HashMap<>();

        // For each function
        for (Function function : functions) {
            boolean canBeApplied = true;
            int cost = 0;

            // For each argument
            List<Type> formalArgTypes = function.getArgTypes();
            for (int i = 0; i < formalArgTypes.size(); i++) {
                Type formalArgType = formalArgTypes.get(i);
                Type actualArgType = actualArgTypes.get(i);

                // Use type inference to find the actual argument type
                if ((actualArgType instanceof AmbiguousType at) && at.contains(formalArgType)) {
                    actualArgType = formalArgType;
                }

                // If the formal and actual argument types are not the same
                if (!formalArgType.equals(actualArgType)) {
                    if (isAssignableFrom(formalArgType, actualArgType)) {
                        // If the actual argument can be cast to the formal argument
                        cost += castCost(formalArgType, actualArgType);
                    } else {
                        // If the actual argument cannot be cast, this function cannot be applied to these arguments
                        canBeApplied = false;
                    }
                }
            }

            // If the function can be applied (after casts), add it to the map
            if (canBeApplied) {
                map.computeIfAbsent(cost, _ -> new ArrayList<>()).add(function);
            }
        }

        return map;
    }

    @Override
    public List<Expression> resolveArgs(final List<Expression> actualArgs, final List<Type> formalArgTypes) {
        final List<Expression> resolvedArgs = new ArrayList<>();

        for (int i = 0; i < actualArgs.size(); i++) {
            final var actualArg = actualArgs.get(i);
            final var actualArgType = getType(actualArg);
            final var formalArgType = formalArgTypes.get(i);

            if (actualArg instanceof IdentifierDerefExpression ide) {
                if (actualArgType instanceof AmbiguousType at) {
                    if (at.contains(formalArgType)) {
                        final var identifier = ide.getIdentifier();
                        resolvedArgs.add(ide.withIdentifier(identifier.withType(formalArgType)));
                        continue;
                    } else {
                        throw new SemanticsException("cannot resolve arguments, ambiguous argument " + i +
                                                     " cannot be matched to formal argument " + i +
                                                     " of type '" + formalArgType + "'");
                    }
                }
            }

            if (!actualArgType.equals(formalArgType)) {
                if (canPromote(actualArgType, formalArgType)) {
                    // At the moment, we can only promote i32 to i64 and f32 to f64
                    if (formalArgType.isInteger()) {
                        resolvedArgs.add(new CastToIntExpression(actualArg.line(), actualArg.column(), actualArg, formalArgType));
                    } else if (formalArgType.isFloat()) {
                        resolvedArgs.add(new CastToFloatExpression(actualArg.line(), actualArg.column(), actualArg, formalArgType));
                    }
                    continue;
                } else {
                    throw new SemanticsException("cannot cast actual argument " + i + " of type " + actualArgType +
                                                 " to match formal argument " + i + " of type " + formalArgType);
                }
            }

            resolvedArgs.add(actualArg);
        }

        return resolvedArgs;
    }

    /**
     * Returns a detail message for an exception, including the invalid function call, and possible
     * function call matches found.
     */
    private String detailMessage(String prefix, String name, List<Type> argTypes, SymbolTable symbols) {
        StringBuilder msg = new StringBuilder(prefix + name + toString(argTypes) + "\npossible matches:");
        symbols.getFunctions(name).stream()
                .map(f -> "\n  -> " + f.getName() + toString(f.getArgTypes()))
                .sorted()
                .forEach(msg::append);
        return msg.toString();
    }

    private String toString(List<Type> argTypes) {
        return argTypes.stream().map(this::getTypeName).collect(joining(", ", "(", ")"));
    }
}
