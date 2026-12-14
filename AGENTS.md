# Nuclear entity damage

- Apply immediate nuclear weapon damage once on the owning server thread, before incremental terrain work changes cover. Persist one-shot completion for scheduled explosions and keep terrain pressure, ground ignition, prompt radiation, and fallout on their existing lifecycles.
- Use the existing weapon radius, yield, and burst profile to size the fireball, severe and outer thermal bands, and pressure reach. Preserve weapon definitions, relative strengths, and environmental limits.
- Query loaded living entities with the world's spatial query, reject out-of-zone candidates before tracing, and stop exposure checks at unavailable chunks. Direct heat requires a clear path. Blast shielding accumulates existing material resistance so weak cover can block heat while transmitting pressure.
- Keep creative immunity and native death hooks. Direct fireball exposure bypasses ordinary armor through the incineration source. Suppress ordinary drops and experience for confirmed incinerations, and cap observer particles and sounds per detonation.
- Route new nuclear weapons through the immediate damage pass once. Terrain helpers, visual-only effects, and separate pressure or fallout jobs must never repeat that pass.
