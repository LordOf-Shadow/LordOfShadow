#!/usr/bin/env python3
"""
Master Character Production Pipeline Exporter for LORD OF SHADOW.
Generates all 4 independent rigged, animated, PBR-textured characters:
  - blue_sorceress   (The Blue Royal Sorceress)
  - shadow_sorceress (The Shadow Sorceress)
  - crimson_warrior  (The Crimson Warrior)
  - shadow_king      (The Shadow King)

Outputs per character under LordOfShadow_Characters/characters/<id>/:
  model/<id>_lod0.glb, _lod1.glb, _lod2.glb   (glTF 2.0 binary w/ embedded PNG PBR maps, skin, morph targets, 20 animations)
  textures/*_{basecolor,normal,roughness,metallic,metallic_roughness,ao,emissive[,opacity]}.png
  materials/materials.json
  rig/skeleton.json
  animations/animations_manifest.json + <clip>.json
  metadata/character_metadata.json

Also copies mobile-optimized LODs (LOD0/LOD1/LOD2) into app/src/main/assets/models/characters/
for real-time viewing in the Android OpenGL ES 3D Character Gallery.
"""
from __future__ import annotations

import json
import math
import shutil
import struct
from pathlib import Path
from typing import Dict, List, Tuple

from mesh_builder import SubMesh, build_character_geometry
from png_pbr import generate_material_maps
from skeleton_anim import (
    BoneDef,
    bone_local_translation,
    build_animation_clips,
    build_skeleton,
    inverse_bind_matrices_flat,
)

ROOT = Path("LordOfShadow_Characters")
ANDROID_MODELS_DIR = Path("app/src/main/assets/models/characters")

