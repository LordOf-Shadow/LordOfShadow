# Playable Vertical Slice — Prison Escape & Shadow Cloak Trial

## What is implemented

The first chapter is a deterministic, playable mission with a Kotlin gameplay state machine:

1. Locate a broken-metal shard near the cot.
2. Throw it at a pipe to make a noise and pull the guard away.
3. Crouch and approach the distracted guard to steal the key.
4. Return to the iron gate and unlock it.
5. Cross the corridor and exit through the drain opening.
6. Explore a small crypt and activate three rune seals.
7. Approach the altar and claim the Shadow Cloak.
8. The first Shadow ability (Dash) becomes available and consumes energy with a cooldown.

The guard patrols between points, reacts to noise, investigates, searches, can detect an exposed player and becomes hostile. The player can also attack the guard; this is a simple close-range health interaction, not a finished combat system.

## Controls

- Left touch joystick: move continuously.
- Drag in the right-side camera area: orbit the third-person camera within the current horizontal range.
- Crouch/stand button: affects movement speed/noise and whether the key can be stolen.
- Interact: collect shard, steal key, unlock gate, activate runes and claim cloak.
- Distract: throw the shard.
- Attack: basic close-range hit.
- Shadow Dash: becomes available only after the cloak is claimed.
- Save: writes the current mission state to DataStore.

## Real implementation versus current asset quality

Implemented in Kotlin: mission progression, guard state machine, perception calculations, noise reaction, stealth conditions, movement bounds, obstacle collision, checkpoints, localization lookup, ability energy/cooldown, adaptive music mood and gameplay sound triggers.

The scene and models are still a prototype quality tier. Adam, the guard, gate, prison, sanctum and cloak are original low-poly blockout GLBs. They are not photorealistic, not fully rigged and contain no authored humanoid skeletal animation clips. The cloak GLB is static; no cloth solver or bone-driven fabric simulation is connected. Rain/fog is a Compose overlay, not a true 3D weather/particle system. The cinematic opening uses a static camera shot and letterbox bars, not motion-captured acting or a pre-rendered video.

## Deliberately out of scope for this slice

- The other nine chapters are design material/preview screens, not playable missions.
- No seamless open-world streaming, navigation mesh or large population simulation.
- No full weapon inventory, combo trees, hitbox windows, ragdolls or boss phase AI.
- No swimming/diving, physically simulated water, dynamic wetness or day/night cycle.
- No voiced dialogue or face rig.
- No production-ready cloth/IK/motion-matching pipeline.
- No tested APK or Play Store build from this environment.

## Acceptance checks performed

The pure Kotlin mission/session classes were compiled with the installed Kotlin compiler and an automated simulation exercised the complete mission route, all three seals, cloak claim and checkpoint serialize/restore. The Android project has not been assembled in this environment because Android SDK/build environment availability is not confirmed; Gradle/SceneView Android compilation must be run in Android Studio on the project's declared toolchain.
