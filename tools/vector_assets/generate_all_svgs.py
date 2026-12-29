#!/usr/bin/env python3
"""
LORD OF SHADOW — Complete 74-File SVG 2.0 Dark-Fantasy Vector Asset Generator.

Path:
    tools/vector_assets/generate_all_svgs.py

Usage:
    python3 tools/vector_assets/generate_all_svgs.py

Dependencies:
    Python 3.10+ standard library + tools/vector_assets/svg_core.py.

Expected Outputs:
    Generates all 74 editable SVG 2.0 vector assets under:
      LORD_OF_SHADOW_VECTOR_ASSETS/SVG/
        frames/ (10)
        crystals/ (9)
        buttons/{resume,secondary,main_menu,states}/ (23)
        icons/{navigation,game,audio,fantasy}/ (26)
        branding/ (6)

Error Handling:
    Fails explicitly on write or XML assembly errors; never embeds bitmaps.
"""

from __future__ import annotations

import sys
from pathlib import Path
from typing import Dict, List

SCRIPT_DIR = Path(__file__).resolve().parent
ROOT = SCRIPT_DIR.parent.parent
sys.path.insert(0, str(SCRIPT_DIR))

import svg_core as sc

OUT_ROOT = ROOT / "LORD_OF_SHADOW_VECTOR_ASSETS" / "SVG"


def write_svg(rel_path: str, content: str, registry: List[Dict[str, str]]) -> None:
    target = OUT_ROOT / rel_path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(content, encoding="utf-8")
    registry.append({"path": str(target.relative_to(ROOT)).replace("\\", "/"), "category": rel_path.split("/")[0]})


def _outer_frame_path() -> str:
    return (
        "M158,64 L196,42 L260,26 L324,42 L362,64 "
        "L436,64 L468,96 L468,266 L480,288 L468,310 "
        "L468,584 L436,616 L322,616 L260,650 L198,616 "
        "L84,616 L52,584 L52,310 L40,288 L52,266 "
        "L52,96 L84,64 Z"
    )


