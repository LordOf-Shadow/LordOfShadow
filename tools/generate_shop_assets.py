#!/usr/bin/env python3
"""
LORD OF SHADOW — Real Royal Weapon Shop Asset Generator & Validator.

Generates genuine, unique, transparent, no-text:
  - Vector SVG icons (Assets/Shop/.../SVG/*.svg)
  - Transparent RGBA PNG previews (Assets/Shop/.../PNG/*.png)
  - Valid binary glTF 2.0 static PBR GLB meshes (Assets/Shop/.../GLB/*.glb)
  - Category contact-sheet previews (Assets/Shop/Previews/*.png)
  - Shop UI icons, rarity glow halos, and metallic trim textures
  - Machine-readable Assets/Shop/manifest.json + automated validation summary

Zero external dependencies: pure Python 3.10+ standard library only.
NOTE: WebP encoding is unavailable in this build container (no Pillow / cwebp).
"""

from __future__ import annotations

import json
import math
import struct
import xml.etree.ElementTree as ET
import zlib
from dataclasses import dataclass
from pathlib import Path
from typing import Callable, Dict, List, Sequence, Tuple

ROOT = Path(__file__).resolve().parent.parent
SHOP_ROOT = ROOT / "Assets" / "Shop"

RGBA = Tuple[int, int, int, int]
Vec3 = Tuple[float, float, float]
Vec2 = Tuple[float, float]


@dataclass(frozen=True)
class AssetSpec:
    asset_id: str
    folder: str       # e.g. "Weapons/Swords"
    kind: str         # sword, greatsword, dagger, axe, shield, potion, key, crystal, coin, chest, scroll, relic, ingot, cloak
    rarity: str       # COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC, ROYAL
    primary: str      # main hex color
    accent: str       # glow / highlight hex color
    handle: str       # grip / wood / trim hex color
    variant: int = 0  # silhouette variation index
    metallic: float = 0.85
    roughness: float = 0.28


RARITY_GLOW: Dict[str, str] = {
    "COMMON": "#9CA3AF",
    "UNCOMMON": "#34D399",
    "RARE": "#60A5FA",
    "EPIC": "#A855F7",
    "LEGENDARY": "#F4D58A",
    "MYTHIC": "#E879F9",
    "ROYAL": "#EF4444",
}

ALL_ASSETS: List[AssetSpec] = [
    # 8 Swords
    AssetSpec("prisoner_iron_blade", "Weapons/Swords", "sword", "COMMON", "#9EA6B2", "#6B7280", "#4A3728", 0),
    AssetSpec("blacksteel_longsword", "Weapons/Swords", "sword", "RARE", "#B5BDC9", "#60A5FA", "#3B312B", 1),
    AssetSpec("citadel_silver_edge", "Weapons/Swords", "sword", "EPIC", "#E5EAF0", "#A855F7", "#2A2438", 2),
    AssetSpec("warden_iron_cleaver", "Weapons/Swords", "greatsword", "RARE", "#8C929C", "#D97706", "#3E2C22", 3),
    AssetSpec("obsidian_greatsword", "Weapons/Swords", "greatsword", "EPIC", "#474157", "#9D6BFF", "#251E30", 4),
    AssetSpec("kael_frostbrand", "Weapons/Swords", "greatsword", "LEGENDARY", "#CBE7FF", "#38BDF8", "#1E3A5F", 5),
    AssetSpec("eclipse_throne_blade", "Weapons/Swords", "greatsword", "MYTHIC", "#E6B64B", "#E879F9", "#3B1E54", 6),
    AssetSpec("sovereign_of_shadow", "Weapons/Swords", "sword", "ROYAL", "#26143D", "#F4D58A", "#7F1D1D", 7, metallic=0.92, roughness=0.20),

    # 8 Daggers
    AssetSpec("twin_cell_daggers", "Weapons/Daggers", "dagger", "COMMON", "#AAB2BC", "#64748B", "#4A3B2C", 0),
    AssetSpec("shadow_fang", "Weapons/Daggers", "dagger", "UNCOMMON", "#7C8594", "#34D399", "#24302C", 1),
    AssetSpec("royal_assassin_fangs", "Weapons/Daggers", "dagger", "RARE", "#6B7280", "#60A5FA", "#3A1F23", 2),
    AssetSpec("night_thorn", "Weapons/Daggers", "dagger", "RARE", "#475569", "#38BDF8", "#1E293B", 3),
    AssetSpec("blood_needle", "Weapons/Daggers", "dagger", "EPIC", "#991B1B", "#F43F5E", "#2B1419", 4),
    AssetSpec("eclipse_shiv", "Weapons/Daggers", "dagger", "EPIC", "#4C1D95", "#C084FC", "#1E142D", 5),
    AssetSpec("seraphina_phantom_twin", "Weapons/Daggers", "dagger", "LEGENDARY", "#D8B4FE", "#F4D58A", "#4C1D95", 6),
    AssetSpec("sovereign_viper", "Weapons/Daggers", "dagger", "ROYAL", "#3B0764", "#EF4444", "#B45309", 7, metallic=0.90, roughness=0.22),

    # 6 Axes
    AssetSpec("axe_iron_hatchet", "Weapons/Axes", "axe", "COMMON", "#94A3B8", "#64748B", "#5C3D2E", 0),
    AssetSpec("axe_blood_cleaver", "Weapons/Axes", "axe", "UNCOMMON", "#9CA3AF", "#10B981", "#4A2525", 1),
    AssetSpec("axe_frost_reaver", "Weapons/Axes", "axe", "RARE", "#CBD5E1", "#3B82F6", "#2B3A4A", 2),
    AssetSpec("axe_shadow_executioner", "Weapons/Axes", "axe", "EPIC", "#4C1D95", "#A855F7", "#23192F", 3),
    AssetSpec("axe_dragonbone", "Weapons/Axes", "axe", "LEGENDARY", "#D6C6B4", "#F59E0B", "#451A03", 4, metallic=0.45, roughness=0.48),
    AssetSpec("axe_royal_sovereign", "Weapons/Axes", "axe", "ROYAL", "#B91C1C", "#F4D58A", "#581C87", 5, metallic=0.92, roughness=0.20),

    # 8 Shields
    AssetSpec("wood_buckler", "Equipment/Shields", "shield", "COMMON", "#78350F", "#9CA3AF", "#451A03", 0, metallic=0.25, roughness=0.72),
    AssetSpec("shield_iron_guard", "Equipment/Shields", "shield", "UNCOMMON", "#64748B", "#34D399", "#334155", 1),
    AssetSpec("shield_knight_tower", "Equipment/Shields", "shield", "RARE", "#94A3B8", "#60A5FA", "#475569", 2),
    AssetSpec("shield_lion_king", "Equipment/Shields", "shield", "RARE", "#D97706", "#60A5FA", "#1E3A8A", 3),
    AssetSpec("shield_amethyst_ward", "Equipment/Shields", "shield", "EPIC", "#581C87", "#A855F7", "#3B0764", 4),
    AssetSpec("shield_eclipse_aegis", "Equipment/Shields", "shield", "LEGENDARY", "#1E1B4B", "#F4D58A", "#312E81", 5),
    AssetSpec("shield_shadow_mirror", "Equipment/Shields", "shield", "MYTHIC", "#3B0764", "#E879F9", "#1E1033", 6, metallic=0.95, roughness=0.14),
    AssetSpec("shield_blood_crown", "Equipment/Shields", "shield", "ROYAL", "#991B1B", "#F4D58A", "#450A0A", 7, metallic=0.92, roughness=0.20),

    # 22 Additional Shop Items
    AssetSpec("health_potion", "Items", "potion", "COMMON", "#DC2626", "#FCA5A5", "#8B5E3C", 0, metallic=0.15, roughness=0.22),
    AssetSpec("grand_health_elixir", "Items", "potion", "RARE", "#B91C1C", "#F4D58A", "#6D4C41", 1, metallic=0.25, roughness=0.18),
    AssetSpec("energy_potion", "Items", "potion", "RARE", "#2563EB", "#93C5FD", "#6B7280", 2, metallic=0.20, roughness=0.20),
    AssetSpec("shadow_resistance_flask", "Items", "potion", "EPIC", "#7E22CE", "#E879F9", "#4B5563", 3, metallic=0.25, roughness=0.18),
    AssetSpec("prison_key", "Items", "key", "RARE", "#94A3B8", "#60A5FA", "#475569", 0),
    AssetSpec("royal_gate_key", "Items", "key", "LEGENDARY", "#D97706", "#F4D58A", "#92400E", 1),
    AssetSpec("shadow_temple_key", "Items", "key", "MYTHIC", "#581C87", "#E879F9", "#312E81", 2),
    AssetSpec("shadow_shard_crystal", "Items", "crystal", "RARE", "#7C3AED", "#C4B5FD", "#2E1065", 0, metallic=0.35, roughness=0.14),
    AssetSpec("amethyst_core_crystal", "Items", "crystal", "EPIC", "#9333EA", "#F0ABFC", "#3B0764", 1, metallic=0.35, roughness=0.12),
    AssetSpec("eclipse_prism_crystal", "Items", "crystal", "LEGENDARY", "#38BDF8", "#F4D58A", "#0C4A6E", 2, metallic=0.40, roughness=0.12),
    AssetSpec("gold_coin_pouch", "Items", "coin", "COMMON", "#D97706", "#FDE68A", "#78350F", 0, metallic=0.75, roughness=0.35),
    AssetSpec("royal_gold_coin", "Items", "coin", "LEGENDARY", "#F59E0B", "#FEF3C7", "#B45309", 1, metallic=0.95, roughness=0.18),
    AssetSpec("ancient_shadow_token", "Items", "coin", "EPIC", "#4C1D95", "#D8B4FE", "#1E1B4B", 2, metallic=0.88, roughness=0.24),
    AssetSpec("royal_decree_scroll", "Items", "scroll", "EPIC", "#E7D5B4", "#EF4444", "#7C2D12", 0, metallic=0.10, roughness=0.80),
    AssetSpec("shadow_cloak_relic", "Items", "cloak", "LEGENDARY", "#1E1033", "#A855F7", "#F4D58A", 0, metallic=0.20, roughness=0.75),
    AssetSpec("dragon_scale_relic", "Items", "relic", "MYTHIC", "#7F1D1D", "#F97316", "#2B1111", 0, metallic=0.65, roughness=0.30),
    AssetSpec("shadow_core_fragment", "Items", "crystal", "ROYAL", "#1F1033", "#F4D58A", "#9333EA", 3, metallic=0.55, roughness=0.12),
    AssetSpec("dark_iron_ingot", "Items", "ingot", "COMMON", "#525866", "#9CA3AF", "#2B2F38", 0, metallic=0.92, roughness=0.36),
    AssetSpec("obsidian_plate", "Items", "ingot", "EPIC", "#1F1B2E", "#9D6BFF", "#0F0C18", 1, metallic=0.82, roughness=0.22),
    AssetSpec("gilded_rune_ore", "Items", "ingot", "LEGENDARY", "#92400E", "#FDE047", "#3F2305", 2, metallic=0.88, roughness=0.28),
    AssetSpec("iron_treasure_chest", "Items", "chest", "RARE", "#57534E", "#D97706", "#292524", 0, metallic=0.55, roughness=0.52),
    AssetSpec("royal_eclipse_chest", "Items", "chest", "ROYAL", "#4C1D95", "#F4D58A", "#7F1D1D", 1, metallic=0.85, roughness=0.25),
]


