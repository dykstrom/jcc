' TYPES.BAS - result types of QuickBASIC 4.5 arithmetic.
' Generated; see qb45-numeric-types.md for how to read the output.
ON ERROR GOTO Handler
a% = 20000%: b% = 20000%
PRINT "I + I P1:";
PRINT a% + b%
a% = 20000%: b& = 20000&
PRINT "I + L P1:";
PRINT a% + b&
a% = 1%: b& = 16777216&
PRINT "I + L P2:";
PRINT a% + b&
a% = 1%: b& = 2147483647&
PRINT "I + L P3:";
PRINT a% + b&
a% = 20000%: b! = 20000!
PRINT "I + S P1:";
PRINT a% + b!
a% = 1%: b! = 16777216!
PRINT "I + S P2:";
PRINT a% + b!
a% = 1%: b! = 2147483648!
PRINT "I + S P3:";
PRINT a% + b!
a% = 1%: b! = 1! / 3!
PRINT "I + S P4:";
PRINT a% + b!
a% = 20000%: b# = 20000#
PRINT "I + D P1:";
PRINT a% + b#
a% = 1%: b# = 16777216#
PRINT "I + D P2:";
PRINT a% + b#
a% = 1%: b# = 2147483647#
PRINT "I + D P3:";
PRINT a% + b#
a% = 1%: b# = 1# / 3#
PRINT "I + D P4:";
PRINT a% + b#
a& = 20000&: b% = 20000%
PRINT "L + I P1:";
PRINT a& + b%
a& = 16777216&: b% = 1%
PRINT "L + I P2:";
PRINT a& + b%
a& = 2147483647&: b% = 1%
PRINT "L + I P3:";
PRINT a& + b%
a& = 20000&: b& = 20000&
PRINT "L + L P1:";
PRINT a& + b&
a& = 16777216&: b& = 1&
PRINT "L + L P2:";
PRINT a& + b&
a& = 2147483647&: b& = 1&
PRINT "L + L P3:";
PRINT a& + b&
a& = 20000&: b! = 20000!
PRINT "L + S P1:";
PRINT a& + b!
a& = 16777216&: b! = 1!
PRINT "L + S P2:";
PRINT a& + b!
a& = 2147483647&: b! = 1!
PRINT "L + S P3:";
PRINT a& + b!
a& = 1&: b! = 1! / 3!
PRINT "L + S P4:";
PRINT a& + b!
a& = 20000&: b# = 20000#
PRINT "L + D P1:";
PRINT a& + b#
a& = 16777216&: b# = 1#
PRINT "L + D P2:";
PRINT a& + b#
a& = 2147483647&: b# = 1#
PRINT "L + D P3:";
PRINT a& + b#
a& = 1&: b# = 1# / 3#
PRINT "L + D P4:";
PRINT a& + b#
a! = 20000!: b% = 20000%
PRINT "S + I P1:";
PRINT a! + b%
a! = 16777216!: b% = 1%
PRINT "S + I P2:";
PRINT a! + b%
a! = 2147483648!: b% = 1%
PRINT "S + I P3:";
PRINT a! + b%
a! = 1! / 3!: b% = 1%
PRINT "S + I P4:";
PRINT a! + b%
a! = 20000!: b& = 20000&
PRINT "S + L P1:";
PRINT a! + b&
a! = 16777216!: b& = 1&
PRINT "S + L P2:";
PRINT a! + b&
a! = 2147483648!: b& = 1&
PRINT "S + L P3:";
PRINT a! + b&
a! = 1! / 3!: b& = 1&
PRINT "S + L P4:";
PRINT a! + b&
a! = 20000!: b! = 20000!
PRINT "S + S P1:";
PRINT a! + b!
a! = 16777216!: b! = 1!
PRINT "S + S P2:";
PRINT a! + b!
a! = 2147483648!: b! = 1!
PRINT "S + S P3:";
PRINT a! + b!
a! = 1! / 3!: b! = 1!
PRINT "S + S P4:";
PRINT a! + b!
a! = 20000!: b# = 20000#
PRINT "S + D P1:";
PRINT a! + b#
a! = 16777216!: b# = 1#
PRINT "S + D P2:";
PRINT a! + b#
a! = 2147483648!: b# = 1#
PRINT "S + D P3:";
PRINT a! + b#
a! = 1! / 3!: b# = 1#
PRINT "S + D P4:";
PRINT a! + b#
a# = 20000#: b% = 20000%
PRINT "D + I P1:";
PRINT a# + b%
a# = 16777216#: b% = 1%
PRINT "D + I P2:";
PRINT a# + b%
a# = 2147483647#: b% = 1%
PRINT "D + I P3:";
PRINT a# + b%
a# = 1# / 3#: b% = 1%
PRINT "D + I P4:";
PRINT a# + b%
a# = 20000#: b& = 20000&
PRINT "D + L P1:";
PRINT a# + b&
a# = 16777216#: b& = 1&
PRINT "D + L P2:";
PRINT a# + b&
a# = 2147483647#: b& = 1&
PRINT "D + L P3:";
PRINT a# + b&
a# = 1# / 3#: b& = 1&
PRINT "D + L P4:";
PRINT a# + b&
a# = 20000#: b! = 20000!
PRINT "D + S P1:";
PRINT a# + b!
a# = 16777216#: b! = 1!
PRINT "D + S P2:";
PRINT a# + b!
a# = 2147483647#: b! = 1!
PRINT "D + S P3:";
PRINT a# + b!
a# = 1# / 3#: b! = 1!
PRINT "D + S P4:";
PRINT a# + b!
a# = 20000#: b# = 20000#
PRINT "D + D P1:";
PRINT a# + b#
a# = 16777216#: b# = 1#
PRINT "D + D P2:";
PRINT a# + b#
a# = 2147483647#: b# = 1#
PRINT "D + D P3:";
PRINT a# + b#
a# = 1# / 3#: b# = 1#
PRINT "D + D P4:";
PRINT a# + b#
a% = 20000%: b% = -20000%
PRINT "I - I P1:";
PRINT a% - b%
a% = 20000%: b& = -20000&
PRINT "I - L P1:";
PRINT a% - b&
a% = 1%: b& = -16777216&
PRINT "I - L P2:";
PRINT a% - b&
a% = 1%: b& = -2147483647&
PRINT "I - L P3:";
PRINT a% - b&
a% = 20000%: b! = -20000!
PRINT "I - S P1:";
PRINT a% - b!
a% = 1%: b! = -16777216!
PRINT "I - S P2:";
PRINT a% - b!
a% = 1%: b! = -2147483648!
PRINT "I - S P3:";
PRINT a% - b!
a% = 1%: b! = 1! / 3!
PRINT "I - S P4:";
PRINT a% - b!
a% = 20000%: b# = -20000#
PRINT "I - D P1:";
PRINT a% - b#
a% = 1%: b# = -16777216#
PRINT "I - D P2:";
PRINT a% - b#
a% = 1%: b# = -2147483647#
PRINT "I - D P3:";
PRINT a% - b#
a% = 1%: b# = 1# / 3#
PRINT "I - D P4:";
PRINT a% - b#
a& = 20000&: b% = -20000%
PRINT "L - I P1:";
PRINT a& - b%
a& = 16777216&: b% = -1%
PRINT "L - I P2:";
PRINT a& - b%
a& = 2147483647&: b% = -1%
PRINT "L - I P3:";
PRINT a& - b%
a& = 20000&: b& = -20000&
PRINT "L - L P1:";
PRINT a& - b&
a& = 16777216&: b& = -1&
PRINT "L - L P2:";
PRINT a& - b&
a& = 2147483647&: b& = -1&
PRINT "L - L P3:";
PRINT a& - b&
a& = 20000&: b! = -20000!
PRINT "L - S P1:";
PRINT a& - b!
a& = 16777216&: b! = -1!
PRINT "L - S P2:";
PRINT a& - b!
a& = 2147483647&: b! = -1!
PRINT "L - S P3:";
PRINT a& - b!
a& = 1&: b! = 1! / 3!
PRINT "L - S P4:";
PRINT a& - b!
a& = 20000&: b# = -20000#
PRINT "L - D P1:";
PRINT a& - b#
a& = 16777216&: b# = -1#
PRINT "L - D P2:";
PRINT a& - b#
a& = 2147483647&: b# = -1#
PRINT "L - D P3:";
PRINT a& - b#
a& = 1&: b# = 1# / 3#
PRINT "L - D P4:";
PRINT a& - b#
a! = 20000!: b% = -20000%
PRINT "S - I P1:";
PRINT a! - b%
a! = 16777216!: b% = -1%
PRINT "S - I P2:";
PRINT a! - b%
a! = 2147483648!: b% = -1%
PRINT "S - I P3:";
PRINT a! - b%
a! = 1! / 3!: b% = 1%
PRINT "S - I P4:";
PRINT a! - b%
a! = 20000!: b& = -20000&
PRINT "S - L P1:";
PRINT a! - b&
a! = 16777216!: b& = -1&
PRINT "S - L P2:";
PRINT a! - b&
a! = 2147483648!: b& = -1&
PRINT "S - L P3:";
PRINT a! - b&
a! = 1! / 3!: b& = 1&
PRINT "S - L P4:";
PRINT a! - b&
a! = 20000!: b! = -20000!
PRINT "S - S P1:";
PRINT a! - b!
a! = 16777216!: b! = -1!
PRINT "S - S P2:";
PRINT a! - b!
a! = 2147483648!: b! = -1!
PRINT "S - S P3:";
PRINT a! - b!
a! = 1! / 3!: b! = 1!
PRINT "S - S P4:";
PRINT a! - b!
a! = 20000!: b# = -20000#
PRINT "S - D P1:";
PRINT a! - b#
a! = 16777216!: b# = -1#
PRINT "S - D P2:";
PRINT a! - b#
a! = 2147483648!: b# = -1#
PRINT "S - D P3:";
PRINT a! - b#
a! = 1! / 3!: b# = 1#
PRINT "S - D P4:";
PRINT a! - b#
a# = 20000#: b% = -20000%
PRINT "D - I P1:";
PRINT a# - b%
a# = 16777216#: b% = -1%
PRINT "D - I P2:";
PRINT a# - b%
a# = 2147483647#: b% = -1%
PRINT "D - I P3:";
PRINT a# - b%
a# = 1# / 3#: b% = 1%
PRINT "D - I P4:";
PRINT a# - b%
a# = 20000#: b& = -20000&
PRINT "D - L P1:";
PRINT a# - b&
a# = 16777216#: b& = -1&
PRINT "D - L P2:";
PRINT a# - b&
a# = 2147483647#: b& = -1&
PRINT "D - L P3:";
PRINT a# - b&
a# = 1# / 3#: b& = 1&
PRINT "D - L P4:";
PRINT a# - b&
a# = 20000#: b! = -20000!
PRINT "D - S P1:";
PRINT a# - b!
a# = 16777216#: b! = -1!
PRINT "D - S P2:";
PRINT a# - b!
a# = 2147483647#: b! = -1!
PRINT "D - S P3:";
PRINT a# - b!
a# = 1# / 3#: b! = 1!
PRINT "D - S P4:";
PRINT a# - b!
a# = 20000#: b# = -20000#
PRINT "D - D P1:";
PRINT a# - b#
a# = 16777216#: b# = -1#
PRINT "D - D P2:";
PRINT a# - b#
a# = 2147483647#: b# = -1#
PRINT "D - D P3:";
PRINT a# - b#
a# = 1# / 3#: b# = 1#
PRINT "D - D P4:";
PRINT a# - b#
a% = 200%: b% = 200%
PRINT "I * I P1:";
PRINT a% * b%
a% = 24929%: b% = 673%
PRINT "I * I P2:";
PRINT a% * b%
a% = 200%: b& = 200&
PRINT "I * L P1:";
PRINT a% * b&
a% = 24929%: b& = 673&
PRINT "I * L P2:";
PRINT a% * b&
a% = 2%: b& = 1073741824&
PRINT "I * L P3:";
PRINT a% * b&
a% = 200%: b! = 200!
PRINT "I * S P1:";
PRINT a% * b!
a% = 24929%: b! = 673!
PRINT "I * S P2:";
PRINT a% * b!
a% = 2%: b! = 1073741824!
PRINT "I * S P3:";
PRINT a% * b!
a% = 1%: b! = 1! / 3!
PRINT "I * S P4:";
PRINT a% * b!
a% = 200%: b# = 200#
PRINT "I * D P1:";
PRINT a% * b#
a% = 24929%: b# = 673#
PRINT "I * D P2:";
PRINT a% * b#
a% = 2%: b# = 1073741824#
PRINT "I * D P3:";
PRINT a% * b#
a% = 1%: b# = 1# / 3#
PRINT "I * D P4:";
PRINT a% * b#
a& = 200&: b% = 200%
PRINT "L * I P1:";
PRINT a& * b%
a& = 24929&: b% = 673%
PRINT "L * I P2:";
PRINT a& * b%
a& = 1073741824&: b% = 2%
PRINT "L * I P3:";
PRINT a& * b%
a& = 200&: b& = 200&
PRINT "L * L P1:";
PRINT a& * b&
a& = 24929&: b& = 673&
PRINT "L * L P2:";
PRINT a& * b&
a& = 1073741824&: b& = 2&
PRINT "L * L P3:";
PRINT a& * b&
a& = 200&: b! = 200!
PRINT "L * S P1:";
PRINT a& * b!
a& = 24929&: b! = 673!
PRINT "L * S P2:";
PRINT a& * b!
a& = 1073741824&: b! = 2!
PRINT "L * S P3:";
PRINT a& * b!
a& = 1&: b! = 1! / 3!
PRINT "L * S P4:";
PRINT a& * b!
a& = 200&: b# = 200#
PRINT "L * D P1:";
PRINT a& * b#
a& = 24929&: b# = 673#
PRINT "L * D P2:";
PRINT a& * b#
a& = 1073741824&: b# = 2#
PRINT "L * D P3:";
PRINT a& * b#
a& = 1&: b# = 1# / 3#
PRINT "L * D P4:";
PRINT a& * b#
a! = 200!: b% = 200%
PRINT "S * I P1:";
PRINT a! * b%
a! = 24929!: b% = 673%
PRINT "S * I P2:";
PRINT a! * b%
a! = 1073741824!: b% = 2%
PRINT "S * I P3:";
PRINT a! * b%
a! = 1! / 3!: b% = 1%
PRINT "S * I P4:";
PRINT a! * b%
a! = 200!: b& = 200&
PRINT "S * L P1:";
PRINT a! * b&
a! = 24929!: b& = 673&
PRINT "S * L P2:";
PRINT a! * b&
a! = 1073741824!: b& = 2&
PRINT "S * L P3:";
PRINT a! * b&
a! = 1! / 3!: b& = 1&
PRINT "S * L P4:";
PRINT a! * b&
a! = 200!: b! = 200!
PRINT "S * S P1:";
PRINT a! * b!
a! = 24929!: b! = 673!
PRINT "S * S P2:";
PRINT a! * b!
a! = 1073741824!: b! = 2!
PRINT "S * S P3:";
PRINT a! * b!
a! = 1! / 3!: b! = 1!
PRINT "S * S P4:";
PRINT a! * b!
a! = 200!: b# = 200#
PRINT "S * D P1:";
PRINT a! * b#
a! = 24929!: b# = 673#
PRINT "S * D P2:";
PRINT a! * b#
a! = 1073741824!: b# = 2#
PRINT "S * D P3:";
PRINT a! * b#
a! = 1! / 3!: b# = 1#
PRINT "S * D P4:";
PRINT a! * b#
a# = 200#: b% = 200%
PRINT "D * I P1:";
PRINT a# * b%
a# = 24929#: b% = 673%
PRINT "D * I P2:";
PRINT a# * b%
a# = 1073741824#: b% = 2%
PRINT "D * I P3:";
PRINT a# * b%
a# = 1# / 3#: b% = 1%
PRINT "D * I P4:";
PRINT a# * b%
a# = 200#: b& = 200&
PRINT "D * L P1:";
PRINT a# * b&
a# = 24929#: b& = 673&
PRINT "D * L P2:";
PRINT a# * b&
a# = 1073741824#: b& = 2&
PRINT "D * L P3:";
PRINT a# * b&
a# = 1# / 3#: b& = 1&
PRINT "D * L P4:";
PRINT a# * b&
a# = 200#: b! = 200!
PRINT "D * S P1:";
PRINT a# * b!
a# = 24929#: b! = 673!
PRINT "D * S P2:";
PRINT a# * b!
a# = 1073741824#: b! = 2!
PRINT "D * S P3:";
PRINT a# * b!
a# = 1# / 3#: b! = 1!
PRINT "D * S P4:";
PRINT a# * b!
a# = 200#: b# = 200#
PRINT "D * D P1:";
PRINT a# * b#
a# = 24929#: b# = 673#
PRINT "D * D P2:";
PRINT a# * b#
a# = 1073741824#: b# = 2#
PRINT "D * D P3:";
PRINT a# * b#
a# = 1# / 3#: b# = 1#
PRINT "D * D P4:";
PRINT a# * b#
a% = 1%: b% = 3%
PRINT "I / I D1:";
PRINT a% / b%
a% = 1%: b& = 3&
PRINT "I / L D1:";
PRINT a% / b&
a% = 1%: b! = 3!
PRINT "I / S D1:";
PRINT a% / b!
a% = 1%: b# = 3#
PRINT "I / D D1:";
PRINT a% / b#
a& = 1&: b% = 3%
PRINT "L / I D1:";
PRINT a& / b%
a& = 1&: b& = 3&
PRINT "L / L D1:";
PRINT a& / b&
a& = 1&: b! = 3!
PRINT "L / S D1:";
PRINT a& / b!
a& = 1&: b# = 3#
PRINT "L / D D1:";
PRINT a& / b#
a! = 1!: b% = 3%
PRINT "S / I D1:";
PRINT a! / b%
a! = 1!: b& = 3&
PRINT "S / L D1:";
PRINT a! / b&
a! = 1!: b! = 3!
PRINT "S / S D1:";
PRINT a! / b!
a! = 1!: b# = 3#
PRINT "S / D D1:";
PRINT a! / b#
a# = 1#: b% = 3%
PRINT "D / I D1:";
PRINT a# / b%
a# = 1#: b& = 3&
PRINT "D / L D1:";
PRINT a# / b&
a# = 1#: b! = 3!
PRINT "D / S D1:";
PRINT a# / b!
a# = 1#: b# = 3#
PRINT "D / D D1:";
PRINT a# / b#
a% = 7%: b% = 2%
PRINT "I \ I Q1:";
PRINT a% \ b%
a% = 7%: b% = 2%
PRINT "I \ I C1:";
PRINT (a% \ b%) + 32767
a% = 7%: b% = 2%
PRINT "I \ I C2:";
PRINT (a% \ b%) + 2147483647&
a% = 7%: b& = 2&
PRINT "I \ L Q1:";
PRINT a% \ b&
a% = 7%: b& = 2&
PRINT "I \ L C1:";
PRINT (a% \ b&) + 32767
a% = 7%: b& = 2&
PRINT "I \ L C2:";
PRINT (a% \ b&) + 2147483647&
a% = 7%: b& = 70001&
PRINT "I \ L Q3:";
PRINT a% \ b&
a% = 7%: b! = 2!
PRINT "I \ S Q1:";
PRINT a% \ b!
a% = 7%: b! = 2!
PRINT "I \ S C1:";
PRINT (a% \ b!) + 32767
a% = 7%: b! = 2!
PRINT "I \ S C2:";
PRINT (a% \ b!) + 2147483647&
a% = 7%: b! = 70001!
PRINT "I \ S Q3:";
PRINT a% \ b!
a% = 7%: b! = 2.5!
PRINT "I \ S R3:";
PRINT a% \ b!
a% = 7%: b! = 3.5!
PRINT "I \ S R4:";
PRINT a% \ b!
a% = 7%: b# = 2#
PRINT "I \ D Q1:";
PRINT a% \ b#
a% = 7%: b# = 2#
PRINT "I \ D C1:";
PRINT (a% \ b#) + 32767
a% = 7%: b# = 2#
PRINT "I \ D C2:";
PRINT (a% \ b#) + 2147483647&
a% = 7%: b# = 70001#
PRINT "I \ D Q3:";
PRINT a% \ b#
a% = 7%: b# = 2.5#
PRINT "I \ D R3:";
PRINT a% \ b#
a% = 7%: b# = 3.5#
PRINT "I \ D R4:";
PRINT a% \ b#
a& = 7&: b% = 2%
PRINT "L \ I Q1:";
PRINT a& \ b%
a& = 7&: b% = 2%
PRINT "L \ I C1:";
PRINT (a& \ b%) + 32767
a& = 7&: b% = 2%
PRINT "L \ I C2:";
PRINT (a& \ b%) + 2147483647&
a& = 70001&: b% = 2%
PRINT "L \ I Q2:";
PRINT a& \ b%
a& = 7&: b& = 2&
PRINT "L \ L Q1:";
PRINT a& \ b&
a& = 7&: b& = 2&
PRINT "L \ L C1:";
PRINT (a& \ b&) + 32767
a& = 7&: b& = 2&
PRINT "L \ L C2:";
PRINT (a& \ b&) + 2147483647&
a& = 70001&: b& = 2&
PRINT "L \ L Q2:";
PRINT a& \ b&
a& = 7&: b& = 70001&
PRINT "L \ L Q3:";
PRINT a& \ b&
a& = 7&: b! = 2!
PRINT "L \ S Q1:";
PRINT a& \ b!
a& = 7&: b! = 2!
PRINT "L \ S C1:";
PRINT (a& \ b!) + 32767
a& = 7&: b! = 2!
PRINT "L \ S C2:";
PRINT (a& \ b!) + 2147483647&
a& = 70001&: b! = 2!
PRINT "L \ S Q2:";
PRINT a& \ b!
a& = 7&: b! = 70001!
PRINT "L \ S Q3:";
PRINT a& \ b!
a& = 7&: b! = 2.5!
PRINT "L \ S R3:";
PRINT a& \ b!
a& = 7&: b! = 3.5!
PRINT "L \ S R4:";
PRINT a& \ b!
a& = 7&: b# = 2#
PRINT "L \ D Q1:";
PRINT a& \ b#
a& = 7&: b# = 2#
PRINT "L \ D C1:";
PRINT (a& \ b#) + 32767
a& = 7&: b# = 2#
PRINT "L \ D C2:";
PRINT (a& \ b#) + 2147483647&
a& = 70001&: b# = 2#
PRINT "L \ D Q2:";
PRINT a& \ b#
a& = 7&: b# = 70001#
PRINT "L \ D Q3:";
PRINT a& \ b#
a& = 7&: b# = 2.5#
PRINT "L \ D R3:";
PRINT a& \ b#
a& = 7&: b# = 3.5#
PRINT "L \ D R4:";
PRINT a& \ b#
a! = 7!: b% = 2%
PRINT "S \ I Q1:";
PRINT a! \ b%
a! = 7!: b% = 2%
PRINT "S \ I C1:";
PRINT (a! \ b%) + 32767
a! = 7!: b% = 2%
PRINT "S \ I C2:";
PRINT (a! \ b%) + 2147483647&
a! = 70001!: b% = 2%
PRINT "S \ I Q2:";
PRINT a! \ b%
a! = 2.5!: b% = 1%
PRINT "S \ I R1:";
PRINT a! \ b%
a! = 3.5!: b% = 1%
PRINT "S \ I R2:";
PRINT a! \ b%
a! = 7!: b& = 2&
PRINT "S \ L Q1:";
PRINT a! \ b&
a! = 7!: b& = 2&
PRINT "S \ L C1:";
PRINT (a! \ b&) + 32767
a! = 7!: b& = 2&
PRINT "S \ L C2:";
PRINT (a! \ b&) + 2147483647&
a! = 70001!: b& = 2&
PRINT "S \ L Q2:";
PRINT a! \ b&
a! = 7!: b& = 70001&
PRINT "S \ L Q3:";
PRINT a! \ b&
a! = 2.5!: b& = 1&
PRINT "S \ L R1:";
PRINT a! \ b&
a! = 3.5!: b& = 1&
PRINT "S \ L R2:";
PRINT a! \ b&
a! = 7!: b! = 2!
PRINT "S \ S Q1:";
PRINT a! \ b!
a! = 7!: b! = 2!
PRINT "S \ S C1:";
PRINT (a! \ b!) + 32767
a! = 7!: b! = 2!
PRINT "S \ S C2:";
PRINT (a! \ b!) + 2147483647&
a! = 70001!: b! = 2!
PRINT "S \ S Q2:";
PRINT a! \ b!
a! = 7!: b! = 70001!
PRINT "S \ S Q3:";
PRINT a! \ b!
a! = 2.5!: b! = 1!
PRINT "S \ S R1:";
PRINT a! \ b!
a! = 3.5!: b! = 1!
PRINT "S \ S R2:";
PRINT a! \ b!
a! = 7!: b! = 2.5!
PRINT "S \ S R3:";
PRINT a! \ b!
a! = 7!: b! = 3.5!
PRINT "S \ S R4:";
PRINT a! \ b!
a! = 7!: b# = 2#
PRINT "S \ D Q1:";
PRINT a! \ b#
a! = 7!: b# = 2#
PRINT "S \ D C1:";
PRINT (a! \ b#) + 32767
a! = 7!: b# = 2#
PRINT "S \ D C2:";
PRINT (a! \ b#) + 2147483647&
a! = 70001!: b# = 2#
PRINT "S \ D Q2:";
PRINT a! \ b#
a! = 7!: b# = 70001#
PRINT "S \ D Q3:";
PRINT a! \ b#
a! = 2.5!: b# = 1#
PRINT "S \ D R1:";
PRINT a! \ b#
a! = 3.5!: b# = 1#
PRINT "S \ D R2:";
PRINT a! \ b#
a! = 7!: b# = 2.5#
PRINT "S \ D R3:";
PRINT a! \ b#
a! = 7!: b# = 3.5#
PRINT "S \ D R4:";
PRINT a! \ b#
a# = 7#: b% = 2%
PRINT "D \ I Q1:";
PRINT a# \ b%
a# = 7#: b% = 2%
PRINT "D \ I C1:";
PRINT (a# \ b%) + 32767
a# = 7#: b% = 2%
PRINT "D \ I C2:";
PRINT (a# \ b%) + 2147483647&
a# = 70001#: b% = 2%
PRINT "D \ I Q2:";
PRINT a# \ b%
a# = 2.5#: b% = 1%
PRINT "D \ I R1:";
PRINT a# \ b%
a# = 3.5#: b% = 1%
PRINT "D \ I R2:";
PRINT a# \ b%
a# = 7#: b& = 2&
PRINT "D \ L Q1:";
PRINT a# \ b&
a# = 7#: b& = 2&
PRINT "D \ L C1:";
PRINT (a# \ b&) + 32767
a# = 7#: b& = 2&
PRINT "D \ L C2:";
PRINT (a# \ b&) + 2147483647&
a# = 70001#: b& = 2&
PRINT "D \ L Q2:";
PRINT a# \ b&
a# = 7#: b& = 70001&
PRINT "D \ L Q3:";
PRINT a# \ b&
a# = 2.5#: b& = 1&
PRINT "D \ L R1:";
PRINT a# \ b&
a# = 3.5#: b& = 1&
PRINT "D \ L R2:";
PRINT a# \ b&
a# = 7#: b! = 2!
PRINT "D \ S Q1:";
PRINT a# \ b!
a# = 7#: b! = 2!
PRINT "D \ S C1:";
PRINT (a# \ b!) + 32767
a# = 7#: b! = 2!
PRINT "D \ S C2:";
PRINT (a# \ b!) + 2147483647&
a# = 70001#: b! = 2!
PRINT "D \ S Q2:";
PRINT a# \ b!
a# = 7#: b! = 70001!
PRINT "D \ S Q3:";
PRINT a# \ b!
a# = 2.5#: b! = 1!
PRINT "D \ S R1:";
PRINT a# \ b!
a# = 3.5#: b! = 1!
PRINT "D \ S R2:";
PRINT a# \ b!
a# = 7#: b! = 2.5!
PRINT "D \ S R3:";
PRINT a# \ b!
a# = 7#: b! = 3.5!
PRINT "D \ S R4:";
PRINT a# \ b!
a# = 7#: b# = 2#
PRINT "D \ D Q1:";
PRINT a# \ b#
a# = 7#: b# = 2#
PRINT "D \ D C1:";
PRINT (a# \ b#) + 32767
a# = 7#: b# = 2#
PRINT "D \ D C2:";
PRINT (a# \ b#) + 2147483647&
a# = 70001#: b# = 2#
PRINT "D \ D Q2:";
PRINT a# \ b#
a# = 7#: b# = 70001#
PRINT "D \ D Q3:";
PRINT a# \ b#
a# = 2.5#: b# = 1#
PRINT "D \ D R1:";
PRINT a# \ b#
a# = 3.5#: b# = 1#
PRINT "D \ D R2:";
PRINT a# \ b#
a# = 7#: b# = 2.5#
PRINT "D \ D R3:";
PRINT a# \ b#
a# = 7#: b# = 3.5#
PRINT "D \ D R4:";
PRINT a# \ b#
a% = 7%: b% = 2%
PRINT "I MOD I Q1:";
PRINT a% MOD b%
a% = 7%: b% = 2%
PRINT "I MOD I C1:";
PRINT (a% MOD b%) + 32767
a% = 7%: b% = 2%
PRINT "I MOD I C2:";
PRINT (a% MOD b%) + 2147483647&
a% = 7%: b& = 2&
PRINT "I MOD L Q1:";
PRINT a% MOD b&
a% = 7%: b& = 2&
PRINT "I MOD L C1:";
PRINT (a% MOD b&) + 32767
a% = 7%: b& = 2&
PRINT "I MOD L C2:";
PRINT (a% MOD b&) + 2147483647&
a% = 7%: b& = 70001&
PRINT "I MOD L Q3:";
PRINT a% MOD b&
a% = 7%: b! = 2!
PRINT "I MOD S Q1:";
PRINT a% MOD b!
a% = 7%: b! = 2!
PRINT "I MOD S C1:";
PRINT (a% MOD b!) + 32767
a% = 7%: b! = 2!
PRINT "I MOD S C2:";
PRINT (a% MOD b!) + 2147483647&
a% = 7%: b! = 70001!
PRINT "I MOD S Q3:";
PRINT a% MOD b!
a% = 7%: b! = 2.5!
PRINT "I MOD S R3:";
PRINT a% MOD b!
a% = 7%: b! = 3.5!
PRINT "I MOD S R4:";
PRINT a% MOD b!
a% = 7%: b# = 2#
PRINT "I MOD D Q1:";
PRINT a% MOD b#
a% = 7%: b# = 2#
PRINT "I MOD D C1:";
PRINT (a% MOD b#) + 32767
a% = 7%: b# = 2#
PRINT "I MOD D C2:";
PRINT (a% MOD b#) + 2147483647&
a% = 7%: b# = 70001#
PRINT "I MOD D Q3:";
PRINT a% MOD b#
a% = 7%: b# = 2.5#
PRINT "I MOD D R3:";
PRINT a% MOD b#
a% = 7%: b# = 3.5#
PRINT "I MOD D R4:";
PRINT a% MOD b#
a& = 7&: b% = 2%
PRINT "L MOD I Q1:";
PRINT a& MOD b%
a& = 7&: b% = 2%
PRINT "L MOD I C1:";
PRINT (a& MOD b%) + 32767
a& = 7&: b% = 2%
PRINT "L MOD I C2:";
PRINT (a& MOD b%) + 2147483647&
a& = 70001&: b% = 2%
PRINT "L MOD I Q2:";
PRINT a& MOD b%
a& = 7&: b& = 2&
PRINT "L MOD L Q1:";
PRINT a& MOD b&
a& = 7&: b& = 2&
PRINT "L MOD L C1:";
PRINT (a& MOD b&) + 32767
a& = 7&: b& = 2&
PRINT "L MOD L C2:";
PRINT (a& MOD b&) + 2147483647&
a& = 70001&: b& = 2&
PRINT "L MOD L Q2:";
PRINT a& MOD b&
a& = 7&: b& = 70001&
PRINT "L MOD L Q3:";
PRINT a& MOD b&
a& = 7&: b! = 2!
PRINT "L MOD S Q1:";
PRINT a& MOD b!
a& = 7&: b! = 2!
PRINT "L MOD S C1:";
PRINT (a& MOD b!) + 32767
a& = 7&: b! = 2!
PRINT "L MOD S C2:";
PRINT (a& MOD b!) + 2147483647&
a& = 70001&: b! = 2!
PRINT "L MOD S Q2:";
PRINT a& MOD b!
a& = 7&: b! = 70001!
PRINT "L MOD S Q3:";
PRINT a& MOD b!
a& = 7&: b! = 2.5!
PRINT "L MOD S R3:";
PRINT a& MOD b!
a& = 7&: b! = 3.5!
PRINT "L MOD S R4:";
PRINT a& MOD b!
a& = 7&: b# = 2#
PRINT "L MOD D Q1:";
PRINT a& MOD b#
a& = 7&: b# = 2#
PRINT "L MOD D C1:";
PRINT (a& MOD b#) + 32767
a& = 7&: b# = 2#
PRINT "L MOD D C2:";
PRINT (a& MOD b#) + 2147483647&
a& = 70001&: b# = 2#
PRINT "L MOD D Q2:";
PRINT a& MOD b#
a& = 7&: b# = 70001#
PRINT "L MOD D Q3:";
PRINT a& MOD b#
a& = 7&: b# = 2.5#
PRINT "L MOD D R3:";
PRINT a& MOD b#
a& = 7&: b# = 3.5#
PRINT "L MOD D R4:";
PRINT a& MOD b#
a! = 7!: b% = 2%
PRINT "S MOD I Q1:";
PRINT a! MOD b%
a! = 7!: b% = 2%
PRINT "S MOD I C1:";
PRINT (a! MOD b%) + 32767
a! = 7!: b% = 2%
PRINT "S MOD I C2:";
PRINT (a! MOD b%) + 2147483647&
a! = 70001!: b% = 2%
PRINT "S MOD I Q2:";
PRINT a! MOD b%
a! = 2.5!: b% = 1%
PRINT "S MOD I R1:";
PRINT a! MOD b%
a! = 3.5!: b% = 1%
PRINT "S MOD I R2:";
PRINT a! MOD b%
a! = 7!: b& = 2&
PRINT "S MOD L Q1:";
PRINT a! MOD b&
a! = 7!: b& = 2&
PRINT "S MOD L C1:";
PRINT (a! MOD b&) + 32767
a! = 7!: b& = 2&
PRINT "S MOD L C2:";
PRINT (a! MOD b&) + 2147483647&
a! = 70001!: b& = 2&
PRINT "S MOD L Q2:";
PRINT a! MOD b&
a! = 7!: b& = 70001&
PRINT "S MOD L Q3:";
PRINT a! MOD b&
a! = 2.5!: b& = 1&
PRINT "S MOD L R1:";
PRINT a! MOD b&
a! = 3.5!: b& = 1&
PRINT "S MOD L R2:";
PRINT a! MOD b&
a! = 7!: b! = 2!
PRINT "S MOD S Q1:";
PRINT a! MOD b!
a! = 7!: b! = 2!
PRINT "S MOD S C1:";
PRINT (a! MOD b!) + 32767
a! = 7!: b! = 2!
PRINT "S MOD S C2:";
PRINT (a! MOD b!) + 2147483647&
a! = 70001!: b! = 2!
PRINT "S MOD S Q2:";
PRINT a! MOD b!
a! = 7!: b! = 70001!
PRINT "S MOD S Q3:";
PRINT a! MOD b!
a! = 2.5!: b! = 1!
PRINT "S MOD S R1:";
PRINT a! MOD b!
a! = 3.5!: b! = 1!
PRINT "S MOD S R2:";
PRINT a! MOD b!
a! = 7!: b! = 2.5!
PRINT "S MOD S R3:";
PRINT a! MOD b!
a! = 7!: b! = 3.5!
PRINT "S MOD S R4:";
PRINT a! MOD b!
a! = 7!: b# = 2#
PRINT "S MOD D Q1:";
PRINT a! MOD b#
a! = 7!: b# = 2#
PRINT "S MOD D C1:";
PRINT (a! MOD b#) + 32767
a! = 7!: b# = 2#
PRINT "S MOD D C2:";
PRINT (a! MOD b#) + 2147483647&
a! = 70001!: b# = 2#
PRINT "S MOD D Q2:";
PRINT a! MOD b#
a! = 7!: b# = 70001#
PRINT "S MOD D Q3:";
PRINT a! MOD b#
a! = 2.5!: b# = 1#
PRINT "S MOD D R1:";
PRINT a! MOD b#
a! = 3.5!: b# = 1#
PRINT "S MOD D R2:";
PRINT a! MOD b#
a! = 7!: b# = 2.5#
PRINT "S MOD D R3:";
PRINT a! MOD b#
a! = 7!: b# = 3.5#
PRINT "S MOD D R4:";
PRINT a! MOD b#
a# = 7#: b% = 2%
PRINT "D MOD I Q1:";
PRINT a# MOD b%
a# = 7#: b% = 2%
PRINT "D MOD I C1:";
PRINT (a# MOD b%) + 32767
a# = 7#: b% = 2%
PRINT "D MOD I C2:";
PRINT (a# MOD b%) + 2147483647&
a# = 70001#: b% = 2%
PRINT "D MOD I Q2:";
PRINT a# MOD b%
a# = 2.5#: b% = 1%
PRINT "D MOD I R1:";
PRINT a# MOD b%
a# = 3.5#: b% = 1%
PRINT "D MOD I R2:";
PRINT a# MOD b%
a# = 7#: b& = 2&
PRINT "D MOD L Q1:";
PRINT a# MOD b&
a# = 7#: b& = 2&
PRINT "D MOD L C1:";
PRINT (a# MOD b&) + 32767
a# = 7#: b& = 2&
PRINT "D MOD L C2:";
PRINT (a# MOD b&) + 2147483647&
a# = 70001#: b& = 2&
PRINT "D MOD L Q2:";
PRINT a# MOD b&
a# = 7#: b& = 70001&
PRINT "D MOD L Q3:";
PRINT a# MOD b&
a# = 2.5#: b& = 1&
PRINT "D MOD L R1:";
PRINT a# MOD b&
a# = 3.5#: b& = 1&
PRINT "D MOD L R2:";
PRINT a# MOD b&
a# = 7#: b! = 2!
PRINT "D MOD S Q1:";
PRINT a# MOD b!
a# = 7#: b! = 2!
PRINT "D MOD S C1:";
PRINT (a# MOD b!) + 32767
a# = 7#: b! = 2!
PRINT "D MOD S C2:";
PRINT (a# MOD b!) + 2147483647&
a# = 70001#: b! = 2!
PRINT "D MOD S Q2:";
PRINT a# MOD b!
a# = 7#: b! = 70001!
PRINT "D MOD S Q3:";
PRINT a# MOD b!
a# = 2.5#: b! = 1!
PRINT "D MOD S R1:";
PRINT a# MOD b!
a# = 3.5#: b! = 1!
PRINT "D MOD S R2:";
PRINT a# MOD b!
a# = 7#: b! = 2.5!
PRINT "D MOD S R3:";
PRINT a# MOD b!
a# = 7#: b! = 3.5!
PRINT "D MOD S R4:";
PRINT a# MOD b!
a# = 7#: b# = 2#
PRINT "D MOD D Q1:";
PRINT a# MOD b#
a# = 7#: b# = 2#
PRINT "D MOD D C1:";
PRINT (a# MOD b#) + 32767
a# = 7#: b# = 2#
PRINT "D MOD D C2:";
PRINT (a# MOD b#) + 2147483647&
a# = 70001#: b# = 2#
PRINT "D MOD D Q2:";
PRINT a# MOD b#
a# = 7#: b# = 70001#
PRINT "D MOD D Q3:";
PRINT a# MOD b#
a# = 2.5#: b# = 1#
PRINT "D MOD D R1:";
PRINT a# MOD b#
a# = 3.5#: b# = 1#
PRINT "D MOD D R2:";
PRINT a# MOD b#
a# = 7#: b# = 2.5#
PRINT "D MOD D R3:";
PRINT a# MOD b#
a# = 7#: b# = 3.5#
PRINT "D MOD D R4:";
PRINT a# MOD b#
a% = 3%: b% = 10%
PRINT "I ^ I E1:";
PRINT a% ^ b%
a% = 3%: b% = 21%
PRINT "I ^ I E2:";
PRINT a% ^ b%
a% = 3%: b& = 10&
PRINT "I ^ L E1:";
PRINT a% ^ b&
a% = 3%: b& = 21&
PRINT "I ^ L E2:";
PRINT a% ^ b&
a% = 3%: b! = 10!
PRINT "I ^ S E1:";
PRINT a% ^ b!
a% = 3%: b! = 21!
PRINT "I ^ S E2:";
PRINT a% ^ b!
a% = 2%: b! = .5!
PRINT "I ^ S E3:";
PRINT a% ^ b!
a% = 3%: b# = 10#
PRINT "I ^ D E1:";
PRINT a% ^ b#
a% = 3%: b# = 21#
PRINT "I ^ D E2:";
PRINT a% ^ b#
a% = 2%: b# = .5#
PRINT "I ^ D E3:";
PRINT a% ^ b#
a& = 3&: b% = 10%
PRINT "L ^ I E1:";
PRINT a& ^ b%
a& = 3&: b% = 21%
PRINT "L ^ I E2:";
PRINT a& ^ b%
a& = 3&: b& = 10&
PRINT "L ^ L E1:";
PRINT a& ^ b&
a& = 3&: b& = 21&
PRINT "L ^ L E2:";
PRINT a& ^ b&
a& = 3&: b! = 10!
PRINT "L ^ S E1:";
PRINT a& ^ b!
a& = 3&: b! = 21!
PRINT "L ^ S E2:";
PRINT a& ^ b!
a& = 2&: b! = .5!
PRINT "L ^ S E3:";
PRINT a& ^ b!
a& = 3&: b# = 10#
PRINT "L ^ D E1:";
PRINT a& ^ b#
a& = 3&: b# = 21#
PRINT "L ^ D E2:";
PRINT a& ^ b#
a& = 2&: b# = .5#
PRINT "L ^ D E3:";
PRINT a& ^ b#
a! = 3!: b% = 10%
PRINT "S ^ I E1:";
PRINT a! ^ b%
a! = 3!: b% = 21%
PRINT "S ^ I E2:";
PRINT a! ^ b%
a! = 3!: b& = 10&
PRINT "S ^ L E1:";
PRINT a! ^ b&
a! = 3!: b& = 21&
PRINT "S ^ L E2:";
PRINT a! ^ b&
a! = 3!: b! = 10!
PRINT "S ^ S E1:";
PRINT a! ^ b!
a! = 3!: b! = 21!
PRINT "S ^ S E2:";
PRINT a! ^ b!
a! = 2!: b! = .5!
PRINT "S ^ S E3:";
PRINT a! ^ b!
a! = 3!: b# = 10#
PRINT "S ^ D E1:";
PRINT a! ^ b#
a! = 3!: b# = 21#
PRINT "S ^ D E2:";
PRINT a! ^ b#
a! = 2!: b# = .5#
PRINT "S ^ D E3:";
PRINT a! ^ b#
a# = 3#: b% = 10%
PRINT "D ^ I E1:";
PRINT a# ^ b%
a# = 3#: b% = 21%
PRINT "D ^ I E2:";
PRINT a# ^ b%
a# = 3#: b& = 10&
PRINT "D ^ L E1:";
PRINT a# ^ b&
a# = 3#: b& = 21&
PRINT "D ^ L E2:";
PRINT a# ^ b&
a# = 3#: b! = 10!
PRINT "D ^ S E1:";
PRINT a# ^ b!
a# = 3#: b! = 21!
PRINT "D ^ S E2:";
PRINT a# ^ b!
a# = 2#: b! = .5!
PRINT "D ^ S E3:";
PRINT a# ^ b!
a# = 3#: b# = 10#
PRINT "D ^ D E1:";
PRINT a# ^ b#
a# = 3#: b# = 21#
PRINT "D ^ D E2:";
PRINT a# ^ b#
a# = 2#: b# = .5#
PRINT "D ^ D E3:";
PRINT a# ^ b#
PRINT "ROUNDING"
v! = .5!
r& = v!
PRINT "S .5!:"; r&; CLNG(v!); CINT(v!)
v! = 1.5!
r& = v!
PRINT "S 1.5!:"; r&; CLNG(v!); CINT(v!)
v! = 2.5!
r& = v!
PRINT "S 2.5!:"; r&; CLNG(v!); CINT(v!)
v! = -.5!
r& = v!
PRINT "S -.5!:"; r&; CLNG(v!); CINT(v!)
v! = -1.5!
r& = v!
PRINT "S -1.5!:"; r&; CLNG(v!); CINT(v!)
v! = -2.5!
r& = v!
PRINT "S -2.5!:"; r&; CLNG(v!); CINT(v!)
v# = .5#
r& = v#
PRINT "D .5#:"; r&; CLNG(v#); CINT(v#)
v# = 1.5#
r& = v#
PRINT "D 1.5#:"; r&; CLNG(v#); CINT(v#)
v# = 2.5#
r& = v#
PRINT "D 2.5#:"; r&; CLNG(v#); CINT(v#)
v# = -.5#
r& = v#
PRINT "D -.5#:"; r&; CLNG(v#); CINT(v#)
v# = -1.5#
r& = v#
PRINT "D -1.5#:"; r&; CLNG(v#); CINT(v#)
v# = -2.5#
r& = v#
PRINT "D -2.5#:"; r&; CLNG(v#); CINT(v#)
PRINT "END"
END

Handler:
IF ERR = 6 THEN PRINT "Overflow" ELSE PRINT "Error"; ERR
RESUME NEXT