def generate_frames(reg: List[Dict[str, str]]) -> None:
    fp = _outer_frame_path()
    # 1. pause_outer_frame.svg
    write_svg(
        "frames/pause_outer_frame.svg",
        sc.svg_doc(
            520,
            680,
            "Lord of Shadow Pause Outer Frame",
            f'''  <path d="{fp}" fill="#0A0710" fill-opacity="0.72" transform="translate(0,8)"/>
  <path d="{fp}" fill="url(#stone_panel_v)" stroke="url(#silver_metal_d)" stroke-width="9" stroke-linejoin="miter"/>
  <path d="{fp}" fill="none" stroke="#17131D" stroke-width="3"/>
  <path d="M168,78 L202,58 L260,44 L318,58 L352,78 L428,78 L454,104 L454,576 L428,602 L314,602 L260,632 L206,602 L92,602 L66,576 L66,104 L92,78 Z" fill="none" stroke="#9696A5" stroke-opacity="0.6" stroke-width="1.8"/>
{sc.corner_finial_svg(60, 72, -1, -1, 0.85)}
{sc.corner_finial_svg(460, 72, 1, -1, 0.85)}
{sc.corner_finial_svg(60, 608, -1, 1, 0.85)}
{sc.corner_finial_svg(460, 608, 1, 1, 0.85)}
{sc.faceted_crystal_svg(260, 32, 16, 20, with_glow=True, with_bezel=True)}
{sc.faceted_crystal_svg(260, 636, 15, 19, with_glow=True, with_bezel=True)}''',
        ),
        reg,
    )

    # 2. pause_inner_frame.svg
    write_svg(
        "frames/pause_inner_frame.svg",
        sc.svg_doc(
            440,
            560,
            "Lord of Shadow Pause Inner Frame",
            '''  <rect x="18" y="18" width="404" height="524" rx="18" fill="none" stroke="url(#silver_metal_v)" stroke-width="3"/>
  <rect x="28" y="28" width="384" height="504" rx="13" fill="none" stroke="#8A2BE2" stroke-opacity="0.48" stroke-width="1.4"/>
  <path d="M18,56 L56,18 M384,18 L422,56 M18,504 L56,542 M384,542 L422,504" stroke="#D9D9E2" stroke-width="2" stroke-linecap="round"/>
  <circle cx="38" cy="38" r="4" fill="#A855F7"/>
  <circle cx="402" cy="38" r="4" fill="#A855F7"/>
  <circle cx="38" cy="522" r="4" fill="#A855F7"/>
  <circle cx="402" cy="522" r="4" fill="#A855F7"/>''',
        ),
        reg,
    )

    # 3. pause_header_frame.svg
    write_svg(
        "frames/pause_header_frame.svg",
        sc.svg_doc(
            420,
            110,
            "Lord of Shadow Pause Header Arch Frame",
            f'''  <path d="M24,84 L82,50 Q210,10 338,50 L396,84 L366,94 L54,94 Z" fill="url(#stone_panel_v)" stroke="url(#silver_metal_v)" stroke-width="4"/>
  <path d="M62,88 Q210,36 358,88" fill="none" stroke="url(#gold_metal_v)" stroke-width="2" stroke-opacity="0.7"/>
  <path d="M24,84 L62,72 L52,92 Z M396,84 L358,72 L368,92 Z" fill="url(#silver_metal_d)"/>
{sc.faceted_crystal_svg(210, 34, 14, 18, with_glow=True, with_bezel=True)}''',
        ),
        reg,
    )

    # 4. pause_footer_frame.svg
    write_svg(
        "frames/pause_footer_frame.svg",
        sc.svg_doc(
            420,
            100,
            "Lord of Shadow Pause Footer Crest Frame",
            f'''  <path d="M26,22 L152,22 L210,72 L268,22 L394,22 L366,40 L210,88 L54,40 Z" fill="url(#stone_panel_v)" stroke="url(#silver_metal_v)" stroke-width="4"/>
  <path d="M126,30 Q168,18 210,56 Q252,18 294,30" fill="none" stroke="#D9D9E2" stroke-width="1.8" opacity="0.75"/>
{sc.faceted_crystal_svg(210, 56, 13, 17, with_glow=True, with_bezel=True)}''',
        ),
        reg,
    )

    # 5. pause_corner_ornaments.svg
    write_svg(
        "frames/pause_corner_ornaments.svg",
        sc.svg_doc(
            260,
            260,
            "Lord of Shadow Gothic Corner Ornaments Set",
            f'''{sc.corner_finial_svg(44, 44, -1, -1, 1.0)}
{sc.corner_finial_svg(216, 44, 1, -1, 1.0)}
{sc.corner_finial_svg(44, 216, -1, 1, 1.0)}
{sc.corner_finial_svg(216, 216, 1, 1, 1.0)}''',
        ),
        reg,
    )

    # 6. pause_side_ornaments.svg
    write_svg(
        "frames/pause_side_ornaments.svg",
        sc.svg_doc(
            180,
            400,
            "Lord of Shadow Gothic Side Ornaments",
            '''  <path d="M40,20 L54,140 L76,200 L54,260 L40,380 L28,260 L12,200 L28,140 Z" fill="url(#silver_metal_v)" stroke="#17131D" stroke-width="2"/>
  <path d="M140,20 L152,140 L168,200 L152,260 L140,380 L126,260 L104,200 L126,140 Z" fill="url(#silver_metal_v)" stroke="#17131D" stroke-width="2"/>
  <circle cx="42" cy="200" r="8" fill="#8A2BE2" stroke="#D9D9E2" stroke-width="1.5"/>
  <circle cx="138" cy="200" r="8" fill="#8A2BE2" stroke="#D9D9E2" stroke-width="1.5"/>''',
        ),
        reg,
    )

    # 7. pause_top_ornament.svg
    write_svg(
        "frames/pause_top_ornament.svg",
        sc.svg_doc(
            320,
            120,
            "Lord of Shadow Top Crown Ornament",
            f'''  <path d="M22,86 Q88,68 124,42 L160,14 L196,42 Q232,68 298,86 L262,92 Q212,72 160,96 Q108,72 58,92 Z" fill="url(#silver_metal_d)" stroke="#17131D" stroke-width="2.5"/>
  <path d="M62,74 Q112,56 140,34 M258,74 Q208,56 180,34" fill="none" stroke="url(#gold_metal_v)" stroke-width="2"/>
{sc.faceted_crystal_svg(160, 52, 16, 22, with_glow=True, with_bezel=True)}''',
        ),
        reg,
    )

    # 8. pause_bottom_ornament.svg
    write_svg(
        "frames/pause_bottom_ornament.svg",
        sc.svg_doc(
            320,
            120,
            "Lord of Shadow Bottom Spire Ornament",
            f'''  <path d="M22,34 Q88,52 124,78 L160,108 L196,78 Q232,52 298,34 L262,28 Q212,48 160,24 Q108,48 58,28 Z" fill="url(#silver_metal_d)" stroke="#17131D" stroke-width="2.5"/>
  <path d="M66,46 Q112,64 140,86 M254,46 Q208,64 180,86" fill="none" stroke="#D9D9E2" stroke-width="1.6" opacity="0.8"/>
{sc.faceted_crystal_svg(160, 62, 15, 20, with_glow=True, with_bezel=True)}''',
        ),
        reg,
    )

    # 9. pause_divider.svg
    write_svg(
        "frames/pause_divider.svg",
        sc.svg_doc(
            420,
            40,
            "Lord of Shadow Glowing Purple Divider",
            '''  <ellipse cx="210" cy="20" rx="168" ry="12" fill="url(#purple_glow)" opacity="0.65"/>
  <rect x="16" y="18.2" width="388" height="3.6" rx="1.8" fill="url(#purple_divider_h)"/>
  <path d="M210,4 L234,20 L210,36 L186,20 Z" fill="url(#purple_crystal_v)" stroke="#D9D9E2" stroke-width="1.6"/>
  <path d="M210,10 L220,20 L210,30 L200,20 Z" fill="#F1D9FF" opacity="0.7"/>
  <path d="M138,20 L158,14 L158,26 Z M282,20 L262,14 L262,26 Z" fill="url(#silver_metal_v)"/>''',
        ),
        reg,
    )

    # 10. pause_decorative_borders.svg
    write_svg(
        "frames/pause_decorative_borders.svg",
        sc.svg_doc(
            480,
            240,
            "Lord of Shadow Decorative Gothic Borders",
            '''  <path d="M24,42 H456 M24,52 H456" stroke="url(#gold_metal_v)" stroke-width="2.4"/>
  <path d="M24,47 H456" stroke="#8A2BE2" stroke-width="1.2" stroke-dasharray="14 8"/>
  <path d="M24,188 H456 M24,198 H456" stroke="url(#silver_metal_v)" stroke-width="2.4"/>
  <path d="M120,47 L134,34 L148,47 L134,60 Z M240,47 L254,34 L268,47 L254,60 Z M360,47 L374,34 L388,47 L374,60 Z" fill="url(#purple_crystal_v)" stroke="#D9D9E2" stroke-width="1.2"/>
  <path d="M120,193 L134,180 L148,193 L134,206 Z M240,193 L254,180 L268,193 L254,206 Z M360,193 L374,180 L388,193 L374,206 Z" fill="url(#gold_metal_v)" stroke="#17131D" stroke-width="1.2"/>''',
        ),
        reg,
    )


