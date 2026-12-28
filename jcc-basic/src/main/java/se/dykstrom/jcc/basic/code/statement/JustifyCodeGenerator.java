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

import se.dykstrom.jcc.basic.ast.statement.JustifyStatement;
import se.dykstrom.jcc.basic.code.StringUpdater;
import se.dykstrom.jcc.common.symbols.SymbolTable;
import se.dykstrom.jcc.llvm.code.Comment;
import se.dykstrom.jcc.llvm.code.Line;
import se.dykstrom.jcc.llvm.code.LlvmCodeGenerator;
import se.dykstrom.jcc.llvm.code.statement.LlvmStatementCodeGenerator;
import se.dykstrom.jcc.llvm.operation.CallOperation;

import java.util.List;

import static se.dykstrom.jcc.basic.compiler.LibJccBasBuiltIns.JF_LSET;
import static se.dykstrom.jcc.basic.compiler.LibJccBasBuiltIns.JF_RSET;

/**
 * Generates code for the LSET and RSET statements.
 *
 * @author Johan Dykstrom
 */
public record JustifyCodeGenerator(LlvmCodeGenerator cg, StringUpdater updater) implements LlvmStatementCodeGenerator<JustifyStatement> {

    @Override
    public void toLlvm(final JustifyStatement statement, final List<Line> lines, final SymbolTable symbolTable) {
        lines.add(new Comment(statement.toString()));

        final var function = (statement.side() == JustifyStatement.Side.LEFT) ? JF_LSET : JF_RSET;
        // Compute the address before the value to evaluate the statement left-to-right
        final var opAddress = updater.address(statement.target(), lines, symbolTable);
        final var opValue = cg.expression(statement.value(), lines, symbolTable);
        updater.update(
                statement.target(), opAddress,
                (opString, opLength) -> new CallOperation(null, function, List.of(opString, opLength, opValue)),
                lines,
                symbolTable
        );
    }
}
