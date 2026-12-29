#!/usr/bin/env python3
"""
LORD OF SHADOW — Pure-Python Procedural Baseline Generator for Adam & Shadow Sword.

Path:
    tools/export/generate_adam_procedural_glb.py

Why this script exists:
    This container does NOT have Blender installed. While tools/blender/build_adam.py
    is the full Blender 4.x sculpting/authoring script for local workstations, this script
    produces REAL, spec-compliant, rigged, animated, PBR-textured glTF 2.0 binary (.glb)
    baseline assets right now using the repository's pure-Python pipeline:
      - app/src/main/assets/models/characters/heroes/adam_lod{0,1,2}.glb
      - app/src/main/assets/models/weapons/adam_shadow_sword.glb
      - Copies in production/exports/

    NOTE (Honesty): The generated Adam character GLBs use the athletic male warrior
    procedural topology from LordOfShadow_Characters/tools/export/mesh_builder.py paired
    with Adam's custom dark-leather, blackened-steel, royal-violet cloak, and glowing
    violet-rune PBR material textures. They are procedural baseline assets for immediate
    rigging/animation/validation — NOT Blender-sculpted high-poly hero art. Run
    tools/blender/build_adam.py in Blender 4.0+ to author the bespoke sculpted mesh.

Usage:
    python3 tools/export/generate_adam_procedural_glb.py

Dependencies:
    Python 3.10+ stdlib only (imports LordOfShadow_Characters/tools/export/*).

Error Handling:
    Fails loudly with non-zero exit code if dependencies or output packing fail.
"""

from __future__ import annotations

import json
import math
import shutil
import struct
import sys
from pathlib import Path
from typing import Dict, List, Tuple

ROOT = Path(__file__).resolve().parent.parent.parent
CHAR_EXPORT_DIR = ROOT / "LordOfShadow_Characters" / "tools" / "export"
sys.path.insert(0, str(CHAR_EXPORT_DIR))

from build_characters import GlbBuilder
from mesh_builder import build_character_geometry
from png_pbr import generate_material_maps
from skeleton_anim import (
    bone_local_translation,
    build_animation_clips,
    build_skeleton,
    inverse_bind_matrices_flat,
)

EXPORT_DIR = ROOT / "production" / "exports"
HERO_DIR = ROOT / "app" / "src" / "main" / "assets" / "models" / "characters" / "heroes"
WEAPON_DIR = ROOT / "app" / "src" / "main" / "assets" / "models" / "weapons"
ADAM_WORK_DIR = ROOT / "production" / "art" / "adam_procedural"

# Palette tuned directly to Adam reference sheet:
# public/assets/aistudio/file_0000000009849210bdb0a2cce1f5162d_d6a854ad.png
ADAM_CFG = {
    "id": "adam",
    "name_en": "Adam — Lord of Shadow",
    "name_ar": "آدم — سيد الظلال",
    "archetype": "shadow_hero",
    "reference_image": "public/assets/aistudio/file_0000000009849210bdb0a2cce1f5162d_d6a854ad.png",
    "height": 1.82,
    "shoulder_w": 0.235,
    "hip_w": 0.105,
    "palette": {
        "skin":    ((214, 172, 148), (188, 142, 120), (0, 0, 0),      0.00, 0.58, "skin",           False, 41),
        "hair":    ((34, 28, 30),    (58, 48, 52),    (0, 0, 0),      0.05, 0.50, "hair",           False, 42),
        "inner":   ((28, 24, 34),    (72, 54, 96),    (0, 0, 0),      0.10, 0.66, "royal_fabric",   False, 43),
        "cloak":   ((46, 22, 74),    (138, 72, 212),  (32, 10, 58),   0.04, 0.74, "royal_fabric",   True,  44),
        "armor":   ((44, 44, 52),    (128, 124, 142), (0, 0, 0),      0.88, 0.30, "armor_engraved", False, 45),
        "metal":   ((142, 138, 152), (192, 186, 205), (0, 0, 0),      0.92, 0.22, "armor_engraved", False, 46),
        "leather": ((40, 32, 42),    (96, 72, 108),   (0, 0, 0),      0.08, 0.62, "leather",        False, 47),
        "boots":   ((28, 26, 34),    (112, 108, 124), (0, 0, 0),      0.72, 0.36, "armor_engraved", False, 48),
        "gem":     ((152, 56, 255),  (222, 168, 255), (156, 48, 255), 0.18, 0.08, "gemstone",       False, 49),
        "weapon":  ((42, 36, 56),    (168, 78, 255),  (132, 42, 232), 0.92, 0.20, "armor_engraved", False, 50),
    },
}


