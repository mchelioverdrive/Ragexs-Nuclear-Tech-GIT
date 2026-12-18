package com.hbm.config;

import com.hbm.handler.radiation.ChunkRadiationHandlerPRISM;
import com.hbm.handler.radiation.ChunkRadiationManager;

import net.minecraftforge.common.config.Configuration;

public class RadiationConfig {

	public static int fogRad = 100;
	public static int fogCh = 20;
	public static double hellRad = 0.1;
	public static double altitudeBackgroundRad = 0.01D;
	public static int planetRadiationAltitude = 192;
	public static double planetRadiationMultiplier = 1D;
	public static int spaceRadiationAltitude = 0;
	public static double spaceRadiationMultiplier = 5D;
	public static int worldRad = 10;
	public static int worldRadThreshold = 20;
	public static boolean worldRadEffects = true;
	public static boolean cleanupDeadDirt = false;

	public static boolean enableContamination = true;
	public static boolean enableChunkRads = true;
	public static boolean enablePRISM = false;

	public static boolean disableAsbestos = false;
	public static boolean disableCoal = false;
	public static boolean disableHot = false;
	public static boolean disableExplosive = false;
	public static boolean disableHydro = false;
	public static boolean disableBlinding = false;
	public static boolean disableFibrosis = false;
	public static boolean disableNeutron = false;

	public static boolean enablePollution = true;
	public static boolean enableLeadFromBlocks = true;
	public static boolean enableLeadPoisoning = true;
	public static boolean enableSootFog = true;
	public static boolean enablePoison = true;
	public static double buffMobThreshold = 15D;
	public static double sootFogThreshold = 35D;
	public static double sootFogDivisor = 120D;
	public static double smokeStackSootMult = 0.8;

