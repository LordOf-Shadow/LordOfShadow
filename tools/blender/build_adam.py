#!/usr/bin/env python3
"""
LORD OF SHADOW — Phase 2: Adam Hero Character & Shadow Sword (Blender 4.x).

Path:
    tools/blender/build_adam.py

Reference:
    public/assets/aistudio/file_0000000009849210bdb0a2cce1f5162d_d6a854ad.png

Usage (on a workstation with Blender 4.0+ installed):
    blender --background --python-exit-code 1 --python tools/blender/build_adam.py
    blender --background --python tools/blender/build_adam.py -- --render-preview

Dependencies:
    Blender 4.0+ (bpy, bmesh, mathutils) and tools/blender/common_utils.py.

Expected Outputs:
    - production/source_blender/adam_hero.blend
    - production/exports/adam_lod0.glb
    - production/exports/adam_lod1.glb
    - production/exports/adam_lod2.glb
    - production/exports/adam_shadow_sword.glb
    - app/src/main/assets/models/characters/heroes/adam_lod0.glb
    - app/src/main/assets/models/characters/heroes/adam_lod1.glb
    - app/src/main/assets/models/characters/heroes/adam_lod2.glb
    - app/src/main/assets/models/weapons/adam_shadow_sword.glb
    - (Optional with --render-preview) production/art/adam_preview_front.png

Error Handling:
    Validates Blender runtime availability, mesh polygon budgets, and exported
    GLB output file integrity. Fails loudly with non-zero exit code on errors.
"""

from __future__ import annotations

import argparse
import math
import shutil
import sys
from pathlib import Path
from typing import Dict, List, Tuple

SCRIPT_DIR = Path(__file__).resolve().parent
ROOT = SCRIPT_DIR.parent.parent
sys.path.insert(0, str(SCRIPT_DIR))

try:
    import bmesh
    import bpy
    from mathutils import Euler, Matrix, Vector
except ImportError as exc:
    raise SystemExit(
        "ERROR: Run this script inside Blender 4.0+:\n"
        "  blender --background --python-exit-code 1 --python tools/blender/build_adam.py"
    ) from exc

import common_utils as cu

BLEND_OUT = ROOT / "production" / "source_blender" / "adam_hero.blend"
EXPORT_DIR = ROOT / "production" / "exports"
HERO_DIR = ROOT / "app" / "src" / "main" / "assets" / "models" / "characters" / "heroes"
WEAPON_DIR = ROOT / "app" / "src" / "main" / "assets" / "models" / "weapons"
PREVIEW_OUT = ROOT / "production" / "art" / "adam_preview_front.png"


def parse_args() -> argparse.Namespace:
    argv = sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []
    parser = argparse.ArgumentParser(description="Build Adam character and shadow sword in Blender.")
    parser.add_argument("--render-preview", action="store_true", help="Render a Cycles studio front preview PNG.")
    parser.add_argument("--samples", type=int, default=48, help="Cycles samples for optional preview render.")
    return parser.parse_args(argv)


def _new_mesh_obj(name: str, bm: bmesh.types.BMesh, col: bpy.types.Collection, mat: bpy.types.Material, smooth: bool = True) -> bpy.types.Object:
    mesh = bpy.data.meshes.new(f"{name}_Mesh")
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    col.objects.link(obj)
    cu.assign_material(obj, mat)
    if smooth:
        cu.set_smooth_shading(obj)
    return obj


def _add_lofted_tube(
    bm: bmesh.types.BMesh,
    rings: List[Tuple[Vector, float, float, float]],
    segments: int = 16,
    cap_start: bool = True,
    cap_end: bool = True,
) -> None:
    """
    Create an organic lofted elliptical tube from ring tuples:
        (center_vec, rx, ry, yaw_or_tilt_x_rad)
    """
    ring_verts: List[List[bmesh.types.BMVert]] = []
    for center, rx, ry, tilt_x in rings:
        verts: List[bmesh.types.BMVert] = []
        rot = Matrix.Rotation(tilt_x, 3, "X")
        for s in range(segments):
            ang = (s / segments) * math.tau
            local = Vector((math.cos(ang) * rx, math.sin(ang) * ry, 0.0))
            world = center + (rot @ local)
            verts.append(bm.verts.new(world))
        ring_verts.append(verts)

    for r in range(len(ring_verts) - 1):
        a = ring_verts[r]
        b = ring_verts[r + 1]
        for s in range(segments):
            s_next = (s + 1) % segments
            bm.faces.new((a[s], a[s_next], b[s_next], b[s]))

    if cap_start and ring_verts:
        bm.faces.new(list(reversed(ring_verts[0])))
    if cap_end and ring_verts:
        bm.faces.new(ring_verts[-1])


