#!/bin/sh
# Compiles and runs TYPES.BAS with QuickBASIC 4.5 in DOSBox-X, and writes the
# program's output to the given file.
# Usage: QB45_DIR=/path/to/QB45 run.sh <output-file>
set -eu

if [ -z "${QB45_DIR:-}" ]; then
    echo "run.sh: set QB45_DIR to the folder that holds BC.EXE and LINK.EXE" >&2
    exit 1
fi
if [ $# -ne 1 ]; then
    echo "usage: QB45_DIR=/path/to/QB45 run.sh <output-file>" >&2
    exit 1
fi

here=$(cd "$(dirname "$0")" && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cp "$here/TYPES.BAS" "$work/"

# /X allows RESUME NEXT, /O links without the BRUN45 runtime.
dosbox-x -defaultconf -fastlaunch -nolog -set "cpu cycles=max" \
    -c "mount c $QB45_DIR" -c "mount d $work" -c "c:" \
    -c "BC /X /O D:\\TYPES.BAS,D:\\TYPES.OBJ;" \
    -c "LINK /NOE D:\\TYPES.OBJ,D:\\TYPES.EXE,NUL,C:\\BCOM45.LIB;" \
    -c "D:\\TYPES.EXE > D:\\OUT.TXT" \
    -c "exit" > /dev/null 2>&1

if [ ! -s "$work/OUT.TXT" ]; then
    echo "run.sh: TYPES.EXE produced no output" >&2
    exit 1
fi
cp "$work/OUT.TXT" "$1"
