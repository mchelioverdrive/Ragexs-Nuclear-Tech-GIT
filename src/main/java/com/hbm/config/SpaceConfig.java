package com.hbm.config;

import net.minecraftforge.common.config.Configuration;

public class SpaceConfig {

	//thanks minecraft, for making the biome id limit 127(!!) because apparently anything after that spawns in the overworld.
	//THANKS MOJANG..

	//infinite ids mod exists

	//hey instead of blaming people how about we shift the dimensions ID if a dimension id is already taken by say another mod or a error occurs

	public static int dunaoilSpawn = 100;

	//xradar compat
	//some idiot somehow managed to fuck this up, I don't know how, I don't know why, I don't even know when
	//If you can't figure out how to change a dimension ID via config you're absolutely tiktok rotmaxxing
	//seek fucking help

	//DIM:
	public static int moonDimension = 16;
	public static int dunaDimension = 17;
	public static int ikeDimension = 18;
	public static int eveDimension = 19;
	public static int dresDimension = 20;
	public static int mohoDimension = 21;
	public static int laytheDimension = 23;
	public static int orbitDimension = 24;
	public static int tektoDimension = 25;
	public static int jupiterDimension = 22;
	public static int sunDimension = 103;
	public static int saturnDimension = 102;
	public static int uranusDimension = 107;
	public static int neptuneDimension = 108;
	public static int siroccoDimension = 109;
	public static int plutoDimension = 110;
	public static int charonDimension = 111;
	public static int ganymedeDimension = 112;
	public static int callistoDimension = 113;
	public static int enceladusDimension = 114;
	public static int titaniaDimension = 115;
	public static int tritonDimension = 116;


	//BIOME:
	public static int orbitBiome = 42;
	public static int moonBiome = 111;
	public static int dunaBiome = 112;
	public static int dunaLowlandsBiome = 113;
	public static int dunaPolarBiome = 114;
	public static int dunaHillsBiome = 115;
	public static int dunaPolarHillsBiome = 116;
	public static int eveBiome = 117;
	public static int eveMountainsBiome = 118;
	public static int eveOceanBiome = 119;
	public static int eveSeismicBiome = 125;
	public static int eveRiverBiome = 110;
	public static int dresBiome = 120;
	public static int dresBasins = 121;
	public static int mohoBiome = 122;
	public static int mohoBasaltBiome = 43;
	public static int laytheBiome = 123;
	public static int laytheOceanBiome = 124;
	public static int laythePolarBiome = 126;
	public static int ikeBiome = 127;
	public static int sunBiome = 104;
	public static int jupiterBiome = 105;
	public static int saturnBiome = 106;
	public static int uranusBiome = 108;
	public static int neptuneBiome = 109;
	public static int outerSystemBiomeBase = 44;
	//public static int laytheFractureBiome = 106;












	public static boolean allowNetherPortals = false;

	public static boolean enableVolcanoGen = true;

	public static boolean enablePlanetRingRendering = true;

	public static int maxProbeDistance = 32_000;

	public static int prismGrazerSpawnChance = 35;
	public static int rillbackSpawnChance = 25;
	public static int cinderSkitterSpawnChance = 40;

