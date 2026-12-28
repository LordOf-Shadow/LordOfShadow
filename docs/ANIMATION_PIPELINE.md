# Character & Animation Production Pipeline

## Required source-to-game pipeline

1. **High-poly source:** model and sculpt the hero, father, siblings, guards and creatures in Blender. Keep separate editable source files.
2. **Game mesh:** retopologize for mobile; remove hidden geometry; keep deformation loops around shoulders, elbows, knees, neck and face. Author LOD0/LOD1/LOD2 meshes.
3. **UV + PBR:** make non-overlapping UVs; bake normal, ambient occlusion and curvature from high-poly to game mesh. Export base color, normal, metallic/roughness and AO. Prefer packed ORM where pipeline supports it.
4. **Rig:** use a humanoid skeleton with consistent bone names and a sensible root/pelvis hierarchy. Add facial bones or blend shapes only where performance allows. Test skin weights in extreme poses.
5. **Animation clips:** author separate clips with consistent naming and frame rates. Required minimum list: `Idle`, `Walk`, `Run`, `Sprint`, `CrouchIdle`, `CrouchWalk`, `JumpStart`, `JumpLoop`, `Land`, `Dodge`, `LightAttack_01`, `LightAttack_02`, `HeavyAttack`, `Block`, `HitFront`, `HitBack`, `Interact`, `StealthTakedown`, `Death`, `Victory`, `DialogueIdle`, `Swim`, `Dive`, `Climb`.
6. **Export:** apply transforms, use glTF 2.0 skinning/animation, embed textures into `.glb`, preserve animation names, export only required actions. Validate with Khronos glTF Validator and a SceneView import test.
7. **Runtime:** connect clips to a locomotion/combat state machine with cross-fades. Use root motion only for authored attacks/finishers where collision and displacement are synchronized. Prefer in-place locomotion with controller-driven movement for the current touch-controlled slice.
8. **IK:** add foot placement and hand-target IK only after the base rig and animation clips are stable. Check CPU cost and animation popping on target Android devices.

## Current bundled model status

| File | Purpose | Rig | Animation | Quality status |
|---|---|---|---|---|
| `adam_blockout.glb` | Player visual placeholder | No | No | Simple blockout mannequin |
| `guard_blockout.glb` | Prison guard placeholder | No | No | Armor blockout |
| `prison_corridor.glb` | Prison environment | N/A | No | Procedural low-poly corridor |
| `cell_gate.glb` | Gate prop | N/A | No | Static gate mesh, currently hidden when unlocked |
| `shadow_sanctum.glb` | Crypt/altar test space | N/A | No | Procedural environment blockout |
| `shadow_cloak.glb` | Cloak visual placeholder | No | No | Static draped mesh; no cloth simulation |

`ModelNode(autoAnimate = true)` does not synthesize animation. It can play authored animations when a GLB contains supported animation clips; the current blockout models do not contain those clips.
