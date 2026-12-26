2026-12-26 03:52 — Secure woodchipper landings

The woodchipper now catches mobs inside the hopper and intercepts direct fall damage on the rim, including horse landings. Captured mobs stay centered while their AI and jumping are suspended. The existing processing sequence retains the individual cut timings, effects and drops.

2026-12-26 03:42 - Automatic woodchipper mob intake

Powered woodchippers now automatically capture compatible mobs whose hitboxes reach the hopper rim or opening, without requiring restraints or a right-click. Wide animals and small mobs share the same rotated intake detection, and the existing server-owned restraint and processing sequence handles each occupant. Automatic capture respects the entity processing settings, clear space and power requirements; players still require explicit PvP-checked interaction.

2026-12-26 02:56 - Stage animal processing and fade woodchipper blood

The woodchipper accepts restrained passive animals, including horses, donkeys, mules, bats and compatible modded animals. Intake speed, struggling, distress calls and the amount of spray follow the animal's size and progress. Quadrupeds lose their rear legs before their front legs. Birds and bats release their own wings. The final strike releases the head and runs normal animal loot handling. Villagers retain their four cuts and staged flesh payout.

Detached parts use the animal's actual model joints, texture and render layers. This preserves details such as dyed or sheared fleece, horse markings, collars, saddles and mooshroom mushrooms. Each part samples local light and fades at the end of its configured lifetime. Spray and limb contacts leave marks on the struck surface. Woodchipper marks hold for about 22 seconds and fade out around 30 seconds, with a small timing variation and the shared lifetime setting as an upper limit.

2026-12-26 02:12 — Stabilize woodchipper limbs and surface blood

Detached limbs now render with their own depth and culling settings. The cut faces sit just outside the skin, and the model accounts for its rotation when settling. The villager torso includes the body beneath the open robe collar. Blood marks follow the impact point, clip to the supporting face and overlap in a single depth-tested batch. They remain at full opacity for 100 seconds and fade over the final 20 seconds by default.

Adult villager spray and flesh fragments increase by about 40% over the full staged counts. Each burst can leave four spray marks plus limb contacts. Coincident emissions carry over to the next tick. The previous default particle limits, mark limit and lifetime migrate once. See the configuration guide for the new defaults.

2026-12-26 01:48 — Stage villager flesh drops and woodchipper impact marks

Villagers now yield five pieces of flesh across the four cuts. The server records each payout on the villager to prevent duplicates after a release or reload. Modpacks can supply a Just Enough Flesh registry name through `woodchipperVillagerFleshItem`. Missing items fall back to RTM Flesh.

Adult debris has more varied sizes and trajectories. Outlet spray and debris leave marks on contact with solid surfaces. Blood marks now default to three minutes with a gradual fade. Baby cuts add small wood chips that remain visible with gore disabled. Clients limit active limbs, marks and impact checks.

2026-12-26 01:12 — Support baby villagers in the woodchipper

Baby villagers can be handcuffed and escorted to an enabled woodchipper. Their intake runs 25% faster, with a strike every 16 powered ticks. The four cuts use the same hopper sequence as adults, with smaller debris, a gentler shake and scaled spray. The final burst retains the correct size after the villager disappears.

2026-12-26 00:55 — Stage villager processing at the woodchipper hopper

The woodchipper now ejects a villager's legs, torso, arms and head in sequence. Each cut hides the corresponding model section and triggers a crunch, blood spray and flesh fragments. The head requires a fatal strike. The animation uses a smoother shake and preserves completed cuts through pauses and chunk reloads. Other supported humanoids retain their final ejection.

2026-12-26 00:35 — Synchronize woodchipper limb ejection with processing

The outlet now ejects body parts once when the woodchipper's fatal strike completes processing. The first grind still produces its spray and small fragments. Pausing or releasing a captive before completion prevents premature ejection.

2026-12-26 00:08 — Complete woodchipper body-part ejection

The first grind now ejects a head, torso, both arms and both legs once per eligible humanoid captive. The parts use the occupant's skin and share the existing particle budget with a denser blood spray.

2026-12-25 23:26 — Expand woodchipper effects

Powered woodchippers now spray blood from the hopper and chute, eject tumbling villager limbs, and animate struggling villagers in time with the grinder. The motor changes pitch under load and stops on interruption or unload. Server owners can tune gore intensity, particles per burst, and fragment lifetime in the woodchipper settings. Shared execution effect limits and client gore preferences still apply.

2026-12-25 23:05 — Fix execution blood decal rendering crash

Blood decals now read the interpolated camera position directly from Minecraft's EntityFX class to avoid a static field lookup error when rendering splatters.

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

