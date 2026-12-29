#!/usr/bin/env python3
"""
LORD OF SHADOW — Shared Blender 4.x Asset Production Utilities.

Path:
    tools/blender/common_utils.py

Usage:
    Imported by Blender automation scripts such as tools/blender/build_adam.py:
        import sys
        from pathlib import Path
        sys.path.insert(0, str(Path(__file__).resolve().parent))
        import common_utils as cu

Dependencies:
    Blender 4.0+ Python environment (bpy, bmesh, mathutils).

Expected Outputs:
    Reusable helpers for clean metric scene setup, collections, procedural
    Principled BSDF PBR materials, UV unwrapping, origin alignment, collision
    proxies, Decimate LOD0/LOD1/LOD2 generation, .blend saving, and glTF 2.0
    binary (.glb) export aligned to Android OpenGL ES (Y-up, meters).

Error Handling:
    Raises RuntimeError with explicit diagnostics if run outside Blender, if a
    requested mesh has zero faces, or if glTF export fails to produce a file.
"""

from __future__ import annotations

import math
from pathlib import Path
from typing import Dict, Iterable, List, Optional, Sequence, Tuple

try:
    import bmesh
    import bpy
    from mathutils import Euler, Matrix, Vector
except ImportError as exc:
    raise RuntimeError(
        "common_utils.py must be executed inside Blender 4.x: "
        "blender --background --python <script.py>"
    ) from exc


def reset_scene() -> bpy.types.Scene:
    """Reset Blender to a clean empty metric scene (1 unit = 1 meter)."""
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.unit_settings.system = "METRIC"
    scene.unit_settings.scale_length = 1.0
    scene.render.engine = "CYCLES"
    scene.cycles.device = "CPU"
    return scene


def get_or_create_collection(
    name: str,
    parent: Optional[bpy.types.Collection] = None,
) -> bpy.types.Collection:
    """Return an existing collection or create and link it under parent/scene."""
    col = bpy.data.collections.get(name)
    if col is None:
        col = bpy.data.collections.new(name)
        target = parent if parent is not None else bpy.context.scene.collection
        target.children.link(col)
    return col


def link_object_exclusively(obj: bpy.types.Object, col: bpy.types.Collection) -> None:
    """Move obj so it belongs only to the specified collection."""
    for existing in list(obj.users_collection):
        existing.objects.unlink(obj)
    col.objects.link(obj)


def create_pbr_material(
    name: str,
    base_color: Tuple[float, float, float, float] = (0.2, 0.2, 0.22, 1.0),
    metallic: float = 0.0,
    roughness: float = 0.6,
    emissive: Tuple[float, float, float] = (0.0, 0.0, 0.0),
    emissive_strength: float = 1.0,
    alpha: float = 1.0,
    coat_weight: float = 0.0,
    subsurface_weight: float = 0.0,
    textures: Optional[Dict[str, Path]] = None,
) -> bpy.types.Material:
    """
    Create or replace a glTF 2.0-friendly Principled BSDF PBR material.

    Optional textures dict keys:
        basecolor, roughness, metallic, normal, emissive
    """
    mat = bpy.data.materials.get(name) or bpy.data.materials.new(name=name)
    mat.use_nodes = True
    nt = mat.node_tree
    nt.nodes.clear()

    out_node = nt.nodes.new("ShaderNodeOutputMaterial")
    out_node.location = (400, 0)

    bsdf = nt.nodes.new("ShaderNodeBsdfPrincipled")
    bsdf.location = (80, 0)
    nt.links.new(bsdf.outputs["BSDF"], out_node.inputs["Surface"])

    bsdf.inputs["Base Color"].default_value = base_color
    bsdf.inputs["Metallic"].default_value = max(0.0, min(1.0, metallic))
    bsdf.inputs["Roughness"].default_value = max(0.0, min(1.0, roughness))
    if "Alpha" in bsdf.inputs:
        bsdf.inputs["Alpha"].default_value = max(0.0, min(1.0, alpha))
    if alpha < 0.999 and hasattr(mat, "blend_method"):
        mat.blend_method = "BLEND"

    if any(c > 0.001 for c in emissive):
        if "Emission Color" in bsdf.inputs:
            bsdf.inputs["Emission Color"].default_value = (*emissive, 1.0)
        if "Emission Strength" in bsdf.inputs:
            bsdf.inputs["Emission Strength"].default_value = emissive_strength

    if coat_weight > 0.0 and "Coat Weight" in bsdf.inputs:
        bsdf.inputs["Coat Weight"].default_value = min(1.0, coat_weight)
    if subsurface_weight > 0.0 and "Subsurface Weight" in bsdf.inputs:
        bsdf.inputs["Subsurface Weight"].default_value = min(1.0, subsurface_weight)

    if textures:
        _attach_texture_nodes(nt, bsdf, textures)

    return mat


