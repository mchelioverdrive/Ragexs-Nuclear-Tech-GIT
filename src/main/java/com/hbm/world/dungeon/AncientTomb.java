package com.hbm.world.dungeon;

import java.util.Random;

import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.generic.TrappedBrick.Trap;
import com.hbm.entity.mob.EntityPyramidMummy;
import com.hbm.itempool.ItemPool;
import com.hbm.util.LootGenerator;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.world.World;

/** The small desert pyramid is carved after generating its complete stepped shell. */
public final class AncientTomb {
    public static final int RADIUS = 14;
    public static final int REACH = 17;

    public void build(World world, Random random, int x, int ground, int z) {
        int base = ground - 1;
        if(base < 9 || base + RADIUS >= world.getActualHeight()) return;
        Tomb tomb = new Tomb(world, random, x, base, z);
        for(int level = 0; level <= RADIUS; level++) {
            int edge = RADIUS - level;
            tomb.fill(-edge, level, -edge, edge, level, edge, Blocks.sandstone, level % 4 == 0 ? 2 : 0);
            for(int dx : new int[] {-edge, edge}) for(int dz : new int[] {-edge, edge})
                tomb.block(dx, level, dz, Blocks.sandstone, 1);
        }

        tomb.fill(-3, 0, RADIUS + 1, 3, 0, REACH, Blocks.sandstone, 2);
        tomb.fill(-1, 1, 4, 1, 3, REACH, Blocks.air, 0);
        for(int side : new int[] {-1, 1}) {
            tomb.fill(side * 2, 1, RADIUS, side * 2, 4, RADIUS, Blocks.sandstone, 1);
            tomb.block(side * 2, 3, RADIUS - 2, Blocks.glowstone, 0);
        }
        tomb.fill(-2, 4, RADIUS - 1, 2, 4, RADIUS, Blocks.sandstone, 2);
        tomb.fill(-8, 1, 3, 8, 3, 5, Blocks.air, 0);
        tomb.block(-5, 4, 4, ModBlocks.brick_jungle_trap, Trap.FALLING_ROCKS.ordinal());

        // The western bend terminates in a false burial room.
        tomb.fill(-8, 1, -5, -6, 3, 4, Blocks.air, 0);
        tomb.fill(-9, 1, -8, -5, 3, -4, Blocks.air, 0);
        tomb.sarcophagus(-7, 1, -7);
        tomb.block(-8, 3, -7, Blocks.glowstone, 0);
        tomb.chest(-8, 1, -5, "PYRAMID_OFFERINGS", 2, true);
        tomb.projectile(-9, 1, -5, 3);

        // Chiseled jambs disguise the door to the eastern offering room.
        tomb.fill(6, 1, -3, 8, 3, 4, Blocks.air, 0);
        tomb.fill(5, 1, -8, 9, 3, -5, Blocks.air, 0);
        tomb.fill(7, 1, -4, 7, 2, -4, Blocks.air, 0);
        tomb.block(7, 1, -4, Blocks.wooden_door, 3);
        tomb.block(7, 2, -4, Blocks.wooden_door, 8);
        tomb.block(7, 3, -4, Blocks.sandstone, 1);
        tomb.block(5, 3, -7, Blocks.glowstone, 0);
        tomb.chest(8, 1, -7, "PYRAMID_OFFERINGS", 3, false);
        tomb.projectile(9, 1, 1, 4);
        tomb.block(8, 1, 1, Blocks.stone_pressure_plate, 0);
        tomb.fill(8, -3, -1, 8, 0, -1, Blocks.air, 0);
        tomb.block(8, -4, -1, Blocks.sandstone, 2);
        tomb.fill(9, -3, -1, 9, 0, -1, Blocks.sandstone, 2);
        tomb.fill(8, -3, -1, 8, -1, -1, Blocks.ladder, 4);

        // The central stair turns into a protected underground burial chamber.
        for(int step = 0; step < 6; step++) {
            int dz = 2 - step;
            tomb.fill(-1, -step, dz, 1, 3 - step, dz, Blocks.air, 0);
            tomb.fill(-1, -step - 1, dz, 1, -step - 1, dz, Blocks.sandstone, 2);
            tomb.fill(-1, -step, dz, 1, -step, dz, Blocks.sandstone_stairs, 2);
        }
        tomb.fill(-5, -6, -11, 5, 0, -4, Blocks.sandstone, 2);
        tomb.fill(-4, -5, -10, 4, -1, -5, Blocks.air, 0);
        tomb.fill(-1, -5, -5, 1, -2, -4, Blocks.air, 0);
        for(int side : new int[] {-1, 1}) {
            tomb.fill(side * 3, -5, -8, side * 3, -2, -8, Blocks.sandstone, 1);
            tomb.block(side * 3, -2, -7, Blocks.glowstone, 0);
        }
        tomb.sarcophagus(0, -5, -9);
        tomb.chest(-2, -5, -9, "PYRAMID_BURIAL", 3, false);
        tomb.block(2, -5, -9, Blocks.mob_spawner, 0);
        configureSpawner(world.getTileEntity(x + 2, base - 5, z - 9));
    }

