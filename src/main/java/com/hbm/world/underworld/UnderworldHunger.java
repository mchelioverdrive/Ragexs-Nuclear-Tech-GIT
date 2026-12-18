package com.hbm.world.underworld;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.FoodStats;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import java.lang.reflect.Field;

/** Full food in Hell without vanilla hunger-driven regeneration. */
public final class UnderworldHunger {
    private static final String SAVED_FOOD = "rntUnderworldFood";
    private static final Field LEVEL = ReflectionHelper.findField(FoodStats.class, "foodLevel", "field_75127_a");
    private static final Field SATURATION = ReflectionHelper.findField(FoodStats.class, "foodSaturationLevel", "field_75125_b");
    private static final Field EXHAUSTION = ReflectionHelper.findField(FoodStats.class, "foodExhaustionLevel", "field_75126_c");
    private static final Field TIMER = ReflectionHelper.findField(FoodStats.class, "foodTimer", "field_75123_d");
    private static final Field PREVIOUS = ReflectionHelper.findField(FoodStats.class, "prevFoodLevel", "field_75124_e");

    public static boolean skipVanillaUpdate(Object entity) {
        if(!(entity instanceof EntityPlayerMP)) return false;
        EntityPlayerMP player = (EntityPlayerMP) entity;
        update(player);
        return UnderworldEvents.inside(player.worldObj);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void tick(TickEvent.PlayerTickEvent event) {
        if(event.player instanceof EntityPlayerMP && event.player.isEntityAlive()) {
            // Also normalize after independent hunger handlers have run this tick.
            update((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void starvation(LivingAttackEvent event) {
        if(event.source == DamageSource.starve && event.entityLiving instanceof EntityPlayerMP
                && UnderworldEvents.inside(event.entityLiving.worldObj)) event.setCanceled(true);
    }

    private static void update(EntityPlayerMP player) {
        FoodStats food = player.getFoodStats();
        NBTTagCompound data = player.getEntityData();
        boolean inside = UnderworldEvents.inside(player.worldObj);
        if(!inside && !data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) return;
        NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if(!inside) {
            if(persisted.hasKey(SAVED_FOOD)) {
                food.readNBT(persisted.getCompoundTag(SAVED_FOOD));
                persisted.removeTag(SAVED_FOOD);
            }
            return;
        }
        if(!persisted.hasKey(SAVED_FOOD)) {
            NBTTagCompound snapshot = new NBTTagCompound();
            food.writeNBT(snapshot);
            persisted.setTag(SAVED_FOOD, snapshot);
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        }
        try {
            LEVEL.setInt(food, 20);
            SATURATION.setFloat(food, 20F);
            EXHAUSTION.setFloat(food, 0F);
            TIMER.setInt(food, 0);
            PREVIOUS.setInt(food, 20);
        } catch(IllegalAccessException impossible) {
            throw new IllegalStateException("Cannot update Underworld hunger", impossible);
        }
    }
}
