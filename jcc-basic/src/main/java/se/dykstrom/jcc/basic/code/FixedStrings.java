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
import se.dykstrom.jcc.common.symbols.SymbolTable;
import se.dykstrom.jcc.common.types.FixedStr;
import se.dykstrom.jcc.common.types.I64;
import se.dykstrom.jcc.common.types.Ptr;
import se.dykstrom.jcc.llvm.LlvmUtils;
import se.dykstrom.jcc.llvm.code.Comment;
import se.dykstrom.jcc.llvm.code.Line;
import se.dykstrom.jcc.llvm.code.LlvmCodeGenerator;
import se.dykstrom.jcc.llvm.operand.LiteralOperand;
import se.dykstrom.jcc.llvm.operand.LlvmOperand;
import se.dykstrom.jcc.llvm.operand.TempOperand;
import se.dykstrom.jcc.llvm.operation.CallOperation;

import java.util.List;

import static se.dykstrom.jcc.basic.compiler.LibJccBasBuiltIns.JF_LSET;

/**
 * Utility methods for generating code for fixed-length strings.
 *
 * @author Johan Dykstrom
 */
public final class FixedStrings {

    private FixedStrings() { }

    /**
     * Returns a pointer to the buffer of a fixed-length string, which is a scalar variable or an
     * array element. For an array element, this adds the code that computes the address.
     */
    public static TempOperand bufferAddress(final LlvmCodeGenerator lcg,
                                            final IdentifierExpression variable,
                                            final List<Line> lines,
                                            final SymbolTable symbolTable) {
        if (variable instanceof ArrayAccessExpression element) {
            lines.add(new Comment(element.toString()));
            final var opAddress = LlvmUtils.arrayElementAddress(lcg, element, lines, symbolTable);
            return new TempOperand(opAddress.toText(), Ptr.INSTANCE);
        }
        return new TempOperand(symbolTable.mapName(variable.getIdentifier()), Ptr.INSTANCE);
    }

    /**
     * Returns the operation that writes a string to the buffer of a fixed-length string of the
     * given type, padding or truncating it.
     */
    public static CallOperation write(final LlvmOperand opBuffer, final FixedStr type, final LlvmOperand opSource) {
        return new CallOperation(null, JF_LSET, List.of(opBuffer, lengthOperand(type), opSource));
    }

    /**
     * Returns an operand with the length of a fixed-length string of the given type.
     */
    public static LlvmOperand lengthOperand(final FixedStr type) {
        return new LiteralOperand((long) type.getLength(), I64.INSTANCE);
    }
}
