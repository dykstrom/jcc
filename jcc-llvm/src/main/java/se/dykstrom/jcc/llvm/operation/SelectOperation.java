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

package se.dykstrom.jcc.llvm.operation;

import se.dykstrom.jcc.llvm.operand.LlvmOperand;
import se.dykstrom.jcc.llvm.operand.TempOperand;

import static java.util.Objects.requireNonNull;
import static se.dykstrom.jcc.llvm.LlvmOperator.SELECT;

/**
 * Selects one of two values without branching, depending on a condition of type i1.
 */
public record SelectOperation(TempOperand result,
                              LlvmOperand condition,
                              LlvmOperand ifTrue,
                              LlvmOperand ifFalse) implements LlvmOperation {

    public SelectOperation {
        requireNonNull(result);
        requireNonNull(condition);
        requireNonNull(ifTrue);
        requireNonNull(ifFalse);
    }

    @Override
    public String toText() {
        return result.toText() + " = " +
                SELECT.toText() + " " +
                condition.type().llvmName() + " " + condition.toText() + ", " +
                ifTrue.type().llvmName() + " " + ifTrue.toText() + ", " +
                ifFalse.type().llvmName() + " " + ifFalse.toText();
    }

    @Override
    public String toString() {
        return toText();
    }
}
