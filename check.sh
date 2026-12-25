#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
src=app/src/main/java/in/manan/framepilot
javac -d "$work" "$src"/{AutoShot,Scout,Enhance,JpegBands}.java checks/*.java
for test in Auto Color Composition Enhance Scene ZoomCapture Export; do
  echo "Running ${test}Test"
  args=()
  if [[ "$test" == Export ]]; then args+=("$work/check.jpg"); fi
  java -ea -Xmx1g -cp "$work" "in.manan.framepilot.${test}Test" "${args[@]}"
done
