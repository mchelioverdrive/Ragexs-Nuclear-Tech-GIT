package com.hbm.world.gen.terrain;

import com.hbm.blocks.BlockEnums.EnumStoneType;
import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.generic.BlockImpactRock;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.config.WorldConfig;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.gen.MapGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

/** Shapes simple impact craters against the current chunk without loading its neighbors. */
public class MapGenImpactCrater extends MapGenBase {

	private Chunk chunk;
	private boolean changed;

	public MapGenImpactCrater() {
		range = 5; // 50-block radius plus the ejecta apron and rim variation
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
		if(!Feature.IMPACT_CRATER.roll(world, rand, sourceX, sourceZ, WorldConfig.impactCraterFrequency)) return;
		for(int attempt = 0; attempt < Feature.IMPACT_CRATER.attempts(); attempt++) {
			int centerX = sourceX * 16 + rand.nextInt(16);
			int centerZ = sourceZ * 16 + rand.nextInt(16);
			int radius = rand.nextInt(15) + 10;
			if(rand.nextInt(50) == 0) radius = 50;
			long seed = rand.nextLong();
			double axis = rand.nextDouble() * Math.PI * 2;
			boolean ironImpactor = rand.nextInt(6) == 0;
			BiomeGenBase biome = world.getWorldChunkManager().getBiomeGenAt(centerX, centerZ);
			if(!Feature.IMPACT_CRATER.acceptsBiome(biome) || BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
				|| BiomeDictionary.isBiomeOfType(biome, Type.RIVER)) continue;

			int offsetX = targetX * 16 - centerX;
			int offsetZ = targetZ * 16 - centerZ;
			for(int x = 0; x < 16; x++) {
				for(int z = 0; z < 16; z++) {
					int dx = offsetX + x;
					int dz = offsetZ + z;
					double angle = Math.atan2(dz, dx);
					double rim = radius * (1 + 0.045 * Math.cos(3 * angle + axis) + 0.025 * Math.sin(5 * angle - axis));
					double distance = Math.sqrt(dx * dx + dz * dz) / rim;
					if(distance < 1.25) shapeColumn(x, z, dx, dz, distance, radius, seed, ironImpactor);
				}
			}
		}
	}

	private void shapeColumn(int x, int z, int dx, int dz, double distance, int radius, long seed, boolean ironImpactor) {
		int top = topBlock(x, z);
		Block surface = chunk.getBlock(x, top, z);
		if(!Feature.IMPACT_CRATER.acceptsHeight(top) || top < 12 || !isTargetTerrain(surface)) return;
		int geology = geologyAt(x, top, z);
		int sample = sample(seed, dx, dz, 0);
		int fill = geology + BlockImpactRock.BRECCIA;
		if(distance >= 0.88) {
			double rimHeight = Math.max(0, 1 - Math.abs(distance - 0.99) / 0.19);
			int buildup = (int) Math.round(rimHeight * radius * 0.11);
			for(int i = 1; i <= buildup; i++) set(x, top + i, z, ModBlocks.impact_rock, fill);
			if(buildup == 0 && sample < (1.25 - distance) * 160)
				set(x, top, z, ModBlocks.impact_rock, fill);
			return;
		}

		double wall = distance / 0.88;
		int depth = Math.min(top - 8, (int) Math.round(radius * 0.32 * (1 - wall * wall)));
		int floor = top - depth;
		for(int y = top; y > floor; y--) set(x, y, z, Blocks.air, 0);

		int lens = distance < 0.55 ? Math.max(1, (int) (radius * 0.09 * (1 - distance))) : 1;
		for(int i = 0; i <= lens + 1; i++) {
			int y = floor - i;
			if(!isTargetTerrain(chunk.getBlock(x, y, z))) continue;
			int deposit = i < lens ? fill : geology + BlockImpactRock.FRACTURED;
			int grain = sample(seed + i * 747796405L, dx, dz, 1);
			if(i < lens && distance < 0.56 && grain < 32 - distance * 40)
				deposit = geology + BlockImpactRock.MELT;
			else if(i < lens && distance < 0.65 && grain < 37 - distance * 40
				&& (geology == BlockImpactRock.SANDSTONE || geology == BlockImpactRock.CRYSTALLINE))
				deposit = BlockImpactRock.SHOCKED_QUARTZ;
			if(ironImpactor && distance < 0.72 && i < lens && grain >= 97)
				deposit = BlockImpactRock.IRON_NICKEL;
			set(x, y, z, ModBlocks.impact_rock, deposit);
		}
	}

	private int geologyAt(int x, int top, int z) {
		Block surface = chunk.getBlock(x, top, z);
		for(int y = top; y >= top - 10; y--) {
			Block host = chunk.getBlock(x, y, z);
			if(host == Blocks.sandstone) return BlockImpactRock.SANDSTONE;
			if(host == ModBlocks.basalt) return BlockImpactRock.BASALT;
			if(host == ModBlocks.stone_resource && chunk.getBlockMetadata(x, y, z) == EnumStoneType.LIMESTONE.ordinal())
				return BlockImpactRock.CARBONATE;
			if(host == Blocks.stone || host == ModBlocks.stone_gneiss) break;
		}
		return surface == Blocks.sand ? BlockImpactRock.SANDSTONE : BlockImpactRock.CRYSTALLINE;
	}

	private static boolean isTargetTerrain(Block block) {
		return block == Blocks.stone || block == Blocks.grass || block == Blocks.dirt || block == Blocks.sand
			|| block == Blocks.sandstone || block == Blocks.gravel || block == Blocks.mycelium || block == Blocks.snow
			|| block == Blocks.snow_layer || block == ModBlocks.stone_gneiss || block == ModBlocks.basalt
			|| block == ModBlocks.stone_resource;
	}

	private static int sample(long seed, int x, int z, int channel) {
		long value = seed + (long)x * 341873128712L + (long)z * 132897987541L + channel * 42317861L;
		value ^= value >>> 33;
		value *= 0xff51afd7ed558ccdL;
		value ^= value >>> 33;
		return (int)((value & Long.MAX_VALUE) % 100L);
	}

	private int topBlock(int x, int z) {
		for(int y = 255; y >= 0; y--) if(chunk.getBlock(x, y, z) != Blocks.air) return y;
		return 0;
	}

	private void set(int x, int y, int z, Block block, int meta) {
		if(y < 0 || y >= 256) return;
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
