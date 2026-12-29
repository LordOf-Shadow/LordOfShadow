#!/usr/bin/env python3
"""
Anatomical 3D Character Mesh Sculptor for LORD OF SHADOW.
Generates distinct, multi-material, fully weighted 3D character meshes for:
  - blue_sorceress   (Royal blue/silver/ivory translucent layered gown, sapphire hair wreath, arcane orb)
  - shadow_sorceress (Black/deep-violet armor & torn cloak, violet crystal hairpiece, void orb & dagger)
  - crimson_warrior  (Athletic male, blackened-steel engraved armor, crimson cloak, broadsword)
  - shadow_king      (Mature bearded king, jagged gold/violet crown, fur collar, lion pauldrons, royal staff & cloak)

Every character has:
  - Unique body proportions & facial silhouette
  - Real 3D eyes, eyelids, nose bridge/tip, sculpted lips, ears, brow ridge, jaw/beard
  - Individual 5 fingers on both hands
  - Separated logical outfit components with thickness & folds
  - Multi-layer curved hair locks following the scalp
  - 12 real glTF morph targets on the head primitive
  - Normalized 4-influence skin weights referencing the 46-bone Rigify-compatible skeleton
"""
from __future__ import annotations

import math
from dataclasses import dataclass, field
from typing import Callable, Dict, List, Tuple

from skeleton_anim import BoneDef

Vec3 = Tuple[float, float, float]
Vec2 = Tuple[float, float]


@dataclass
class SubMesh:
    name: str
    material_key: str
    positions: List[float] = field(default_factory=list)
    normals: List[float] = field(default_factory=list)
    uvs: List[float] = field(default_factory=list)
    joints: List[int] = field(default_factory=list)    # 4 uint16 bone indices per vert
    weights: List[float] = field(default_factory=list) # 4 float weights summing to 1.0
    indices: List[int] = field(default_factory=list)
    morph_targets: Dict[str, List[float]] = field(default_factory=dict)  # target_name -> flat delta positions

    def vertex_count(self) -> int:
        return len(self.positions) // 3

    def tri_count(self) -> int:
        return len(self.indices) // 3

    def add_vert(
        self,
        pos: Vec3,
        norm: Vec3,
        uv: Vec2,
        influences: List[Tuple[int, float]],
    ) -> int:
        idx = self.vertex_count()
        nx, ny, nz = norm
        ln = math.sqrt(nx * nx + ny * ny + nz * nz)
        if ln > 1e-8:
            nx, ny, nz = nx / ln, ny / ln, nz / ln
        else:
            nx, ny, nz = 0.0, 1.0, 0.0
        self.positions.extend((float(pos[0]), float(pos[1]), float(pos[2])))
        self.normals.extend((float(nx), float(ny), float(nz)))
        self.uvs.extend((float(uv[0]), float(uv[1])))

        # Normalize up to 4 skin influences
        top = sorted(influences, key=lambda kv: -kv[1])[:4]
        while len(top) < 4:
            top.append((0, 0.0))
        s = sum(w for _, w in top)
        if s <= 1e-8:
            top = [(0, 1.0), (0, 0.0), (0, 0.0), (0, 0.0)]
            s = 1.0
        self.joints.extend(int(j) for j, _ in top)
        self.weights.extend(float(w / s) for _, w in top)
        return idx

    def add_tri(self, a: int, b: int, c: int) -> None:
        self.indices.extend((a, b, c))


def _bidx(bones: List[BoneDef], name: str) -> int:
    for i, b in enumerate(bones):
        if b.name == name:
            return i
    return 0


def _loft_tube(
    sm: SubMesh,
    rings: List[Tuple[Vec3, float, float]],  # (center, rx, rz)
    segs: int,
    influences_fn: Callable[[float, float, Vec3], List[Tuple[int, float]]],
    cap_bottom: bool = False,
    cap_top: bool = False,
    profile_fn: Callable[[float, float], float] | None = None,
    z_offset_fn: Callable[[float, float], float] | None = None,
    v_scale: float = 1.0,
) -> None:
    """Create a smooth organic lofted limb/torso/cloth tube with optional radial sculpting."""
    nr = len(rings)
    grid: List[List[int]] = []
    for r_i, (center, rx, rz) in enumerate(rings):
        v = r_i / max(1, nr - 1)
        row: List[int] = []
        for s_i in range(segs + 1):
            u = s_i / segs
            ang = u * math.pi * 2.0
            ca = math.cos(ang)
            sa = math.sin(ang)
            mod = profile_fn(v, ang) if profile_fn else 1.0
            zo = z_offset_fn(v, ang) if z_offset_fn else 0.0
            px = center[0] + sa * rx * mod
            py = center[1]
            pz = center[2] + ca * rz * mod + zo
            nx = sa / max(rx * mod, 1e-4)
            nz = ca / max(rz * mod, 1e-4)
            ny = 0.0
            if 0 < r_i < nr - 1:
                dr = ((rings[r_i + 1][1] - rings[r_i - 1][1]) + (rings[r_i + 1][2] - rings[r_i - 1][2])) * 0.5
                dy = rings[r_i + 1][0][1] - rings[r_i - 1][0][1]
                if abs(dy) > 1e-5:
                    ny = -dr / dy
            row.append(sm.add_vert((px, py, pz), (nx, ny, nz), (u, v * v_scale), influences_fn(v, ang, (px, py, pz))))
        grid.append(row)

    for r_i in range(nr - 1):
        for s_i in range(segs):
            a = grid[r_i][s_i]
            b = grid[r_i][s_i + 1]
            c = grid[r_i + 1][s_i + 1]
            d = grid[r_i + 1][s_i]
            sm.add_tri(a, b, c)
            sm.add_tri(a, c, d)

    if cap_bottom:
        cpos = rings[0][0]
        cidx = sm.add_vert(cpos, (0.0, -1.0, 0.0), (0.5, 0.0), influences_fn(0.0, 0.0, cpos))
        for s_i in range(segs):
            sm.add_tri(cidx, grid[0][s_i + 1], grid[0][s_i])
    if cap_top:
        cpos = rings[-1][0]
        cidx = sm.add_vert(cpos, (0.0, 1.0, 0.0), (0.5, 1.0), influences_fn(1.0, 0.0, cpos))
        for s_i in range(segs):
            sm.add_tri(cidx, grid[-1][s_i], grid[-1][s_i + 1])


