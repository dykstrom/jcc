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

package se.dykstrom.jcc.basic.compiler;

import se.dykstrom.jcc.basic.ast.statement.AbstractOnJumpStatement;
import se.dykstrom.jcc.basic.ast.statement.GosubStatement;
import se.dykstrom.jcc.basic.ast.statement.JustifyStatement;
import se.dykstrom.jcc.basic.ast.statement.LineInputStatement;
import se.dykstrom.jcc.basic.ast.statement.MidStatement;
import se.dykstrom.jcc.basic.ast.statement.OnGosubStatement;
import se.dykstrom.jcc.basic.ast.statement.OnGotoStatement;
import se.dykstrom.jcc.basic.ast.statement.OptionBaseStatement;
import se.dykstrom.jcc.basic.ast.statement.PrintStatement;
import se.dykstrom.jcc.basic.ast.statement.RandomizeStatement;
import se.dykstrom.jcc.basic.ast.statement.SleepStatement;
import se.dykstrom.jcc.basic.ast.statement.SwapStatement;
import se.dykstrom.jcc.basic.ast.expression.CastToStrExpression;
import se.dykstrom.jcc.basic.ast.expression.EqvExpression;
import se.dykstrom.jcc.basic.ast.expression.ImpExpression;
import se.dykstrom.jcc.basic.type.BasicTypeManager;
import se.dykstrom.jcc.basic.type.SizedNamedType;
import se.dykstrom.jcc.common.ast.AbstractJumpStatement;
import se.dykstrom.jcc.common.ast.AddExpression;
import se.dykstrom.jcc.common.ast.AndExpression;
import se.dykstrom.jcc.common.ast.EqualExpression;
import se.dykstrom.jcc.common.ast.GreaterExpression;
import se.dykstrom.jcc.common.ast.GreaterOrEqualExpression;
import se.dykstrom.jcc.common.ast.LessExpression;
import se.dykstrom.jcc.common.ast.LessOrEqualExpression;
import se.dykstrom.jcc.common.ast.MulExpression;
import se.dykstrom.jcc.common.ast.Node;
import se.dykstrom.jcc.common.ast.NotEqualExpression;
import se.dykstrom.jcc.common.ast.NotExpression;
import se.dykstrom.jcc.common.ast.BitwiseExpression;
import se.dykstrom.jcc.common.ast.OrExpression;
import se.dykstrom.jcc.common.ast.PowExpression;
import se.dykstrom.jcc.common.ast.SubExpression;
import se.dykstrom.jcc.common.ast.XorExpression;
import se.dykstrom.jcc.common.ast.ArrayAccessExpression;
import se.dykstrom.jcc.common.ast.ArrayDeclaration;
import se.dykstrom.jcc.common.ast.AssignStatement;
import se.dykstrom.jcc.common.ast.AstProgram;
import se.dykstrom.jcc.common.ast.BinaryExpression;
import se.dykstrom.jcc.common.ast.BlockStatement;
import se.dykstrom.jcc.common.ast.ConstDeclarationStatement;
import se.dykstrom.jcc.common.ast.Declaration;
import se.dykstrom.jcc.common.ast.DeclarationAssignment;
import se.dykstrom.jcc.common.ast.DivExpression;
import se.dykstrom.jcc.common.ast.Expression;
import se.dykstrom.jcc.common.ast.FloatLiteral;
import se.dykstrom.jcc.common.ast.ForStatement;
import se.dykstrom.jcc.common.ast.FunctionCallExpression;
import se.dykstrom.jcc.common.ast.FunctionDefinitionStatement;
import se.dykstrom.jcc.common.ast.GotoStatement;
import se.dykstrom.jcc.common.ast.IDivExpression;
import se.dykstrom.jcc.common.ast.IdentifierDerefExpression;
import se.dykstrom.jcc.common.ast.IdentifierExpression;
import se.dykstrom.jcc.common.ast.IdentifierNameExpression;
import se.dykstrom.jcc.common.ast.IfStatement;
import se.dykstrom.jcc.common.ast.IntegerLiteral;
import se.dykstrom.jcc.common.ast.LabelledStatement;
import se.dykstrom.jcc.common.ast.LiteralExpression;
import se.dykstrom.jcc.common.ast.LoopExitStatement;
import se.dykstrom.jcc.common.ast.ModExpression;
import se.dykstrom.jcc.common.ast.NegateExpression;
import se.dykstrom.jcc.common.ast.Statement;
import se.dykstrom.jcc.common.ast.StringLiteral;
import se.dykstrom.jcc.common.ast.UnaryExpression;
import se.dykstrom.jcc.common.ast.VariableDeclarationStatement;
import se.dykstrom.jcc.common.ast.WhileStatement;
import se.dykstrom.jcc.common.compiler.AbstractSemanticsParser;
import se.dykstrom.jcc.common.error.CompilationError;
import se.dykstrom.jcc.common.error.CompilationErrorListener;
import se.dykstrom.jcc.common.error.DuplicateException;
import se.dykstrom.jcc.common.error.InvalidNameException;
import se.dykstrom.jcc.common.error.InvalidTypeException;
import se.dykstrom.jcc.common.error.InvalidValueException;
import se.dykstrom.jcc.common.error.NonConstantException;
import se.dykstrom.jcc.common.error.SemanticsException;
import se.dykstrom.jcc.common.error.UndefinedException;
import se.dykstrom.jcc.common.evaluation.ConstantEvaluator;
import se.dykstrom.jcc.common.evaluation.ConstantEvaluator.CallEvaluator;
import se.dykstrom.jcc.common.functions.Function;
import se.dykstrom.jcc.common.functions.UserDefinedFunction;
import se.dykstrom.jcc.common.semantics.VariableUsageTracker;
import se.dykstrom.jcc.common.semantics.expression.OperandTypeRule;
import se.dykstrom.jcc.common.semantics.expression.OperandTypeRule.Operands;
import se.dykstrom.jcc.common.symbols.SymbolTable;
import se.dykstrom.jcc.common.types.Arr;
import se.dykstrom.jcc.common.types.F32;
import se.dykstrom.jcc.common.types.F64;
import se.dykstrom.jcc.common.types.FixedStr;
import se.dykstrom.jcc.common.types.Fun;
import se.dykstrom.jcc.common.types.I32;
import se.dykstrom.jcc.common.types.I64;
import se.dykstrom.jcc.common.types.Identifier;
import se.dykstrom.jcc.common.types.NamedType;
import se.dykstrom.jcc.common.types.NumericType;
import se.dykstrom.jcc.common.types.Str;
import se.dykstrom.jcc.common.types.Type;
import se.dykstrom.jcc.common.types.Unknown;
import se.dykstrom.jcc.common.utils.ExpressionUtils;
import se.dykstrom.jcc.common.utils.StringUtils;

import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

import static java.util.Map.entry;
import static se.dykstrom.jcc.basic.compiler.BasicSymbols.BF_LEFT_STR_I64;
import static se.dykstrom.jcc.basic.compiler.BasicSymbols.BF_LEN_STR;
import static se.dykstrom.jcc.common.error.Warning.FLOAT_CONVERSION;
import static se.dykstrom.jcc.common.error.Warning.FOR_COUNTER_CHANGE;
import static se.dykstrom.jcc.common.error.Warning.INTEGER_CONVERSION;
import static se.dykstrom.jcc.common.error.Warning.UNDEFINED_VARIABLE;
import static se.dykstrom.jcc.common.error.Warning.UNUSED_VARIABLE;
import static se.dykstrom.jcc.common.semantics.expression.OperandTypeRule.NUMBERS_OR_STRINGS;
import static se.dykstrom.jcc.common.semantics.expression.OperandTypeRule.NUMERIC;
import static se.dykstrom.jcc.common.symbols.Scope.GLOBAL;

/**
 * The semantics parser for the Basic language. This parser enforces the semantic rules of the
 * language, including the correct use of line numbers and the type system. It returns a copy
 * of the parsed program, where some types are better defined than in the source program.
 * <p>
 * The following rules define how the type of an identifier is decided:
 * <p>
 * - If the identifier ends with a type specifier, like "$" for strings, the type specifier decides the type.
 * - If the identifier has been declared in a DIM statement, like "DIM a AS STRING", this decides the type.
 * - If the identifier starts with a letter used in a DEFtype statement, like "DEFSTR a-c", this decides the type.
 * - If neither of the above applies, the default type is used, and that is Single.
 * <p>
 * An array that is used without having been declared in a DIM statement is defined implicitly,
 * as in QuickBASIC: it gets the element type decided by the rules above, as many dimensions as
 * the first use has subscripts, and the inclusive upper bound
 * {@value #IMPLICIT_ARRAY_UPPER_BOUND} in every dimension.
 *
 * @author Johan Dykstrom
 */
public class BasicSemanticsParser extends AbstractSemanticsParser<BasicTypeManager> {

    /** What an operator is called in a diagnostic, and what it demands of its operands. */
    private record Operator(String verb, OperandTypeRule rule) { }

    /** Inclusive upper bound given to each dimension of an implicitly defined array, as in QuickBASIC. */
    private static final long IMPLICIT_ARRAY_UPPER_BOUND = 10;

    /**
     * The largest INTEGER in QuickBASIC, where it is 16-bit. It limits the length of a fixed-length
     * string, and the start and length in a MID$ statement.
     */
    public static final int QB_MAX_INTEGER = 32767;

