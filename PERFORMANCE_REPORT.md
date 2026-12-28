# Performance Report and Budgets

## Measurement status

No Android hardware benchmark, GPU trace, thermal soak test, memory profile or release APK measurement is available for this project handoff. Values below are **initial engineering budgets**, not measured results. The CI workflow builds a debug APK when CI has dependency access; it does not certify device performance.

## Initial asset budgets

| Metric | Low | Medium | High | Ultra |
|---|---:|---:|---:|---:|
| Hero triangles (visible) | 15k–25k | 25k–35k | 35k–45k | 45k target cap |
| Standard NPC triangles | 5k–10k | 8k–14k | 12k–20k | 20k target cap |
| Main character texture set | 1K | 1K–2K | 2K | 2K (select 4K only for close-up cinematic and memory approval) |
| Shadow quality | blob / low | low | medium | high only on capable devices |
| Particle cap (concurrent) | 80 | 160 | 300 | 500 |
| Target frame-rate option | 30 | 30/60 | 60/90 | 60/90/120 where display/device allows |
| View distance | short | medium | long | longest supported |

## Runtime targets (to be measured)

- 30 FPS budget: 33.3 ms/frame.
- 60 FPS budget: 16.7 ms/frame.
- 90 FPS budget: 11.1 ms/frame.
- 120 FPS budget: 8.3 ms/frame.
- Initial memory envelope: aim to keep total game process below 1.2 GB on high-tier devices and scale down texture/resident scene pools for lower tiers. Validate against OS/device class rather than assuming a fixed Android memory class.
- Keep CPU and GPU timing separate; record p50/p95 frame time, thermal state, battery draw, cold-load duration, asset resident bytes and APK/AAB size.

## Profiling procedure

1. Build a signed/profileable release variant.
2. Test at least one lower-midrange, one current midrange and one flagship Android phone.
3. Capture Perfetto system trace and Android GPU Inspector/available vendor GPU counters.
4. Measure cold start, prison scene, guard encounter, crypt, cloak VFX, 10-minute combat load and thermal soak.
5. Record average/p95 frame time, missed frames, Java/native heap, graphics memory, CPU/GPU utilization, battery and thermal throttling.
6. Compare identical scenes/paths across presets; commit measurements with device model, OS, build hash and ambient conditions.

## Current limitations

No world streaming, occlusion culling, full LOD switching, compressed KTX texture pipeline or dynamic resolution controller is claimed complete. The current quality settings choose SceneView render-quality presets and target frame-rate policy only.
