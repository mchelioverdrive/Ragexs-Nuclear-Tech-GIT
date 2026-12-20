# Command catalog

Command names and usage keys are read from `CommandBase` implementations. Permission checks and side effects remain defined by each command's implementation. See the [player/admin command guide](../../../docs/commands.md).

| Command | Usage translation key | Source |
| --- | --- | --- |
| `/bossprogression` | `/bossprogression next \| status \| list \| unlock <boss> \| complete <boss> \| reset <boss> \| bypass <true\|false> \| locate <boss>` | [src/main/java/com/hbm/commands/CommandBossProgression.java:22](../../../src/main/java/com/hbm/commands/CommandBossProgression.java#L22) |
| `/dumpthreadsandcrashgame` | `/dumpthreadsandcrashgame [dump/crash]` | [src/main/java/com/hbm/commands/SuicideThreadDump.java:28](../../../src/main/java/com/hbm/commands/SuicideThreadDump.java#L28) |
| `/gemini` | `/gemini help\|status\|phase\|time\|nest\|camp\|iris\|lights\|harvest\|probe\|debug` | [src/main/java/com/hbm/commands/CommandGemini.java:32](../../../src/main/java/com/hbm/commands/CommandGemini.java#L32) |
| `/hbmbedrockdrop` | `/hbmbedrockdrop <add/remove/list/clear>` | [src/main/java/com/hbm/commands/CommandBedrockDrop.java:11](../../../src/main/java/com/hbm/commands/CommandBedrockDrop.java#L11) |
| `/ntmclient` | `/ntmclient help` | [src/main/java/com/hbm/commands/CommandReloadClient.java:29](../../../src/main/java/com/hbm/commands/CommandReloadClient.java#L29) |
| `/ntmdisease` | `/ntmdisease <inspect\|clear> <player\|entityId> [rabies\|deep_root\|farm disease ID] \| ` | [src/main/java/com/hbm/commands/CommandDisease.java:27](../../../src/main/java/com/hbm/commands/CommandDisease.java#L27) |
| `/ntmenablenukes` | `true/false` | [src/main/java/com/hbm/commands/CommandEnableNukes.java:16](../../../src/main/java/com/hbm/commands/CommandEnableNukes.java#L16) |
| `/ntmenableredstonegroundnukes` | `/ntmenableredstonegroundnukes <true\|false>` | [src/main/java/com/hbm/commands/CommandEnableRedstoneGroundNukes.java:16](../../../src/main/java/com/hbm/commands/CommandEnableRedstoneGroundNukes.java#L16) |
| `/ntmloadchunk` | `/ntmloadchunk <x> <z>` | [src/main/java/com/hbm/commands/CommandDebugChunkLoad.java:18](../../../src/main/java/com/hbm/commands/CommandDebugChunkLoad.java#L18) |
| `/ntmmachinestats` | `/ntmmachinestats` | [src/main/java/com/hbm/commands/CommandMachineStats.java:12](../../../src/main/java/com/hbm/commands/CommandMachineStats.java#L12) |
| `/ntmpowerstats` | `/ntmpowerstats` | [src/main/java/com/hbm/commands/CommandPowerNetStats.java:11](../../../src/main/java/com/hbm/commands/CommandPowerNetStats.java#L11) |
| `/ntmrad` | `/ntmrad <set/clear>` | [src/main/java/com/hbm/commands/CommandRadiation.java:13](../../../src/main/java/com/hbm/commands/CommandRadiation.java#L13) |
| `/ntmreload` | `/ntmreload` | [src/main/java/com/hbm/commands/CommandReloadRecipes.java:15](../../../src/main/java/com/hbm/commands/CommandReloadRecipes.java#L15) |
| `/ntmsatellites` | `not statically declared` | [src/main/java/com/hbm/commands/CommandSatellites.java:22](../../../src/main/java/com/hbm/commands/CommandSatellites.java#L22) |
| `/ntmstations` | `not statically declared` | [src/main/java/com/hbm/commands/CommandStations.java:33](../../../src/main/java/com/hbm/commands/CommandStations.java#L33) |
| `/rntachievement` | `/rntachievement list \| /rntachievement unlock <player> <achievementId>` | [src/main/java/com/hbm/commands/CommandRNTAchievement.java:21](../../../src/main/java/com/hbm/commands/CommandRNTAchievement.java#L21) |
| `/rntcolossus` | `/rntcolossus spawn [active\|dormant\|admin\|glitched] [x y z] \| activate <entityID> \| remove <entityID>` | [src/main/java/com/hbm/commands/CommandColossus.java:18](../../../src/main/java/com/hbm/commands/CommandColossus.java#L18) |
| `/rntconfig` | `/rntconfig reload` | [src/main/java/com/hbm/commands/CommandRNTConfig.java:14](../../../src/main/java/com/hbm/commands/CommandRNTConfig.java#L14) |
| `/rntgiantenderman` | `/rntgiantenderman spawn [x y z]` | [src/main/java/com/hbm/commands/CommandGiantEnderman.java:17](../../../src/main/java/com/hbm/commands/CommandGiantEnderman.java#L17) |
| `/rntgiantghast` | `/rntgiantghast spawn [x y z] \| kill` | [src/main/java/com/hbm/commands/CommandGiantGhast.java:18](../../../src/main/java/com/hbm/commands/CommandGiantGhast.java#L18) |
| `/rntmagmagolem` | `/rntmagmagolem spawn [x y z]` | [src/main/java/com/hbm/commands/CommandMagmaGolem.java:17](../../../src/main/java/com/hbm/commands/CommandMagmaGolem.java#L17) |
| `/rntsandworm` | `/rntsandworm spawn [worm\|brain\|heart\|tick\|orange\|blue\|green\|purple] [x y z] \| list \| inspect <UUID> \| remove <UUID>` | [src/main/java/com/hbm/commands/CommandSandworm.java:19](../../../src/main/java/com/hbm/commands/CommandSandworm.java#L19) |
| `/rntwitherstorm` | `/rntwitherstorm spawn [command\|storm] [x y z] \| list \| inspect <entityID\|UUID> \| growth <entityID\|UUID> <mass> \| remove <entityID\|UUID> \| challenge <true\|false\|status>` | [src/main/java/com/hbm/commands/CommandWitherStorm.java:21](../../../src/main/java/com/hbm/commands/CommandWitherStorm.java#L21) |
| `/underworld` | `commands.underworld.usage` | [src/main/java/com/hbm/world/underworld/CommandUnderworld.java:30](../../../src/main/java/com/hbm/world/underworld/CommandUnderworld.java#L30) |
| `/visitedmars` | `/visitedmars [true\|false]` | [src/main/java/com/hbm/commands/CommandVisitedMars.java:18](../../../src/main/java/com/hbm/commands/CommandVisitedMars.java#L18) |
| `/witherstormbypass` | `/witherstormbypass [true\|false]` | [src/main/java/com/hbm/commands/CommandWitherStormBypass.java:11](../../../src/main/java/com/hbm/commands/CommandWitherStormBypass.java#L11) |
