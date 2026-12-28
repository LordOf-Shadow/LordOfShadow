# Game Design Document — Lord of Shadow

## Product vision

A third-person dark-fantasy action-adventure for Android. Adam, the imprisoned heir of the Eclipse Court, uncovers why his father Darius confined him and slowly earns control of a sentient Shadow Cloak.

## Current playable slice

The implemented slice covers the prison escape and the first crypt trial. The player navigates the prison, observes the guard's state, uses a distraction, steals a key, unlocks the gate and escapes. The next playable segment visits a crypt, activates three seals, obtains the Shadow Cloak and unlocks Shadow Dash. The slice has local checkpoint persistence.

## Core loop (target)

Explore → read enemy/environment cues → choose stealth or combat → solve traversal/environmental interactions → earn story/ability progress → upgrade/loadout → unlock the next region.

## Pillars

1. **Readable tactical stealth:** guard vision/hearing and suspicion must communicate clearly.
2. **Weighty third-person action:** authored animation, attack windows, recovery and hit reactions matter.
3. **Narrative discovery:** environmental evidence and conflicting character motives reveal the family mystery.
4. **Shadow power with a cost:** abilities consume energy and create exposure/cooldown trade-offs.
5. **Mobile-first clarity:** touch controls, readable HUD and scalable visual settings.

## Controls (current slice)

Landscape touchscreen; virtual movement pad, drag-to-orbit camera, interaction and contextual combat/action buttons. Final remappable layout and external controller support remain planned.

## Progression target

Shadow Dash is the first unlocked ability. Other planned powers are defined in JSON manifests but not all are playable. The cloak is earned after the crypt's three seals, not granted in the prison opening.

## Campaign length

The full campaign target is at least 120 minutes on a normal first playthrough. This is a design target, not a measured completion time. Only the prison/crypt vertical slice is currently implemented.

## Content feature status

| Feature | Status |
|---|---|
| Prison escape | Implemented vertical-slice rules and screen flow |
| Crypt seal trial | Implemented progression logic |
| Shadow Dash | Implemented slice unlock/cast path; visual/animation production incomplete |
| Remaining nine abilities | Data-only definitions |
| Boss encounters | Design/character records only |
| Open world streaming | Not implemented |
| Underwater exploration | Not implemented |
| Adaptive music | Implemented for current chapter/event moods |
| Arabic/English dialogue voice recordings | Not produced |
