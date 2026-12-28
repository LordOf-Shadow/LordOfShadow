# Engine Architecture

## Architectural boundaries

CinematicLife is a Kotlin-first Android game with a native Android lifecycle and a single selected 3D rendering backend. SceneView hosts Filament; Compose owns menus/HUD; domain rules remain JVM-testable where Android APIs are unnecessary.

```text
Android OS / Activity
        |
      :app  (startup, lifecycle, composition root)
       / \
      /   +---- :data (bundled JSON document repository)
     v
:feature:gameplay (Compose HUD, touchscreen, scene orchestration)
       |       |       |
       v       v       +---- :core:audio (MediaPlayer / SoundPool)
    :domain  :core:graphics (SceneView / Filament)
       |
       +---- :core:physics
       +---- :core:ai
       +---- :core:animation
       +---- :core:common

:core:engine (frame clock) ------> :feature:gameplay
:core:input (touch mapper) ------> :feature:gameplay
:core:save (DataStore) ----------> :app
:core:assets (asset registry) <-- :data
```

## Rules

1. `:app` is the Android composition root. It must not contain mission state machines, combat rules or scene graph ownership.
2. `:feature:*` may depend on domain contracts and core adapters; domain must not depend on Compose, Android `Context`, SceneView or DataStore.
3. Rendering is owned by `:core:graphics`; do not introduce a second renderer beside SceneView without an approved migration decision.
4. `:domain`, `:core:ai`, `:core:physics` and `:core:animation` should remain deterministic and testable without an emulator.
5. Content is data-first. Character/mission/ability manifests under `production/` are the source of truth for authorable data; do not duplicate mission configuration as Kotlin constants.
6. Asset tooling executes on developer/CI machines. Blender, optimization tools and download clients are not Android runtime dependencies.
7. Native physics/audio additions require ABI, page-alignment, licensing, memory and device profiling evidence.

## Runtime ownership

| Concern | Owner | Present implementation |
|---|---|---|
| App lifecycle | `:app` | Activity lifecycle, full-screen landscape, app setup |
| 3D view/camera | `:core:graphics` | SceneView + Filament, model nodes and camera follow |
| HUD/touch controls | `:feature:gameplay` | Compose, virtual movement/camera gestures |
| Missions/combat rules | `:domain` | Prison escape session, campaign and ability data |
| Collision | `:core:physics` | lightweight deterministic world bounds/obstacle collision |
| Frame timing | `:core:engine` | monotonic frame clock with lifecycle-pause delta clamp |
| Touch input mapping | `:core:input` | radial input normalization and camera-yaw transformation |
| Content documents | `:data` | safe path access to bundled mission/ability/character JSON resources |
| Enemy perception | `:core:ai` | guard perception and alert state rules |
| Animation intent | `:core:animation` | state-transition graph; no authored skeletal clips yet |
| Asset metadata | `:core:assets` + JSON | registry/readiness validation |
| Audio | `:core:audio` | MediaPlayer adaptive tracks + SoundPool one-shots |
| Checkpoints | `:core:save` | Android DataStore checkpoint persistence |

## Error handling

Missing optional audio logs a warning and skips that effect. Missing content assets appear as validation errors/pending records. Do not silently remap a broken model, animation or voice manifest to another character's asset.

## Future architecture gates

Add an ECS only when measured entity/update complexity warrants it. Add Bullet/Jolt/Recast only after a vertical prototype demonstrates requirements not met by the current deterministic collision layer. World streaming must define ownership, cancellation, cache eviction and GPU-resource disposal before it ships.