def hex_rgb(h: str) -> Tuple[int, int, int]:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16))


def hex_rgba(h: str, a: int = 255) -> RGBA:
    r, g, b = hex_rgb(h)
    return (r, g, b, a)


def hex_vec3(h: str) -> List[float]:
    r, g, b = hex_rgb(h)
    return [round((r / 255.0) ** 2.2, 4), round((g / 255.0) ** 2.2, 4), round((b / 255.0) ** 2.2, 4)]


def lerp_rgba(c0: RGBA, c1: RGBA, t: float) -> RGBA:
    t = 0.0 if t < 0.0 else (1.0 if t > 1.0 else t)
    return (
        int(c0[0] + (c1[0] - c0[0]) * t),
        int(c0[1] + (c1[1] - c0[1]) * t),
        int(c0[2] + (c1[2] - c0[2]) * t),
        int(c0[3] + (c1[3] - c0[3]) * t),
    )


def shade(h: str, factor: float) -> str:
    r, g, b = hex_rgb(h)
    r = max(0, min(255, int(r * factor)))
    g = max(0, min(255, int(g * factor)))
    b = max(0, min(255, int(b * factor)))
    return f"#{r:02X}{g:02X}{b:02X}"


# ──────────────────── Pure-Python RGBA PNG Writer ────────────────────

def _png_chunk(tag: bytes, data: bytes) -> bytes:
    crc = zlib.crc32(tag + data) & 0xFFFFFFFF
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)


def write_png(path: Path, width: int, height: int, rgba_buf: bytearray) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = bytearray()
    stride = width * 4
    for y in range(height):
        raw.append(0)
        start = y * stride
        raw.extend(rgba_buf[start:start + stride])
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + _png_chunk(b"IHDR", ihdr) + _png_chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + _png_chunk(b"IEND", b"")
    path.write_bytes(png)


class CanvasRGBA:
    def __init__(self, w: int, h: int, bg: RGBA = (0, 0, 0, 0)):
        self.w = w
        self.h = h
        self.buf = bytearray(bg) * (w * h)

    def blend(self, x: int, y: int, c: RGBA) -> None:
        if x < 0 or y < 0 or x >= self.w or y >= self.h or c[3] <= 0:
            return
        i = (y * self.w + x) * 4
        sa = c[3] / 255.0
        dr, dg, db, da_i = self.buf[i], self.buf[i + 1], self.buf[i + 2], self.buf[i + 3]
        da = da_i / 255.0
        oa = sa + da * (1.0 - sa)
        if oa <= 1e-6:
            return
        self.buf[i] = int((c[0] * sa + dr * da * (1.0 - sa)) / oa)
        self.buf[i + 1] = int((c[1] * sa + dg * da * (1.0 - sa)) / oa)
        self.buf[i + 2] = int((c[2] * sa + db * da * (1.0 - sa)) / oa)
        self.buf[i + 3] = int(min(255.0, oa * 255.0))

    def radial_glow(self, cx: float, cy: float, radius: float, inner: RGBA, outer: RGBA) -> None:
        x0, x1 = max(0, int(cx - radius)), min(self.w - 1, int(cx + radius))
        y0, y1 = max(0, int(cy - radius)), min(self.h - 1, int(cy + radius))
        inv_r = 1.0 / max(1e-4, radius)
        for y in range(y0, y1 + 1):
            dy = y - cy
            for x in range(x0, x1 + 1):
                d = math.hypot(x - cx, dy) * inv_r
                if d <= 1.0:
                    self.blend(x, y, lerp_rgba(inner, outer, d * d))

    def fill_poly(self, pts: Sequence[Tuple[float, float]], col_fn: Callable[[float, float], RGBA]) -> None:
        if len(pts) < 3:
            return
        y0 = max(0, int(math.floor(min(p[1] for p in pts))))
        y1 = min(self.h - 1, int(math.ceil(max(p[1] for p in pts))))
        n = len(pts)
        for y in range(y0, y1 + 1):
            py = y + 0.5
            xs: List[float] = []
            for i in range(n):
                x1, y1p = pts[i]
                x2, y2p = pts[(i + 1) % n]
                if (y1p <= py < y2p) or (y2p <= py < y1p):
                    t = (py - y1p) / (y2p - y1p)
                    xs.append(x1 + t * (x2 - x1))
            xs.sort()
            for j in range(0, len(xs) - 1, 2):
                xa = max(0, int(math.floor(xs[j])))
                xb = min(self.w - 1, int(math.ceil(xs[j + 1])))
                for x in range(xa, xb + 1):
                    self.blend(x, y, col_fn(x + 0.5, py))

    def stroke_line(self, x1: float, y1: float, x2: float, y2: float, width: float, col: RGBA) -> None:
        dist = max(1.0, math.hypot(x2 - x1, y2 - y1))
        steps = int(dist * 2.0) + 1
        r = width * 0.5
        for s in range(steps + 1):
            t = s / steps
            px = x1 + (x2 - x1) * t
            py = y1 + (y2 - y1) * t
            for yy in range(max(0, int(py - r - 1)), min(self.h, int(py + r + 2))):
                for xx in range(max(0, int(px - r - 1)), min(self.w, int(px + r + 2))):
                    d = math.hypot(xx - px, yy - py)
                    if d <= r + 0.5:
                        a = col[3] if d <= r else int(col[3] * max(0.0, 1.0 - (d - r) * 2.0))
                        self.blend(xx, yy, (col[0], col[1], col[2], a))

    def fill_circle(self, cx: float, cy: float, r: float, col: RGBA) -> None:
        x0, x1 = max(0, int(cx - r - 1)), min(self.w - 1, int(cx + r + 1))
        y0, y1 = max(0, int(cy - r - 1)), min(self.h - 1, int(cy + r + 1))
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                d = math.hypot(x - cx, y - cy)
                if d <= r + 0.6:
                    a = col[3] if d <= r - 0.3 else int(col[3] * max(0.0, (r + 0.6 - d) / 0.9))
                    self.blend(x, y, (col[0], col[1], col[2], a))

    def blit(self, src: "CanvasRGBA", ox: int, oy: int) -> None:
        for y in range(src.h):
            dy = oy + y
            if dy < 0 or dy >= self.h:
                continue
            for x in range(src.w):
                dx = ox + x
                if dx < 0 or dx >= self.w:
                    continue
                i = (y * src.w + x) * 4
                a = src.buf[i + 3]
                if a > 0:
                    self.blend(dx, dy, (src.buf[i], src.buf[i + 1], src.buf[i + 2], a))


