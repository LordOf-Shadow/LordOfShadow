#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
TMP="${TMPDIR:-/tmp}/lord-of-shadow-smoke"
mkdir -p "$TMP"
cd "$ROOT"
command -v kotlinc >/dev/null 2>&1 || { echo "kotlinc is required for this SDK-free gameplay smoke test." >&2; exit 2; }
kotlinc \
  domain/src/main/kotlin/com/lordofshadow/game/MissionLocalization.kt \
  domain/src/main/kotlin/com/lordofshadow/game/gameplay/PrisonEscapeSession.kt \
  core/physics/src/main/kotlin/com/lordofshadow/game/world/WorldCollision.kt \
  core/ai/src/main/kotlin/com/lordofshadow/game/ai/EnemyPerception.kt \
  domain/src/main/kotlin/com/lordofshadow/game/abilities/ShadowAbility.kt \
  -d "$TMP/gameplay.jar"
kotlinc -classpath "$TMP/gameplay.jar" scripts/GameplaySmokeTest.kt -include-runtime -d "$TMP/smoke.jar"
java -cp "$TMP/smoke.jar:$TMP/gameplay.jar" GameplaySmokeTestKt
