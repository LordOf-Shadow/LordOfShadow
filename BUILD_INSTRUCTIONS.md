# Build Instructions

## Required developer environment

- Android Studio with Android SDK Platform 37 and Build Tools 37.0.0.
- JDK 21 (set `JAVA_HOME` to the JDK 21 installation).
- Git and Python 3.10+.
- Network access to Google Maven, Maven Central, Gradle distribution host and the Android SDK package repositories on first sync.

The project pins AGP 9.4.1, Kotlin 2.5.0, Gradle 9.8.1 and SceneView 4.83.0. See `GITHUB_RESEARCH.md` before changing versions.

## Android Studio

1. Extract the project ZIP and open the root directory (the folder containing `settings.gradle.kts`).
2. Configure Gradle JDK 21.
3. Install Android SDK Platform 37 and Build Tools 37.0.0 through SDK Manager.
4. Sync Gradle and wait for the AndroidX/Maven dependencies to resolve.
5. Select the `app` configuration and run on an Android API 24+ device/emulator in landscape orientation.

## Command line

```bash
python3 tools/validate_assets.py
./scripts/run_gameplay_smoke.sh
./scripts/run_core_systems_smoke.sh
./gradlew --version
./gradlew :core:common:test :core:engine:test :core:input:test :data:test :core:physics:test :core:ai:test :core:animation:test :core:assets:test :domain:test
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

Debug APK output, when built successfully, is under `app/build/outputs/apk/debug/`.

## GitHub Actions

Workflow: `.github/workflows/android-ci.yml`. It sets up Temurin JDK 21, Android SDK 37, validates production manifests, runs the standalone gameplay smoke test, runs JVM tests and assembles debug and unsigned release APKs. Both APKs are uploaded as a workflow artifact. The workflow has been authored but must execute in GitHub before it can be considered a verified green CI run.

## Known environment limitation

In the preparation environment, `./gradlew` could not download Gradle because DNS lookup for `services.gradle.org` failed. No APK or Gradle build result is claimed. Run the commands above on an environment with network access; fix the errors surfaced by Gradle/CI before declaring the build green.