	public static void loadFromConfig(Configuration config) {

		final String CATEGORY_NUKE = CommonConfig.CATEGORY_RADIATION;

		fogRad = CommonConfig.createConfigInt(config, CATEGORY_NUKE, "FOG_00_threshold", "Radiation in RADs required for fog to spawn", 100);
		fogCh = config.get(CATEGORY_NUKE, "FOG_01_threshold", 20, "One-in-N fog chance per eligible chunk check in the simple radiation handler. Higher is rarer. Zero disables fog generation.", 0, Integer.MAX_VALUE).getInt();
		hellRad = CommonConfig.createConfigDouble(config, CATEGORY_NUKE, "AMBIENT_00_nether", "mSv/s in the nether", 0.1D);
		altitudeBackgroundRad = config.get(CATEGORY_NUKE, "AMBIENT_01_altitudeBackground", 0.01D,
				"Base altitude background in mSv/s. Zero disables both profiles.", 0D, Float.MAX_VALUE).getDouble();
		planetRadiationAltitude = config.get(CATEGORY_NUKE, "AMBIENT_02_planetAltitude", 192,
				"Inclusive planetary Y threshold.", Integer.MIN_VALUE, Integer.MAX_VALUE).getInt();
		planetRadiationMultiplier = config.get(CATEGORY_NUKE, "AMBIENT_03_planetMultiplier", 1D,
				"Planetary background multiplier.", 0D, Float.MAX_VALUE).getDouble();
		spaceRadiationAltitude = config.get(CATEGORY_NUKE, "AMBIENT_04_spaceAltitude", 0,
				"Inclusive orbital Y threshold.", Integer.MIN_VALUE, Integer.MAX_VALUE).getInt();
		spaceRadiationMultiplier = config.get(CATEGORY_NUKE, "AMBIENT_05_spaceMultiplier", 5D,
				"Orbital background multiplier.", 0D, Float.MAX_VALUE).getDouble();
		worldRadEffects = CommonConfig.createConfigBool(config, CATEGORY_NUKE, "RADWORLD_00_toggle", "Whether high radiation levels should perform changes in the world", true);
		worldRad = CommonConfig.createConfigInt(config, CATEGORY_NUKE, "RADWORLD_01_amount", "How many block operations radiation can perform per tick", 10);
		worldRadThreshold = CommonConfig.createConfigInt(config, CATEGORY_NUKE, "RADWORLD_02_minimum", "The least amount of RADs required for block modification to happen", 20);
		cleanupDeadDirt = CommonConfig.createConfigBool(config, CATEGORY_NUKE, "RADWORLD_03_regrow", "Whether dead grass and rad mycelium should decay into dirt", true);

		enableContamination = CommonConfig.createConfigBool(config, CATEGORY_NUKE, "RADIATION_00_enableContamination", "Toggles player contamination (and negative effects from radiation poisoning)", true);
		enableChunkRads = CommonConfig.createConfigBool(config, CATEGORY_NUKE, "RADIATION_01_enableChunkRads", "Toggles the world radiation system (chunk radiation only, some blocks use an AoE!)", true);
		enablePRISM = CommonConfig.createConfigBool(config, CATEGORY_NUKE, "RADIATION_99_enablePRISM", "Enables the new 3D resistance-aware PRISM radiation system", false);
		if(enablePRISM) ChunkRadiationManager.proxy = new ChunkRadiationHandlerPRISM();

		final String CATEGORY_HAZ = CommonConfig.CATEGORY_HAZARD;

		disableAsbestos = CommonConfig.createConfigBool(config, CATEGORY_HAZ, "HAZ_00_disableAsbestos", "When true, all asbestos hazards are disabled", false);
		disableCoal = CommonConfig.createConfigBool(config, CATEGORY_HAZ, "HAZ_01_disableCoaldust", "When true, all coal dust hazards are disabled", false);
		disableHot = CommonConfig.createConfigBool(config, CATEGORY_HAZ, "HAZ_02_disableHot", "When true, all hot hazards are disabled", false);
		disableExplosive = CommonConfig.createConfigBool(config, CATEGORY_HAZ, "HAZ_03_disableExplosive", "When true, all explosive hazards are disabled", false);
		disableHydro = CommonConfig.createConfigBool(config, CATEGORY_HAZ, "HAZ_04_disableHydroactive", "When true, all hydroactive hazards are disabled", false);
		disableBlinding = CommonConfig.createConfigBool(config, CATEGORY_HAZ, "HAZ_05_disableBlinding", "When true, all blinding hazards are disabled", false);
		disableFibrosis = CommonConfig.createConfigBool(config, CATEGORY_HAZ, "HAZ_06_disableFibrosis", "When true, all fibrosis hazards are disabled", false);
		disableNeutron = CommonConfig.createConfigBool(config, CATEGORY_HAZ, "HAZ_01_disableNeutrons", "When true, all neutron radiation hazards are disabled", false);

		final String CATEGORY_POL = CommonConfig.CATEGORY_POLLUTION;
		enablePollution = CommonConfig.createConfigBool(config, CATEGORY_POL, "POL_00_enablePollution", "If disabled, none of the polltuion related things will work", true);
		enableLeadFromBlocks = CommonConfig.createConfigBool(config, CATEGORY_POL, "POL_01_enableLeadFromBlocks", "Whether breaking blocks in heavy metal polluted areas will poison the player", true);
		enableLeadPoisoning = CommonConfig.createConfigBool(config, CATEGORY_POL, "POL_02_enableLeadPoisoning", "Whether being in a heavy metal polluted area will poison the player", true);
		enableSootFog = CommonConfig.createConfigBool(config, CATEGORY_POL, "POL_03_enableSootFog", "Whether smog should be visible", true);
		enablePoison = CommonConfig.createConfigBool(config, CATEGORY_POL, "POL_04_enablePoison", "Whether being in a poisoned area will affect the player", true);
		buffMobThreshold = CommonConfig.createConfigDouble(config, CATEGORY_POL, "POL_05_buffMobThreshold", "The amount of soot required to buff naturally spawning mobs", 15D);
		sootFogThreshold = CommonConfig.createConfigDouble(config, CATEGORY_POL, "POL_06_sootFogThreshold", "How much soot is required for smog to become visible", 35D);
		sootFogDivisor = config.get(CATEGORY_POL, "POL_07_sootFogDivisor", 120D, "Soot divisor for visual smog. Higher values require more soot for the same density. Must be positive.", 0.001D, Float.MAX_VALUE).getDouble();
		smokeStackSootMult = CommonConfig.createConfigDouble(config, CATEGORY_POL, "POL_08_smokeStackSootMult", "How much does smokestack multiply soot by, with decimal values reducing the soot", 0.8);
	}
}
