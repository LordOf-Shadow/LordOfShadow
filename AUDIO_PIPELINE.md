# Audio Pipeline

## Runtime implementation

`:core:audio` owns Android audio playback. Music moods use MediaPlayer cross-fades; one-shot UI/weapon/footstep/magic sounds use SoundPool. App lifecycle pauses/resumes playback and releases players/pools. Missing one-shot loads are logged and skipped safely. This is not a spatial 3D audio mixer.

## Registry

`production/audio/audio-registry.json` records ID, file path, type/category, measured duration, sample rate, channels, sample bits, SHA-256, loop behavior, usage event, license/source note and optional language/character association. `tools/validate_assets.py` checks file presence, WAV readability, format metadata and content hash.

## Current contents

18 WAV files are included: menu/prison/stealth/escape/combat/boss/cloak/exploration music, rain/forest/mines/wind/prison ambience, UI selection, sword swing/hit, footstep and shadow magic. These are original generated project assets. They are procedural/electronic prototypes, not a professionally recorded orchestral score or voice acting.

## Required future production

Record Arabic and English dialogue with performer releases; capture clean dialogue, room tone and alternate takes. Produce separate close/far/occluded variants for important sounds. Author event mappings with random pitch/volume variation and cooldowns. Add audio ducking for dialogue/cinematics and low-pass underwater filtering. Test focus loss, Bluetooth routing, interruption, audio-device change, pause/resume and memory on physical phones.

## Import and licensing rules

Check the exact file's license and commercial rights, preserve its source page, author, attribution text, license URL, download date and hash. Freesound/OpenGameArt content is licensed per submission; never infer the pack's license from a website's homepage. Do not redistribute raw asset libraries as standalone files if their terms restrict it.
