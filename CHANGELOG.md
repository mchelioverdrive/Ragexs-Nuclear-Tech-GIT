2026-11-27 02:28 — Add the historical missile roster and airframe assembly

- Add 41 playable missile systems from World War II through contemporary programs. Give each a distinct block-scale silhouette, localized identity and classification, and a Minecraft payload, flight profile, and fuel cost.
- Weld named airframes and fit their targeting circuits and payloads at the Missile Assembly Station. View both stages in NEI. Launch through the existing fixed pads and controls, with Titan II replacing the rusted silo missile.
- Keep legacy item and entity IDs so saved gear and in-flight missiles load. Retire fictional fixed missiles and new custom missile construction. Existing modular missiles still launch from their legacy platforms. The configuration guide lists the conversions and fuel and recipe behavior.

2026-11-27 03:50 — Separate missile payloads and center roster inventory icons

- Give nine roster airframes configurable MIRV payloads. Their carriers release tracked warheads with independent descents and impacts. Reuse the existing payload effects and persist in-flight carrier and warhead state.
- Give roster classes distinct launch and flight profiles. Display each airframe's configured loadout and compatible launch platforms while preserving existing recipes and registry IDs.
- Center and fit the spinning roster missile and airframe models within 16×16 inventory slots.

2026-12-06 02:35 — Keep colorless gases invisible in the world

- Exclude carbon monoxide, radon, tomb gas, flammable gas, and explosive gas from chunk render passes and keep their block textures out of world particles. Preserve their inventory icons, gas detection, and simulation. Fire smoke and the designed effects of visible gases remain separate.

2026-12-07 00:51 — Reorganize RTM configuration and world generation controls

- Group Forge settings by gameplay system, preserve customized entries through schema migration, and back up the original configuration before replacing legacy keys.
- Add separate structure and dungeon masters plus site-level generation rules. Honor zero frequencies and empty weighted generation pools. Correct the water and chlorine geyser controls and add individual ambient mob switches with the previously unconditional ambient roster disabled by default.