CHARACTER_CONFIGS: List[dict] = [
    {
        "id": "blue_sorceress",
        "name_en": "The Blue Royal Sorceress",
        "name_ar": "الساحرة الملكية الزرقاء",
        "archetype": "arcane_mage",
        "personality": "Intelligent, elegant, powerful, mysterious",
        "reference_image": "public/assets/aistudio/file_00000000fb349210b62167f13a2e2c57_7c85181d.png",
        "height": 1.74, "shoulder_w": 0.195, "hip_w": 0.105,
        "special_ability": "Azure Astral Sphere",
        "palette": {
            "skin":    ((232, 198, 182), (218, 174, 158), (0, 0, 0),     0.00, 0.56, "skin",           False, 11),
            "hair":    ((58, 42, 36),    (92, 68, 56),    (0, 0, 0),     0.05, 0.48, "hair",           False, 12),
            "inner":   ((236, 238, 245), (195, 172, 112), (0, 0, 0),     0.12, 0.52, "royal_fabric",   False, 13),
            "cloak":   ((32, 66, 168),   (208, 184, 120), (15, 45, 135), 0.10, 0.46, "royal_fabric",   True,  14),
            "armor":   ((198, 206, 224), (222, 190, 118), (0, 0, 0),     0.86, 0.28, "armor_engraved", False, 15),
            "metal":   ((212, 182, 108), (242, 220, 155), (0, 0, 0),     0.94, 0.22, "armor_engraved", False, 16),
            "leather": ((48, 52, 78),    (168, 146, 98),  (0, 0, 0),     0.08, 0.62, "leather",        False, 17),
            "boots":   ((26, 48, 128),   (214, 186, 112), (0, 0, 0),     0.42, 0.38, "armor_engraved", False, 18),
            "gem":     ((48, 138, 255),  (165, 228, 255), (56, 148, 255),0.20, 0.10, "gemstone",       False, 19),
            "weapon":  ((98, 182, 255),  (220, 242, 255), (72, 165, 255),0.65, 0.16, "gemstone",       False, 20),
        },
    },
    {
        "id": "shadow_sorceress",
        "name_en": "The Shadow Sorceress",
        "name_ar": "ساحرة الظلال",
        "archetype": "shadow_mage",
        "personality": "Dangerous, intelligent, confident, mysterious",
        "reference_image": "public/assets/aistudio/file_000000000bd491f485f6fcd50020bbc8_ceda9cc7.png",
        "height": 1.73, "shoulder_w": 0.198, "hip_w": 0.102,
        "special_ability": "Void Eclipse Orb",
        "palette": {
            "skin":    ((228, 194, 184), (206, 168, 160), (0, 0, 0),      0.00, 0.54, "skin",           False, 21),
            "hair":    ((44, 32, 34),    (78, 52, 62),    (0, 0, 0),      0.06, 0.46, "hair",           False, 22),
            "inner":   ((28, 22, 36),    (168, 142, 108), (0, 0, 0),      0.20, 0.50, "royal_fabric",   False, 23),
            "cloak":   ((56, 26, 92),    (168, 118, 235), (42, 12, 82),   0.08, 0.58, "royal_fabric",   True,  24),
            "armor":   ((32, 28, 40),    (176, 148, 112), (0, 0, 0),      0.88, 0.30, "armor_engraved", False, 25),
            "metal":   ((158, 142, 122), (208, 186, 152), (0, 0, 0),      0.92, 0.24, "armor_engraved", False, 26),
            "leather": ((34, 24, 38),    (124, 88, 145),  (0, 0, 0),      0.10, 0.58, "leather",        False, 27),
            "boots":   ((24, 18, 30),    (184, 152, 118), (0, 0, 0),      0.72, 0.32, "armor_engraved", False, 28),
            "gem":     ((148, 52, 255),  (222, 165, 255), (156, 56, 255), 0.18, 0.10, "gemstone",       False, 29),
            "weapon":  ((44, 34, 58),    (175, 92, 255),  (124, 42, 220), 0.90, 0.22, "armor_engraved", False, 30),
        },
    },
    {
        "id": "crimson_warrior",
        "name_en": "The Crimson Warrior",
        "name_ar": "المحارب القرمزي",
        "archetype": "melee_knight",
        "personality": "Disciplined, brave, proud, determined",
        "reference_image": "public/assets/aistudio/file_0000000014fc91f48e307a82a8903c2a_7abe449c.png",
        "height": 1.84, "shoulder_w": 0.255, "hip_w": 0.108,
        "special_ability": "Crimson Cleave Combo",
        "palette": {
            "skin":    ((218, 178, 156), (192, 148, 128), (0, 0, 0),      0.00, 0.62, "skin",           False, 31),
            "hair":    ((62, 42, 32),    (98, 68, 48),    (0, 0, 0),      0.04, 0.56, "hair",           False, 32),
            "inner":   ((32, 28, 32),    (128, 28, 38),   (0, 0, 0),      0.14, 0.64, "royal_fabric",   False, 33),
            "cloak":   ((126, 20, 32),   (185, 58, 62),   (0, 0, 0),      0.06, 0.72, "royal_fabric",   False, 34),
            "armor":   ((36, 36, 40),    (178, 172, 168), (0, 0, 0),      0.92, 0.30, "armor_engraved", False, 35),
            "metal":   ((168, 162, 158), (218, 212, 206), (0, 0, 0),      0.95, 0.24, "armor_engraved", False, 36),
            "leather": ((52, 28, 26),    (122, 42, 38),   (0, 0, 0),      0.06, 0.66, "leather",        False, 37),
            "boots":   ((34, 30, 32),    (172, 162, 156), (0, 0, 0),      0.82, 0.36, "armor_engraved", False, 38),
            "gem":     ((205, 32, 48),   (255, 118, 128), (195, 24, 42),  0.18, 0.12, "gemstone",       False, 39),
            "weapon":  ((128, 132, 140), (225, 62, 68),   (125, 16, 24),  0.96, 0.18, "armor_engraved", False, 40),
        },
    },
    {
        "id": "shadow_king",
        "name_en": "The Shadow King",
        "name_ar": "ملك الظلال",
        "archetype": "royal_sovereign",
        "personality": "Authoritative, intimidating, intelligent, experienced",
        "reference_image": "public/assets/aistudio/file_00000000b45c91f4bcc4a74a3d3c18de_8396e62d.png",
        "height": 1.92, "shoulder_w": 0.285, "hip_w": 0.118,
        "special_ability": "Sovereign Shadow Command",
        "palette": {
            "skin":    ((208, 170, 148), (176, 136, 118), (0, 0, 0),      0.00, 0.66, "skin",           False, 41),
            "hair":    ((28, 26, 30),    (88, 86, 94),    (0, 0, 0),      0.06, 0.56, "hair",           False, 42),
            "inner":   ((22, 18, 28),    (195, 162, 92),  (0, 0, 0),      0.16, 0.58, "royal_fabric",   False, 43),
            "cloak":   ((48, 20, 78),    (204, 172, 96),  (32, 10, 62),   0.10, 0.64, "royal_fabric",   False, 44),
            "armor":   ((24, 22, 28),    (212, 178, 96),  (0, 0, 0),      0.92, 0.28, "armor_engraved", False, 45),
            "metal":   ((212, 174, 88),  (248, 224, 148), (0, 0, 0),      0.96, 0.20, "armor_engraved", False, 46),
            "leather": ((34, 26, 32),    (176, 142, 74),  (0, 0, 0),      0.08, 0.64, "leather",        False, 47),
            "boots":   ((22, 20, 26),    (208, 174, 92),  (0, 0, 0),      0.86, 0.32, "armor_engraved", False, 48),
            "gem":     ((136, 48, 245),  (218, 158, 255), (146, 48, 255), 0.18, 0.10, "gemstone",       False, 49),
            "weapon":  ((204, 168, 86),  (164, 72, 255),  (128, 38, 232), 0.94, 0.22, "armor_engraved", False, 50),
            "fur":     ((26, 22, 32),    (64, 56, 72),    (0, 0, 0),      0.00, 0.92, "fur",            False, 51),
        },
    },
]


