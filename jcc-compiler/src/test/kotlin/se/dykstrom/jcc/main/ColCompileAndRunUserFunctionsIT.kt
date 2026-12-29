/*
 * Copyright (C) 2025 Johan Dykstrom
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

package se.dykstrom.jcc.main

import org.junit.jupiter.api.Test
import se.dykstrom.jcc.main.Language.COL

/**
 * Compile-and-run integration tests for COL, specifically for testing user-defined functions.
 *
 * @author Johan Dykstrom
 */
class ColCompileAndRunUserFunctionsIT : AbstractIntegrationTests() {

    @Test
    fun shouldCallUserDefinedFunctions() {
        val source = listOf(
            "call println(noargs())",
            "call println(foo(-7.0))",
            "call println(bar(5.0, 3.0))",
            "call println(bar(-1.0, 5.0))",
            "call println(tee(-2))",
            "call println(is_even(8))",
            "call println(is_even(9))",
            "call println(negate(is_even(8)))",
            "",
            "fun noargs() -> i64 := 23",
            "fun foo(a as f64) -> f64 := a * a",
            "fun bar(a as f64, b as f64) -> f64 := foo(a) + tee(i64(b))",
            "fun tee(a as i64) -> f64 := -f64(a)",
            "fun is_even(a as i64) -> bool := a mod 2 == 0",
            "fun negate(b as bool) -> bool := not b",
        )
        val expected = listOf(
            "23", "49.000000", "22.000000", "-4.000000", "2.000000",
            "true", "false", "false",
        )
        compileAndRun(COL, source, expected)
    }

    @Test
    fun shouldPassFunctionsToAndFromFunctions() {
        val source = listOf(
            "call println(bar(neg, 8))",
            "call println(tee(inc, same(inc), 3))",
            "call println(bar(sqrt_, 4.0))",
            // Prints the address of the function
            "call println(inc)",
            "",
            "fun neg(a as i64) -> i64 := -a",
            "fun inc(a as i64) -> i64 := a + 1",
            "fun bar(f as (i64) -> i64, v as i64) -> i64 := f(v)",
            "fun bar(f as (f64) -> f64, v as f64) -> f64 := f(v)",
            "fun same(f as (i64) -> i64) -> (i64) -> i64 := f",
            "fun tee(x as (i64) -> i64, y as (i64) -> i64, z as i64) -> i64 := x(y(z))",
            // It is not possible to take a reference to an intrinsic function. You get a link error
            // similar to this:
            //
            //   Undefined symbols for architecture x86_64:
            //     "_llvm.sqrt.f64", referenced from:
            //       _main in it_13426877751931495407-b3c268.o
            //   ld: symbol(s) not found for architecture x86_64
            //
            // As a workaround you can create a function whose only purpose is calling the intrinsic
            // function.
            "fun sqrt_(x as f64) -> f64 := sqrt(x)",
        )
        compileAndRun(COL, source, listOf("-8", "5", "2.000000", "0x"))
    }
}
