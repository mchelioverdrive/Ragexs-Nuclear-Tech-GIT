package com.hbm.config;

import net.minecraftforge.common.config.Configuration;

public class ToolConfig {

	public static int recursionDepth = 500;
	public static boolean recursiveStone = true;
	public static boolean recursiveNetherrack = true;

	public static boolean abilityHammer = true;
	public static boolean abilityVein = true;
	public static boolean abilityLuck = true;
	public static boolean abilitySilk = true;
	public static boolean abilityFurnace = true;
	public static boolean abilityShredder = true;
	public static boolean abilityCentrifuge = true;
	public static boolean abilityCrystallizer = true;
	public static boolean abilityMercury = true;
	public static boolean abilityExplosion = true;

	public static int stapledTemplateLimit = 64;
	public static int stapledTemplateDurability = 32;
	public static int staplesPerTemplate = 1;
	public static int cattleProdDurationTicks = 60;
	public static int cattleProdCooldownTicks = 20;
	public static float cattleProdFleeSpeed = 1.4F;
	
	public static void loadFromConfig(Configuration config) {

		final String CATEGORY_TOOLS = CommonConfig.CATEGORY_TOOLS;
		recursionDepth = CommonConfig.createConfigInt(config, CATEGORY_TOOLS, "11.00_recursionDepth", "Limits veinminer's recursive function. Usually not an issue, unless you're using bukkit which is especially sensitive for some reason.", 1000);
		recursiveStone = CommonConfig.createConfigBool(config, CATEGORY_TOOLS, "11.01_recursionStone", "Determines whether veinminer can break stone", false);
		recursiveNetherrack = CommonConfig.createConfigBool(config, CATEGORY_TOOLS, "11.02_recursionNetherrack", "Determines whether veinminer can break netherrack", false);

		abilityHammer = config.get(CATEGORY_TOOLS, "11.03_hammerAbility", true, "Allows AoE ability").getBoolean(true);
		abilityVein = config.get(CATEGORY_TOOLS, "11.04_abilityVein", true, "Allows veinminer ability").getBoolean(true);
		abilityLuck = config.get(CATEGORY_TOOLS, "11.05_abilityLuck", true, "Allow luck (fortune) ability").getBoolean(true);
		abilitySilk = config.get(CATEGORY_TOOLS, "11.06_abilitySilk", true, "Allow silk touch ability").getBoolean(true);
		abilityFurnace = config.get(CATEGORY_TOOLS, "11.07_abilityFurnace", true, "Allow auto-smelter ability").getBoolean(true);
		abilityShredder = config.get(CATEGORY_TOOLS, "11.08_abilityShredder", true, "Allow auto-shredder ability").getBoolean(true);
		abilityCentrifuge = config.get(CATEGORY_TOOLS, "11.09_abilityCentrifuge", true, "Allow auto-centrifuge ability").getBoolean(true);
		abilityCrystallizer = config.get(CATEGORY_TOOLS, "11.10_abilityCrystallizer", true, "Allow auto-crystallizer ability").getBoolean(true);
		abilityMercury = config.get(CATEGORY_TOOLS, "11.11_abilityMercury", true, "Allow mercury touch ability (digging redstone gives mercury)").getBoolean(true);
		abilityExplosion = config.get(CATEGORY_TOOLS, "11.12_abilityExplosion", true, "Allow explosion ability").getBoolean(true);

		stapledTemplateLimit = config.getInt("11.13_stapledTemplateLimit", CATEGORY_TOOLS, 64, 1, 254,
				"Maximum templates when adding to a bundle. Existing contents are retained.");
		stapledTemplateDurability = config.getInt("11.14_stapledTemplateDurability", CATEGORY_TOOLS, 32, 1, Integer.MAX_VALUE,
				"Removal durability of newly stapled bundles. Existing bundles keep their original durability.");
		staplesPerTemplate = config.getInt("11.15_staplesPerTemplate", CATEGORY_TOOLS, 1, 1, 64,
				"Staples consumed for each added template.");
		cattleProdDurationTicks = config.getInt("11.16_cattleProdDurationTicks", CATEGORY_TOOLS, 60, 1, 600,
				"How long livestock try to flee after a cattle prod discharge, in ticks.");
		cattleProdCooldownTicks = config.getInt("11.17_cattleProdCooldownTicks", CATEGORY_TOOLS, 20, 1, 600,
				"Minimum ticks between cattle prod discharges from the same item.");
		cattleProdFleeSpeed = config.getFloat("11.18_cattleProdFleeSpeed", CATEGORY_TOOLS, 1.4F, 0.1F, 3F,
				"Navigation speed multiplier for livestock fleeing the cattle prod.");
	}
}
