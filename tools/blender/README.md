# Blender character export

Use a version of Blender with the Khronos glTF 2.0 exporter bundled. Keep `.blend`
source files under `production/characters/source/<character-id>/`; export game-ready
GLB files to a separate `production/characters/game_ready/` or app asset path.

`export_character.py` is intentionally non-destructive: it refuses to overwrite an
existing target, requires mesh + armature + UV data, exports GLB and never saves the
source blend. It does not sculpt, retopologize, unwrap, rig, weight-paint, create
facial shapes, author animations, or produce LODs automatically. Those remain DCC
artist tasks and must be validated before changing a registry record to `READY`.
