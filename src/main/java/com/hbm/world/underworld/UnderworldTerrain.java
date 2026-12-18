package com.hbm.world.underworld;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Generates all terrain and landmarks directly in their owning chunks. */
final class UnderworldTerrain implements IChunkProvider {
    static final int ARRIVAL_X = -11, LANDING_X = 43, ROUTE_Z = 8, SHORE_Y = 63;
    static final int EXIT_X = 318, EXIT_Z = 8, EXIT_Y = 45;
    static final int ACHERON_EAST = 40, STYX_WEST = 176, STYX_EAST = 194;
    static final double WEST_BERTH = 0.5, EAST_BERTH = 39.5;
    private static final int WATER_LEVEL = 61;
    private final World world;
    private final long seed;
    private final InfernoTerrain inferno;

    enum Region {
        SHORE, ACHERON, GATES, ASPHODEL, FOREST, STYX, PUNISHMENT, TARTARUS;

        static Region at(int x, int z) {
            if(x < 0) return SHORE;
            if(x < ACHERON_EAST) return ACHERON;
            if(x < 64) return GATES;
            if(x < 112) return ASPHODEL;
            int styxBend = Math.abs(z - ROUTE_Z) <= 8 ? 0 : (int) Math.round(5 * Math.sin((z - ROUTE_Z) / 31.0));
            if(x < STYX_WEST + styxBend) return FOREST;
            if(x < STYX_EAST + styxBend) return STYX;
            if(x < 256) return PUNISHMENT;
            return TARTARUS;
        }
    }

    UnderworldTerrain(World world) {
        this.world = world;
        seed = world.getSeed();
        inferno = new InfernoTerrain(seed);
    }

    @Override
    public Chunk provideChunk(int chunkX, int chunkZ) {
        Block[] blocks = new Block[65536];
        byte[] metadata = new byte[65536];
        byte[] biomes = new byte[256];
        InfernoTerrain.Column cavern = new InfernoTerrain.Column(blocks, metadata);
        boolean gateOpen = chunkX == (UnderworldRegion.DIS_GATE_X >> 4) && chunkZ == (UnderworldRegion.ROAD_Z >> 4)
                && WorldProviderUnderworld.isDisGateOpen(world);
        for(int localX = 0; localX < 16; ++localX) for(int localZ = 0; localZ < 16; ++localZ) {
            int x = chunkX * 16 + localX, z = chunkZ * 16 + localZ;
            int column = (localX * 16 + localZ) * 256;
            UnderworldRegion circle = UnderworldRegion.at(x, z);
            if(x < UnderworldRegion.NEW_CAVERN) buildColumn(blocks, metadata, column, x, z);
            else inferno.build(cavern, column, x, z, circle, gateOpen, false);
            biomes[(localZ << 4) | localX] = (byte) UnderworldBiomes.forRegion(circle).biomeID;
        }
        Chunk chunk = new Chunk(world, blocks, metadata, chunkX, chunkZ);
        System.arraycopy(biomes, 0, chunk.getBiomeArray(), 0, biomes.length);
        chunk.generateSkylightMap();
        return chunk;
    }

