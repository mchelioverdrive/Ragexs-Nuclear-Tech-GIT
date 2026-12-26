# Restraints and simplified sedation

Handcuffs, straight jackets and tranquilizers support adult villagers, zombies, skeletons and other tall, narrow humanoid creatures. Bosses and oversized entities are excluded. Player restraint and sedation are **disabled by default**; server owners must explicitly enable `allowPlayerRestraint` in `equipment.restraints` in `hbm.cfg`.

## Capturing and escorting

Aim at the entity and hold the Use Item key to apply or remove restraints, use a syringe or taser, or start or stop escorting. With handcuffs equipped, the HUD shows your configured key when you aim at an eligible target. The progress bar fills as the server counts the hold and turns green when the action completes. Stay within six blocks and keep aiming at the target. Releasing the key, taking damage, switching the held item or losing reach cancels progress. Release the key before starting another action.

Use Handcuffs on a supported entity, including an unconscious villager, to restrain it. Use a Straight Jacket on an already handcuffed or incapacitated entity to prevent ordinary attacks and slow its movement. Either item can be applied while sneaking. Existing sedation or stun timers continue when equipment is applied or removed. To remove equipment, sneak-use the entity with an empty hand. The jacket comes off first, then the handcuffs. Each removal returns the corresponding item. These items are consumed when equipped, including in Creative, so removal cannot manufacture extra items.

Hold a vanilla lead and use the restrained or unconscious entity to attach an escort; use it again to detach. Keep the lead held and remain within ten blocks. Handcuffed entities stop when the escort is unavailable; unconscious captives can be dragged over clear ground. Escorting does not teleport a captive through obstacles, across dimensions or up cliffs. Use the lead on an empty device to transfer the nearest eligible captive you are escorting. The transfer removes its escort state.

Fallen Fake People, including player mimics and child villager disguises, can also be dragged without applying restraints or sedation. Stand normally and use the body with an empty hand or a vanilla lead to grab it; use it again to release. The same ten-block tether, collision checks, exclusive ownership and disconnect/dimension cleanup apply. Restraints must be enabled and the entity type must not be excluded. A body-only grab ends when it revives; actual cuffs or sedation retain their usual rules.

Unburned Fake Person bodies remain down until night, after at least three loaded active seconds. Revival happens in place during world times 13,000–22,999 in dimensions with a sky; daylight and skyless dimensions do not revive bodies. The fallen state and remaining delay survive saving, but a drag must be grabbed again after loading. Burning a body permanently prevents revival.

A Ketamine Syringe works by direct use on an entity and returns an empty syringe. A Ketamine Dart is thrown using RNT's throwable projectile system. The inherited dart guns are unregistered legacy content, so these darts work without requiring one. Ketamine is represented as simplified anesthetic gameplay: both items apply slowing during a configurable onset, then temporary unconsciousness and a recovery interval with movement speed and ordinary melee damage reduced by half. Recovery uses separate attribute modifiers, preserving other effects. The defaults are 60 onset ticks, 1,200 unconscious ticks and 200 recovery ticks. There is no instant unconsciousness on impact. Further hits during onset, unconsciousness or recovery do not extend the duration. The timers count loaded simulation ticks and persist through saves. Existing tranquilizer item registry names are retained for inventory and save compatibility.

## Taser

Hold Use Item on a living target in reach and in sight with the Handheld Taser. Craft it in a 3×3 grid using `SCC / SBR / I__`, where `S` is Steel Plate, `C` is Copper Coil, `B` is a NiMH Battery, `R` is Redstone Dust, `I` is a Synthetic Rubber Bar, and `_` is an empty slot. It starts empty. Use a powered Charger while holding it or place it in a compatible machine's charging slot. Each accepted discharge costs 50 J (100 half-joule quanta). The default capacity is 800 J (16 discharges), with an input limit of 50 J per tick. The tooltip shows both energy and complete discharges remaining.

A stun stops voluntary movement, jumping, standard AI, attacks and world interactions while gravity and knockback continue. An incapacitated target cannot be stunned again to refresh its duration. The timer is temporary and clears on death, entity reload, player logout or player dimension transfer. Expiration leaves equipment, sedation and device captivity in effect according to their own rules. A target killed by the activation damage still consumes the discharge.

