# Gradle Module Dependencies

## Included modules

| Module | Plugin/runtime | Responsibility | Direct project dependencies |
|---|---|---|---|
| `:app` | Android application + Compose | Android launcher, app lifecycle, app-level wiring | `:domain`, `:data`, `:core:audio`, `:core:save`, `:feature:gameplay` |
| `:core:common` | Kotlin/JVM | stable IDs and shared primitive contracts | none |
| `:core:engine` | Kotlin/JVM | monotonic frame clock and simulation-time clamping | none |
| `:core:input` | Kotlin/JVM | platform-independent touch-axis normalization and camera-space mapping | none |
| `:core:physics` | Kotlin/JVM | vertical-slice collision math | none |
| `:core:ai` | Kotlin/JVM | guard perception / alert rules | none |
| `:core:animation` | Kotlin/JVM | animation transition intent | none |
| `:core:assets` | Kotlin/JVM | asset readiness model | `:core:common` |
| `:core:graphics` | Android library + Compose + SceneView | Filament scene, camera, model rendering | `:domain` |
| `:core:audio` | Android library | adaptive music and short effects | Android framework |
| `:core:save` | Android library + DataStore | checkpoint persistence | AndroidX DataStore |
| `:domain` | Kotlin/JVM | campaign, character, abilities, combat and mission rules | `:core:common`, `:core:physics`, `:core:ai`, `:core:animation` |
| `:data` | Kotlin/JVM | validated path-safe access to bundled production JSON documents | `:core:assets` |
| `:feature:gameplay` | Android library + Compose | gameplay screen/HUD and scene orchestration | `:domain`, `:core:graphics`, `:core:audio`, `:core:engine`, `:core:input` |

## Dependency policy

- No `:app` dependency from any library module.
- `:domain` cannot import Android, Compose, SceneView, Media3 or DataStore types.
- `:core:graphics` is allowed to depend on domain-facing read models today; a future renderer port may split the read contracts into `:core:common`.
- `:feature:gameplay` is the presentation composition layer and may depend on core adapters.
- Use implementation dependencies by default; expose only stable interfaces using `api` when callers genuinely need the type transitively.

## Deferred modules

The requested architecture listed many potential feature modules. They are not all included yet because empty Gradle modules would add maintenance without behavior. Characters, world, combat, missions, dialogue, cinematics, inventory, abilities and settings are currently represented as cohesive domain/content packages and manifests. The `:data` module reads bundled content documents; typed runtime decoding and a full mission authoring workflow remain future work. Split them into Gradle modules only when independent ownership, dependency constraints or build-time isolation justify it.