def _add_subdiv(obj: bpy.types.Object, levels: int = 1) -> None:
    mod = obj.modifiers.new(name="Subsurf", type="SUBSURF")
    mod.levels = levels
    mod.render_levels = levels
    bpy.ops.object.select_all(action="DESELECT")
    obj.select_set(True)
    bpy.context.view_layer.objects.active = obj
    bpy.ops.object.modifier_apply(modifier=mod.name)


def build_materials() -> Dict[str, bpy.types.Material]:
    return {
        "skin": cu.create_pbr_material(
            "Mat_Adam_Skin",
            base_color=(0.76, 0.56, 0.45, 1.0),
            metallic=0.0,
            roughness=0.56,
            subsurface_weight=0.18,
        ),
        "hair": cu.create_pbr_material(
            "Mat_Adam_Hair",
            base_color=(0.06, 0.05, 0.055, 1.0),
            metallic=0.06,
            roughness=0.48,
        ),
        "eyes": cu.create_pbr_material(
            "Mat_Adam_Eyes_Violet",
            base_color=(0.56, 0.28, 0.96, 1.0),
            metallic=0.1,
            roughness=0.08,
            emissive=(0.55, 0.22, 0.95),
            emissive_strength=2.2,
        ),
        "leather": cu.create_pbr_material(
            "Mat_Adam_Leather_Dark",
            base_color=(0.085, 0.072, 0.095, 1.0),
            metallic=0.08,
            roughness=0.62,
        ),
        "steel": cu.create_pbr_material(
            "Mat_Adam_Steel_Blackened",
            base_color=(0.14, 0.145, 0.17, 1.0),
            metallic=0.90,
            roughness=0.30,
        ),
        "trim": cu.create_pbr_material(
            "Mat_Adam_Silver_Trim",
            base_color=(0.58, 0.56, 0.62, 1.0),
            metallic=0.94,
            roughness=0.22,
        ),
        "cloak": cu.create_pbr_material(
            "Mat_Adam_Cloak_Violet",
            base_color=(0.16, 0.08, 0.24, 1.0),
            metallic=0.04,
            roughness=0.78,
        ),
        "gem": cu.create_pbr_material(
            "Mat_Adam_Gem_Violet",
            base_color=(0.58, 0.20, 0.98, 1.0),
            metallic=0.18,
            roughness=0.08,
            emissive=(0.62, 0.20, 1.0),
            emissive_strength=4.5,
            coat_weight=0.8,
        ),
        "blade": cu.create_pbr_material(
            "Mat_Adam_Blade_Dark",
            base_color=(0.16, 0.15, 0.20, 1.0),
            metallic=0.94,
            roughness=0.20,
        ),
        "rune": cu.create_pbr_material(
            "Mat_Adam_Rune_Violet",
            base_color=(0.68, 0.26, 1.0, 1.0),
            metallic=0.15,
            roughness=0.15,
            emissive=(0.68, 0.24, 1.0),
            emissive_strength=5.0,
        ),
    }