def _attach_texture_nodes(
    nt: bpy.types.NodeTree,
    bsdf: bpy.types.Node,
    textures: Dict[str, Path],
) -> None:
    y_off = 220
    for key, path in textures.items():
        if not path.exists():
            continue
        img = bpy.data.images.load(str(path), check_existing=True)
        tex = nt.nodes.new("ShaderNodeTexImage")
        tex.image = img
        tex.location = (-360, y_off)
        y_off -= 260

        if key == "basecolor":
            img.colorspace_settings.name = "sRGB"
            nt.links.new(tex.outputs["Color"], bsdf.inputs["Base Color"])
        elif key == "roughness":
            img.colorspace_settings.name = "Non-Color"
            nt.links.new(tex.outputs["Color"], bsdf.inputs["Roughness"])
        elif key == "metallic":
            img.colorspace_settings.name = "Non-Color"
            nt.links.new(tex.outputs["Color"], bsdf.inputs["Metallic"])
        elif key == "emissive" and "Emission Color" in bsdf.inputs:
            img.colorspace_settings.name = "sRGB"
            nt.links.new(tex.outputs["Color"], bsdf.inputs["Emission Color"])
        elif key == "normal":
            img.colorspace_settings.name = "Non-Color"
            nmap = nt.nodes.new("ShaderNodeNormalMap")
            nmap.location = (-120, tex.location[1])
            nt.links.new(tex.outputs["Color"], nmap.inputs["Color"])
            nt.links.new(nmap.outputs["Normal"], bsdf.inputs["Normal"])


def set_smooth_shading(obj: bpy.types.Object) -> None:
    """Apply smooth shading to all polygons on a mesh object."""
    if obj.type != "MESH" or obj.data is None:
        return
    mesh = obj.data
    mesh.polygons.foreach_set("use_smooth", [True] * len(mesh.polygons))
    mesh.update()


def assign_material(obj: bpy.types.Object, mat: bpy.types.Material) -> None:
    """Assign a single primary material to a mesh object."""
    if obj.type != "MESH":
        return
    if len(obj.data.materials) == 0:
        obj.data.materials.append(mat)
    else:
        obj.data.materials[0] = mat


def apply_transforms(objs: Sequence[bpy.types.Object]) -> None:
    """Apply location, rotation, and scale cleanly to mesh objects."""
    mesh_objs = [o for o in objs if o.type == "MESH"]
    if not mesh_objs:
        return
    bpy.ops.object.select_all(action="DESELECT")
    for obj in mesh_objs:
        obj.select_set(True)
    bpy.context.view_layer.objects.active = mesh_objs[0]
    bpy.ops.object.transform_apply(location=False, rotation=True, scale=True)


def auto_uv_unwrap(obj: bpy.types.Object, angle_limit_deg: float = 66.0, island_margin: float = 0.015) -> None:
    """Generate clean non-overlapping UVMap coordinates using Smart UV Project."""
    if obj.type != "MESH" or len(obj.data.polygons) == 0:
        return
    if "UVMap" not in obj.data.uv_layers:
        obj.data.uv_layers.new(name="UVMap")
    obj.data.uv_layers.active = obj.data.uv_layers["UVMap"]

    bpy.ops.object.select_all(action="DESELECT")
    obj.select_set(True)
    bpy.context.view_layer.objects.active = obj
    bpy.ops.object.mode_set(mode="EDIT")
    bpy.ops.mesh.select_all(action="SELECT")
    bpy.ops.uv.smart_project(
        angle_limit=math.radians(angle_limit_deg),
        island_margin=island_margin,
        area_weight=0.0,
        correct_aspect=True,
        scale_to_bounds=False,
    )
    bpy.ops.object.mode_set(mode="OBJECT")


def ground_objects_to_z0(objs: Sequence[bpy.types.Object]) -> float:
    """Shift a hierarchy of mesh objects vertically so the lowest world vertex rests at Z=0."""
    mesh_objs = [o for o in objs if o.type == "MESH"]
    if not mesh_objs:
        return 0.0
    min_z = float("inf")
    for obj in mesh_objs:
        for corner in obj.bound_box:
            world_pt = obj.matrix_world @ Vector(corner)
            min_z = min(min_z, world_pt.z)
    if math.isfinite(min_z) and abs(min_z) > 1e-6:
        for obj in mesh_objs:
            if obj.parent is None:
                obj.location.z -= min_z
        bpy.context.view_layer.update()
    return min_z


def join_objects(objs: Sequence[bpy.types.Object], name: str, collection: bpy.types.Collection) -> bpy.types.Object:
    """Duplicate-free join of mesh objects preserving material slots."""
    mesh_objs = [o for o in objs if o.type == "MESH"]
    if not mesh_objs:
        raise RuntimeError(f"Cannot join empty object list for '{name}'")
    bpy.ops.object.select_all(action="DESELECT")
    for obj in mesh_objs:
        obj.select_set(True)
    bpy.context.view_layer.objects.active = mesh_objs[0]
    if len(mesh_objs) > 1:
        bpy.ops.object.join()
    joined = bpy.context.view_layer.objects.active
    joined.name = name
    joined.data.name = f"{name}_Mesh"
    link_object_exclusively(joined, collection)
    return joined