# ──────────────────── SVG Vector Builder (No Text, Transparent) ────────────────────

def make_svg(spec: AssetSpec) -> str:
    gid = spec.asset_id
    glow = RARITY_GLOW[spec.rarity]
    p_hi = shade(spec.primary, 1.28)
    p_lo = shade(spec.primary, 0.58)
    defs = f"""<defs>
  <linearGradient id="blade_{gid}" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0%" stop-color="{p_hi}"/>
    <stop offset="48%" stop-color="{spec.primary}"/>
    <stop offset="100%" stop-color="{p_lo}"/>
  </linearGradient>
  <radialGradient id="aura_{gid}" cx="50%" cy="50%" r="50%">
    <stop offset="0%" stop-color="{spec.accent}" stop-opacity="0.52"/>
    <stop offset="60%" stop-color="{glow}" stop-opacity="0.22"/>
    <stop offset="100%" stop-color="{glow}" stop-opacity="0"/>
  </radialGradient>
  <linearGradient id="trim_{gid}" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0%" stop-color="{spec.accent}"/>
    <stop offset="100%" stop-color="{spec.handle}"/>
  </linearGradient>
</defs>"""
    aura = f'<circle cx="128" cy="128" r="102" fill="url(#aura_{gid})"/>'
    body = _svg_geometry(spec, gid, glow)
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256" width="256" height="256">\n'
        f"{defs}\n{aura}\n{body}\n</svg>\n"
    )