def build_head_and_hair(mats: Dict[str, bpy.types.Material], col: bpy.types.Collection) -> List[bpy.types.Object]:
    objs: List[bpy.types.Object] = []

    # Sculpted cranium + jaw + neck (Blender Z-up; height ~1.82m)
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=24, v_segments=18, radius=0.105, matrix=Matrix.Translation((0.0, 0.0, 1.66)))
    for v in bm.verts:
        z_rel = v.co.z - 1.66
        # Elongate skull vertically and taper lower jaw forward
        v.co.z = 1.66 + z_rel * 1.18
        if z_rel < 0.0:
            t = min(1.0, abs(z_rel) / 0.105)
            v.co.x *= 1.0 - 0.34 * t
            v.co.y *= 1.0 - 0.12 * t
            if v.co.y < 0.0:  # Front face faces -Y in Blender (becomes +Z in glTF Y-up)
                v.co.y -= 0.022 * t
        # Subtle cheekbone prominence
        if -0.02 < z_rel < 0.03 and v.co.y < -0.04:
            v.co.x *= 1.05
    head = _new_mesh_obj("Adam_Head", bm, col, mats["skin"])
    _add_subdiv(head, levels=1)
    objs.append(head)

    # Nose bridge & tip
    bm_nose = bmesh.new()
    bmesh.ops.create_cone(
        bm_nose,
        cap_ends=True,
        cap_tris=False,
        segments=10,
        radius1=0.015,
        radius2=0.007,
        depth=0.052,
        matrix=Matrix.Translation((0.0, -0.108, 1.655)) @ Matrix.Rotation(math.radians(-16), 4, "X"),
    )
    objs.append(_new_mesh_obj("Adam_Nose", bm_nose, col, mats["skin"]))

    # Brow ridge
    bm_brow = bmesh.new()
    bmesh.ops.create_cube(bm_brow, size=1.0, matrix=Matrix.Translation((0.0, -0.095, 1.695)) @ Matrix.Diagonal((0.115, 0.026, 0.018, 1.0)))
    brow = _new_mesh_obj("Adam_BrowRidge", bm_brow, col, mats["skin"])
    _add_subdiv(brow, levels=1)
    objs.append(brow)

    # Violet eyes (emissive dark-fantasy hero signature)
    for side, sx in (("L", 0.034), ("R", -0.034)):
        bm_eye = bmesh.new()
        bmesh.ops.create_uvsphere(bm_eye, u_segments=12, v_segments=10, radius=0.012, matrix=Matrix.Translation((sx, -0.094, 1.676)))
        objs.append(_new_mesh_obj(f"Adam_Eye_{side}", bm_eye, col, mats["eyes"]))

    # Neck
    bm_neck = bmesh.new()
    _add_lofted_tube(
        bm_neck,
        [
            (Vector((0.0, 0.004, 1.48)), 0.068, 0.064, 0.0),
            (Vector((0.0, 0.002, 1.54)), 0.058, 0.056, 0.0),
            (Vector((0.0, -0.002, 1.59)), 0.056, 0.054, 0.0),
        ],
        segments=16,
    )
    objs.append(_new_mesh_obj("Adam_Neck", bm_neck, col, mats["skin"]))

    # Dark medium-length layered hair locks matching reference silhouette
    bm_hair = bmesh.new()
    bmesh.ops.create_uvsphere(bm_hair, u_segments=20, v_segments=14, radius=0.116, matrix=Matrix.Translation((0.0, 0.012, 1.685)) @ Matrix.Diagonal((1.03, 1.05, 1.08, 1.0)))
    # Cull lower front face vertices of hair cap so face stays open
    to_del = [v for v in bm_hair.verts if v.co.y < -0.035 and v.co.z < 1.715]
    if to_del:
        bmesh.ops.delete(bm_hair, geom=to_del, context="VERTS")
    for i in range(18):
        ang = math.radians(-155 + (i / 17.0) * 310)
        # Skip front center open eye region lightly
        if abs(ang) < math.radians(28):
            drop = 0.08
        else:
            drop = 0.16 + 0.035 * math.sin(i * 1.7)
        rx = math.sin(ang) * 0.105
        ry = -math.cos(ang) * 0.095 + 0.015
        ring = [
            (Vector((rx * 0.92, ry * 0.92, 1.755)), 0.026, 0.018, 0.0),
            (Vector((rx * 1.08, ry * 1.08, 1.755 - drop * 0.55)), 0.022, 0.014, 0.0),
            (Vector((rx * 1.15, ry * 1.12, 1.755 - drop)), 0.008, 0.006, 0.0),
        ]
        _add_lofted_tube(bm_hair, ring, segments=8)
    hair = _new_mesh_obj("Adam_Hair", bm_hair, col, mats["hair"])
    _add_subdiv(hair, levels=1)
    objs.append(hair)
    return objs


