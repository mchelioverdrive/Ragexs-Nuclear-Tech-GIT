package com.hbm.config;

import java.util.Random;

import com.hbm.main.MainRegistry;
import com.hbm.world.squirrelstapler.StaplerWorldType;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

public class StructureConfig {
    public static int enableStructures = 2;
    public static int structureMinChunks = 8;
    public static int structureMaxChunks = 24;
    public static int siroccoSelectionSlots = 512, staplerLandmarkOneInChunks = 40;
    public static double lootAmountFactor = 1D;

    private static final String STRUCTURES = "worldgen.structures";
    private static final String DUNGEONS = "worldgen.dungeons";
    private static final String ENVIRONMENT = "worldgen.environment";
    private static boolean structures = true, dungeons = true;

    public enum Feature {
        RADIO(STRUCTURES, "radioStation"), ANTENNA(STRUCTURES, "antenna"),
        ATOM(STRUCTURES, "hazardous.powerPlant"), LIBRARY(DUNGEONS, "library"),
        RELAY(STRUCTURES, "relay"), SATELLITE(STRUCTURES, "satelliteDish"),
        FACTORY(STRUCTURES, "factory"),
        RETIRED_WASTE_TANK(STRUCTURES, "hazardous.wasteTank", 0, null),
        VAULT(DUNGEONS, "underground.arcticVault"), TOMB(DUNGEONS, "underground.ancientTomb"),
        JUNGLE(DUNGEONS, "jungleTemple"),
        RUIN_1(STRUCTURES, "scattered.ruinOne", 1, "weight"),
        RUIN_2(STRUCTURES, "scattered.ruinTwo", 1, "weight"),
        RUIN_3(STRUCTURES, "scattered.ruinThree", 1, "weight"),
        RUIN_4(STRUCTURES, "scattered.ruinFour", 1, "weight"),
        DESERT_HOUSE_1(STRUCTURES, "scattered.desertHouseOne", 1, "weight"),
        DESERT_HOUSE_2(STRUCTURES, "scattered.desertHouseTwo", 1, "weight"),
        LAB_1(STRUCTURES, "hazardous.scatteredLabOne", 1, "weight"),
        LAB_2(STRUCTURES, "hazardous.scatteredLabTwo", 1, "weight"),
        WORKSHOP(STRUCTURES, "scattered.taigaWorkshop", 2, "oneInCandidates"),
        RURAL_HOUSE(STRUCTURES, "scattered.ruralHouse", 2, "weight"),
        OFFICE(STRUCTURES, "scattered.office", 1, "weight"),
        CORNER_OFFICE(STRUCTURES, "scattered.cornerOffice", 1, "weight"),
        SILO(STRUCTURES, "hazardous.scatteredSilo", 4, "oneInCandidates"),
        BUNKER(DUNGEONS, "underground.scatteredBunker", 6, "oneInCandidates"),
        WATER_GEYSER(ENVIRONMENT, "waterGeyser"), CHLORINE_GEYSER(ENVIRONMENT, "chlorineGeyser"),
        VAPOR_GEYSER(ENVIRONMENT, "vaporGeyser"), PINK_TREE(ENVIRONMENT, "pinkTree", 1000, "oneInChunks"),
        KEYHOLE_STONE(ENVIRONMENT, "keyholeStone", 4, "oneInChunks"),
        CAPSULE(STRUCTURES, "landingCapsule"), SAFE(STRUCTURES, "lockedSafe", true),
        POWDER_CACHES(STRUCTURES, "powderCaches", 1, "oneInWorlds", 1, true),
        IMPACT_CRATER(STRUCTURES, "impactCrater", true),
        ICE_SPIKE_CACHE(STRUCTURES, "iceSpikeCache", 32, "oneInChunks", 24),
        OCEAN_TEMPLE(DUNGEONS, "oceanTemple", true),
        GHAST_ARENA(DUNGEONS, "arenas.giantGhast", 1, "oneInCandidates"),
        GOLEM_ARENA(DUNGEONS, "arenas.giantMagmaGolem", 1, "oneInCandidates"),
        ENDERMAN_ARENA(DUNGEONS, "arenas.giantEnderman", 1, "oneInCandidates"),
        MARTIAN_BASE(DUNGEONS, "underground.martianBase", 1, "oneInWorlds"),
        MINING_OUTPOST(STRUCTURES, "sirocco.miningOutpost", 1, "weight"),
        SURVEY_WRECK(STRUCTURES, "sirocco.surveyWreck", 1, "weight"),
        RESEARCH_RUIN(STRUCTURES, "sirocco.researchRuin", 1, "weight"),
        EXCAVATION(STRUCTURES, "sirocco.excavation", 1, "weight"),
        WORM_TRENCH(ENVIRONMENT, "wormTrench", 2, "weight"),
        GARDENER_NEST(DUNGEONS, "underground.gardenerNest"),
        WRETCH_CAMP(STRUCTURES, "wretchCamp"),
        RESTAURANT(STRUCTURES, "settlements.restaurant", true), STORE(STRUCTURES, "settlements.store", true),
        DATA_CENTER(STRUCTURES, "settlements.dataCenter", true), FARM(STRUCTURES, "settlements.farm", true),
        HOUSE(STRUCTURES, "settlements.house", true), NEIGHBORHOOD(STRUCTURES, "settlements.neighborhood", 75, "selectionPercent", 1, true),
        STAPLER_CABIN(STRUCTURES, "staplerCabin", 1, "oneInWorlds"),
        STAPLER_BLIND(STRUCTURES, "staplerLandmarks.brokenBlind", 1, "weight"),
        STAPLER_POST(STRUCTURES, "staplerLandmarks.stillPost", 1, "weight"),
        STAPLER_CAIRN(STRUCTURES, "staplerLandmarks.echoCairn", 1, "weight"),
        MINOTAUR_LABYRINTH(DUNGEONS, "minotaurLabyrinth", 240, "oneInChunks"),
        GREAT_PYRAMIDS(STRUCTURES, "greatPyramids", 4, "oneInCandidates"),
        TAX_ADMINISTRATION(STRUCTURES, "taxAdministration", 6, "oneInCandidates"),
        DESERT_RESEARCH_SITE(STRUCTURES, "desertResearchSite", 7, "oneInCandidates"),
        RESIDENTIAL_SUBURBS(STRUCTURES, "residentialSuburbs", 4, "oneInCandidates"),
        INDUSTRIAL_STORAGE(STRUCTURES, "industrialStorage", 3, "oneInCandidates"),
        MEAT_PROCESSING_FACILITY(STRUCTURES, "scattered.meatProcessingFacility", 1, "weight"),
        UNDERGROUND_RESEARCH(DUNGEONS, "underground.researchFacility", 6, "oneInCandidates"),
        LAND_OIL_WELL(STRUCTURES, "landOilWell", 4, "oneInChunks"),
        OFFSHORE_OIL_RIG(STRUCTURES, "offshoreOilRig", 4, "oneInChunks"),
        MASSIVE_PYRAMID(DUNGEONS, "massivePyramid", 4, "oneInChunks"),
        GLACIER(ENVIRONMENT, "glacier");

