# CinematicLife — Asset Sources and Acquisition Review

**Research date:** 2026-12-28  
**Sources reviewed:** 32 official asset libraries, marketplaces, DCC tools and mocap/character tools.  
**Acquisition rule:** A website-wide license is not a substitute for the license attached to an individual download. Preserve the exact asset page, license text/version, author, download URL, date, hash and required attribution beside every imported binary.

## Preferred sources for this project

| Priority | Source | Best content for this project | License position | Android/game production guidance | Status |
|---:|---|---|---|---|---|
| 1 | [Poly Haven](https://polyhaven.com/) | PBR stone, metal, fabric, wood, HDRIs and selected models | All site assets are CC0 | Download 1K/2K maps for mobile, bake maps, reduce channels only when visually safe; record asset slug and SHA-256 | **Preferred**; no new download included in this build |
| 2 | [ambientCG](https://ambientcg.com/) | PBR materials, terrain, stone, concrete, ground and HDRIs | CC0 1.0; asset files can be used in commercial games | Use 1K/2K resolution on mobile; pack AO/roughness/metallic only after shader convention is fixed | **Preferred** |
| 3 | [Quaternius](https://quaternius.com/) | Modular buildings, environment kits, stylized characters, props and animation packs | Quaternius Asset License v1.0: free commercial game use, no attribution; do not resell/redistribute source assets as assets | Better for modular prototyping; inspect art style and poly density before mixing with realistic hero assets | Preferred for blockout / stylized kits |
| 4 | [Kenney](https://kenney.nl/assets) | UI, props, icons, audio and prototypes | Kenney's asset packs are generally CC0; verify the pack page/zip | Great for prototyping and UI; not the final realistic character set | Preferred for UI/prototyping |
| 5 | [Sonniss GDC Audio Bundle](https://gdc.sonniss.com/) | Weapon Foley, impacts, footsteps, creatures, ambiences, designed effects | 2026 bundle states royalty-free, commercial use, no attribution and unlimited projects | Download specific bundle, retain included license and supplier credits/metadata; batch compress/select loops | **Preferred audio source** |
| 6 | [OpenGameArt](https://opengameart.org/) | Music, SFX, sprite/UI art, low-poly props and occasional 3D assets | License is per item (CC0, CC-BY, GPL and others appear) | Do not bulk-download without reading each asset's license and credit block | Approved only per-item |
| 7 | [Freesound](https://freesound.org/) | Detailed footsteps, metal, rain, breathing, creature and environment Foley | Per-sound license varies; CC0/CC-BY and other terms can appear | Filter to CC0 or suitable CC-BY for commercial use; record sound author and provide attribution where required | Approved only per-sound |
| 8 | [Pixabay](https://pixabay.com/) | Music, ambient sound, UI effects and reference imagery | Pixabay Content License; review restrictions and prohibited redistribution/use per track | Do not redistribute audio as a standalone sound pack; verify that audio is not a recognizable third-party recording | Candidate |
| 9 | [ZapSplat](https://www.zapsplat.com/) | Large SFX library: fantasy, human, foley, war, nature and UI | Basic free account permits commercial use with attribution under the 2026 Standard License; Premium removes attribution subject to terms | Attach “ZapSplat” credit for Basic downloads; keep download-account/track records | Candidate; license tracked per sound |
| 10 | [Incompetech](https://incompetech.com/music/royalty-free/) | Cinematic orchestral, suspense, ambient and tension beds | Track offers may use free Creative Commons with credit or paid standard license | Select track-specific license; put attribution in credits for CC option | Candidate |
| 11 | [Sketchfab](https://sketchfab.com/) | Human characters, armor, castle props, monsters, weapons and environment objects | License is selected per downloadable model; CC0/CC-BY/CC-BY-SA and Standard terms may differ | Check downloadable status, texture rights, rig/animation rights and commercial use; avoid “editorial only” | Strong catalog; per-model audit required |
| 12 | [Fab](https://www.fab.com/) | High-quality characters, medieval environment kits, VFX, materials and audio | Fab Standard License allows commercial projects and compatible tools; the full EULA controls | Filter for downloadable source formats (FBX/GLB/Blender/texture), not reference-only; retain receipt and EULA snapshot | Strong paid source |
| 13 | [TurboSquid](https://www.turbosquid.com/) | Hero props, detailed armor, buildings, weapons, creatures and vehicles | Royalty Free model license generally permits games/mobile use after purchase unless model specifies otherwise; editorial use restrictions apply | Verify the exact model license and whether rig/texture files are included | Strong paid source |
| 14 | [CGTrader](https://www.cgtrader.com/) | Character models, medieval architecture, weapons, creatures and props | Seller selects license; product page terms control (royalty-free commercial or editorial) | Buy only products explicitly licensed for commercial games; keep invoice, terms and product page | Strong paid source |
| 15 | [Blendkit](https://www.blendkit.com/) | Blender-ready materials, models, scenes and HDRIs | Royalty Free or CC0; both allow commercial use, but RF prevents standalone resale/redistribution of the asset | Download through BlenderKit add-on; preserve license metadata | Candidate |
| 16 | [Poly Pizza](https://poly.pizza/) | Low-poly props, vegetation, buildings and environment models | Individual models can use CC0 or CC-BY | Good for distant LODs and prototypes; not final close-up hero assets without modification | Candidate; per-model audit |
| 17 | [Blender Studio Open Movies](https://studio.blender.org/films/) | Source scenes, rigs, characters, animation and VFX breakdowns | Varies by film/project and asset; many open-movie resources use Creative Commons variants | Read each project's credits/license; useful for learning production pipelines and animation studies | Research / selected files only |
| 18 | [Mixamo](https://www.mixamo.com/) | Humanoid characters, locomotion, combat, jumps, reactions and retargeted animation | Subject to Adobe/Mixamo terms; permitted use in game projects is not a blanket right to resell source assets | Retarget through Blender or a rig pipeline; maintain consistent skeleton mapping; review current Adobe terms | Preferred animation prototyping source |
| 19 | [ActorCore](https://actorcore.reallusion.com/) | Motion capture animations, combat, movement, facial motions and characters | Product/account/license-tier terms apply | Check game use, seat count, redistribution restrictions and export format before purchase | Paid mocap candidate |
| 20 | [Rokoko](https://www.rokoko.com/) | Motion capture clips and creator mocap workflow | Current free/paid plan and library terms must be checked for each download | Useful source motion; clean foot contacts, root motion and retarget in Blender | Candidate |
| 21 | [Cascadeur](https://cascadeur.com/) | Physics-assisted character animation and keyframe refinement | Software license varies by plan; the created animation's commercial rights are governed by plan terms | Use for bespoke anticipation/impact/recovery and boss finisher polish; verify export rights | Production tool candidate |
| 22 | [AccuRIG](https://actorcore.reallusion.com/auto-rig) | Automatic character rigging | Reallusion software and content terms apply | Use as a starting rig, then check deformation, hierarchy and bone naming in Blender | Pipeline tool candidate |
| 23 | [Ready Player Me](https://readyplayer.me/) | Stylized avatars and GLB avatar pipeline | Platform/SDK terms apply; not a source for bespoke AAA hero content without license review | Not selected for Adam/Darius; may be useful for temporary NPC tests | Not selected for final hero characters |
| 24 | [VRoid Studio](https://vroid.com/en/studio) | Anime-styled humanoids and VRM avatars | VRoid terms and per-item restrictions apply | Style mismatch for grounded dark fantasy; VRM-to-GLB conversion may lose features | Not selected for hero art |
| 25 | [MakeHuman](http://www.makehumancommunity.org/) | Base human meshes and anatomy blockouts | Software, community assets and generated content may have distinct terms; inspect included license files | Can generate starting proportions; requires bespoke sculpt, retopo, materials and rig before final use | Prototype only |
| 26 | [MB-Lab](https://github.com/animate1978/MB-Lab) | Procedural human character generation for Blender | Check software repository and each bundled/generated asset license separately | Useful for base meshes, not a shortcut to bespoke art direction | Prototype only |
| 27 | [CGBookcase](https://www.cgbookcase.com/) | PBR tileable surface materials | Site materials are presented as CC0; preserve exact material page/version | Strong for mobile-friendly walls, rough stone, floors and wood after resolution reduction | Candidate |
| 28 | [Textures.com](https://www.textures.com/) | Photogrammetry textures and surface scans | Account/credit and license tiers; per-file terms apply | Use as texture source with appropriate commercial tier; no raw texture redistribution | Paid candidate |
| 29 | [3DTextures.me](https://3dtextures.me/) | PBR surface materials | Per-site license should be verified before each download; do not assume CC0 without current page proof | Useful for walls, floors and fabric once license status is documented | Pending legal review |
| 30 | [TextureCan](https://www.texturecan.com/) | PBR textures and surface maps | Check current site license and individual asset restrictions | Good material search candidate; run mobile resolution/format optimization | Pending legal review |
| 31 | [Free3D](https://free3d.com/) | Free 3D models for props, weapons, buildings and characters | License varies by asset/uploader; “free” does not imply commercial rights | Download only with explicit commercial license; check embedded materials and source authors | Per-asset audit required |
| 32 | [CGTrader / Fab publisher stores](https://www.fab.com/) | Complete modular medieval environment and character packs | Product/publisher license and marketplace standard license apply | Prefer consistent art packs; check whether files include LODs, collisions, lightmaps, source project and optimization | Paid production source |

## Asset acquisition priorities

### Characters

- First choice: commission or create bespoke high-poly human sculpts in Blender. Use third-party base meshes only where the asset license and generated derivative terms are explicit.
- For animation prototyping, Mixamo or ActorCore motion can establish timing, but final Adam/Darius/Azran/Kael/Layan clips should be retargeted, cleaned and customized to the game rig.
- Do not use random Sketchfab characters as final heroes without checking facial rig, skeleton hierarchy, texture provenance, commercial rights, and whether animation clips can be redistributed inside a commercial game.

### Prison, palace and city

- Build modular architecture kits in Blender: wall straight/corner, arch, cell bars, hinge door, lock, stair, balcony, pillar, buttress, market stall, tower and bridge.
- Use Poly Haven / ambientCG for licensed PBR material foundations; bake material channels and keep mobile texture budgets.
- Use Quaternius/Kenney as blockout helpers only if the art style is appropriate; avoid mixing unrelated stylized packs in final shots.

### Audio

- Prioritize Sonniss GDC 2026 for licensed commercial SFX, then per-item Freesound CC0/CC-BY where useful.
- Record Arabic and English dialogue specifically for the named characters; do not use synthetic stock voice impersonations of actors.
- Audio clips presently in the project are original generated WAV assets; the project still needs author/source-generation notes added before a commercial release audit is complete.

## Acquisition ledger policy

Every download must be added to `production/audio/audio-registry.json` or the relevant character/environment manifest, then to `ASSET_CREDITS.md` with:

- asset id, original filename, exact source URL and download timestamp;
- author/publisher, exact license name/version and the archived license text;
- SHA-256, dimensions/duration, sample rate/channels where applicable;
- modifications (trim, retarget, resize, compression, repackaging);
- where it is used in the game and required attribution text.

The asset downloader is `tools/assets/pipeline.py`. It defaults to dry-run, refuses overwrite and only downloads entries explicitly reviewed in `tools/assets/assets.lock.json` with a SHA-256 and license URL. The lock file is intentionally empty today; this avoids adding unreviewed marketplace files or huge downloads to the project.

## License evidence consulted

- Poly Haven CC0: https://polyhaven.com/license
- ambientCG CC0: https://docs.ambientcg.com/license/
- Quaternius Asset License v1.0: https://quaternius.com/license
- Sonniss 2026 commercial / royalty-free bundle: https://gdc.sonniss.com/
- ZapSplat Standard License (2026): https://www.zapsplat.com/license-type/standard-license/
- Fab Standard License: https://www.fab.com/eula
- TurboSquid model license: https://www.turbosquid.com/licensing
- Blendkit licenses: https://www.blendkit.com/docs/licenses/
- CGTrader product-specific terms: https://www.cgtrader.com/discover/sell-3d-models
- Freesound license help: https://freesound.org/help/faq/
- Sketchfab license help: https://sketchfab.com/licenses

No third-party asset file was downloaded in this preparation pass. This is deliberate: current upstream sources and broad licenses can be researched, but there was no per-item selection/clearance, hash, or source attribution record to attach to a specific downloaded character or environment file. The approved downloader and ledger are in place for the next procurement batch.
