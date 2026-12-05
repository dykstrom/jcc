/*
 * Copyright (C) 2024 Johan Dykstrom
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

import java.math.RoundingMode;
import java.util.Objects;

import static java.util.Objects.requireNonNull;

/**
 * Represents rounding a float to an integer value, using the given rounding mode. The result has
 * the type of the operand.
 *
 * @author Johan Dykstrom
 */
public class RoundExpression extends UnaryExpression {

    private final RoundingMode mode;

    public RoundExpression(final Expression expression, final RoundingMode mode) {
        super(0, 0, expression);
        this.mode = requireNonNull(mode);
    }

    public RoundingMode mode() {
        return mode;
    }

    @Override
    public Expression withExpression(final Expression expression) {
        return new RoundExpression(expression, mode);
    }

    @Override
    public String toString() {
        return "round(" + getExpression() + ", " + mode + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        RoundExpression that = (RoundExpression) o;
        return mode == that.mode;
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), mode);
    }
}
