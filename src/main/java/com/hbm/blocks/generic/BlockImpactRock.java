package com.hbm.blocks.generic;

import java.util.ArrayList;

import com.hbm.blocks.BlockEnumMulti;
import com.hbm.items.ModItems;

import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class BlockImpactRock extends BlockEnumMulti {

	private enum Variant {
		CRYSTALLINE_BRECCIA, FRACTURED_CRYSTALLINE_ROCK, CRYSTALLINE_MELT_ROCK,
		SANDSTONE_BRECCIA, FRACTURED_SANDSTONE, SANDSTONE_MELT_ROCK,
		CARBONATE_BRECCIA, FRACTURED_LIMESTONE, CARBONATE_MELT_ROCK,
		BASALT_BRECCIA, FRACTURED_BASALT, BASALT_MELT_ROCK,
		SHOCKED_QUARTZ, IRON_NICKEL_FRAGMENTS
	}

	public static final int BRECCIA = 0, FRACTURED = 1, MELT = 2;
	public static final int CRYSTALLINE = Variant.CRYSTALLINE_BRECCIA.ordinal();
	public static final int SANDSTONE = Variant.SANDSTONE_BRECCIA.ordinal();
	public static final int CARBONATE = Variant.CARBONATE_BRECCIA.ordinal();
	public static final int BASALT = Variant.BASALT_BRECCIA.ordinal();
	public static final int SHOCKED_QUARTZ = Variant.SHOCKED_QUARTZ.ordinal();
	public static final int IRON_NICKEL = Variant.IRON_NICKEL_FRAGMENTS.ordinal();

	public BlockImpactRock() {
		super(Material.rock, Variant.class, true, true);
		setHarvestLevel("pickaxe", 1);
	}

	@Override
	public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
		if(meta != IRON_NICKEL) return super.getDrops(world, x, y, z, meta, fortune);

		ArrayList<ItemStack> drops = new ArrayList<ItemStack>(2);
		drops.add(new ItemStack(ModItems.powder_iron));
		drops.add(new ItemStack(ModItems.nugget_nickel));
		return drops;
	}
}
