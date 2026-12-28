# Character animation and cinematic asset pipeline

## Character requirements
Each playable or major character should be supplied as a rigged GLB with a consistent skeleton, PBR materials and named clips.

Recommended clips:
- `Idle`, `Walk`, `Run`, `Sprint`, `TurnLeft`, `TurnRight`
- `Attack_01`, `Attack_02`, `HeavyAttack`, `Block`, `Parry`, `Dodge`
- `Hit_Front`, `Hit_Back`, `Knockdown`, `GetUp`, `Death`
- `Ability_ShadowDash`, `Ability_ShadowBind`, `Ability_Eclipse`

## Production steps
1. Create or license the character in Blender or another DCC tool.
2. Rig and skin the model; keep the root and bone names consistent across characters.
3. Retarget motion-captured or Mixamo animations, then review foot sliding, weapon grip and root motion.
4. Export GLB with embedded textures and animation clips.
5. Test the model in the SceneView sample viewer before adding it to the game.
6. Put the file under `app/src/main/assets/models/characters/` and update the model path.
7. Set the `ModelNode` `animationName` to the chosen clip and switch between states from the gameplay state machine.

## Cinematic shots
`CinematicDirector.kt` contains opening camera-shot presets. Final cinematics should add authored character blocking, facial animation, audio timing, subtitle cues, camera easing and transitions. The current letterbox and camera presets are a prototype, not a complete cinematic editor.

## Performance checklist
- Use 1K/2K textures for mobile unless a close-up truly needs more.
- Prefer KTX2/Basis compressed textures and mesh compression when validated by the runtime pipeline.
- Add LOD meshes and reduce draw calls by merging static environment geometry.
- Avoid excessive transparent materials and dynamic shadow-casting lights.
- Profile thermal throttling and memory on real devices, not only in an emulator.


## Runtime state and validation currently in repository

`:core:animation` contains `AnimationGraph`, a deterministic locomotion/action state-transition and cross-fade intent layer. It validates allowed transitions and blend timing but does not supply motion clips, retarget rigs or perform IK. Each character has a JSON animation manifest and the central `production/animations/animation-library.json` lists reusable sets. Empty source files/skeleton references are deliberately marked pending. `tools/validate_assets.py` checks missing clip files, clip timing metadata and character manifest references.

`tools/blender/export_character.py` exports a reviewed Blender mesh+armature+UV scene to a new GLB path without overwriting the original source. It does not author the rig, skin weights, facial rig, animation or LOD; these require DCC artist work.
