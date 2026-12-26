# Configuration Guide

RNTM has three main configuration styles:

1. Forge configuration values in `config/hbm.cfg`.
2. JSON configuration files in `config/hbmConfig/`.
3. JSON recipe templates and overrides in `config/hbmRecipes/`.

Always stop the server before editing startup configuration unless a command explicitly supports runtime reloads.

## Seasons

Set `seasons.enabled=true` in `config/hbm.cfg` and restart to turn on seasons. The feature is off by default. Each enabled dimension starts in spring on first use and saves its own season and progress. The calendar runs while that dimension ticks. Sleep, time commands, and time spent offline do not advance it.

| Setting | Default | Effect |
| --- | --- | --- |
| `springDays`, `summerDays`, `autumnDays`, `winterDays` | 7 each | Length of each season in Minecraft days of 24,000 ticks. Fractional days are allowed. |
| `dimensionStrengths` | `0=1.0` | List of dimension ID and strength pairs. Unlisted dimensions and entries set to zero have no seasons. |
| `biomeStrengths` | Empty | List of optional biome ID and strength pairs. Zero keeps native conditions in that biome. Unlisted biomes use strengths based on their native climate. |

List entries use `id=strength`, for example `0=1.0` for the Overworld or `2=0` under `biomeStrengths` for the vanilla desert. Strengths range from 0 to 2. Dimension and biome strengths multiply. Temperate biomes have the strongest default changes, while arid, tropical, and permanently snowy biomes have milder changes. The Squirrel Stapler world type keeps its campaign climate.

Spring and summer speed up natural growth. Autumn and winter slow it down. This applies to vanilla wheat, carrots, potatoes, melon and pumpkin stems, cocoa, and RTM strawberries, coffee, and tea. Bonemeal and other growth systems keep their native rates.

Seasons change the temperature used for live precipitation. Winter storms can bring snow to temperate areas. Dry biomes stay dry, and dimension weather settings still apply. Native ice formation and snow melting rules remain in effect. Grass, ferns, vines, and deciduous foliage change tint as the server advances the season. Seasons work in existing worlds without regenerating terrain or swapping vegetation blocks.

## Bible mode

Set `biblemode.enabled` in `config/hbm.cfg` and restart to enable automatic supernatural events. It defaults to false. Events are scheduled per dimension near connected players. `allowedDimensions` defaults to Overworld dimension 0, and an empty list disables events. The inclusive `minX`, `maxX`, `minZ` and `maxZ` bounds apply to event locations and every block change. A reversed bound disables events.

| Setting | Default | Event |
| --- | --- | --- |
| `locustIntervalSeconds` | 900 | A passing locust swarm eats patches of crops. |
| `saltIntervalSeconds` | 1800 | An eligible nearby adult villager becomes a two-block salt pillar. Named villagers and players are excluded. |
| `fissureIntervalSeconds` | 3600 | A narrow fissure opens in nearby surface terrain. |
| `cityIntervalSeconds` | 7200 | A supernatural event partly destroys the buildings around a nearby vanilla village center. |

Intervals use 20 ticks per second and start when a populated dimension can schedule that event. Set an interval to zero to disable its event. If no suitable target is found, the scheduler retries after up to ten seconds while players are present. Only one event runs at a time per dimension.

`blocksPerTick` defaults to 24 and accepts 0 to 64. It limits block candidates processed per dimension per tick. Zero or `mobGriefing=false` prevents block changes and leaves locusts as a visual effect. Salt pillars require a budget of at least two. Events only edit loaded chunks, respect Forge block protection, and leave blocks with tile entities intact. Swarms use short-lived client particles. Terrain edits and completed salt transformations persist in the save. In-progress events are discarded on world unload.

## World generation and migration

The Forge file is `config/hbm.cfg`. The generated file records schema version 1. Start RTM once to migrate an existing file. RTM copies recognized legacy values into their new categories, including explicit false and zero values. A setting already present at its new key takes precedence. RTM writes an exact copy of the original alongside it as `hbm.cfg.legacy-*.bak` before removing recognized legacy keys or correcting invalid values. Unknown entries are retained. The backup allows an older RTM version to read the original layout. A malformed file with unfinished categories or lists must be repaired before startup.

`worldgen.structures.enabled` controls natural structures, including settlements and hazardous sites. `worldgen.dungeons.enabled` controls natural dungeons, underground facilities and boss arenas. Both default to true. Each feature also has its own `enabled` setting. A false master or feature switch blocks natural generation even when its numeric settings are positive. A feature belongs to one master category. Ore and environmental generators have separate settings.

The two `mapFeatures` properties retain the historical world-flag policies. `flag` follows the save's **Generate Structures** option, `true` allows the applicable generators even when the world flag is false, and `false` disables their candidates. The structures policy applies to the scattered pool, settlements, ocean temples and giant arenas. The dungeons policy applies to the legacy Java-built sites, geysers, the locked safe and meteor impact craters. Those policies are independent of the two master switches. Some special world types and planets also have native eligibility requirements.

Most structures accept additional `allowedDimensions` and `allowedBiomes` allowlists. An empty list leaves native eligibility in effect. Numeric IDs restrict candidates within the dimensions and biomes supported by that generator. `minimumY` and `maximumY` are inclusive anchor or floor limits in blocks, with defaults of 0 and 255. Reversing the limits disables that feature until corrected. `minimumSpacingChunks`, where shown, restricts candidate chunks to a seed-shifted grid. Zero leaves native spacing. Settlements, arenas, temples and Gemini camps use their own terrain and spacing rules. Existing structure data and placed blocks remain in their saves. Disabling a structure during construction can leave an unfinished site.

| Setting | Units and zero behavior |
| --- | --- |
| `oneInChunks`, `oneInCandidates`, `oneInRegions`, `oneInWorlds` | One chance in N at the named sampling step. A larger denominator is rarer. Zero prevents attempts. Fixed sites use the world seed. |
| `selectionPercent` | Percent chance that an eligible suburban house candidate also attempts a neighborhood. Zero disables neighborhoods. |
| `intervalSeconds` | Active-time spacing between successful automatic Gemini camps or nests. |
| `weight`, bedrock ore weights, ambient mob `spawnWeight` | A relative share of the eligible selection pool. Larger weights increase the share. Zero excludes the entry. An empty pool yields no selection. |
| `attemptsPerChunk`, ore deposit attempts | Number of placement candidates. Higher values increase work and can add more placements. Zero skips the feature before placement work. |
| `scatteredRegionSizeChunks` | Side length of a region with one scattered anchor candidate. Larger regions spread out candidates. Zero disables the entire scattered pool. |
| `scatteredMinimumSpacingChunks` | Excludes a strip along the candidate grid's region boundaries to separate adjacent anchors. Zero allows the full region. It must be smaller than the region size. |
| `lootAmountFactor` | Multiplier for inventories generated by the shared scattered structure inventory helper. Zero leaves those inventories empty. |
| `bedrockColtanRollBound` | Historical ReaSim roll with chance (N − 1) / N. Zero and one disable surface bedrock coltan. On Dres this value is a relative bedrock ore weight. |

### Oil and natural gas

Under `worldgen.environment.petroleum`, set `desertMultiplier` (default `2.0`) and `ordinaryMultiplier` (default `0.5`) to tune natural deposits. The generator samples the natural biome at the source chunk's center. Vanilla deserts and biomes tagged hot, dry, and sandy use the desert setting. Each value accepts `0` to `4`. Zero disables sources in that group and one uses the base deposit scale.

Oil, oil sand, and gas bubbles vary in size with the world seed and source chunk. Bedrock oil uses the multipliers for node frequency and shares that roll with its surface indicators. Existing frequency settings still apply, including their zero switches. Changes apply to newly generated deposits after restart. Saved deposits retain their placed blocks and use the existing extraction and storage rules.

### Natural structure and dungeon controls

The category paths below appear in lower case in the generated file. Most controls require a restart. Live reload applies to settlement frequency and booleans and to the relevant Gemini scheduling properties. The generated file identifies these properties.

| Family | Feature categories |
| --- | --- |
| Legacy surface structures | `worldgen.structures.radiostation`, `.antenna`, `.relay`, `.satellitedish`, `.factory`, `.landingcapsule`, `.lockedsafe`, `.powdercaches`, `.icespikecache` |
| Oil extraction sites | `worldgen.structures.landoilwell` and `worldgen.structures.offshoreoilrig` |
| Meteor impact craters | `worldgen.structures.impactcrater` controls dry-land crater generation. The old `hazardous.sellafieldcrater` settings migrate to this category. |
| Hazardous sites | `worldgen.structures.hazardous` subcategories `powerplant`, `scatteredlabone`, `scatteredlabtwo`, `scatteredsilo` |
| Scattered structures | `worldgen.structures.scattered` subcategories `ruinone` through `ruinfour`, `deserthouseone`, `deserthousetwo`, `taigaworkshop`, `ruralhouse`, `office`, `corneroffice`, `meatprocessingfacility` |
| Dungeons | `worldgen.dungeons.library`, `.jungletemple`, `.oceantemple`, `.minotaurlabyrinth` |
| Underground facilities | `worldgen.dungeons.underground` subcategories `arcticvault`, `ancienttomb`, `scatteredbunker`, `martianbase`, `gardenernest` |
| Boss progression | `worldgen.dungeons.arenas` subcategories `giantghast`, `giantmagmagolem`, `giantenderman`. The arena group also has an enable setting and shared spacing. |
| Settlements | `worldgen.structures.settlements` subcategories `restaurant`, `store`, `datacenter`, `farm`, `house`, `neighborhood`. Roads share the parent settings. |
| Gemini | `worldgen.structures.wretchcamp` and `worldgen.dungeons.underground.gardenernest` expose `intervalSeconds`. Species, spacing, and population gates remain under `entities.gemini.wretch` and `entities.gemini.gardener`. |
| Sirocco | `worldgen.structures.sirocco` subcategories `miningoutpost`, `surveywreck`, `researchruin`, `excavation`. The shared roll also includes `worldgen.environment.wormtrench`. |
| Squirrel Stapler | `worldgen.structures.staplercabin` and `worldgen.structures.staplerlandmarks` subcategories `brokenblind`, `stillpost`, `echocairn`. The campaign needs the cabin for normal progression. |
| Environment | `worldgen.environment` contains separate controls for water, chlorine, vapor and Nether geysers, keyhole stone, pink trees, smoldering netherrack and petroleum. Bedrock ore pools have separate frequency controls under `worldgen.ores.bedrock`. |

Naturally generated slices and candidates use the same gates during normal chunk population and when a pregenerator invokes that population pipeline. Previously populated chunks are kept. RTM has no structure retrogen pass. Creative structure wands, operator placements, spawn eggs, and sites built as part of an explicitly started gameplay encounter use their own entry points.

Scattered buildings, legacy sites, settlements, and Overworld templates check their full footprints for ocean biomes, surface water, unstable footing, and terrain relief before writing blocks. Surface water includes ice over water. RTM reserves the full horizontal bounding box of each new standalone site before placement. Independent sites leave at least one empty block between bounding boxes. Most repeated structures require a 128-block gap, and related structures such as research sites require a 48-block gap. Connected roads, settlements, and complexes reserve one site for the entire layout. Existing footprints without a saved type still enforce the one-block gap. Settlements and natural Wretch camps grade their building pads and roads. Offshore rigs require open ocean water and seabed supports. Ocean temples require water across the temple footprint. An explicit biome allowlist can replace the default theme for legacy sites, scattered desert houses and workshops, and landing capsules. The land or maritime requirement still applies.

Placement can preview missing base terrain with vanilla Overworld and Superflat generators. With other terrain providers, surveyed footprints must already be loaded.

New configurations roll factories once per 512 eligible chunks, jungle temples once per 768, and small pyramids (ancient tombs) once per 4,096. Scattered silos and bunkers roll once per four and six eligible grid candidates, respectively. Existing numeric settings take precedence.

### Oil extraction sites

Land wells use pumpjacks on level ground. Offshore rigs use derricks on platforms anchored to the seabed in ocean biomes. Each has its own `enabled` and `oneInChunks` settings. Both use the structures master and its `mapFeatures` policy. The default is a one-in-four candidate roll for each site's habitat. Placement also requires an intact oil seam beneath the drill column and a clear footprint, so successful sites are much rarer.

Each drill starts with a full native charge. Supply more power through its existing energy connection or battery slot. Separate ducts feed empty storage tanks for crude oil and raw natural gas. A generated bore stops at its surveyed seam when reachable oil runs out. Dismantling the drill removes its attachment to that bore.

Explosive damage can breach crude-oil pumpjacks, derricks and storage tanks. A breach takes the machine offline and burns its stored crude. A ruptured duct interrupts its line and can burn crude delivered by adjacent equipment in a sending mode. Fires produce local flames, smoke and soot while they have fuel. Damage, oil and shutoff state persist when chunks unload.

Sneak-right-click damaged equipment with an empty hand to engage its emergency shutoff. Foam and CO₂ also extinguish breached drills and tanks. Restore a drill with a blowtorch and four steel plates, or use the tank's normal blowtorch repair. Replace a capped duct to restore flow.

### Overworld sites

RTM chooses one candidate chunk per 8 × 8 chunk region. Each eligible site rolls its own `oneInCandidates` chance. If several sites pass, a seed-based priority chooses among the sites with room. A Dry Basin Field Annex can give way to another eligible site if an annex or research facility is already nearby. The biome and height rules, available population windows, and any additional allowlists can reduce actual frequency.

| Site | Category in `hbm.cfg` | Default chance | Native biomes | Loot |
| --- | --- | --- | --- | --- |
| Great Pyramids | `worldgen.structures.greatpyramids` | 1 in 4 | Low-relief hot, sandy biomes | Burial chamber valuables and expedition supplies |
| Alder County Tax Office | `worldgen.structures.taxadministration` | 1 in 6 | Plains and savanna | Filing cabinet and office supplies |
| Dry Basin Field Annex | `worldgen.structures.desertresearchsite` | 1 in 7 | Hot, sandy biomes and dry open plains or savanna | Machine parts, lab supplies, and locker loot |
| Residential suburbs | `worldgen.structures.residentialsuburbs` | 1 in 4 | Plains and savanna | Household supplies |
| Lark Freight Storage Yard | `worldgen.structures.industrialstorage` | 1 in 3 | Plains, savanna, and hot sandy biomes | Salvage and machine parts |
| Pine Ridge Survey Station | `worldgen.dungeons.underground.researchfacility` | 1 in 6 | Forest, plains, and savanna with gentle terrain | Lab supplies, locker loot, and machine parts |

Each site has its own `enabled`, `oneInCandidates`, spacing, height, and biome controls. Zero frequency disables that site. The sites follow the structures `mapFeatures` policy. Pine Ridge uses the dungeons master switch and applies its height limits to the buried lab floor. Its surface station leads to the lab by ladder. Surface templates grade their foundations and place roads and walkways with the buildings. Site chests use the existing configurable item pools and `lootAmountFactor`.

The bundled templates use the RTM NBT structure format. With Node.js installed, run `node tools/build_overworld_sites.mjs` to regenerate the current layouts or add `--check` to compare them with their source. Use `--site=residential-suburbs-v2` or `--site=great-pyramids-v2` to select one template. The previous suburb and pyramid assets remain available for pending starts recorded by older saves.

### Massive pyramid

`worldgen.dungeons.massivepyramid` controls the royal necropolis. The defaults roll once in four on a seed-shifted 16-chunk grid, yielding about one candidate per 1,024 chunks before biome and terrain checks. Natural placement requires dry desert footing. The generator can load fresh chunks needed for the site and grades the foundation with sandstone. It permits twice the configured settlement cut or fill depth for the larger footprint. A pyramid with a base at Y64 reaches Y127. Its burial chambers extend below the base.

The Massive Pyramid Structure Wand places through the save-backed work queue. Click the top face of the center block at the desired base Y. At 0° the entrance faces south. The wand adjusts the base Y near build limits so the complete layout fits. Existing worlds keep their saved terrain, templates, and explicit configuration values. To use the new rates in an existing configuration, set `4.24_pyramidSpawn` to 4096 and the massive pyramid's `oneInChunks` and `minimumSpacingChunks` to 4 and 16.

### Glaciers

Glaciers form on supported, dry ground in snowy or cold Overworld biomes such as Ice Plains, Ice Mountains, and Cold Taiga. Packed ice forms the body and crevasses. Full snow blocks and layers cap the ridges. Natural placement runs before decoration in newly generated chunks, skips previously saved chunks, and excludes Superflat and Squirrel Stapler worlds. The Glacier Structure Wand places the same shape at the selected location in other biomes.

Set these startup options under `worldgen.environment.glacier` in `config/hbm.cfg`.

| Key | Default | Effect |
| --- | ---: | --- |
| `attemptPercent` | -1 | At -1, use `oneInRegions`. At 0, disable natural glaciers. At 100, every eligible center chunk enters the region's selection. Spacing, biome, and terrain checks still apply. |
| `oneInRegions` | 6 | One chance in N per candidate region in the default mode. Higher values make glaciers rarer. Zero disables generation in this mode. |
| `radiusBlocks` | 40 | Maximum horizontal radius, from 16 to 64 blocks. Larger values also increase glacier thickness and candidate spacing. |
| `logSuccessfulGeneration` | false | Log the dimension, center X/Z, and first successful chunk once per natural glacier. |

### Structure testing wands

Search the creative inventory for the structure's name and "Structure Wand." A player in Creative mode or with operator permission level 2 can use the placement wands. Standard placement wands anchor to the block adjacent to the clicked face. Settlement and road wands use the clicked top face and retain their variant and rotation controls. The Meteor Impact Crater Structure Wand uses the local surface at the selected X/Z.

Placement uses the production layouts and ignores natural chance, biome, and spacing checks. The wands report the result or queue status in chat. Settlement jobs report progress through their existing work queue. World limits and generator-specific construction requirements still apply. Each neighborhood or complex is placed as a group.

### Ambient mob spawning

Natural spawning for Phosgene, Volatile, Gold and Flesh Creepers, Plastic Bags, and Pigeons defaults to off. Each has an `enabled` switch and `spawnWeight` under `entities.ambient`. To allow Phosgene Creepers, set `entities.ambient.phosgenecreeper.enabled=true`, leave its spawn weight above zero, and restart. These switches only affect new natural spawns. Existing creatures, eggs and commands remain available. Scripted encounters such as Gemini, Sandworms, UAPs and boss progression use their own settings.

### Celestial wildlife

Set spawn chances in `space.wildlife` in `config/hbm.cfg` and restart. Each value is a percentage from 0 to 100 for a roll every 200 ticks in the species' loaded home dimension. Zero disables new natural spawns of that species. Successful rolls still need an eligible surface in loaded chunks near a player, the right local gas and pressure, and room under the local population cap. These checks also apply in explored terrain. The `doMobSpawning` gamerule controls all three species.

| Setting | Default | Species and habitat |
| --- | --- | --- |
| `prismGrazerSpawnChance` | 35 | Prism Grazers retreat from approaching players on Europa Plains in Laythe's thin, air-bearing atmosphere. |
| `rillbackSpawnChance` | 25 | Rillbacks guard their home patches and shove intruders in Duna's lowlands and thin Dunaian air. |
| `cinderSkitterSpawnChance` | 40 | Cinder Skitters hunt players and deliver burning bites on Eve's seismic plains in dense Eve air. |

Only Prism Grazers spawn naturally on Peaceful. Gemini-only mode also suppresses automatic Cinder Skitter spawns.

### Greek mythological creatures

The startup categories under `entities.mythology` are `minotaur`, `goldenram`, `cetus`, `charybdis`, and `chimera`. Each has `naturalSpawning`, `spawnWeight`, `health`, `attackDamage`, `specialAbilities`, and `specialCooldownTicks`. Each creature has a Creative spawn egg. A zero weight or disabled natural spawning leaves existing creatures and eggs available.

| Creature | Habitat and spawn weight |
| --- | --- |
| Minotaur | Deep lairs in the Minotaur Labyrinth dimension. Weight is the chance out of 100 that a lair can spawn a Minotaur. The separate `worldgen.dungeons.minotaurlabyrinth` settings control Overworld entrance placement and default to one candidate per 240 eligible chunks. |
| Golden Ram | A rare surface encounter in the Overworld. Weight is the chance out of 240 for a spawn attempt every 600 ticks. The attempt requires clear grass in a loaded area near a player. |
| Cetus | Deep, open ocean with room for the full body. One chance in 120 every 1,200 ticks to try a spawn, with 384-block separation by default. |
| Charybdis | Deep, open ocean with clear water around the whirlpool. One chance in 180 every 1,200 ticks to try a spawn, with 512-block separation by default. |
| Chimera | Exposed mountains, mesas and rocky shores, plus netherrack in the Nether. Weight is relative to other hostile mobs. |

Shear a grounded Golden Ram for one Golden Fleece. Fleece regrows after 48,000 loaded grazing ticks by default. In a crafting grid, combine one fleece with an ordinary golden apple to make an enchanted golden apple. Minotaur charge damage to weak obstacles and Cetus damage to weak coastal blocks each have a separate toggle and require `mobGriefing`. Cetus and Charybdis roll independently of ordinary water mobs. Each roll can add one creature when a candidate site passes all habitat checks. Set `spawnAttemptChance` to the reciprocal chance for each roll or to zero to disable rolls, and use `minimumSeparation` for the radius around living creatures and reserved natural encounter sites. Natural sites stay reserved while the owner is alive across chunk unloads and saves. For these two species, the existing `spawnWeight` remains an enable switch. Charybdis has configurable whirlpool radius, strength, and duration. New configurations default to an 11.5-block radius. Existing radius settings are preserved. Chimera venom has a separate toggle and duration.

### Minotaur Labyrinth

The entrance ladder descends into a shared dimension with a separate save folder, `DIM_RNT_Labyrinth`. Its default ID is `-40`. Set `entities.mythology.minotaur.dimensionID` if another mod uses that ID, and keep the value stable once a world has saved players there. New entrances keep the masonry lip and ladder. Intact older natural shafts also work when a player reaches the bottom. In Creative, right-click the top of a clear, dry Overworld site with the Minotaur Entrance Wand to place a working shaft.

Find Daedalus's seal in the deep labyrinth, then use the lapis shrine in the arrival hall to return to the shaft you used. Sneak and right-click stone with an empty hand to follow Ariadne's thread toward your objective. Sneak and left-click to follow it back to the arrival hall at any time. The shrine also permits an early retreat. Use the hay pedestals for food. The thread, seal and return location are personal and persist across disconnects and restarts. Entering and leaving carry your inventory through the transfer. Ordinary death rules apply.

