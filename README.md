# CinematicLife — Lord of Shadow

**Project type:** Kotlin-first Android 3D action-adventure production repository  
**Current milestone:** modular architecture foundation + prison/crypt playable vertical slice  
**Status:** engineering prototype; **not** a finished AAA release or Play Store-ready build.

## What is implemented today

- Android entry point in `:app`; game/domain systems have been moved into dedicated Gradle modules.
- SceneView / Filament rendering backend in `:core:graphics` and Compose gameplay screen in `:feature:gameplay`.
- A playable first mission: prison navigation, guard perception states, distraction, key acquisition, gate opening, escape, three crypt seals, Shadow Cloak reward and checkpoint save/restore.
- JVM-testable game rules and services in `:domain`, `:core:physics`, `:core:ai`, `:core:animation`, `:core:engine`, `:core:input`, `:core:assets` and `:data`.
- JSON production registries for characters, animations, audio, abilities, environments, missions and story data.
- 18 bundled WAV assets and six localization resource sets.
- A safe asset-download allowlist pipeline, asset validator, gameplay smoke test and GitHub Actions workflow.

## Important production truth

The bundled human models are low-detail blockouts. They are not production character sculpts and do not contain full humanoid skeletons or authored animation libraries. Darius, Azran, Kael, Mira and Layan are registry entries awaiting model production. The animation graph is a gameplay state/blend-intent layer, not a motion-capture system or runtime retargeter. Cloth simulation, full combat hitboxes, navmesh AI, open-world streaming, underwater gameplay, voice acting and a complete cinematic pipeline are not claimed complete. The validator currently reports **241 pending production validation checks**; see `DEVELOPMENT_STATUS.md` and `reports/asset-validation.json`.

No third-party model, texture, animation or sound pack was downloaded into this repository. Each third-party import must first receive per-file commercial-use and redistribution review and a SHA-256 lock entry.

## Technology baseline

- Android Gradle Plugin `9.4.1`
- Kotlin `2.5.0`
- Gradle Wrapper `9.8.1`
- JDK `21`
- compileSdk `37`, minSdk `24`
- SceneView `4.83.0` (Filament-backed)

Versions are pinned centrally. SceneView release and Kotlin/AGP/Gradle compatibility should be rechecked when upgrading; see `GITHUB_RESEARCH.md`.

## Repository map

```text
app/                    Android application entry point and lifecycle
core/common/            shared identifiers and primitives
core/engine/            frame clock and simulation-time handling
core/input/             touch-axis mapping to camera/world space
core/physics/           deterministic collision primitives for the vertical slice
core/ai/                enemy perception / alert-state rules
core/animation/         animation state-transition intent and tests
core/graphics/          SceneView/Filament world renderer and cinematic camera
core/assets/            asset registry model/readiness checks
core/audio/             Android audio playback and bundled WAV resources
core/save/              Android DataStore checkpoint persistence
domain/                 story, mission, character, ability and combat rules
data/                   path-safe access to bundled production JSON resources
feature/gameplay/       Compose gameplay screen and HUD
production/             JSON production registries, manifests and content data
tools/                  asset validation, acquisition and Blender export helpers
.github/workflows/      CI build and validation pipeline
docs/                   supporting engineering notes
```

## Build and test

See `BUILD_INSTRUCTIONS.md`. Quick local checks:

```bash
python3 tools/validate_assets.py
./scripts/run_gameplay_smoke.sh
./scripts/run_core_systems_smoke.sh
./gradlew :core:common:test :core:engine:test :core:input:test :data:test :core:physics:test :core:ai:test :core:animation:test :core:assets:test :domain:test
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

The validation and both standalone smoke checks do not need an Android emulator. Gradle tasks require JDK 21, Android SDK 37 and a network connection for the initial dependency/wrapper download. A successful local/CI APK build has **not** been recorded in this handoff environment because the Gradle distribution host was not reachable.

## Asset policy

Never overwrite source `.blend` files or approved assets. Run the downloader in dry-run mode first:

```bash
python3 tools/assets/pipeline.py
python3 tools/assets/pipeline.py --asset-id <approved-id> --execute
```

Only records with URL, exact source page, license URL, license name and SHA-256 may be downloaded. Review `ASSET_SOURCES.md`, `LICENSE_AUDIT.md` and `ASSET_CREDITS.md`.

## Project documents

Start with `ENGINE_ARCHITECTURE.md`, `MODULE_DEPENDENCIES.md`, `GAME_DESIGN_DOCUMENT.md`, `GAME_STORY_BIBLE.md`, `CHARACTER_BIBLE.md`, `WORLD_DESIGN.md`, `COMBAT_SYSTEM.md`, `ANIMATION_PIPELINE.md`, `AUDIO_PIPELINE.md`, `ASSET_PIPELINE.md`, `GITHUB_RESEARCH.md`, `ASSET_SOURCES.md`, `PERFORMANCE_REPORT.md`, `DEVELOPMENT_STATUS.md`, `BUILD_INSTRUCTIONS.md` and `TESTING_GUIDE.md`.
