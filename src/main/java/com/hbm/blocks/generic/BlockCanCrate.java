package com.hbm.blocks.generic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.hbm.items.ModItems;

import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class BlockCanCrate extends Block {

	public BlockCanCrate(Material p_i45394_1_) {
		super(p_i45394_1_);
	}

	public static int renderID = RenderingRegistry.getNextAvailableRenderId();

	@Override
	public int getRenderType() {
		return renderID;
	}

	@Override
	public boolean isOpaqueCube() {
		return false;
	}

	@Override
	public boolean renderAsNormalBlock() {
		return false;
	}

	@Override
	public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
		ItemStack held = player.getHeldItem();
		if(held == null || held.getItem() != ModItems.crowbar) return false;

		if(!world.isRemote && world.getBlock(x, y, z) == this) {
			List<ItemStack> items = getContents(world, x, y, z);
			if(!items.isEmpty() && world.setBlockToAir(x, y, z)) {
				dropContents(world, x, y, z, items);
				world.playSoundEffect(x, y, z, "hbm:block.crateBreak", 0.5F, 1.0F);
			}
		}
		return true;
	}

	public void dropContents(World world, int x, int y, int z) {
		dropContents(world, x, y, z, getContents(world, x, y, z));
	}

	private void dropContents(World world, int x, int y, int z, List<ItemStack> items) {
		for(ItemStack item : items) {
			this.dropBlockAsItem(world, x, y, z, item);
		}
	}

	public ArrayList<ItemStack> getContents(World world, int x, int y, int z) {
		ArrayList<ItemStack> ret = new ArrayList<>();
		if(world.isRemote) return ret;

		List<ItemStack> pool = createLootPool();
		if(pool.isEmpty()) return ret;

		int count = getContentAmount(world.rand);
		for(int i = 0; i < count; i++) {
			ret.add(pool.get(world.rand.nextInt(pool.size())).copy());
		}
		return ret;
	}

	public ItemStack getRandomItem(Random rand) {
		List<ItemStack> pool = createLootPool();
		return pool.isEmpty() ? null : pool.get(rand.nextInt(pool.size())).copy();
	}

	private List<ItemStack> createLootPool() {
		List<ItemStack> pool = new ArrayList<>();
		// Preserve the current distribution of 13 Smart cans to one of each other item.
		BlockCrate.addToListWithWeight(pool, ModItems.can_smart, 13);
		BlockCrate.addToListWithWeight(pool, ModItems.can_creature, 1);
		BlockCrate.addToListWithWeight(pool, ModItems.can_redbomb, 1);
		BlockCrate.addToListWithWeight(pool, ModItems.can_mrsugar, 1);
		BlockCrate.addToListWithWeight(pool, ModItems.can_overcharge, 1);
		BlockCrate.addToListWithWeight(pool, ModItems.can_luna, 1);
		BlockCrate.addToListWithWeight(pool, ModItems.can_breen, 1);
		BlockCrate.addToListWithWeight(pool, ModItems.can_bepis, 1);
		BlockCrate.addToListWithWeight(pool, ModItems.pudding, 1);
		BlockCrate.validateLootPool(this, pool);
		return pool;
	}

	public int getContentAmount(Random rand) {
		return 5 + rand.nextInt(4);
	}
}
