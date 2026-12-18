package com.hbm.world.gen.terrain;

import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

import com.hbm.config.WorldConfig;
import com.hbm.world.squirrelstapler.StaplerWorldType;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;

/** Builds each glacier slice before population, without requesting neighboring chunks. */
public final class GlacierGenerator {

	// Saved chunks can still be unpopulated. Track their identity until Forge admits them to the world.
	private final Set<Chunk> savedChunks = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<Chunk, Boolean>()));

	@SubscribeEvent
	public void onReadChunk(ChunkDataEvent.Load event) {
		if(eligible(event.world) && !event.getChunk().isTerrainPopulated) savedChunks.add(event.getChunk());
	}

	@SubscribeEvent
	public void onChunkLoad(ChunkEvent.Load event) {
		Chunk chunk = event.getChunk();
		World world = event.world;
		if(savedChunks.remove(chunk) || chunk.isTerrainPopulated || !eligible(world)) return;

		int radius = WorldConfig.glacierRadiusBlocks;
		int marginChunks = (radius + 15) / 16;
		int regionSize = 2 * marginChunks + 2;
		int regionX = Math.floorDiv(chunk.xPosition, regionSize);
		int regionZ = Math.floorDiv(chunk.zPosition, regionSize);
		long seed = world.getSeed() ^ (regionX * 341873128712L + regionZ * 132897987541L) ^ 0x476C61636965724CL;
		Random random = new Random(seed);
		if(random.nextInt(WorldConfig.glacierOneInRegions) != 0) return;

		// The center stays at least one radius from the region edge, so slices never overlap.
		int centerX = (regionX * regionSize + marginChunks) * 16 + random.nextInt(32);
		int centerZ = (regionZ * regionSize + marginChunks) * 16 + random.nextInt(32);
		int offsetX = chunk.xPosition * 16 - centerX;
		int offsetZ = chunk.zPosition * 16 - centerZ;
		int minX = Math.max(0, -radius - offsetX);
		int minZ = Math.max(0, -radius - offsetZ);
		int maxX = Math.min(15, radius - offsetX);
		int maxZ = Math.min(15, radius - offsetZ);
		if(minX > maxX || minZ > maxZ) return;
		WorldChunkManager biomes = world.getWorldChunkManager();
		if(!biomes.getBiomeGenAt(centerX, centerZ).getEnableSnow()) return;

		double angle = random.nextDouble() * Math.PI * 2;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		double width = radius * (0.58 + random.nextDouble() * 0.20);
		double phase = random.nextDouble() * Math.PI * 2;
		double peak = 5 + radius * 0.20;
		double spacing = 5 + radius * 0.18;
		int groundLevel = world.provider.getAverageGroundLevel() - 1;
		boolean changed = false;

		for(int x = minX; x <= maxX; x++) for(int z = minZ; z <= maxZ; z++) {
			double dx = offsetX + x;
			double dz = offsetZ + z;
			double along = (dx * cos + dz * sin) / radius;
			double across = (-dx * sin + dz * cos) / width;
			// Bend the tongue and vary its width along its length.
			double curved = across - Math.sin(along * 4 + phase) * 0.18 * (1 - Math.abs(along));
			double taper = 1 - along * along - curved * curved * (1.15 + 0.35 * along);
			if(taper <= 0 || dx * dx + dz * dz >= radius * radius
				|| !chunk.getBiomeGenForWorldCoords(x, z, biomes).getEnableSnow()) continue;

			// Crevasses are narrow, wandering troughs in the ice above the original ground.
			double cracks = (along * radius + Math.sin(across * 4 + phase) * 2 + across * 2) / spacing;
			double gap = Math.abs(cracks - Math.rint(cracks)) * spacing;
			double crevasse = Math.max(0, 1 - gap / (1.5 + 0.8 * Math.cos(across * 5 + phase)));
			double ridge = Math.sin(along * 13 + across * 7 + phase) * 1.6 + Math.cos(across * 12 - phase);
			int thickness = (int)Math.ceil(taper * (peak + ridge) * (1 - 0.86 * crevasse));
			int snowDepth = 1 + (int)(2.5 * (1 + Math.sin(along * 8 - across * 6 + phase)));
			boolean snowCap = crevasse < 0.2 && thickness > 1;
			changed |= placeColumn(chunk, x, z, groundLevel, thickness, snowCap ? snowDepth : 0);
		}

		if(changed) {
			chunk.generateSkylightMap();
			chunk.setChunkModified();
		}
	}

	private static boolean eligible(World world) {
		return WorldConfig.glacierOneInRegions > 0 && !world.isRemote && world.provider.dimensionId == 0
			&& !world.provider.hasNoSky && world.getWorldInfo().getTerrainType() != WorldType.FLAT
			&& !StaplerWorldType.isCampaign(world);
	}

	private static boolean placeColumn(Chunk chunk, int x, int z, int groundLevel, int thickness, int snowDepth) {
		int base = chunk.getHeightValue(x, z);
		int top = base + thickness;
		if(base <= groundLevel || top > 256 || (snowDepth > 0 && top == 256)) return false;
		Block ground = chunk.getBlock(x, base - 1, z);
		if(ground != Blocks.grass && ground != Blocks.dirt && ground != Blocks.stone && ground != Blocks.gravel
			&& ground != Blocks.snow && ground != Blocks.packed_ice) return false;
		int end = top + (snowDepth > 0 ? 1 : 0);
		for(int y = base; y < end; y++) if(chunk.getBlock(x, y, z) != Blocks.air) return false;

		for(int y = base; y < top; y++) {
			setBlock(chunk, x, y, z, snowDepth > 0 && y == top - 1 ? Blocks.snow : Blocks.packed_ice, 0);
		}
		if(snowDepth > 0) setBlock(chunk, x, top, z, Blocks.snow_layer, snowDepth - 1);
		return true;
	}

	private static void setBlock(Chunk chunk, int x, int y, int z, Block block, int metadata) {
		ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
		int section = y >> 4;
		if(sections[section] == null) sections[section] = new ExtendedBlockStorage(section << 4, true);
		sections[section].func_150818_a(x, y & 15, z, block);
		sections[section].setExtBlockMetadata(x, y & 15, z, metadata);
	}
}
