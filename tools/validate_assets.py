#!/usr/bin/env python3
"""Validate CinematicLife production registries and on-disk asset references.

Default mode fails on malformed manifests, invalid GLB/WAV files, duplicate IDs,
or broken non-null references. Missing production deliverables explicitly marked
null are reported as PENDING. --strict-production also fails on those pending items.
"""
from __future__ import annotations
import argparse, hashlib, json, sys, wave
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
errors: list[str] = []
pending: list[str] = []
checked: list[str] = []

def load_json(path: Path):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        errors.append(f"JSON {path.relative_to(ROOT)}: {exc}")
        return None

def safe_path(value: str, label: str, must_exist=True):
    p = (ROOT / value).resolve()
    if ROOT.resolve() not in p.parents and p != ROOT.resolve():
        errors.append(f"Path escapes project root: {label} -> {value}")
        return None
    if must_exist and not p.is_file():
        errors.append(f"Missing referenced file: {label} -> {value}")
        return None
    return p

def glb_ok(path: Path) -> bool:
    try:
        data = path.read_bytes()
        return len(data) >= 20 and data[:4] == b"glTF" and int.from_bytes(data[4:8], "little") == 2 and int.from_bytes(data[8:12], "little") == len(data)
    except OSError:
        return False

def validate_characters():
    path = ROOT / "production/characters/character-registry.json"
    data = load_json(path) or {}
    seen = set()
    for c in data.get("characters", []):
        cid = c.get("character_id")
        if not cid or cid in seen: errors.append(f"Character ID missing/duplicate: {cid}")
        seen.add(cid)
        required = ["display_name", "description", "character_type", "model_path", "skeleton_path", "material_paths", "texture_paths", "animation_manifest", "facial_animation_manifest", "voice_manifest", "equipment_manifest", "abilities", "combat_profile", "ai_profile", "dialogue_profile", "faction_id", "lod_profile", "performance_budget"]
        for key in required:
            if key not in c: errors.append(f"{cid}: missing registry property {key}")
        if c.get("model_path"):
            model = safe_path(c["model_path"], f"{cid}.model_path")
            if model and model.suffix.lower() == ".glb" and not glb_ok(model): errors.append(f"Invalid GLB header/length: {model.relative_to(ROOT)}")
            if c.get("production_status") != "PRODUCTION_READY":
                pending.append(f"{cid}: model is {c.get('production_status', 'UNVERIFIED')}, not production-ready")
        else: pending.append(f"{cid}: game-ready model not assigned")
        for source_field in ("source_blend_path", "high_poly_source_path"):
            if c.get(source_field): safe_path(c[source_field], f"{cid}.{source_field}")
            else: pending.append(f"{cid}: {source_field} not delivered")
        if c.get("skeleton_path"):
            safe_path(c["skeleton_path"], f"{cid}.skeleton_path")
        else: pending.append(f"{cid}: skeleton not produced")
        for asset_field in ("material_paths", "texture_paths"):
            paths = c.get(asset_field) or []
            if not paths: pending.append(f"{cid}: {asset_field} not delivered")
            for item in paths: safe_path(item, f"{cid}.{asset_field}")
        for field in ("animation_manifest", "facial_animation_manifest", "voice_manifest", "equipment_manifest"):
            ref = c.get(field)
            if ref:
                rp = safe_path(ref, f"{cid}.{field}")
                if rp and rp.suffix == ".json":
                    manifest = load_json(rp) or {}
                    if manifest.get("character_id") not in (None, cid):
                        errors.append(f"{cid}: {field} points to a manifest for {manifest.get('character_id')}")
                    if field == "animation_manifest":
                        if not manifest.get("skeleton_compatibility") or not manifest.get("source_skeleton"):
                            pending.append(f"{cid}: animation skeleton compatibility/source not defined")
                        for clip in manifest.get("clips", []):
                            clip_id = clip.get("clip_id", "unnamed_clip")
                            if not clip.get("source_file"):
                                pending.append(f"{cid}: animation clip {clip_id} not produced")
                            elif safe_path(clip["source_file"], f"{cid}.{clip_id}") is None: pass
                            duration, fps = clip.get("duration_seconds"), clip.get("fps")
                            if duration is None or fps is None:
                                pending.append(f"{cid}: animation timing metadata missing for {clip_id}")
                            elif duration < 0.04 or not 12 <= fps <= 120:
                                errors.append(f"{cid}: invalid clip timing for {clip_id} (duration={duration}, fps={fps})")
                    elif field == "facial_animation_manifest":
                        if not manifest.get("facial_rig") or not manifest.get("clips"):
                            pending.append(f"{cid}: facial rig/clips not produced")
                    elif field == "voice_manifest":
                        if not manifest.get("recordings"):
                            pending.append(f"{cid}: voice recordings not recorded")
                        for recording in manifest.get("recordings", []):
                            if not recording.get("file_path"):
                                pending.append(f"{cid}: voice recording {recording.get('recording_id', 'unnamed')} has no file")
                            else: safe_path(recording["file_path"], f"{cid}.voice")
                    elif field == "equipment_manifest" and not manifest.get("items"):
                        pending.append(f"{cid}: equipment manifest has no authored items")
            else: pending.append(f"{cid}: {field} not assigned")
    checked.append(f"characters={len(data.get('characters', []))}")

