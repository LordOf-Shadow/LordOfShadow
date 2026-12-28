# Lord of Shadow — Technical Research & Engine Decision

Research snapshot: **28 December 2026**. Versions should be checked again before a public release.

## Architecture decision

Keep the current Android app on **Kotlin + Jetpack Compose + SceneView 4.x + Google Filament**. SceneView is the rendering integration already used by the project, supports GLB/glTF loading in Compose and uses Filament for rendering. Avoid embedding libGDX and SceneView as two competing 3D render loops: that would duplicate input, lifecycle, asset ownership, cameras and GPU resources. A later full migration to libGDX is possible, but should be a deliberate replacement, not a second renderer inside this application.

The current vertical slice therefore uses:

- SceneView/Filament for the 3D scene, camera, lighting, GLB loading and render-quality presets.
- Kotlin domain/gameplay classes for mission state, guard state, character movement and ability data.
- A small deterministic 2D capsule-vs-AABB collision layer for the prison corridor. This is intentionally not represented as a full rigid-body physics engine. The guard perception model (forward-arc vision plus movement-noise hearing) is connected to the prison guard state machine.
- DataStore for local checkpoint persistence.
- Android `SoundPool` for short one-shot effects and `MediaPlayer` for adaptive, looped music/ambience. Media3 remains available for future video/cutscene streaming.
- GLB/glTF for model delivery; Blender is the authoring tool, not an Android runtime dependency.

## Repository review

