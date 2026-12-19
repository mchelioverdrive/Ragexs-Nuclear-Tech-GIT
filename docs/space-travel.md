# Space Travel Guide

Space systems in RNTM are late-game infrastructure. Before attempting launch, establish reliable power, oil processing, precision manufacturing, radiation protection, and enough spare materials to replace lost rocket parts.

## Progression checklist

1. Build a stable industrial base with HE power, machine templates, metal processing, petrochemicals, and advanced circuits.
2. Produce rocket hardware for an Orbital Rocket through the Vehicle Assembly Base.
3. Place and power a Rocket Launch Pad, then verify fueling and launch-pad access.
4. Program the correct destination drive for the trip.
5. Bring survival equipment for vacuum, atmosphere, radiation, heat, pressure, and return travel.

## Rocket planning

- **Solid rocket fuel is handled as a liquid propellant:** supply it to the launch pad through its fluid input (for example, in compatible canisters or a fluid network). It is tracked and consumed from the pad tank just like other propellants; the legacy solid-fuel item is no longer accepted by launch pads.

- Treat every launch as a logistics project: payload, capsule, fuel tanks, stability, destination, and return plan all matter.
- Fill tanks completely and leave margin for destination changes or failed attempts.
- Verify whether the payload is for crew travel, satellite deployment, or an orbital station core before launch.
- Keep a backup destination drive and recovery supplies somewhere safe.

## Survival planning

Space and planetary bodies can differ in atmosphere, pressure, water-table behavior, radiation, and environmental hazards. Wear sealable armor with PLSS support where required, carry oxygen and power reserves, and scout a destination before placing expensive infrastructure.

## Outer solar system

Use the Stardar to select a destination, then chart a landing site and prepare the drive with a tier-3 Drive Processor. Gravity follows each body's mass and radius. Radiation from the local surface profile applies under open sky and uses standard radiation shielding.

| Destination | Surface and environment |
| --- | --- |
| Ganymede | Mixed ice and darker regolith, an oxygen exosphere, and the strongest open-sky radiation of the new surfaces. |
| Callisto | Dark, heavily cratered regolith, scattered ice, and weaker radiation than Ganymede. |
| Enceladus | Bright ice and snow with low gravity and vacuum. |
| Titan | Sandy lowlands over basalt beneath a dense nitrogen–methane atmosphere and amber haze. The atmosphere is unbreathable. |
| Titania | Higher-relief rock and exposed ice in vacuum. |
| Triton | Frozen plains with a trace nitrogen atmosphere and Neptune overhead. |
| Pluto | Bright frost plains and exposed highlands beneath a trace nitrogen atmosphere. Charon holds its position in the sky. |
| Charon | Cratered rock and ice in vacuum, with Pluto fixed in the sky. |

Jupiter, Saturn, Uranus, and Neptune are orbital station destinations. Select one in the Stardar and process its drive with a tier-3 Drive Processor. Use the processed drive on a station computer with enough propulsion for the transfer. Giant destinations skip the landing map.

The Stardar's OpenComputers queries accept the lowercase names `pluto`, `ganymede`, `callisto`, `enceladus`, and `titan` as aliases for the existing registry names.

## Sirocco and the Sandworm

Sirocco is a desert planet orbiting Khepri, outside the solar system. It has wide sand flats, wind-shaped dunes, rocky plateaus, deep sand deposits and periodic sandstorms. Expeditions left mining outposts, research ruins, survey wrecks and partially exposed excavations. Signs warn about tremors, and winding surface scars mark previous emergence sites.

1. Obtain an Alien Steel ingot, plate or storage block. On newly generated Mars (Duna) terrain, look in the rock around Y24–43 for Alien Ore. Shred nine Alien Fragments into tiny powders, combine them into Alien Steel Powder, then smelt the powder. Existing loot and production routes also count. The first qualifying acquisition in survival unlocks Sirocco for the whole save. Players carrying the material when they join an existing save can unlock it immediately.
2. From Earth, chart a Sirocco landing site in the Stardar and process the drive with a tier-3 Drive Processor. Program an Earth return drive at your launch site before you leave.
3. Launch from Earth's surface with a crew capsule and a stage using Size 20 Hydrolox Triple Thrusters and at least 32,000 mB of tank capacity per propellant. The interstellar transfer uses the existing fuel and staging rules with an added fixed transfer burn. Bring a second fueled stage that meets the same requirements for the return and fit landing legs. The Sirocco route connects Earth's surface and Sirocco's surface. Orbital stations, uncrewed rockets and cargo transporters do not make this crossing.
4. Once the arrival grace period expires, extended surface activity on sand can attract a Sandworm. Running raises the chance faster, while rocky ground gives you a path out of the sand. Watch for sand eruptions before the worm surfaces. To defeat it, survive being swallowed and kill both its Brain and Heart, then take the glowing floor exit at the entrance.