def generate_crystals(reg: List[Dict[str, str]]) -> None:
    write_svg("crystals/crystal_top.svg", sc.svg_doc(140, 140, "Top Crown Purple Crystal", sc.faceted_crystal_svg(70, 70, 26, 36, True, True)), reg)
    write_svg("crystals/crystal_bottom.svg", sc.svg_doc(140, 140, "Bottom Spire Purple Crystal", sc.faceted_crystal_svg(70, 70, 24, 34, True, True)), reg)
    write_svg("crystals/crystal_small.svg", sc.svg_doc(64, 64, "Small Purple Crystal", sc.faceted_crystal_svg(32, 32, 12, 16, True, False)), reg)
    write_svg("crystals/crystal_large.svg", sc.svg_doc(240, 280, "Large Faceted Amethyst Crystal", sc.faceted_crystal_svg(120, 140, 56, 86, True, True)), reg)
    write_svg(
        "crystals/crystal_glow.svg",
        sc.svg_doc(
            200,
            200,
            "Controlled Purple Crystal Glow",
            '''  <circle cx="100" cy="100" r="92" fill="url(#purple_glow)"/>
  <circle cx="100" cy="100" r="46" fill="#A855F7" fill-opacity="0.35"/>
  <circle cx="100" cy="100" r="18" fill="#F1D9FF" fill-opacity="0.72"/>''',
        ),
        reg,
    )
    write_svg(
        "crystals/crystal_facets.svg",
        sc.svg_doc(
            200,
            220,
            "Purple Crystal Facet Wireframe",
            '''  <path d="M100,18 L158,110 L100,202 L42,110 Z" fill="url(#purple_crystal_v)" stroke="#F1D9FF" stroke-width="2"/>
  <path d="M100,18 L100,202 M42,110 L158,110 M100,18 L74,110 L100,202 L126,110 Z" fill="none" stroke="#FFFFFF" stroke-opacity="0.65" stroke-width="1.3"/>
  <path d="M100,56 L128,110 L100,164 L72,110 Z" fill="#F1D9FF" fill-opacity="0.45"/>''',
        ),
        reg,
    )
    write_svg(
        "crystals/crystal_magical_energy.svg",
        sc.svg_doc(
            240,
            320,
            "Magical Purple Flame Energy Wisps",
            '''  <path d="M120,300 C40,240 198,176 92,98 C56,72 86,34 120,18 C156,64 114,122 162,174 C198,214 166,272 120,300 Z" fill="url(#purple_glow)" opacity="0.88"/>
  <path d="M88,284 C52,226 112,188 76,120" fill="none" stroke="#A855F7" stroke-width="7" stroke-linecap="round" opacity="0.72"/>
  <path d="M154,282 C194,220 132,172 166,102" fill="none" stroke="#8A2BE2" stroke-width="6" stroke-linecap="round" opacity="0.68"/>
  <path d="M120,256 C96,204 144,162 118,86" fill="none" stroke="#F1D9FF" stroke-width="2.5" stroke-linecap="round" opacity="0.8"/>''',
        ),
        reg,
    )
    write_svg(
        "crystals/crystal_particles.svg",
        sc.svg_doc(
            220,
            220,
            "Arcane Purple Crystal Particles",
            '''  <circle cx="44" cy="148" r="5" fill="#A855F7" opacity="0.85"/>
  <circle cx="72" cy="78" r="3.5" fill="#F1D9FF" opacity="0.92"/>
  <circle cx="116" cy="40" r="6" fill="#8A2BE2" opacity="0.78"/>
  <circle cx="164" cy="86" r="4" fill="#F1D9FF" opacity="0.9"/>
  <circle cx="176" cy="156" r="5.5" fill="#A855F7" opacity="0.74"/>
  <path d="M108,116 L112,102 L116,116 L130,120 L116,124 L112,138 L108,124 L94,120 Z" fill="#F1D9FF"/>
  <path d="M62,170 L64,160 L66,170 L76,172 L66,174 L64,184 L62,174 L52,172 Z" fill="#A855F7"/>
  <path d="M150,52 L152,44 L154,52 L162,54 L154,56 L152,64 L150,56 L142,54 Z" fill="#FFD700" opacity="0.75"/>''',
        ),
        reg,
    )
    write_svg(
        "crystals/crystal_ornament.svg",
        sc.svg_doc(
            260,
            120,
            "Winged Gothic Crystal Ornament",
            f'''  <path d="M24,60 Q72,22 118,56 L118,74 Q74,64 24,60 Z" fill="url(#silver_metal_v)" stroke="#17131D" stroke-width="2"/>
  <path d="M236,60 Q188,22 142,56 L142,74 Q186,64 236,60 Z" fill="url(#silver_metal_v)" stroke="#17131D" stroke-width="2"/>
{sc.faceted_crystal_svg(130, 60, 22, 30, True, True)}''',
        ),
        reg,
    )