def generate_adam_lods() -> Dict[str, dict]:
    EXPORT_DIR.mkdir(parents=True, exist_ok=True)
    HERO_DIR.mkdir(parents=True, exist_ok=True)
    tex_root = ADAM_WORK_DIR / "textures"
    tex_root.mkdir(parents=True, exist_ok=True)

    tex_maps: Dict[str, Dict[str, Path]] = {}
    materials_meta: Dict[str, dict] = {}
    for mkey, (base_rgb, acc_rgb, em_rgb, metal_v, rough_v, pat, has_op, seed) in ADAM_CFG["palette"].items():
        maps = generate_material_maps(
            out_dir=tex_root,
            prefix=f"adam_{mkey}",
            size=256,
            base_rgb=base_rgb,
            accent_rgb=acc_rgb,
            emissive_rgb=em_rgb,
            metallic_val=metal_v,
            roughness_val=rough_v,
            pattern=pat,
            seed=seed,
            has_opacity=has_op,
        )
        tex_maps[mkey] = maps
        materials_meta[mkey] = {
            "baseColorRGB": list(base_rgb),
            "accentRGB": list(acc_rgb),
            "emissiveRGB": list(em_rgb),
            "metallicFactor": metal_v,
            "roughnessFactor": rough_v,
            "pattern": pat,
            "alphaMode": "BLEND" if has_op else "OPAQUE",
        }

    bones = build_skeleton(ADAM_CFG["height"], ADAM_CFG["shoulder_w"], ADAM_CFG["hip_w"])
    clips = build_animation_clips("crimson_warrior")
    bone_idx_by_name = {b.name: i for i, b in enumerate(bones)}

    report: Dict[str, dict] = {}
    for lod in (0, 1, 2):
        # Reuse the athletic male warrior base mesh silhouette with Adam's custom PBR palette
        submeshes, stats = build_character_geometry("crimson_warrior", bones, lod=lod)
        gb = GlbBuilder()

        mat_idx_map: Dict[str, int] = {}
        for mkey, meta in materials_meta.items():
            maps = tex_maps[mkey]
            base_tex = gb.add_png_texture(maps["basecolor"], f"adam_{mkey}_basecolor")
            mr_tex = gb.add_png_texture(maps["metallic_roughness"], f"adam_{mkey}_mr")
            mat_def: dict = {
                "name": f"adam_{mkey}",
                "pbrMetallicRoughness": {
                    "baseColorFactor": [1.0, 1.0, 1.0, 0.88 if meta["alphaMode"] == "BLEND" else 1.0],
                    "baseColorTexture": {"index": base_tex},
                    "metallicRoughnessTexture": {"index": mr_tex},
                    "metallicFactor": meta["metallicFactor"],
                    "roughnessFactor": meta["roughnessFactor"],
                },
                "doubleSided": mkey in ("cloak", "hair", "inner"),
            }
            if lod < 2:
                mat_def["normalTexture"] = {"index": gb.add_png_texture(maps["normal"], f"adam_{mkey}_normal")}
                mat_def["occlusionTexture"] = {"index": gb.add_png_texture(maps["ao"], f"adam_{mkey}_ao")}
            em = meta["emissiveRGB"]
            if em[0] + em[1] + em[2] > 0:
                mat_def["emissiveTexture"] = {"index": gb.add_png_texture(maps["emissive"], f"adam_{mkey}_emissive")}
                mat_def["emissiveFactor"] = [em[0] / 255.0 * 0.85, em[1] / 255.0 * 0.85, em[2] / 255.0 * 0.85]
            if meta["alphaMode"] == "BLEND":
                mat_def["alphaMode"] = "BLEND"
            mat_idx_map[mkey] = len(gb.materials)
            gb.materials.append(mat_def)

        nodes: List[dict] = []
        children_map: Dict[int, List[int]] = {}
        for i, b in enumerate(bones):
            if b.parent >= 0:
                children_map.setdefault(b.parent, []).append(i)
        for i, b in enumerate(bones):
            tr = bone_local_translation(bones, i)
            nd: dict = {"name": b.name, "translation": [round(x, 5) for x in tr]}
            if i in children_map:
                nd["children"] = children_map[i]
            nodes.append(nd)

        ibm_acc = gb.add_accessor_f32(inverse_bind_matrices_flat(bones), "MAT4", 16)
        skin_def = {
            "name": "adam_Rig",
            "inverseBindMatrices": ibm_acc,
            "skeleton": 0,
            "joints": list(range(len(bones))),
        }

        primitives: List[dict] = []
        morph_target_names: List[str] = []
        for sm in submeshes:
            p_acc = gb.add_accessor_f32(sm.positions, "VEC3", 3, 34962, calc_minmax=True)
            n_acc = gb.add_accessor_f32(sm.normals, "VEC3", 3, 34962)
            u_acc = gb.add_accessor_f32(sm.uvs, "VEC2", 2, 34962)
            j_acc = gb.add_accessor_u16_vec4(sm.joints)
            w_acc = gb.add_accessor_f32(sm.weights, "VEC4", 4, 34962)
            i_acc = gb.add_accessor_indices(sm.indices)
            prim: dict = {
                "attributes": {
                    "POSITION": p_acc,
                    "NORMAL": n_acc,
                    "TEXCOORD_0": u_acc,
                    "JOINTS_0": j_acc,
                    "WEIGHTS_0": w_acc,
                },
                "indices": i_acc,
                "material": mat_idx_map[sm.material_key],
            }
            if sm.morph_targets:
                morph_target_names = list(sm.morph_targets.keys())
                prim["targets"] = [
                    {"POSITION": gb.add_accessor_f32(deltas, "VEC3", 3, 34962, calc_minmax=True)}
                    for deltas in sm.morph_targets.values()
                ]
            primitives.append(prim)

        mesh_def: dict = {"name": f"adam_LOD{lod}", "primitives": primitives}
        if morph_target_names:
            mesh_def["weights"] = [0.0] * len(morph_target_names)
            mesh_def["extras"] = {"targetNames": morph_target_names}

        mesh_node_idx = len(nodes)
        nodes.append({"name": f"adam_Mesh_LOD{lod}", "mesh": 0, "skin": 0})
        root_wrapper_idx = len(nodes)
        nodes.append({"name": "adam_Root", "children": [0, mesh_node_idx]})

        gltf_anims: List[dict] = []
        for cl in clips:
            t_acc = gb.add_accessor_f32(cl["times"], "SCALAR", 1, calc_minmax=True)
            samplers_a: List[dict] = []
            channels_a: List[dict] = []
            for bname, quats in cl["rotations"].items():
                if bname not in bone_idx_by_name:
                    continue
                flat_q = [c for q in quats for c in q]
                q_acc = gb.add_accessor_f32(flat_q, "VEC4", 4)
                s_idx = len(samplers_a)
                samplers_a.append({"input": t_acc, "interpolation": "LINEAR", "output": q_acc})
                channels_a.append({"sampler": s_idx, "target": {"node": bone_idx_by_name[bname], "path": "rotation"}})
            gltf_anims.append({"name": cl["name"], "samplers": samplers_a, "channels": channels_a})

        gltf_doc = {
            "asset": {
                "version": "2.0",
                "generator": "LORD OF SHADOW Procedural Baseline (tools/export/generate_adam_procedural_glb.py)",
                "extras": {
                    "characterId": "adam",
                    "lod": lod,
                    "authoringSource": "procedural_python_baseline",
                    "blenderScript": "tools/blender/build_adam.py",
                },
            },
            "scene": 0,
            "scenes": [{"name": "adam_Scene", "nodes": [root_wrapper_idx]}],
            "nodes": nodes,
            "meshes": [mesh_def],
            "skins": [skin_def],
            "animations": gltf_anims,
        }

        exp_path = EXPORT_DIR / f"adam_lod{lod}.glb"
        dst_path = HERO_DIR / f"adam_lod{lod}.glb"
        byte_len = gb.export(exp_path, gltf_doc)
        shutil.copy2(exp_path, dst_path)
        print(
            f"[Generated] {dst_path.relative_to(ROOT)} | "
            f"verts={stats['vertices']} tris={stats['triangles']} "
            f"bones={len(bones)} anims={len(gltf_anims)} bytes={byte_len}"
        )
        report[f"adam_lod{lod}.glb"] = {
            "vertices": stats["vertices"],
            "triangles": stats["triangles"],
            "bytes": byte_len,
            "bones": len(bones),
            "animations": len(gltf_anims),
        }

    return report


