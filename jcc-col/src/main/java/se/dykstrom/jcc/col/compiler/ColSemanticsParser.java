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

package se.dykstrom.jcc.col.compiler;

import se.dykstrom.jcc.col.ast.expression.AnonymousFunctionExpression;
import se.dykstrom.jcc.col.ast.expression.BecomeExpression;
import se.dykstrom.jcc.col.ast.expression.ChainedRelationalExpression;
import se.dykstrom.jcc.col.ast.expression.MalformedFloatLiteral;
import se.dykstrom.jcc.col.ast.expression.MalformedStringLiteral;
import se.dykstrom.jcc.col.ast.statement.FunCallStatement;
import se.dykstrom.jcc.col.ast.statement.TypeDefStatement;
import se.dykstrom.jcc.col.ast.statement.ValDeclarationStatement;
import se.dykstrom.jcc.col.semantics.BecomeSemanticsUtils;
import se.dykstrom.jcc.col.semantics.LambdaLifter;
import se.dykstrom.jcc.col.semantics.ValNames;
import se.dykstrom.jcc.col.semantics.expression.AnonymousFunctionSemanticsParser;
import se.dykstrom.jcc.col.semantics.expression.BecomeSemanticsParser;
import se.dykstrom.jcc.col.semantics.expression.ChainedRelationalSemanticsParser;
import se.dykstrom.jcc.col.semantics.expression.MalformedFloatSemanticsParser;
import se.dykstrom.jcc.col.semantics.expression.MalformedStringSemanticsParser;
import se.dykstrom.jcc.col.semantics.statement.ConstSemanticsParser;
import se.dykstrom.jcc.col.semantics.statement.FunBodySemanticsParser;
import se.dykstrom.jcc.col.semantics.statement.FunCallSemanticsParser;
import se.dykstrom.jcc.col.semantics.statement.FunSignatureSemanticsParser;
import se.dykstrom.jcc.col.semantics.statement.TypeDefSemanticsParser;
import se.dykstrom.jcc.col.semantics.statement.ValSemanticsParser;
import se.dykstrom.jcc.col.semantics.statement.WhileSemanticsParser;
import se.dykstrom.jcc.col.type.ColTypeManager;
import se.dykstrom.jcc.common.ast.AddExpression;
import se.dykstrom.jcc.common.ast.AndExpression;
import se.dykstrom.jcc.common.ast.AstProgram;
import se.dykstrom.jcc.common.ast.ConstDeclarationStatement;
import se.dykstrom.jcc.common.ast.DivExpression;
import se.dykstrom.jcc.common.ast.EqualExpression;
import se.dykstrom.jcc.common.ast.Expression;
import se.dykstrom.jcc.common.ast.FloatLiteral;
import se.dykstrom.jcc.common.ast.FunctionCallExpression;
import se.dykstrom.jcc.common.ast.FunctionDefinitionStatement;
import se.dykstrom.jcc.common.ast.GreaterExpression;
import se.dykstrom.jcc.common.ast.GreaterOrEqualExpression;
import se.dykstrom.jcc.common.ast.IDivExpression;
import se.dykstrom.jcc.common.ast.IdentifierDerefExpression;
import se.dykstrom.jcc.common.ast.IfExpression;
import se.dykstrom.jcc.common.ast.IntegerLiteral;
import se.dykstrom.jcc.common.ast.LessExpression;
import se.dykstrom.jcc.common.ast.LessOrEqualExpression;
import se.dykstrom.jcc.common.ast.LogicalAndExpression;
import se.dykstrom.jcc.common.ast.LogicalNotExpression;
import se.dykstrom.jcc.common.ast.LogicalOrExpression;
import se.dykstrom.jcc.common.ast.LogicalXorExpression;
import se.dykstrom.jcc.common.ast.ModExpression;
import se.dykstrom.jcc.common.ast.MulExpression;
import se.dykstrom.jcc.common.ast.NegateExpression;
import se.dykstrom.jcc.common.ast.NotEqualExpression;
import se.dykstrom.jcc.common.ast.NotExpression;
import se.dykstrom.jcc.common.ast.OrExpression;
import se.dykstrom.jcc.common.ast.Statement;
import se.dykstrom.jcc.common.ast.SubExpression;
import se.dykstrom.jcc.common.ast.WhileStatement;
import se.dykstrom.jcc.common.ast.XorExpression;
import se.dykstrom.jcc.common.compiler.AbstractSemanticsParser;
import se.dykstrom.jcc.common.error.CompilationErrorListener;
import se.dykstrom.jcc.common.error.SemanticsException;
import se.dykstrom.jcc.common.semantics.VariableUsageTracker;
import se.dykstrom.jcc.common.semantics.expression.BinarySemanticsParser;
import se.dykstrom.jcc.common.semantics.expression.ExpressionSemanticsParser;
import se.dykstrom.jcc.common.semantics.expression.FloatSemanticsParser;
import se.dykstrom.jcc.common.semantics.expression.FunctionCallSemanticsParser;
import se.dykstrom.jcc.common.semantics.expression.IdentifierDerefSemanticsParser;
import se.dykstrom.jcc.common.semantics.expression.IfSemanticsParser;
import se.dykstrom.jcc.common.semantics.expression.IntegerSemanticsParser;
import se.dykstrom.jcc.common.semantics.expression.UnarySemanticsParser;
import se.dykstrom.jcc.common.semantics.statement.StatementSemanticsParser;
import se.dykstrom.jcc.common.symbols.SymbolTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static se.dykstrom.jcc.col.semantics.expression.ColOperandTypeRules.NOT_OPAQUE;
import static se.dykstrom.jcc.col.semantics.expression.ColOperandTypeRules.NOT_STRINGS;
import static se.dykstrom.jcc.col.semantics.expression.ColOperandTypeRules.OPAQUE_ADD;
import static se.dykstrom.jcc.col.semantics.expression.ColOperandTypeRules.OPAQUE_EQUALITY;
import static se.dykstrom.jcc.col.semantics.expression.ColOperandTypeRules.OPAQUE_NUMERIC;
import static se.dykstrom.jcc.col.semantics.expression.ColOperandTypeRules.SAME_OPAQUE;
import static se.dykstrom.jcc.common.semantics.expression.OperandTypeRule.BOOLEAN;
import static se.dykstrom.jcc.common.semantics.expression.OperandTypeRule.FLOAT;
import static se.dykstrom.jcc.common.semantics.expression.OperandTypeRule.INTEGER;
import static se.dykstrom.jcc.common.semantics.expression.OperandTypeRule.NUMERIC;
import static se.dykstrom.jcc.common.semantics.expression.OperandTypeRule.STRINGS;
import static se.dykstrom.jcc.common.semantics.expression.OperandValueRule.NON_ZERO_DIVISOR;
import static se.dykstrom.jcc.common.error.Warning.UNUSED_VARIABLE;

