# Player-feature documentation coverage

> This report measures curated player-facing guides against topic and meaningful-word thresholds. Registration or source-file counts are not treated as documentation coverage. Source inspection is not observed Minecraft execution.

**Curated feature-guide slots covered: 13 of 13.** This does not claim that every registered item, block, entity, recipe, or behavior has a dedicated explanation.

| Player-facing feature | Primary guide words | Status |
| --- | ---: | --- |
| Installation, compatibility, and first workshop | 2505 (minimum 700) | Covered |
| Mining, materials, and resource preparation | 1500 (minimum 500) | Covered |
| Manufacturing and machine use | 945 (minimum 600) | Covered |
| Chemistry, fluids, and fuels | 2968 (minimum 800) | Covered |
| Electricity, heat, and steam | 2120 (minimum 800) | Covered |
| Nuclear industry, radiation, and waste | 1435 (minimum 700) | Covered |
| Nuclear weapons, missiles, and blast effects | 909 (minimum 900) | Covered |
| Agriculture, food, medicine, and disease | 1117 (minimum 900) | Covered |
| Creatures, encounters, and bosses | 963 (minimum 900) | Covered |
| Dimensions, world generation, and space travel | 1435 (minimum 1300) | Covered |
| Dante's Inferno / Underworld | 1433 (minimum 500) | Covered |
| Recipes and production-chain lookup | 12943 (minimum 600) | Covered |
| Controls, commands, configuration, and administration | 8059 (minimum 1800) | Covered |

## Extracted source facts (not coverage)

| Reference data | Source entries |
| --- | ---: |
| Item registrations | 2326 |
| Block registrations | 839 |

| Recipe expressions | 1687 |
| Fluid declarations | 245 |
| Entity mapping entries | 222 |
| Celestial body declarations | 36 |
| Command declarations | 26 |
| Configuration API calls | 450 |
| Structure assets | 9 |

## Unresolved registration coverage

No unsupported or duplicate item/block registration targets were found by the static scanner.

## Unconfirmed source metadata

299 entries have no matching English localization, 117 lack a literal unlocalized-name setter, and 78 lack a statically resolved initializer. These are source-metadata gaps, not evidence that an entry is unregistered.

## Extraction boundaries

- Counts are from static source parsing; no client or server was launched.
- Dynamic recipe macros and JSON-loaded recipes are not expanded into runtime recipe outputs.
- World-generation source listings are not evidence that a generator runs in every dimension/configuration.
- The exact item/block registry name is retained as the source registration expression when runtime evaluation would be required.
- Binary NBT structures are indexed by file and size, not decoded.
- Machine interfaces, placement rules, live operating conditions, and complete production chains are not inferred from registrations; use linked current gameplay/development guides and the cited implementation.
- Entity mappings do not establish AI, natural spawning, drops, or encounter strategies; those behaviors require individual source tracing or in-game observation.
- Agriculture, food, medicine, diseases, and other biological behavior are not exhaustively summarized by the registration catalog.

The recipe index contains Java source expressions, not recipes observed in a running game. Feature guides are manually maintained and linked from the [wiki index](../index.md). The entity roster does not establish AI, natural spawning, drops, or full encounter strategies. Detailed guides still need source inspection or runtime observation where these topics are not covered.
