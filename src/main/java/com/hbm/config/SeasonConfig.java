package com.hbm.config;

import com.hbm.world.season.Season;
import cpw.mods.fml.common.FMLLog;
import net.minecraftforge.common.config.Configuration;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public final class SeasonConfig {
    private static final String CATEGORY = "seasons";

    public static boolean enabled;
    public static Map<Integer, Float> biomeStrengths = Collections.emptyMap();
    private static Map<Integer, Float> dimensionStrengths = Collections.emptyMap();
    private static final Map<Season, Integer> durations = new EnumMap<>(Season.class);

    private SeasonConfig() { }

    public static void loadFromConfig(Configuration config) {
        enabled = config.getBoolean("enabled", CATEGORY, false, "Enable the seasonal calendar in configured dimensions.");
        dimensionStrengths = readStrengths(config, "dimensionStrengths", new String[] { "0=1.0" },
                "Entries are dimensionID=strength (0 to 2). Missing IDs and zero disable seasons in that dimension.");
        biomeStrengths = readStrengths(config, "biomeStrengths", new String[0],
                "Entries are biomeID=strength (0 to 2). Zero keeps native conditions. Missing IDs use the biome's climate.");
        for(Season season : Season.values()) {
            float days = config.getFloat(season.key + "Days", CATEGORY, 7F, 0.001F, 365F,
                    "Length in active Minecraft days of 24000 server ticks each. Sleep and time commands do not advance the calendar.");
            durations.put(season, Math.round(days * 24000F));
        }
    }

    public static int duration(Season season) {
        return durations.get(season);
    }

    public static float dimensionStrength(int id) {
        return enabled ? dimensionStrengths.getOrDefault(id, 0F) : 0F;
    }

    private static Map<Integer, Float> readStrengths(Configuration config, String key, String[] defaults, String comment) {
        Map<Integer, Float> strengths = new HashMap<>();
        for(String entry : config.get(CATEGORY, key, defaults, comment).getStringList()) {
            String[] pair = entry.split("=", 2);
            try {
                if(pair.length != 2) throw new NumberFormatException();
                int id = Integer.parseInt(pair[0].trim());
                float strength = Float.parseFloat(pair[1].trim());
                if(!Float.isFinite(strength) || strength < 0F || strength > 2F) throw new NumberFormatException();
                strengths.put(id, strength);
            } catch(NumberFormatException invalid) {
                FMLLog.warning("[HBM] Ignoring invalid seasons.%s entry '%s'. Expected an ID and a strength from 0 to 2.", key, entry);
            }
        }
        return Collections.unmodifiableMap(strengths);
    }
}
