package com.hbm.config;

import net.minecraftforge.common.config.Configuration;

public final class UnderworldConfig {
    public static boolean transport = true, atmosphere = true;
    public static int dimension = -39, executions = 100;

    private UnderworldConfig() { }

    public static void loadFromConfig(Configuration config) {
        String category = "underworld";
        config.setCategoryComment(category, "Greek Underworld settings. Restart after changing these values.");
        dimension = config.getInt("dimensionID", category, -39, -4096, 4096,
                "An unused Forge dimension ID. Keep this ID consistent between server and clients and across saves.");
        executions = config.getInt("executionThreshold", category, 100, 1, Integer.MAX_VALUE,
                "Cumulative villager executions required for Underworld transport after death.");
        transport = config.getBoolean("transportOnDeath", category, true,
                "Send eligible players to the Underworld when they respawn. Existing visitors can still escape when disabled.");
        atmosphere = config.getBoolean("atmosphere", category, true,
                "Enable local fog, ambient sounds and ferryman messages. Use the same setting on clients for fog.");
    }
}