def _button_svg(title: str, fill: str, rim: str, inner_stroke: str, glow_id: str | None, spears: bool, opacity: float = 1.0) -> str:
    outer_path = sc.ribbon_path(40, 18, 360, 68, 28)
    inner_path = sc.ribbon_path(49, 25, 342, 54, 22)
    glow = f'  <ellipse cx="220" cy="52" rx="205" ry="42" fill="url(#{glow_id})"/>\n' if glow_id else ""
    sp = sc.spear_tips_svg(44, 396, 52, 26, "gold_metal_v", "#FFF0A6") + "\n" if spears else ""
    return sc.svg_doc(
        440,
        104,
        title,
        f'''  <g opacity="{opacity:.2f}">
{glow}{sp}  <path d="{outer_path}" fill="url(#{fill})" stroke="url(#{rim})" stroke-width="4" stroke-linejoin="miter"/>
  <path d="M72,22 L368,22 L390,48 L50,48 Z" fill="url(#sheen_v)"/>
  <path d="{inner_path}" fill="none" stroke="{inner_stroke}" stroke-width="1.5" stroke-opacity="0.72"/>
  <circle cx="56" cy="52" r="2.8" fill="{inner_stroke}"/>
  <circle cx="384" cy="52" r="2.8" fill="{inner_stroke}"/>
  </g>''',
    )