	public static void loadFromConfig(Configuration config) {
		String habitatCategory = "space.wildlife";
		String spawnComment = "Percent chance per 200-tick natural spawn roll in the native dimension. 0 disables natural spawning.";
		prismGrazerSpawnChance = config.getInt("prismGrazerSpawnChance", habitatCategory, 35, 0, 100, spawnComment);
		rillbackSpawnChance = config.getInt("rillbackSpawnChance", habitatCategory, 25, 0, 100, spawnComment);
		cinderSkitterSpawnChance = config.getInt("cinderSkitterSpawnChance", habitatCategory, 40, 0, 100, spawnComment);

		final String CATEGORY_DIM = CommonConfig.CATEGORY_DIMS;
		allowNetherPortals = CommonConfig.createConfigBool(config, CATEGORY_DIM, "17.00_allowNetherPortals", "Should Nether portals function on other celestial bodies?", false);

		moonDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.01_moonDimension", "Mun dimension ID", moonDimension);
		dunaDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.02_dunaDimension", "Duna dimension ID", dunaDimension);
		ikeDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.03_ikeDimension", "Ike dimension ID", ikeDimension);
		eveDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.04_eveDimension", "Eve dimension ID", eveDimension);
		dresDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.05_dresDimension", "Dres dimension ID", dresDimension);
		mohoDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.06_mohoDimension", "Moho dimension ID", mohoDimension);
		//minmusDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.07_minmusDimension", "Minmus dimension ID", minmusDimension);
		laytheDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.08_laytheDimension", "Laythe dimension ID", laytheDimension);
		orbitDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.09_orbitDimension", "Orbital dimension ID", orbitDimension);
		tektoDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.10_tektoDimension", "Tekto dimension ID", tektoDimension);
		sunDimension = CommonConfig.createConfigInt(
			config,
			CATEGORY_DIM,
			"17.11_sunDimension",
			"Sun dimension ID",
			sunDimension
		);
		jupiterDimension = CommonConfig.createConfigInt(
			config,
			CATEGORY_DIM,
			"17.12_jupiterDimension",
			"Jupiter dimension ID",
			jupiterDimension
		);
		saturnDimension = CommonConfig.createConfigInt(
			config,
			CATEGORY_DIM,
			"17.13_saturnDimension",
			"Saturn dimension ID",
			saturnDimension
		);
		uranusDimension = CommonConfig.createConfigInt(
			config,
			CATEGORY_DIM,
			"17.14_uranusDimension",
			"Uranus dimension ID",
			uranusDimension
		);
		neptuneDimension = CommonConfig.createConfigInt(
			config,
			CATEGORY_DIM,
			"17.15_neptuneDimension",
			"Neptune dimension ID",
			neptuneDimension
		);
		siroccoDimension = CommonConfig.createConfigInt(config, CATEGORY_DIM, "17.16_siroccoDimension",
			"Sirocco dimension ID. Choose an unused ID before creating a save.", 109);
		if(siroccoDimension < -4096 || siroccoDimension > 4096 || siroccoDimension == -1 || siroccoDimension == 0 || siroccoDimension == 1)
			throw new IllegalArgumentException("17.16_siroccoDimension must be in -4096..4096 and cannot replace a vanilla dimension");

		plutoDimension = loadOuterDimension(config, "17.17_plutoDimension", 110);
		charonDimension = loadOuterDimension(config, "17.18_charonDimension", 111);
		ganymedeDimension = loadOuterDimension(config, "17.19_ganymedeDimension", 112);
		callistoDimension = loadOuterDimension(config, "17.20_callistoDimension", 113);
		enceladusDimension = loadOuterDimension(config, "17.21_enceladusDimension", 114);
		titaniaDimension = loadOuterDimension(config, "17.22_titaniaDimension", 115);
		tritonDimension = loadOuterDimension(config, "17.23_tritonDimension", 116);

		final String CATEGORY_GENERAL = CommonConfig.CATEGORY_GENERAL;
		maxProbeDistance = config.get(CATEGORY_GENERAL, "1.90_maxProbeDistance", 32000, "Maximum coordinate magnitude in blocks for probe landing and station placement. Must be positive.", 256, 29999984).getInt();
		enableVolcanoGen = CommonConfig.createConfigBool(config, CATEGORY_GENERAL, "1.91_enableVolcanoGen", "Should volcanoes be active when spawning, disabling will prevent natural volcanoes from spewing lava and growing", enableVolcanoGen);
		enablePlanetRingRendering = CommonConfig.createConfigBool(config, CATEGORY_GENERAL, "1.92_enablePlanetRingRendering", "Client-side only: render presentation-only rings for ringed planets in celestial skies", enablePlanetRingRendering);

		final String CATEGORY_BIOME = CommonConfig.CATEGORY_BIOMES;
		moonBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.02_moonBiome", "Mun Biome ID", moonBiome);
		dunaBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.03_dunaBiome", "Duna Biome ID", dunaBiome);
		dunaLowlandsBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.04_dunaLowlandsBiome", "Duna Lowlands Biome ID", dunaLowlandsBiome);
		dunaPolarBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.05_dunaPolarBiome", "Duna Polar Biome ID", dunaPolarBiome);
		dunaHillsBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.06_dunaHillsBiome", "Duna Hills Biome ID", dunaHillsBiome);
		dunaPolarHillsBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.07_dunaPolarHillsBiome", "Duna Polar Hills Biome ID", dunaPolarHillsBiome);
		eveBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.08_eveBiome", "Eve Biome ID", eveBiome);
		eveMountainsBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.09_eveMountainsBiome", "Eve Mountains Biome ID", eveMountainsBiome);
		eveOceanBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.10_eveOceanBiome", "Eve Ocean Biome ID", eveOceanBiome);
		eveSeismicBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.12_eveSeismicBiome", "Eve Seismic Biome ID", eveSeismicBiome);
		eveRiverBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.24_eveRiverBiome", "Eve River Biome ID", eveRiverBiome);
		ikeBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.13_ikeBiome", "Ike Biome ID", ikeBiome);
		laytheBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.14_laytheBiome", "Laythe Biome ID", laytheBiome);
		laytheOceanBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.15_laytheOceanBiome", "Laythe Ocean Biome ID", laytheOceanBiome);
		laythePolarBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.16_laythePolarBiome", "Laythe Polar Biome ID", laythePolarBiome);
		//minmusBasins = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.17_minmusBasinsBiome", "Minmus Basins Biome ID", minmusBasins);
		//minmusBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.18_minmusBiome", "Minmus Biome ID", minmusBiome);
		mohoBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.19_mohoBiome", "Moho Biome ID", mohoBiome);
		dresBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.20_dresBiome", "Dres Biome ID", dresBiome);
		dresBasins = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.21_dresBasinsBiome", "Dres Basins Biome ID", dresBasins);
		mohoBasaltBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.22_mohoBasaltBiome", "Moho Basalt Biome ID", mohoBasaltBiome);
		orbitBiome = CommonConfig.createConfigInt(config, CATEGORY_BIOME, "16.23_orbitBiome", "Space Biome ID", orbitBiome);
		sunBiome = CommonConfig.createConfigInt(
			config,
			CATEGORY_BIOME,
			"16.25_sunBiome",
			"Sun Biome ID",
			sunBiome
		);
		jupiterBiome = CommonConfig.createConfigInt(
			config,
			CATEGORY_BIOME,
			"16.26_jupiterBiome",
			"Jupiter Biome ID",
			jupiterBiome
		);
		saturnBiome = CommonConfig.createConfigInt(
			config,
			CATEGORY_BIOME,
			"16.27_saturnBiome",
			"Saturn Biome ID",
			saturnBiome
		);
		uranusBiome = CommonConfig.createConfigInt(
			config,
			CATEGORY_BIOME,
			"16.28_uranusBiome",
			"Uranus Biome ID",
			uranusBiome
		);
		neptuneBiome = CommonConfig.createConfigInt(
			config,
			CATEGORY_BIOME,
			"16.29_neptuneBiome",
			"Neptune Biome ID",
			neptuneBiome
		);
		outerSystemBiomeBase = config.getInt("16.30_outerSystemBiomeBase", CATEGORY_BIOME, 44, 40, 120,
			"First of eight consecutive unused biome IDs for the outer solar system. Keep these IDs fixed in existing saves.");
		validateOuterBiomeRange();
		//laytheFractureBiome = CommonConfig.createConfigInt(
		//	config,
		//	CATEGORY_BIOME,
		//	"16.26_laytheFractureBiome",
		//	"Europa Fracture Biome ID",
		//	laytheFractureBiome
		//);

		java.util.Set<Integer> used =
			new java.util.HashSet<Integer>();

		moonDimension =
			findFreeDimensionId(
				moonDimension,
				used
			);

		dunaDimension =
			findFreeDimensionId(
				dunaDimension,
				used
			);

		ikeDimension =
			findFreeDimensionId(
				ikeDimension,
				used
			);

		eveDimension =
			findFreeDimensionId(
				eveDimension,
				used
			);

		dresDimension =
			findFreeDimensionId(
				dresDimension,
				used
			);

		mohoDimension =
			findFreeDimensionId(
				mohoDimension,
				used
			);

		laytheDimension =
			findFreeDimensionId(
				laytheDimension,
				used
			);

		orbitDimension =
			findFreeDimensionId(
				orbitDimension,
				used
			);

		tektoDimension =
			findFreeDimensionId(
				tektoDimension,
				used
			);

		jupiterDimension =
			findFreeDimensionId(
				jupiterDimension,
				used
			);

		sunDimension =
			findFreeDimensionId(
				sunDimension,
				used
			);

		saturnDimension =
			findFreeDimensionId(
				saturnDimension,
				used
			);

		uranusDimension =
			findFreeDimensionId(
				uranusDimension,
				used
			);

		neptuneDimension =
			findFreeDimensionId(
				neptuneDimension,
				used
			);

		used.add(siroccoDimension);
		used.add(SandwormConfig.dimension);
		if(UnderworldConfig.enabled) used.add(UnderworldConfig.dimension);
		for(int id : new int[] {plutoDimension, charonDimension, ganymedeDimension, callistoDimension,
				enceladusDimension, titaniaDimension, tritonDimension}) {
			if(!used.add(id) || net.minecraftforge.common.DimensionManager.isDimensionRegistered(id))
				throw new IllegalArgumentException("Outer solar system dimension ID " + id + " is occupied. Set an unused ID in 17.17 through 17.23.");
		}

	}

