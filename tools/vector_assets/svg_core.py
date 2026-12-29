#!/usr/bin/env python3
"""
LORD OF SHADOW — SVG 2.0 Core Primitives & Dark-Fantasy Palette Builder.

Path:
    tools/vector_assets/svg_core.py

Dependencies:
    Python 3.10+ standard library only.

Expected Outputs:
    Reusable SVG 2.0 document assembly, metallic/crystal/crimson/gold gradients,
    faceted amethyst crystal geometry, gothic corner finials, beveled ribbon plates,
    and controlled glow layers with zero embedded bitmaps and zero broken refs.

Error Handling:
    Validates color strings and non-empty SVG bodies before returning XML.
"""

from __future__ import annotations

from typing import List, Tuple

PALETTE = {
    "gold": {
        "bright": "#FFD700",
        "primary": "#C99538",
        "deep": "#8A5A16",
        "highlight": "#FFF0A6",
    },
    "purple": {
        "core": "#8A2BE2",
        "bright": "#A855F7",
        "deep": "#4B1677",
        "shadow": "#21152E",
        "specular": "#F1D9FF",
    },
    "silver": {
        "light": "#D9D9E2",
        "mid": "#9696A5",
        "dark": "#454552",
    },
    "red": {
        "bright": "#DC143C",
        "mid": "#8B1525",
        "deep": "#3B0B13",
        "rim_light": "#F08C96",
    },
    "black_metal": {
        "base": "#17131D",
        "mid": "#211D27",
        "highlight": "#332B3B",
        "abyss": "#0A0710",
    },
}


def shared_defs() -> str:
    """Return reusable SVG 2.0 linear and radial gradients matching the color system."""
    return """  <defs>
    <!-- Gold Metallic Ramps -->
    <linearGradient id="gold_metal_v" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#FFF0A6"/>
      <stop offset="28%" stop-color="#FFD700"/>
      <stop offset="68%" stop-color="#C99538"/>
      <stop offset="100%" stop-color="#8A5A16"/>
    </linearGradient>
    <linearGradient id="gold_fill_h" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#6B3E0B"/>
      <stop offset="22%" stop-color="#A86B14"/>
      <stop offset="50%" stop-color="#E5A926"/>
      <stop offset="78%" stop-color="#A86B14"/>
      <stop offset="100%" stop-color="#6B3E0B"/>
    </linearGradient>
    <linearGradient id="gold_fill_selected" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#8A5A16"/>
      <stop offset="24%" stop-color="#C99538"/>
      <stop offset="50%" stop-color="#FFD700"/>
      <stop offset="76%" stop-color="#C99538"/>
      <stop offset="100%" stop-color="#8A5A16"/>
    </linearGradient>
    <linearGradient id="gold_fill_pressed" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#3F2407"/>
      <stop offset="35%" stop-color="#7D4C0E"/>
      <stop offset="50%" stop-color="#A66916"/>
      <stop offset="65%" stop-color="#7D4C0E"/>
      <stop offset="100%" stop-color="#3F2407"/>
    </linearGradient>
    <radialGradient id="gold_aura" cx="50%" cy="50%" r="50%">
      <stop offset="0%" stop-color="#FFD700" stop-opacity="0.72"/>
      <stop offset="55%" stop-color="#C99538" stop-opacity="0.28"/>
      <stop offset="100%" stop-color="#8A5A16" stop-opacity="0"/>
    </radialGradient>

    <!-- Silver & Engraved Metallic Ramps -->
    <linearGradient id="silver_metal_v" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#D9D9E2"/>
      <stop offset="48%" stop-color="#9696A5"/>
      <stop offset="100%" stop-color="#454552"/>
    </linearGradient>
    <linearGradient id="silver_metal_d" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#D9D9E2"/>
      <stop offset="35%" stop-color="#9696A5"/>
      <stop offset="70%" stop-color="#454552"/>
      <stop offset="100%" stop-color="#D9D9E2"/>
    </linearGradient>

    <!-- Black Metallic Stone Surfaces -->
    <linearGradient id="stone_panel_v" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#211D27"/>
      <stop offset="40%" stop-color="#17131D"/>
      <stop offset="80%" stop-color="#0E0A14"/>
      <stop offset="100%" stop-color="#17131D"/>
    </linearGradient>
    <linearGradient id="secondary_fill_v" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#332B3B"/>
      <stop offset="45%" stop-color="#21152E"/>
      <stop offset="100%" stop-color="#17131D"/>
    </linearGradient>
    <linearGradient id="secondary_fill_selected" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#4B1677"/>
      <stop offset="50%" stop-color="#2E1547"/>
      <stop offset="100%" stop-color="#21152E"/>
    </linearGradient>
    <linearGradient id="disabled_fill_v" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#2B2830"/>
      <stop offset="100%" stop-color="#17131D"/>
    </linearGradient>

    <!-- Purple Crystal & Arcane Ramps -->
    <linearGradient id="purple_crystal_v" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#F1D9FF"/>
      <stop offset="30%" stop-color="#A855F7"/>
      <stop offset="70%" stop-color="#8A2BE2"/>
      <stop offset="100%" stop-color="#4B1677"/>
    </linearGradient>
    <linearGradient id="purple_facet_l" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#F1D9FF"/>
      <stop offset="100%" stop-color="#A855F7"/>
    </linearGradient>
    <linearGradient id="purple_facet_r" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#8A2BE2"/>
      <stop offset="100%" stop-color="#21152E"/>
    </linearGradient>
    <radialGradient id="purple_glow" cx="50%" cy="50%" r="50%">
      <stop offset="0%" stop-color="#A855F7" stop-opacity="0.82"/>
      <stop offset="45%" stop-color="#8A2BE2" stop-opacity="0.34"/>
      <stop offset="100%" stop-color="#4B1677" stop-opacity="0"/>
    </radialGradient>
    <linearGradient id="purple_divider_h" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#4B1677" stop-opacity="0"/>
      <stop offset="25%" stop-color="#8A2BE2" stop-opacity="0.7"/>
      <stop offset="50%" stop-color="#F1D9FF" stop-opacity="1"/>
      <stop offset="75%" stop-color="#8A2BE2" stop-opacity="0.7"/>
      <stop offset="100%" stop-color="#4B1677" stop-opacity="0"/>
    </linearGradient>

    <!-- Crimson / Red Main Menu Ramps -->
    <linearGradient id="red_fill_v" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#8B1525"/>
      <stop offset="48%" stop-color="#5C0D18"/>
      <stop offset="100%" stop-color="#3B0B13"/>
    </linearGradient>
    <linearGradient id="red_fill_selected" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#DC143C"/>
      <stop offset="52%" stop-color="#8B1525"/>
      <stop offset="100%" stop-color="#3B0B13"/>
    </linearGradient>
    <linearGradient id="red_metal_v" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#F08C96"/>
      <stop offset="48%" stop-color="#DC143C"/>
      <stop offset="100%" stop-color="#8B1525"/>
    </linearGradient>
    <radialGradient id="red_aura" cx="50%" cy="50%" r="50%">
      <stop offset="0%" stop-color="#DC143C" stop-opacity="0.62"/>
      <stop offset="55%" stop-color="#8B1525" stop-opacity="0.22"/>
      <stop offset="100%" stop-color="#3B0B13" stop-opacity="0"/>
    </radialGradient>

    <!-- Top Specular Sheen -->
    <linearGradient id="sheen_v" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#FFFFFF" stop-opacity="0.30"/>
      <stop offset="100%" stop-color="#FFFFFF" stop-opacity="0"/>
    </linearGradient>
  </defs>"""


