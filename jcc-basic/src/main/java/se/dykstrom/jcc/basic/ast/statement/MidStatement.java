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
 * Represents a "MID$" statement such as '10 MID$(a$, 2, 1) = "x"'. The length is null if it is
 * left out.
 *
 * @author Johan Dykstrom
 */
public class MidStatement extends AbstractNode implements Statement {

    private final IdentifierExpression target;
    private final Expression start;
    private final Expression length;
    private final Expression value;

    public MidStatement(final int line,
                        final int column,
                        final IdentifierExpression target,
                        final Expression start,
                        final Expression length,
                        final Expression value) {
        super(line, column);
        this.target = requireNonNull(target);
        this.start = requireNonNull(start);
        this.length = length;
        this.value = requireNonNull(value);
    }

    public IdentifierExpression target() {
        return target;
    }

    public Expression start() {
        return start;
    }

    /**
     * Returns the maximum number of characters to replace, or null if it is left out.
     */
    public Expression length() {
        return length;
    }

    public Expression value() {
        return value;
    }

    /**
     * Returns a new MidStatement, based on this, with the target updated.
     */
    public MidStatement withTarget(final IdentifierExpression target) {
        return new MidStatement(line(), column(), target, start, length, value);
    }

    /**
     * Returns a new MidStatement, based on this, with the start updated.
     */
    public MidStatement withStart(final Expression start) {
        return new MidStatement(line(), column(), target, start, length, value);
    }

    /**
     * Returns a new MidStatement, based on this, with the length updated.
     */
    public MidStatement withLength(final Expression length) {
        return new MidStatement(line(), column(), target, start, length, value);
    }

    /**
     * Returns a new MidStatement, based on this, with the value updated.
     */
    public MidStatement withValue(final Expression value) {
        return new MidStatement(line(), column(), target, start, length, value);
    }

    @Override
    public String toString() {
        return "MID$(" + target + ", " + start + (length != null ? ", " + length : "") + ") = " + value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MidStatement that = (MidStatement) o;
        return Objects.equals(target, that.target)
                && Objects.equals(start, that.start)
                && Objects.equals(length, that.length)
                && Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(target, start, length, value);
    }
}