public class ColSemanticsParser extends AbstractSemanticsParser<ColTypeManager> {

    private final Map<Class<? extends Statement>, StatementSemanticsParser<? extends Statement>> statementComponentsPass1 = new HashMap<>();
    private final Map<Class<? extends Statement>, StatementSemanticsParser<? extends Statement>> statementComponentsPass2 = new HashMap<>();
    private final Map<Class<? extends Statement>, StatementSemanticsParser<? extends Statement>> statementComponentsPass3 = new HashMap<>();
    private final Map<Class<? extends Expression>, ExpressionSemanticsParser<? extends Expression>> expressionComponents = new HashMap<>();

    /** Tracks variable declaration and usage for unused variable warnings. */
    private final VariableUsageTracker usageTracker = new VariableUsageTracker();

    /** Collects the top-level functions synthesized from anonymous functions. */
    private final LambdaLifter lambdaLifter = new LambdaLifter();

    /** Gives every val a unique name for code generation. */
    private final ValNames valNames = new ValNames();

    public ColSemanticsParser(final CompilationErrorListener errorListener,
                              final SymbolTable symbolTable,
                              final ColTypeManager typeManager) {
        super(errorListener, symbolTable, typeManager);

        // Statements, pass 1
        statementComponentsPass1.put(FunctionDefinitionStatement.class, new FunSignatureSemanticsParser<>(this));
        statementComponentsPass1.put(TypeDefStatement.class, new TypeDefSemanticsParser<>(this));

        // Statements, pass 2
        statementComponentsPass2.put(ConstDeclarationStatement.class, new ConstSemanticsParser<>(this, usageTracker));

        // Statements, pass 3
        statementComponentsPass3.put(FunCallStatement.class, new FunCallSemanticsParser<>(this));
        statementComponentsPass3.put(FunctionDefinitionStatement.class, new FunBodySemanticsParser<>(this, usageTracker));
        statementComponentsPass3.put(ValDeclarationStatement.class, new ValSemanticsParser<>(this, usageTracker, valNames));
        statementComponentsPass3.put(WhileStatement.class, new WhileSemanticsParser<>(this));

        // Expressions
        expressionComponents.put(AddExpression.class, new BinarySemanticsParser<>(this, "add", OPAQUE_ADD, NUMERIC.or(STRINGS).or(SAME_OPAQUE)));
        expressionComponents.put(AnonymousFunctionExpression.class, new AnonymousFunctionSemanticsParser<>(this, usageTracker, lambdaLifter));
        expressionComponents.put(AndExpression.class, new BinarySemanticsParser<>(this, "bitwise-and", NOT_OPAQUE, INTEGER));
        expressionComponents.put(BecomeExpression.class, new BecomeSemanticsParser<>(this));
        expressionComponents.put(ChainedRelationalExpression.class, new ChainedRelationalSemanticsParser<>(this));
        expressionComponents.put(MalformedFloatLiteral.class, new MalformedFloatSemanticsParser<>(this));
        expressionComponents.put(MalformedStringLiteral.class, new MalformedStringSemanticsParser<>(this));
        expressionComponents.put(DivExpression.class, new BinarySemanticsParser<>(this, "divide", NON_ZERO_DIVISOR, NOT_OPAQUE, FLOAT));
        expressionComponents.put(EqualExpression.class, new BinarySemanticsParser<>(this, "compare", OPAQUE_EQUALITY));
        expressionComponents.put(FloatLiteral.class, new FloatSemanticsParser<>(this));
        expressionComponents.put(FunctionCallExpression.class, new FunctionCallSemanticsParser<>(this, usageTracker));
        expressionComponents.put(GreaterExpression.class, new BinarySemanticsParser<>(this, "compare", OPAQUE_NUMERIC, NOT_STRINGS, NUMERIC.or(SAME_OPAQUE)));
        expressionComponents.put(GreaterOrEqualExpression.class, new BinarySemanticsParser<>(this, "compare", OPAQUE_NUMERIC, NOT_STRINGS, NUMERIC.or(SAME_OPAQUE)));
        expressionComponents.put(IdentifierDerefExpression.class, new IdentifierDerefSemanticsParser<>(this, usageTracker));
        expressionComponents.put(IDivExpression.class, new BinarySemanticsParser<>(this, "divide", NON_ZERO_DIVISOR, NOT_OPAQUE, INTEGER));
        expressionComponents.put(IfExpression.class, new IfSemanticsParser<>(this));
        expressionComponents.put(IntegerLiteral.class, new IntegerSemanticsParser<>(this));
        expressionComponents.put(LessExpression.class, new BinarySemanticsParser<>(this, "compare", OPAQUE_NUMERIC, NOT_STRINGS, NUMERIC.or(SAME_OPAQUE)));
        expressionComponents.put(LessOrEqualExpression.class, new BinarySemanticsParser<>(this, "compare", OPAQUE_NUMERIC, NOT_STRINGS, NUMERIC.or(SAME_OPAQUE)));
        expressionComponents.put(LogicalAndExpression.class, new BinarySemanticsParser<>(this, "logical-and", NOT_OPAQUE, BOOLEAN));
        expressionComponents.put(LogicalNotExpression.class, new UnarySemanticsParser<>(this, "logical-not", NOT_OPAQUE, BOOLEAN));
        expressionComponents.put(LogicalOrExpression.class, new BinarySemanticsParser<>(this, "logical-or", NOT_OPAQUE, BOOLEAN));
        expressionComponents.put(LogicalXorExpression.class, new BinarySemanticsParser<>(this, "logical-xor", NOT_OPAQUE, BOOLEAN));
        expressionComponents.put(ModExpression.class, new BinarySemanticsParser<>(this, "mod", NON_ZERO_DIVISOR, NOT_OPAQUE, INTEGER));
        expressionComponents.put(MulExpression.class, new BinarySemanticsParser<>(this, "multiply", NOT_OPAQUE, NUMERIC));
        expressionComponents.put(NegateExpression.class, new UnarySemanticsParser<>(this, "negate", NOT_OPAQUE, NUMERIC));
        expressionComponents.put(NotEqualExpression.class, new BinarySemanticsParser<>(this, "compare", OPAQUE_EQUALITY));
        expressionComponents.put(NotExpression.class, new UnarySemanticsParser<>(this, "bitwise-not", NOT_OPAQUE, INTEGER));
        expressionComponents.put(OrExpression.class, new BinarySemanticsParser<>(this, "bitwise-or", NOT_OPAQUE, INTEGER));
        expressionComponents.put(SubExpression.class, new BinarySemanticsParser<>(this, "subtract", OPAQUE_NUMERIC, NUMERIC.or(SAME_OPAQUE)));
        expressionComponents.put(XorExpression.class, new BinarySemanticsParser<>(this, "bitwise-xor", NOT_OPAQUE, INTEGER));
    }

