#!/usr/bin/env python3
"""
LORD OF SHADOW — Batch 3D Asset Build, Export & Validation Orchestrator.

Path:
    tools/export/batch_export.py

Usage:
    # Full build (requires Blender 4.x on PATH):
    python3 tools/export/batch_export.py --build-all

    # Build a single asset script via Blender:
    python3 tools/export/batch_export.py --script tools/blender/build_adam.py

    # Validate & budget-check all bundled GLB assets (no Blender required):
    python3 tools/export/batch_export.py --validate-only

Dependencies:
    Python 3.10+ stdlib. Blender 4.x required only when invoking --build-all / --script.

Expected Outputs:
    - Runs selected Blender generation scripts headlessly (when Blender is installed)
    - Validates all GLB assets under app/src/main/assets/models
    - Writes reports/glb_validation.json and reports/glb_budget_report.json

Error Handling:
    Detects missing Blender cleanly, reports actionable workstation command,
    and returns non-zero exit code if any build step or GLB validation fails.
"""

from __future__ import annotations

import argparse
import shutil
import subprocess
import sys
from pathlib import Path
from typing import List

ROOT = Path(__file__).resolve().parent.parent.parent
BLENDER_DIR = ROOT / "tools" / "blender"
VALIDATOR = ROOT / "tools" / "validation" / "validate_glb.py"
BUDGET_REPORT = ROOT / "tools" / "optimization" / "optimize_glb_report.py"
MODELS_DIR = ROOT / "app" / "src" / "main" / "assets" / "models"


def run_blender_script(blender_bin: str, script: Path) -> int:
    print(f"==> Running Blender script: {script.relative_to(ROOT)}")
    proc = subprocess.run(
        [blender_bin, "--background", "--python-exit-code", "1", "--python", str(script)],
        cwd=str(ROOT),
    )
    return proc.returncode


def run_validation() -> int:
    print("==> Validating GLB assets...")
    v_rc = subprocess.run(
        [
            sys.executable,
            str(VALIDATOR),
            "--json",
            str(ROOT / "reports" / "glb_validation.json"),
            str(MODELS_DIR),
        ],
        cwd=str(ROOT),
    ).returncode
    b_rc = subprocess.run(
        [
            sys.executable,
            str(BUDGET_REPORT),
            "--json",
            str(ROOT / "reports" / "glb_budget_report.json"),
            str(MODELS_DIR),
        ],
        cwd=str(ROOT),
    ).returncode
    return 0 if (v_rc == 0 and b_rc == 0) else 1


def main() -> int:
    parser = argparse.ArgumentParser(description="Batch build and validate LORD OF SHADOW 3D assets.")
    parser.add_argument("--build-all", action="store_true", help="Run all tools/blender/build_*.py scripts via Blender.")
    parser.add_argument("--script", type=Path, help="Run a single Blender Python script.")
    parser.add_argument("--validate-only", action="store_true", help="Skip Blender and run GLB validation/budget checks.")
    args = parser.parse_args()

    if not args.validate_only and (args.build_all or args.script):
        blender_bin = shutil.which("blender")
        if not blender_bin:
            print(
                "ERROR: 'blender' executable not found on PATH.\n"
                "Install Blender 4.0+ locally and rerun, or pass --validate-only to validate existing GLBs.",
                file=sys.stderr,
            )
            return 2

        scripts: List[Path] = []
        if args.script:
            scripts.append(args.script.resolve())
        elif args.build_all:
            scripts.extend(sorted(BLENDER_DIR.glob("build_*.py")))

        if not scripts:
            print("No tools/blender/build_*.py scripts found.", file=sys.stderr)
            return 1

        for script in scripts:
            rc = run_blender_script(blender_bin, script)
            if rc != 0:
                print(f"ERROR: Blender script failed ({rc}): {script}", file=sys.stderr)
                return rc

    return run_validation()


if __name__ == "__main__":
    raise SystemExit(main())
