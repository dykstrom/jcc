/*
 * Copyright (C) 2017 Johan Dykstrom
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

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.misc.Interval;
import org.antlr.v4.runtime.tree.TerminalNode;
import org.antlr.v4.runtime.tree.Trees;
import se.dykstrom.jcc.basic.ast.expression.EqvExpression;
import se.dykstrom.jcc.basic.ast.expression.ImpExpression;
import se.dykstrom.jcc.basic.ast.statement.*;
import se.dykstrom.jcc.basic.compiler.BasicParser.*;
import se.dykstrom.jcc.basic.type.BasicTypeManager;
import se.dykstrom.jcc.basic.type.SizedNamedType;
import se.dykstrom.jcc.common.ast.*;
import se.dykstrom.jcc.common.error.CompilationErrorListener;
import se.dykstrom.jcc.common.error.InvalidNameException;
import se.dykstrom.jcc.common.error.SyntaxException;
import se.dykstrom.jcc.common.types.*;
import se.dykstrom.jcc.common.utils.FormatUtils;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.util.Objects.requireNonNull;
import static se.dykstrom.jcc.antlr4.Antlr4Utils.isValid;
import static se.dykstrom.jcc.common.symbols.Scope.GLOBAL;

/**
 * The syntax visitor for the BASIC language, used to build an AST from an ANTLR parse tree.
 *
 * @author Johan Dykstrom
 */
@SuppressWarnings("unchecked")
public class BasicSyntaxVisitor extends BasicBaseVisitor<Node> {

    private static final Pattern FLOAT_PATTERN = Pattern.compile(
            "^(?<sign>-)?(?<number>\\d+(?:\\.\\d*)?|\\.\\d+)(?<exponent>[deDE](?<exponentSign>[-+])?\\d+)?(?<suffix>[#!])?$");

    /** A float literal with more significant digits than this is a DOUBLE, as in QuickBASIC. */
    private static final int MAX_SINGLE_DIGITS = 7;

    /** The type of a name with no type specifier, AS clause or DEFtype letter, as in QuickBASIC. */
    private static final Type DEFAULT_TYPE = F32.INSTANCE;

    /**
     * What to say about each QuickBASIC construct JCC does not implement, keyed by the last token
     * of its keyword. The last token rather than the first, so that END SELECT keys on SELECT and
     * PRINT USING on USING, and so every keyword of a construct maps to the one message.
     */
    private static final Map<Integer, String> UNSUPPORTED_MESSAGES = unsupportedMessages();

    /** The BASIC operator each C-style operator has to be written as. */
    private static final Map<Integer, String> C_STYLE_OPERATORS = Map.of(
            BasicParser.EQ_EQ, "=",
            BasicParser.BANG_EQ, "<>",
            BasicParser.AMP_AMP, "AND",
            BasicParser.PIPE_PIPE, "OR"
    );

    /** What each C-style operator is told, before the suggested rewrite is appended. */
    private static final Map<Integer, String> C_STYLE_RULES = Map.of(
            BasicParser.EQ_EQ, "BASIC uses '=' for equality, not '=='",
            BasicParser.BANG_EQ, "BASIC uses '<>' for inequality, not '!='",
            BasicParser.AMP_AMP, "BASIC uses 'AND', not '&&'",
            BasicParser.PIPE_PIPE, "BASIC uses 'OR', not '||'"
    );

    /** What each radix is called, and what its digits are, keyed by its letter. */
    private static final Map<Character, Radix> RADIX_NAMES = Map.of(
            'H', new Radix("hexadecimal", "hexadecimal digit (0-9, A-F)"),
            'O', new Radix("octal", "octal digit (0-7)")
    );

    /** Keywords that open a block of unsupported statements. */
    private static final Set<Integer> BLOCK_OPENERS = Set.of(
            BasicParser.DO,
            BasicParser.FUNCTION,
            BasicParser.SELECT,
            BasicParser.SUB,
            BasicParser.TYPE
    );

    /**
     * Keywords that belong to a block another keyword opens, keyed by the keyword itself. The
     * END and EXIT forms are not listed: their opener is their own last token. A part is reported only
     * when its opener was not, so one unsupported block produces one message.
     */
    private static final Map<Integer, BlockPart> BLOCK_PARTS = Map.of(
            BasicParser.CASE, new BlockPart(BasicParser.SELECT, false),
            BasicParser.LOOP, new BlockPart(BasicParser.DO, true)
    );

    private final BasicTypeManager typeManager;
    private final CompilationErrorListener errorListener;

    /** The unsupported blocks that have been reported and not yet closed, counted by opener. */
    private final Map<Integer, Integer> openBlocks = new HashMap<>();

    public BasicSyntaxVisitor(BasicTypeManager typeManager, CompilationErrorListener errorListener) {
        this.typeManager = typeManager;
        this.errorListener = requireNonNull(errorListener);
    }

    /** A keyword inside a block another keyword opens, and whether it ends that block. */
    private record BlockPart(int opener, boolean ends) { }

    /** What a radix is called, and what a digit of it is. */
    private record Radix(String name, String digits) { }

    private static Map<Integer, String> unsupportedMessages() {
        final Map<Integer, String> messages = new HashMap<>();
        put(messages, "'DO ... LOOP' is not supported by JCC; use 'WHILE ... WEND'",
                BasicParser.DO, BasicParser.LOOP);
        put(messages, "'SELECT CASE' is not supported by JCC; use 'IF ... ELSEIF ... END IF'",
                BasicParser.SELECT, BasicParser.CASE);
        put(messages, "'SUB' is not supported by JCC; use 'GOSUB ... RETURN'",
                BasicParser.SUB);
        put(messages, "'FUNCTION' is not supported by JCC; use 'DEF FN' to define a function",
                BasicParser.FUNCTION);
        put(messages, "'TYPE' is not supported by JCC; user-defined types are not available",
                BasicParser.TYPE);
        put(messages, "'INPUT' is not supported by JCC; use 'LINE INPUT'",
                BasicParser.INPUT);
        put(messages, "'PRINT USING' is not supported by JCC; use 'PRINT' and the string functions",
                BasicParser.USING);
        put(messages, "'OPEN' and 'CLOSE' are not supported by JCC; file I/O is not available",
                BasicParser.OPEN, BasicParser.CLOSE);
        put(messages, "'LOCATE' and 'COLOR' are not supported by JCC; screen control is not available",
                BasicParser.LOCATE, BasicParser.COLOR);
        put(messages, "'REDIM' and 'ERASE' are not supported by JCC; arrays are static, use 'DIM'",
                BasicParser.REDIM, BasicParser.ERASE);
        put(messages, "'DATA' and 'READ' are not supported by JCC; assign the values in code",
                BasicParser.DATA, BasicParser.READ, BasicParser.RESTORE);
        return messages;
    }

    private static void put(final Map<Integer, String> messages, final String message, final int... keywords) {
        for (final int keyword : keywords) {
            messages.put(keyword, message);
        }
    }

    @Override
    public Node visitProgram(ProgramContext ctx) {
        reportUnderscoreNames(ctx);
        List<Statement> statements = new ArrayList<>();
        for (LineContext lineCtx : ctx.line()) {
            ListNode<Statement> stmtList = (ListNode<Statement>) lineCtx.accept(this);
            statements.addAll(stmtList.contents());
        }

        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new AstProgram(line, column, pairForNext(statements));
    }

    /**
     * Reports every name with an underscore in it, which QuickBASIC does not allow. Each name is
     * reported once, at its first use in the source; the rest carry on under the name as written,
     * so that they find the same variable or label and are not reported again. The tokens are
     * collected here rather than where each name is visited, because labels are visited before
     * the statements that jump to them.
     *
     * <p>The grammar parses these names only so that they can be named here. Before that, the
     * underscore did not lex, and the fragments around it gave errors of their own.
     */
    private void reportUnderscoreNames(final ProgramContext ctx) {
        final Set<String> reported = new HashSet<>();
        for (final var node : Trees.findAllTokenNodes(ctx, BasicParser.UNDERSCORE_ID)) {
            final var token = ((TerminalNode) node).getSymbol();
            final var name = token.getText();
            if (reported.add(name)) {
                final var msg = "'" + name + "' is not a valid name: QuickBASIC names cannot contain '_'; write '"
                        + name.replace("_", "") + "'";
                reportInvalidName(token, msg, name);
            }
        }
    }

