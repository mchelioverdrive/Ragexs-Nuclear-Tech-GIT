package com.hbm.world.gen.structure;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.structure.StructureBoundingBox;

/** A start must leave every one of its vanilla population windows available. */
public final class StructurePopulation {
    private StructurePopulation() { }

    public static boolean untouchedFootprint(World world, StructureBoundingBox footprint, StructureBoundingBox window) {
        return untouchedWindows(world, (footprint.minX - 8) >> 4, (footprint.minZ - 8) >> 4,
            (footprint.maxX - 8) >> 4, (footprint.maxZ - 8) >> 4, (window.minX - 8) >> 4, (window.minZ - 8) >> 4);
    }

    static boolean untouched(World world, int chunkX, int chunkZ, int currentX, int currentZ) {
        return untouchedWindows(world, chunkX - 2, chunkZ - 2, chunkX + 1, chunkZ + 1, currentX, currentZ);
    }

    static boolean untouchedWindows(World world, int minX, int minZ, int maxX, int maxZ, int currentX, int currentZ) {
        IChunkProvider provider = world.getChunkProvider();
        if(!(provider instanceof ChunkProviderServer)) return false;
        ChunkProviderServer server = (ChunkProviderServer)provider;
        if(!(server.currentChunkLoader instanceof AnvilChunkLoader)) return false;
        AnvilChunkLoader loader = (AnvilChunkLoader)server.currentChunkLoader;
        for(int x = minX; x <= maxX; x++) {
            for(int z = minZ; z <= maxZ; z++) {
                if(x == currentX && z == currentZ) continue;
                if(server.chunkExists(x, z)) {
                    if(server.provideChunk(x, z).isTerrainPopulated) return false;
                } else if(loader.chunkExists(world, x, z)) {
                    return false;
                }
            }
        }
        return true;
    }
}