def _svg_geometry(s: AssetSpec, gid: str, glow: str) -> str:
    v = s.variant
    b = f"url(#blade_{gid})"
    t = f"url(#trim_{gid})"
    if s.kind in ("sword", "greatsword"):
        w = 18 if s.kind == "sword" else 26
        notches = (
            f'<polygon points="128,42 {128 - w//2},82 {128 + w//2},82" fill="{s.accent}" opacity="0.55"/>'
            if v % 2 == 0 else
            f'<line x1="128" y1="48" x2="128" y2="148" stroke="{s.accent}" stroke-width="3.2" stroke-linecap="round"/>'
        )
        wing = 46 + (v % 3) * 8
        return (
            f'<g transform="rotate(-38 128 128)">'
            f'<polygon points="128,22 {128 + w},{74} {128 + w - 4},162 {128 - w + 4},162 {128 - w},{74}" fill="{b}" stroke="{s.accent}" stroke-width="2.6"/>'
            f'{notches}'
            f'<polygon points="{128 - wing},158 128,144 {128 + wing},158 {128 + wing - 12},174 128,168 {128 - wing + 12},174" fill="{t}" stroke="{s.accent}" stroke-width="2"/>'
            f'<rect x="119" y="168" width="18" height="44" rx="4" fill="{s.handle}" stroke="{s.accent}" stroke-width="1.8"/>'
            f'<polygon points="128,210 142,226 128,238 114,226" fill="{s.accent}"/>'
            f'<circle cx="128" cy="158" r="6" fill="{glow}"/>'
            f'</g>'
        )
    if s.kind == "dagger":
        curve = 10 + (v % 3) * 6
        return (
            f'<g transform="rotate(-34 128 128)">'
            f'<path d="M128,42 Q{148 + curve},104 140,162 L116,162 Q{108 + curve//2},104 128,42 Z" fill="{b}" stroke="{s.accent}" stroke-width="2.4"/>'
            f'<line x1="128" y1="68" x2="132" y2="150" stroke="{s.accent}" stroke-width="2.5"/>'
            f'<polygon points="94,160 128,148 162,160 148,172 108,172" fill="{t}" stroke="{s.accent}" stroke-width="2"/>'
            f'<rect x="120" y="170" width="16" height="36" rx="4" fill="{s.handle}"/>'
            f'<circle cx="128" cy="214" r="9" fill="{s.accent}"/>'
            f'</g>'
        )
    if s.kind == "axe":
        twin = (v in (1, 3, 5))
        left_blade = (
            f'<path d="M124,78 Q62,62 56,120 Q72,158 124,132 Z" fill="{b}" stroke="{s.accent}" stroke-width="2.5"/>'
            if twin else
            f'<polygon points="122,92 98,104 106,118 122,118" fill="{b}" stroke="{s.accent}" stroke-width="2"/>'
        )
        return (
            f'<g transform="rotate(-22 128 128)">'
            f'<rect x="120" y="42" width="16" height="190" rx="6" fill="{s.handle}" stroke="{s.accent}" stroke-width="2"/>'
            f'<path d="M132,68 Q196,52 204,118 Q186,162 132,138 Z" fill="{b}" stroke="{s.accent}" stroke-width="2.8"/>'
            f'{left_blade}'
            f'<polygon points="128,28 140,60 116,60" fill="{s.accent}"/>'
            f'<circle cx="128" cy="108" r="9" fill="{glow}"/>'
            f'</g>'
        )
    if s.kind == "shield":
        if v == 0:
            shape = '<circle cx="128" cy="128" r="78" fill="url(#blade_' + gid + ')" stroke="' + s.accent + '" stroke-width="7"/>'
        elif v in (2, 7):
            shape = f'<path d="M62,54 L194,54 L188,164 L128,218 L68,164 Z" fill="{b}" stroke="{s.accent}" stroke-width="7"/>'
        else:
            shape = f'<path d="M128,36 L196,62 Q196,158 128,220 Q60,158 60,62 Z" fill="{b}" stroke="{s.accent}" stroke-width="7"/>'
        crest = (
            f'<polygon points="128,74 148,118 128,164 108,118" fill="{s.accent}"/>'
            f'<circle cx="128" cy="118" r="14" fill="{glow}" stroke="#FFFFFF" stroke-opacity="0.45" stroke-width="2"/>'
        )
        return f'{shape}{crest}<circle cx="128" cy="128" r="24" fill="none" stroke="{s.accent}" stroke-width="2.5" opacity="0.65"/>'
    if s.kind == "potion":
        return (
            f'<rect x="108" y="42" width="40" height="18" rx="4" fill="{s.handle}"/>'
            f'<rect x="104" y="60" width="48" height="22" rx="6" fill="#CBD5E1" fill-opacity="0.42" stroke="{s.accent}" stroke-width="3"/>'
            f'<path d="M104,82 L72,134 Q62,178 96,204 L160,204 Q194,178 184,134 L152,82 Z" fill="#1E1B2E" fill-opacity="0.62" stroke="{s.accent}" stroke-width="3.5"/>'
            f'<path d="M80,142 Q128,128 176,142 Q186,174 156,196 L100,196 Q70,174 80,142 Z" fill="{b}"/>'
            f'<ellipse cx="106" cy="152" rx="10" ry="22" fill="#FFFFFF" opacity="0.28" transform="rotate(-14 106 152)"/>'
        )
    if s.kind == "key":
        return (
            f'<g transform="rotate(-35 128 128)">'
            f'<circle cx="128" cy="76" r="34" fill="none" stroke="{b}" stroke-width="14"/>'
            f'<circle cx="128" cy="76" r="14" fill="{glow}"/>'
            f'<rect x="119" y="108" width="18" height="114" rx="5" fill="{b}" stroke="{s.accent}" stroke-width="2"/>'
            f'<rect x="137" y="176" width="24" height="12" rx="2" fill="{b}"/>'
            f'<rect x="137" y="198" width="32" height="14" rx="2" fill="{b}"/>'
            f'</g>'
        )
    if s.kind == "crystal":
        return (
            f'<polygon points="128,28 176,98 158,208 128,228 98,208 80,98" fill="{b}" stroke="{s.accent}" stroke-width="3"/>'
            f'<polygon points="128,28 150,104 128,228 106,104" fill="#FFFFFF" opacity="0.18"/>'
            f'<polygon points="78,126 100,162 84,202 60,172" fill="{s.accent}" opacity="0.72"/>'
            f'<polygon points="178,126 196,172 172,202 156,162" fill="{s.accent}" opacity="0.72"/>'
        )
    if s.kind == "coin":
        return (
            f'<circle cx="128" cy="128" r="78" fill="{b}" stroke="{s.accent}" stroke-width="9"/>'
            f'<circle cx="128" cy="128" r="56" fill="none" stroke="{s.accent}" stroke-width="3" opacity="0.8"/>'
            f'<polygon points="128,84 146,120 182,128 146,136 128,172 110,136 74,128 110,120" fill="{s.accent}"/>'
        )
    if s.kind == "chest":
        return (
            f'<rect x="52" y="106" width="152" height="96" rx="10" fill="{s.handle}" stroke="{s.accent}" stroke-width="5"/>'
            f'<path d="M52,114 Q128,46 204,114 Z" fill="{b}" stroke="{s.accent}" stroke-width="5"/>'
            f'<rect x="52" y="122" width="152" height="14" fill="{s.accent}"/>'
            f'<rect x="114" y="114" width="28" height="36" rx="5" fill="{glow}" stroke="#FFFFFF" stroke-width="2"/>'
        )
    if s.kind == "scroll":
        return (
            f'<rect x="68" y="64" width="120" height="128" rx="10" fill="{b}" stroke="{s.handle}" stroke-width="6"/>'
            f'<rect x="52" y="54" width="152" height="22" rx="10" fill="{s.handle}"/>'
            f'<rect x="52" y="180" width="152" height="22" rx="10" fill="{s.handle}"/>'
            f'<circle cx="128" cy="136" r="22" fill="{s.accent}" stroke="#FDE68A" stroke-width="3"/>'
        )
    if s.kind == "cloak":
        return (
            f'<path d="M98,52 Q128,36 158,52 L198,214 Q128,196 58,214 Z" fill="{b}" stroke="{s.accent}" stroke-width="5"/>'
            f'<path d="M100,58 Q128,96 156,58" fill="none" stroke="{s.handle}" stroke-width="5"/>'
            f'<circle cx="128" cy="78" r="10" fill="{s.handle}"/>'
        )
    if s.kind == "relic":
        return (
            f'<path d="M128,40 L186,88 L170,188 L128,220 L86,188 L70,88 Z" fill="{b}" stroke="{s.accent}" stroke-width="5"/>'
            f'<path d="M128,66 L160,104 L128,190 L96,104 Z" fill="{s.accent}" opacity="0.72"/>'
        )
    # ingot / default
    return (
        f'<polygon points="62,158 92,98 188,98 202,158" fill="{b}" stroke="{s.accent}" stroke-width="4"/>'
        f'<polygon points="62,158 92,98 114,126 84,186" fill="{shade(s.primary, 0.72)}"/>'
        f'<polygon points="62,158 202,158 182,188 84,188" fill="{shade(s.primary, 0.55)}" stroke="{s.accent}" stroke-width="3"/>'
        f'<line x1="108" y1="126" x2="174" y2="126" stroke="{s.accent}" stroke-width="3.5"/>'
    )


# ──────────────────── Pure-Python PNG Rasterizer (256x256 Transparent) ────────────────────