    /** Evaluates constant expressions. A BASIC comparison gives -1 for true and 0 for false. */
    private static final ConstantEvaluator EVALUATOR = new ConstantEvaluator(CallEvaluator.NONE, ConstantEvaluator::integerBoolean);

    /**
     * What each operator is called in a diagnostic, and what it demands of its operands. The verbs
     * are the ones COL registers its operators with, so one mistake reads the same in either
     * language - and they are verbs rather than symbols because the symbol is not shared:
     * BASIC writes integer division {@code \} and modulo {@code MOD} where COL writes
     * {@code div} and {@code mod}.
     */
    private static final Map<Class<? extends Expression>, Operator> OPERATORS = Map.ofEntries(
            entry(AddExpression.class, new Operator("add", NUMBERS_OR_STRINGS)),
            entry(SubExpression.class, new Operator("subtract", NUMERIC)),
            entry(MulExpression.class, new Operator("multiply", NUMERIC)),
            entry(DivExpression.class, new Operator("divide", NUMERIC)),
            entry(IDivExpression.class, new Operator("divide", NUMERIC)),
            entry(ModExpression.class, new Operator("mod", NUMERIC)),
            entry(PowExpression.class, new Operator("exponentiate", NUMERIC)),
            entry(AndExpression.class, new Operator("bitwise-and", NUMERIC)),
            entry(OrExpression.class, new Operator("bitwise-or", NUMERIC)),
            entry(XorExpression.class, new Operator("bitwise-xor", NUMERIC)),
            entry(EqvExpression.class, new Operator("bitwise-eqv", NUMERIC)),
            entry(ImpExpression.class, new Operator("bitwise-imp", NUMERIC)),
            entry(NotExpression.class, new Operator("bitwise-not", NUMERIC)),
            entry(NegateExpression.class, new Operator("negate", NUMERIC)),
            entry(EqualExpression.class, new Operator("compare", NUMBERS_OR_STRINGS)),
            entry(NotEqualExpression.class, new Operator("compare", NUMBERS_OR_STRINGS)),
            entry(GreaterExpression.class, new Operator("compare", NUMBERS_OR_STRINGS)),
            entry(GreaterOrEqualExpression.class, new Operator("compare", NUMBERS_OR_STRINGS)),
            entry(LessExpression.class, new Operator("compare", NUMBERS_OR_STRINGS)),
            entry(LessOrEqualExpression.class, new Operator("compare", NUMBERS_OR_STRINGS))
    );

    /** A set of all line numbers used in the program (for undefined/duplicate line number warnings). */
    private final Set<String> lineNumbers = new HashSet<>();

    /** Arrays implicitly defined by their first use, to be declared at the start of the program. */
    private final List<Declaration> implicitArrays = new ArrayList<>();

    /** Names of the counters of the FOR statements whose bodies are being parsed, innermost first. */
    private final Deque<String> activeCounters = new ArrayDeque<>();

    /** Tracks variable declaration and usage for unused variable warnings. */
    private final VariableUsageTracker usageTracker = new VariableUsageTracker();

    /** Names the syntax visitor has already rejected, which are not warned about again. */
    private final Set<String> rejectedNames = new HashSet<>();

    /** Names of the constants whose value could not be evaluated, which has already been reported. */
    private final Set<String> failedConstants = new HashSet<>();

    /** Option base for arrays; null if not set. */
    private OptionBaseStatement optionBase;

    /** Maps statement class to the method that parses statements of that class. */
    private final Map<Class<? extends Statement>, UnaryOperator<Statement>> statementParsers = new HashMap<>();

    public BasicSemanticsParser(final CompilationErrorListener errorListener,
                                final SymbolTable symbolTable,
                                final BasicTypeManager typeManager) {
        super(errorListener, symbolTable, typeManager);

        statementParsers.put(AssignStatement.class, s -> assignStatement((AssignStatement) s));
        statementParsers.put(ConstDeclarationStatement.class, s -> constDeclarationStatement((ConstDeclarationStatement) s));
        statementParsers.put(ForStatement.class, s -> forStatement((ForStatement) s));
        statementParsers.put(FunctionDefinitionStatement.class, s -> functionDefinitionStatement((FunctionDefinitionStatement) s));
        statementParsers.put(GosubStatement.class, s -> jumpStatement((GosubStatement) s));
        statementParsers.put(GotoStatement.class, s -> jumpStatement((GotoStatement) s));
        statementParsers.put(IfStatement.class, s -> ifStatement((IfStatement) s));
        statementParsers.put(JustifyStatement.class, s -> justifyStatement((JustifyStatement) s));
        statementParsers.put(LabelledStatement.class, s -> labelledStatement((LabelledStatement) s));
        statementParsers.put(LineInputStatement.class, s -> lineInputStatement((LineInputStatement) s));
        statementParsers.put(LoopExitStatement.class, s -> loopExitStatement((LoopExitStatement) s));
        statementParsers.put(MidStatement.class, s -> midStatement((MidStatement) s));
        statementParsers.put(OnGosubStatement.class, s -> onJumpStatement((OnGosubStatement) s, "on-gosub"));
        statementParsers.put(OnGotoStatement.class, s -> onJumpStatement((OnGotoStatement) s, "on-goto"));
        statementParsers.put(OptionBaseStatement.class, s -> optionBaseStatement((OptionBaseStatement) s));
        statementParsers.put(PrintStatement.class, s -> printStatement((PrintStatement) s));
        statementParsers.put(RandomizeStatement.class, s -> randomizeStatement((RandomizeStatement) s));
        statementParsers.put(SleepStatement.class, s -> sleepStatement((SleepStatement) s));
        statementParsers.put(SwapStatement.class, s -> swapStatement((SwapStatement) s));
        statementParsers.put(VariableDeclarationStatement.class, s -> variableDeclarationStatement((VariableDeclarationStatement) s));
        statementParsers.put(WhileStatement.class, s -> whileStatement((WhileStatement) s));
    }

    @Override
    public AstProgram parse(final AstProgram program) throws SemanticsException {
        // Only arrays defined by this call may be declared in the program it returns
        implicitArrays.clear();
        rejectedNames.clear();
        failedConstants.clear();
        errorListener.getErrors().stream()
                .map(CompilationError::exception)
                .filter(InvalidNameException.class::isInstance)
                .map(e -> ((InvalidNameException) e).getName())
                .forEach(rejectedNames::add);
        program.getStatements().forEach(this::lineNumber);
        final var statements = new ArrayList<>(program.getStatements().stream().map(this::statement).toList());
        usageTracker.check((n, m) -> reportWarning(n, m, UNUSED_VARIABLE));
        if (errorListener.hasErrors()) {
            throw new SemanticsException("Semantics error");
        }
        // Declare implicitly defined arrays up front, so that code generation allocates them.
        // This puts the declaration before any OPTION BASE, which source code may not do, but
        // neither backend emits code for an array declaration - it only registers the array in
        // the code generator's symbol table - so the base is still set before anything reads it.
        if (!implicitArrays.isEmpty()) {
            statements.addFirst(new VariableDeclarationStatement(0, 0, List.copyOf(implicitArrays), GLOBAL));
        }
        return program.withStatements(statements);
    }

    /**
     * Save line number of statement to the set of line numbers, and check that there are no duplicates.
     */
    private void lineNumber(final Statement statement) {
        final Statement actualStatement;
        if (statement instanceof LabelledStatement labelledStatement) {
            final String line = labelledStatement.label();
            if (lineNumbers.contains(line)) {
                final String msg = "duplicate line number: " + line;
                reportError(statement.line(), statement.column(), msg, new DuplicateException(msg, labelledStatement.label()));
            } else {
                lineNumbers.add(line);
            }
            actualStatement = labelledStatement.statement();
        } else {
            actualStatement = statement;
        }
        
        // If this is a block statement, also save line numbers of sub statements
        if (actualStatement instanceof BlockStatement blockStatement) {
            blockStatement.blocks().forEach(block -> block.forEach(this::lineNumber));
        }
    }

    @Override
    public Statement statement(Statement statement) {
        return statementParsers.getOrDefault(statement.getClass(), UnaryOperator.identity()).apply(statement);
    }

    private AssignStatement assignStatement(AssignStatement statement) {
        // Check and update expressions
        Expression lhsExpression = expression(statement.getLhsExpression());
        Expression rhsExpression = expression(statement.getRhsExpression());

        checkNotConstant(statement, lhsExpression, getType(rhsExpression));
        checkNotCounter(lhsExpression);
        rhsExpression = convertForAssignment(statement, lhsExpression, rhsExpression);

        // Return updated statement with the possibly updated expressions
        return statement.withLhsExpression((IdentifierExpression) lhsExpression).withRhsExpression(rhsExpression);
    }

    /**
     * Checks that the value of {@code rhsExpression} can be assigned to {@code lhsExpression},
     * and returns it converted to the variable's type. Errors are reported at {@code statement}.
     */
    private Expression convertForAssignment(final Statement statement,
                                            final Expression lhsExpression,
                                            final Expression rhsExpression) {
        Type lhsType = getType(lhsExpression);
        Type rhsType = getType(rhsExpression);

        // Check that types are compatible
        if (!types.isAssignableFrom(lhsType, rhsType)) {
            String msg = "you cannot assign a value of type " + types.getTypeName(rhsType)
                    + " to a variable of type " + types.getTypeName(lhsType);
            reportError(statement.line(), statement.column(), msg, new InvalidTypeException(msg, rhsType));
        } else {
            checkConversion(rhsExpression, rhsType, lhsType);
        }

        // Make any implicit conversion to the variable type explicit: a cast of a number (issue #52),
        // or a copy of a fixed-length string
        if (types.isAssignableFrom(lhsType, rhsType)) {
            final var converted = makeCastExplicit(rhsExpression, rhsType, lhsType);
            // Writing to a fixed-length string copies the value anyway
            return (lhsType instanceof FixedStr) ? converted : copyFixedString(converted);
        }
        return rhsExpression;
    }

