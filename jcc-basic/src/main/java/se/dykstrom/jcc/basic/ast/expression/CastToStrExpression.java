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

package se.dykstrom.jcc.basic.ast.expression;

import se.dykstrom.jcc.common.ast.Expression;
import se.dykstrom.jcc.common.ast.IdentifierExpression;
import se.dykstrom.jcc.common.ast.TypedExpression;
import se.dykstrom.jcc.common.ast.UnaryExpression;
import se.dykstrom.jcc.common.types.FixedStr;
import se.dykstrom.jcc.common.types.Str;
import se.dykstrom.jcc.common.types.Type;

/**
 * Converts a fixed-length string variable or array element to a string value. The value is its own
 * buffer, not a copy, so it must be copied before it is stored anywhere.
 *
 * @author Johan Dykstrom
 */
public class CastToStrExpression extends UnaryExpression implements TypedExpression {

    public CastToStrExpression(final int line, final int column, final Expression expression) {
        super(line, column, expression);
    }

    /**
     * Returns the variable or array element that is converted.
     */
    public IdentifierExpression variable() {
        return (IdentifierExpression) getExpression();
    }

    /**
     * Returns the length of the fixed-length string.
     */
    public int length() {
        return ((FixedStr) variable().type()).getLength();
    }

    @Override
    public Type type() {
        return Str.INSTANCE;
    }

    @Override
    public Expression withExpression(final Expression expression) {
        return new CastToStrExpression(line(), column(), expression);
    }

    @Override
    public String toString() {
        return "str(" + getExpression() + ")";
    }
}
