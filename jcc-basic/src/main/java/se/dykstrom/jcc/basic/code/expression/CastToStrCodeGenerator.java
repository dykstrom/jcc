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

package se.dykstrom.jcc.basic.code.expression;

import se.dykstrom.jcc.basic.ast.expression.CastToStrExpression;
import se.dykstrom.jcc.basic.code.FixedStrings;
import se.dykstrom.jcc.common.symbols.SymbolTable;
import se.dykstrom.jcc.llvm.code.Line;
import se.dykstrom.jcc.llvm.code.LlvmCodeGenerator;
import se.dykstrom.jcc.llvm.code.expression.LlvmExpressionCodeGenerator;
import se.dykstrom.jcc.llvm.operand.LlvmOperand;
import se.dykstrom.jcc.llvm.operand.TempOperand;

import java.util.List;

/**
 * Generates code for reading a fixed-length string. The buffer is NUL-terminated, so its address
 * is a valid string, and there is nothing to load.
 *
 * @author Johan Dykstrom
 */
public record CastToStrCodeGenerator(LlvmCodeGenerator lcg) implements LlvmExpressionCodeGenerator<CastToStrExpression> {

    @Override
    public LlvmOperand toLlvm(final CastToStrExpression expression, final List<Line> lines, final SymbolTable symbolTable) {
        final var opBuffer = FixedStrings.bufferAddress(lcg, expression.variable(), lines, symbolTable);
        return new TempOperand(opBuffer.name(), expression.type());
    }
}
