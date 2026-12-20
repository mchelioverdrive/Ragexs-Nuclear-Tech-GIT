package com.hbm.world.labyrinth;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

final class LabyrinthTerrain implements IChunkProvider {
    static final int MARKER = 4;
    private static final int[] UP_STAIRS = {2, 1, 3, 0};
    private final World world;
    private final LabyrinthLayout layout;

    LabyrinthTerrain(World world, LabyrinthLayout layout) {
        this.world = world;
        this.layout = layout;
    }

    @Override
    public Chunk provideChunk(int cx, int cz) {
        Block[] blocks = new Block[65536];
        byte[] metadata = new byte[blocks.length];
        int exits = layout.exits(cx, cz), rise = layout.rise(cx, cz);
        int[] doors = new int[4];
        for(int d = 0; d < 4; d++) doors[d] = layout.offset(cx, cz, d);
        int style = layout.style(LabyrinthLayout.section(cx), LabyrinthLayout.section(cz));
        int plan = layout.roll(cx, cz, 10, 12);
        boolean threshold = cx == 0 && cz == 0;
        boolean seal = cx == layout.sealX && cz == layout.sealZ;
        boolean lair = layout.lair(cx, cz);
        boolean refuge = !threshold && !seal && !lair && plan == 0;
        boolean hall = threshold || seal || lair || refuge;
        int ceiling = hall ? 12 : plan < 5 ? 8 : 6;

        for(int x = 0; x < 16; x++) for(int z = 0; z < 16; z++) {
            int column = (x * 16 + z) * 256;
            int wx = cx * 16 + x, wz = cz * 16 + z;
            int age = layout.roll(wx, wz, 11, 15);
            int floor = LabyrinthLayout.EDGE_FLOOR + rise;
            boolean open = room(plan, style, hall, x, z);
            int stair = -1;
            for(int d = 0; d < 4; d++) {
                if((exits & (1 << d)) == 0) continue;
                int depth = depth(x, z, d), across = (d & 1) == 0 ? x : z;
                int min = depth < 4 ? doors[d] : Math.min(doors[d], LabyrinthLayout.CENTER);
                int max = depth < 4 ? doors[d] : Math.max(doors[d], LabyrinthLayout.CENTER);
                if(depth > 8 || across < min - 2 || across > max + 2) continue;
                open = true;
                if(depth <= rise) {
                    floor = LabyrinthLayout.EDGE_FLOOR + depth;
                    stair = depth == 0 ? -1 : d;
                }
            }

            blocks[column + 39] = Blocks.bedrock;
            Arrays.fill(blocks, column + 40, column + 69, Blocks.stone);
            blocks[column + 69] = Blocks.bedrock;
            if(open) {
                Arrays.fill(blocks, column + floor + 1, column + floor + ceiling + 1, null);
                Block paving = hall && (x == 5 || x == 10 || z == 5 || z == 10) ? Blocks.quartz_block
                        : style == 1 ? Blocks.sandstone : Blocks.stonebrick;
                if(stair >= 0) put(blocks, metadata, column + floor, Blocks.stone_brick_stairs, UP_STAIRS[stair]);
                else put(blocks, metadata, column + floor, paving, paving == Blocks.stonebrick && age < 2 ? 2 : 0);
                if(x == 8 && z == 8 || floor == LabyrinthLayout.EDGE_FLOOR
                        && (x == 0 || x == 15 || z == 0 || z == 15) && age < 4) {
                    put(blocks, metadata, column + floor, Blocks.glowstone, 0);
                }
                if(hall && (x == 4 || x == 11) && (z == 4 || z == 11)) {
                    if(x == MARKER && z == MARKER && (threshold || seal || refuge)) {
                        int type = threshold ? LabyrinthMarker.THRESHOLD : seal ? LabyrinthMarker.SEAL : LabyrinthMarker.REFUGE;
                        put(blocks, metadata, column + floor + 1, WorldProviderLabyrinth.marker, type);
                        put(blocks, metadata, column + floor, Blocks.glowstone, 0);
                    } else if(threshold && x == 11 && z == 4) {
                        put(blocks, metadata, column + floor + 1, WorldProviderLabyrinth.marker, LabyrinthMarker.REFUGE);
                    } else {
                        column(blocks, metadata, column, floor, ceiling, seal || style != 2);
                    }
                }
                // Paired roof beams and recessed lights leave the body of the passage clear.
                if(ceiling >= 8 && (x == 5 || x == 10) && z >= 4 && z <= 11)
                    put(blocks, metadata, column + floor + ceiling, Blocks.quartz_block, 2);
                if(hall && (z == 5 || z == 10) && (x == 5 || x == 10)) {
                    put(blocks, metadata, column + floor + 8, Blocks.glowstone, 0);
                    Arrays.fill(blocks, column + floor + 9, column + floor + ceiling + 1, Blocks.nether_brick_fence);
                }
            } else {
                for(int y = LabyrinthLayout.EDGE_FLOOR; y <= 62; y++) {
                    Block masonry = y == 50 || y == 58 ? Blocks.stained_hardened_clay
                            : style == 1 ? Blocks.sandstone : Blocks.stonebrick;
                    int meta = masonry == Blocks.stained_hardened_clay ? (style == 3 || seal ? 14 : 12)
                            : masonry == Blocks.stonebrick && age < 3 ? 2 : 0;
                    put(blocks, metadata, column + y, masonry, meta);
                }
            }
        }
        Chunk chunk = new Chunk(world, blocks, metadata, cx, cz);
        Arrays.fill(chunk.getBiomeArray(), (byte) BiomeGenBase.plains.biomeID);
        chunk.generateSkylightMap();
        return chunk;
    }