With restraints enabled, use an empty hand or lead to grab an eligible stunned target. Compatible humanoids can receive Handcuffs or a Straight Jacket and can be escorted into the Guillotine, Brazen Bull, Electric Chair, Injection Table or Hanging Station. Their existing size, equipment and activation rules apply. Player stuns respect PvP and Faraday protection. Escorting, equipping or loading a player into a device still requires `allowPlayerRestraint`. Mounts, occupied riders, known mechanical entities and entity types listed in `excludedEntityTypes` resist the taser. The vanilla Wither is eligible when bosses and hostile mobs are both enabled. Bosses with independent movement, including the Ender Dragon, remain excluded.

All eight keys are in `equipment.restraints.taser` and support `/rntconfig reload`. Reloaded values apply to future activations. A cooldown or stun already in progress keeps its original duration. A lowered capacity caps existing stacks, with the tooltip updated when the server next processes the stack in an inventory or charger.

| Key | Default | Accepted values |
| --- | --- | --- |
| `enableTaser` | `true` | Boolean |
| `taserDurationTicks` | `100` | 1–1,200 ticks |
| `taserCooldownTicks` | `40` | 1–1,200 ticks per user across tasers |
| `taserMaxActivations` | `16` | 1–1,024 discharges |
| `taserDamage` | `1` | 0–100 HP. Zero applies the stun alone. |
| `taserAllowPlayers` | `true` | Boolean |
| `taserAllowHostileMobs` | `true` | Boolean |
| `taserAllowPassiveMobs` | `true` | Boolean |
| `taserAllowBosses` | `false` | Boolean |

## Pharmaceutical crafting

Use the existing Chemical Reactor and Assembler, with their chemistry/assembly templates and normal power supply. Ketamine and potassium chloride use their real chemical names; processing recipes and quantities are abstract game progression, without real synthesis or dosage calculations. The existing clean Rag supplies the cloth/filter material; no separate sterile material is required.

| Machine | Inputs per cycle | Output |
| --- | --- | --- |
| Chemical Reactor: Ketamine Processing | 2 Biomass, 2 Sugar, 1 Rag, 2 L Fresh Water, 2 L Ethanol | 2 Ketamine |
| Assembler | 1 Ketamine, 1 Empty Syringe, 1 Rag | 1 Ketamine Syringe |
| Crafting grid (shapeless) | 1 Ketamine Syringe, 1 Steel Ingot, 1 Feather | 1 Ketamine Dart |
| Chemical Reactor: Terminal Injection Filling | 1 Empty Syringe, 2 Rags, 2 Polymer Ingots, 5 L Potassium Chloride Solution | 1 Terminal Injection |

Ketamine processing takes 60 seconds at 2 kW and yields two material items; syringe assembly takes 200 assembler work ticks. Terminal filling takes 120 seconds at 4 kW and also requires the established potassium chloride production chain, two polymer ingots and extra cloth. This keeps both above ordinary early medical crafting and makes Terminal Injection more expensive than Ketamine Syringe.

Produce the existing Potassium Chloride Solution through its established chemical recipes, including the potash route. It now supports Universal Fluid Tanks. Fill an Empty Universal Fluid Tank from the reactor's fluid output, then place that filled tank in the filling reactor's matching fluid input. The existing fluid loader transfers its actual contents and returns the empty tank for reuse. A new standard tank holds 20 L. Each filling cycle subtracts only 5 L from reactor storage, leaving the other 15 L available. Empty tanks and other fluids cannot supply potassium chloride. Pipes can transfer it instead. Tanks are fluid containers, not solid recipe ingredients; no crafting-grid fluid shortcut exists. The former slimeball/glowstone syringe and ender-pearl/poison terminal recipes are absent. Server packs with custom `hbmChemplant.json` or `hbmAssembler.json` overrides must update those overrides; ordinary default registries include these recipes automatically.

Saved Pharmaceutical Base items now represent Ketamine under the same item registry name. The former Terminal Reagent fluid ID remains reserved as legacy potassium chloride stock, with no default production recipe. The old reagent template now recovers each 250 nominal units into 5 L of the existing Potassium Chloride Solution; a full legacy 1,000-unit batch still supplies four injections. This one-way compatibility recipe preserves stored contents without shifting fluid or template IDs. New production uses only the established potassium chloride fluid.

## Devices

Place devices on clear ground with room for their full structure. Each device retains the original captive. The woodchipper uses the single-click controls in its entry below. For devices using confirmation, empty-hand use releases an inactive, unlocked captive when a clear supported exit exists. Sneak-use once to arm, **stand up**, then sneak-use again within three seconds to activate. The same player must confirm, and holding use cannot activate it. Ordinary use cancels the pending confirmation. Redstone never activates these devices.

