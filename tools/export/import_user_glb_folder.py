#!/usr/bin/env python3
"""
LORD OF SHADOW — User GLB/ Folder Auto-Organizer & Validator.

Usage:
    python3 tools/export/import_user_glb_folder.py [source_dir]

Defaults to reading from ./GLB/ at the repository root.
For every .glb found:
  - Validates glTF 2.0 magic header, version, and JSON/BIN chunks.
  - Classifies it into heroes/, allies/, enemies/, bosses/, villains/, weapons/, or props/.
  - Places it inside its own dedicated character folder:
        app/src/main/assets/models/characters/<category>/<char_id>/{model,textures,animations,metadata}/
  - Generates per-character metadata/character.json and updates characters/catalog.json.
"""

from __future__ import annotations

import json
import pathlib
import re
import shutil
import struct
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
ASSETS_MODELS = ROOT / "app" / "src" / "main" / "assets" / "models"
CHARS_DIR = ASSETS_MODELS / "characters"
PROPS_DIR = ASSETS_MODELS / "props"
CATALOG_PATH = CHARS_DIR / "catalog.json"

GLB_MAGIC = 0x46546C67


def slugify(name: str) -> str:
    s = re.sub(r"[^a-zA-Z0-9]+", "_", name.strip().lower()).strip("_")
    s = re.sub(r"_lod[0-2]$", "", s)
    return s or "unknown_asset"


def classify(stem: str, rel_parts: tuple[str, ...] = ()) -> tuple[str, str]:
    folder_low = " ".join(p.lower() for p in rel_parts)
    low = f"{folder_low} {stem.lower()}"
    if any(k in folder_low for k in ("sword", "weapon")) or any(k in stem.lower() for k in ("sword", "blade", "axe", "spear", "bow", "dagger", "weapon", "staff", "shield")):
        return ("weapons", "weapon")
    if any(k in folder_low for k in ("decoration", "prop", "env")) or any(k in stem.lower() for k in ("gate", "crate", "cage", "brazier", "statue", "torch", "tree", "pillar", "altar", "barrel", "chest", "throne")):
        return ("props", "prop")
    if any(k in low for k in ("darius", "kael", "azran", "boss", "king", "warden", "titan", "overlord", "lord_")):
        return ("bosses", "boss")
    if any(k in low for k in ("lilith", "seraphina", "shadow_sorceress", "villain", "traitor", "dark_mage")):
        return ("villains", "villain")
    if any(k in low for k in ("adam", "hero", "player", "protagonist", "knight_hero")):
        return ("heroes", "hero")
    if any(k in low for k in ("layan", "mira", "ally", "sorceress_blue", "blue_sorceress", "healer", "companion")):
        return ("allies", "ally")
    if any(k in low for k in ("guard", "enemies", "enemy", "soldier", "archer", "beast", "golem", "skeleton", "monster")):
        return ("enemies", "enemy")
    return ("enemies", "enemy")


def validate_glb(path: pathlib.Path) -> dict:
    raw = path.read_bytes()
    if len(raw) < 20:
        raise ValueError(f"{path.name}: too small ({len(raw)} bytes)")
    magic, version, length = struct.unpack_from("<III", raw, 0)
    if magic != GLB_MAGIC:
        raise ValueError(f"{path.name}: invalid glTF magic header")
    if version != 2:
        raise ValueError(f"{path.name}: expected glTF version 2, got {version}")
    if length > len(raw):
        raise ValueError(f"{path.name}: truncated binary ({len(raw)} < {length})")
    chunk_len, chunk_type = struct.unpack_from("<II", raw, 12)
    if chunk_type != 0x4E4F534A:
        raise ValueError(f"{path.name}: first chunk must be JSON")
    meta = json.loads(raw[20 : 20 + chunk_len].decode("utf-8").strip())
    return {
        "bytes": len(raw),
        "meshes": len(meta.get("meshes", [])),
        "materials": len(meta.get("materials", [])),
        "animations": len(meta.get("animations", [])),
        "skins": len(meta.get("skins", [])),
    }


