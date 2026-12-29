#!/usr/bin/env python3
"""
Genuine Software Z-Buffered 3D Renderer for LORD OF SHADOW Presentation Sheets.
Reads the ACTUAL exported glTF 2.0 binary (<id>_lod0.glb), applies real skinning
using the embedded skeleton + animation clips, and renders ALL 12 required views
from the exact same 3D model into a labeled 4x3 character sheet PNG.
"""
from __future__ import annotations

import json
import math
import struct
import subprocess
import sys
from pathlib import Path
from typing import Dict, List, Tuple

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "export"))
from png_pbr import write_png_rgba

ROOT = Path("LordOfShadow_Characters")


def parse_glb(path: Path) -> Tuple[dict, bytes]:
    raw = path.read_bytes()
    magic, version, length = struct.unpack_from("<III", raw, 0)
    assert magic == 0x46546C67 and version == 2, f"Invalid GLB: {path}"
    pos = 12
    jlen, jtype = struct.unpack_from("<II", raw, pos)
    pos += 8
    gltf = json.loads(raw[pos:pos + jlen].decode("utf-8"))
    pos += jlen
    blen, btype = struct.unpack_from("<II", raw, pos)
    pos += 8
    return gltf, raw[pos:pos + blen]


def read_accessor(gltf: dict, blob: bytes, acc_idx: int) -> List[float | int]:
    acc = gltf["accessors"][acc_idx]
    bv = gltf["bufferViews"][acc["bufferView"]]
    off = bv.get("byteOffset", 0) + acc.get("byteOffset", 0)
    count = acc["count"]
    comps = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}[acc["type"]]
    ctype = acc["componentType"]
    fmt_char = {5126: "f", 5123: "H", 5125: "I"}[ctype]
    total = count * comps
    return list(struct.unpack_from(f"<{total}{fmt_char}", blob, off))


def quat_mul(a, b):
    ax, ay, az, aw = a
    bx, by, bz, bw = b
    return (
        aw * bx + ax * bw + ay * bz - az * by,
        aw * by - ax * bz + ay * bw + az * bx,
        aw * bz + ax * by - ay * bx + az * bw,
        aw * bw - ax * bx - ay * by - az * bz,
    )


def quat_to_mat(q, t):
    x, y, z, w = q
    xx, yy, zz = x * x, y * y, z * z
    xy, xz, yz = x * y, x * z, y * z
    wx, wy, wz = w * x, w * y, w * z
    return [
        [1 - 2 * (yy + zz), 2 * (xy - wz),     2 * (xz + wy),     t[0]],
        [2 * (xy + wz),     1 - 2 * (xx + zz), 2 * (yz - wx),     t[1]],
        [2 * (xz - wy),     2 * (yz + wx),     1 - 2 * (xx + yy), t[2]],
        [0.0, 0.0, 0.0, 1.0],
    ]