| Device | Operation |
| --- | --- |
| Guillotine | Load a captive, then confirm activation. The blade falls, damages only its captive on impact, and returns automatically. Release is available before activation. |
| Brazen Bull | Insert solid furnace fuel, load a captive and sneak-use to close and lock the hatch. Sneak-use twice more to begin heating. Sneak-use during heating stops it. Empty-hand use unlocks the hatch after cooling; use again to release. Residual heat continues to harm the captive until the chamber cools. Fuel remains saved when heating is stopped. |
| Electric Chair | Connect an RNT power cable directly to the base. At the default setting, activation requires 20,000 J stored and discharge consumes 1,000 J per tick. Confirm to start; sneak-use again to stop. Losing power stops the discharge. Electrical damage affects only the captive. |
| Injection Table | Insert one Terminal Injection, load a captive and confirm. Confirmation consumes one item; the potassium chloride damage-over-time effect begins at the needle stroke, 15 ticks into the existing animation. After injection, unloading or releasing the captive does not cancel that effect. Release before confirmation avoids activation. |
| Hanging Station | Insert a Noose before loading a captive. Then confirm using the normal two-step activation. |
| Woodchipper | Connect power and keep the hopper clear. Compatible mobs entering the intake are captured automatically; restrained or incapacitated occupants can still be loaded by right-clicking near the hopper. Players require the explicit PvP-checked interaction. The machine resets when the occupant dies. Empty-hand sneak-use stops processing, and sneak-use with a lead releases a stopped captive. Right-click when empty or empty-hand sneak-use when idle opens the material inventory. |
| Iron Maiden | Confirm to close the door and start periodic damage. Empty-hand use stops the device and opens the door. Use again to release the captive. |
| Stone Press | Use cobblestone to add up to six weights. Use a pickaxe to recover one. Confirm to start periodic damage based on the number of weights. Sneak-use stops the press. |
| Boiling Cauldron | Use a filled or empty container to transfer water, lava, balefire or sulfuric acid. Place a working process heater under the core to heat water. Confirm to start exposure and sneak-use to stop. Hot contents emit steam and a bubbling cue. |
| Roman Candle | Use flint and steel or a fire charge on the occupied stake. The stake renews the captive's normal Minecraft fire effect until stopped by wet conditions or sneak-use. |
| Crucifixion Cross and Impalement Stake | Confirm to start periodic damage. Sneak-use to stop. |
| Immurement Anchor | Enclose the occupied anchor with solid walls at head level and a roof. Enclosed players accumulate vanilla exhaustion. Suffocation and other environmental effects follow normal Minecraft rules. Open a clear exit to release the captive. |
| Head Crusher, Waist Chop and Sawing Frame | Confirm to run one mechanical stroke. The device applies one hit at the stroke's impact and then returns. Fatal blade and saw hits use the configured blood effects. |
| Breaking Wheel | Sneak-use the empty wheel to switch it between horizontal and vertical. Confirm while occupied to turn the wheel once. |
| Ishikozume | Place against the side of a two-block-deep opening. The captive is held low enough to expose their head. Projectiles and release use the existing Minecraft and restraint rules. |
| Hanging by the Ribs | Fit a noose and use the hanging station controls. The binding is rendered at the torso and uses its own damage setting. |
| Poena Cullei Sack | Load the sack and use ordinary water blocks above its platform to submerge the captive. Drowning uses native air and immunity rules. |

Insert fuel or injections by using the held item on the device, or automate the core inventory with RNT inventory tools. Use an empty hand on an empty, inactive device to recover its stored items. Breaking a device clears captivity and drops its inventory; any still-loaded captive is moved to a clear exit when available. Captives whose device chunk is unloaded remain anchored without forcing the chunk to load, then validate their UUID and device token when it returns.

The woodchipper pauses material processing while occupied. Connect RTM power through any face using a cable or directly adjacent storage supplying power. Keep the hopper clear. Automatic intake requires an empty, enabled machine with enough energy for a working tick and nonzero entity damage. A mob's feet must reach the hopper or its rim; standing beside the machine is not enough. Adult villagers take a hit every 20 powered ticks. Baby villagers take a hit every 16 powered ticks, so intake runs 25% faster. Both ages pass through the same four stages, with the head released only on a fatal strike. When woodchipper occupant processing is enabled, you can handcuff baby villagers and escort them with a lead. Occupant processing pauses during a power shortage and resumes when enough energy is available. A single right-click restarts processing after a chunk reload. Redstone only pauses material processing. Players also require PvP permission. [Woodchipper configuration](../configuration.md#woodchipper)