def render_png_preview(spec: AssetSpec, size: int = 192) -> CanvasRGBA:
    c = CanvasRGBA(size, size, (0, 0, 0, 0))
    sc = size / 256.0
    p_hi = hex_rgba(shade(spec.primary, 1.3), 255)
    p_mid = hex_rgba(spec.primary, 255)
    p_lo = hex_rgba(shade(spec.primary, 0.55), 255)
    acc = hex_rgba(spec.accent, 255)
    hdl = hex_rgba(spec.handle, 255)
    glow = hex_rgba(RARITY_GLOW[spec.rarity], 130)

    c.radial_glow(size * 0.5, size * 0.5, size * 0.44, (glow[0], glow[1], glow[2], 95), (glow[0], glow[1], glow[2], 0))

    def rot(x: float, y: float, deg: float) -> Tuple[float, float]:
        rad = math.radians(deg)
        dx, dy = (x - 128.0) * sc, (y - 128.0) * sc
        return (size * 0.5 + dx * math.cos(rad) - dy * math.sin(rad), size * 0.5 + dx * math.sin(rad) + dy * math.cos(rad))

    def grad_fn(x: float, y: float) -> RGBA:
        t = ((x + y) / (size * 1.6))
        return lerp_rgba(p_hi, p_lo, t)

    if spec.kind in ("sword", "greatsword"):
        w = 18 if spec.kind == "sword" else 26
        pts = [rot(128, 22, -38), rot(128 + w, 74, -38), rot(128 + w - 4, 162, -38), rot(128 - w + 4, 162, -38), rot(128 - w, 74, -38)]
        c.fill_poly(pts, grad_fn)
        a, b = rot(128, 46, -38), rot(128, 152, -38)
        c.stroke_line(a[0], a[1], b[0], b[1], 3.5 * sc, acc)
        g1, g2 = rot(82, 162, -38), rot(174, 162, -38)
        c.stroke_line(g1[0], g1[1], g2[0], g2[1], 14 * sc, acc)
        h1, h2 = rot(128, 166, -38), rot(128, 214, -38)
        c.stroke_line(h1[0], h1[1], h2[0], h2[1], 15 * sc, hdl)
        pm = rot(128, 224, -38)
        c.fill_circle(pm[0], pm[1], 11 * sc, acc)
    elif spec.kind == "dagger":
        pts = [rot(128, 42, -34), rot(148, 114, -34), rot(140, 162, -34), rot(116, 162, -34), rot(108, 114, -34)]
        c.fill_poly(pts, grad_fn)
        g1, g2 = rot(94, 162, -34), rot(162, 162, -34)
        c.stroke_line(g1[0], g1[1], g2[0], g2[1], 11 * sc, acc)
        h1, h2 = rot(128, 166, -34), rot(128, 208, -34)
        c.stroke_line(h1[0], h1[1], h2[0], h2[1], 12 * sc, hdl)
        pm = rot(128, 214, -34)
        c.fill_circle(pm[0], pm[1], 8.5 * sc, acc)
    elif spec.kind == "axe":
        h1, h2 = rot(128, 44, -22), rot(128, 226, -22)
        c.stroke_line(h1[0], h1[1], h2[0], h2[1], 14 * sc, hdl)
        head = [rot(132, 68, -22), rot(198, 72, -22), rot(202, 128, -22), rot(170, 154, -22), rot(132, 134, -22)]
        c.fill_poly(head, grad_fn)
        if spec.variant in (1, 3, 5):
            head2 = [rot(124, 72, -22), rot(64, 78, -22), rot(58, 124, -22), rot(90, 148, -22), rot(124, 130, -22)]
            c.fill_poly(head2, grad_fn)
        mid = rot(128, 108, -22)
        c.fill_circle(mid[0], mid[1], 10 * sc, acc)
    elif spec.kind == "shield":
        if spec.variant == 0:
            c.fill_circle(size * 0.5, size * 0.5, 76 * sc, acc)
            c.fill_circle(size * 0.5, size * 0.5, 67 * sc, p_mid)
        else:
            outer = [(128 * sc, 34 * sc), (198 * sc, 62 * sc), (186 * sc, 160 * sc), (128 * sc, 222 * sc), (70 * sc, 160 * sc), (58 * sc, 62 * sc)]
            inner = [(128 * sc, 46 * sc), (186 * sc, 70 * sc), (176 * sc, 154 * sc), (128 * sc, 208 * sc), (80 * sc, 154 * sc), (70 * sc, 70 * sc)]
            c.fill_poly(outer, lambda x, y: acc)
            c.fill_poly(inner, grad_fn)
        crest = [(128 * sc, 76 * sc), (150 * sc, 118 * sc), (128 * sc, 162 * sc), (106 * sc, 118 * sc)]
        c.fill_poly(crest, lambda x, y: acc)
        c.fill_circle(128 * sc, 118 * sc, 12 * sc, hex_rgba(RARITY_GLOW[spec.rarity], 255))
    elif spec.kind == "potion":
        c.fill_circle(128 * sc, 150 * sc, 58 * sc, acc)
        c.fill_circle(128 * sc, 150 * sc, 52 * sc, p_mid)
        c.stroke_line(128 * sc, 50 * sc, 128 * sc, 94 * sc, 34 * sc, hex_rgba("#CBD5E1", 210))
        c.stroke_line(128 * sc, 42 * sc, 128 * sc, 60 * sc, 38 * sc, hdl)
        c.fill_circle(110 * sc, 134 * sc, 11 * sc, (255, 255, 255, 110))
    elif spec.kind == "key":
        top = rot(128, 78, -35)
        c.fill_circle(top[0], top[1], 32 * sc, p_mid)
        c.fill_circle(top[0], top[1], 16 * sc, acc)
        s1, s2 = rot(128, 108, -35), rot(128, 218, -35)
        c.stroke_line(s1[0], s1[1], s2[0], s2[1], 15 * sc, p_hi)
        t1, t2 = rot(128, 182, -35), rot(162, 182, -35)
        c.stroke_line(t1[0], t1[1], t2[0], t2[1], 12 * sc, acc)
        t3, t4 = rot(128, 204, -35), rot(170, 204, -35)
        c.stroke_line(t3[0], t3[1], t4[0], t4[1], 12 * sc, acc)
    elif spec.kind == "crystal":
        main = [(128 * sc, 28 * sc), (176 * sc, 98 * sc), (156 * sc, 206 * sc), (128 * sc, 228 * sc), (100 * sc, 206 * sc), (80 * sc, 98 * sc)]
        c.fill_poly(main, grad_fn)
        side_l = [(76 * sc, 128 * sc), (98 * sc, 162 * sc), (84 * sc, 202 * sc), (60 * sc, 174 * sc)]
        side_r = [(180 * sc, 128 * sc), (196 * sc, 174 * sc), (172 * sc, 202 * sc), (158 * sc, 162 * sc)]
        c.fill_poly(side_l, lambda x, y: acc)
        c.fill_poly(side_r, lambda x, y: acc)
    elif spec.kind == "coin":
        c.fill_circle(128 * sc, 128 * sc, 78 * sc, acc)
        c.fill_circle(128 * sc, 128 * sc, 66 * sc, p_mid)
        star = [(128 * sc, 82 * sc), (144 * sc, 114 * sc), (176 * sc, 128 * sc), (144 * sc, 142 * sc), (128 * sc, 174 * sc), (112 * sc, 142 * sc), (80 * sc, 128 * sc), (112 * sc, 114 * sc)]
        c.fill_poly(star, lambda x, y: acc)
    elif spec.kind == "chest":
        box = [(54 * sc, 112 * sc), (202 * sc, 112 * sc), (202 * sc, 202 * sc), (54 * sc, 202 * sc)]
        lid = [(54 * sc, 114 * sc), (80 * sc, 74 * sc), (176 * sc, 74 * sc), (202 * sc, 114 * sc)]
        c.fill_poly(box, lambda x, y: hdl)
        c.fill_poly(lid, grad_fn)
        c.stroke_line(54 * sc, 124 * sc, 202 * sc, 124 * sc, 12 * sc, acc)
        c.fill_circle(128 * sc, 126 * sc, 14 * sc, acc)
    else:
        poly = [(68 * sc, 158 * sc), (96 * sc, 94 * sc), (182 * sc, 94 * sc), (196 * sc, 158 * sc), (176 * sc, 192 * sc), (86 * sc, 192 * sc)]
        c.fill_poly(poly, grad_fn)
        c.fill_circle(128 * sc, 138 * sc, 18 * sc, acc)
    return c


# ──────────────────── Pure-Python Binary glTF 2.0 (GLB) PBR Builder ────────────────────

