package com.hbm.blocks.generic;

import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

public class BlockFallingRad extends BlockFalling {

	private final float radIn;
	public BlockFallingRad(Material mat, float rad, float max) {
		super(mat);
		this.setTickRandomly(true);
		radIn = rad;
	}

	public float getRadiationRate() {
		return radIn;
	}

	@Override
	public int tickRate(World world) {
		return 20;
	}

}
