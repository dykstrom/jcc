/*
 * Copyright (C) 2023 Johan Dykstrom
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

package se.dykstrom.jcc.assembunny.compiler

import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import se.dykstrom.jcc.antlr4.Antlr4Utils
import se.dykstrom.jcc.assembunny.compiler.AssembunnyTests.Companion.ERROR_LISTENER

class AssembunnyParserTests {

    @Test
    fun shouldParseStatementsOnOneLine() {
        parse("inc a dec a cpy c d jnz b -1 jnz d 0 outn b")
    }

    @Test
    fun shouldNotParseMalformedStatements() {
        listOf(
            "inc",     // Missing register
            "inc e",   // Invalid register
            "cpy a 7", // Copy to integer
        ).forEach { assertThrows<IllegalStateException>(it) { parse(it) } }
    }

    /**
     * Parses the given program text.
     */
    private fun parse(text: String) {
        val lexer = AssembunnyLexer(CharStreams.fromString(text))
        lexer.removeErrorListeners()
        lexer.addErrorListener(ERROR_LISTENER)
        val parser = AssembunnyParser(CommonTokenStream(lexer))
        parser.removeErrorListeners()
        parser.addErrorListener(ERROR_LISTENER)
        parser.program()
        Antlr4Utils.checkParsingComplete(parser)
    }
}