        public final String category;
        private final String family, frequencyKey;
        private final int defaultFrequency, defaultAttempts;
        private final boolean externalToggle;
        private Rule rule;

        Feature(String family, String name) { this(family, name, false); }
        Feature(String family, String name, boolean externalToggle) { this(family, name, 1, null, 1, externalToggle); }
        Feature(String family, String name, int frequency, String frequencyKey) {
            this(family, name, frequency, frequencyKey, 1);
        }
        Feature(String family, String name, int frequency, String frequencyKey, int attempts) {
            this(family, name, frequency, frequencyKey, attempts, false);
        }
        Feature(String family, String name, int frequency, String frequencyKey, int attempts, boolean externalToggle) {
            this.family = family;
            this.category = family + "." + name;
            this.defaultFrequency = frequency;
            this.frequencyKey = frequencyKey;
            this.defaultAttempts = attempts;
            this.externalToggle = externalToggle;
            this.rule = new Rule(true, frequency, attempts, 0, 255, "massivePyramid".equals(name) ? 16 : 0, new int[0], new int[0]);
        }

        void load(Configuration config) {
            boolean enabled = externalToggle || config.getBoolean("enabled", category, true, "Allow natural generation of this feature. The category master also applies.");
            int frequency = defaultFrequency;
            if(frequencyKey != null) {
                String description;
                switch(frequencyKey) {
                case "weight": description = "Relative selection weight in the applicable pool. Zero removes this entry."; break;
                case "selectionPercent": description = "Chance that an eligible house candidate also attempts a neighborhood. Zero disables neighborhoods."; break;
                case "oneInWorlds": description = "One-in-N chance per world seed for this fixed site. Zero disables it."; break;
                default: description = "One-in-N chance per " + ("oneInChunks".equals(frequencyKey) ? "chunk" : "eligible candidate") + ". Higher is rarer. Zero disables this feature.";
                }
                frequency = config.getInt(frequencyKey, category, frequency, 0, "selectionPercent".equals(frequencyKey) ? 100 : 1000000, description);
            }
            int attempts = defaultAttempts;
            if(this == ICE_SPIKE_CACHE || this == KEYHOLE_STONE || this == CAPSULE || this == SAFE || this == PINK_TREE
                || this == WATER_GEYSER || this == CHLORINE_GEYSER || this == VAPOR_GEYSER || this == IMPACT_CRATER) {
                attempts = config.getInt("attemptsPerChunk", category, attempts, 0, 64,
                    "Placement candidates to try after a successful chunk roll. Zero disables generation.");
            }
            int minimumY = config.getInt("minimumY", category, 0, 0, 255,
                "Lowest accepted generation anchor Y, in blocks. Zero includes the bottom of the world.");
            int maximumY = config.getInt("maximumY", category, 255, 0, 255,
                "Highest accepted generation anchor Y, in blocks. Existing terrain and footprint requirements still apply.");
            if(minimumY > maximumY)
                MainRegistry.logger.warn("RTM configuration {} has minimumY > maximumY; generation for this entry is disabled until corrected.", category);
            int spacing = 0;
            if(this != OCEAN_TEMPLE && this != MARTIAN_BASE && this != POWDER_CACHES && this != STAPLER_CABIN
                && this != GHAST_ARENA && this != GOLEM_ARENA && this != ENDERMAN_ARENA && this != GARDENER_NEST && this != WRETCH_CAMP
                && this != RESTAURANT && this != STORE && this != DATA_CENTER && this != FARM && this != HOUSE && this != NEIGHBORHOOD) {
                spacing = config.getInt("minimumSpacingChunks", category, this == MASSIVE_PYRAMID ? 16 : 0, 0, 1024,
                    "Minimum horizontal chunk spacing between eligible anchors of this feature. Positive values restrict anchors to a seed-shifted grid; zero leaves native spacing.");
            }
            int[] dimensions = CommonConfig.createConfigIntList(config, category, "allowedDimensions",
                "Additional allowlist of numeric dimension IDs. Empty uses the generator's native dimensions. An allowlist cannot add generator support to a dimension.", new int[0]);
            int[] biomes = CommonConfig.createConfigIntList(config, category, "allowedBiomes",
                "Additional allowlist of numeric biome IDs, 0 through 255. Empty uses native terrain and biome rules.", new int[0]);
            for(int biome : biomes) if(biome < 0 || biome > 255)
                MainRegistry.logger.warn("RTM configuration {}.allowedBiomes contains invalid biome ID {}; that ID cannot match.", category, biome);
            rule = new Rule(enabled, frequency, attempts, minimumY, maximumY, spacing, dimensions, biomes);
        }

