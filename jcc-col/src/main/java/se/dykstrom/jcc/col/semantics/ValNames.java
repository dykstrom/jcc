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

package se.dykstrom.jcc.col.semantics;

import java.util.HashMap;
import java.util.Map;

/**
 * Gives every val in a program a unique name for code generation.
 * <p>
 * A val declared in a loop body is invisible after the loop, so later code can declare the same
 * name again, with any type. The code generator has a single scope for the whole main function,
 * where a repeated name would share one stack slot with the first.
 *
 * @author Johan Dykstrom
 */
public class ValNames {

    /**
     * Prefix of the generated names. A user identifier cannot contain a '.', and the names of
     * lifted functions do not start with one, so a generated name cannot collide with either.
     */
    private static final String NAME_PREFIX = ".val.";

    private final Map<String, Integer> counters = new HashMap<>();

    /**
     * Returns the name to use in the generated code for the next val declared as {@code name}.
     * The first val with a given name keeps it.
     */
    public String nextName(final String name) {
        final var count = counters.merge(name, 1, Integer::sum) - 1;
        return (count == 0) ? name : NAME_PREFIX + name + "." + count;
    }

    /**
     * Discards all state, so this object can be reused for another program.
     */
    public void clear() {
        counters.clear();
    }
}
