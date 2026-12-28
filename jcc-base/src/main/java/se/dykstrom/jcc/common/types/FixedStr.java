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

package se.dykstrom.jcc.common.types;

/**
 * Represents a string type with a fixed length. It is deliberately not a subclass of {@link Str}:
 * a fixed-length string is a buffer outside the garbage-collected heap, not a pointer into it.
 *
 * @author Johan Dykstrom
 */
public class FixedStr extends AbstractType {

    private final int length;

    private FixedStr(final int length) {
        this.length = length;
    }

    /**
     * Returns a {@code FixedStr} instance that represents a string type of the given {@code length}.
     */
    public static FixedStr from(final int length) {
        return new FixedStr(length);
    }

    /**
     * Returns the length of strings of this type.
     */
    public int getLength() {
        return length;
    }

    @Override
    public String toString() {
        return super.toString() + "(" + length + ")";
    }

    /**
     * Returns the type of the buffer, which has room for a terminating NUL.
     */
    @Override
    public String llvmName() {
        return "[" + (length + 1) + " x i8]";
    }

    @Override
    public String llvmDefaultValue() {
        return "zeroinitializer";
    }

    @Override
    public String getFormat() {
        // A fixed-length string is converted to a variable-length string before it is printed
        throw new UnsupportedOperationException("fixed-length string");
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return length == ((FixedStr) o).length;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(length);
    }
}