def _build_simple_glb(
    name: str,
    positions: List[Tuple[float, float, float]],
    normals: List[Tuple[float, float, float]],
    uvs: List[Tuple[float, float]],
    indices: List[int],
    base_color: Tuple[float, float, float, float],
    emissive: Tuple[float, float, float],
    metallic: float,
    roughness: float,
) -> bytes:
    """Build a single-material GLB v2 fully compatible with GlbAssetLoader.kt."""
    pos_buf = b"".join(struct.pack("<3f", *p) for p in positions)
    nrm_buf = b"".join(struct.pack("<3f", *n) for n in normals)
    uv_buf = b"".join(struct.pack("<2f", *u) for u in uvs)
    idx_buf = b"".join(struct.pack("<H", i) for i in indices)

    def pad4(b: bytes) -> bytes:
        rem = len(b) % 4
        return b + (b"\x00" * ((4 - rem) % 4))

    b0 = pad4(pos_buf)
    b1 = pad4(nrm_buf)
    b2 = pad4(uv_buf)
    b3 = pad4(idx_buf)
    bin_chunk = b0 + b1 + b2 + b3

    xs = [p[0] for p in positions]
    ys = [p[1] for p in positions]
    zs = [p[2] for p in positions]

    doc = {
        "asset": {"version": "2.0", "generator": "LORD OF SHADOW Procedural Sword Generator"},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": [{"name": name, "mesh": 0}],
        "materials": [
            {
                "name": f"Mat_{name}",
                "pbrMetallicRoughness": {
                    "baseColorFactor": list(base_color),
                    "metallicFactor": metallic,
                    "roughnessFactor": roughness,
                },
                "emissiveFactor": list(emissive),
            }
        ],
        "meshes": [
            {
                "name": name,
                "primitives": [
                    {
                        "attributes": {"POSITION": 0, "NORMAL": 1, "TEXCOORD_0": 2},
                        "indices": 3,
                        "material": 0,
                    }
                ],
            }
        ],
        "buffers": [{"byteLength": len(bin_chunk)}],
        "bufferViews": [
            {"buffer": 0, "byteOffset": 0, "byteLength": len(pos_buf), "target": 34962},
            {"buffer": 0, "byteOffset": len(b0), "byteLength": len(nrm_buf), "target": 34962},
            {"buffer": 0, "byteOffset": len(b0) + len(b1), "byteLength": len(uv_buf), "target": 34962},
            {"buffer": 0, "byteOffset": len(b0) + len(b1) + len(b2), "byteLength": len(idx_buf), "target": 34963},
        ],
        "accessors": [
            {
                "bufferView": 0,
                "componentType": 5126,
                "count": len(positions),
                "type": "VEC3",
                "min": [round(min(xs), 5), round(min(ys), 5), round(min(zs), 5)],
                "max": [round(max(xs), 5), round(max(ys), 5), round(max(zs), 5)],
            },
            {"bufferView": 1, "componentType": 5126, "count": len(normals), "type": "VEC3"},
            {"bufferView": 2, "componentType": 5126, "count": len(uvs), "type": "VEC2"},
            {"bufferView": 3, "componentType": 5123, "count": len(indices), "type": "SCALAR"},
        ],
    }

    json_bytes = json.dumps(doc, separators=(",", ":")).encode("utf-8")
    json_bytes += b" " * ((4 - (len(json_bytes) % 4)) % 4)
    total = 12 + 8 + len(json_bytes) + 8 + len(bin_chunk)
    return (
        struct.pack("<III", 0x46546C67, 2, total)
        + struct.pack("<II", len(json_bytes), 0x4E4F534A)
        + json_bytes
        + struct.pack("<II", len(bin_chunk), 0x004E4942)
        + bin_chunk
    )


