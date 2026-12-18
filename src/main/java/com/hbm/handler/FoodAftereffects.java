package com.hbm.handler;

import com.hbm.config.FoodAftereffectConfig.Effect;
import com.hbm.config.FoodAftereffectConfig.Food;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;

public final class FoodAftereffects {

	private static final String TAG = "rtmFoodAftereffects";
	private static final long DELAY_MILLIS = 30 * 60 * 1000L;
	private static final Effect[] EFFECTS = Effect.values();

	@SubscribeEvent
	public void onConsume(PlayerUseItemEvent.Finish event) {
		EntityPlayer player = event.entityPlayer;
		if(player.worldObj.isRemote || !player.isEntityAlive() || player instanceof FakePlayer || event.item == null) return;

		Food food = Food.forStack(event.item);
		if(food == null) return;

		NBTTagCompound data = player.getEntityData();
		NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
		NBTTagCompound pending = persisted.getCompoundTag(TAG);
		long due = System.currentTimeMillis() + DELAY_MILLIS;

		for(Effect effect : EFFECTS) {
			int duration = food.durationTicks(effect);
			if(duration == 0 || pending.hasKey(effect.key, 10)) continue;

			NBTTagCompound entry = new NBTTagCompound();
			entry.setLong("due", due);
			entry.setInteger("ticks", duration);
			pending.setTag(effect.key, entry);
		}

		if(!pending.hasNoTags()) {
			persisted.setTag(TAG, pending);
			data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
		}
	}

	@SubscribeEvent
	public void onPlayerTick(TickEvent.PlayerTickEvent event) {
		EntityPlayer player = event.player;
		if(event.phase == TickEvent.Phase.END && !player.worldObj.isRemote && player.isEntityAlive()
				&& !player.isPlayerSleeping()) {
			applyDue(player, false);
		}
	}

	@SubscribeEvent
	public void onWake(PlayerWakeUpEvent event) {
		EntityPlayer player = event.entityPlayer;
		// Forge posts this before waking, including for interrupted sleep and saved sleepers on login.
		if(event.setSpawn && !player.worldObj.isRemote && player.isEntityAlive() && player.isPlayerSleeping()) {
			applyDue(player, true);
		}
	}

	private static void applyDue(EntityPlayer player, boolean slept) {
		NBTTagCompound data = player.getEntityData();
		if(!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) return;
		NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
		if(!persisted.hasKey(TAG, 10)) return;

		NBTTagCompound pending = persisted.getCompoundTag(TAG);
		long now = System.currentTimeMillis();
		for(Effect effect : EFFECTS) {
			if(!pending.hasKey(effect.key, 10)) continue;
			NBTTagCompound entry = pending.getCompoundTag(effect.key);
			if(!slept && entry.getLong("due") > now) continue;

			pending.removeTag(effect.key);
			int duration = entry.getInteger("ticks");
			PotionEffect active = player.getActivePotionEffect(effect.potion);
			if(duration > 0 && (active == null || active.getAmplifier() == 0 && active.getDuration() < duration)) {
				player.addPotionEffect(new PotionEffect(effect.potion.id, duration, 0));
			}
		}
		if(pending.hasNoTags()) persisted.removeTag(TAG);
	}
}
