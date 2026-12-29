#!/usr/bin/env python3
"""
Pure-Python PBR PNG Texture Generator for LORD OF SHADOW Characters.
Zero external dependencies (uses only stdlib struct, zlib, math).
Generates BaseColor, Normal, Roughness, Metallic, AO, Emissive, and Opacity maps.
"""
from __future__ import annotations

import math
import struct
import zlib
from pathlib import Path
from typing import Callable, Dict, List, Tuple

RGB = Tuple[int, int, int]
RGBA = Tuple[int, int, int, int]


def write_png_rgba(path: Path, width: int, height: int, pixels: bytearray) -> bytes:
    """Write RGBA bytearray (len == width*height*4) to a valid PNG file and return bytes."""
    raw = bytearray()
    stride = width * 4
    for y in range(height):
        raw.append(0)  # filter type None
        row_start = y * stride
        raw.extend(pixels[row_start:row_start + stride])

    def chunk(ctype: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", zlib.crc32(ctype + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png_bytes = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", zlib.compress(bytes(raw), level=6))
        + chunk(b"IEND", b"")
    )
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png_bytes)
    return png_bytes


def clamp01(v: float) -> float:
    return 0.0 if v < 0.0 else (1.0 if v > 1.0 else v)


def lerp(a: float, b: float, t: float) -> float:
    return a + (b - a) * t


def _hash2(x: int, y: int, seed: int) -> float:
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def value_noise(u: float, v: float, freq: float, seed: int) -> float:
    x = u * freq
    y = v * freq
    ix = int(math.floor(x))
    iy = int(math.floor(y))
    fx = x - ix
    fy = y - iy
    sx = fx * fx * (3.0 - 2.0 * fx)
    sy = fy * fy * (3.0 - 2.0 * fy)
    per = max(1, int(freq))
    a = _hash2(ix % per, iy % per, seed)
    b = _hash2((ix + 1) % per, iy % per, seed)
    c = _hash2(ix % per, (iy + 1) % per, seed)
    d = _hash2((ix + 1) % per, (iy + 1) % per, seed)
    return lerp(lerp(a, b, sx), lerp(c, d, sx), sy)


def fbm(u: float, v: float, base_freq: float, octaves: int, seed: int) -> float:
    total = 0.0
    amp = 0.5
    norm = 0.0
    freq = base_freq
    for i in range(octaves):
        total += value_noise(u, v, freq, seed + i * 31) * amp
        norm += amp
        amp *= 0.5
        freq *= 2.0
    return total / max(norm, 1e-6)


