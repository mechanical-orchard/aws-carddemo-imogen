#!/usr/bin/env bash
# Compiles the seventeen original CardDemo screen programs and their maps into one executable,
# `cardemo`, which the screen tests run beside the Java and compare with it.
#
# usage: scripts/build-original-screens.sh [<carddemo checkout>] [<output directory>]
#
#   <carddemo checkout>   a checkout of aws-samples/aws-mainframe-modernization-carddemo
#                         (default: ../mainframe-src)
#   <output directory>    where `cardemo` is written (default: target/original-screens)
#
# Both defaults are relative to the top folder of this repository. With them, the screen tests
# find the executable and the sample files of the checkout by themselves:
#
#   ./mvnw -B test -pl aws-carddemo-web
#
# For any other place, say where they are:
#
#   export CARDDEMO_ORIGINAL_DIR=<output directory>
#   export CARDDEMO_SAMPLE_DATA_DIR=<carddemo checkout>/app/data/EBCDIC
#
# One small program that is not part of CardDemo is compiled in with the seventeen:
# aws-carddemo-web/src/test/cobol/COLDKEY.cbl. It stands for the clear screen of a terminal, so
# that a test can start a transaction with a key other than Enter.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SRC="${1:-$ROOT/../mainframe-src}"
OUT="${2:-$ROOT/target/original-screens}"
PROGRAMS=(COSGN00C COMEN01C COADM01C COUSR00C COUSR01C COUSR02C COUSR03C COTRN00C COTRN01C
          COCRDLIC COCRDSLC COACTVWC COBIL00C CORPT00C COCRDUPC COTRN02C COACTUPC)

[ -d "$SRC/app/cbl" ] || { echo "not a CardDemo checkout: $SRC" >&2; exit 2; }
mkdir -p "$OUT"
sources=()
for p in "${PROGRAMS[@]}"; do
  for f in "$SRC/app/cbl/$p.cbl" "$SRC/app/bms/${p%C}.bms"; do
    [ -f "$f" ] || { echo "missing $f" >&2; exit 2; }
    sources+=("$f")
  done
done
sources+=("$ROOT/aws-carddemo-web/src/test/cobol/COLDKEY.cbl")

rm -f "$OUT/cardemo"
# `mocobc` is Mechanical Orchard's own COBOL compiler. It must be on the PATH.
if ! mocobc "${sources[@]}" --copypath "$SRC/app/cpy" --copypath "$SRC/app/cpy-bms" \
     -o "$OUT/cardemo" >"$OUT/build.log" 2>&1 || [ ! -x "$OUT/cardemo" ]; then
  tail -n 20 "$OUT/build.log" >&2
  echo "the build failed; the full log is $OUT/build.log" >&2
  exit 1
fi
echo "built $OUT/cardemo"
echo "export CARDDEMO_ORIGINAL_DIR=\"$OUT\""
echo "export CARDDEMO_SAMPLE_DATA_DIR=\"$(cd "$SRC" && pwd)/app/data/EBCDIC\""