The second organ drops two Sandworm Tumors, four Steel Alloy ingots and one tier-6 targeting circuit when mob loot is enabled. Each tumor crafts into four Compressed Biomass. Defeating both organs records the independent Sandworm world milestone. See [Sandworm configuration](configuration.md#sandworm) for server controls.

## Orbit, stations, and satellites

Orbit is useful for staging transfers, deploying satellites, and creating orbital stations. Station drives can revisit known stations, so name stations clearly and keep spare programmed drives. Satellite payloads should be tracked by frequency; server operators can use station and satellite commands for recovery or cleanup.

Celestial rings are rendered only when the ringed body has enough apparent angular size and the local sky is clear enough to resolve them. This prevents Saturn's rings from appearing to the unaided eye at Earth's surface while preserving them in close planetary or orbital views; magnified celestial views can also opt in by supplying a sufficiently large apparent size.

Star visibility follows local sky brightness rather than switching at sunrise and sunset. A clear Earth daytime sky washes the stars out smoothly, while night, heavy weather, solar eclipses, a destroyed or otherwise absent Sun, and ascent above most of an atmosphere allow them to return in proportion to the remaining scattered sunlight. Airless locations still retain some direct solar glare when looking under an illuminated sky.

## Server notes

Server owners should review dimension IDs and space-related configuration before a long-term world starts. Avoid changing orbit or celestial dimension IDs after stations, satellites, or player bases exist. The seven new dimensions use fixed configurable IDs under `17.17_plutoDimension` through `17.23_tritonDimension` and share a configurable eight-ID biome range starting at `16.30_outerSystemBiomeBase`. Use the same values on clients and the server. If a new ID conflicts on upgrade, assign the new destination an unused ID before opening the save.

Titan uses the existing Tekto dimension ID. Its updated terrain generates in new chunks. The legacy giant dimensions remain registered under their existing IDs to load saved chunks and players. Their drives now serve station transfer and can no longer start surface-bound rocket flights.

## Orbital station thruster balancing

Station propulsion is now balanced as full spacecraft propulsion hardware rather than simple nozzle blocks. The LPW-3N, LPW-2, HTR-F4, and Xenon Station Thruster recipes ask for more refractory metals, feed plumbing, tanks, high-grade motors/coils, and avionics to reflect the way real station propulsion combines thrust hardware with propellant storage, valve regulation, thermal control, and guidance/control systems.

- **LPW-3N Station Thruster:** baseline nuclear/thermal station thruster package using refractory chambers, durable plumbing, tankage, tungsten coils, and avionics.
- **LPW-2 Station Thruster:** upgraded chemical station thruster assembly that now depends on an LPW-3N core plus extra pumps, tanks, titanium shelling, and advanced-alloy coils.
- **HTR-F4 Station Thruster:** high-end plasma-heater station thruster with two LPW-3N cores, expanded tungsten/resistant-alloy structure, extra durable feed lines, and more avionics.
- **Xenon Station Thruster:** ion station thruster fabrication now consumes xenon working gas, high arc-welder energy, tungsten/niobium welded plates, avionics, and Saturnite electrodes to represent grids, discharge chambers, neutralizers, and precision feed hardware.

## Atmospheric processing

The Atmospheric Compressor gathers the local natural gas mixture; it cannot create gas in vacuum, orbit or an artificially pressurized room. Use a screwdriver to select another locally present gas after draining the previous contents. Bulk collection uses 5 kWe at 6000 standard L/min; selective recovery uses 50 kWe at 1200 standard L/min. Its output is pressure class 0. For forced blast, pipe it through the separate Compressor to pressure class 1.

The Atmospheric Liquefaction Tower's legacy name refers to its separation hardware: its delivered products are nitrogen gas, oxygen gas, argon and noble gases. Supply air, power and clear outlets for all four products. Gas liquefaction is a separate paid Compressor process. NEI shows atmospheric collection, separation and Compressor recipes/usages, including pressure and fractional fluid amounts. Hold LSHIFT on these machines, the isotope separators or the Electrolysis Machine for their operating instructions.
