# Combat System

## Combat philosophy

Combat should reward spacing, timing and enemy-reading rather than button mashing. Every action requires a startup, active and recovery window; hit confirmation must be deterministic and should dispatch a gameplay event that can drive audio, VFX, camera response and AI reaction.

## Current implementation

The domain currently contains combat data and event hooks used by the vertical slice. The guard encounter is a lightweight stealth/escape interaction. There is not yet a complete authored attack hitbox system, parry window, combo chain or boss combat implementation. Sword audio should not be mistaken for hit detection.

## Target attack data contract

Each attack record should include: `attack_id`, `weapon_id`, startup/active/recovery frames, damage, stamina/energy cost, reach, radius/shape, cancel windows, hit reaction, poise/stagger, root-motion policy, VFX event, audio event, camera impulse and test scenarios.

## Planned move sets

- Light chain: fast horizontal/diagonal strikes with narrow active windows.
- Heavy strike: slower startup, high guard damage and punishable recovery.
- Dodge: invulnerability only in a short authored window; costs stamina/energy.
- Block/counter: directional defense with timing-based counter opportunity.
- Stealth takedown: requires awareness/position constraints and contextual animation.
- Shadow Dash: short reposition with cooldown and energy cost; currently the first unlocked power in the vertical slice, while a fully authored animation/VFX set remains pending.

## Enemy archetypes (design)

Prison guard: patrol, investigate noise, chase, call alert. Royal soldier: formation and pressure. Archer: keep distance and reposition. Heavy knight: slow but resilient guard break. Shadow hunter: detects invisibility traces. Brother bosses: multi-phase attack patterns with tells and arena hazards.

## Boss pattern specification

A boss phase must define health threshold, allowed move set, tell durations, recovery windows, phase transition, summon/arena state, punish openings and a clear failure/retry condition. Darius, Azran and Kael have distinct profiles in design data; they are not yet playable bosses.