class MeshBuilder:
    def __init__(self) -> None:
        self.pos: List[Vec3] = []
        self.nor: List[Vec3] = []
        self.uv: List[Vec2] = []
        self.idx: List[int] = []

    def add_box(self, cx: float, cy: float, cz: float, sx: float, sy: float, sz: float) -> None:
        hx, hy, hz = sx * 0.5, sy * 0.5, sz * 0.5
        faces = [
            ((0, 0, 1), [(-hx, -hy, hz), (hx, -hy, hz), (hx, hy, hz), (-hx, hy, hz)]),
            ((0, 0, -1), [(hx, -hy, -hz), (-hx, -hy, -hz), (-hx, hy, -hz), (hx, hy, -hz)]),
            ((1, 0, 0), [(hx, -hy, hz), (hx, -hy, -hz), (hx, hy, -hz), (hx, hy, hz)]),
            ((-1, 0, 0), [(-hx, -hy, -hz), (-hx, -hy, hz), (-hx, hy, hz), (-hx, hy, -hz)]),
            ((0, 1, 0), [(-hx, hy, hz), (hx, hy, hz), (hx, hy, -hz), (-hx, hy, -hz)]),
            ((0, -1, 0), [(-hx, -hy, -hz), (hx, -hy, -hz), (hx, -hy, hz), (-hx, -hy, hz)]),
        ]
        uvs = [(0.0, 0.0), (1.0, 0.0), (1.0, 1.0), (0.0, 1.0)]
        for n, verts in faces:
            base = len(self.pos)
            for (vx, vy, vz), uv in zip(verts, uvs):
                self.pos.append((cx + vx, cy + vy, cz + vz))
                self.nor.append(n)
                self.uv.append(uv)
            self.idx.extend([base, base + 1, base + 2, base, base + 2, base + 3])

    def add_pyramid(self, cx: float, cy: float, cz: float, sx: float, sz: float, h: float) -> None:
        hx, hz = sx * 0.5, sz * 0.5
        tip = (cx, cy + h, cz)
        corners = [(cx - hx, cy, cz + hz), (cx + hx, cy, cz + hz), (cx + hx, cy, cz - hz), (cx - hx, cy, cz - hz)]
        for i in range(4):
            a, b = corners[i], corners[(i + 1) % 4]
            e1 = (b[0] - a[0], b[1] - a[1], b[2] - a[2])
            e2 = (tip[0] - a[0], tip[1] - a[1], tip[2] - a[2])
            nx = e1[1] * e2[2] - e1[2] * e2[1]
            ny = e1[2] * e2[0] - e1[0] * e2[2]
            nz = e1[0] * e2[1] - e1[1] * e2[0]
            nl = max(1e-6, math.sqrt(nx * nx + ny * ny + nz * nz))
            n = (nx / nl, ny / nl, nz / nl)
            base = len(self.pos)
            self.pos.extend([a, b, tip])
            self.nor.extend([n, n, n])
            self.uv.extend([(0.0, 0.0), (1.0, 0.0), (0.5, 1.0)])
            self.idx.extend([base, base + 1, base + 2])

    def add_cylinder(self, cx: float, cy: float, cz: float, r: float, h: float, segs: int = 12, axis: str = "y") -> None:
        hy = h * 0.5
        for i in range(segs):
            a0 = (2.0 * math.pi * i) / segs
            a1 = (2.0 * math.pi * (i + 1)) / segs
            c0, s0 = math.cos(a0), math.sin(a0)
            c1, s1 = math.cos(a1), math.sin(a1)
            base = len(self.pos)
            if axis == "z":
                pts = [
                    (cx + r * c0, cy + r * s0, cz + hy),
                    (cx + r * c1, cy + r * s1, cz + hy),
                    (cx + r * c1, cy + r * s1, cz - hy),
                    (cx + r * c0, cy + r * s0, cz - hy),
                ]
                ns = [(c0, s0, 0.0), (c1, s1, 0.0), (c1, s1, 0.0), (c0, s0, 0.0)]
            else:
                pts = [
                    (cx + r * c0, cy - hy, cz + r * s0),
                    (cx + r * c1, cy - hy, cz + r * s1),
                    (cx + r * c1, cy + hy, cz + r * s1),
                    (cx + r * c0, cy + hy, cz + r * s0),
                ]
                ns = [(c0, 0.0, s0), (c1, 0.0, s1), (c1, 0.0, s1), (c0, 0.0, s0)]
            self.pos.extend(pts)
            self.nor.extend(ns)
            self.uv.extend([(i / segs, 0.0), ((i + 1) / segs, 0.0), ((i + 1) / segs, 1.0), (i / segs, 1.0)])
            self.idx.extend([base, base + 1, base + 2, base, base + 2, base + 3])
        # Caps
        for sign in (-1.0, 1.0):
            center = (cx, cy, cz + sign * hy) if axis == "z" else (cx, cy + sign * hy, cz)
            nc = (0.0, 0.0, sign) if axis == "z" else (0.0, sign, 0.0)
            for i in range(segs):
                a0 = (2.0 * math.pi * i) / segs
                a1 = (2.0 * math.pi * (i + 1)) / segs
                p0 = (cx + r * math.cos(a0), cy + r * math.sin(a0), center[2]) if axis == "z" else (cx + r * math.cos(a0), center[1], cz + r * math.sin(a0))
                p1 = (cx + r * math.cos(a1), cy + r * math.sin(a1), center[2]) if axis == "z" else (cx + r * math.cos(a1), center[1], cz + r * math.sin(a1))
                base = len(self.pos)
                if sign > 0:
                    self.pos.extend([center, p0, p1])
                else:
                    self.pos.extend([center, p1, p0])
                self.nor.extend([nc, nc, nc])
                self.uv.extend([(0.5, 0.5), (1.0, 0.5), (0.5, 1.0)])
                self.idx.extend([base, base + 1, base + 2])