def _add_sphere(
    sm: SubMesh,
    center: Vec3,
    rx: float,
    ry: float,
    rz: float,
    stacks: int,
    slices: int,
    bone_idx: int,
    sculpt_fn: Callable[[float, float, float, float, float], Vec3] | None = None,
) -> int:
    start_idx = sm.vertex_count()
    rings: List[List[int]] = []
    for i in range(stacks + 1):
        v = i / stacks
        phi = v * math.pi  # 0=top, pi=bottom
        sp = math.sin(phi)
        cp = math.cos(phi)
        row: List[int] = []
        for j in range(slices + 1):
            u = j / slices
            theta = u * math.pi * 2.0  # 0 = +Z (front face)
            sx = math.sin(theta) * sp
            sy = cp
            sz = math.cos(theta) * sp
            dx, dy, dz = sculpt_fn(sx, sy, sz, u, v) if sculpt_fn else (0.0, 0.0, 0.0)
            px = center[0] + sx * rx + dx
            py = center[1] + sy * ry + dy
            pz = center[2] + sz * rz + dz
            nx = sx / max(rx, 1e-4) + dx * 4.0
            ny = sy / max(ry, 1e-4) + dy * 4.0
            nz = sz / max(rz, 1e-4) + dz * 4.0
            row.append(sm.add_vert((px, py, pz), (nx, ny, nz), (u, v), [(bone_idx, 1.0)]))
        rings.append(row)

    for i in range(stacks):
        for j in range(slices):
            a = rings[i][j]
            b = rings[i][j + 1]
            c = rings[i + 1][j + 1]
            d = rings[i + 1][j]
            if i > 0:
                sm.add_tri(a, c, b)
            if i < stacks - 1:
                sm.add_tri(a, d, c)
    return start_idx


def _add_sheet(
    sm: SubMesh,
    rows: int,
    cols: int,
    pos_fn: Callable[[float, float], Vec3],
    influences_fn: Callable[[float, float, Vec3], List[Tuple[int, float]]],
    thickness: float = 0.014,
) -> None:
    """Create a double-sided solidified fabric sheet (front & back faces + edge seams) for cloaks/robes/hair ribbons."""
    pts: List[List[Vec3]] = []
    for r in range(rows + 1):
        v = r / rows
        row_pts = []
        for c in range(cols + 1):
            u = c / cols
            row_pts.append(pos_fn(u, v))
        pts.append(row_pts)

    def estimate_norm(r: int, c: int) -> Vec3:
        p0 = pts[r][c]
        pu = pts[r][min(cols, c + 1)]
        pm = pts[r][max(0, c - 1)]
        pv = pts[min(rows, r + 1)][c]
        pvm = pts[max(0, r - 1)][c]
        tx = (pu[0] - pm[0], pu[1] - pm[1], pu[2] - pm[2])
        ty = (pv[0] - pvm[0], pv[1] - pvm[1], pv[2] - pvm[2])
        nx = tx[1] * ty[2] - tx[2] * ty[1]
        ny = tx[2] * ty[0] - tx[0] * ty[2]
        nz = tx[0] * ty[1] - tx[1] * ty[0]
        ln = math.sqrt(nx * nx + ny * ny + nz * nz)
        return (nx / ln, ny / ln, nz / ln) if ln > 1e-6 else (0.0, 0.0, -1.0)

    front_grid: List[List[int]] = []
    back_grid: List[List[int]] = []
    half = thickness * 0.5
    for r in range(rows + 1):
        v = r / rows
        fg, bg = [], []
        for c in range(cols + 1):
            u = c / cols
            p = pts[r][c]
            n = estimate_norm(r, c)
            infs = influences_fn(u, v, p)
            fp = (p[0] + n[0] * half, p[1] + n[1] * half, p[2] + n[2] * half)
            bp = (p[0] - n[0] * half, p[1] - n[1] * half, p[2] - n[2] * half)
            fg.append(sm.add_vert(fp, n, (u, v), infs))
            bg.append(sm.add_vert(bp, (-n[0], -n[1], -n[2]), (u, v), infs))
        front_grid.append(fg)
        back_grid.append(bg)

    for r in range(rows):
        for c in range(cols):
            # Front
            a, b = front_grid[r][c], front_grid[r][c + 1]
            d, e = front_grid[r + 1][c], front_grid[r + 1][c + 1]
            sm.add_tri(a, b, e)
            sm.add_tri(a, e, d)
            # Back
            ba, bb = back_grid[r][c], back_grid[r][c + 1]
            bd, be = back_grid[r + 1][c], back_grid[r + 1][c + 1]
            sm.add_tri(ba, be, bb)
            sm.add_tri(ba, bd, be)


def _add_prism(
    sm: SubMesh,
    center: Vec3,
    sx: float,
    sy: float,
    sz: float,
    bone_idx: int,
    taper_top: float = 1.0,
) -> None:
    """Create a beveled box/blade/gemstone prism."""
    hx, hy, hz = sx * 0.5, sy * 0.5, sz * 0.5
    htx, htz = hx * taper_top, hz * taper_top
    verts = [
        (center[0] - hx, center[1] - hy, center[2] - hz),
        (center[0] + hx, center[1] - hy, center[2] - hz),
        (center[0] + hx, center[1] - hy, center[2] + hz),
        (center[0] - hx, center[1] - hy, center[2] + hz),
        (center[0] - htx, center[1] + hy, center[2] - htz),
        (center[0] + htx, center[1] + hy, center[2] - htz),
        (center[0] + htx, center[1] + hy, center[2] + htz),
        (center[0] - htx, center[1] + hy, center[2] + htz),
    ]
    faces = [
        ((0, 0, -1), (0, 1, 5, 4)),
        ((0, 0, 1),  (2, 3, 7, 6)),
        ((-1, 0, 0), (3, 0, 4, 7)),
        ((1, 0, 0),  (1, 2, 6, 5)),
        ((0, 1, 0),  (4, 5, 6, 7)),
        ((0, -1, 0), (3, 2, 1, 0)),
    ]
    uvs = [(0.0, 0.0), (1.0, 0.0), (1.0, 1.0), (0.0, 1.0)]
    for norm, (a, b, c, d) in faces:
        ids = [sm.add_vert(verts[idx], norm, uvs[k], [(bone_idx, 1.0)]) for k, idx in enumerate((a, b, c, d))]
        sm.add_tri(ids[0], ids[1], ids[2])
        sm.add_tri(ids[0], ids[2], ids[3])