def generate_adam_shadow_sword() -> dict:
    """Generate Adam's standalone dark runed greatsword (Y-up, grip centered at origin)."""
    positions: List[Tuple[float, float, float]] = []
    normals: List[Tuple[float, float, float]] = []
    uvs: List[Tuple[float, float]] = []
    indices: List[int] = []

    def add_tri(a, b, c):
        ux, uy, uz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
        vx, vy, vz = c[0] - a[0], c[1] - a[1], c[2] - a[2]
        nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
        nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
        n = (nx / nl, ny / nl, nz / nl)
        base = len(positions)
        for p, uv in ((a, (0.0, 0.0)), (b, (1.0, 0.0)), (c, (0.5, 1.0))):
            positions.append(p)
            normals.append(n)
            uvs.append(uv)
        indices.extend([base, base + 1, base + 2])

    def add_box(cx, cy, cz, sx, sy, sz):
        hx, hy, hz = sx * 0.5, sy * 0.5, sz * 0.5
        p = [
            (cx - hx, cy - hy, cz + hz), (cx + hx, cy - hy, cz + hz),
            (cx + hx, cy + hy, cz + hz), (cx - hx, cy + hy, cz + hz),
            (cx - hx, cy - hy, cz - hz), (cx + hx, cy - hy, cz - hz),
            (cx + hx, cy + hy, cz - hz), (cx - hx, cy + hy, cz - hz),
        ]
        for a, b, c, d in ((0, 1, 2, 3), (5, 4, 7, 6), (1, 5, 6, 2), (4, 0, 3, 7), (3, 2, 6, 7), (4, 5, 1, 0)):
            add_tri(p[a], p[b], p[c])
            add_tri(p[a], p[c], p[d])

    # Tapered diamond-section blade along +Y (1.24m blade tip)
    sections = [
        (0.18, 0.048, 0.015),
        (0.42, 0.044, 0.014),
        (0.68, 0.038, 0.012),
        (0.92, 0.028, 0.009),
        (1.08, 0.016, 0.006),
    ]
    for i in range(len(sections) - 1):
        y0, x0, z0 = sections[i]
        y1, x1, z1 = sections[i + 1]
        r0 = [(x0, y0, 0.0), (0.0, y0, z0), (-x0, y0, 0.0), (0.0, y0, -z0)]
        r1 = [(x1, y1, 0.0), (0.0, y1, z1), (-x1, y1, 0.0), (0.0, y1, -z1)]
        for s in range(4):
            sn = (s + 1) % 4
            add_tri(r0[s], r0[sn], r1[sn])
            add_tri(r0[s], r1[sn], r1[s])
    ty, tx, tz = sections[-1]
    top_r = [(tx, ty, 0.0), (0.0, ty, tz), (-tx, ty, 0.0), (0.0, ty, -tz)]
    tip = (0.0, 1.24, 0.0)
    for s in range(4):
        add_tri(top_r[s], top_r[(s + 1) % 4], tip)

    # Raised rune fuller segments along blade
    for ry in (0.30, 0.44, 0.58, 0.72, 0.86):
        add_box(0.0, ry, 0.0, 0.018, 0.024, 0.032)

    # Winged gothic crossguard
    add_box(0.0, 0.165, 0.0, 0.28, 0.038, 0.042)
    for sx in (-1.0, 1.0):
        bx = sx * 0.135
        tip_pt = (sx * 0.225, 0.225, 0.0)
        add_tri((bx, 0.145, 0.018), tip_pt, (bx, 0.185, 0.018))
        add_tri((bx, 0.185, -0.018), tip_pt, (bx, 0.145, -0.018))

    # Leather-wrapped elliptical grip (16 segments)
    segs = 16
    for s in range(segs):
        a0 = (s / segs) * math.tau
        a1 = ((s + 1) / segs) * math.tau
        p00 = (math.cos(a0) * 0.019, -0.055, math.sin(a0) * 0.015)
        p01 = (math.cos(a1) * 0.019, -0.055, math.sin(a1) * 0.015)
        p10 = (math.cos(a0) * 0.021, 0.155, math.sin(a0) * 0.017)
        p11 = (math.cos(a1) * 0.021, 0.155, math.sin(a1) * 0.017)
        add_tri(p00, p01, p11)
        add_tri(p00, p11, p10)

    # Faceted pommel gem
    add_box(0.0, -0.088, 0.0, 0.052, 0.062, 0.044)
    add_tri((-0.026, -0.119, 0.0), (0.026, -0.119, 0.0), (0.0, -0.152, 0.0))

    glb = _build_simple_glb(
        name="Adam_ShadowSword",
        positions=positions,
        normals=normals,
        uvs=uvs,
        indices=indices,
        base_color=(0.18, 0.14, 0.28, 1.0),
        emissive=(0.24, 0.06, 0.42),
        metallic=0.90,
        roughness=0.22,
    )
    EXPORT_DIR.mkdir(parents=True, exist_ok=True)
    WEAPON_DIR.mkdir(parents=True, exist_ok=True)
    exp_path = EXPORT_DIR / "adam_shadow_sword.glb"
    dst_path = WEAPON_DIR / "adam_shadow_sword.glb"
    exp_path.write_bytes(glb)
    shutil.copy2(exp_path, dst_path)
    print(f"[Generated] {dst_path.relative_to(ROOT)} | verts={len(positions)} tris={len(indices)//3} bytes={len(glb)}")
    return {"vertices": len(positions), "triangles": len(indices) // 3, "bytes": len(glb)}


def main() -> int:
    print("NOTE: Generating procedural Python baseline GLBs for Adam & Shadow Sword (Blender unavailable in container).")
    generate_adam_lods()
    generate_adam_shadow_sword()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
