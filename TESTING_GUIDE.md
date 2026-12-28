# Testing Guide

## Fast tests (no emulator)

```bash
./scripts/run_gameplay_smoke.sh
./scripts/run_core_systems_smoke.sh
python3 tools/validate_assets.py
python3 -m unittest discover -s tools/tests -v
```

Gameplay smoke covers the mission state path and checkpoint round-trip. Core smoke covers frame-delta clamping, joystick normalization/camera mapping, JSON content repository lookup and path-traversal rejection. Asset validation checks structured JSON, IDs/references, GLB headers and exact byte-length, WAV readability/metadata/hash, mission/dialogue/audio-event links and ability registry completeness. Python pipeline tests verify archive traversal protection and duplicate detection.

## JVM unit tests

```bash
./gradlew :core:common:test :core:engine:test :core:input:test :data:test :core:physics:test :core:ai:test :core:animation:test :core:assets:test :domain:test
```

Tests are located beside source in each module's `src/test` tree.

## Strict content gate

```bash
python3 tools/validate_assets.py --strict-production
```

This should remain red until required art/rig/animation/voice/environment deliverables are truly produced. Do not remove pending status to make the build green.

## Android integration checks

After a successful Gradle build, test: cold app launch; landscape/full-screen handling; app background/resume during music; audio focus loss; touch movement and camera gestures; model load failures; checkpoint save/restore; switching prison and crypt; low-memory behavior; screen-density layouts; Arabic RTL; locale switching; app process death; and low-end device quality presets.

## Physical device matrix

At minimum: low-midrange Android with 4 GB RAM, midrange Android with 6–8 GB RAM and a flagship device. Record model, SoC, GPU, OS/API, refresh rate, memory and thermal state with every performance result. Capture Perfetto traces for both cold load and a repeatable gameplay path.

## Failure reporting

Attach Gradle version, JDK version, SDK packages, full error log, device model and commit hash. Distinguish compilation failure from runtime crash, missing art asset, degraded performance and unsupported device configuration.