    private void buildColumn(Block[] blocks, byte[] metadata, int column, int x, int z) {
        Region region = Region.at(x, z);
        int trailOffset = Math.abs(z - trailZ(x));
        boolean path = trailOffset <= 1;
        int rise = (int) Math.round(noise(x, z, 25) * 7 + noise(x, z, 9) * 2);
        int roof = 108 + (int) Math.round(noise(x + 700, z, 29) * 18);
        int floor;
        Block surface;
        switch(region) {
            case ACHERON: floor = 53 + rise / 3; surface = Blocks.gravel; break;
            case STYX: floor = 49 + rise / 2; surface = Blocks.clay; break;
            case ASPHODEL: floor = 63 + rise / 2; surface = Blocks.mycelium; break;
            case FOREST: floor = 64 + rise; surface = Blocks.dirt; break;
            case PUNISHMENT: floor = 62 + rise; surface = Blocks.soul_sand; break;
            case TARTARUS: floor = 40 + rise; surface = Blocks.netherrack; break;
            default: floor = 63 + rise / 2; surface = Blocks.gravel;
        }
        boolean water = region == Region.ACHERON || region == Region.STYX;
        boolean berth = Math.abs(z - ROUTE_Z) <= 2 && (x >= -3 && x < 0 || x >= ACHERON_EAST && x <= 45);
        boolean approach = x >= -16 && x <= -4 && Math.abs(z - ROUTE_Z) <= 3;
        boolean escapeCourt = Math.abs(x - EXIT_X) <= 5 && Math.abs(z - EXIT_Z) <= 4;
        int road = x < 256 ? SHORE_Y - 1 : Math.max(EXIT_Y - 1, SHORE_Y - 1 - (x - 256) / 2);
        if(approach || berth || escapeCourt || path && !water) {
            floor = escapeCourt ? EXIT_Y - 1 : road;
            surface = escapeCourt ? Blocks.quartz_block : berth ? Blocks.planks : Blocks.stonebrick;
        }
        blocks[column] = Blocks.bedrock;
        Arrays.fill(blocks, column + 1, column + floor, region == Region.TARTARUS ? Blocks.netherrack : Blocks.stone);
        blocks[column + floor] = surface;
        Arrays.fill(blocks, column + roof, column + 255, Blocks.stone);
        blocks[column + 255] = Blocks.bedrock;

        if(water) {
            Arrays.fill(blocks, column + floor + 1, column + WATER_LEVEL + 1, WorldProviderUnderworld.riverWater);
            if(region == Region.STYX && path && x != 182 && x != 188) blocks[column + SHORE_Y - 1] = Blocks.stonebrick;
        } else if(region == Region.TARTARUS && !path && !escapeCourt && floor < 41) {
            Arrays.fill(blocks, column + floor + 1, column + 42, Blocks.lava);
        } else if(!path && !approach && !berth && !escapeCourt) {
            if(region == Region.FOREST) deadTree(blocks, metadata, column, x, z);
            if(region == Region.ASPHODEL && hash(x, z) % 13 == 0) blocks[column + floor + 1] = Blocks.red_mushroom;
            if(region == Region.PUNISHMENT && hash(x, z) % 29 == 0) {
                Arrays.fill(blocks, column + floor + 1, column + floor + 4, Blocks.nether_brick_fence);
            }
        }

        if(x >= -14 && x <= -8 && Math.abs(z - ROUTE_Z) <= 2) {
            blocks[column + SHORE_Y - 1] = Blocks.bedrock;
            if(x == -14 && Math.abs(z - ROUTE_Z) == 2) blocks[column + SHORE_Y] = Blocks.glowstone;
        }
        if((x == -3 || x == 44 || x == 173 || x == 196) && Math.abs(z - ROUTE_Z) == 2) {
            blocks[column + SHORE_Y] = Blocks.nether_brick_fence;
            blocks[column + SHORE_Y + 1] = Blocks.glowstone;
        }
        if(x == 51 && Math.abs(z - ROUTE_Z) <= 5) {
            int offset = Math.abs(z - ROUTE_Z);
            if(offset <= 3) blocks[column + 69] = Blocks.quartz_block;
            if(offset == 3 || offset == 4) flutedColumn(blocks, metadata, column, 63, 69);
            if(offset == 5) blocks[column + 63] = Blocks.glowstone;
        }
        if(region == Region.ASPHODEL && x >= 76 && x <= 94 && z >= 14 && z <= 25) {
            blocks[column + floor] = Blocks.quartz_block;
            if((x == 78 || x == 84 || x == 92) && (z == 15 || z == 24))
                flutedColumn(blocks, metadata, column, floor + 1, floor + 2 + (int) (hash(x, z) & 3L));
        }
        if(path && x >= 64 && x < EXIT_X && x % 12 == 0 && z == trailZ(x) + 1 && !water)
            blocks[column + road] = Blocks.glowstone;
        if(region == Region.TARTARUS && (x == 285 || x == 293 || x == 306) && trailOffset <= 3) {
            Arrays.fill(blocks, column + 41, column + SHORE_Y, null);
            blocks[column + 40] = Blocks.lava;
        }
        if(escapeCourt) {
            int offset = Math.abs(z - EXIT_Z);
            if(x == EXIT_X && (offset == 2 || offset == 3)) flutedColumn(blocks, metadata, column, EXIT_Y, EXIT_Y + 5);
            if(x == EXIT_X && offset < 2) blocks[column + EXIT_Y + 5] = Blocks.quartz_block;
            if(x == EXIT_X && offset == 0) blocks[column + EXIT_Y] = Blocks.glowstone;
        }
    }