def build_glb_bytes(spec: AssetSpec) -> bytes:
    primary_mesh = MeshBuilder()
    trim_mesh = MeshBuilder()

    if spec.kind in ("sword", "greatsword"):
        bw = 0.09 if spec.kind == "sword" else 0.145
        bl = 0.92 if spec.kind == "sword" else 1.18
        primary_mesh.add_box(0.0, bl * 0.5 - 0.1, 0.0, bw, bl, 0.032)
        primary_mesh.add_pyramid(0.0, bl - 0.1, 0.0, bw, 0.032, 0.22)
        trim_mesh.add_box(0.0, -0.10, 0.0, bw * 2.9, 0.055, 0.085)
        trim_mesh.add_cylinder(0.0, -0.27, 0.0, 0.030, 0.30, 10)
        trim_mesh.add_box(0.0, -0.45, 0.0, 0.075, 0.075, 0.065)
    elif spec.kind == "dagger":
        primary_mesh.add_box(0.0, 0.18, 0.0, 0.068, 0.44, 0.022)
        primary_mesh.add_pyramid(0.0, 0.40, 0.0, 0.068, 0.022, 0.16)
        trim_mesh.add_box(0.0, -0.04, 0.0, 0.18, 0.040, 0.058)
        trim_mesh.add_cylinder(0.0, -0.17, 0.0, 0.024, 0.22, 10)
        trim_mesh.add_cylinder(0.0, -0.30, 0.0, 0.036, 0.04, 10)
    elif spec.kind == "axe":
        trim_mesh.add_cylinder(0.0, 0.0, 0.0, 0.032, 1.05, 10)
        primary_mesh.add_box(0.18, 0.32, 0.0, 0.30, 0.28, 0.045)
        primary_mesh.add_pyramid(0.32, 0.18, 0.0, 0.045, 0.28, 0.08)
        if spec.variant in (1, 3, 5):
            primary_mesh.add_box(-0.18, 0.32, 0.0, 0.30, 0.28, 0.045)
        trim_mesh.add_pyramid(0.0, 0.52, 0.0, 0.06, 0.06, 0.16)
    elif spec.kind == "shield":
        if spec.variant == 0:
            primary_mesh.add_cylinder(0.0, 0.0, 0.0, 0.36, 0.055, 16, axis="z")
            trim_mesh.add_cylinder(0.0, 0.0, 0.035, 0.11, 0.04, 12, axis="z")
        else:
            primary_mesh.add_box(0.0, 0.06, 0.0, 0.56, 0.62, 0.055)
            primary_mesh.add_pyramid(0.0, -0.25, 0.0, 0.56, 0.055, -0.24)
            trim_mesh.add_box(0.0, 0.04, 0.035, 0.14, 0.38, 0.035)
            trim_mesh.add_box(0.0, 0.04, 0.035, 0.34, 0.10, 0.035)
    elif spec.kind == "potion":
        primary_mesh.add_cylinder(0.0, -0.06, 0.0, 0.19, 0.30, 14)
        trim_mesh.add_cylinder(0.0, 0.14, 0.0, 0.085, 0.14, 12)
        trim_mesh.add_cylinder(0.0, 0.24, 0.0, 0.095, 0.06, 12)
    elif spec.kind == "key":
        primary_mesh.add_cylinder(0.0, 0.24, 0.0, 0.12, 0.045, 14, axis="z")
        primary_mesh.add_cylinder(0.0, -0.06, 0.0, 0.028, 0.50, 10)
        trim_mesh.add_box(0.075, -0.18, 0.0, 0.12, 0.045, 0.035)
        trim_mesh.add_box(0.095, -0.27, 0.0, 0.16, 0.05, 0.035)
    elif spec.kind == "crystal":
        primary_mesh.add_pyramid(0.0, 0.0, 0.0, 0.28, 0.28, 0.42)
        primary_mesh.add_pyramid(0.0, 0.0, 0.0, 0.28, 0.28, -0.34)
        trim_mesh.add_pyramid(0.18, -0.08, 0.05, 0.14, 0.14, 0.26)
        trim_mesh.add_pyramid(-0.18, -0.10, -0.04, 0.14, 0.14, 0.24)
    elif spec.kind == "coin":
        primary_mesh.add_cylinder(0.0, 0.0, 0.0, 0.24, 0.045, 18, axis="z")
        trim_mesh.add_cylinder(0.0, 0.0, 0.028, 0.14, 0.015, 8, axis="z")
    elif spec.kind == "chest":
        primary_mesh.add_box(0.0, -0.08, 0.0, 0.58, 0.34, 0.38)
        trim_mesh.add_box(0.0, 0.14, 0.0, 0.60, 0.14, 0.40)
        trim_mesh.add_box(0.0, 0.06, 0.20, 0.10, 0.12, 0.04)
    else:
        primary_mesh.add_box(0.0, 0.0, 0.0, 0.42, 0.16, 0.24)
        trim_mesh.add_box(0.0, 0.09, 0.0, 0.26, 0.04, 0.14)

    # Pack BIN buffer
    bin_data = bytearray()
    buffer_views: List[dict] = []
    accessors: List[dict] = []

    def append_bytes(raw: bytes, target: int | None = None) -> int:
        while len(bin_data) % 4 != 0:
            bin_data.append(0)
        offset = len(bin_data)
        bin_data.extend(raw)
        bv = {"buffer": 0, "byteOffset": offset, "byteLength": len(raw)}
        if target is not None:
            bv["target"] = target
        buffer_views.append(bv)
        return len(buffer_views) - 1

    def pack_mesh_primitive(m: MeshBuilder, mat_idx: int) -> dict:
        pos_raw = struct.pack(f"<{len(m.pos) * 3}f", *[c for v in m.pos for c in v])
        nor_raw = struct.pack(f"<{len(m.nor) * 3}f", *[c for v in m.nor for c in v])
        uv_raw = struct.pack(f"<{len(m.uv) * 2}f", *[c for v in m.uv for c in v])
        idx_raw = struct.pack(f"<{len(m.idx)}H", *m.idx)

        pos_bv = append_bytes(pos_raw, 34962)
        nor_bv = append_bytes(nor_raw, 34962)
        uv_bv = append_bytes(uv_raw, 34962)
        idx_bv = append_bytes(idx_raw, 34963)

        xs = [v[0] for v in m.pos]
        ys = [v[1] for v in m.pos]
        zs = [v[2] for v in m.pos]

        pos_acc = len(accessors)
        accessors.append({
            "bufferView": pos_bv, "componentType": 5126, "count": len(m.pos), "type": "VEC3",
            "min": [min(xs), min(ys), min(zs)], "max": [max(xs), max(ys), max(zs)],
        })
        nor_acc = len(accessors)
        accessors.append({"bufferView": nor_bv, "componentType": 5126, "count": len(m.nor), "type": "VEC3"})
        uv_acc = len(accessors)
        accessors.append({"bufferView": uv_bv, "componentType": 5126, "count": len(m.uv), "type": "VEC2"})
        idx_acc = len(accessors)
        accessors.append({"bufferView": idx_bv, "componentType": 5123, "count": len(m.idx), "type": "SCALAR"})

        return {
            "attributes": {"POSITION": pos_acc, "NORMAL": nor_acc, "TEXCOORD_0": uv_acc},
            "indices": idx_acc,
            "material": mat_idx,
        }

    prims = [pack_mesh_primitive(primary_mesh, 0), pack_mesh_primitive(trim_mesh, 1)]
    while len(bin_data) % 4 != 0:
        bin_data.append(0)

    emissive = hex_vec3(spec.accent) if spec.rarity in ("EPIC", "LEGENDARY", "MYTHIC", "ROYAL") else [0.0, 0.0, 0.0]
    emissive_scale = 0.25 if spec.rarity == "ROYAL" else (0.16 if spec.rarity in ("LEGENDARY", "MYTHIC") else 0.08)
    gltf = {
        "asset": {"version": "2.0", "generator": "LordOfShadow-PurePython-ShopAssetBuilder"},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": [{"name": spec.asset_id, "mesh": 0}],
        "meshes": [{"name": f"{spec.asset_id}_mesh", "primitives": prims}],
        "materials": [
            {
                "name": f"{spec.asset_id}_primary",
                "pbrMetallicRoughness": {
                    "baseColorFactor": hex_vec3(spec.primary) + [1.0],
                    "metallicFactor": spec.metallic,
                    "roughnessFactor": spec.roughness,
                },
            },
            {
                "name": f"{spec.asset_id}_trim",
                "pbrMetallicRoughness": {
                    "baseColorFactor": hex_vec3(spec.accent) + [1.0],
                    "metallicFactor": 0.90,
                    "roughnessFactor": 0.22,
                },
                "emissiveFactor": [round(e * emissive_scale, 4) for e in emissive],
            },
        ],
        "accessors": accessors,
        "bufferViews": buffer_views,
        "buffers": [{"byteLength": len(bin_data)}],
    }

    json_bytes = json.dumps(gltf, separators=(",", ":")).encode("utf-8")
    while len(json_bytes) % 4 != 0:
        json_bytes += b" "

    total_len = 12 + 8 + len(json_bytes) + 8 + len(bin_data)
    header = struct.pack("<III", 0x46546C67, 2, total_len)
    json_chunk = struct.pack("<II", len(json_bytes), 0x4E4F534A) + json_bytes
    bin_chunk = struct.pack("<II", len(bin_data), 0x004E4942) + bytes(bin_data)
    return header + json_chunk + bin_chunk


# ──────────────────── UI Icons, Effects & Textures ────────────────────

