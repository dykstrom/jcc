/*
 * Copyright (C) 2025 Johan Dykstrom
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

package se.dykstrom.jcc.basic.code.statement;

import se.dykstrom.jcc.basic.ast.statement.SwapStatement;
import se.dykstrom.jcc.basic.code.FixedStrings;
import se.dykstrom.jcc.basic.type.BasicTypeManager;
import se.dykstrom.jcc.common.ast.ArrayAccessExpression;
import se.dykstrom.jcc.common.ast.Expression;
import se.dykstrom.jcc.common.ast.IdentifierDerefExpression;
import se.dykstrom.jcc.common.ast.IdentifierExpression;
import se.dykstrom.jcc.llvm.code.Line;
import se.dykstrom.jcc.common.symbols.Scope;
import se.dykstrom.jcc.common.symbols.SymbolTable;
import se.dykstrom.jcc.common.types.FixedStr;
import se.dykstrom.jcc.common.types.Str;
import se.dykstrom.jcc.common.types.Type;
import se.dykstrom.jcc.llvm.code.Comment;
import se.dykstrom.jcc.llvm.LlvmUtils;
import se.dykstrom.jcc.llvm.code.GcCodeGenerator;
import se.dykstrom.jcc.llvm.code.LlvmCodeGenerator;
import se.dykstrom.jcc.llvm.code.statement.LlvmStatementCodeGenerator;
import se.dykstrom.jcc.llvm.operand.LlvmOperand;
import se.dykstrom.jcc.llvm.operand.TempOperand;
import se.dykstrom.jcc.llvm.operation.CallOperation;
import se.dykstrom.jcc.llvm.operation.LoadOperation;
import se.dykstrom.jcc.llvm.operation.StoreOperation;

import java.util.List;

import static se.dykstrom.jcc.basic.compiler.LibJccBasBuiltIns.JF_LEFT_STR_I64;
import static se.dykstrom.jcc.llvm.LlvmUtils.addVariable;

public record SwapCodeGenerator(LlvmCodeGenerator cg, GcCodeGenerator gc, Scope scope) implements LlvmStatementCodeGenerator<SwapStatement> {

    @Override
    public void toLlvm(final SwapStatement statement, final List<Line> lines, final SymbolTable symbolTable) {
        lines.add(new Comment(statement.toString()));

        final var first = statement.first();
        final var second = statement.second();

        final var ft = cg.typeManager().getType(first);
        final var st = cg.typeManager().getType(second);

        if (ft instanceof FixedStr fixedFirst) {
            swapFixed(first, fixedFirst, second, st, lines, symbolTable);
            return;
        } else if (st instanceof FixedStr fixedSecond) {
            swapFixed(second, fixedSecond, first, ft, lines, symbolTable);
            return;
        }

        // float->int rounds half-to-even, matching QuickBASIC 4.5 (issue #52)
        final Expression exprFirst = BasicTypeManager.castTo(readExpression(first), ft, st);
        final Expression exprSecond = BasicTypeManager.castTo(readExpression(second), st, ft);

        // Read both values before writing either, so an element can be swapped with itself.
        final var opLoadFirst = cg.expression(exprFirst, lines, symbolTable);
        final var opLoadSecond = cg.expression(exprSecond, lines, symbolTable);

        final var opSaveFirst = destination(first, ft, lines, symbolTable);
        final var opSaveSecond = destination(second, st, lines, symbolTable);

        lines.add(new StoreOperation(opLoadSecond, opSaveFirst));
        lines.add(new StoreOperation(opLoadFirst, opSaveSecond));

        // No GC action is needed for string operands: roots are slot addresses (issue #63), and
        // both slots are already rooted, so exchanging their contents keeps both pointers
        // reachable. The collector reads each slot's current value at mark time.
    }

    /**
     * Swaps a fixed-length string with another string of any type. The fixed-length string is
     * changed in place, so its old value is copied first.
     */
    private void swapFixed(final IdentifierExpression fixed,
                           final FixedStr fixedType,
                           final IdentifierExpression other,
                           final Type otherType,
                           final List<Line> lines,
                           final SymbolTable symbolTable) {
        final var opFixed = FixedStrings.bufferAddress(cg, fixed, lines, symbolTable);
        final var opOther = otherAddress(other, otherType, lines, symbolTable);

        final var opCopy = new TempOperand(symbolTable.nextTempName(), Str.INSTANCE);
        lines.add(new CallOperation(opCopy, JF_LEFT_STR_I64, List.of(opFixed, FixedStrings.lengthOperand(fixedType))));
        final var opRegistered = gc.registerResult(opCopy, lines, symbolTable);

        if (otherType instanceof FixedStr otherFixed) {
            lines.add(FixedStrings.write(opFixed, fixedType, opOther));
            lines.add(FixedStrings.write(opOther, otherFixed, opRegistered));
        } else {
            final var opValue = new TempOperand(symbolTable.nextTempName(), otherType);
            lines.add(new LoadOperation(opValue, opOther));
            lines.add(FixedStrings.write(opFixed, fixedType, opValue));
            lines.add(new StoreOperation(opRegistered, opOther));
        }
    }

    private TempOperand otherAddress(final IdentifierExpression other,
                                     final Type type,
                                     final List<Line> lines,
                                     final SymbolTable symbolTable) {
        if (type instanceof FixedStr) {
            return FixedStrings.bufferAddress(cg, other, lines, symbolTable);
        }
        if (!(other instanceof ArrayAccessExpression) && !symbolTable.contains(other.getIdentifier().name())) {
            addVariable(other.getIdentifier(), scope, symbolTable);
        }
        return (TempOperand) destination(other, type, lines, symbolTable);
    }

    /** The expression that reads an operand's current value: an array element access, or a scalar deref. */
    private static Expression readExpression(final IdentifierExpression operand) {
        return (operand instanceof ArrayAccessExpression) ? operand : IdentifierDerefExpression.from(operand);
    }

    /** The pointer an operand's new value is stored into: an array element address, or a scalar variable. */
    private LlvmOperand destination(final IdentifierExpression operand,
                                    final Type type,
                                    final List<Line> lines,
                                    final SymbolTable symbolTable) {
        if (operand instanceof ArrayAccessExpression arrayAccess) {
            return LlvmUtils.arrayElementAddress(cg, arrayAccess, lines, symbolTable);
        }
        return new TempOperand(symbolTable.mapName(operand.getIdentifier()), type);
    }
}
