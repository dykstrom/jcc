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

package se.dykstrom.jcc.basic.code;

import se.dykstrom.jcc.common.ast.ArrayAccessExpression;
import se.dykstrom.jcc.common.ast.IdentifierExpression;
import se.dykstrom.jcc.common.symbols.Scope;
import se.dykstrom.jcc.common.symbols.SymbolTable;
import se.dykstrom.jcc.common.types.FixedStr;
import se.dykstrom.jcc.common.types.I64;
import se.dykstrom.jcc.common.types.Str;
import se.dykstrom.jcc.llvm.code.GcCodeGenerator;
import se.dykstrom.jcc.llvm.code.Line;
import se.dykstrom.jcc.llvm.code.LlvmCodeGenerator;
import se.dykstrom.jcc.llvm.operand.LlvmOperand;
import se.dykstrom.jcc.llvm.operand.TempOperand;
import se.dykstrom.jcc.llvm.operation.CallOperation;
import se.dykstrom.jcc.llvm.operation.LoadOperation;
import se.dykstrom.jcc.llvm.operation.StoreOperation;

import java.util.List;

import static se.dykstrom.jcc.basic.compiler.LibJccBasBuiltIns.JF_LEFT_STR_I64;
import static se.dykstrom.jcc.common.functions.LibcBuiltIns.CF_STRLEN_STR;
import static se.dykstrom.jcc.llvm.LlvmUtils.addVariable;

/**
 * Generates the code that is common to the statements that change a string in place: LSET, RSET
 * and MID$. A fixed-length string is changed in its buffer. A variable-length string is shared and
 * never changes, so the statement changes a copy of it, and stores the copy in the variable.
 *
 * @author Johan Dykstrom
 */
public record StringUpdater(LlvmCodeGenerator cg, GcCodeGenerator gc, Scope scope) {

    /**
     * Creates the call that changes a string, given its address and its length.
     */
    @FunctionalInterface
    public interface Update {
        CallOperation call(LlvmOperand opString, LlvmOperand opLength);
    }

    /**
     * Returns the address of the target, which is a scalar variable or an array element.
     */
    public TempOperand address(final IdentifierExpression target, final List<Line> lines, final SymbolTable symbolTable) {
        // An undeclared variable may be used here for the first time
        if (!(target instanceof ArrayAccessExpression) && !symbolTable.contains(target.getIdentifier().name())) {
            addVariable(target.getIdentifier(), scope, symbolTable);
        }
        return FixedStrings.bufferAddress(cg, target, lines, symbolTable);
    }

    /**
     * Adds the code that changes the target at the given address.
     */
    public void update(final IdentifierExpression target,
                       final TempOperand opAddress,
                       final Update update,
                       final List<Line> lines,
                       final SymbolTable symbolTable) {
        if (target.type() instanceof FixedStr fixedStr) {
            lines.add(update.call(opAddress, FixedStrings.lengthOperand(fixedStr)));
            return;
        }

        final var opOld = new TempOperand(symbolTable.nextTempName(), Str.INSTANCE);
        lines.add(new LoadOperation(opOld, opAddress));
        final var opLength = new TempOperand(symbolTable.nextTempName(), I64.INSTANCE);
        lines.add(new CallOperation(opLength, CF_STRLEN_STR, List.of(opOld)));
        final var opCopy = new TempOperand(symbolTable.nextTempName(), Str.INSTANCE);
        lines.add(new CallOperation(opCopy, JF_LEFT_STR_I64, List.of(opOld, opLength)));
        final var opRegistered = gc.registerResult(opCopy, lines, symbolTable);
        lines.add(update.call(opRegistered, opLength));
        lines.add(new StoreOperation(opRegistered, opAddress));
    }
}