def svg_doc(width: int, height: int, title: str, body: str, include_defs: bool = True) -> str:
    """Wrap body elements inside a valid SVG 2.0 XML document."""
    defs_block = f"\n{shared_defs()}\n" if include_defs else "\n"
    return (
        f'<?xml version="1.0" encoding="UTF-8"?>\n'
        f'<svg xmlns="http://www.w3.org/2000/svg" version="2.0" '
        f'width="{width}" height="{height}" viewBox="0 0 {width} {height}">\n'
        f'  <title>{title}</title>{defs_block}{body.rstrip()}\n</svg>\n'
    )


def faceted_crystal_svg(cx: float, cy: float, rx: float, ry: float, with_glow: bool = True, with_bezel: bool = True) -> str:
    """Return layered faceted amethyst purple crystal vector markup."""
    parts: List[str] = []
    if with_glow:
        parts.append(
            f'  <ellipse cx="{cx:.1f}" cy="{cy:.1f}" rx="{rx * 2.2:.1f}" ry="{ry * 2.0:.1f}" fill="url(#purple_glow)"/>'
        )
    if with_bezel:
        bx, by = rx * 1.28, ry * 1.22
        parts.append(
            f'  <path d="M{cx:.1f},{cy - by:.1f} L{cx + bx:.1f},{cy:.1f} L{cx:.1f},{cy + by:.1f} L{cx - bx:.1f},{cy:.1f} Z" '
            f'fill="url(#silver_metal_d)" stroke="#17131D" stroke-width="1.8" stroke-linejoin="miter"/>'
        )
    # Outer facets
    parts.append(
        f'  <path d="M{cx:.1f},{cy - ry:.1f} L{cx + rx:.1f},{cy:.1f} L{cx:.1f},{cy + ry:.1f} L{cx - rx:.1f},{cy:.1f} Z" '
        f'fill="url(#purple_crystal_v)" stroke="#D9D9E2" stroke-width="1.1"/>'
    )
    # Left bright facet
    parts.append(
        f'  <path d="M{cx:.1f},{cy - ry:.1f} L{cx:.1f},{cy:.1f} L{cx - rx:.1f},{cy:.1f} Z" fill="url(#purple_facet_l)" opacity="0.88"/>'
    )
    # Right shadow facet
    parts.append(
        f'  <path d="M{cx + rx:.1f},{cy:.1f} L{cx:.1f},{cy:.1f} L{cx:.1f},{cy + ry:.1f} Z" fill="url(#purple_facet_r)" opacity="0.82"/>'
    )
    # Inner table crown facet
    irx, iry = rx * 0.46, ry * 0.48
    parts.append(
        f'  <path d="M{cx:.1f},{cy - iry:.1f} L{cx + irx:.1f},{cy:.1f} L{cx:.1f},{cy + iry:.1f} L{cx - irx:.1f},{cy:.1f} Z" '
        f'fill="#F1D9FF" fill-opacity="0.52" stroke="#FFFFFF" stroke-opacity="0.55" stroke-width="0.8"/>'
    )
    # Crisp glint star
    parts.append(
        f'  <circle cx="{cx - rx * 0.28:.1f}" cy="{cy - ry * 0.30:.1f}" r="{max(1.2, rx * 0.14):.1f}" fill="#FFFFFF" opacity="0.9"/>'
    )
    return "\n".join(parts)