    public static void configureSpawner(TileEntity tile) {
        if(!(tile instanceof TileEntityMobSpawner)) return;
        TileEntityMobSpawner spawner = (TileEntityMobSpawner)tile;
        NBTTagCompound settings = new NBTTagCompound();
        spawner.writeToNBT(settings);
        settings.setString("EntityId", EntityPyramidMummy.SAVE_NAME);
        settings.setShort("MinSpawnDelay", (short)600);
        settings.setShort("MaxSpawnDelay", (short)1200);
        settings.setShort("Delay", (short)600);
        settings.setShort("SpawnCount", (short)1);
        settings.setShort("MaxNearbyEntities", (short)2);
        settings.setShort("RequiredPlayerRange", (short)12);
        settings.setShort("SpawnRange", (short)3);
        spawner.readFromNBT(settings);
        spawner.markDirty();
    }

    private static final class Tomb {
        final World world;
        final Random random;
        final int x, y, z;

        Tomb(World world, Random random, int x, int y, int z) {
            this.world = world;
            this.random = random;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        void block(int dx, int dy, int dz, Block block, int meta) {
            world.setBlock(x + dx, y + dy, z + dz, block, meta, 2);
        }

        void fill(int firstX, int firstY, int firstZ, int lastX, int lastY, int lastZ, Block block, int meta) {
            for(int dx = firstX; dx <= lastX; dx++) for(int dz = firstZ; dz <= lastZ; dz++)
                for(int dy = firstY; dy <= lastY; dy++) block(dx, dy, dz, block, meta);
        }

        void sarcophagus(int dx, int dy, int dz) {
            fill(dx, dy, dz - 1, dx, dy, dz + 1, Blocks.sandstone, 1);
            fill(dx, dy + 1, dz - 1, dx, dy + 1, dz + 1, Blocks.stone_slab, 1);
            block(dx, dy + 1, dz - 1, Blocks.gold_block, 0);
        }

        void chest(int dx, int dy, int dz, String pool, int rolls, boolean trapped) {
            block(dx, dy, dz, trapped ? Blocks.trapped_chest : Blocks.chest, 3);
            TileEntity tile = world.getTileEntity(x + dx, y + dy, z + dz);
            if(tile instanceof IInventory)
                LootGenerator.fillStructureInventory(random, (IInventory)tile, ItemPool.getPool(pool), rolls);
        }

        void projectile(int dx, int dy, int dz, int facing) {
            block(dx, dy, dz, Blocks.dispenser, facing);
            TileEntity tile = world.getTileEntity(x + dx, y + dy, z + dz);
            if(tile instanceof IInventory) ((IInventory)tile).setInventorySlotContents(4, new ItemStack(Items.arrow, 8));
        }
    }
}
