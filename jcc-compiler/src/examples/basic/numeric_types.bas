' Show the differences between the four numeric types:
'
' INTEGER  %  64-bit integer
' LONG     &  32-bit integer
' SINGLE   !  32-bit float
' DOUBLE   #  64-bit float
'
' A name without a suffix is SINGLE, the default type

' The largest LONG wraps around when it grows
big% = 9223372036854775807
long& = 2147483647
PRINT "Largest INTEGER: "; big%
PRINT "Largest LONG:    "; long&
long& = long& + 1
PRINT "LONG plus one:   "; long&
PRINT

' An integer variable rounds a float to the nearest integer, and a tie to the even one
i% = 2.5
long& = 3.5
PRINT "2.5 stored in an INTEGER: "; i%
PRINT "3.5 stored in a LONG:     "; long&
PRINT

' SINGLE holds about 7 significant digits, DOUBLE about 16
s! = 16777217
d# = 16777217
PRINT "16777217 stored in a SINGLE: "; s!
PRINT "16777217 stored in a DOUBLE: "; d#
PRINT

' Small rounding errors add up faster in a SINGLE
s! = 0
d# = 0
FOR n% = 1 TO 1000
    s! = s! + 0.1
    d# = d# + 0.1#
NEXT
PRINT "0.1 added 1000 times in a SINGLE: "; s!
PRINT "0.1 added 1000 times in a DOUBLE: "; d#
