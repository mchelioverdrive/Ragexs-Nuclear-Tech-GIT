package com.hbm.items.special;

import java.util.List;

import com.hbm.handler.disease.FarmDisease;
import com.hbm.handler.disease.FarmDisease.Care;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

public final class ItemFarmTreatment extends Item {
	private final Care care;

	public ItemFarmTreatment(Care care) {
		this.care = care;
	}

	@Override public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
		if(care == Care.TONIC) apply(stack, player, player);
		return stack;
	}

	@Override public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer user, EntityLivingBase target) {
		// Client acknowledgement suppresses the fallback self-use packet when pointing at a farm host.
		return FarmDisease.isFarmHost(target);
	}

	public void apply(ItemStack stack, EntityLivingBase target, EntityPlayer user) {
		if(target.worldObj.isRemote || stack.stackSize <= 0 || !FarmDisease.treat(target, user, care)) return;
		target.worldObj.playSoundAtEntity(target, "random.pop", 0.7F, 1.2F);
		if(!user.capabilities.isCreativeMode && --stack.stackSize == 0 && target != user) user.destroyCurrentEquippedItem();
		user.inventory.markDirty();
	}

	@Override public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
		lines.add(StatCollector.translateToLocal(getUnlocalizedName() + ".desc"));
	}
}
