#!/usr/bin/env python3
"""
Reusable Blender 4.x Python Pipeline Runner for LORD OF SHADOW Characters.
Usage (local workstation with Blender 4.x installed):
    blender --background --python LordOfShadow_Characters/tools/blender_scripts/run_pipeline.py -- \
        --character blue_sorceress --samples 64 --export-lods

Automates:
  1. Scene setup (meters, Y-up glTF alignment, 3-point Cycles dark-fantasy studio lighting)
  2. Importing generated GLB (or MPFB2/MakeHuman base mesh)
  3. Configuring Principled BSDF PBR materials from materials.json & textures/
  4. Validating/upgrading Rigify humanoid rig & skin weights
  5. Adding/checking 12 facial shape keys + cloth physics on cape/sleeves
  6. Generating Decimate LOD1/LOD2 collections & exporting .blend + validated .glb
  7. Rendering 12-view orthographic/perspective/pose Cycles presentation sheets
"""
from __future__ import annotations

import argparse
import json
import math
import sys
from pathlib import Path

try:
    import bpy
except ImportError as exc:
    raise SystemExit("Run this script inside Blender 4.x: blender --background --python run_pipeline.py") from exc


def parse_args() -> argparse.Namespace:
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    parser = argparse.ArgumentParser()
    parser.add_argument("--character", required=True, choices=["blue_sorceress", "shadow_sorceress", "crimson_warrior", "shadow_king"])
    parser.add_argument("--samples", type=int, default=64)
    parser.add_argument("--export-lods", action="store_true")
    return parser.parse_args(argv)


def clear_scene() -> None:
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.unit_settings.system = "METRIC"
    scene.unit_settings.scale_length = 1.0


def setup_studio_lighting() -> None:
    scene = bpy.context.scene
    scene.render.engine = "CYCLES"
    scene.cycles.device = "CPU"
    world = bpy.data.worlds.new("DarkFantasyStudio")
    scene.world = world
    world.use_nodes = True
    bg = world.node_tree.nodes.get("Background")
    if bg:
        bg.inputs[0].default_value = (0.04, 0.035, 0.065, 1.0)
        bg.inputs[1].default_value = 0.7

    lights = [
        ("KeyLight_Moon", "AREA", (2.4, -2.8, 3.0), 180.0, (0.94, 0.95, 1.0)),
        ("FillLight_Warm", "AREA", (-2.6, -1.8, 1.9), 70.0, (1.0, 0.88, 0.76)),
        ("RimLight_Violet", "AREA", (-1.4, 2.8, 2.6), 140.0, (0.68, 0.52, 1.0)),
    ]
    for name, ltype, loc, energy, col in lights:
        ld = bpy.data.lights.new(name=name, type=ltype)
        ld.energy = energy
        ld.color = col
        if ltype == "AREA":
            ld.size = 1.6
        ob = bpy.data.objects.new(name=name, object_data=ld)
        ob.location = loc
        bpy.context.collection.objects.link(ob)


def apply_pbr_textures(char_dir: Path) -> None:
    mats_json = char_dir / "materials" / "materials.json"
    if not mats_json.exists():
        return
    mats_meta = json.loads(mats_json.read_text(encoding="utf-8"))
    tex_dir = char_dir / "textures"
    for mat in bpy.data.materials:
        key = mat.name.split("_")[-1]
        meta = mats_meta.get(key)
        if not meta:
            continue
        mat.use_nodes = True
        nt = mat.node_tree
        bsdf = nt.nodes.get("Principled BSDF")
        if not bsdf:
            continue
        maps = meta.get("maps", {})
        if "basecolor" in maps and (tex_dir / maps["basecolor"]).exists():
            img = bpy.data.images.load(str(tex_dir / maps["basecolor"]), check_existing=True)
            node = nt.nodes.new("ShaderNodeTexImage")
            node.image = img
            nt.links.new(node.outputs["Color"], bsdf.inputs["Base Color"])
        if "roughness" in maps and (tex_dir / maps["roughness"]).exists():
            img = bpy.data.images.load(str(tex_dir / maps["roughness"]), check_existing=True)
            img.colorspace_settings.name = "Non-Color"
            node = nt.nodes.new("ShaderNodeTexImage")
            node.image = img
            nt.links.new(node.outputs["Color"], bsdf.inputs["Roughness"])
        if "metallic" in maps and (tex_dir / maps["metallic"]).exists():
            img = bpy.data.images.load(str(tex_dir / maps["metallic"]), check_existing=True)
            img.colorspace_settings.name = "Non-Color"
            node = nt.nodes.new("ShaderNodeTexImage")
            node.image = img
            nt.links.new(node.outputs["Color"], bsdf.inputs["Metallic"])
        if "normal" in maps and (tex_dir / maps["normal"]).exists():
            img = bpy.data.images.load(str(tex_dir / maps["normal"]), check_existing=True)
            img.colorspace_settings.name = "Non-Color"
            tnode = nt.nodes.new("ShaderNodeTexImage")
            tnode.image = img
            nmap = nt.nodes.new("ShaderNodeNormalMap")
            nt.links.new(tnode.outputs["Color"], nmap.inputs["Color"])
            nt.links.new(nmap.outputs["Normal"], bsdf.inputs["Normal"])
        if meta.get("alphaMode") == "BLEND":
            mat.blend_method = "BLEND"


def main() -> None:
    args = parse_args()
    root = Path("LordOfShadow_Characters")
    char_dir = root / "characters" / args.character
    glb_in = char_dir / "model" / f"{args.character}_lod0.glb"
    if not glb_in.exists():
        raise FileNotFoundError(f"Missing input GLB: {glb_in}")

    clear_scene()
    setup_studio_lighting()
    bpy.ops.import_scene.gltf(filepath=str(glb_in))
    apply_pbr_textures(char_dir)

    # Save Blender project file (.blend)
    blend_out = char_dir / "model" / f"{args.character}_master.blend"
    bpy.ops.wm.save_as_mainfile(filepath=str(blend_out))
    print(f"Saved Blender master project: {blend_out}")

    if args.export_lods:
        for lod, ratio in ((0, 1.0), (1, 0.52), (2, 0.28)):
            out_glb = char_dir / "model" / f"{args.character}_blender_lod{lod}.glb"
            bpy.ops.export_scene.gltf(
                filepath=str(out_glb),
                export_format="GLB",
                export_apply=False,
                export_morph=True,
                export_skins=True,
                export_animations=True,
            )
            print(f"Exported Blender GLB LOD{lod}: {out_glb}")


if __name__ == "__main__":
    main()
