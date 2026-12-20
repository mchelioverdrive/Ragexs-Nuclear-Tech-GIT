package com.hbm.render.tileentity;

import org.lwjgl.opengl.GL11;

import com.hbm.blocks.ModBlocks;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.main.ResourceManager;
import com.hbm.render.RenderStateGuard;
import com.hbm.render.util.DiamondPronter;
import com.hbm.render.util.ObjUtil;
import com.hbm.tileentity.machine.storage.TileEntityBarrel;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

public class RenderFluidBarrel extends TileEntitySpecialRenderer implements IItemRendererProvider {

	@Override
	public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
		TileEntityBarrel barrel = (TileEntityBarrel) te;
		FluidType type = TankLabel.contents(barrel.tank);
		if(type == null) return;

		RenderStateGuard.push("Fluid barrel");
		try {
			GL11.glTranslated(x + 0.5, y, z + 0.5);
			renderMarkings(type);
		} finally {
			RenderStateGuard.pop("Fluid barrel");
		}
	}

	private static void renderMarkings(FluidType type) {
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glColor4f(1, 1, 1, 1);
		for(int side = 0; side < 4; side++) {
			double rotation = side * 90;
			TankLabel.Surface.BARREL.render(type, rotation, 0.378, 0.34, 0);
			GL11.glPushMatrix();
			try {
				GL11.glRotated(rotation, 0, 1, 0);
				GL11.glTranslated(0.4, 0.75, -0.15);
				GL11.glScalef(1, 0.35F, 0.35F);
				DiamondPronter.pront(type.poison, type.flammability, type.reactivity, type.symbol);
			} finally {
				GL11.glPopMatrix();
			}
		}
	}

	@Override
	public Item getItemForRenderer() {
		return Item.getItemFromBlock(ModBlocks.barrel_plastic);
	}

	@Override
	public Item[] getItemsForRenderer() {
		return new Item[] {getItemForRenderer(), Item.getItemFromBlock(ModBlocks.barrel_corroded),
				Item.getItemFromBlock(ModBlocks.barrel_iron), Item.getItemFromBlock(ModBlocks.barrel_steel),
				Item.getItemFromBlock(ModBlocks.barrel_tcalloy), Item.getItemFromBlock(ModBlocks.barrel_antimatter)};
	}

	@Override
	public IItemRenderer getRenderer() {
		return new FluidTankItemRenderer(0) {
			@Override
			public void renderInventory() {
				GL11.glTranslated(0, -6, 0);
				GL11.glScaled(10, 10, 10);
			}

			@Override
			public void renderNonInv() {
				GL11.glScaled(2, 2, 2);
			}

			@Override
			void renderTank(ItemStack item, FluidTank tank, boolean exploded) {
				Block block = Block.getBlockFromItem(item.getItem());
				Minecraft.getMinecraft().renderEngine.bindTexture(TextureMap.locationBlocksTexture);
				GL11.glColor4f(1, 1, 1, 1);
				Tessellator tess = Tessellator.instance;
				tess.startDrawingQuads();
				ObjUtil.renderWithIcon(ResourceManager.barrel, block.getIcon(0, item.getItemDamage()), tess, 0, false);
				tess.draw();

				FluidType type = TankLabel.contents(tank);
				if(type != null) renderMarkings(type);
			}
		};
	}
}
