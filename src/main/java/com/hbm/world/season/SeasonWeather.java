package com.hbm.world.season;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

public final class SeasonWeather {
    private static final float SNOW_THRESHOLD = 0.15F;
    // Forge providers still decide whether snow can settle. Limit the temperature change to live weather,
    // since they also use the same vanilla method while populating chunks.
    private static final ThreadLocal<World> WEATHER_CHECK = new ThreadLocal<>();

    private SeasonWeather() { }

    public static boolean canSnowAt(Object access, int x, int y, int z, boolean checkLight) {
        World world = (World) access;
        if(Seasons.climate(world) == null) return world.func_147478_e(x, y, z, checkLight);
        World previous = WEATHER_CHECK.get();
        WEATHER_CHECK.set(world);
        try {
            return world.func_147478_e(x, y, z, checkLight);
        } finally {
            if(previous == null) WEATHER_CHECK.remove();
            else WEATHER_CHECK.set(previous);
        }
    }

    public static float snowTemperature(Object source, int x, int y, int z, Object access) {
        World world = (World) access;
        BiomeGenBase biome = (BiomeGenBase) source;
        float temperature = biome.getFloatTemperature(x, y, z);
        if(WEATHER_CHECK.get() != world) return temperature;

        SeasonClimate climate = Seasons.climate(world);
        if(climate == null) return temperature;
        float strength = climate.strength(biome);
        if(strength == 0F) return temperature;
        if(!hasPrecipitation(biome)) return Float.POSITIVE_INFINITY;
        return adjustTemperature(temperature, climate, strength);
    }

    static float adjustTemperature(float temperature, SeasonClimate climate, float strength) {
        float adjusted = temperature + climate.season.temperature * strength;
        // Vanilla accumulation includes the boundary, while its rain renderer also includes it.
        return adjusted == SNOW_THRESHOLD ? Math.nextDown(adjusted) : adjusted;
    }

    public static boolean nativeSnowFlag(Object source, Object access) {
        BiomeGenBase biome = (BiomeGenBase) source;
        SeasonClimate climate = Seasons.climate((World) access);
        return biome.getEnableSnow() && (climate == null || climate.strength(biome) == 0F);
    }

    public static boolean canRain(Object source, Object access) {
        BiomeGenBase biome = (BiomeGenBase) source;
        SeasonClimate climate = Seasons.climate((World) access);
        return biome.canSpawnLightningBolt()
                || (biome.getEnableSnow() && climate != null && climate.strength(biome) > 0F);
    }

    public static void fillWithRain(Object block, Object access, int x, int y, int z) {
        World world = (World) access;
        SeasonClimate climate = Seasons.climate(world);
        if(climate != null) {
            BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
            if(climate.strength(biome) > 0F && canSnowAt(world, x, y + 1, z, false)) return;
        }
        ((Block) block).fillWithRain(world, x, y, z);
    }

    private static boolean hasPrecipitation(BiomeGenBase biome) {
        return biome.canSpawnLightningBolt() || biome.getEnableSnow();
    }
}
