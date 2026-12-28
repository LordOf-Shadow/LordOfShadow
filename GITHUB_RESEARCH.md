# CinematicLife — GitHub / Technology Research

**Research date:** 2026-12-28  
**Scope:** Android Kotlin, real-time 3D rendering, simulation, asset tooling, animation, audio and profiling.  
**Count:** 40 repositories / maintained project references investigated as candidates.  
**Important:** “Production-ready” below describes the maturity of the upstream project, not whether this game has integrated or tested it. A repository's software license does not license the 3D/audio assets it may reference. Check the exact version, native ABIs, transitive notices and file-level license before shipping.

## Decision summary

**Selected runtime stack:** Android Gradle Plugin 9.4.1 + Kotlin 2.5.0 + Gradle 9.8.1 + SceneView 4.83.0 / Filament. Compose remains the UI layer. Gameplay rules live in `:domain`; AI, physics primitives, animation state intent, rendering, audio and saving are separated. SceneView's current GitHub release page shows v4.83.0 (2026-12-26), and its docs specify Android API 24+, compileSdk 37, Kotlin 2.3+ and JDK 21. Kotlin 2.5.0's published support range includes AGP 9.4.1 and Gradle 9.8.1; AGP 9.4 requires Gradle 9.6 or later. These are the pinned versions used by this project. 

**Not selected for simultaneous rendering:** libGDX. It is a credible Android game framework, but adding it beside SceneView would create two rendering/input/lifecycle stacks. It is an alternative if a later engine-wide migration is explicitly approved, not an additional renderer.

**Deferred:** Ashley ECS, Bullet/Jolt/Recast native physics, OpenAL Soft, and GPU-specific optimization libraries. The current playable slice has one guard and a small static environment; adding JNI/native dependencies now would increase ABI, memory, lifecycle and Play Store compliance risks without a measured need.

**Experimental / not production-selected:** Thelema Engine and the Kotlin Bullet wrapper. They are worth prototyping in an isolated branch, not treating as proven Android production foundations.

## Repository register (40)

