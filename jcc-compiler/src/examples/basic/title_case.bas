' -*- basic-qb45 -*-
' Input a string and convert it to Title Case

LINE INPUT "Enter string: "; source$

' Remove any leading or trailing spaces
source$ = ltrim$(rtrim$(source$))

' Convert the first letter of each word to upper case, and all other letters to lower case
result$ = lcase$(source$)
previous$ = " "
FOR i% = 1 TO len(result$)
    letter$ = mid$(result$, i%, 1)
    IF previous$ = " " THEN MID$(result$, i%, 1) = ucase$(letter$)
    previous$ = letter$
NEXT i%

PRINT "Source: "; source$
PRINT "Result: "; result$
