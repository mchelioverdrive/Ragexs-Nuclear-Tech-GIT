package com.hbm.world.gen.structure;

import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.generic.TrappedBrick.Trap;
import com.hbm.entity.mob.EntityPyramidMummy;
import com.hbm.util.fauxpointtwelve.BlockPos;
import com.hbm.util.fauxpointtwelve.Rotation;
import com.hbm.world.gen.structure.SettlementPlan.Column;
import com.hbm.world.gen.structure.SettlementPlan.State;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

/** Royal necropolis with a sandstone core represented by one height per column. */
final class MassivePyramid {
    static final int APEX = 127, MANUAL_RISE = 64, MIN_BASE = 55, MAX_BASE = 81;
    static final int APPROACH = 7, MIN_LAYER = -16;
    private static final int[] STAIR_FACING = {3, 0, 2, 1};
    private static final int[] BLOCK_FACING = {2, 5, 3, 4};
    private static final State CUT = new State(Blocks.sandstone, 2);
    private static final State STONE = new State(Blocks.sandstone, 0);
    private static final State CARVED = new State(Blocks.sandstone, 1);
    private static final State AIR = SettlementPlan.AIR;

    private final SettlementPlan plan = new SettlementPlan();
    private final int radius;
    private final PyramidColumn[][] columns;
    private final Rotation rotation;

    static int radius(int rise) { return rise * 79 / 100; }

