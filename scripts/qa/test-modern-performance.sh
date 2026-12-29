#!/usr/bin/env bash
# Host-side profile tests, no Android SDK, no game data and no credential access.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
if command -v javac >/dev/null 2>&1; then
    compiler=(javac)
else
    compiler=(java -m jdk.compiler/com.sun.tools.javac.Main)
fi
"${compiler[@]}" -d "$OUT" "$ROOT/android/app/src/main/java/com/generalsx/zerohour/ModernPerformanceProfile.java" "$ROOT/scripts/qa/ModernPerformanceProfileTest.java"
java -cp "$OUT" com.generalsx.zerohour.ModernPerformanceProfileTest
