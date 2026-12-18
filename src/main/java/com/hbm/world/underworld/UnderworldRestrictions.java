package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.extprop.HbmPlayerProps;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings.GameType;
import net.minecraftforge.common.util.FakePlayer;

/** Server policy shared by the Forge handlers, native hooks, and RTM teleporters. */
public final class UnderworldRestrictions {
    private static final String RESTORE_CREATIVE = "rntUnderworldRestoreCreative";

    private UnderworldRestrictions() { }

    public static boolean confined(Object entity) {
        if(!(entity instanceof EntityPlayerMP) || entity instanceof FakePlayer) return false;
        EntityPlayerMP player = (EntityPlayerMP) entity;
        return player.worldObj != null && UnderworldEvents.inside(player.worldObj)
                && UnderworldConfig.restrictsUnderworldAccess(player.getUniqueID());
    }

    public static boolean blocksPermission(Object player, int level) {
        return level > 0 && confined(player);
    }

    public static boolean blocksGameMode(Object player, Object mode) {
        return mode == GameType.CREATIVE && confined(player);
    }

    public static boolean blocksActiveGameMode(Object entity, Object mode) {
        if(!blocksGameMode(entity, mode)) return false;
        EntityPlayerMP player = (EntityPlayerMP) entity;
        // Login initializes the saved mode before confinement captures it.
        return player.playerNetServerHandler != null && player.theItemInWorldManager.getGameType() != GameType.NOT_SET;
    }

    public static boolean blocksTransfer(Object entity) {
        return confined(entity) && !HbmPlayerProps.getData((EntityPlayerMP) entity).underworldProgress.exiting;
    }

    public static int respawnDimension(Object entity, int requested) {
        return confined(entity) ? ((EntityPlayerMP) entity).dimension : requested;
    }

    static void apply(EntityPlayerMP player) {
        if(!confined(player)) {
            NBTTagCompound persisted = player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
            if(persisted.getBoolean(RESTORE_CREATIVE)) {
                persisted.removeTag(RESTORE_CREATIVE);
                player.setGameType(GameType.CREATIVE);
            }
            return;
        }

        GameType mode = player.theItemInWorldManager.getGameType();
        if(mode == GameType.CREATIVE) {
            NBTTagCompound data = player.getEntityData();
            NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
            persisted.setBoolean(RESTORE_CREATIVE, true);
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
            player.setGameType(GameType.SURVIVAL);
        } else if(player.capabilities.isCreativeMode || player.capabilities.allowFlying || player.capabilities.isFlying
                || player.capabilities.disableDamage) {
            mode.configurePlayerCapabilities(player.capabilities);
            player.sendPlayerAbilities();
        }
        player.noClip = false;
    }
}
