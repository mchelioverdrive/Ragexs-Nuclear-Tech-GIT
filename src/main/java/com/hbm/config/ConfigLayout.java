package com.hbm.config;

import java.util.Locale;

/** Maps the public Forge configuration readers' legacy names to the on-disk schema. */
final class ConfigLayout {
    private ConfigLayout() { }

    static String category(String category, String key) {
        String[] path = category.toLowerCase(Locale.ROOT).split("\\.", 2);
        String suffix = path.length == 2 ? "." + path[1] : "";
        switch(path[0]) {
        case "01_general": return general(key);
        case "02_ores":
            if(key.startsWith("2.BN")) return "worldgen.ores.bedrock.nether";
            if(key.startsWith("2.B")) return "worldgen.ores.bedrock.overworld";
            if(key.startsWith("2.N")) return "worldgen.ores.nether";
            if(key.startsWith("2.E")) return "worldgen.ores.end";
            if(key.startsWith("2.D")) return "worldgen.ores.dimensions";
            if(key.equals("2.27S_oilSpawnRate") || key.equals("2.28S_oilSpawnRate") || key.equals("2.29S_gasSpawnRate"))
                return "worldgen.environment.celestialDeposits";
            if(key.equals("2.21_oilSpawnRate") || key.equals("2.22_bedrockOilSpawnRate"))
                return "worldgen.environment.petroleum";
            return "worldgen.ores.overworld";
        case "03_nukes": return "equipment.explosives";
        case "04_dungeons": return legacySite(key);
        case "05_meteors": return key.equals("5.02_enableMeteorTails") ? "client.effects" : "gameplay.meteors";
        case "06_explosions": return "gameplay.explosions";
        case "07_missile_machines": return "machines.missiles";
        case "08_potion_effects": return "gameplay.effects";
        case "09_machines": return key.toLowerCase(Locale.ROOT).contains("woodchipper") ? "machines.woodchipper" : "machines.processing";
        case "10_dangerous_drops": return "equipment.drops";
        case "11_tools": return "equipment.tools";
        case "12_mobs":
            if(key.equals("generateOceanTemples") || key.equals("oceanTempleRarity") || key.equals("oceanTempleMinSeparation"))
                return "worldgen.dungeons.oceanTemple";
            if(key.equals("enableStructures") && suffix.equals(".bossprogression")) return "worldgen.dungeons.arenas";
            if(!suffix.isEmpty()) return "entities" + suffix;
            if(key.startsWith("12.F")) return "entities.raids";
            if(key.startsWith("12.E")) return "entities.radiationElementals";
            if(key.isEmpty() || key.startsWith("12.G") || key.startsWith("12.R")) return "entities.glyphids";
            if(key.toLowerCase(Locale.ROOT).contains("villager")) return "entities.villagers";
            return "entities.spawning";
        case "13_radiation": return "radiation.exposure";
        case "14_hazard": return "radiation.materialHazards";
        case "15_structures": return suffix.equals(".settlements") ? settlement(key) : "worldgen.structures" + suffix;
        case "16_biomes": return key.startsWith("17.") ? "radiation.craterBiomes" : "space.biomes";
        case "17_dims": return "space.dimensions";
        case "18_pollution":
            return key.matches("POL_0[367]_.+") ? "client.effects.smog" : "radiation.pollution";
        case "19_weapons": return key.toLowerCase(Locale.ROOT).contains("mace") ? "equipment.mace" : "equipment.weapons";
        case "20_rabies": return "entities.rabies" + suffix;
        case "21_gemini": return "entities.gemini" + suffix;
        case "27_restraints": return key.startsWith("taser") || key.equals("enableTaser") ? "equipment.restraints.taser" : "equipment.restraints" + suffix;
        case "528": return "gameplay.reasim";
        case "less bullshit mode": return "gameplay.simplified";
        default: return category;
        }
    }

