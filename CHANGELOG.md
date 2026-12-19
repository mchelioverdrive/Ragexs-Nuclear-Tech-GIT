2026-12-13 22:38 — Fix nuclear blast damage and incineration

Nuclear weapons now resolve fireball, thermal, and blast hits once against loaded entities before terrain processing. Damage zones scale with the weapon, and cover shields direct heat separately from blast pressure. Fireball deaths bypass ordinary armor, suppress ordinary loot and experience, and send a capped effect to nearby clients.

2026-12-13 22:38 — Repair weapon and supply crate loot

Weapon crates once again drop weapons, with matching ammunition and an ammo container. Supply crates now provide medicine, canned food, crafting materials, lighting, and stock rockets. Crowbar-opened crates now validate loot before removing the block and warn when a pool has no valid entries.

2026-12-13 22:39 — Expand restraint and execution devices

Added new manual restraint devices, mechanical variants and a fluid cauldron using RTM process heat. The new devices share captive ownership, persistence and release with the existing execution devices. Added machine-tab icons, crafting recipes, device controls and individual configuration switches while preserving the original Brazen Bull registration.

2026-12-13 22:55 — Greek mythological creatures and labyrinths

Added the Minotaur, Golden Ram, Cetus, Charybdis, and Chimera with original models, textures, animations, positional sounds, spawn eggs, and drops. The creatures have distinct habitat and combat behaviors, and server owners can tune their spawning, attributes, and special abilities.

Minotaurs guard procedurally generated underground labyrinths in new Overworld terrain. Golden Rams regrow their fleece by grazing, and one fleece upgrades a golden apple. Cetus can attack swimmers and occupied boats. Charybdis pulls nearby swimmers and boats into a whirlpool without changing water blocks. The Chimera attacks with three independently animated heads.

2026-12-14 01:03 — Add Charon and the Greek Underworld

Villager executions with a recorded operator now count toward a cumulative sentence. Eligible players wake on the shore of Acheron after normal death and respawn. Charon ferries passengers to the Gates, where the road passes through Asphodel, a dead forest, the Styx and the Fields of Punishment to the escape altar in Tartarus. The threshold, dimension ID, atmospheric effects and death transport are configurable. Server operators can release trapped players with `/underworld release <player>`.

2026-12-15 00:41 — Expand the Underworld into Dante's nine circles

Charon now leads to Limbo and judgment by Minos. Added the descent through the City of Dis, the three rings of Violence, the ten trenches of Malebolge, and the frozen regions of Cocytus. Regional creatures, hazards, and transport encounters lead to a passage beneath Lucifer. Player checkpoints and passage permissions persist after death or disconnection, and escape preserves the execution ledger. The original Underworld dimension ID and Acheron remain in use.

2026-12-15 20:08 — Add special judgment for HBM cape accounts

HbMinecraft and the archived HBM cape recipients respawn beside Lucifer after deaths outside the Underworld. This sentence has a dedicated arrival cue and configurable UUID and username lists. The execution ledger, normal death drops, and Lucifer's escape passage still apply.

2026-12-16 19:43 — Make Cocytus traversable and add Underworld entry titles

Cocytus now conveys its cold through configurable shivering, frost, snow, and wind. Passive exposure damage, Slowness, and wind knockback no longer affect travelers on the frozen lake. The passage beneath Lucifer retains its existing requirements and now names the route and escape interaction explicitly.

Localized cinematic titles mark each circle, major landmarks, and the ten trenches of Malebolge. Title timing, scale, sound, and regional detail are configurable.

2026-12-16 19:59 — Add empty-handed Underworld progression and the punishment of Greed

Guardians can be passed using equipment-free trials at every progression difficulty. The Underworld preserves hunger, offers recovery at checkpoints and in shelter, and conveys the cold of Cocytus through atmosphere. Underworld entry and escape clear carried gear and experience by default. Circle 4 holds travelers who take its designated gold until they return it to the original deposits, where lost gold can also be recovered. Underworld title packets can be registered on dedicated servers without loading client-only classes there.

2026-12-18 01:22 — Correct Underworld passages, progression, and survival mechanics

Opened the blocked eastern passage of Dis and persisted the Angel's portcullis state. Malebolge's sixth trench now has an illuminated alternate bridge, and existing passage chunks receive one-time terrain repairs. Lit road gates recognize authorized arrivals, while `/underworld objective` and named guardian trials explain the remaining requirements. Direct judgments retain their circle exemptions, and respawns recover a safe regional checkpoint.

Nessus, Geryon, and Antaeus use improved passenger handling, and the Giants' Well has clearer dialogue, giant proportions, restraints, and a lowering animation. Eternal fire uses the registered vanilla fire animation. Underworld food and saturation stay full without vanilla natural regeneration or starvation, while the player's saved food state returns on departure.

2026-12-18 03:30 — Enforce Underworld confinement for listed UUIDs

The server now suppresses Creative mode and elevated commands for players listed in `specialJudgmentUUIDs` inside the Underworld. It blocks unauthorized teleportation and dimension transfers while keeping checkpoints, progression, and operator release available. Players who enter in Creative return to that mode on authorized departure.

2026-12-18 04:52 — Add McDonald's cashier and food orders

New restaurant builds spawn a cashier who sells existing RTM foods for five to seven emeralds. The server fills one in five orders correctly and substitutes a different menu item otherwise. Each purchase sends one randomized cashier line, with consecutive repeats excluded. Chicken nuggets, cheese quesadillas, and strawberry ice cream now have portion-based hunger and saturation values.

2026-12-18 16:26 — Generate land oil wells and offshore rigs

New Overworld terrain can generate pumpjack yards and seabed-supported derrick platforms above existing oil seams. Both use native drills, separate crude oil and raw natural gas lines, on-site storage, and maintenance shelters. Generated bores stop producing when their reachable oil is depleted. Each site has independent generation settings.

2026-12-18 16:39 — Add persistent oil infrastructure fires

Breached drills and tanks burn their stored crude oil. Ruptured ducts burn crude supplied by adjacent fluid lines. Fires produce local flames, smoke and soot, and their fuel and shutoff state survive chunk reloads. Players can use emergency shutoff controls and restore damaged machinery with existing repair tools.

2026-12-18 20:34 — Correct land and maritime structure placement

Land sites use surveyed dry foundations, and ocean temples verify open water across their footprint. Scattered and legacy structures align before their first slice. Added controls for fixed landmarks, neighborhood selection, and Gemini structure intervals. Raised the default frequency of several rare structures while honoring existing numeric settings.
