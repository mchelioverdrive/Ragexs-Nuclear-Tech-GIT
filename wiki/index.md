# Ragex's Nuclear Tech Mod wiki

Player guides for Ragex's Nuclear Tech Mod (RTM), targeting Minecraft Forge 1.7.10. Start with a practical progression guide; generated catalogs below are factual lookup data, not substitutes for gameplay explanations.

## Play and learn

| Topic | Gameplay guidance |
| --- | --- |
| Start and build a workshop | [Installation, compatibility, progression, and first machines](../docs/gameplay/getting_started.md) · [README installation](../README.md#installation) |
| Materials and manufacturing | [Materials](../docs/gameplay/materials.md) · [Manufacturing](../docs/gameplay/manufacturing.md) · [Construction recipes](../docs/construction-recipes.md) |
| Chemistry and production | [Chemistry](../docs/gameplay/chemistry.md) · [Petroleum](../docs/gameplay/petroleum.md) · [NEI recipe lookup](../docs/development/nei_reference.md) |
| Power, heat, and steam | [Power generation](../docs/gameplay/power_generation.md) · [Steam and heat](../docs/gameplay/steam_and_heat.md) |
| Nuclear industry and safety | [Reactors and fuel](../docs/gameplay/nuclear_industry.md) · [Radiation basics](../docs/gameplay/getting_started.md#radiation-basics) |
| Nuclear weapons and missiles | [Player guide](manual/nuclear-weapons.md) · [Implementation and balance reference](../docs/development/nuclear_weapon_reference.md) |
| Agriculture, food, and disease | [Player guide](manual/food-and-biological-systems.md) · [Disease and food settings](../docs/configuration.md#farm-diseases) |
| Creatures and encounters | [Player guide](manual/creatures-and-encounters.md) · [Gemini progression](../docs/configuration.md#gemini-invasion-progression) |
| Dimensions and space | [Space travel](../docs/space-travel.md) · [Upstream changes](../docs/upstream-changes.md) |
| Dante's Inferno | [Underworld progression and escape](manual/underworld.md) |
| Commands and server operation | [Commands](../docs/commands.md) · [Configuration](../docs/configuration.md) · [Server administration](../docs/server-admin.md) |

## Generated factual references

These aggregate catalogs keep registration facts, recipe expressions, declared values, and source links searchable without generating a separate page for each implementation class or registry entry.

| Catalog | Extracted records |
| --- | --- |
| [Items](generated/items/index.md) | 2326 registration records, grouped by gameplay-facing family |
| [Blocks](generated/blocks/index.md) | 839 registration records, grouped by gameplay-facing family |
| [Recipe and production expressions](generated/recipes/index.md) | 1687 static Java calls; loaded recipes may also come from JSON |
| [Fluids and gases](generated/fluids/index.md) | 245 declared fluid types |
| [Entity roster](generated/entities/index.md) | 222 registration/mapping entries; behaviors are not inferred from names |
| [Dimensions and celestial bodies](generated/dimensions/index.md) | 36 body definitions |
| [Commands](generated/commands/index.md) | 26 command declarations |
| [Configuration source reference](generated/configuration/index.md) | 450 static configuration API calls |
| [World-generation source map](generated/worldgen/index.md) | technical references only |
| [Space source map](generated/space-sources/index.md) | technical references only |
| [Structure resources](generated/structures/index.md) | 9 bundled assets; NBT payloads are not decoded |

## Accuracy and maintenance

Gameplay explanations are manually maintained and cite implementation where relevant. Generated data is deterministic and uses repository source only; it does not require AI inference, remote services, or a running game. Static source counts do not measure guide completeness. The [player-feature coverage report](generated/coverage.md) checks required guides for meaningful text and topic coverage and separately reports extraction limits.

The technical documentation and project credits remain available through the [documentation index](../docs/index.md), [credits](../gradle.properties), and [license files](../LICENSE).

Run `gradlew generateWiki` to refresh factual catalogs. `gradlew validateWiki` verifies generated freshness, internal links, substantive pages, and the feature-guide checklist. The standard-library Python generator updates only `wiki/index.md` and its manifest-owned `wiki/generated/` files; manual gameplay explanations are preserved.