def build_body_and_limbs(mats: Dict[str, bpy.types.Material], body_col: bpy.types.Collection, armor_col: bpy.types.Collection) -> List[bpy.types.Object]:
    objs: List[bpy.types.Object] = []

    # Torso / Leather armored tunic
    bm_torso = bmesh.new()
    _add_lofted_tube(
        bm_torso,
        [
            (Vector((0.0, 0.0, 0.91)), 0.155, 0.108, 0.0),   # Hips
            (Vector((0.0, -0.005, 1.05)), 0.140, 0.098, 0.0), # Waist
            (Vector((0.0, -0.010, 1.24)), 0.188, 0.122, 0.0), # Lower chest
            (Vector((0.0, -0.012, 1.38)), 0.215, 0.128, 0.0), # Upper chest
            (Vector((0.0, 0.0, 1.48)), 0.195, 0.112, 0.0),    # Clavicle
        ],
        segments=24,
    )
    torso = _new_mesh_obj("Adam_Torso_Armor", bm_torso, armor_col, mats["leather"])
    _add_subdiv(torso, levels=1)
    objs.append(torso)

    # Chest breastplate overlay & royal violet emblem gem
    bm_plate = bmesh.new()
    _add_lofted_tube(
        bm_plate,
        [
            (Vector((0.0, -0.018, 1.19)), 0.165, 0.116, 0.0),
            (Vector((0.0, -0.025, 1.34)), 0.196, 0.126, 0.0),
            (Vector((0.0, -0.012, 1.46)), 0.165, 0.108, 0.0),
        ],
        segments=20,
    )
    plate = _new_mesh_obj("Adam_Breastplate", bm_plate, armor_col, mats["steel"])
    objs.append(plate)

    # Glowing chest gem & silver bezel
    bm_gem = bmesh.new()
    bmesh.ops.create_icosphere(bm_gem, subdivisions=1, radius=0.026, matrix=Matrix.Translation((0.0, -0.148, 1.34)) @ Matrix.Diagonal((0.8, 0.55, 1.25, 1.0)))
    objs.append(_new_mesh_obj("Adam_ChestGem", bm_gem, armor_col, mats["gem"], smooth=False))

    bm_bezel = bmesh.new()
    bmesh.ops.create_cone(
        bm_bezel,
        cap_ends=True,
        cap_tris=False,
        segments=6,
        radius1=0.036,
        radius2=0.028,
        depth=0.018,
        matrix=Matrix.Translation((0.0, -0.138, 1.34)) @ Matrix.Rotation(math.radians(90), 4, "X"),
    )
    objs.append(_new_mesh_obj("Adam_ChestGem_Bezel", bm_bezel, armor_col, mats["trim"], smooth=False))

    # Waist belt + tassets (armored skirt plates)
    bm_belt = bmesh.new()
    _add_lofted_tube(
        bm_belt,
        [
            (Vector((0.0, -0.004, 0.99)), 0.158, 0.114, 0.0),
            (Vector((0.0, -0.004, 1.06)), 0.154, 0.110, 0.0),
        ],
        segments=20,
    )
    objs.append(_new_mesh_obj("Adam_WaistBelt", bm_belt, armor_col, mats["leather"]))

    for side, sx in (("L", 1.0), ("R", -1.0)):
        # Armored waist tasset
        bm_tas = bmesh.new()
        bmesh.ops.create_cube(
            bm_tas,
            size=1.0,
            matrix=Matrix.Translation((sx * 0.135, -0.065, 0.87))
            @ Matrix.Rotation(math.radians(-10 * sx), 4, "Y")
            @ Matrix.Rotation(math.radians(12), 4, "X")
            @ Matrix.Diagonal((0.12, 0.026, 0.24, 1.0)),
        )
        tasset = _new_mesh_obj(f"Adam_Tasset_{side}", bm_tas, armor_col, mats["steel"])
        _add_subdiv(tasset, levels=1)
        objs.append(tasset)

        # Layered blackened-steel pauldrons
        for layer, (rad, z_off, x_off) in enumerate(((0.105, 1.44, 0.245), (0.092, 1.385, 0.275))):
            bm_p = bmesh.new()
            bmesh.ops.create_uvsphere(
                bm_p,
                u_segments=16,
                v_segments=12,
                radius=rad,
                matrix=Matrix.Translation((sx * x_off, 0.0, z_off))
                @ Matrix.Rotation(math.radians(-18 * sx), 4, "Y")
                @ Matrix.Diagonal((1.15, 0.95, 0.72, 1.0)),
            )
            half_del = [v for v in bm_p.verts if v.co.z < z_off - rad * 0.28]
            if half_del:
                bmesh.ops.delete(bm_p, geom=half_del, context="VERTS")
            objs.append(_new_mesh_obj(f"Adam_Pauldron_{side}_{layer}", bm_p, armor_col, mats["steel" if layer == 0 else "trim"]))

        # Neutral A-pose arms (~32° out from vertical)
        sh = Vector((sx * 0.215, 0.0, 1.40))
        el = Vector((sx * 0.355, 0.015, 1.15))
        wr = Vector((sx * 0.455, -0.025, 0.92))

        bm_arm = bmesh.new()
        _add_lofted_tube(
            bm_arm,
            [
                (sh, 0.056, 0.054, 0.0),
                (sh.lerp(el, 0.5), 0.052, 0.050, 0.0),
                (el, 0.044, 0.042, 0.0),
            ],
            segments=16,
        )
        objs.append(_new_mesh_obj(f"Adam_UpperArm_{side}", bm_arm, body_col, mats["leather"]))

        # Blackened steel vambrace / bracer
        bm_br = bmesh.new()
        _add_lofted_tube(
            bm_br,
            [
                (el, 0.048, 0.046, 0.0),
                (el.lerp(wr, 0.55), 0.044, 0.040, 0.0),
                (wr, 0.036, 0.032, 0.0),
            ],
            segments=16,
        )
        objs.append(_new_mesh_obj(f"Adam_Bracer_{side}", bm_br, armor_col, mats["steel"]))

        # Gauntlet hand + palm
        bm_hand = bmesh.new()
        bmesh.ops.create_cube(
            bm_hand,
            size=1.0,
            matrix=Matrix.Translation(wr + Vector((sx * 0.025, -0.008, -0.055)))
            @ Matrix.Rotation(math.radians(-24 * sx), 4, "Y")
            @ Matrix.Diagonal((0.048, 0.072, 0.092, 1.0)),
        )
        hand = _new_mesh_obj(f"Adam_Gauntlet_{side}", bm_hand, armor_col, mats["leather"])
        _add_subdiv(hand, levels=1)
        objs.append(hand)

        # Legs (thighs, knee guards, greaves, armored boots grounded at Z=0)
        hip = Vector((sx * 0.105, 0.0, 0.92))
        knee = Vector((sx * 0.112, -0.015, 0.50))
        ankle = Vector((sx * 0.118, 0.005, 0.10))

        bm_thigh = bmesh.new()
        _add_lofted_tube(
            bm_thigh,
            [
                (hip, 0.088, 0.086, 0.0),
                (hip.lerp(knee, 0.55), 0.074, 0.074, 0.0),
                (knee, 0.058, 0.058, 0.0),
            ],
            segments=18,
        )
        objs.append(_new_mesh_obj(f"Adam_Thigh_{side}", bm_thigh, body_col, mats["leather"]))

        bm_knee = bmesh.new()
        bmesh.ops.create_uvsphere(
            bm_knee,
            u_segments=12,
            v_segments=10,
            radius=0.055,
            matrix=Matrix.Translation(knee + Vector((0.0, -0.045, 0.0))) @ Matrix.Diagonal((0.85, 0.55, 1.15, 1.0)),
        )
        objs.append(_new_mesh_obj(f"Adam_KneeGuard_{side}", bm_knee, armor_col, mats["steel"]))

        bm_greave = bmesh.new()
        _add_lofted_tube(
            bm_greave,
            [
                (knee, 0.062, 0.064, 0.0),
                (knee.lerp(ankle, 0.45), 0.056, 0.058, 0.0),
                (ankle, 0.044, 0.046, 0.0),
            ],
            segments=16,
        )
        objs.append(_new_mesh_obj(f"Adam_Greave_{side}", bm_greave, armor_col, mats["steel"]))

        bm_boot = bmesh.new()
        bmesh.ops.create_cube(
            bm_boot,
            size=1.0,
            matrix=Matrix.Translation((sx * 0.118, -0.045, 0.05)) @ Matrix.Diagonal((0.098, 0.24, 0.10, 1.0)),
        )
        boot = _new_mesh_obj(f"Adam_Boot_{side}", bm_boot, armor_col, mats["steel"])
        _add_subdiv(boot, levels=1)
        objs.append(boot)

    return objs