    private static String general(String key) {
        switch(key) {
        case "0.00_crashOnThermos":
        case "1.24_enableReflectorCompat":
        case "1.33_enableStatReRegistering":
        case "1.35_enableFluidContainerCompat":
        case "1.40_enableMekanismChanges": return "compatibility";
        case "1.00_enableDebugMode":
        case "1.18_enableExtendedLogging":
        case "1.28_enableSilentCompStackErrors":
        case "1.45_enablePowerNetDiagnostics":
        case "1.46_enableMachineRuntimeDiagnostics": return "debugging";
        case "1.02_enablePlutoniumNetherOre": return "worldgen.ores.nether";
        case "1.03_enableDungeonSpawn": return "worldgen.dungeons";
        case "1.04_enableOresInModdedDimensions": return "worldgen.ores.dimensions";
        case "1.05_enableLandmineSpawn": return "worldgen.structures.hazardous.landmine";
        case "1.06_enableRadHotspotSpawn": return "worldgen.structures.hazardous.sellafieldCrater";
        case "1.07_enableNITANChestSpawn": return "worldgen.structures.powderCaches";
        case "1.15_enableVaultSpawn": return "worldgen.structures.lockedSafe";
        case "1.22_enableCrosshairs":
        case "1.25_enableRenderDistCheck":
        case "1.29_hudOverlayPosition":
        case "1.31_enableSkyboxes":
        case "1.34_enableKeybindOverlap":
        case "1.38_enableSteamParticles":
        case "1.44_hardcoreDarkness":
        case "More_Stars": return "client.display";
        case "1.39_enableSoundExtension":
        case "1.41_normalSoundChannels": return "client.sound";
        case "1.14_enableBomberShortMode":
        case "1.20_enableGuns":
        case "2.0RTM": return "equipment.weapons";
        case "1.27_enableReEval": return "machines.powerNetwork";
        case "1.32_enableImpactWorldProvider":
        case "1.42_threadedAtmospheres":
        case "1.90_maxProbeDistance": return "space.environment";
        case "1.36_enableMOTD":
        case "1.37_enableGuideBook": return "gameplay.playerOnboarding";
        case "1.43_serverSafety": return "gameplay.entityMaintenance";
        case "1.99_enableExpensiveMode": return "gameplay.recipes";
        default: return "gameplay.worldEffects";
        }
    }

    private static String settlement(String key) {
        String root = "worldgen.structures.settlements";
        switch(key) {
        case "restaurants": case "restaurantFrequency": return root + ".restaurant";
        case "stores": case "storeFrequency": return root + ".store";
        case "dataCenters": case "dataCenterFrequency": return root + ".dataCenter";
        case "farms": case "farmFrequency": return root + ".farm";
        case "houses": case "houseFrequency": return root + ".house";
        case "neighborhoods": return root + ".neighborhood";
        default: return root;
        }
    }

    private static String legacySite(String key) {
        switch(key) {
        case "4.00_radioSpawn": return "worldgen.structures.radioStation";
        case "4.01_antennaSpawn": return "worldgen.structures.antenna";
        case "4.02_atomSpawn": return "worldgen.structures.hazardous.powerPlant";
        case "4.04_dungeonSpawn": return "worldgen.dungeons.library";
        case "4.05_relaySpawn": return "worldgen.structures.relay";
        case "4.06_satelliteSpawn": return "worldgen.structures.satelliteDish";
        case "4.09_factorySpawn": return "worldgen.structures.factory";
        case "4.12_barrelSpawn": return "worldgen.structures.hazardous.wasteTank";
        case "4.14_landmineSpawn": return "worldgen.structures.hazardous.landmine";
        case "4.15_radHotspotSpawn": return "worldgen.structures.hazardous.sellafieldCrater";
        case "4.16_vaultSpawn": return "worldgen.structures.lockedSafe";
        case "4.17_geyserWaterSpawn": return "worldgen.environment.waterGeyser";
        case "4.18_geyserChlorineSpawn": return "worldgen.environment.chlorineGeyser";
        case "4.19_geyserVaporSpawn": return "worldgen.environment.vaporGeyser";
        case "4.21_capsuleSpawn": return "worldgen.structures.landingCapsule";
        case "4.22_arcticVaultSpawn": return "worldgen.dungeons.underground.arcticVault";
        case "4.23_jungleDungeonSpawn": return "worldgen.dungeons.jungleTemple";
        case "4.24_pyramidSpawn": return "worldgen.dungeons.underground.ancientTomb";
        default: return "worldgen.inactive";
        }
    }