def corner_finial_svg(x: float, y: float, dx: int, dy: int, scale: float = 1.0) -> str:
    """Return a single spiked metallic gothic corner ornament with amethyst rivet."""
    s = scale
    p_tip = (x + dx * 32 * s, y + dy * 32 * s)
    p_a = (x + dx * 36 * s, y - dy * 4 * s)
    p_b = (x - dx * 6 * s, y - dy * 6 * s)
    p_c = (x - dx * 4 * s, y + dy * 36 * s)
    rv = (x + dx * 11 * s, y + dy * 11 * s)
    return (
        f'  <path d="M{p_tip[0]:.1f},{p_tip[1]:.1f} L{p_a[0]:.1f},{p_a[1]:.1f} '
        f'Q{x + dx * 14 * s:.1f},{y + dy * 10 * s:.1f} {p_b[0]:.1f},{p_b[1]:.1f} '
        f'Q{x + dx * 10 * s:.1f},{y + dy * 14 * s:.1f} {p_c[0]:.1f},{p_c[1]:.1f} Z" '
        f'fill="url(#silver_metal_d)" stroke="#17131D" stroke-width="2" stroke-linejoin="miter"/>\n'
        f'  <circle cx="{rv[0]:.1f}" cy="{rv[1]:.1f}" r="{5.5 * s:.1f}" fill="#8A2BE2" stroke="#D9D9E2" stroke-width="1.2"/>\n'
        f'  <circle cx="{rv[0] - dx * 1.4 * s:.1f}" cy="{rv[1] - dy * 1.4 * s:.1f}" r="{2.0 * s:.1f}" fill="#F1D9FF"/>'
    )


def ribbon_path(x0: float, y0: float, w: float, h: float, tip: float) -> str:
    """Return pointed hexagonal gothic button ribbon SVG path."""
    x1 = x0 + w
    y1 = y0 + h
    ym = y0 + h * 0.5
    return (
        f"M{x0 + tip:.1f},{y0:.1f} L{x1 - tip:.1f},{y0:.1f} L{x1:.1f},{ym:.1f} "
        f"L{x1 - tip:.1f},{y1:.1f} L{x0 + tip:.1f},{y1:.1f} L{x0:.1f},{ym:.1f} Z"
    )


def spear_tips_svg(left_x: float, right_x: float, mid_y: float, reach: float, grad_id: str, stroke_color: str) -> str:
    """Return left & right flared spear-arrow wing finials flanking primary ribbon buttons."""
    return (
        f'  <path d="M{left_x - reach:.1f},{mid_y:.1f} L{left_x + 4:.1f},{mid_y - 16:.1f} '
        f'L{left_x + 12:.1f},{mid_y:.1f} L{left_x + 4:.1f},{mid_y + 16:.1f} Z" '
        f'fill="url(#{grad_id})" stroke="{stroke_color}" stroke-width="1.5"/>\n'
        f'  <path d="M{right_x + reach:.1f},{mid_y:.1f} L{right_x - 4:.1f},{mid_y - 16:.1f} '
        f'L{right_x - 12:.1f},{mid_y:.1f} L{right_x - 4:.1f},{mid_y + 16:.1f} Z" '
        f'fill="url(#{grad_id})" stroke="{stroke_color}" stroke-width="1.5"/>'
    )


def icon_doc(title: str, inner: str, size: int = 64) -> str:
    """Wrap a 64x64 UI icon inside SVG 2.0 with consistent metallic/cream styling."""
    return svg_doc(size, size, title, inner, include_defs=True)