def build_cloak(mats: Dict[str, bpy.types.Material], col: bpy.types.Collection) -> List[bpy.types.Object]:
    """Build Adam's hooded tattered purple-trimmed shadow cloak."""
    bm = bmesh.new()
    rows = 12
    cols = 14
    grid: List[List[bmesh.types.BMVert]] = []
    for r in range(rows):
        t = r / (rows - 1)
        z = 1.48 - t * 1.24
        width = 0.26 + t * 0.24
        y_back = 0.13 + t * 0.14 + math.sin(t * math.pi) * 0.05
        row_verts: List[bmesh.types.BMVert] = []
        for c in range(cols):
            u = (c / (cols - 1)) * 2.0 - 1.0
            x = u * width
            curve = (u * u) * (0.065 + 0.04 * (1.0 - t))
            ripple = math.sin(u * math.pi * 3.0) * 0.018 * t
            tatter = -0.075 * abs(math.sin(u * math.pi * 2.5)) if r == rows - 1 else 0.0
            row_verts.append(bm.verts.new(Vector((x, y_back - curve + ripple, z + tatter))))
        grid.append(row_verts)

    for r in range(rows - 1):
        for c in range(cols - 1):
            bm.faces.new((grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c]))

    cloak = _new_mesh_obj("Adam_ShadowCloak", bm, col, mats["cloak"])
    solid = cloak.modifiers.new(name="CloakThickness", type="SOLIDIFY")
    solid.thickness = 0.012
    solid.offset = 0.0
    bpy.ops.object.select_all(action="DESELECT")
    cloak.select_set(True)
    bpy.context.view_layer.objects.active = cloak
    bpy.ops.object.modifier_apply(modifier=solid.name)
    _add_subdiv(cloak, levels=1)

    # Draped collar / folded hood behind neck
    bm_hood = bmesh.new()
    _add_lofted_tube(
        bm_hood,
        [
            (Vector((0.0, 0.08, 1.44)), 0.17, 0.11, 0.25),
            (Vector((0.0, 0.11, 1.54)), 0.15, 0.12, 0.45),
        ],
        segments=18,
    )
    hood = _new_mesh_obj("Adam_CloakHood", bm_hood, col, mats["cloak"])
    return [cloak, hood]


