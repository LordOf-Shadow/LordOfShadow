#!/usr/bin/env python3
"""
Procedural binary glTF 2.0 (.glb) 3D asset generator for LORD OF SHADOW (CinematicLife).

All geometry is authored procedurally by this script under CC0-1.0 (original project work).
Produces spec-compliant GLB v2 files (magic 0x46546C67, JSON + BIN chunks) with
POSITION, NORMAL, TEXCOORD_0, unsigned short INDICES, and PBR metallicRoughness materials,
plus reports/asset_inventory.json with exact SHA-256 hashes and mesh metrics.
"""

import hashlib
import json
import math
import os
import struct

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "models")
REPORT_PATH = os.path.join(ROOT, "reports", "asset_inventory.json")


class MeshBuilder:
    def __init__(self):
        self.positions = []
        self.normals = []
        self.uvs = []
        self.indices = []

    def add_quad(self, p0, p1, p2, p3, n, u0=(0.0, 0.0), u1=(1.0, 0.0), u2=(1.0, 1.0), u3=(0.0, 1.0)):
        base = len(self.positions)
        for p, uv in zip((p0, p1, p2, p3), (u0, u1, u2, u3)):
            self.positions.append(p)
            self.normals.append(n)
            self.uvs.append(uv)
        self.indices.extend([base, base + 1, base + 2, base, base + 2, base + 3])

    def add_box(self, cx, cy, cz, sx, sy, sz):
        hx, hy, hz = sx * 0.5, sy * 0.5, sz * 0.5
        x0, x1 = cx - hx, cx + hx
        y0, y1 = cy - hy, cy + hy
        z0, z1 = cz - hz, cz + hz
        # Front (+Z)
        self.add_quad((x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1), (0.0, 0.0, 1.0))
        # Back (-Z)
        self.add_quad((x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0), (0.0, 0.0, -1.0))
        # Right (+X)
        self.add_quad((x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (1.0, 0.0, 0.0))
        # Left (-X)
        self.add_quad((x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0), (-1.0, 0.0, 0.0))
        # Top (+Y)
        self.add_quad((x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0), (0.0, 1.0, 0.0))
        # Bottom (-Y)
        self.add_quad((x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1), (0.0, -1.0, 0.0))

    def add_cylinder(self, cx, y0, cz, r_bottom, r_top, height, segs=12):
        y1 = y0 + height
        base = len(self.positions)
        for i in range(segs + 1):
            a = (i / segs) * math.tau
            ca, sa = math.cos(a), math.sin(a)
            slope = (r_bottom - r_top) / max(height, 1e-4)
            ny = slope
            nl = math.sqrt(ca * ca + sa * sa + ny * ny)
            nx, nny, nz = ca / nl, ny / nl, sa / nl
            u = i / segs
            self.positions.append((cx + ca * r_bottom, y0, cz + sa * r_bottom))
            self.normals.append((nx, nny, nz))
            self.uvs.append((u, 0.0))
            self.positions.append((cx + ca * r_top, y1, cz + sa * r_top))
            self.normals.append((nx, nny, nz))
            self.uvs.append((u, 1.0))
        for i in range(segs):
            i0 = base + i * 2
            i1 = i0 + 1
            i2 = i0 + 2
            i3 = i0 + 3
            self.indices.extend([i0, i2, i3, i0, i3, i1])

        # Caps
        bot_c = len(self.positions)
        self.positions.append((cx, y0, cz))
        self.normals.append((0.0, -1.0, 0.0))
        self.uvs.append((0.5, 0.5))
        for i in range(segs):
            a = (i / segs) * math.tau
            self.positions.append((cx + math.cos(a) * r_bottom, y0, cz + math.sin(a) * r_bottom))
            self.normals.append((0.0, -1.0, 0.0))
            self.uvs.append((0.5 + 0.5 * math.cos(a), 0.5 + 0.5 * math.sin(a)))
        for i in range(segs):
            self.indices.extend([bot_c, bot_c + 1 + ((i + 1) % segs), bot_c + 1 + i])

        top_c = len(self.positions)
        self.positions.append((cx, y1, cz))
        self.normals.append((0.0, 1.0, 0.0))
        self.uvs.append((0.5, 0.5))
        for i in range(segs):
            a = (i / segs) * math.tau
            self.positions.append((cx + math.cos(a) * r_top, y1, cz + math.sin(a) * r_top))
            self.normals.append((0.0, 1.0, 0.0))
            self.uvs.append((0.5 + 0.5 * math.cos(a), 0.5 + 0.5 * math.sin(a)))
        for i in range(segs):
            self.indices.extend([top_c, top_c + 1 + i, top_c + 1 + ((i + 1) % segs)])

    def add_sphere(self, cx, cy, cz, rx, ry, rz, rings=8, segs=12):
        base = len(self.positions)
        for r in range(rings + 1):
            v = r / rings
            phi = v * math.pi
            sp, cp = math.sin(phi), math.cos(phi)
            for s in range(segs + 1):
                u = s / segs
                theta = u * math.tau
                ct, st = math.cos(theta), math.sin(theta)
                nx, ny, nz = sp * ct, cp, sp * st
                self.positions.append((cx + rx * nx, cy + ry * ny, cz + rz * nz))
                self.normals.append((nx, ny, nz))
                self.uvs.append((u, v))
        stride = segs + 1
        for r in range(rings):
            for s in range(segs):
                a = base + r * stride + s
                b = a + 1
                c = a + stride
                d = c + 1
                self.indices.extend([a, c, d, a, d, b])

    def build_glb(self, name, base_color, metallic=0.35, roughness=0.55, emissive=(0.0, 0.0, 0.0)):
        pos_bytes = bytearray()
        norm_bytes = bytearray()
        uv_bytes = bytearray()
        idx_bytes = bytearray()

        min_p = [float("inf")] * 3
        max_p = [float("-inf")] * 3
        for p in self.positions:
            for k in range(3):
                if p[k] < min_p[k]:
                    min_p[k] = p[k]
                if p[k] > max_p[k]:
                    max_p[k] = p[k]
            pos_bytes += struct.pack("<3f", *p)
        for n in self.normals:
            norm_bytes += struct.pack("<3f", *n)
        for uv in self.uvs:
            uv_bytes += struct.pack("<2f", *uv)
        for i in self.indices:
            idx_bytes += struct.pack("<H", i)

        def pad4(b):
            rem = len(b) % 4
            if rem:
                b += b"\x00" * (4 - rem)
            return b

        pos_bytes = pad4(pos_bytes)
        norm_bytes = pad4(norm_bytes)
        uv_bytes = pad4(uv_bytes)
        idx_bytes = pad4(idx_bytes)

        offset_pos = 0
        offset_norm = offset_pos + len(pos_bytes)
        offset_uv = offset_norm + len(norm_bytes)
        offset_idx = offset_uv + len(uv_bytes)
        bin_blob = bytes(pos_bytes + norm_bytes + uv_bytes + idx_bytes)

        gltf = {
            "asset": {
                "version": "2.0",
                "generator": "LordOfShadow-Procedural-GLB-Builder/1.0",
                "copyright": "CC0-1.0 Original Project Asset"
            },
            "scene": 0,
            "scenes": [{"name": name, "nodes": [0]}],
            "nodes": [{"name": name, "mesh": 0}],
            "materials": [{
                "name": f"{name}_mat",
                "pbrMetallicRoughness": {
                    "baseColorFactor": list(base_color),
                    "metallicFactor": metallic,
                    "roughnessFactor": roughness
                },
                "emissiveFactor": list(emissive)
            }],
            "meshes": [{
                "name": name,
                "primitives": [{
                    "attributes": {
                        "POSITION": 0,
                        "NORMAL": 1,
                        "TEXCOORD_0": 2
                    },
                    "indices": 3,
                    "material": 0
                }]
            }],
            "buffers": [{"byteLength": len(bin_blob)}],
            "bufferViews": [
                {"buffer": 0, "byteOffset": offset_pos, "byteLength": len(pos_bytes), "target": 34962},
                {"buffer": 0, "byteOffset": offset_norm, "byteLength": len(norm_bytes), "target": 34962},
                {"buffer": 0, "byteOffset": offset_uv, "byteLength": len(uv_bytes), "target": 34962},
                {"buffer": 0, "byteOffset": offset_idx, "byteLength": len(idx_bytes), "target": 34963}
            ],
            "accessors": [
                {
                    "bufferView": 0, "componentType": 5126, "count": len(self.positions),
                    "type": "VEC3", "min": [round(v, 4) for v in min_p], "max": [round(v, 4) for v in max_p]
                },
                {"bufferView": 1, "componentType": 5126, "count": len(self.normals), "type": "VEC3"},
                {"buffer": 2, "componentType": 5126, "count": len(self.uvs), "type": "VEC2"},
                {"bufferView": 3, "componentType": 5123, "count": len(self.indices), "type": "SCALAR"}
            ]
        }

        json_bytes = json.dumps(gltf, separators=(",", ":")).encode("utf-8")
        pad = (4 - (len(json_bytes) % 4)) % 4
        json_bytes += b" " * pad

        total_length = 12 + 8 + len(json_bytes) + 8 + len(bin_blob)
        header = struct.pack("<III", 0x46546C67, 2, total_length)
        chunk0 = struct.pack("<II", len(json_bytes), 0x4E4F534A) + json_bytes
        chunk1 = struct.pack("<II", len(bin_blob), 0x004E4942) + bin_blob
        return header + chunk0 + chunk1, min_p, max_p


def make_adam():
    m = MeshBuilder()
    # Boots & legs
    m.add_box(-0.14, 0.42, 0.0, 0.16, 0.84, 0.18)
    m.add_box(0.14, 0.42, 0.0, 0.16, 0.84, 0.18)
    # Armored torso & waist
    m.add_box(0.0, 1.02, 0.0, 0.44, 0.32, 0.28)
    m.add_box(0.0, 1.32, 0.0, 0.50, 0.46, 0.30)
    # Layered shoulder pauldrons
    m.add_box(-0.34, 1.46, 0.0, 0.24, 0.20, 0.30)
    m.add_box(0.34, 1.46, 0.0, 0.24, 0.20, 0.30)
    # Arms & gauntlets
    m.add_box(-0.36, 1.12, 0.0, 0.15, 0.56, 0.16)
    m.add_box(0.36, 1.12, 0.0, 0.15, 0.56, 0.16)
    # Head & hood
    m.add_sphere(0.0, 1.72, 0.0, 0.14, 0.16, 0.15, 8, 12)
    m.add_box(0.0, 1.74, -0.04, 0.36, 0.34, 0.32)
    # Tattered flowing cloak (back)
    m.add_box(0.0, 0.88, -0.22, 0.66, 1.32, 0.06)
    m.add_box(-0.24, 0.30, -0.28, 0.28, 0.48, 0.05)
    m.add_box(0.24, 0.34, -0.27, 0.28, 0.44, 0.05)
    # Back-mounted shadow greatsword silhouette
    m.add_box(0.06, 1.18, -0.28, 0.08, 1.38, 0.04)
    m.add_box(0.06, 1.62, -0.28, 0.34, 0.06, 0.06)
    return m.build_glb("adam_hero", (0.14, 0.11, 0.20, 1.0), metallic=0.68, roughness=0.40, emissive=(0.18, 0.05, 0.34))


def make_guard():
    m = MeshBuilder()
    m.add_box(-0.14, 0.42, 0.0, 0.17, 0.84, 0.19)
    m.add_box(0.14, 0.42, 0.0, 0.17, 0.84, 0.19)
    m.add_box(0.0, 1.24, 0.0, 0.50, 0.68, 0.32)
    m.add_box(-0.34, 1.44, 0.0, 0.22, 0.22, 0.26)
    m.add_box(0.34, 1.44, 0.0, 0.22, 0.22, 0.26)
    m.add_box(-0.36, 1.12, 0.0, 0.16, 0.52, 0.16)
    m.add_box(0.36, 1.12, 0.0, 0.16, 0.52, 0.16)
    m.add_sphere(0.0, 1.72, 0.0, 0.15, 0.18, 0.16, 8, 12)
    # Spear
    m.add_cylinder(0.42, 0.10, 0.12, 0.025, 0.025, 2.25, 8)
    m.add_cylinder(0.42, 2.35, 0.12, 0.06, 0.005, 0.36, 8)
    return m.build_glb("prison_guard", (0.28, 0.25, 0.26, 1.0), metallic=0.72, roughness=0.45)


def make_boss():
    m = MeshBuilder()
    m.add_box(-0.24, 0.60, 0.0, 0.28, 1.20, 0.30)
    m.add_box(0.24, 0.60, 0.0, 0.28, 1.20, 0.30)
    m.add_box(0.0, 1.65, 0.0, 0.92, 0.98, 0.56)
    m.add_box(-0.62, 1.98, 0.0, 0.42, 0.36, 0.48)
    m.add_box(0.62, 1.98, 0.0, 0.42, 0.36, 0.48)
    m.add_sphere(0.0, 2.38, 0.0, 0.24, 0.26, 0.24, 8, 12)
    # Crown horns
    m.add_cylinder(-0.18, 2.52, 0.0, 0.05, 0.01, 0.38, 8)
    m.add_cylinder(0.18, 2.52, 0.0, 0.05, 0.01, 0.38, 8)
    # Massive chain greataxe
    m.add_cylinder(0.68, 0.20, 0.22, 0.045, 0.045, 2.60, 8)
    m.add_box(0.68, 2.35, 0.28, 0.64, 0.52, 0.08)
    return m.build_glb("warden_boss", (0.26, 0.11, 0.14, 1.0), metallic=0.78, roughness=0.38, emissive=(0.24, 0.04, 0.05))


def make_brazier():
    m = MeshBuilder()
    m.add_box(0.0, 0.14, 0.0, 0.72, 0.28, 0.72)
    m.add_cylinder(0.0, 0.28, 0.0, 0.22, 0.18, 0.68, 10)
    m.add_cylinder(0.0, 0.96, 0.0, 0.24, 0.54, 0.34, 12)
    return m.build_glb("brazier", (0.20, 0.18, 0.19, 1.0), metallic=0.65, roughness=0.58)


def make_crate():
    m = MeshBuilder()
    m.add_box(0.0, 0.50, 0.0, 1.0, 1.0, 1.0)
    # Corner reinforcements
    for sx in (-0.48, 0.48):
        for sz in (-0.48, 0.48):
            m.add_box(sx, 0.50, sz, 0.08, 1.04, 0.08)
    return m.build_glb("wooden_crate", (0.34, 0.22, 0.14, 1.0), metallic=0.10, roughness=0.86)


def make_iron_cage():
    m = MeshBuilder()
    m.add_box(0.0, 0.10, 0.0, 2.6, 0.20, 2.6)
    m.add_box(0.0, 2.75, 0.0, 2.6, 0.20, 2.6)
    for i in range(-2, 3):
        off = i * 0.58
        m.add_cylinder(off, 0.20, 1.24, 0.04, 0.04, 2.45, 6)
        m.add_cylinder(off, 0.20, -1.24, 0.04, 0.04, 2.45, 6)
        m.add_cylinder(1.24, 0.20, off, 0.04, 0.04, 2.45, 6)
        m.add_cylinder(-1.24, 0.20, off, 0.04, 0.04, 2.45, 6)
    return m.build_glb("iron_cage", (0.16, 0.16, 0.19, 1.0), metallic=0.82, roughness=0.48)


def make_knight_statue():
    m = MeshBuilder()
    m.add_box(0.0, 0.85, 0.0, 1.85, 1.70, 1.85)
    m.add_box(0.0, 1.82, 0.0, 1.55, 0.24, 1.55)
    m.add_box(-0.28, 2.55, 0.0, 0.34, 1.25, 0.36)
    m.add_box(0.28, 2.55, 0.0, 0.34, 1.25, 0.36)
    m.add_box(0.0, 3.65, 0.0, 1.02, 1.15, 0.62)
    m.add_box(-0.68, 4.02, 0.0, 0.42, 0.36, 0.48)
    m.add_box(0.68, 4.02, 0.0, 0.42, 0.36, 0.48)
    m.add_sphere(0.0, 4.48, 0.0, 0.26, 0.30, 0.26, 8, 12)
    # Resting greatsword in front
    m.add_box(0.0, 2.85, 0.48, 0.14, 1.90, 0.06)
    m.add_box(0.0, 3.65, 0.48, 0.60, 0.09, 0.10)
    return m.build_glb("knight_statue", (0.30, 0.31, 0.35, 1.0), metallic=0.22, roughness=0.78)


def make_arch_gate():
    m = MeshBuilder()
    m.add_box(-2.4, 2.6, 0.0, 1.4, 5.2, 1.6)
    m.add_box(2.4, 2.6, 0.0, 1.4, 5.2, 1.6)
    m.add_box(0.0, 5.6, 0.0, 6.4, 1.2, 1.8)
    m.add_box(-1.6, 4.6, 0.0, 1.0, 1.0, 1.5)
    m.add_box(1.6, 4.6, 0.0, 1.0, 1.0, 1.5)
    return m.build_glb("prison_arch_gate", (0.24, 0.22, 0.29, 1.0), metallic=0.18, roughness=0.84)


def make_shadow_sword():
    m = MeshBuilder()
    m.add_cylinder(0.0, 0.0, 0.0, 0.025, 0.025, 0.30, 8)
    m.add_sphere(0.0, -0.02, 0.0, 0.045, 0.045, 0.045, 6, 8)
    m.add_box(0.0, 0.31, 0.0, 0.32, 0.05, 0.06)
    m.add_box(0.0, 0.90, 0.0, 0.09, 1.15, 0.03)
    return m.build_glb("shadow_sword", (0.22, 0.16, 0.36, 1.0), metallic=0.88, roughness=0.25, emissive=(0.45, 0.14, 0.85))


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    os.makedirs(os.path.dirname(REPORT_PATH), exist_ok=True)

    builders = [
        ("adam_hero.glb", "character", make_adam),
        ("prison_guard.glb", "character", make_guard),
        ("warden_boss.glb", "character", make_boss),
        ("brazier.glb", "prop", make_brazier),
        ("wooden_crate.glb", "prop", make_crate),
        ("iron_cage.glb", "environment", make_iron_cage),
        ("knight_statue.glb", "environment", make_knight_statue),
        ("prison_arch_gate.glb", "environment", make_arch_gate),
        ("shadow_sword.glb", "weapon", make_shadow_sword),
    ]

    entries = []
    for filename, category, fn in builders:
        blob, min_p, max_p = fn()
        path = os.path.join(OUT_DIR, filename)
        with open(path, "wb") as f:
            f.write(blob)
        sha = hashlib.sha256(blob).hexdigest()
        # parse back json chunk to report exact counts
        json_len = struct.unpack("<I", blob[12:16])[0]
        meta = json.loads(blob[20:20 + json_len].decode("utf-8"))
        vert_count = meta["accessors"][0]["count"]
        tri_count = meta["accessors"][3]["count"] // 3
        entries.append({
            "file": f"app/src/main/assets/models/{filename}",
            "category": category,
            "format": "glTF 2.0 Binary (.glb)",
            "source": "Procedural project generator (tools/assets/generate_3d_assets.py)",
            "license": "CC0-1.0 (Original Project Asset)",
            "attribution": "None required",
            "bytes": len(blob),
            "sha256": sha,
            "vertices": vert_count,
            "triangles": tri_count,
            "bounds_min": [round(v, 3) for v in min_p],
            "bounds_max": [round(v, 3) for v in max_p],
        })
        print(f"Generated {filename}: {len(blob)} bytes, {vert_count} verts, {tri_count} tris")

    # Also catalog Adam portrait cropped from user character sheet
    portrait_path = os.path.join(ROOT, "app", "src", "main", "res", "drawable", "img_adam_portrait.png")
    if os.path.exists(portrait_path):
        with open(portrait_path, "rb") as f:
            p_blob = f.read()
        entries.append({
            "file": "app/src/main/res/drawable/img_adam_portrait.png",
            "category": "hud_portrait",
            "format": "PNG 256x256",
            "source": "User-supplied Adam character reference sheet",
            "license": "Project-owned user reference",
            "attribution": "Lord of Shadow project art",
            "bytes": len(p_blob),
            "sha256": hashlib.sha256(p_blob).hexdigest()
        })

    inventory = {
        "project": "LORD OF SHADOW (CinematicLife)",
        "generator": "tools/assets/generate_3d_assets.py",
        "total_assets": len(entries),
        "glb_models_count": sum(1 for e in entries if e["file"].endswith(".glb")),
        "assets": entries
    }
    with open(REPORT_PATH, "w", encoding="utf-8") as f:
        json.dump(inventory, f, indent=2)
    print(f"Wrote {REPORT_PATH} ({len(entries)} entries)")


if __name__ == "__main__":
    main()
