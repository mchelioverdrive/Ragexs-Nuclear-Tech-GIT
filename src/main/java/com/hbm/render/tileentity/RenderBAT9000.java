package com.hbm.render.tileentity;

import org.lwjgl.opengl.GL11;

import com.hbm.blocks.ModBlocks;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.main.ResourceManager;
import com.hbm.render.RenderStateGuard;
import com.hbm.render.util.DiamondPronter;
import com.hbm.tileentity.machine.storage.TileEntityMachineBAT9000;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

public class RenderBAT9000 extends TileEntitySpecialRenderer implements IItemRendererProvider {

	@Override
	public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
		TileEntityMachineBAT9000 bat = (TileEntityMachineBAT9000) te;
		RenderStateGuard.push("BAT9000");
		try {
			GL11.glTranslated(x + 0.5, y, z + 0.5);
			GL11.glEnable(GL11.GL_LIGHTING);
			renderTank(bat.tank);
		} finally {
			RenderStateGuard.pop("BAT9000");
		}
	}

	private static void renderTank(FluidTank tank) {
		GL11.glEnable(GL11.GL_CULL_FACE);
		GL11.glColor4f(1, 1, 1, 1);
		GL11.glShadeModel(GL11.GL_SMOOTH);
		Minecraft.getMinecraft().renderEngine.bindTexture(ResourceManager.bat9000_tex);
		ResourceManager.bat9000.renderAll();

		FluidType type = TankLabel.contents(tank);
		if(type == null) return;

		GL11.glDisable(GL11.GL_LIGHTING);
		for(int side = 0; side < 4; side++) {
			double rotation = side * 90;
			// The shell is a 16-sided cylinder. The placard sits above the rim on a flat facet.
			TankLabel.Surface.BAT9000.render(type, rotation + 11.25, 2.455, 4.06, 0);

			GL11.glPushMatrix();
			try {
				GL11.glRotated(rotation + 45, 0, 1, 0);
				GL11.glTranslated(2.5, 2.25, 0);
				GL11.glScalef(1, 0.75F, 0.75F);
				DiamondPronter.pront(type.poison, type.flammability, type.reactivity, type.symbol);
			} finally {
				GL11.glPopMatrix();
			}
		}

		if(tank.getMaxFill() > 0) drawLevel(TankLabel.color(type), 1.5 + 1.5 * Math.min(1D, (double) tank.getFill() / tank.getMaxFill()));
	}

	private static void drawLevel(int color, double top) {
		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glDisable(GL11.GL_CULL_FACE);
		Tessellator tess = Tessellator.instance;
		tess.startDrawingQuads();
		tess.setColorOpaque_I(color);
		for(int side = -1; side <= 1; side += 2) {
			double offset = 2.2 * side;
			tess.addVertex(offset, 1.5, -0.5);
			tess.addVertex(offset, top, -0.5);
			tess.addVertex(offset, top, 0.5);
			tess.addVertex(offset, 1.5, 0.5);
			tess.addVertex(-0.5, 1.5, offset);
			tess.addVertex(-0.5, top, offset);
			tess.addVertex(0.5, top, offset);
			tess.addVertex(0.5, 1.5, offset);
		}
		tess.draw();
	}

	@Override
	public Item getItemForRenderer() {
		return Item.getItemFromBlock(ModBlocks.machine_bat9000);
	}

	@Override
	public IItemRenderer getRenderer() {
		return new FluidTankItemRenderer(64_000) {
			@Override
			public void renderInventory() {
				GL11.glTranslated(0, -3, 0);
				GL11.glScaled(2, 2, 2);
			}

			@Override
			void renderTank(ItemStack item, FluidTank tank, boolean exploded) {
				RenderBAT9000.renderTank(tank);
			}
		};
	}
}
