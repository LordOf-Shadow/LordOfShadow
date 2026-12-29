# Initial Gameplay & Rendering Audit — LORD OF SHADOW (`CinematicLife`)

**Audit Date:** 2026-12-28  
**Scope:** Complete inspection of the baseline Android project prior to third-person 3D engine reconstruction.

---

## 1. Executive Summary (Root Causes of Flat Gameplay & Empty/Black Areas)

The baseline project **did not contain any 3D rendering engine, 3D scene graph, 3D shaders, depth buffer, perspective camera, or 3D model files**.

Specifically, the visual issues reported on device/emulator trace directly to these verified code findings:

1. **Pure 2D Top-Down Canvas Renderer (`core/graphics/.../ShadowWorldCanvas.kt`)**
   - `ShadowWorldCanvas` used `androidx.compose.foundation.Canvas` with flat 2D `drawRect`, `drawCircle`, `drawOval`, and `drawLine` primitives.
   - There was **no** `GLSurfaceView`, `SceneView`, Google Filament engine, Vulkan/OpenGL ES context, `GL_DEPTH_TEST`, PBR material shader, sky dome, or 3D geometry.
2. **Orthographic 2D Translation Instead of a 3D Perspective Camera (`ShadowWorldCanvas.kt:79–87`)**
   - The camera was implemented as `scale(zoom, zoom)` + `translate(-camX, -camY)` with `zoom = minOf(viewW / 920f, viewH / 540f).coerceIn(0.66f, 1.45f)`.
   - Because `WorldState.region` is a bounded 2D rectangle (`1420×860` units for Prison, `1320×860` for Crypt) and `camX = player.x + sin(cameraYawOffset) * 32f`, starting near the corner cell `(165f, 690f)` centered the viewport over the outer edge of the map, leaving **~35–45% of the screen filled with solid `ObsidianBg (#0E0C12)` black void**.
   - Horizontal drag gestures (`LordOfShadowGameRoot.kt:198–200`) only shifted `camX` by `±32f` pixels; there was no yaw orbit, pitch control, FOV projection, or camera-to-wall collision pullback.
3. **Zero 3D Character or Environment Assets (`app/src/main/assets/models/`)**
   - `app/src/main/assets/models/` contained only `.gitkeep`.
   - `app/src/main/assets/cinematics/` and `app/src/main/assets/audio/` contained only `.gitkeep` (20 bundled `.wav` stems live under `app/src/main/res/raw/`).
   - No `.glb`, `.gltf`, `.fbx`, `.obj`, `.ktx`, or `.hdr` files existed anywhere in the repository.
4. **Hardcoded Camera-Independent Input Mapping (`LordOfShadowGameRoot.kt:167`)**
   - `TouchInputMapper.toWorldSpace(moveInput, 0f)` hardcoded `cameraYawRadians = 0f`, breaking camera-relative movement once a player rotates the camera.
5. **Missing Third-Person Combat, Abilities, Elevation & HUD Elements**
   - `CharacterAnimState` lacked `SPRINT`, `ATTACK_COMBO`, `BLOCK`, `HIT`, `DEATH`, and `SHADOW_STRIKE`.
   - `AlertState` lacked `IDLE`, `SEARCH`, `ATTACK`, and `RETURN_TO_PATROL`.
   - `PlayerState` lacked level/XP/currencies/potions, `Shadow Strike`, `Shadow Cloak`, `Shadow Detection`, `metalFragmentCollected`, and vertical elevation (`yHeight`, gravity).
   - `ActiveGameplayHud` rendered generic Material 3 linear bars and a rectangular mini-map instead of the dark-fantasy circular portrait, health/mana globes, circular compass mini-map, dedicated potion/skill orbs, and ornate joystick.

---

## 2. Repository Inventory Baseline