        /** Includes master and local gates, before any world lookup, coordinates or RNG. */
        public boolean enabled(World world) { return enabledInDimension(world, world.provider.dimensionId); }

        public boolean enabledInDimension(World world, int dimension) {
            return !world.isRemote && rule.enabled && rule.frequency > 0 && rule.attempts > 0 && rule.minimumY <= rule.maximumY
                && (family.equals(ENVIRONMENT) || masterEnabled(world, family.equals(DUNGEONS)))
                && (rule.dimensions.length == 0 || contains(rule.dimensions, dimension));
        }

        public int frequency() { return rule.frequency; }
        public int minimumSpacingBlocks() { return rule.spacing * 16; }

        public boolean selectedInWorld(World world) {
            return enabled(world) && (frequency() == 1
                || new Random(world.getSeed() ^ (ordinal() * 0x9e3779b97f4a7c15L)).nextInt(frequency()) == 0);
        }

        public int weight(World world, int cx, int cz) {
            return enabled(world) && acceptsChunk(world, cx, cz) ? frequency() : 0;
        }
        public int attempts() { return rule.attempts; }
        public int minimumY() { return rule.minimumY; }
        public int maximumY() { return rule.maximumY; }
        public boolean customHeight() { return rule.minimumY != 0 || rule.maximumY != 255; }
        public boolean acceptsHeight(int y) { return y >= rule.minimumY && y <= rule.maximumY; }
        public boolean hasBiomeRestrictions() { return rule.biomes.length != 0; }
        public boolean acceptsBiome(BiomeGenBase biome) {
            return rule.biomes.length == 0 || biome != null && contains(rule.biomes, biome.biomeID);
        }
        public boolean acceptsBiome(World world, int x, int z) {
            return rule.biomes.length == 0 || acceptsBiome(world.getWorldChunkManager().getBiomeGenAt(x, z));
        }