    @Override
    public Node visitLine(LineContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();

        final List<Statement> statements = new ArrayList<>();
        if (isValid(ctx.stmtList())) {
            final ListNode<Statement> stmtList = (ListNode<Statement>) ctx.stmtList().accept(this);
            statements.addAll(stmtList.contents());
        }
        // A comment trailing the last statement is a statement of its own
        if (isValid(ctx.commentStmt())) {
            statements.add((Statement) ctx.commentStmt().accept(this));
        }
        if (statements.isEmpty()) {
            // A label alone on its line. Attach it to a comment, so the label survives
            // as a jump target without generating any code of its own.
            statements.add(new CommentStatement(line, column));
        }

        // Set line number or label on the first statement if available
        if (isValid(ctx.labelOrNumberDef())) {
            final String label = getLabel(ctx.labelOrNumberDef());
            statements.set(0, new LabelledStatement(label, statements.getFirst()));
        }
        return new ListNode<>(line, column, statements);
    }

    @Override
    public Node visitStmtList(StmtListContext ctx) {
        List<Statement> statements = new ArrayList<>();

        if (isValid(ctx.stmtList())) {
            ListNode<Statement> stmtList = (ListNode<Statement>) ctx.stmtList().accept(this);
            statements.addAll(stmtList.contents());
        }
        statements.add((Statement) ctx.stmt().accept(this));

        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new ListNode<>(line, column, statements);
    }

    @Override
    public Node visitAssignStmt(AssignStmtContext ctx) {
        final IdentifierExpression lhsExpression;
        if (isValid(ctx.reservedWord())) {
            final var identifierExpression = reportReservedWord(ctx.reservedWord());
            lhsExpression = IdentifierNameExpression.from(identifierExpression, identifierExpression.getIdentifier());
        } else {
            lhsExpression = (IdentifierExpression) ctx.identExpr().accept(this);
        }
        Expression rhsExpression = (Expression) ctx.expr().accept(this);

        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new AssignStatement(line, column, lhsExpression, rhsExpression);
    }

    /**
     * Reports a reserved word used where a variable is named, and returns it as the variable the
     * programmer meant. The grammar accepts it only so that this can be said: the parser otherwise
     * reports what the keyword's own statement wanted next, naming a construct the program does
     * not contain. Carrying on with the name keeps the rest of the program analysed.
     */
    private IdentifierExpression reportReservedWord(final ReservedWordContext ctx) {
        final var token = ctx.getStart();
        final var msg = "'" + token.getText() + "' is a reserved word and cannot be used as a variable name";
        final var name = token.getText();
        reportInvalidName(token, msg, name);
        final var type = typeManager.getTypeByName(name).orElse(DEFAULT_TYPE);
        return new IdentifierExpression(token.getLine(), token.getCharPositionInLine(), new Identifier(name, type));
    }

    /**
     * Reports a name that starts with FN where a variable is named. Such a name always names a
     * user-defined function in QuickBASIC, never a variable or an array. Nothing is returned:
     * the caller carries on with the name, so the rest of the program is analysed.
     */
    private void reportFnName(final IdentContext ctx) {
        final var name = ctx.getText();
        if (name.regionMatches(true, 0, "FN", 0, 2)) {
            reportInvalidName(ctx.getStart(), "'" + name + "' starts with FN and cannot be used as a variable name", name);
        }
    }

    @Override
    public Node visitIdentExpr(IdentExprContext ctx) {
        if (isValid(ctx.arrayElement())) {
            reportFnName(ctx.arrayElement().ident());
            return ctx.arrayElement().accept(this);
        } else {
            reportFnName(ctx.ident());
            IdentifierExpression ie = (IdentifierExpression) ctx.ident().accept(this);
            return IdentifierNameExpression.from(ie, ie.getIdentifier());
        }
    }

    @Override
    public Node visitClsStmt(ClsStmtContext ctx) {
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new ClsStatement(line, column);
    }

    @Override
    public Node visitConstStmt(ConstStmtContext ctx) {
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        List<DeclarationAssignment> declarations = ctx.constDecl().stream()
                .map(c -> (DeclarationAssignment) c.accept(this))
                .toList();
        return new ConstDeclarationStatement(line, column, declarations);
    }

    @Override
    public Node visitConstDecl(ConstDeclContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        final String name = ctx.ident().getText();
        reportFnName(ctx.ident());
        reportDoubleSuffix(ctx.ident());
        final Expression expression = (Expression) ctx.expr().accept(this);
        return new DeclarationAssignment(line, column, name, null, expression);
    }

    @Override
    public Node visitCommentStmt(CommentStmtContext ctx) {
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new CommentStatement(line, column);
    }

    @Override
    public Node visitDefFnStmt(DefFnStmtContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        final var identifier = reportMissingFnPrefix((IdentifierExpression) ctx.ident().accept(this));
        final var expression = (Expression) ctx.expr().accept(this);
        final var declarations = ctx.paramDecl().stream()
                .map(c -> c.accept(this))
                .map(Declaration.class::cast)
                .toList();
        final var argTypes = declarations.stream().map(Declaration::type).toList();

        final var functionType = Fun.from(argTypes, identifier.type());
        final var functionIdentifier = identifier.getIdentifier().withType(functionType);
        return new FunctionDefinitionStatement(line, column, functionIdentifier, declarations, expression);
    }

    /**
     * Reports a user-defined function whose name does not start with FN, and returns it under the
     * name the message asks for. The grammar accepts any identifier so that the rule can be stated
     * here; expressed as a grammar predicate it could only fail, printing its own source code at
     * the user. Carrying on with the FN name keeps the body analysed, and keeps a definition like
     * DEF sin(x) from colliding with the built-in function it is named after.
     */
    private IdentifierExpression reportMissingFnPrefix(final IdentifierExpression identifier) {
        final var name = identifier.getIdentifier().name();
        if (name.regionMatches(true, 0, "FN", 0, 2)) {
            return identifier;
        }
        final var msg = "user-defined function names must start with 'FN': write 'DEF FN" + name + "'";
        reportSyntaxError(identifier.line(), identifier.column(), msg);
        return identifier.withIdentifier(new Identifier("FN" + name, identifier.type()));
    }

    @Override
    public Node visitParamDecl(ParamDeclContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        reportFnName(ctx.ident());
        final var identifier = ((IdentifierExpression) ctx.ident().accept(this)).getIdentifier();
        final var type = declaredType(ctx.typeName(), identifier);
        return new Declaration(line, column, identifier.name(), type);
    }