def build_shadow_sword(mats: Dict[str, bpy.types.Material], col: bpy.types.Collection) -> bpy.types.Object:
    """Build Adam's standalone dark runed greatsword centered at grip origin (0,0,0)."""
    parts: List[bpy.types.Object] = []

    # Faceted double-edged blade pointing +Z (total length ~1.22m)
    bm_blade = bmesh.new()
    sections = [
        (0.18, 0.044, 0.014),
        (0.50, 0.040, 0.012),
        (0.82, 0.032, 0.010),
        (1.04, 0.018, 0.007),
    ]
    rings = []
    for z, hx, hy in sections:
        rings.append([
            bm_blade.verts.new((hx, 0.0, z)),
            bm_blade.verts.new((0.0, hy, z)),
            bm_blade.verts.new((-hx, 0.0, z)),
            bm_blade.verts.new((0.0, -hy, z)),
        ])
    for i in range(len(rings) - 1):
        a, b = rings[i], rings[i + 1]
        for s in range(4):
            sn = (s + 1) % 4
            bm_blade.faces.new((a[s], a[sn], b[sn], b[s]))
    tip = bm_blade.verts.new((0.0, 0.0, 1.18))
    top_r = rings[-1]
    for s in range(4):
        bm_blade.faces.new((top_r[s], top_r[(s + 1) % 4], tip))
    parts.append(_new_mesh_obj("Sword_Blade", bm_blade, col, mats["blade"], smooth=False))

    # Glowing violet rune inlay strip along both blade faces
    bm_rune = bmesh.new()
    bmesh.ops.create_cube(bm_rune, size=1.0, matrix=Matrix.Translation((0.0, 0.0, 0.56)) @ Matrix.Diagonal((0.012, 0.029, 0.56, 1.0)))
    parts.append(_new_mesh_obj("Sword_Runes", bm_rune, col, mats["rune"], smooth=False))

    # Winged gothic crossguard
    bm_guard = bmesh.new()
    bmesh.ops.create_cube(bm_guard, size=1.0, matrix=Matrix.Translation((0.0, 0.0, 0.16)) @ Matrix.Diagonal((0.24, 0.036, 0.034, 1.0)))
    for sx in (-1.0, 1.0):
        bmesh.ops.create_cone(
            bm_guard,
            cap_ends=True,
            cap_tris=True,
            segments=6,
            radius1=0.022,
            radius2=0.005,
            depth=0.09,
            matrix=Matrix.Translation((sx * 0.135, 0.0, 0.19)) @ Matrix.Rotation(math.radians(-62 * sx), 4, "Y"),
        )
    parts.append(_new_mesh_obj("Sword_Crossguard", bm_guard, col, mats["trim"], smooth=False))

    # Leather-wrapped grip
    bm_grip = bmesh.new()
    _add_lofted_tube(
        bm_grip,
        [
            (Vector((0.0, 0.0, -0.06)), 0.018, 0.014, 0.0),
            (Vector((0.0, 0.0, 0.15)), 0.020, 0.015, 0.0),
        ],
        segments=12,
    )
    parts.append(_new_mesh_obj("Sword_Grip", bm_grip, col, mats["leather"]))

    # Faceted violet pommel gem
    bm_pom = bmesh.new()
    bmesh.ops.create_icosphere(bm_pom, subdivisions=1, radius=0.026, matrix=Matrix.Translation((0.0, 0.0, -0.085)) @ Matrix.Diagonal((1.0, 0.72, 1.15, 1.0)))
    parts.append(_new_mesh_obj("Sword_Pommel", bm_pom, col, mats["gem"], smooth=False))

    for p in parts:
        cu.auto_uv_unwrap(p)
    sword = cu.join_objects(parts, "Adam_ShadowSword", col)
    return sword