        public boolean acceptsChunk(World world, int chunkX, int chunkZ) {
            int gap = rule.spacing;
            if(gap <= 1) return true;
            long salt = world.getSeed() ^ (ordinal() * 0x9e3779b97f4a7c15L);
            return Math.floorMod(chunkX, gap) == Math.floorMod((int)salt, gap)
                && Math.floorMod(chunkZ, gap) == Math.floorMod((int)(salt >>> 32), gap);
        }

        public boolean roll(World world, Random random, int chunkX, int chunkZ, int oneIn) {
            return oneIn > 0 && enabled(world) && acceptsChunk(world, chunkX, chunkZ) && random.nextInt(oneIn) == 0;
        }
    }

    public static void loadFromConfig(Configuration config) {
        structures = config.getBoolean("enabled", STRUCTURES, true, "Master for natural RTM structures, including settlements and hazardous structures. Existing blocks and records are retained.");
        dungeons = config.getBoolean("enabled", DUNGEONS, true, "Master for natural RTM dungeons, underground facilities and boss arenas. Existing blocks and records are retained.");
        enableStructures = mapFeatures(config, CommonConfig.CATEGORY_STRUCTURES, "5.00_enableStructures",
            "World flag policy for the scattered pool, settlements and historically map-gated sites.");
        structureMaxChunks = config.get(CommonConfig.CATEGORY_STRUCTURES, "5.02_structureMaxChunks", 24,
            "Scattered placement grid size in chunks. Zero disables this pool. At most one anchor is selected per region.", 0, 1024).getInt();
        structureMinChunks = config.get(CommonConfig.CATEGORY_STRUCTURES, "5.01_structureMinChunks", 8,
            "Minimum chunk gap between scattered grid anchors. Zero removes the gap. Must be less than the grid size.", 0, 1023).getInt();
        if(structureMaxChunks != 0 && structureMinChunks >= structureMaxChunks)
            MainRegistry.logger.warn("RTM scattered generation is disabled: scatteredMinimumSpacingChunks must be less than scatteredRegionSizeChunks.");
        lootAmountFactor = config.get(CommonConfig.CATEGORY_STRUCTURES, "5.03_lootAmountFactor", 1D,
            "Loot quantity multiplier for generated structure inventories. Zero leaves those inventories empty.", 0D, 100D).getDouble();
        siroccoSelectionSlots = config.getInt("selectionSlots", STRUCTURES + ".sirocco", 512, 0, 10000000,
            "Roll bound per Sirocco chunk for the outposts, wrecks, ruins, excavations and worm trench. The chance of each is its weight divided by this bound or the total eligible weight, whichever is larger. Zero disables the pool.");
        staplerLandmarkOneInChunks = config.getInt("oneInChunks", STRUCTURES + ".staplerLandmarks", 40, 0, 1000000,
            "One-in-N chance per eligible Squirrel Stapler chunk to select a landmark. Higher is rarer; zero disables all landmarks.");
        for(Feature feature : Feature.values()) if(feature != Feature.RETIRED_WASTE_TANK) feature.load(config);
    }

    public static int mapFeatures(Configuration config, String category, String key, String description) {
        Property property = config.get(category, key, "flag", description
            + " Accepted values: true always allows, false disables, flag follows the world's Generate Structures option.");
        String flag = property.getString().trim();
        int parsed = CommonConfig.parseStructureFlag(flag);
        if(parsed == 2 && !flag.equalsIgnoreCase("flag"))
            MainRegistry.logger.warn("RTM configuration {}.{} = '{}' is invalid; using the world's Generate Structures option.", category, key, flag);
        return parsed;
    }

    public static boolean masterEnabled(World world, boolean dungeon) {
        return !world.isRemote && (dungeon ? dungeons : structures);
    }

    public static boolean allowedByMapFlag(World world, int flag) {
        return flag == 1 || flag == 2 && world.getWorldInfo().isMapFeaturesEnabled();
    }

    public static boolean allowsLegacySites(World world) {
        return !StaplerWorldType.suppressStructures(world) && allowedByMapFlag(world, GeneralConfig.enableDungeons);
    }

    private static boolean contains(int[] values, int sought) {
        for(int value : values) if(value == sought) return true;
        return false;
    }

    private static final class Rule {
        final boolean enabled;
        final int frequency, attempts, minimumY, maximumY, spacing;
        final int[] dimensions, biomes;
        Rule(boolean enabled, int frequency, int attempts, int minimumY, int maximumY, int spacing, int[] dimensions, int[] biomes) {
            this.enabled = enabled;
            this.frequency = frequency;
            this.attempts = attempts;
            this.minimumY = minimumY;
            this.maximumY = maximumY;
            this.spacing = spacing;
            this.dimensions = dimensions;
            this.biomes = biomes;
        }
    }
}