    private Statement constDeclarationStatement(final ConstDeclarationStatement statement) {
        // For each declaration
        final var updatedDeclarations = statement.getDeclarations().stream().map(declaration -> {
            // Check identifier
            final var name = declaration.name();
            final var analysed = expression(declaration.expression());
            final var expressionType = types.getType(analysed);

            // A type specifier decides the type, and a numeric value is converted to it, as in an assignment
            final var specifiedType = types.getTypeByTypeSpecifier(name).orElse(expressionType);
            final Type type;
            final Expression expression;
            if (specifiedType.isNumber() && expressionType.isNumber()) {
                type = specifiedType;
                checkConversion(analysed, expressionType, specifiedType);
                expression = makeCastExplicit(analysed, expressionType, specifiedType);
            } else {
                type = expressionType;
                expression = analysed;
                if (hasInvalidTypeSpecifier(expressionType, specifiedType)) {
                    String msg = "constant '" + name + "' is defined with type specifier "
                            + types.getTypeName(specifiedType) + " and an expression of type "
                            + types.getTypeName(expressionType);
                    reportError(statement.line(), statement.column(), msg, new InvalidTypeException(msg, expressionType));
                }
            }

            // Check that identifier is not defined in symbol table
            if (symbols.contains(name)) {
                String msg = "constant '" + name + "' is already defined, with type " + types.getTypeName(symbols.getType(name));
                reportError(statement.line(), statement.column(), msg, new DuplicateException(msg, name));
            }

            // Add constant to symbol table
            final var value = evaluateConstant(statement, name, expression);
            value.ifPresentOrElse(literal -> {
                symbols.addConstant(new Identifier(name, type), literal.getValue());
                declareUsage(name, declaration);
            }, () -> failedConstants.add(name));
            // Return updated declaration with correct type and value
            return new DeclarationAssignment(declaration.line(), declaration.column(), name, type, value.orElse(IntegerLiteral.ZERO));
        })
        .toList();

        return statement.withDeclarations(updatedDeclarations);
    }

    /**
     * Returns the value of the initializer of constant {@code name}, or an empty optional if it
     * cannot be evaluated. Reports an error if it is not constant, or if its value is undefined.
     */
    private Optional<LiteralExpression> evaluateConstant(final Statement statement, final String name, final Expression expression) {
        try {
            return EVALUATOR.evaluate(expression, symbols);
        } catch (NonConstantException e) {
            final var msg = "constant '" + name + "' is defined with " + e.getMessage();
            reportError(statement.line(), statement.column(), msg, new InvalidValueException(msg, expression.toString()));
        } catch (InvalidValueException e) {
            final var msg = "cannot evaluate constant '" + name + "': " + e.getMessage();
            reportError(statement.line(), statement.column(), msg, new InvalidValueException(msg, expression.toString()));
        }
        return Optional.empty();
    }

    private VariableDeclarationStatement variableDeclarationStatement(VariableDeclarationStatement statement) {
        final var declarations = statement.getDeclarations().stream().map(this::resolveDeclaredType).toList();
        // For each declaration
        final var updatedDeclarations = declarations.stream().map(declaration -> {
            // Check identifier
            String name = declaration.name();
            Type type = declaration.type();

            // If the variable name has a type specifier, it must match the type
            final var optionalSpecifiedType = types.getTypeByTypeSpecifier(name);
            optionalSpecifiedType.ifPresent(specifiedType -> {
                if (hasInvalidTypeSpecifier(type, specifiedType)) {
                    String msg = "variable '" + name + "' is defined with type specifier "
                            + types.getTypeName(specifiedType) + " and type " + types.getTypeName(type);
                    reportError(statement.line(), statement.column(), msg, new InvalidTypeException(msg, type));
                }
            });

            if (type instanceof Arr) {
                ArrayDeclaration arrayDeclaration = (ArrayDeclaration) declaration;
                List<Expression> subscripts = arrayDeclaration.getSubscripts().stream().map(this::expression).toList();

                // Check that (array) identifier is not defined in symbol table
                if (symbols.containsArray(name)) {
                    String msg = "variable '" + name + "' is already defined, with type " + types.getTypeName(symbols.getArrayType(name));
                    reportError(statement.line(), statement.column(), msg, new DuplicateException(msg, name));
                }
                // Check that array subscripts are of type integer
                if (!allSubscriptsAreIntegers(subscripts)) {
                    String msg = "array '" + name + "' has non-integer subscript";
                    reportError(statement.line(), statement.column(), msg, new InvalidTypeException(msg, type));
                }
                final var updatedDeclaration = arrayDeclaration.withSubscripts(arraySizes(statement, name, type, subscripts));

                // Add variable to symbol table
                symbols.addArray(new Identifier(name, type), updatedDeclaration);
                declareUsage(name, updatedDeclaration);
                return updatedDeclaration;
            } else {
                // Check that identifier is not defined in symbol table
                if (symbols.contains(name)) {
                    String msg = "variable '" + name + "' is already defined, with type " + types.getTypeName(symbols.getType(name));
                    reportError(statement.line(), statement.column(), msg, new DuplicateException(msg, name));
                }
                // Add variable to symbol table
                symbols.addVariable(new Identifier(name, type));
                declareUsage(name, declaration);
                return declaration;
            }
        })
        .toList();

        return statement.withDeclarations(updatedDeclarations);
    }

    /**
     * Returns the given declaration with the type name in its AS clause resolved. An unknown type
     * name is reported here, and replaced by the type the variable name implies, so that the
     * checks that follow have a type to work with.
     */
    private Declaration resolveDeclaredType(final Declaration declaration) {
        if (declaration.type() instanceof Arr array && isUnresolved(array.getElementType())) {
            final var elementType = resolveType(declaration, array.getElementType());
            final var arrayDeclaration = (ArrayDeclaration) declaration;
            return new ArrayDeclaration(declaration.line(), declaration.column(), declaration.name(),
                    Arr.from(array.getDimensions(), elementType), arrayDeclaration.getSubscripts());
        } else if (isUnresolved(declaration.type())) {
            return declaration.withType(resolveType(declaration, declaration.type()));
        }
        return declaration;
    }

    private static boolean isUnresolved(final Type type) {
        return type instanceof NamedType || type instanceof SizedNamedType;
    }

    private Type resolveType(final Declaration declaration, final Type type) {
        return switch (type) {
            case SizedNamedType sizedNamedType -> resolveSizedType(declaration, sizedNamedType);
            case NamedType namedType -> resolveTypeName(declaration, namedType);
            default -> type;
        };
    }

    /**
     * Returns the fixed-length string type that a type name with a length stands for. An invalid
     * length is reported here, and the declaration carries on with the type without a length.
     */
    private Type resolveSizedType(final Declaration declaration, final SizedNamedType sizedNamedType) {
        final var typeName = sizedNamedType.namedType().name();
        final var type = resolveTypeName(declaration, sizedNamedType.namedType());
        if (types.getTypeFromName(typeName.toLowerCase(Locale.ROOT)).isEmpty()) {
            // The unknown type name has been reported
            return type;
        }
        final var length = sizedNamedType.length();
        if (!(type instanceof Str)) {
            final var msg = "type '" + typeName + "' cannot have a length; only STRING can";
            reportError(length, msg, new InvalidTypeException(msg, type));
            return type;
        }
        return stringLength(length).map(value -> (Type) FixedStr.from(value)).orElse(type);
    }

    /**
     * Returns the value of the length of a fixed-length string, or an empty optional if it is not
     * valid. Reports an error unless the length is a constant that has already been reported.
     */
    private Optional<Integer> stringLength(final Expression length) {
        if (!(length instanceof LiteralExpression || length instanceof IdentifierDerefExpression)) {
            final var msg = "string length cannot be an expression; use an integer literal or a constant";
            reportError(length, msg, new InvalidValueException(msg, length.toString()));
            return Optional.empty();
        }
        if (length instanceof IdentifierDerefExpression ide) {
            final var name = ide.getIdentifier().name();
            if (failedConstants.contains(name)) {
                return Optional.empty();
            }
            usageTracker.use(name);
        }
        final var value = constantStringLength(length);
        if (value.isEmpty()) {
            final var msg = "string length must be an integer constant between 1 and " + QB_MAX_INTEGER;
            reportError(length, msg, new InvalidValueException(msg, length.toString()));
        }
        return value;
    }

    private Optional<Integer> constantStringLength(final Expression length) {
        if (length instanceof IdentifierDerefExpression ide && !isConstant(ide.getIdentifier().name())) {
            return Optional.empty();
        }
        return EVALUATOR.evaluate(length, symbols)
                .filter(IntegerLiteral.class::isInstance)
                .map(value -> ((IntegerLiteral) value).asBigInteger())
                .filter(value -> value.signum() > 0 && value.compareTo(BigInteger.valueOf(QB_MAX_INTEGER)) <= 0)
                .map(BigInteger::intValue);
    }

    private boolean isConstant(final String name) {
        return symbols.contains(name) && symbols.isConstant(name);
    }

