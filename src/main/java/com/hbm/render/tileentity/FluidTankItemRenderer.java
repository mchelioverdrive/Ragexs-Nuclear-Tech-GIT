package com.hbm.render.tileentity;

import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.render.RenderStateGuard;
import com.hbm.render.item.ItemRenderBase;
import com.hbm.tileentity.IPersistentNBT;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Uses the same tank NBT reader as placement and tooltips. */
abstract class FluidTankItemRenderer extends ItemRenderBase {
	private final int capacity;

	FluidTankItemRenderer(int capacity) {
		this.capacity = capacity;
	}

	@Override
	public final void renderItem(ItemRenderType type, ItemStack item, Object... data) {
		RenderStateGuard.push("Fluid tank item");
		try {
			super.renderItem(type, item, data);
		} finally {
			RenderStateGuard.pop("Fluid tank item");
		}
	}

	@Override
	public final void renderCommonWithStack(ItemStack item) {
		NBTTagCompound root = item.getTagCompound();
		if(root == null || !root.hasKey(IPersistentNBT.NBT_PERSISTENT_KEY, 10)) {
			renderTank(item, null, false);
			return;
		}

		NBTTagCompound data = root.getCompoundTag(IPersistentNBT.NBT_PERSISTENT_KEY);
		FluidTank tank = new FluidTank(Fluids.NONE, capacity);
		tank.readFromNBT(data, "tank");
		renderTank(item, tank, data.getBoolean("hasExploded"));
	}

	abstract void renderTank(ItemStack item, FluidTank tank, boolean exploded);
}
