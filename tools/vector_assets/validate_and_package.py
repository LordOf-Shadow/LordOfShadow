#!/usr/bin/env python3
"""
LORD OF SHADOW — SVG/ICO Validator, Manifest Writer & ZIP Packager.

Path:
    tools/vector_assets/validate_and_package.py

Usage:
    python3 tools/vector_assets/validate_and_package.py

Dependencies:
    Python 3.10+ standard library only (xml.etree, struct, hashlib, json, zipfile).

Expected Outputs:
    - LORD_OF_SHADOW_VECTOR_ASSETS/manifests/color_palette.json
    - LORD_OF_SHADOW_VECTOR_ASSETS/manifests/svg_manifest.json
    - LORD_OF_SHADOW_VECTOR_ASSETS/manifests/ico_manifest.json
    - LORD_OF_SHADOW_VECTOR_ASSETS/manifests/asset_validation_report.json
    - LORD_OF_SHADOW_VECTOR_ASSETS.zip

Error Handling:
    Reports XML, reference, bitmap-embedding, ICO header, PNG payload, and
    resolution mismatches cleanly and exits non-zero on any validation failure.
"""

from __future__ import annotations

import hashlib
import json
import re
import struct
import sys
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path
from typing import Dict, List, Set

SCRIPT_DIR = Path(__file__).resolve().parent
ROOT = SCRIPT_DIR.parent.parent
sys.path.insert(0, str(SCRIPT_DIR))

import svg_core as sc

ASSET_ROOT = ROOT / "LORD_OF_SHADOW_VECTOR_ASSETS"
SVG_DIR = ASSET_ROOT / "SVG"
ICO_DIR = ASSET_ROOT / "ICO"
MANIFEST_DIR = ASSET_ROOT / "manifests"
ZIP_PATH = ROOT / "LORD_OF_SHADOW_VECTOR_ASSETS.zip"

PNG_SIG = b"\x89PNG\r\n\x1a\n"
VECTOR_TAGS = {"path", "rect", "circle", "ellipse", "polygon", "polyline", "line", "text"}


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def _local(tag: str) -> str:
    return tag.split("}", 1)[-1] if "}" in tag else tag


def validate_svg(path: Path) -> Dict:
    errors: List[str] = []
    text = path.read_text(encoding="utf-8")
    if "data:image" in text.lower():
        errors.append("Embedded data:image bitmap found")

    try:
        root = ET.fromstring(text)
    except ET.ParseError as exc:
        return {
            "file": str(path.relative_to(ASSET_ROOT)).replace("\\", "/"),
            "status": "GENERATED",
            "valid": False,
            "errors": [f"XML parse error: {exc}"],
        }

    if _local(root.tag) != "svg":
        errors.append(f"Root tag is '{root.tag}', expected 'svg'")
    view_box = root.attrib.get("viewBox", "")
    if len(view_box.split()) != 4:
        errors.append(f"Invalid or missing viewBox: '{view_box}'")

    ids: Set[str] = set()
    vector_count = 0
    for elem in root.iter():
        lt = _local(elem.tag)
        if lt == "image":
            errors.append("Forbidden <image> bitmap element found")
        if "id" in elem.attrib:
            ids.add(elem.attrib["id"])
        if lt in VECTOR_TAGS:
            vector_count += 1

    if vector_count == 0:
        errors.append("SVG contains zero vector geometry elements")

    # Check url(#id) references resolve
    for ref in re.findall(r"url\(#([^)]+)\)", text):
        if ref not in ids:
            errors.append(f"Broken url(#{ref}) reference")

    valid = len(errors) == 0
    return {
        "file": str(path.relative_to(ASSET_ROOT)).replace("\\", "/"),
        "category": path.parent.name,
        "status": "VALIDATED" if valid else "GENERATED",
        "valid": valid,
        "version": root.attrib.get("version", ""),
        "viewBox": view_box,
        "vector_elements": vector_count,
        "bytes": path.stat().st_size,
        "sha256": sha256_file(path),
        "errors": errors,
    }


