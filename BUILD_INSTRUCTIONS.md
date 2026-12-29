# Build Instructions — LORD OF SHADOW (CinematicLife)

## Requirements
- **JDK**: 21 (Temurin recommended)
- **Gradle Wrapper**: `9.8.1` (always use `./gradlew`, never bare `gradle`)
- **AGP**: `9.4.1`, **Kotlin**: `2.5.0`, **Compose BOM**: `2026.09.00`
- **Android SDK**: `compileSdk 37`, `targetSdk 37`, `minSdk 24`, `build-tools;37.0.0`

## Regenerate 3D `.glb` Assets & Inventory (Optional)
Requires Python 3 (stdlib only, no Blender or external packages needed):
```bash
python3 tools/assets/generate_3d_assets.py
```
This outputs 9 spec-compliant glTF 2.0 `.glb` files into `app/src/main/assets/models/` and updates `reports/asset_inventory.json`.

## Run All Unit Tests
```bash
./gradlew --no-daemon \
  :core:common:test :core:engine:test :core:input:test :core:physics:test \
  :core:ai:test :core:animation:test :core:assets:test \
  :core:graphics:testDebugUnitTest :domain:test :data:test
```
Note: `:core:graphics` is an Android library module, so its JVM test task is `:core:graphics:testDebugUnitTest`.

## Build APKs
```bash
# Debug APK
./gradlew --no-daemon :app:assembleDebug

# Unsigned Release APK (runs lintVitalRelease)
./gradlew --no-daemon :app:assembleRelease
```
Outputs:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release-unsigned.apk`

## GitHub Actions CI
`.github/workflows/android-ci.yml` automatically:
1. Configures Android SDK API 37 + `build-tools;37.0.0`.
2. Cleans stale pre-migration Kotlin files against the canonical 49-file list.
3. Ensures `debug.keystore` exists for debug signing.
4. Runs all JVM unit tests (including `:core:graphics:testDebugUnitTest`).
5. Builds and uploads both Debug APK and unsigned Release APK artifacts.
