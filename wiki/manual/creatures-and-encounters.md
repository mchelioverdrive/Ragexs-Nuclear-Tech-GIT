# Creatures, encounters, and bosses

RTM registers a broad roster of mobs, projectiles, and effects. The generated [entity roster](../generated/entities/index.md) is a name-and-registration index only: it is not a complete behavior guide. This page focuses on the encounter systems with current player-facing documentation and source-traced progression. A registry entry alone does not prove a creature naturally spawns in the current world or that an encounter is enabled.

## Gemini invasion

Gemini is a world-level invasion with saved phases, not an ordinary one-time structure encounter. The default activation mode is `DEEP_SPACE_PROBE`: a Deep Space Probe must discover the Iris beyond Neptune, lose signal, and pass the configured activation delay. The other modes are `MARS` (a player reaches Mars), `IMMEDIATE`, and `DISABLED`. The master `entities.gemini.enabled` switch defaults to true. Disabling the system or selecting `DISABLED` pauses new natural progression and construction but retains existing creatures, structures, disease records, and saved milestones.

| Phase | Main progression |
| --- | --- |
| 1 | Woodcrawler encounters, villager capture, and Fake People |
| 2 | Deep Root transmission and Nature's Mockery conversion |
| 3 | Underground Gardener nests, rare Ocean Gardeners, organic spread, and eligible Lights in the Sky / Harvest encounters |
| 4 | Rare Wretches at abandoned camps |

The defaults add three active Overworld days in phase 2, five in phase 3, and seven in phase 4; progression counts active Overworld ticks while players are present. Encounter timers and structures are saved. Population limits, phase delays, encounter schedules, and species settings can change by server configuration. Natural spawning also has biome, difficulty, loaded terrain, Forge admission, and population constraints, so an unlocked phase does not guarantee a nearby encounter.

Players can inspect status without changing progression using `/gemini status` (operator permission level 2). The command reports the active mode, progression gate, saved phase, timers, and encounter blockers. Operators can use the documented `/gemini phase`, `/gemini probe`, `/gemini nest`, and `/gemini camp` controls for administration; use `/rntconfig reload` for supported live Gemini settings. Those commands can skip progression or force debug generation, so they are not ordinary survival instructions. See the [complete phase and probe setup](../../docs/configuration.md#gemini-invasion-progression) and [command reference](../../docs/commands.md#gemini).

## Sandworm on Sirocco

Sirocco is an external desert planet where extended surface activity on sand can trigger a Sandworm encounter after the arrival grace period. Tremor warnings and surface scars indicate activity; the encounter's documented survival objective is to kill both the Brain and Heart, then use the glowing floor exit at the entrance. The detailed [Sirocco travel and Sandworm guide](../../docs/space-travel.md#sirocco-and-the-sandworm) gives the actual route, equipment and return-drive preparation. Read it before departure: the crossing requires the documented crewed rocket setup, and an uncrewed rocket or cargo transporter does not make the trip.

The server exposes surface encounter controls under `entities.sandworm` and `/rntconfig reload`; disabling surface encounters does not remove existing saved encounter records. See the [Sandworm configuration section](../../docs/configuration.md#sandworm) for cooldowns and server controls. This wiki does not infer a complete combat strategy from entity class names.

## Story Mode bosses

Story Mode has a configured world-wide boss order: Ender Dragon, Wither Storm, Prismarine Colossus, Giant Ghast, Giant Magma Golem, then Giant Enderman. Each boss has its own unlock, summoning, encounter, and defeat rules; the order is not a universal natural-spawn sequence. `/bossprogression` lists enabled prerequisites and milestone state. Operator level 2 can change progression or bypass it, which changes the intended survival order. The [boss progression commands](../../docs/commands.md#bossprogression) and [boss configuration](../../docs/configuration.md#story-mode-boss-progression) document current controls and individual encounter mechanics.

### Following the normal progression

`/bossprogression next` is available to every player and points to the next available milestone, with directions to a recorded arena or survey site. The normal route is:

1. Defeat the Ender Dragon in the End using the vanilla stronghold and Eyes of Ender progression.
2. Use either supported Wither Storm ritual after the Dragon milestone.
3. Find the Ocean Temple and activate its core after the Storm. A Prismarine Gauntlet from the temple or its documented recipe is needed.
4. Right-click the Nether Bastion core to begin the Giant Ghast encounter after defeating the Colossus.
5. Right-click the underground Basalt Crucible core to summon the Giant Magma Golem after defeating the Ghast. The documented fight uses its arm and water sequence; a pickaxe, TNT, and a bucket are recommended.
6. After the Golem, activate the Hollow Spires core in the Overworld to begin the Giant Enderman encounter.

The world saves boss milestones across restarts and players. Arena sites are discovered as players explore around a survey marker; use `/bossprogression next` again after new terrain generates. Defeating a boss unlocks its successor, but copying its journal or trading its loot does not set the milestone. Some bonus materials and survey journals are one-time defeat rewards governed by `doMobLoot` and the location-reward setting. The exact encounter requirements and recovery commands are in the linked command and configuration references; operators can locate or repair milestones without implying a survival unlock.

For players, first consult the relevant boss section before summoning or enabling a story encounter. The exact fight mechanics, interaction requirements, and hazards differ between bosses; they should not be guessed from a roster, creative spawn egg, or source class name. World progression and encounter behavior can be modified by server settings, and several detailed combat controls are documented only in the command/configuration references.

## What the roster does not claim

Other registered creatures, NPCs, vehicles, and effect entities are searchable in the generated roster. Some have dedicated guides elsewhere, including [restraints](../../docs/gameplay/restraints.md) and [space travel](../../docs/space-travel.md). A full behavior-by-behavior audit of every mapped entity, spawn source, drop, and boss phase is not yet complete. Static registration is not runtime observation; the linked documentation distinguishes traced implementation from observed game behavior.
