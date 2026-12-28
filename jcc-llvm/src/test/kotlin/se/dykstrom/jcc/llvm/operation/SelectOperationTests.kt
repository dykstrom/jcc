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

package se.dykstrom.jcc.llvm.operation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.common.types.Bool
import se.dykstrom.jcc.common.types.I64
import se.dykstrom.jcc.llvm.operand.LiteralOperand
import se.dykstrom.jcc.llvm.operand.TempOperand

class SelectOperationTests {

    @Test
    fun shouldWriteSelect() {
        val operation = SelectOperation(
            TempOperand("%2", I64.INSTANCE),
            TempOperand("%1", Bool.INSTANCE),
            LiteralOperand("-1", I64.INSTANCE),
            TempOperand("%0", I64.INSTANCE),
        )
        assertEquals("%2 = select i1 %1, i64 -1, i64 %0", operation.toText())
    }
}