With `doMobLoot` enabled, the outlet ejects one piece of flesh at the legs, two at the torso, one at the arms and one at the fatal strike. If a strike skips a cut, it releases the remaining yield. Each villager retains its payout across releases and reloads. Adult spray and debris leave marks where they hit solid surfaces. Baby cuts also produce smaller wood chips visible with gore disabled.

You can also handcuff and escort passive animals to the hopper. Leave room for the entire animal above the opening. Riders and mounts must separate first. Quadrupeds enter hind legs first, birds enter feet first, and bats enter wings first. The machine releases the head on the fatal strike. Animals drop their usual loot and equipment. Compatible modded animals can use the same controls and their own articulated models.

Villagers sink into the hopper over the powered ticks leading up to the fatal strike. As each section reaches the rim, the outlet ejects both legs, the torso, both arms and finally the head. The head requires a fatal strike. Stopping the machine or unloading the chunk preserves the captive's position and completed stages. Releasing the captive ends the sequence. Other supported humanoids with biped models eject all six parts on the fatal strike. Each observer sees the occupant's skin when debris and local gore effects are enabled.

The Guillotine produces a short blood burst on a fatal blade strike. The Brazen Bull vents smoke while heating and shows fire and rising embers near its grate. The Electric Chair produces arcs, sparks and smoke during discharge. The Injection Table gives a small cue at the needle stroke. The Hanging Station sheds a little wood dust when the trapdoor drops. The Woodchipper sprays blood from its outlet on an accepted hit and emits a larger burst with fragments on a fatal hit. Fatal blade effects can leave temporary marks on nearby exposed solid blocks. Known mechanical and other non-biological occupants skip the blood and fragments. Players can hide those visuals locally while keeping device cues. [Execution device effects settings](../configuration.md#execution-device-effects)

Terminal Injection applies the constant `injectionDamage` once every 20 loaded ticks for `injectionEffectTicks` (defaults: 4 damage per second for 200 ticks). The first damage occurs after 20 ticks. There is no final burst or guaranteed kill, and a partial final second adds no extra hit. Repeated activation cannot stack or extend an active effect. Damage uses Minecraft's normal damage/death path, respecting immunity and event cancellation, and stops at death. Active timers and their damage cadence survive saving and loading.

With `allowPlayerRestraint` enabled, eligible players can also use Terminal Injection on themselves: **sneak-use in air**, stand up while keeping the same syringe held, then sneak-use in air again within three seconds. Holding use while sneaking cannot confirm. Ordinary use cancels confirmation; changing the held stack, expiry, captivity, dimension changes or session changes invalidates it. Successful Survival self-use consumes one injection and returns an empty syringe, including when using the last dose in a stack. Creative self-use retains the injection without producing empty syringes. It starts the same timed effect as the table and preserves normal death, respawn and inventory rules. Player-targeted table injections and self-use are disabled when player restraints are disabled.

## Configuration and compatibility

`equipment.restraints` controls the subsystem and devices, player support, sedation onset/duration/recovery, injection duration, damage amounts, chair energy use and bull temperature limits. Zero damage values disable that source of damage. Disabling restraints releases affected entities as they tick. Disabling devices releases their captives while leaving equipped restraints in place.

Set `equipment.restraints.interactionTicks` to change the hold time for direct restraint actions. It defaults to 40 ticks (two seconds at 20 ticks per second), accepts 1–1,200 ticks and requires a server restart.

The Brazen Bull and each expansion device have a restart-only `<device_id>Enabled` switch. Devices remain registered for existing worlds. Where present, `<device_id>Damage` controls one impact or one second of sustained damage. `boiling_cauldronDamage` multiplies direct fluid damage, and `roman_candleFireSeconds` controls the native ignition refresh. Player captives must be eligible for restraint, and the operator must have PvP permission to use device damage on them. These devices are fictional gameplay content.

The generic compatibility check uses entity type and physical dimensions. `additionalHumanoidTypes` includes extra registry names; `excludedEntityTypes` excludes false positives. Neither overrides size limits or the boss exclusion. The bull additionally requires a captive no taller than 2.1 blocks.

Visible cuffs, jackets, sleeping poses and device poses support native biped and villager models and compatible subclasses. Unusual modded renderers retain their native appearance. Standard AI task instances are suspended and restored rather than replaced; jackets suspend recognizable combat tasks while preserving ordinary movement. A mod that implements attacks, item use, movement or rendering outside Forge events and native AI tasks may need its own integration. These controls do not alter unrelated entities' AI.