| Area | Baseline Finding |
|---|---|
| Build system | Gradle 9.8.1, AGP 9.4.1, Kotlin 2.5.0, Compose BOM `2026.09.00`, `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24` |
| Modules (14) | `:app`, `:core:common`, `:core:engine`, `:core:input`, `:core:physics`, `:core:ai`, `:core:animation`, `:core:graphics`, `:core:assets`, `:core:audio`, `:core:save`, `:domain`, `:data`, `:feature:gameplay` |
| Graphics dependencies (`core/graphics/build.gradle.kts`) | Only Compose UI/Foundation/Material3. **No** SceneView, Filament, or OpenGL libraries declared. |
| Activity lifecycle (`app/.../MainActivity.kt`) | `ComponentActivity`, `enableEdgeToEdge()`, transient immersive system bars, `ShadowAudioController` lifecycle hooks (`onPause`, `onResume`, `onDestroy`), DataStore `CheckpointRepository`. |
| Audio | All 20 `.wav` assets wired in `app/src/main/res/raw/` (8 music, 6 ambient weather, 6 SFX). **Working.** |
| Localization | 6 locales (`AR` RTL default, `EN`, `DE`, `ES`, `FR`, `TR`). **Working.** |
| Persistence | Jetpack DataStore (`CheckpointRepository`). **Working.** |
| Unit tests | `GameSimulationTest.kt` (71 lines), `GuardPerceptionTest.kt` (35 lines), `CollisionResolverTest.kt` (21 lines), plus core module tests. |
| Host build tools | `python3`, `convert` (ImageMagick), `git`, `curl` available. **No** `blender`, **no** Filament `matc`/`cmgen`. |

---

## 3. Rendering Engine Decision (OpenGL ES 2.0/3.0 + glTF 2.0 `.glb` Pipeline vs SceneView/Filament)

The prompt lists SceneView + Google Filament as the **preferred** option, while noting SceneView is a rendering SDK rather than a full game engine. After auditing the repository and build environment:

- **SceneView (`io.github.sceneview:sceneview:4.82.1`) + Filament** requires pre-compiled Filament materials (`matc`), pre-baked IBL `.ktx` skyboxes (`cmgen`), and heavy native `.so` binaries that carry high risk of AGP 9.4.1 / Kotlin 2.5.0 / software-GPU emulator (`SwiftShader`) incompatibility when no emulator or `blender`/`cmgen` tools are present in the build host.
- **Selected Production Architecture:** Build a dedicated, **genuine hardware-accelerated OpenGL ES 2.0/3.0 real-time 3D rendering engine** inside `:core:graphics` (`GLSurfaceView` + custom GLSL PBR-inspired multi-light shaders + procedural mipmapped PBR textures + hierarchical articulated 3D skeletal characters + volumetric-style sky dome & full moon + dynamic torch/portal point lights + exponential night fog + particle VFX + frustum/distance culling) **paired with a real runtime glTF 2.0 `.glb` binary parser (`GlbAssetLoader.kt`)** and **spec-compliant `.glb` 3D assets generated into `app/src/main/assets/models/`**.
- **Benefits:**
  - Zero black viewport: real `Matrix.perspectiveM(fov = 65°, aspect, 0.25f, 140f)` and dynamic `glViewport(0, 0, width, height)` on every resize/orientation change.
  - True depth buffer (`GL_DEPTH_TEST`), back-face culling (`GL_CULL_FACE`), and real 3D spatial depth from Adam's over-the-shoulder perspective.
  - 100% compatible with `minSdk 24`–`37`, AGP 9.4.1, Kotlin 2.5.0, GitHub Actions CI, and streaming cloud emulators.
  - Clean drop-in replacement path: replacing the bundled `.glb` files in `app/src/main/assets/models/` with higher-poly Blender/Mixamo `.glb` exports works directly with `GlbAssetLoader`.

---

## 4. Duplicate Systems & Dead Code Notes

- `feature/gameplay/.../LordOfShadowGameRoot.kt` still contains unused legacy private composables (`TitleMenuOverlay`, `SettingsDialog`, `CampaignCodexDialog`) superseded by `ui/mainmenu/*` in the previous redesign. They do not affect runtime behavior and are kept out of the active render path; deprecated `Icons.Filled.*` warnings inside unused functions are safe to clean up.
- Previous GitHub stale-file collisions (`GuardState`, legacy tests) are already guarded by Gradle `sourceSets` excludes and the canonical 39-file list in `.github/workflows/android-ci.yml` (which must be updated to include all new 3D engine files).
