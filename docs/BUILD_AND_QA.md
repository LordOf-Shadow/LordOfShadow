# Build & QA Status

## Toolchain declared in the project

- Android Gradle Plugin 9.4.1
- Kotlin Compose plugin 2.5.0
- Gradle wrapper 9.8.1
- JDK 21
- compileSdk 37 / minSdk 24
- SceneView 4.83.0
- AndroidX Media3 1.11.2

SceneView 4.83.0 documents Android API 24+, compileSdk 37, Kotlin 2.3+ and JDK 21. The repository pins AGP 9.4.1 / Kotlin 2.5.0 / Gradle 9.8.1; this compatibility intersection is researched but still requires a CI build to verify end-to-end. This is a compatibility floor, not proof of an end-to-end build on every Android Studio release.

## Validation in this work session

- Pure Kotlin gameplay, collision, perception, ability, frame-clock, input-mapper and content-repository sources: compiled with `kotlinc`.
- Full prison escape -> sanctum -> three runes -> cloak progression: simulated successfully.
- Reproducible SDK-free smoke command: `./scripts/run_gameplay_smoke.sh` and `./scripts/run_core_systems_smoke.sh` (require a local Kotlin compiler).
- Saved checkpoint export and restore after mission completion: simulated successfully.
- Android Gradle APK assembly: **not verified** in this environment (Gradle distribution download failed due DNS/network restrictions).
- Physical Android GPU/rendering, touch latency, battery and thermal performance: **not tested**.

## Next mandatory QA on Android Studio / hardware

1. Install JDK 21 and Android SDK Platform 37. Run `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug`.
2. Resolve any local toolchain or renderer API errors, then launch on at least one arm64 Android device with OpenGL ES 3.
3. Verify touch joystick, camera drag, Compose HUD layering, mission progression, DataStore continue, lifecycle audio pause/resume and app rotation lock.
4. Record GPU frame time, CPU frame time, memory, thermal status and battery draw at Low/Medium/High/Ultra and 30/60/90/120 preferences.
5. Test 16 KB page-size compatibility for all packaged native libraries before Play distribution.
6. Test each language and RTL text size on small and large landscape screens.
