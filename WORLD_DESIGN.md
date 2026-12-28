# World Design

## World structure

The target world is a connected dark-fantasy realm, but the initial release foundation is organized as streaming regions rather than one monolithic scene. Each region receives a source scene, optimized scene, terrain, modular buildings, props, vegetation, materials/textures, lighting, collision, navigation, ambience, particles, LOD and streaming metadata.

## Regions

| Region ID | Function | Gameplay purpose | Current status |
|---|---|---|---|
| `prison` | prison/citadel undercroft | tutorial, stealth, environmental escape | playable blockout scene |
| `shadow_sanctum` | underground crypt | three-seal traversal and cloak acquisition | playable blockout scene |
| `palace` | royal seat | final infiltration and Darius encounter | planned |
| `capital_city` | markets, roads, guard towers | factions, side missions and investigation | planned |
| `forest` | outer wilderness | pursuit, survival, hidden relic paths | planned |

## Prison production kit

Modular cell wall, barred window, hinged gate, lock plate, corridor wall, arch, floor, stairs, guard post, torch bracket, drain, water leak, bedding, workbench, evidence prop, throwable distraction and interactable key. Each mesh has a collision counterpart; decorative detail must not inflate collision complexity. The current GLBs are blockout assets, not final modular kits.

## Streaming model (planned)

Partition by region and sub-area. Keep a persistent world-state model separate from loaded scene nodes. Load CPU-side manifests and textures asynchronously; instantiate/render on the appropriate graphics thread. Cancel stale loads on region changes, cap concurrent jobs, evict distant LODs and explicitly release Filament resources. Use frustum culling and LOD first; only add occlusion culling after profiling.

## Weather and water

Rain, fog, wind, wetness, dynamic day/night, surface reflections, swim locomotion and underwater sound are future systems. They are not represented as completed by the current particle/rain overlay. Underwater gameplay needs a dedicated movement mode, buoyancy/current model, oxygen or pressure rules if designed, post-processing and audio low-pass filter.
