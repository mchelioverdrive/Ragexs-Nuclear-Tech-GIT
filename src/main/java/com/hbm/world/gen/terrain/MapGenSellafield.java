package com.hbm.world.gen.terrain;

import com.hbm.blocks.ModBlocks;
import com.hbm.config.WorldConfig;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.world.gen.structure.StructurePopulation;
import com.hbm.world.gen.structure.StructureSiteTerrain;
import java.util.Random;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.gen.MapGenBase;

/** Generates a radiation crater against one chunk's storage, without loading its neighbors. */
public class MapGenSellafield extends MapGenBase {

	private Chunk chunk;
	private boolean changed;
	private boolean forced;

	public MapGenSellafield() {
		range = 4;
	}

	public void generate(IChunkProvider provider, World world, Chunk target) {
		chunk = target;
		changed = false;
		try {
			func_151539_a(provider, world, target.xPosition, target.zPosition, null);
			if(changed) {
				target.generateSkylightMap();
				target.setChunkModified();
			}
		} finally {
			chunk = null;
			worldObj = null;
		}
	}

	@Override
	protected void func_151538_a(World world, int sourceX, int sourceZ, int targetX, int targetZ, Block[] unused) {
		if(!Feature.SELLAFIELD.roll(world, rand, sourceX, sourceZ, WorldConfig.radfreq)) return;
		BiomeGenBase biome = world.getWorldChunkManager().getBiomeGenAt(sourceX * 16, sourceZ * 16);
		if(biome != BiomeGenBase.desert || !Feature.SELLAFIELD.acceptsBiome(biome)) return;
        for(int attempt = 0; attempt < Feature.SELLAFIELD.attempts(); attempt++) {
            int centerX = sourceX * 16 + rand.nextInt(16), centerZ = sourceZ * 16 + rand.nextInt(16);
            double radius = radius(rand);
            long seed = rand.nextLong();
            int reach = (int)radius + 2;
            StructureBoundingBox bounds = new StructureBoundingBox(centerX - reach, 0, centerZ - reach,
                centerX + reach, world.getActualHeight() - 1, centerZ + reach);
            if(!bounds.intersectsWith(targetX << 4, targetZ << 4, (targetX << 4) + 15, (targetZ << 4) + 15)) continue;
            if(StructureSiteTerrain.hasReservation(world, bounds, Feature.SELLAFIELD)
                    || StructurePopulation.freshChunks(world, bounds) && StructureSiteTerrain.reserveLand(world, bounds, Feature.SELLAFIELD))
                placeCrater(centerX, centerZ, radius, seed);
        }
	}

    public static boolean force(World world, Random random, int x, int y, int z) {
        double radius = radius(random);
        int reach = (int)radius + 2;
        StructureBoundingBox bounds = new StructureBoundingBox(x - reach, 0, z - reach,
            x + reach, world.getActualHeight() - 1, z + reach);
        if(!StructurePopulation.preparePlacement(world, bounds)) return false;
        MapGenSellafield crater = new MapGenSellafield();
        crater.forced = true;
        long seed = random.nextLong();
        for(int cx = bounds.minX >> 4; cx <= bounds.maxX >> 4; cx++) for(int cz = bounds.minZ >> 4; cz <= bounds.maxZ >> 4; cz++) {
            crater.chunk = world.getChunkFromChunkCoords(cx, cz);
            crater.placeCrater(x, z, radius, seed);
        }
        return crater.changed;
    }

    private static double radius(Random random) {
        double radius = random.nextInt(15) + 10;
        return random.nextInt(50) == 0 ? 50 : radius;
    }

    private void placeCrater(int centerX, int centerZ, double radius, long noiseSeed) {
        double depth = radius * 0.35D;

		for(int bx = 0; bx < 16; bx++) {
			int dx = chunk.xPosition * 16 + bx - centerX;
			if(Math.abs(dx) > radius + 5) continue;
			for(int bz = 0; bz < 16; bz++) {
				int dz = chunk.zPosition * 16 + bz - centerZ;
				if(Math.abs(dz) > radius + 5) continue;
				double distance = Math.sqrt((double)dx * dx + (double)dz * dz);
				if(distance - jitter(noiseSeed, dx, dz, 0) > radius) continue;

				int craterDepth = Math.max(0, (int)((1.0D - distance * distance / (radius * radius)) * depth));
				int top = topBlock(bx, bz);
				if(!forced && !Feature.SELLAFIELD.acceptsHeight(top)) continue;
				Block existing = chunk.getBlock(bx, top, bz);
				if(existing == ModBlocks.sellafield || existing == ModBlocks.sellafield_slaked) continue;
				if(top >= craterDepth * 2) {
					for(int i = 0; i < craterDepth; i++) set(bx, top - i, bz, Blocks.air, 0);
					top -= craterDepth;
				}

				Block deposit;
				int meta = 0;
				if(distance + jitter(noiseSeed, dx, dz, 1) <= radius / 3.0D) {
					deposit = ModBlocks.sellafield;
					meta = 1;
				} else if(distance - jitter(noiseSeed, dx, dz, 2) <= radius * 2.0D / 3.0D) {
					deposit = ModBlocks.sellafield;
				} else {
					deposit = ModBlocks.sellafield_slaked;
				}
				for(int i = 0; i < 3; i++) set(bx, top - i, bz, deposit, meta);
			}
		}
	}

	private static int jitter(long seed, int x, int z, int channel) {
		long value = seed + (long)x * 341873128712L + (long)z * 132897987541L + channel * 42317861L;
		value ^= value >>> 33;
		value *= 0xff51afd7ed558ccdL;
		value ^= value >>> 33;
		return (int)((value & Long.MAX_VALUE) % 3L);
	}

	private int topBlock(int x, int z) {
		for(int y = 255; y >= 0; y--) if(chunk.getBlock(x, y, z) != Blocks.air) return y;
		return 0;
	}

	private void set(int x, int y, int z, Block block, int meta) {
		if(y < 0 || y >= chunk.worldObj.getActualHeight()) return;
        if(forced) {
            changed |= chunk.worldObj.setBlock(chunk.xPosition * 16 + x, y, chunk.zPosition * 16 + z, block, meta, 2);
            return;
        }
		ExtendedBlockStorage storage = chunk.getBlockStorageArray()[y >> 4];
		if(storage == null) {
			if(block == Blocks.air) return;
			storage = chunk.getBlockStorageArray()[y >> 4] = new ExtendedBlockStorage(y & ~15, !chunk.worldObj.provider.hasNoSky);
		}
		storage.func_150818_a(x, y & 15, z, block);
		storage.setExtBlockMetadata(x, y & 15, z, meta);
		changed = true;
	}
}
