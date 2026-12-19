package com.hbm.world.season;

import net.minecraft.world.biome.BiomeGenBase;

import java.util.Map;

public final class SeasonClimate {
    public final Season season;
    public final float dimensionStrength;
    public final Map<Integer, Float> biomeStrengths;

    public SeasonClimate(Season season, float dimensionStrength, Map<Integer, Float> biomeStrengths) {
        this.season = season;
        this.dimensionStrength = dimensionStrength;
        this.biomeStrengths = biomeStrengths;
    }

    float strength(BiomeGenBase biome) {
        Float configured = biomeStrengths.get(biome.biomeID);
        if(configured != null) return dimensionStrength * configured;
        if(biome.getEnableSnow()) return dimensionStrength * 0.4F;
        if(!biome.canSpawnLightningBolt() || biome.getFloatRainfall() >= 0.85F) return dimensionStrength * 0.3F;
        if(biome.getFloatTemperature(0, 64, 0) >= 1F) return dimensionStrength * 0.5F;
        return dimensionStrength;
    }
}