The Ashmolean describes the familiar myth in which Minos commissions Daedalus to build the Labyrinth and Ariadne gives Theseus thread to escape after killing the Minotaur. The seal, shrines, rations, dimensional travel, and thread that points toward the next passage are gameplay additions. You can complete the objective by evading the Minotaur. [Ashmolean Museum, Myths of the Labyrinth](https://www.ashmolean.org/article/myths-of-the-labyrinth)

### Underworld

The `underworld` category in `config/hbm.cfg` takes effect after a restart.

| Key | Default | Effect |
| --- | --- | --- |
| `enabled` | `true` | Registers the Underworld dimension. Return players to the Overworld before disabling it. |
| `dimensionID` | `-39` | Forge dimension ID. Use an unused ID and keep it identical on the server and clients. Keep the same ID for existing saves. |
| `executionThreshold` | `100` | Cumulative villager executions required for transport on respawn. A delayed execution goes to the player who started it, even if that player disconnects. |
| `transportOnDeath` | `true` | Enables the ordinary execution-threshold sentence after death outside the Underworld. |
| `specialJudgment` | `true` | Sends HbMinecraft and accounts on the special judgment lists straight to Judecca after death outside the Underworld. This has priority over the execution threshold and has its own toggle. |
| `specialJudgmentUsernames`, `specialJudgmentUUIDs` | Legacy HBM cape accounts | Special judgment accepts either a UUID match or a case-insensitive username match. HbMinecraft also qualifies independently. Confinement within the Underworld uses only the configured UUID list and applies even when special judgment on death is disabled. |
| `clearInventoryOnEntry`, `clearInventoryOnEscape` | `true`, `true` | Destroy carried inventory, armor, and cursor items after their respective dimension transfers. RTM equipment carried in those slots follows the same rules. Ender Chests in Hell are sealed while either setting is enabled. |
| `clearExperienceOnEntry`, `clearExperienceOnEscape` | `true`, `true` | Clear levels and experience after their respective dimension transfers. |
| `greedPunishment`, `generateGreedDeposits` | `true`, `true` | Enable the punishment for taking designated Circle 4 gold and populate designated deposit sites. Existing deposits and records are saved with the world. |
| `greedDepositDensity`, `greedWarningCooldown` | `60`, `60` | Optional deposit density (percent, with `0` disabling deposit generation) and ticks between blocked-passage warnings. |
| `atmosphere` | `true` | Enables regional fog, ambient sounds and the ferryman's approach message. Match the server setting on clients for consistent fog. |
| `biomeBaseID` | `96` | First of ten consecutive biome IDs. Reserve this range on the server and every client before generating the dimension. |
| `circle1Width` through `circle9Width` | `384` | Width of newly generated terrain. Passage and checkpoint coordinates are fixed. |
| `structureDensity` | `60` | Optional landmark density. Main-route landmarks always generate. |
| `spawnRate`, `populationLimit`, `simulationDistance` | `40`, `14`, `48` | Ambient spawn chance per active player-second, local cap, and AI range in blocks. |
| `bossHealthMultiplier`, `bossDamageMultiplier` | `1`, `1` | Health and attack multipliers for Underworld guardians. |
| `hazardInterval`, `environmentalDamageMultiplier`, `windIntensity`, `temperatureSeverity` | `10`, `1`, `1`, `1` | Server exposure sampling in ticks and hazard multipliers. |
| `petrificationRange`, `petrificationDuration` | `18`, `100` | Medusa's gaze range in blocks and petrification duration in ticks. |
| `environmentalDisease`, `gore` | `true`, `true` | Enables the Falsifiers' environmental affliction and visible injury effects. The affliction is limited to the Underworld. |
| `particleDensity`, `ambientInterval` | `65`, `180` | Particle density percentage and nominal ambience interval in ticks. |
| `progressionDifficulty` | `1` | At 0, passage requires no guardian trial. At 1, sneak past, endure, or defeat the guardians. At 2, sneak past or defeat them and visit all nine circles. |
| `requireLuciferEscape` | `true` | Escape through Cocytus. Disabling this setting also makes the original Tartarus altar usable. |

Charon takes one passenger at a time from the west dock. Right-click the quartz column on the far shore to enter Limbo, then find Minos to receive a sentence. At the default threshold, Minos sends convicted players to Phlegethon in Circle 7. To visit the earlier circles, sneak and right-click an arrival stone to revisit Limbo, then ask Minos to send you to Lust. Follow the lit road and approach gate stones to open authorized passages. Use `/underworld objective` for directions at any time. All guardian trials and transport can be completed empty-handed. The passage below Lucifer returns players to their Overworld bed or spawn.

In Dis, right-click the Heavenly Angel before following the road through the city. In Violence, pass the Minotaur trial and right-click Nessus at the boiling river to cross, then follow the forest and desert road to Geryon. In Malebolge, follow the road through the ten trenches, taking the illuminated side bridge around the broken sixth bridge. At the Giants' Well, pass Nimrod and Ephialtes and right-click Antaeus to descend to Cocytus.

After Antaeus sets you down in Caina, follow the lit ice road through Antenora, Ptolomea, and Judecca. Approach Lucifer, go around him and rejoin the road on the east side. Follow the glowstone lamps into the ice tunnel and right-click the glowing floor stone beneath the arch. Cocytus's cold and wind are atmospheric. Combat and fall damage still apply. Hunger and exhaustion are suppressed while in the Underworld, and your original food and saturation return on departure. The Underworld provides gradual health recovery at checkpoints and in shelter.

In the client config, `underworld.cocytus` controls shivering and its `baseCameraShake` and `maximumCameraShake` amplitudes in degrees. It also controls `windGustInterval` in ticks, `windGustIntensity`, `frostOverlay`, `maximumFrostOpacity`, `teethChatteringSounds`, `freezingWindSounds`, `soundVolume`, and `particleDensity`. Turn off `cameraShivering` or `frostOverlay` independently.

The client settings in `underworld.titles` control `circleTitles`, `locationTitles`, `trenchTitles`, `titleSounds`, `soundVolume`, `mainTitleScale`, and `subtitleScale`. Titles fade in for 20 ticks, display for 60, and fade out for 20 by default. Change these with `fadeInTicks`, `displayTicks`, and `fadeOutTicks`. The server confirms regional transitions using `transitionDebounceTicks`, which defaults to 10.

Special judgment uses explicit custom and contributor cape assignments recovered from HBM's archived `RenderAccessoryUtility.getCloakFromPlayer` and `ShadyUtil`. The defaults include the historical Barnaby99_x assignment and omit the developer test cape. Special arrivals start beside Lucifer and use his existing escape passage, including on the highest progression difficulty. Vanilla death drops and `keepInventory` govern the death itself. Successful entry and escape follow the configured possession rules.

Punch a designated gold pile to take some of its gold. A traveler who takes gold must return it at the coordinates shown in the Greed objective. Right-click its deposit with the gold in hand or sneak and right-click to return one. If gold is lost, sneak and right-click its original deposit empty-handed to recover it. Recovery invalidates earlier copies. Greed records survive death and server restarts.

Region access and checkpoints are saved for each player. Death in the Underworld retains journey progress and returns the player to a safe checkpoint, subject to the ordinary death-drop and keepInventory rules. Existing Dis and Malebolge passage chunks receive targeted repairs when loaded. The original Acheron and pre-expansion terrain remain in their existing chunks. The caverns use horizontal distance as well as lower elevations to fit the nine circles into Forge 1.7.10's build height. Malebolge and Cocytus have concentric areas connected by their main route and the Giants' Well. Use the same dimension and biome IDs across upgrades. [Underworld commands](commands.md#underworld) · [Dante's Inferno](https://dante.princeton.edu/pdp/commedia.html)

The temporary serpent and petrification effects use potion IDs 81 and 82 by default. If another mod reserves them, change `8.18_underworldSerpentID` and `8.19_underworldPetrificationID` in the potion category and match those IDs on the server and clients.

Immurement, Ishikozume and Poena Cullei leave environmental exposure to Minecraft. Deaths from enclosing blocks or surrounding water have no recorded execution operator. Ordinary combat kills and natural deaths give no execution credit.

Transport requires a normal respawn. Vanilla Hardcore retains its usual death handling.

## Food and energy drink aftereffects

Each applicable item has its own category under `food_aftereffects` in `config/hbm.cfg`. The categories cover the Flesh Burger, Chicken Nugget, canned pizza, hotdogs and Chinese food, and the Smart, Creature, Red Bomb and Overcharge energy drinks.

The `food_aftereffects.mcdonalds` category controls the restaurant menu's nausea, weakness and hunger. Bottled water and plain apple slices are exempt. Restaurant employees use the vanilla villager trade screen. Right-click a paid takeout order to open it. Each order has a one-in-five chance of containing the requested serving.

The default Meat Processing Plant recipes include two Flesh for two Processed Human Meat and one Animal Fat. Servers with a custom `hbmMeatProcessing.json` can copy the new recipe from the default template or add equivalent entries using `hbm:item.flesh`, `hbm:item.processed_human_meat` and `hbm:item.animal_fat`.

Set `nauseaSeconds`, `weaknessSeconds`, `hungerSeconds`, or `fatigueSeconds` to control each item's level I effects. Fatigue uses vanilla Mining Fatigue. Durations range from 0 to 300 seconds. Set a duration to 0 to disable that effect for the item. Restart to apply changes to future consumptions.

Aftereffects take hold about 30 real-world minutes after consumption or when the player next wakes from completed bed sleep, whichever comes first. An effect that becomes due offline takes hold when the player returns. Each potion type retains its first pending dose and deadline. Repeated consumption adds no duration or levels to that pending dose, and stronger active effects take precedence.

## Live server configuration reload

`/rntconfig reload` (operator level 2, including the server console and integrated server) rereads `config/hbm.cfg` with the existing Forge configuration parser. It validates the file and supported values before applying anything. Invalid types, numbers, booleans or activation modes, unfinished categories/lists, and read failures retain the previous runtime configuration and report an error. Invalid numeric values outside their supported ranges reject a live reload. The command does not rewrite the file.

Supported live values cover Gemini except the startup Woodcrawler biome list weight, natural villagers, squirrels, Squirrel Stapler, UAPs, Europa Lank, taser, mace, execution effects, woodchipper, surface Sandworm encounters, boss progression, and settlement frequencies and switches. Extended logging, power and machine diagnostics, login MOTD, and the guide book are also reloadable. The generated configuration marks lifecycle requirements. Use /ntmreload for supported recipe and loot pool JSON, and /ntmclient for local client preferences.

Gemini admission limits apply to the next admission in every active world without deleting existing creatures, nests or cocoons. Loaded Woodcrawlers refresh their native detection-range attribute on their next server tick, including after loading an older saved entity. Existing infection/cocoon durations, conversion decisions, boss health attributes and event countdowns retain their saved snapshots; new instances use the new settings. In-flight AI timers continue and consult updated thresholds on subsequent ticks. Progression and world gamerules are never reset. Reload registers no listeners or entities. Supported settings govern server decisions; native entity metadata, attributes, disease state and sound packets already convey their results, so no additional client configuration packet is needed.

### Settlements and roads

The existing `worldgen.structures.settlements` frequencies and switches support `/rntconfig reload`. Natural settlements follow the global structure flag and generate on dry, newly populated Overworld terrain within the configured biome restrictions. Lots can share a road. If a connected site fails, the generator tries a single lot, alternate orientations, and smaller variants where available. Natural surveys allow grading, foundations, and vegetation removal within the configured depth. They reject water, steep terrain, artificial obstructions, and previously used chunks. New exploration can add settlements to an existing save.

| Key | Default | Effect |
| --- | ---: | --- |
| `enabled` in each building subcategory | `true` | Enable that natural structure type. |
| Restaurant and store `oneInChunks` | 384, 1536 | Average candidate spacing measured as one roll per this many newly populated chunks. Zero disables that type. |
| Data center, farm and house `oneInChunks` | 896, 320, 384 | Same candidate roll. Large data centers account for 5% of primary data center candidates. |
| `roads`, `neighborhood.enabled` | `true` | Enable roads and multi-house neighborhoods. Neighborhoods use a shared residential road. |
| `minimumSiteDistance` | 96 | Minimum horizontal gap in blocks between independent natural sites. |
| `maximumNeighborhoodSize` | 4 | Maximum houses per neighborhood. Accepts 1–8. |
| `maximumRoadNetworkSize` | 112 | Maximum length of each natural road spine, including its ends. Accepts 19–256 blocks. |
| `maximumTerrainPreparationDepth` | 6 | Natural cut or fill limit per column. Accepts 0–8 blocks. Authored basements excavate separately. Existing configs retain their saved value. |
| `maximumWorkPerTick` | 3072 | Per-world placement budget. Each placement or verification uses four units and each surveyed column uses 64. |
| `generationDiagnostics` | `false` | Log queue transitions, bounds, chunk counts, placement totals, recoverable writes, and unresolved positions with expected and observed metadata. |

Find the settlement structure wands in the RNTM consumables and tools tab in Creative mode. Right-click the top of a block at the intended driveway or access entrance to queue forced placement. A settlement building extends south at 0° and its entrance faces north. The Road Wand starts on the selected block and extends south at 0°. Sneak-right-click a block to cycle variants. Right-click in air to rotate 90° clockwise. With the Road Wand, sneak-right-click in air to cycle road types. The tooltip shows the selected settings.

Wands load the required chunks, excavate and fill the footprint, and replace obstructions, including liquids and existing blocks or inventories inside the construction volume. They work with natural spawning disabled and respect spawn protection and world bounds. Use the wand once and follow the chat progress. Pending requests and unfinished construction resume from world and chunk saves.

### Meat Processing Plant

Build the plant in the Assembly Machine or find one in a processing facility. Its cable connection accepts RTM electricity on every face. Each batch draws 1.2 kW for 100 powered ticks. The plant pauses if power or input runs short, or if any product from the active batch cannot fit. Hoppers and RTM item transport can insert into the livestock slot and extract from the three product slots.

| Batch input | Processed meat | Animal fat | Byproduct |
| --- | ---: | ---: | --- |
| 2 raw beef | 2 | 1 | 1 leather |
| 2 raw porkchops | 2 | 2 | |
| 2 raw chicken | 2 | 1 | 1 feather |

The plant outputs rendered animal fat as an item. NEI lists inputs and products when installed. The standard `hbmRecipes/hbmMeatProcessing.json` override accepts an item or Ore Dictionary input and a required `meat` output, with optional `fat` and `byproduct` outputs that map to separate slots.

The `worldgen.structures.scattered.meatprocessingfacility` category controls natural placement in new Overworld terrain. Set `enabled` to false or `weight` to 0 to disable it. The default weight is 1 in the common scattered structure pool. The facility also honors the structure master switch, map flag, scattered grid, height, spacing, dimension, and biome settings. Facilities contain a plant with loading and collection chests, hoppers, and an exterior cable connection for a player-supplied power source.

### Woodchipper

| `machines.woodchipper` key | Default | Accepted values |
| --- | --- | --- |
| `enableWoodchipper` | `true` | Boolean. Controls operation. The block and recipes stay registered. |
| `woodchipperDurationTicks` | 20 | 1–1,200 powered ticks per item |
| `woodchipperEnergyPerTick` | 100 | 1–10,000 legacy HE per working tick. One HE is one half-joule quantum. |
| `woodchipperEntityProcessing` | `true` | Boolean. Also requires enabled restraints and devices. |
| `woodchipperAllowPlayers` | `true` | Boolean. Also requires `equipment.restraints.allowPlayerRestraint` and PvP permission for damage. |
| `woodchipperAllowBosses` | `false` | Boolean. Shared size limits and exclusions still apply. |
| `woodchipperProcessingParticles` | `true` | Boolean. Controls wood chips and occupant hit and death effects. |
| `woodchipperVillagerFleshItem` | `hbm:item.flesh` | Forge item registry name for raw villager flesh. Set this to a registered Just Enough Flesh item to use it instead. Missing items fall back to RTM Flesh. |
| `woodchipperGoreIntensity` | 1 | 0–4. Scales spray, small fragments and decals. Zero disables occupant effects. |
| `woodchipperMaxParticlesPerEvent` | 128 | 0–128. The lower of this and the shared event limit applies. Each detached part uses one slot. Villager stages take one slot for the torso or head and two for each pair of limbs. Other supported humanoids require six slots for the full set. |
| `woodchipperFragmentLifetime` | 100 | 1–600 client ticks for ejected body parts. |
| `woodchipperEntityDamage` | 6 | 0–100 health points per strike. Strikes occur every 20 powered ticks, every 16 for baby villagers and every 14–28 for animals depending on size. Zero disables damage. |

At the default rate of 100 HE/t, the woodchipper draws 1 kW and stores up to 5 kJ. It accepts power from any face, through RTM cables or directly adjacent energy storage supplying power. Feed wood from above and extract biomass from the sides or bottom. A redstone signal pauses material processing. A powered, empty woodchipper automatically captures eligible mobs that reach the hopper or rim when entity damage is enabled. Right-click near a restrained occupant for manual loading. Occupant processing pauses during a power shortage. Material work also pauses without sufficient power or room for the full output. Progress is saved with the current input. Replacing it with a different item resets progress.

The defaults produce 8 biomass from a log, 2 from a plank, and 1 from a stick, sapling, leaf block, or wooden slab. The `hbmWoodchipper.json` recipe override accepts one item from a supported Ore Dictionary tag per recipe, with a biomass yield from 1 to 64. The existing recipe reload command applies recipe changes. See the device guide for occupant controls. [Restraint devices](gameplay/restraints.md#devices)

### Execution device effects

All of these visual settings are in `equipment.restraints.executioneffects` and support `/rntconfig reload`. Reloaded values apply to future events. Existing decals retain their lifetime.

| Key | Default | Accepted values and purpose |
| --- | --- | --- |
| `enableExecutionDeviceEffects` | `true` | Boolean. Controls the shared execution effect events. |
| `enableBloodParticles` | `true` | Boolean. Controls stylized blood spray. |
| `enableDebrisParticles` | `true` | Boolean. Controls stylized woodchipper fragments. |
| `enableBloodDecals` | `true` | Boolean. Controls temporary blood marks on exposed solid surfaces. |
| `particleIntensityMultiplier` | `1.0` | 0–4. Scales particle and mark counts. Zero disables emission. |
| `maxParticlesPerEvent` | `128` | 0–128. Each client also limits the total from all devices to 128 particles per tick and carries excess emissions into subsequent ticks. |
| `maxActiveDecalsPerClient` | `512` | 0–512. The oldest mark expires first when the limit is reached. |
| `bloodDecalLifetime` | `2400` | 1–7,200 client ticks. Woodchipper marks last 590–610 ticks or the configured limit, whichever is shorter. They fade over the final 4/15 of that time. Other marks fade during the last 400 ticks or final quarter of their lifetime, whichever is shorter. Removing the supporting block clears the mark. |
| `maxEffectRenderingDistance` | `64` | 1–128 blocks. Limits server delivery and client visibility of the effect. |
| `nonBiologicalEntityTypes` | `[]` | Additional vanilla entity names or Forge names such as `modid:entityName` that produce no blood or biological debris. |

Adult villagers produce about 40% more spray and fragments at the default settings. The first load upgrades the previous default event caps of 64, the mark cap of 128 and lifetimes of 1,200 or 3,600 ticks. The internal effectDefaultsUpdated and woodchipperEffectDefaultsUpdated flags prevent repeated upgrades. You can set those values again after migration.

Players can run `/ntmclient set EXECUTION_DEVICE_GORE false` to hide blood particles, fragments and marks. Smoke, fire, sparks, ordinary wood chips, device animations and sounds still play. The Minecraft particle setting also reduces particle density.

### Mace and bear mace

Hold right-click to release bursts. Each uses one liter of the matching fictional irritant. A burst applies Blindness I, Slowness I, Weakness I, and temporary irritation to susceptible entities it reaches. Solid blocks occlude the spray. Compatible ground animals and villagers try to flee, and standard hostile mobs have difficulty retaining targets beyond four blocks. Repeat exposures refresh the effects up to the longer remaining duration. Bosses are immune by default. Undead, constructs and vehicles are immune, and player targets require PvP permission.

| `equipment.mace` mace key | Default | `equipment.mace` bear mace key | Default | Accepted values |
| --- | --- | --- | --- | --- |
| `enableMace` | `true` | `enableBearMace` | `true` | Boolean |
| `maceCapacity` | 16 | `bearMaceCapacity` | 8 | 1–1024 sprays |
| `maceRange` | 3 | `bearMaceRange` | 6 | 0.5–16 blocks |
| `maceAngle` | 25 | `bearMaceAngle` | 45 | 1–120° full cone opening |
| `maceDurationTicks` | 100 | `bearMaceDurationTicks` | 160 | 1–1200 ticks |
| `maceCooldownTicks` | 20 | `bearMaceCooldownTicks` | 30 | 1–1200 ticks, shared between both items for each player |

| Shared `equipment.mace` key | Default | Accepted values |
| --- | --- | --- |
| `macePlayerSusceptibility` | `true` | Boolean |
| `maceBossImmunity` | `true` | Boolean |
| `maceProtectionEffectiveness` | 1.0 | 0–1 fraction of effect duration blocked |

All `equipment.mace` keys above support `/rntconfig reload`. Reload affects subsequent bursts and refills. Existing status durations, active cooldowns and stored fluid retain their values. Headgear with `GAS_LUNG` protection reduces exposure and uses one point of applicable filter durability per burst. The `gameplay.effects.maceIrritationID` setting defaults to 80, accepts IDs 32–127 and requires matching client and server settings at startup.

Craft either sprayer shapelessly with one rubber ingot, one filled canister of its irritant and one plate. Use aluminum for mace and steel for bear mace. In the Chemical Reactor, combine 20 L of fresh water with one red dye to make 20 L of Mace Irritant. Combine 20 L of Mace Irritant with one black dye to make 20 L of Bear Mace Irritant. Hold the sprayer in a Refueling Station supplied with the matching fluid, or place it in the output fill slot of a compatible Tank, Barrel or Chemical Reactor.

### Natural villagers

Vanilla villagers can appear independently of villages during the Overworld's live passive spawn pass. They require dry surface positions with solid footing, collision-free space, and distance from players. Forest ground under foliage can qualify. The native pass respects `doMobSpawning` and its passive mob cap, and Forge chooses a random profession through the normal villager initialization. Villagers can join villages, breed and trade through vanilla behavior.

All these `entities.villagers` keys support `/rntconfig reload`.

| Key | Default | Accepted values |
| --- | --- | --- |
| `12.V00_enableNaturalVillagerSpawning` | `true` | Boolean |
| `12.V01_naturalVillagerSpawnWeight` | `2` | 0–100. Zero disables new natural villagers. |
| `12.V02_naturalVillagerMinGroupSize` | `1` | 1–4. Minimum target size for a selected group. |
| `12.V03_naturalVillagerMaxGroupSize` | `3` | Minimum target size through 4. Terrain, vetoes and population limits can yield smaller groups. |
| `12.V04_naturalVillagerLocalLimit` | `8` | 0–64. Zero disables new natural villagers. |
| `12.V05_naturalVillagerPopulationRadius` | `128` | 16–256 blocks horizontally, across elevations. |
| `12.V06_naturalVillagerMinPlayerDistance` | `24` | 24–128 blocks. The lower bound is vanilla's minimum. |
| `12.V07_naturalVillagerBiomeIds` | `1, 2, 4, 5, 6, 17, 18, 19, 27, 28, 29, 32, 33, 35, 36, 129, 130, 132, 133, 134, 155, 156, 157, 160, 161, 163, 164` | Forge biome ID list from 0–255. Out-of-range IDs are ignored. An empty list disables new natural villagers. |

The default list covers plains, forests, savannas, taigas, swamps, deserts and selected variants. Add the biome IDs from your modpack to allow additional Overworld biomes. The local limit counts living, loaded villagers with the saved `RNTNaturalVillager` marker around each qualifying candidate. Marked Overworld villagers also contribute to the native passive spawn count. Village-generated villagers, offspring and manually spawned villagers do not receive the marker. Lower limits apply to future admissions and leave existing villagers alive.

Natural villager spawning pauses in active Gemini phases 1–4 so GHE can deplete the available prey. Pausing the invasion resumes natural villager spawning when its own configuration permits it. Existing villagers remain eligible for GHE targeting, capture, Fake Person conversion, Deep Root Disease and Nature's Mockery conversion under the usual phase and disease rules. The `geminionly` gamerule and hostile-spawn multipliers govern hostile mobs separately.

### Squirrels

Squirrels appear on dry Overworld forest ground with nearby logs or leaves during the live passive spawn pass. They share the vanilla passive mob cap and respect `doMobSpawning`. Smaller packs can result from terrain, spawn protection, or nearby squirrels. Dropped vanilla crop seeds, RTM tea seeds, and compatible Ore Dictionary nuts and seeds are edible. Squirrels cannot be bred by feeding. Hunting yields the existing raw squirrel item, or cooked squirrel if the animal is burning.

Sneak-right-click a squirrel with an empty hand to carry it. Sneak-right-click a block with an empty hand to release it, or sneak-right-click a log with the stapler to attach it to the selected face. Staples are taken from the player's inventory after placement succeeds. Sneak-right-click an attached squirrel with an empty hand to detach it. Ordinary use of the stapler opens its template GUI.

All settings in `entities.squirrels` of `config/hbm.cfg` support `/rntconfig reload`.

| Key | Default | Behavior |
|---|---:|---|
| `enabled` | `true` | Controls new squirrel spawning, capture, and wolf and ocelot hunting of squirrels. Existing squirrels and attachments stay in the save. |
| `naturalSpawning` | `true` | Controls natural packs. |
| `stapling` | `true` | Controls new attachments. Existing squirrels can still be detached. |
| `spawnWeight` | `5` | 0–100. Zero removes squirrels from the natural spawn roll. |
| `minGroupSize` | `1` | 1–4. Minimum rolled pack size. |
| `maxGroupSize` | `3` | Minimum group size through 4. Maximum rolled pack size. |
| `localLimit` | `12` | 0–64. Counts loaded squirrels within 48 horizontal blocks. Zero disables natural packs. |
| `staplesPerAttachment` | `1` | 1–64. Inventory staples spent per successful attachment in every game mode. |
| `health` | `4` HP | 1–40 HP. Changes the maximum for new and existing squirrels on their next tick. |

Server-side Forge listeners can subscribe to `SquirrelInteractions.Captured` and `SquirrelInteractions.Attached`. Attachment events carry the player and squirrel UUIDs, dimension, log position, face, tree key and world tick. `SquirrelAttachments.get(world)` exposes lifetime successes, trees used, and current attachment locations by player UUID, including unloaded chunks. A tree key identifies the lowest reachable log in a bounded group of face-connected loaded logs, including multi-column trunks.

### Squirrel Stapler

Select **Squirrel Stapler** when creating a world. Dedicated servers use `level-type=squirrelstapler` when creating a new level. The cabin is east of spawn. Collect trophies on the hunt and sneak-use the stapler on the log rack with trophies and staples in inventory. The supply sign tops up ammunition, staples and basic supplies. The world shares one tally and an eligible player sleeping in the cabin bed starts the next day for everyone. The last deposit starts the finale.

All keys are under `entities.squirrelstapler` and support `/rntconfig reload`.

| Key | Default | Effect |
| --- | --- | --- |
| `enabled` | `true` | Runs campaign progression in Squirrel Stapler worlds. Disabling it pauses the campaign. |
| `days` | `5` | Campaign length from 1 to 30. Applies on creation or operator reset. |
| `normalSquirrelsPerDay` | `5` | Requires 1 to 64 normal trophies on each new day. |
| `largeSquirrelsAfterDayOne` | `1` | Requires 0 to 16 large trophies on each new day after day one. |
| `enableGhostSquirrels` | `true` | Allows ghost encounters. |
| `enableSquirrelBears` | `true` | Allows squirrel bear encounters from day four onward. |
| `enableParanormalEvents` | `true` | Enables the random event schedule. |
| `finalCountdownSeconds` | `180` | Sets the next finale countdown to 1 to 3,600 seconds. |
| `disableUnrelatedHostiles` | `true` | Suppresses ordinary hostile mobs in the campaign Overworld. |
| `disableUnrelatedStructures` | `true` | Suppresses unrelated RTM structures during campaign Overworld generation. |
| `disableGHEInvasion` | `true` | Pauses Gemini invasion in the campaign save. |
| `enableAtmosphericFog` | `true` | Enables the campaign distance fog. |
| `fogDistance` | `96` | Sets the starting fog distance to 24 to 256 blocks. |

The current quotas, tally, day, campaign length, and active finale countdown are saved with the world. Quota changes apply when the next day starts. Changing countdown length affects the next finale. The countdown pauses while the Overworld is empty. Operators can run `/squirrelstapler` for commands.

### UAP encounters

Natural UAP sightings take place in the Overworld after any player visits the Moon (Mun) and a nuclear weapon detonates in the Overworld. The milestones can occur in either order and are shared by the save. Dimension changes, logins and respawns on Mun record the visit. Full nuclear and thermonuclear weapons and weapon mini-nukes count when their blast runs. Conventional charges, exotic antimatter blasts, auxiliary blasts and visual effects do not qualify. On existing saves, the milestones are recorded from new observations, including the next login on Mun.

All keys are in `entities.uap` and support `/rntconfig reload`.

| Key | Default | Behavior |
| --- | --- | --- |
| `enabled` | `true` | Allow natural sightings. Milestone recording continues while disabled. |
| `requireMoonExploration` | `true` | Require a recorded visit to Mun. |
| `requireNuclearDetonation` | `true` | Require a recorded Overworld nuclear detonation. |
| `initialDelayTicks` | `24000` | Delay after the configured requirements are first met. Changes apply until a delay has started. |
| `minimumCooldownTicks` | `72000` | Minimum time from the last successful natural spawn. Reloads use the new value from that same spawn. |
| `maxActivePerDimension` | `1` | Loaded UAPs (including manually spawned ones) count toward natural spawn admission. Zero blocks natural spawning. |
| `preferNighttime` | `true` | Each eligible 600-tick check has a 1-in-12 chance at night and a 1-in-96 chance otherwise. With this off, the chance is 1 in 12 at any time. |

The initial delay and cooldown use saved Overworld game ticks. They continue while the world ticks with encounters disabled. Reloading keeps the existing initial deadline and applies the current requirements to future admissions. Downtime adds no ticks. A failed roll or placement does not start a cooldown.

Sightings use already-loaded, collision-free air with open sky and a clear view from a living, awake player within 64 blocks. Further sightings start beyond observation range of any existing UAP in the area. The natural spawn pass respects difficulty, `doMobSpawning` and Gemini's automatic hostile-spawn rules. A natural sighting lasts up to 1,200 active entity ticks and ends on chunk unload or restart. `/summon UAP` and existing spawn items bypass the natural gates and retain their normal persistence.

### Europa Lank encounters

Natural encounters take place on Europa, which uses the Laythe dimension internally. Excavation is shared across the save and permanently unlocks encounters at the configured threshold. Mining eligible terrain by hand or removing it with the RTM Excavator or Mining Laser adds to the total. Eligible blocks include Europa's packed ice, snow blocks, stone, silt, oil ore, clay, netherrack, sulfur and asbestos. World generation, explosions, liquid removal, simulated players and machines that extract resources without removing blocks do not advance the total.

Forge placement events record placed terrain in each chunk's save data. Mining tracked positions clears the mark. Saves cannot recover placement history from before this feature was installed. Blocks moved by pistons or gravity, set by commands, or placed by mods that omit Forge's placement events can lose or bypass provenance. Other excavation machines require their own integration.

All keys are in `entities.europaLank` and support `/rntconfig reload`.

| Key | Default | Accepted values and behavior |
| --- | --- | --- |
| `enabled` | `true` | Boolean. Allows new natural encounters. Excavation tracking continues while disabled. |
| `requireExcavation` | `true` | Boolean. Requires the shared unlock for natural encounters. |
| `excavationThreshold` | `64` | At least 1 block. An earned unlock is permanent. |
| `minimumCooldownTicks` | `48000` | Nonnegative game ticks. Starts or extends the cooldown when a natural encounter begins or ends. |
| `maxActivePerDimension` | `1` | 0–64 simultaneous natural encounters. Zero prevents natural spawning. |
| `minimumStalkingDistance` | `32` | 8–95 blocks. |
| `maximumStalkingDistance` | `64` | Greater than the minimum, up to 96 blocks. |
| `retreatDistance` | `12` | At least 1 block and below the minimum stalking distance. |
| `passiveStalking` | `true` | Boolean. Turning it off restores legacy hunting. |

Eligible spawn checks roll once every 200 ticks with a 1-in-12 chance. A spawn requires loaded, dry footing and enough room for the Lank, outside the visible forward view estimated from nearby players' server-side eye positions and facing. Only one Lank claims a given player for stalking. Passive Lanks face their target, wait when within observation range, follow on foot when the distance changes and retreat when approached. Natural encounters can end after the Lank has spent two to five minutes active and nearby players' sightlines are blocked. Natural visitors also end on chunk unload or restart. Summoned and previously saved Lanks retain normal entity persistence. Operator summons bypass natural spawn checks.

The shared cooldown uses saved Overworld game ticks. A reload keeps the current deadline. Future encounter starts and ends use the current setting. Changes to the active cap and enablement apply to future admissions.

### Gemini-only mode and hostile spawn suppression

`entities.gemini.geminiOnly=false` initializes the `geminionly` gamerule when a server world has no saved value. Existing saved values take precedence and reload never overwrites them. As with vanilla gamerules, dimensions of one save share the rule; different saves retain independent choices. Change it immediately with `/gamerule geminionly true` or `/gamerule geminionly false`.

When true, the rule rejects non-GHE automatic hostile spawn attempts in every dimension. It takes priority over phase suppression and applies in every activation mode. The permitted classes come directly from Gemini entity registration, including Woodcrawler, Fake Person, Nature's Mockery, Underground Gardener, Ocean Gardener, Wretch and their registered support entities. Other HBM entities receive no namespace exemption. This rule leaves passive creatures and villagers alone and treats calm Endermen and zombie pigmen as neutral. Other mods' creatures use their actual Forge monster classification, so a mod declaring a neutral creature as a monster may require its own compatibility support.

With `geminionly=false`, `geminiStageSpawnSuppression=true` enables these default non-GHE hostile spawn-attempt acceptance rates in the Overworld, using the existing saved invasion phase:

| Existing phase | Setting | Default acceptance |
| --- | --- | --- |
| 0: locked/no invasion | Fixed | 100% |
| 1: early encounters | `geminiPhase1HostileSpawnMultiplier` | 75% |
| 2: infection | `geminiPhase2HostileSpawnMultiplier` | 50% |
| 3: nests and coordination | `geminiPhase3HostileSpawnMultiplier` | 25% |
| 4: Wretch camps | `geminiFinalStageHostileSpawnMultiplier` | 0% |

All multiplier settings are in `entities.gemini`, clamp to `[0,1]`, and apply after a successful reload. They change attempt acceptance probabilities, not guaranteed population percentages or mob caps. Repeated checks for one candidate share one random roll. Other dimensions keep normal phase-based rates because this invasion's activity is Overworld-only. Suppression uses the saved phase while the selected activation condition is satisfied, including while the `enabled` master switch pauses scheduling. Selecting `DISABLED` or locking the milestone in `MARS` restores phase-0 rates. Set `geminiStageSpawnSuppression=false` to turn off phase suppression independently.

Filtering uses server-side `LivingSpawnEvent.CheckSpawn`, covering vanilla natural spawning and modded automatic spawners that honor that Forge hook. The custom natural Sandworm, Prismarine Colossus and Giant Enderman encounter producers also consult the same policy before insertion; their manual eggs/commands and existing encounters are unchanged. It never removes existing mobs or filters chunk loading, `/summon`, or spawn eggs. Gardener nest construction, emergence/retreat, reproduction, cocoons, Woodcrawler villager conversions, Fake Person creation and infection keep their existing progression, difficulty, protection and population gates, including their existing independence from `doMobSpawning`. Scripted Woodcrawler encounters are also independent of `doMobSpawning`; Gemini-only filtering exempts GHE entities before evaluating hostile suppression.

Forge 1.7.10 does **not** expose a safe universal automatic-spawn veto. Vanilla cage spawners, reinforcements, portals, structures and mods that insert entities directly can bypass `CheckSpawn`; their entities are retained rather than risking cancellation of commands, eggs or saved entities. `SpecialSpawn` cannot fix this: vanilla calls it after insertion, and cancellation only skips spawn initialization. These bypass paths are outside this filter's coverage.

## Energy, fluid and machine settings

Electrical energy is shown in joules and power in watts. Machine JSON uses exact half-joule counts for migrated capacity keys such as `energyCapacityQuanta`; explicit older settings remain supported where the native loader accepts them. A fresh default does not overwrite a value already saved in the server's configuration.

Fluid quantities depend on the fluid: ordinary liquid litres, standard gas litres, steam water mass and specialist quantities are distinct. Capacity does not increase process throughput or generator power. Reducing capacity preserves stored contents and stops further filling until room exists. Reactor HU is separate from qualified process heat.

See [compatibility and persistence](development/compatibility.md), [generator configuration](development/generator_reference.md#configuration-and-recipe-compatibility) and [fluid quantities](development/fluid_reference.md) for exact keys, units and migration rules. [Water quality](gameplay/chemistry.md#water-quality) explains which water to supply.

## Main Forge config: `config/hbm.cfg`

The main config is generated from these source categories:

| Category | Typical contents |
| --- | --- |
| Legacy category | New location |
| --- | --- |
| `01_general` | Settings move by purpose to `compatibility`, `debugging`, `client`, `equipment.weapons`, `machines.powernetwork`, `space.environment`, `gameplay` subcategories and the relevant world generation entries. |
| `02_ores` | `worldgen.ores` by dimension and bedrock pool, with oil and celestial fluid deposits under `worldgen.environment`. |
| `03_nukes`, `06_explosions`, `07_missile_machines`, `08_potion_effects` | `equipment.explosives`, `gameplay.explosions`, `machines.missiles`, `gameplay.effects`. |
| `04_dungeons`, `15_structures` | Per-site categories under `worldgen.dungeons`, `worldgen.structures` and `worldgen.environment`. Active legacy per-chunk rarity fields become `oneInChunks`. |
| `05_meteors` | Active impact controls in `gameplay.meteors` and `client.effects`. Inactive natural meteor settings are retained in the migration backup. |
| `09_machines`, `10_dangerous_drops`, `11_tools`, `19_weapons`, `27_restraints` | `machines.processing` and `machines.woodchipper`, `equipment.drops`, `equipment.tools`, `equipment.weapons` and `equipment.mace`, `equipment.restraints`. |
| `12_mobs`, `20_rabies`, `21_gemini` | `entities` by mob or system, including `entities.rabies` and `entities.gemini`. Ocean Temple placement and the arena master move under `worldgen.dungeons`. |
| `13_radiation`, `14_hazard`, `18_pollution` | `radiation.exposure`, `radiation.materialhazards`, `radiation.pollution`. |
| `16_biomes`, `17_dims` | `space.biomes`, `space.dimensions`; blast-created biomes move to `radiation.craterbiomes`. |
| `528`, `LESS BULLSHIT MODE` | `gameplay.reasim`, `gameplay.simplified`. |

For most properties RTM strips the numeric key prefix and retains the descriptive part. Ore settings use explicit `AttemptsPerChunk`, `OneInChunks`, or `Weight` suffixes. The exact mapping is maintained by the Forge property readers and [ConfigLayout](../src/main/java/com/hbm/config/ConfigLayout.java).
| `528` | 528-mode progression/balance controls. |
| `LESS BULLSHIT MODE` | Easier progression recipe and safety controls; forced off while 528 mode is enabled. |

### High-impact keys

| Key | Default | Meaning |
| --- | ---: | --- |
| `2.0RTM` | `true` | Enables nuclear warfare, primarily for server moderation. |
| `enable528Mode` | `true` | Enables 528 mode. |
| `enableLessBullshitMode` | `false` | Enables easier progression mode when 528 mode is off. |
| `1.42_threadedAtmospheres` | `true` | Runs atmosphere blobbing on a separate thread for performance. |
| `1.43_serverSafety` | `false` | Enables automated entity culling behavior described by the config comment. |
| `1.99_enableExpensiveMode` | `false` | Enables expensive-mode balance. |
| `6.XX_enableChunkLoading` | `true` | Allows procedural explosions to keep the central chunk loaded. |

### Nuclear aftermath

In `gameplay.explosions`, use `6.05_falloutRainDuration` to set the black rain duration in world ticks. It defaults to zero, which disables the effect. Black rain starts when a fallout job with a radius greater than 150 blocks finishes in a dimension with a sky and sufficient atmosphere. It uses that job's center and radius and leaves vanilla weather settings alone.

`6.06_falloutRainRadiation` sets the deposit in hundredths of a RAD per second for one sky-exposed column per loaded chunk in the rain footprint. It defaults to zero for visual-only rain. Deposits use the configured chunk radiation system. The rain region survives chunk unloads and server restarts for its remaining world ticks. Chunks that load during the rain can receive deposits on subsequent ticks.

`6.13_nuclearRemainsLimit` defaults to eight and accepts values from zero to sixteen. It limits decorative skull blocks from eligible humanoid casualties per nuclear detonation. Zero disables new markers. Placement uses suitable space in loaded chunks after explosion terrain work, and the markers yield no items.

### Missile production and existing saves

Weld a named airframe in the Arc Welder. At the Missile Assembly Station, install its matching targeting circuit, warhead, and airframe in the first three slots, then press Assemble. NEI shows both steps. Hover over the empty circuit and warhead slots after inserting an airframe to see the required parts. Recover any old fins or thruster still stored in the two former input slots.

World War II and early Cold War systems use lower-tier fabrication. Late Cold War, post–Cold War, and contemporary systems require progressively higher targeting circuits and more costly airframe recipes. Each airframe still takes one matching warhead component. For multi-warhead missiles, this component represents the complete payload package. The fixed roster uses the existing launch pads, designators, fuel and power systems. Ballistic classes use different launch ramps, arcs and descent speeds. Cruise missiles fly low and level, boost-glide systems descend from a raised flight profile, and SLBMs eject before showing their main exhaust. Both naval entries use the existing pads. Payloads, fuel volumes, flight parameters, and blast effects are Minecraft balance choices.

By default, Minuteman III and Yars each carry three warheads. Trident II, M51 and Oreshnik each carry four. R-36M, Peacekeeper and DF-41 each carry five. Sarmat carries six. The `mirvCount_<airframe>` entries in `03_nukes` can reduce these counts, with one selecting a single payload at full strength. The other strike platforms carry one warhead, and Spartan uses its interceptor behavior. `mirvImpactRadius` sets the radius in blocks around the designator coordinates. `mirvWarheadPowerPercent` scales the smaller individual impacts, and `mirvSeparationEffects` toggles the separation smoke burst. Server counts appear in tooltips and machine interfaces.

`equipment.weapons.enableNuclearGameplay` continues to gate launches. `equipment.explosives.missileRadius` sets the rusted silo blast radius and scales Sarmat's Minecraft payload. Existing recipe JSON files still replace their machine's defaults. If your server overrides `hbmArcWelder.json`, merge the airframe recipes from a newly generated default file into the override to add the new recipes.

| Existing saved item ID suffix | Former role | Phase 1 item |
| --- | --- | --- |
| `missile_generic` | Basic HE | A-4 V-2 |
| `missile_incendiary` | Light incendiary | PGM-11 Redstone |
| `missile_cluster` | Light cluster | MGM-140 ATACMS |
| `missile_buster` | Light bunker buster | 9K720 Iskander-M |
| `missile_strong` | Medium HE | R-17 Elbrus |
| `missile_incendiary_strong` | Medium incendiary | MGM-52 Lance |
| `missile_cluster_strong` | Medium cluster | DF-21 |
| `missile_buster_strong` | Medium bunker buster | BGM-109 Tomahawk |
| `missile_burst` | Heavy HE | DF-26 |
| `missile_inferno` | Heavy incendiary | Shahab-3 |
| `missile_rain` | Heavy cluster | DF-17 |
| `missile_drill` | Deep terrain breach | Conventional Prompt Strike |
| `missile_nuclear` | Atlas D nuclear strike | SM-65D Atlas D |
| `missile_nuclear_cluster` | Atlas F heavy nuclear strike | SM-65F Atlas F |
| `missile_doomsday` | Doomsday strategic strike | RS-28 Sarmat |
| `missile_doomsday_rusted` | Rusted silo launch and salvage | Damaged Titan II. The silo launches Titan II, or the anvil restores the extracted missile. |
| `missile_micro` | Low-yield nuclear strike | MGM-29 Sergeant |
| `missile_anti_ballistic` | Radar-assisted interceptor | LIM-49A Spartan |

The old decoy, small and strong EMP, stealth, test, and Reliant Robin items still load from saves. The fixed pads reject these retired items. The remaining old custom missiles can launch from the Launch Table and Compact Launcher. The station no longer builds arbitrary custom missiles and the old Creative presets and standalone N2 and Tectonic warhead recipes are gone. Existing in-flight entities retain their saved entity IDs and old payload behavior. The already-disabled Taint, Black Hole, Schrabidium, Tectonic, Endothermic, and Exothermic missile entries stay outside the playable roster. The carrier and Soyuz spaceflight systems use their existing machinery.

The roster uses the U.S. Air Force historical classifications for Thor and Jupiter. Agni-V is listed as an IRBM using India's published range and the standard classification boundary. Oreshnik is also listed as an IRBM. External models are stylized, with approximate silhouettes for programs whose public imagery is limited. [USAF strategic missile history](https://www.nationalmuseum.af.mil/Visit/Museum-Exhibits/Fact-Sheets/Display/Article/197478/sentinels-of-freedom-air-force-strategic-missiles/) · [Indian Ministry of Defence Agni-V release](https://www.pib.gov.in/PressReleasePage.aspx?PRID=1767034&lang=1&reg=3) · [U.S. Department of Defense Oreshnik announcement](https://www.war.gov/News/News-Stories/Article/article/3975321/russians-launch-new-missile-at-dnipro-us-provides-ukraine-with-new-tactical-wea/)

### The Iris / Hungry Eye

The Iris is the Gemini invasion controller's distant cosmic presence, rendered only in the Overworld sky before terrain and clouds. Its fixed direction is northeast (+X/-Z), 45 degrees above the horizon, shared by all players regardless of position, camera or flight height. Phase 1 has rare small clear-night reveals; phase 2 exposes the eye at night; phases 3 and 4 enlarge the organism and permit limited daytime visibility. The final phase remains playable and never triggers planetary destruction.

Rare smooth darkness/red-haze events and original low organic ambience intensify with phase and proximity to loaded Gemini organisms, completed underground nests/camps and the player's existing Deep Root infection. Existing invasion opportunities occasionally produce a pulse; phase transitions and completed structures share a two-minute event throttle. Effects never change world weather, blocks or block light. The scene tint is visual only. No Iris entity, hitbox, health bar, new dimension or chunk loading is involved.

| Setting in `entities.gemini.iris` | Default | Behavior |
| --- | --- | --- |
| `rendering` | `true` | Enable the celestial body; operator `show` bypasses this. |
| `environmentalEffects` | `true` | Enable atmospheric disturbances and ambience independently of body rendering. |
| `apparentSizeMultiplier` | `1.0` | Angular size multiplier (0.25-2); final diameter is approximately 64 degrees at default. |
| `pupilAnimationSpeed` | `1.0` | Dilation speed (0-4); zero freezes dilation, while observation remains independently timed. |
| `observationIntervalSeconds` | `900` | Random opportunity spacing is 1-2 times this value divided by phase (minimum 15 seconds); not every opportunity succeeds. |
| `observationDurationSeconds` | `60` | Total duration (20-3600 seconds), including slow arrival and return. |
| `ambientSoundIntervalSeconds` | `600` | Random phase-scaled sound opportunities; infestation increases local acceptance. |
| `atmosphericIntensity` | `0.6` | Atmospheric strength (0-1). |
| `progressionBasedVisibility` | `true` | Rare early reveals and night/day restrictions; disabling shows unlocked stages continuously with weather attenuation. |
| `minimumRenderDistanceChunks` | `2` | Hide automatic body rendering below this client terrain-distance setting (2-16). Sky geometry uses no physical distance cutoff or chunk requests. `show` bypasses this. |

All settings support `/rntconfig reload` and synchronize from the server without reconnecting. Existing randomized countdowns finish before using new interval values; active observation durations retain their snapshots. Iris countdowns, animation time, observations, disturbances and separate debug overrides live inside the existing `GeminiInvasion.dat`; phase progression is not duplicated. Natural timers pause while disabled, locked or empty, without offline catch-up. Clients clear snapshots when leaving the world and receive refreshed state on join, respawn, dimension transfer and every server second.

Appearance is an original procedural planetary tissue texture on retained curved geometry, with a separate irregular dark red opening. No footage or human eye texture is used. Primary visual references are Gemini Home Entertainment's [Our Solar System](https://www.youtube.com/watch?v=6gCUsOfgjvs) and [Crusader Probe Mission](https://www.youtube.com/watch?v=0sd2ahUfi9Y). Targeted observation, gradual apparent approach and timed atmospheric disturbances are gameplay interpretations, not confirmed abilities or astronomical measurements from the series. Neptune remains a separate celestial body in the existing planetary system; this feature gives it no independent invasion leadership or boss behavior.

### Lights in the Sky and Harvest

Lights are airborne Gemini predators. Small groups watch exposed players from above at night, drift toward open areas and sometimes disappear under a player's gaze. A Light can dive on an exposed survival or adventure player, animal or villager. The grip lifts the victim, deals one burst of damage and lowers the victim before the Light withdraws. Hitting the Light or breaking its grip can interrupt the sequence. Cover and vehicles can prevent a Light from acquiring prey.

Harvest spreads a larger group across the area. Amber glows and a deeper call distinguish it from ordinary encounters. Harvest can trigger the existing Iris disturbance, and nearby Underground Gardeners search farther and more frequently while using their usual nests and routes. Active surface cocoon gardens, nests and Wretch camps make nearby encounters more likely. Natural encounters start in the Overworld between world times 13000 and 22499, outside Peaceful difficulty, and begin to withdraw near dawn. The invasion phase and nearby infestation influence the odds.

| Setting in `entities.gemini.lights` | Default | Behavior |
| --- | --- | --- |
| `enabled` | `true` | Allow natural Lights in the Sky and Harvest encounters. |
| `minimumPhase` | `3` | Earliest eligible phase (1–4). Harvest also requires phase 3 or later. |
| `ordinaryIntervalSeconds` | `480` | Base interval for ordinary encounter odds (30–86400). The server rolls every 15 eligible seconds. |
| `harvestIntervalSeconds` | `2400` | Base interval for Harvest odds (60–86400). The server rolls for Harvest first. |
| `maximumActiveLights` | `10` | Maximum group size (0–16). Zero prevents admission. Ordinary groups aim for 3–4 Lights and Harvest groups for 8–10, subject to the cap and loaded airspace. |
| `eventDurationSeconds` | `160` | Maximum active duration of a new encounter (30–600 seconds). |
| `detectionRange` | `80` | Horizontal observation range in blocks (16–112). |
| `huntingRange` | `42` | Horizontal distance for committing to a hunt (8–80 blocks, capped by detection range). Animals and villagers use a more local search. |
| `harvestDamage` | `10.0` | Health points of damage per completed charge (0–40). |
| `movementSpeed` | `0.38` | Base flight speed in blocks per tick (0.08–0.8). Drifting, diving and climbing use different fractions or multiples of this speed. |

Operators can use `/gemini lights start|stop|status` and `/gemini harvest start|stop|status` in the Overworld. A successful forced start replaces the current encounter and uses the sender's area or world spawn for the server console. It skips the phase, enablement, time, difficulty and natural terrain eligibility checks. The cap and loaded-airspace checks still apply. A force stop releases captives immediately. The server allows one active encounter across the Overworld and keeps its Lights and grips in memory. A world unload or restart ends the encounter. Settings are read through `/rntconfig reload`. An active event keeps the duration set when it started.

### Gemini invasion progression

Set `S:geminiActivationMode` in the `entities.gemini` category of `config/hbm.cfg`. The `enabled` master switch defaults to `true` and can pause natural invasion activity in any mode.

| Mode | Natural invasion behavior |
| --- | --- |
| `DEEP_SPACE_PROBE` (default) | Start Phase 1 after a probe discovers the Iris beyond Neptune, loses signal, and the configured activation delay elapses. |
| `MARS` | Start Phase 1 when a server player reaches the planet Mars (Duna). The arrival check requires the planetary dimension on transfer, login, or respawn. A recorded milestone applies to the entire world, including visits made while another mode was selected. |
| `IMMEDIATE` | Start Phase 1 on the next invasion update with a player in the Overworld. Planetary travel is optional. |
| `DISABLED` | Pause natural phase advancement, new GHE spawns, and natural construction. Existing creatures and structures are retained. In-flight Lights finish their normal encounter lifecycle. |

Use `/rntconfig reload` to apply mode changes. Explicitly configured modes remain in effect after an upgrade. A started invasion retains its saved phase and countdowns. Switching to `DEEP_SPACE_PROBE` keeps a started invasion active. Switching to `MARS` with no saved milestone pauses progress until a qualifying arrival. Invalid modes are rejected on reload. Startup logs an invalid mode and restores the default.

The Overworld stores the shared phase, timers, Mars milestone, probe missions, and first Iris discovery in `data/GeminiInvasion.dat`. Phase 0 means the invasion has never initialized. Older saves with only the Mars milestone enter Phase 1. Older saves with no recorded milestone require a qualifying arrival or command override in `MARS` mode. One Minecraft day of invasion progression means 24,000 active Overworld ticks with players present. Shutdown, an empty Overworld, and a closed activation gate pause phase advancement.

Operators can use `/visitedmars true` and `/visitedmars false` from any dimension to set the saved milestone. In `MARS` mode this also unlocks or pauses the invasion and controls manual egg admission. Manual eggs in `IMMEDIATE` and `DISABLED` work without the Mars milestone. In `DEEP_SPACE_PROBE`, the probe requirement also gates manual eggs before Phase 1. The `/gemini` phase, timer, and encounter debug commands remain available.

| Phase | Additional delay | Enabled content | Encounter percent |
| --- | --- | --- | --- |
| 1 | Selected activation condition | Frequent forest Woodcrawler encounters, villager capture and Fake People | `phase1EncounterPercent=25` |
| 2 | `phase2DelayDays=3` | Deep Root transmission/progression and terminal Nature's Mockery conversion | `phase2EncounterPercent=50` |
| 3 | `phase3DelayDays=5` | Underground Gardener nests, rare Ocean Gardeners, bounded organic block spread/budding, local creature coordination and default eligibility for Lights in the Sky and Harvest | `phase3EncounterPercent=75` |
| 4 | `phase4DelayDays=7` | Rare Wretches at automatically scheduled abandoned camps | `phase4EncounterPercent=100` |

Delays accept 1-10000 days and measure time spent in the preceding phase; default phase 4 begins after 15 active days. Encounter percentages accept 1-100 and still thin ordinary natural Woodcrawler attempts and Ocean Gardener discovery. They do not scale or reject scripted Woodcrawler encounters or automatic structure scheduling. Ocean Gardeners retain their separate bounded minute opportunity from phase 3; camps and underground nests use independent saved active-time schedules.

#### Deep Space Probe

Assemble one Deep Space Probe from one Satellite Base, one Radar Dish, four Advanced Control Units, four Military Grade Circuit Boards, and eight Magnetrons. Put the probe in the first slot of a Satellite ID-Linker and a Satellite Control Interface in the second slot. The linker assigns one mission ID. Use a separate interface for each probe you want to access without retuning.

Load the linked probe into the satellite slot of an Overworld Soyuz Launch Platform in satellite mode. The launch requires a Soyuz-FG, 128,000 mB each of kerosene and oxygen, and the platform's usual 75% power charge. The flight clock starts at liftoff. The server estimates distance from Earth's orbit to a survey point at 105% of Neptune's orbital radius. Travel time uses the fallback setting because the navigation computer requires a registered destination for transfer timing. The probe has no waypoint or destination dimension, and the Soyuz carrier's chunk can unload during the mission.

Right-click the linked Control Interface for mission status, distance, travel ETA, signal strength, anomaly status, and the last received packet in chat. Sneak-right-click for the transmission log, including after signal loss. A linked interface works in any dimension. Use the linker to copy a linked interface to another or retune the interface for a new probe. Copy a regular satellite frequency to the interface to return it to normal orbital operation.

The following settings live under `entities.gemini.probe` and reload through `/rntconfig reload`. Durations are bounded server ticks and are captured at launch along with the transmission setting. Missions already launched keep running if new probe launches are disabled. The timers count loaded Overworld ticks, even with players in other dimensions, and resume after restart. The first completed encounter saves the discovery and its activation delay for the entire world.

| Key | Default | Behavior |
| --- | --- | --- |
| `enabled` | `true` | Allow new probe registrations and launches. |
| `travelTicks` | `168000` | Fallback outbound travel duration (20–240,000,000 ticks). |
| `anomalyTicks` | `6000` | Time from arrival in the outer solar system to signal loss (160–240,000,000 ticks). |
| `activationDelayTicks` | `24000` | Time after the first signal loss before Phase 1 can activate (0–240,000,000 ticks). |
| `anomalousTransmissions` | `true` | Show the staged anomalous transmissions. Discovery and signal loss also happen with the messages disabled. |

Scripted forest encounters use these `entities.gemini` defaults (20 ticks per active second):

| Phase | Key prefix | Minimum/maximum seconds | Minimum/maximum target count |
| --- | --- | --- | --- |
| 1 | `woodcrawlerInvasion` | 45 / 90 | 2 / 3 |
| 2 | `woodcrawlerInvasionPhase2` | 30 / 60 | 2 / 4 |
| 3 | `woodcrawlerInvasionPhase3` | 20 / 45 | 3 / 5 |
| 4 | `woodcrawlerInvasionPhase4` | 15 / 30 | 4 / 6 |

Append `MinIntervalSeconds`, `MaxIntervalSeconds`, `MinCount` or `MaxCount` to the prefix; for example `woodcrawlerInvasionMinIntervalSeconds=45`. Intervals clamp to 1-86400 seconds, counts to 0-16, and each maximum is raised to its minimum. Counts are targets, subject to loaded forest terrain, difficulty, spawn weight, placement, Forge vetoes and existing species/combined population caps including pending cocoons. `woodcrawlerInvasionMaxSpawnAttempts=24` clamps to 1-24 and bounds the entire event, including failed positions. Encounters prioritize loaded forests around active survival/adventure players, approximately 28-64 blocks away, prefer positions behind nearby observers, and separate each event's creatures by at least eight horizontal blocks. No chunks are force-loaded; the next interval is reserved before placement, including failed encounters.

Vanilla Forest and the registered Flower Forest mutation are explicitly eligible alongside forest classes and Forge-tagged modded forests, for both ordinary natural registration and scripted placement. Scripted encounters use the existing crawling posture to fit beneath canopies, retain dry supported space/collision checks and reject artificial block light above 7. Daylight is admitted by the scripted path so existing daytime shelter/burrowing AI can operate; ordinary natural spawning retains its native light checks. Successful cave encounters use the existing geological-cover and underground emergence system. These rules do not guarantee immediate daytime visibility: burrowed creatures retain their normal night/disturbance emergence conditions.

When the new keys are absent, the old default interval pair `minEventIntervalSeconds=1200` / `maxEventIntervalSeconds=2400` migrates to the table above. A customized legacy pair is imported with its previous per-phase scaling; explicit new keys always take priority. To deliberately retain the exact old default pacing, put those values in the new interval keys. Startup saves the new configuration keys; `/rntconfig reload` applies them without rewriting the file. Existing countdowns retain their remaining delay across upgrades, phase changes and reloads, so an already scheduled old event can still take its original time to arrive. Phase and Mars progress are never reset.

`geminiPreventSleeping=true` blocks survival/adventure bed sleep throughout active Overworld invasion phases 1–4 and sends exactly `I don't feel tired for some reason` in ordinary chat once per attempt. Creative players and other dimensions retain their existing sleeping behavior. Locking/disabling the invasion or disabling this option restores normal bed behavior. A player already sleeping when the restriction becomes active is woken on the next server player tick.

`woodcrawlerInvasionDiagnostics` defaults to `false`; set it to `true` for server log summaries of successful encounter counts, unsupported biomes, unavailable loaded positions, placement rejection, population capacity, Forge spawn vetoes and failed world insertion. Paused scheduling reports the current progression blocker. Failures are throttled to once per reason per world per active minute, with no per-position logs. Gemini-only policy cannot itself reject registered GHE entities; another handler's `CheckSpawn` veto is reported as a Forge rejection, while a canceled join is reported as an insertion failure.

`maxLoadedCreatures=32` (0–256) caps combined new natural Gemini admissions, alongside the existing species caps and `gardener.maxLoaded=16` / `wretch.maxLoaded=1` (0–16 each). Zero prevents new natural admissions. Manual spawn eggs bypass the general loaded caps, but Underground Gardeners also respect their saved population cap (at most 16). Their creatures count toward subsequent natural admissions. Chunk-loaded creatures are always retained, including when caps are lowered below the saved population; spawning waits for space. Boss collision parts are disposable attachments and do not count as creatures. Membership follows joins and loaded entity lifecycle, without ticking searches through all world entities. Underground Gardeners additionally keep a saved living-UUID census, including unloaded survivors and existing nest reservations. A one-time upgrade scan reads at most one saved Overworld chunk per server tick without loading terrain; new Underground Gardener admissions wait until this census completes. Unreadable save data pauses admissions and logs the failure. Existing saved creatures are retained even if their population already exceeds 16. Previous default Underground caps of 2 or 3 migrate once to 16 (`gardener.residentDefaultsVersion=2`); other custom limits remain. The legacy `maxLoaded` key now caps loaded plus unloaded Underground Gardeners. `gardener.replenishSeconds=300` (10-86400) controls single-resident nest replenishment, with a full delay after death and no offline catch-up. `gardener.residentsPerNest=3` (2-3) is the living resident target. Killed identities never return; replacements get new UUIDs. Waiting nests/camps do not consume spawn retries while population caps are full.

Natural Gemini creatures and producers use `GeminiInvasionManager.canActivityOccur(world, requiredPhase)` before spawning, spreading, generating or updating activity; the one-argument form checks phase 1. The gate checks the selected activation condition and phase in the server Overworld. Scheduled integrations use `GeminiInvasionManager.InvasionEvent` on `MinecraftForge.EVENT_BUS`, dispatched synchronously after the gate and delay. Deferred work must check its phase again when executed. Setting `enabled=false` or selecting `DISABLED` pauses progression, natural scheduling and natural Gemini producers. Saved natural creatures become dormant, live captives are released by natural rooted predators, and Woodcrawler captive snapshots remain saved for resumption. Saved creatures, infection records, nests, camps, and the milestone remain in the world. Manual creatures retain their Forge entity data exemption from phase, enablement, and population checks for admission and combat. Underground Gardeners retain their saved population ceiling. Eggs leave world progression, disease, and environmental spread governed by the natural gates.

From phase 3, a sighted target can alert at most four nearby Woodcrawlers/Fake People within 16 blocks. Allies retain their own target eligibility, visibility, capture, recovery and native AI rules. Gemini faction members reject friendly attacks. Target scans are periodic and detailed local Mockery/Gardener/feeding checks inspect at most 32 candidates. Organic contact shares one infection establishment check per host per second; confirmed carrier wounds retain the existing disease handler and are not registered a second time.

#### Fake People and Woodcrawler captives

`woodcrawlerMaxLoaded=16` (0–64) caps active Woodcrawlers; `woodcrawlerMaxPending=16` (0–64) caps combined loaded Gardener and villager-processing cocoons, conservatively including undecided conversion outputs. New biomass also respects `maxLoadedCreatures=32`, and Woodcrawler admission counts active creatures plus pending cocoons against that combined cap. A hatching cocoon exchanges its reservation for one output so a full pending cap cannot deadlock hatching. Existing entities and cocoons remain after limits are lowered. On the first load after this update, previous default active and Gardener cocoon limits of 8 migrate to 16; other custom values remain. `woodcrawlerPopulationDefaultsVersion=1` records the migration (set it before upgrading to retain an intentional limit of 8). Gardener cocoon creation, both cocoon processing systems and Woodcrawler conversions run independently of `doMobSpawning`; phase, difficulty, mod-specific limits, protection events and native entity admission still apply. Scripted Woodcrawler encounters are also independent of `doMobSpawning`. Ordinary natural Woodcrawler spawns retain vanilla spawning rules, as do unrelated mobs.

Woodcrawler hunting now favors darkness. During daylight, idle Woodcrawlers seek cover and settle into suitable natural soil without editing terrain. A remembered active hunt defers routine dormancy, including in dark buildings; dangerous light, fire and UV still override pursuit. Entry and emergence use the synchronized 20-tick burrow timeline with eased body lowering/rising and inward-folding limbs; walking, climbing and attack poses yield throughout the transition. Attacks and prey capture remain blocked while burrowing. Fully submerged movement remains concealed; fully dormant creatures are hidden, cannot be selected or pushed, and reject ordinary damage. Explosions can wake them without damaging the buried creature; void removal still works. Dormancy survives saving. Night emergence requires five seconds at light level 7 or below and clear standing or crawling space; damage during entry/emergence or a major buried disturbance delays renewed dormancy. Bright exposure prompts retreat, while short dark detours and local fire checks guide ordinary hunting. Fire damage is amplified, and nearby unobstructed flames cause escalating heat damage only when native burning/lava damage is absent. UV exposure comes from the existing powered ultraviolet FEL beam, UV weapon modes and the UV flashlight, with obstruction/range retained. Torches and ordinary fire are visible-light or heat threats; ordinary lamps and ionizing radiation are not UV emitters. Nearby visible artificial lights prompt retreat without dealing UV damage. Sustained direct UV interrupts attacks and releases a held victim after 30 ticks, with bounded damage once per second.

Woodcrawlers traverse attached walls in both directions. Hunting gives ground routes and reachable entrances priority; wall contact alone cannot start a climb. After failed walking routes and an entrance sweep, a climb requires a ledge within eight blocks that crosses a low barrier, improves access to elevated prey, or provides a clear attack/entry ray or a breakable obstruction toward the remembered position. Climbing continues to update target memory and receives changes to the remembered destination; excessive ascent returns to a descent. Thin fence rails, posts, closed gates and walls use supported crest positions and local exposed-face checks; these barriers can be crossed even when the destination is below a raised yard. Nearby fence approaches bridge native paths that stop short of the rail, with cached collision checks that reject intervening solid walls, doors and fire/lava hazards. Idle creatures resting on a rail use bounded local escape steering to reach supported footing even when no prey is visible. Stalled descents at connected corners step the complete body clear of both rails toward a nearby verified landing; this dismount survives saving. Roof-lip contact remains valid until the feet clear the surface; stalled climbs use actual movement progress and a local retry delay, and finishing traversal clears stale ground routes. Outside targeted leaps they brake before unsupported drops, crawl over verified ledges and descend along nearby real wall geometry; small ordinary steps still use native physics. Vanilla/Forge ladder detection is retained, and nearby ladder columns become approach waypoints for vertical goals, including church shafts. Wall/ladder attachment resumes from saved entity NBT without retaining prey references or loading chunks.

During committed pursuit of players or villagers, Woodcrawlers can leap from supported ground, roofs, trees, scaffolding or an attached wall/ladder toward a dry, supported landing near observed or recently remembered prey. A short complete walking route is preferred. Decisions run at most once per second, checking three landing columns and one nearby alternate takeoff with bounded trajectory sweeps; alternate takeoffs must have a short, open walking route. Prediction uses recently observed velocity, with limited leading rather than tracking unseen movement. The folded body must fit the complete collision-resolved trajectory through loaded terrain, including partial-block landing surfaces. A synchronized half-second compression precedes launch; prey and geometry are checked again before motion is applied. A valid direct leap may interrupt a siege, while launch-position searches preserve committed door/breach work. Ordinary wall climbing, native gravity/collision and fall damage remain in effect. Final approach permits one hook/capture contact per leap, retaining its existing hold, feeding and conversion ownership after landing; unobstructed body-contact wounds without a grab apply modest knockback. Failed takeoff/landing pairs are avoided for eight seconds, failed leaps wait longer and release navigation for another route, and a bounded flight timeout prevents stale airborne control. Cooldowns survive saves; live trajectories and prey references do not resume after reload.

These `entities.gemini` settings support `/rntconfig reload`. Distances are planning limits, not guaranteed reach:

| Setting | Default | Range / meaning |
| --- | --- | --- |
| `woodcrawlerLeapMaxHorizontal` | 12 | 1-24 blocks horizontally |
| `woodcrawlerLeapMaxUp` | 6 | 1-12 blocks; maximum apex above takeoff and upward landing displacement |
| `woodcrawlerLeapMaxDown` | 16 | 1-32 blocks below takeoff for a planned landing |
| `woodcrawlerLeapCooldownSeconds` | 3 | 1-60 active seconds; failures add backoff |
| `woodcrawlerLeapMinDistance` | 3 | 1-12 blocks straight-line distance from takeoff to landing |

Woodcrawlers approach closed wooden doors found along their path or at a nearby entrance to a remembered occupied building, using their crawling clearance. Door interactions retain one cached lower-half position despite brief sight changes and prey movement. Several audible, animated knocks precede progressive cracking; with `mobGriefing=true`, destruction finishes five seconds after knocking starts, subject to block-destruction permission and Forge break-event vetoes. Both door halves are handled through native neighbor updates, and pursuit resumes immediately. Ground navigation owns the brief entry window before wall climbing or stationary probes resume, preventing door frames from redirecting the creature onto the roof. With `mobGriefing=false`, knocking remains active for up to ten seconds before trying another route, with a five-second retry delay for that door. Iron doors are never broken. Opened or removed doors immediately release the interaction; damage overlays belong to each hunter independently. The loaded Gemini registry admits at most two Woodcrawlers per target or prey cluster within twelve horizontal blocks and eight vertical blocks. Excess hunters choose other eligible prey or fan out toward separate search locations for fifteen seconds, instead of repeatedly reacquiring the same group. Existing invasion alarms and population caps remain in force.

When entrances fail or another hunter has claimed the useful door, Woodcrawlers plan a bounded local crawling route through openings or permitted blocks. Routes may descend up to three blocks to tunnel beneath a difficult wall, or ascend up to six blocks using supported steps. Planning examines at most 48 nodes per server tick and 768 per attempt within 16 horizontal blocks of the crawler, using loaded chunks only. Clear cells cost less than excavation, and softer blocks cost less than harder blocks. Selected routes and local entry claims are cached; nearby hunters favor unattended entries, with deterministic door commitment and shared entrances allowed when alternatives fail. Excavation attacks one block at a time with the existing arm animation, impact sounds and progressive cracks, taking 30 + hardness * 30 ticks per block. Hardness must be between 0 and 5; doors, unbreakable blocks, tile entities and hazards are excluded. Removal rechecks mobGriefing, block destruction permission, mining permission and Forge break-event vetoes, including callback changes. Rejected blocks are avoided temporarily; stalled or changed routes back off and replan. Complete walking routes are checked every two seconds during a siege, allowing a newly opened entrance or escaped prey to end the attack. Live prey, siege damage and excavation routes are transient on reload; existing captive, burrow and surface-traversal saves retain their native behavior.

Stalking creatures occasionally imitate validated ambient sounds from actual nearby creatures. Nearby prey behind a single wooden doorway can be investigated without continuous sight. Movement or injury within eight blocks can be heard through at most one obstructing block cell; additional solid walls suppress that cue. Remembered positions expire under `woodcrawlerMemorySeconds` plus a five-second search of the last known location without new evidence, and remembered prey can trigger a proboscis attack within six blocks. Its connected geometry advances slowly through each block according to hardness, rejecting unbreakable blocks, tiles and protection vetoes without removing blocks. Targets can move away or strike an exposed segment to interrupt it. Once contact is established it can wound or enclose a weakened villager; horizontal pulling requires an unobstructed opening. The proboscis always retracts after interruption or a bounded feeding interval. These timings, nocturnal rules, UV vulnerability and reproduction odds are gameplay adaptations, not assertions of confirmed Gemini canon.

Woodcrawlers stand approximately 5.6 blocks tall, with six thin articulated support legs, raised folded raptorial arms, an exposed ribbed spine and paired hanging prey hooks. They automatically fold under low roofs and narrow to 0.6 blocks for doorway crawling. Pursuit uses connected collision surfaces when prey is at another elevation or ordinary walking routes repeatedly fail. Woodcrawlers can approach and climb bare walls or ladders, move around building corners and exposed ledges, crawl inverted beneath ceilings, and exit onto supported platforms. The existing upright wall pose and folded 0.6-by-1.8-block collision envelope are retained; ceiling inversion rotates the existing body and its attack sockets together. Surface attacks retain the same reach and obstruction checks, and the existing collision-checked leap planner can launch from attached surfaces. Routes retain progress across attachment changes, replan for moving prey or changed blocks, and temporarily reject blocked transitions. Loaded-only searches are bounded to 24 horizontal and 32 vertical blocks, 4,096 expanded nodes per attempt and 96 expansions per world tick across hunters. More distant hunts can advance over useful elevated shelves before continuing pursuit. No chunks are requested. Attachment is rechecked against real block collision faces; removed support releases the creature, and saved attachment is revalidated after loading. Stalled creatures can crawl or climb toward a local exit, including without prey. As a last resort, a bounded escape may excavate up to four nearby obstructing blocks with hardness at most 5, respecting mobGriefing, tile safety, mining permission and Forge break-event vetoes. Doors and unbreakable blocks are excluded; no teleporting or noclip is used. After stalking, hooks can reach visible survival players and villagers within five blocks: a 12-tick windup precedes one native attack, followed by a secure live capture on successful contact and visible hook attachment during transport. Grabs start at least 72 ticks apart, including misses. Active pursuit accelerates toward approximately 2.5 times the former chase speed when prey flees; stalking retains its former slow speed, and near-contact approach slows to avoid overshooting. Solid obstructions and invalid or unloaded prey interrupt attacks; hooks and low body-level rays are checked on the server. Secure captures stop ordinary walking, sprinting and jumping, including normal movement packets. Repeated changes of movement direction build bounded escape progress (at most three points every five server ticks, slowly decaying toward zero); holding one key does not repeatedly add progress. Another attacker dealing ten accepted damage points, sustained UV, owner death or an invalid capture releases the victim. Released victims have a ten-second recapture cooldown. No mount is used.

After stalking, Woodcrawlers can also submerge visually to ambush nearby prey or retreat when wounded. Entry, submerged repositioning and emergence each last one second, with a 20-second cooldown and another second of attack recovery after emerging. The body remains collidable and damageable at the surface, with small soil disturbances; damage forces early emergence. Repositioning covers only a few blocks along loaded, dry, unobstructed, level dirt, grass, mycelium, sand, gravel or clay. It does not break terrain or pass through walls. Hunting burrows are unavailable while crawling, climbing, grabbing or processing a villager. Live transport can use the same clear soil corridors, moving continuously rather than snapping to the exit; the victim must fit each movement. Ambush reloads safely surface the same creature and cancel attack windups while retaining cooldowns and any legacy captive data. Daytime dormancy instead retains its saved entry, buried or emerging state. Both abilities use the activity gate for their spawn origin, including manual spawn eggs.

Fake People are separate hostile entities created from captured vanilla villagers, players killed during Woodcrawler feeding, and finite initial settlement slots, with no independent biome spawns or breeding. Their melee wounds can transmit Deep Root Disease as described below; infection does not create Fake People. Woodcrawlers prioritize vulnerable survival players, then villagers, then passive animals, using their existing sight/hearing checks. Scans run every 20–29 ticks. Initial stalking closes gradually using dark detours and brief observation pauses; detection by prey, escape movement, close range or the configured stalking duration starts direct pursuit at the existing increased speed. A stalk can promote to a higher prey tier, while pursuit and door interactions retain the incumbent, with a short retaliation commitment after damage. They stalk and wound villagers, then restrain weakened victims for transport to a registered Gardener nest. Villagers enter the existing visible organic cocoon at delivery; without a usable destination, processing falls back to a nearby local cocoon. This is a stationary entity structure, not a terrain replacement: it requires loaded, dry, supported space and respects entity-spawn vetoes. A failed placement leaves the villager alive and sends the Woodcrawler into recovery. The Woodcrawler resets its target, navigation and timers, recovers for a few seconds, and hunts again independently of the cocoon. Temporary missing or partial paths retain the hunt, with bounded retries, alternative entrance sweeps and flank probes. Native path searches shrink to loaded terrain near chunk boundaries instead of refusing nearby routes or loading new chunks. Losing sight prompts investigation of the last known position. Visible or locally sensed prey no longer expires because a stationary hunt reaches an absolute timer. Prey without new sight or nearby cues is forgotten after the configured memory interval and a five-second search; memory continues to expire during wall traversal. Three seconds without walking progress triggers a different approach, and failed entrance faces receive a local retry cooldown. An active door attempt receives enough initial memory to finish its five-second sequence.

New cocoons retain the live original villager and its complete NBT snapshot, including UUID, trades and mod data. The original is removed only after the replacement is admitted successfully; canceled or interrupted processing releases that same villager. Legacy snapshot-only cocoons retain lossless restoration. Loaded source ownership is reacquired locally after saving, with no saved entity references or chunk loading. `woodcrawlerConversionSeconds=30` (1–3600) controls loaded active processing seconds, saved per capture. Processing pauses while the natural invasion gate is closed or in Peaceful; chunk unloads do not advance it. After the delay, one saved roll uses `fakePersonConversionChance=0.80` (0–1): 80% Fake Person and the remaining 20% Woodcrawler by default. The previous 0.35 and 0.90 defaults migrate once to 0.80; other custom probabilities are retained. The internal `woodcrawlerConversionDefaultsVersion` records that migration; saved cocoon decisions are unchanged. Setting it to `1` produces only Fake People and `0` only Woodcrawlers. The decision survives saving and all retries. Species and combined population limits pause the attempt indefinitely without consuming failure time; otherwise safe-space or spawn-veto failures retry every five seconds for up to 60 active seconds. Unsupported villager subclasses and permanently obstructed or vetoed conversions restore the wounded original villager. Both outputs retain the original UUID; converted Woodcrawlers use normal AI, remain persistent and respect the Woodcrawler and combined admission caps even when the parent was manual. Conversion is independent of forest spawn weight. Breaking a cocoon also aborts and releases its victim. If release is obstructed or vetoed, a visibly collapsed cocoon retains the snapshot and retries until release is safe. Successful conversion/release consumes the snapshot and removes the cocoon. Outputs stay in the cocoon's chunk, with UUID checks preventing a second output if that identity is already loaded. Older carrier-held captives migrate into cocoons, preserving elapsed time and their saved roll.

Integrations can supply a new, unspawned `EntityLiving` through `WoodcrawlerConversionEvent` before the default handler runs. New processing events expose `cocoon` and `world`; `carrier` is null because processing no longer depends on the Woodcrawler being alive or loaded. Use `event.shouldConvertToFakePerson()` for the saved default decision. The old carrier constructor remains available. The cocoon validates and spawns the supplied replacement, consuming the snapshot only on successful admission.

`fakePersonMaxLoaded=16` (0–128) limits newly admitted Fake People in the loaded Overworld, including conversions and initial camp residents. Manual spawn eggs bypass this cap. Zero disables new natural admissions; saved entities are always retained. This is a loaded population limit, not a lifetime world quota. Captured modded villager subclasses retain the existing lossless release path because their appearance data may differ. Converted vanilla villagers preserve UUID, profession skin (including Forge profession skins), child size and custom name; they do not trade or count as villagers. Existing Gemini creatures exclude them from prey selection, and normal monster classification applies to other mob interactions.

Disguised Fake People wander with native villager-style walking and door use, watch and follow survival players from about eight blocks away, and reveal when damaged, interacted with, or approached within 2.5 visible blocks. Revealed creatures pursue with short speed bursts and retaliate against non-Gemini attackers. Losing a target returns them to wandering while remaining exposed. A first non-fire lethal hit has a 25% chance to cause a three-second apparent-death collapse, followed by recovery to 45% health. Recovery can happen only once; fire kills and deaths while burning prevent it, and the collapsed body can be finished off. Apparent death awards no loot or kill callbacks. Profession, disguise, hostility and recovery state synchronize through native entity data; recovery progress and single-use status also survive saving. Paths, observed targets, staring and attack timers are transient. Disabling Gemini activity, closing the phase gate, or Peaceful difficulty makes naturally created Fake People and Woodcrawlers dormant while preserving their saved state. Admitted manual egg creatures bypass later phases and the master switch. Peaceful still pauses them.


Successful hook and proboscis contacts can restrain eligible players, weakened villagers and animals. Villagers retain the existing half-health capture threshold. Each victim has one server-owned capture lease. Woodcrawlers select the nearest loaded, reachable registered Gardener chamber with a free delivery slot, reserving that slot while transporting. Converted and newly built nests use the open pit and access corridor; deliveries pause while an older access conversion is incomplete. Full victim collision clearance limits climbing, crawling, steps and burrowing, so a route that fits only the Woodcrawler cannot drag prey through solids. Blocked or unloaded destinations are retried without forcing chunks. Delivery uses the existing villager cocoon and Fake Person conversion pipeline; other delivered non-player prey can enter existing Deep Root infection. Players remain live players throughout transport. On arrival, or after two seconds without a reachable nest, the captor feeds with repeated visible proboscis thrusts: one normal four-HP damage attempt every two seconds at full extension. Alternating movement inputs still build escape progress. Accepted damage from rescuers or other sources interrupts feeding for two seconds; the captive can still damage the Woodcrawler but cannot reset its bite cycle or retract its feeding proboscis with ordinary attacks. Ten rescuer damage points, sustained UV and existing invalidation rules release the hold. A protected or repeatedly healed player is released after at most thirty seconds of feeding. Without a suitable destination, villagers retain local cocoon processing. Missing restored victims are abandoned safely; live UUID links and delivery coordinates survive saving without duplicating entities. Feeding resumes from a new attack cycle after restoration, avoiding repeated damage from a saved thrust. Only an uncanceled death caused by the captor during its own feeding hit can produce one player-derived Fake Person. Normal death, inventory drops and respawn remain independent. The replacement uses loaded, supported nearby space and existing admission limits and Forge spawn vetoes; unavailable space or rejected admission produces no replacement. Its own entity UUID remains distinct from the victim. The copied UUID, username and available signed texture property synchronize through entity metadata and survive NBT saves. The copied name renders above the mob; skins resolve once per cached appearance through the native client skin manager, with Steve as the fallback. Native Forge 1.7.10 renders classic player geometry and does not support slim arms; model metadata is retained in the texture property. Player mimics retain ordinary Fake Person stalking, wandering, combat, sounds and invasion membership. Villager conversion rules are unchanged.

Idle Fake People of either disguise sometimes walk to an exposed rise and stop for one scream. They look toward visible, eligible players nearby when possible, or out over the terrain. Stalking and retaliation take priority. Hilltop searches sample the current column and up to twelve nearby columns, favoring open views and downhill terrain. Only complete walking routes through loaded chunks are accepted. Failed destinations are skipped for five minutes, and unsuitable terrain leaves the Fake Person to its normal AI. The player disguise uses bundled human screams, and the villager disguise uses pitched-down vanilla villager hurt and death sounds.

These settings are under `entities.gemini.fakePeople` and support `/rntconfig reload`.

| Setting | Default | Range or effect |
| --- | --- | --- |
| `hilltopScreaming` | `true` | Enables hilltop screams for both disguises. |
| `hilltopSearchRadius` | `48` | 4–48 blocks from the mob to a candidate. Actual reach depends on sampled terrain and native pathfinding. |
| `screamMinIntervalSeconds` | `90` | Minimum randomized cooldown before another opportunity, in seconds. Range 10–86,400. |
| `screamMaxIntervalSeconds` | `180` | Maximum randomized cooldown, in seconds. Range 10–86,400, with the effective value at least the minimum. Failed opportunities can lengthen the silence. |
| `screamAudibleDistance` | `96` | Nominal positional sound range in blocks. Range 16–192, with native client attenuation and volume controls. |
| `nighttimeScreamProbability` | `0.75` | Chance to try for a hilltop at each opportunity between world times 13,000 and 22,999 in dimensions with a sky. Range 0–1. Other times use one quarter of this chance. |

Woodcrawlers mimic ambient sounds from actual nearby creatures within twelve blocks, including villagers, livestock, wolves and compatible registered mod sounds. Moving nearby players can supply occasional footstep sounds. Hidden stalking permits more frequent calls; direct pursuit, capture and attacks suppress them. Hunting does not depend on a particular sound source being present.

Three accepted close melee hits or two critical hits from the same player within fifty ticks trigger a defensive proboscis counterattack when physical reach and line of sight permit. A six-tick aiming windup precedes the visible thrust. Actual unobstructed collision-box contact deals fourteen damage and attempts capture once; missing or moving behind a wall avoids contact. The attacker’s ordinary melee hits do not reset the defense, while ten accepted damage from other sources or UV can interrupt it. The defense has a five-second cooldown. Cornered Woodcrawlers can still defend themselves under ordinary visible light.

The craftable **Flashlight** uses the existing handheld blowtorch appearance. Craft iron ingots around glass (top center) and redstone (center), with another iron ingot at bottom center. Right-click toggles power; sneak-right-click switches visible/UV mode. The held item saves both settings in NBT and synchronizes them through normal inventory updates. A pale beam discourages approach; a violet beam applies the stronger UV vulnerability after sustained direct exposure. Both follow the player's view, require loaded unobstructed line of sight, and affect only a narrow directed cone. `entities.gemini.flashlightRange=20` (4–48 blocks) controls both modes and supports `/rntconfig reload`; held items synchronize the updated rendering range. The visible beam and surface spot do not place light blocks or alter world light levels.

#### Deep Root Disease

Deep Root Disease is a separate infection in the existing disease framework. `entities.gemini.deepRoot.enabled=true` controls establishment, symptoms and progression, in addition to the shared Gemini enable setting and Overworld phase-2 gate. Infected entities retain their records while activity is disabled or outside the Overworld, with movement restored and visible growths hidden. Only loaded, living, susceptible hosts advance; unloading, disconnecting, restart downtime and paused activity never cause catch-up.

| Setting in `entities.gemini.deepRoot` | Default | Behavior |
| --- | --- | --- |
| `exposureSeconds` | 300 | Early infection: subtle reddish lesions and occasional minor involuntary movement. |
| `rootsSeconds` | 600 | Developing infection: small persistent fleshy growths, altered posture, 10% movement slowing and player nausea. |
| `contractionSeconds` | 600 | Contraction reduces movement speed by 20% and adds short muscle spasms. |
| `bulbsSeconds` | 600 | Advanced infection: disfiguring red head/torso tissue and an exposed tracking eye; movement speed is reduced by 30%. |
| `sproutsSeconds` | 600 | Advanced growth: larger asymmetrical tissue and moving tendrils; movement speed is reduced by 55%. |
| `playerTransmissionChance` | 0.25 | Establishment probability per confirmed carrier melee wound against a susceptible player. |
| `mobTransmissionChance` | 0.4 | Establishment probability per confirmed carrier melee wound against a susceptible villager or animal. |

Durations accept 1–604800 seconds at 20 TPS; chances accept 0–1. Each infection snapshots all five durations and saves its stage and elapsed loaded ticks under the existing `RNTM_DISEASES` extended entity properties. The existing stage names, command arguments and timing settings remain save-compatible: Exposure presents early infection, Roots/Contraction developing infection, Bulbs/Sprouts advanced infection, and Terminal the final transformation. Changing durations affects new infections. Terminal follows Sprouts with 60% movement slowing. Loaded, eligible non-player hosts attempt Nature's Mockery conversion every five seconds; obstructed or population-limited conversions retain the living host and retry. Players retain their original entity and take two points of armor-bypassing, cancelable disease damage every 100 active terminal ticks. Only an uncanceled death caused by this damage attempts to spawn a Mockery at the death location, using the same loaded-space and population checks; other death causes do not reproduce. Native death owns inventory, drops and respawn. A six-tick spasm every 200 active stage ticks briefly interrupts horizontal momentum: early stages use 25% slowing, and Contraction onward uses 95%. Players retain movement between spasms, inventory and combat control. Death clears player infection; non-death player cloning preserves the exact record. Milk and potion clearing do not remove the infection. Operators can use `/ntmdisease clear <player|entityId> deep_root` to remove it independently of rabies; curing before terminal conversion or a fatal disease wound stops that outcome, including during assimilation.

Survival players, vanilla villagers, cows, mooshrooms, pigs, sheep, living horses/donkeys/mules, wolves, ocelots and chickens are susceptible, including children. Creative/invulnerable players, undead equines, Gemini creatures and unknown modded animal/villager subclasses are excluded. Hosts can carry rabies and Deep Root independently. Deep Root patients do not transmit disease to one another; Woodcrawlers, Fake People and Nature's Mockeries opt into carrier transmission. Woodcrawler capture is not a wound and adds no infection roll; legacy snapshot-only captives keep disease data without progression while stored; live cocoon victims retain ordinary disease progression but defer terminal Mockery replacement until released. Protection-canceled hits, projectiles, fully absorbed attacks, mere proximity and targets already infected do not establish or reset infection.

For integrations, implement `IDeepRootCarrier` on a Gemini creature to opt its native `mob` melee into confirmed-wound transmission. `GeminiInfections.transmitWound(carrier, victim)` is the shared server-thread entry point for confirmed wounding contact; the existing disease event handler calls it after verifying native combat history. Do not call it a second time from an entity's melee callback. Future validated environmental interactions can use deterministic `GeminiInfections.expose(victim, source, sourceHost)`. Both paths retain host rules, duplicate rejection and the shared Overworld invasion gate for disease establishment. `GeminiInfections.isConversionEligible(victim)` exposes terminal eligibility only for active, loaded non-player hosts. The loaded-host callback uses `MockerySpawning.convert` for terminal conversion; eligibility queries and disease inspection never spawn entities. A valid, admitted replacement must spawn before the original host is removed. Equine inventories, saddles, armor and held equipment drop at conversion rather than disappearing. Mounted hosts wait until dismounted.

Clients receive only presentation stage and spasm state through a tracking packet, including initial tracking and the infected player's login, respawn and dimension lifecycle. Native attribute and potion packets carry movement penalties and nausea. Growths use Forge living-render events, existing flesh texture and the actual native animated torso/head, including native child scaling. Render-only posture changes leave authoritative aim and hitboxes intact. The advanced eye tracks nearby players independently of head aim, with bounded angles, gradual client interpolation and idle focus breaks. Rendering is distance-limited to 48 blocks and supports the known biped, villager and animal models; unknown replacement models omit growth attachments rather than guess their anatomy. Infection processing uses existing loaded-living callbacks and does not scan the world's entity list or load chunks. The existing Nature's Mockery model, texture and animation remain unchanged.

### Nature's Mockery

Nature's Mockery is a stationary hostile organic growth from Gemini Home Entertainment, created by terminal Deep Root Disease in supported villagers and animals, or by manual spawn eggs or native spawn initialization, independently of later phases. It has no independent natural or invasion spawn producer. For naturally created Mockeries, capture, infection, assimilation, growth, budding and speech replay pause while Gemini/Deep Root activity is disabled, outside the unlocked Overworld, or in Peaceful. Admitted manual egg Mockeries retain capture, combat, and imitation. Their infection and environmental spread follow the natural gates. Existing Mockeries release their captives and remain dormant when inactive. Organic block placement and sterile budding additionally require phase 3, retaining the configured interval, radius and lifetime budgets.

A Mockery claims one visible susceptible living target within five blocks, extends its tendrils for one second, then restrains the original entity at its contact position. Capture establishes Deep Root Disease through the shared exposure API. Infected non-player captives, including villagers, visibly progress through the existing stages over ten restrained seconds and then attempt the shared terminal conversion. Successful conversion creates one ordinary, independent Mockery, supplies 20 nutrition and leaves the parent alive. Each parent has at most four successful direct assimilations and a 30-second cooldown after success. Reproduction respects `doMobSpawning`, the loaded Mockery cap and the shared Gemini population cap; spawn cancellation or insufficient space leaves the host alive. Natural disease progression remains independent and can eventually transform a released infected host.

Players retain their inventories, combat and entity identity and keep the existing four-second hold before release, without assimilation damage or direct replacement. Curing an actively assimilating host interrupts the capture without re-infecting it. Destroying the captor, genuine displacement beyond the existing one-block anchor tolerance, obstruction, mounts, death, dimension changes and lost loaded targets also break capture. Restrained mobs have their navigation cleared and position corrected within the existing collision-safe tolerance. Released targets have a 20-second immunity window. UUID ownership, contact anchor, elapsed capture, assimilation state/count, cooldown, growth, nutrition, placement budget, colony origin, bud count and sterile status persist in NBT; runtime target IDs synchronize tendrils to the actual living target and are resolved anew after loading. Conversion locks the host before external spawn callbacks and rechecks infection and ownership afterward, preventing duplicate replacements or conversion after a cure.

| Setting in `entities.gemini.mockery` | Default | Limits and behavior |
| --- | --- | --- |
| `growthSeconds` | 30 | 1–3600 active seconds per growth point, requiring stored nutrition. An assimilated non-player supplies 20 points; maximum size progression is 100. |
| `spreadSeconds` | 15 | 1–3600 active seconds between single-candidate placement and occasional budding attempts. No backlog or catch-up. |
| `radius` | 6 | 2–16 blocks, three-dimensional distance from the saved colony origin, shared by parent and offshoots. |
| `spreadLimit` | 64 | 0–4096 lifetime successful block placements per Mockery. Harvesting does not refund the budget; zero disables placement. |
| `maxActive` | 16 | 0–128 loaded Mockeries for conversions and offshoots; manual eggs bypass the cap. Unloaded entities are inactive; saved entities are retained on load. Zero prevents new admissions. |
| `offshootLimit` | 2 | 0–2 buds per original, after growth 40 and 80. Buds cannot bud again and retain the original colony radius; direct assimilation is separate. `doMobSpawning=false` prevents budding and direct assimilation. |

Small organic offshoot blocks have no independent spreading or spawning logic. They infect susceptible entities on actual contact from phase 2; new colony placements require phase 3. Placement requires `mobGriefing`, literal empty air above vanilla dirt, grass, sand, stone or Gardener nest tissue, no tile entity in either position, native destruction permission, spawn-protection permission and uncanceled Forge protection events. Ground is never replaced. Bedrock, machines, containers, crops, other plants and all occupied blocks remain untouched. One candidate per interval bounds both successful changes and failed inspections; no terrain is force-loaded. Protection integrations can veto using the existing fake-player break/place events.

The native articulated model reuses the existing flesh texture with a reddish tint, irregular forked branches, breathing, feeler motion, growth swelling and a capture curl. Three textured tendrils extend to the synchronized target's interpolated body position and coil around it while held. Sounds reuse distorted vanilla cues. Forge server chat supplies optional imitation: a Mockery remembers at most 48 characters of one uncanceled message heard within 12 blocks for one loaded minute, then occasionally repeats it locally with an explicit Mockery label. Microphone/voice-chat audio capture and synthesis are not supported.

Automatic camp/nest placement first checks chunk presence throughout the configured search radius (capped at 512 blocks), retaining at most 24 distinct loaded centers per anchor. No terrain is read during this scan. If no footprint fits at the preferred minimum distance, closer loaded terrain is eligible. If no loaded minimum footprint exists anywhere in range, a saved nearby camp footprint loads at most one missing chunk per active second on the server thread; moving beyond the configured search range abandons that loading origin. Nests instead save staged construction jobs with at most one missing chunk request per tick. There are no persistent tickets or repeated expanding searches. The fallback can load existing generated chunks or generate missing ones; placement never depends on new-chunk generation events. Spacing, limits, world boundaries and final complete-volume preflight still apply. It may place closer than the configured minimum; successful intervals and 60-second failed-search retries are unchanged. `/gemini status` shows exact gates, callback activity, actual last-search counters, fallback requests, failures and last success coordinates/dimension.

### Gardener and underground nests

`entities.gemini.gardener.enabled=true` adds a 360-HP territorial Underground Gardener and excavated underground nests in phases 3 and 4 in the Overworld. It shares the canonical Gemini phase and enable setting; Peaceful also pauses it. Natural bosses remain dormant when disabled, without attacks, captures, summons or terrain work. Manually initialized Gardeners bypass the phase, enable and population gates and activate above ground at their placed anchor; new natural/default-debug nests use floor Y=8-11 (air origin Y=9-12), independent of player or surface elevation. Explicit new coordinate placements retain their depth override; forced legacy upgrades cap the relocated floor at Y=11.

| Setting | Default | Effect |
| --- | --- | --- |
| `residentsPerNest` | 3 | Living target per completed nest (2-3). Unloaded survivors retain their UUID and slot; periodic replacements receive new UUIDs. |
| `replenishSeconds` | 300 | Active seconds between single-resident replacements after death (10-86400), and minimum delay after a resident dies. Initial slots populate on completion and retry once per active second. |
| `maxLoaded` | 16 | Loaded plus unloaded living Underground Gardener admission cap (0-16), also subject to the global loaded Gemini cap. Previous defaults of 2 or 3 migrate once to 16; other custom values stay unchanged. Saved survivors remain if limits are lowered. Ocean/other creature caps are unchanged. |
| `nestChance` | 8 | Legacy initial pacing input when the nest interval is absent: 8 maps to 120 seconds, scaled proportionally and clamped to 60�86400. No longer a per-attempt random rejection. |
| `worldgen.dungeons.underground.gardenernest.intervalSeconds` | 120 | Active seconds between successful automatic nests (60�86400). Failed location searches retry after 60 seconds. |
| `nestLimit` | 32 | Completed/active natural nest reservations, up to 64. Completed and defeated nests count; stalled unfinished jobs retain their footprints but release capacity while failed. Expanded footprints cannot overlap. Zero prevents new reservations; saved work can finish. |
| `nestMinDistance` / `nestMaxDistance` | 64 / 160 | Preferred minimum and maximum nest-center distance from the living player/home anchor (48-512 each; maximum raised to minimum). Closer loaded centers may be used if the configured annulus cannot fit. |
| `huntingRadius` | 160 | Nighttime surface roaming radius around the nest center (64-512). Pursuit can extend 48 blocks farther. Uses loaded terrain only; independent of nest discovery distances. |
| `nestsPerArea` | 3 | Completed/active nest density per shared survival area (0–8), in angular sectors, also subject to `nestLimit` and saved Gardener population caps. |
| `supportLimit` | 4 | Lifetime successful Nature's Mockery summons per Gardener. Summons are sterile, share its colony origin and respect existing Mockery/disease population gates. |
| `blocksPerSlam` | 12 | Successful natural/tissue block removals per major attack; up to four coordinates examined per tick in a bounded impact area. Zero disables attack block damage. |
| `cocoonSeconds` | 120 | Loaded active seconds for either Gardener cocoon form, saved per cocoon (1-3600). Both produce Woodcrawlers, never Fake People. |
| `cocoonMaxLoaded` | 16 | New loaded Gardener cocoon limit (0-64), also checking current creature-plus-cocoon totals against `maxLoadedCreatures`. Zero disables new cocoons; saved cocoons remain. |

Nest discovery and construction require `mobGriefing` and are independent of `doMobSpawning`. Discovery examines up to 24 loaded origins, including closer origins when the preferred distance is unavailable; it does not require an entire loaded cavern footprint or newly generated terrain. A saved server-thread job requests at most one missing construction/neighbor chunk per tick, examines at most 1,024 cells and edits at most 128 blocks. Preflight checks actual bedrock, world bounds, natural cover across the chamber footprint, and a dry access route to the surrounding terrain. Separate passes seal the organic floor/walls/roof, excavate obstructing terrain, add growth and verify completion before registration. Construction cursors and the surveyed entrance geometry survive reloads. Construction uses no chunk tickets or offline catch-up. New chambers are approximately 105x99 blocks across, with 20-24 blocks of interior height, a large central hall, three connected living areas, broad passages and a rounded opening cut through the natural rim. The dismount uses existing ground at the local elevation. Completed pits and resident UUIDs are retained. Legacy nests awaiting access receive the recessed entrance, and journals that have already edited terrain with the old layout finish that layout. The chamber retains its invasive terrain and tile replacement rules. The surface opening is rejected if it intersects a liquid or lacks a walkable approach. Actual bedrock is never replaced. Occupied solid placements and block callback failures pause the saved job with diagnostics. Ordinary attacks and travel keep their existing protection rules.
Dimension-specific `data/GeminiGardenerNests.dat` records retain completed structures, resident identities, established survival areas, unfinished construction/access jobs, living population identities, replenishment timers, automatic countdowns and failure summaries. Established beds/construction homes remain fixed. A living Creative/Survival/Adventure player provides an immediate anchor when no nearby established home exists, so historical construction tracking and sleep restrictions cannot prevent discovery. Phase changes shorten pending countdowns to at most 20 seconds without removing structures. Live reload applies radii/caps immediately and clamps the next eligible countdown to the new interval or 60 seconds, whichever is shorter. Disabled/locked/Peaceful worlds, disabled griefing and absence of eligible players pause scheduling.

The Underground Gardener has an approximately 26-block-wide, nine-block-high sprawling silhouette, a dark organic central body, branching angular limbs and a circular glowing eye. Each new-layout resident has a separate home in the same habitat (initial homes are over 40 blocks apart). During daylight it patrols connected nest areas using shared cavern bounds, full model clearance, neighbor separation, bounded steering/support probes and native one-block stepping. Legacy/manual residents keep their existing 22-block territory. Limbs fold around terrain during shared-resident burrowing and extend again in clear space. Registered Underground Gardeners begin a gradual surface commute at time 13000 through the constructed open pit. They walk the chamber connection, reach for the pit wall, climb with alternating limb movements, and cross the rim onto supported ground using native body collision. During daytime (23000-12999), an active prey pursuit or capture finishes before routine retreat begins. After a successful emergence, surface hunting stays active until retreat or capture. Loaded surface routes use the physical 5.8-by-8-block body and actual collision shapes. Gardeners step up one block with native movement, climb walls up to three blocks where they can maintain contact, and descend up to four blocks into dry, clear landings. With continuous wall contact and a safe landing, Gardeners can descend up to nine blocks and climb ledges of the same height on a nest commute. The planner routes around larger drops and obstacles. After emergence, each resident selects an independent destination 16–40 blocks from the exit. Later roaming legs cover 24–64 blocks within `huntingRadius`, occasionally heading toward the saved survival area. Residents can use shorter staging legs after repeated failures and may pause for up to two seconds between completed routes. Destinations avoid occupied and reserved positions. The follower measures horizontal displacement, temporarily excludes failed approaches, and replans with bounded backoff. Opt-in Gemini diagnostics include ground elevations, landing and path results, displacement, and recovery decisions. Visible prey within 48 blocks interrupts roaming on the next prey scan. After losing sight of prey, a resident can investigate the last observed location and nearby terrain for up to eight seconds. Pursuit can extend 48 blocks beyond the roaming radius and abandons blocked approaches with a temporary target cooldown. After a chase beyond the roaming radius, it selects inward destinations until back inside its hunting grounds. On return, a resident approaches the saved pit from a supported exterior position, aligns with the opening, climbs down and follows the passage to its assigned home. Residents stage at separate positions and take turns in the shared passage. Captives remain attached and feeding resumes in the chamber. Searches use loaded terrain, back off after failures and try different approaches. Reloads retain the associated nest and reconstruct the active commute. An unusable entrance can trigger the existing local feeding or nighttime hunting fallback. Completed older nests wait for their access conversion before using this route. Unregistered legacy creatures retain their existing bounded, protected burrowing fallback; manual Gardeners keep their placed-anchor behavior and Ocean Gardeners do not use this cycle. Underground detection retains its 24-block range; surface hunting also searches for villagers and other existing eligible prey. It reaches up to 17 blocks with its tentacles, and can also grab small mobs and supported entity vehicles. Visible prey standing on nearby nest tissue or organic growth receives brief renewable Slowness II. Machinery represented by tile entities is not captured or relocated. The six animated tentacles alternate support and swing phases as the body moves, with local terrain sampling for footholds. They use shared server/client segment geometry, capsule contact checks, and separately damageable tracked regions. Each tentacle has 32 durability; disabling a grabbing limb releases only its captive and retracts that limb for 15 active seconds without damaging the main body. Melee rays and projectile paths receive additional limb contact checks.

Each Gardener can hold up to three different prey at once, with one dedicated arm, capture state, feeding clock and release path per victim. Underground and Ocean residents continue their periodic bounded target search while a slot is available; another Gardener cannot claim already held prey. Feeding positions are spread around the lower body and follow the parent's position and rotation. Underground transport prefers bounded, collision-tested three-dimensional routes, including vertical lifts, and gradually traverses blocking terrain when no clear route exists; interrupted traversal restores a clear saved position. Ocean Gardeners retain collision-resolved lifting toward the body 26 blocks above the feet. Captive living entities retain base status/damage ticks while native walking AI and gravity are suspended, with navigation restored on release. Underground Gardeners bite for 4 damage every second; Ocean Gardeners bite for 8 damage every second on arrival. Each sequence continues independently until death or interruption. Successful approach movement, bites and wrapping renew the slot's progress budget; ocean captures retain their one-minute maximum. Sneaking for one second, disabling the holding limb, invalid victims, dimension changes, death, deactivation or unloading releases affected prey and grants a 20-second escape window. Ocean tentacle obstruction also releases its captive; underground transport retains ownership through terrain obstruction. Successful feeding releases without escape immunity. Each released arm retracts for 24 ticks before its slot is reused. Reload ends all in-flight captures; victims retain no mount or persistent immobilization/collision flag, and saved clear-position hints recover orphaned prey reloaded inside terrain.

Surface captures take priority over further hunting: the existing slot holds and draws in the victim, carries it through the nest entrance to the assigned underground home, then starts the existing feeding sequence. Daybreak does not interrupt transport or feeding. A return with no body progress for one active minute retains the grip and falls back to local feeding, so a destroyed or inaccessible nest cannot stall consumption indefinitely. Failed surface approaches to a ruined entrance can resume hunting at night and retry the associated nest on the next retreat. Underground captures first try to enclose each captured small non-player living creature (up to 1.1 blocks wide and 2.5 blocks tall) in its own hanging cocoon. One search per capture checks at most 81 nearby columns within four horizontal blocks in loaded chunks, using the upper body and 17-block tentacle reach. A solid natural-material ceiling, three blocks of empty hanging space and a clear swept transport volume are required. Capture closes that arm's terminal hooks, lift carries the visible victim, attachment holds it below the ceiling, and five seconds of wrapping grow flesh and then a stone exterior on the admitted cocoon. Hanging preparation never bites. Invalid or stalled attachments fall back to feeding; unsuitable creatures, vehicles and players retain feeding and escape behavior. After a confirmed lethal feeding bite, saved biomass retries a safe surface location near the Gardener until placement succeeds or admission is rejected. The queue remains bounded at 16 entries, and queue/population rejection does not stop consumption. All three slots share the existing cocoon population and pending-biomass limits; rejected population admission does not queue repeated placement work. Surface cocoons grow a fleshy mound and spreading roots over five seconds. Canceled deaths and interrupted captures supply no cocoon. Ocean Gardeners never produce either form.

The hanging shell resembles fractured stone with exposed red seams; the surface form is a low mound of flesh, soil and roots. Tissue moves subtly on the client, with more exposed material as maturation advances. Neither form modifies blocks, displays labels or shows progress bars. Placement rejects occupied space, tiles, saved generated structures and native mining-protection denial. Natural parents also respect recorded player construction columns; manual parents can form terrain-free cocoons under safe player-built stone ceilings even with natural mob spawning disabled. Cocoon population limits apply to both origins. Enclosure also honors Forge living-attack cancellation; integrations may veto EntityGardenerCocoon.PlacementEvent or native entity admission. Historical unrecorded construction made entirely from natural materials cannot always be distinguished from caves.

Sealing consumes the live victim only after successful cocoon admission and wrapping. Interrupted preparation cancels the unfinished shell and leaves the original victim alive. Reload ends hanging preparation without saving its unfinished shell. Sealed cocoons store biomass rather than another restorable creature: destruction or loss of support destroys their contents. Both forms save their loaded-tick conversion clocks and completion state; surface growth also survives saves. The unchanged cocoonSeconds timer starts after growth finishes. Maturation pauses while inactive. Manual-parent cocoons retain the parent's activity exemption. Hatchlings use the normal Overworld conversion gates and population caps. Hatching is independent of `doMobSpawning` and requires a clear supported exit in the same loaded chunk and an unobstructed route out; blocked, population-limited or vetoed releases retry every five active seconds. The Woodcrawler derives a stable, distinct persistent identity from the cocoon to deduplicate admission, and the empty shell collapses. Existing Woodcrawler-to-Fake-Person cocoons and disease progression remain independent.

Woodcrawlers hatched beneath geological cover enter a separate concealed emergence state; surface cocoons keep ordinary hatchling behavior. The same persistent entity searches loaded land exits within 16 horizontal blocks and up to 128 blocks upward, preferring nearby supported exits with standing clearance. Incremental navigation favors existing passages and excavates only ordinary natural terrain through native collision-resolved movement, respecting mobGriefing, recorded construction, saved structures, tile safety, mining permission and Forge break vetoes. Liquids, fire, cactus, occupied exits and unsupported exits are rejected. Searches and excavation are bounded; unsuccessful attempts wait progressively longer, up to about a minute. No chunks are requested and no entity is replaced or teleported. Origin, emergence stage and destination survive saving; live routes are recalculated on reload. The existing burrow rise animation reveals the creature at the exit, followed by at least ten active seconds (or the configured stalking duration plus two seconds, if longer) to acquire and stalk prey before normal daylight and bright-light retreat resume. Fire and UV avoidance remain active after emergence.

Slams have a visible windup and damage entities touching the tentacle. Terrain impacts only remove natural blocks or nest tissue within the nest bounds, respecting `mobGriefing`, tile safety, mining permissions and Forge break protection. Attacks recover faster and slams become stronger/more frequent below 40% health; support attempts accelerate below 50%. Nest tissue, captures and confirmed wounds expose susceptible hosts through the existing Deep Root API; disabling Deep Root prevents infection and Mockery summons while leaving the boss encounter available. Nest offshoots use the existing Nature's Mockery growth block and colony system.

Nest coordinates, construction cursors, reservations and boss identity are saved in `data/GeminiGardenerNests.dat`. Boss health, anchor, independent limb durability/recovery, summon counts and cooldowns survive saving. Existing zero-speed Gardeners migrate to crawling. Legacy nest records retain their location, terrain, UUID and one-shot state; unfinished legacy records also require an explicit forced upgrade. Select the saved air origin with `/gemini nest spawn x y z force` to upgrade to layout 3. Explicit upgrades move the new floor into Y=8-11 (elevated floors become Y=11); living identities and combat/capture state are retained, with updated homes and no replacement spawn. Legacy historical deaths cannot be inferred from an unloaded identity, so already-spawned old slots remain reserved. New records persist individual pending/spawned/defeated slots and precise rejection reasons. Population limits and temporary local occupancy never consume reservations or exhaust retries. In-flight attacks, pending impacts and captures end on reload; completed nests do not respawn defeated bosses.

### Ocean Gardener (Ocean Resident)

`entities.gemini.oceanGardener` adds a separate 520-HP resident from active Phase 3. `enabled=true`, `maxLoaded=1` (0–16) and `encounterChance=32` (0–10000, zero disables it) control natural admission. Once per active minute, a one-in-N roll and the current phase encounter percentage allow up to four loaded ocean probes near a player. No terrain is generated or modified. Admission requires an ocean biome with at least 33 blocks of unobstructed water across the resident's hanging footprint. At most 128 successful territories are reserved per world, 512 blocks apart, in `data/GeminiOceanGardeners.dat`; defeated residents never cause repeated spawning at that site. The combined Gemini cap still applies, with separate underground/ocean species caps.

The resident has an approximately 32-block-tall silhouette: a narrow raised upper body, a circular full-bright yellow-white eye with a soft halo, and six long, branching support legs with fine forks. Each leg is rooted inside the lower body and remains attached during sway, walking, attacks and limb disablement. The entity origin is at its feet, with a narrow 3.6×32-block collision box; the wider legs retain their existing damageable segment regions. Both Gardener variants render up to 192 blocks away while tracked, bypass center-only frustum rejection and use the same procedural centerlines for visible primary limbs and combat. Decorative forks have no extra entities or attack regions.

It walks on supported ground and swims at 0.055 blocks per tick using bounded territorial steering, solid-terrain checks and native one-block stepping on land. Swimming retains slow seabed-relative altitude correction. It approaches visible prey, wanders without a target, abandons prey outside a 40-block horizontal territory, and returns toward its saved anchor after losing prey. Targets include survival players, suitable small living entities, vanilla boats, rubber boats and collidable occupied entity vehicles; targets and activity do not require water. Tentacles reach up to 31 blocks from the upper body, pull captives toward that body and damage vehicles through their native damage callbacks. Eye-to-prey and complete active-limb obstruction checks prevent grabs through solid terrain. The resident shares progress-aware lift/feeding, the one-minute total capture bound, genuine-interruption escape immunity, limb disablement and NBT persistence with the Underground Gardener, but has no cave slams, terrain damage or Mockery summons.

The Ocean Gardener has its own spawn egg. Admitted manual eggs bypass phase, enablement, and population caps and can activate on land or in water when the surrounding chunks are loaded. Place the egg where the full-height body and wide legs have clearance. Natural admission still requires deep-ocean water clearance and places the feet above the seabed. Saved residents migrate from the old upper-body origin without resetting health, limb durability or territory; old ground-level residents are kept above the terrain, and saved natural residents can reload after moving onto land. Saved natural residents pause when their phase/configuration gate closes, in Peaceful, or when the required surrounding chunks are unavailable.

### Farm diseases

RTM uses fictional Minecraft exposures for farm illnesses. Eligible Overworld hosts can become ill while standing on one of these blocks.

| Illness ID | Hosts | Exposure block | Symptoms | Treatment |
| --- | --- | --- | --- | --- |
| `screwworm` | Cattle, sheep, pigs, and living horses, donkeys, and mules | Soul sand | Slowness and critical-hit particles | Parasite Salve |
| `botfly` | Cattle, sheep, and living horses, donkeys, and mules | Hay bale | Brief slowness and large smoke particles | Parasite Salve |
| `bubonic_plague` | Survival players and villagers | Lit redstone lamp | Weakness, spell particles, and severe-stage slowness | Field Tonic |
| `anthrax` | Cattle, sheep, pigs, and living horses, donkeys, and mules | Coal block | Slowness and smoke particles | Field Tonic |
| `hoof_rot` | Cattle, sheep, and living horses, donkeys, and mules | Clay block | Slowness and splash particles | Parasite Salve |
| `coccidiosis` | Chickens | Melon block | Slowness and cloud particles | Field Tonic |

Craft **Parasite Salve** from paper, a clay ball, and a slimeball. Craft **Field Tonic** from a glass bottle, glowstone dust, and a glistering melon. Right-click an affected host to treat it, or use Field Tonic in the air to treat yourself. A successful Survival treatment takes one dose and grants temporary immunity to the same illness. Brief symptoms expire on their own.

In `config/hbm.cfg`, use `entities.farmdiseases.enabled` to control the group. Set `immunitySeconds` there to change the 600-second default. Each illness has its own subsection with these settings.

| Setting | Default | Effect |
| --- | --- | --- |
| `enabled` | `true` | Enables the illness's exposure, contact, and symptoms. |
| `exposurePercent` | `2` | Chance per staggered 20-second check for a host standing on the matching block. Zero turns off block exposure. |
| `contactPercent` | `20` | Chance for the primary case's one contact attempt. The nearest eligible host must be within 2.5 blocks and in line of sight. Zero turns off contact. |
| `incubationSeconds` | `60` | Time before symptoms. |
| `symptomaticSeconds` | `120` | Time with mild symptoms. |
| `severeSeconds` | `60` | Time with stronger symptoms before recovery. |

Each host can have one farm illness at a time. Secondary cases cannot pass it on. Cases recover automatically and have no direct damage, offspring infection, or persistent block contamination. Native breeding remains available.

Restart to apply settings. Infections save their stage deadlines, contact attempt, and immunity with the entity. Existing records keep their saved durations. The Overworld game clock advances those deadlines while a chunk is unloaded and pauses while the server is stopped. Disabling an illness suspends exposure, contact, and symptoms while its saved deadlines continue to elapse. Operators can manage cases with [`/ntmdisease`](commands.md#farm-disease-commands).

### Rabies

`20_rabies.enabled` defaults to `true`. Set it to `false` to disable reservoir seeding, disease behavior and transmission. Records remain saved; their timelines catch up if enabled again. Bats first encountered while disabled are marked checked and are not later rerolled.

Rabid animals show small white saliva flecks at the mouth during **CLINICAL, NEUROLOGICAL and TERMINAL** illness in both furious and paralytic presentations. Incubation, shedding, healthy/dead animals, players and villagers have no froth. Clearing infection or disabling disease stops emission; existing flecks expire naturally. This is cosmetic and cannot transmit infection. Wolves, cows/mooshrooms, pigs, sheep, horses/donkeys/mules, cats and bats use their rendered head/jaw poses, including young animals, sitting cats and hanging bats. Unknown modded head models omit the effect rather than guessing a mouth position. Clients emit at randomized 10–20 tick intervals within the vanilla 16-block particle distance, with a shared four-particle-per-tick cap; Decreased particles reduces emission and Minimal disables it. Only tracking clients receive a visual eligibility bit; infection records remain private and server-owned.

`batchance=0.08` means an eight percent chance that a bat already has rabies when it first enters the simulation, including existing bats first encountered after installing this feature. It is rolled once and saved, never on every chunk load. These entries represent existing infections entering the area, not virus evolution or an assertion about rabies' historical origin. All established infections start in incubation; players have a separate early symptom delay.

`dogchance=0.08` means an eight percent establishment probability **per qualifying infectious bat bite against a wolf**, wild or tamed. It is independent of `batchance`. Separate `batToPlayer`, `batToOtherMammal`, `wolfToPlayer`, `wolfToWolf`, `wolfToOtherMammal`, `otherMammalToPlayer` and `otherMammalToMammal` settings also default to `0.08`. These are gameplay defaults, not measured biological prevalence or transmission rates. All probabilities accept the inclusive range `[0, 1]`; out-of-range/nonfinite values reset to their defaults. A failed establishment roll leaves the host susceptible. Infection of a new species neither boosts these probabilities nor makes that species a reservoir or proves sustained transmission.

Default susceptible hosts are players (except invulnerable/creative players), bats, wolves, cows, mooshrooms, pigs, sheep, living horses/donkeys/mules, ocelots/cats and villagers. Vanilla animal classes are matched exactly to avoid accidentally admitting robotic mod subclasses. `mammalAllowlist` adds exact `EntityList` registry names for modded mammals; the administrator supplies that biological classification. It does not add reservoir seeding. Undead, arthropods, chickens, aquatic mobs and golems remain excluded. Other unlisted mobs are not susceptible. Modded host behavior requires the normal `EntityLiving` task/navigation system; a custom movement implementation may need its own integration.

Villagers remain susceptible to infectious animal bites and the Rabies Virus Syringe, but **villager bites never transmit rabies**, as a gameplay rule. Their attacks still cause normal damage. Furious villagers retain pursuit, initial staring, target switching and repeated attacks, with the same neurological impairment and progression.

Transmission requires an infectious host's close-range bite that causes a confirmed wound after cancellation, shields, armor, resistance and absorption. Attack and wound checks use the same body bounding boxes and require unobstructed physical reach. Transmission probability is independent of damage magnitude. Native vanilla wolf melee counts as a bite; ordinary attacks by players or other mammals, projectiles, kicks, thorns and contact do not. Infectious bats can bite at close range, and furious bats pursue through their native flight controller. Furious ground mammals receive a removable bite task that takes precedence over passive movement, including baby following and sitting, while retaining swimming and door handling. Sitting commands survive saves and are restored when disease control ends; ownership and taming are preserved. Paralytic mammals receive reduced movement and later neurological impairment without forced pursuit. Normal wolf bites can transmit in the silent shedding phase as well as clinical illness. No proximity, breathing, water, intact-skin, carcass, scratch or unloaded contact transmission is simulated.

Furious CLINICAL animals roam restlessly when no target is available, choosing varied, safe local destinations from their current position at randomized 40–100 tick (two to five second) intervals. Occasional 10–40 tick pauses interrupt roaming with a change of attention. Ground movement uses segments of up to 12 blocks and native paths, with heading changes at decisions rather than every tick; it is not tethered to the infection location. Failed or finished roaming paths retry after a bounded 10–30 tick delay. Active encounters use one creep phase followed directly by sustained sprint pursuit, without recurring pursuit hesitations. NEUROLOGICAL animals retain aggression and existing Slowness/flight impairment; pursuit multipliers are capped at 1 before impairment so the clinical sprint boost cannot restore healthy coordination. Their untargeted roaming still pauses more often. TERMINAL animals stop active pursuit and continue their decline. Paralytic illness remains quieter, without forced aggression or restless roaming. Bats use separate air destinations and native flight, with approach/pursuit multipliers applied to horizontal steering acceleration; vertical lift, collision handling and neurological damping remain intact. They never use ground navigation.

A furious animal acquiring a visible, eligible target starts an approach lasting a uniformly chosen `creepMinTicks`–`creepMaxTicks` inclusive (default 60–200 ticks, or 3–10 seconds at 20 TPS). The duration is selected once per encounter. Within `stareDistance`, the existing initial stare uses `stareMinTicks`–`stareMaxTicks`, capped by the approach deadline: it is included in the approach period, never added afterward. Ground animals initially stop and face the target, then advance at `creepMovementMultiplier=0.5` times normal movement; bats face and slowly fly toward the target throughout. Targets outside stare distance begin slow movement immediately. At the deadline, active navigation switches directly to `sprintMovementMultiplier=1.5` times normal movement during CLINICAL illness, including paths already in progress. These phases are **gameplay choices**, not biological claims.

Entering unobstructed bite reach or being attacked by the current target ends the approach immediately and allows retaliation, retaining the independent 40-tick bite cooldown. Sprint pursuit remains active through repeated bites and target switches. Searches, path refreshes, failed-route retries and temporary sight loss within valid target memory never restart the deadline. Invalid, unreachable or sufficiently long-unseen targets end the encounter; a later encounter may choose a new approach. Acquisition ranges still apply, so the default bat detection range remains six blocks. During furious illness, the wolf's native melee task is temporarily suspended and native melee damage is gated so it cannot bypass the disease bite cooldown; the original task is restored afterward. Ownership, taming, saved sitting commands and silent-stage wolf behavior are preserved. All encounter and attention timers remain temporary, outside saved infection data. Phase speeds use navigation requests/native flight steering, never permanent base-speed changes or removal of unrelated attribute modifiers and potion effects; clearing infection releases movement control and restores normal navigation speed.

Target searches are local and staggered every 20 loaded ticks. Animals favor nearer visible, reachable hosts without player priority or knowledge of infection records. A target can remain beyond initial detection distance, but loss of sight permits only a brief pursuit toward its **last observed location**. Animals do not know village locations, track hidden hosts indefinitely, or search unloaded terrain. Failed/stalled pursuit releases the target. Ground navigation uses the configured pursuit range rather than the animal's usually smaller native follow range; all native path-cache chunks must already be loaded. Requests refresh at most every 20 ticks, with longer failure delays. Searches check reachability for at most three candidates; roaming tries at most two paths per retry. Dry-route attempts may each use one water-capable fallback. Dead, invulnerable, Creative and unsupported targets are rejected. Incubation and presymptomatic shedding retain normal movement. Mounted, saddled horses retain rider movement control; player infections never force movement or attacks.

Repeated bite attempts retain the 40-tick cooldown even if the victim is already infected. After a confirmed wounding bite, `targetSwitchChance` may request another local host; failed or fully protected attacks do not trigger it. An arriving host within three blocks can also draw aggression if substantially closer. Switching checks sight and reachability, retains the current target when no suitable alternative exists, and uses `targetSwitchCooldownTicks` to prevent flicker. Recent-target memory holds only three temporary entity IDs for 100 ticks. Switching never adds a transmission roll; the existing confirmed-wound path remains the sole transmission owner.

Supported animals can recognize a nearby **visible CLINICAL or NEUROLOGICAL animal** within `avoidanceDetectionDistance=12` blocks. `recognitionChance=0.7` gives a 70 percent gameplay chance once per animal/threat encounter. Recognition starts avoidance; failure leaves ordinary movement in place until a qualifying bite or a distinct later encounter. Silent incubation and shedding are not recognizable. Players and villagers receive no avoidance movement and are not visual animal threats. No threat is detected through walls or unloaded terrain.

A confirmed infectious animal bite first completes the existing transmission attempt, then triggers escape for `biteEscapeTicks=160` (eight seconds at 20 TPS), even when establishment fails or the attacker was silently shedding. Each further bite refreshes that duration and identifies its actual attacker. A newly infected victim can continue escaping during incubation and silent shedding; escape never removes infection. Furious disease aggression and neurological/terminal impairment take precedence over the victim response. Villager behavior, bite damage, transmission chances and saved infection timelines are unchanged.

Avoidance and escape choose local destinations 6–12 blocks away, favoring paths that increase separation. Ground animals use native navigation and movement; bats use their existing flight controller. Swimming and obstacle handling remain available. Escape interrupts ordinary wandering, following, mating and temptation while respecting rider control; commanded sitting survives saves. Recognized encounters end beyond the detection radius plus four blocks, or after 60 ticks without sight, preventing rapid movement switching at the boundary. Bite escape lasts its configured duration while the attacker remains alive and loaded; only its last observed location guides movement when hidden. Failed routes retry after 20 ticks; successful movement decisions are spaced 40 ticks apart, with at most two ground path requests per decision. Searches are staggered every 20 ticks and check at most 16 new candidates plus eight remembered encounters. Recognition decisions persist while the threat remains visible in the encounter area; 100 ticks of absence ends that memory. A full memory defers additional decisions instead of evicting nearby threats and rerolling them. Encounter decisions, threats and escape timers are temporary and are not saved in infection data.

| Behavior setting | Default | Meaning |
| --- | ---: | --- |
| `groundDetectionDistance` | `32` | Visible ground-host acquisition radius, in blocks; range 1–64. |
| `groundPursuitDistance` | `48` | Ground retention/navigation range, in blocks; range 1–64, raised to detection distance if smaller. |
| `batDetectionDistance` | `6` | Visible bat-host acquisition radius, in blocks; range 1–12. |
| `batPursuitDistance` | `10` | Bat retention radius, in blocks; range 1–16, raised to bat detection distance if smaller. |
| `lostSightTicks` | `60` | Maximum ticks following the last observed position; range 1–200. |
| `targetSwitchChance` | `0.5` | Post-wound chance to seek another visible, reachable host, subject to switching cooldown. |
| `targetSwitchCooldownTicks` | `40` | Cooldown for target changes and post-wound switching attempts; range 1–1200. |
| `stareDistance` | `20` | Gameplay distance for an initial visible-target stare, in blocks; range 1–64, subject to acquisition range. |
| `stareMinTicks` | `40` | Minimum initial stare duration within the approach period; range 1–1200 ticks. |
| `stareMaxTicks` | `60` | Maximum initial stare duration, capped by approach deadline; range 1–1200 ticks, raised to the stare minimum if smaller. |
| `creepMinTicks` | `60` | Minimum total approach duration, including stare; range 1–1200 ticks. |
| `creepMaxTicks` | `200` | Maximum total approach duration; range 1–1200 ticks, raised to the creep minimum if smaller. |
| `creepMovementMultiplier` | `0.5` | Slow approach relative to normal movement; finite and positive. |
| `sprintMovementMultiplier` | `1.5` | Sustained CLINICAL pursuit relative to normal movement; finite and positive, capped at 1 during neurological illness before existing impairment. |
| `avoidanceDetectionDistance` | `12` | Gameplay radius for recognizing visible clinical/neurological animals, in blocks; range 1–32. |
| `recognitionChance` | `0.7` | Gameplay recognition chance per animal/threat encounter; range 0–1, independent of transmission. |
| `biteEscapeTicks` | `160` | Gameplay escape duration after a confirmed infectious animal bite; range 1–1200 ticks, refreshed by another bite. |
| `playerWaterContactPenalty` | `true` | Optional gameplay penalty during symptomatic water contact in either presentation. |
| `animalWaterAvoidance` | `true` | Optional symptomatic preference for dry routes/destinations, including bat air destinations. |

These distances, probabilities and avoidance rules are gameplay defaults. Invalid stare/creep durations reset to their defaults before each maximum-duration ordering check. Invalid movement multipliers (nonpositive, NaN or infinite) reset to their defaults. Water avoidance prefers dry routes but preserves swimming, obstacle handling and escape to safe land; a safe native water route can be used when a dry route fails. Terrain probes are bounded and use loaded chunks. Temporary navigation settings, look control, flight destinations and task changes are released when infection clears.

During symptomatic **furious** illness (CLINICAL, NEUROLOGICAL and TERMINAL), players cannot drink vanilla water bottles (`minecraft:potion`, metadata `0`). This is a simplified swallowing-spasm symptom, not a claim that every paralytic infection causes hydrophobia. Drinking remains possible during INCUBATING and SHEDDING. Server-side start/tick checks prevent consumption, including symptoms beginning mid-drink; blocked use leaves the bottle intact and produces no empty bottle. Other potions, milk, splash potions and bottle filling remain available. A brief swallowing-spasm message is limited to once per 100 ticks and does not automatically disclose an exact diagnosis or control the camera/input.

With `playerWaterContactPenalty=true`, symptomatic players actually **in water** receive short Weakness I and Slowness I refreshes every 10 ticks. Rain and nearby water do not trigger them. Water-specific effects last at most 30 ticks after the last refresh; stronger disease or unrelated effects are preserved, and no potion effects are explicitly removed. This penalty also applies to paralytic illness as an explicit gameplay choice. Water does not transmit or cure infection and does not directly cause disease damage.

All durations use Minecraft ticks: **20 ticks = one second at 20 TPS; 24,000 ticks = one Minecraft day**. These deliberately compress real disease times; they are not a biological prediction. `clinicalTicks=24` permits only **1.2 seconds** of clinical behavior in total at 20 TPS, with neurological impairment beginning after 12 ticks (0.6 seconds); it does not mean 24 seconds. New infections snapshot the configured timeline, so existing infections retain their saved deadlines after configuration changes.

Every new player infection guarantees a full **24000-elapsed-tick treatment window**. If configured clinical onset would occur earlier, establishment shifts clinical, neurological, terminal and fatal deadlines forward by the same amount, keeping clinical onset at or after the treatment deadline and preserving all durations between those stages. Longer timelines remain unchanged. Disease damage cannot bypass this window. Animal timelines continue to use the configured durations without this adjustment; global timing defaults are unchanged.

Players develop early Weakness I and Slowness I after `earlySymptomDelayTicks=1200` elapsed ticks from their original saved infection time. This configurable delay is limited to 1–23999 ticks; invalid values reset to 1200. It is independent of saved clinical deadlines, infectiousness and fatal commitment, and never rejects HRIG within the treatment window. Loaded infections use the configured delay without rewriting timestamps or deadlines. Effects last 40 ticks and refresh on the existing once-per-second symptom update, so onset can lag the delay by up to 19 ticks. Stronger and longer same-strength effects remain intact; later clinical and neurological symptoms retain their existing strengths. Treatment stops refreshing symptoms, which expire naturally. Animal symptoms and progression are unchanged.

| Setting | Default | Meaning |
| --- | ---: | --- |
| `earlySymptomDelayTicks` | `1200` | Player-only early Weakness I and Slowness I delay; range 1–23999 ticks, independent of clinical deadlines and HRIG eligibility. |
| `incubationTicks` | `48000` | Noninfectious incubation (two Minecraft days); silent in animals, with separate early player symptoms. |
| `presymptomaticInfectiousTicks` | `1200` | Infectious saliva shedding before clinical illness; silent in animals. Shedding continues through clinical and terminal illness. |
| `clinicalTicks` | `2400` | Behavioral illness, followed halfway through by neurological impairment. |
| `terminalTicks` | `1200` | Terminal decline with paralysis and disease damage; lethal disease damage at the deadline. |
| `furiousChance` | `0.5` | One-time gameplay selection of furious versus paralytic presentation. |

General potion symptoms update once per second per loaded host; disease behavior prepares each loaded tick and refreshes progression before using it. Drinking checks refresh progression before deciding; water-contact effects refresh every ten ticks. Bat contact checks run after native flight each loaded tick; neurological flight impairment applies every five ticks. Disease bites retain their two-second cooldown. Target searches and path refreshes remain bounded as described above. Disease pursuit and contact checks require their native chunk footprints to be loaded already. Presentation and stage are persisted separately from pathogen identity. Shared overworld total ticks advance infection while a chunk is unloaded or a player is logged out, and across dimension travel; no bites or contacts occur while unloaded. Unloading beyond the fatal deadline causes terminal consequences on the next loaded progression update. Time does not advance while the server is stopped, and `/time set` and sleeping do not skip disease time. Death/respawn clears player infections as an explicit gameplay rule, without granting immunity. Dimension cloning preserves them.

**Rabies Virus Syringe** is a separate medical consumable for controlled infection, available in the creative tab, NEI and through `/give <player> hbm:item.syringe_rabies`. It reuses the poison syringe icon. Right-click self-injects immediately, even when symptoms block drinking; the existing syringe hit-injection interaction can infect other eligible living hosts after native attack, PvP and protection checks. With rabies enabled, successful injection deterministically establishes the normal incubation timeline and presentation selection, preserving the full player HRIG window. It records `syringe:<injector UUID>` and the injector's player name for `/ntmdisease inspect`. Disabled rabies, unsupported/dead hosts and existing infections reject injection without consuming a dose or changing the original record, deadlines or fatal commitment. Success consumes one dose and returns an empty syringe using the same hand/inventory/drop rules as HRIG; Creative injectors consume nothing and receive no empty syringe. It is distinct from HRIG and the ordinary antidote.

**DID YOU ALSO EAT A KID** (`achievement.rabiesDeath`, description: "Die from rabies.") uses the virus syringe icon and has no prerequisite. Only a player's uncanceled server-side death caused by rabies disease damage awards it. Infection, Fatal status, unrelated deaths while infected, animal deaths and canceled revivals do not award it. Normal player statistics retain and synchronize the achievement across respawn.

To collect a **Rabies Virus Syringe**, strike an infected animal (including a bat) while holding an **empty syringe**. A successful direct melee wound after protection checks collects one sample during any established stage, including incubation. Misses, canceled or fully blocked damage, projectiles, thorns and indirect damage cannot collect samples. Each qualifying hit consumes one empty syringe and produces one virus syringe: the last empty becomes the filled syringe in hand; otherwise the sample goes into inventory or drops at the player if full. Creative players keep their empty syringes and receive the sample in inventory or as a drop. Collection does not cure, weaken or reset the animal's infection, and adds no exposure or infection roll.

**Human Rabies Immune Globulin (HRIG)** is a separate syringe in the medical consumables tab, crafted shapelessly from **one empty syringe, one milk bucket, one pumpkin seed and one sugar**, yielding one dose and returning the bucket through normal crafting. This crafting-table recipe is available through NEI's recipe lookup (`R` on HRIG). Its registry name remains `hbm:item.syringe_hrig`; it reuses the antidote icon without changing the existing antidote or its recipes. Right-click injects immediately, including when swallowing spasms prevent drinking; the existing syringe hit-injection behavior also permits treating another player or a villager. Right-clicking a living villager with HRIG treats it before trading, without requiring damage; other held items retain ordinary trading interactions. Successful treatment consumes one dose and returns one empty syringe (to the hand for the last self- or right-click villager dose, otherwise to inventory or dropped if full). Creative use consumes nothing and returns no empty syringe. Existing potion-sickness rules apply. Failed treatment consumes nothing and shows a localized reason.

Villager treatment uses the same eligibility rule and **24000-elapsed-tick cutoff**, calculated from the villager's saved infection time. It preserves original timestamps and deadlines; the player-only timeline extension does not apply to villagers. Successful treatment uses normal disease cleanup to release disease-owned aggression, targets, navigation, look control and temporary task changes, restoring ordinary villager behavior without changing profession, trades, reputation or unrelated NBT. Unknown/expired infection times, dead villagers and uninfected villagers retain the dose. Other animals cannot receive HRIG.

HRIG prevents an established player infection before **24000 elapsed ticks** from its original saved `infectedAt`. It is eligible at elapsed ticks 0 and 23999; at exactly 24000 ticks the window is closed. The server repairs legacy timing and refreshes progression before deciding eligibility. Stage alone never rejects early treatment, and shortened settings cannot shorten the window. Repeated bites do not reset it, and failed infection rolls start no deadline. The window uses `DiseaseManager.now`, the same overworld total-tick clock as disease progression, across logout, unloaded chunks and dimensions; sleeping, daylight, `/time set` and wall-clock time do not control it. Successful treatment removes the infection and pending progression through normal disease cleanup without clearing unrelated potion effects. Healthy living players can also receive a valid injection: it consumes one dose and returns an empty syringe under the same potion-sickness and Creative rules, creates no infection and grants no stored protection or immunity. Later exposure may establish a new infection with a new window. Infections beyond the treatment window reject injection and retain the dose.

The separate harmful **RABIES** status displays a living player's saved infection throughout incubation and every later stage. It uses `8.16_rabiesID` in the existing potion category (default `79`), leaving existing potion IDs unchanged. Server ticks restore it after potion clearing, even with disease behavior disabled or the player invulnerable; its curative-item list is empty, so milk cannot cure it. Ordinary medicines cannot remove the saved infection or permanently suppress its indicator. Expiration never removes infection, and manually applying the indicator creates no infection; an indicator without a saved record is removed on the next server tick. Successful HRIG treatment, administrative clearing and death remove the indicator without clearing unrelated effects. Vanilla potion packets synchronize this presentation; private infection records remain server-owned.

Untreated player infections save an irreversible `fatalCommitted` flag in their rabies record at the treatment deadline, using the same authoritative eligibility method as HRIG and administrative diagnostics. Infection establishment does not commit Fatal. The separate harmful **Fatal** status displays that commitment and means neurological illness will eventually cause death. Commitment does not kill immediately or replace the existing final `Rabies.Stage.FATAL`. Rabies progression still owns damage and death, including normal protection hooks. Fatal has no damage callback or second death timer. Its configurable potion ID is `8.15_fatalID` in the existing potion category (default `78`); it is separate from the existing death potion. The disease-owned effect resists milk and is restored on loaded ticks after potion clearing while commitment remains. Milk, antidotes, healing and ordinary treatment cannot erase the flag. Manually applying the visible effect creates no infection or death deadline.

Commitment survives save/load, logout and dimension cloning. A one-time migration applies the player timeline rule to living players' saved infections. Players still within their **original** window have premature commitment, its disease-owned Fatal effect and premature saved stage repaired, without changing `infectedAt`. Missing downstream deadlines are filled from the configured durations before applying the same shift; any later deadline overtaken by a reconstructed predecessor uses its configured duration to preserve stage ordering. Missing commitment defaults to false until the known cutoff. Expired windows remain closed, and dead players are never revived. A missing legacy infection timestamp remains unknown across saves: it is never treated as tick zero or replaced with the current time. HRIG preserves the dose and reports the unknown time; no new commitment is inferred without a known cutoff. Undatable records with incomplete timelines do not progress from absent deadline values. Administrators can inspect and clear such records.

Disabling disease behavior or becoming invulnerable does not reopen the treatment window or erase commitment; the visible status remains, while disease damage follows the existing enable/protection rules. Death/respawn clears player infection and commitment. Admins can inspect treatment eligibility, remaining cutoff ticks and commitment, or remove the record and disease-owned Fatal status with [`/ntmdisease`](commands.md#ntmdisease-inspectclear-playerentityid). No exact diagnosis is automatically disclosed after a bite. Removing infection restores vanilla tasks; brief shared-ID disease symptoms expire naturally without clearing unrelated effects.

The biological model follows [Merck Veterinary Manual](https://www.merckvetmanual.com/nervous-system/rabies/rabies-in-animals) on furious/paralytic presentations and fatal progression, and [CDC veterinary guidance](https://www.cdc.gov/rabies/hcp/veterinarians/index.html) on mammal bites and presymptomatic saliva shedding. The shared shedding schedule across all hosts, deterministic fatal deadline, presentation split and bite behavior are gameplay abstractions; species-specific shedding timing is not established by applying dog/cat/ferret observations to bats. [CDC post-exposure guidance](https://www.cdc.gov/rabies/hcp/clinical-care/post-exposure-prophylaxis.html) describes HRIG as immediate passive antibodies; delivery at the exposure site provides local protection while vaccination develops an immune response. Real post-exposure treatment also requires wound care and vaccination. The mod's single-item prevention and one-Minecraft-day cutoff are **gameplay simplifications**, not a claim that real treatment becomes ineffective exactly one day after exposure. Vaccines and treatment schedules are not simulated.

Merck's description of abnormal reactivity, reduced caution, extensive roaming and attacks against animals and moving objects supports the furious behavior model. It does not establish deliberate village tracking or coordinated infection. The story about one wolf biting over 200 people is unverified and is not used as evidence. The [CDC Yellow Book](https://www.cdc.gov/yellow-book/hcp/travel-associated-infections-diseases/rabies.html) describes human hydrophobia through difficulty swallowing and stimulus-triggered swallowing spasms. [WHO's rabies FAQ, question 8](https://iris.who.int/handle/10665/205089) distinguishes dog signs from human hydrophobia: fear of water is not a typical clinical sign in dogs. Universal animal water avoidance is not established rabies biology; both animal avoidance and player water-contact penalties above are configurable gameplay choices.

### World generation caution

Ore, structure, meteor, biome, and dimension settings affect world generation and world identity. Changing these on an existing save only affects newly generated content unless the setting controls runtime behavior. Dimension ID changes can strand players or break portals/travel if done after a world has been used.

### Altitude-dependent background radiation

The radiation exposure settings in `config/hbm.cfg` define two profiles. Each adds the base rate multiplied by its profile multiplier when an entity reaches the configured Y level. The added dose uses the same radiation resistance as chunk exposure.

| Profile | Inclusive Y threshold | Multiplier |
| --- | --- | --- |
| Overworld and celestial dimensions | `AMBIENT_02_planetAltitude` (192) | `AMBIENT_03_planetMultiplier` (1) |
| Orbit | `AMBIENT_04_spaceAltitude` (0) | `AMBIENT_05_spaceMultiplier` (5) |

`AMBIENT_01_altitudeBackground` defaults to 0.01 mSv/s. Set it to zero to disable altitude exposure everywhere, or set a profile multiplier to zero to disable that profile.

## Client JSON: `config/hbmConfig/hbmClient.json`

This file stores client-only visual and UI preferences. The file is generated and rewritten by the mod. It can also be edited in game with `/ntmclient`.

Known keys include:

| Key | Default | Purpose |
| --- | ---: | --- |
| `GEIGER_OFFSET_HORIZONTAL` | `0` | Horizontal offset for Geiger HUD. |
| `GEIGER_OFFSET_VERTICAL` | `0` | Vertical offset for Geiger HUD. |
| `INFO_OFFSET_HORIZONTAL` | `0` | Horizontal offset for info HUD. |
| `INFO_OFFSET_VERTICAL` | `0` | Vertical offset for info HUD. |
| `INFO_POSITION` | `0` | Info HUD position mode. |
| `GUN_ANIMS_LEGACY` | `false` | Legacy gun animation toggle. |
| `GUN_MODEL_FOV` | `false` | Gun model FOV behavior. |
| `GUN_VISUAL_RECOIL` | `true` | Visual recoil toggle. |
| `ITEM_TOOLTIP_SHOW_OREDICT` | `true` | Ore dictionary tooltip display. |
| `ITEM_TOOLTIP_SHOW_CUSTOM_NUKE` | `true` | Custom nuke tooltip display. |
| `MAIN_MENU_WACKY_SPLASHES` | `true` | Main menu splash behavior. |
| `DODD_RBMK_DIAGNOSTIC` | `true` | RBMK diagnostic display behavior. |
| `RENDER_CABLE_HANG` | `true` | Cable hanging render behavior. |
| `NUKE_HUD_FLASH` | `true` | Nuke HUD flash effect. |
| `NUKE_HUD_SHAKE` | `true` | Nuke HUD shake effect. |
| `EXECUTION_DEVICE_GORE` | `true` | Show execution-device blood particles, fragments and temporary blood marks. |
| `RENDER_REEDS` | depends on mod compatibility | Reeds render behavior. |
| `DEBUG_RENDER_GL_ERRORS` | `false` | OpenGL render error debugging. |
| `DARK_ADAPTATION_ENABLED` | `true` | Enables realistic client eye adaptation. |
| `DARK_ADAPTATION_STRENGTH` | `1.0` | Scales the bounded shadow effect (runtime-clamped to 0–2); scotopic recovery saturates at 1 so large values cannot destabilize color math. |
| `DARK_ADAPTATION_SCOTOPIC_FLOOR` | `0.055` | Legacy-compatible control for the bounded perceptual low-light target. The default maps to a 0.140 fully illuminated/adapted target before environmental, near-field, and central-vision factors (runtime-clamped to 0–0.15). |
| `DARK_ADAPTATION_ROD_SECONDS` | `90.0` | Approximate time to reach 95% of the dark rod-adaptation target (runtime-clamped to 10–300 seconds). The exponential time constant is one third of this duration. |
| `DARK_ADAPTATION_NOISE` | `0.012` | Maximum intrinsic shadow-noise amplitude (runtime-clamped to 0–0.05). |
| `DARK_ADAPTATION_CENTER_LOSS` | `0.15` | Weak central scotopic acuity/sensitivity penalty (runtime-clamped to 0–0.20). |
| `DARK_ADAPTATION_QUALITY` | `1` | `0` disables the pass, `1` uses a five-tap blur, and `2` uses nine taps with more frequent exposure updates. |
| `DARK_ADAPTATION_DEBUG` | `false` | Shows every recovery multiplier, current-frame depth copy/source/framebuffer status, debug-only 16×12 geometry coverage, shader status, and the latest failure. |
| `DARK_ADAPTATION_DEBUG_VIEW` | `0` | Debug-only output: `0` normal composite; `1` the exact recovery geometry mask (white terrain/buildings, black cleared sky/void); `2` only the mathematical-black recovery contribution, without scene RGB; `3` logarithmically remapped linear world depth (near geometry brighter, far geometry dimmer, cleared sky/void black). Ignored unless debug is enabled. |
| `DARK_ADAPTATION_HD_LIGHTMAP_COMPAT` | `true` | Preserves a small sky-light carrier before Hardcore Darkness removes nighttime source texture information. Has no effect when Hardcore Darkness or RTM dark adaptation is disabled. |
| `DARK_ADAPTATION_HD_SKY_CARRIER` | `0.06` | Base sky-factor information carrier (runtime-clamped to 0–0.12). Eye adaptation can raise the active carrier with `base + 0.16 * effectiveAdaptation * perceivedAmbient`, bounded to 0–0.25. It affects sky light only and is not a final RGB floor. |

Dark adaptation uses two deliberately separate signals. Rendered-scene exposure is metered from the completed world immediately before the HUD, or at the end of the render tick when F1 hides the HUD, with a 16×12 GPU-downsampled image; its lower 85% trimmed mean drives physiological cone and rod adaptation without letting isolated torches or particles dominate. The hidden-HUD path runs after world rendering and the vanilla shader group without drawing HUD elements. Environmental scotopic illumination instead combines saved sky-light availability around the eye with direct sky access, the vanilla night and moon phase, a nonzero starlight floor, and rain/thunder attenuation. This second signal gates recovery only when outdoor photons can plausibly reach the player, so sealed rooms and deep caves remain effectively black.

With Hardcore Darkness installed, the compatibility hook changes only the lightmap's original `0.95`/`0.05` sky-factor pair. The resulting factor is `sunBrightness * (1 - activeCarrier) + activeCarrier`. The configured value is its base; current eye adaptation and perceived outdoor ambient light can gradually raise it, up to the fixed 0.25 bound. This carrier preserves raw low-level outdoor RGB and texture information rather than prescribing final screen brightness. It does not restore the later global RGB floor or affect block light: zero-skylight sealed caves therefore remain black, while RTM's post-process still controls perception. Minecraft's nighttime lightmap is strongly blue-biased, so the retained RGB ratio is deliberately not treated as directly perceived dark color and compatibility does not depend on Hardcore Darkness's `removeBlue` option.

Environmental illumination is converted with a bounded `ambient^0.30` perceptual curve, then combined with 25% cone and 75% rod recovery and a target display luminance. RTM first extracts luminance from nonzero framebuffer RGB and applies bounded scotopic recovery to that luminance, separately doing the same for the existing blurred neighborhood. It then reconstructs texture at the recovered luminance and decides how much source chroma remains perceptible. Deep rod-dominated vision is neutral and nearly monochrome (0–5% chroma at full rod effect), twilight retains progressively more limited color, and locally bright pixels remain colored and sharp even while the eye is otherwise dark-adapted. Only effectively black RGB (the 0.00005–0.00015 transition) uses world depth for broad achromatic shape fallback.

Linearized world depth provides the forward camera-space Z coordinate. RTM combines it with the horizontal and vertical perspective scales captured from the active world projection matrix to approximate camera-to-surface distance across the whole view. That distance drives continuous, overlapping scotopic perception influences: NEAR is approximately 0–5 blocks, MID approximately 5–20 blocks, and FAR approximately 20–50+ blocks. Nearby terrain retains the most coarse texture, while blur and local-contrast loss increase smoothly through MID until FAR primarily preserves silhouettes and large forms.

Recovered low-light visibility uses a monotonic exponential long-tail distance falloff rather than reaching darkness at a fixed FAR or FADE endpoint. Its useful signal becomes gradually negligible at extreme distance but does not switch off at one configured range. Better environmental ambient light and stronger eye adaptation extend both the start and decay scale of this tail; poor conditions contract them.

This remains a screen-space perception effect, not a Minecraft light source: it does not alter block or sky values, pass through walls, affect spawning, or operate in a sealed zero-light cave. The distance envelope applies only to synthetic low-light recovery, so distant torches, lava, explosions, stars, and other bright framebuffer pixels retain their original photopic signal. Zero ambient input maps ordinary gain, the at-most-30% NEAR benefit, and exact-black recovery to exactly zero. Cleared-depth sky and void receive no synthetic floor, and depth cannot recreate texture information that Hardcore Darkness already discarded.

The compact debug overlay reports `sceneExposure`, cone/rod/effective adaptation, requested/used strength, ambient/perceived ambient, eye recovery, sky/night/moon/weather factors, expected broad/shape black luminance, `depthCopySucceeded`, `worldDepthCurrent`, `worldDepthFrameAge`, `worldDepthSource`, `worldDepthFramebuffer`, `geometryCoverage`, `depthAvailableToShader`, shader state, and failure reason. `geometryCoverage` is a debug-only GPU downsample of the exact geometry mask to 16×12; it is the fraction of samples that are not exact cleared depth, rather than a full-resolution CPU read.

Previously, `depthAvailable == true` meant only that OpenGL accepted the copy. Because color and depth were both copied at the pre-HUD event, the copied depth could be cleared or replaced and no longer represent world geometry. Depth is now copied at highest-priority `RenderWorldLastEvent`, after vanilla terrain, entities, and tile entities but before the first-person hand and HUD. Final color is captured at `RenderGameOverlayEvent.Pre(ALL)` when the overlay runs, or at render-tick end when F1 skips the overlay. The renderer records the render generation, display size, and actually bound source framebuffer, then exposes depth to the shader only when they match the color frame. It restores that framebuffer after capture and labels an active Angelica framebuffer without modifying Angelica-owned attachments.

> Note: the current source maps `ITEM_TOOLTIP_SHOW_CUSTOM_NUKE` to the `ITEM_TOOLTIP_SHOW_OREDICT` key during default registration. Treat custom-nuke tooltip editing as a documentation gap until this is clarified or fixed in code.

### Darkness and eye adaptation

The client tracks a fast cone stage (4.5 seconds in darkness) and a slow rod stage (90 seconds by default). Bright rendered exposure reverses these stages much faster (0.25 and 1.15 seconds). It never changes Minecraft's gamma option. Instead, nonzero shadow pixels supply luminance and spatial detail without forcing their night-lightmap chroma into the result. Rod dominance blends recovered local luminance toward the already sampled neighborhood, reaching 40% away from the center and at most 55% centrally in deep darkness; this is real fine-contrast and spatial-acuity loss rather than a second saturation adjustment. The subtle central penalty contributes up to 15 percentage points of that acuity loss while retaining only a slight sensitivity difference, so it does not form a visible vignette or bright peripheral ring. Animated scarcity noise is monochrome. Mathematical-black geometry receives the sky/moon/starlight-gated grayscale floor described above; depth supplies validity and shape rather than being treated as linear distance.

The final-color pass runs at the `RenderGameOverlayEvent.Pre(ALL)` boundary, after the completed world and hand but before Forge draws HUD elements. Inventory, chat, crosshair, scope/equipment overlays, debug text, and menus therefore remain unprocessed. Its separate world-depth copy occurs before the hand as described above. Vanilla night vision, blindness, and RTM thermal armor suppress the ordinary-eye pass rather than accidentally stacking visual modes.

Exposure is updated every five frames (`quality=1`) or three frames (`quality=2`) from the small rendered-scene target; RTM nuclear flashes are injected explicitly. The shader uses reusable private color and depth copies, queries/restores the previously bound framebuffer, and never samples an Angelica-owned attachment in place. If depth copying is unsupported, nonzero low-light recovery continues without mathematical-black geometry cues. Shader or color-capture failure remains nonfatal and leaves normal rendering intact.

## Dynamic machine JSON: `config/hbmConfig/hbmMachines.json`

This file is generated from tile entities that implement the configurable-machine interface. Unlike recipe templates, it is the active file: edit the values directly, then restart.

Behavior:

- Missing machine values are restored with defaults on startup.
- Unknown custom fields may be deleted when the file is rewritten.
- If an update adds a new machine option, it should be added automatically with its default.

## Custom machines: `config/hbmConfig/hbmCustomMachines.json`

Defines custom multiblock machines. If the file does not exist, the mod writes a default example and reads it.

Because custom machine definitions include blocks, ports, recipe shapes, components, capacities, power, heat, pollution, and IO counts, test all custom definitions in a creative world before deploying to a public server.

## Fluid traits: `config/hbmConfig/hbmFluidTraits.json`

Fluid traits define special fluid behavior. The code supports trait concepts such as:

- combustible or flammable behavior,
- rocket fuel behavior,
- heatable/coolable behavior,
- gaseous behavior,
- corrosive behavior,
- poisonous/toxic behavior,
- PWR moderator behavior,
- radiation venting behavior,
- pollution behavior.

The mod writes `_hbmFluidTraits.json` as a template when an active file is not present. Copy or rename the template to `hbmFluidTraits.json` to make custom trait edits active.

## Fallout JSON: `config/hbmConfig/hbmFallout.json`

Defines block transformations caused by fallout. If no active file exists, `_hbmFallout.json` is generated as a template.

Use this for pack-level tuning of how fallout damages or transforms terrain. Test with backups: fallout rules can permanently alter world blocks.

## Item pools: `config/hbmConfig/hbmItemPools.json`

Defines weighted item pools used by loot systems. If no active file exists, `_hbmItemPools.json` is generated as a template.

Entry format is documented inside the generated template. In short, entries combine an item stack definition, minimum amount, maximum amount, and weight.

## Recipe JSON: `config/hbmRecipes/`

Serializable recipes are generated in `config/hbmRecipes/`.

Foundry material quantities in `hbmCrucibleSmelting.json` use quanta: nugget = 8, ingot = 72, block = 648. The stock stone-bearing ore definitions return 648 quanta of stone per ore, matching the existing stone block mold. Active custom smelting files replace these defaults; update their ordinary ore gangue outputs explicitly if they still use smaller amounts. The large arc furnace derives its molten recipes from these definitions unless an active `hbmArcFurnace.json` supplies its own outputs, which must be updated separately. Do not increase valuable trace byproducts or remelted item contents merely to make them larger.

Important behavior:

- If an active recipe file is missing, defaults are registered and a template named `_<filename>` is written.
- To override recipes, remove the leading underscore from a template file and edit the active file.
- `/ntmreload` reloads serializable recipes and item pools without a full restart, but test carefully.

Armor-modification manufacture uses `hbmAssembler.json`, with ceramic preparation in `hbmPress.json` and `hbmBlastFurnace.json`. An active file replaces that machine's entire default registry; existing custom files are not merged or overwritten by the armor-recipe changes. Custom packs must carry the new outputs/inputs into their own active recipes explicitly. With no active override, startup and `/ntmreload` clear and rebuild these machine defaults and refresh the underscore templates. The removed crafting recipes are startup registrations, so applying this code change requires a restart; `/ntmreload` alone does not rebuild the crafting table. See [armor manufacturing](gameplay/manufacturing.md#armor-modification-manufacture).

Blast-furnace recipe inputs support `item`, `dict` and `dictframe` arrays. Counted OreDictionary inputs use `["dict", "ingotSteel", 6]`; template export and reload retain the count in either input slot. Omitting the count still means one item.

## Bedrock excavator drops

`MiningConfig` defines the default in-memory bedrock excavator drop list. Operators can edit this list during runtime with `/hbmbedrockdrop`, using entries in this format:

```text
modid:item_or_block meta min max
```

Example:

```text
minecraft:diamond 0 1 2
```

The command edits the runtime list; persistence depends on implementation details not fully documented in the current code.

## Wither Storm

The `entities.witherstorm` category in `config/hbm.cfg` controls the hostile boss. Settings load at startup; clients receive phase, growth, physical scale, anatomical development and transformed head states through entity tracking. The boss has no natural spawning. Each loaded Storm requests a Forge entity ticket for its immediate flight area (at most nine chunks, subject to Forge limits). Commands and the survival ritual share the same saved encounter limit and begin with ordinary Wither anatomy unless a later form is explicitly requested.

| Setting | Default | Meaning |
| --- | --- | --- |
| `transformGrowth` / `devourerGrowth` / `thunderStormGrowth` | 12500 / 50000 / 250000 | Consumed mass thresholds, strictly ordered. The center head transforms at `transformGrowth`. Both side heads transform and tentacles emerge at `transformGrowth + max(1, (devourerGrowth - transformGrowth) / 2)` using integer division. Devourer and ThunderStorm begin above their thresholds. See the [appearance stages](commands.md#rntwitherstorm) for the full model progression. |
| `minimumStageBTicks` | 24000 | Active Stage B ticks required before automatic evolution, in addition to the growth requirement. Mass still accumulates, and elapsed ticks are saved when the boss unloads. Zero disables the timer. |
| `maxEncounters` | 1 | Global limit including unloaded saved bosses; zero disables new encounters. Use `/rntwitherstorm list` and `remove UUID` to retire an unloaded encounter. |
| `maxVisibilityDistance` | 1024 | Maximum root render distance in blocks (64–4096), reduced for earlier stages and smaller growth scales. Set identically on client and server. Only Storm/part native tracker ranges are adjusted beyond vanilla's entity-view-distance clamp; observers must still watch their chunks. Loaded chunks, camera far clipping and fog/shaders can limit actual visibility. No chunks are loaded for rendering. |
| `idleWanderingRadius` | 64 | Maximum horizontal distance of a randomly selected idle destination (0–256 blocks); zero disables wandering. Loaded terrain corridors, stage clearance and a 275-block flight ceiling constrain reachable legs. Destinations are checked every 20 ticks, with 20–60 ticks of rest between legs or failed searches. |
| `survivalSummoning` | true | Allow the Fake Command Block structure and legacy euphemium ritual described in the [command guide](commands.md#rntwitherstorm). |
| `challengeMode` | false | Default for worlds without a command override. Starts a 24,000-tick Overworld countdown the first time it is enabled in a world. |
| `fearDetectionRange` | 128 | Detection and release range in blocks for fleeing mobs. |
| `fearEscapeDistance` | 160 | Desired escape distance in blocks used to plan shorter navigation legs. |
| `fearDetectionInterval` | 10 | Ticks between threat scans and escape path attempts. |
| `passiveFleeSpeed` | 1.5 | Flee speed multiplier for nonhostile mobs. |
| `hostileFleeSpeed` | 1.7 | Flee speed multiplier for hostile mobs. |
| `terrainDestruction` | true | Consumption, skull impacts and tentacle terrain damage also require `mobGriefing`. These attacks do not use nuclear crater or fallout systems. |
| `blocksPerTick` | 4096 | Maximum successful block removals per encounter per server tick, shared with skull/tentacle impacts. Stage limits are 32, 64, 256, 1024, 2048, 2048 and 4096 from A through D. Configurable up to 4096; zero disables terrain processing. Existing explicit values remain authoritative and can cap multiple later stages at the same throughput. |
| `terrainChecksPerTick` | 16384 | Separate scan-step allowance (64–65536), including air/protection checks, skipped empty storage sections and queue work. Failed scans never spend the successful-removal allowance. |
| `terrainProcessingMicros` | 2000 | Additional elapsed-time allowance per encounter per tick (100–10000 microseconds). Work resumes on the next tick. A single block callback can exceed this allowance. |
| `maxConsumptionRadius` | 48 | Horizontal feeding radius cap (4–48), scaled from mantle dimensions, heads and intact tentacle endpoints. Existing explicit caps remain authoritative. World-aligned sections grow from 3 to 15 blocks wide, retain progress during movement, and revisit each column to consume lower layers. Vertical reach uses flight clearance and each column’s surface, so altitude does not exclude ground or tall structures. Beam targets and tentacle impacts share the removal path. |
| `consumeTileEntities` | false | Explicitly allow destroying machines/containers and their contents. |
| `protectedBlocks` | chest, ender chest, enchanting table | Registry-name blacklist. |
| `consumeProtectedBlocks` | false | Explicitly override blacklist and block-level `canEntityDestroy` vetoes. Negative hardness, bedrock, command blocks and portal infrastructure always remain protected. |
| `skullAttackTicks` | 80 | Base cooldown after a volley. Each later phase subtracts one eighth of the base, to a minimum of 40 ticks. Up to three heads fire once each, with a 10-tick windup per shot. |
| `skullAttackRange` | 96 | Maximum target distance in blocks from both the Storm and the firing mouth. Accepts 8–96. |
| `skullExplosionStrength` | 2 | Ordinary area attack strength (0–8), increased by phase. Terrain damage shares the normal processing budget and protections. |
| `entityQueryBudget` | 512 | Entries examined per 20-tick head/debris search (64–4096); at most 64 candidates retained. Tentacles use a separate complete census within 96 blocks, refreshed every 20 ticks. Player pursuit uses the dimension’s player list and existing sampled trails without a distance or visibility cutoff. |
| `debrisPerTick` | 4 | Maximum consumed-block visual records per encounter per tick (0–16), batched every five ticks. No physical debris is spawned on the server. |
| `maxClientDebris` | 128 | Client-local active 3D block debris cap across all encounters (0–512). Growth, particle quality and distance control visual density independently of actual consumption. Six metadata-aware faces share the vanilla terrain-atlas particle batch; unsupported block models use textured cube fragments. |

Physical size, damage and reach increase with mass but remain capped. Maximum boss health respects Forge 1.7.10's native 1024 health attribute limit. Heads and tentacles forward damage into that single root health pool. All targeting, pulling, consumption, damage and terrain mutation run on the server thread. Actual-removal debris is sampled independently of terrain throughput and expires after its bounded lift, upper-body hover/corruption and absorption animation (88–112 client ticks, or 180–220 for Stage D). Cleared column ceilings are cached between visits; periodic surface rediscovery catches rebuilt and previously protected structures. Scan cursors restart safely on reload; saved mass and queued impacts retain their existing formats. Skulls have a 160-world-tick lifetime and a hard cap of 24 per encounter; root-owned expiry also removes skulls suspended by vanilla's chunk-boundary tick rules. Skull launches retain a loaded-chunk margin. Flight tickets load only the immediate local area as the Storm advances; trails and terrain consumption never load remote destination chunks. If Forge denies a ticket, the Storm waits at the loaded boundary with its destination retained. Runtime entity IDs are not persisted as ownership; components save parent/encounter UUIDs and resolve them without loading chunks.

Every Storm follows the nearest connected, living Survival/Adventure player in its dimension, using the existing 20-tick sampled movement trails. A challenger must be four blocks or 5% closer to replace a valid target. New locks join the nearest trail segment toward the player instead of replaying the entire old route. Line-of-sight loss and distance beyond attack range do not cancel pursuit. Exhausted or expired routes fall back to the player’s current position. When no eligible player remains, saved trails are retained for reconnection but idle wandering owns flight. Random destinations favor the current heading, stay within loaded routes and use sampled terrain heights to climb before moving into hills. Unknown terrain under an overhanging mantle is not force-loaded. Local mobs remain attack targets without owning navigation; consumption, tentacles and destruction continue while wandering. A valid player immediately interrupts wandering without changing growth or other saved encounter state. Creative, invulnerable, fake and nonphysical players are excluded from pursuit. Without an available flight ticket, idle movement depends on ordinary entity ticking and loaded chunks.

Root and attachment distance checks use the same stage-scaled visibility policy, independent of their gameplay hitboxes. Moved attachments update native chunk membership even when their own boundary tick is suspended. Their native observers are reconciled every 20 ticks, removing watchers when their chunks leave view and allowing fresh spawn packets on re-entry. Conservative render bounds include raised and attacking arms, heads and Stage D's vortex even when the root is outside the view. Existing Stage D mesh/arm detail levels, component culling and distance-reduced vortex batches remain active; nearby particles and beam lighting keep their existing distance limits. Parts outside watched or loaded chunks can still be unavailable under normal Minecraft tracking rules.

Boss sound cues use server-sent positional playback out to 768 blocks with gradual client-side attenuation. Clips are finite and duplicate cues are suppressed. Flaming skulls use the vanilla skull mesh and texture; impacts apply fire damage and six seconds of ignition, with protected terrain removal and nearby ignition processed through the shared budget. Purple beam illumination is a fading client-side surface projection along the beam ray, with no persistent world lighting changes.

Tentacles visibly reach, whip, grab, crush and slam using server-controlled poses. They prioritize intruders inside the mantle to defend the Command Block. Strikes can consume obsidian through the existing terrain queue, subject to the same protections, configuration and work budget as other Storm terrain damage. The big Devourer's three rear curls also have tracked gameplay contacts. Tentacles emerge over 60 ticks; sustained damage can sever an arm and release its grip. After the Storm consumes another 120 mass, that arm regrows over 60 ticks. Arm damage and regrowth survive saves; transient grabs release on reload. Consumed material also repairs the Storm's body health, allowing its existing damaged form to recover.

The implementation uses [The Engender Mod's Wither Storm sources](https://github.com/Mrbt0907/The-Engender-Mod/tree/main/src/main/java/net/minecraft/AgeOfMinecraft/entity/tier6) as a behavior reference. RNT supplies original code, model geometry, procedural texture and synthesized sounds. Recording player waypoints uses positions already available to the server.

## Sandworm

The surface settings in `entities.sandworm` in `hbm.cfg` support `/rntconfig reload`. The interior and combat settings below them are startup settings. Operator spawning remains available throughout the save. Existing explicit values for `naturalSpawning` and `naturalSpawnInterval` carry over, including the old generated `false` and `24000` values. The world keeps Alien Steel acquisition, active encounter records and cooldown history when settings change.

| Settings | Defaults | Behavior |
| --- | --- | --- |
| `naturalSpawning` | true | Enable new natural surface encounters. |
| `requireAlienSteel` | true | Require the world-wide Alien Steel milestone for new natural encounters and departures to Sirocco. |
| `restrictNaturalToExtrasolar` | true | Setting false additionally allows Overworld desert encounters. |
| `movementDetection` | true | Movement builds encounter activity faster and makes players easier for a worm to detect. Sneaking reduces the effect. |
| `planetaryStructures` | true | Generate expedition sites and emergence scars in new Sirocco terrain with world structures enabled. |
| `maxActivePerDimension` | 1 | Count active loaded and unloaded encounters before natural spawning. Range 1–64. |
| `encounterCooldownTicks` | 48000 | Minimum time between successful natural spawns per dimension. Range 0–24000000 ticks. |
| `arrivalGraceTicks` | 6000 | Grace for login, respawn or arrival. A rocket landing keeps its passenger protected and resets the timer while mounted. Range 0–24000000 ticks. |
| `naturalSpawnInterval` | 200 | Time between surface encounter checks. Range 20–24000000 ticks. |
| `17_dims.17.16_siroccoDimension` | 109 | Startup-only surface ID. Choose an unused ID before creating the planet and keep it for the save. |
| `dimensionID` | -38 | Startup-only interior ID. A conflict fails startup with a diagnostic. Keep this ID for the lifetime of a save. Interior terrain uses `DIM_RNT_Sandworm`. |
| `maxActiveEncounters` | 8 | Saved unloaded and generating encounters count too; maximum 64. |
| `movementSpeed`, `targetRange`, `mouthRadius`, `swallowCreativePlayers` | 0.7, 128, 6, false | Server-controlled movement, attraction and mouth swallowing. Eleven connected native multipart components share one entity registration. No segment entities or chunk tickets. |
| `returnSwallowCooldownTicks` | 200 | Saved grace after returning or respawning, giving players time to move away from the original mouth. |
| `brainHealth`, `brainDamage`, `brainAttackTicks` | 200, 10, 100 | Stationary Brain, radial bursts of 12–20 energy shots. Allied living Sparks within ten horizontal/five vertical blocks restore its shield. |
| `sparkWaveTicks`, `sparkWaveMin`, `sparkWaveMax`, `maxSparksPerBrain` | 600, 3, 6, 24 | Initial and periodic Brain waves; inclusive wave size and local population cap. A saved encounter-wide cap of `maxSparksPerBrain + room count` also includes unloaded Sparks, preventing wandering waves from accumulating indefinitely. |
| `heartHealth`, `heartInvulnerabilityTicks` | 200, 100 | Wounds accelerate pumping and trigger temporary invulnerability and blood defense. |
| `sparkHealth`, `sparkDamage`, `sparkHealing`, `sparkEffectTicks`, `sparkBlindnessTicks` | 20, 10, 20, 20, 100 | Orange damage, green allied healing, blue knockback and purple blindness are server-owned. |
| `tickHealth`, `tickDamage`, `tickHealthGrowth`, `bloodGrowthTicks` | 40, 10, 0.2, 20 | Five growth increments add a fraction of base max health and heal fully; model and hitbox scale together. Health respects Forge's native 1024 limit. |
| `dungeonRows`, `dungeonBlocksPerTick`, `dungeonChunksPerTick` | 7, 512, 2 | Three rooms across, 21×10×21 per room. Rows and door/rotation data persist per encounter. Global generation/cleanup coordinate budget and construction chunk-load budget are shared across encounters. |
| `bloodDamage`, `acidDamage`, `gasDamage` | 10 each | Contact damage once per second; blood and acid slow players. Tumors release temporary acid and fully grown Ticks leave temporary blood when mobGriefing permits. |
| `cleanupDelayTicks`, `abandonedTicks` | 12000, 1728000 | Delayed bounded cleanup and empty encounter expiration. Saved offline occupants prevent both expiration and deletion. Persistence is always enabled for safe reconnects/restarts. |

The implementation uses [ModularBosses 1.8](https://github.com/gummby8/ModularBosses/tree/1.8) as a gameplay reference. All distributed Java, model geometry, textures, room schematics and synthesized heartbeat sounds are original RNT implementations; no ModularBosses code, models or resources are included and the mod is not a dependency. Bundled classic Alpha schematics use registry-name palettes, validated fixed dimensions, saved rotations and reciprocal door masks. A finite spanning tree connects every room and both organ chambers. Construction resumes from its saved cursor without rebuilding finished rooms. Return records and organ deaths are server-owned overworld saved data; only exterior pose and visual combat state are synchronized to clients.

## Story Mode boss progression

Category `entities.bossProgression` in `config/hbm.cfg`. All settings in this category support `/rntconfig reload`. Existing boss combat settings retain their own reload rules. Changing progression settings preserves recorded milestones and locations.

| Setting | Default | Behavior |
| --- | --- | --- |
| `enabled` | true | Enable the shared prerequisite gates, player survey and giant arena activation. With this off, the giants' opt-in legacy ambient spawn settings can take effect. |
| `requirePrecedingBoss` | true | Require the saved defeat of the previous enabled boss. |
| `enableStructures` | true | Reserve new giant arenas during chunk population. Partially generated arenas can finish. Existing cores remain usable if progression and the corresponding boss are enabled. This respects RTM's general structure switch and the vanilla map features flag when RTM is configured to follow it. |
| `locationRewards` | true | Allow survey journals as first-defeat loot. Players can use `/bossprogression next` either way. |
| `repeatEncounters` | false | Permit arena activation after a giant's world milestone has been recorded. Repeat kills keep normal drops. |
| `maximumActive` | 1 | World-wide simultaneous arena fights per giant, including unloaded fights (0–16). Zero pauses giant activation. Wither Storm and Colossus retain their existing caps. |
| `minimumSeparation` | 2048 | Minimum distance in blocks between new giant arena centers in the same dimension (128–65536). Existing sites are respected. Ocean Temples keep their own spacing setting. |
| `enderDragon` | true | Include the Dragon in the chain. Vanilla spawning is unaffected. |
| `witherStorm` | true | Enable ordinary Storm rituals in the chain. Also observes the existing survival summon setting. Challenge mode has its own control. |
| `prismarineColossus` | true | Enable ordinary Colossus activation in the chain. Also observes the existing Colossus enable setting. |
| `giantGhast`, `giantMagmaGolem`, `giantEnderman` | true | Independently enable each giant in the chain. The next encounter skips disabled predecessors. |

The giant arenas generate in new population windows, including before their milestones unlock. They occupy 64×64 placement footprints. The Nether Bastion and Basalt Crucible use fixed floor elevations with access shafts. Hollow Spires uses a raised Overworld court. Places with terrain already populated by an earlier save remain unmodified. Peaceful difficulty, a zero active cap or disabling all eligible structure generation can require operator intervention or a settings change to continue a survival run.

## Prismarine Colossus

Startup category `entities.prismarineColossus` in `hbm.cfg`.

| Settings | Defaults | Behavior |
| --- | --- | --- |
| `enabled`, `maxActivePerDimension` | true, 2 | Limit new encounters. Saved boss entities count even if dormant or unloaded. A temple statue occupies no slot until it awakens. Existing bosses remain loadable when disabled. |
| `requireWitherStormDefeat` | true | Require a recorded Wither Storm defeat for normal activation, including Ocean Temple cores, natural spawns and ordinary waking of dormant boss entities. Operator spawn and activate commands bypass the gate. |
| `generateOceanTemples` | true | Allow new temples during Overworld terrain population in suitable ocean biomes. Also respects RTM's `5.00_enableStructures` flag. |
| `oceanTempleMinSeparation` | 2048 | Minimum center-to-center distance in blocks (96–65536). New candidate sites are spaced in whole chunks and checked against saved temples. |
| `oceanTempleRarity` | 2 | A 1-in-N chance per grid cell to consider a new site (1–1024). The site must also pass biome and terrain-population checks. |
| `requireTempleInteraction` | true | Require a right-click on the Ocean Temple core. With false, a player within five blocks can also awaken it once the other requirements are met. |
| `health`, `attackDamage`, `attackCooldownTicks` | 600, 24, 65 | Native health cap 1024. Attacks have separate windup, contact and recovery windows. Romeo recovers faster; glitched cooldowns vary. |
| `movementSpeed`, `targetRange`, `modelScale` | 0.16, 64, 1 | Blocks per tick, blocks, and anatomy scale. Default height is 20 blocks. Scale (0.5–2) affects geometry, contact, reach and climbing and persists per entity. |
| `weakPointMultiplier`, `gauntletRequired`, `allowBodyDamage` | 8, true, false | Rear-facing animated symbol rectangle is vulnerable. Gauntlet melee finishes it; disable the requirement to use other weapons. Body hits deal 1% damage, capped at 2, and stop at one health unless body kills are enabled. Explosions/magic/fire cannot count as directed symbol hits. Void damage remains an administrative escape hatch. |
| `climbing`, `attacks`, `targetCreativePlayers` | true, true, false | Independent encounter controls. The glitched variant selects any nearby living target (apart from Colossi); normal forms prioritize survival players and attackers. Vanilla Creative invulnerability still applies. |
| `grabEscapePresses` | 5 | Distinct Sneak presses required to escape within 80 game ticks of hand contact. Accepted range is 1–16. |
| `terrainDestruction`, `blocksPerTick` | true, 32 | Swept limb contact, also gated by mobGriefing. The dimension-wide coordinate budget covers obstruction probes and destruction lookups, including air and protected blocks. Hard cap 256. Queued contacts expire after 100 ticks and do not load chunks or persist across reloads. Existing explicit config values are respected. |
| `protectedBlocks` | chests, ender chests, enchanting tables | Additional block registry names. Bedrock, negative-hardness blocks, portals, command blocks, liquids and all tile entities are always protected. Respect canEntityDestroy and Forge BreakEvent with the Minecraft fake player; claim mods must enforce their normal fake-player break rules. Drops are suppressed during removals. |
| `particleIntensity`, `soundVolume` | 12, 2 | Bounded local particles and existing Minecraft stone/golem/impact sounds. Client particle settings also apply. No decorative server fragment entities. |
| `naturalSpawning`, `proximityActivation` | false, false | Optional single loaded-ocean encounter attempt every 24000 ticks near a survival player. Optional waking of dormant boss entities within eight blocks. Ocean Temple generation and core interaction have separate settings. |
| `giantClock`, `clockChangesTime`, `permanentClockTime` | true, false, false | Romeo visibly raises a clock once. Time mutation requires explicit enablement. Normally restore the original time plus elapsed daylight progression after ten seconds, death or unload; preserve unrelated time commands. Keeping the shift requires a second explicit option. |

The Colossus can step up one block when its body has clearance and the elevated foot has support. Its gait follows horizontal distance and adjusts each foot to nearby terrain. During blocked pursuit it can punch a breakable obstruction that lies within the animated fist's reach. The server tracks attack timing, aim, arm choice, foot placement, grab escape progress and weak-point flare. Climb and escape inputs are validated on the server tick. Interrupted attacks reload in a stagger. A saved encounter ledger enforces admission across restarts. See [Colossus commands and survival controls](commands.md#rntcolossus).

Temple starts and completed placement slices are saved with the world. Disabling new temples or changing their spacing or rarity preserves existing sites and allows unfinished sites to complete as their chunks populate. Temples do not retrofit previously populated terrain. The entrance shafts use the standard Overworld waterline, and an awakened Colossus walks on the arena floor with its normal combat movement.

## Giant Ghast

Startup category `entities.giantGhast` in `config/hbm.cfg`. Each Giant Ghast has its own saved encounter. Its entity state and owned Ghasts survive ordinary saves and reloads. Projectiles expire after 180 world ticks and also count against the encounter cap while unloaded.

| Settings | Defaults | Behavior |
| --- | --- | --- |
| `health`, `fireballDamage` | 2,000 HP, 8 HP | Maximum health for new bosses and base direct projectile damage. Existing bosses retain their saved maximum health. Existing config values are honored. Attack type and difficulty scale projectile damage. |
| `attackRange`, `attackCooldownTicks` | 88 blocks, 54 ticks | Maximum acquisition and attack range. Attacks require line of sight. Recovery gets shorter in later phases. |
| `summonPhaseHealth`, `enragePhaseHealth` | 0.65, 0.30 | Fractions of maximum health that unlock summon waves and allow the boss to target retaliating summons, respectively. |
| `maxActiveFireballs`, `maxSummonedGhasts`, `summonCooldownTicks` | 32, 12, 480 ticks | Per-encounter limits and time between summon waves. Reflected and minion fireballs count toward the same projectile limit. |
| `weakPointStrikes` | 8 | Direct melee hits needed once the boss settles and the top core is exposed. The core accepts one strike per 10 ticks. |
| `bossGriefing`, `fireballExplosionBlockDamage` | false, false | Both settings and vanilla `mobGriefing` must be enabled for the encounter's explosions to break blocks. |
| `naturalSpawning` | false | Allows rare natural spawns in clear Nether terrain when Story Mode progression is off. |

Attack phases begin at 75%, 50%, 25%, and 10% health. Ordinary body hits deal 28% of normal damage, while direct reflected fireballs deal at least 12% of maximum health before the final phase. See [Giant Ghast commands](commands.md#rntgiantghast).

## Giant Magma Golem

Startup category `entities.magmaGolem` in `config/hbm.cfg`. The golem saves its health, phase, planted slam state, arm cooling and mining progress, TNT stagger, and final defeat state.

| Settings | Defaults | Behavior |
| --- | --- | --- |
| `health`, `meleeDamage`, `rangedDamage` | 600 HP, 24 HP, 12 HP | Maximum health for new bosses and base attack damage. |
| `movementSpeed`, `attackCooldownTicks` | 0.22 blocks per tick, 38 ticks | Base walking speed and attack recovery. Later phases move and recover faster. |
| `summonCooldownTicks`, `maxSummonedCubes` | 360 ticks, 8 | Base wave delay and per-boss cap. Set the cap to zero to disable summons. |
| `waterCoolingTicks`, `armDurability` | 20 ticks, 24 | Cumulative water contact needed per arm and mining work per cooled arm. Better pickaxes remove more work per hit. |
| `bossGriefing` | true | Terrain damage and ignition also require vanilla `mobGriefing`. |
| `naturalSpawning` | false | Allows rare natural spawns in clear Overworld plains and deserts when Story Mode progression is off. |

Combat changes at 70% and below 35% health. Lethal damage or the cooled arms, TNT, and water sequence can end the fight. See [Giant Magma Golem commands](commands.md#rntmagmagolem).

## Cloverfield

Startup category `entities.cloverfield` in `config/hbm.cfg`. Restart the game/server for configuration changes. The server controls creature behavior, injury, contact damage, parasite spawning and emergence. Client render distance is also limited by server tracking and the loaded chunk view.

| Key | Default | Behavior |
| --- | --- | --- |
| `naturalSpawning` | true | Enables rare natural ocean emergence. Manual summon commands and creative spawn eggs are independent of this switch. |
| `emergenceChance` | 1200 | One-in-N chance per loaded dimension and minute, subject to a suitable loaded ocean location and player availability. |
| `dimensions` | 0 | List of dimension IDs eligible for natural emergence. |
| `scale` | 1.0 | Approximately 76 blocks at full standing height; range 0.15–1.5 times nominal size. |
| `health` | 1024 HP | Displayed maximum health, subject to the native 1.7.10 attribute limit. |
| `attackDamage` | 48 HP | Base physical attack damage. |
| `conventionalResistance` | 0.90 | Fraction of conventional damage resisted. Accumulated conventional damage can cause temporary collapse. |
| `incapacitationThreshold` | 400 | Accumulated temporary injury needed to trigger collapse. |
| `incapacitationTicks` | 1200 | Ticks before recovery begins (60 seconds at 20 TPS). |
| `recoveryPerTick` | 0.35 | Temporary injury recovered per quiet tick. |
| `nuclearDestructionThreshold` | 10000 | Fictional detonation exposure score required from one qualifying nuclear hit for irreversible death. Ordinary injury is independent of this threshold. |
| `terrainDestruction` | true | Enables body-component contact damage to eligible terrain when `mobGriefing` is enabled. Tile entities, bedrock and protected blocks are excluded, and cancellable Forge break events govern removal. |
| `blocksPerTick` | 160 | Shared per-dimension contact-block examination budget (0–2048). Zero disables contact processing. |
| `protectedBlocks` | minecraft:obsidian | Additional protected block registry names. |
| `parasiteSpawning` | true | Enables shedding of Human-Scale Parasites. |
| `maximumParasites` | 24 | Maximum number of living associated parasites per Clover, including unloaded survivors. |
| `parasiteIllness` | true | Enables the fictional progressive condition caused by a confirmed parasite bite wound. |
| `parasiteIllnessSeconds` | 180 | Duration to terminal illness for a newly infected host, in simulation seconds (20 loaded ticks per second). Saved infections retain their duration. |
| `parasiteMilkTreatment` | false | Whether milk can clear the bite condition. |
| `soundVolume` | 1.0 | Creature sound volume multiplier (0–4). |
| `cameraShake` | true | Enables distance-dependent physical impact shake cues. |
| `renderDistance` | 384 | Maximum creature rendering/tracking range setting in blocks (96–768). |
| `animationDetail` | 1.0 | Secondary client animation and geometry detail (0.25–1.0). |

Natural emergence requires `doMobSpawning` and looks for a loaded ocean near a sampled living non-Creative player. A pending encounter and active natural creature identity are saved per dimension. Players can independently disable the render-only camera impulse with `CLOVER_CAMERA_SHAKE` in their client configuration. See [Cloverfield lore and gameplay](gameplay/cloverfield.md), [Cloverfield commands](commands.md#rntclover).

## Recommended server workflow

1. Start a new server once to generate all configs.
2. Stop the server.
3. Configure `hbm.cfg` worldgen, dimension IDs, 528/LBS mode, nukes, radiation, and mob systems.
4. Start a temporary world to generate JSON templates.
5. Edit recipes, fluid traits, fallout, item pools, and custom machines as needed.
6. Test with representative players and machines.
7. Back up the final config set before opening the long-term world.

## Giant Enderman

Startup category `entities.giantenderman` in `config/hbm.cfg`.

| Setting | Default | Effect |
| --- | --- | --- |
| `maximumHealth` | 1000 | Maximum HP for new bosses, up to the Forge 1.7.10 limit of 1024. Saved bosses retain their saved attribute. |
| `attackDamageMultiplier` | 1 | Scales combat damage. A player held in a grab retains at least one HP from the bites. |
| `detectionRange`, `movementSpeed` | 96 blocks, 0.26 blocks/tick | Target range and stalking speed. Pursuit speeds up as health falls. |
| `teleportCooldownTicks` | 160 | Base interval between teleports. Later phases shorten it. |
| `terrainDestruction`, `terrainDestructionRadius` | true, 5 blocks | Control the maximum size of terrain contacts. The boss also observes `mobGriefing`, spawn and Forge break protection, and the Colossus block protection list. |
| `terrainBudgetPerTick` | 24 | Shared limit on terrain coordinates examined per dimension each tick. |
| `naturalSpawning` | false | Allows rare neutral encounters near players in the End when Story Mode progression is off. |
| `bossCombat` | true | Enables combat with other hostile bosses and the Prismarine Colossus duel. |
| `playerGrabbing` | true | Allows player grabs. Small mobs remain eligible when disabled. |

Health, phase, target memory and cooldowns survive saving. Reloaded encounters resume from recovery, releasing held victims and discarding temporary terrain formations. See [Giant Enderman commands](commands.md#rntgiantenderman).

## The Wretch

Runtime category `entities.gemini.wretch` in `config/hbm.cfg`. Natural encounters require active Phase 4 and the Wretch species switch. The mature model, original sounds, saved health and camp identities are retained. Assimilation is the principal capture outcome; livestock healing and health thresholds are optional gameplay adaptations.

| Setting | Default | Effect |
| --- | --- | --- |
| `enabled` | true | Enables natural camps and behavior. Disabled/locked saved bosses remain dormant; manual eggs retain their existing bypass. |
| `maxLoaded` | 1 | Loaded natural admission cap, 0�16. Saved encounters are retained and eggs bypass admission caps. |
| `health` | 900 HP | New-boss health, 100�1024. Existing saved attributes are retained. |
| `campChance` | 256 | Legacy initial pacing input when the camp interval is absent: 256 maps to 300 seconds, scaled proportionally and clamped to 60�86400. Zero still disables automatic camps. |
| `worldgen.structures.wretchcamp.intervalSeconds` | 300 | Active seconds between successful automatic camps (60�86400). First eligible attempt within 20 seconds; failures retry after 60 seconds. |
| `campMinDistance` / `campMaxDistance` | 80 / 160 | Preferred minimum and maximum camp-center distance from a living player of any game mode (64-512 each; maximum raised to minimum). Closer loaded centers may be used if the configured annulus cannot fit. |
| `campSpacing` | 256 | Minimum camp-center spacing (208�1024 blocks), keeping even diagonal large settlements separate. |
| `campLimit` | 256 | Lifetime completed-camp limit (0�256) per dimension; zero pauses new camps while retaining existing structures and residents. |
| `multipleNaturalWretches` | false | Gameplay option rather than confirmed canon. False allows one lifetime natural boss reservation per world. Existing saved bosses remain when limits are lowered. |
| `naturalWretchLimit` | 4 | Lifetime limit, 1�16, used only with multiple natural Wretches enabled. Defeated reservations still count, preventing replacement spawning. Eggs do not consume lifetime camp reservations. |
| `detectionRange` / `hearingRange` | 96 / 128 blocks | Visual range (32�160) and maximum disturbance range (32�192). Footsteps are limited to 32, work to 72 and combat to 96 blocks. Solid walls occlude vision; glass transmits sight but blocks physical attacks. |
| `territoryRadius` | 128 blocks | Patrol and pursuit radius (48�256) around the existing saved camp/egg origin. No forced loading. |
| `wakeThreshold` | 12 | Attention required to awaken (2�100). Sneaking is quieter; groups, work, combat and explosions contribute progressively more attention. |
| `quietSeconds` | 240 | Quiet loaded seconds before returning and sleeping (60�3600). An unreachable home eventually permits sleeping in place; no teleportation. |
| `memorySeconds` / `searchSeconds` | 120 / 60 | Loaded target-memory lifetime (20�600) and search budget without useful information (10�300). No offline catch-up or live tracking of hidden players. |
| `stalkMinSeconds` / `stalkMaxSeconds` | 20 / 60 | Inclusive unprovoked stalking interval bounds. Minimum 5�300, maximum 5�600 seconds, effective maximum at least the minimum. Direct provocation can escalate after awakening finishes. |
| `stalkSpeed` / `huntSpeed` / `chargeSpeed` | 0.055 / 0.24 / 0.48 | Configured blocks per tick before native collision resolution. Speed follows behavior, with acceleration and bounded turning; health modifiers apply only when explicitly enabled. |
| `terrainDestruction` | true | Master permission for animated hand strikes and pursuit foot stomps against eligible obstructions, including foliage supporting a trapped Wretch. Removal requires actual animated hand or foot contact. Includes manual Wretches inside their saved territory. Also requires `mobGriefing`, mining permission and Forge break approval. |
| `playerStructureDamage` | false | Separate explicit permission for player construction. Recorded placement columns, unknown constructed blocks and chunks without generation provenance are protected by default; claims and tile entities remain protected even when enabled. |
| `generatedStructureDamage` | true | Allows suitable blocks in verified vanilla village building components in newly populated, provenance-tracked chunks. Recorded player placements override this. Existing/unknown construction remains protected. |
| `blocksPerStrike` / `blocksPerTick` | 4 / 2 | Maximum removals per strike (0�16) and per Wretch tick (1�4). Candidate examination is independently bounded; zero per strike disables removal. |
| `assimilation` | true | Captured adult humanoids can be pulled into the organism after an escape window. False restores the grab/throw outcome. |
| `livestockFeeding` | false | Optional livestock feeding and legacy healing, after a confirmed eligible kill. Never takes priority over a human encounter. |
| `healthBasedAggression` | false | Optional 65%/30% health modifiers to attack selection, damage and recovery; no visual transformation. |
| `ambientVoiceSeconds` | 45 | Ambient human-like voice interval, randomized from this minimum to three times it; 0 disables ambient voices. Action sounds retain their own cooldowns. |

New camps occupy varied 80x80, 112x112 or 144x144 envelopes, with 6-12 main components, 8-16 smaller components and connected graded roads. Separate pads, access alcoves and a broken perimeter preserve intervening terrain. Initial Wood Crawler/Fake Person targets total 8/10/14 for these sizes, in addition to the existing Wretch reservation. Existing species/global caps and admission settings can defer or prevent these finite residents; their saved slots never replenish after death or despawn. Camp scheduling searches loaded terrain in any biome around living Creative/Survival/Adventure players; it does not require new chunk population. Larger layouts fall back to 80x80 when necessary to fit loaded chunks. Countdown/failure persistence, phase changes and live reload follow the nest rules above; camps additionally require `doMobSpawning`. The default Wretch lifetime limit still permits only one natural Wretch, independently of the number of camps. Camp dimensions, component elevations, roads, initial-slot states and resumable block journals use the existing dimension-specific camp save. Both natural and debug camps build through bounded server ticks, reserving records before block placement; unfinished/failed records remain visible through locate/list. Stalled unfinished jobs retain their footprints but release active construction and natural capacity until progress resumes. Existing small camps are retained until explicitly regenerated through /gemini camp spawn.

The server controls dormant, awakening, wandering, investigating, stalking, watching, approaching, hunting, charging, ambushing, breaching, grabbing, assimilating, searching, recovering and returning states. Awakening lasts 60 ticks and prevents attacks. Watching and concealed repositioning normally precede hunting; looking at the creature can make it pause or approach instead of forcing a retreat. Charges commit to a bounded route rather than instantly turning with the player. Remembered positions and estimated escape directions guide searches when sight is lost. Creative/invulnerable/noclip spectators are excluded; Forge 1.7.10 has no native spectator game mode.

Walking routes use collision shapes beneath the full 3.2-block foot envelope, including stairs and slabs, and sample intermediate ground elevations between nodes. Consecutive ordinary one-block rises use native stepping with up to 1.1 blocks of clearance per step; downhill movement retains gravity. Raised torso and leg sweeps must clear the actual rise, horizontal advance and settling path. Walking searches and retries precede aimed breaches, so a usable hill route is not interrupted to destroy its steps. Movement diagnostics additionally include current/destination/support elevation and requested versus actual displacement, distinguishing feet, leg, torso, elevation and unloaded-terrain failures from destruction-policy rejections. No movement configuration or save migration is required.

Active pursuit escalates after 90 server ticks (4.5 seconds) without meaningful progress. Each prey memory retains its own failure clock across stalking, hunting, searching and structural-attack recovery; intentional watching, planted ambushes and combat do not consume that clock. Progress requires actual three-dimensional displacement plus improved articulated reach or advancement along a valid walking route. The Wretch tries direct attacks, ordinary stepping, deliberate climbs up to three blocks, clearance-tested vaults over obstacles up to five blocks, a short alternate surface route, then animated structural strikes. Traversal uses one upward impulse and normal gravity, checks the complete foot/leg/torso trajectory and supported landing, and rechecks changing terrain without requesting chunks. Failed takeoff/landing pairs and walking nodes receive temporary exclusions. Successful landings or meaningful walking progress end escalation; removing blocks alone does not restart the clock. Protected terrain retains the alternate-route option. Traversal state and the existing arms/legs animate together on matching client/server builds; live traversal and failure clocks are transient across reloads.

Occupied structures require player-associated activity, constructed walls on at least three sides, a constructed roof and a floor. The Wretch can circle them, watch, tap windows, scratch walls and reach roof edges before a provoked breach. These gestures do not themselves remove blocks. Actual strikes remove only eligible blocks intersecting the shared hand/finger geometry, incrementally and within the configured budgets. During pursuit, the route planner can consider eligible tree blocks in the short foot, leg and lower-torso corridor as removable routes. Physical movement continues to collide until articulated foot contact removes the obstruction. A leading leg lifts through contact-cleared foliage, steps above the selected column and stomps down; successive steps clear larger trunks. The foot withdraws along its approach when its removal quota or a protection stops clearance. Checks remain bounded to the movement corridor and loaded terrain, with no recursive tree scans. Foot contacts share the hand-strike destruction policy and per-strike/per-tick budgets, produce impact sounds and block debris, and invalidate navigation after removal. Ordinary low steps and uneven-terrain movement remain native. Taller or protected obstructions retain route avoidance, vaults and aimed hand breaches. Ordinary ground support remains intact. The same terrain/construction permissions and per-tick/per-strike budgets apply; zero `blocksPerStrike` disables removal. Small footsteps and debris do not grant vision through a building. Palm/finger contact is required for capture; swipes and slams also validate actual limb contact rather than a broad invisible damage region.

Navigation respects physical leaf collisions, prefers clear direct surface routes and ordinary ground beneath canopies, tries alternate loaded local routes after repeated collisions or lack of actual displacement, and recalculates after removing obstructions. Failed strikes and protected blocks are remembered by block state rather than suppressing all breaches. `/gemini debug true` reports prolonged movement failure with entity/target coordinates, navigation/attack state, path failures, displacement, collision source, obstruction and destruction rejection, throttled to at most one report per ten seconds. Hunting retains remembered prey during recovery and brief loss of sight rather than switching to ambushing because a route fails. Native foot stepping/gravity and separate raised-torso/leg clearance remain authoritative. Solid trunks, walls, fences and terrain can be cleared when permitted; protected construction remains protected. Grabs bend and twist the torso about the hips, lower the head and shoulders and extend the unchanged arm bones toward the prey's collision box. Ground-side repositioning supports elevated prey; clear articulated arm paths and actual animated palm/finger contact are required. The full 3.2-by-20-block entity envelope is retained for tracking/rendering, with damage targeting on the anatomical parts. Dormant creatures remain present and damageable while their activity gate is open.

Camps retain torn shelters, broken benches and a cold fire ring, with a few disturbed gravel patches and fallen logs as environmental evidence. Existing camps are not rebuilt. Automatic generation obeys `campLimit` (default 256); saved camp identities, configured spacing and defeat state are preserved. Waiting camps pause at admission limits, and defeated/removed camp bosses are not automatically respawned. Neither encounters nor investigations acquire chunk tickets.

Vanilla-style spawn eggs are available in the Miscellaneous creative tab for Woodcrawler, Fake Person, Nature's Mockery, Underground Gardener, Ocean Gardener and The Wretch. In `MARS`, eggs require the shared milestone. `IMMEDIATE` and `DISABLED` allow manual eggs without travel. Manually initialized creatures bypass later invasion phases, the master switch, natural spawn weights, and population admission caps, including after saving and reloading. They can act outside the Overworld; Peaceful difficulty still prevents hostile activity. Egg-spawned Underground Gardeners also activate above ground when their body and limbs have sufficient clearance; Ocean Gardeners can act on land and underwater. An egg-spawned Wretch saves its spawn position as its territory without creating a camp reservation; the same contact-limited destruction settings apply inside that saved territory. Natural spawning, invasions, environmental spread and disease progression retain their existing world/configuration gates; using an egg does not unlock them. Manual creatures count toward population totals for subsequent natural admissions.

The Wretch uses raised arms and sound cues before attacks, then short recovery periods. After a hand-contact grab, it holds for 36 ticks, pulls for 60 ticks, then encloses the live victim in tissue and roots for 100 ticks. Sneak for 12 consecutive ticks at any point to escape; a successful arm hit of at least 5 damage or 12 accumulated health damage during a capture interrupts it. Invalid targets, blocked attachment paths, death, logout, dimension changes and unloading release captures. Escaped victims receive 10 seconds of grab immunity and protection from their next landing during that interval. Player inventories, drops, respawning and `keepInventory` remain owned by ordinary cancelable Minecraft damage/death. The Wretch never copies a victim inventory or manually deletes a live victim. A canceled or resisted lethal attempt releases the survivor.

One Wretch holds at most one live victim. Adult vanilla villagers are the preferred persistent non-player prey; compatible `EntityLiving` humanoids can opt in with Forge entity data `WretchHumanoid=true` (width at most 1.1, height at most 2.6). Bosses, Gemini creatures, invulnerable entities, mounts, leashed mobs and `WretchProtected=true` entities are excluded. Player detection keeps Creative/invulnerability protections. Up to 12 distinct victim UUID/appearance records add varied fused faces, arms, hands, torsos and tissue to the mature model. The seven pre-existing grafts remain; the body/hitbox never grows without bound. Records contain no entity, inventory, skin download or private player profile. Re-assimilating the same player does not add a second record to that Wretch.

Root enclosure at assimilation tick 40 provides one possible exposure event, using the existing player/mob transmission chance and `GeminiInfections.exposeContact`. It respects Deep Root enablement, susceptible-host rules, invasion phase, activation, and duplicate-exposure checks. Ordinary swipes, slams and proximity do not infect. A survivor may develop the existing disease; assimilation itself never converts a victim into Nature's Mockery. A currently held host cannot be replaced by terminal Mockery conversion, but disease progression continues normally and conversion becomes eligible again after release. The Barry Johnson connection informs this possible exposure, not a rule that every survivor is infected.

Optional livestock feeding heals only after a confirmed kill of an eligible adult vanilla cow, mooshroom, pig, sheep or chicken; named, leashed, breeding and saddled animals are excluded. Other mods can veto normal damage/death or mark an animal's Forge entity data `WretchProtected=true`. Livestock feeding is disabled by default and cannot interrupt stalking or hunting.

`WretchBrain` NBT stores the encounter state, loaded-time budgets, aggression, disturbances and up to eight UUID/position memories. `WretchRemains` stores completed visual records separately. Neither stores a live victim or resumes a captive restraint. Reloading clears live targets, attacks, captures and routes; memories can drive a bounded search after loading. Older saves enter dormancy without changing health, position, origin or camp UUID. Disabling activity pauses the controller; resuming active encounters includes awakening before combat.

`GeminiWretchCamps` retains the existing camp records and adds dimension-specific placement-column protection and new-chunk provenance. Placement tracking is conservative and permanent, with a limit of 8,192 tracked chunks per dimension; overflow protects all uncertain terrain while player-structure damage is disabled. Provenance records cap at 32,768 new Overworld chunks; untracked/older chunks remain protected by default, including natural-looking blocks, because historical player placement cannot be reconstructed. Explicit `playerStructureDamage=true` is required there; existing camp protection columns and Forge claims still apply where relevant. Tile entities, unbreakable blocks and hard blocks remain excluded.