def duplicate_with_decimate(
    source_obj: bpy.types.Object,
    name: str,
    ratio: float,
    collection: bpy.types.Collection,
) -> bpy.types.Object:
    """Create a decimated LOD copy of a mesh object without modifying source_obj."""
    if source_obj.type != "MESH":
        raise RuntimeError(f"Expected MESH object for LOD decimation, got {source_obj.type}")
    dup = source_obj.copy()
    dup.data = source_obj.data.copy()
    dup.name = name
    dup.data.name = f"{name}_Mesh"
    link_object_exclusively(dup, collection)

    mod = dup.modifiers.new(name=f"Decimate_{name}", type="DECIMATE")
    mod.decimate_type = "COLLAPSE"
    mod.ratio = max(0.05, min(1.0, ratio))
    mod.use_collapse_triangulate = True

    bpy.ops.object.select_all(action="DESELECT")
    dup.select_set(True)
    bpy.context.view_layer.objects.active = dup
    bpy.ops.object.modifier_apply(modifier=mod.name)
    return dup


def create_collision_capsule_proxy(
    name: str,
    radius: float,
    height: float,
    collection: bpy.types.Collection,
    segments: int = 12,
) -> bpy.types.Object:
    """Create a lightweight closed collision proxy cylinder/capsule centered at Z=[0, height]."""
    bm = bmesh.new()
    bmesh.ops.create_cone(
        bm,
        cap_ends=True,
        cap_tris=True,
        segments=segments,
        radius1=radius,
        radius2=radius,
        depth=max(0.1, height),
        matrix=Matrix.Translation((0.0, 0.0, height * 0.5)),
    )
    mesh = bpy.data.meshes.new(f"{name}_Mesh")
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    obj.display_type = "WIRE"
    link_object_exclusively(obj, collection)
    return obj


def count_mesh_stats(obj: bpy.types.Object) -> Tuple[int, int]:
    """Return (vertex_count, triangle_count) using triangulated polygon evaluation."""
    if obj.type != "MESH" or obj.data is None:
        return 0, 0
    mesh = obj.data
    mesh.calc_loop_triangles()
    return len(mesh.vertices), len(mesh.loop_triangles)


def setup_studio_lighting(scene: bpy.types.Scene) -> None:
    """Configure a clean 3-point dark fantasy studio lighting rig for inspection renders."""
    world = bpy.data.worlds.new("LordOfShadow_Studio")
    scene.world = world
    world.use_nodes = True
    bg = world.node_tree.nodes.get("Background")
    if bg:
        bg.inputs[0].default_value = (0.035, 0.028, 0.055, 1.0)
        bg.inputs[1].default_value = 0.65

    specs = [
        ("Key_Moonlight", (2.6, -3.0, 2.8), 180.0, (0.94, 0.96, 1.0), 1.6),
        ("Fill_Cool", (-2.4, -2.0, 1.7), 65.0, (0.72, 0.78, 0.95), 1.8),
        ("Rim_ShadowViolet", (-1.0, 2.8, 2.4), 160.0, (0.64, 0.36, 1.0), 1.5),
    ]
    light_col = get_or_create_collection("Studio_Lighting")
    for name, loc, energy, color, size in specs:
        ldata = bpy.data.lights.new(name=name, type="AREA")
        ldata.energy = energy
        ldata.color = color
        ldata.size = size
        lobj = bpy.data.objects.new(name=name, object_data=ldata)
        lobj.location = loc
        direction = Vector((0.0, 0.0, 1.0)) - Vector(loc)
        lobj.rotation_euler = direction.to_track_quat("-Z", "Y").to_euler()
        link_object_exclusively(lobj, light_col)


def export_glb(
    objects: Sequence[bpy.types.Object],
    output_path: Path,
    export_animations: bool = True,
    export_skins: bool = True,
    export_texcoords: bool = True,
    export_normals: bool = True,
    export_materials: str = "EXPORT",
    export_triangulate: bool = True,
) -> Path:
    """
    Export selected objects to a Y-up glTF 2.0 binary (.glb) optimized for Android.
    """
    if not objects:
        raise RuntimeError(f"No objects specified for GLB export: {output_path}")

    output_path.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.object.select_all(action="DESELECT")
    for obj in objects:
        obj.select_set(True)
    bpy.context.view_layer.objects.active = objects[0]

    bpy.ops.export_scene.gltf(
        filepath=str(output_path),
        export_format="GLB",
        use_selection=True,
        export_yup=True,
        export_apply=True,
        export_texcoords=export_texcoords,
        export_normals=export_normals,
        export_materials=export_materials,
        export_skins=export_skins,
        export_animations=export_animations,
        export_force_sampling=export_animations,
        export_triangulate=export_triangulate if "export_triangulate" in bpy.ops.export_scene.gltf.get_rna_type().properties else False,
    )

    if not output_path.exists() or output_path.stat().st_size < 20:
        raise RuntimeError(f"GLB export failed or produced empty file: {output_path}")
    return output_path


def save_blend(output_path: Path) -> Path:
    """Save the current Blender source scene to output_path."""
    output_path.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.wm.save_as_mainfile(filepath=str(output_path))
    return output_path
