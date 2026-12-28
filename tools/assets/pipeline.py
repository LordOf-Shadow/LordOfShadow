#!/usr/bin/env python3
"""Allow-list based asset downloader. Dry-run is the default; no blind downloads."""
from __future__ import annotations
import argparse, hashlib, json, shutil, tarfile, urllib.request, zipfile
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
LOCK = Path(__file__).with_name("assets.lock.json")
SKIP_DIRS = {".git", ".gradle", "build", "__pycache__"}


def sha(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def ensure_inside(base: Path, candidate: Path) -> None:
    base, candidate = base.resolve(), candidate.resolve()
    if candidate != base and base not in candidate.parents:
        raise ValueError(f"Archive path escapes destination: {candidate}")


def safe_extract(archive: Path, destination: Path) -> None:
    destination.mkdir(parents=True, exist_ok=True)
    if zipfile.is_zipfile(archive):
        with zipfile.ZipFile(archive) as zf:
            for member in zf.infolist():
                ensure_inside(destination, destination / member.filename)
                # Reject symlinks stored in ZIP external attributes.
                mode = (member.external_attr >> 16) & 0o170000
                if mode == 0o120000:
                    raise ValueError(f"Refusing ZIP symlink: {member.filename}")
            zf.extractall(destination)
        return
    if tarfile.is_tarfile(archive):
        with tarfile.open(archive, "r:*") as tf:
            for member in tf.getmembers():
                ensure_inside(destination, destination / member.name)
                if member.issym() or member.islnk() or member.isdev():
                    raise ValueError(f"Refusing TAR link/device entry: {member.name}")
            tf.extractall(destination, filter="data")
        return
    raise ValueError(f"Unsupported archive format: {archive.name}")


def find_duplicate(digest: str, exclude: Path) -> Path | None:
    for path in ROOT.rglob("*"):
        if not path.is_file() or path.resolve() == exclude.resolve():
            continue
        if any(part in SKIP_DIRS for part in path.parts):
            continue
        try:
            if path.stat().st_size and sha(path) == digest:
                return path
        except OSError:
            continue
    return None


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--asset-id")
    parser.add_argument("--execute", action="store_true", help="download after reviewing the dry-run")
    parser.add_argument("--extract", action="store_true", help="safely extract a verified ZIP/TAR archive")
    args = parser.parse_args()
    db = json.loads(LOCK.read_text(encoding="utf-8"))
    selected = [asset for asset in db.get("assets", []) if not args.asset_id or asset.get("id") == args.asset_id]
    if not selected:
        print("No approved asset records. Add a reviewed asset and exact hash to assets.lock.json first.")
        return 0
    if args.asset_id and len(selected) != 1:
        raise SystemExit("Asset ID must select exactly one record.")

    for asset in selected:
        required = ["id", "url", "sha256", "destination", "license", "license_url", "source_page"]
        missing = [key for key in required if not asset.get(key)]
        if missing:
            raise SystemExit(f"{asset.get('id')}: missing required fields {missing}")
        dest = (ROOT / asset["destination"]).resolve()
        ensure_inside(ROOT, dest)
        print(f"{'WOULD DOWNLOAD' if not args.execute else 'DOWNLOAD'} {asset['id']}\n"
              f"  URL: {asset['url']}\n  DEST: {dest.relative_to(ROOT)}\n"
              f"  LICENSE: {asset['license']} ({asset['license_url']})\n"
              f"  SOURCE: {asset['source_page']}\n  SHA256: {asset['sha256']}")
        if not args.execute:
            continue
        if dest.exists():
            raise SystemExit(f"Refusing to overwrite existing file: {dest}")
        dest.parent.mkdir(parents=True, exist_ok=True)
        tmp = dest.with_name(dest.name + ".part")
        try:
            request = urllib.request.Request(asset["url"], headers={"User-Agent": "CinematicLife-AssetPipeline/1.1"})
            with urllib.request.urlopen(request, timeout=60) as response, tmp.open("wb") as out:
                shutil.copyfileobj(response, out)
            actual = sha(tmp)
            if actual.lower() != asset["sha256"].lower():
                raise ValueError(f"SHA-256 mismatch: got {actual}")
            duplicate = find_duplicate(actual, dest)
            if duplicate:
                raise ValueError(f"Duplicate content already exists at {duplicate.relative_to(ROOT)}")
            tmp.replace(dest)
            provenance = {
                "asset_id": asset["id"], "source_page": asset["source_page"],
                "download_url": asset["url"], "license": asset["license"],
                "license_url": asset["license_url"], "sha256": actual
            }
            dest.with_suffix(dest.suffix + ".provenance.json").write_text(
                json.dumps(provenance, indent=2) + "\n", encoding="utf-8")
            if args.extract:
                safe_extract(dest, dest.parent / (dest.stem + "_extracted"))
        except Exception:
            if tmp.exists():
                tmp.unlink()
            if dest.exists() and not dest.with_suffix(dest.suffix + ".provenance.json").exists():
                dest.unlink()
            raise
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
