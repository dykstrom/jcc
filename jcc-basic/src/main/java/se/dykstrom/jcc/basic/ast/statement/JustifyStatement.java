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

package se.dykstrom.jcc.basic.ast.statement;

import se.dykstrom.jcc.common.ast.AbstractNode;
import se.dykstrom.jcc.common.ast.Expression;
import se.dykstrom.jcc.common.ast.IdentifierExpression;
import se.dykstrom.jcc.common.ast.Statement;

import java.util.Objects;

import static java.util.Objects.requireNonNull;

/**
 * Represents an "LSET" or "RSET" statement such as '10 LSET a$ = "x"'.
 *
 * @author Johan Dykstrom
 */
public class JustifyStatement extends AbstractNode implements Statement {

    /** The side of the target that the value is moved to. */
    public enum Side { LEFT, RIGHT }

    private final Side side;
    private final IdentifierExpression target;
    private final Expression value;

    public JustifyStatement(final int line,
                            final int column,
                            final Side side,
                            final IdentifierExpression target,
                            final Expression value) {
        super(line, column);
        this.side = requireNonNull(side);
        this.target = requireNonNull(target);
        this.value = requireNonNull(value);
    }

    public Side side() {
        return side;
    }

    public IdentifierExpression target() {
        return target;
    }

    public Expression value() {
        return value;
    }

    /**
     * Returns the BASIC keyword of this statement.
     */
    public String keyword() {
        return (side == Side.LEFT) ? "LSET" : "RSET";
    }

    /**
     * Returns a new JustifyStatement, based on this, with the target updated.
     */
    public JustifyStatement withTarget(final IdentifierExpression target) {
        return new JustifyStatement(line(), column(), side, target, value);
    }

    /**
     * Returns a new JustifyStatement, based on this, with the value updated.
     */
    public JustifyStatement withValue(final Expression value) {
        return new JustifyStatement(line(), column(), side, target, value);
    }

    @Override
    public String toString() {
        return keyword() + " " + target + " = " + value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        JustifyStatement that = (JustifyStatement) o;
        return side == that.side && Objects.equals(target, that.target) && Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(side, target, value);
    }
}
