package com.hbm.world.gen.structure;

import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.structure.StructureBoundingBox;

/** A start must leave every one of its vanilla population windows available. */
public final class StructurePopulation {
    private StructurePopulation() { }

    /** Load and populate the whole build area before a deliberate placement writes any blocks. */
    public static boolean preparePlacement(World world, StructureBoundingBox bounds) {
        if(world.isRemote || bounds.minY < 0 || bounds.maxY >= world.getActualHeight()
                || bounds.minX < -30000000 || bounds.maxX >= 30000000
                || bounds.minZ < -30000000 || bounds.maxZ >= 30000000
                || !(world.getChunkProvider() instanceof ChunkProviderServer)) return false;
        ChunkProviderServer provider = (ChunkProviderServer)world.getChunkProvider();
        int minX = (bounds.minX >> 4) - 1, maxX = (bounds.maxX >> 4) + 1;
        int minZ = (bounds.minZ >> 4) - 1, maxZ = (bounds.maxZ >> 4) + 1;
        boolean[][] acquired = new boolean[maxX - minX + 1][maxZ - minZ + 1];
        try {
            for(int x = minX; x <= maxX; x++) for(int z = minZ; z <= maxZ; z++) {
                acquired[x - minX][z - minZ] = !provider.chunkExists(x, z);
                Chunk chunk = provider.loadChunk(x, z);
                if(chunk == null || chunk instanceof EmptyChunk) return false;
            }
            for(int x = minX; x < maxX; x++) for(int z = minZ; z < maxZ; z++) {
                if(!provider.provideChunk(x, z).isTerrainPopulated) provider.populate(provider, x, z);
            }
            return true;
        } finally {
            if(world instanceof WorldServer) {
                WorldServer server = (WorldServer)world;
                for(int x = minX; x <= maxX; x++) for(int z = minZ; z <= maxZ; z++) {
                    if(acquired[x - minX][z - minZ] && !server.getPlayerManager().func_152621_a(x, z))
                        provider.unloadChunksIfNotNearSpawn(x, z);
                }
            }
        }
    }

    public static boolean freshChunks(World world, StructureBoundingBox bounds) {
        if(!(world.getChunkProvider() instanceof ChunkProviderServer)) return false;
        ChunkProviderServer provider = (ChunkProviderServer)world.getChunkProvider();
        if(!(provider.currentChunkLoader instanceof AnvilChunkLoader)) return false;
        AnvilChunkLoader loader = (AnvilChunkLoader)provider.currentChunkLoader;
        for(int x = bounds.minX >> 4; x <= bounds.maxX >> 4; x++) for(int z = bounds.minZ >> 4; z <= bounds.maxZ >> 4; z++) {
            if(loader.chunkExists(world, x, z)) return false;
            Chunk chunk = (Chunk)provider.loadedChunkHashMap.getValueByKey(net.minecraft.world.ChunkCoordIntPair.chunkXZ2Int(x, z));
            if(chunk != null && chunk.isTerrainPopulated) return false;
        }
        return true;
    }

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
