package com.hbm.world.underworld;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

public class EntityCharon extends EntityLiving {
    private static final int ROWING = 20;
    UnderworldFerry ferry;

    public EntityCharon(World world) {
        super(world);
        setSize(0.6F, 1.9F);
    }

    @Override protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(ROWING, (byte) 0);
    }

    void setRowing(boolean rowing) { dataWatcher.updateObject(ROWING, (byte) (rowing ? 1 : 0)); }
    public boolean isRowing() { return dataWatcher.getWatchableObjectByte(ROWING) != 0; }

    @Override
    protected boolean interact(EntityPlayer player) {
        if(player.worldObj.isRemote) return true;
        if(player instanceof EntityPlayerMP && ferry != null) {
            EntityPlayerMP passenger = (EntityPlayerMP) player;
            UnderworldRegion destination = ferry.route == UnderworldFerry.Route.STYX ? UnderworldRegion.DIS : UnderworldRegion.LIMBO;
            if(!UnderworldProgress.greedBarsPassage(passenger, destination) && !ferry.board(passenger))
                passenger.addChatMessage(new ChatComponentTranslation("underworld.ferry.busy"));
        }
        return true;
    }

    @Override public boolean canBePushed() { return false; }
    @Override public boolean isPushedByWater() { return false; }
    @Override public void moveEntity(double x, double y, double z) { }
    @Override public boolean attackEntityFrom(DamageSource source, float amount) { return false; }
    @Override protected boolean canDespawn() { return false; }
    @Override public boolean writeToNBTOptional(NBTTagCompound data) { return false; }

    @SideOnly(Side.CLIENT)
    @Override public int getBrightnessForRender(float partial) {
        return Math.max(208, super.getBrightnessForRender(partial));
    }
}
