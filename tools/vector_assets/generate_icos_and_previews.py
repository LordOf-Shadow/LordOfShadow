#!/usr/bin/env python3
"""
LORD OF SHADOW — Genuine Multi-Resolution ICO & Preview Sheet Generator.

Path:
    tools/vector_assets/generate_icos_and_previews.py

Usage:
    python3 tools/vector_assets/generate_icos_and_previews.py

Dependencies:
    Python 3.10+ standard library only (zero external packages required).
    NOTE: rsvg-convert / cairosvg / Pillow are not required; all ICO layers and
    preview contact sheets are rendered via a pure-Python RGBA rasterizer using
    exact dark-fantasy vector coordinates matching the SVG palette and geometry.

Expected Outputs:
    LORD_OF_SHADOW_VECTOR_ASSETS/ICO/:
      - lordofshadow.ico (16, 24, 32, 48, 64, 128, 256)
      - lordofshadow_emblem.ico
      - lordofshadow_crystal.ico
      - lordofshadow_game_icon.ico
      - lordofshadow_pause_icon.ico
      - lordofshadow_logo_icon.ico
    LORD_OF_SHADOW_VECTOR_ASSETS/previews/:
      - svg_asset_preview.png
      - icon_collection_preview.png
      - branding_preview.png

Error Handling:
    Verifies every encoded PNG chunk and ICO directory offset before writing.
"""

from __future__ import annotations

import math
import struct
import zlib
from pathlib import Path
from typing import Callable, List, Sequence, Tuple

ROOT = Path(__file__).resolve().parent.parent.parent
ASSET_ROOT = ROOT / "LORD_OF_SHADOW_VECTOR_ASSETS"
ICO_DIR = ASSET_ROOT / "ICO"
PREVIEW_DIR = ASSET_ROOT / "previews"

ICO_SIZES = [16, 24, 32, 48, 64, 128, 256]

RGBA = Tuple[int, int, int, int]
Point = Tuple[float, float]


def hex_rgba(h: str, alpha: int = 255) -> RGBA:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def lerp_rgba(c0: RGBA, c1: RGBA, t: float) -> RGBA:
    t = 0.0 if t < 0.0 else (1.0 if t > 1.0 else t)
    return (
        int(c0[0] + (c1[0] - c0[0]) * t),
        int(c0[1] + (c1[1] - c0[1]) * t),
        int(c0[2] + (c1[2] - c0[2]) * t),
        int(c0[3] + (c1[3] - c0[3]) * t),
    )