    /**
     * Returns the variable-length string type if {@code type} is a fixed-length string type, which
     * is reported with {@code msg}. Returns any other type unchanged.
     */
    private Type withoutLength(final Type type, final Declaration declaration, final String msg) {
        if (type instanceof FixedStr) {
            reportError(declaration, msg, new InvalidTypeException(msg, type));
            return Str.INSTANCE;
        }
        return type;
    }

    /**
     * Returns the type with the given name, reporting an error and returning a replacement type
     * if the name is not a type. The error points at the type name itself.
     */
    private Type resolveTypeName(final Declaration declaration, final NamedType namedType) {
        final var typeName = namedType.name();
        final var name = typeName.toLowerCase(Locale.ROOT);

        final var optionalType = types.getTypeFromName(name);
        if (optionalType.isPresent()) {
            return optionalType.get();
        }

        final var msg = StringUtils.findSimilar(name, types.getTypeNames())
                .map(similar -> "unknown type '" + typeName + "'; did you mean '" + similar.toUpperCase(Locale.ROOT) + "'?")
                .orElse("unknown type '" + typeName + "'");
        reportError(namedType.line(), namedType.column(), msg, new UndefinedException(msg, typeName));
        return implicitType(declaration.name());
    }

    /**
     * Returns the type the given identifier name implies: its type specifier, or the letter it
     * starts with if a DEFtype statement covers it. Returns the unknown type when the name
     * implies nothing, rather than the default type the declaration would have had without its
     * AS clause: the programmer wrote an AS clause to say the default is not what they meant, so
     * every later check against that default names a mistake the program does not contain.
     */
    private Type implicitType(final String name) {
        return types.getTypeByTypeSpecifier(name).or(() -> types.getTypeByName(name)).orElse(Unknown.INSTANCE);
    }

    /**
     * Returns {@code true} if all array subscripts are integers.
     */
    private boolean allSubscriptsAreIntegers(List<Expression> subscripts) {
        return ExpressionUtils.areAllIntegerExpressions(subscripts, types);
    }

    /**
     * Returns the dimension sizes of a static array as integer literals. In BASIC, the upper bound
     * of an array declaration is inclusive, so a size is one more than its subscript. Reports an
     * error if a subscript is not constant, which would make it a $DYNAMIC array, or if its value
     * is undefined.
     */
    private List<Expression> arraySizes(final Statement statement, final String name, final Type type, final List<Expression> subscripts) {
        try {
            return subscripts.stream().map(this::arraySize).toList();
        } catch (NonConstantException _) {
            final var msg = "$DYNAMIC arrays not supported yet";
            reportError(statement.line(), statement.column(), msg, new InvalidTypeException(msg, type));
        } catch (InvalidValueException e) {
            final var msg = "cannot evaluate subscript of array '" + name + "': " + e.getMessage();
            reportError(statement.line(), statement.column(), msg, new InvalidValueException(msg, name));
        }
        return subscripts.stream().map(BasicSemanticsParser::inclusiveSize).toList();
    }

    /**
     * Returns the size of an array dimension as an integer literal. A subscript that has already
     * been reported, for example because it is not an integer, gets a size that is not evaluated.
     */
    private Expression arraySize(final Expression subscript) {
        return EVALUATOR.evaluate(subscript, symbols)
                .filter(IntegerLiteral.class::isInstance)
                .map(value -> ((IntegerLiteral) value).asBigInteger().add(BigInteger.ONE))
                .map(size -> (Expression) new IntegerLiteral(subscript.line(), subscript.column(), size.toString()))
                .orElseGet(() -> inclusiveSize(subscript));
    }

    private static Expression inclusiveSize(final Expression subscript) {
        return new AddExpression(subscript.line(), subscript.column(), subscript, IntegerLiteral.ONE);
    }

    /**
     * Returns {@code true} if {@code specifiedType} does not match {@code actualType}.
     *
     * @see BasicSyntaxVisitor#visitIdent(BasicParser.IdentContext)
     */
    private boolean hasInvalidTypeSpecifier(final Type actualType, final Type specifiedType) {
        if (!Type.isKnown(actualType)) {
            return false;
        }
        if (actualType instanceof Arr array) {
            return !specifiedType.equals(array.getElementType());
        }
        return !specifiedType.equals(actualType);
    }

    private Statement functionDefinitionStatement(final FunctionDefinitionStatement statement) {
        return withLocalSymbolTable(() -> {
            final var functionName = statement.identifier().name();
            final var declarations = statement.declarations().stream()
                    .map(this::resolveDeclaredType)
                    .map(d -> d.withType(withoutLength(d.type(), d,
                            "parameter '" + d.name() + "' cannot be a fixed-length string; use 'AS STRING'")))
                    .toList();

            // Save current tracking state for unused variable checks
            usageTracker.save();

            // Add formal arguments to local symbol table
            // Note: We only support scalar arguments for now
            final var parameterNames = new HashSet<String>();
            declarations.forEach(d -> {
                final var name = d.name();
                if (parameterNames.contains(name)) {
                    String msg = "parameter '" + name + "' is already defined, with type " + types.getTypeName(symbols.getType(name));
                    reportError(statement.line(), statement.column(), msg, new DuplicateException(msg, name));
                }
                parameterNames.add(name);
                symbols.addVariable(new Identifier(name, d.type()));
                declareUsage(name, d);
            });

            // Check and update expression
            var expression = expression(statement.expression());
            // Check for unused parameters (globals are checked at the top level, issue #78)
            usageTracker.check(parameterNames, (n, m) -> reportWarning(n, m, UNUSED_VARIABLE));
            // Restore tracking state
            usageTracker.restore(parameterNames);

            // Check that expression type matches return type
            final var expressionType = getType(expression);
            final var returnType = ((Fun) statement.identifier().type()).getReturnType();
            if (!types.isAssignableFrom(returnType, expressionType)) {
                final String msg = "you cannot return a value of type " + types.getTypeName(expressionType)
                        + " from function '" + functionName + "' with return type " + types.getTypeName(returnType);
                reportError(statement.line(), statement.column(), msg, new InvalidTypeException(msg, expressionType));
            } else {
                checkConversion(expression, expressionType, returnType);
            }

            // Make any implicit conversion to the return type explicit: a cast of a number (issue #52),
            // or a copy of a fixed-length string
            if (types.isAssignableFrom(returnType, expressionType)) {
                expression = copyFixedString(makeCastExplicit(expression, expressionType, returnType));
            }

            // Create function
            final var argNames = declarations.stream().map(Declaration::name).toList();
            final var argTypes = declarations.stream().map(Declaration::type).toList();
            final var function = new UserDefinedFunction(functionName, argNames, argTypes, returnType);
            // The parameter types may have been resolved above, so the function type is rebuilt from them
            final var identifier = statement.identifier().withType(Fun.from(argTypes, returnType));

            // Check that function has not been defined
            if (symbols.containsFunction(function.getName(), argTypes)) {
                final var msg = "function '" + function + "' has already been defined";
                reportError(statement.line(), statement.column(), msg, new DuplicateException(msg, function.getName()));
            } else {
                symbols.addFunction(function);
            }

            return statement.withIdentifier(identifier).withDeclarations(declarations).withExpression(expression);
         });
    }

    private AbstractJumpStatement jumpStatement(AbstractJumpStatement statement) {
        String line = statement.getJumpLabel();
        if (!lineNumbers.contains(line)) {
            String msg = "undefined line number: " + line;
            reportError(statement.line(), statement.column(), msg, new UndefinedException(msg, line));
        }
        return statement;
    }

    private IfStatement ifStatement(IfStatement statement) {
        Expression expression = expression(statement.getExpression());
        Type type = getType(expression);
        if (isNonNumeric(type)) {
            String msg = "expression of type " + types.getTypeName(type) + " not allowed in if statement";
            reportError(expression.line(), expression.column(), msg, new InvalidTypeException(msg, type));
        }

        // Process all sub statements recursively
        List<Statement> thenStatements = statement.getThenStatements().stream().map(this::statement).toList();
        List<Statement> elseStatements = statement.getElseStatements().stream().map(this::statement).toList();
        
        return statement.withExpression(expression).withThenStatements(thenStatements).withElseStatements(elseStatements);
    }

    private Statement labelledStatement(LabelledStatement labelledStatement) {
        return labelledStatement.withStatement(statement(labelledStatement.statement()));
    }

    private LineInputStatement lineInputStatement(LineInputStatement statement) {
        // The target is an assignment target like any other: LINE INPUT is where the variable
        // first appears, so it is defined here, and an undefined one is warned about here rather
        // than at whatever statement happens to read it later
        final var target = (IdentifierNameExpression) identifierNameExpression(statement.identifierExpression());
        statement = statement.withIdentifier(target.getIdentifier());

        Identifier identifier = statement.identifier();
        Type type = identifier.type();
        if (!(type instanceof Str || type instanceof FixedStr)) {
            String msg = "expected identifier of type " + types.getTypeName(Str.INSTANCE) + ", not " + types.getTypeName(type);
            reportError(statement.line(), statement.column(), msg, new InvalidTypeException(msg, type));
        }

        if (symbols.contains(identifier.name()) && symbols.isConstant(identifier.name())) {
            String msg = "cannot use constant '" + identifier.name() + "' in LINE INPUT";
            reportError(statement.line(), statement.column(), msg, new InvalidTypeException(msg, type));
        }

        return statement;
    }

