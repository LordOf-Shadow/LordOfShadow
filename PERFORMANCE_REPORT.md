# Performance Report — LORD OF SHADOW 3D Engine

## Honest Measurement Scope
This environment has **no Android emulator, no ADB, and no physical GPU device**. Therefore, no live on-device FPS, GPU utilization, battery drain, or RAM profiling traces could be captured here. This document records the verified **asset budgets**, **rendering optimizations implemented in code**, and **live in-app telemetry**.

## 1. Asset & APK Budgets (Measured)

| Metric | Measured Value |
| --- | --- |
| Bundled `.glb` model count | 9 files (`app/src/main/assets/models/`) |
| Total `.glb` payload | ~108 KB (largest: `iron_cage.glb`, 23.6 KB) |
| Total `.glb` geometry | 2,627 vertices / 2,236 triangles across all 9 models |
| Adam hero `.glb` | 453 vertices / 360 triangles (17.8 KB) |
| Guard `.glb` | 357 vertices / 340 triangles (14.6 KB) |
| Warden Boss `.glb` | 369 vertices / 360 triangles (15.1 KB) |
| HUD portrait (`img_adam_portrait.png`) | 256×256 PNG (97.3 KB) |
| Debug APK (`app-debug.apk`) | 35,027,657 bytes (~33.4 MB) |
| Unsigned Release APK (`app-release-unsigned.apk`) | 27,284,252 bytes (~26.0 MB) |

## 2. Mobile GPU Optimizations Implemented
- **OpenGL ES 2.0 / 3.0 compatible shaders (`GLSL ES 1.00`)**: runs across `minSdk 24` through `targetSdk 37` and software cloud emulators without requiring Vulkan or Filament `matc`/`cmgen` build steps.
- **Mipmapped procedural PBR-inspired textures** (`ShadowProceduralTextures.kt`): wet cobblestone, stone wall, weathered wood, tarnished iron, royal red banner, and violet-runed cloak generated once at GL surface initialization.
- **Single-pass multi-light fragment shader** (`Shadow3DShaders.kt`): directional moonlight + specular + Fresnel rim + exponential fog + capped flickering point lights (max 8 active point lights in shader loop).
- **Additive particle system** capped to keep overdraw predictable on low/medium graphics quality presets.
- **Low-poly silhouettes & indexed meshes** (`Shadow3DMeshes.kt`) minimizing vertex transform overhead and GC allocations per frame.
- **GLSurfaceView lifecycle safety** (`ShadowWorld3DView.kt`): pauses/resumes GL rendering thread via `androidx.lifecycle.compose.LocalLifecycleOwner` (`LifecycleEventObserver`).

## 3. Live In-App Telemetry
`ShadowWorld3DRenderer` exposes `RenderTelemetry` (displayed unobtrusively at top-center in `GameplayHud.kt` when no boss bar is active):
- Rolling FPS
- Frame time (ms)
- Draw calls per frame
- Loaded `.glb` asset count (`GLB:9`)
- Total `.glb` triangle count

## 4. Recommended On-Device Profiling Steps
1. Install `app-debug.apk` on a low-end (`Snapdragon 680` class) and mid-range Android device.
2. Observe the live `FPS • ms • GLB` readout in the Black Prison courtyard and during the Warden of Chains boss fight.
3. Capture Android Studio GPU/Frame Profiler traces and memory heap snapshots (no OOM/texture leaks on pause/resume cycles).
4. Test all 3 graphics quality settings (`LOW`, `MEDIUM`, `HIGH`) persisted in DataStore.