def generate_material_maps(
    out_dir: Path,
    prefix: str,
    size: int,
    base_rgb: RGB,
    accent_rgb: RGB,
    emissive_rgb: RGB,
    metallic_val: float,
    roughness_val: float,
    pattern: str,
    seed: int = 1,
    has_opacity: bool = False,
) -> Dict[str, Path]:
    """Generate a cohesive PBR texture set (albedo, normal, metallic-roughness, ao, emissive, optional opacity)."""
    n_px = size * size * 4
    albedo = bytearray(n_px)
    normal = bytearray(n_px)
    rough = bytearray(n_px)
    metal = bytearray(n_px)
    mr_gltf = bytearray(n_px)  # glTF packed G=roughness, B=metallic
    ao = bytearray(n_px)
    emissive = bytearray(n_px)
    opacity = bytearray(n_px) if has_opacity else None

    heights = [0.0] * (size * size)
    inv = 1.0 / size

    for y in range(size):
        v = y * inv
        for x in range(size):
            u = x * inv
            idx = y * size + x
            p = idx * 4
            noise = fbm(u, v, 8.0, 3, seed)
            fine = fbm(u, v, 24.0, 2, seed + 17)

            blend = 0.0
            h = noise * 0.5
            r_local = roughness_val
            m_local = metallic_val
            ao_local = 0.78 + 0.22 * noise
            em_str = 0.0
            op_val = 1.0

            if pattern == "skin":
                # Subtle subsurface micro-pore & warm blush variation
                pore = math.sin(u * 60.0 * math.pi) * math.sin(v * 60.0 * math.pi) * 0.04
                blend = clamp01(0.18 * noise + 0.10 * fine)
                h = 0.5 + pore + 0.06 * fine
                r_local = clamp01(roughness_val + (fine - 0.5) * 0.10)
                ao_local = 0.85 + 0.15 * noise
            elif pattern == "hair":
                # Directional anisotropic hair strands
                strand = 0.5 + 0.5 * math.sin((u * 42.0 + fbm(u, v, 6.0, 2, seed) * 2.2) * math.pi * 2.0)
                blend = clamp01(0.42 * strand + 0.25 * noise)
                h = strand * 0.7 + fine * 0.3
                r_local = clamp01(roughness_val + (1.0 - strand) * 0.18)
                ao_local = 0.62 + 0.38 * strand
            elif pattern == "armor_engraved":
                # Gothic scrollwork border & subtle riveted panel seams
                seam = 1.0 if (abs((u * 4.0) % 1.0 - 0.5) > 0.45 or abs((v * 4.0) % 1.0 - 0.5) > 0.45) else 0.0
                filigree = 1.0 if (math.sin(u * math.pi * 12.0) * math.cos(v * math.pi * 12.0) > 0.55) else 0.0
                blend = clamp01(filigree * 0.82 + seam * 0.65)
                h = 0.45 + filigree * 0.35 - seam * 0.30 + fine * 0.12
                r_local = clamp01(roughness_val - filigree * 0.14 + (1.0 - fine) * 0.10)
                m_local = clamp01(metallic_val + filigree * 0.10)
                ao_local = 0.92 - seam * 0.38
            elif pattern == "royal_fabric":
                # Woven brocade silk with delicate gold/silver embroidery diamonds
                weave = 0.5 + 0.5 * math.sin(u * 64.0 * math.pi) * math.sin(v * 64.0 * math.pi)
                diag = abs(((u * 6.0 + v * 6.0) % 1.0) - 0.5) + abs(((u * 6.0 - v * 6.0) % 1.0) - 0.5)
                emb = 1.0 if (0.43 < diag < 0.54) else 0.0
                fold = 0.5 + 0.5 * math.sin(u * math.pi * 6.0 + noise * 1.4)
                blend = clamp01(emb * 0.90 + 0.18 * noise)
                h = 0.4 + fold * 0.32 + emb * 0.22 + weave * 0.06
                r_local = clamp01(roughness_val - emb * 0.35 + (1.0 - weave) * 0.08)
                m_local = clamp01(emb * 0.85)
                ao_local = 0.68 + 0.32 * fold
                if has_opacity:
                    op_val = clamp01(0.76 + emb * 0.22 - (1.0 - v) * 0.18)
            elif pattern == "leather":
                grain = fbm(u, v, 18.0, 3, seed + 5)
                stitch = 1.0 if (abs(u - 0.08) < 0.02 or abs(u - 0.92) < 0.02) and ((int(v * 28.0) % 2) == 0) else 0.0
                blend = clamp01(stitch * 0.8 + grain * 0.25)
                h = 0.45 + grain * 0.28 + stitch * 0.20
                r_local = clamp01(roughness_val + (grain - 0.5) * 0.22)
                ao_local = 0.72 + 0.28 * grain
            elif pattern == "fur":
                tuft = 0.5 + 0.5 * math.sin((u * 26.0 + math.sin(v * 14.0)) * math.pi)
                tip = fbm(u, v, 20.0, 3, seed + 41)
                blend = clamp01(tuft * tip * 0.65)
                h = tuft * 0.65 + tip * 0.35
                r_local = clamp01(0.84 + 0.12 * (1.0 - tuft))
                ao_local = 0.48 + 0.52 * tuft
            elif pattern == "gemstone":
                dx = (u - 0.5) * 2.0
                dy = (v - 0.5) * 2.0
                facet = abs(dx) + abs(dy)
                blend = clamp01(1.0 - facet * 0.72)
                h = clamp01(1.0 - facet * 0.65)
                r_local = 0.08 + 0.08 * fine
                m_local = 0.15
                ao_local = 0.95
                em_str = clamp01(0.35 + 0.65 * (1.0 - facet * 0.65))
            else:
                blend = clamp01(noise * 0.5)
                h = noise

            heights[idx] = h

            cr = int(clamp01((base_rgb[0] * (1.0 - blend) + accent_rgb[0] * blend) / 255.0 * (0.85 + 0.25 * ao_local)) * 255.0)
            cg = int(clamp01((base_rgb[1] * (1.0 - blend) + accent_rgb[1] * blend) / 255.0 * (0.85 + 0.25 * ao_local)) * 255.0)
            cb = int(clamp01((base_rgb[2] * (1.0 - blend) + accent_rgb[2] * blend) / 255.0 * (0.85 + 0.25 * ao_local)) * 255.0)
            ca = int(op_val * 255.0)

            albedo[p:p + 4] = bytes((cr, cg, cb, ca))
            rb = int(r_local * 255.0)
            mb = int(m_local * 255.0)
            ab = int(clamp01(ao_local) * 255.0)
            rough[p:p + 4] = bytes((rb, rb, rb, 255))
            metal[p:p + 4] = bytes((mb, mb, mb, 255))
            mr_gltf[p:p + 4] = bytes((255, rb, mb, 255))
            ao[p:p + 4] = bytes((ab, ab, ab, 255))
            emissive[p:p + 4] = bytes((
                int(emissive_rgb[0] * em_str),
                int(emissive_rgb[1] * em_str),
                int(emissive_rgb[2] * em_str),
                255,
            ))
            if opacity is not None:
                opacity[p:p + 4] = bytes((ca, ca, ca, 255))

    # Derive tangent-space Normal Map from heightfield via central differences
    strength = 2.6 if pattern in ("armor_engraved", "royal_fabric", "fur") else 1.5
    for y in range(size):
        ym = (y - 1) % size
        yp = (y + 1) % size
        for x in range(size):
            xm = (x - 1) % size
            xp = (x + 1) % size
            hx = (heights[y * size + xp] - heights[y * size + xm]) * strength
            hy = (heights[yp * size + x] - heights[ym * size + x]) * strength
            nx, ny, nz = -hx, -hy, 1.0
            ln = math.sqrt(nx * nx + ny * ny + nz * nz)
            p = (y * size + x) * 4
            normal[p:p + 4] = bytes((
                int(clamp01(nx / ln * 0.5 + 0.5) * 255.0),
                int(clamp01(ny / ln * 0.5 + 0.5) * 255.0),
                int(clamp01(nz / ln * 0.5 + 0.5) * 255.0),
                255,
            ))

    maps: Dict[str, Path] = {}
    maps["basecolor"] = out_dir / f"{prefix}_basecolor.png"
    maps["normal"] = out_dir / f"{prefix}_normal.png"
    maps["roughness"] = out_dir / f"{prefix}_roughness.png"
    maps["metallic"] = out_dir / f"{prefix}_metallic.png"
    maps["metallic_roughness"] = out_dir / f"{prefix}_metallic_roughness.png"
    maps["ao"] = out_dir / f"{prefix}_ao.png"
    maps["emissive"] = out_dir / f"{prefix}_emissive.png"

    write_png_rgba(maps["basecolor"], size, size, albedo)
    write_png_rgba(maps["normal"], size, size, normal)
    write_png_rgba(maps["roughness"], size, size, rough)
    write_png_rgba(maps["metallic"], size, size, metal)
    write_png_rgba(maps["metallic_roughness"], size, size, mr_gltf)
    write_png_rgba(maps["ao"], size, size, ao)
    write_png_rgba(maps["emissive"], size, size, emissive)
    if opacity is not None:
        maps["opacity"] = out_dir / f"{prefix}_opacity.png"
        write_png_rgba(maps["opacity"], size, size, opacity)
    return maps
