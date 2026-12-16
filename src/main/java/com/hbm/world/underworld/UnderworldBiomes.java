package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

import java.util.Collections;
import java.util.List;
import java.util.Random;

final class UnderworldBiomes extends WorldChunkManager {
    private static final UnderworldRegion[] TYPES = {
            UnderworldRegion.LIMBO, UnderworldRegion.LUST, UnderworldRegion.GLUTTONY, UnderworldRegion.GREED,
            UnderworldRegion.WRATH, UnderworldRegion.HERESY, UnderworldRegion.VIOLENCE_OUTER,
            UnderworldRegion.BOLGIA_1, UnderworldRegion.CAINA, UnderworldRegion.DIS
    };
    private static final int[] COLORS = {
            0x657051, 0x4C4558, 0x797C84, 0x91806A, 0x3F4D4A,
            0x674642, 0x794443, 0x534853, 0x6B849D, 0x513B43
    };
    private static final float[] TEMPERATURES = {0.65F, 0.5F, 0.05F, 0.7F, 0.5F, 1.6F, 1.9F, 0.8F, 0F, 1.3F};
    private static final BiomeGenBase[] BIOMES = new BiomeGenBase[TYPES.length];

    static void register() {
        int first = UnderworldConfig.biomeBaseID;
        for(int i = 0; i < BIOMES.length; i++) if(BiomeGenBase.getBiomeGenArray()[first + i] != null) {
            throw new IllegalStateException("Underworld biome ID " + (first + i)
                    + " is occupied. Set underworld.biomeBaseID to the start of a free ten-ID range.");
        }
        for(int i = 0; i < BIOMES.length; i++) BIOMES[i] = new CircleBiome(first + i, i);
    }

    static BiomeGenBase forRegion(UnderworldRegion region) {
        if(region == UnderworldRegion.LEGACY) return BiomeGenBase.hell;
        return BIOMES[region == UnderworldRegion.DIS ? TYPES.length - 1 : region.circle - 1];
    }

    @Override public BiomeGenBase getBiomeGenAt(int x, int z) { return forRegion(UnderworldRegion.at(x, z)); }

    @Override public List getBiomesToSpawnIn() { return Collections.emptyList(); }

    @Override public float[] getRainfall(float[] out, int x, int z, int width, int length) {
        int size = width * length;
        if(out == null || out.length < size) return new float[size];
        java.util.Arrays.fill(out, 0, size, 0F);
        return out;
    }

    @Override public BiomeGenBase[] getBiomesForGeneration(BiomeGenBase[] out, int x, int z, int width, int length) {
        return fill(out, x << 2, z << 2, width, length, 4);
    }

    @Override public BiomeGenBase[] loadBlockGeneratorData(BiomeGenBase[] out, int x, int z, int width, int length) {
        return fill(out, x, z, width, length, 1);
    }

    @Override public BiomeGenBase[] getBiomeGenAt(BiomeGenBase[] out, int x, int z, int width, int length, boolean cache) {
        return fill(out, x, z, width, length, 1);
    }

    private BiomeGenBase[] fill(BiomeGenBase[] out, int x, int z, int width, int length, int step) {
        if(out == null || out.length < width * length) out = new BiomeGenBase[width * length];
        for(int i = 0; i < length; i++) for(int j = 0; j < width; j++) {
            out[i * width + j] = getBiomeGenAt(x + j * step, z + i * step);
        }
        return out;
    }

    @Override public boolean areBiomesViable(int x, int z, int radius, List biomes) {
        for(int sz = (z - radius) >> 2; sz <= (z + radius) >> 2; sz++) {
            for(int sx = (x - radius) >> 2; sx <= (x + radius) >> 2; sx++) {
                if(!biomes.contains(getBiomeGenAt(sx << 2, sz << 2))) return false;
            }
        }
        return true;
    }

    @Override public ChunkPosition findBiomePosition(int x, int z, int radius, List biomes, Random random) {
        ChunkPosition match = null;
        int count = 0;
        for(int sz = (z - radius) >> 2; sz <= (z + radius) >> 2; sz++) {
            for(int sx = (x - radius) >> 2; sx <= (x + radius) >> 2; sx++) {
                if(biomes.contains(getBiomeGenAt(sx << 2, sz << 2)) && random.nextInt(++count) == 0) {
                    match = new ChunkPosition(sx << 2, 0, sz << 2);
                }
            }
        }
        return match;
    }

    private static final class CircleBiome extends BiomeGenBase {
        private final int color;

        private CircleBiome(int id, int index) {
            super(id);
            color = COLORS[index];
            setBiomeName(index == 6 ? "Violence" : index == 7 ? "Malebolge" : index == 8 ? "Cocytus" : TYPES[index].name);
            setColor(color);
            setTemperatureRainfall(TEMPERATURES[index], 0F);
            setDisableRain();
            spawnableMonsterList.clear();
            spawnableCreatureList.clear();
            spawnableCaveCreatureList.clear();
            spawnableWaterCreatureList.clear();
        }

        @SideOnly(Side.CLIENT)
        @Override public int getBiomeGrassColor(int x, int y, int z) { return color; }

        @SideOnly(Side.CLIENT)
        @Override public int getBiomeFoliageColor(int x, int y, int z) { return color; }
    }
}