    static String key(String category, String key) {
        String target = category(category, key);
        if(category.equalsIgnoreCase(target)) return key;
        if(category.equalsIgnoreCase("15_structures.settlements") && !target.equals("worldgen.structures.settlements"))
            return key.endsWith("Frequency") ? "oneInChunks" : "enabled";
        switch(key) {
        case "1.03_enableDungeonSpawn": return "mapFeatures";
        case "5.00_enableStructures": return "mapFeatures";
        case "5.01_structureMinChunks": return "scatteredMinimumSpacingChunks";
        case "5.02_structureMaxChunks": return "scatteredRegionSizeChunks";
        case "1.06_enableRadHotspotSpawn":
        case "1.07_enableNITANChestSpawn":
        case "1.15_enableVaultSpawn":
        case "generateOceanTemples": return "enabled";
        case "oceanTempleRarity": return "oneInRegions";
        case "oceanTempleMinSeparation": return "minimumSpacingBlocks";
        case "2.27S_oilSpawnRate": return "dunaOilOneInChunks";
        case "2.28S_oilSpawnRate": return "laytheOilOneInChunks";
        case "2.29S_gasSpawnRate": return "eveGasOneInChunks";
        case "2.B14_bedrockbChlorocalciteWeight": return "bedrockChlorocalciteWeight";
        case "2.18_cinnebarSpawnRate": return "cinnabarAttemptsPerChunk";
        case "2.L01_malachiteSpawn": return "malachiteAttemptsPerChunk";
        case "2.L02_limestoneSpawn": return "limestoneAttemptsPerChunk";
        case "2.21_oilSpawnRate": return "oilOneInChunks";
        case "2.22_bedrockOilSpawnRate": return "bedrockOilOneInChunks";
        case "2.E00_tikiteSpawnrate": return "trixiteAttemptsPerChunk";
        case "2.0RTM": return "enableNuclearGameplay";
        case "17.B_toggle": return "enableCraterBiomes";
        case "RADWORLD_00_toggle": return "enableRadiationBlockEffects";
        case "RADWORLD_01_amount": return "radiationBlockOperationsPerTick";
        case "RADWORLD_02_minimum": return "radiationBlockEffectsThreshold";
        case "RADWORLD_03_regrow": return "decayDeadGrassAndMycelium";
        case "AMBIENT_00_nether": return "netherAmbientRadiation";
        case "FOG_00_threshold": return "fogRadiationThreshold";
        case "FOG_01_threshold": return "fogOneInChecks";
        case "X528_enableColtanDepsoit": return "enableColtanDeposit";
        case "X528_enableBedrockDepsoit": return "enableBedrockDeposit";
        case "X528_oreColtanFrequency": return "coltanAttemptsPerChunk";
        case "X528_bedrockColtanFrequency": return "bedrockColtanRollBound";
        default:
            if(category.equals(CommonConfig.CATEGORY_DUNGEONS) && !target.equals("worldgen.inactive"))
                return "oneInChunks";
            String plain = key.replaceFirst("^\\d+\\.[a-zA-Z0-9.]+_", "").replaceFirst("^(X528|LBSM|RADIATION_\\d+|RADWORLD_\\d+|HAZ_\\d+|POL_\\d+)_", "");
            if(category.equals(CommonConfig.CATEGORY_ORES)) {
                if(key.startsWith("2.C")) return plain.replaceFirst("Spawn$", "AttemptsPerChunk");
                if(key.matches("2\\.(15|17|19|20|23)_.*"))
                    return plain.replaceFirst("(?i)spawnrate$", "OneInChunks");
                return plain.replaceFirst("(?i)spawnrate$", "AttemptsPerChunk");
            }
            return plain;
        }
    }

    static boolean isRuntime(String category, String legacyKey) {
        String path = category.toLowerCase(Locale.ROOT);
        return path.startsWith("entities.gemini") && !legacyKey.equals("woodcrawlerSpawnWeight") || path.startsWith("worldgen.structures.settlements")
            || path.equals("worldgen.dungeons.arenas") && legacyKey.equals("enableStructures")
            || path.matches("entities\\.(squirrels|squirrelstapler|uap|europalank|bossprogression)")
            || path.equals("equipment.restraints.executioneffects")
            || path.equals("equipment.restraints.taser")
            || path.equals("equipment.mace") || path.equals("machines.woodchipper")
            || legacyKey.matches("1\\.(18|36|37|45|46)_.*")
            || legacyKey.toLowerCase(Locale.ROOT).contains("naturalvillager") || path.equals("entities.sandworm")
                && legacyKey.matches("naturalSpawning|requireAlienSteel|restrictNaturalToExtrasolar|movementDetection|planetaryStructures|.+[Cc]ooldownTicks|maxActivePerDimension");
    }
}
