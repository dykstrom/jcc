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

package se.dykstrom.jcc.basic.type;

import se.dykstrom.jcc.common.ast.Expression;
import se.dykstrom.jcc.common.types.NamedType;
import se.dykstrom.jcc.common.types.Type;

import static java.util.Objects.requireNonNull;

/**
 * A type name with a length, such as {@code STRING * 10}, as written in an AS clause. Like
 * {@link NamedType}, it is replaced by the type it names during semantic analysis.
 *
 * @author Johan Dykstrom
 */
public record SizedNamedType(NamedType namedType, Expression length) implements Type {

    public SizedNamedType {
        requireNonNull(namedType);
        requireNonNull(length);
    }

    @Override
    public String getName() {
        return namedType.getName() + " * " + length;
    }

    @Override
    public String toString() {
        return getName();
    }

    @Override
    public String llvmName() {
        throw new UnsupportedOperationException("sized named");
    }

    @Override
    public String llvmDefaultValue() {
        throw new UnsupportedOperationException("sized named");
    }

    @Override
    public String getFormat() {
        throw new UnsupportedOperationException("sized named");
    }
}