    private AbstractOnJumpStatement onJumpStatement(AbstractOnJumpStatement statement, String statementName) {
        // Check expression
        final var expression = expression(statement.getExpression());
        final var type = getType(expression);
        if (Type.isKnown(type) && !type.equals(I64.INSTANCE)) {
            String msg = "expression of type " + types.getTypeName(type) + " not allowed in " + statementName + " statement";
            reportError(expression.line(), expression.column(), msg, new InvalidTypeException(msg, type));
        }

        // Check jump labels
        statement.getJumpLabels().stream()
            .filter(label -> !lineNumbers.contains(label))
            .forEach(label -> {
                String msg = "undefined line number/label: " + label;
                reportError(statement.line(), statement.column(), msg, new UndefinedException(msg, label));
            });
        return statement.withExpression(expression);
    }

    private Statement optionBaseStatement(final OptionBaseStatement statement) {
        if (statement.base() < 0 || statement.base() > 1) {
            final String msg = "invalid option base: " + statement.base();
            reportError(statement.line(), statement.column(), msg, new SemanticsException(msg));
        }
        if (optionBase != null) {
            final String msg = "option base already set on line " + optionBase.line();
            reportError(statement.line(), statement.column(), msg, new SemanticsException(msg));
        }
        if (!symbols.arrayIdentifiers().isEmpty()) {
            final String msg = "option base not allowed after array declaration";
            reportError(statement.line(), statement.column(), msg, new SemanticsException(msg));
        }
        optionBase = statement;
        return statement;
    }

    private PrintStatement printStatement(PrintStatement statement) {
        final var expressions = statement.getExpressions().stream().map(this::printExpression).toList();
        return statement.withExpressions(expressions);
    }

    /** Returns the analysed expression, with a SINGLE widened to DOUBLE, since printf takes a double. */
    private Expression printExpression(final Expression expression) {
        // A null expression is a trailing separator
        if (expression == null) {
            return null;
        }
        final var analysed = expression(expression);
        final var type = getType(analysed);
        return (type instanceof F32) ? makeCastExplicit(analysed, type, F64.INSTANCE) : analysed;
    }

    private SleepStatement sleepStatement(final SleepStatement statement) {
        if (statement.getExpression() != null) {
            var expression = expression(statement.getExpression());
            final var type = getType(expression);
            if (Type.isKnown(type) && !(type instanceof NumericType)) {
                final var msg = "seconds must be a numerical expression: " + expression;
                reportError(expression, msg, new SemanticsException(msg));
            } else {
                // SLEEP takes a double, so make an implicit integer-to-float coercion explicit (issue #52)
                expression = makeCastExplicit(expression, type, F64.INSTANCE);
            }
            return statement.withExpression(expression);
        } else {
            return statement;
        }
    }

    private RandomizeStatement randomizeStatement(RandomizeStatement statement) {
        Expression expression = statement.getExpression();
        if (expression != null) {
            expression = expression(expression);
            final var type = getType(expression);
            if (Type.isKnown(type) && !(type instanceof NumericType)) {
                final var msg = "seed must be a numerical expression: " + expression;
                reportError(expression, msg, new SemanticsException(msg));
            } else {
                // RANDOMIZE takes a double, so make an implicit integer-to-float coercion explicit (issue #52)
                expression = makeCastExplicit(expression, type, F64.INSTANCE);
            }
            return statement.withExpression(expression);
        } else {
            return statement;
        }
    }

    private SwapStatement swapStatement(final SwapStatement statement) {
        final var first = (IdentifierExpression) expression(statement.first());
        final var second = (IdentifierExpression) expression(statement.second());
        checkNotCounter(first);
        checkNotCounter(second);

        final var firstType = first.type();
        final var secondType = second.type();

        final var swappable = types.isAssignableFrom(firstType, secondType) && types.isAssignableFrom(secondType, firstType);
        if (!swappable) {
            final var msg = "cannot swap variables with types " + types.getTypeName(firstType) + " and " + types.getTypeName(secondType);
            reportError(statement.line(), statement.column(), msg, new SemanticsException(msg));
        } else {
            checkConversion(second, secondType, firstType);
            checkConversion(first, firstType, secondType);
        }

        return statement.withFirst(first).withSecond(second);
    }

    private JustifyStatement justifyStatement(final JustifyStatement statement) {
        final var target = (IdentifierExpression) expression(statement.target());
        final var value = expression(statement.value());
        checkStringUpdate(statement, statement.keyword(), target, value);
        return statement.withTarget(target).withValue(value);
    }

    private MidStatement midStatement(final MidStatement statement) {
        final var target = (IdentifierExpression) expression(statement.target());
        final var start = midArgument("start", statement.start());
        final var length = (statement.length() == null) ? null : midArgument("length", statement.length());
        final var value = expression(statement.value());
        checkStringUpdate(statement, "MID$", target, value);
        return statement.withTarget(target).withStart(start).withLength(length).withValue(value);
    }

    /**
     * Checks the target and the value of a statement that changes a string in place. The library
     * function copies the value, so a fixed-length string needs no copy here.
     */
    private void checkStringUpdate(final Statement statement,
                                   final String keyword,
                                   final IdentifierExpression target,
                                   final Expression value) {
        final var targetType = target.type();
        final var valueType = getType(value);
        if (target instanceof IdentifierNameExpression ine && symbols.isConstant(ine.getIdentifier().name())) {
            checkNotConstant(statement, target, valueType);
        } else if (Type.isKnown(targetType) && !(targetType instanceof Str || targetType instanceof FixedStr)) {
            final var msg = "expected variable of type string in " + keyword + ", not " + types.getTypeName(targetType);
            reportError(target, msg, new InvalidTypeException(msg, targetType));
        }
        if (Type.isKnown(valueType) && !(valueType instanceof Str)) {
            final var msg = "expected value of type string in " + keyword + ", not " + types.getTypeName(valueType);
            reportError(value, msg, new InvalidTypeException(msg, valueType));
        }
    }

    /**
     * Checks the start or length of a MID$ statement, and returns it converted to INTEGER. A
     * constant that is too large is an error, as in QuickBASIC. The generated code checks any
     * other value.
     */
    private Expression midArgument(final String name, final Expression expression) {
        final var parsed = expression(expression);
        final var type = getType(parsed);
        if (isNonNumeric(type)) {
            final var msg = name + " in MID$ must be numeric, not " + types.getTypeName(type);
            reportError(parsed, msg, new InvalidTypeException(msg, type));
            return parsed;
        }
        if (constantNumber(parsed).filter(value -> Math.rint(value) > QB_MAX_INTEGER).isPresent()) {
            final var msg = name + " in MID$ must be at most " + QB_MAX_INTEGER;
            reportError(parsed, msg, new InvalidValueException(msg, parsed.toString()));
            return parsed;
        }
        checkConversion(parsed, type, I64.INSTANCE);
        return makeCastExplicit(parsed, type, I64.INSTANCE);
    }

    /** Returns the value of {@code expression} if it is a numeric constant expression. */
    private Optional<Double> constantNumber(final Expression expression) {
        try {
            return EVALUATOR.evaluate(expression, symbols).map(literal -> Double.valueOf(literal.getValue()));
        } catch (NonConstantException | InvalidValueException _) {
            return Optional.empty();
        }
    }

    /** Checks that the variable assigned to is not a constant. */
    private void checkNotConstant(final Statement statement, final Expression lhsExpression, final Type rhsType) {
        if (lhsExpression instanceof IdentifierNameExpression ine && symbols.isConstant(ine.getIdentifier().name())) {
            String msg = "you cannot assign a new value to constant '" + ine.getIdentifier().name() + "'";
            reportError(statement.line(), statement.column(), msg, new InvalidTypeException(msg, rhsType));
        }
    }

    /** Warns if the variable written to is the counter of an enclosing FOR statement. */
    private void checkNotCounter(final Expression expression) {
        if (expression instanceof IdentifierNameExpression ine && activeCounters.contains(ine.getIdentifier().name())) {
            final var msg = "FOR index variable '" + ine.getIdentifier().name() + "' changed inside its loop";
            reportWarning(ine, msg, FOR_COUNTER_CHANGE);
        }
    }

    private ForStatement forStatement(final ForStatement statement) {
        final var counter = (IdentifierNameExpression) expression(statement.getCounter());
        checkCounter(counter);
        final var start = forExpression(statement, counter, statement.getStart());
        final var end = forExpression(statement, counter, statement.getEnd());
        final var step = (statement.getStep() == null) ? null : forExpression(statement, counter, statement.getStep());

        // Process all sub statements recursively
        activeCounters.push(counter.getIdentifier().name());
        final List<Statement> statements = statement.getStatements().stream().map(this::statement).toList();
        activeCounters.pop();

        return new ForStatement(statement.line(), statement.column(), counter, start, end, step,
                statement.isInclusive(), statements);
    }

    /**
     * Checks that the counter of a FOR statement is a numeric variable that no enclosing FOR
     * statement uses, and reports the first thing wrong with it.
     */
    private void checkCounter(final IdentifierNameExpression counter) {
        final var name = counter.getIdentifier().name();
        final var type = getType(counter);
        if (symbols.isConstant(name)) {
            final var msg = "FOR index variable '" + name + "' is a constant";
            reportError(counter, msg, new InvalidTypeException(msg, type));
        } else if (isNonNumeric(type)) {
            final var msg = "FOR index variable '" + name + "' must be numeric, not " + types.getTypeName(type);
            reportError(counter, msg, new InvalidTypeException(msg, type));
        } else if (activeCounters.contains(name)) {
            final var msg = "FOR index variable '" + name + "' already in use";
            reportError(counter, msg, new DuplicateException(msg, name));
        }
    }