    static boolean desert(BiomeGenBase biome) {
        return biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SANDY)
                && BiomeDictionary.isBiomeOfType(biome, Type.HOT)
                && !BiomeDictionary.isBiomeOfType(biome, Type.OCEAN);
    }

    static StructureBoundingBox naturalBounds(int x, int y, int z) {
        int radius = radius(APEX - y);
        return new StructureBoundingBox(x - radius, y + MIN_LAYER, z - radius, x + radius, APEX, z + radius + APPROACH);
    }

    static SettlementPlan build(int x, int y, int z, Rotation rotation, boolean natural) {
        MassivePyramid tomb = new MassivePyramid(x, y, z, natural ? APEX - y : MANUAL_RISE, rotation);
        tomb.layout();
        return tomb.plan;
    }

    private MassivePyramid(int x, int y, int z, int rise, Rotation rotation) {
        this.radius = radius(rise);
        this.rotation = rotation;
        columns = new PyramidColumn[2 * radius + 1][2 * radius + APPROACH + 1];
        for(int dx = -radius; dx <= radius; dx++) for(int dz = -radius; dz <= radius + APPROACH; dz++) {
            int edge = Math.max(Math.abs(dx), Math.abs(dz));
            if(edge > radius && Math.abs(dx) > 6) continue;
            int core = edge > radius ? 0 : rise - (edge * 100 + 78) / 79;
            BlockPos offset = new BlockPos(dx, 0, dz).rotate(rotation);
            PyramidColumn column = new PyramidColumn(x + offset.getX(), y, z + offset.getZ(), core);
            columns[dx + radius][dz + radius] = column;
            plan.addColumn(column);
        }
    }

    private void layout() {
        // South approach, portal, and central ceremonial hall.
        fill(-3, 0, radius + 1, 3, 0, radius + APPROACH, CUT);
        fill(-2, 1, 16, 2, 4, radius + APPROACH, AIR);
        block(-1, 5, 23, ModBlocks.brick_jungle_trap, Trap.FALLING_ROCKS.ordinal());
        fill(-3, 5, radius - 1, 3, 5, radius + 1, CARVED);
        for(int side : new int[] {-1, 1}) fill(side * 3, 1, radius - 1, side * 3, 4, radius + 1, CARVED);

        fill(-10, 1, -13, 10, 10, 16, AIR);
        fill(-10, 0, -13, 10, 0, 16, CUT);
        for(int side : new int[] {-1, 1}) for(int dz = -9; dz <= 12; dz += 7) {
            fill(side * 7, 1, dz, side * 7, 9, dz, CARVED);
            block(side * 7, 9, dz, Blocks.glowstone, 0);
            block(side * 7, 4, dz, Blocks.glowstone, 0);
        }
        fill(-4, 1, -13, 4, 1, -11, CUT);
        sarcophagus(0, 2, -12);
        mummy(5, 1, -9);

        // The hall and outer galleries connect at both ends.
        fill(-23, 1, 5, 23, 4, 8, AIR);
        fill(-22, 1, -13, 22, 4, -10, AIR);
        fill(-21, 1, -11, -18, 4, 6, AIR);
        fill(18, 1, -11, 21, 4, 6, AIR);
        for(int side : new int[] {-1, 1}) {
            int wall = side * 21;
            for(int dz : new int[] {-10, -3, 4}) block(wall, 4, dz, Blocks.glowstone, 0);
        }
        fill(21, 1, -5, 27, 4, -2, AIR);
        fill(25, 1, -9, 29, 4, -3, AIR);
        sarcophagus(27, 1, -7);
        chest(25, 1, -7, "PYRAMID_OFFERINGS", true);
        // Opening the false burial chest also powers the loaded dispenser next to it.
        projectile(25, 1, -8, 1);
        block(28, 4, -8, Blocks.glowstone, 0);

        fill(-27, 1, -6, -21, 4, -3, AIR);
        fill(-29, 1, -8, -25, 4, -3, AIR);
        door(-24, 1, -5, 1);
        fill(-24, 1, -6, -24, 4, -6, CARVED);
        fill(-24, 1, -4, -24, 4, -3, CARVED);
        chest(-27, 1, -7, "PYRAMID_BURIAL", false);
        block(-28, 4, -7, Blocks.glowstone, 0);
        pit(-23, -4, -4);
        projectile(20, 1, 13, 0);
        fill(18, 1, 9, 22, 4, 12, AIR);
        block(20, 1, 12, Blocks.stone_pressure_plate, 0);

        // East stair descends from ground level into the royal undercroft.
        underground(-14, -13, -23, 15, -5, -8);
        underground(12, -13, -11, 21, -7, -7);
        underground(-23, -13, -18, -13, -7, -8);
        underground(-22, -13, -10, -16, -7, -6);
        for(int step = 0; step <= 12; step++) stair(18, 20, -step, 4 - step, 2);
        for(int step = 0; step <= 12; step++) stair(-21, -19, -step, 5 - step, 2);
        fill(17, -12, -9, 20, -8, -9, AIR);
        fill(-21, -12, -8, -19, -9, -8, AIR);
        fill(-21, -12, -10, -19, -9, -10, AIR);
        fill(-14, -12, -15, -13, -9, -12, AIR);
        fill(11, -12, -10, 16, -9, -9, AIR);
        for(int side : new int[] {-1, 1}) for(int dz : new int[] {-20, -15, -11}) {
            fill(side * 8, -12, dz, side * 8, -6, dz, CARVED);
            block(side * 8, -8, dz, Blocks.glowstone, 0);
        }
        fill(-3, -12, -21, 3, -12, -17, CUT);
        sarcophagus(0, -11, -19);
        mummy(-4, -12, -17);
        mummy(4, -12, -17);
        chest(3, -11, -20, "PYRAMID_ROYAL", false);
        chest(-17, -12, -16, "PYRAMID_OFFERINGS", false);

        // The west stair rises to the upper archive and hidden treasury.
        for(int step = 0; step < 16; step++) stair(-16, -14, 1 + step, 6 - step, 0);
        fill(-17, 16, -18, 16, 16, -10, CUT);
        fill(-17, 17, -18, 16, 21, -10, AIR);
        fill(-17, 17, -10, -14, 19, -10, AIR);
        fill(5, 16, -10, 13, 16, -3, CUT);
        fill(5, 17, -9, 13, 20, -3, AIR);
        fill(5, 17, -10, 13, 20, -10, CARVED);
        door(9, 17, -10, 2);
        for(int dx : new int[] {-15, -6, 3, 13}) block(dx, 20, -14, Blocks.glowstone, 0);
        block(9, 20, -5, Blocks.glowstone, 0);
        sarcophagus(10, 17, -6);
        chest(12, 17, -5, "PYRAMID_ROYAL", false);
        mummy(0, 17, -14);
    }

    private PyramidColumn column(int x, int z) { return columns[x + radius][z + radius]; }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, State state) {
        for(int x = x1; x <= x2; x++) for(int z = z1; z <= z2; z++) for(int y = y1; y <= y2; y++)
            column(x, z).set(y, state);
    }

    private void block(int x, int y, int z, Block block, int meta) {
        column(x, z).set(y, new State(block, meta));
    }

    private void underground(int x1, int y1, int z1, int x2, int y2, int z2) {
        fill(x1, y1, z1, x2, y2, z2, CUT);
        fill(x1 + 1, y1 + 1, z1 + 1, x2 - 1, y2 - 1, z2 - 1, AIR);
    }

    private void stair(int x1, int x2, int y, int z, int uphill) {
        fill(x1, y - 1, z, x2, y - 1, z, CUT);
        fill(x1, y + 1, z, x2, y + 3, z, AIR);
        fill(x1, y, z, x2, y, z, new State(Blocks.sandstone_stairs, STAIR_FACING[direction(uphill)]));
    }

    private void sarcophagus(int x, int y, int z) {
        fill(x, y, z - 1, x, y, z + 1, CARVED);
        fill(x, y + 1, z - 1, x, y + 1, z + 1, new State(Blocks.stone_slab, 1));
        block(x, y + 1, z - 1, Blocks.hardened_clay, 0);
    }

    private void door(int x, int y, int z, int facing) {
        block(x, y, z, Blocks.wooden_door, (direction(facing) + 3) & 3);
        block(x, y + 1, z, Blocks.wooden_door, 8);
    }

    private void pit(int x, int bottom, int z) {
        block(x, bottom, z, Blocks.sandstone, 2);
        block(x, 0, z, Blocks.air, 0);
        for(int y = bottom + 1; y <= -1; y++) {
            block(x - 1, y, z, Blocks.sandstone, 2);
            block(x, y, z, Blocks.ladder, BLOCK_FACING[direction(1)]);
        }
    }

    private void projectile(int x, int y, int z, int facing) {
        column(x, z).set(y, new State(Blocks.dispenser, BLOCK_FACING[direction(facing)], null, "PYRAMID_ARROWS"));
    }

    private void chest(int x, int y, int z, String pool, boolean trapped) {
        column(x, z).set(y, new State(trapped ? Blocks.trapped_chest : Blocks.chest, BLOCK_FACING[direction(2)], null, pool));
    }

    private void mummy(int x, int y, int z) {
        PyramidColumn column = column(x, z);
        column.livestock = EntityPyramidMummy.SAVE_NAME;
        column.spawnLayer = y;
    }

    private int direction(int local) { return (local + rotation.ordinal()) & 3; }

    static final class PyramidColumn extends Column {
        private final int solidTop;

        PyramidColumn(int x, int y, int z, int top) {
            super(x, y, z, CUT, top);
            solidTop = top;
        }

        @Override int minimumLayer() { return MIN_LAYER; }

        @Override State at(int layer) {
            State authored = authored(layer);
            if(authored != null) return authored;
            if(layer < 0 || layer > solidTop) return AIR;
            if(layer == solidTop && solidTop >= 46) return CARVED;
            return layer % 6 == 0 ? CUT : STONE;
        }
    }
}