2026-12-18 04:51 — Add delayed food and energy drink aftereffects

Fast foods and energy drinks can cause individually configurable nausea, weakness, hunger, and mining fatigue. Pending effects persist in player saves and take hold after about 30 real-world minutes or completed bed sleep. Repeated consumption keeps a single pending dose per potion type.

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

2026-12-18 16:39 — Add six Overworld structure sites

Added Great Pyramids, the Alder County Tax Office, the Dry Basin Field Annex, residential suburbs with paved roads, the abandoned Lark Freight Storage Yard, and the underground Pine Ridge research facility. The sites use original NBT templates, biome and terrain rules, and existing RTM loot pools. Each site has its own world generation controls and can appear during new exploration.

2026-12-18 16:39 — Generate glaciers in snowy Overworld biomes

New cold terrain can form packed-ice glaciers with uneven snow cover and winding crevasses. Glacier radius and frequency are configurable. The terrain pass writes only to air in newly generated chunks before structure population and skips previously saved chunks.

2026-12-18 16:38 — Require a hold for direct restraint interactions

Handcuffs, straight jackets, syringes, tasers, equipment removal and escorting now use a configurable hold with HUD progress. The server cancels the hold on damage, use-key release or loss of reach and applies the effect only after completion.

2026-12-18 16:39 — Add industrial meat processing

The Meat Processing Plant uses electricity to turn raw beef, pork, and chicken into processed meat, rendered animal fat, and applicable leather or feathers. It supports automated item handling and displays batch progress and operating status. Configurable processing facilities can generate in new Overworld terrain with hoppers, chests, and a power connection.

2026-12-18 16:33 — Add the electric cattle prod

The craftable cattle prod charges in existing RTM chargers. A server-side discharge consumes stored energy and briefly sends livestock fleeing without damage, with a spark effect and sound. Tool configuration controls the flee duration, speed and per-item cooldown.

2026-12-18 04:52 — Distribute oil and natural gas by biome

New deposits use the world seed and source chunk to vary their size or frequency. Deserts produce more oil and gas on average, and both biome multipliers are configurable. Saved terrain skips the petroleum terrain pass on reload. Existing extraction rates and fluid storage continue to use the same rules.

2026-12-18 03:32 — Show petroleum estimates on XenoFactions maps

The optional XenoFactions integration shows biome-specific oil and natural gas estimates on the Earth Map and reports the current location when using the Territory Map. Surveys read RTM resource blocks in loaded terrain, cache recent observations and never load or generate chunks.

2026-12-18 16:38 — Add configurable farm diseases

Added screwworm and botfly infestations, bubonic plague, anthrax, hoof rot, and coccidiosis with fictional block exposures, visible symptoms, and craftable treatments. Cases recover on their own, and each primary case can pass the illness to at most one other host. Stages, contact attempts, and temporary immunity persist in the existing entity disease data.

2026-12-18 16:38 — Add altitude-dependent background radiation

The Overworld and celestial dimensions gain background radiation at high altitude. Orbit uses its own threshold and multiplier. The existing environmental exposure pass combines background and chunk radiation and applies existing radiation resistance.

2026-12-18 20:48 — Add configurable Bible mode events

Optional Bible mode adds crop-eating locust swarms, villager-to-salt transformations, ground fissures, and supernatural destruction around vanilla villages. Each event has its own interval, and servers can restrict events to selected dimensions and coordinate bounds. Events use loaded chunks and share a block-processing limit. Bible mode defaults to off.

2026-12-18 20:49 — Expand the outer solar system

Added playable surfaces for Pluto, Charon, Ganymede, Callisto, Enceladus, Titan, Titania, and Triton with individual terrain and environmental profiles. The Stardar programs landing drives for these surfaces and station transfer drives for the four giants. New IDs are configurable and existing drive metadata and giant dimension IDs remain valid. Titan uses the existing Tekto dimension.

2026-12-18 20:52 — Add native celestial wildlife

Prism Grazers flee on Laythe's Europa Plains, Rillbacks defend home patches in Duna's lowlands, and Cinder Skitters hunt on Eve's seismic plains. Each species has an original animated model and texture. Natural spawning checks local atmosphere and loaded surface habitat, with separate spawn chances under `space.wildlife`.

2026-12-18 20:54 — Localize nuclear black rain and add skeletal remains

Large fallout jobs can leave black rain in their existing footprint for a configurable duration. The rain replaces the old global fallout thunderstorm, deposits radiation in loaded chunks, and resumes for its remaining duration after reload. Nuclear casualties can leave a configurable number of decorative skull blocks after the terrain work.