    @Override
    public AstProgram parse(final AstProgram program) throws SemanticsException {
        lambdaLifter.clear();
        valNames.clear();
        final var statementsAfterPass1 = program.getStatements().stream().map(this::pass1).toList();
        // Consts are parsed in pass 2, after pass 1, so that an initializer can call any conversion
        // function a type defines, and before pass 3, so that every function body and top-level
        // statement sees every const
        final var statementsAfterPass2 = statementsAfterPass1.stream().map(this::pass2).toList();
        // Pass 3 runs in a top-level scope so that vals are invisible to function bodies
        // (function scopes are built from the global symbol table) and are discarded
        // before code generation, where they become locals of the synthesized main function
        final var statementsAfterPass3 = withLocalSymbolTable(
                () -> statementsAfterPass2.stream().map(this::statement).toList()
        );
        usageTracker.check((n, m) -> reportWarning(n, m, UNUSED_VARIABLE));
        // Anonymous functions have been replaced by references to lifted functions, so a become in
        // one of their bodies is now inside a function body, and no longer seen by this check
        BecomeSemanticsUtils.checkNoTopLevelBecome(statementsAfterPass3, (n, m) -> reportError(n, m, new SemanticsException(m)));
        if (errorListener.hasErrors()) {
            throw new SemanticsException("Semantics error: " + errorListener.getErrors());
        }
        // Prepend the functions lifted from anonymous functions: code generation discovers the
        // functions to emit among the top-level statements. Function definitions emit no code in
        // place, so this does not disturb execution order.
        final var statements = new ArrayList<Statement>(lambdaLifter.functions());
        statements.addAll(statementsAfterPass3);
        return program.withStatements(statements);
    }

    private Statement pass1(final Statement statement) {
        return parse(statementComponentsPass1, statement);
    }

    private Statement pass2(final Statement statement) {
        return parse(statementComponentsPass2, statement);
    }

    private Statement pass3(final Statement statement) {
        return parse(statementComponentsPass3, statement);
    }

    @Override
    public Statement statement(final Statement statement) {
        return pass3(statement);
    }

    @Override
    public Expression expression(final Expression expression) {
        return getComponent(expression).map(c -> c.parse(expression)).orElse(expression);
    }

    @SuppressWarnings("unchecked")
    private static Statement parse(final Map<Class<? extends Statement>, StatementSemanticsParser<? extends Statement>> components,
                                   final Statement statement) {
        final var component = (StatementSemanticsParser<Statement>) components.get(statement.getClass());
        return (component != null) ? component.parse(statement) : statement;
    }

    @SuppressWarnings("unchecked")
    private Optional<ExpressionSemanticsParser<Expression>> getComponent(final Expression expression) {
        final var clazz = (expression != null) ? expression.getClass() : null;
        return Optional.ofNullable((ExpressionSemanticsParser<Expression>) expressionComponents.get(clazz));
    }
}