def validate_audio():
    path = ROOT / "production/audio/audio-registry.json"
    data = load_json(path) or {}
    ids=set()
    for entry in data.get("assets", []):
        aid=entry.get("audio_id")
        if not aid or aid in ids: errors.append(f"Audio ID missing/duplicate: {aid}")
        ids.add(aid)
        p=safe_path(entry.get("file_path", ""), f"audio:{aid}")
        if not p: continue
        try:
            with wave.open(str(p), "rb") as w:
                actual=(round(w.getnframes()/w.getframerate(), 3),w.getframerate(),w.getnchannels(),w.getsampwidth()*8)
                recorded=(entry.get("duration_seconds"),entry.get("sample_rate_hz"),entry.get("channels"),entry.get("sample_bits"))
                if actual != recorded: errors.append(f"Audio metadata mismatch {aid}: registry={recorded} actual={actual}")
        except Exception as exc: errors.append(f"Invalid/unreadable WAV {aid}: {exc}")
        digest=hashlib.sha256(p.read_bytes()).hexdigest()
        if entry.get("sha256") != digest: errors.append(f"SHA-256 mismatch for {aid}")
    checked.append(f"audio={len(data.get('assets', []))}")

def validate_environments():
    files=sorted((ROOT/"production/environments").glob("*/scene.json"))
    for f in files:
        data=load_json(f) or {}
        region = data.get('region_id', f.parent.name)
        for ref in data.get("model_files", []):
            model = safe_path(ref, f"{region}.model")
            if model and model.suffix.lower() == ".glb" and not glb_ok(model): errors.append(f"Invalid environment GLB: {ref}")
        for key in ("collision_geometry",):
            if data.get(key): safe_path(data[key], f"{region}.{key}")
        for key in ("source_blend_scene", "game_ready_scene", "terrain", "lighting_profile", "navigation_data", "lod_profile"):
            if not data.get(key): pending.append(f"environment {region}: {key} not produced")
        for key in ("props", "vegetation", "textures", "materials", "particle_effects"):
            if not data.get(key): pending.append(f"environment {region}: {key} not authored")
        if data.get("streaming", {}).get("enabled") is not True:
            pending.append(f"environment {region}: world streaming not enabled")
        if data.get("production_status") not in ("PRODUCTION_READY", "PLAYABLE_FINAL"):
            pending.append(f"environment {region}: status is {data.get('production_status', 'UNSPECIFIED')}")
    checked.append(f"environment_regions={len(files)}")

