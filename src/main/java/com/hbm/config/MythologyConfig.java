package com.hbm.config;

import net.minecraftforge.common.config.Configuration;

public final class MythologyConfig {
    public static final Creature MINOTAUR = new Creature("minotaur", 100, 10, 100, 85);
    public static final Creature RAM = new Creature("goldenRam", 32, 4, 1, 170);
    public static final Creature CETUS = new Creature("cetus", 250, 15, 2, 75);
    public static final Creature CHARYBDIS = new Creature("charybdis", 320, 12, 1, 600);
    public static final Creature CHIMERA = new Creature("chimera", 125, 9, 3, 55);

    public static int fleeceRegrowth = 48000;
    public static final float DEFAULT_WHIRLPOOL_RADIUS = 11.5F;
    public static float whirlpoolRange = DEFAULT_WHIRLPOOL_RADIUS;
    public static int cetusSpawnChance = 120, charybdisSpawnChance = 180;
    public static int cetusSeparation = 384, charybdisSeparation = 512;
    public static float whirlpoolStrength = 0.12F;
    public static int whirlpoolDuration = 160;
    public static boolean minotaurBreaksBlocks = true;
    public static int labyrinthDimension = -40;
    public static boolean cetusBreaksBlocks = true;
    public static boolean chimeraVenom = true;
    public static int venomTicks = 100;

    private MythologyConfig() { }

    public static void loadFromConfig(Configuration config) {
        for (Creature creature : new Creature[] { MINOTAUR, RAM, CETUS, CHARYBDIS, CHIMERA }) {
            creature.load(config);
        }
        fleeceRegrowth = config.get(RAM.category, "fleeceRegrowthTicks", 48000, "Loaded grazing ticks required before fleece can be sheared again.", 24000, 2400000).getInt();
        minotaurBreaksBlocks = config.get(MINOTAUR.category, "chargeBreaksWeakBlocks", true, "Charges break weak obstacles when mobGriefing is enabled.").getBoolean(true);
        labyrinthDimension = config.getInt("dimensionID", MINOTAUR.category, -40, -4096, 4096,
                "Dedicated labyrinth dimension. Use an unused ID and keep it stable for existing saves.");
        cetusBreaksBlocks = config.get(CETUS.category, "breaksWeakCoastalBlocks", true, "Surface strikes break weak coastal blocks when mobGriefing is enabled.").getBoolean(true);
        whirlpoolRange = number(config, CHARYBDIS.category, "whirlpoolRange", DEFAULT_WHIRLPOOL_RADIUS, 6, 32, "Radius of the whirlpool in blocks.");
        cetusSpawnChance = oceanChance(config, CETUS, 120);
        charybdisSpawnChance = oceanChance(config, CHARYBDIS, 180);
        cetusSeparation = oceanSeparation(config, CETUS, 384);
        charybdisSeparation = oceanSeparation(config, CHARYBDIS, 512);
        whirlpoolStrength = number(config, CHARYBDIS.category, "whirlpoolStrength", 0.12, 0.02, 0.3, "Maximum added speed per tick near the mouth.");
        whirlpoolDuration = config.get(CHARYBDIS.category, "whirlpoolTicks", 160, "Duration of one whirlpool in ticks, including feeding.", 60, 320).getInt();
        chimeraVenom = config.get(CHIMERA.category, "venom", true, "Enable the snake head's venom.").getBoolean(true);
        venomTicks = config.get(CHIMERA.category, "venomTicks", 100, "Duration of vanilla Poison in ticks.", 20, 600).getInt();
    }

    private static float number(Configuration config, String category, String key,
            double fallback, double minimum, double maximum, String comment) {
        return (float) config.get(category, key, fallback, comment, minimum, maximum).getDouble();
    }

    private static int oceanChance(Configuration config, Creature creature, int fallback) {
        return config.get(creature.category, "spawnAttemptChance", fallback,
            "One in this many 1,200-tick Overworld rolls may attempt a single natural spawn. Zero disables attempts.", 0, 100000).getInt();
    }

    private static int oceanSeparation(Configuration config, Creature creature, int fallback) {
        return config.get(creature.category, "minimumSeparation", fallback,
            "Horizontal distance in blocks required between natural spawn sites and living creatures of this species.", 128, 2048).getInt();
    }

    public static final class Creature {
        private final String category;
        private final int defaultHealth, defaultDamage, defaultWeight, defaultCooldown;
        public boolean naturalSpawning = true;
        public boolean specialAbilities = true;
        public float health, damage;
        public int spawnWeight, cooldown;

        private Creature(String name, int health, int damage, int weight, int cooldown) {
            category = "entities.mythology." + name;
            defaultHealth = health;
            defaultDamage = damage;
            defaultWeight = weight;
            defaultCooldown = cooldown;
            this.health = health;
            this.damage = damage;
            this.spawnWeight = weight;
            this.cooldown = cooldown;
        }

        private void load(Configuration config) {
            naturalSpawning = config.get(category, "naturalSpawning", true, "Allow this creature to spawn naturally. Eggs still work.").getBoolean(true);
            specialAbilities = config.get(category, "specialAbilities", true, "Enable charged attacks, ram flight, or whirlpools, depending on the creature.").getBoolean(true);
            health = number(config, category, "health", defaultHealth, 1, 1024, "Maximum health points for newly spawned creatures.");
            damage = number(config, category, "attackDamage", defaultDamage, 0, 100, "Base damage dealt before individual attacks apply their modifiers.");
            String spawnDescription = this == MINOTAUR ? "Percentage chance that a deep labyrinth lair contains a Minotaur."
                : this == RAM ? "Chance out of 240 for a Golden Ram spawn attempt every 600 ticks in the Overworld."
                : this == CETUS || this == CHARYBDIS ? "Legacy enable switch for aquatic encounters. Use spawnAttemptChance to set rarity."
                : "Relative weight in the biome's natural spawn list.";
            spawnWeight = config.get(category, "spawnWeight", defaultWeight, spawnDescription + " Zero prevents natural spawning.", 0, 100).getInt();
            cooldown = config.get(category, "specialCooldownTicks", defaultCooldown, "Minimum recovery before the next special ability.", 20, 72000).getInt();
        }

        public boolean canSpawnNaturally() {
            return naturalSpawning && spawnWeight > 0;
        }
    }
}
