package com.hbm.world.dungeon;

import java.util.Random;

import com.hbm.blocks.ModBlocks;
import com.hbm.itempool.ItemPool;
import com.hbm.itempool.ItemPoolsLegacy;
import com.hbm.tileentity.machine.storage.TileEntityCrateSteel;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemDoor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

/** The waste tank's original 5-by-7 footprint also fits partially generated legacy sites. */
public class Barrel extends WorldGenerator {

	@Override
	public boolean generate(World world, Random rand, int x, int y, int z) {
		if(y < 1 || y + 6 > 255) return false;
		boolean breached = rand.nextInt(4) == 0;

		for(int dx = 0; dx < 5; dx++) for(int dz = 0; dz < 7; dz++) {
			world.setBlock(x + dx, y - 1, z + dz, ModBlocks.reinforced_brick);
			for(int dy = 0; dy <= 6; dy++) {
				boolean wall = dx == 0 || dx == 4 || dz == 0 || dz == 6;
				boolean pool = dx > 0 && dx < 4 && dz > 0 && dz < 4;
				Block block = wall || dy == 6 || dz == 4 && dy <= 3 ? ModBlocks.concrete_smooth : Blocks.air;
				if(pool && dy <= (breached ? 0 : 3)) block = Blocks.water;
				if(breached && dx == 2 && dz == 1 && dy == 6) block = Blocks.air;
				world.setBlock(x + dx, y + dy, z + dz, block, 0, 2);
			}
		}

		for(int dx = 1; dx <= 3; dx++) {
			Block cask = breached && dx == 2 ? ModBlocks.yellow_barrel : ModBlocks.vitrified_barrel;
			world.setBlock(x + dx, y, z + 2, cask, 0, 2);
		}
		if(breached) {
			world.setBlock(x + 1, y, z + 1, ModBlocks.sellafield, 2, 2);
			world.setBlock(x + 3, y, z + 3, ModBlocks.sellafield, 1, 2);
		}

		for(int dy = 0; dy <= 3; dy++) world.setBlock(x + 1, y + dy, z + 5, Blocks.ladder, 5, 2);
		world.setBlock(x + 2, y + 3, z + 5, ModBlocks.steel_grate, 0, 2);
		world.setBlock(x + 3, y, z + 5, ModBlocks.crate_steel, 0, 2);
		TileEntity crate = world.getTileEntity(x + 3, y, z + 5);
		if(crate instanceof TileEntityCrateSteel)
			WeightedRandomChestContent.generateChestContents(rand, ItemPool.getPool(ItemPoolsLegacy.POOL_EXPENSIVE), (TileEntityCrateSteel) crate, 16);
		world.setBlock(x + 2, y, z + 6, Blocks.air, 0, 2);
		world.setBlock(x + 2, y + 1, z + 6, Blocks.air, 0, 2);
		ItemDoor.placeDoorBlock(world, x + 2, y, z + 6, 2, Blocks.wooden_door);
		world.setBlock(x + 1, y + 1, z + 6, ModBlocks.concrete_colored, 4, 2);
		world.setBlock(x + 3, y + 1, z + 6, ModBlocks.concrete_colored, 4, 2);
		world.setBlock(x + 2, y + 4, z + 4, ModBlocks.reinforced_glass, 0, 2);
		return true;
	}
}
