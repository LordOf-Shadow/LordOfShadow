# Asset Licenses — LORD OF SHADOW (CinematicLife)

## Procedural 3D Models (`.glb`)
- **Files**: All 9 `.glb` files in `app/src/main/assets/models/` (`adam_hero.glb`, `prison_guard.glb`, `warden_boss.glb`, `brazier.glb`, `wooden_crate.glb`, `iron_cage.glb`, `knight_statue.glb`, `prison_arch_gate.glb`, `shadow_sword.glb`)
- **Generator**: `tools/assets/generate_3d_assets.py` (original project code)
- **License**: `CC0-1.0` (Original Project Asset)
- **Attribution Required**: None

## HUD Portrait & Key Art
- `app/src/main/res/drawable/img_adam_portrait.png` — derived from the project's user-supplied Adam turnaround sheet (`Project-owned user reference`).
- `app/src/main/res/drawable/img_main_menu_bg.jpg` and `app/src/main/res/drawable/img_launcher_crest.jpg` — project-bundled artwork.

## UI & HUD Vector Icons
- All 29 SVG files (`assets/ui/icons/*.svg`) and 29 matching Android VectorDrawables (`feature/gameplay/src/main/res/drawable/ic_*.xml`) are original project-authored vector graphics (`CC0-1.0`).

## Audio Assets
- All 20 bundled `.wav` stems are self-contained inside the repository; no external streaming audio URLs or third-party proprietary music libraries are linked.

## Fonts
- `app/src/main/res/font/amiri.ttf` — Amiri (SIL Open Font License 1.1)
- `app/src/main/res/font/cairo.ttf` — Cairo (SIL Open Font License 1.1)
- `app/src/main/res/font/cinzel.ttf` — Cinzel (SIL Open Font License 1.1)

## Runtime Libraries
- Kotlin, AndroidX, Jetpack Compose, Material 3, DataStore, Lifecycle (`Apache-2.0`).
- OpenGL ES 2.0/3.0 is provided natively by the Android OS (`minSdk 24–37`); no proprietary 3D engine runtime license is required.