    static boolean protectedShore(int x, int y, int z) {
        return x >= -14 && x <= -8 && Math.abs(z - ROUTE_Z) <= 2 && y >= SHORE_Y - 1 && y <= SHORE_Y + 2
                || (x >= -3 && x < 0 || x >= ACHERON_EAST && x <= 45)
                && Math.abs(z - ROUTE_Z) <= 2 && y >= SHORE_Y - 1 && y <= SHORE_Y + 2
                || Math.abs(x - EXIT_X) <= 2 && Math.abs(z - EXIT_Z) <= 2 && y >= EXIT_Y - 1 && y <= EXIT_Y + 2;
    }

    private static int trailZ(int x) {
        if(x < 268 || x >= 312) return ROUTE_Z;
        return ROUTE_Z + Math.min(9, Math.min(x - 268, 312 - x));
    }

    private static void flutedColumn(Block[] blocks, byte[] metadata, int column, int base, int top) {
        blocks[column + base] = blocks[column + top] = Blocks.quartz_block;
        for(int y = base + 1; y < top; ++y) {
            blocks[column + y] = Blocks.quartz_block;
            metadata[column + y] = 2;
        }
    }

    private void deadTree(Block[] blocks, byte[] metadata, int column, int x, int z) {
        int gridX = Math.floorDiv(x, 7) * 7 + 3, gridZ = Math.floorDiv(z, 7) * 7 + 3;
        long detail = hash(gridX, gridZ);
        if((detail & 3) == 0 || Math.abs(gridZ - ROUTE_Z) <= 3) return;
        int base = 64 + (int) Math.round(noise(gridX, gridZ, 25) * 7 + noise(gridX, gridZ, 9) * 2);
        int height = 4 + (int) (detail & 3);
        if(x == gridX && z == gridZ) for(int y = base + 1; y <= base + height; ++y) {
            blocks[column + y] = Blocks.log2;
            metadata[column + y] = 1;
        }
        if(Math.abs(x - gridX) == 1 && z == gridZ || x == gridX && Math.abs(z - gridZ) == 1) {
            int branch = column + base + height - 1;
            blocks[branch] = Blocks.log2;
            metadata[branch] = (byte) (x == gridX ? 9 : 5);
        }
    }

    private double noise(int x, int z, int scale) {
        int gx = Math.floorDiv(x, scale), gz = Math.floorDiv(z, scale);
        double fx = fade(Math.floorMod(x, scale) / (double) scale), fz = fade(Math.floorMod(z, scale) / (double) scale);
        return lerp(lerp(sample(gx, gz), sample(gx + 1, gz), fx),
                lerp(sample(gx, gz + 1), sample(gx + 1, gz + 1), fx), fz);
    }

    private double sample(int x, int z) { return (hash(x, z) & 1023L) / 511.5 - 1.0; }
    private static double fade(double t) { return t * t * (3 - 2 * t); }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    private long hash(int x, int z) {
        long value = seed ^ (x * 341873128712L) ^ (z * 132897987541L);
        value = (value ^ value >>> 33) * 0xff51afd7ed558ccdL;
        return value ^ value >>> 33;
    }

    @Override public Chunk loadChunk(int x, int z) { return provideChunk(x, z); }
    @Override public boolean chunkExists(int x, int z) { return true; }
    @Override public void populate(IChunkProvider provider, int x, int z) { }
    @Override public boolean saveChunks(boolean all, IProgressUpdate progress) { return true; }
    @Override public boolean unloadQueuedChunks() { return false; }
    @Override public boolean canSave() { return true; }
    @Override public String makeString() { return "RNT Underworld"; }
    @Override public List getPossibleCreatures(EnumCreatureType type, int x, int y, int z) { return Collections.emptyList(); }
    @Override public ChunkPosition func_147416_a(World world, String name, int x, int y, int z) {
        ChunkCoordinates landmark = UnderworldRegion.locate(name);
        return landmark == null ? null : new ChunkPosition(landmark.posX, landmark.posY, landmark.posZ);
    }
    @Override public int getLoadedChunkCount() { return 0; }
    @Override public void recreateStructures(int x, int z) { }
    @Override public void saveExtraData() { }
}
