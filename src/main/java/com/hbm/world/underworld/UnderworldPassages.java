package com.hbm.world.underworld;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkEvent;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static com.hbm.world.underworld.UnderworldRegion.*;

/** Stores the physical Dis gate state and the one-time passage migration for pre-existing chunks. */
public final class UnderworldPassages extends WorldSavedData {
    private static final String DATA = "rnt_underworld_passages";
    private final Set<Long> migratedChunks = new HashSet<>();
    private boolean gateKnown, gateOpen;

    public UnderworldPassages(String name) { super(name); }

    static UnderworldPassages get(World world) {
        UnderworldPassages data = (UnderworldPassages) world.perWorldStorage.loadData(UnderworldPassages.class, DATA);
        if(data == null) {
            data = new UnderworldPassages(DATA);
            world.perWorldStorage.setData(DATA, data);
        }
        return data;
    }

    boolean gateOpen() { return gateOpen; }

    void setGate(boolean open) {
        if(gateKnown && gateOpen == open) return;
        gateKnown = true;
        gateOpen = open;
        markDirty();
    }

    @Override public void readFromNBT(NBTTagCompound data) {
        gateKnown = data.getBoolean("GateKnown");
        gateOpen = data.getBoolean("GateOpen");
        migratedChunks.clear();
        NBTTagList list = data.getTagList("MigratedChunks", 10);
        for(int i = 0; i < list.tagCount(); ++i) migratedChunks.add(list.getCompoundTagAt(i).getLong("Chunk"));
    }

    @Override public void writeToNBT(NBTTagCompound data) {
        data.setBoolean("GateKnown", gateKnown);
        data.setBoolean("GateOpen", gateOpen);
        NBTTagList list = new NBTTagList();
        for(long key : migratedChunks) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Chunk", key);
            list.appendTag(entry);
        }
        data.setTag("MigratedChunks", list);
    }

    public static final class Events {
        @SubscribeEvent public void loadChunk(ChunkEvent.Load event) {
            World world = event.world;
            if(world.isRemote || !(world.provider instanceof WorldProviderUnderworld)) return;
            Chunk chunk = event.getChunk();
            int baseX = chunk.xPosition << 4, baseZ = chunk.zPosition << 4;
            boolean gate = baseX <= DIS_GATE_X && baseX + 15 >= DIS_GATE_X && baseZ <= ROAD_Z && baseZ + 15 >= ROAD_Z;
            boolean cityExit = intersects(baseX, baseZ, 3289, 3292, ROAD_Z - 4, ROAD_Z + 4);
            boolean detour = intersects(baseX, baseZ, InfernoTerrain.DETOUR_WEST - InfernoTerrain.ROAD_WIDTH,
                    InfernoTerrain.DETOUR_EAST + InfernoTerrain.ROAD_WIDTH, ROAD_Z - InfernoTerrain.ROAD_WIDTH,
                    InfernoTerrain.DETOUR_Z + InfernoTerrain.ROAD_WIDTH);
            if(!gate && !cityExit && !detour) return;
            UnderworldPassages passages = get(world);
            if(gate && !passages.gateKnown) {
                // Earlier saves persisted the opened bars as ordinary air blocks, with no world gate flag.
                int floor = floorOfRoad(DIS_GATE_X);
                passages.setGate(chunk.getBlock(DIS_GATE_X & 15, floor + 1, ROAD_Z & 15) == Blocks.air
                        && chunk.getBlock(DIS_GATE_X & 15, floor + 2, ROAD_Z & 15) == Blocks.air);
            }
            long key = (long) chunk.xPosition << 32 | chunk.zPosition & 0xffffffffL;
            if(gate && passages.gateOpen) {
                int floor = floorOfRoad(DIS_GATE_X);
                for(int dz = -4; dz <= 4; ++dz) for(int y = floor + 1; y <= floor + 7; ++y) {
                    int x = DIS_GATE_X & 15, z = (ROAD_Z + dz) & 15;
                    if(chunk.getBlock(x, y, z) == Blocks.iron_bars) chunk.func_150807_a(x, y, z, Blocks.air, 0);
                }
            }
            if(passages.migratedChunks.contains(key)) return;
            if(cityExit || detour) migrateTerrain(world, chunk, baseX, baseZ);
            passages.migratedChunks.add(key);
            passages.markDirty();
        }

        private static boolean intersects(int baseX, int baseZ, int minX, int maxX, int minZ, int maxZ) {
            return baseX <= maxX && baseX + 15 >= minX && baseZ <= maxZ && baseZ + 15 >= minZ;
        }

        private static void migrateTerrain(World world, Chunk chunk, int baseX, int baseZ) {
            InfernoTerrain terrain = new InfernoTerrain(world.getSeed());
            Block[] original = new Block[256], updated = new Block[256];
            byte[] originalMeta = new byte[256], updatedMeta = new byte[256];
            InfernoTerrain.Column oldColumn = new InfernoTerrain.Column(original, originalMeta);
            InfernoTerrain.Column newColumn = new InfernoTerrain.Column(updated, updatedMeta);
            for(int x = 0; x < 16; ++x) for(int z = 0; z < 16; ++z) {
                int wx = baseX + x, wz = baseZ + z;
                UnderworldRegion region = at(wx, wz);
                Arrays.fill(original, null);
                Arrays.fill(updated, null);
                Arrays.fill(originalMeta, (byte) 0);
                Arrays.fill(updatedMeta, (byte) 0);
                terrain.build(oldColumn, 0, wx, wz, region, false, true);
                terrain.build(newColumn, 0, wx, wz, region, false, false);
                for(int y = 1; y < 255; ++y) {
                    Block before = original[y] == null ? Blocks.air : original[y];
                    Block after = updated[y] == null ? Blocks.air : updated[y];
                    if(before == after && originalMeta[y] == updatedMeta[y]) continue;
                    // Only replace cells that still contain their previous generated material.
                    if(chunk.getBlock(x, y, z) == before && chunk.getBlockMetadata(x, y, z) == originalMeta[y])
                        chunk.func_150807_a(x, y, z, after, updatedMeta[y]);
                }
            }
        }
    }
}