def generate_buttons(reg: List[Dict[str, str]]) -> None:
    # Resume button folder
    write_svg("buttons/resume/button_resume.svg", _button_svg("Resume Button Base", "gold_fill_h", "gold_metal_v", "#FFF0A6", "gold_aura", True), reg)
    write_svg(
        "buttons/resume/button_resume_gold_frame.svg",
        sc.svg_doc(
            440,
            104,
            "Resume Button Gold Frame",
            f'''{sc.spear_tips_svg(44, 396, 52, 26, "gold_metal_v", "#FFF0A6")}
  <path d="{sc.ribbon_path(40, 18, 360, 68, 28)}" fill="none" stroke="url(#gold_metal_v)" stroke-width="5"/>
  <path d="{sc.ribbon_path(49, 25, 342, 54, 22)}" fill="none" stroke="#FFF0A6" stroke-width="1.5" opacity="0.8"/>''',
        ),
        reg,
    )
    write_svg(
        "buttons/resume/button_resume_inner.svg",
        sc.svg_doc(440, 104, "Resume Button Inner Fill", f'  <path d="{sc.ribbon_path(49, 25, 342, 54, 22)}" fill="url(#gold_fill_h)"/>'),
        reg,
    )
    write_svg(
        "buttons/resume/button_resume_glow.svg",
        sc.svg_doc(440, 104, "Resume Button Gold Glow", '  <ellipse cx="220" cy="52" rx="208" ry="44" fill="url(#gold_aura)"/>'),
        reg,
    )

    # Secondary button folder
    write_svg("buttons/secondary/button_secondary.svg", _button_svg("Secondary Gothic Button", "secondary_fill_v", "silver_metal_v", "#D9D9E2", "purple_glow", False), reg)
    write_svg(
        "buttons/secondary/button_secondary_frame.svg",
        sc.svg_doc(
            440,
            104,
            "Secondary Button Silver Frame",
            f'''  <path d="{sc.ribbon_path(40, 18, 360, 68, 28)}" fill="none" stroke="url(#silver_metal_v)" stroke-width="4"/>
  <path d="{sc.ribbon_path(49, 25, 342, 54, 22)}" fill="none" stroke="#9696A5" stroke-width="1.4" opacity="0.72"/>''',
        ),
        reg,
    )
    write_svg(
        "buttons/secondary/button_secondary_inner.svg",
        sc.svg_doc(440, 104, "Secondary Button Inner Surface", f'  <path d="{sc.ribbon_path(49, 25, 342, 54, 22)}" fill="url(#secondary_fill_v)"/>'),
        reg,
    )

    # Main Menu (crimson) button folder
    write_svg("buttons/main_menu/button_main_menu.svg", _button_svg("Main Menu Crimson Button", "red_fill_v", "red_metal_v", "#F08C96", "red_aura", False), reg)
    write_svg(
        "buttons/main_menu/button_main_menu_red_frame.svg",
        sc.svg_doc(
            440,
            104,
            "Main Menu Button Red Frame",
            f'''  <path d="{sc.ribbon_path(40, 18, 360, 68, 28)}" fill="none" stroke="url(#red_metal_v)" stroke-width="4"/>
  <path d="{sc.ribbon_path(49, 25, 342, 54, 22)}" fill="none" stroke="#F08C96" stroke-width="1.4" opacity="0.7"/>''',
        ),
        reg,
    )
    write_svg(
        "buttons/main_menu/button_main_menu_inner.svg",
        sc.svg_doc(440, 104, "Main Menu Button Inner Fill", f'  <path d="{sc.ribbon_path(49, 25, 342, 54, 22)}" fill="url(#red_fill_v)"/>'),
        reg,
    )
    write_svg(
        "buttons/main_menu/button_main_menu_glow.svg",
        sc.svg_doc(440, 104, "Main Menu Button Crimson Glow", '  <ellipse cx="220" cy="52" rx="200" ry="40" fill="url(#red_aura)"/>'),
        reg,
    )

    # States folder (12 state variants)
    write_svg("buttons/states/button_resume_normal.svg", _button_svg("Resume Normal", "gold_fill_h", "gold_metal_v", "#FFF0A6", "gold_aura", True, 1.0), reg)
    write_svg("buttons/states/button_resume_pressed.svg", _button_svg("Resume Pressed", "gold_fill_pressed", "gold_metal_v", "#C99538", None, True, 0.96), reg)
    write_svg("buttons/states/button_resume_selected.svg", _button_svg("Resume Selected", "gold_fill_selected", "gold_metal_v", "#FFFFFF", "gold_aura", True, 1.0), reg)
    write_svg("buttons/states/button_resume_disabled.svg", _button_svg("Resume Disabled", "disabled_fill_v", "silver_metal_v", "#454552", None, True, 0.55), reg)

    write_svg("buttons/states/button_secondary_normal.svg", _button_svg("Secondary Normal", "secondary_fill_v", "silver_metal_v", "#D9D9E2", None, False, 1.0), reg)
    write_svg("buttons/states/button_secondary_pressed.svg", _button_svg("Secondary Pressed", "stone_panel_v", "silver_metal_v", "#9696A5", None, False, 0.95), reg)
    write_svg("buttons/states/button_secondary_selected.svg", _button_svg("Secondary Selected", "secondary_fill_selected", "gold_metal_v", "#F1D9FF", "purple_glow", False, 1.0), reg)
    write_svg("buttons/states/button_secondary_disabled.svg", _button_svg("Secondary Disabled", "disabled_fill_v", "silver_metal_v", "#454552", None, False, 0.52), reg)

    write_svg("buttons/states/button_main_menu_normal.svg", _button_svg("Main Menu Normal", "red_fill_v", "red_metal_v", "#F08C96", None, False, 1.0), reg)
    write_svg("buttons/states/button_main_menu_pressed.svg", _button_svg("Main Menu Pressed", "red_fill_v", "red_metal_v", "#8B1525", None, False, 0.90), reg)
    write_svg("buttons/states/button_main_menu_selected.svg", _button_svg("Main Menu Selected", "red_fill_selected", "red_metal_v", "#FFFFFF", "red_aura", False, 1.0), reg)
    write_svg("buttons/states/button_main_menu_disabled.svg", _button_svg("Main Menu Disabled", "disabled_fill_v", "silver_metal_v", "#454552", None, False, 0.52), reg)


