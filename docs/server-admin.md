# Server Administration Guide

This guide focuses on operating RNTM in multiplayer.

## Pre-launch checklist

Before opening a world to players:

- Confirm all players can run Minecraft 1.7.10, Java 8, Forge, and the same RNTM jar.
- Generate configs on a test server.
- Decide whether nuclear warfare is allowed (`2.0RTM` in `hbm.cfg`).
- Decide whether to use 528 mode or Less Bullshit Mode.
- Review ore, structure, meteor, mob, radiation, biome, and dimension settings before the first permanent world generation.
- Reserve dimension IDs if the pack has other dimension mods.
- Test the exact modpack on a copy before public launch.

## Suggested server rules

Because the mod can permanently damage terrain and player bases, publish rules for:

- Nuclear device use.
- Missile and explosive testing areas.
- Reactor construction near claims/spawn.
- Radioactive waste disposal.
- Pollution-heavy industry.
- Space station naming and ownership.
- Use of admin commands.

## Nuclear warfare controls

Startup/default control:

```text
config/hbm.cfg -> equipment -> weapons -> enableNuclearGameplay
```

Runtime controls:

```text
/ntmenablenukes false
/ntmenablenukes true
/ntmenablenukes schedule false 2026-06-09 22:00
```

Use runtime toggles for events or emergencies, but keep the config aligned with your intended default after restart.

## Radiation cleanup and incidents

Useful command:

```text
/ntmrad clear
/ntmrad set <amount>
```

The amount for `/ntmrad set` is the contamination strength in mSv/s at one block. The command places the deposit at the sender’s coordinates. `/ntmrad clear` removes deposited contamination in loaded chunks of the current world. Active blocks and accumulated personal dose remain subject to their own mechanics.

Older chunk or section radiation values migrate to approximate deposits when their chunks load. Those saves combined emissions and contamination into a single value. The migration retains the saved activity and lets it decay. The legacy PRISM switch selects the migration source when both Simple and PRISM values exist.

New waste tanks default to one placement attempt per 3,072 eligible chunks in `worldgen.structures.hazardous.wasteTank`. Existing configured spawn chances still apply.

Recommended incident workflow:

1. Stop players entering the area.
2. Make a backup if the world is still stable.
3. Inspect the area in creative/admin mode.
4. Decide whether to clean, rollback, or quarantine.
5. Use `/ntmrad clear` when you intend to remove all loaded contamination deposits in the dimension.

## Recipe and loot changes

- Use `config/hbmRecipes/` for serializable recipe overrides.
- Use `config/hbmConfig/hbmItemPools.json` for item pool overrides.
- Keep template copies under version control for your server pack.
- Use `/ntmreload` on a test server first; malformed JSON can interrupt gameplay.

## Space and station administration

Useful commands:

```text
/ntmstations list
/ntmstations fetch <id|name>
/ntmstations tp
/ntmsatellites list
/ntmsatellites descend <frequency>
```

Operational advice:

- Keep a record of station names and owners.
- Use `fetch` to recover or recreate a programmed station drive.
- Test teleport behavior after dimension ID changes.
- Avoid changing orbit dimension IDs after stations exist.

## Performance notes

The Thunderstorm (Stage D) Wither Storm draws its debris vortex entirely on the client. In each client's `config/hbm.cfg`, `entities.witherstorm.maxVortexFragments` caps decorative fragments per Storm (default 2,000; range 0–8,192). Distance, particle settings and Fast graphics reduce this count while retaining all five rings. Zero hides the vortex. Captured terrain fragments retain the separate `maxClientDebris` limit; neither visual setting changes server block removal or growth.

High-load systems include explosions, fallout, atmosphere processing, worldgen, reactors, machines, and large item/fluid networks. Useful settings to review:

- `1.42_threadedAtmospheres` for atmosphere performance.
- Explosion lifespan, speed, fallout range, and chunk-loading settings in `06_explosions`.
- Meteor and structure spawn rates for worldgen overhead.
- Natural mob spawning and encounter options under `entities`.

## Backups

Back up before:

- Updating the mod.
- Changing dimension IDs or biome IDs.
- Enabling new worldgen on an existing world.
- Testing reactors, nukes, or custom machines.
- Activating custom recipe/fallout/fluid/loot JSON files.

Minimum backup set:

```text
world/
config/hbm.cfg
config/hbmConfig/
config/hbmRecipes/
mods/RX-RNTM*.jar
```

## Known administration limitations

- Many commands rely on vanilla/Forge permission behavior unless a permission level is explicitly implemented.
- `/hbmbedrockdrop` edits the runtime excavator drop list; persistence is not clearly documented in code.
- Several JSON systems generate templates with leading underscores; forgetting to remove the underscore is a common cause of changes not applying.
- Legacy 1.7.10 server forks may alter ticking behavior and break machines.


## Capturing a live electrical stall

A running JVM can have a stalled server thread. Before forced termination on Linux, use `jstack <pid> > thread-dump.txt` as the JVM's operating-system user, or `kill -3 <pid>` and retain JVM console/log output. Capture two or three dumps several seconds apart where possible. Inspect `"Server thread"` for an unchanged loop, monitor owner or blocking electrical callback. On Java 8 Windows, use the JDK's `jstack.exe <pid>`.

Keep preceding logs, mod versions, machine JSON, recipes and network arrangement. Electrical guard warnings identify network/source/destination, transfer quantities, work and elapsed time; `/ntmpowerstats` retains the latest abnormal report. Enable `1.45_enablePowerNetDiagnostics` for additional topology/transfer counters when needed. Normal zero electrical acceptance does not warn every tick.

## Underground Gardener capture diagnostics

Add `-Dhbm.gardenerCaptureDiagnostics=true` to the server's JVM arguments (or the client JVM for an integrated server) to log nearby capture rejections. This is disabled by default and requires a restart. Each Gardener emits at most one rejection per 100 world ticks, with the actual eligibility, reach, obstruction, missed-contact or cooldown reason, entity IDs, distances, bounding-box separation, state and current captive count. Existing capture-ending and ceiling-fallback messages remain available without this option. Remove the JVM argument after diagnosis.
