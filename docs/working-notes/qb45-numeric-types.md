# Result types of QuickBASIC 4.5 arithmetic

> **Working note — not authoritative.** Binding rules live in `architecture/` and `adr/`. Nothing here is a rule until it's promoted — however settled it reads.

Status: Stabilizing

Spike for ticket 001 of the SINGLE and LONG epic (issue [#125](https://github.com/dykstrom/jcc/issues/125)). #125 lists QuickBASIC's typing rules for binary expressions and marks the `LONG` cases as unverified. This note records what QuickBASIC 4.5 actually does, for all four numeric types, and what that means for JCC. Ticket 005 implements the rules and records them in `docs/architecture/language-semantics.md`.

## Method

`qb45-numeric-types/TYPES.BAS` tests every ordered pair of `INTEGER` (I), `LONG` (L), `SINGLE` (S) and `DOUBLE` (D) with `+`, `-`, `*`, `/`, `\`, `MOD` and `^`. That makes 112 cases. `qb45-numeric-types/OUT.TXT` holds the output of one run. To run it again:

```
QB45_DIR=/path/to/QB45 docs/working-notes/qb45-numeric-types/run.sh out.txt
```

`run.sh` compiles the program with `BC /X /O`, links it with `BCOM45.LIB`, and runs it in DOSBox-X. Two runs gave identical output.

QuickBASIC has no function that returns the type of an expression. `LEN(MKS$(x))` does not help, because `MKS$` converts its argument to `SINGLE` first. Each case therefore prints its result for a few chosen operands, and the printed value shows the type:

| Probe | Result | What the output shows |
|-------|--------|-----------------------|
| `P1` | 40000 | `INTEGER` wraps to `-25536` |
| `P2` | 16777217 (2^24 + 1) | `SINGLE` prints `1.677722E+07` |
| `P3` | 2^31 or 2^31 + 1 | `LONG` wraps to `-2147483648`, `SINGLE` prints `2.147484E+09` |
| `P4`, `D1` | a value with a third in it | `SINGLE` prints 7 digits, `DOUBLE` 16 digits |
| `C1` | `(x op y) + 32767` | the sum wraps to a negative value only if `x op y` is `INTEGER` |
| `C2` | `(x op y) + 2147483647&` | the sum wraps to a negative value if `x op y` is `INTEGER` or `LONG` |
| `E1`, `E2` | `3 ^ 10`, `3 ^ 21` | 7 or 16 digits, as for `P4` |

A case runs only the probes whose operands fit the operand types. `C1` and `C2` rely on `I + I` and `L + L` wrapping, which the `+` cases confirm. Each output line names its case, for example `L + S P4: 1.333333343267441`.

A compiled program without `BC /D` does not report "Overflow". It wraps silently, as two's-complement arithmetic in 16 or 32 bits. The probes use that wrap to tell the integer types apart. This run did not test the QuickBASIC IDE or `BC /D`.

## Resolved

### Result types in QuickBASIC 4.5

The operators fall into three groups. Within each group, every operator gave the same type for all 16 pairs. Rows are the left operand, columns the right operand.

`+`, `-` and `*`:

| | I | L | S | D |
|-|---|---|---|---|
| **I** | INTEGER | LONG | SINGLE | DOUBLE |
| **L** | LONG | LONG | DOUBLE | DOUBLE |
| **S** | SINGLE | DOUBLE | SINGLE | DOUBLE |
| **D** | DOUBLE | DOUBLE | DOUBLE | DOUBLE |

`/` and `^`:

| | I | L | S | D |
|-|---|---|---|---|
| **I** | SINGLE | DOUBLE | SINGLE | DOUBLE |
| **L** | DOUBLE | DOUBLE | DOUBLE | DOUBLE |
| **S** | SINGLE | DOUBLE | SINGLE | DOUBLE |
| **D** | DOUBLE | DOUBLE | DOUBLE | DOUBLE |

`\` and `MOD`:

| | I | L | S | D |
|-|---|---|---|---|
| **I** | INTEGER | LONG | LONG | LONG |
| **L** | LONG | LONG | LONG | LONG |
| **S** | LONG | LONG | LONG | LONG |
| **D** | LONG | LONG | LONG | LONG |

`\` and `MOD` round a float operand to an integer before they divide. The rounding goes to nearest, ties to even: `2.5 \ 1` is 2, `3.5 \ 1` is 4, `7 \ 2.5` is 3 and `7 \ 3.5` is 1 (probes `R1` to `R4`). A float operand becomes a `LONG`, not an `INTEGER`: `70001! \ 2` is 35000 (probe `Q2`).

One reading fits all 112 cells:

- Two integer operands give the wider integer type, for `+`, `-`, `*`, `\` and `MOD`.
- Otherwise, the result is the smallest float type that holds both operands exactly. A `SINGLE` holds every 16-bit `INTEGER` but not every 32-bit `LONG`. So `I op S` gives `SINGLE`, and `L op S` gives `DOUBLE`.
- `/` and `^` always give a float, by the same rule. So `I / I` gives `SINGLE`, and `I / L` gives `DOUBLE`.
- `\` and `MOD` always give an integer. A float operand becomes a `LONG`, QuickBASIC's widest integer type.

The reading explains the data. QuickBASIC's documentation was not checked against it.

### Rounding of a float to LONG

All three conversions round to nearest, ties to even, for `SINGLE` and `DOUBLE` input alike (the `ROUNDING` lines in `OUT.TXT`):

| Input | `r& = x` | `CLNG(x)` | `CINT(x)` |
|-------|----------|-----------|-----------|
| 0.5 | 0 | 0 | 0 |
| 1.5 | 2 | 2 | 2 |
| 2.5 | 2 | 2 | 2 |
| -0.5 | 0 | 0 | 0 |
| -1.5 | -2 | -2 | -2 |
| -2.5 | -2 | -2 | -2 |

### #125's Semantics section against the data

| Rule in #125 | Result |
|--------------|--------|
| The common type is the more precise operand's type, in the order `INTEGER`, `LONG`, `SINGLE`, `DOUBLE` | Wrong for `LONG op SINGLE` and `SINGLE op LONG`, which give `DOUBLE`. Right for the other 14 pairs |
| `LONG op INTEGER` gives `INTEGER` in JCC | Not a QuickBASIC rule (QuickBASIC gives `LONG`). It matches the JCC mapping below |
| `INTEGER op SINGLE` gives `SINGLE` | Right for QuickBASIC. For JCC, see open question 1 |
| `/` gives `SINGLE` for two `INTEGER` or `SINGLE` operands, otherwise `DOUBLE` | Right |
| A float rounds to nearest, ties to even, when assigned to a `LONG` and in `CLNG` | Right, for `SINGLE` and `DOUBLE` input |
| Narrowing to `LONG` stops with an "Overflow" error in QuickBASIC | Not true for a program compiled without `BC /D`, which wraps silently. The IDE and `BC /D` were not tested |

#125 does not mention `^`, `\` or `MOD`. `^` follows the `/` rule. `\` and `MOD` give `LONG` unless both operands are `INTEGER`.

### Mapping to JCC

QuickBASIC's `INTEGER` is 16-bit and JCC's is 64-bit. `LONG` is 32-bit in both. `docs/architecture/language-semantics.md` makes QuickBASIC's behaviour the reference, scaled up to JCC's types. Applying the reading above to JCC's widths gives these tables. A cell marked with an asterisk differs from QuickBASIC.

`+`, `-` and `*`:

| | I | L | S | D |
|-|---|---|---|---|
| **I** | INTEGER | INTEGER* | DOUBLE* | DOUBLE |
| **L** | INTEGER* | LONG | DOUBLE | DOUBLE |
| **S** | DOUBLE* | DOUBLE | SINGLE | DOUBLE |
| **D** | DOUBLE | DOUBLE | DOUBLE | DOUBLE |

`/` and `^`:

| | I | L | S | D |
|-|---|---|---|---|
| **I** | DOUBLE* | DOUBLE | DOUBLE* | DOUBLE |
| **L** | DOUBLE | DOUBLE | DOUBLE | DOUBLE |
| **S** | DOUBLE* | DOUBLE | SINGLE | DOUBLE |
| **D** | DOUBLE | DOUBLE | DOUBLE | DOUBLE |

`\` and `MOD`:

| | I | L | S | D |
|-|---|---|---|---|
| **I** | INTEGER | INTEGER* | INTEGER* | INTEGER* |
| **L** | INTEGER* | LONG | INTEGER* | INTEGER* |
| **S** | INTEGER* | INTEGER* | INTEGER* | INTEGER* |
| **D** | INTEGER* | INTEGER* | INTEGER* | INTEGER* |

The reason for each kind of cell:

- **Width.** `INTEGER` is JCC's wider integer type, so every integer pair that contains an `INTEGER` gives `INTEGER`.
- **Precision.** Neither float type holds every 64-bit value. Where an `INTEGER` meets a float, or `/` or `^` has an `INTEGER` operand, the table takes `DOUBLE`, the most precise type.
- **Float operands of `\` and `MOD`.** They become JCC's widest integer type, `INTEGER`, as they become `LONG` in QuickBASIC.
- **Unchanged.** Every other cell keeps QuickBASIC's type. Example: `L op S` gives `DOUBLE` in both.

### Program and output files

`qb45-numeric-types/` holds the program, its output and the run script. They are deleted once ticket 005 has used them, as the files of the last spike were. A later question about QuickBASIC's numeric types can reuse them until then.

QuickBASIC's `PRINT` showed two oddities, which matter only for a later `PRINT` format issue: `20000# + 20000#` printed `40000.00000000001`, and `3 ^ 10` with a `DOUBLE` result printed `59049.00000000003`.

## Open questions

1. **A 64-bit `INTEGER` with a float, and `/` or `^` on `INTEGER` operands.** The width mapping gives `DOUBLE` for `I op S`, `I / I`, `I / S`, `I ^ I` and `I ^ S`. #125 gives `SINGLE`, which is QuickBASIC's result for a 16-bit `INTEGER`. With the mapping, `PRINT 1 / 3` stays `DOUBLE`, as it is today. With #125, it prints as `SINGLE`, as in QuickBASIC. Ticket 005 decides.
2. **Float operands of `\` and `MOD`.** The width mapping rounds them to `INTEGER`. A literal copy of QuickBASIC would round them to `LONG`, and a float above 2^31 would then wrap. #125 does not say. Ticket 005 decides.