    /**
     * Checks the start, end or step expression of a FOR statement, and returns it converted to the type
     * of the counter, as if it was assigned to the counter.
     */
    private Expression forExpression(final ForStatement statement,
                                     final IdentifierNameExpression counter,
                                     final Expression expression) {
        final var parsed = expression(expression);
        if (isNonNumeric(getType(counter))) {
            // The counter has been reported, and checking against its type would only repeat that
            return parsed;
        }
        final var type = getType(parsed);
        if (isNonNumeric(type)) {
            final var msg = "expression of type " + types.getTypeName(type) + " not allowed in FOR statement";
            reportError(parsed.line(), parsed.column(), msg, new InvalidTypeException(msg, type));
            return parsed;
        }
        return convertForAssignment(statement, counter, parsed);
    }

    private static boolean isNonNumeric(final Type type) {
        return Type.isKnown(type) && !(type instanceof NumericType);
    }

    /**
     * Checks that an EXIT FOR statement is inside a FOR loop. A WHILE or IF between the two does
     * not matter, since EXIT FOR leaves the innermost FOR loop.
     */
    private LoopExitStatement loopExitStatement(final LoopExitStatement statement) {
        if (activeCounters.isEmpty()) {
            final var msg = "EXIT FOR not within FOR...NEXT";
            reportError(statement, msg, new SemanticsException(msg));
        }
        return statement;
    }

    private WhileStatement whileStatement(WhileStatement statement) {
        Expression expression = expression(statement.getExpression());
        Type type = getType(expression);
        if (isNonNumeric(type)) {
            String msg = "expression of type " + types.getTypeName(type) + " not allowed in while statement";
            reportError(expression.line(), expression.column(), msg, new InvalidTypeException(msg, type));
        }

        // Process all sub statements recursively
        List<Statement> statements = statement.getStatements().stream().map(this::statement).toList();
        
        return statement.withExpression(expression).withStatements(statements);
    }

    @Override
    public Expression expression(Expression expression) {
        if (expression instanceof BinaryExpression binaryExpression) {
            final var left = expression(binaryExpression.getLeft());
            final var right = expression(binaryExpression.getRight());
            expression = binaryExpression.withLeft(left).withRight(right);
            checkType((BinaryExpression) expression);
            // Division-by-zero is detected on the raw literals, before any cast is inserted
            checkDivisionByZero((BinaryExpression) expression);
            expression = adaptIntegerConstant((BinaryExpression) expression);
            // Make the implicit conversion of the operands explicit (issue #52)
            expression = promoteBinaryOperands((BinaryExpression) expression);
        } else if (expression instanceof FunctionCallExpression functionCallExpression) {
            expression = functionCall(functionCallExpression);
        } else if (expression instanceof ArrayAccessExpression arrayAccessExpression) {
            expression = arrayAccessExpression(arrayAccessExpression);
        } else if (expression instanceof IdentifierDerefExpression identifierDerefExpression) {
            expression = identifierDerefExpression(identifierDerefExpression);
        } else if (expression instanceof IdentifierNameExpression identifierNameExpression) {
            expression = identifierNameExpression(identifierNameExpression);
        } else if (expression instanceof IntegerLiteral integerLiteral) {
            checkInteger(integerLiteral);
        } else if (expression instanceof FloatLiteral floatLiteral) {
            checkFloat(floatLiteral);
        } else if (expression instanceof UnaryExpression unaryExpression) {
            expression = unaryExpression(unaryExpression);
        }
        return expression;
    }

    private Expression unaryExpression(final UnaryExpression expression) {
        final var subExpr = expression(expression.getExpression());
        final var analysed = (UnaryExpression) expression.withExpression(subExpr);
        checkType(analysed);
        // NOT works on integers, so a float operand is rounded, as in QuickBASIC
        final var subType = getType(subExpr);
        if (analysed instanceof NotExpression && subType.isFloat()) {
            return analysed.withExpression(makeCastExplicit(subExpr, subType, I64.INSTANCE));
        }
        return analysed;
    }

    /**
     * Parses a function call expression. An FCE may also turn out be an array access expression,
     * in which case this method will instead return an array access expression. The array may be
     * undefined, in which case it is defined implicitly, as in QuickBASIC.
     */
	private Expression functionCall(FunctionCallExpression fce) {
        // Check and update arguments
        List<Expression> args = fce.getArgs().stream().map(this::expression).toList();
        // Get types of arguments
        List<Type> argTypes = types.getTypes(args);

        Identifier identifier = fce.getIdentifier();
        String name = identifier.name();

        if (symbols.containsArray(name) && functionCallArgsAreActuallyArrayIndices(argTypes, name)) {
            // If the identifier is actually an array identifier
            Type arrayType = symbols.getArrayType(name);
            // Evaluate as array access expression with original arguments
            return convertRead((IdentifierDerefExpression) expression(new ArrayAccessExpression(fce.line(), fce.column(),
                    identifier.withType(arrayType), fce.getArgs())));
        } else if (symbols.containsFunction(name)) {
            // If the identifier is a function identifier
            try {
                Function function;
                try {
                    // Match the function with the expected argument types
                    function = types.resolveFunction(name, argTypes, symbols);
                    identifier = function.getIdentifier();
                } catch (UndefinedException e) {
                    // Try again, but with all IDEs replaced by identifier name expressions when possible.
                    // The problem is that scalars and arrays have different namespaces. The parser may have
                    // chosen a scalar variable instead of an array variable. Note that this only happens
                    // when there is both a scalar variable and an array variable with the same name. See
                    // also method identifierDerefExpression(IdentifierDerefExpression).
                    args = replaceIdesWithInesForArrays(args, symbols);
                    argTypes = types.getTypes(args);
                    function = types.resolveFunction(name, argTypes, symbols);
                    identifier = function.getIdentifier();
                }

                final var resolvedArgs = convertArgs(args, argTypes, function);
                return foldLength(fce.withIdentifier(identifier).withArgs(resolvedArgs).withFunction(function));
            } catch (SemanticsException e) {
                reportUnmatchedCall(fce, argTypes, e);
            }
        } else if (symbols.containsArray(name)) {
            // The identifier is an array, but the arguments are not valid subscripts.
            // Note that this case is checked after functions, so that an identifier that
            // is both an array and a function is still resolved as a function.
            // The array is referenced whatever its subscripts turned out to be, so this counts
            // as a use of it; reporting it unused as well is a second message about correct code
            usageTracker.use(name);
            reportInvalidArraySubscripts(fce, name, argTypes, symbols.getArrayType(name).getDimensions());
        } else if (canBeImplicitArray(name, argTypes)) {
            // The identifier is an undefined array, so define it implicitly (QuickBASIC allows this)
            final var arrayType = Arr.from(args.size(), ((Fun) identifier.type()).getReturnType());
            defineImplicitArray(fce, name, arrayType);
            // Evaluate as array access expression with original arguments
            return expression(new ArrayAccessExpression(fce.line(), fce.column(), identifier.withType(arrayType), fce.getArgs()));
        } else {
            String msg = "undefined function: " + name;
            reportError(fce.line(), fce.column(), msg, new UndefinedException(msg, name));
        }

	    return unresolvedCall(fce);
    }

    /**
     * Returns the arguments of a call to {@code function}, converted to its parameter types. Warns
     * about a lossy conversion, and makes any implicit conversion explicit: a cast of a number
     * (issue #52), or a copy of a fixed-length string passed to a user-defined function.
     */
    private List<Expression> convertArgs(final List<Expression> args, final List<Type> argTypes, final Function function) {
        final var convertedArgs = new ArrayList<Expression>(args.size());
        for (int i = 0; i < argTypes.size(); i++) {
            final var actualType = argTypes.get(i);
            final var formalType = function.getArgTypes().get(i);
            checkConversion(args.get(i), actualType, formalType);
            final var arg = makeCastExplicit(args.get(i), actualType, formalType);
            // A user-defined function may return its argument, which may then be stored
            convertedArgs.add((function instanceof UserDefinedFunction) ? copyFixedString(arg) : arg);
        }
        return convertedArgs;
    }

    /**
     * Replaces a call to LEN with the length, if the argument is a fixed-length string. Calling
     * strlen would give the wrong length for a string that contains a NUL.
     */
    private static Expression foldLength(final Expression call) {
        if (call instanceof FunctionCallExpression fce
                && BF_LEN_STR.equals(fce.function())
                && fce.getArgs().getFirst() instanceof CastToStrExpression cast) {
            return new IntegerLiteral(fce.line(), fce.column(), cast.length());
        }
        return call;
    }

    /**
     * Reports why {@code argTypes} are not valid subscripts in an access of the array {@code name},
     * which has {@code dimensions} dimensions.
     */
    private void reportInvalidArraySubscripts(final Expression expression,
                                              final String name,
                                              final List<Type> argTypes,
                                              final int dimensions) {
        final String msg;
        if (argTypes.stream().allMatch(NumericType.class::isInstance)) {
            msg = "array '" + name + "' has " + dimensions + " dimension" + (dimensions == 1 ? "" : "s")
                    + ", not " + argTypes.size();
        } else {
            msg = "array '" + name + "' has non-integer subscript";
        }
        reportError(expression.line(), expression.column(), msg, new InvalidTypeException(msg, Arr.INSTANCE));
    }

