#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
src=app/src/main/java/com/hydron/launcher
javac -d "$out" "$src/ControlMap.java" "$src/PackStore.java" "$src/KeyboardKeys.java" "$src/VerifiedFiles.java" "$src/TouchInput.java" tests/CoreTest.java tests/Stage3Test.java
java -cp "$out" CoreTest
java -cp "$out" Stage3Test
