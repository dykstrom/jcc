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

package se.dykstrom.jcc.main

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import se.dykstrom.jcc.main.Language.BASIC
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.nio.file.Path

/**
 * Compile-and-run integration tests for the BASIC example programs shipped in `src/examples`.
 * See [ColExamplesIT] for why they are needed, and why the source is copied into `target`.
 */
class BasicExamplesIT : AbstractIntegrationTests() {

    @Test
    fun shouldPrintPriceList() = forEachLevel { level ->
        runExampleAndAssertOutput(FIXED_STRINGS, level, FIXED_STRINGS_OUTPUT)
    }

    @Test
    fun shouldConvertToTitleCase() = forEachLevel { level ->
        // The input is not echoed, so the first line of output follows directly after the prompt
        val expected = listOf(
            "Enter string: Source: the qUICK  brown fox, 2nd a",
            "Result: The Quick  Brown Fox, 2nd A",
        )
        runExampleAndAssertOutput(TITLE_CASE, level, expected, listOf("  the qUICK  brown fox, 2nd a "))
    }

    companion object {
        private val FIXED_STRINGS = Path.of("src", "examples", "basic", "fixed_strings.bas")
        private val TITLE_CASE = Path.of("src", "examples", "basic", "title_case.bas")

        private val FIXED_STRINGS_OUTPUT = listOf(
            "|Item      |   Price|",
            "|Bread     |       9|",
            "|Coffee bea|    1120|",
            "|Strawberry|      38|",
            "|Tea       |      45|",
            "",
            "Bread ................ 9",
            "Coffee bea ........ 1120",
            "Strawberry .......... 38",
            "Tea ................. 45",
        )

        /** The optimization levels the examples are tested at. */
        private val LEVELS = listOf("-O0", "-O1")

        private fun forEachLevel(test: (String) -> Unit) = LEVELS.forEach(test)

        /** Compares whole lines, unlike [assertOutput], which accepts extra characters at the end. */
        private fun runExampleAndAssertOutput(
            examplePath: Path,
            level: String,
            expected: List<String>,
            input: List<String> = emptyList(),
        ) {
            val source = Files.readAllLines(examplePath, UTF_8)
            val output = compileAndRunReturningOutput(BASIC, source, input, level)
            assertEquals(expected, output.trimEnd().lines(), "Output differs at $level")
        }
    }
}