def validate_missions_abilities():
    dialogue_registry = load_json(ROOT / "production/story/dialogue/dialogue-registry.json") or {}
    dialogue_entries = {entry.get("dialogue_ref"): entry for entry in dialogue_registry.get("entries", [])}
    for entry in dialogue_registry.get("entries", []):
        document = safe_path(f"production/story/dialogue/{entry.get('document', '')}", f"dialogue:{entry.get('dialogue_ref')}")
        if document:
            source = load_json(document) or {}
            node_ids = {node.get("node_id") for node in source.get("nodes", [])}
            if entry.get("node_id") not in node_ids:
                errors.append(f"Dialogue ref {entry.get('dialogue_ref')} points to missing node {entry.get('node_id')}")

    missions=list((ROOT/"production/missions").rglob("*.json"))
    for f in missions:
        if f.name == "README.md": continue
        d=load_json(f) or {}
        for key in ("mission_id","chapter_id","narrative_context","starting_conditions","objectives","required_interactions","dialogue_refs","enemy_configuration","rewards","failure_conditions","completion_conditions","next_mission_id"):
            if key not in d: errors.append(f"Mission {f.name} missing {key}")
        for ref in d.get("dialogue_refs", []):
            if ref not in dialogue_entries: errors.append(f"Mission {d.get('mission_id')} references unresolved dialogue {ref}")
        if d.get("implementation_status") != "IMPLEMENTED_IN_VERTICAL_SLICE":
            pending.append(f"mission {d.get('mission_id', f.stem)}: {d.get('implementation_status', 'STATUS_UNSPECIFIED')}")
    abilities=list((ROOT/"production/abilities").glob("*/ability.json"))
    for f in abilities:
        d=load_json(f) or {}
        for key in ("ability_id","unlock_chapter","energy_cost","cooldown_seconds","description","limitation","animation_clips","particle_effects","audio_events","visual_effects","upgrade_levels","unlock_condition","test_scenarios","implementation_status"):
            if key not in d: errors.append(f"Ability {f.parent.name} missing {key}")
        if d.get("implementation_status") != "IMPLEMENTED_IN_VERTICAL_SLICE": pending.append(f"ability {d.get('ability_id')}: {d.get('implementation_status')}")
        for field in ("animation_clips", "particle_effects", "visual_effects", "upgrade_levels", "test_scenarios"):
            if not d.get(field): pending.append(f"ability {d.get('ability_id')}: {field} not authored")
    checked.append(f"missions={len(missions)} abilities={len(abilities)}")


def validate_audio_events():
    registry = load_json(ROOT / "production/audio/audio-registry.json") or {}
    known_audio = {entry.get("audio_id") for entry in registry.get("assets", [])}
    events = load_json(ROOT / "production/audio/events/events.json") or {}
    for event in events.get("events", []):
        if not event.get("event_id") or not event.get("audio_ids"):
            errors.append(f"Audio event is missing an ID or audio references: {event}")
        for aid in event.get("audio_ids", []):
            if aid not in known_audio: errors.append(f"Audio event {event.get('event_id')} references missing audio id {aid}")
    checked.append(f"audio_events={len(events.get('events', []))}")

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--strict-production", action="store_true", help="fail when planned production assets are still pending")
    parser.add_argument("--report", default="reports/asset-validation.json")
    args=parser.parse_args()
    validate_characters(); validate_audio(); validate_audio_events(); validate_environments(); validate_missions_abilities()
    result={"project":"CinematicLife","checked":checked,"errors":errors,"pending_production_checks":pending,"strict_production":args.strict_production}
    out=ROOT/args.report; out.parent.mkdir(parents=True,exist_ok=True); out.write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    print("CinematicLife asset validation")
    for item in checked: print(f"  CHECKED {item}")
    for item in errors: print(f"  ERROR   {item}")
    for item in pending[:30]: print(f"  PENDING {item}")
    if len(pending)>30: print(f"  PENDING ... and {len(pending)-30} more")
    print(f"Report: {out.relative_to(ROOT)}")
    if errors or (args.strict_production and pending): return 1
    print(f"PASS: structural validation; {len(pending)} production validation checks remain open and explicitly tracked.")
    return 0

if __name__ == "__main__": sys.exit(main())