class GlbBuilder:
    def __init__(self) -> None:
        self.bin_buf = bytearray()
        self.buffer_views: List[dict] = []
        self.accessors: List[dict] = []
        self.images: List[dict] = []
        self.textures: List[dict] = []
        self.materials: List[dict] = []
        self.samplers: List[dict] = [{"magFilter": 9729, "minFilter": 9987, "wrapS": 10497, "wrapT": 10497}]

    def _pad4(self) -> None:
        rem = len(self.bin_buf) % 4
        if rem:
            self.bin_buf.extend(b"\x00" * (4 - rem))

    def add_bytes(self, data: bytes, target: int | None = None) -> int:
        self._pad4()
        offset = len(self.bin_buf)
        self.bin_buf.extend(data)
        bv = {"buffer": 0, "byteOffset": offset, "byteLength": len(data)}
        if target is not None:
            bv["target"] = target
        idx = len(self.buffer_views)
        self.buffer_views.append(bv)
        return idx

    def add_accessor_f32(self, values: List[float], acc_type: str, comp_count: int, target: int | None = None, calc_minmax: bool = False) -> int:
        raw = struct.pack(f"<{len(values)}f", *values)
        bv_idx = self.add_bytes(raw, target)
        count = len(values) // comp_count
        acc: dict = {"bufferView": bv_idx, "componentType": 5126, "count": count, "type": acc_type}
        if calc_minmax and count > 0:
            mins = [float("inf")] * comp_count
            maxs = [float("-inf")] * comp_count
            for i in range(count):
                for c in range(comp_count):
                    v = values[i * comp_count + c]
                    if v < mins[c]:
                        mins[c] = v
                    if v > maxs[c]:
                        maxs[c] = v
            acc["min"] = [round(x, 5) for x in mins]
            acc["max"] = [round(x, 5) for x in maxs]
        idx = len(self.accessors)
        self.accessors.append(acc)
        return idx

    def add_accessor_u16_vec4(self, values: List[int]) -> int:
        raw = struct.pack(f"<{len(values)}H", *values)
        bv_idx = self.add_bytes(raw, 34962)
        idx = len(self.accessors)
        self.accessors.append({"bufferView": bv_idx, "componentType": 5123, "count": len(values) // 4, "type": "VEC4"})
        return idx

    def add_accessor_indices(self, indices: List[int]) -> int:
        use_u32 = any(i > 65535 for i in indices)
        fmt = f"<{len(indices)}I" if use_u32 else f"<{len(indices)}H"
        raw = struct.pack(fmt, *indices)
        bv_idx = self.add_bytes(raw, 34963)
        idx = len(self.accessors)
        self.accessors.append({"bufferView": bv_idx, "componentType": 5125 if use_u32 else 5123, "count": len(indices), "type": "SCALAR"})
        return idx

    def add_png_texture(self, png_path: Path, name: str) -> int:
        data = png_path.read_bytes()
        bv_idx = self.add_bytes(data)
        img_idx = len(self.images)
        self.images.append({"name": name, "mimeType": "image/png", "bufferView": bv_idx})
        tex_idx = len(self.textures)
        self.textures.append({"sampler": 0, "source": img_idx})
        return tex_idx

    def export(self, path: Path, gltf: dict) -> int:
        self._pad4()
        gltf["buffers"] = [{"byteLength": len(self.bin_buf)}]
        gltf["bufferViews"] = self.buffer_views
        gltf["accessors"] = self.accessors
        gltf["images"] = self.images
        gltf["textures"] = self.textures
        gltf["samplers"] = self.samplers
        gltf["materials"] = self.materials

        json_bytes = json.dumps(gltf, separators=(",", ":")).encode("utf-8")
        jpad = (4 - (len(json_bytes) % 4)) % 4
        json_bytes += b" " * jpad

        total_len = 12 + 8 + len(json_bytes) + 8 + len(self.bin_buf)
        header = struct.pack("<III", 0x46546C67, 2, total_len)
        c0 = struct.pack("<II", len(json_bytes), 0x4E4F534A)
        c1 = struct.pack("<II", len(self.bin_buf), 0x004E4942)
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(header + c0 + json_bytes + c1 + bytes(self.bin_buf))
        return total_len


def build_one_character(cfg: dict) -> dict:
    cid = cfg["id"]
    cdir = ROOT / "characters" / cid
    print(f"Building {cid} ({cfg['name_en']})...")

    # 1. Generate real PBR texture maps (256x256 embedded cleanly inside GLB + saved individually)
    tex_maps: Dict[str, Dict[str, Path]] = {}
    tex_inventory: List[dict] = []
    materials_meta: Dict[str, dict] = {}
    for mkey, (base_rgb, acc_rgb, em_rgb, metal_v, rough_v, pat, has_op, seed) in cfg["palette"].items():
        maps = generate_material_maps(
            out_dir=cdir / "textures",
            prefix=f"{cid}_{mkey}",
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
        for kind, p in maps.items():
            tex_inventory.append({
                "character": cid,
                "material": mkey,
                "map_type": kind,
                "file": str(p),
                "width": 256,
                "height": 256,
                "bytes": p.stat().st_size,
            })
        materials_meta[mkey] = {
            "baseColorRGB": list(base_rgb),
            "accentRGB": list(acc_rgb),
            "emissiveRGB": list(em_rgb),
            "metallicFactor": metal_v,
            "roughnessFactor": rough_v,
            "pattern": pat,
            "alphaMode": "BLEND" if has_op else "OPAQUE",
            "maps": {k: v.name for k, v in maps.items()},
        }
    (cdir / "materials" / "materials.json").write_text(json.dumps(materials_meta, indent=2), encoding="utf-8")

    # 2. Build Rigify-compatible 46-bone skeleton & 20 animation clips
    bones = build_skeleton(cfg["height"], cfg["shoulder_w"], cfg["hip_w"])
    clips = build_animation_clips(cid)
    rig_json = {
        "character": cid,
        "rig_standard": "Rigify-Compatible Humanoid + Fingers + Face + Cloth",
        "bone_count": len(bones),
        "bones": [
            {"index": i, "name": b.name, "parent": b.parent, "rest_world": list(b.rest_world)}
            for i, b in enumerate(bones)
        ],
    }
    (cdir / "rig" / "skeleton.json").write_text(json.dumps(rig_json, indent=2), encoding="utf-8")

    anim_manifest = []
    for cl in clips:
        anim_manifest.append({
            "name": cl["name"],
            "category": cl["category"],
            "duration": cl["duration"],
            "keyframes": len(cl["times"]),
            "channels": len(cl["rotations"]) + len(cl["translations"]),
        })
        (cdir / "animations" / f"{cl['name'].lower()}.json").write_text(json.dumps({
            "name": cl["name"],
            "category": cl["category"],
            "duration": cl["duration"],
            "times": cl["times"],
            "bones_animated": list(cl["rotations"].keys()),
        }, indent=2), encoding="utf-8")
    (cdir / "animations" / "animations_manifest.json").write_text(json.dumps(anim_manifest, indent=2), encoding="utf-8")

    # 3. Export LOD0, LOD1, LOD2 GLB binaries
    lod_reports = []
    for lod in (0, 1, 2):
        submeshes, stats = build_character_geometry(cid, bones, lod=lod)
        gb = GlbBuilder()

        # Register PBR materials & embedded PNG textures (skip normal/ao on LOD2 for mobile lean size)
        mat_idx_map: Dict[str, int] = {}
        for mkey, meta in materials_meta.items():
            maps = tex_maps[mkey]
            base_tex = gb.add_png_texture(maps["basecolor"], f"{cid}_{mkey}_basecolor")
            mr_tex = gb.add_png_texture(maps["metallic_roughness"], f"{cid}_{mkey}_mr")
            mat_def: dict = {
                "name": f"{cid}_{mkey}",
                "pbrMetallicRoughness": {
                    "baseColorFactor": [1.0, 1.0, 1.0, 0.86 if meta["alphaMode"] == "BLEND" else 1.0],
                    "baseColorTexture": {"index": base_tex},
                    "metallicRoughnessTexture": {"index": mr_tex},
                    "metallicFactor": meta["metallicFactor"],
                    "roughnessFactor": meta["roughnessFactor"],
                },
                "doubleSided": mkey in ("cloak", "hair", "inner"),
            }
            if lod < 2:
                mat_def["normalTexture"] = {"index": gb.add_png_texture(maps["normal"], f"{cid}_{mkey}_normal")}
                mat_def["occlusionTexture"] = {"index": gb.add_png_texture(maps["ao"], f"{cid}_{mkey}_ao")}
            em = meta["emissiveRGB"]
            if em[0] + em[1] + em[2] > 0:
                mat_def["emissiveTexture"] = {"index": gb.add_png_texture(maps["emissive"], f"{cid}_{mkey}_emissive")}
                mat_def["emissiveFactor"] = [em[0] / 255.0 * 0.85, em[1] / 255.0 * 0.85, em[2] / 255.0 * 0.85]
            if meta["alphaMode"] == "BLEND":
                mat_def["alphaMode"] = "BLEND"
            mat_idx_map[mkey] = len(gb.materials)
            gb.materials.append(mat_def)

        # Build bone nodes (indices 0..N-1)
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

        # Build Skin (node indices 0..len(bones)-1)
        ibm_acc = gb.add_accessor_f32(inverse_bind_matrices_flat(bones), "MAT4", 16)
        skin_def = {
            "name": f"{cid}_Rig",
            "inverseBindMatrices": ibm_acc,
            "skeleton": 0,
            "joints": list(range(len(bones))),
        }

        # Build Mesh Primitives (each submesh carries skin joints/weights + morph targets on head)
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

        mesh_def: dict = {"name": f"{cid}_LOD{lod}", "primitives": primitives}
        if morph_target_names:
            mesh_def["weights"] = [0.0] * len(morph_target_names)
            mesh_def["extras"] = {"targetNames": morph_target_names}

        mesh_node_idx = len(nodes)
        nodes.append({"name": f"{cid}_Mesh_LOD{lod}", "mesh": 0, "skin": 0})
        root_wrapper_idx = len(nodes)
        nodes.append({"name": f"{cid}_Root", "children": [0, mesh_node_idx]})

        # Build glTF animations
        bone_idx_by_name = {b.name: i for i, b in enumerate(bones)}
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
                "generator": "LORD OF SHADOW Character Pipeline (tools/export/build_characters.py)",
                "extras": {"characterId": cid, "lod": lod, "license": "CC0-1.0"},
            },
            "scene": 0,
            "scenes": [{"name": f"{cid}_Scene", "nodes": [root_wrapper_idx]}],
            "nodes": nodes,
            "meshes": [mesh_def],
            "skins": [skin_def],
            "animations": gltf_anims,
        }

        out_glb = cdir / "model" / f"{cid}_lod{lod}.glb"
        byte_len = gb.export(out_glb, gltf_doc)
        lod_reports.append({
            "lod": lod,
            "file": str(out_glb),
            "bytes": byte_len,
            "vertices": stats["vertices"],
            "triangles": stats["triangles"],
            "submeshes": stats["submesh_count"],
            "morph_targets": stats["morph_target_count"],
            "bones": len(bones),
            "animations": len(gltf_anims),
        })

        # Bundle mobile-ready LOD1 + LOD2 (+ LOD0 for inspection) into Android assets
        ANDROID_MODELS_DIR.mkdir(parents=True, exist_ok=True)
        shutil.copy2(out_glb, ANDROID_MODELS_DIR / f"{cid}_lod{lod}.glb")
        print(f"  LOD{lod}: {byte_len:,} bytes | {stats['vertices']} verts | {stats['triangles']} tris | {len(bones)} bones | {len(gltf_anims)} clips")

    metadata = {
        "id": cid,
        "name_en": cfg["name_en"],
        "name_ar": cfg["name_ar"],
        "archetype": cfg["archetype"],
        "personality": cfg["personality"],
        "special_ability": cfg["special_ability"],
        "reference_image": cfg["reference_image"],
        "height_meters": cfg["height"],
        "bone_count": len(bones),
        "animation_count": len(clips),
        "facial_expressions": [
            "Neutral", "Happy", "Angry", "Sad", "Surprised", "Fearful",
            "Determined", "Speaking", "Shouting", "Pain", "Blink_L", "Blink_R", "Jaw_Open",
        ],
        "lods": lod_reports,
        "materials": list(materials_meta.keys()),
        "texture_count": len(tex_inventory),
        "license": "CC0-1.0 (Original Project Asset)",
    }
    (cdir / "metadata" / "character_metadata.json").write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    return {"metadata": metadata, "textures": tex_inventory, "skeleton": rig_json, "animations": anim_manifest}


def main() -> None:
    all_meta = []
    all_textures = []
    for cfg in CHARACTER_CONFIGS:
        res = build_one_character(cfg)
        all_meta.append(res["metadata"])
        all_textures.extend(res["textures"])

    # Shared library files
    (ROOT / "shared" / "skeletons" / "humanoid_46_bones.json").write_text(
        json.dumps({"standard": "Rigify-Compatible", "bone_count": 46, "sample_character": "blue_sorceress"}, indent=2),
        encoding="utf-8",
    )
    (ROOT / "shared" / "animation_library" / "clip_catalog.json").write_text(
        json.dumps([
            {"name": c["name"], "category": c["category"], "duration": c["duration"]}
            for c in build_animation_clips("blue_sorceress")
        ], indent=2),
        encoding="utf-8",
    )
    (ROOT / "shared" / "materials" / "pbr_standard.json").write_text(
        json.dumps({
            "workflow": "Metallic-Roughness (glTF 2.0)",
            "required_maps": ["basecolor", "normal", "roughness", "metallic", "ao", "emissive"],
            "optional_maps": ["opacity"],
            "color_space": {"basecolor": "sRGB", "emissive": "sRGB", "normal": "Non-Color", "metallic_roughness": "Non-Color", "ao": "Non-Color"},
        }, indent=2),
        encoding="utf-8",
    )
    (ROOT / "shared" / "shaders" / "pbr_character_notes.md").write_text(
        "# Shared Character PBR Shader Notes\n\n"
        "- Skin: non-metallic (`0.0`), soft roughness (`0.54–0.66`), warm subsurface fill in GLSL shader.\n"
        "- Hair: subtle anisotropic strand sheen (`roughness 0.46–0.56`).\n"
        "- Armor/Metal: high metallic (`0.86–0.96`), crisp specular (`roughness 0.20–0.32`).\n"
        "- Gemstones: low roughness (`0.10–0.12`), controlled emissive glow.\n"
        "- Royal translucent fabrics: `alphaMode = BLEND`, double-sided.\n",
        encoding="utf-8",
    )
    (ROOT / "reports" / "texture_inventory.json").write_text(
        json.dumps({"total_textures": len(all_textures), "textures": all_textures}, indent=2),
        encoding="utf-8",
    )
    print(f"DONE: Built 4 characters x 3 LODs = 12 GLB files, {len(all_textures)} PBR texture maps.")


if __name__ == "__main__":
    main()
