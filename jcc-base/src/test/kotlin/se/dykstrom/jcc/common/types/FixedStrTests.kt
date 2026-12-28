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

package se.dykstrom.jcc.common.types

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class FixedStrTests {

    @Test
    fun shouldBeEqualWhenLengthsAreEqual() {
        assertEquals(FixedStr.from(5), FixedStr.from(5))
        assertEquals(FixedStr.from(5).hashCode(), FixedStr.from(5).hashCode())
        assertNotEquals(FixedStr.from(5), FixedStr.from(6))
    }

    @Test
    fun shouldHaveRoomForTerminatingNul() {
        assertEquals("[6 x i8]", FixedStr.from(5).llvmName())
        assertEquals("zeroinitializer", FixedStr.from(5).llvmDefaultValue())
    }

    @Test
    fun shouldNotBeVariableLengthString() {
        val type: Type = FixedStr.from(5)
        assertFalse(type is Str)
        assertNotEquals(Str.INSTANCE, type)
    }
}