    private static int depth(int x, int z, int direction) {
        switch(direction) {
            case 0: return z;
            case 1: return 15 - x;
            case 2: return 15 - z;
            default: return x;
        }
    }

    private static boolean room(int plan, int style, boolean hall, int x, int z) {
        int dx = Math.max(7 - x, x - 8), dz = Math.max(7 - z, z - 8);
        if(hall) return dx <= 4 && dz <= 4;
        if(plan <= 2) return dx <= 4 && dz <= 4 && dx + dz <= 7;
        if(plan <= 4) return style % 2 == 0 ? dx <= 4 && dz <= 3 : dx <= 3 && dz <= 4;
        if(plan <= 7) return dx <= 2 && dz <= 3 || dz <= 2 && dx <= 3;
        return x >= 6 && x <= 10 && z >= 6 && z <= 10;
    }

    private static void column(Block[] blocks, byte[] metadata, int column, int floor, int ceiling, boolean red) {
        put(blocks, metadata, column + floor + 1, Blocks.quartz_block, 1);
        for(int y = floor + 2; y < floor + ceiling - 1; y++)
            put(blocks, metadata, column + y, red ? Blocks.stained_hardened_clay : Blocks.quartz_block, red ? 14 : 2);
        put(blocks, metadata, column + floor + ceiling - 1, Blocks.stonebrick, 3);
        put(blocks, metadata, column + floor + ceiling, Blocks.quartz_block, 1);
    }

    private static void put(Block[] blocks, byte[] metadata, int index, Block block, int meta) {
        blocks[index] = block;
        metadata[index] = (byte) meta;
    }

    @Override public Chunk loadChunk(int x, int z) { return provideChunk(x, z); }
    @Override public boolean chunkExists(int x, int z) { return true; }
    @Override public void populate(IChunkProvider provider, int x, int z) { }
    @Override public boolean saveChunks(boolean all, IProgressUpdate progress) { return true; }
    @Override public boolean unloadQueuedChunks() { return false; }
    @Override public boolean canSave() { return true; }
    @Override public String makeString() { return "Minotaur Labyrinth"; }
    @Override public List getPossibleCreatures(EnumCreatureType type, int x, int y, int z) { return Collections.emptyList(); }
    @Override public ChunkPosition func_147416_a(World w, String name, int x, int y, int z) { return null; }
    @Override public int getLoadedChunkCount() { return 0; }
    @Override public void recreateStructures(int x, int z) { }
    @Override public void saveExtraData() { }
}
