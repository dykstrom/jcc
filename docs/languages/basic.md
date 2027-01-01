# BASIC

[BASIC](https://en.wikipedia.org/wiki/BASIC) was invented in the 1960s and became
hugely popular on home computers in the 1980s. JCC's dialect is inspired by
[Microsoft QuickBASIC](https://en.wikipedia.org/wiki/QuickBASIC) 4.5 from 1988.
JCC implements a subset of QuickBASIC, and adds a mark-and-sweep garbage collector
to manage dynamic strings.

## Example

The program below computes all prime numbers less than a given number `N`:

```BASIC
' Calculate all primes less than a number N

CONST N = 100

DIM index AS INTEGER
DIM isPrime AS INTEGER
DIM maxIndex as INTEGER
DIM number AS INTEGER
DIM primes(N) AS INTEGER

number = 2
WHILE number < N

    ' Check if number is prime
    isPrime = 1
    index = 0
    WHILE isPrime AND index < maxIndex
        ' If number is dividable by any prime found so far, it is not prime
        isPrime = number MOD primes(index)
        index = index + 1
    WEND

    ' Print number if prime
    IF isPrime THEN
        PRINT number
        primes(maxIndex) = number
        maxIndex = maxIndex + 1
    END IF

    number = number + 1
WEND
```

## Language summary

The table below lists the BASIC constructs implemented so far.

| Category | Implemented |
|----------|-------------|
| Data Types | `DOUBLE` (64-bit), `INTEGER` (64-bit), `LONG` (32-bit), `SINGLE` (32-bit), `STRING`, fixed-length strings, `STRING * n`, and static arrays of those. Dynamic arrays are not supported. |
| Arithmetic Operators | `^` `+` `-` `*` `/` `\` `MOD` |
| Relational Operators | `=` `<>` `>` `>=` `<` `<=` |
| Bitwise Operators | `AND`, `EQV`, `IMP`, `NOT`, `OR`, `XOR` |
| Control Structures | `GOSUB`-`RETURN`, `GOTO`, `IF`-`GOTO`, `IF`-`THEN`-`ELSE` (including `ELSEIF`), `FOR`-`NEXT` (including `EXIT FOR`), `ON`-`GOSUB`-`RETURN`, `ON`-`GOTO`, `WHILE`-`WEND` |
| Statements | `CLS`, `CONST`, `DEFDBL`, `DEFINT`, `DEFLNG`, `DEFSNG`, `DEFSTR`, `DIM`, `END`, `LET`, `LINE INPUT`, `LSET`, `MID$`, `OPTION BASE`, `PRINT`, `RANDOMIZE`, `REM`, `RSET`, `SLEEP`, `SWAP`, `SYSTEM` |
| Functions | `abs`, `asc`, `atn`, `cdbl`, `chr$`, `cint`, `clng`, `command$`, `cos`, `csng`, `csrlin`, `cvd`, `cvi`, `cvl`, `cvs`, `date$`, `exp`, `fix`, `hex$`, `inkey$`, `instr`, `int`, `lbound`, `lcase$`, `left$`, `len`, `log`, `ltrim$`, `mid$`, `mkd$`, `mki$`, `mkl$`, `mks$`, `oct$`, `pos`, `right$`, `rnd`, `rtrim$`, `sgn`, `sin`, `space$`, `sqr`, `str$`, `string$`, `tan`, `time$`, `timer`, `ubound`, `ucase$`, `val` |
| User-defined Functions | `DEF FN` expression functions |

Note that BASIC keywords are case-insensitive, but built-in function names must be
written in lowercase.

## QuickBASIC statements JCC does not have

A QuickBASIC statement JCC has not implemented is refused by name, together with what to
write instead:

```
prog.bas:1:1 error: 'DO ... LOOP' is not supported by JCC; use 'WHILE ... WEND'
    1 | DO WHILE i < 10
      | ^
```

| Statement | Write instead |
|-----------|---------------|
| `DO ... LOOP` | `WHILE ... WEND` |
| `SELECT CASE` | `IF ... ELSEIF ... END IF` |
| `SUB` | `GOSUB ... RETURN` |
| `FUNCTION` | `DEF FN` |
| `EXIT DO`, `EXIT SUB`, `EXIT FUNCTION` | &ndash; the block they leave is not available |
| `INPUT` | `LINE INPUT` |
| `PRINT USING` | `PRINT` and the string functions |
| `REDIM`, `ERASE` | `DIM` &ndash; arrays are static |
| `DATA`, `READ`, `RESTORE` | assignments in code |
| `OPEN`, `CLOSE` | &ndash; file I/O is not available |
| `LOCATE`, `COLOR` | &ndash; screen control is not available |
| `TYPE` | &ndash; user-defined types are not available |

A whole block is refused once: the `LOOP` and `EXIT DO` of a `DO`, the `CASE`s and
`END SELECT` of a `SELECT CASE`, and the `EXIT SUB` and `END SUB` of a `SUB` do not repeat
the message. An `EXIT DO`, `EXIT SUB` or `EXIT FUNCTION` outside its block gets the message
of that block.

The keywords above, other than `EXIT`, `INPUT` and `PRINT`, are *soft* keywords: they are
only keywords at the start of a statement, so a program that uses `data`, `type`, `read` or `loop` as a variable name,
a label, or an array still compiles.

## Names

A name, of a variable, a constant or a label, starts with a letter and goes on with letters,
digits and periods, as in QuickBASIC 4.5. QuickBASIC names cannot contain `_`, so a name with
an underscore is refused by name, once, at its first use:

```
prog.bas:1:7 error: 'BACK_RANK' is not a valid name: QuickBASIC names cannot contain '_'; write 'BACKRANK'
    1 | CONST BACK_RANK = "rnbqkbnr"
      |       ^
```

An underscore at the end of a line is a line continuation, also directly after a name:
`total = price_` continues onto the next line.

## Reserved words

Every keyword above that JCC implements is reserved and cannot be used as a variable name,
as in QuickBASIC 4.5. Using one is refused by name, rather than by the token set of the
statement the keyword begins:

```
prog.bas:1:1 error: 'print' is a reserved word and cannot be used as a variable name
    1 | print = 5
      | ^
```

The reserved words are `AND`, `AS`, `BASE`, `CLS`, `CONST`, `DEF`, `DEFDBL`, `DEFINT`,
`DEFLNG`, `DEFSNG`, `DEFSTR`, `DIM`, `ELSE`, `ELSEIF`, `END`, `EQV`, `EXIT`, `FOR`, `GOSUB`, `GOTO`, `IF`, `IMP`,
`INPUT`, `LET`, `LINE`, `LSET`, `MID$`, `MOD`, `NEXT`, `NOT`, `ON`, `OPTION`, `OR`, `PRINT`, `RANDOMIZE`,
`REM`, `RETURN`, `RSET`, `SLEEP`, `STEP`, `SWAP`, `SYSTEM`, `THEN`, `TO`, `WEND`, `WHILE` and `XOR`.

Some of the words say something more useful than the sentence above. `ELSE`, `ELSEIF` and
`WEND` report that they have no matching block. `LET` still gives the parser's own message,
because `LET = 7` has to keep reading as an assignment with its variable left out.
Where a value belongs, as in `PRINT while` or `x = (to)`, the other words are named as variable
names too. The exceptions are `NOT`, which reports that its expression is missing, and `THEN`,
which gives the parser's own message. So does `PRINT i NEXT`, because the mistake there is a missing `:`.

The keywords of the statements JCC does *not* implement are the exception: they are soft
keywords, listed in the section above, and stay available as variable names.

## Variable and array types

A variable gets its type from the first of these that applies: the type suffix at
the end of its name, the `AS` clause of a `DIM` statement, a `DEFtype` statement covering
its first letter, or the default type, which is `SINGLE`, as in QuickBASIC.

| Type | Suffix | `DEFtype` | Size |
|------|--------|-----------|------|
| `INTEGER` | `%` | `DEFINT` | 64-bit integer |
| `LONG` | `&` | `DEFLNG` | 32-bit integer |
| `SINGLE` | `!` | `DEFSNG` | 32-bit float |
| `DOUBLE` | `#` | `DEFDBL` | 64-bit float |
| `STRING` | `$` | `DEFSTR` | |

QuickBASIC's `INTEGER` is 16-bit, but JCC's is 64-bit, so a `LONG` is narrower than an
`INTEGER` in JCC.

An assignment converts the value to the type of the variable. A float becomes a `LONG` or
an `INTEGER` by rounding to the nearest integer, and a tie rounds to the even one, so
`n& = 2.5` stores 2. An `INTEGER` too large for a `LONG` wraps silently, as it does in a
QuickBASIC program compiled without overflow checks. `PRINT` writes a `SINGLE` like a
`DOUBLE`, with six decimals.

`rnd` and `timer` return a `SINGLE`, as in QuickBASIC. `str$`, `hex$` and `oct$` take a
`SINGLE` or `LONG` argument as it is, so `hex$(-1&)` returns `FFFFFFFF`. `mks$` and `cvs`
convert a `SINGLE` to a four-byte string and back, and `mkl$` and `cvl` do the same for a
`LONG`. `hex$` and `oct$` round a `SINGLE` or `DOUBLE` argument to an `INTEGER`.

A name takes one suffix. A second one, as in `a%!`, is refused by name.

The `AS` clause of a `DIM` statement is therefore optional, as in QuickBASIC:

```BASIC
DIM count%(10)          ' Array of integer
DIM name$(10)           ' Array of string
DEFINT i-n : DIM i(10)  ' Array of integer
DIM value(10)           ' Array of single, the default type
```

A `DEFtype` statement takes single letters and letter ranges, separated
by commas, and a range must run in alphabetical order:

```BASIC
DEFINT i-n, x           ' i, j, k, l, m, n and x are integer
```

Anything else is refused by name:

```
prog.bas:1:8 error: 'ab' is not a single letter; DEFINT takes single letters and letter ranges: write 'DEFINT a-n'
    1 | DEFINT ab
      |        ^
prog.bas:2:8 error: 'n-a' is a reversed letter range; DEFINT takes ranges in alphabetical order: write 'DEFINT a-n'
    2 | DEFINT n-a
      |        ^
```

JCC has five types: `DOUBLE`, `INTEGER`, `LONG`, `SINGLE` and `STRING`. The type name in an
`AS` clause is case-insensitive like every other keyword, and it is not a reserved word
&ndash; `double`, `integer`, `long`, `single` and `string` are ordinary variable names
outside an `AS` clause.

A name that is not one of the five is refused by name:

```
prog.bas:1:10 error: unknown type 'DOBLE'; did you mean 'DOUBLE'?
    1 | DIM a AS DOBLE
      |          ^
```

Any other unknown name &ndash; including the name of a user-defined `TYPE`, which JCC does
not have &ndash; gives `unknown type '<name>'`, with a suggestion when the name is
close to one of the five.

### Fixed-length strings

`STRING * n` declares a string that always has `n` characters. The length is an integer
literal or a constant, from 1 to 32767. A shorter value is padded with spaces, and a longer
one is truncated:

```BASIC
DIM code AS STRING * 5
code = "ab"             ' Stores "ab   "
code = "abcdefgh"       ' Stores "abcde"
PRINT len(code)         ' Prints 5
```

The padding is part of the value, so after `code = "ab"`, the comparison `code = "ab"` is
false. Use `rtrim$` to remove it. Assigning a fixed-length string to a `STRING` variable
copies all `n` characters.

The elements of an array can be fixed-length strings too, and work in the same way:

```BASIC
DIM codes(10) AS STRING * 5
codes(1) = "ab"         ' Stores "ab   "
```

`SWAP` works between two fixed-length strings of any lengths, and between a fixed-length string
and a `STRING`. `LINE INPUT` can read into a fixed-length variable. Both pad and truncate like an
assignment.

There are some differences from QuickBASIC:

- A variable or array element that has not been assigned contains `n` zero bytes, as in QuickBASIC. A string
  ends at the first zero byte in JCC, so it reads as an empty string, but `len`
  returns `n`. For the same reason, `chr$(0)` and everything after it is lost in an
  assignment. `SWAP` moves an unassigned value as an empty string, not as `n` zero bytes.
- A name with a type suffix is a separate variable, so `code$` is not `code`.

### Changing a string in place

`LSET`, `RSET` and the `MID$` statement change a part of a string, or justify a value in it. The
length of the string never changes. The target is a variable or an array element, and it can be a
`STRING` or a fixed-length string:

```BASIC
a$ = "abcde"
LSET a$ = "xy"          ' Stores "xy   "
RSET a$ = "xy"          ' Stores "   xy"
a$ = "abcde"
MID$(a$, 2, 1) = "XYZ"  ' Stores "aXcde"
MID$(a$, 4) = "XYZ"     ' Stores "aXcXY"
```

`LSET` and `RSET` pad with spaces. Both keep the first characters of a value that is too long. On an
empty `STRING` they do nothing.

`MID$(target, start[, length]) = value` replaces characters from position `start`, where the first
character is 1. It stops at the end of the value, at the end of the target, or after `length`
characters, whichever comes first. The program stops with "Illegal function call" if `start` is less than 1 or
past the end of the target, if `length` is negative, or if one of them is greater than 32767. A
constant greater than 32767 is a compile error. The statement can be written `MID$`, `Mid$` or
`mid$`, but the function only `mid$`.

A string ends at the first zero byte in JCC, which gives these differences from QuickBASIC:

- The value ends at its first zero byte. `LSET f$ = mkd$(2)` followed by `cvd(f$)` therefore gives
  a wrong number without an error. QuickBASIC programs use this to fill records in random-access files.
- A `STRING` target ends at its first zero byte too, and the rest of it is lost.
- After a `MID$` statement on a fixed-length string that has not been assigned, the string can still
  start with a zero byte. It then reads as an empty string.

### Arrays

An array that is used without having been declared is created implicitly, again as in
QuickBASIC. It gets as many dimensions as its first use has subscripts, and the
inclusive upper bound 10 in every dimension &ndash; so `total%(3) = 7` is equivalent to
writing `DIM total%(10) AS INTEGER` first. Compile with `-Wundefined-variable` to be
warned where this happens.

A subscript in a `DIM` is the inclusive upper bound. The lower bound is the same for every
dimension of every array, 0 or 1, and is chosen with `OPTION BASE`; QuickBASIC's per-dimension
`DIM a(1 TO 10)` is refused by name:

```
prog.bas:1:9 error: explicit array lower bounds are not supported by JCC; use 'OPTION BASE' to make every dimension start at 0 or at 1
    1 | DIM a(1 TO 10) AS INTEGER
      |         ^
```

## Numeric and string literals

An integer literal is written in decimal, hexadecimal or octal, as in QuickBASIC. The radix
letter and the hexadecimal digits are case insensitive:

```BASIC
PRINT 255               ' Decimal
PRINT &HFF, &hff        ' Hexadecimal
PRINT &O377, &o377      ' Octal
```

As in QuickBASIC, a hexadecimal or octal literal is a bit pattern in two's complement. Its digits
fill the 64 bits of an `INTEGER`, so `&HFFFFFFFFFFFFFFFF` is -1 and `&H8000000000000000` is the
most negative `INTEGER`. A literal with digits that need more than 64 bits is refused as out of
range.

QuickBASIC has no binary literals, so JCC refuses `&B` and names the hexadecimal literal with
the same value:

```
prog.bas:1:7 error: binary literals are not supported in QuickBASIC; use hexadecimal: '&HFF'
    1 | PRINT &B11111111
      |       ^
```

A hexadecimal or octal literal with the `&` suffix is a `LONG`, and its digits fill 32 bits:
`&HFFFF&` is 65535, and `&HFFFFFFFF&` is -1.

A floating point literal has a decimal point, an exponent written with `E` or `D`, or the
`!` or `#` suffix: `1.5`, `.3`, `17.`, `7.5e+10`, `7.5D10`, `3!`, `1.2#`.

A numeric literal has a type, as in QuickBASIC:

| Literal | Type | Examples |
|---------|------|----------|
| Integer, no suffix or `%` | `INTEGER` | `70000`, `5%`, `&HFF` |
| Integer with `&` | `LONG` | `70000&`, `&HFF&` |
| Float with `!`, or with at most 7 significant digits | `SINGLE` | `1.5`, `1.234567`, `7.5E10`, `1.23456789!` |
| Float with `#`, a `D` exponent, or more than 7 significant digits | `DOUBLE` | `1.5#`, `7.5D10`, `1.2345678` |

Leading zeros are not significant, and trailing zeros are: `0.0001234567` is a `SINGLE`, and
`1.0000000` is a `DOUBLE`. A float literal without a suffix that is too large or too small for
a `SINGLE` is a `DOUBLE`, so `1E39` is a `DOUBLE` and `1E39!` is refused. A `LONG` literal must
be between -2147483648 and 2147483647. An integer literal too large for an `INTEGER` is refused,
because JCC's `LONG` is narrower than its `INTEGER`. A literal with both a `D` exponent and the
`!` suffix is refused.

A `SINGLE` literal holds the `SINGLE` nearest to its digits, also when it is assigned to a
`DOUBLE`: `d# = 0.1` stores 0.10000000149011612, as in QuickBASIC. Write `0.1#` to get the
`DOUBLE` nearest to 0.1.

A constant with a type suffix takes the type of the suffix, and its value is converted as in an
assignment: `CONST N& = 2.5` is a `LONG` that holds 2. A constant without a suffix takes the type
of its value.

A string literal is written between double quotation marks, and cannot span two lines. A
literal that is malformed is refused by name:

```
prog.bas:1:7 error: malformed hexadecimal literal '&H'; expected at least one hexadecimal digit (0-9, A-F)
    1 | PRINT &H
      |       ^
prog.bas:2:7 error: unterminated string literal; add the closing '"'
    2 | PRINT "hello
      |       ^
```

## IF and WHILE conditions

The condition of an `IF`, `ELSEIF` or `WHILE` can have any numeric type. As in QuickBASIC,
it is true when it is not zero, so `WHILE x!` runs until `x!` is 0. Negative zero is zero,
and so is false. A NaN, such as the result of `sqr(-1)`, is false too. QuickBASIC stops
with an error instead of producing a NaN. A comparison
gives -1 for true and 0 for false. A string condition is refused:

```
prog.bas:1:4 error: expression of type string not allowed in if statement
    1 | IF "s" THEN PRINT 3
      |    ^
```

## FOR loops

`FOR` and `NEXT` work as in QuickBASIC 4.5:

```BASIC
FOR i% = 10 TO 1 STEP -2
    PRINT i%
NEXT i%
```

The counter is a numeric variable: `INTEGER`, `LONG`, `SINGLE` or `DOUBLE`. It gets its type
the same way as any other variable. Start, end and step are evaluated once, before the loop,
and converted to the type of the counter, as an assignment converts them. For an integer
counter, a float value is rounded to the nearest integer, and a value exactly halfway rounds
to the even integer, so `FOR n& = 1.5 TO 4.5` runs from 2 to 4. Without `STEP`, the step is 1.

A loop with an integer counter also ends when the next step would pass the largest or smallest
value of the counter's type, so `FOR n& = 1 TO 2147483647` ends. The counter has then wrapped
around, and `n&` holds -2147483648. QuickBASIC stops with an "Overflow" error instead.

With a step of zero or more, the loop runs while the counter is less than or equal to the
end. With a negative step, it runs while the counter is greater than or equal to the end.
The test comes first, so the body can run zero times. After the loop, the counter holds the
first value that failed the test: `FOR i% = 1 TO 3` leaves `i%` at 4.

The counter name after `NEXT` can be left out. One `NEXT` can close several loops, the
innermost first, and a whole loop can be written on one line:

```BASIC
FOR i% = 1 TO 3
    FOR j% = 1 TO 3
        PRINT i% * j%
NEXT j%, i%
FOR i% = 1 TO 3: PRINT i%: NEXT
```

A loop must end in the block that started it. A `FOR` inside a `WHILE` or an `IF` needs its
`NEXT` before the `WEND` or `END IF`. A `NEXT` with no open loop, or one that names a
counter no open loop has, is refused with `NEXT without FOR`.

A `FOR` with no `NEXT` is refused with `FOR without NEXT`. In nested loops, JCC reports the
loop that lost its `NEXT`, not the outer loop that is still open at the end of the block:

- If a `NEXT` names the counter of an outer loop, every loop inside that one is reported.
- If a bare `NEXT` is indented like an outer `FOR` and not like the innermost one, the
  loops inside that outer loop are reported.

```
prog.bas:2:3 error: FOR without NEXT
    2 |   FOR j% = 1 TO 3
      |   ^
```

The counter must be a simple variable. Each of these mistakes gives one error at the
counter:

| Mistake | Message |
|---------|---------|
| The counter is a constant | `FOR index variable 'c%' is a constant` |
| The counter is a string | `FOR index variable 's$' must be numeric, not string` |
| The counter is an array element | `FOR index variable must be a simple variable, not an array element` |
| An enclosing loop uses the same counter | `FOR index variable 'i%' already in use` |

JCC compares counters by name as written, so `i` and `i%` are different counters.

A loop body can assign a new value to its counter, as in QuickBASIC, and the loop continues
from that value. Compile with `-Wfor-counter-change`, or `-Wall`, to be warned where a body
assigns to or `SWAP`s the counter of its own loop or of a loop around it:

```
prog.bas:2:5 warning: FOR index variable 'i%' changed inside its loop
    2 |     i% = 10
      |     ^
```

The warning sees only the body as written. A change that the loop makes through `GOSUB`,
`ON ... GOSUB`, or a `GOTO` out of the body and back is not reported.

`EXIT FOR` leaves the innermost `FOR` loop at once, and the program continues after its
`NEXT`. The counter keeps the value it had when the loop was left. `EXIT FOR` can stand in
an `IF` or a `WHILE` inside the loop. From a `WHILE` inside a `FOR`, it leaves both.

```BASIC
FOR i% = 1 TO 100
    IF i% * i% > 50 THEN EXIT FOR
NEXT
PRINT i%
```

| Mistake | Message |
|---------|---------|
| `EXIT FOR` outside any `FOR` loop | `EXIT FOR not within FOR...NEXT` |
| `EXIT` without `FOR`, `DO`, `SUB` or `FUNCTION` after it | `expected FOR after EXIT` |

## User-defined functions

A user-defined function is a single expression, defined with `DEF`, and its name must start
with `FN`, as in QuickBASIC:

```BASIC
DEF FNhyp(a, b) = sqr(a * a + b * b)
PRINT FNhyp(3, 4)
```

Without the prefix the name is refused, and the message names the function to write:

```
prog.bas:1:5 error: user-defined function names must start with 'FN': write 'DEF FNhyp'
    1 | DEF hyp(a, b) = sqr(a * a + b * b)
      |     ^
```

A name that starts with `FN`, in any case, always names a user-defined function. It cannot
name a variable, an array, a constant or a parameter:

```
prog.bas:1:1 error: 'fnx' starts with FN and cannot be used as a variable name
    1 | fnx = 5
      | ^
```

A function must be defined above the first line that calls it. A call to a function that
is not defined yet is an error, also when it is defined further down:

```
prog.bas:1:28 error: undefined function: fnfoo%
    1 | DEF fnbar%(y AS INTEGER) = fnfoo%(y)
      |                            ^
```

A parameter may have a type specifier or an `AS` clause, and the function's own return type
comes from the specifier on its name &ndash; `DEF FNhyp#(...)` returns a double. Arguments
and the result are converted as in an assignment, so with `DEF FNtwice&(n&) = n& * 2`,
`FNtwice&(2.5)` is 4. QuickBASIC's
multi-statement `FUNCTION` and `SUB` are not supported; see the table above.

## Program lines

A statement ends at the end of its line. Several statements may share a line if
they are separated by colons:

```BASIC
a = 1 : b = 2 : PRINT a + b
```

A line may begin with a line number or a label, and either may stand alone on its
own line — useful for labelling the target of a `GOSUB`:

```BASIC
GOSUB printIt
END

printIt:
PRINT "hello"
RETURN
```

Blank lines and comment-only lines are allowed anywhere, and a comment may trail the
last statement on a line without a colon in front of it:

```BASIC
a = 2147483649     ' does not fit in 32 bits
```

To spread one statement over several lines, end each unfinished line with an
underscore, as in QuickBASIC 4.5:

```BASIC
total = price _
      + freight _
      + vat
```

The underscore must be the last character on the line, apart from trailing spaces
or tabs. An underscore inside a comment or a string is just an ordinary character,
so neither a comment nor a `REM` can be continued this way.

Block constructs occupy whole lines: `WHILE` and its `WEND`, and `IF`, `ELSEIF`,
`ELSE` and `END IF`, each need a line of their own. `THEN` followed by a statement
is the single-line form of `IF`; `THEN` at the end of a line — with or without a
trailing comment — opens a block that must be closed by `END IF`.

`ELSEIF` is one word. Written as two, it is refused with a message saying so,
because in QuickBASIC `ELSE IF` is an `ELSE` holding a nested block `IF` and needs
a second `END IF` — so it does not mean what it looks like:

```basic
IF a THEN
    PRINT 1
ELSE IF b THEN    ' error: 'ELSE IF' is not 'ELSEIF'
    PRINT 2
END IF
```

Either close the words up, or put the nested `IF` on a line of its own. The
single-line form is unaffected: `IF a THEN PRINT 1 ELSE IF b THEN PRINT 2` is an
`ELSE` whose statement is a single-line `IF`, and is accepted.

## Operator precedence

When several operators appear in one expression, they are applied in the order
below (following QuickBASIC 4.5). Operators higher in the table bind tighter;
use parentheses to override. Operators on the same row share a precedence level
and are evaluated left to right.

| Precedence | Operators | Category |
|:----------:|-----------|----------|
| highest    | `( )`     | Grouping |
|            | `^`       | Exponentiation |
|            | `-`       | Negation (unary minus) |
|            | `*` `/`   | Multiplication, division |
|            | `\`       | Integer division |
|            | `MOD`     | Modulo |
|            | `+` `-`   | Addition, subtraction |
|            | `=` `<>` `>` `>=` `<` `<=` | Relational |
|            | `NOT`     | Bitwise NOT |
|            | `AND`     | Bitwise AND |
|            | `OR`      | Bitwise OR |
|            | `XOR`     | Bitwise XOR |
|            | `EQV`     | Bitwise EQV |
| lowest     | `IMP`     | Bitwise IMP |

For example, `10 MOD 4 \ 2` is `10 MOD (4 \ 2)` = 0, and `a XOR b OR c` is
`a XOR (b OR c)`. Relational operators are left-associative and may be chained:
`1 = 2 = 3` parses as `(1 = 2) = 3`.

## Operator result types

An operator converts both operands to one type and computes in it. JCC follows QuickBASIC 4.5,
scaled to its 64-bit `INTEGER`:

| Operators | Operands | Result |
|-----------|----------|--------|
| `+` `-` `*` | two integers | the wider integer type, so `LONG` only for two `LONG` operands |
| `+` `-` `*` | two `SINGLE` | `SINGLE` |
| `+` `-` `*` | any other pair | `DOUBLE` |
| `/` `^` | two `SINGLE` | `SINGLE` |
| `/` `^` | any other pair | `DOUBLE` |
| `\` `MOD` `AND` `OR` `XOR` `EQV` `IMP` `NOT` | only `LONG` | `LONG` |
| `\` `MOD` `AND` `OR` `XOR` `EQV` `IMP` `NOT` | any other | `INTEGER` |

An `INTEGER` literal or constant takes the type of the other operand, if that type holds its
value exactly, so `n& + 1` is a `LONG` and `x! * 2` is a `SINGLE`, as in QuickBASIC. A literal
the other type does not hold keeps its type: `n& + 3000000000` is an `INTEGER`. Two literals are
both `INTEGER`, so `1 / 3` is a `DOUBLE`.

A comparison converts its operands as `+` does. `\`, `MOD` and the bitwise operators round a
float operand to the nearest integer, ties to even, so `7.5 MOD 2` is 0 and `2.5 \ 1` is 2.
Integer arithmetic wraps silently at the width of its type, so `2147483647& + 1&` is
-2147483648.

Some results differ from QuickBASIC, because JCC's `INTEGER` is 64-bit:

- A `LONG` with an `INTEGER` variable gives `INTEGER`. QuickBASIC gives `LONG`, its widest
  integer type.
- An `INTEGER` variable with a `SINGLE` gives `DOUBLE`, and so do `/` and `^` with two `INTEGER`
  operands, because no `SINGLE` holds every 64-bit `INTEGER`. QuickBASIC gives `SINGLE`.
- `\`, `MOD` and the bitwise operators round a float operand to `INTEGER`. QuickBASIC rounds it
  to `LONG`.

Compile with `-Wfloat-conversion` and `-Winteger-conversion`, or `-Wall`, to be warned where a
value is converted implicitly and can lose information: a float to an integer, a `DOUBLE` to a
`SINGLE`, or an `INTEGER` to a `LONG`. This includes an assignment, a function argument and
return value, a `CONST` with a type suffix, `SWAP`, and an array subscript. An `INTEGER` literal
or constant that the target type holds is not warned about, so `n& = 5` is quiet:

```
prog.bas:2:6 warning: implicit conversion loses floating-point precision: double to single
    2 | x! = f#
      |      ^
```

BASIC writes equality as `=` &ndash; the same character as assignment &ndash; and inequality
as `<>`, and it spells conjunction and disjunction `AND` and `OR`. The C-style `==`, `!=`, `&&`
and `||` are refused by name:

```
prog.bas:1:7 error: BASIC uses '=' for equality, not '==': write 'a% = 1'
    1 | IF a% == 1 THEN PRINT "yes"
      |       ^
```

| Written | Write instead |
|---------|---------------|
| `==` | `=` |
| `!=` | `<>` |
| `&&` | `AND` |
| <code>&#124;&#124;</code> | `OR` |

Note that `AND` and `OR` are bitwise operators, which round a float operand to an integer first.

With no space in front of it, `!=` after a name is not an operator: `a!=1` reads as `a! = 1`,
the `SINGLE` variable `a!` followed by `=`, as in QuickBASIC. It is an assignment as a
statement, and a comparison in an expression.

## Command line and random numbers

As in QuickBASIC 4.5, `command$` returns the program arguments without the program name,
joined with single spaces and converted to upper case.

`rnd` and `RANDOMIZE` use the QuickBASIC 4.5 generator, so a program prints the same random
numbers as in QuickBASIC, on every platform. `RANDOMIZE n` keeps part of the old seed, so
calling it twice with the same `n` does not restart the sequence. Call `rnd(-1)` before
`RANDOMIZE n` to restart it.

## File extension and runtime

BASIC source files use the `.bas` extension. BASIC executables require the BASIC
standard library to run. This library, `libjccbas.a`, is distributed together
with JCC.
