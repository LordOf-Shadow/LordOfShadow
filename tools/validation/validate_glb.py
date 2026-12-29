#!/usr/bin/env python3
"""
LORD OF SHADOW — Standalone Pure-Python glTF 2.0 (.glb) Validator.

Path:
    tools/validation/validate_glb.py

Usage:
    python3 tools/validation/validate_glb.py app/src/main/assets/models
    python3 tools/validation/validate_glb.py --json reports/glb_validation.json path/to/model.glb
    python3 tools/validation/validate_glb.py --strict app/src/main/assets/models/characters/heroes

Dependencies:
    Python 3.10+ standard library only (zero third-party packages required).

Expected Outputs:
    Human-readable validation table and optional JSON report verifying:
      - GLB v2 binary header (magic, version == 2, total length, 4-byte chunk alignment)
      - JSON & BIN chunks presence and integrity
      - bufferViews & accessors bounds and required 'bufferView' key
      - POSITION (VEC3 float), NORMAL (VEC3 float), TEXCOORD_0 (VEC2 float), indices
      - 16-bit index limit (<= 65535) compatibility with GlbAssetLoader.kt
      - Multi-material / skinning / morph / animation compatibility with GlbCharacterParser.kt
      - Bounding box dimensions, vertex/triangle counts, skin weight normalization sample

Error Handling:
    Reports per-file errors/warnings cleanly without aborting batch scans.
    Returns exit code 0 when all checked files pass, or 1 if any file fails validation.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import math
import struct
import sys
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

GLB_MAGIC = 0x46546C67  # "glTF"
CHUNK_JSON = 0x4E4F534A  # "JSON"
CHUNK_BIN = 0x004E4942   # "BIN\0"

TYPE_COMPONENTS = {
    "SCALAR": 1,
    "VEC2": 2,
    "VEC3": 3,
    "VEC4": 4,
    "MAT2": 4,
    "MAT3": 9,
    "MAT4": 16,
}

COMPONENT_BYTES = {
    5120: 1,  # BYTE
    5121: 1,  # UNSIGNED_BYTE
    5122: 2,  # SHORT
    5123: 2,  # UNSIGNED_SHORT
    5125: 4,  # UNSIGNED_INT
    5126: 4,  # FLOAT
}


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def _read_floats(data: bytes, bin_start: int, bv: Dict[str, Any], acc: Dict[str, Any], comps: int) -> List[float]:
    count = int(acc.get("count", 0))
    bv_off = int(bv.get("byteOffset", 0))
    acc_off = int(acc.get("byteOffset", 0))
    stride = int(bv.get("byteStride", 0)) or comps * 4
    start = bin_start + bv_off + acc_off
    out: List[float] = []
    for i in range(count):
        off = start + i * stride
        if off + comps * 4 > len(data):
            raise ValueError("Accessor float read exceeds BIN chunk bounds")
        out.extend(struct.unpack_from(f"<{comps}f", data, off))
    return out


def _read_ints(data: bytes, bin_start: int, bv: Dict[str, Any], acc: Dict[str, Any], comps: int) -> List[int]:
    count = int(acc.get("count", 0))
    ctype = int(acc.get("componentType", 0))
    csize = COMPONENT_BYTES.get(ctype)
    if csize is None or ctype == 5126:
        raise ValueError(f"Unsupported integer componentType: {ctype}")
    fmt_char = {5120: "b", 5121: "B", 5122: "h", 5123: "H", 5125: "I"}[ctype]
    bv_off = int(bv.get("byteOffset", 0))
    acc_off = int(acc.get("byteOffset", 0))
    stride = int(bv.get("byteStride", 0)) or comps * csize
    start = bin_start + bv_off + acc_off
    out: List[int] = []
    for i in range(count):
        off = start + i * stride
        if off + comps * csize > len(data):
            raise ValueError("Accessor int read exceeds BIN chunk bounds")
        out.extend(struct.unpack_from(f"<{comps}{fmt_char}", data, off))
    return out


def validate_glb(path: Path) -> Dict[str, Any]:
    errors: List[str] = []
    warnings: List[str] = []
    report: Dict[str, Any] = {
        "file": str(path).replace("\\", "/"),
        "valid": False,
        "bytes": 0,
        "sha256": "",
        "version": 0,
        "vertices": 0,
        "triangles": 0,
        "meshes": 0,
        "primitives": 0,
        "materials": 0,
        "textures": 0,
        "images": 0,
        "joints": 0,
        "animations": 0,
        "morph_targets": 0,
        "bounds_min": None,
        "bounds_max": None,
        "glb_asset_loader_compatible": False,
        "glb_character_parser_compatible": False,
        "errors": errors,
        "warnings": warnings,
    }

    if not path.exists() or not path.is_file():
        errors.append("File does not exist")
        return report

    data = path.read_bytes()
    report["bytes"] = len(data)
    report["sha256"] = sha256_file(path)

    if len(data) < 20:
        errors.append(f"File too small ({len(data)} bytes < 20)")
        return report

    magic, version, total_len = struct.unpack_from("<III", data, 0)
    report["version"] = version
    if magic != GLB_MAGIC:
        errors.append(f"Invalid GLB magic: 0x{magic:08X} (expected 0x{GLB_MAGIC:08X})")
        return report
    if version != 2:
        errors.append(f"Unsupported glTF version: {version} (expected 2)")
    if total_len != len(data):
        warnings.append(f"Header length ({total_len}) differs from file size ({len(data)})")
    if total_len > len(data):
        errors.append(f"Truncated GLB: header claims {total_len} bytes, file has {len(data)}")
        return report

    json_text: Optional[str] = None
    bin_start = -1
    bin_len = 0
    pos = 12
    while pos + 8 <= total_len:
        clen, ctype = struct.unpack_from("<II", data, pos)
        dstart = pos + 8
        if dstart + clen > total_len:
            errors.append(f"Chunk at offset {pos} exceeds total GLB length")
            return report
        if clen % 4 != 0:
            warnings.append(f"Chunk 0x{ctype:08X} length ({clen}) is not 4-byte aligned")
        if ctype == CHUNK_JSON:
            try:
                json_text = data[dstart : dstart + clen].decode("utf-8").strip()
            except UnicodeDecodeError as exc:
                errors.append(f"JSON chunk UTF-8 decode failed: {exc}")
                return report
        elif ctype == CHUNK_BIN:
            bin_start = dstart
            bin_len = clen
        pos = dstart + clen

    if json_text is None:
        errors.append("Missing JSON chunk")
        return report
    if bin_start < 0 or bin_len <= 0:
        errors.append("Missing BIN chunk")
        return report

    try:
        doc = json.loads(json_text)
    except json.JSONDecodeError as exc:
        errors.append(f"Malformed JSON chunk: {exc}")
        return report

    asset_info = doc.get("asset", {})
    if str(asset_info.get("version", "")) != "2.0":
        warnings.append(f"asset.version is '{asset_info.get('version')}' (expected '2.0')")

    buffer_views: List[Dict[str, Any]] = doc.get("bufferViews", [])
    accessors: List[Dict[str, Any]] = doc.get("accessors", [])
    meshes: List[Dict[str, Any]] = doc.get("meshes", [])
    materials: List[Dict[str, Any]] = doc.get("materials", [])
    textures: List[Dict[str, Any]] = doc.get("textures", [])
    images: List[Dict[str, Any]] = doc.get("images", [])
    skins: List[Dict[str, Any]] = doc.get("skins", [])
    animations: List[Dict[str, Any]] = doc.get("animations", [])

    report["meshes"] = len(meshes)
    report["materials"] = len(materials)
    report["textures"] = len(textures)
    report["images"] = len(images)
    report["animations"] = len(animations)
    if skins:
        report["joints"] = len(skins[0].get("joints", []))

    # Validate bufferViews fit inside BIN chunk
    for idx, bv in enumerate(buffer_views):
        off = int(bv.get("byteOffset", 0))
        length = int(bv.get("byteLength", 0))
        if off < 0 or length < 0 or off + length > bin_len:
            errors.append(f"bufferView[{idx}] out of BIN bounds (offset={off}, length={length}, bin={bin_len})")

    # Validate accessors reference a valid 'bufferView' (critical for GlbAssetLoader.kt)
    for idx, acc in enumerate(accessors):
        if "bufferView" not in acc:
            extra = " (found legacy 'buffer' key instead)" if "buffer" in acc else ""
            errors.append(f"accessor[{idx}] missing required 'bufferView' key{extra}")
            continue
        bv_idx = int(acc["bufferView"])
        if bv_idx < 0 or bv_idx >= len(buffer_views):
            errors.append(f"accessor[{idx}] invalid bufferView index {bv_idx}")
            continue
        bv = buffer_views[bv_idx]
        comps = TYPE_COMPONENTS.get(str(acc.get("type", "")), 0)
        csize = COMPONENT_BYTES.get(int(acc.get("componentType", 0)), 0)
        count = int(acc.get("count", 0))
        if comps == 0 or csize == 0:
            errors.append(f"accessor[{idx}] invalid type/componentType ({acc.get('type')}/{acc.get('componentType')})")
            continue
        acc_off = int(acc.get("byteOffset", 0))
        stride = int(bv.get("byteStride", 0)) or comps * csize
        needed = acc_off + (max(0, count - 1) * stride + comps * csize if count > 0 else 0)
        if needed > int(bv.get("byteLength", 0)):
            errors.append(f"accessor[{idx}] overflows bufferView[{bv_idx}] ({needed} > {bv.get('byteLength')})")

    if not meshes:
        errors.append("No meshes present in GLB")

    total_verts = 0
    total_tris = 0
    max_morphs = 0
    bmin = [float("inf"), float("inf"), float("inf")]
    bmax = [float("-inf"), float("-inf"), float("-inf")]
    loader_ok = len(errors) == 0
    char_parser_ok = len(errors) == 0
    merged_vertex_cursor = 0

    for m_idx, mesh in enumerate(meshes):
        prims = mesh.get("primitives", [])
        report["primitives"] += len(prims)
        for p_idx, prim in enumerate(prims):
            attrs = prim.get("attributes", {})
            if "POSITION" not in attrs:
                errors.append(f"mesh[{m_idx}].prim[{p_idx}] missing POSITION")
                loader_ok = False
                char_parser_ok = False
                continue

            pos_acc = accessors[int(attrs["POSITION"])]
            if pos_acc.get("type") != "VEC3" or int(pos_acc.get("componentType", 0)) != 5126:
                errors.append(f"mesh[{m_idx}].prim[{p_idx}] POSITION must be VEC3 float")
                loader_ok = False
                char_parser_ok = False
                continue

            vc = int(pos_acc.get("count", 0))
            total_verts += vc
            if "NORMAL" not in attrs:
                warnings.append(f"mesh[{m_idx}].prim[{p_idx}] missing NORMAL (GlbCharacterParser requires NORMAL)")
                if m_idx == 0:
                    char_parser_ok = False
            if "TEXCOORD_0" not in attrs:
                warnings.append(f"mesh[{m_idx}].prim[{p_idx}] missing TEXCOORD_0 (GlbCharacterParser requires TEXCOORD_0)")
                if m_idx == 0:
                    char_parser_ok = False

            # Compute exact bounds from POSITION if accessor bounds absent or verify
            try:
                pos_vals = _read_floats(data, bin_start, buffer_views[int(pos_acc["bufferView"])], pos_acc, 3)
                for i in range(0, len(pos_vals), 3):
                    x, y, z = pos_vals[i], pos_vals[i + 1], pos_vals[i + 2]
                    if not (math.isfinite(x) and math.isfinite(y) and math.isfinite(z)):
                        errors.append(f"mesh[{m_idx}].prim[{p_idx}] contains NaN/Inf position")
                        break
                    bmin[0] = min(bmin[0], x); bmax[0] = max(bmax[0], x)
                    bmin[1] = min(bmin[1], y); bmax[1] = max(bmax[1], y)
                    bmin[2] = min(bmin[2], z); bmax[2] = max(bmax[2], z)
            except Exception as exc:
                errors.append(f"mesh[{m_idx}].prim[{p_idx}] POSITION read failed: {exc}")

            # Validate indices & 16-bit loader constraint
            if "indices" in prim:
                idx_acc = accessors[int(prim["indices"])]
                icount = int(idx_acc.get("count", 0))
                if icount % 3 != 0:
                    errors.append(f"mesh[{m_idx}].prim[{p_idx}] index count {icount} not divisible by 3")
                total_tris += icount // 3
                try:
                    inds = _read_ints(data, bin_start, buffer_views[int(idx_acc["bufferView"])], idx_acc, 1)
                    if inds:
                        max_idx = max(inds)
                        min_idx = min(inds)
                        if min_idx < 0 or max_idx >= vc:
                            errors.append(f"mesh[{m_idx}].prim[{p_idx}] index out of bounds [{min_idx}..{max_idx}] for {vc} verts")
                        if merged_vertex_cursor + max_idx > 65535:
                            loader_ok = False
                            warnings.append(
                                f"mesh[{m_idx}].prim[{p_idx}] merged index {merged_vertex_cursor + max_idx} > 65535 "
                                "(exceeds GlbAssetLoader 16-bit index limit; OK for GlbCharacterParser)"
                            )
                except Exception as exc:
                    errors.append(f"mesh[{m_idx}].prim[{p_idx}] indices read failed: {exc}")
            else:
                total_tris += vc // 3
                if merged_vertex_cursor + vc - 1 > 65535:
                    loader_ok = False

            # Validate morph targets
            targets = prim.get("targets", [])
            if len(targets) > max_morphs:
                max_morphs = len(targets)

            # Sample skinning weight normalization
            if "JOINTS_0" in attrs and "WEIGHTS_0" in attrs and skins:
                try:
                    w_acc = accessors[int(attrs["WEIGHTS_0"])]
                    j_acc = accessors[int(attrs["JOINTS_0"])]
                    weights = _read_floats(data, bin_start, buffer_views[int(w_acc["bufferView"])], w_acc, 4)
                    joints = _read_ints(data, bin_start, buffer_views[int(j_acc["bufferView"])], j_acc, 4)
                    joint_count = len(skins[0].get("joints", []))
                    bad_weights = 0
                    bad_joints = 0
                    for v in range(vc):
                        s = weights[v * 4] + weights[v * 4 + 1] + weights[v * 4 + 2] + weights[v * 4 + 3]
                        if abs(s - 1.0) > 0.025:
                            bad_weights += 1
                        for c in range(4):
                            if joints[v * 4 + c] < 0 or joints[v * 4 + c] >= joint_count:
                                bad_joints += 1
                    if bad_weights:
                        errors.append(f"mesh[{m_idx}].prim[{p_idx}] has {bad_weights} vertices with unnormalized skin weights")
                    if bad_joints:
                        errors.append(f"mesh[{m_idx}].prim[{p_idx}] has {bad_joints} out-of-range joint indices")
                except Exception as exc:
                    errors.append(f"mesh[{m_idx}].prim[{p_idx}] skinning validation failed: {exc}")

            merged_vertex_cursor += vc

    if len(meshes) > 1:
        warnings.append(f"Contains {len(meshes)} meshes; GlbCharacterParser reads meshes[0] only")
    if len(materials) > 1:
        warnings.append(f"Contains {len(materials)} materials; GlbAssetLoader reads only first material factors")

    report["vertices"] = total_verts
    report["triangles"] = total_tris
    report["morph_targets"] = max_morphs
    if math.isfinite(bmin[0]):
        report["bounds_min"] = [round(v, 4) for v in bmin]
        report["bounds_max"] = [round(v, 4) for v in bmax]

    report["valid"] = len(errors) == 0
    report["glb_asset_loader_compatible"] = report["valid"] and loader_ok
    report["glb_character_parser_compatible"] = report["valid"] and char_parser_ok
    return report


def collect_glb_files(targets: List[str]) -> List[Path]:
    files: List[Path] = []
    for t in targets:
        p = Path(t)
        if p.is_file() and p.suffix.lower() == ".glb":
            files.append(p)
        elif p.is_dir():
            files.extend(sorted(p.rglob("*.glb")))
    return files


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate glTF 2.0 binary (.glb) assets for LORD OF SHADOW.")
    parser.add_argument("targets", nargs="+", help="GLB files or directories to scan recursively.")
    parser.add_argument("--json", dest="json_out", help="Optional path to write full JSON validation report.")
    parser.add_argument("--strict", action="store_true", help="Treat warnings as failures.")
    args = parser.parse_args()

    files = collect_glb_files(args.targets)
    if not files:
        print("No .glb files found in specified targets.", file=sys.stderr)
        return 1

    results = [validate_glb(f) for f in files]
    passed = 0
    failed = 0
    for r in results:
        status = "PASS" if r["valid"] and (not args.strict or not r["warnings"]) else "FAIL"
        if status == "PASS":
            passed += 1
        else:
            failed += 1
        ldr = "W" if r["glb_asset_loader_compatible"] else "-"
        chr_p = "C" if r["glb_character_parser_compatible"] else "-"
        print(
            f"[{status}] [{ldr}{chr_p}] {r['file']} | "
            f"verts={r['vertices']} tris={r['triangles']} mats={r['materials']} "
            f"joints={r['joints']} anims={r['animations']} imgs={r['images']} "
            f"bytes={r['bytes']}"
        )
        for err in r["errors"]:
            print(f"    ERROR: {err}")
        if args.strict:
            for warn in r["warnings"]:
                print(f"    WARN:  {warn}")

    summary = {
        "total": len(results),
        "passed": passed,
        "failed": failed,
        "legend": "W=GlbAssetLoader compatible, C=GlbCharacterParser compatible",
        "results": results,
    }
    print(f"\nSummary: {passed}/{len(results)} valid, {failed} failed. (W=GlbAssetLoader, C=GlbCharacterParser)")

    if args.json_out:
        out = Path(args.json_out)
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(json.dumps(summary, indent=2), encoding="utf-8")
        print(f"Wrote validation report: {out}")

    return 0 if failed == 0 else 1


if __name__ == "__main__":
    raise SystemExit(main())
