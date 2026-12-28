# Character Bible and Production Roster

## Character design rules

Every major character gets a distinct silhouette, head/face design, palette, costume language, body proportions, personality, voice profile, faction, combat identity and authored animation set. Never use a recolor of Adam as a final version of another character.

## Registry

The JSON source of truth is `production/characters/character-registry.json`. Each entry links animation, facial, voice and equipment manifests. Null paths are intentional production gaps and must stay visible until verified files exist.

| Character ID | Name / role | Narrative & gameplay identity | Production status |
|---|---|---|---|
| `protagonist_001` | Adam, playable heir | Agile, defensive shadow fighter; seeks the reason for his imprisonment | Low-poly blockout GLB only; no production rig |
| `father_001` | Darius, king / final antagonist | Absolute shadow authority, command and arena control | Manifest only; model/rig/voice not created |
| `brother_azran_001` | Azran, elder brother | Crownfire Legion commander; aggressive pressure and fire-control style | Manifest only |
| `brother_kael_001` | Kael, younger brother | Relic scholar; traps, illusions and controlled space | Manifest only |
| `mira_001` | Mira, archive keeper | Knowledge broker; reveals clues at a personal cost | Manifest only |
| `layan_001` | Layan, scout / relic hunter | Independent infiltrator with her own agenda | Manifest only |
| `prison_guard_001` | Prison guard | Standard patrol and detection test enemy | Low-poly blockout GLB only; no production rig |

## Character art targets (budgets, not measured assets)

| Asset tier | Triangle target | Texture target | Material slots | Rig target |
|---|---:|---|---:|---:|
| Hero / boss LOD0 | 35k–45k | two 2K sets on high devices; scaled down on mobile | ≤4 | ≤90 deform bones before facial extras |
| Named NPC LOD0 | 20k–30k | one or two 2K sets | ≤4 | ≤80 |
| Standard humanoid | 12k–20k | one 1K–2K set | ≤3 | shared humanoid skeleton |
| Distant LOD | 2k–8k | 512–1K | ≤2 | reduced update frequency |

These are starting budgets for profiling, not measured current polygon/texture counts. Actual exports must record triangle count, bones, material count, texture dimensions and GPU memory estimate in their metadata.

## Required production deliverables per major character

Editable `.blend` source, high-poly sculpt, game-ready retopology, UVs, baked PBR textures, rig/skin weights, facial controls where practical, named animation actions, LOD0/1/2, GLB export, preview renders and updated registry paths. Keep source and runtime exports in separate directories. No character is `READY` merely because a blockout GLB exists.
