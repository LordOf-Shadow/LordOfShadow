# LORD OF SHADOW — Complete Master Story Bible & 9-Chapter GDD

## 1. Narrative Overview & Core Premise

**LORD OF SHADOW** is a dark fantasy action RPG following **ADAM**, the imprisoned youngest prince of the Eclipse Kingdom. Seven years ago, King **DARIUS** sealed Adam inside the deepest dungeon beneath the Black Prison after discovering that the ancient **Shadow Core** had chosen Adam as its true living vessel.

Official decree brands Adam a traitor. In truth, Darius feared losing his stolen command of the Shadow Core and pitted Adam's own royal siblings against him as living locks across the realm. Stripped of title and memory of his birthright, Adam breaks free, survives the ruined lands, confronts each sibling, learns the blood secret of his dynasty, storms the Blood Gate, defeats Darius on the Eclipse Throne, and finally absorbs the Shadow Core inside its hidden Sanctuary to awaken as the **Lord of Shadow**.

> **Sequel Hook:** *"The heir has awakened. The true war begins now."*
> **Arabic:** «استيقظ الوريث... الآن تبدأ الحرب الحقيقية.»

---

## 2. Main Characters (Royal Bloodline)

| Character | Role | Chapter | 3D Asset (`app/src/main/assets/`) | Power / Narrative Arc |
|---|---|---|---|---|
| **ADAM** | Protagonist / True Heir | Ch 1–9 | `models/characters/heroes/adam/model/adam_master.glb` | Escapes prison, masters Shadow powers, undergoes **Shadow Transformation** |
| **KAEL** | Royal Heir (Elder Brother) | Ch 3 | `models/characters/bosses/kael/model/kael_royal_heir.glb` | Defends the Ruined Royal Fortress; defeat unlocks **Shadow Dash** |
| **LILITH** | The Dark Sister | Ch 4 | `models/characters/bosses/lilith/model/lilith_dark_sorceress.glb` | Rules the Tower of Dark Magic; defeat unlocks **Shadow Clone** |
| **SERAPHINA** | The Lost Sister | Ch 5 | `models/characters/bosses/seraphina/model/seraphina_phantom.glb` | Guards the Phantom Palace; defeat unlocks **Phantom Speed** |
| **DARIUS** | The Shadow King (Father) | Ch 8 | `models/characters/bosses/darius/model/darius_shadow_king.glb` | Final royal tyrant at Darius Castle; defeat unlocks the **Shadow Core Sanctuary** portal |

### Supporting Bosses & Factions
- **The Prison Commander** (Ch 1) — `bosses/prison_commander/model/armored_demon_lord.glb`
- **The Forest Guardian** (Ch 2) — `bosses/forest_guardian/model/antler_wraith.glb`
- **The Ancient Shadow Guardian** (Ch 6) — `bosses/ancient_shadow_guardian/model/lich_sorcerer.glb`
- **The Royal General** (Ch 7) — Royal Capital vanguard commanding the Blood Gate army
- **Prison Guards / Royal Knights / Legionaries** — `guards/prison_guard/`, `guards/medieval_knight/`, `guards/roman_legionary/`, `guards/ancient_warrior/`
- **Shadow Creatures & Cultists** — `enemies/blind_stalker/`, `enemies/dark_elf_warrior/`, `enemies/dark_mage/`, `enemies/grim_reaper/`, `enemies/shadow_knight/`

---

## 3. Complete 9-Chapter Campaign Structure

### Chapter 1 — The Prisoner (`PRISON`)
- **Location:** Adam's Prison (Lower Black Dungeon & Gatehouse).
- **Mission:** Break free from the cell, recover the metal fragment/royal decree clue, steal the Prison Key, survive patrolling guards, and defeat **The Prison Commander** to unlock the eastern portcullis.
- **Enemies:** Prison Guards, Alley Archers, Elite Guard, Shadow Beast, **The Prison Commander (Boss)**.
- **Key Dialogue:** Adam reads the pre-dated royal decree; the dying Prison Commander reveals Darius never ordered Adam's death—only his containment.
- **Reward / Transition:** Eastern staircase portal opens to **Chapter 2: The Forgotten World**.

### Chapter 2 — The Forgotten World (`SHROUDED_FOREST`)
- **Location:** Shadow Forest (mist-choked woods & ancient shrines).
- **Mission:** Awaken the 3 forest shrines (Root, Mist, Moon) while evading Shadow Wolves and Mist Rangers, then defeat **The Forest Guardian**.
- **Boss Phases:** Phase 1 sweeping antler cleaves; Phase 2 mist surge & rapid charge slams below 50% HP.
- **Key Dialogue:** Adam realizes the entire forest reacts to his unstable shadow mark.
- **Transition:** Shrine portal leads to **Chapter 3: The Betrayer**.

### Chapter 3 — The Betrayer (`FROST_BRIDGE`)
- **Location:** Ruined Royal Fortress / Glacier Bridge.
- **Mission:** Cross the frozen battlements, defeat the Frost Knight vanguard, and duel **Kael — The Royal Heir**.
- **Power Unlocked:** **Shadow Dash** (`dashUnlocked = true`) — high-speed umbral dash with invulnerability frames.
- **Key Dialogue:** Kael mocks Adam as a broken heir before acknowledging his strength upon defeat.
- **Transition:** Fortress gate leads to **Chapter 4: The Dark Sister**.

