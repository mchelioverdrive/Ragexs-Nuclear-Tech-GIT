package com.hbm.blocks.gas;

import com.hbm.lib.RefStrings;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

public abstract class BlockGasInvisible extends BlockGasBase {

	@SideOnly(Side.CLIENT)
	IIcon itemIcon;

	protected BlockGasInvisible(float red, float green, float blue) {
		super(red, green, blue);
	}

	@Override
	public boolean canRenderInPass(int pass) {
		return false;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister register) {
		itemIcon = register.registerIcon(getTextureName());
		// Forge 1.7.10 sprint particles use the block icon even for render type -1.
		blockIcon = register.registerIcon(RefStrings.MODID + ":gas_invisible");
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean addHitEffects(World world, MovingObjectPosition target, EffectRenderer renderer) {
		return true;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean addDestroyEffects(World world, int x, int y, int z, int meta, EffectRenderer renderer) {
		return true;
	}

	public static class ItemBlockGas extends ItemBlock {

		private final BlockGasInvisible gas;

		public ItemBlockGas(Block block) {
			super(block);
			this.gas = (BlockGasInvisible) block;
		}

		@Override
		@SideOnly(Side.CLIENT)
		public IIcon getIconFromDamage(int damage) {
			return gas.itemIcon;
		}
	}
}