def _add_octa_gem(sm: SubMesh, center: Vec3, r: float, h: float, bone_idx: int) -> None:
    """Faceted royal diamond/sapphire/amethyst gemstone."""
    top = (center[0], center[1] + h, center[2])
    bot = (center[0], center[1] - h, center[2])
    eq = [
        (center[0] + r, center[1], center[2]),
        (center[0], center[1], center[2] + r * 0.72),
        (center[0] - r, center[1], center[2]),
        (center[0], center[1], center[2] - r * 0.72),
    ]
    for i in range(4):
        p1, p2 = eq[i], eq[(i + 1) % 4]
        for apex, flip in ((top, False), (bot, True)):
            a, b, c = (apex, p1, p2) if not flip else (apex, p2, p1)
            ux, uy, uz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
            vx, vy, vz = c[0] - a[0], c[1] - a[1], c[2] - a[2]
            n = (uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx)
            i0 = sm.add_vert(a, n, (0.5, 1.0 if not flip else 0.0), [(bone_idx, 1.0)])
            i1 = sm.add_vert(b, n, (0.0, 0.5), [(bone_idx, 1.0)])
            i2 = sm.add_vert(c, n, (1.0, 0.5), [(bone_idx, 1.0)])
            sm.add_tri(i0, i1, i2)


def _generate_face_morph_targets(head_sm: SubMesh, head_center: Vec3) -> Dict[str, List[float]]:
    """
    Create 12 real glTF morph target delta arrays on the sculpted head mesh:
    Happy, Angry, Sad, Surprised, Fearful, Determined, Speaking, Shouting, Pain, Blink_L, Blink_R, Jaw_Open.
    """
    target_names = [
        "Happy", "Angry", "Sad", "Surprised", "Fearful",
        "Determined", "Speaking", "Shouting", "Pain",
        "Blink_L", "Blink_R", "Jaw_Open",
    ]
    targets: Dict[str, List[float]] = {name: [0.0] * len(head_sm.positions) for name in target_names}
    hx, hy, hz = head_center

    for vi in range(head_sm.vertex_count()):
        px = head_sm.positions[vi * 3] - hx
        py = head_sm.positions[vi * 3 + 1] - hy
        pz = head_sm.positions[vi * 3 + 2] - hz
        if pz < 0.02:
            continue  # only displace front face vertices
        off = vi * 3
        is_mouth = -0.095 < py < -0.032 and abs(px) < 0.048
        is_jaw = py <= -0.045 and pz > 0.025
        is_brow = 0.025 < py < 0.068 and abs(px) < 0.065
        is_eye_l = 0.008 < py < 0.042 and 0.012 < px < 0.062
        is_eye_r = 0.008 < py < 0.042 and -0.062 < px < -0.012
        is_cheek = -0.042 < py < 0.008 and 0.025 < abs(px) < 0.068

        if is_mouth:
            targets["Happy"][off + 1] = 0.010 * (abs(px) / 0.045)
            targets["Happy"][off] = 0.006 * (1.0 if px > 0 else -1.0)
            targets["Sad"][off + 1] = -0.010 * (abs(px) / 0.045)
            targets["Angry"][off + 1] = -0.006
            targets["Surprised"][off + 1] = -0.016
            targets["Speaking"][off + 1] = -0.012
            targets["Shouting"][off + 1] = -0.026
            targets["Pain"][off + 1] = -0.010
            targets["Pain"][off] = 0.008 * (1.0 if px > 0 else -1.0)
            targets["Fearful"][off + 1] = -0.012
        if is_jaw:
            targets["Jaw_Open"][off + 1] = -0.024
            targets["Speaking"][off + 1] += -0.011
            targets["Shouting"][off + 1] += -0.022
            targets["Surprised"][off + 1] += -0.014
        if is_brow:
            inner = 1.0 - min(1.0, abs(px) / 0.065)
            targets["Angry"][off + 1] = -0.012 * inner
            targets["Determined"][off + 1] = -0.009 * inner
            targets["Sad"][off + 1] = 0.010 * inner
            targets["Fearful"][off + 1] = 0.013 * inner
            targets["Surprised"][off + 1] = 0.014
            targets["Pain"][off + 1] = -0.010 * inner
        if is_eye_l:
            targets["Blink_L"][off + 1] = -0.010
            targets["Pain"][off + 1] = -0.006
        if is_eye_r:
            targets["Blink_R"][off + 1] = -0.010
            targets["Pain"][off + 1] = -0.006
        if is_cheek:
            targets["Happy"][off + 1] += 0.005
            targets["Happy"][off + 2] += 0.004

    return targets


