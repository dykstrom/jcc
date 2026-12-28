' -*- basic-qb45 -*-
' Print a price list with fixed-length strings
'
' A STRING * n always has n characters. A shorter value is padded with spaces,
' and a longer value is truncated, so the columns line up

CONST LAST = 3

DIM items(LAST) AS STRING * 10
DIM prices%(LAST) AS INTEGER
DIM header AS STRING * 10
DIM amount AS STRING * 8
DIM row AS STRING * 24
DIM i%, j% AS INTEGER

items(0) = "Tea" : prices%(0) = 45
items(1) = "Strawberry jam" : prices%(1) = 38
items(2) = "Bread" : prices%(2) = 9
items(3) = "Coffee beans" : prices%(3) = 1120

' Sort the items by name
FOR i% = 0 TO LAST - 1
    FOR j% = i% + 1 TO LAST
        IF items(j%) < items(i%) THEN
            SWAP items(i%), items(j%)
            SWAP prices%(i%), prices%(j%)
        END IF
    NEXT j%
NEXT i%

' LSET moves a value to the left side of a string, and RSET to the right side
LSET header = "Item"
RSET amount = "Price"
PRINT "|"; header; "|"; amount; "|"
FOR i% = 0 TO LAST
    RSET amount = ltrim$(str$(prices%(i%)))
    PRINT "|"; items(i%); "|"; amount; "|"
NEXT i%
PRINT

' MID$ replaces characters in a string and leaves the rest unchanged
FOR i% = 0 TO LAST
    row = string$(24, ".")
    MID$(row, 1) = rtrim$(items(i%)) + " "
    price$ = str$(prices%(i%))
    MID$(row, len(row) - len(price$) + 1) = price$
    PRINT row
NEXT i%
