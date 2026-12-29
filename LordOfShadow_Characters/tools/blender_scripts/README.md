# Blender 4.x Character Refinement Guide — LORD OF SHADOW

Because Blender (`bpy`) is not installed inside the cloud build container, these scripts are prepared for local artist workstations running **Blender 4.0+**.

## Recommended Open-Source Workflow
1. **Base Human Sculpting**: Import the generated `characters/<id>/model/<id>_lod0.glb` as proportional blockout + rig template, or pair with **MPFB2 / MakeHuman** (`https://github.com/makehumancommunity/mpfb2`).
2. **Rigify Upgrade**: Run `run_pipeline.py` to load the GLB, connect Principled BSDF PBR maps from `textures/`, and save `<id>_master.blend`.
3. **Animation Retargeting**: Retarget **Mixamo** / **Bulletproof-Retarget** / **toyxyz-blender-retargeter** clips onto the 40-bone humanoid hierarchy (verify license per clip before shipping).
4. **Cloth Physics & Hair Cards**: Enable Blender Cloth simulation on `Cloak_And_Outer_Robe` (pinning shoulder vertex group) and upgrade `Hair_Layered_Locks` to alpha-cutout anisotropic hair cards.
5. **Cycles Turntable Renders & Re-export**: Export updated `LOD0/LOD1/LOD2` `.glb` files back into `app/src/main/assets/models/characters/` and re-run:
   ```bash
   python3 LordOfShadow_Characters/tools/validation/validate_characters.py
   ```

## Command
```bash
blender --background --python LordOfShadow_Characters/tools/blender_scripts/run_pipeline.py -- \
  --character blue_sorceress --samples 64 --export-lods
```
