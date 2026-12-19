package com.hbm.config;

import net.minecraftforge.common.config.Configuration;

public final class BibleConfig {
    private static final String CATEGORY = "biblemode";
    public static boolean enabled;
    public static int locustInterval, saltInterval, fissureInterval, cityInterval, blocksPerTick;
    private static int[] dimensions;
    private static int minX, maxX, minZ, maxZ;

    private BibleConfig() { }

    public static void loadFromConfig(Configuration config) {
        enabled = config.get(CATEGORY, "enabled", false, "Enable automatic Bible mode events. Requires restart.").getBoolean(false);
        dimensions = config.get(CATEGORY, "allowedDimensions", new int[] {0}, "Dimension IDs where Bible mode events can run. An empty list disables events.").getIntList();
        minX = coordinate(config, "minX", -30000000);
        maxX = coordinate(config, "maxX", 29999999);
        minZ = coordinate(config, "minZ", -30000000);
        maxZ = coordinate(config, "maxZ", 29999999);
        locustInterval = interval(config, "locustIntervalSeconds", 900);
        saltInterval = interval(config, "saltIntervalSeconds", 1800);
        fissureInterval = interval(config, "fissureIntervalSeconds", 3600);
        cityInterval = interval(config, "cityIntervalSeconds", 7200);
        blocksPerTick = config.get(CATEGORY, "blocksPerTick", 24,
                "Maximum block candidates processed per dimension per tick. Zero disables block changes and terrain events.",
                0, 64).getInt();
    }

    private static int coordinate(Configuration config, String name, int fallback) {
        return config.get(CATEGORY, name, fallback, "Inclusive event region boundary in block coordinates.",
                -30000000, 29999999).getInt();
    }

    private static int interval(Configuration config, String name, int fallback) {
        return 20 * config.get(CATEGORY, name, fallback,
                "Seconds between successful events of this type per dimension. Zero disables this type.",
                0, 86400).getInt();
    }

    public static boolean allowsDimension(int dimension) {
        if (!enabled || minX > maxX || minZ > maxZ) return false;
        for (int allowed : dimensions) if (allowed == dimension) return true;
        return false;
    }

    public static boolean contains(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }
}
