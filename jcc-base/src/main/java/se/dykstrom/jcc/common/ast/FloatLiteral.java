/*
 * Copyright (C) 2018 Johan Dykstrom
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

package se.dykstrom.jcc.common.ast;

import se.dykstrom.jcc.common.types.F32;
import se.dykstrom.jcc.common.types.F64;
import se.dykstrom.jcc.common.types.Type;

/**
 * Represents a floating point literal such as '3.14' or '1.234e-10'.
 *
 * @author Johan Dykstrom
 */
public class FloatLiteral extends AbstractLiteralExpression {

    // F32 literals
    public static final FloatLiteral FL_F32_0_0 = new FloatLiteral(0, 0, "0.0", F32.INSTANCE);
    public static final FloatLiteral FL_F32_1_0 = new FloatLiteral(0, 0, "1.0", F32.INSTANCE);

    // F64 literals
    public static final FloatLiteral FL_F64_0_0 = new FloatLiteral(0, 0, "0.0", F64.INSTANCE);
    public static final FloatLiteral FL_F64_1_0 = new FloatLiteral(0, 0, "1.0", F64.INSTANCE);

    public FloatLiteral(int line, int column, double value) {
        this(line, column, Double.toString(value));
    }

    public FloatLiteral(int line, int column, String value) {
        this(line, column, value, F64.INSTANCE);
    }

    public FloatLiteral(int line, int column, double value, Type type) {
        this(line, column, Double.toString(value), type);
    }

    public FloatLiteral(int line, int column, String value, Type type) {
        super(line, column, value, type);
    }

    /**
     * Returns a copy of this float literal, with the value updated.
     */
    public FloatLiteral withValue(final String value) {
        return new FloatLiteral(line(), column(), value, type());
    }

    /**
     * Returns a copy of this float literal, with the type updated.
     */
    public FloatLiteral withType(final Type type) {
        return new FloatLiteral(line(), column(), getValue(), type);
    }

    /**
     * Returns the literal value as a double.
     */
    public double asDouble() {
        return Double.parseDouble(getValue());
    }
}
