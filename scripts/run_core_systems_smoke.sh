#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
TMP="${TMPDIR:-/tmp}/cinematiclife-core-smoke"
mkdir -p "$TMP"
cd "$ROOT"
command -v kotlinc >/dev/null 2>&1 || { echo "kotlinc is required for this SDK-free core smoke test." >&2; exit 2; }
SOURCES="$(find core/common/src/main/kotlin core/engine/src/main/kotlin core/input/src/main/kotlin core/physics/src/main/kotlin core/ai/src/main/kotlin core/animation/src/main/kotlin core/assets/src/main/kotlin domain/src/main/kotlin data/src/main/kotlin -name '*.kt' -print)"
# Intentional word splitting: kotlinc expects one argument per source file.
# shellcheck disable=SC2086
kotlinc $SOURCES scripts/CoreSystemsSmokeTest.kt -include-runtime -d "$TMP/core-smoke.jar"
java -jar "$TMP/core-smoke.jar" "$ROOT"
