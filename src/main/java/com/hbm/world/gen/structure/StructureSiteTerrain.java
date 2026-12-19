package com.hbm.world.gen.structure;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.gen.ChunkProviderFlat;
import net.minecraft.world.gen.ChunkProviderGenerate;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.structure.StructureBoundingBox;

/** Surveys foundations before a structure writes its first population slice. */
public final class StructureSiteTerrain {
    private StructureSiteTerrain() { }

    /** First block above dry footing, or -1 for liquid or missing footing. */
    public static int drySurface(Chunk chunk, int x, int z) {
        int lx = x & 15, lz = z & 15;
        for(int y = Math.min(chunk.getHeightValue(lx, lz), 255); y >= 0; y--) {
            Block block = chunk.getBlock(lx, y, lz);
            Material material = block.getMaterial();
            if(material.isLiquid()) return -1;
            if(material == Material.ice && y > 0 && chunk.getBlock(lx, y - 1, lz).getMaterial().isLiquid()) return -1;
            if(material.blocksMovement() && material != Material.leaves && block != Blocks.cactus
                    && !block.isWood(chunk.worldObj, x, y, z) && !block.isLeaves(chunk.worldObj, x, y, z)) return y + 1;
        }
        return -1;
    }

    public static int drySurface(World world, int x, int z) {
        Chunk chunk = terrain(world, x >> 4, z >> 4);
        return chunk == null ? -1 : drySurface(chunk, x, z);
    }

    public static int dryAverage(World world, StructureBoundingBox footprint) {
        return survey(world, footprint, -1, 0);
    }

    public static boolean supports(World world, StructureBoundingBox footprint, int minimumY) {
        return survey(world, footprint, -1, minimumY) >= 0;
    }

    public static boolean openWater(World world, StructureBoundingBox footprint, int waterY) {
        return survey(world, footprint, waterY, 0) >= 0;
    }

    private static int survey(World world, StructureBoundingBox footprint, int waterY, int minimumY) {
        int total = 0;
        int columns = 0;
        for(int cx = footprint.minX >> 4; cx <= footprint.maxX >> 4; cx++) {
            for(int cz = footprint.minZ >> 4; cz <= footprint.maxZ >> 4; cz++) {
                Chunk chunk = terrain(world, cx, cz);
                if(chunk == null) return -1;
                int firstX = Math.max(footprint.minX, cx << 4), lastX = Math.min(footprint.maxX, (cx << 4) + 15);
                int firstZ = Math.max(footprint.minZ, cz << 4), lastZ = Math.min(footprint.maxZ, (cz << 4) + 15);
                for(int x = firstX; x <= lastX; x++) {
                    for(int z = firstZ; z <= lastZ; z++) {
                        int y = waterY < 0 ? drySurface(chunk, x, z) : waterSurface(chunk, x & 15, z & 15, waterY);
                        if(y < minimumY) return -1;
                        total += y;
                        columns++;
                    }
                }
            }
        }
        return columns == 0 ? -1 : total / columns;
    }

    private static int waterSurface(Chunk chunk, int x, int z, int waterY) {
        Block cover = chunk.getBlock(x, waterY + 1, z);
        if(cover.getMaterial().blocksMovement() && cover != Blocks.ice) return -1;
        Block water = chunk.getBlock(x, waterY, z);
        if(water == Blocks.ice && chunk.getBlock(x, waterY - 1, z).getMaterial() == Material.water) return waterY;
        return water.getMaterial() == Material.water && chunk.getBlock(x, waterY - 3, z).getMaterial() == Material.water
            ? waterY : -1;
    }

    private static Chunk terrain(World world, int x, int z) {
        IChunkProvider chunks = world.getChunkProvider();
        if(chunks == null) return null;
        if(chunks.chunkExists(x, z)) return chunks.provideChunk(x, z);
        if(!(chunks instanceof ChunkProviderServer)) return null;
        ChunkProviderServer server = (ChunkProviderServer) chunks;
        if(!(server.currentChunkLoader instanceof AnvilChunkLoader)
                || ((AnvilChunkLoader) server.currentChunkLoader).chunkExists(world, x, z)) return null;
        IChunkProvider generator = server.currentChunkProvider;
        // Ask vanilla for base terrain only. Do not install or populate the preview chunk.
        if(generator != null && (generator.getClass() == ChunkProviderGenerate.class || generator.getClass() == ChunkProviderFlat.class))
            return generator.provideChunk(x, z);
        return null;
    }
}
