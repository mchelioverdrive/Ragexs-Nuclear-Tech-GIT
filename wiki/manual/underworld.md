# Dante's Inferno: Underworld guide

This page describes the implemented Underworld route and source-backed mechanics. The Underworld is a custom Forge dimension with a fixed route spine, region-specific terrain, landmarks, NPCs, and checkpoints. Configuration and source determine whether it is enabled. No dedicated server or Survival playthrough was run while writing this page; operating details below are traced from source.

## Entry, inventory, and saved progress

By default the dimension is enabled as dimension `-39`, and ordinary transport is enabled. After a player dies outside the Underworld, the server schedules an Underworld landing when `transportOnDeath` is enabled and their execution ledger reaches the configured `executionThreshold` (default `100`). Selected special-judgment accounts can be sent directly to Judecca. Entry happens after native respawn handling, not as a replacement for the death itself. A dimension-ID collision prevents registration and must be fixed in `config/hbm.cfg`.

On successful entry the default `clearInventoryOnEntry=true` removes carried stacks, equipped armor, cursor contents, and experience. `clearInventoryOnEscape=true` does the same on departure. Open containers are closed while toss/drop hooks are suppressed so container contents are not spilled as a side effect. These options can be changed in the `underworld` category. The purge does not itself erase the player's UUID, execution ledger, or Underworld progress stored in player data. The Underworld supplies full food and cancels starvation damage; food is not required to avoid hunger starvation.

Underworld progression is server-owned per-player saved state: ferry crossings, unlocked and visited circles, checkpoint, judgment, guardian trials, escape state, and transit are retained. Death inside the dimension returns a player to a validated local checkpoint; if the checkpoint is obstructed, the server searches a safe regional landing and can restore a protected fallback checkpoint. The Greed debt ledger is separate world-saved data.

Sources: [UnderworldConfig](../../src/main/java/com/hbm/config/UnderworldConfig.java), [UnderworldEvents](../../src/main/java/com/hbm/world/underworld/UnderworldEvents.java), [UnderworldPossessions](../../src/main/java/com/hbm/world/underworld/UnderworldPossessions.java), [UnderworldProgress](../../src/main/java/com/hbm/world/underworld/UnderworldProgress.java), [UnderworldHunger](../../src/main/java/com/hbm/world/underworld/UnderworldHunger.java), [ExecutionLedger](../../src/main/java/com/hbm/world/underworld/ExecutionLedger.java).

## Regions and circles

The route data has nine circles. The regions in a circle can be separate travel areas; Dis is a transition city inside the Circle of Wrath, the tenth Bolgia is the end of Malebolge, and Cocytus has four concentric regions.

| Route / circle | Implemented region names |
| --- | --- |
| Acheron / arrival | Legacy shore, Acheron crossing, and the entrance to Limbo |
| 1 — Limbo | Limbo |
| 2 — Lust | Lust |
| 3 — Gluttony | Gluttony |
| 4 — Greed | Greed |
| 5 — Wrath | Wrath, Styx, and the City of Dis |
| 6 — Heresy | Heresy |
| 7 — Violence | Phlegethon, Wood of the Suicides, Burning Sand |
| 8 — Fraud | Malebolge, Bolgia 1 through Bolgia 10 |
| 9 — Treachery | Caina, Antenora, Ptolomea, Judecca / Cocytus |

`UnderworldRegion` stores fixed X ranges and gate coordinates; the Malebolge and Cocytus subregions are determined radially around their configured centers. Use `/underworld locate <landmark>` or `/underworld objective` for named positions and current objectives rather than relying on approximate coordinates. The Acheron and Styx ferries persist a player's passage state across travel.

Sources: [region map and landmarks](../../src/main/java/com/hbm/world/underworld/UnderworldRegion.java), [terrain generation](../../src/main/java/com/hbm/world/underworld/UnderworldTerrain.java), [ferries](../../src/main/java/com/hbm/world/underworld/UnderworldFerry.java), [progression](../../src/main/java/com/hbm/world/underworld/UnderworldProgress.java).

## Progression and equipment-free methods

Normal transport arrives at Acheron. Crossing with Charon unlocks Limbo; Minos judges the player there. The default Minos sentence is Lust, while the configured execution-count rule can assign Violence outer. The Styx ferry crossing unlocks Dis. Subsequent gates and NPC passages unlock the next areas; the per-player permissions still apply even where a physical gate is open. Interact with the route gates/NPCs indicated by the objective, and avoid leaving the marked route: unauthorized travel is relocated to a safe checkpoint.

Four route trials are associated with mandatory progression: Cerberus in Gluttony, Plutus in Greed, the Minotaur in Violence outer, and Malacoda in Bolgia 5. Their route logic includes non-combat completion methods:

