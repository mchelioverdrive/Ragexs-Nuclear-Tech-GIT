package com.hbm.world.gen.terrain;

import com.hbm.config.WorldConfig;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenDesert;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

/** Shared abundance rules for the existing petroleum generators. */
public final class PetroleumDistribution {
	private PetroleumDistribution() { }

	public static double multiplier(World world, int chunkX, int chunkZ) {
		// Sample the source chunk's natural biome without loading any neighboring chunks.
		BiomeGenBase biome = world.getWorldChunkManager().getBiomeGenAt((chunkX << 4) + 8, (chunkZ << 4) + 8);
		boolean desert = biome.getBiomeClass() == BiomeGenDesert.class
			|| (BiomeDictionary.isBiomeOfType(biome, Type.HOT)
				&& BiomeDictionary.isBiomeOfType(biome, Type.DRY)
				&& BiomeDictionary.isBiomeOfType(biome, Type.SANDY));
		return desert ? WorldConfig.desertPetroleumMultiplier : WorldConfig.ordinaryPetroleumMultiplier;
	}

	public static long chunkSeed(World world, int chunkX, int chunkZ, long salt) {
		long value = world.getSeed() ^ (long)world.provider.dimensionId * 0x9E3779B97F4A7C15L;
		value += (long)chunkX * 341873128712L + (long)chunkZ * 132897987541L + salt;
		value ^= value >>> 33;
		value *= 0xff51afd7ed558ccdL;
		return value ^ value >>> 33;
	}
}