| # | Repository / URL | Contribution | License | Android/Kotlin compatibility & integration | Maturity / decision | Intended game system |
|---:|---|---|---|---|---|---|
| 1 | [SceneView](https://github.com/sceneview/sceneview) | Kotlin/Compose API for glTF/GLB scenes over Filament | Apache-2.0 | Android; compileSdk 37, minSdk 24, JDK 21; add `io.github.sceneview:sceneview:4.83.0` in `:core:graphics` | Active 4.x releases; **selected** | Rendering scene, camera, models, lights |
| 2 | [Google Filament](https://github.com/google/filament) | Physically based renderer, materials, image-based lighting, shadows | Apache-2.0 | Native/C++ core with Android artifacts; consumed through SceneView now, custom Filament integration only if needed | Production-grade renderer; **selected transitively** | PBR rendering backend |
| 3 | [libGDX](https://github.com/libgdx/libgdx) | Cross-platform Java game framework with Android and 3D support | Apache-2.0 | JVM/Android compatible; replace SceneView rather than stack it alongside | Mature and actively released; **alternative, not integrated** | Full engine alternative |
| 4 | [Ashley ECS](https://github.com/libgdx/ashley) | Java entity-component-system | Apache-2.0 | JVM/Android compatible; add to a JVM module without libGDX renderer dependency | Established small ECS; defer until many active entities | NPC / enemy entity update architecture |
| 5 | [Kotlin Graphics Bullet](https://github.com/kotlin-graphics/bullet) | JVM-facing Bullet physics bindings | Inspect repository `LICENSE` before use | JVM API is not proof of all Android ABIs being supported; native packaging and ABI tests required | Low adoption / old commit history relative to selected stack; **not selected** | Possible physics spike only |
| 6 | [Bullet Physics 3](https://github.com/bulletphysics/bullet3) | Collision, rigid body, ragdoll and dynamics simulation | zlib-style Bullet license; retain upstream license/NOTICE | C++ NDK/JNI integration; build arm64-v8a and other chosen ABIs | Mature native engine; defer integration until physical interactions require it | Ragdoll, rigid bodies, physical props |
| 7 | [Thelema Engine](https://github.com/zeganstyl/thelema-engine) | Kotlin 3D engine / graphics experimentation | Verify current repository license and transitive dependencies | Kotlin-centric, but do not assume Android/Compose/Filament interoperability | Experimental / limited production evidence; **not selected** | Research only |
| 8 | [Kotlin Coroutines](https://github.com/Kotlin/kotlinx.coroutines) | Structured concurrency, background jobs, Flow | Apache-2.0 | Android/JVM; use `kotlinx-coroutines-android` where Android dispatchers are needed | Actively maintained; production-ready; app already uses it | Streaming, save operations, async asset preparation |
| 9 | [Kotlin Serialization](https://github.com/Kotlin/kotlinx.serialization) | Typed JSON and other serialization formats | Apache-2.0 | Kotlin plugin/runtime version must match Kotlin 2.5.x | Actively maintained; production-ready; not yet on gameplay runtime path | Load story, mission, ability data |
| 10 | [Jetpack Compose](https://developer.android.com/develop/ui/compose) | Declarative Android UI | Apache-2.0 components | Native Android; Compose compiler plugin must match Kotlin | Google-supported production toolkit; integrated | Menus, HUD and settings |
| 11 | [AndroidX Media3](https://github.com/androidx/media) | Media playback, ExoPlayer and media UI | Apache-2.0 | Android; version alignment via AndroidX; Media3 ExoPlayer dependency already in app | Production Android library; integrated as cinematic foundation | Long-form music / video playback |
| 12 | [AndroidX DataStore](https://developer.android.com/topic/libraries/architecture/datastore) | Async key/value persistence | Apache-2.0 | Android Kotlin; `datastore-preferences` in `:core:save` | Production AndroidX library; integrated | Checkpoints and settings |
| 13 | [AndroidX Room](https://developer.android.com/training/data-storage/room) | SQLite abstraction / relational data | Apache-2.0 | Android Kotlin; add only when save data needs relational queries | Production-ready; not needed for current single checkpoint | Larger save slots, quest history, codex |
| 14 | [Google Oboe](https://github.com/google/oboe) | Low-latency native Android audio | Apache-2.0 | C++ NDK, Android API support per releases; JNI layer required | Production Android audio library; deferred | Low-latency spatial/mix audio if measured necessary |
| 15 | [OpenAL Soft](https://github.com/kcat/openal-soft) | 3D audio engine and source positioning | LGPL-2.1-or-later; verify distribution obligations | C/C++ Android build and JNI; native audio focus/lifecycle handling | Mature; LGPL compliance/native footprint required; not selected | Spatial audio alternative |
| 16 | [Jolt Physics](https://github.com/jrouwe/JoltPhysics) | Modern rigid-body and character physics | MIT | C++ NDK + JNI + ABI packaging; wrapper required | Production-quality native candidate; defer until physics requirements justify it | Character controller, ragdoll, rigid bodies |
| 17 | [ReactPhysics3D](https://github.com/DanielChappuis/reactphysics3d) | Lightweight rigid-body physics | MIT | C++ library; Android build/JNI not turnkey | Stable open-source physics candidate; not integrated | Physical puzzle props |
| 18 | [Box2D](https://github.com/erincatto/box2d) | 2D physics | MIT | C++/JNI possible, but game is 3D | Mature but wrong primary dimensionality; not selected | 2D UI mini-games only, if any |
| 19 | [Recast Navigation](https://github.com/recastnavigation/recastnavigation) | Navmesh generation and Detour pathfinding | zlib | C++ tool/runtime; navmesh bake on desktop, query via NDK/JNI | Mature standard; defer until world AI needs navmesh | Open-world navigation |
| 20 | [Khronos glTF specification](https://github.com/KhronosGroup/glTF) | Standardized runtime 3D interchange format | Mixed: specification/docs, tools and extensions carry distinct terms | GLB/glTF 2.0 aligns with SceneView; check extensions/codec support | Industry standard; **selected asset contract** | Model and animation exchange |
| 21 | [glTF Blender I/O](https://github.com/KhronosGroup/glTF-Blender-IO) | Blender glTF 2.0 import/export add-on | Apache-2.0 | Blender exporter, not Android runtime; installed with Blender builds | Actively maintained; production tool | GLB export from Blender |
| 22 | [glTF Sample Assets](https://github.com/KhronosGroup/glTF-Sample-Assets) | Models demonstrating glTF features | Per-asset licenses vary (e.g. CC-BY) | Suitable for parser/render smoke tests; not a coherent game art pack | Maintained conformance/sample resource; inspect each credit file | Regression assets only |
| 23 | [glTF Validator](https://github.com/KhronosGroup/glTF-Validator) | Validates glTF/GLB structure and extensions | Apache-2.0 | Node/npm or CLI pipeline; not run on Android device | Production tool; recommended for CI integration | Validate character/environment exports |
| 24 | [gltf-transform](https://github.com/donmccurdy/glTF-Transform) | glTF optimization, compression, transforms, inspection | MIT | Node.js desktop/CI tool; not a mobile runtime dependency | Active toolchain; recommend after export tests | Optimize meshes, textures, GLB |
| 25 | [meshoptimizer](https://github.com/zeux/meshoptimizer) | Mesh/vertex/index optimization and simplification | MIT | Native or CLI use in build pipeline; test vertex/animation preservation | Mature; recommended offline | LOD and mesh optimization |
| 26 | [Draco](https://github.com/google/draco) | Geometry compression | Apache-2.0 | Native/JS codecs; runtime decoder support must match exported glTF extension | Mature compression library; defer until verified on target devices | Optional transfer/storage compression |
| 27 | [KTX-Software](https://github.com/KhronosGroup/KTX-Software) | KTX/KTX2/Basis texture tooling | Main project Apache-2.0 with included third-party license exceptions | Desktop/NDK toolchain; verify Filament KTX2 path before adopting | Maintained; useful with licensing audit | GPU texture compression pipeline |
| 28 | [Assimp](https://github.com/assimp/assimp) | Broad 3D asset import/conversion | BSD-3-Clause | Native C++/NDK; no need in runtime if Blender exports GLB | Mature importer; desktop conversion only | Legacy FBX/OBJ ingestion |
| 29 | [TinyGLTF](https://github.com/syoyo/tinygltf) | Header-only glTF 2.0 C++ loader | MIT | C++/NDK; separate from SceneView's loader | Maintained utility; pipeline/tooling use only | Custom offline metadata inspection |
| 30 | [fastgltf](https://github.com/spnda/fastgltf) | Fast glTF parser for C++ | MIT | Native C++; Android ABI build required | Active C++ library; not needed by current Kotlin app | Custom asset tools if performance needed |
| 31 | [Blender](https://github.com/blender/blender) | 3D modeling, sculpt, rigging, animation, baking | GPL-3.0-or-later for Blender software | Desktop DCC tool; exported glTF content has its own author/license | Production DCC; **selected content tool** | Character/environment source files |
| 32 | [Google Perfetto](https://github.com/google/perfetto) | System-wide tracing and profiling | Apache-2.0 | Android trace capture and desktop analysis | Production profiler; recommended | CPU/GPU frame-time and memory investigations |
| 33 | [Koin](https://github.com/InsertKoinIO/koin) | Kotlin dependency injection | Apache-2.0 | Android/JVM; version align with Kotlin | Mature library; not required at current scale | Dependency wiring if composition grows |
| 34 | [Ktor](https://github.com/ktorio/ktor) | Kotlin HTTP client/server | Apache-2.0 | Android/JVM; use only for remote services | Mature; not required offline-first game | Optional patch/news/download service |
| 35 | [kotlinx-datetime](https://github.com/Kotlin/kotlinx-datetime) | Kotlin date/time types | Apache-2.0 | Kotlin/JVM/Android | Mature library; optional | Timestamping save slots, analytics |
| 36 | [miniaudio](https://github.com/mackron/miniaudio) | Single-file cross-platform audio engine | MIT-0 / Unlicense options; confirm selected license mode | C/C++/C; Android NDK build and JNI integration | Established small native alternative; deferred | Custom native audio if SoundPool/Media3 insufficient |
| 37 | [ENet](https://github.com/lsalzman/enet) | Reliable UDP networking library | MIT | C library; Android NDK; unnecessary for current single-player scope | Established networking component; not selected | Possible co-op/network features |
| 38 | [Vulkan Memory Allocator](https://github.com/GPUOpen-LibrariesAndSDKs/VulkanMemoryAllocator) | Vulkan buffer/image memory allocator | MIT | Native Vulkan renderer only; Filament abstracts this away | Production utility; not applicable at current layer | No current game module |
| 39 | [Dear ImGui](https://github.com/ocornut/imgui) | Immediate-mode debug UI | MIT | C++/NDK + graphics backend; use in developer builds only | Mature debug tool; not a consumer UI replacement | Runtime debug console/profiling HUD |
| 40 | [KTX-Software Basis Universal](https://github.com/BinomialLLC/basis_universal) | Universal texture compression/transcoding | Apache-2.0 (check bundled dependencies) | Desktop/NDK; confirm GPU target formats and Filament decoder | Useful asset tooling; integration deferred | ASTC/ETC target texture pipeline |

## Integration notes

1. Keep rendering ownership in `:core:graphics` and call it from `:feature:gameplay`; do not instantiate another renderer in `:app`.
2. Keep deterministic gameplay logic JVM-only in `:domain`, `:core:ai`, `:core:physics` and `:core:animation` where possible. This preserves fast unit testing without an emulator.
3. Run Blender and glTF optimization tools on developer/CI machines. Do not bundle Blender, Assimp, or asset conversion binaries into the Android app.
4. Before adding a native dependency, record ABI coverage, minSdk, NDK/CMake requirements, 16 KB page alignment, license notices, APK growth and a device benchmark.
5. Build the exact version through the checked-in workflow before upgrading it. The developer environment used for this preparation could not resolve `services.gradle.org`; consequently no Gradle build success is claimed.

## Sources and selected evidence

- SceneView Android docs and releases: https://sceneview.dev/docs/quickstart/ ; https://github.com/sceneview/sceneview/releases
- Kotlin / AGP / Gradle compatibility: https://kotlinlang.org/docs/gradle-configure-project.html ; https://developer.android.com/build/releases/about-agp
- SceneView and Filament Apache notice: https://github.com/sceneview/sceneview/blob/main/NOTICE ; https://github.com/google/filament/blob/main/LICENSE
- libGDX Android/framework statement: https://github.com/libgdx/libgdx
- Ashley Apache license: https://github.com/libgdx/ashley/blob/master/LICENSE
- Kotlin Coroutines Apache license: https://github.com/Kotlin/kotlinx.coroutines/blob/master/LICENSE.txt
- Kotlin serialization Apache license: https://github.com/Kotlin/kotlinx.serialization/blob/master/LICENSE.txt
- glTF Blender exporter license: https://github.com/KhronosGroup/glTF-Blender-IO/blob/main/LICENSE.txt
- Khronos sample asset licensing: https://github.com/KhronosGroup/glTF-Sample-Assets
- meshoptimizer MIT license: https://github.com/zeux/meshoptimizer/blob/master/LICENSE.md
- Draco Apache license: https://github.com/google/draco/blob/main/LICENSE
- KTX-Software mixed license register: https://github.com/KhronosGroup/KTX-Software/blob/main/LICENSE.md
