# Agriculture, food, medicine, and disease

This page describes the implemented crop, food-aftereffect, farm-illness, and rabies systems. Illness names and compressed timelines are fictional gameplay mechanics, not real-world medical guidance. Defaults below are the source configuration values; server configuration can change them.

## Growing and harvesting crops

RTM's `BlockCrop` plants must sit directly on farmland. The shared crop block has growth stages 0 through 7 and advances according to the season-aware growth calculation; bonemeal advances it by a random 2–5 stages, capped at maturity. A mature plant can be harvested by right-clicking it. Harvest resets the plant to stage 0 and drops its crop yield while retaining one planting item when one is present.

The registered strawberry crop yields strawberries, coffee yields raw beans, and tea yields tea leaves at maturity. Tea also has a chance to produce extra tea seeds; immature tea drops seeds instead. At stage 7 the shared drop quantity is four before the retained planting item is removed, with Fortune affecting the tea-seed attempts. These rules come from [`BlockCrop`](../../src/main/java/com/hbm/blocks/BlockCrop.java#L24) and the [season configuration](../../docs/configuration.md#seasons). Not every food item is a crop, and this crop behavior does not describe the separate agriculture or animal systems.

## Food aftereffects

Selected foods can schedule level-I potion effects after consumption. The default durations are seconds and the four columns correspond to nausea, weakness, hunger, and mining fatigue:

| Food | Nausea | Weakness | Hunger | Mining fatigue |
| --- | ---: | ---: | ---: | ---: |
| Flesh Burger | 12 | 0 | 45 | 0 |
| Chicken Nugget | 0 | 0 | 25 | 0 |
| Canned pizza | 0 | 0 | 40 | 0 |
| Canned hotdogs | 0 | 0 | 30 | 0 |
| Canned Chinese food | 0 | 0 | 30 | 0 |
| Smart energy drink | 8 | 0 | 0 | 30 |
| Creature energy drink | 0 | 25 | 0 | 45 |
| Red Bomb energy drink | 0 | 20 | 0 | 40 |
| Overcharge energy drink | 12 | 30 | 0 | 60 |
| McDonald's restaurant menu food | 12 | 20 | 35 | 0 |

These are configurable in `food_aftereffects.<food>` in `hbm.cfg`. Each effect duration is independently limited to 0–300 seconds; zero disables that effect. After consumption, each effect is due after 30 real-world minutes or when the player next wakes from completed bed sleep, whichever comes first. An effect that comes due while offline is applied on return. Pending doses are saved; repeated consumption does not add time to an already pending effect of the same type. A stronger active effect takes precedence. The source uses wall-clock time for the delay, not Minecraft ticks. See [`FoodAftereffectConfig`](../../src/main/java/com/hbm/config/FoodAftereffectConfig.java#L22), [`FoodAftereffects`](../../src/main/java/com/hbm/handler/FoodAftereffects.java#L17), and [configuration details](../../docs/configuration.md#food-and-energy-drink-aftereffects).

## Farm illnesses

Six configurable, fictional illnesses use exposure blocks in the Overworld. An eligible host standing on the matching block has a default 2% exposure chance per 20 seconds. They do not spread through ordinary proximity or a bite. Each primary case has one contact-transmission attempt, with a default 20% chance to infect the nearest eligible visible host within 2.5 blocks.

| Illness | Exposure block | Eligible hosts | Treatment |
| --- | --- | --- | --- |
| Screwworm | Soul sand | Pigs and other supported herd/grazer animals | Parasite Salve |
| Botfly | Hay block | Cows, sheep, and supported horses | Parasite Salve |
| Bubonic plague | Lit redstone lamp | Villagers and non-creative, damageable players | Field Tonic |
| Anthrax | Coal block | Pigs and other supported herd/grazer animals | Field Tonic |
| Hoof rot | Clay | Cows, sheep, and supported horses | Parasite Salve |
| Coccidiosis | Melon block | Chickens | Field Tonic |

The default course is 60 seconds of incubation, 120 seconds of symptoms, then 60 seconds of stronger symptoms before recovery. Recovery grants 600 seconds of immunity to the same illness. The mild and severe symptoms are primarily Slowness or Weakness, depending on the illness. Apply the matching treatment directly to the affected entity; Field Tonic can also be used on yourself. A mismatched treatment does not cure the illness. Successful treatment ends the active course and starts the immunity interval immediately. The items and durations are configured under `entities.farmdiseases`; see [`FarmDisease`](../../src/main/java/com/hbm/handler/disease/FarmDisease.java#L29), [`ItemFarmTreatment`](../../src/main/java/com/hbm/items/special/ItemFarmTreatment.java#L16), and [farm-disease settings](../../docs/configuration.md#farm-diseases). Recipes for salve and tonic vary with the loaded pack and should be checked in NEI.

## Rabies

Rabies is a separate bite-transmitted illness. Supported hosts include players, villagers, bats, wolves, and several vanilla mammals; undead, arthropods, golems, chickens, aquatic mobs, and undead horses are excluded. A qualifying infected bite must make contact and cause a wound. The default transmission chance is 8% per qualifying bite for each configured host pairing; proximity alone does not infect a player. A bat also makes one 8% reservoir-seeding roll when first entering the simulation.

Default disease timings use 20 ticks per second: 48,000 ticks (40 minutes) to infectious shedding, 1,200 ticks (60 seconds) of preclinical shedding, 2,400 ticks (2 minutes) of clinical illness, then 1,200 ticks (60 seconds) of terminal illness before fatal disease damage. Shedding continues through later stages. Players can receive separate early Weakness and Slowness symptoms while still within the treatment window; those early effects do not themselves establish or remove infection.

HRIG can be injected into yourself by right-clicking, or used on another player or villager. It can remove a confirmed infection only during the first 24,000 ticks (20 minutes) after infection; later treatment fails. A successful dose applies potion sickness, so an immediate second injection cannot bypass the result. An empty syringe can collect a rabies sample only from an infected bat or animal when the attack actually wounds it. See [`Rabies`](../../src/main/java/com/hbm/handler/disease/Rabies.java#L23), [`RabiesConfig`](../../src/main/java/com/hbm/config/RabiesConfig.java#L11), and [`ItemHRIG`](../../src/main/java/com/hbm/items/special/ItemHRIG.java#L15). Exact risks, stage lengths, and host allowlists are server-configurable. The system intentionally compresses disease progression for gameplay; it is not medical advice.

## Administrative diagnostics and boundaries

Operators can inspect or clear rabies and Deep Root Disease records with `/ntmdisease inspect|clear <player|entityId> [rabies|deep_root]`; this requires permission level 2. The command is for diagnosis and administration, not a survival cure. Farm illnesses can be disabled or tuned under `entities.farmdiseases`; rabies has its own `20_rabies` settings. Most disease settings require restart. The [command reference](../../docs/commands.md#farm-disease-commands) and [configuration guide](../../docs/configuration.md#rabies) list the supported controls.

Source inspection establishes the registrations, timers, and server-side decisions summarized here. It does not establish how often a player will encounter an exposure block in a particular generated world. Nutrition values and recipes for the full food and medicine roster are not repeated on this page; use the generated [item catalog](../generated/items/index.md) for identities and the server's NEI viewer for active recipes.
