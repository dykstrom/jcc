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

import se.dykstrom.jcc.basic.code.FixedStrings;
import se.dykstrom.jcc.common.ast.AssignStatement;
import se.dykstrom.jcc.common.symbols.SymbolTable;
import se.dykstrom.jcc.common.types.FixedStr;
import se.dykstrom.jcc.llvm.code.Line;
import se.dykstrom.jcc.llvm.code.LlvmCodeGenerator;
import se.dykstrom.jcc.llvm.code.statement.AssignCodeGenerator;
import se.dykstrom.jcc.llvm.code.statement.LlvmStatementCodeGenerator;

import java.util.List;

/**
 * Generates code for BASIC assignments. An assignment to a fixed-length string writes into its
 * buffer, padding or truncating the value. Other assignments use the default code generator.
 *
 * @author Johan Dykstrom
 */
public record BasicAssignCodeGenerator(LlvmCodeGenerator lcg, AssignCodeGenerator acg)
        implements LlvmStatementCodeGenerator<AssignStatement> {

    @Override
    public void toLlvm(final AssignStatement statement, final List<Line> lines, final SymbolTable symbolTable) {
        final var target = statement.getLhsExpression();
        if (target.type() instanceof FixedStr fixedStr) {
            // Compute the address before the RHS to evaluate the statement left-to-right
            final var opBuffer = FixedStrings.bufferAddress(lcg, target, lines, symbolTable);
            final var opSource = lcg.expression(statement.getRhsExpression(), lines, symbolTable);
            lines.add(FixedStrings.write(opBuffer, fixedStr, opSource));
        } else {
            acg.toLlvm(statement, lines, symbolTable);
        }
    }
}
