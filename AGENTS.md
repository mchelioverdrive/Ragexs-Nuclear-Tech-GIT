# Nuclear entity damage

- Apply immediate nuclear weapon damage once on the owning server thread, before incremental terrain work changes cover. Persist one-shot completion for scheduled explosions and keep terrain pressure, ground ignition, prompt radiation, and fallout on their existing lifecycles.
- Use the existing weapon radius, yield, and burst profile to size the fireball, severe and outer thermal bands, and pressure reach. Preserve weapon definitions, relative strengths, and environmental limits.
- Query loaded living entities with the world's spatial query, reject out-of-zone candidates before tracing, and stop exposure checks at unavailable chunks. Direct heat requires a clear path. Blast shielding accumulates existing material resistance so weak cover can block heat while transmitting pressure.
- Keep creative immunity and native death hooks. Direct fireball exposure bypasses ordinary armor through the incineration source. Suppress ordinary drops and experience for confirmed incinerations, and cap observer particles and sounds per detonation.
- Route new nuclear weapons through the immediate damage pass once. Terrain helpers, visual-only effects, and separate pressure or fallout jobs must never repeat that pass.

# Underworld design

- Keep the entire Underworld completable in Survival with an empty inventory. Weapons, armor, tools, food, protective gear, and technological equipment must remain optional. Every mandatory guardian encounter needs an equipment-free completion method.
- Present Cocytus's supernatural cold through atmosphere. Reserve freezing punishments primarily for condemned NPC souls.
- Keep environmental camera effects confined to rendering so movement, aiming, and interaction behave normally. Provide separate settings for camera shaking and frost overlays.
- Show cinematic titles when players enter each circle and recognizable location titles at important regional transitions. Keep gameplay responsive throughout the animation.
- On successful entry into Hell and successful escape, players surrender their material possessions by default. Preserve player identity, execution counts, and required progression data.
- Circle 4 punishes players who take designated wealth. They must return all stolen gold to its original deposits before continuing.
- Use Contrapasso where appropriate and give every reversible punishment an accessible resolution. Loss of items, death, or damage to a deposit must never permanently trap a player.
- Preserve confirmed working transportation and checkpoints when changing Underworld progression.
