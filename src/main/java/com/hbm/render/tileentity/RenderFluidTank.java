package com.hbm.render.tileentity;

import org.lwjgl.opengl.GL11;

import com.hbm.blocks.ModBlocks;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.main.ResourceManager;
import com.hbm.render.RenderStateGuard;
import com.hbm.render.util.DiamondPronter;
import com.hbm.tileentity.machine.storage.TileEntityMachineFluidTank;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.model.IModelCustom;

public class RenderFluidTank extends TileEntitySpecialRenderer implements IItemRendererProvider {

	@Override
	public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
		TileEntityMachineFluidTank tank = (TileEntityMachineFluidTank) tileEntity;
		RenderStateGuard.push("Fluid tank");
		try {
			GL11.glTranslated(x + 0.5, y, z + 0.5);
			GL11.glEnable(GL11.GL_LIGHTING);

			switch(tileEntity.getBlockMetadata() - 10) {
			case 2: GL11.glRotatef(180, 0, 1, 0); break;
			case 4: GL11.glRotatef(270, 0, 1, 0); break;
			case 5: GL11.glRotatef(90, 0, 1, 0); break;
			}
			renderTank(TankLabel.contents(tank.tank), tank.hasExploded);
		} finally {
			RenderStateGuard.pop("Fluid tank");
		}
	}

	private static void renderTank(FluidType type, boolean exploded) {
		IModelCustom model = exploded ? ResourceManager.fluidtank_exploded : ResourceManager.fluidtank;
		GL11.glDisable(GL11.GL_CULL_FACE);
		GL11.glShadeModel(GL11.GL_SMOOTH);
		GL11.glColor4f(1, 1, 1, 1);
		Minecraft.getMinecraft().renderEngine.bindTexture(ResourceManager.tank_tex);
		model.renderPart("Frame");
		if(exploded) {
			Minecraft.getMinecraft().renderEngine.bindTexture(ResourceManager.tank_inner_tex);
			model.renderPart("TankInner");
		}

		int color = TankLabel.color(type);
		// Keep the shell's shading visible even for near-black registered colors.
		GL11.glEnable(GL11.GL_COLOR_MATERIAL);
		GL11.glColorMaterial(GL11.GL_FRONT_AND_BACK, GL11.GL_AMBIENT_AND_DIFFUSE);
		GL11.glColor3f(0.18F + 0.82F * (color >> 16 & 255) / 255F,
				0.18F + 0.82F * (color >> 8 & 255) / 255F, 0.18F + 0.82F * (color & 255) / 255F);
		Minecraft.getMinecraft().renderEngine.bindTexture(ResourceManager.tank_shell_tex);
		model.renderPart("Tank");
		GL11.glColor4f(1, 1, 1, 1);
		if(type == null) return;

		// The damaged shell needs shorter labels on the surviving ends of its side facets.
		TankLabel.Surface label = exploded ? TankLabel.Surface.DAMAGED_SIDE : TankLabel.Surface.TANK_SIDE;
		double labelOffset = exploded ? -1.45 : 0;
		label.render(type, 0, labelOffset, 1.367, 1.716, -9);
		label.render(type, 180, labelOffset, 1.367, 1.716, -9);

		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glPushMatrix();
		try {
			GL11.glTranslated(-0.25, 0.5, -1.501);
			GL11.glRotated(90, 0, 1, 0);
			GL11.glScalef(1, 0.375F, 0.375F);
			DiamondPronter.pront(type.poison, type.flammability, type.reactivity, type.symbol);
		} finally {
			GL11.glPopMatrix();
		}
		GL11.glPushMatrix();
		try {
			GL11.glTranslated(0.25, 0.5, 1.501);
			GL11.glRotated(-90, 0, 1, 0);
			GL11.glScalef(1, 0.375F, 0.375F);
			DiamondPronter.pront(type.poison, type.flammability, type.reactivity, type.symbol);
		} finally {
			GL11.glPopMatrix();
		}
	}

	@Override
	public Item getItemForRenderer() {
		return Item.getItemFromBlock(ModBlocks.machine_fluidtank);
	}

	@Override
	public IItemRenderer getRenderer() {
		return new FluidTankItemRenderer(0) {
			@Override
			public void renderInventory() {
				GL11.glTranslated(0, -2, 0);
				GL11.glScaled(3.5, 3.5, 3.5);
			}

			@Override
			void renderTank(ItemStack item, FluidTank tank, boolean exploded) {
				GL11.glRotated(90, 0, 1, 0);
				GL11.glScaled(0.75, 0.75, 0.75);
				RenderFluidTank.renderTank(TankLabel.contents(tank), exploded);
			}
		};
	}
}