	private static int loadOuterDimension(Configuration config, String key, int defaultId) {
		int id = CommonConfig.createConfigInt(config, CommonConfig.CATEGORY_DIMS, key,
			"Outer solar system dimension ID. Use the same unused ID on the server and clients, and keep it fixed for existing saves.", defaultId);
		if(id < -4096 || id > 4096 || (id >= -1 && id <= 1))
			throw new IllegalArgumentException(key + " must be in -4096..4096 and cannot replace a vanilla dimension");
		return id;
	}

	private static void validateOuterBiomeRange() {
		// Some legacy biomes are only created when their dimension first loads.
		for(int id : new int[] {orbitBiome, moonBiome, dunaBiome, dunaLowlandsBiome, dunaPolarBiome,
				dunaHillsBiome, dunaPolarHillsBiome, eveBiome, eveMountainsBiome, eveOceanBiome, eveSeismicBiome,
				eveRiverBiome, dresBiome, dresBasins, mohoBiome, mohoBasaltBiome, laytheBiome, laytheOceanBiome,
				laythePolarBiome, ikeBiome, sunBiome, jupiterBiome, saturnBiome, uranusBiome, neptuneBiome}) {
			if(id >= outerSystemBiomeBase && id < outerSystemBiomeBase + 8)
				throw new IllegalArgumentException("Outer solar system biome range includes legacy biome ID " + id
					+ ". Set 16.30_outerSystemBiomeBase to a free eight-ID range.");
		}
		if(UnderworldConfig.enabled && outerSystemBiomeBase < UnderworldConfig.biomeBaseID + 10
				&& UnderworldConfig.biomeBaseID < outerSystemBiomeBase + 8)
			throw new IllegalArgumentException("Outer solar system biome range overlaps the Underworld. Set 16.30_outerSystemBiomeBase to a free eight-ID range.");
	}

	public static int findFreeDimensionId(
		int preferredId,
		java.util.Set<Integer> used
	) {

		int id =
			preferredId;

		while(
			used.contains(id)
				||
				net.minecraftforge.common.DimensionManager
					.isDimensionRegistered(id)
		) {
			id++;
		}

		used.add(id);

		return id;
	}

}