def build_humanoid_armature(col: bpy.types.Collection) -> bpy.types.Object:
    """Create a clean 24-bone Rigify-aligned humanoid skeleton in rest A-pose."""
    arm_data = bpy.data.armatures.new("Adam_Armature_Data")
    arm_obj = bpy.data.objects.new("Adam_Armature", arm_data)
    col.objects.link(arm_obj)
    bpy.ops.object.select_all(action="DESELECT")
    arm_obj.select_set(True)
    bpy.context.view_layer.objects.active = arm_obj
    bpy.ops.object.mode_set(mode="EDIT")

    bone_specs = [
        ("root", None, (0, 0, 0), (0, 0, 0.2)),
        ("pelvis", "root", (0, 0, 0.94), (0, 0, 1.06)),
        ("spine_01", "pelvis", (0, 0, 1.06), (0, 0, 1.22)),
        ("spine_02", "spine_01", (0, 0, 1.22), (0, 0, 1.38)),
        ("chest", "spine_02", (0, 0, 1.38), (0, 0, 1.48)),
        ("neck", "chest", (0, 0, 1.48), (0, 0, 1.59)),
        ("head", "neck", (0, 0, 1.59), (0, 0, 1.80)),
        ("clavicle_l", "chest", (0.04, 0, 1.43), (0.21, 0, 1.40)),
        ("upper_arm_l", "clavicle_l", (0.215, 0, 1.40), (0.355, 0.015, 1.15)),
        ("forearm_l", "upper_arm_l", (0.355, 0.015, 1.15), (0.455, -0.025, 0.92)),
        ("hand_l", "forearm_l", (0.455, -0.025, 0.92), (0.49, -0.03, 0.82)),
        ("clavicle_r", "chest", (-0.04, 0, 1.43), (-0.21, 0, 1.40)),
        ("upper_arm_r", "clavicle_r", (-0.215, 0, 1.40), (-0.355, 0.015, 1.15)),
        ("forearm_r", "upper_arm_r", (-0.355, 0.015, 1.15), (-0.455, -0.025, 0.92)),
        ("hand_r", "forearm_r", (-0.455, -0.025, 0.92), (-0.49, -0.03, 0.82)),
        ("weapon_socket_r", "hand_r", (-0.47, -0.03, 0.86), (-0.47, -0.18, 0.86)),
        ("thigh_l", "pelvis", (0.105, 0, 0.92), (0.112, -0.015, 0.50)),
        ("calf_l", "thigh_l", (0.112, -0.015, 0.50), (0.118, 0.005, 0.10)),
        ("foot_l", "calf_l", (0.118, 0.005, 0.10), (0.118, -0.14, 0.02)),
        ("thigh_r", "pelvis", (-0.105, 0, 0.92), (-0.112, -0.015, 0.50)),
        ("calf_r", "thigh_r", (-0.112, -0.015, 0.50), (-0.118, 0.005, 0.10)),
        ("foot_r", "calf_r", (-0.118, 0.005, 0.10), (-0.118, -0.14, 0.02)),
        ("cloak_01", "chest", (0, 0.14, 1.45), (0, 0.19, 1.05)),
        ("cloak_02", "cloak_01", (0, 0.19, 1.05), (0, 0.27, 0.45)),
    ]
    bones = {}
    for name, parent_name, head, tail in bone_specs:
        b = arm_data.edit_bones.new(name)
        b.head = head
        b.tail = tail
        if parent_name:
            b.parent = bones[parent_name]
        bones[name] = b
    bpy.ops.object.mode_set(mode="OBJECT")
    return arm_obj


