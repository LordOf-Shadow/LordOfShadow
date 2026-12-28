# Third-party libraries and asset licensing

## Runtime and build dependencies

- SceneView `4.83.0` — Android/Compose 3D scene graph over Filament; Apache-2.0.
- Google Filament — renderer consumed through SceneView; Apache-2.0.
- Kotlin, Kotlin Coroutines, Jetpack Compose and AndroidX libraries (AppCompat, DataStore, Media3, Core) — Apache-2.0 family; preserve the exact notices from the resolved release graph.
- Android Gradle Plugin and Gradle are developer/build tools and are not game art/content; use their own license terms.

Dependencies are referenced through Gradle and are downloaded during sync; they are not vendored into the project archive.

## Bundled original assets

The current GLB blockouts and WAV effects/music were created for this project. These are prototype-level original assets, not third-party ripped assets. The GLB models are low-detail, unrigged blockouts. The WAV tracks are prototype generated recordings and not a finished professional score or dialogue cast.

Audio files currently bundled in `core/audio/src/main/res/raw/`:
`boss_theme`, `cloak_reveal_theme`, `combat_theme`, `drowned_mines`, `escape_theme`, `exploration_theme`, `footstep_stone`, `forest_night`, `frozen_wind`, `menu_theme`, `prison_drone`, `prison_theme`, `rain_storm`, `shadow_magic`, `stealth_theme`, `sword_hit`, `sword_swing`, `ui_select`.

## External source review

See `ASSET_SOURCES.md` and `LICENSE_AUDIT.md`. The exact individual file license must be recorded before download. No third-party asset packs have been imported into this project milestone.

## Import record requirements

For each external asset, record creator, exact source page, file URL if permitted, exact license and version, license URL, attribution, allowed commercial usage, redistribution limits, changes, download date and SHA-256. Preserve license/readme/credit documents beside the asset. The download script refuses an unreviewed asset and refuses to overwrite an existing destination.