- `progressionDifficulty=0` bypasses guardian trials.
- At the default `progressionDifficulty=1`, a player can fight, sneak across the marked road segment while grounded, unmounted, and continuously sneaking, or endure within the trial's ground-radius bounds for 160 consecutive ticks (8 seconds).
- At `progressionDifficulty=2`, fighting or the stealth route counts; endurance is disabled. Difficulty 2 additionally requires visiting all nine circles before the escape passage, unless special judgment applies.

The stealth route is checked by server movement/progression logic; armor, weapons, tools, food, and technological equipment are not checked as prerequisites for these trials. Survival hazards still exist, so use the road, checkpoints, and sheltered areas where the regional hazard logic allows. No runtime completion test was performed.

At Judecca, reaching or interacting with Lucifer sets the Lucifer passage trial. The actual escape interaction is at the marked escape landmark beneath Lucifer. With the default `requireLuciferEscape=true`, the legacy altar does not bypass this route; setting it false enables the legacy altar as an alternate exit. Escape returns the player to a verified bed/spawn landing in the Overworld.

Sources: [trial and escape logic](../../src/main/java/com/hbm/world/underworld/UnderworldProgress.java), [NPC interactions](../../src/main/java/com/hbm/world/underworld/UnderworldCreature.java), [exit and safe landing](../../src/main/java/com/hbm/world/underworld/UnderworldEvents.java).

## Circle 4: Greed and designated gold

Greed deposits are designated, non-breakable blocks generated at optional sites (default deposit density is 60%). A deposit starts with at most eight units of stock, and one take interaction gives at most four. If `greedPunishment=true`, taking any designated gold creates a UUID-owned, deposit-specific debt. Passage is denied outside Greed until that debt is repaid at the **same original deposit** with its matching stolen-gold token. Sneak-use can return one unit at a time; ordinary use returns the held matching stack. The route becomes available after all claims are cleared.

If a token is lost, the debt remains saved. At the original deposit, sneak-use it with an empty hand to recover a replacement token. This supports recovery after death or inventory loss; a different player's gold token or another deposit cannot satisfy the claim. The world-saved deposit and claim state is independent of the player's normal inventory.

Sources: [Greed claims and deposits](../../src/main/java/com/hbm/world/underworld/UnderworldGreed.java), [Greed passage restriction](../../src/main/java/com/hbm/world/underworld/UnderworldProgress.java).

## Hazards, atmosphere, and presentation

Regional environmental effects are implemented, not merely decorative. Examples include Lust wind, Gluttony exposure to freezing rain/hail away from shelter and road, Dis/Medusa, sewage/toxic-gas pools in selected Bolgias, fire, boiling liquids, and a fictional environmental infection in Bolgia 10. Shelter, road placement, and checkpoint proximity alter some exposures. Protection can help in some hazard checks but is not a route requirement. The route itself provides movement-based options; do not treat the list as an exhaustive immunity or safety guarantee.

Cocytus cold is atmospheric for players: the server hazard tick resets player temperature there rather than applying the ordinary cold buildup. Cocytus gusts, snow, and sound are client-side presentation. Camera shivering and the frost overlay are separate options under `underworld.cocytus`; wind sounds and particle density have their own settings. These rendering overlays do not change movement, aiming, or interaction.

Circle and recognizable location titles are sent after the server confirms a regional transition; the client renders them as a timed screen overlay and queues titles without pausing gameplay. Defaults show circle and location titles. `underworld.titles` controls their visibility, sound, scale, and fade/display timings.

Sources: [hazards](../../src/main/java/com/hbm/world/underworld/UnderworldHazards.java), [Cocytus atmosphere](../../src/main/java/com/hbm/world/underworld/CocytusAtmosphere.java), [title detection](../../src/main/java/com/hbm/world/underworld/UnderworldTitles.java), [title rendering](../../src/main/java/com/hbm/world/underworld/UnderworldTitleClient.java), [settings](../../src/main/java/com/hbm/config/UnderworldConfig.java).

## Commands and configuration

`/underworld objective` is the player-facing objective command. Administrative subcommands include entry/exit, selecting circles/rings/Bolgia/Cocytus, locating structures, spawning supported encounters, checking progress/execution counts, and clearing Greed debt. The command checks permission level 2 for administration; confined players have command and teleport restrictions. The source-built [command catalog](../generated/commands/index.md) and [command guide](../../docs/commands.md) list current names.

Important default settings: dimension enabled (`-39`), transport enabled (`100` executions), inventory and experience purged on both entry and escape, Greed punishment/deposits enabled, progression difficulty `1`, require Lucifer escape, and titles/atmosphere enabled. The `underworld.cocytus` category separates `cameraShivering` from `frostOverlay`. Review the generated file's comments and restart after changing dimension, biome, or terrain settings. See [configuration guide](../../docs/configuration.md).