### Chapter 4 — The Dark Sister (`ROAD_OF_BANNERS`)
- **Location:** Tower of Dark Magic / Storm Pass.
- **Mission:** Fight through Storm Stalkers, Ravine Archers, and Rogue Outriders to confront **Lilith — The Dark Sorceress**.
- **Power Unlocked:** **Shadow Clone** (`shadowCloneUnlocked = true`) — upgrades Shadow Strike with bonus damage (`62 -> 88`), shorter cooldown, and twin shadow afterimages.
- **Key Dialogue:** Lilith warns that Darius fears the Core awakening inside Adam, then yields her illusion art.
- **Transition:** Ravine gate leads to **Chapter 5: The Lost Sister**.

### Chapter 5 — The Lost Sister (`ROYAL_SIEGE`)
- **Location:** The Phantom Palace (outer royal colonnade).
- **Mission:** Breach the Royal Vanguard, Palace Knights, and Marksmen to duel **Seraphina — The Phantom Warrior**.
- **Power Unlocked:** **Phantom Speed** (`phantomSpeedUnlocked = true`) — enhances Shadow Dash with lower energy cost, shorter cooldown (`1.05s -> 0.75s`), extended invulnerability (`0.50s`), and a brief shadow cloak veil.
- **Key Dialogue:** Seraphina tests whether Adam carries true resolve rather than blind vengeance.
- **Transition:** Palace gate opens to **Chapter 6: The Blood Secret**.

### Chapter 6 — The Blood Secret (`CRYPT`)
- **Location:** Ancient Shadow Temple (`shadow_sanctum`).
- **Mission:** Awaken the 3 sacred seals (*Control*, *Restraint*, *Sacrifice*), defeat **The Ancient Shadow Guardian**, and claim the Shadow Cloak altar.
- **Narrative Reveal:** The Royal Bloodline Record confirms the Shadow Core chose Adam at birth; Darius built the prison and divided his children to keep the throne for himself.
- **Transition:** Temple portal leads to **Chapter 7: The King's Army**.

### Chapter 7 — The King's Army (`BLOOD_GATE`)
- **Location:** Royal Capital approach — The Blood Gate.
- **Mission:** Break the fortress blockade, eliminate Gate Vanguards and Rampart Archers, and defeat **The Royal General** to seize the castle gate key.
- **Transition:** Blood Gate portal opens directly into **Chapter 8: The Shadow King**.

### Chapter 8 — The Shadow King (`ROYAL_THRONE`)
- **Location:** Darius Castle — Eclipse Throne Hall (3-tier dais, rose window, grand colonnade).
- **Mission:** Cut through the Royal Guard and Eclipse Knight escort, then face **Darius — The Shadow King**.
- **Boss Phases:**
  - *Phase 1:* Heavy royal greatsword cleaves with long telegraph windows for parry punishes.
  - *Phase 2 (<50% HP):* Shadow Eclipse Surge — faster movement, danger-ring slam waves, and relentless pressure.
- **Transition:** Defeating Darius does **not** end the story — it shatters his seal and unlocks the eastern Sanctuary portal (`exitPosition = (1420, 460)`) to **Chapter 9: Lord of Shadow**.

### Chapter 9 — Lord of Shadow (`OATH_OF_FLAME`)
- **Location:** The Shadow Core Sanctuary.
- **Mission:** Fight past the final Sanctuary Sentinel, Obsidian Guardian, and Eclipse Knight, then interact with the **Shadow Core Altar** (`cloakPedestalPosition = (1110, 460)`).
- **Powers Unlocked:** **Shadow Absorption** & **Shadow Transformation** (`shadowCoreAbsorbed = true`, full heal, +2 Levels, +100 Shadow Shards).
- **Finale & Sequel Hook:** Triggers the **LORD OF SHADOW** victory ending screen with the closing prophecy:
  > *"The heir has awakened. The true war begins now."*

---

## 4. Open-World Side Zones
- **Forgotten Village (`CITY_OF_ASH`)** — Optional stealth/patrol zone containing royal decree evidence and alternate route to the Blood Gate.
- **Underground Caves (`DROWNED_MINES`)** — Flooded cavern tunnels guarded by a Stone Golem and Undead Sentinel, linking toward the Ancient Shadow Temple.

---

## 5. Progression & Ability Chain
1. **Cell Break & Combat Basics** (Ch 1): Combo strikes, Parry, Tactical Dodge, Sword Draw animation, Stealth Crouch, Stone Distraction.
2. **Shadow Dash** (Ch 3 — Kael): High-speed dash with invulnerability frames.
3. **Shadow Clone** (Ch 4 — Lilith): Empowered Shadow Strike with dual shadow afterimages and reduced cooldown.
4. **Phantom Speed** (Ch 5 — Seraphina): Faster, cheaper Shadow Dash granting a temporary shadow cloak veil.
5. **Shadow Absorption & Shadow Transformation** (Ch 9 — Shadow Core Sanctuary): Full ascension into **Lord of Shadow**.

---

## 6. Asset Pipeline Note
All 38 validated mobile-ready GLB files (53.62 MB) live under `app/src/main/assets/models/`, including 19 newly fetched GitHub GLB assets organized under `models/characters/<category>/<id>/{model,textures,animations,metadata}/`. See `reports/glb_import_report.json` and `app/src/main/assets/models/characters/catalog.json` for full inventory and the 7 oversized (>8.5 MB) raw source models withheld pending mobile decimation.