def generate_icons(reg: List[Dict[str, str]]) -> None:
    nav = {
        "icon_play": '  <path d="M20,12 C20,9.8 22.4,8.6 24.3,9.7 L49.5,29.5 C51.2,30.8 51.2,33.2 49.5,34.5 L24.3,54.3 C22.4,55.4 20,54.2 20,52 Z" fill="url(#gold_metal_v)" stroke="#17131D" stroke-width="2"/>',
        "icon_pause": '  <rect x="17" y="12" width="10" height="40" rx="2.5" fill="url(#gold_metal_v)" stroke="#17131D" stroke-width="1.8"/><rect x="37" y="12" width="10" height="40" rx="2.5" fill="url(#gold_metal_v)" stroke="#17131D" stroke-width="1.8"/>',
        "icon_resume": '  <circle cx="32" cy="32" r="22" fill="none" stroke="url(#gold_metal_v)" stroke-width="3.2"/><path d="M26,20 L44,32 L26,44 Z" fill="#FFF0A6"/>',
        "icon_close": '  <path d="M18,18 L46,46 M46,18 L18,46" stroke="url(#silver_metal_v)" stroke-width="6" stroke-linecap="round"/><circle cx="32" cy="32" r="4" fill="#A855F7"/>',
        "icon_back": '  <path d="M38,14 L18,32 L38,50 M20,32 H50" fill="none" stroke="url(#silver_metal_v)" stroke-width="5.5" stroke-linecap="round" stroke-linejoin="round"/>',
        "icon_confirm": '  <path d="M14,33 L27,46 L50,18" fill="none" stroke="url(#gold_metal_v)" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/>',
        "icon_exit": '  <path d="M14,10 H36 V54 H14 Z" fill="none" stroke="url(#red_metal_v)" stroke-width="4" stroke-linejoin="round"/><path d="M28,32 H52 M43,22 L53,32 L43,42" fill="none" stroke="#F08C96" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round"/>',
        "icon_main_menu": '  <path d="M10,30 L32,12 L54,30 M16,28 V52 H48 V28" fill="none" stroke="url(#red_metal_v)" stroke-width="4.2" stroke-linecap="round" stroke-linejoin="round"/><path d="M27,52 V38 H37 V52" fill="url(#gold_metal_v)"/>',
    }
    for name, body in nav.items():
        write_svg(f"icons/navigation/{name}.svg", sc.icon_doc(name, body), reg)

    game = {
        "icon_gamepad": '  <path d="M18,22 H46 C52,22 56,28 54,36 L52,45 C51,50 45,51 41,47 L36,42 H28 L23,47 C19,51 13,50 12,45 L10,36 C8,28 12,22 18,22 Z" fill="none" stroke="url(#silver_metal_v)" stroke-width="3.8" stroke-linejoin="round"/><path d="M21,28 V38 M16,33 H26" stroke="#FFF0A6" stroke-width="3.4" stroke-linecap="round"/><circle cx="42" cy="30" r="2.6" fill="#A855F7"/><circle cx="46" cy="35" r="2.6" fill="#FFD700"/>',
        "icon_controller": '  <rect x="8" y="20" width="48" height="24" rx="12" fill="url(#secondary_fill_v)" stroke="url(#silver_metal_v)" stroke-width="3.4"/><path d="M20,27 V37 M15,32 H25" stroke="#D9D9E2" stroke-width="3" stroke-linecap="round"/><circle cx="42" cy="29" r="2.5" fill="#A855F7"/><circle cx="47" cy="35" r="2.5" fill="#DC143C"/>',
        "icon_campaign": '  <path d="M14,14 H30 Q32,14 32,20 V52 Q24,48 14,50 Z M50,14 H34 Q32,14 32,20 V52 Q40,48 50,50 Z" fill="url(#secondary_fill_v)" stroke="url(#gold_metal_v)" stroke-width="3.2" stroke-linejoin="round"/><path d="M20,24 H28 M20,31 H28 M36,24 H44 M36,31 H44" stroke="#D9D9E2" stroke-width="2" stroke-linecap="round"/>',
        "icon_restart": '  <path d="M32,10 A22,22 0 1,1 12,41" fill="none" stroke="url(#silver_metal_v)" stroke-width="4.8" stroke-linecap="round"/><path d="M32,4 L32,17 L20,10.5 Z" fill="url(#gold_metal_v)"/><path d="M32,22 V33 L40,38" fill="none" stroke="#FFF0A6" stroke-width="3.8" stroke-linecap="round" stroke-linejoin="round"/>',
        "icon_settings": '  <circle cx="32" cy="32" r="10" fill="none" stroke="url(#silver_metal_v)" stroke-width="5"/><path d="M32,8 V16 M32,48 V56 M8,32 H16 M48,32 H56 M15,15 L21,21 M43,43 L49,49 M49,15 L43,21 M21,43 L15,49" stroke="url(#silver_metal_v)" stroke-width="5.5" stroke-linecap="round"/><circle cx="32" cy="32" r="4.5" fill="#A855F7"/>',
        "icon_inventory": '  <path d="M20,20 Q20,10 32,10 Q44,10 44,20 L48,50 Q32,56 16,50 Z" fill="url(#secondary_fill_v)" stroke="url(#gold_metal_v)" stroke-width="3.2"/><path d="M26,28 H38 V36 H26 Z" fill="url(#gold_metal_v)"/>',
        "icon_character": '  <circle cx="32" cy="21" r="10" fill="url(#silver_metal_v)" stroke="#17131D" stroke-width="1.8"/><path d="M14,52 C14,38 22,34 32,34 C42,34 50,38 50,52 Z" fill="url(#secondary_fill_v)" stroke="url(#gold_metal_v)" stroke-width="3"/>',
    }
    for name, body in game.items():
        write_svg(f"icons/game/{name}.svg", sc.icon_doc(name, body), reg)

    audio = {
        "icon_audio": '  <path d="M14,24 H24 L38,12 V52 L24,40 H14 Z" fill="url(#silver_metal_v)" stroke="#17131D" stroke-width="1.8"/><path d="M44,23 Q50,32 44,41 M50,17 Q59,32 50,47" fill="none" stroke="url(#gold_metal_v)" stroke-width="3.5" stroke-linecap="round"/>',
        "icon_volume": '  <path d="M16,24 H26 L40,12 V52 L26,40 H16 Z" fill="url(#gold_metal_v)" stroke="#17131D" stroke-width="1.8"/><path d="M46,24 Q52,32 46,40" fill="none" stroke="#FFF0A6" stroke-width="3.5" stroke-linecap="round"/>',
        "icon_volume_off": '  <path d="M12,24 H22 L36,12 V52 L22,40 H12 Z" fill="url(#silver_metal_v)" opacity="0.72"/><path d="M42,24 L54,38 M54,24 L42,38" stroke="url(#red_metal_v)" stroke-width="4.5" stroke-linecap="round"/>',
        "icon_music": '  <path d="M24,44 V18 L48,12 V38" fill="none" stroke="url(#gold_metal_v)" stroke-width="4" stroke-linejoin="round"/><circle cx="19" cy="44" r="6" fill="url(#purple_crystal_v)"/><circle cx="43" cy="38" r="6" fill="url(#purple_crystal_v)"/>',
        "icon_sound_effects": '  <path d="M10,32 H18 L24,16 L32,48 L40,22 L46,38 L54,32" fill="none" stroke="url(#purple_crystal_v)" stroke-width="4.2" stroke-linecap="round" stroke-linejoin="round"/>',
    }
    for name, body in audio.items():
        write_svg(f"icons/audio/{name}.svg", sc.icon_doc(name, body), reg)

    fantasy = {
        "icon_medieval_door": '  <path d="M18,54 V24 Q18,10 32,10 Q46,10 46,24 V54 Z" fill="url(#red_fill_v)" stroke="url(#gold_metal_v)" stroke-width="3.5"/><path d="M26,52 V24 Q26,18 32,18 Q38,18 38,24 V52" fill="none" stroke="#F08C96" stroke-width="1.6"/><circle cx="38" cy="35" r="2.8" fill="#FFD700"/>',
        "icon_purple_crystal": sc.faceted_crystal_svg(32, 32, 16, 22, with_glow=True, with_bezel=False),
        "icon_magic": '  <path d="M32,8 L36,26 L54,32 L36,38 L32,56 L28,38 L10,32 L28,26 Z" fill="url(#purple_crystal_v)" stroke="#F1D9FF" stroke-width="1.4"/><circle cx="48" cy="14" r="3" fill="#FFD700"/>',
        "icon_warning": '  <path d="M32,10 L56,52 H8 Z" fill="url(#gold_fill_h)" stroke="url(#gold_metal_v)" stroke-width="3.2" stroke-linejoin="round"/><path d="M32,25 V38" stroke="#17131D" stroke-width="4.5" stroke-linecap="round"/><circle cx="32" cy="45" r="2.8" fill="#17131D"/>',
        "icon_shield": '  <path d="M32,8 L52,16 V32 C52,44 42,52 32,56 C22,52 12,44 12,32 V16 Z" fill="url(#secondary_fill_v)" stroke="url(#silver_metal_v)" stroke-width="3.5"/><path d="M32,18 L40,32 L32,46 L24,32 Z" fill="url(#purple_crystal_v)"/>',
        "icon_sword": '  <path d="M46,10 L54,18 L24,48 L16,40 Z" fill="url(#silver_metal_v)" stroke="#17131D" stroke-width="1.6"/><path d="M12,34 L30,52" stroke="url(#gold_metal_v)" stroke-width="5" stroke-linecap="round"/><path d="M10,54 L20,44" stroke="#8A5A16" stroke-width="5" stroke-linecap="round"/><circle cx="10" cy="54" r="3.5" fill="#A855F7"/>',
    }
    for name, body in fantasy.items():
        write_svg(f"icons/fantasy/{name}.svg", sc.icon_doc(name, body), reg)


