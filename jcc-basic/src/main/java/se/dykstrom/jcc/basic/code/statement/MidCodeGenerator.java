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

package se.dykstrom.jcc.basic.code.statement;

import se.dykstrom.jcc.basic.ast.statement.MidStatement;
import se.dykstrom.jcc.basic.code.StringUpdater;
import se.dykstrom.jcc.common.ast.Expression;
import se.dykstrom.jcc.common.ast.IntegerLiteral;
import se.dykstrom.jcc.common.symbols.SymbolTable;
import se.dykstrom.jcc.common.types.Bool;
import se.dykstrom.jcc.common.types.I64;
import se.dykstrom.jcc.llvm.code.Comment;
import se.dykstrom.jcc.llvm.code.Line;
import se.dykstrom.jcc.llvm.code.LlvmCodeGenerator;
import se.dykstrom.jcc.llvm.code.statement.LlvmStatementCodeGenerator;
import se.dykstrom.jcc.llvm.operand.LiteralOperand;
import se.dykstrom.jcc.llvm.operand.LlvmOperand;
import se.dykstrom.jcc.llvm.operand.TempOperand;
import se.dykstrom.jcc.llvm.operation.BinaryOperation;
import se.dykstrom.jcc.llvm.operation.CallOperation;
import se.dykstrom.jcc.llvm.operation.SelectOperation;

import java.util.List;

import static se.dykstrom.jcc.basic.compiler.BasicSemanticsParser.QB_MAX_INTEGER;
import static se.dykstrom.jcc.basic.compiler.LibJccBasBuiltIns.JF_MID_SET;
import static se.dykstrom.jcc.llvm.LlvmOperator.ICMP;

/**
 * Generates code for the MID$ statement.
 *
 * @author Johan Dykstrom
 */
public record MidCodeGenerator(LlvmCodeGenerator cg, StringUpdater updater) implements LlvmStatementCodeGenerator<MidStatement> {

    @Override
    public void toLlvm(final MidStatement statement, final List<Line> lines, final SymbolTable symbolTable) {
        lines.add(new Comment(statement.toString()));

        // Compute the address first to evaluate the statement left-to-right
        final var opAddress = updater.address(statement.target(), lines, symbolTable);
        final var opStart = argument(statement.start(), lines, symbolTable);
        final var opMax = (statement.length() != null) ? argument(statement.length(), lines, symbolTable) : null;
        final var opValue = cg.expression(statement.value(), lines, symbolTable);
        updater.update(
                statement.target(),
                opAddress,
                // Without a length, only the target limits how much is replaced
                (opString, opLength) -> new CallOperation(null, JF_MID_SET, List.of(opString, opLength, opStart, (opMax != null) ? opMax : opLength, opValue)),
                lines,
                symbolTable
        );
    }

    /**
     * Evaluates the start or length. The library function has no upper limit, so a value that is
     * too large is replaced by -1, which makes the function report an illegal function call.
     */
    private LlvmOperand argument(final Expression expression, final List<Line> lines, final SymbolTable symbolTable) {
        final var opValue = cg.expression(expression, lines, symbolTable);
        if (expression instanceof IntegerLiteral) {
            // The semantics parser has checked it
            return opValue;
        }
        final var opTooLarge = new TempOperand(symbolTable.nextTempName(), Bool.INSTANCE);
        final var opLimit = new LiteralOperand((long) QB_MAX_INTEGER, I64.INSTANCE);
        lines.add(new BinaryOperation(opTooLarge, ICMP, opValue, opLimit, "sgt"));
        final var opResult = new TempOperand(symbolTable.nextTempName(), I64.INSTANCE);
        lines.add(new SelectOperation(opResult, opTooLarge, new LiteralOperand(-1L, I64.INSTANCE), opValue));
        return opResult;
    }
}