def _sculpt_head(
    head_sm: SubMesh,
    eye_sm: SubMesh,
    center: Vec3,
    rx: float,
    ry: float,
    rz: float,
    is_female: bool,
    is_mature: bool,
    stacks: int,
    slices: int,
    bones: List[BoneDef],
) -> None:
    """Sculpt a genuine anatomical 3D head: forehead, brow ridge, nose bridge/tip, cheekbones, lips, chin, ears & eye sockets."""
    head_idx = _bidx(bones, "head")
    jaw_idx = _bidx(bones, "jaw")
    eye_l_idx = _bidx(bones, "eye_l")
    eye_r_idx = _bidx(bones, "eye_r")

    def sculpt(sx: float, sy: float, sz: float, u: float, v: float) -> Vec3:
        dx, dy, dz = 0.0, 0.0, 0.0
        # Narrow jaw tapering toward chin (sharper for female, stronger for warrior/king)
        if sy < -0.15:
            t = (-sy - 0.15) / 0.85
            taper = 0.34 if is_female else (0.14 if is_mature else 0.20)
            dx -= sx * rx * taper * t
        # Brow ridge
        if sz > 0.45 and 0.16 < sy < 0.36 and abs(sx) < 0.65:
            dz += 0.010 * (1.0 if not is_female else 0.45)
        # Eye sockets recessed smoothly
        if sz > 0.45 and -0.02 < sy < 0.20 and 0.16 < abs(sx) < 0.56:
            de = math.exp(-((abs(sx) - 0.36) / 0.14) ** 2 - ((sy - 0.08) / 0.08) ** 2)
            dz -= 0.015 * de
        # Defined Nose bridge + tip
        if sz > 0.55 and -0.34 < sy < 0.20 and abs(sx) < 0.18:
            dn = math.exp(-(sx / 0.085) ** 2)
            tip = math.exp(-((sy + 0.18) / 0.13) ** 2)
            bridge = math.exp(-((sy - 0.02) / 0.18) ** 2) * 0.55
            dz += (0.028 * tip + 0.014 * bridge) * dn * (0.85 if is_female else 1.12)
        # Cheekbones
        if sz > 0.35 and -0.22 < sy < 0.04 and 0.38 < abs(sx) < 0.78:
            dc = math.exp(-((abs(sx) - 0.55) / 0.16) ** 2 - ((sy + 0.08) / 0.10) ** 2)
            dz += 0.009 * dc
            dx += (1.0 if sx > 0 else -1.0) * 0.006 * dc
        # Sculpted upper & lower lips
        if sz > 0.55 and -0.58 < sy < -0.30 and abs(sx) < 0.28:
            dm = math.exp(-(sx / 0.16) ** 2)
            upper = math.exp(-((sy + 0.38) / 0.045) ** 2)
            lower = math.exp(-((sy + 0.49) / 0.055) ** 2)
            dz += (0.015 * upper + 0.013 * lower) * dm
            if abs(sy + 0.435) < 0.025:
                dz -= 0.008 * dm
        # Strong chin
        if sz > 0.35 and sy < -0.68 and abs(sx) < 0.28:
            dz += 0.012 * (1.0 - abs(sx) / 0.28)
        return (dx, dy, dz)

    _add_sphere(head_sm, center, rx, ry, rz, stacks, slices, head_idx, sculpt)

    # Sculpted ears (left & right)
    for sgn in (1.0, -1.0):
        _add_sphere(
            head_sm,
            (center[0] + sgn * rx * 0.96, center[1] - ry * 0.02, center[2] - rz * 0.06),
            0.013, 0.032, 0.022,
            max(4, stacks // 3), max(6, slices // 3),
            head_idx,
        )

    # Eyeballs seated inside sockets
    eye_r = 0.0145 if is_female else 0.0155
    for sgn, eidx in ((1.0, eye_l_idx), (-1.0, eye_r_idx)):
        ec = (center[0] + sgn * rx * 0.36, center[1] + ry * 0.08, center[2] + rz * 0.80)
        _add_sphere(eye_sm, ec, eye_r, eye_r * 0.92, eye_r * 0.88, max(4, stacks // 3), max(6, slices // 3), eidx)

    # Defined upper & lower eyelids
    for sgn in (1.0, -1.0):
        _add_prism(
            head_sm,
            (center[0] + sgn * rx * 0.36, center[1] + ry * 0.145, center[2] + rz * 0.86),
            eye_r * 2.1, 0.006, 0.012,
            head_idx,
        )

    # Populate 12 facial morph targets
    head_sm.morph_targets = _generate_face_morph_targets(head_sm, center)


def _add_hand_with_fingers(
    sm: SubMesh,
    wrist: Vec3,
    sgn: float,
    scale: float,
    segs: int,
    bones: List[BoneDef],
    side: str,
) -> None:
    """Palm + 5 distinct articulated individual fingers (thumb, index, middle, ring, pinky)."""
    hand_idx = _bidx(bones, f"hand_{side}")
    palm_r = 0.032 * scale
    _add_prism(sm, (wrist[0] + sgn * 0.005 * scale, wrist[1] - 0.042 * scale, wrist[2] + 0.006 * scale), palm_r * 2.1, 0.072 * scale, 0.026 * scale, hand_idx, 0.92)
    finger_specs = [
        ("thumb",  0.030, -0.025, 0.016, 0.048, 0.010),
        ("index",  0.024, -0.075, 0.010, 0.068, 0.0085),
        ("middle", 0.008, -0.078, 0.008, 0.075, 0.0085),
        ("ring",  -0.009, -0.076, 0.006, 0.068, 0.008),
        ("pinky", -0.024, -0.072, 0.004, 0.055, 0.007),
    ]
    for fname, ox, oy, oz, flen, frad in finger_specs:
        fidx = _bidx(bones, f"{fname}_{side}")
        fx = wrist[0] + sgn * ox * scale
        fy0 = wrist[1] + oy * scale
        fz = wrist[2] + oz * scale
        _loft_tube(
            sm,
            [
                ((fx, fy0, fz), frad * scale, frad * scale),
                ((fx + sgn * 0.003 * scale, fy0 - flen * 0.55 * scale, fz + 0.005 * scale), frad * 0.88 * scale, frad * 0.88 * scale),
                ((fx + sgn * 0.004 * scale, fy0 - flen * scale, fz + 0.009 * scale), frad * 0.65 * scale, frad * 0.65 * scale),
            ],
            max(4, segs // 2),
            lambda v, a, p, fi=fidx: [(fi, 1.0)],
            cap_top=False,
            cap_bottom=True,
        )


def build_character_geometry(
    character_id: str,
    bones: List[BoneDef],
    lod: int = 0,
) -> Tuple[List[SubMesh], Dict[str, dict]]:
    """
    Construct a unique, anatomically proportioned, fully layered 3D character mesh for one of the 4 designs.
    Returns (submeshes, metadata_stats).
    """
    # Detail levels (LOD0 = high, LOD1 = mobile balanced, LOD2 = low-poly distant)
    radial_segs = (20, 12, 8)[lod]
    head_stacks = (18, 12, 8)[lod]
    head_slices = (22, 14, 10)[lod]
    cloth_rows = (16, 10, 6)[lod]
    cloth_cols = (14, 8, 5)[lod]
    hair_strands = (11, 7, 4)[lod]

    is_female = character_id in ("blue_sorceress", "shadow_sorceress")
    is_mature = character_id == "shadow_king"

    # Unique per-character anatomical proportions
    specs = {
        "blue_sorceress":   dict(h=1.74, sh=0.195, hip=0.165, waist=0.115, bust=0.145, hr=(0.095, 0.122, 0.106), hand_s=0.92),
        "shadow_sorceress": dict(h=1.73, sh=0.198, hip=0.162, waist=0.112, bust=0.148, hr=(0.094, 0.120, 0.108), hand_s=0.92),
        "crimson_warrior":  dict(h=1.84, sh=0.255, hip=0.168, waist=0.152, bust=0.185, hr=(0.104, 0.130, 0.118), hand_s=1.08),
        "shadow_king":      dict(h=1.92, sh=0.285, hip=0.182, waist=0.172, bust=0.208, hr=(0.110, 0.138, 0.126), hand_s=1.18),
    }[character_id]

    h = specs["h"]
    sh = specs["sh"]
    hip = specs["hip"]
    waist = specs["waist"]
    bust = specs["bust"]
    hrx, hry, hrz = specs["hr"]
    hand_s = specs["hand_s"]

    # Helper bone indices
    pelvis = _bidx(bones, "pelvis")
    spine1 = _bidx(bones, "spine_01")
    spine2 = _bidx(bones, "spine_02")
    chest = _bidx(bones, "chest")
    neck = _bidx(bones, "neck")
    head = _bidx(bones, "head")
    hair_back = _bidx(bones, "hair_back")
    cloak1 = _bidx(bones, "cloak_01")
    cloak2 = _bidx(bones, "cloak_02")
    weapon_r = _bidx(bones, "weapon_r")

    # Logical sub-meshes (separated for material & shader assignment)
    sm_skin = SubMesh("Head_And_Body_Skin", "skin")
    sm_eyes = SubMesh("Eyes_Iris", "gem")
    sm_hair = SubMesh("Hair_Layered_Locks", "hair")
    sm_inner = SubMesh("Clothing_Inner", "inner")
    sm_robe = SubMesh("Cloak_And_Outer_Robe", "cloak")
    sm_armor = SubMesh("Armor_Plates", "armor")
    sm_metal = SubMesh("Metal_Trim_Ornaments", "metal")
    sm_leather = SubMesh("Leather_Straps_Gloves", "leather")
    sm_boots = SubMesh("Boots_Footwear", "boots")
    sm_gem = SubMesh("Gemstones_Crown_Magic", "gem")
    sm_weapon = SubMesh("Weapon_And_Magic_Props", "weapon")
    sm_fur = SubMesh("Fur_Collar", "fur") if character_id == "shadow_king" else None

    head_center = bones[head].rest_world
    head_center = (head_center[0], head_center[1] + hry * 0.42, head_center[2])

    # ── 1. Sculpted 3D Head & Eyes + 12 Facial Morph Targets ──
    _sculpt_head(sm_skin, sm_eyes, head_center, hrx, hry, hrz, is_female, is_mature, head_stacks, head_slices, bones)

    # Mature King's sculpted dark beard + mustache
    if character_id == "shadow_king":
        _loft_tube(
            sm_hair,
            [
                ((0.0, head_center[1] - hry * 0.50, head_center[2] + hrz * 0.55), hrx * 0.72, hrz * 0.48),
                ((0.0, head_center[1] - hry * 0.90, head_center[2] + hrz * 0.62), hrx * 0.64, hrz * 0.44),
                ((0.0, head_center[1] - hry * 1.28, head_center[2] + hrz * 0.45), hrx * 0.36, hrz * 0.30),
            ],
            max(8, radial_segs - 4),
            lambda v, a, p: [(head, 1.0)],
            cap_bottom=True,
            cap_top=True,
        )

    # ── 2. Neck ──
    neck_y = bones[neck].rest_world[1]
    _loft_tube(
        sm_skin,
        [
            ((0.0, neck_y - 0.04, -0.005), 0.056 if is_female else 0.072, 0.054 if is_female else 0.068),
            ((0.0, neck_y + 0.04, 0.0),    0.048 if is_female else 0.065, 0.048 if is_female else 0.064),
            ((0.0, neck_y + 0.10, 0.006),  0.047 if is_female else 0.062, 0.048 if is_female else 0.062),
        ],
        max(8, radial_segs - 4),
        lambda v, a, p: [(neck, 1.0 - v * 0.4), (head, v * 0.4)],
    )

    # ── 3. Torso & Pelvis (inner clothing + chest armor) ──
    py_pelvis = bones[pelvis].rest_world[1]
    py_s1 = bones[spine1].rest_world[1]
    py_s2 = bones[spine2].rest_world[1]
    py_ch = bones[chest].rest_world[1]
    torso_rings = [
        ((0.0, py_pelvis - 0.08, 0.0), hip * 1.02, hip * (0.72 if is_female else 0.64)),
        ((0.0, py_pelvis + 0.02, 0.0), hip * 0.96, hip * (0.68 if is_female else 0.60)),
        ((0.0, py_s1,            0.0), waist * 1.02, waist * 0.72),
        ((0.0, py_s2,            0.01), (waist + bust) * 0.52, (waist + bust) * 0.40),
        ((0.0, py_ch,            0.015), bust, bust * (0.78 if is_female else 0.68)),
        ((0.0, neck_y - 0.02,    0.0), sh * 0.86, bust * 0.58),
    ]
    _loft_tube(
        sm_inner,
        torso_rings,
        radial_segs,
        lambda v, a, p: [
            (pelvis, max(0.0, 1.0 - v * 3.0)),
            (spine1, max(0.0, 1.0 - abs(v - 0.35) * 3.2)),
            (chest, max(0.0, (v - 0.45) * 2.0)),
        ],
        cap_bottom=True,
        cap_top=True,
    )

    # Feminine sculpted bust / armor cuirass differentiation
    if is_female:
        for sgn in (1.0, -1.0):
            _add_sphere(
                sm_armor if character_id == "shadow_sorceress" else sm_inner,
                (sgn * 0.070, py_ch - 0.02, bust * 0.56),
                0.068, 0.062, 0.068,
                max(6, head_stacks // 2), max(8, head_slices // 2),
                chest,
            )
    else:
        # Layered blackened-steel chest armor breastplate for male heroes
        plate_rings = [
            ((0.0, py_s1 + 0.02, 0.012), waist * 1.12, waist * 0.78),
            ((0.0, py_s2 + 0.02, 0.022), bust * 1.02, bust * 0.74),
            ((0.0, py_ch + 0.03, 0.022), bust * 1.08, bust * 0.78),
            ((0.0, neck_y - 0.03, 0.008), sh * 0.90, bust * 0.62),
        ]
        _loft_tube(
            sm_armor,
            plate_rings,
            radial_segs,
            lambda v, a, p: [(spine2, 1.0 - v), (chest, v)],
            cap_bottom=True,
            cap_top=True,
        )

    # Waist belt & ornate buckle gem
    _loft_tube(
        sm_leather,
        [
            ((0.0, py_pelvis + 0.04, 0.0), hip * 1.04, hip * 0.72),
            ((0.0, py_pelvis + 0.11, 0.0), waist * 1.10, waist * 0.78),
        ],
        radial_segs,
        lambda v, a, p: [(pelvis, 0.6), (spine1, 0.4)],
    )
    _add_octa_gem(sm_gem, (0.0, py_pelvis + 0.075, waist * 0.84), 0.028, 0.038, pelvis)
    _add_octa_gem(sm_gem, (0.0, py_ch + 0.06, bust * 0.80), 0.026 if is_female else 0.032, 0.036 if is_female else 0.044, chest)

    # Cross leather straps for Crimson Warrior
    if character_id == "crimson_warrior":
        _add_prism(sm_leather, (0.0, py_s2 + 0.04, bust * 0.76), 0.055, 0.42, 0.024, chest)
        _add_octa_gem(sm_gem, (-0.11, py_ch + 0.10, bust * 0.68), 0.026, 0.026, chest)  # crimson royal brooch

    # Ornate collar / choker for sorceresses or massive fur collar for Shadow King
    if is_female:
        _loft_tube(
            sm_metal,
            [
                ((0.0, neck_y - 0.005, 0.0), 0.058, 0.056),
                ((0.0, neck_y + 0.030, 0.0), 0.054, 0.053),
            ],
            radial_segs,
            lambda v, a, p: [(neck, 1.0)],
        )
        _add_octa_gem(sm_gem, (0.0, neck_y + 0.012, 0.062), 0.018, 0.024, neck)
    elif sm_fur is not None:
        # Shadow King dramatic layered dark fur collar around shoulders/neck
        for i in range(12):
            ang = -math.pi * 0.85 + (i / 11.0) * math.pi * 1.7
            fx = math.sin(ang) * sh * 0.92
            fz = -math.cos(ang) * 0.18 - 0.04
            fy = neck_y - 0.03 + 0.02 * math.cos(i)
            _add_sphere(sm_fur, (fx, fy, fz), 0.095, 0.075, 0.088, max(5, head_stacks // 3), max(6, head_slices // 3), chest)

    # ── 4. Arms, Shoulders, Pauldrons, Gloves & 5-Finger Hands ──
    for side, sgn in (("l", 1.0), ("r", -1.0)):
        ua = _bidx(bones, f"upper_arm_{side}")
        fa = _bidx(bones, f"forearm_{side}")
        hd = _bidx(bones, f"hand_{side}")
        sh_b = _bidx(bones, f"shoulder_{side}")
        p_ua = bones[ua].rest_world
        p_fa = bones[fa].rest_world
        p_hd = bones[hd].rest_world

        # Sculpted Pauldrons (distinct per character)
        if character_id == "blue_sorceress":
            _add_sphere(sm_metal, (p_ua[0] + sgn * 0.025, p_ua[1] + 0.015, 0.0), 0.068, 0.048, 0.072, max(5, head_stacks // 3), max(6, head_slices // 3), sh_b)
            _add_octa_gem(sm_gem, (p_ua[0] + sgn * 0.055, p_ua[1] + 0.02, 0.05), 0.014, 0.022, sh_b)
        elif character_id == "shadow_sorceress":
            _add_sphere(sm_armor, (p_ua[0] + sgn * 0.030, p_ua[1] + 0.018, 0.0), 0.078, 0.056, 0.082, max(5, head_stacks // 3), max(6, head_slices // 3), sh_b)
            _add_prism(sm_metal, (p_ua[0] + sgn * 0.082, p_ua[1] + 0.045, 0.0), 0.03, 0.07, 0.03, sh_b, 0.25)
        elif character_id == "crimson_warrior":
            _add_sphere(sm_armor, (p_ua[0] + sgn * 0.035, p_ua[1] + 0.025, 0.0), 0.098, 0.078, 0.105, max(6, head_stacks // 3), max(8, head_slices // 3), sh_b)
            _add_prism(sm_metal, (p_ua[0] + sgn * 0.105, p_ua[1] + 0.02, 0.01), 0.028, 0.09, 0.07, sh_b, 0.3)
        else:  # shadow_king monumental lion pauldrons
            _add_sphere(sm_metal, (p_ua[0] + sgn * 0.048, p_ua[1] + 0.030, 0.0), 0.125, 0.105, 0.128, max(6, head_stacks // 3), max(8, head_slices // 3), sh_b)
            _add_octa_gem(sm_gem, (p_ua[0] + sgn * 0.120, p_ua[1] + 0.035, 0.06), 0.022, 0.030, sh_b)

        arm_r = 0.044 if is_female else (0.060 if character_id == "crimson_warrior" else 0.068)
        arm_target = sm_skin if is_female else sm_inner
        _loft_tube(
            arm_target,
            [
                ((p_ua[0], p_ua[1], p_ua[2]), arm_r * 1.10, arm_r * 1.05),
                (((p_ua[0] + p_fa[0]) * 0.5, (p_ua[1] + p_fa[1]) * 0.5, 0.0), arm_r * 0.96, arm_r * 0.94),
                ((p_fa[0], p_fa[1], p_fa[2]), arm_r * 0.85, arm_r * 0.82),
            ],
            max(8, radial_segs - 4),
            lambda v, a, p, u_b=ua, f_b=fa: [(u_b, 1.0 - v * 0.45), (f_b, v * 0.45)],
        )

        # Bracers / gauntlets
        _loft_tube(
            sm_armor if not is_female else sm_metal,
            [
                ((p_fa[0], p_fa[1], p_fa[2]), arm_r * 0.92, arm_r * 0.90),
                ((p_hd[0], p_hd[1], p_hd[2]), arm_r * 0.72, arm_r * 0.68),
            ],
            max(8, radial_segs - 4),
            lambda v, a, p, f_b=fa, h_b=hd: [(f_b, 1.0 - v * 0.5), (h_b, v * 0.5)],
        )

        # Flowing sheer silk sleeves draped naturally from elbow/forearm for sorceresses
        if is_female:
            _add_sheet(
                sm_robe, max(4, cloth_rows // 2), max(4, cloth_cols // 2),
                lambda u, v, px=p_ua[0], py=p_ua[1], s=sgn: (
                    px + s * (0.015 + u * 0.025 + v * 0.045),
                    py - 0.14 - v * 0.36,
                    -0.02 + (u - 0.5) * 0.14 - v * 0.06 + 0.012 * math.sin(u * math.pi * 4.0),
                ),
                lambda u, v, p, u_b=ua, f_b=fa: [(u_b, 1.0 - v), (f_b, v)],
                thickness=0.008,
            )

        _add_hand_with_fingers(sm_skin if character_id == "blue_sorceress" else sm_leather, p_hd, sgn, hand_s, max(6, radial_segs // 2), bones, side)

    # ── 5. Legs & Detailed Footwear (Armored/Heeled Boots) ──
    for side, sgn in (("l", 1.0), ("r", -1.0)):
        th = _bidx(bones, f"thigh_{side}")
        ca = _bidx(bones, f"calf_{side}")
        ft = _bidx(bones, f"foot_{side}")
        pt = bones[th].rest_world
        pc = bones[ca].rest_world
        pf = bones[ft].rest_world
        thigh_r = 0.078 if is_female else (0.095 if character_id == "crimson_warrior" else 0.105)
        leg_mesh = sm_skin if is_female else sm_inner
        _loft_tube(
            leg_mesh,
            [
                ((pt[0], pt[1], pt[2]), thigh_r, thigh_r * 1.02),
                ((pc[0], (pt[1] + pc[1]) * 0.5, 0.0), thigh_r * 0.86, thigh_r * 0.88),
                ((pc[0], pc[1], pc[2]), thigh_r * 0.68, thigh_r * 0.70),
            ],
            max(8, radial_segs - 2),
            lambda v, a, p, t_b=th, c_b=ca: [(t_b, 1.0 - v * 0.4), (c_b, v * 0.4)],
        )
        # Detailed tall fantasy boot / greave
        boot_top = (pc[1] + 0.10) if character_id == "shadow_sorceress" else (pc[1] + 0.02)
        _loft_tube(
            sm_boots,
            [
                ((pc[0], boot_top, pc[2]), thigh_r * 0.74, thigh_r * 0.76),
                ((pc[0], (boot_top + pf[1]) * 0.5, 0.0), thigh_r * 0.64, thigh_r * 0.66),
                ((pf[0], pf[1], pf[2]), thigh_r * 0.52, thigh_r * 0.56),
            ],
            max(8, radial_segs - 2),
            lambda v, a, p, c_b=ca, f_b=ft: [(c_b, 1.0 - v * 0.45), (f_b, v * 0.45)],
        )
        # Foot box grounded cleanly at y = 0.0
        _add_prism(sm_boots, (pf[0], 0.042, 0.055), thigh_r * 0.96, 0.084, 0.22, ft, 0.88)
        if is_female:
            # High-heel accent on sorceress boots
            _add_prism(sm_metal, (pf[0], 0.032, -0.042), 0.022, 0.064, 0.026, ft, 0.75)
        else:
            # Metallic knee guard plate
            _add_octa_gem(sm_metal, (pc[0], pc[1] + 0.015, thigh_r * 0.78), 0.035, 0.048, ca)

    # ── 6. Layered Hair (Curved Scalp Cap Behind Forehead + Full Face Visibility) ──
    # Scalp cap seated slightly back & high so eyes, nose, and lips are NEVER occluded
    _add_sphere(
        sm_hair,
        (head_center[0], head_center[1] + hry * 0.24, head_center[2] - hrz * 0.30),
        hrx * 1.08, hry * 0.96, hrz * 0.94,
        max(8, head_stacks // 2), max(10, head_slices // 2),
        head,
    )
    # Soft side-framing hair volume around temples (keeping face open)
    for sgn in (1.0, -1.0):
        _add_sphere(
            sm_hair,
            (head_center[0] + sgn * hrx * 0.92, head_center[1] + hry * 0.18, head_center[2] - hrz * 0.14),
            hrx * 0.36, hry * 0.56, hrz * 0.58,
            max(6, head_stacks // 3), max(8, head_slices // 3),
            head,
        )
    if character_id in ("blue_sorceress", "shadow_sorceress", "shadow_king"):
        # Long flowing wavy locks draping down back & shoulders
        hair_len = 0.62 if is_female else 0.36
        for s in range(hair_strands):
            frac = (s / max(1, hair_strands - 1)) - 0.5
            ang_x = frac * 1.55
            _add_sheet(
                sm_hair, max(5, cloth_rows // 2), 2,
                lambda u, v, ax=ang_x, hl=hair_len, hc=head_center, hx_r=hrx, hz_r=hrz: (
                    hc[0] + math.sin(ax) * (hx_r * 1.05 + v * 0.08) + (u - 0.5) * 0.055 + 0.018 * math.sin(v * math.pi * 3.0 + ax),
                    hc[1] + 0.02 - v * hl,
                    hc[2] - math.cos(ax) * hz_r * 0.88 - v * 0.12 - 0.025 * math.sin(v * math.pi * 2.0),
                ),
                lambda u, v, p: [(head, max(0.0, 1.0 - v * 2.0)), (hair_back, min(1.0, v * 2.0))],
                thickness=0.016,
            )
    else:  # Crimson Warrior tousled mid-length textured crown (curved spheres hugging skull)
        for s in range(hair_strands):
            frac = (s / max(1, hair_strands - 1)) - 0.5
            ang = frac * 1.9
            _add_sphere(
                sm_hair,
                (
                    head_center[0] + math.sin(ang) * hrx * 0.88,
                    head_center[1] + hry * 0.82 - abs(frac) * 0.06,
                    head_center[2] - hrz * 0.24 - math.cos(ang) * 0.03,
                ),
                0.046, 0.048, 0.056,
                max(5, head_stacks // 3), max(6, head_slices // 3),
                head,
            )

    # ── 7. Crowns, Tiaras & Hair Ornaments ──
    if character_id == "blue_sorceress":
        # Sapphire leaf wreath tiara
        for i in range(9):
            ang = -math.pi * 0.72 + (i / 8.0) * math.pi * 1.44
            _add_octa_gem(
                sm_gem if i % 2 == 0 else sm_metal,
                (math.sin(ang) * hrx * 1.14, head_center[1] + hry * 0.66 + 0.02 * (i % 2), head_center[2] + math.cos(ang) * hrz * 1.02),
                0.014, 0.026 if i % 2 == 0 else 0.020, head,
            )
        # Dangling sapphire earrings
        for sgn in (1.0, -1.0):
            _add_octa_gem(sm_gem, (sgn * hrx * 1.12, head_center[1] - hry * 0.35, head_center[2]), 0.010, 0.028, head)
    elif character_id == "shadow_sorceress":
        # Asymmetric violet crystal hairpiece + earrings
        _add_octa_gem(sm_gem, (hrx * 1.08, head_center[1] + hry * 0.55, head_center[2] + 0.02), 0.024, 0.036, head)
        for sgn in (1.0, -1.0):
            _add_octa_gem(sm_gem, (sgn * hrx * 1.12, head_center[1] - hry * 0.36, head_center[2]), 0.011, 0.030, head)
    elif character_id == "shadow_king":
        # Ornate jagged antique-gold royal crown with central amethyst
        _loft_tube(
            sm_metal,
            [
                ((0.0, head_center[1] + hry * 0.62, head_center[2]), hrx * 1.10, hrz * 1.12),
                ((0.0, head_center[1] + hry * 0.85, head_center[2]), hrx * 1.18, hrz * 1.20),
            ],
            radial_segs,
            lambda v, a, p: [(head, 1.0)],
        )
        for i in range(8):
            ang = (i / 8.0) * math.pi * 2.0
            sp_h = 0.095 if i == 0 else (0.072 if i % 2 == 0 else 0.052)
            _add_prism(
                sm_metal,
                (math.sin(ang) * hrx * 1.16, head_center[1] + hry * 0.85 + sp_h * 0.5, head_center[2] + math.cos(ang) * hrz * 1.16),
                0.028, sp_h, 0.020, head, 0.16,
            )
        _add_octa_gem(sm_gem, (0.0, head_center[1] + hry * 0.78, head_center[2] + hrz * 1.24), 0.022, 0.032, head)

    # ── 8. Layered Cloaks & Flowing Royal Skirts (with Thickness & Folds) ──
    cloak_drop = h * (0.68 if character_id == "shadow_king" else (0.66 if is_female else 0.62))
    cloak_w_top = sh * (1.28 if character_id == "shadow_king" else 1.05)
    cloak_w_bot = sh * (2.65 if is_female else (2.45 if character_id == "shadow_king" else 2.25))
    cloak_start_y = py_ch + 0.08
    _add_sheet(
        sm_robe, cloth_rows, cloth_cols,
        lambda u, v, cw0=cloak_w_top, cw1=cloak_w_bot, cd=cloak_drop, sy=cloak_start_y: (
            (u - 0.5) * (cw0 + (cw1 - cw0) * v),
            sy - v * cd - (0.06 * abs(math.sin(u * math.pi * 5.0)) if character_id == "shadow_sorceress" else 0.0) * v,
            -0.14 - v * 0.24 - 0.035 * math.sin(u * math.pi * 4.0) * (0.3 + v),
        ),
        lambda u, v, p: [(chest, max(0.0, 1.0 - v * 2.2)), (cloak1, max(0.0, 1.0 - abs(v - 0.45) * 2.2)), (cloak2, max(0.0, (v - 0.5) * 2.0))],
        thickness=0.016,
    )

    # Layered translucent front/side gown panels for Blue & Shadow Sorceresses
    if is_female:
        for sgn in (1.0, -1.0):
            _add_sheet(
                sm_robe, max(6, cloth_rows - 2), max(4, cloth_cols // 2),
                lambda u, v, s=sgn: (
                    s * (0.08 + u * 0.16 + v * 0.14),
                    py_pelvis + 0.06 - v * 0.78,
                    0.09 - u * 0.16 + v * 0.05 + 0.018 * math.sin(u * math.pi * 3.0),
                ),
                lambda u, v, p: [(pelvis, max(0.0, 1.0 - v * 1.6)), (cloak2, min(1.0, v * 1.2))],
                thickness=0.010,
            )

    # ── 9. Signature Weapons & Magical Props ──
    wp = bones[weapon_r].rest_world
    if character_id == "blue_sorceress":
        # Floating glowing sapphire arcane sphere above left palm
        pl = bones[_bidx(bones, "hand_l")].rest_world
        _add_sphere(sm_gem, (pl[0] + 0.09, pl[1] + 0.14, 0.16), 0.075, 0.075, 0.075, 8, 10, _bidx(bones, "hand_l"))
    elif character_id == "shadow_sorceress":
        # Ornate shadow dagger + violet void orb
        _add_prism(sm_weapon, (wp[0], wp[1] - 0.12, wp[2] + 0.18), 0.028, 0.36, 0.012, weapon_r, 0.12)
        _add_prism(sm_metal, (wp[0], wp[1] + 0.04, wp[2] + 0.10), 0.10, 0.025, 0.028, weapon_r)
        pl = bones[_bidx(bones, "hand_l")].rest_world
        _add_sphere(sm_gem, (pl[0] + 0.08, pl[1] + 0.12, 0.15), 0.068, 0.068, 0.068, 8, 10, _bidx(bones, "hand_l"))
    elif character_id == "crimson_warrior":
        # Engraved broadsword with crimson-gemmed crossguard
        _add_prism(sm_weapon, (wp[0], wp[1] + 0.38, wp[2] + 0.05), 0.052, 0.88, 0.016, weapon_r, 0.18)
        _add_prism(sm_metal, (wp[0], wp[1] - 0.06, wp[2] + 0.05), 0.22, 0.036, 0.042, weapon_r)
        _add_prism(sm_leather, (wp[0], wp[1] - 0.18, wp[2] + 0.05), 0.032, 0.22, 0.032, weapon_r)
        _add_octa_gem(sm_gem, (wp[0], wp[1] - 0.06, wp[2] + 0.08), 0.022, 0.022, weapon_r)
    else:  # shadow_king
        # Royal sovereign scepter staff + purple crystal finial
        _add_prism(sm_metal, (wp[0], wp[1] + 0.34, wp[2] + 0.04), 0.032, 1.56, 0.032, weapon_r, 0.85)
        _add_octa_gem(sm_gem, (wp[0], wp[1] + 1.18, wp[2] + 0.04), 0.068, 0.115, weapon_r)

    submeshes = [sm for sm in (sm_skin, sm_eyes, sm_hair, sm_inner, sm_robe, sm_armor, sm_metal, sm_leather, sm_boots, sm_gem, sm_weapon, sm_fur) if sm is not None and sm.vertex_count() > 0]
    stats = {
        "lod": lod,
        "submesh_count": len(submeshes),
        "vertices": sum(sm.vertex_count() for sm in submeshes),
        "triangles": sum(sm.tri_count() for sm in submeshes),
        "morph_target_count": len(sm_skin.morph_targets),
        "height_meters": h,
    }
    return submeshes, stats