def generate_branding(reg: List[Dict[str, str]]) -> None:
    write_svg(
        "branding/lordofshadow_emblem.svg",
        sc.svg_doc(
            256,
            256,
            "Lord of Shadow Emblem",
            f'''  <circle cx="128" cy="128" r="108" fill="url(#purple_glow)" opacity="0.55"/>
  <path d="M128,22 L206,58 L194,158 L128,234 L62,158 L50,58 Z" fill="url(#stone_panel_v)" stroke="url(#gold_metal_v)" stroke-width="8" stroke-linejoin="miter"/>
  <path d="M128,42 L188,70 L178,150 L128,210 L78,150 L68,70 Z" fill="none" stroke="url(#silver_metal_v)" stroke-width="2.5"/>
  <path d="M74,64 L104,34 L128,56 L152,34 L182,64 L168,78 L128,62 L88,78 Z" fill="url(#gold_metal_v)" stroke="#17131D" stroke-width="2"/>
{sc.faceted_crystal_svg(128, 134, 34, 48, True, True)}''',
        ),
        reg,
    )
    write_svg(
        "branding/lordofshadow_symbol.svg",
        sc.svg_doc(
            256,
            256,
            "Lord of Shadow Symbol",
            f'''  <path d="M128,18 L178,128 L128,238 L78,128 Z" fill="url(#silver_metal_d)" stroke="#17131D" stroke-width="4"/>
  <path d="M36,128 L128,88 L220,128 L128,168 Z" fill="none" stroke="url(#gold_metal_v)" stroke-width="5"/>
{sc.faceted_crystal_svg(128, 128, 30, 42, True, False)}''',
        ),
        reg,
    )
    write_svg(
        "branding/lordofshadow_crystal_logo.svg",
        sc.svg_doc(
            256,
            256,
            "Lord of Shadow Crystal Logo",
            f'''  <circle cx="128" cy="128" r="112" fill="url(#purple_glow)"/>
  <path d="M40,128 Q128,26 216,128 Q128,230 40,128 Z" fill="none" stroke="url(#gold_metal_v)" stroke-width="5"/>
{sc.faceted_crystal_svg(128, 128, 48, 72, True, True)}''',
        ),
        reg,
    )
    write_svg(
        "branding/lordofshadow_gothic_emblem.svg",
        sc.svg_doc(
            256,
            256,
            "Lord of Shadow Gothic Emblem",
            f'''  <path d="M128,16 L150,54 L208,34 L188,92 L236,128 L188,164 L208,222 L150,202 L128,240 L106,202 L48,222 L68,164 L20,128 L68,92 L48,34 L106,54 Z" fill="url(#stone_panel_v)" stroke="url(#silver_metal_d)" stroke-width="5"/>
  <circle cx="128" cy="128" r="72" fill="none" stroke="url(#gold_metal_v)" stroke-width="3.5"/>
{sc.faceted_crystal_svg(128, 128, 28, 38, True, True)}''',
        ),
        reg,
    )
    write_svg(
        "branding/lordofshadow_wordmark.svg",
        sc.svg_doc(
            640,
            160,
            "Lord of Shadow Wordmark",
            '''  <rect x="18" y="18" width="604" height="124" rx="16" fill="url(#stone_panel_v)" stroke="url(#gold_metal_v)" stroke-width="3" fill-opacity="0.88"/>
  <text x="320" y="92" text-anchor="middle" font-family="Georgia, serif" font-size="48" font-weight="bold" letter-spacing="6" fill="url(#gold_metal_v)">LORD OF SHADOW</text>
  <rect x="120" y="108" width="400" height="3" fill="url(#purple_divider_h)"/>
  <text x="320" y="132" text-anchor="middle" font-family="sans-serif" font-size="16" letter-spacing="3" fill="#D9D9E2">DARK FANTASY ACTION ADVENTURE</text>''',
        ),
        reg,
    )
    write_svg(
        "branding/lordofshadow_logo.svg",
        sc.svg_doc(
            640,
            260,
            "Lord of Shadow Full Logo",
            f'''  <circle cx="320" cy="88" r="74" fill="url(#purple_glow)" opacity="0.6"/>
  <path d="M250,92 L292,50 L320,76 L348,50 L390,92 L372,108 L320,88 L268,108 Z" fill="url(#gold_metal_v)" stroke="#17131D" stroke-width="2.5"/>
{sc.faceted_crystal_svg(320, 74, 22, 30, True, True)}
  <text x="320" y="182" text-anchor="middle" font-family="Georgia, serif" font-size="52" font-weight="bold" letter-spacing="7" fill="url(#gold_metal_v)">LORD OF SHADOW</text>
  <rect x="108" y="198" width="424" height="3.5" fill="url(#purple_divider_h)"/>
  <path d="M320,188 L334,200 L320,212 L306,200 Z" fill="url(#purple_crystal_v)" stroke="#D9D9E2" stroke-width="1.2"/>
  <text x="320" y="232" text-anchor="middle" font-family="sans-serif" font-size="18" letter-spacing="4" fill="#D9D9E2">سيد الظلال</text>''',
        ),
        reg,
    )


def main() -> int:
    reg: List[Dict[str, str]] = []
    generate_frames(reg)
    generate_crystals(reg)
    generate_buttons(reg)
    generate_icons(reg)
    generate_branding(reg)
    print(f"Generated {len(reg)} SVG 2.0 assets under {OUT_ROOT.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