| Repository / URL | Role | License | Android / Kotlin fit | Maturity / decision | Intended use |
|---|---|---|---|---|---|
| [SceneView](https://github.com/sceneview/sceneview) | Compose 3D scene graph, GLB/glTF loading and Filament bridge | Apache-2.0 | Android supported; current 4.83.0 quick start specifies JDK 21+, compileSdk 37, Kotlin 2.3+ and AGP 9.4.1+ | Actively maintained 4.x. **Selected**. App pins 4.83.0. | Main 3D rendering, camera, lights, PBR materials and 3D asset loading. |
| [Google Filament](https://github.com/google/filament) | Real-time physically based renderer | Apache-2.0 | Android native AAR/JNI and Java/Kotlin bindings; SceneView already manages the integration | Mature renderer. **Used transitively via SceneView**; do not add a second unmanaged Filament version. | PBR, shadows, material rendering, post-processing and GPU scene rendering. |
| [libGDX](https://github.com/libgdx/libgdx) | Cross-platform game framework and 2D/3D API | Apache-2.0 | Android backend, Java APIs callable from Kotlin | Mature and active; 1.14.2 release in June 2026. **Not combined with SceneView** to avoid parallel render/input/lifecycle stacks. | Alternative if the project later chooses a complete engine migration. |
| [Ashley ECS](https://github.com/libgdx/ashley) | Entity-component-system | Apache-2.0 | JVM library; can be used from Kotlin/Android independently of libGDX | Established, small ECS; not a renderer or physics engine. **Deferred** until world population grows. | Large numbers of NPCs, projectiles, pickups and status effects. |
| [kotlin-graphics/bullet](https://github.com/kotlin-graphics/bullet) | JVM Bullet physics port | zlib for repository files, with stated exceptions for `Extras` and `examples/ThirdPartyLibs` | The repository describes a JVM port, but the reviewed README does not establish a ready-made Android/ARM64 packaging recipe | Small repository (47 stars, 56 commits and no published Releases/packages shown in the reviewed page). Not selected until Android device/ABI, native dependencies and 16 KB page-size behavior are verified. | Future rigid bodies, ragdolls and complex collision after a dedicated Android spike. |
| [Thelema Engine](https://github.com/zeganstyl/thelema-engine) | Kotlin multiplatform 3D engine with PBR, glTF, particles and ODE physics | Apache-2.0 | Lists Android among platforms; integration/build matrix differs from this Compose app | Small community footprint in the reviewed repository (81 stars, 78 commits). Its README lists GUI, 3D audio, navmesh, Vulkan and terrain as in progress. **Not production-selected.** | Research candidate only; do not build this game on it without a prototype and compatibility gate. |
| [Kotlin Coroutines](https://github.com/Kotlin/kotlinx.coroutines) | Structured concurrency and async work | Apache-2.0 | JVM/Android support | Mature JetBrains library. Already in project. | Async save/load, streaming orchestration, background metadata processing. |
| [AndroidX Media3](https://github.com/androidx/media) | Long-form audio/video playback APIs | Apache-2.0 | AndroidX Android library | Current stable release 1.11.2 (Dec 2026). Already referenced. | Future pre-rendered cinematics, long music and streaming media. |
| [Blender](https://github.com/blender/blender) | Modeling, UVs, rigging, animation, cloth and baking authoring tool | GPL-3.0 for Blender software; model exports have their own asset licenses | Desktop content pipeline; not embedded in the Android APK | Mature content-creation suite. | High-poly source, retopology, UV, PBR baking, rigging, animation and GLB export. |
| [Khronos glTF Sample Assets](https://github.com/KhronosGroup/glTF-Sample-Assets) | Test and showcase GLB/glTF models | **Mixed per-asset licenses** | Direct GLB delivery, subject to asset features supported by target renderer | Useful for renderer validation, not a uniform production asset pack. | Test skinning, material extensions, animation and import edge cases. Read each asset's README. |
| [Poly Haven](https://polyhaven.com/) | PBR textures, HDRIs and 3D environment props | CC0 according to its asset-license page | Download and convert/pack for Android | Good legal source for environment art; individual downloads still need an internal asset manifest. | Stone, metal, wood, HDRI, props and environment materials. |
| [Sonniss GDC Audio Bundle](https://gdc.sonniss.com/) | Production sound effects samples | Bundle EULA: royalty-free commercial use, lifetime/unlimited projects; cannot redistribute the raw sounds as a standalone collection | Import selected WAV/OGG files into Android resources/asset packs | Large collection (2026 bundle lists 7.47 GB+); do not place the complete archive in the app. | Select and document footstep, weapon, ambience and creature layers. |

## Alternatives and rejection rationale

- **OpenAL** is not added. Android already provides `SoundPool`, `AudioTrack`, `MediaPlayer` and Media3. An additional native audio engine would bring JNI/ABI, lifecycle and mixing work without a demonstrated need for this vertical slice. If advanced spatial audio becomes a requirement, benchmark Oboe/AAudio or a maintained game-audio middleware on physical devices first.
- **Bullet** is not added merely because a JVM binding exists. Its repository labels itself a JVM port; the reviewed README did not prove a ready-to-use Android ABI packaging path. The project needs an Android build spike, native-library/ABI inspection, 16 KB page alignment checks, lifecycle tests and per-directory license review. Until then the first corridor uses simple collision volumes.
- **Ashley** is not added to a project that has one patrol guard. A simple mission-state model is easier to debug; ECS becomes useful once the world has many concurrent entities.
- **Thelema** is not mixed with SceneView. Its listed WIP areas include several systems this project would need, so it is a research option rather than a production assumption.

## Integration instructions

1. Keep SceneView pinned to `io.github.sceneview:sceneview:4.83.0` in `core/graphics/build.gradle.kts` and sync using JDK 21, compileSdk 37 and a compatible current Android Gradle Plugin/Kotlin toolchain.
2. Place self-contained `.glb` files under `app/src/main/assets/models/`. Keep separate `.gltf` dependencies together if you use external `.bin`/texture files.
3. Use Blender to apply transforms, retopologize, make UVs, bake PBR maps, add a humanoid rig, skin weights and animation clips, then export glTF 2.0 Binary (`.glb`).
4. Validate the exported file with the Khronos glTF Validator and on the actual Android GPU. A model opening in Blender does not prove that every extension or material feature is supported by the chosen renderer.
5. Add audio to `res/raw` only after checking its individual license and adding it to `ASSET_LICENSES.md`. Use SoundPool for short effects and a music player for long loops.
6. Profile memory, GPU time, thermal throttling and battery on a physical device before enabling high-cost presets by default.

## Performance policy

SceneView exposes performance/default/cinematic render-quality presets. In this project Low maps to Performance, Medium to Default, and High/Ultra to Cinematic. High and Ultra currently share the same renderer preset; Ultra is not a promise of extra detail until additional asset/shadow/texture settings are implemented. The scene uses `SurfaceType.Surface`, which SceneView documents as rendering behind Compose layers with best GPU performance; that allows HUD and weather overlays to be layered above the 3D surface. A preferred refresh rate and a render-loop cap are requests, not a guaranteed sustained FPS. Android's frame-pacing guidance recommends the AGDK Frame Pacing library (Swappy) for suitable OpenGL/Vulkan engines; it has not been integrated into this SceneView-based slice.

## License handling

This report is not a substitute for checking the exact version and individual asset EULA before shipping. Keep license files, attribution requirements and source URLs beside every externally downloaded asset. The currently bundled meshes and WAV audio were generated specifically for this project and are not downloaded third-party media.
