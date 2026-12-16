package com.hbm.world.underworld;

import com.hbm.potion.HbmPotion;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;

/** Native potion duration and packets own the lifetime and observer state of both curses. */
public final class UnderworldTransformation {
    private static final String PETRIFICATION = "InfernoPetrification";

    private UnderworldTransformation() { }

    public static boolean isTransformed(EntityLivingBase entity) {
        return HbmPotion.underworldSerpent != null && entity.isPotionActive(HbmPotion.underworldSerpent);
    }

    public static boolean isPetrified(EntityLivingBase entity) {
        return HbmPotion.underworldPetrification != null && entity.isPotionActive(HbmPotion.underworldPetrification);
    }

    static void apply(EntityLivingBase entity) {
        if (HbmPotion.underworldSerpent == null || entity.worldObj.isRemote || isTransformed(entity)) return;
        entity.addPotionEffect(new PotionEffect(HbmPotion.underworldSerpent.id, 170, 0));
        if (entity instanceof EntityPlayer)
            ((EntityPlayer) entity).addChatMessage(new ChatComponentTranslation("underworld.transformed"));
    }

    static void petrify(EntityPlayerMP player, int duration) {
        if (HbmPotion.underworldPetrification == null || isPetrified(player)) return;
        NBTTagCompound anchor = new NBTTagCompound();
        anchor.setDouble("X", player.posX);
        anchor.setDouble("Z", player.posZ);
        player.getEntityData().setTag(PETRIFICATION, anchor);
        player.addPotionEffect(new PotionEffect(HbmPotion.underworldPetrification.id, duration, 0));
        player.addChatMessage(new ChatComponentTranslation("underworld.petrified"));
    }

    public static void holdStill(EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayerMP) || entity.worldObj.isRemote || entity.ridingEntity != null) return;
        EntityPlayerMP player = (EntityPlayerMP) entity;
        if (player.capabilities.disableDamage || !UnderworldEvents.inside(player.worldObj)) return;
        if (!player.getEntityData().hasKey(PETRIFICATION, 10)) return;
        NBTTagCompound anchor = player.getEntityData().getCompoundTag(PETRIFICATION);
        double x = anchor.getDouble("X"), z = anchor.getDouble("Z");
        double dx = player.posX - x, dz = player.posZ - z;
        double distance = dx * dx + dz * dz;
        // Do not pull the player back after a separate command or progression transfer.
        if (distance > 20 * 20) return;
        player.motionX = player.motionZ = 0D;
        if (player.onGround) player.motionY = Math.min(0D, player.motionY);
        if (distance > .06 * .06 && player.playerNetServerHandler != null)
            player.playerNetServerHandler.setPlayerLocation(x, player.posY, z, player.rotationYaw, player.rotationPitch);
    }
}