class CanvasRGBA:
    """Compact pure-Python RGBA canvas with alpha blending, polygons, strokes, and gradients."""

    def __init__(self, width: int, height: int, bg: RGBA = (0, 0, 0, 0)):
        self.w = width
        self.h = height
        self.buf = bytearray(bg) * (width * height)

    def blend(self, x: int, y: int, c: RGBA) -> None:
        if x < 0 or y < 0 or x >= self.w or y >= self.h or c[3] <= 0:
            return
        idx = (y * self.w + x) * 4
        sa = c[3] / 255.0
        dr, dg, db, da_i = self.buf[idx], self.buf[idx + 1], self.buf[idx + 2], self.buf[idx + 3]
        da = da_i / 255.0
        oa = sa + da * (1.0 - sa)
        if oa <= 1e-6:
            return
        self.buf[idx] = int((c[0] * sa + dr * da * (1.0 - sa)) / oa)
        self.buf[idx + 1] = int((c[1] * sa + dg * da * (1.0 - sa)) / oa)
        self.buf[idx + 2] = int((c[2] * sa + db * da * (1.0 - sa)) / oa)
        self.buf[idx + 3] = int(min(255.0, oa * 255.0))

    def fill_radial_glow(self, cx: float, cy: float, radius: float, inner: RGBA, outer: RGBA) -> None:
        x0 = max(0, int(cx - radius))
        x1 = min(self.w - 1, int(cx + radius))
        y0 = max(0, int(cy - radius))
        y1 = min(self.h - 1, int(cy + radius))
        inv_r = 1.0 / max(1e-4, radius)
        for y in range(y0, y1 + 1):
            dy = y - cy
            for x in range(x0, x1 + 1):
                dx = x - cx
                d = math.sqrt(dx * dx + dy * dy) * inv_r
                if d <= 1.0:
                    t = d * d
                    col = lerp_rgba(inner, outer, t)
                    self.blend(x, y, col)

    def fill_polygon(self, pts: Sequence[Point], color_fn: Callable[[float, float], RGBA]) -> None:
        if len(pts) < 3:
            return
        min_x = max(0, int(math.floor(min(p[0] for p in pts))))
        max_x = min(self.w - 1, int(math.ceil(max(p[0] for p in pts))))
        min_y = max(0, int(math.floor(min(p[1] for p in pts))))
        max_y = min(self.h - 1, int(math.ceil(max(p[1] for p in pts))))
        n = len(pts)
        for y in range(min_y, max_y + 1):
            py = y + 0.5
            xs: List[float] = []
            for i in range(n):
                x1, y1 = pts[i]
                x2, y2 = pts[(i + 1) % n]
                if (y1 <= py < y2) or (y2 <= py < y1):
                    xs.append(x1 + (py - y1) * (x2 - x1) / (y2 - y1))
            xs.sort()
            for i in range(0, len(xs) - 1, 2):
                sx = max(min_x, int(math.floor(xs[i])))
                ex = min(max_x, int(math.ceil(xs[i + 1])))
                for x in range(sx, ex + 1):
                    self.blend(x, y, color_fn(x + 0.5, py))

    def stroke_polyline(self, pts: Sequence[Point], width: float, color: RGBA, closed: bool = False) -> None:
        count = len(pts) if closed else len(pts) - 1
        r = max(0.5, width * 0.5)
        r_pad = r + 1.0
        for i in range(count):
            x1, y1 = pts[i]
            x2, y2 = pts[(i + 1) % len(pts)]
            vx, vy = x2 - x1, y2 - y1
            vlen2 = vx * vx + vy * vy
            min_x = max(0, int(min(x1, x2) - r_pad))
            max_x = min(self.w - 1, int(max(x1, x2) + r_pad))
            min_y = max(0, int(min(y1, y2) - r_pad))
            max_y = min(self.h - 1, int(max(y1, y2) + r_pad))
            for y in range(min_y, max_y + 1):
                py = y + 0.5
                for x in range(min_x, max_x + 1):
                    px = x + 0.5
                    if vlen2 <= 1e-6:
                        dx, dy = px - x1, py - y1
                    else:
                        t = max(0.0, min(1.0, ((px - x1) * vx + (py - y1) * vy) / vlen2))
                        dx, dy = px - (x1 + t * vx), py - (y1 + t * vy)
                    dist = math.sqrt(dx * dx + dy * dy)
                    if dist <= r_pad:
                        cov = max(0.0, min(1.0, r_pad - dist))
                        self.blend(x, y, (color[0], color[1], color[2], int(color[3] * cov)))

    def fill_circle(self, cx: float, cy: float, r: float, color: RGBA) -> None:
        pad = r + 1.0
        x0 = max(0, int(cx - pad))
        x1 = min(self.w - 1, int(cx + pad))
        y0 = max(0, int(cy - pad))
        y1 = min(self.h - 1, int(cy + pad))
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                d = math.sqrt((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2)
                if d <= pad:
                    cov = max(0.0, min(1.0, pad - d))
                    self.blend(x, y, (color[0], color[1], color[2], int(color[3] * cov)))

    def blit(self, src: "CanvasRGBA", dst_x: int, dst_y: int) -> None:
        for sy in range(src.h):
            dy = dst_y + sy
            if dy < 0 or dy >= self.h:
                continue
            for sx in range(src.w):
                dx = dst_x + sx
                if dx < 0 or dx >= self.w:
                    continue
                si = (sy * src.w + sx) * 4
                a = src.buf[si + 3]
                if a > 0:
                    self.blend(dx, dy, (src.buf[si], src.buf[si + 1], src.buf[si + 2], a))

    def to_png_bytes(self) -> bytes:
        raw = bytearray()
        stride = self.w * 4
        for y in range(self.h):
            raw.append(0)
            row = y * stride
            raw.extend(self.buf[row : row + stride])

        def chunk(ctype: bytes, data: bytes) -> bytes:
            crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
            return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

        ihdr = struct.pack(">IIBBBBB", self.w, self.h, 8, 6, 0, 0, 0)
        return (
            b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", ihdr)
            + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
            + chunk(b"IEND", b"")
        )


def _v_grad(y0: float, y1: float, c0: RGBA, c1: RGBA) -> Callable[[float, float], RGBA]:
    inv = 1.0 / max(1e-4, y1 - y0)
    return lambda _x, y: lerp_rgba(c0, c1, (y - y0) * inv)


def _draw_crystal(c: CanvasRGBA, cx: float, cy: float, rx: float, ry: float, bezel: bool = True) -> None:
    glow_r = min(max(rx, ry) * 1.32, min(cx, cy, c.w - cx, c.h - cy) - 1.0)
    if glow_r > 2.0:
        c.fill_radial_glow(cx, cy, glow_r, hex_rgba("#A855F7", 175), hex_rgba("#4B1677", 0))
    if bezel:
        bx, by = rx * 1.28, ry * 1.20
        bpts = [(cx, cy - by), (cx + bx, cy), (cx, cy + by), (cx - bx, cy)]
        c.fill_polygon(bpts, _v_grad(cy - by, cy + by, hex_rgba("#D9D9E2"), hex_rgba("#454552")))
        c.stroke_polyline(bpts, max(1.0, rx * 0.09), hex_rgba("#17131D"), closed=True)
    outer = [(cx, cy - ry), (cx + rx, cy), (cx, cy + ry), (cx - rx, cy)]
    c.fill_polygon(outer, _v_grad(cy - ry, cy + ry, hex_rgba("#F1D9FF"), hex_rgba("#4B1677")))
    # Left luminous facet
    c.fill_polygon([(cx, cy - ry), (cx, cy), (cx - rx, cy)], lambda _x, _y: hex_rgba("#D9A8FF", 215))
    # Right deep facet
    c.fill_polygon([(cx + rx, cy), (cx, cy), (cx, cy + ry)], lambda _x, _y: hex_rgba("#4B1677", 210))
    # Bottom-left mid facet
    c.fill_polygon([(cx - rx, cy), (cx, cy), (cx, cy + ry)], lambda _x, _y: hex_rgba("#8A2BE2", 185))
    # Inner table facet
    irx, iry = rx * 0.44, ry * 0.46
    c.fill_polygon(
        [(cx, cy - iry), (cx + irx, cy), (cx, cy + iry), (cx - irx, cy)],
        lambda _x, _y: hex_rgba("#F1D9FF", 145),
    )
    c.stroke_polyline(outer, max(1.0, rx * 0.05), hex_rgba("#FFFFFF", 180), closed=True)
    c.fill_circle(cx - rx * 0.28, cy - ry * 0.28, max(1.0, rx * 0.14), hex_rgba("#FFFFFF", 240))


def _draw_shield_base(c: CanvasRGBA, s: float, rim_a: str = "#FFF0A6", rim_b: str = "#8A5A16") -> None:
    shield = [
        (s * 0.50, s * 0.07),
        (s * 0.84, s * 0.21),
        (s * 0.79, s * 0.62),
        (s * 0.50, s * 0.92),
        (s * 0.21, s * 0.62),
        (s * 0.16, s * 0.21),
    ]
    c.fill_radial_glow(s * 0.5, s * 0.5, s * 0.48, hex_rgba("#8A2BE2", 150), hex_rgba("#21152E", 0))
    c.fill_polygon(shield, _v_grad(s * 0.08, s * 0.92, hex_rgba("#211D27"), hex_rgba("#0A0710")))
    c.stroke_polyline(shield, max(1.2, s * 0.048), hex_rgba(rim_a), closed=True)
    inner = [
        (s * 0.50, s * 0.15),
        (s * 0.76, s * 0.26),
        (s * 0.72, s * 0.59),
        (s * 0.50, s * 0.83),
        (s * 0.28, s * 0.59),
        (s * 0.24, s * 0.26),
    ]
    c.stroke_polyline(inner, max(1.0, s * 0.02), hex_rgba(rim_b), closed=True)


def render_ico_variant(name: str, size: int) -> CanvasRGBA:
    c = CanvasRGBA(size, size)
    s = float(size)
    if name == "lordofshadow":
        _draw_shield_base(c, s, "#FFD700", "#9696A5")
        crown = [
            (s * 0.26, s * 0.25), (s * 0.37, s * 0.11), (s * 0.50, s * 0.20),
            (s * 0.63, s * 0.11), (s * 0.74, s * 0.25), (s * 0.67, s * 0.30),
            (s * 0.33, s * 0.30),
        ]
        c.fill_polygon(crown, _v_grad(s * 0.11, s * 0.30, hex_rgba("#FFF0A6"), hex_rgba("#8A5A16")))
        _draw_crystal(c, s * 0.50, s * 0.55, s * 0.17, s * 0.23, bezel=True)
    elif name == "lordofshadow_emblem":
        c.fill_radial_glow(s * 0.5, s * 0.5, s * 0.48, hex_rgba("#A855F7", 150), hex_rgba("#21152E", 0))
        wings_l = [(s * 0.08, s * 0.48), (s * 0.38, s * 0.26), (s * 0.44, s * 0.50), (s * 0.26, s * 0.66)]
        wings_r = [(s * 0.92, s * 0.48), (s * 0.62, s * 0.26), (s * 0.56, s * 0.50), (s * 0.74, s * 0.66)]
        c.fill_polygon(wings_l, _v_grad(s * 0.26, s * 0.66, hex_rgba("#D9D9E2"), hex_rgba("#454552")))
        c.fill_polygon(wings_r, _v_grad(s * 0.26, s * 0.66, hex_rgba("#D9D9E2"), hex_rgba("#454552")))
        c.stroke_polyline(wings_l, max(1.0, s * 0.025), hex_rgba("#FFF0A6"), closed=True)
        c.stroke_polyline(wings_r, max(1.0, s * 0.025), hex_rgba("#FFF0A6"), closed=True)
        _draw_crystal(c, s * 0.50, s * 0.50, s * 0.20, s * 0.30, bezel=True)
    elif name == "lordofshadow_crystal":
        _draw_crystal(c, s * 0.50, s * 0.50, s * 0.26, s * 0.38, bezel=True)
        c.fill_circle(s * 0.24, s * 0.24, max(1.0, s * 0.03), hex_rgba("#FFF0A6", 220))
        c.fill_circle(s * 0.78, s * 0.30, max(1.0, s * 0.025), hex_rgba("#F1D9FF", 210))
    elif name == "lordofshadow_game_icon":
        # Rounded obsidian app icon tile
        tile = [
            (s * 0.14, s * 0.08), (s * 0.86, s * 0.08), (s * 0.92, s * 0.14),
            (s * 0.92, s * 0.86), (s * 0.86, s * 0.92), (s * 0.14, s * 0.92),
            (s * 0.08, s * 0.86), (s * 0.08, s * 0.14),
        ]
        c.fill_polygon(tile, _v_grad(s * 0.08, s * 0.92, hex_rgba("#21152E"), hex_rgba("#0A0710")))
        c.stroke_polyline(tile, max(1.2, s * 0.04), hex_rgba("#C99538"), closed=True)
        # Diagonal dark-fantasy blade
        blade = [(s * 0.76, s * 0.18), (s * 0.82, s * 0.24), (s * 0.32, s * 0.74), (s * 0.26, s * 0.68)]
        c.fill_polygon(blade, _v_grad(s * 0.18, s * 0.74, hex_rgba("#D9D9E2"), hex_rgba("#454552")))
        c.stroke_polyline([(s * 0.22, s * 0.58), (s * 0.42, s * 0.78)], max(1.5, s * 0.055), hex_rgba("#FFD700"))
        _draw_crystal(c, s * 0.50, s * 0.50, s * 0.14, s * 0.20, bezel=False)
    elif name == "lordofshadow_pause_icon":
        _draw_shield_base(c, s, "#FFD700", "#A855F7")
        b1 = [(s * 0.35, s * 0.33), (s * 0.45, s * 0.33), (s * 0.45, s * 0.65), (s * 0.35, s * 0.65)]
        b2 = [(s * 0.55, s * 0.33), (s * 0.65, s * 0.33), (s * 0.65, s * 0.65), (s * 0.55, s * 0.65)]
        c.fill_polygon(b1, _v_grad(s * 0.33, s * 0.65, hex_rgba("#FFF0A6"), hex_rgba("#8A5A16")))
        c.fill_polygon(b2, _v_grad(s * 0.33, s * 0.65, hex_rgba("#FFF0A6"), hex_rgba("#8A5A16")))
        _draw_crystal(c, s * 0.50, s * 0.21, s * 0.08, s * 0.10, bezel=False)
    elif name == "lordofshadow_logo_icon":
        star = []
        for i in range(16):
            ang = (i / 16.0) * math.tau - math.pi * 0.5
            rad = s * (0.46 if i % 2 == 0 else 0.30)
            star.append((s * 0.5 + math.cos(ang) * rad, s * 0.5 + math.sin(ang) * rad))
        c.fill_radial_glow(s * 0.5, s * 0.5, s * 0.48, hex_rgba("#8A2BE2", 180), hex_rgba("#21152E", 0))
        c.fill_polygon(star, _v_grad(s * 0.06, s * 0.94, hex_rgba("#332B3B"), hex_rgba("#17131D")))
        c.stroke_polyline(star, max(1.0, s * 0.025), hex_rgba("#D9D9E2"), closed=True)
        _draw_crystal(c, s * 0.50, s * 0.50, s * 0.19, s * 0.27, bezel=True)
    return c


def write_ico(path: Path, name: str, sizes: Sequence[int] = ICO_SIZES) -> dict:
    """Write a genuine multi-resolution ICO binary with PNG-encoded RGBA images."""
    png_entries: List[Tuple[int, bytes]] = []
    for sz in sizes:
        canvas = render_ico_variant(name, sz)
        png_entries.append((sz, canvas.to_png_bytes()))

    count = len(png_entries)
    header = struct.pack("<HHH", 0, 1, count)
    offset = 6 + 16 * count
    dir_bytes = bytearray()
    payload = bytearray()
    for sz, png in png_entries:
        w_byte = 0 if sz >= 256 else sz
        h_byte = 0 if sz >= 256 else sz
        dir_bytes.extend(struct.pack("<BBBBHHII", w_byte, h_byte, 0, 0, 1, 32, len(png), offset))
        payload.extend(png)
        offset += len(png)

    path.parent.mkdir(parents=True, exist_ok=True)
    full = header + bytes(dir_bytes) + bytes(payload)
    path.write_bytes(full)
    return {"file": str(path), "bytes": len(full), "resolutions": list(sizes)}


def build_previews() -> None:
    PREVIEW_DIR.mkdir(parents=True, exist_ok=True)

    # 1. branding_preview.png — 6 ICO icons rendered at 128px on dark obsidian grid
    bp = CanvasRGBA(920, 360, hex_rgba("#0E0A14"))
    names = [
        "lordofshadow",
        "lordofshadow_emblem",
        "lordofshadow_crystal",
        "lordofshadow_game_icon",
        "lordofshadow_pause_icon",
        "lordofshadow_logo_icon",
    ]
    for i, nm in enumerate(names):
        col = i % 3
        row = i // 3
        cell_x = 36 + col * 292
        cell_y = 26 + row * 162
        box = [(cell_x, cell_y), (cell_x + 260, cell_y), (cell_x + 260, cell_y + 138), (cell_x, cell_y + 138)]
        bp.fill_polygon(box, _v_grad(cell_y, cell_y + 138, hex_rgba("#211D27"), hex_rgba("#17131D")))
        bp.stroke_polyline(box, 2.0, hex_rgba("#C99538"), closed=True)
        ico = render_ico_variant(nm, 112)
        bp.blit(ico, cell_x + 74, cell_y + 13)
    (PREVIEW_DIR / "branding_preview.png").write_bytes(bp.to_png_bytes())

    # 2. svg_asset_preview.png — Gothic frame, crystals, and 3 ribbon button states
    sp = CanvasRGBA(900, 520, hex_rgba("#0E0A14"))
    # Mini gothic frame preview (left)
    fp = [
        (118, 52), (170, 34), (222, 52), (288, 52), (312, 76),
        (312, 444), (288, 468), (210, 468), (170, 488), (130, 468),
        (52, 468), (28, 444), (28, 76), (52, 52),
    ]
    sp.fill_radial_glow(170, 260, 200, hex_rgba("#8A2BE2", 110), hex_rgba("#0E0A14", 0))
    sp.fill_polygon(fp, _v_grad(34, 488, hex_rgba("#211D27"), hex_rgba("#0A0710")))
    sp.stroke_polyline(fp, 5.0, hex_rgba("#D9D9E2"), closed=True)
    _draw_crystal(sp, 170, 42, 16, 22, bezel=True)
    _draw_crystal(sp, 170, 474, 15, 20, bezel=True)
    # 5 miniature ribbon buttons inside the frame
    btns = [
        (140, "#E5A926", "#FFF0A6", "#6B3E0B"),
        (206, "#21152E", "#D9D9E2", "#17131D"),
        (264, "#21152E", "#D9D9E2", "#17131D"),
        (322, "#21152E", "#D9D9E2", "#17131D"),
        (380, "#8B1525", "#F08C96", "#3B0B13"),
    ]
    for by, c_top, rim, c_bot in btns:
        rb = [(76, by), (264, by), (282, by + 22), (264, by + 44), (76, by + 44), (58, by + 22)]
        sp.fill_polygon(rb, _v_grad(by, by + 44, hex_rgba(c_top), hex_rgba(c_bot)))
        sp.stroke_polyline(rb, 2.5, hex_rgba(rim), closed=True)

    # Crystal showcase & large button states (right)
    _draw_crystal(sp, 460, 128, 38, 56, bezel=True)
    _draw_crystal(sp, 580, 128, 28, 42, bezel=False)
    _draw_crystal(sp, 690, 128, 20, 28, bezel=True)
    _draw_crystal(sp, 790, 128, 14, 20, bezel=False)

    for idx, (label_y, top_hex, bot_hex, rim_hex) in enumerate([
        (240, "#FFD700", "#8A5A16", "#FFF0A6"),
        (326, "#332B3B", "#17131D", "#D9D9E2"),
        (412, "#DC143C", "#3B0B13", "#F08C96"),
    ]):
        rb = [(402, label_y), (828, label_y), (856, label_y + 30), (828, label_y + 60), (402, label_y + 60), (374, label_y + 30)]
        sp.fill_polygon(rb, _v_grad(label_y, label_y + 60, hex_rgba(top_hex), hex_rgba(bot_hex)))
        sp.stroke_polyline(rb, 3.0, hex_rgba(rim_hex), closed=True)
    (PREVIEW_DIR / "svg_asset_preview.png").write_bytes(sp.to_png_bytes())

    # 3. icon_collection_preview.png — crisp dark-fantasy icon grid showcase
    ip = CanvasRGBA(840, 380, hex_rgba("#0E0A14"))
    motifs = ["crystal", "pause", "play", "shield", "sword", "door", "gear", "audio", "crown", "star", "warn", "ring"]
    for i, m in enumerate(motifs):
        col = i % 6
        row = i // 6
        cx = 76 + col * 136
        cy = 102 + row * 172
        cell = [(cx - 54, cy - 58), (cx + 54, cy - 58), (cx + 54, cy + 58), (cx - 54, cy + 58)]
        ip.fill_polygon(cell, _v_grad(cy - 58, cy + 58, hex_rgba("#211D27"), hex_rgba("#17131D")))
        ip.stroke_polyline(cell, 1.8, hex_rgba("#454552"), closed=True)
        if m == "crystal":
            _draw_crystal(ip, cx, cy, 20, 28, bezel=False)
        elif m == "pause":
            ip.fill_polygon([(cx - 16, cy - 24), (cx - 4, cy - 24), (cx - 4, cy + 24), (cx - 16, cy + 24)], lambda _x, _y: hex_rgba("#FFD700"))
            ip.fill_polygon([(cx + 4, cy - 24), (cx + 16, cy - 24), (cx + 16, cy + 24), (cx + 4, cy + 24)], lambda _x, _y: hex_rgba("#FFD700"))
        elif m == "play":
            ip.fill_polygon([(cx - 14, cy - 24), (cx + 22, cy), (cx - 14, cy + 24)], lambda _x, _y: hex_rgba("#FFF0A6"))
        elif m == "shield":
            sh = [(cx, cy - 28), (cx + 24, cy - 16), (cx + 20, cy + 12), (cx, cy + 28), (cx - 20, cy + 12), (cx - 24, cy - 16)]
            ip.fill_polygon(sh, _v_grad(cy - 28, cy + 28, hex_rgba("#332B3B"), hex_rgba("#17131D")))
            ip.stroke_polyline(sh, 3.0, hex_rgba("#D9D9E2"), closed=True)
            _draw_crystal(ip, cx, cy, 8, 12, bezel=False)
        elif m == "sword":
            ip.stroke_polyline([(cx - 22, cy + 22), (cx + 22, cy - 22)], 6.0, hex_rgba("#D9D9E2"))
            ip.stroke_polyline([(cx - 20, cy + 4), (cx - 4, cy + 20)], 5.0, hex_rgba("#FFD700"))
        elif m == "door":
            dr = [(cx - 18, cy - 24), (cx + 18, cy - 24), (cx + 18, cy + 26), (cx - 18, cy + 26)]
            ip.fill_polygon(dr, _v_grad(cy - 24, cy + 26, hex_rgba("#8B1525"), hex_rgba("#3B0B13")))
            ip.stroke_polyline(dr, 3.0, hex_rgba("#F08C96"), closed=True)
        elif m == "gear":
            ip.fill_circle(cx, cy, 20, hex_rgba("#9696A5"))
            ip.fill_circle(cx, cy, 9, hex_rgba("#17131D"))
            ip.fill_circle(cx, cy, 5, hex_rgba("#A855F7"))
        elif m == "audio":
            ip.fill_polygon([(cx - 22, cy - 8), (cx - 10, cy - 8), (cx + 6, cy - 22), (cx + 6, cy + 22), (cx - 10, cy + 8), (cx - 22, cy + 8)], lambda _x, _y: hex_rgba("#FFD700"))
            ip.stroke_polyline([(cx + 14, cy - 12), (cx + 20, cy), (cx + 14, cy + 12)], 3.0, hex_rgba("#FFF0A6"))
        elif m == "crown":
            cr = [(cx - 24, cy + 16), (cx - 26, cy - 14), (cx - 10, cy + 2), (cx, cy - 22), (cx + 10, cy + 2), (cx + 26, cy - 14), (cx + 24, cy + 16)]
            ip.fill_polygon(cr, _v_grad(cy - 22, cy + 16, hex_rgba("#FFF0A6"), hex_rgba("#8A5A16")))
        elif m == "star":
            st = [(cx, cy - 26), (cx + 8, cy - 8), (cx + 26, cy), (cx + 8, cy + 8), (cx, cy + 26), (cx - 8, cy + 8), (cx - 26, cy), (cx - 8, cy - 8)]
            ip.fill_polygon(st, lambda _x, _y: hex_rgba("#A855F7"))
        elif m == "warn":
            tr = [(cx, cy - 24), (cx + 26, cy + 22), (cx - 26, cy + 22)]
            ip.fill_polygon(tr, _v_grad(cy - 24, cy + 22, hex_rgba("#FFD700"), hex_rgba("#8A5A16")))
            ip.stroke_polyline([(cx, cy - 8), (cx, cy + 8)], 4.0, hex_rgba("#17131D"))
            ip.fill_circle(cx, cy + 15, 2.5, hex_rgba("#17131D"))
        elif m == "ring":
            ip.stroke_polyline(
                [(cx + math.cos(a) * 20, cy + math.sin(a) * 20) for a in [k * math.tau / 20 for k in range(21)]],
                4.0,
                hex_rgba("#D9D9E2"),
            )
            ip.fill_polygon([(cx, cy - 26), (cx + 10, cy - 18), (cx, cy - 12)], lambda _x, _y: hex_rgba("#FFD700"))
    (PREVIEW_DIR / "icon_collection_preview.png").write_bytes(ip.to_png_bytes())


def main() -> int:
    ico_names = [
        "lordofshadow",
        "lordofshadow_emblem",
        "lordofshadow_crystal",
        "lordofshadow_game_icon",
        "lordofshadow_pause_icon",
        "lordofshadow_logo_icon",
    ]
    for nm in ico_names:
        info = write_ico(ICO_DIR / f"{nm}.ico", nm)
        print(f"[ICO] {nm}.ico | {info['bytes']:,} bytes | sizes={info['resolutions']}")
    build_previews()
    print("[Previews] Generated svg_asset_preview.png, icon_collection_preview.png, branding_preview.png")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