2026-12-18 20:54 — Add configurable seasons

Worlds can cycle through spring, summer, autumn, and winter. Each enabled dimension saves its own calendar. Seasons affect natural growth for supported crops, rain and snowfall, and client vegetation colors. Server owners can configure season lengths and biome and dimension strengths. Existing worlds can opt in without regenerating chunks.

2026-12-19 09:58 — Expand civilian sites, sea monsters, and pyramid dungeons

McDonald's employees sell the U.S. menu through vanilla villager trades. Paid takeout orders retain the original dialogue and correct-order chance. The existing delayed food effects cover eligible new servings. The Meat Processing Plant and NEI support processing Flesh into human meat and animal fat.

New neighborhoods and scattered residences feature furnished floor plans, accessible doors and stairs, and household loot. Land sites check their full foundations and reserve space before populating across chunks. New small tombs and Great Pyramids include burial routes, traps, and mummies. The rare Massive Pyramid reaches Y127 in natural generation and has a creative placement wand. Its construction uses the settlement work queue.

Charybdis now appears as an animated ocean funnel with a submerged mouth. Cetus has an articulated serpentine body and corresponding hit regions. Both use separate rare deep-ocean spawn rolls with configurable local separation. Existing saved creatures and manually spawned encounters remain available.

2026-12-19 22:40 — Open the Minotaur Labyrinth dimension

Overworld entrance ladders now descend into a seed-generated stone labyrinth with linked sections, stairways, columned halls, and deep Minotaur lairs. Intact legacy shafts and the Minotaur Entrance Wand use the same transition. Each player keeps their inventory, entrance location, and quest progress through the journey. Ariadne's thread guides players to Daedalus's seal and back to the shrine that returns them to their own shaft.

2026-12-19 22:31 — Space structures and expand placement wands

New RTM sites reserve their full bounding boxes and leave a gap between standalone structures. Seeded selection and extra spacing reduce repeated sites such as Dry Basin Field Annexes. Connected settlements keep their shared roads and layouts, and existing starts keep their saved placement data.

Structure wands now cover the natural structure roster, including procedural dungeons, template sites, glaciers, and the small and massive pyramids. Creative players and operators can place them with their production builders across chunk boundaries. Small pyramids roll less often by default. Massive pyramids have a sandstone foundation and rise 64 blocks including the base. Glacier settings add a percentage attempt mode and optional success logging.

2026-12-19 22:31 — Localize environmental radiation and contain nuclear waste

Placed waste and other emitters irradiate nearby locations according to distance and shielding thickness. Deposited contamination decays independently and persists across chunk reloads. Existing chunk radiation migrates to local deposits. The Geiger counter separates current local rate, recent average exposure, and accumulated dose.

New waste tanks are rarer and have submerged concrete overpacks or visibly breached containment. Exposed canisters remain hazardous, and the shielded decay cask retains its inventory and waste outlets. Existing block IDs and tank spawn settings carry forward.

2026-12-19 17:36 — Replace handheld flashlight and spray canister visuals

The flashlight, mace, and bear mace now use original 3D models and inventory sprites. The visible and ultraviolet flashlight beams emerge from the new lens. Pocket mace uses a compact teal canister, and bear mace uses a larger orange canister with a guarded trigger.

2026-12-21 22:44 — Add Cloverfield emergence encounters

Clover and the Human-Scale Parasites have original articulated models, positional sound effects, and independent behavior. Clover's component hit regions follow its animated anatomy. Conventional wounds accumulate temporary injuries that can cause incapacitation and recovery, while a sufficiently powerful single nuclear exposure permanently kills Clover through the existing immediate detonation pass. Contact destruction respects terrain protections and a bounded dimension budget. Rare ocean emergence encounters and associated parasite populations persist through world saves, and confirmed parasite bites can cause a progressive configurable fictional illness. Configuration, administrative commands, and a sourced lore dossier document the encounter.

2026-12-22 21:58 — Simplify woodchipper occupant activation

One right-click finds and secures a restrained or incapacitated occupant near the hopper and begins processing when sufficient power is available. All faces accept RTM power connections, including adjacent energy storage. Occupant processing ignores redstone, pauses when power runs short, and resets after the occupant dies. Automatic material processing retains its recipes and redstone pause. Activation messages identify the failed condition, and the inventory shows when an active occupant is waiting for power.

2026-12-25 23:55 — Synchronize woodchipper villager intake and limb textures

Villagers descend through the hopper rim across powered damage cycles and pause when the machine stops. A fatal blade hit removes the villager after normal death handling. The first grind can eject one limb per captive. Each observer uses the tracked villager's texture, with the synchronized profession as a fallback.
