package com.hbm.blocks.generic;

import com.hbm.blocks.IRadResistantBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

public class BlockRadResistant extends Block implements IRadResistantBlock {

	public BlockRadResistant(Material mat) {
		super(mat);
	}


	@Override
	public int getResistance() {
		return 1;
	}
}