    /**
     * Returns the given call with the unknown type, for a call that did not resolve. Its return
     * type is a guess the syntax visitor made from the name - the default type, or the type its
     * type specifier implies - and reporting anything about that guess names a mistake the
     * program does not contain: a% = cint("banan") warned that a double was turned into an
     * integer, on a call that has no type at all.
     */
    private static FunctionCallExpression unresolvedCall(final FunctionCallExpression fce) {
        final var identifier = fce.getIdentifier();
        final var type = (Fun) identifier.type();
        return fce.withIdentifier(identifier.withType(Fun.from(type.getArgTypes(), Unknown.INSTANCE)));
    }

    /**
     * Reports a call that matched no function, unless one of its arguments has already been
     * reported. Such an argument matches no overload, so the no-match here is that failure
     * travelling outwards, and reporting it would bury the real mistake under a list of
     * candidate signatures.
     */
    private void reportUnmatchedCall(final FunctionCallExpression fce,
                                     final List<Type> argTypes,
                                     final SemanticsException e) {
        if (Type.isKnown(argTypes.toArray(new Type[0]))) {
            reportError(fce.line(), fce.column(), e.getMessage(), e);
        }
    }

    /**
     * Returns {@code true} if a call of {@code name} with arguments of types {@code argTypes},
     * where {@code name} is neither an array nor a function, can be read as an access of an
     * implicitly defined array.
     */
    private boolean canBeImplicitArray(final String name, final List<Type> argTypes) {
        return !isFnName(name) && argsAreValidArraySubscripts(argTypes);
    }

    /**
     * Returns {@code true} if {@code name} starts with FN, which makes it the name of a
     * user-defined function, and never the name of a variable or an array.
     */
    private static boolean isFnName(final String name) {
        return name.regionMatches(true, 0, "FN", 0, 2);
    }

    /**
     * Returns {@code true} if the given types can be subscripts in an array access, that is,
     * if there is at least one of them and they are all numeric. A subscript that has already
     * been reported passes: what it should have been is not the mistake to report here.
     */
    private boolean argsAreValidArraySubscripts(final List<Type> argTypes) {
        return !argTypes.isEmpty()
                && argTypes.stream().allMatch(type -> !Type.isKnown(type) || type instanceof NumericType);
    }

    /**
     * Defines the array {@code name} of type {@code arrayType} implicitly, as QuickBASIC does for
     * arrays that are used without having been declared. Every dimension gets the inclusive upper
     * bound {@value #IMPLICIT_ARRAY_UPPER_BOUND}, making the array equivalent to one declared with
     * a DIM statement. The declaration is remembered, and added to the program by {@link #parse}.
     */
    private void defineImplicitArray(final Expression expression, final String name, final Arr arrayType) {
        reportUndefined(expression, name, "undefined array: " + name);

        // The upper bound of an array declaration is inclusive, so the size is one more than that,
        // just like for the subscripts of an explicit array declaration
        final Expression size = new IntegerLiteral(expression.line(), expression.column(), IMPLICIT_ARRAY_UPPER_BOUND + 1);
        final var subscripts = Collections.nCopies(arrayType.getDimensions(), size);
        final var declaration = new ArrayDeclaration(expression.line(), expression.column(), name, arrayType, subscripts);

        // Arrays are global in Basic, also when first used inside a user-defined function
        symbols.addGlobalArray(new Identifier(name, arrayType), declaration);
        implicitArrays.add(declaration);
    }

    /**
     * Replaces identifier deref expressions with identifier name expressions when
     * there exists an array with the given name.
     */
    public List<Expression> replaceIdesWithInesForArrays(final List<Expression> args, final SymbolTable symbols) {
        return args.stream().map(expression -> replaceSingleIdeWithIne(expression, symbols)).toList();
    }

    /**
     * Replaces a single IDE with an INE if there exists an array with the name given
     * in the IDE.
     */
    private Expression replaceSingleIdeWithIne(final Expression expression, SymbolTable symbols) {
        if (expression instanceof CastToStrExpression cast) {
            final var replaced = replaceSingleIdeWithIne(cast.getExpression(), symbols);
            return (replaced instanceof IdentifierNameExpression) ? replaced : expression;
        }
        if (expression instanceof IdentifierDerefExpression ide) {
            final var name = ide.getIdentifier().name();
            if (symbols.containsArray(name)) {
                return new IdentifierNameExpression(ide.line(), ide.column(), symbols.getArrayIdentifier(name));
            }
        }
        return expression;
    }

    /**
     * Returns {@code true} if the list of function call argument types are actually indices in an array access.
     * The arguments must all be numerical, and must be as many as the number of array dimensions.
     */
    private boolean functionCallArgsAreActuallyArrayIndices(final List<Type> argTypes, final String name) {
        if (argTypes.isEmpty()) {
            return false;
        }
        if (!argTypes.stream().allMatch(NumericType.class::isInstance)) {
            return false;
        }
        return argTypes.size() == symbols.getArrayType(name).getDimensions();
    }

    private Expression arrayAccessExpression(ArrayAccessExpression expression) {
        Identifier identifier = expression.getIdentifier();
        final String name = identifier.name();
        if (symbols.containsArray(name)) {
            usageTracker.use(name);
            // If the identifier is present in the symbol table, reuse that one
            identifier = symbols.getArrayIdentifier(name);
        } else {
            // The array is undefined, so define it implicitly (QuickBASIC allows this)
            defineImplicitArray(expression, name, (Arr) identifier.type());
        }
        final List<Expression> subscripts = expression.getSubscripts().stream().map(this::expression).toList();

        // Check that the subscripts are numeric, and that there are as many of them as the
        // array has dimensions. Return the original expression if not, since the updated
        // expression below requires the number of subscripts to match the number of dimensions.
        final var subscriptTypes = types.getTypes(subscripts);
        final int dimensions = ((Arr) identifier.type()).getDimensions();
        if (subscripts.size() != dimensions || !argsAreValidArraySubscripts(subscriptTypes)) {
            reportInvalidArraySubscripts(expression, name, subscriptTypes, dimensions);
            return expression;
        }

        // For each subscript, warn about a lossy conversion, and make it explicit (issue #52)
        final List<Expression> castSubscripts = subscripts.stream().map(subscript -> {
            final var type = getType(subscript);
            checkConversion(subscript, type, I64.INSTANCE);
            return makeCastExplicit(subscript, type, I64.INSTANCE);
        }).toList();

        return expression.withIdentifier(identifier).withSubscripts(castSubscripts);
    }

    private Expression identifierNameExpression(IdentifierNameExpression expression) {
        String name = expression.getIdentifier().name();
        if (symbols.contains(name)) {
            usageTracker.use(name);
            return expression.withIdentifier(symbols.getIdentifier(name));
        } else {
            reportUndefined(expression, name, "undefined variable: " + name);
            symbols.addVariable(expression.getIdentifier());
            return expression;
        }
    }

    /**
     * Parses an identifier dereference expression. An IDE may also turn out be a function call
     * to a function with no arguments, in which case this method will instead return a function
     * call expression. An IDE may also turn out to be a reference to an array (not to an array
     * element), in which case this method will return an identifier name expression. A read of a
     * fixed-length string is explicitly converted to a string value.
     */
    private Expression identifierDerefExpression(IdentifierDerefExpression ide) {
        String name = ide.getIdentifier().name();
        if (symbols.contains(name)) {
            usageTracker.use(name);
            // If the identifier is a string constant, return a string literal instead
            // We cannot dereference a string constant like we can a string variable
            if (symbols.isConstant(name) && symbols.getType(name) instanceof Str) {
                return new StringLiteral(ide.line(), ide.column(), (String) symbols.getValue(name));
            }
            // If the identifier is present in the symbol table, reuse that one
            Identifier definedIdentifier = symbols.getIdentifier(name);
            return convertRead(ide.withIdentifier(definedIdentifier));
        } else if (symbols.containsArray(name)) {
            usageTracker.use(name);
            // Identifier is a reference to an array (not an array access expression),
            // return an identifier name expression instead
            Identifier definedIdentifier = symbols.getArrayIdentifier(name);
            return new IdentifierNameExpression(ide.line(), ide.column(), definedIdentifier);
        } else if (symbols.containsFunction(name)) {
            // Identifier is a function with no arguments, return a function call expression instead
            final var function = symbols.getFunction(name, List.of());
            return new FunctionCallExpression(ide.line(), ide.column(), function.getIdentifier(), List.of(), function);
        } else if (isFnName(name)) {
            String msg = "undefined function: " + name;
            reportError(ide.line(), ide.column(), msg, new UndefinedException(msg, name));
            return ide.withIdentifier(ide.getIdentifier().withType(Unknown.INSTANCE));
        } else {
            reportUndefined(ide, name, "undefined variable: " + name);
            // If the identifier is undefined, add it to the symbol table now
            symbols.addVariable(ide.getIdentifier());
            return ide;
        }
    }

    /**
     * Tracks the usage of variable {@code name}, unless the syntax visitor has rejected the name.
     */
    private void declareUsage(final String name, final Node declaration) {
        if (!rejectedNames.contains(name)) {
            usageTracker.declare(name, declaration);
        }
    }

    /**
     * Warns about the undefined variable or array {@code name}, unless the syntax visitor has rejected the name.
     */
    private void reportUndefined(final Node node, final String name, final String msg) {
        if (!rejectedNames.contains(name)) {
            reportWarning(node, msg, UNDEFINED_VARIABLE);
        }
    }

    private void checkInteger(IntegerLiteral literal) {
        if (!ExpressionUtils.fits(literal)) {
            final var value = literal.getValue();
            final var msg = "integer out of range: " + value;
            reportError(literal, msg, new InvalidValueException(msg, value));
        }
    }

