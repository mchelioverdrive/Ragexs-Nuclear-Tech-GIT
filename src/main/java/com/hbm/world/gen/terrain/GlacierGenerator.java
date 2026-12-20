package com.hbm.world.gen.terrain;

import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

import com.hbm.config.WorldConfig;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.main.MainRegistry;
import com.hbm.world.gen.structure.StructurePopulation;
import com.hbm.world.gen.structure.StructureSiteTerrain;
import com.hbm.world.squirrelstapler.StaplerWorldType;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.common.BiomeDictionary;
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
		int marginChunks = (radius + 16) / 16;
		int regionSize = 2 * marginChunks + 2;
		int regionX = Math.floorDiv(chunk.xPosition, regionSize);
		int regionZ = Math.floorDiv(chunk.zPosition, regionSize);
		long seed = world.getSeed() ^ (regionX * 341873128712L + regionZ * 132897987541L) ^ 0x476C61636965724CL;
        int percent = WorldConfig.glacierAttemptPercent;
        Random selection = new Random(seed);
        if(percent < 0 && selection.nextInt(WorldConfig.glacierOneInRegions) != 0) return;
        int centerX = 0, centerZ = 0;
        long best = Long.MAX_VALUE;
        int firstX = regionX * regionSize + marginChunks, firstZ = regionZ * regionSize + marginChunks;
        WorldChunkManager biomes = world.getWorldChunkManager();
        for(int dx = 0; dx < 2; dx++) for(int dz = 0; dz < 2; dz++) {
            int cx = firstX + dx, cz = firstZ + dz;
            int x = cx * 16 + 8, z = cz * 16 + 8;
            if(!Feature.GLACIER.acceptsChunk(world, cx, cz) || !cold(biomes.getBiomeGenAt(x, z))
                    || percent >= 0 && selection.nextInt(100) >= percent) continue;
            long priority = selection.nextLong();
            if(priority < best) {
                best = priority;
                centerX = x;
                centerZ = z;
            }
        }
        if(best == Long.MAX_VALUE) return;
        StructureBoundingBox bounds = bounds(world, centerX, centerZ, radius);
        if(!bounds.intersectsWith(chunk.xPosition << 4, chunk.zPosition << 4,
                (chunk.xPosition << 4) + 15, (chunk.zPosition << 4) + 15)) return;
        if(!StructureSiteTerrain.hasReservation(world, bounds, Feature.GLACIER)
                && (!StructurePopulation.freshChunks(world, bounds)
                    || !StructureSiteTerrain.reserveLand(world, bounds, Feature.GLACIER))) return;
        if(buildSlice(chunk, centerX, centerZ, radius, new Random(seed ^ 0x21576ba57aL), -1)
                && StructureSiteTerrain.firstSuccessfulSlice(world, bounds, Feature.GLACIER) && WorldConfig.glacierLogSuccess)
            MainRegistry.logger.info("Glacier generated in dimension {} near {}, {} (first slice {}, {})",
                world.provider.dimensionId, centerX, centerZ, chunk.xPosition, chunk.zPosition);
    }

    private static StructureBoundingBox bounds(World world, int x, int z, int radius) {
        return new StructureBoundingBox(x - radius, 0, z - radius, x + radius, world.getActualHeight() - 1, z + radius);
    }

    public static boolean force(World world, Random random, int x, int y, int z) {
        int radius = WorldConfig.glacierRadiusBlocks;
        StructureBoundingBox bounds = bounds(world, x, z, radius);
        if(y < 1 || y + 10 + radius / 5 >= world.getActualHeight()
                || !StructurePopulation.preparePlacement(world, bounds)) return false;
        boolean changed = false;
        long seed = random.nextLong();
        for(int cx = bounds.minX >> 4; cx <= bounds.maxX >> 4; cx++) for(int cz = bounds.minZ >> 4; cz <= bounds.maxZ >> 4; cz++)
            changed |= buildSlice(world.getChunkFromChunkCoords(cx, cz), x, z, radius, new Random(seed), y);
        return changed;
    }

    private static boolean cold(BiomeGenBase biome) {
        return Feature.GLACIER.acceptsBiome(biome) && !StructureSiteTerrain.isOcean(biome)
            && (biome.getEnableSnow() || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)
                || biome.temperature <= 0.15F);
    }

    private static boolean buildSlice(Chunk chunk, int centerX, int centerZ, int radius, Random random, int forcedY) {
        World world = chunk.worldObj;
        boolean forced = forcedY >= 0;
        int offsetX = chunk.xPosition * 16 - centerX;
		int offsetZ = chunk.zPosition * 16 - centerZ;
		int minX = Math.max(0, -radius - offsetX);
		int minZ = Math.max(0, -radius - offsetZ);
		int maxX = Math.min(15, radius - offsetX);
		int maxZ = Math.min(15, radius - offsetZ);
        if(minX > maxX || minZ > maxZ) return false;
        WorldChunkManager biomes = world.getWorldChunkManager();

		double angle = random.nextDouble() * Math.PI * 2;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		double width = radius * (0.58 + random.nextDouble() * 0.20);
		double phase = random.nextDouble() * Math.PI * 2;
		double peak = 5 + radius * 0.20;
		double spacing = 5 + radius * 0.18;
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
				|| !forced && !cold(chunk.getBiomeGenForWorldCoords(x, z, biomes))) continue;

			// Crevasses are narrow, wandering troughs in the ice above the original ground.
			double cracks = (along * radius + Math.sin(across * 4 + phase) * 2 + across * 2) / spacing;
			double gap = Math.abs(cracks - Math.rint(cracks)) * spacing;
			double crevasse = Math.max(0, 1 - gap / (1.5 + 0.8 * Math.cos(across * 5 + phase)));
			double ridge = Math.sin(along * 13 + across * 7 + phase) * 1.6 + Math.cos(across * 12 - phase);
			int thickness = (int)Math.ceil(taper * (peak + ridge) * (1 - 0.86 * crevasse));
			int snowDepth = 1 + (int)(2.5 * (1 + Math.sin(along * 8 - across * 6 + phase)));
			boolean snowCap = crevasse < 0.2 && thickness > 1;
			changed |= placeColumn(chunk, x, z, forcedY, thickness, snowCap ? snowDepth : 0);
		}

		if(changed) {
			chunk.generateSkylightMap();
			chunk.setChunkModified();
		}
        return changed;
	}

	private static boolean eligible(World world) {
		return (WorldConfig.glacierAttemptPercent < 0 ? WorldConfig.glacierOneInRegions > 0 : WorldConfig.glacierAttemptPercent > 0)
            && Feature.GLACIER.enabled(world) && world.provider.dimensionId == 0
			&& !world.provider.hasNoSky && world.getWorldInfo().getTerrainType() != WorldType.FLAT
			&& !StaplerWorldType.isCampaign(world);
	}

	private static boolean placeColumn(Chunk chunk, int x, int z, int forcedY, int thickness, int snowDepth) {
        boolean forced = forcedY >= 0;
        int base = forced ? forcedY : StructureSiteTerrain.landSurface(chunk, x, z);
        int top = base + thickness;
        int end = top + (snowDepth > 0 ? 1 : 0);
        if(base < 1 || end > chunk.worldObj.getActualHeight() || !forced && !Feature.GLACIER.acceptsHeight(base)) return false;
        if(!forced) for(int y = base; y < end; y++) if(chunk.getBlock(x, y, z) != Blocks.air) return false;

		for(int y = base; y < top; y++) {
			setBlock(chunk, x, y, z, snowDepth > 0 && y == top - 1 ? Blocks.snow : Blocks.packed_ice, 0, forced);
		}
		if(snowDepth > 0) setBlock(chunk, x, top, z, Blocks.snow_layer, snowDepth - 1, forced);
		return true;
	}

	private static void setBlock(Chunk chunk, int x, int y, int z, Block block, int metadata, boolean forced) {
        if(forced) {
            chunk.worldObj.setBlock((chunk.xPosition << 4) + x, y, (chunk.zPosition << 4) + z, block, metadata, 2);
            return;
        }
		ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
		int section = y >> 4;
		if(sections[section] == null) sections[section] = new ExtendedBlockStorage(section << 4, !chunk.worldObj.provider.hasNoSky);
		sections[section].func_150818_a(x, y & 15, z, block);
		sections[section].setExtBlockMetadata(x, y & 15, z, metadata);
	}
}