def mat_mul(A, B):
    return [[sum(A[i][k] * B[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def mat_mul_vec(M, v):
    x, y, z = v
    return (
        M[0][0] * x + M[0][1] * y + M[0][2] * z + M[0][3],
        M[1][0] * x + M[1][1] * y + M[1][2] * z + M[1][3],
        M[2][0] * x + M[2][1] * y + M[2][2] * z + M[2][3],
    )


def mat_mul_dir(M, v):
    x, y, z = v
    return (
        M[0][0] * x + M[0][1] * y + M[0][2] * z,
        M[1][0] * x + M[1][1] * y + M[1][2] * z,
        M[2][0] * x + M[2][1] * y + M[2][2] * z,
    )


def eval_skin_matrices(gltf: dict, blob: bytes, anim_name: str | None, norm_time: float) -> List[List[List[float]]]:
    nodes = gltf["nodes"]
    skin = gltf["skins"][0]
    joints = skin["joints"]
    ibms_flat = read_accessor(gltf, blob, skin["inverseBindMatrices"])

    # Rest locals
    local_rots = {i: (0.0, 0.0, 0.0, 1.0) for i in joints}
    local_trans = {i: tuple(nodes[i].get("translation", [0.0, 0.0, 0.0])) for i in joints}

    if anim_name:
        anim = next((a for a in gltf.get("animations", []) if a["name"] == anim_name), None)
        if anim:
            for ch in anim["channels"]:
                tgt = ch["target"]
                nidx = tgt["node"]
                if tgt["path"] != "rotation":
                    continue
                samp = anim["samplers"][ch["sampler"]]
                times = read_accessor(gltf, blob, samp["input"])
                vals = read_accessor(gltf, blob, samp["output"])
                dur = max(times[-1], 1e-4)
                t = norm_time * dur
                k = 0
                while k < len(times) - 2 and times[k + 1] < t:
                    k += 1
                f = (t - times[k]) / max(times[k + 1] - times[k], 1e-5)
                f = max(0.0, min(1.0, f))
                qa = vals[k * 4:k * 4 + 4]
                qb = vals[(k + 1) * 4:(k + 1) * 4 + 4]
                # nlerp
                dot = sum(qa[c] * qb[c] for c in range(4))
                if dot < 0.0:
                    qb = [-c for c in qb]
                q = [qa[c] * (1.0 - f) + qb[c] * f for c in range(4)]
                ln = math.sqrt(sum(c * c for c in q))
                local_rots[nidx] = tuple(c / max(ln, 1e-6) for c in q)

    parent_of = {}
    for i, nd in enumerate(nodes):
        for ch in nd.get("children", []):
            parent_of[ch] = i

    world_mats: Dict[int, List[List[float]]] = {}

    def get_world(idx: int):
        if idx in world_mats:
            return world_mats[idx]
        m = quat_to_mat(local_rots.get(idx, (0, 0, 0, 1)), local_trans.get(idx, (0, 0, 0)))
        if idx in parent_of and parent_of[idx] in joints:
            m = mat_mul(get_world(parent_of[idx]), m)
        world_mats[idx] = m
        return m

    skin_mats = []
    for k, jidx in enumerate(joints):
        ibm_flat = ibms_flat[k * 16:(k + 1) * 16]
        ibm = [
            [ibm_flat[0], ibm_flat[4], ibm_flat[8],  ibm_flat[12]],
            [ibm_flat[1], ibm_flat[5], ibm_flat[9],  ibm_flat[13]],
            [ibm_flat[2], ibm_flat[6], ibm_flat[10], ibm_flat[14]],
            [ibm_flat[3], ibm_flat[7], ibm_flat[11], ibm_flat[15]],
        ]
        skin_mats.append(mat_mul(get_world(jidx), ibm))
    return skin_mats


def render_view(
    w: int,
    h: int,
    tris_data: List[tuple],
    cam_yaw: float,
    cam_pitch: float,
    target: Tuple[float, float, float],
    dist: float,
    ortho: bool,
    ortho_scale: float,
    bg_top: Tuple[int, int, int],
    bg_bot: Tuple[int, int, int],
) -> bytearray:
    buf = bytearray(w * h * 4)
    zbuf = [float("inf")] * (w * h)
    # Gradient dark fantasy backdrop
    for y in range(h):
        t = y / max(1, h - 1)
        r = int(bg_top[0] * (1 - t) + bg_bot[0] * t)
        g = int(bg_top[1] * (1 - t) + bg_bot[1] * t)
        b = int(bg_top[2] * (1 - t) + bg_bot[2] * t)
        row = bytes((r, g, b, 255)) * w
        buf[y * w * 4:(y + 1) * w * 4] = row

    cy, sy = math.cos(cam_yaw), math.sin(cam_yaw)
    cp, sp = math.cos(cam_pitch), math.sin(cam_pitch)
    eye = (
        target[0] + sy * cp * dist,
        target[1] + sp * dist,
        target[2] + cy * cp * dist,
    )
    fwd = (target[0] - eye[0], target[1] - eye[1], target[2] - eye[2])
    fl = math.sqrt(sum(c * c for c in fwd))
    fwd = (fwd[0] / fl, fwd[1] / fl, fwd[2] / fl)
    up0 = (0.0, 1.0, 0.0)
    right = (fwd[1] * up0[2] - fwd[2] * up0[1], fwd[2] * up0[0] - fwd[0] * up0[2], fwd[0] * up0[1] - fwd[1] * up0[0])
    rl = math.sqrt(sum(c * c for c in right))
    right = (right[0] / rl, right[1] / rl, right[2] / rl)
    up = (right[1] * fwd[2] - right[2] * fwd[1], right[2] * fwd[0] - right[0] * fwd[2], right[0] * fwd[1] - right[1] * fwd[0])

    # 3-point studio lighting (cool moon key + warm rim + violet bounce)
    key_dir = (0.48, 0.65, 0.58)
    rim_dir = (-0.62, 0.40, -0.68)
    aspect = w / h

    def project(p):
        vx, vy, vz = p[0] - eye[0], p[1] - eye[1], p[2] - eye[2]
        cx = vx * right[0] + vy * right[1] + vz * right[2]
        cy_v = vx * up[0] + vy * up[1] + vz * up[2]
        cz = vx * fwd[0] + vy * fwd[1] + vz * fwd[2]
        if cz < 0.08:
            return None
        if ortho:
            nx = cx / (ortho_scale * aspect)
            ny = cy_v / ortho_scale
        else:
            f = 1.95
            nx = (cx * f) / (cz * aspect)
            ny = (cy_v * f) / cz
        sx = (nx * 0.5 + 0.5) * w
        sy_p = (0.5 - ny * 0.5) * h
        return (sx, sy_p, cz)

    for p0, p1, p2, nrm, base_rgb, metal, rough, em_rgb in tris_data:
        s0 = project(p0)
        s1 = project(p1)
        s2 = project(p2)
        if not s0 or not s1 or not s2:
            continue
        x0, y0, z0 = s0
        x1, y1, z1 = s1
        x2, y2, z2 = s2
        area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
        if abs(area) < 0.35:
            continue

        minx = max(0, int(min(x0, x1, x2)))
        maxx = min(w - 1, int(max(x0, x1, x2)) + 1)
        miny = max(0, int(min(y0, y1, y2)))
        maxy = min(h - 1, int(max(y0, y1, y2)) + 1)
        if minx > maxx or miny > maxy:
            continue

        # Flat PBR-like lighting per triangle (orient double-sided normals toward camera)
        nl = math.sqrt(nrm[0] ** 2 + nrm[1] ** 2 + nrm[2] ** 2)
        nx, ny, nz = (nrm[0] / nl, nrm[1] / nl, nrm[2] / nl) if nl > 1e-6 else (0.0, 1.0, 0.0)
        view_d = (-fwd[0], -fwd[1], -fwd[2])
        if nx * view_d[0] + ny * view_d[1] + nz * view_d[2] < 0.0:
            nx, ny, nz = -nx, -ny, -nz

        ndotl_key = max(0.0, nx * key_dir[0] + ny * key_dir[1] + nz * key_dir[2])
        ndotl_rim = max(0.0, nx * rim_dir[0] + ny * rim_dir[1] + nz * rim_dir[2])
        hv = (key_dir[0] + view_d[0], key_dir[1] + view_d[1], key_dir[2] + view_d[2])
        hl = math.sqrt(hv[0] ** 2 + hv[1] ** 2 + hv[2] ** 2)
        ndoth = max(0.0, (nx * hv[0] + ny * hv[1] + nz * hv[2]) / max(hl, 1e-5))
        spec_pow = 8.0 + (1.0 - rough) * 48.0
        spec = (ndoth ** spec_pow) * (0.10 + 0.58 * metal + (0.35 if rough < 0.2 else 0.0))
        fres = ((1.0 - max(0.0, nx * view_d[0] + ny * view_d[1] + nz * view_d[2])) ** 3.2) * (0.12 + 0.25 * metal)

        diff_k = (0.42 + 0.68 * ndotl_key) * (1.0 - metal * 0.25)
        cr = min(255, int(base_rgb[0] * diff_k + 255 * spec + 210 * ndotl_rim * 0.14 + 210 * fres * 0.12 + em_rgb[0] * 0.85))
        cg = min(255, int(base_rgb[1] * diff_k + 248 * spec + 215 * ndotl_rim * 0.14 + 215 * fres * 0.12 + em_rgb[1] * 0.85))
        cb = min(255, int(base_rgb[2] * diff_k + 245 * spec + 235 * ndotl_rim * 0.18 + 235 * fres * 0.14 + em_rgb[2] * 0.85))

        inv_a = 1.0 / area
        for py in range(miny, maxy + 1):
            row_off = py * w
            for px in range(minx, maxx + 1):
                w0 = ((x1 - px) * (y2 - py) - (x2 - px) * (y1 - py)) * inv_a
                w1 = ((x2 - px) * (y0 - py) - (x0 - px) * (y2 - py)) * inv_a
                w2 = 1.0 - w0 - w1
                if w0 >= -0.001 and w1 >= -0.001 and w2 >= -0.001:
                    z = w0 * z0 + w1 * z1 + w2 * z2
                    idx = row_off + px
                    if z < zbuf[idx]:
                        zbuf[idx] = z
                        p4 = idx * 4
                        buf[p4] = cr
                        buf[p4 + 1] = cg
                        buf[p4 + 2] = cb
                        buf[p4 + 3] = 255
    return buf


def build_posed_tris(gltf: dict, blob: bytes, mats_meta: dict, anim_name: str | None, norm_time: float) -> List[tuple]:
    skin_mats = eval_skin_matrices(gltf, blob, anim_name, norm_time)
    mat_keys = list(mats_meta.keys())
    tris_data: List[tuple] = []

    for prim in gltf["meshes"][0]["primitives"]:
        attrs = prim["attributes"]
        pos = read_accessor(gltf, blob, attrs["POSITION"])
        nrm = read_accessor(gltf, blob, attrs["NORMAL"])
        jts = read_accessor(gltf, blob, attrs["JOINTS_0"])
        wts = read_accessor(gltf, blob, attrs["WEIGHTS_0"])
        idx = read_accessor(gltf, blob, prim["indices"])

        m_idx = prim["material"]
        m_meta = mats_meta[mat_keys[m_idx]]
        base_rgb = tuple(m_meta["baseColorRGB"])
        em_rgb = tuple(m_meta["emissiveRGB"])
        metal = float(m_meta["metallicFactor"])
        rough = float(m_meta["roughnessFactor"])

        vcount = len(pos) // 3
        s_pos = []
        s_nrm = []
        for vi in range(vcount):
            p = (pos[vi * 3], pos[vi * 3 + 1], pos[vi * 3 + 2])
            nv = (nrm[vi * 3], nrm[vi * 3 + 1], nrm[vi * 3 + 2])
            px = py = pz = nx = ny = nz = 0.0
            for c in range(4):
                w = wts[vi * 4 + c]
                if w <= 1e-5:
                    continue
                m = skin_mats[jts[vi * 4 + c]]
                tp = mat_mul_vec(m, p)
                tn = mat_mul_dir(m, nv)
                px += tp[0] * w; py += tp[1] * w; pz += tp[2] * w
                nx += tn[0] * w; ny += tn[1] * w; nz += tn[2] * w
            s_pos.append((px, py, pz))
            s_nrm.append((nx, ny, nz))

        for ti in range(0, len(idx), 3):
            a, b, c = idx[ti], idx[ti + 1], idx[ti + 2]
            avg_n = (
                s_nrm[a][0] + s_nrm[b][0] + s_nrm[c][0],
                s_nrm[a][1] + s_nrm[b][1] + s_nrm[c][1],
                s_nrm[a][2] + s_nrm[b][2] + s_nrm[c][2],
            )
            tris_data.append((s_pos[a], s_pos[b], s_pos[c], avg_n, base_rgb, metal, rough, em_rgb))
    return tris_data


def render_character(cid: str) -> None:
    cdir = ROOT / "characters" / cid
    glb_path = cdir / "model" / f"{cid}_lod0.glb"
    mats_meta = json.loads((cdir / "materials" / "materials.json").read_text(encoding="utf-8"))
    char_meta = json.loads((cdir / "metadata" / "character_metadata.json").read_text(encoding="utf-8"))
    h = float(char_meta["height_meters"])

    gltf, blob = parse_glb(glb_path)
    tris_neutral = build_posed_tris(gltf, blob, mats_meta, None, 0.0)
    tris_combat = build_posed_tris(gltf, blob, mats_meta, "Attack_Light", 0.35)
    tris_special = build_posed_tris(gltf, blob, mats_meta, "Cast_Special", 0.50)

    tw, th = 280, 340
    bg_t, bg_b = (18, 16, 28), (38, 30, 56)

    views = [
        ("Front Ortho",     tris_neutral, 0.0,           0.04, (0.0, h * 0.51, 0.0), 3.1, True,  h * 0.58),
        ("Back Ortho",      tris_neutral, math.pi,       0.04, (0.0, h * 0.51, 0.0), 3.1, True,  h * 0.58),
        ("Left Profile",    tris_neutral, -math.pi / 2,  0.04, (0.0, h * 0.51, 0.0), 3.1, True,  h * 0.58),
        ("Right Profile",   tris_neutral, math.pi / 2,   0.04, (0.0, h * 0.51, 0.0), 3.1, True,  h * 0.58),
        ("Front 3/4",       tris_neutral, 0.55,          0.12, (0.0, h * 0.51, 0.0), 2.55, False, h * 0.58),
        ("Back 3/4",        tris_neutral, math.pi - 0.55,0.14, (0.0, h * 0.51, 0.0), 2.65, False, h * 0.58),
        ("Face Close-up",   tris_neutral, 0.22,          0.06, (0.0, h * 0.90, 0.02),0.68, False, 0.24),
        ("Armor Detail",    tris_neutral, 0.38,          0.10, (0.0, h * 0.72, 0.02),1.05, False, 0.38),
        ("Weapon Detail",   tris_neutral, -0.58,         0.08, (-0.18, h * 0.58, 0.05), 1.45, False, 0.55),
        ("Neutral Pose",    tris_neutral, 0.25,          0.08, (0.0, h * 0.51, 0.0), 2.55, False, h * 0.58),
        ("Combat Pose",     tris_combat,  0.48,          0.10, (0.0, h * 0.52, 0.0), 2.55, False, h * 0.58),
        ("Special Ability", tris_special, 0.35,          0.12, (0.0, h * 0.53, 0.0), 2.65, False, h * 0.58),
    ]

    render_dir = cdir / "renders"
    render_dir.mkdir(parents=True, exist_ok=True)
    tile_paths = []
    for label, tris, yaw, pitch, tgt, dist, ortho, osc in views:
        px = render_view(tw, th, tris, yaw, pitch, tgt, dist, ortho, osc, bg_t, bg_b)
        fname = label.lower().replace(" ", "_").replace("/", "_") + ".png"
        out_tile = render_dir / fname
        write_png_rgba(out_tile, tw, th, px)
        # Stamp label on bottom edge via ImageMagick using bundled Cinzel font
        subprocess.run(
            ["convert", str(out_tile), "-gravity", "South", "-background", "#0A0812", "-splice", "0x26",
             "-font", "app/src/main/res/font/cinzel.ttf",
             "-fill", "#E8C882", "-pointsize", "13", "-annotate", "+0+6", label, str(out_tile)],
            check=False,
        )
        tile_paths.append(out_tile)

    # Compose 4x3 master presentation sheet
    sheet_path = render_dir / f"{cid}_sheet.png"
    rows = []
    for r in range(3):
        rp = render_dir / f"_row_{r}.png"
        subprocess.run(["convert", "+append"] + [str(p) for p in tile_paths[r * 4:(r + 1) * 4]] + [str(rp)], check=True)
        rows.append(rp)
    subprocess.run(["convert", "-append"] + [str(rp) for rp in rows] + [str(sheet_path)], check=True)
    for rp in rows:
        rp.unlink(missing_ok=True)
    # Add header banner
    title = f"{char_meta['name_en']}  |  LOD0 Real GLB  |  {char_meta['bone_count']} Bones  |  {char_meta['animation_count']} Clips"
    subprocess.run(
        ["convert", str(sheet_path), "-gravity", "North", "-background", "#090710", "-splice", "0x42",
         "-font", "app/src/main/res/font/cinzel.ttf",
         "-fill", "#F6E2A6", "-pointsize", "17", "-annotate", "+0+12", title, str(sheet_path)],
        check=False,
    )
    print(f"Rendered 12-view 3D presentation sheet: {sheet_path} ({sheet_path.stat().st_size:,} bytes)")


def main() -> None:
    for cid in ("blue_sorceress", "shadow_sorceress", "crimson_warrior", "shadow_king"):
        render_character(cid)


if __name__ == "__main__":
    main()