def validate_ico(path: Path) -> Dict:
    errors: List[str] = []
    data = path.read_bytes()
    resolutions: List[str] = []
    has_alpha = True

    if len(data) < 6:
        errors.append("ICO file shorter than 6-byte header")
    else:
        reserved, img_type, count = struct.unpack_from("<HHH", data, 0)
        if reserved != 0 or img_type != 1 or count == 0:
            errors.append(f"Invalid ICO header (reserved={reserved}, type={img_type}, count={count})")
        else:
            for i in range(count):
                eo = 6 + i * 16
                if eo + 16 > len(data):
                    errors.append(f"Entry {i} truncated")
                    break
                wb, hb, _cc, _res, _planes, bpp, byte_len, offset = struct.unpack_from("<BBBBHHII", data, eo)
                ew = 256 if wb == 0 else wb
                eh = 256 if hb == 0 else hb
                if offset + byte_len > len(data):
                    errors.append(f"Entry {i} payload exceeds file size")
                    continue
                payload = data[offset : offset + byte_len]
                if not payload.startswith(PNG_SIG):
                    errors.append(f"Entry {i} ({ew}x{eh}) is not a valid PNG payload")
                    continue
                # Verify PNG IHDR
                pw, ph, _bd, color_type = struct.unpack_from(">IIBB", payload, 16)
                if pw != ew or ph != eh:
                    errors.append(f"Entry {i} IHDR ({pw}x{ph}) != directory ({ew}x{eh})")
                if color_type != 6:
                    has_alpha = False
                    errors.append(f"Entry {i} colorType={color_type} (expected RGBA=6)")
                resolutions.append(f"{ew}x{eh}")

    valid = len(errors) == 0
    return {
        "file": str(path.relative_to(ASSET_ROOT)).replace("\\", "/"),
        "status": "VALIDATED" if valid else "GENERATED",
        "valid": valid,
        "bytes": len(data),
        "entry_count": len(resolutions),
        "resolutions": resolutions,
        "rgba_transparency": has_alpha,
        "sha256": sha256_file(path),
        "errors": errors,
    }


def main() -> int:
    MANIFEST_DIR.mkdir(parents=True, exist_ok=True)
    svg_files = sorted(SVG_DIR.rglob("*.svg"))
    ico_files = sorted(ICO_DIR.glob("*.ico"))

    svg_results = [validate_svg(p) for p in svg_files]
    ico_results = [validate_ico(p) for p in ico_files]

    svg_ok = sum(1 for r in svg_results if r["valid"])
    ico_ok = sum(1 for r in ico_results if r["valid"])

    (MANIFEST_DIR / "color_palette.json").write_text(json.dumps(sc.PALETTE, indent=2), encoding="utf-8")
    (MANIFEST_DIR / "svg_manifest.json").write_text(
        json.dumps({"total": len(svg_results), "validated": svg_ok, "assets": svg_results}, indent=2),
        encoding="utf-8",
    )
    (MANIFEST_DIR / "ico_manifest.json").write_text(
        json.dumps({"total": len(ico_results), "validated": ico_ok, "assets": ico_results}, indent=2),
        encoding="utf-8",
    )

    report = {
        "project": "LORD OF SHADOW",
        "package": "LORD_OF_SHADOW_VECTOR_ASSETS",
        "renderer_note": (
            "rsvg-convert/cairosvg/Pillow are unavailable in this build container; "
            "ICO PNG payloads and preview sheets were rendered via pure-Python RGBA rasterization "
            "using the identical vector geometry and color palette as the SVG 2.0 sources."
        ),
        "svg_total": len(svg_results),
        "svg_validated": svg_ok,
        "svg_failed": len(svg_results) - svg_ok,
        "ico_total": len(ico_results),
        "ico_validated": ico_ok,
        "ico_failed": len(ico_results) - ico_ok,
        "previews_present": sorted(p.name for p in (ASSET_ROOT / "previews").glob("*.png")),
        "statuses_used": ["PLANNED", "GENERATED", "VALIDATED"],
    }
    (MANIFEST_DIR / "asset_validation_report.json").write_text(json.dumps(report, indent=2), encoding="utf-8")

    # Package final downloadable ZIP
    if ZIP_PATH.exists():
        ZIP_PATH.unlink()
    with zipfile.ZipFile(ZIP_PATH, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
        for file_path in sorted(ASSET_ROOT.rglob("*")):
            if file_path.is_file():
                zf.write(file_path, arcname=str(file_path.relative_to(ROOT)))

    print(f"SVG validated: {svg_ok}/{len(svg_results)}")
    print(f"ICO validated: {ico_ok}/{len(ico_results)}")
    print(f"ZIP created:   {ZIP_PATH.relative_to(ROOT)} ({ZIP_PATH.stat().st_size:,} bytes)")
    return 0 if (svg_ok == len(svg_results) and ico_ok == len(ico_results)) else 1


if __name__ == "__main__":
    raise SystemExit(main())