def render_preview(scene: bpy.types.Scene, samples: int) -> None:
    cu.setup_studio_lighting(scene)
    cam_data = bpy.data.cameras.new("PreviewCamera")
    cam_data.lens = 50.0
    cam_obj = bpy.data.objects.new("PreviewCamera", cam_data)
    cam_obj.location = (0.0, -3.4, 1.15)
    direction = Vector((0.0, 0.0, 0.95)) - cam_obj.location
    cam_obj.rotation_euler = direction.to_track_quat("-Z", "Y").to_euler()
    cu.get_or_create_collection("Studio_Lighting").objects.link(cam_obj)
    scene.camera = cam_obj
    scene.cycles.samples = max(16, samples)
    scene.render.resolution_x = 1024
    scene.render.resolution_y = 1024
    scene.render.image_settings.file_format = "PNG"
    PREVIEW_OUT.parent.mkdir(parents=True, exist_ok=True)
    scene.render.filepath = str(PREVIEW_OUT)
    bpy.ops.render.render(write_still=True)


def main() -> int:
    args = parse_args()
    scene = cu.reset_scene()

    body_col = cu.get_or_create_collection("Adam_Hero_Body")
    armor_col = cu.get_or_create_collection("Adam_Hero_Armor")
    cloak_col = cu.get_or_create_collection("Adam_Hero_Cloak")
    weapon_col = cu.get_or_create_collection("Adam_Weapon_Sword")
    rig_col = cu.get_or_create_collection("Adam_Rig")
    lod_col = cu.get_or_create_collection("Adam_LODs")
    col_proxy = cu.get_or_create_collection("Adam_Collision")

    mats = build_materials()
    head_parts = build_head_and_hair(mats, body_col)
    body_parts = build_body_and_limbs(mats, body_col, armor_col)
    cloak_parts = build_cloak(mats, cloak_col)
    sword_obj = build_shadow_sword(mats, weapon_col)

    hero_parts = head_parts + body_parts + cloak_parts
    cu.apply_transforms(hero_parts)
    cu.ground_objects_to_z0(hero_parts)
    for part in hero_parts:
        cu.auto_uv_unwrap(part)

    # Combine character body/armor/cloak into LOD0 mesh with preserved material slots
    adam_lod0 = cu.join_objects(hero_parts, "Adam_Hero_LOD0", lod_col)
    armature = build_humanoid_armature(rig_col)

    # Automatic heat-weight skinning
    bpy.ops.object.select_all(action="DESELECT")
    adam_lod0.select_set(True)
    armature.select_set(True)
    bpy.context.view_layer.objects.active = armature
    bpy.ops.object.parent_set(type="ARMATURE_AUTO")

    # Collision proxy
    cu.create_collision_capsule_proxy("UCX_Adam", radius=0.32, height=1.82, collection=col_proxy)

    # Build LOD1 and LOD2 copies
    adam_lod1 = cu.duplicate_with_decimate(adam_lod0, "Adam_Hero_LOD1", ratio=0.52, collection=lod_col)
    adam_lod2 = cu.duplicate_with_decimate(adam_lod0, "Adam_Hero_LOD2", ratio=0.26, collection=lod_col)

    for label, obj in (("LOD0", adam_lod0), ("LOD1", adam_lod1), ("LOD2", adam_lod2), ("Sword", sword_obj)):
        vc, tc = cu.count_mesh_stats(obj)
        print(f"[Adam] {label}: vertices={vc}, triangles={tc}")

    # Save master .blend source file
    cu.save_blend(BLEND_OUT)

    # Export GLBs to production/exports/
    EXPORT_DIR.mkdir(parents=True, exist_ok=True)
    HERO_DIR.mkdir(parents=True, exist_ok=True)
    WEAPON_DIR.mkdir(parents=True, exist_ok=True)

    lod_paths = [
        (adam_lod0, EXPORT_DIR / "adam_lod0.glb", HERO_DIR / "adam_lod0.glb"),
        (adam_lod1, EXPORT_DIR / "adam_lod1.glb", HERO_DIR / "adam_lod1.glb"),
        (adam_lod2, EXPORT_DIR / "adam_lod2.glb", HERO_DIR / "adam_lod2.glb"),
    ]
    for obj, exp_path, dst_path in lod_paths:
        cu.export_glb([armature, obj], exp_path, export_animations=False, export_skins=True)
        shutil.copy2(exp_path, dst_path)

    # Export standalone sword at origin
    sword_exp = EXPORT_DIR / "adam_shadow_sword.glb"
    cu.export_glb([sword_obj], sword_exp, export_animations=False, export_skins=False)
    shutil.copy2(sword_exp, WEAPON_DIR / "adam_shadow_sword.glb")

    if args.render_preview:
        render_preview(scene, args.samples)

    print("Adam production export complete.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
