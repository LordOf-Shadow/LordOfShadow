# Asset Production and Acquisition Pipeline

## Directory policy

- `production/**/source/`: editable Blender/DAW project files; protected originals.
- `production/**/game_ready/`: reviewed runtime deliverables and metadata.
- `app/src/main/assets/`: assets packaged directly by the Android application.
- `core/audio/src/main/res/raw/`: approved audio runtime resources.
- `tools/`: deterministic import, validation and conversion scripts.

## Intake process

1. Find the exact asset and source creator.
2. Read the individual asset's license and commercial redistribution terms.
3. Check attribution, modification, redistribution, marketplace-seat and source-file restrictions.
4. Add the reviewed record to `tools/assets/assets.lock.json` with URL, source page, license name/URL, SHA-256 and destination.
5. Run `python3 tools/assets/pipeline.py` (dry-run default).
6. Run `python3 tools/assets/pipeline.py --asset-id <id> --execute` only after review.
7. Preserve provenance sidecar and original license/credit file.
8. Validate format and import into a test scene before changing production registry state.

## Available tools

- `tools/assets/pipeline.py`: allowlist downloader, SHA-256 verification, duplicate-content detection, overwrite refusal, safe ZIP/TAR extraction with path/link checks and provenance sidecar. Dry-run is default.
- `tools/validate_assets.py`: validates JSON schemas/required fields, IDs, referenced files, GLB headers/lengths, WAV metadata/hashes and explicit pending output.
- `tools/blender/export_character.py`: headless Blender GLB exporter; requires authored mesh, armature and UV map; refuses overwrite and never saves source file.
- `.gitattributes`: Git LFS patterns for DCC source and large assets.

## Limitations

The downloader currently does not bypass authentication, paywalls, license acceptance or marketplace entitlements. It does not turn arbitrary archives into safe runtime assets or automatically optimize every format. GLB validation by header is structural only; use Khronos glTF Validator and an actual SceneView import test for final approval. LOD generation, texture compression, thumbnail generation and audio loudness analysis remain planned pipeline steps.
