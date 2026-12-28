# LSET, RSET and the MID$ statement in QuickBASIC 4.5

> **Working note — not authoritative.** Binding rules live in `architecture/` and `adr/`. Nothing here is a rule until it's promoted — however settled it reads.

Status: Stabilizing

Spike for ticket 001 of the fixed-length strings epic (issue [#127](https://github.com/dykstrom/jcc/issues/127)). #127 measured assignment, comparison and `SWAP` on fixed-length strings. It says only "left- or right-justify" for `LSET` and `RSET`, and "replaces in place" for the `MID$` statement. This note records what QuickBASIC 4.5 does with these three statements, on a `STRING * 5` and on a variable-length string. Ticket 002 writes the libjccbas functions, and ticket 007 adds the statements to JCC.

## Method

The program `LSETMID.BAS` ran each case and printed one line for it. The script `run.sh` compiled it with `BC /X /O`, linked it with `BCOM45.LIB`, and ran it in DOSBox-X. Both are deleted, see "Program and output files" below. Two runs gave identical output.

Each line starts with the case name, for example `MF 2,1 XYZ` for `MID$(f, 2, 1) = "XYZ"`. The prefix says the statement and the target: `LF`/`RF` are `LSET`/`RSET` on the fixed-length `f`, `LV`/`RV` the same on the variable-length `v$`, and `MF`/`MV` the `MID$` statement on `f` and `v$`. Then come the value between brackets, its `LEN`, and the `ASC` code of every byte. A NUL byte shows as `.` between the brackets. Every case starts from `"abcde"` unless its name says otherwise.

The program has an `ON ERROR GOTO` handler that prints `ERR` and continues with `RESUME NEXT`. A failing case prints `ERR 5` and then the unchanged target. Error 5 is "Illegal function call".

If `BC` reports an error, `run.sh` hangs, because `LINK` then waits for input. To see the error, run `BC` alone in DOSBox-X and send its output to a file.

`BC` needs CRLF line endings. It reads a file with LF line endings as one comment line, reports no error, and the program prints nothing. Git can store the program with LF line endings, so `run.sh` converts it to CRLF when it copies it.

## Resolved

### LSET and RSET

Both statements behave the same on a fixed-length and a variable-length target. The target's length never changes.

| Value | `LSET` (`LF`, `LV`) | `RSET` (`RF`, `RV`) |
|-------|---------------------|---------------------|
| `"ab"`, shorter | `"ab   "` | `"   ab"` |
| `"vwxyz"`, equal | `"vwxyz"` | `"vwxyz"` |
| `"vwxyz12"`, longer | `"vwxyz"` | `"vwxyz"` |
| `""`, empty | `"     "` | `"     "` |

- Padding is with spaces, code 32: on the right for `LSET`, on the left for `RSET`.
- A longer value keeps its first `n` characters for both statements. `RSET` does not keep the last characters (`RF long`, `RV long`).
- A `STRING * 3` value works like any other value (`LF fixed3`, `RF fixed3`).
- On an empty variable-length target, both statements do nothing. The target stays `""` with `LEN` 0 (`LV target empty`, `RV target empty`).

### The MID$ statement

`MID$(s, start[, len]) = v` replaces characters of `s` from position `start`. Both kinds of target behave the same. The statement never changes the length of `s`. It replaces the smallest of these counts:

- `len`, when given
- `LEN(v)`
- `LEN(s) - start + 1`, the characters left from `start`

| Case | Result | Rule shown |
|------|--------|------------|
| `MID$(s, 2, 2) = "XY"` | `"aXYde"` | |
| `MID$(s, 2, 3) = "XY"` | `"aXYde"` | `v` shorter than `len`: only `LEN(v)` characters change |
| `MID$(s, 2, 1) = "XYZ"` | `"aXcde"` | `v` longer than `len`: only `len` characters change |
| `MID$(s, 2) = "XY"` | `"aXYde"` | no `len`: all of `v` |
| `MID$(s, 4) = "XYZ"` | `"abcXY"` | `v` cut at the end of `s` |
| `MID$(s, 4, 3) = "XYZ"` | `"abcXY"` | `start + len` past the end: cut at the end of `s` |
| `MID$(s, 5) = "XY"` | `"abcdX"` | `start` at the last character is allowed |
| `MID$(s, 2, 0) = "XY"` | `"abcde"` | `len` 0: no change, no error |
| `MID$(s, 2, 1) = ""` | `"abcde"` | empty `v`: no change, no error |
| `MID$(s, 2, 32767) = "XY"` | `"aXYde"` | the largest `len` is allowed |

The case names are `MF`/`MV` followed by the arguments and the value.

### Rounding of start and len

A `start` or `len` that is not a whole number is rounded to nearest, ties to even, as `CINT` does:

| Case | Result | Rounded to |
|------|--------|------------|
| `MF 2.4,1 X`, `MV 2.4,1 X` | `"aXcde"` | `start` 2 |
| `MF 2.5,1 X`, `MV 2.5,1 X` | `"aXcde"` | `start` 2 |
| `MF 3.5,1 X`, `MV 3.5,1 X` | `"abcXe"` | `start` 4 |
| `MF 2,1.5 XYZ`, `MV 2,1.5 XYZ` | `"aXYde"` | `len` 2 |

### Errors

Each of these cases gives error 5, "Illegal function call", and leaves the target unchanged. Both kinds of target behave the same.

| Case | Why |
|------|-----|
| `start` 0 or -1 (`MF 0 X`, `MF -1 X`) | `start` below 1 |
| `start` 6 or 7 on a 5-character `s` (`MF 6 X`, `MF 7 X`) | `start` past `LEN(s)` |
| `len` -1 (`MF 2,-1 X`) | negative `len` |
| `start` or `len` 32768 from a `LONG` variable (`MF 32768 X`, `MF 2,32768 X`) | above 32767. The error is 5, not "Overflow" (6) |
| any `start` on an empty variable-length `s` (`MV target empty 1 X`, `MV target empty 1,0 X`) | `start` past `LEN(s)`, even with `len` 0 |

A literal 32768 as `start` or `len` does not compile. `BC` reports "Math overflow" on the statement. The program therefore passes 32768 through the `LONG` variable `n&`.

`LSET` and `RSET` have no arguments that can fail, and gave no errors.

### Aliasing

QuickBASIC copies a string on assignment. Changing one variable in place never changes another:

- After `a$ = b$`, an `LSET`, `RSET` or `MID$` statement on `b$` leaves `a$` as `"abcde"` (`AL`, `AR`, `AM`).
- After `a$ = f`, with `f` a `STRING * 5`, an `LSET` or `MID$` statement on `f` leaves `a$` as `"abcde"` (`AFL`, `AFM`).

This matches the epic's decisions. JCC must copy a variable-length target before it changes it in place. It must also copy a fixed-length value when it stores the value in a variable-length string.

### A fresh fixed-length string

A `STRING * 5` that was never assigned holds five NUL bytes (`G fresh`).

- `LSET` and `RSET` write all five bytes. `"ab"` gives `"ab   "` and `"   ab"`, with no NUL bytes left (`G LSET ab`, `G RSET ab`).
- The `MID$` statement changes only the bytes it replaces. `MID$(g, 2, 2) = "XY"` and `MID$(g, 2) = "XY"` both give the bytes `0 88 89 0 0` (`G MID 2,2 XY`, `G MID 2 XY`). `LEN` is 5, and `start` up to 5 is valid.

### What tickets 002 and 007 need

For libjccbas 4.1.0 (ticket 002):

- `bas_lset(dst, len, src)` copies the first `min(strlen(src), len)` bytes of `src` to the start of `dst`. It fills the rest of the `len` bytes with spaces.
- `bas_rset(dst, len, src)` takes the same first `min(strlen(src), len)` bytes of `src`. It puts them at the end of `dst` and fills the start with spaces. A longer `src` is cut on the right, as in `bas_lset`.
- Neither function can fail, and neither writes byte `len`, which holds the final NUL.
- The `MID$` statement function must take the target's length as an argument, and must not measure the target with `strlen`. A fresh fixed-length buffer starts with NUL bytes, so `strlen` gives 0, but QuickBASIC accepts any `start` up to 5. A possible signature is `bas_mid_set(char *dst, int64_t dst_len, int64_t start, int64_t len, const char *src)`, with a second function or a sentinel for a missing `len`.
- The function raises "Illegal function call" when `start` is below 1 or above `dst_len`, or when `len` is negative. libjccbas already raises this error for the `MID$` function in `src/strings.c`.

For the JCC statements (ticket 007):

- A variable-length target is copied first, the copy is changed, and the copy is stored back. QuickBASIC never shows the change through another variable.
- `start` and `len` are rounded to nearest, ties to even, when they are not whole numbers.
- QuickBASIC limits `start` and `len` to 32767, because they are 16-bit. JCC keeps that limit, although its `INTEGER` is 64-bit, because `INTEGER` is planned to become 16-bit.

### Where JCC output will differ

In JCC, a NUL byte ends a string. A read of a fixed-length string therefore stops at its first NUL byte:

- A fresh `STRING * 5` reads as `""`, but `LEN` gives 5. This deviation was already decided for the epic.
- After `MID$(g, 2, 2) = "XY"` on a fresh buffer, QuickBASIC holds `0 88 89 0 0`. JCC holds the same bytes but reads the value as `""`, because the first byte is NUL. `PRINT`, comparison and concatenation see `""`.
- After `LSET` or `RSET` on a fresh buffer, no NUL bytes are left, so JCC and QuickBASIC agree.

### Program and output files

`qb45-lset-rset-mid/` held the program, its output and the run script. The folder was deleted when ticket 007 shipped. The tables above are the record of the results.

## Open questions

None.