def generate_ui_and_effects() -> Tuple[int, int]:
    ui_dir = SHOP_ROOT / "Icons" / "UI"
    fx_dir = SHOP_ROOT / "Effects"
    tex_dir = SHOP_ROOT / "Textures"
    ui_dir.mkdir(parents=True, exist_ok=True)
    fx_dir.mkdir(parents=True, exist_ok=True)
    tex_dir.mkdir(parents=True, exist_ok=True)

    ui_svgs = {
        "ic_gold_coin": '<circle cx="32" cy="32" r="24" fill="#D97706" stroke="#FDE68A" stroke-width="4"/><polygon points="32,16 38,28 50,32 38,36 32,48 26,36 14,32 26,28" fill="#FEF3C7"/>',
        "ic_shadow_shard": '<polygon points="32,6 48,26 42,56 32,60 22,56 16,26" fill="#9333EA" stroke="#E9D5FF" stroke-width="3"/>',
        "ic_crown_crest": '<path d="M8,46 L14,18 L26,32 L32,12 L38,32 L50,18 L56,46 Z" fill="#F4D58A" stroke="#92400E" stroke-width="2.5"/>',
        "ic_crossed_swords": '<path d="M12,52 L50,14 M52,52 L14,14" stroke="#F4D58A" stroke-width="6" stroke-linecap="round"/><path d="M16,42 L26,52 M48,42 L38,52" stroke="#D97706" stroke-width="4"/>',
        "ic_cart": '<path d="M8,14 L16,14 L22,42 L50,42 L56,22 L18,22" fill="none" stroke="#F4D58A" stroke-width="4" stroke-linejoin="round"/><circle cx="24" cy="52" r="4" fill="#F4D58A"/><circle cx="46" cy="52" r="4" fill="#F4D58A"/>',
        "ic_rotate_360": '<path d="M52,32 A20,20 0 1,1 44,16" fill="none" stroke="#E9D5FF" stroke-width="4" stroke-linecap="round"/><polygon points="46,8 50,22 36,18" fill="#F4D58A"/>',
        "ic_zoom_in": '<circle cx="28" cy="28" r="16" fill="none" stroke="#F4D58A" stroke-width="4"/><line x1="20" y1="28" x2="36" y2="28" stroke="#F4D58A" stroke-width="4"/><line x1="28" y1="20" x2="28" y2="36" stroke="#F4D58A" stroke-width="4"/><line x1="40" y1="40" x2="54" y2="54" stroke="#F4D58A" stroke-width="5"/>',
        "ic_zoom_out": '<circle cx="28" cy="28" r="16" fill="none" stroke="#F4D58A" stroke-width="4"/><line x1="20" y1="28" x2="36" y2="28" stroke="#F4D58A" stroke-width="4"/><line x1="40" y1="40" x2="54" y2="54" stroke="#F4D58A" stroke-width="5"/>',
    }
    for name, inner in ui_svgs.items():
        (ui_dir / f"{name}.svg").write_text(
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64">{inner}</svg>\n',
            encoding="utf-8",
        )

    fx_colors = {"glow_rare": "#60A5FA", "glow_epic": "#A855F7", "glow_legendary": "#F4D58A", "glow_royal": "#EF4444"}
    for name, col in fx_colors.items():
        (fx_dir / f"{name}.svg").write_text(
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256" width="256" height="256">'
            f'<defs><radialGradient id="g"><stop offset="0%" stop-color="{col}" stop-opacity="0.72"/>'
            f'<stop offset="55%" stop-color="{col}" stop-opacity="0.24"/>'
            f'<stop offset="100%" stop-color="{col}" stop-opacity="0"/></radialGradient></defs>'
            f'<circle cx="128" cy="128" r="120" fill="url(#g)"/></svg>\n',
            encoding="utf-8",
        )

    # Seamless 64x64 procedural brushed dark metal & royal gold trim textures
    metal = CanvasRGBA(64, 64, (28, 28, 38, 255))
    gold = CanvasRGBA(64, 64, (148, 108, 42, 255))
    for y in range(64):
        streak = int(12 * math.sin(y * 1.37) + 6 * math.cos(y * 3.11))
        for x in range(64):
            d = int(4 * math.sin((x + y) * 0.45))
            metal.buf[(y * 64 + x) * 4:(y * 64 + x) * 4 + 4] = bytes([
                max(0, min(255, 42 + streak + d)),
                max(0, min(255, 44 + streak + d)),
                max(0, min(255, 56 + streak + d)),
                255,
            ])
            g_shimmer = int(28 * math.sin(x * 0.25 + y * 0.15))
            gold.buf[(y * 64 + x) * 4:(y * 64 + x) * 4 + 4] = bytes([
                max(0, min(255, 208 + g_shimmer)),
                max(0, min(255, 166 + g_shimmer)),
                max(0, min(255, 76 + g_shimmer // 2)),
                255,
            ])
    write_png(tex_dir / "dark_metal_brushed.png", 64, 64, metal.buf)
    write_png(tex_dir / "royal_gold_trim.png", 64, 64, gold.buf)
    return len(ui_svgs), len(fx_colors) + 2


# ──────────────────── Validation ────────────────────

def validate_glb(raw: bytes) -> dict:
    assert len(raw) >= 28, "GLB too short"
    magic, version, length = struct.unpack_from("<III", raw, 0)
    assert magic == 0x46546C67, "Bad GLB magic"
    assert version == 2, f"Bad GLB version: {version}"
    assert length == len(raw), "GLB length mismatch"
    jlen, jtype = struct.unpack_from("<II", raw, 12)
    assert jtype == 0x4E4F534A, "Missing JSON chunk"
    doc = json.loads(raw[20:20 + jlen].decode("utf-8"))
    blen, btype = struct.unpack_from("<II", raw, 20 + jlen)
    assert btype == 0x004E4942, "Missing BIN chunk"
    assert blen == doc["buffers"][0]["byteLength"], "BIN byteLength mismatch"
    return doc


def validate_png(path: Path) -> Tuple[int, int]:
    data = path.read_bytes()
    assert data[:8] == b"\x89PNG\r\n\x1a\n", f"Bad PNG sig: {path}"
    w, h = struct.unpack_from(">II", data, 16)
    assert w > 0 and h > 0
    return w, h


def main() -> None:
    entries: List[dict] = []
    previews_by_group: Dict[str, List[CanvasRGBA]] = {}

    for spec in ALL_ASSETS:
        base = SHOP_ROOT / spec.folder
        svg_path = base / "SVG" / f"{spec.asset_id}.svg"
        png_path = base / "PNG" / f"{spec.asset_id}.png"
        glb_path = base / "GLB" / f"{spec.asset_id}.glb"
        svg_path.parent.mkdir(parents=True, exist_ok=True)
        png_path.parent.mkdir(parents=True, exist_ok=True)
        glb_path.parent.mkdir(parents=True, exist_ok=True)

        svg_text = make_svg(spec)
        svg_path.write_text(svg_text, encoding="utf-8")
        ET.fromstring(svg_text)  # validate XML

        canvas = render_png_preview(spec, size=192)
        write_png(png_path, canvas.w, canvas.h, canvas.buf)
        pw, ph = validate_png(png_path)

        glb_bytes = build_glb_bytes(spec)
        glb_path.write_bytes(glb_bytes)
        glb_doc = validate_glb(glb_bytes)

        group_key = spec.folder.split("/")[-1].lower()
        previews_by_group.setdefault(group_key, []).append(canvas)

        entries.append({
            "id": spec.asset_id,
            "folder": spec.folder,
            "kind": spec.kind,
            "rarity": spec.rarity,
            "svg": str(svg_path.relative_to(ROOT)),
            "svg_bytes": svg_path.stat().st_size,
            "png": str(png_path.relative_to(ROOT)),
            "png_size": f"{pw}x{ph}",
            "png_bytes": png_path.stat().st_size,
            "glb": str(glb_path.relative_to(ROOT)),
            "glb_bytes": len(glb_bytes),
            "glb_primitives": len(glb_doc["meshes"][0]["primitives"]),
        })

    # Contact-sheet previews
    preview_dir = SHOP_ROOT / "Previews"
    preview_dir.mkdir(parents=True, exist_ok=True)
    for group_key, canvases in previews_by_group.items():
        cols = min(4, len(canvases))
        rows = (len(canvases) + cols - 1) // cols
        cell = 192
        sheet = CanvasRGBA(cols * cell, rows * cell, (10, 6, 20, 255))
        for idx, cv in enumerate(canvases):
            sheet.blit(cv, (idx % cols) * cell, (idx // cols) * cell)
        p_out = preview_dir / f"{group_key}_preview.png"
        write_png(p_out, sheet.w, sheet.h, sheet.buf)
        validate_png(p_out)

    ui_count, fx_tex_count = generate_ui_and_effects()
    manifest = {
        "schemaVersion": 1,
        "totalCatalogAssets": len(entries),
        "counts": {
            "swords": sum(1 for a in ALL_ASSETS if a.folder == "Weapons/Swords"),
            "daggers": sum(1 for a in ALL_ASSETS if a.folder == "Weapons/Daggers"),
            "axes": sum(1 for a in ALL_ASSETS if a.folder == "Weapons/Axes"),
            "shields": sum(1 for a in ALL_ASSETS if a.folder == "Equipment/Shields"),
            "items": sum(1 for a in ALL_ASSETS if a.folder == "Items"),
            "ui_icons_svg": ui_count,
            "effects_and_textures": fx_tex_count,
            "preview_sheets": len(previews_by_group),
        },
        "webpGenerated": False,
        "webpNote": "cwebp and Pillow are not installed in this container; transparent RGBA PNGs and SVGs are generated instead.",
        "assets": entries,
    }
    manifest_path = SHOP_ROOT / "manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    total_bytes = sum(e["svg_bytes"] + e["png_bytes"] + e["glb_bytes"] for e in entries)
    print(f"GENERATED & VALIDATED {len(entries)} shop catalog assets ({len(entries)*3} SVG+PNG+GLB files, {total_bytes:,} bytes)")
    print(f"COUNTS: {json.dumps(manifest['counts'])}")
    print(f"WEBP: skipped (no Pillow / cwebp in container)")


if __name__ == "__main__":
    main()
