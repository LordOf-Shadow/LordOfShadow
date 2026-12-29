#!/usr/bin/env python3
"""
LORD OF SHADOW — Mobile 3D Asset Budget & Optimization Analyzer.

Path:
    tools/optimization/optimize_glb_report.py

Usage:
    python3 tools/optimization/optimize_glb_report.py app/src/main/assets/models
    python3 tools/optimization/optimize_glb_report.py --json reports/glb_budget_report.json app/src/main/assets/models

Dependencies:
    Python 3.10+ standard library only (reuses tools/validation/validate_glb.py).

Expected Outputs:
    Category-aware triangle, vertex, primitive (draw call), texture, and byte
    budget compliance report tailored for Android OpenGL ES 2.0 mobile targets.

Error Handling:
    Gracefully skips unreadable files and exits with code 1 only if a GLB is invalid.
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Dict, Tuple

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "validation"))
import validate_glb as vglb

# Mobile triangle & byte budgets: (min_tris, max_tris, max_bytes, max_primitives)
CATEGORY_BUDGETS: Dict[str, Tuple[int, int, int, int]] = {
    "hero":        (150, 22000, 10 * 1024 * 1024, 16),
    "character":   (150, 18000, 8 * 1024 * 1024, 16),
    "boss":        (150, 25000, 12 * 1024 * 1024, 18),
    "weapon":      (40,   3500,  2 * 1024 * 1024, 4),
    "prop":        (20,   4500,  2 * 1024 * 1024, 6),
    "environment": (50,  15000,  8 * 1024 * 1024, 12),
    "effect":      (12,   2000,  1 * 1024 * 1024, 4),
}


def infer_category(path: Path) -> str:
    s = str(path).replace("\\", "/").lower()
    if "weapon" in s or "sword" in s or "staff" in s or "blade" in s:
        return "weapon"
    if "heroes" in s or "adam" in s:
        return "hero"
    if "boss" in s or "warden" in s:
        return "boss"
    if "environment" in s or "gate" in s or "corridor" in s or "sanctum" in s or "arch" in s:
        return "environment"
    if "effect" in s or "orb" in s or "rune" in s:
        return "effect"
    if "character" in s or "guard" in s or "sorceress" in s or "warrior" in s or "king" in s:
        return "character"
    return "prop"


def analyze_directory(targets: list[str]) -> dict:
    files = vglb.collect_glb_files(targets)
    entries = []
    total_bytes = 0
    total_tris = 0
    over_budget = 0

    for f in files:
        r = vglb.validate_glb(f)
        cat = infer_category(f)
        min_t, max_t, max_b, max_p = CATEGORY_BUDGETS[cat]
        issues = []
        if not r["valid"]:
            issues.append("INVALID_GLB")
        if r["triangles"] > max_t:
            issues.append(f"TRIS_OVER_BUDGET({r['triangles']}>{max_t})")
        if r["bytes"] > max_b:
            issues.append(f"BYTES_OVER_BUDGET({r['bytes']}>{max_b})")
        if r["primitives"] > max_p:
            issues.append(f"DRAW_CALLS_HIGH({r['primitives']}>{max_p})")
        if issues:
            over_budget += 1

        total_bytes += r["bytes"]
        total_tris += r["triangles"]
        rec = "OK" if not issues else ", ".join(issues)
        print(
            f"[{cat:11s}] {r['file']:68s} "
            f"tris={r['triangles']:6d}/{max_t:<6d} draws={r['primitives']:2d} "
            f"size={r['bytes']/1024:7.1f}KB -> {rec}"
        )
        entries.append({
            "file": r["file"],
            "category": cat,
            "valid": r["valid"],
            "triangles": r["triangles"],
            "vertices": r["vertices"],
            "draw_calls": r["primitives"],
            "materials": r["materials"],
            "embedded_images": r["images"],
            "bytes": r["bytes"],
            "budget_max_triangles": max_t,
            "budget_max_bytes": max_b,
            "budget_max_draw_calls": max_p,
            "issues": issues,
        })

    print(
        f"\nTotals: {len(entries)} GLBs | {total_tris:,} triangles | "
        f"{total_bytes / (1024 * 1024):.2f} MB | {over_budget} flagged"
    )
    return {
        "total_assets": len(entries),
        "total_triangles": total_tris,
        "total_bytes": total_bytes,
        "flagged_count": over_budget,
        "assets": entries,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Analyze mobile budgets for GLB assets.")
    parser.add_argument("targets", nargs="+", help="GLB files or directories.")
    parser.add_argument("--json", dest="json_out", help="Optional JSON output report path.")
    args = parser.parse_args()

    summary = analyze_directory(args.targets)
    if args.json_out:
        out = Path(args.json_out)
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(json.dumps(summary, indent=2), encoding="utf-8")
        print(f"Wrote budget report: {out}")

    return 0 if all(a["valid"] for a in summary["assets"]) else 1


if __name__ == "__main__":
    raise SystemExit(main())