    private void checkFloat(final FloatLiteral literal) {
        final String value = literal.getValue();
        final double parsedValue = (literal.type() instanceof F32) ? Float.parseFloat(value) : Double.parseDouble(value);
        if (Double.isInfinite(parsedValue)) {
            String msg = "float out of range: " + value;
            reportError(literal, msg, new InvalidValueException(msg, value));
        }
    }

    private void checkDivisionByZero(final BinaryExpression expression) {
		if (expression instanceof DivExpression || expression instanceof IDivExpression || expression instanceof ModExpression) {
            try {
                ExpressionUtils.checkDivisionByZero(expression);
            } catch (InvalidValueException e) {
                reportError(expression, e.getMessage(), e);
            }
		}
	}

    private void checkType(final UnaryExpression expression) {
        checkOperandTypes(expression, getType(expression.getExpression()));
    }

    private void checkType(final BinaryExpression expression) {
        checkOperandTypes(expression, getType(expression.getLeft()), getType(expression.getRight()));
    }

    /**
     * Reports operands their operator does not accept, naming the operator and the operand types.
     * The message comes from the operator's own rule, so it reads the same here as it does in the
     * languages that state their operators as semantics-parser components.
     *
     * <p>The expression itself is deliberately absent from the message: rendering it would print
     * the AST's spelling rather than the programmer's, turning {@code MOD} into {@code %}.
     */
    private void checkOperandTypes(final Expression expression, final Type... operandTypes) {
        final var operator = operatorOf(expression);
        if (operator.rule().accepts(operandTypes)) {
            return;
        }
        final var msg = operator.rule().message(Operands.of(types, operator.verb(), operandTypes));
        reportError(expression, msg, new SemanticsException(msg));
    }

    /**
     * Returns what the given operator is called in a diagnostic, and what it demands of its
     * operands. An operator that is not listed is required to be numeric, and named after its
     * node class: a missing entry must refuse a program loudly rather than let it reach the
     * backend, which would fail on generated code the programmer never wrote.
     */
    private static Operator operatorOf(final Expression expression) {
        final var operator = OPERATORS.get(expression.getClass());
        if (operator != null) {
            return operator;
        }
        final var name = expression.getClass().getSimpleName().replace("Expression", "");
        return new Operator(name.toLowerCase(Locale.ROOT), NUMERIC);
    }

    /**
     * Returns the type of the given expression, reporting an expression that has none. The
     * fallback is the unknown type, which every check accepts, so that the rest of the program
     * is analysed without a second message about a type the compiler invented.
     */
    private Type getType(Expression expression) {
        try {
            return types.getType(expression);
        } catch (SemanticsException se) {
            reportError(expression, se.getMessage(), se);
            return Unknown.INSTANCE;
        }
    }

    /**
     * Warns if converting {@code expression} from {@code sourceType} to {@code targetType} can lose
     * information. An INTEGER literal or constant loses nothing if the target type holds its value.
     */
    private void checkConversion(final Expression expression, final Type sourceType, final Type targetType) {
        if (!types.isLossyConversion(sourceType, targetType) || isHeldConstant(expression, targetType)) {
            return;
        }
        final var conversion = types.getTypeName(sourceType) + " to " + types.getTypeName(targetType);
        if (sourceType.isInteger()) {
            reportWarning(expression, "implicit conversion loses integer precision: " + conversion, INTEGER_CONVERSION);
        } else if (targetType.isFloat()) {
            reportWarning(expression, "implicit conversion loses floating-point precision: " + conversion, FLOAT_CONVERSION);
        } else {
            reportWarning(expression, "implicit conversion turns floating-point number into integer: " + conversion, FLOAT_CONVERSION);
        }
    }

    /**
     * Gives an INTEGER literal or constant operand the type of the other operand, if that type holds
     * its value. A small literal is then like QuickBASIC's 16-bit INTEGER, so {@code l& + 1} is LONG
     * and {@code s! * 2} is SINGLE.
     */
    private BinaryExpression adaptIntegerConstant(final BinaryExpression expression) {
        final var left = expression.getLeft();
        final var right = expression.getRight();
        final var leftType = getType(left);
        final var rightType = getType(right);
        // An integer operator rounds a float operand to INTEGER, so adapting to a float is pointless
        if (isIntegerOperator(expression) && (leftType.isFloat() || rightType.isFloat())) {
            return expression;
        }
        if (isHeldConstant(right, leftType) && integerConstantValue(left).isEmpty()) {
            return expression.withRight(adaptTo(right, leftType));
        } else if (isHeldConstant(left, rightType) && integerConstantValue(right).isEmpty()) {
            return expression.withLeft(adaptTo(left, rightType));
        }
        return expression;
    }

    /** Returns the INTEGER literal or constant {@code expression} converted to {@code type}. */
    private static Expression adaptTo(final Expression expression, final Type type) {
        if (expression instanceof IntegerLiteral literal && type.isInteger()) {
            return literal.withType(type);
        }
        return makeCastExplicit(expression, I64.INSTANCE, type);
    }

    /** Returns true if {@code expression} is an INTEGER literal or constant whose value {@code type} holds. */
    private boolean isHeldConstant(final Expression expression, final Type type) {
        return integerConstantValue(expression).filter(value -> BasicTypeManager.holdsExactly(type, value)).isPresent();
    }

    /** Returns the value of {@code expression} if it is an INTEGER literal or constant. */
    private Optional<Long> integerConstantValue(final Expression expression) {
        if (expression instanceof IntegerLiteral literal && literal.type() instanceof I64) {
            return Optional.of(literal.asBigInteger().longValue());
        } else if (expression instanceof IdentifierDerefExpression ide && getType(ide) instanceof I64) {
            final var name = ide.getIdentifier().name();
            if (symbols.contains(name) && symbols.isConstant(name)) {
                return Optional.of(Long.parseLong((String) symbols.getValue(name)));
            }
        }
        return Optional.empty();
    }

    /**
     * Makes an implicit numeric conversion explicit by wrapping {@code expression} in a cast node.
     *
     * @see BasicTypeManager#castTo(Expression, Type, Type)
     */
    private static Expression makeCastExplicit(final Expression expression, final Type sourceType, final Type destType) {
        return BasicTypeManager.castTo(expression, sourceType, destType);
    }

    /**
     * Converts a read of a fixed-length string variable or array element to a string value.
     * Returns a read of any other type unchanged.
     */
    private static Expression convertRead(final IdentifierDerefExpression read) {
        return (read.type() instanceof FixedStr) ? new CastToStrExpression(read.line(), read.column(), read) : read;
    }

    /**
     * Returns an expression that copies the value of a fixed-length string, which would otherwise
     * change with the variable it was read from. Returns any other expression unchanged.
     */
    private static Expression copyFixedString(final Expression expression) {
        if (expression instanceof CastToStrExpression cast) {
            final var length = new IntegerLiteral(cast.line(), cast.column(), cast.length());
            return new FunctionCallExpression(cast.line(), cast.column(), BF_LEFT_STR_I64.getIdentifier(),
                    List.of(cast, length), BF_LEFT_STR_I64);
        }
        return expression;
    }

    /**
     * Converts both operands of a numeric binary expression to the type the operator computes in,
     * by explicit cast nodes. Other operands, such as strings, are returned unchanged.
     *
     * @see #operandType(BinaryExpression, Type, Type)
     */
    private Expression promoteBinaryOperands(final BinaryExpression expression) {
        final var leftType = getType(expression.getLeft());
        final var rightType = getType(expression.getRight());
        if (!(leftType instanceof NumericType && rightType instanceof NumericType)) {
            return expression;
        }
        final var type = operandType(expression, leftType, rightType);
        return expression
                .withLeft(makeCastExplicit(expression.getLeft(), leftType, type))
                .withRight(makeCastExplicit(expression.getRight(), rightType, type));
    }

    /**
     * Returns the type a numeric binary expression computes in. These are QuickBASIC 4.5's rules,
     * scaled to JCC's 64-bit INTEGER (see docs/architecture/language-semantics.md):
     *
     * <ul>
     *     <li>{@code \}, MOD and the bitwise operators compute in LONG if both operands are LONG,
     *     and otherwise in INTEGER. A float operand is rounded to even.</li>
     *     <li>{@code /} and {@code ^} compute in SINGLE if both operands are SINGLE, and otherwise
     *     in DOUBLE.</li>
     *     <li>The other operators compute in the wider integer type if both operands are integers.
     *     Otherwise, they compute in SINGLE if both operands are SINGLE, and in DOUBLE if not,
     *     because no SINGLE holds every INTEGER or LONG.</li>
     * </ul>
     */
    private static Type operandType(final BinaryExpression expression, final Type left, final Type right) {
        if (isIntegerOperator(expression) || (!isFloatOperator(expression) && left.isInteger() && right.isInteger())) {
            return (left instanceof I32 && right instanceof I32) ? I32.INSTANCE : I64.INSTANCE;
        }
        return (left instanceof F32 && right instanceof F32) ? F32.INSTANCE : F64.INSTANCE;
    }

    /**
     * Returns true if the given operator computes in floats only.
     */
    private static boolean isFloatOperator(final BinaryExpression expression) {
        return expression instanceof DivExpression || expression instanceof PowExpression;
    }

    /**
     * Returns true if the given operator computes in integers only.
     */
    private static boolean isIntegerOperator(final BinaryExpression expression) {
        return expression instanceof IDivExpression
                || expression instanceof ModExpression
                || expression instanceof BitwiseExpression;
    }
}