    /**
     * Returns the type of a declaration with the given AS clause. The type name is not resolved
     * here, but carried into the AST as a {@link NamedType}, and resolved in semantic analysis
     * where an unknown or unsupported name can be reported by name. Without an AS clause, the
     * identifier itself decides the type. A length after the type name is carried along unresolved
     * in a {@link SizedNamedType}.
     */
    private Type declaredType(final TypeNameContext ctx, final Identifier identifier) {
        if (!isValid(ctx)) {
            return identifier.type();
        }
        final var namedType = new NamedType(ctx.ident().getText(), ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
        if (!isValid(ctx.addSubExpr())) {
            return namedType;
        }
        return new SizedNamedType(namedType, (Expression) ctx.addSubExpr().accept(this));
    }

    @Override
    public Node visitDefTypeStmt(DefTypeStmtContext ctx) {
        ListNode<Character> letterList = (ListNode<Character>) ctx.letterList().accept(this);
        Set<Character> letters = new HashSet<>(letterList.contents());
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();

        if (isValid(ctx.DEFDBL())) {
            typeManager.defineTypeByName(letters, F64.INSTANCE);
            return new DefDblStatement(line, column, letters);
        } else if (isValid(ctx.DEFINT())) {
            typeManager.defineTypeByName(letters, I64.INSTANCE);
            return new DefIntStatement(line, column, letters);
        } else if (isValid(ctx.DEFLNG())) {
            typeManager.defineTypeByName(letters, I32.INSTANCE);
            return new DefLngStatement(line, column, letters);
        } else if (isValid(ctx.DEFSNG())) {
            typeManager.defineTypeByName(letters, F32.INSTANCE);
            return new DefSngStatement(line, column, letters);
        } else {
            typeManager.defineTypeByName(letters, Str.INSTANCE);
            return new DefStrStatement(line, column, letters);
        }
    }

    @Override
    public Node visitLetterList(LetterListContext ctx) {
        List<Character> letters = new ArrayList<>();
        if (isValid(ctx.letterList())) {
            ListNode<Character> letterList = (ListNode<Character>) ctx.letterList().accept(this);
            letters.addAll(letterList.contents());
        }
        letters.addAll(((ListNode<Character>) ctx.letterInterval().accept(this)).contents());

        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new ListNode<>(line, column, letters);
    }

    /**
     * Expands a letter interval to the letters it covers. The grammar accepts any identifier on
     * either side, and what is not a letter, or not in alphabetical order, is named here. A
     * reported interval contributes no letters and the statement carries on, so every bad
     * interval of a DEFtype statement is reported in one compile.
     */
    @Override
    public Node visitLetterInterval(LetterIntervalContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();

        final var idents = ctx.ident();
        final var start = letterOf(idents.get(0));
        final var end = (idents.size() > 1) ? letterOf(idents.get(1)) : start;
        if (start.isEmpty() || end.isEmpty()) {
            return new ListNode<>(line, column, List.of());
        }
        if (start.get() > end.get()) {
            final var keyword = defTypeKeyword(ctx);
            final var msg = "'" + start.get() + "-" + end.get() + "' is a reversed letter range; "
                    + keyword + " takes ranges in alphabetical order: write '"
                    + keyword + " " + end.get() + "-" + start.get() + "'";
            reportSyntaxError(line, column, msg);
            return new ListNode<>(line, column, List.of());
        }

        final List<Character> letters = new ArrayList<>();
        for (char c = start.get(); c <= end.get(); c++) {
            letters.add(c);
        }
        return new ListNode<>(line, column, letters);
    }

    /** Returns the letter the given identifier names, reporting it if it is not a single letter. */
    private Optional<Character> letterOf(final IdentContext ctx) {
        final var text = ctx.getText();
        if (text.length() == 1 && isLetter(text.charAt(0))) {
            return Optional.of(text.charAt(0));
        }
        final var keyword = defTypeKeyword(ctx);
        final var msg = "'" + text + "' is not a single letter; " + keyword
                + " takes single letters and letter ranges: write '" + keyword + " a-n'";
        final var token = ctx.getStart();
        reportSyntaxError(token, msg);
        return Optional.empty();
    }

    private static boolean isLetter(final char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    /** Returns the DEFtype keyword that introduced the given context, as written. */
    private static String defTypeKeyword(final ParserRuleContext ctx) {
        ParserRuleContext parent = ctx;
        while (parent != null && !(parent instanceof DefTypeStmtContext)) {
            parent = parent.getParent();
        }
        return (parent != null) ? parent.getStart().getText() : "DEFINT";
    }

    @Override
    public Node visitDimStmt(DimStmtContext ctx) {
        final var line = ctx.getStart().getLine();
        final var column = ctx.getStart().getCharPositionInLine();
        final var declarations = ctx.varDecl().stream()
                .map(c -> (Declaration) c.accept(this))
                .toList();
        // BASIC variables are global by default
        return new VariableDeclarationStatement(line, column, declarations, GLOBAL);
    }

    @Override
    public Node visitVarDecl(VarDeclContext ctx) {
        if (isValid(ctx.ident())) {
            reportFnName(ctx.ident());
        }
        final var identifier = isValid(ctx.reservedWord())
                ? reportReservedWord(ctx.reservedWord()).getIdentifier()
                : ((IdentifierExpression) ctx.ident().accept(this)).getIdentifier();
        final var type = declaredType(ctx.typeName(), identifier);

        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        String name = identifier.name();

        // If this is an array declaration, find out its dimensions and subscripts
        if (!ctx.subscriptBounds().isEmpty()) {
            List<Expression> subscripts = ctx.subscriptBounds().stream()
                    .map(c -> (Expression) c.accept(this))
                    .toList();
            Arr arrayType = Arr.from(subscripts.size(), type);
            return new ArrayDeclaration(line, column, name, arrayType, subscripts);
        } else {
            return new Declaration(line, column, name, type);
        }
    }

    @Override
    public Node visitSubscriptDecl(SubscriptDeclContext ctx) {
        return ctx.addSubExpr().accept(this);
    }

    /**
     * Returns the upper bound of a declared dimension, reporting an explicit lower bound. JCC
     * gives every dimension the lower bound of OPTION BASE, so QuickBASIC's 'DIM a(1 TO 10)' is
     * parsed only to be named here; the declaration carries on with the upper bound, which is
     * the array the rest of the program expects.
     */
    @Override
    public Node visitSubscriptBounds(SubscriptBoundsContext ctx) {
        if (isValid(ctx.TO())) {
            final var token = ctx.TO().getSymbol();
            final var msg = "explicit array lower bounds are not supported by JCC; "
                    + "use 'OPTION BASE' to make every dimension start at 0 or at 1";
            reportSyntaxError(token, msg);
            return ctx.subscriptDecl(1).accept(this);
        }
        return ctx.subscriptDecl(0).accept(this);
    }

    @Override
    public Node visitEndStmt(EndStmtContext ctx) {
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new EndStatement(line, column);
    }

    @Override
    public Node visitGosubStmt(GosubStmtContext ctx) {
        String label = ctx.labelOrNumber().getText();
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new GosubStatement(line, column, label);
    }

    @Override
    public Node visitReturnStmt(ReturnStmtContext ctx) {
        final var line = ctx.getStart().getLine();
        final var column = ctx.getStart().getCharPositionInLine();
        return new ReturnFromGosubStatement(line, column);
    }

    @Override
    public Node visitSleepStmt(SleepStmtContext ctx) {
        final var line = ctx.getStart().getLine();
        final var column = ctx.getStart().getCharPositionInLine();
        final Expression expression;
        if (isValid(ctx.addSubExpr())) {
            expression = (Expression) ctx.addSubExpr().accept(this);
        } else {
            expression = null;
        }
        return new SleepStatement(line, column, expression);
    }

    @Override
    public Node visitRandomizeStmt(RandomizeStmtContext ctx) {
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        Expression expression = null;
        if (isValid(ctx.addSubExpr())) {
            expression = (Expression) ctx.addSubExpr().accept(this);
        }
        return new RandomizeStatement(line, column, expression);
    }

    @Override
    public Node visitLsetStmt(LsetStmtContext ctx) {
        return justifyStatement(ctx, JustifyStatement.Side.LEFT, ctx.identExpr(), ctx.expr());
    }

    @Override
    public Node visitRsetStmt(RsetStmtContext ctx) {
        return justifyStatement(ctx, JustifyStatement.Side.RIGHT, ctx.identExpr(), ctx.expr());
    }

    private JustifyStatement justifyStatement(final ParserRuleContext ctx,
                                              final JustifyStatement.Side side,
                                              final IdentExprContext targetCtx,
                                              final ExprContext valueCtx) {
        final var line = ctx.getStart().getLine();
        final var column = ctx.getStart().getCharPositionInLine();
        final var target = (IdentifierExpression) targetCtx.accept(this);
        final var value = (Expression) valueCtx.accept(this);
        return new JustifyStatement(line, column, side, target, value);
    }

    @Override
    public Node visitMidStmt(MidStmtContext ctx) {
        final var line = ctx.getStart().getLine();
        final var column = ctx.getStart().getCharPositionInLine();
        final var target = (IdentifierExpression) ctx.identExpr().accept(this);
        // The expressions are the start, the length unless it is left out, and the value
        final var expressions = ctx.expr().stream().map(e -> (Expression) e.accept(this)).toList();
        final var length = (expressions.size() == 3) ? expressions.get(1) : null;
        return new MidStatement(line, column, target, expressions.getFirst(), length, expressions.getLast());
    }

    @Override
    public Node visitSwapStmt(SwapStmtContext ctx) {
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        IdentifierExpression first = (IdentifierExpression) ctx.identExpr(0).accept(this);
        IdentifierExpression second = (IdentifierExpression) ctx.identExpr(1).accept(this);
        return new SwapStatement(line, column, first, second);
    }

    @Override
    public Node visitSystemStmt(SystemStmtContext ctx) {
        final var line = ctx.getStart().getLine();
        final var column = ctx.getStart().getCharPositionInLine();
        return new SystemStatement(line, column);
    }

    @Override
    public Node visitLineInputStmt(LineInputStmtContext ctx) {
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        reportFnName(ctx.ident());
        IdentifierExpression ie = (IdentifierExpression) ctx.ident().accept(this);
        boolean inhibitNewline = isValid(ctx.SEMICOLON());
        String prompt = isValid(ctx.prompt()) ? getPrompt(ctx.prompt()) : null;
        return LineInputStatement.builder(IdentifierNameExpression.from(ie, ie.getIdentifier()))
                .line(line)
                .column(column)
                .inhibitNewline(inhibitNewline)
                .prompt(prompt)
                .build();
    }

    @Override
    public Node visitGotoStmt(GotoStmtContext ctx) {
        String label = getLabel(ctx.labelOrNumber());
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new GotoStatement(line, column, label);
    }

    @Override
    public Node visitOnGosubStmt(OnGosubStmtContext ctx) {
        List<String> labels = new ArrayList<>();
        if (isValid(ctx.labelOrNumberList())) {
            ListNode<String> labelList = (ListNode<String>) ctx.labelOrNumberList().accept(this);
            labels.addAll(labelList.contents());
        }
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        Expression expression = (Expression) ctx.expr().accept(this);
        return new OnGosubStatement(line, column, expression, labels);
    }

    @Override
    public Node visitOnGotoStmt(OnGotoStmtContext ctx) {
        List<String> labels = new ArrayList<>();
        if (isValid(ctx.labelOrNumberList())) {
            ListNode<String> labelList = (ListNode<String>) ctx.labelOrNumberList().accept(this);
            labels.addAll(labelList.contents());
        }
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        Expression expression = (Expression) ctx.expr().accept(this);
        return new OnGotoStatement(line, column, expression, labels);
    }

    @Override
    public Node visitLabelOrNumberList(LabelOrNumberListContext ctx) {
        List<String> labels = new ArrayList<>();
        if (isValid(ctx.labelOrNumberList())) {
            ListNode<String> labelList = (ListNode<String>) ctx.labelOrNumberList().accept(this);
            labels.addAll(labelList.contents());
        }
        labels.add(getLabel(ctx.labelOrNumber()));

        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new ListNode<>(line, column, labels);
    }

    @Override
    public Node visitOptionBaseStmt(OptionBaseStmtContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        final int base = Integer.parseInt(ctx.NUMBER().getText());
        return new OptionBaseStatement(line, column, base);
    }

    @Override
    public Node visitPrintStmt(PrintStmtContext ctx) {
        List<Expression> expressions = new ArrayList<>();
        if (isValid(ctx.printList())) {
            ListNode<Expression> printList = (ListNode<Expression>) ctx.printList().accept(this);
            expressions.addAll(printList.contents());
        }
        if (isValid(ctx.printSep())) {
            // If the expression list end with a separator, add a null expression at the end
            expressions.add(null);
        }

        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new PrintStatement(line, column, expressions);
    }

    @Override
    public Node visitPrintList(PrintListContext ctx) {
        List<Expression> expressions = new ArrayList<>();
        if (isValid(ctx.printList())) {
            ListNode<Expression> printList = (ListNode<Expression>) ctx.printList().accept(this);
            expressions.addAll(printList.contents());
        }
        expressions.add((Expression) ctx.expr().accept(this));

        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new ListNode<>(line, column, expressions);
    }

    // If statements:

    @Override
    public Node visitIfGoto(IfGotoContext ctx) {
        Expression expression = (Expression) ctx.expr().accept(this);
        int gotoLine = ctx.GOTO().getSymbol().getLine();
        int gotoColumn = ctx.GOTO().getSymbol().getCharPositionInLine();
        String gotoLabel = getLabel(ctx.labelOrNumber());
        List<Statement> thenStatements = List.of(new GotoStatement(gotoLine, gotoColumn, gotoLabel));

        List<Statement> elseStatements = parseSingleLineElse(ctx.elseSingle());
        
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return IfStatement.builder(expression, thenStatements).elseStatements(elseStatements).line(line).column(column).build();
    }

    @Override
    public Node visitIfThenSingle(IfThenSingleContext ctx) {
        Expression expression = (Expression) ctx.expr().accept(this);
        reportMissingThen(ctx.THEN(), "IF", thenPosition(ctx.labelOrNumber(), ctx.stmtList()));

        List<Statement> thenStatements;
        if (isValid(ctx.labelOrNumber())) {
            int gotoLine = ctx.labelOrNumber().getStart().getLine();
            int gotoColumn = ctx.labelOrNumber().getStart().getCharPositionInLine();
            String gotoLabel = getLabel(ctx.labelOrNumber());
            thenStatements = List.of(new GotoStatement(gotoLine, gotoColumn, gotoLabel));
        } else {
            ListNode<Statement> stmtList = (ListNode<Statement>) ctx.stmtList().accept(this);
            thenStatements = pairForNext(stmtList.contents());
        }
        
        List<Statement> elseStatements = parseSingleLineElse(ctx.elseSingle());
        
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return IfStatement.builder(expression, thenStatements).elseStatements(elseStatements).line(line).column(column).build();
    }

    private List<Statement> parseSingleLineElse(ElseSingleContext elseCtx) {
        if (isValid(elseCtx)) {
            if (isValid(elseCtx.labelOrNumber())) {
                int line = elseCtx.ELSE().getSymbol().getLine();
                int column = elseCtx.ELSE().getSymbol().getCharPositionInLine();
                String label = getLabel(elseCtx.labelOrNumber());
                return List.of(new GotoStatement(line, column, label));
            } else {
                ListNode<Statement> stmtList = (ListNode<Statement>) elseCtx.accept(this);
                return pairForNext(stmtList.contents());
            }
        } else {
            return List.of();
        }
    }

    @Override
    public Node visitIfThenBlock(IfThenBlockContext ctx) {
        // IF expr THEN 
        //   statements 
        // ELSEIF expr THEN 
        //   statements 
        // ELSE 
        //   statements 
        // END IF
        
        List<Statement> thenStatements = new ArrayList<>();
        List<Statement> elseStatements = new ArrayList<>();

        // Visit the parts in reverse order:
        
        // END IF
        if (isValid(ctx.endIf())) {
            final var endIfCtx = ctx.endIf();
            if (isValid(endIfCtx.labelOrNumberDef())) {
                final int line = endIfCtx.getStart().getLine();
                final int column = endIfCtx.getStart().getCharPositionInLine();
                final String label = getLabel(endIfCtx.labelOrNumberDef());
                // If there is a line number before END IF, add a comment just to preserve the line number
                elseStatements.add(new LabelledStatement(label, new CommentStatement(line, column, "END IF")));
            }
        }
        
        // ELSE block
        if (isValid(ctx.elseBlock())) {
            final var elseCtx = ctx.elseBlock();
            elseStatements.addAll(0, parseBlock(elseCtx.line()));
            if (isValid(elseCtx.labelOrNumberDef())) {
                final int line = elseCtx.getStart().getLine();
                final int column = elseCtx.getStart().getCharPositionInLine();
                final String label = getLabel(elseCtx.labelOrNumberDef());
                // If there is a line number before ELSE, add a comment just to preserve the line number
                elseStatements.addFirst(new LabelledStatement(label, new CommentStatement(line, column, "ELSE")));
            }
        }

        // ELSEIF blocks
        for (int i = ctx.elseIfBlock().size() - 1; i >= 0; i--) {
            ElseIfBlockContext elseIfCtx = ctx.elseIfBlock(i);
            Expression elseIfExpression = (Expression) elseIfCtx.expr().accept(this);
            ListNode<Statement> stmtList = (ListNode<Statement>) elseIfCtx.accept(this);
            List<Statement> elseIfStatements = stmtList.contents();
            
            int line = elseIfCtx.getStart().getLine();
            int column = elseIfCtx.getStart().getCharPositionInLine();
            elseStatements = List.of(IfStatement.builder(elseIfExpression, elseIfStatements)
                    .elseStatements(elseStatements)
                    .line(line)
                    .column(column)
                    .build());
        }

        // THEN block
        thenStatements.addAll(parseBlock(ctx.line()));
        
        Expression ifExpression = (Expression) ctx.expr().accept(this);
        reportMissingThen(ctx.THEN(), "IF", thenPosition(ctx.commentStmt(), ctx.NEWLINE()));

        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return IfStatement.builder(ifExpression, thenStatements).elseStatements(elseStatements).line(line).column(column).build();
    }

    /**
     * Reports a condition that is not followed by THEN, pointing at the token THEN belongs in
     * front of. The grammar makes THEN optional only so that this can be said: refusing it there
     * costs the whole block, the parser giving up at the header line and orphaning the END IF,
     * which is then reported as a second mistake for one typo.
     */
    private void reportMissingThen(final TerminalNode then, final String keyword, final Token position) {
        if (isValid(then) || position == null) {
            return;
        }
        final var msg = "'THEN' is missing after the " + keyword + " condition";
        reportSyntaxError(position, msg);
    }

    /** Returns the token THEN belongs in front of: the first one of those given that is there. */
    private static Token thenPosition(final Object... candidates) {
        for (final var candidate : candidates) {
            if (candidate instanceof ParserRuleContext context) {
                return context.getStart();
            }
            if (candidate instanceof TerminalNode node) {
                return node.getSymbol();
            }
        }
        return null;
    }

    @Override
    public Node visitElseIfBlock(ElseIfBlockContext ctx) {
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        reportMissingThen(ctx.THEN(), "ELSEIF", thenPosition(ctx.commentStmt(), ctx.NEWLINE()));

        if (isValid(ctx.ELSE())) {
            // The grammar accepts ELSE IF as two words only so that this can be said
            final var elseToken = ctx.ELSE().getSymbol();
            final var msg = "'ELSE IF' is not 'ELSEIF': write 'ELSEIF' as one word, or put the nested IF on a line of its own";
            reportSyntaxError(elseToken, msg);
        }

        List<Statement> statements = new ArrayList<>();
        if (isValid(ctx.labelOrNumberDef())) {
            // If there is a line number before ELSEIF, add a comment just to preserve the line number
            final var label = getLabel(ctx.labelOrNumberDef());
            statements.add(new LabelledStatement(label, new CommentStatement(line, column, "ELSEIF")));
        }
        statements.addAll(parseBlock(ctx.line()));

        return new ListNode<>(line, column, statements);
    }

    // Unsupported statements:

    /**
     * A QuickBASIC statement JCC does not implement. The grammar parses it only so that it can be
     * named here: its keyword would otherwise lex as an identifier, leaving the parser nothing to
     * say but that it did not expect it. The statement itself is dropped, as a comment, so that a
     * label in front of it survives; the reported error is what stops the compilation.
     */
    @Override
    public Node visitUnsupportedStmt(UnsupportedStmtContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();

        final UnsupportedKeywordContext keyword = ctx.unsupportedKeyword();
        final int first = keyword.getStart().getType();
        final int last = keyword.getStop().getType();

        // END SELECT ends the block SELECT opened, and EXIT DO is part of the block DO opened
        final BlockPart part = switch (first) {
            case BasicParser.END -> new BlockPart(last, true);
            case BasicParser.EXIT -> new BlockPart(last, false);
            default -> BLOCK_PARTS.get(first);
        };
        if (part != null && isOpen(part.opener())) {
            // The block was reported when it was opened; saying it again adds nothing
            if (part.ends()) {
                openBlocks.merge(part.opener(), -1, Integer::sum);
            }
            return new CommentStatement(line, column);
        }
        if (BLOCK_OPENERS.contains(first)) {
            openBlocks.merge(first, 1, Integer::sum);
        }

        final String msg = UNSUPPORTED_MESSAGES.get(last);
        reportSyntaxError(line, column, msg);
        return new CommentStatement(line, column);
    }

    private boolean isOpen(final int opener) {
        return openBlocks.getOrDefault(opener, 0) > 0;
    }

    // Exit statements:

    @Override
    public Node visitExitStmt(ExitStmtContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        if (isValid(ctx.FOR())) {
            return new LoopExitStatement(line, column, ForStatement.class);
        }
        reportSyntaxError(line, column, "expected FOR after EXIT");
        return new CommentStatement(line, column);
    }

    // While statements:

    @Override
    public Node visitWhileStmt(WhileStmtContext ctx) {
        // WHILE expr 
        //   statements 
        // WEND
        
        List<Statement> statements = new ArrayList<>();

        // Visit the parts in reverse order:
        
        // WEND
        if (isValid(ctx.labelOrNumberDef())) {
            final int line = ctx.WEND().getSymbol().getLine();
            final int column = ctx.WEND().getSymbol().getCharPositionInLine();
            final String label = getLabel(ctx.labelOrNumberDef());
            statements.add(new LabelledStatement(label, new CommentStatement(line, column, "WEND")));
        }

        // WHILE block
        statements.addAll(0, parseBlock(ctx.line()));
        
        Expression expression = (Expression) ctx.expr().accept(this);
        
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new WhileStatement(line, column, expression, statements);
    }

    /**
     * Parses a block of statements, that is, a number of lines, and returns the result as a list of statements.
     */
    private List<Statement> parseBlock(List<LineContext> block) {
        List<Statement> statements = new ArrayList<>();
        for (LineContext lineCtx : block) {
            ListNode<Statement> stmtList = (ListNode<Statement>) lineCtx.accept(this);
            statements.addAll(stmtList.contents());
        }
        return pairForNext(statements);
    }

    // For statements:

    /** A FOR statement, until {@link #pairForNext} has found its NEXT. */
    private record ForHeader(int line,
                             int column,
                             IdentifierNameExpression counter,
                             Expression start,
                             Expression end,
                             Expression step) implements Statement { }

    /** A NEXT statement and the counters it names, until {@link #pairForNext} has matched it. */
    private record Next(int line, int column, List<String> counters) implements Statement { }

    /** A FOR loop that {@link #pairForNext} has opened but not yet closed. */
    private record OpenLoop(ForHeader header, String label, List<Statement> statements) { }

    @Override
    public Node visitForStmt(ForStmtContext ctx) {
        final IdentifierExpression identifier;
        if (isValid(ctx.reservedWord())) {
            identifier = reportReservedWord(ctx.reservedWord());
        } else if (isValid(ctx.identExpr().arrayElement())) {
            final var element = ctx.identExpr().arrayElement();
            final var msg = "FOR index variable must be a simple variable, not an array element";
            reportInvalidName(element.getStart(), msg, element.ident().getText());
            // Carry on with the array's name as a simple variable, so the rest of the program is analysed
            reportFnName(element.ident());
            identifier = (IdentifierExpression) element.ident().accept(this);
        } else {
            reportFnName(ctx.identExpr().ident());
            identifier = (IdentifierExpression) ctx.identExpr().ident().accept(this);
        }
        final var counter = IdentifierNameExpression.from(identifier, identifier.getIdentifier());
        final var start = (Expression) ctx.expr(0).accept(this);
        final var end = (Expression) ctx.expr(1).accept(this);
        final var step = isValid(ctx.STEP()) ? (Expression) ctx.expr(2).accept(this) : null;

        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        return new ForHeader(line, column, counter, start, end, step);
    }

    @Override
    public Node visitNextStmt(NextStmtContext ctx) {
        final List<String> counters = ctx.ident().stream().map(IdentContext::getText).toList();
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        return new Next(line, column, counters);
    }

    /**
     * Pairs the FOR and NEXT statements of one block into nested FOR loops. The grammar parses
     * them as separate statements, because 'NEXT j, i' closes two loops, and a loop may start
     * and end on the same line. A loop must close in the block that opened it.
     */
    private List<Statement> pairForNext(final List<Statement> statements) {
        final Deque<OpenLoop> openLoops = new ArrayDeque<>();
        final List<Statement> result = new ArrayList<>();
        for (final Statement statement : statements) {
            final String label = (statement instanceof LabelledStatement ls) ? ls.label() : null;
            final Statement unlabelled = (statement instanceof LabelledStatement ls) ? ls.statement() : statement;
            switch (unlabelled) {
                case ForHeader header -> openLoops.push(new OpenLoop(header, label, new ArrayList<>()));
                case Next next -> closeLoops(next, label, openLoops, result);
                default -> bodyOf(openLoops, result).add(statement);
            }
        }
        while (!openLoops.isEmpty()) {
            final ForHeader header = openLoops.peek().header();
            reportSyntaxError(header.line(), header.column(), "FOR without NEXT");
            closeLoop(openLoops, result);
        }
        return result;
    }

    private void closeLoops(final Next next, final String label, final Deque<OpenLoop> openLoops, final List<Statement> result) {
        // A label on NEXT marks the end of the innermost loop's body, like a label on WEND
        if (label != null) {
            final var comment = new LabelledStatement(label, new CommentStatement(next.line(), next.column(), "NEXT"));
            bodyOf(openLoops, result).add(comment);
        }
        final List<String> counters = next.counters().isEmpty() ? Collections.singletonList(null) : next.counters();
        for (final String counter : counters) {
            if (openLoops.isEmpty()) {
                reportSyntaxError(next.line(), next.column(), "NEXT without FOR");
                return;
            }
            final OpenLoop target = loopToClose(counter, next, openLoops);
            if (target == null) {
                reportSyntaxError(next.line(), next.column(), "NEXT without FOR");
            } else {
                // The loops inside the one this NEXT closes have lost their own NEXT
                while (openLoops.peek() != target) {
                    final ForHeader header = openLoops.peek().header();
                    reportSyntaxError(header.line(), header.column(), "FOR without NEXT");
                    closeLoop(openLoops, result);
                }
            }
            closeLoop(openLoops, result);
        }
    }

    /**
     * Returns the open loop that a counter after NEXT closes, or {@code null} if no open loop has
     * that counter. A bare NEXT, with no counter, closes the innermost loop, unless the NEXT is
     * indented like an enclosing loop rather than like the innermost one. The NEXT then belongs
     * to the enclosing loop, as with a missing WEND in nested WHILE loops.
     */
    private static OpenLoop loopToClose(final String counter, final Next next, final Deque<OpenLoop> openLoops) {
        if (counter != null) {
            return openLoops.stream()
                    .filter(loop -> counter.equals(loop.header().counter().getIdentifier().name()))
                    .findFirst()
                    .orElse(null);
        }
        final ForHeader innermost = openLoops.getFirst().header();
        if (next.line() > innermost.line() && next.column() != innermost.column()) {
            for (final OpenLoop loop : openLoops) {
                if (loop.header().column() == next.column()) {
                    return loop;
                }
            }
        }
        return openLoops.getFirst();
    }

    private static void closeLoop(final Deque<OpenLoop> openLoops, final List<Statement> result) {
        final OpenLoop loop = openLoops.pop();
        final ForHeader header = loop.header();
        final Statement statement = new ForStatement(header.line(), header.column(), header.counter(),
                header.start(), header.end(), header.step(), loop.statements());
        bodyOf(openLoops, result).add((loop.label() != null) ? new LabelledStatement(loop.label(), statement) : statement);
    }

    /** Returns the list the next statement goes into: the innermost open loop's body, or the block itself. */
    private static List<Statement> bodyOf(final Deque<OpenLoop> openLoops, final List<Statement> result) {
        return openLoops.isEmpty() ? result : openLoops.peek().statements();
    }
    
    // Expressions:
    
    @Override
    public Node visitImpExpr(ImpExprContext ctx) {
        if (ctx.getChildCount() == 1) {
            return visitChildren(ctx);
        } else {
            final var line = ctx.getStart().getLine();
            final var column = ctx.getStart().getCharPositionInLine();
            final var left = (Expression) ctx.impExpr().accept(this);
            final var right = (Expression) ctx.eqvExpr().accept(this);
            return new ImpExpression(line, column, left, right);
        }
    }

    @Override
    public Node visitEqvExpr(EqvExprContext ctx) {
        if (ctx.getChildCount() == 1) {
            return visitChildren(ctx);
        } else {
            final var line = ctx.getStart().getLine();
            final var column = ctx.getStart().getCharPositionInLine();
            final var left = (Expression) ctx.eqvExpr().accept(this);
            final var right = (Expression) ctx.xorExpr().accept(this);
            return new EqvExpression(line, column, left, right);
        }
    }

    @Override
    public Node visitXorExpr(XorExprContext ctx) {
        if (ctx.getChildCount() == 1) {
            return visitChildren(ctx);
        } else {
            final var line = ctx.getStart().getLine();
            final var column = ctx.getStart().getCharPositionInLine();
            final var left = (Expression) ctx.xorExpr().accept(this);
            final var right = (Expression) ctx.orExpr().accept(this);
            return new XorExpression(line, column, left, right);
        }
    }

    @Override
    public Node visitOrExpr(OrExprContext ctx) {
        if (ctx.getChildCount() == 1) {
            return visitChildren(ctx);
        } else {
            final var line = ctx.getStart().getLine();
            final var column = ctx.getStart().getCharPositionInLine();
            final var left = (Expression) ctx.orExpr().accept(this);
            final var right = (Expression) ctx.andExpr().accept(this);
            if (isValid(ctx.PIPE_PIPE())) {
                reportCStyleOperator(ctx, ctx.PIPE_PIPE().getSymbol());
            }
            return new OrExpression(line, column, left, right);
        }
    }

    @Override
    public Node visitAndExpr(AndExprContext ctx) {
        if (ctx.getChildCount() == 1) {
            return visitChildren(ctx);
        } else {
            int line = ctx.getStart().getLine();
            int column = ctx.getStart().getCharPositionInLine();
            Expression left = (Expression) ctx.andExpr().accept(this);
            Expression right = (Expression) ctx.notExpr().accept(this);

            if (isValid(ctx.AMP_AMP())) {
                reportCStyleOperator(ctx, ctx.AMP_AMP().getSymbol());
            }
            return new AndExpression(line, column, left, right);
        }
    }

    @Override
    public Node visitNotExpr(NotExprContext ctx) {
        if (isValid(ctx.NOT())) {
            int line = ctx.getStart().getLine();
            int column = ctx.getStart().getCharPositionInLine();
            Expression expression = (Expression) ctx.relExpr().accept(this);
            return new NotExpression(line, column, expression);
        } else {
            return visitChildren(ctx);
        }
    }

    @Override
    public Node visitRelExpr(RelExprContext ctx) {
        if (ctx.getChildCount() == 1) {
            return visitChildren(ctx);
        } else {
            int line = ctx.getStart().getLine();
            int column = ctx.getStart().getCharPositionInLine();
            Expression left = (Expression) ctx.relExpr().accept(this);
            Expression right = (Expression) ctx.addSubExpr().accept(this);

            if (isValid(ctx.EQ())) {
                return new EqualExpression(line, column, left, right);
            } else if (isValid(ctx.GE())) {
                return new GreaterOrEqualExpression(line, column, left, right);
            } else if (isValid(ctx.GT())) {
                return new GreaterExpression(line, column, left, right);
            } else if (isValid(ctx.LE())) {
                return new LessOrEqualExpression(line, column, left, right);
            } else if (isValid(ctx.LT())) {
                return new LessExpression(line, column, left, right);
            } else if (isValid(ctx.EQ_EQ())) {
                reportCStyleOperator(ctx, ctx.EQ_EQ().getSymbol());
                return new EqualExpression(line, column, left, right);
            } else if (isValid(ctx.BANG_EQ())) {
                reportCStyleOperator(ctx, ctx.BANG_EQ().getSymbol());
                return new NotEqualExpression(line, column, left, right);
            } else { // ctx.NE()
                return new NotEqualExpression(line, column, left, right);
            }
        }
    }

    /**
     * Reports one of the C-style operators BASIC does not have. The grammar accepts them only so
     * that this can be said; the expression the programmer meant is returned anyway, so that the
     * rest of the program is analysed and its errors reported in the same compilation.
     *
     * <p>A {@code !=} glued to a name never gets here: the lexer takes the {@code !} as the name's
     * type suffix, so {@code a!=1} reads as {@code a! = 1}, as in QuickBASIC.
     */
    private void reportCStyleOperator(final ParserRuleContext ctx, final Token operator) {
        final var msg = cStyleOperatorMessage(ctx, operator);
        reportSyntaxError(operator, msg);
    }

    private static String cStyleOperatorMessage(final ParserRuleContext ctx, final Token operator) {
        final var rule = C_STYLE_RULES.get(operator.getType());
        final boolean oneLine = ctx.getStart().getLine() == ctx.getStop().getLine();

        // The suggestion is only worth printing when it is a single line of the user's own text
        if (!oneLine) {
            return rule;
        }
        return rule + ": write '" + rewrite(ctx, operator, C_STYLE_OPERATORS.get(operator.getType())) + "'";
    }

    /** Returns the source text of {@code ctx} with {@code operator} replaced by {@code replacement}. */
    private static String rewrite(final ParserRuleContext ctx, final Token operator, final String replacement) {
        final int start = ctx.getStart().getStartIndex();
        final int stop = ctx.getStop().getStopIndex();
        final var source = operator.getInputStream().getText(Interval.of(start, stop));
        final int offset = operator.getStartIndex() - start;
        return source.substring(0, offset) + replacement + source.substring(offset + operator.getText().length());
    }

    @Override
    public Node visitAddSubExpr(AddSubExprContext ctx) {
        Node expr;
        if (ctx.getChildCount() == 1) {
            expr = visitChildren(ctx);
        } else {
            int line = ctx.getStart().getLine();
            int column = ctx.getStart().getCharPositionInLine();
            Expression left = (Expression) ctx.addSubExpr().accept(this);
            Expression right = (Expression) ctx.modExpr().accept(this);

            if (isValid(ctx.PLUS())) {
                expr = new AddExpression(line, column, left, right);
            } else { // ctx.MINUS()
                expr = new SubExpression(line, column, left, right);
            }
        }
        return expr;
    }

    @Override
    public Node visitModExpr(ModExprContext ctx) {
        if (ctx.getChildCount() == 1) {
            return visitChildren(ctx);
        } else {
            final var line = ctx.getStart().getLine();
            final var column = ctx.getStart().getCharPositionInLine();
            final var left = (Expression) ctx.modExpr().accept(this);
            final var right = (Expression) ctx.iDivExpr().accept(this);
            return new ModExpression(line, column, left, right);
        }
    }

    @Override
    public Node visitIDivExpr(IDivExprContext ctx) {
        if (ctx.getChildCount() == 1) {
            return visitChildren(ctx);
        } else {
            final var line = ctx.getStart().getLine();
            final var column = ctx.getStart().getCharPositionInLine();
            final var left = (Expression) ctx.iDivExpr().accept(this);
            final var right = (Expression) ctx.mulDivExpr().accept(this);
            return new IDivExpression(line, column, left, right);
        }
    }

    @Override
    public Node visitMulDivExpr(MulDivExprContext ctx) {
        if (ctx.getChildCount() == 1) {
            return visitChildren(ctx);
        } else {
            final var line = ctx.getStart().getLine();
            final var column = ctx.getStart().getCharPositionInLine();
            final var left = (Expression) ctx.mulDivExpr().accept(this);
            final var right = (Expression) ctx.factor().accept(this);

            if (isValid(ctx.STAR())) {
                return new MulExpression(line, column, left, right);
            } else { // ctx.SLASH()
                return new DivExpression(line, column, left, right);
            }
        }
    }

    @Override
    public Node visitFactor(FactorContext ctx) {
        if (isValid(ctx.CIRCUMFLEX())) {
            int line = ctx.getStart().getLine();
            int column = ctx.getStart().getCharPositionInLine();
            Expression left = (Expression) ctx.factor(0).accept(this);
            Expression right = (Expression) ctx.factor(1).accept(this);
            return new PowExpression(line, column, left, right);
        } else if (isValid(ctx.MINUS())) {
            Expression expression = (Expression) ctx.factor(0).accept(this);
            if (expression instanceof IntegerLiteral integer) {
                // For negative integer literals, we can just update the value
                return integer.withValue(negate(integer.getValue()));
            } else if (expression instanceof FloatLiteral floating) {
                // And for negative float literals, the same
                return floating.withValue(negate(floating.getValue()));
            } else {
                // For other expressions, we have to construct a negation expression
                int line = ctx.getStart().getLine();
                int column = ctx.getStart().getCharPositionInLine();
                return new NegateExpression(line, column, expression);
            }
        } else if (isSubExpression(ctx)) {
            return ctx.expr().accept(this);
        } else {
            Node factor = visitChildren(ctx);
            if (factor instanceof IdentifierExpression identifierExpression) {
                factor = IdentifierDerefExpression.from(identifierExpression);
            }
            return factor;
        }
    }

    @Override
    public Node visitFunctionCall(FunctionCallContext ctx) {
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        // MID$ is a reserved word, not an ident, so a call to the mid$ function has its own token
        IdentifierExpression identifier = isValid(ctx.MID())
                ? new IdentifierExpression(line, column, new Identifier(ctx.MID().getText(), Str.INSTANCE))
                : (IdentifierExpression) ctx.ident().accept(this);
        List<Expression> expressions = ctx.expr().stream()
                .map(c -> (Expression) c.accept(this))
                .toList();
        // We know the identifier is a function, and we know its return type,
        // but we do not yet know the argument types
        final var functionType = Fun.from(List.of(), identifier.type());
        final var functionIdentifier = identifier.getIdentifier().withType(functionType);
        return new FunctionCallExpression(line, column, functionIdentifier, expressions);
    }

    @Override
    public Node visitArrayElement(ArrayElementContext ctx) {
        Identifier identifier = ((IdentifierExpression) ctx.ident().accept(this)).getIdentifier();
        List<Expression> subscripts = ctx.subscriptDecl().stream()
                .map(c -> (Expression) c.accept(this))
                .toList();
        Arr arrayType = Arr.from(subscripts.size(), identifier.type());
        int line = ctx.getStart().getLine();
        int column = ctx.getStart().getCharPositionInLine();
        return new ArrayAccessExpression(line, column, identifier.withType(arrayType), subscripts);
    }

    @Override
    public Node visitString(StringContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        final String text = ctx.getText();
        if (isValid(ctx.UNTERMINATED_STRING())) {
            final String msg = "unterminated string literal; add the closing '\"'";
            reportSyntaxError(line, column, msg);
            // Carry on with the text as written, so the rest of the program is analysed
            return new StringLiteral(line, column, text.substring(1));
        }
        return new StringLiteral(line, column, text.substring(1, text.length() - 1));
    }

    @Override
    public Node visitFloating(FloatingContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        final String text = ctx.getText().trim();
        final Matcher matcher = FLOAT_PATTERN.matcher(text);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("input '" + text + "' failed to match regexp");
        }
        final String number = matcher.group("number");
        final String exponent = matcher.group("exponent");
        final String suffix = matcher.group("suffix");
        final String value = FormatUtils.normalizeFloatNumber(
                matcher.group("sign"),
                number,
                exponent,
                matcher.group("exponentSign"),
                "e"
        );
        final boolean doubleExponent = (exponent != null) && Character.toUpperCase(exponent.charAt(0)) == 'D';
        if ("!".equals(suffix) && doubleExponent) {
            final String msg = "literal '" + text + "' has both a 'D' exponent, which makes it DOUBLE, "
                    + "and the '!' suffix, which makes it SINGLE; remove one of them";
            reportSyntaxError(line, column, msg);
        }
        return new FloatLiteral(line, column, value, floatType(number, value, suffix, doubleExponent));
    }

    /**
     * Returns the type of a float literal. As in QuickBASIC, a '!' suffix makes it SINGLE, and a
     * '#' suffix or a 'D' exponent makes it DOUBLE. If it has none of these, it is SINGLE if
     * it fits in one, and DOUBLE otherwise. The '!' suffix wins over a 'D' exponent, which is
     * reported as an error.
     */
    private static Type floatType(final String number,
                                  final String value,
                                  final String suffix,
                                  final boolean doubleExponent) {
        if ("!".equals(suffix)) {
            return F32.INSTANCE;
        }
        if ("#".equals(suffix) || doubleExponent) {
            return F64.INSTANCE;
        }
        return fitsInSingle(number, value) ? F32.INSTANCE : F64.INSTANCE;
    }

    /**
     * Returns true if a float literal fits in a SINGLE: its mantissa {@code number} has no more
     * than {@link #MAX_SINGLE_DIGITS} significant digits, and its {@code value} is in range.
     */
    private static boolean fitsInSingle(final String number, final String value) {
        return significantDigits(number) <= MAX_SINGLE_DIGITS && isInSingleRange(value);
    }

    /**
     * Returns the number of significant digits in the mantissa {@code number}: its digits without
     * the leading zeros.
     */
    private static int significantDigits(final String number) {
        return number.replace(".", "").replaceFirst("^0+", "").length();
    }

    /**
     * Returns true if {@code number} is in the range of a SINGLE: it is neither too large for a
     * float, nor a non-zero value too small for one.
     */
    private static boolean isInSingleRange(final String number) {
        final float value = Float.parseFloat(number);
        return Float.isFinite(value) && (value != 0.0f || Double.parseDouble(number) == 0.0);
    }

    /**
     * Returns the text of a numeric literal with its sign flipped, so that -(-5) is 5, not --5.
     */
    private static String negate(final String value) {
        return value.startsWith("-") ? value.substring(1) : "-" + value;
    }

    @Override
    public Node visitInteger(IntegerContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        if (isValid(ctx.NUMBER())) {
            return new IntegerLiteral(line, column, ctx.NUMBER().getText());
        } else if (isValid(ctx.SUFFIXED_NUMBER())) {
            final String text = ctx.SUFFIXED_NUMBER().getText();
            return new IntegerLiteral(line, column, text.substring(0, text.length() - 1), suffixType(text));
        } else if (isValid(ctx.HEXNUMBER())) {
            return radixLiteral(line, column, ctx.HEXNUMBER().getText(), 16);
        } else if (isValid(ctx.OCTNUMBER())) {
            return radixLiteral(line, column, ctx.OCTNUMBER().getText(), 8);
        } else {
            return reportMalformedRadixNumber(line, column, ctx.MALFORMED_RADIXNUMBER().getText());
        }
    }

    /**
     * Returns the type of an integer literal with a type suffix: LONG for '&', and INTEGER for '%'.
     */
    private static Type suffixType(final String text) {
        return text.endsWith("&") ? I32.INSTANCE : I64.INSTANCE;
    }

    /**
     * Returns the literal a radix literal such as '&HFF' stands for, reporting it if its digits
     * do not fit in its type. As in QuickBASIC, the digits are a two's complement bit pattern,
     * so '&HFFFFFFFFFFFFFFFF' is -1, and '&HFFFFFFFF&', which is a LONG, is -1 too. The digits are
     * checked here rather than in semantics because the literal reaches the AST as the decimal
     * number it denotes, with its radix already gone.
     */
    private Node radixLiteral(final int line, final int column, final String text, final int radix) {
        final boolean hasSuffix = text.endsWith("&") || text.endsWith("%");
        final String digits = text.substring(2, hasSuffix ? text.length() - 1 : text.length());
        final Type type = hasSuffix ? suffixType(text) : I64.INSTANCE;
        try {
            final long value = Long.parseUnsignedLong(digits, radix);
            if (type instanceof I32) {
                if ((value >>> Integer.SIZE) != 0) {
                    throw new NumberFormatException();
                }
                return new IntegerLiteral(line, column, (int) value, type);
            }
            return new IntegerLiteral(line, column, value, type);
        } catch (NumberFormatException e) {
            final String msg = "integer out of range: " + text;
            reportSyntaxError(line, column, msg);
            return new IntegerLiteral(line, column, 0, type);
        }
    }

    /**
     * Reports a radix literal whose digits are missing or do not belong to its radix, and returns
     * zero to carry on with, so the rest of the program is analysed.
     *
     * <p>The grammar parses these only so that they can be named here. Before that, '&H' and
     * '&HG1' left the ampersand where no expression could begin, and the whole line after it
     * unconsumed.
     */
    private Node reportMalformedRadixNumber(final int line, final int column, final String text) {
        if (Character.toUpperCase(text.charAt(1)) == 'B') {
            return reportBinaryLiteral(line, column, text);
        }
        final var radix = RADIX_NAMES.get(Character.toUpperCase(text.charAt(1)));
        final String msg = "malformed " + radix.name() + " literal '" + text
                + "'; expected at least one " + radix.digits();
        reportSyntaxError(line, column, msg);
        return new IntegerLiteral(line, column, 0);
    }

    /**
     * Reports a binary literal such as '&B1010', which QuickBASIC does not have, suggesting the
     * hexadecimal literal with the same value if there is one, and returns zero to carry on with.
     */
    private Node reportBinaryLiteral(final int line, final int column, final String text) {
        String replacement;
        try {
            replacement = ": '&H" + Long.toHexString(Long.parseUnsignedLong(text.substring(2), 2)).toUpperCase() + "'";
        } catch (NumberFormatException e) {
            replacement = " ('&H') or octal ('&O')";
        }
        final String msg = "binary literals are not supported in QuickBASIC; use hexadecimal" + replacement;
        reportSyntaxError(line, column, msg);
        return new IntegerLiteral(line, column, 0);
    }

    @Override
    public Node visitIdent(IdentContext ctx) {
        final int line = ctx.getStart().getLine();
        final int column = ctx.getStart().getCharPositionInLine();
        final String name = ctx.getText();
        reportDoubleSuffix(ctx);
        final Type type = typeManager.getTypeByTypeSpecifier(name)
                .or(() -> typeManager.getTypeByName(name))
                .orElse(DEFAULT_TYPE);
        return new IdentifierExpression(line, column, new Identifier(name, type));
    }

    /**
     * Reports an identifier with two type suffixes, such as {@code a%!}. The name keeps both, and
     * its type is the one the last suffix gives, so that the rest of the program is analysed.
     */
    private void reportDoubleSuffix(final IdentContext ctx) {
        if (!isValid(ctx.typeSuffix())) {
            return;
        }
        final var name = (isValid(ctx.ID()) ? ctx.ID() : ctx.UNDERSCORE_ID()).getText();
        if (typeManager.getTypeByTypeSpecifier(name).isPresent()) {
            final var msg = "'" + ctx.getText() + "' has two type suffixes; a name takes at most one of '%', '&', '!', '#' and '$'";
            reportInvalidName(ctx.typeSuffix().getStart(), msg, ctx.getText());
        }
    }

    /**
     * Returns the actual prompt from a prompt context.
     */
    private static String getPrompt(PromptContext promptCtx) {
        // Assume that context specifies a valid prompt
        String text = promptCtx.getText().trim();
        return text.substring(1, text.length() - 2);
    }

    /**
     * Returns the actual label (or line number) from a label definition context.
     */
    private String getLabel(LabelOrNumberDefContext labelCtx) {
        if (isValid(labelCtx.NUMBER())) {
            return labelCtx.NUMBER().getText();
        } else if (isValid(labelCtx.ident())) {
            reportDoubleSuffix(labelCtx.ident());
            return labelCtx.ident().getText();
        }
        return null;
    }

    /**
     * Returns the actual label (or line number) from a label context.
     */
    private String getLabel(LabelOrNumberContext labelCtx) {
        if (isValid(labelCtx.NUMBER())) {
            return labelCtx.NUMBER().getText();
        } else if (isValid(labelCtx.ident())) {
            reportDoubleSuffix(labelCtx.ident());
            return labelCtx.ident().getText();
        }
        return null;
    }

    /**
     * Returns {@code true} if the given factor is a subexpression.
     */
    private static boolean isSubExpression(FactorContext factor) {
        return isValid(factor.LPAREN()) && isValid(factor.RPAREN());
    }

    private void reportSyntaxError(final int line, final int column, final String msg) {
        errorListener.error(line, column, msg, new SyntaxException(msg));
    }

    private void reportSyntaxError(final Token token, final String msg) {
        reportSyntaxError(token.getLine(), token.getCharPositionInLine(), msg);
    }

    /**
     * Reports a name that cannot be used where it is found. Semantic analysis finds the name in
     * the exception, and does not warn about it again.
     */
    private void reportInvalidName(final Token token, final String msg, final String name) {
        errorListener.error(token.getLine(), token.getCharPositionInLine(), msg, new InvalidNameException(msg, name));
    }
}
