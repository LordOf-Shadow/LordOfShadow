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

## Character model files (GLB)

Paths below are repository-relative. The listed runtime models are under `app/src/main/assets/`; LOD files are alternate detail levels where present. The catalog is `app/src/main/assets/models/characters/catalog.json`.

### Story characters

| Character | GLB file(s) |
|---|---|
| Adam (playable hero) | `app/src/main/assets/models/characters/heroes/adam/model/adam_master.glb` (runtime); `app/src/main/assets/models/characters/heroes/adam/model/adam_hero.glb`; `app/src/main/assets/models/characters/heroes/adam/model/adam_lod0.glb`; `app/src/main/assets/models/characters/heroes/adam/model/adam_lod1.glb`; `app/src/main/assets/models/characters/heroes/adam/model/adam_lod2.glb` |
| Darius (father / Shadow King) | `app/src/main/assets/models/characters/bosses/darius/model/darius_shadow_king.glb` |
| Kael (brother) | `app/src/main/assets/models/characters/bosses/kael/model/kael_royal_heir.glb` |
| Lilith (sister / Dark Sorceress) | `app/src/main/assets/models/characters/bosses/lilith/model/lilith_dark_sorceress.glb` |
| Seraphina (sister / Phantom Warrior) | `app/src/main/assets/models/characters/bosses/seraphina/model/seraphina_phantom.glb` |
| Azran (brother) | No dedicated character GLB is listed in the character catalog; production registry entry: `production/characters/brother_azran_001` (model path not assigned). Do not treat the generic Crimson Warrior as Azran. |
| Mira (sister) | No dedicated character GLB is listed in the character catalog; production registry entry: `production/characters/mira_001` (model path not assigned). |
| Layan (ally / scout) | No dedicated character GLB is listed in the character catalog; production registry entry: `production/characters/layan_001` (model path not assigned). |

### Bosses and enemies

| Character / model | GLB file |
|---|---|
| Prison Commander | `app/src/main/assets/models/characters/bosses/prison_commander/model/armored_demon_lord.glb` |
| Forest Guardian | `app/src/main/assets/models/characters/bosses/forest_guardian/model/antler_wraith.glb` |
| Ancient Shadow Guardian | `app/src/main/assets/models/characters/bosses/ancient_shadow_guardian/model/lich_sorcerer.glb` |
| Eclipse Wyrm / Shadow Dragon | `app/src/main/assets/models/characters/bosses/shadow_dragon/model/dragon_model.glb` |
| Warden Boss | `app/src/main/assets/models/characters/bosses/warden_boss/model/warden_boss.glb` |
| Shadow King (separate LOD set; catalog does not identify it as Darius) | `app/src/main/assets/models/characters/bosses/shadow_king/model/shadow_king_lod0.glb`; `app/src/main/assets/models/characters/bosses/shadow_king/model/shadow_king_lod1.glb`; `app/src/main/assets/models/characters/bosses/shadow_king/model/shadow_king_lod2.glb` |
| Shadow Assassin / Dark Elf Warrior | `app/src/main/assets/models/characters/enemies/dark_elf_warrior/model/dark_elf_warrior.glb` |
| Dark Mage | `app/src/main/assets/models/characters/enemies/dark_mage/model/female_sorceress.glb` |
| Blind Shadow Stalker | `app/src/main/assets/models/characters/enemies/blind_stalker/model/blind_stalker.glb` |
| Reaper Wraith | `app/src/main/assets/models/characters/enemies/grim_reaper/model/grim_reaper.glb` |
| Dark Fantasy Knight / Shadow Knight | `app/src/main/assets/models/characters/enemies/shadow_knight/model/dark_fantasy_knight.glb` |

### Guards and additional character models

| Character / model | GLB file(s) |
|---|---|
| Royal Prison Guard (runtime) | `app/src/main/assets/models/characters/guards/prison_guard/model/prison_guard_hd.glb` |
| Prison Guard (enemy version) | `app/src/main/assets/models/characters/enemies/prison_guard/model/prison_guard.glb` |
| Royal Elite Knight | `app/src/main/assets/models/characters/guards/medieval_knight/model/medieval_knight.glb` |
| Capital Legionary | `app/src/main/assets/models/characters/guards/roman_legionary/model/roman_legionary.glb` |
| Ancient Temple Warden | `app/src/main/assets/models/characters/guards/ancient_warrior/model/ancient_warrior.glb` |
| Crimson Warrior (generic LOD set; not assigned to a named story character) | `app/src/main/assets/models/characters/heroes/crimson_warrior/model/crimson_warrior_lod0.glb`; `app/src/main/assets/models/characters/heroes/crimson_warrior/model/crimson_warrior_lod1.glb`; `app/src/main/assets/models/characters/heroes/crimson_warrior/model/crimson_warrior_lod2.glb` |
| Blue Royal Sorceress (generic ally LOD set) | `app/src/main/assets/models/characters/allies/blue_sorceress/model/blue_sorceress_lod0.glb`; `app/src/main/assets/models/characters/allies/blue_sorceress/model/blue_sorceress_lod1.glb`; `app/src/main/assets/models/characters/allies/blue_sorceress/model/blue_sorceress_lod2.glb` |
| Shadow Sorceress (generic villain LOD set; not identified as Lilith) | `app/src/main/assets/models/characters/villains/shadow_sorceress/model/shadow_sorceress_lod0.glb`; `app/src/main/assets/models/characters/villains/shadow_sorceress/model/shadow_sorceress_lod1.glb`; `app/src/main/assets/models/characters/villains/shadow_sorceress/model/shadow_sorceress_lod2.glb` |

The repository also keeps source GLBs under `GLB/`. The complete imported-file and oversized-source inventory is in `reports/glb_import_report.json`; source files that exceed the mobile bundle budget are not runtime models. Character production status and manifest paths are tracked in `production/characters/character-registry.json`.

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
