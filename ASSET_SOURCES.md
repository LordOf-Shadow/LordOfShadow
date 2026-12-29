# Asset Sources — LORD OF SHADOW (CinematicLife)

This document lists the verified asset inventory bundled inside the repository after the Third-Person 3D Gameplay Engine Reconstruction. Machine-readable metadata (SHA-256 hashes, byte sizes, vertex/triangle counts, and bounds) lives in [`reports/asset_inventory.json`](reports/asset_inventory.json).

## 1. 3D Models (glTF 2.0 Binary `.glb` — 9 files, 108 KB total)

All 9 `.glb` models are procedurally generated original assets created by `tools/assets/generate_3d_assets.py` (pure Python stdlib, zero external binary downloads). Each file conforms to glTF 2.0 (`version = 2`), passes `GlbAssetLoader.parse(...)` in unit tests, and is bundled in `app/src/main/assets/models/`.

| Asset File | Category | Bytes | Vertices | Triangles | Purpose |
| --- | --- | ---: | ---: | ---: | --- |
| `app/src/main/assets/models/adam_hero.glb` | character | 17,832 | 453 | 360 | Protagonist Adam (hooded cloak, dark armor, violet chest gem) |
| `app/src/main/assets/models/prison_guard.glb` | character | 14,652 | 357 | 340 | Black Prison patrolling guard with spear |
| `app/src/main/assets/models/warden_boss.glb` | character | 15,152 | 369 | 360 | Chapter 1 Boss — Warden of Chains |
| `app/src/main/assets/models/brazier.glb` | prop | 5,600 | 120 | 100 | Courtyard & staircase iron brazier |
| `app/src/main/assets/models/wooden_crate.glb` | prop | 5,384 | 120 | 60 | Prison courtyard weathered wooden crate |
| `app/src/main/assets/models/iron_cage.glb` | environment | 23,652 | 608 | 504 | Iron cell cage prop |
| `app/src/main/assets/models/knight_statue.glb` | environment | 13,648 | 333 | 300 | Twin courtyard sentinel statues |
| `app/src/main/assets/models/prison_arch_gate.glb` | environment | 5,392 | 120 | 60 | Eastern gothic portal arch |
| `app/src/main/assets/models/shadow_sword.glb` | weapon | 6,808 | 147 | 152 | Adam's violet-runed greatsword |

> Note: The real-time OpenGL ES renderer (`ShadowWorld3DRenderer.kt`) renders articulated 3D character meshes, procedural PBR-inspired textures, and world geometry directly while validating/loading the bundled `.glb` assets via `GlbAssetLoader.kt` (ready for drop-in Blender/Mixamo `.glb` replacements).

## 2. 2D Artwork & UI Portrait

| Asset File | Format | Source |
| --- | --- | --- |
| `app/src/main/res/drawable/img_adam_portrait.png` | PNG (256×256, 97,310 bytes) | Cropped from the project's user-supplied Adam character turnaround sheet |
| `app/src/main/res/drawable/img_main_menu_bg.jpg` | JPEG | Project main menu gothic castle background |
| `app/src/main/res/drawable/img_launcher_crest.jpg` | JPEG | Project adaptive launcher crest art |

## 3. UI & Gameplay HUD Vector Icons (29 SVG + 29 Android VectorDrawable XML)

- Source SVGs: `assets/ui/icons/*.svg` (29 files)
- Android VectorDrawables: `feature/gameplay/src/main/res/drawable/ic_*.xml` (29 files)
- Includes main menu navigation icons plus 12 TPS HUD icons (`ic_attack`, `ic_block`, `ic_dodge`, `ic_stealth`, `ic_shadow_dash`, `ic_shadow_strike`, `ic_potion`, `ic_compass`, `ic_health`, `ic_mana`, `ic_map`, `ic_settings`).

## 4. Audio Assets (20 bundled `.wav` stems)

20 original/bundled WAV files located under the project's Android resources covering dynamic music (prison, stealth, combat, boss, escape, crypt, cloak reveal), weather/environmental ambience (prison drone, rain storm, dark crypt, drowned mines), and combat/UI SFX (sword swing/hit, shadow magic, footsteps, UI select).

## 5. Typography (3 local `.ttf` fonts)

| File | Usage |
| --- | --- |
| `app/src/main/res/font/amiri.ttf` | Arabic gothic display & serif UI headings (RTL default) |
| `app/src/main/res/font/cairo.ttf` | Arabic clean body text & HUD labels |
| `app/src/main/res/font/cinzel.ttf` | Latin dark-fantasy display & title text |