def main() -> int:
    src_dir = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "GLB"
    if not src_dir.exists() or not src_dir.is_dir():
        print(f"ERROR: Source folder not found: {src_dir}")
        print("Place your .glb files inside ./GLB/ and re-run this script.")
        return 1

    glbs = sorted(src_dir.rglob("*.glb"))
    if not glbs:
        print(f"No .glb files found in {src_dir}.")
        return 1

    catalog = (
        json.loads(CATALOG_PATH.read_text(encoding="utf-8"))
        if CATALOG_PATH.exists()
        else {"version": "2.0", "characters": [], "props": []}
    )
    by_id = {c["id"]: c for c in catalog.get("characters", [])}
    props_by_id = {p["id"]: p for p in catalog.get("props", [])}
    imported = 0

    for glb in glbs:
        try:
            info = validate_glb(glb)
        except Exception as exc:
            print(f"SKIP {glb}: {exc}")
            continue

        cid = slugify(glb.stem)
        category, kind = classify(glb.stem, glb.relative_to(src_dir).parts[:-1])

        if kind == "prop":
            dest_dir = PROPS_DIR / cid
            (dest_dir / "model").mkdir(parents=True, exist_ok=True)
            (dest_dir / "metadata").mkdir(parents=True, exist_ok=True)
            dst = dest_dir / "model" / glb.name
            shutil.copy2(glb, dst)
            pmeta = {
                "id": cid,
                "name_en": cid.replace("_", " ").title(),
                "name_ar": cid.replace("_", " ").title(),
                "folder": f"models/props/{cid}",
                "model": f"models/props/{cid}/model/{glb.name}",
                "stats": info,
            }
            (dest_dir / "metadata" / "prop.json").write_text(
                json.dumps(pmeta, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
            )
            props_by_id[cid] = pmeta
        elif kind == "weapon":
            wdir = ASSETS_MODELS / "weapons" / cid
            wdir.mkdir(parents=True, exist_ok=True)
            shutil.copy2(glb, wdir / glb.name)
        else:
            dest_dir = CHARS_DIR / category / cid
            for sub in ("model", "textures", "animations", "metadata"):
                (dest_dir / sub).mkdir(parents=True, exist_ok=True)
            dst = dest_dir / "model" / glb.name
            shutil.copy2(glb, dst)
            entry = by_id.get(
                cid,
                {
                    "id": cid,
                    "category": category,
                    "name_en": cid.replace("_", " ").title(),
                    "name_ar": cid.replace("_", " ").title(),
                    "role": category.upper().rstrip("S"),
                    "folder": f"models/characters/{category}/{cid}",
                    "lods": [],
                    "runtime_model": None,
                    "weapon_model": None,
                    "folders": {
                        "model": f"models/characters/{category}/{cid}/model",
                        "textures": f"models/characters/{category}/{cid}/textures",
                        "animations": f"models/characters/{category}/{cid}/animations",
                        "metadata": f"models/characters/{category}/{cid}/metadata",
                    },
                },
            )
            rel_asset = f"models/characters/{category}/{cid}/model/{glb.name}"
            if re.search(r"_lod[0-2]\.glb$", glb.name.lower()):
                if rel_asset not in entry["lods"]:
                    entry["lods"].append(rel_asset)
                    entry["lods"].sort()
            else:
                entry["runtime_model"] = rel_asset
            entry["stats"] = info
            (dest_dir / "metadata" / "character.json").write_text(
                json.dumps(entry, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
            )
            by_id[cid] = entry

        imported += 1
        print(f"OK [{category}/{cid}] <- {glb.relative_to(src_dir)} ({info['bytes']} B, {info['meshes']} meshes)")

    catalog["external_glb_folder_status"] = f"Imported {imported} GLB assets from {src_dir}"
    catalog["characters"] = sorted(by_id.values(), key=lambda x: (x["category"], x["id"]))
    catalog["props"] = sorted(props_by_id.values(), key=lambda x: x["id"])
    CATALOG_PATH.write_text(json.dumps(catalog, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Done. Imported {imported} asset(s) and updated {CATALOG_PATH.relative_to(ROOT)}.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
