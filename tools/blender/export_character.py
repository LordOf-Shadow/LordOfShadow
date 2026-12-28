"""Export the active Blender character rig as a GLB without overwriting prior output.

Usage (Blender 4.x):
  blender --background source.blend --python tools/blender/export_character.py -- \
    --output app/src/main/assets/models/characters/adam_lod0.glb

The source .blend is never modified or saved by this script. It verifies that the
scene contains a mesh, an armature and at least one UV layer before export.
"""
from __future__ import annotations
import argparse
import sys
from pathlib import Path
import bpy


def arguments() -> argparse.Namespace:
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", required=True, help="Destination GLB path")
    parser.add_argument("--animations", action="store_true", help="Export authored actions")
    parser.add_argument("--selected-only", action="store_true", help="Export selected objects only")
    return parser.parse_args(argv)


def main() -> None:
    args = arguments()
    output = Path(args.output).expanduser().resolve()
    if output.suffix.lower() != ".glb":
        raise SystemExit("Output must use the .glb extension")
    if output.exists():
        raise SystemExit(f"Refusing to overwrite existing output: {output}")

    objects = list(bpy.context.selected_objects if args.selected_only else bpy.context.scene.objects)
    meshes = [obj for obj in objects if obj.type == "MESH"]
    armatures = [obj for obj in objects if obj.type == "ARMATURE"]
    if not meshes:
        raise SystemExit("No mesh object found in the export scope")
    if not armatures:
        raise SystemExit("No armature found; character export requires an authored rig")
    missing_uv = [obj.name for obj in meshes if len(obj.data.uv_layers) == 0]
    if missing_uv:
        raise SystemExit("Meshes missing UV layers: " + ", ".join(missing_uv))

    output.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.export_scene.gltf(
        filepath=str(output),
        export_format="GLB",
        use_selection=args.selected_only,
        export_skins=True,
        export_animations=args.animations,
        export_morph=True,
        export_apply=True,
        export_texcoords=True,
        export_normals=True,
        export_materials="EXPORT",
        export_image_format="AUTO",
    )
    if not output.is_file() or output.stat().st_size < 20:
        raise SystemExit("Blender did not create a valid-sized GLB output")
    with output.open("rb") as stream:
        if stream.read(4) != b"glTF":
            output.unlink(missing_ok=True)
            raise SystemExit("Output does not have a GLB magic header")
    print(f"Exported {len(meshes)} mesh(es), {len(armatures)} armature(s): {output}")
    print("Next: run Khronos glTF Validator and tools/validate_assets.py")


if __name__ == "__main__":
    main()
