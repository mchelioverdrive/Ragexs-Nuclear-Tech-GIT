package com.hbm.world.underworld;

import com.hbm.extprop.HbmPlayerProps;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import static com.hbm.world.underworld.UnderworldTerrain.*;

/** One native passenger slot. The ferryman occupies the bow without using that slot. */
public final class UnderworldFerry extends Entity {
    private enum Voyage { DOCKED, OUTBOUND, UNLOADING, RETURNING }
    public static final double DECK_Y = 62.05;
    private static final double SPEED = 0.18;
    private Voyage voyage = Voyage.DOCKED;
    EntityCharon charon;
    private int stopTicks, interpolationTicks;
    private long lastRouteTick;
    private double targetX, targetY, targetZ;
    private float targetYaw;

    public UnderworldFerry(World world) {
        super(world);
        setSize(1.9F, 0.55F);
    }

    boolean launch(WorldProviderUnderworld provider) {
        lastRouteTick = worldObj.getTotalWorldTime();
        setPositionAndRotation(WEST_BERTH, DECK_Y, ROUTE_Z + 0.5, -90, 0);
        charon = new EntityCharon(worldObj);
        charon.ferry = this;
        placeCharon(false);
        provider.ferry = this;
        if(worldObj.spawnEntityInWorld(this) && worldObj.spawnEntityInWorld(charon)) return true;
        retire();
        return false;
    }

    boolean board(EntityPlayerMP player) {
        if(isDead || voyage != Voyage.DOCKED || riddenByEntity != null || player.ridingEntity != null
                || !player.isEntityAlive() || player.posX >= WEST_BERTH || player.getDistanceSqToEntity(charon) > 25) return false;
        player.mountEntity(this);
        if(player.ridingEntity != this) return false;
        HbmPlayerProps.getData(player).underworldFerryPassage = true;
        voyage = Voyage.OUTBOUND;
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if(worldObj.isRemote) {
            if(interpolationTicks > 0) {
                double step = 1.0 / interpolationTicks--;
                setPosition(posX + (targetX - posX) * step, posY + (targetY - posY) * step, posZ + (targetZ - posZ) * step);
                setRotation(rotationYaw + MathHelper.wrapAngleTo180_float(targetYaw - rotationYaw) * (float) step, 0);
            }
            return;
        }
        if(charon == null || charon.isDead) {
            retire();
            return;
        }
        lastRouteTick = worldObj.getTotalWorldTime();
        if(voyage == Voyage.OUTBOUND && riddenByEntity == null) voyage = Voyage.RETURNING;
        if(voyage == Voyage.UNLOADING && --stopTicks == 0) voyage = Voyage.RETURNING;
        if(voyage == Voyage.OUTBOUND || voyage == Voyage.RETURNING) {
            boolean outbound = voyage == Voyage.OUTBOUND;
            double next = outbound ? Math.min(EAST_BERTH, posX + SPEED) : Math.max(WEST_BERTH, posX - SPEED);
            if(!worldObj.blockExists(MathHelper.floor_double(next), SHORE_Y, ROUTE_Z)) {
                retire();
                return;
            }
            setPositionAndRotation(next, DECK_Y, ROUTE_Z + 0.5, outbound ? -90 : 90, 0);
            if(outbound && next == EAST_BERTH) {
                unload(true);
                voyage = Voyage.UNLOADING;
                stopTicks = 40;
            } else if(!outbound && next == WEST_BERTH) {
                voyage = Voyage.DOCKED;
                setRotation(-90, 0);
            }
        }
        placeCharon(voyage == Voyage.OUTBOUND || voyage == Voyage.RETURNING);
    }

    boolean needsDockReset() {
        // Vanilla stops ticking entities near the edge of its loaded area, even inside a loaded chunk.
        return isDead || riddenByEntity == null && worldObj.getTotalWorldTime() - lastRouteTick > 40;
    }

    private void placeCharon(boolean rowing) {
        double bow = rotationYaw == -90 ? 0.70 : -0.70;
        charon.setPositionAndRotation(posX + bow, posY + 0.35, posZ, rotationYaw, 0);
        charon.rotationYawHead = charon.renderYawOffset = rotationYaw;
        charon.setRowing(rowing);
    }

    void retire() {
        unload(posX >= (WEST_BERTH + EAST_BERTH) / 2);
        setDead();
        if(charon != null) charon.setDead();
        if(worldObj.provider instanceof WorldProviderUnderworld) {
            WorldProviderUnderworld provider = (WorldProviderUnderworld) worldObj.provider;
            if(provider.ferry == this) provider.ferry = null;
        }
    }

    private void unload(boolean east) {
        if(riddenByEntity instanceof EntityPlayerMP && riddenByEntity.isEntityAlive())
            UnderworldEvents.recoverPassenger((EntityPlayerMP) riddenByEntity, east);
    }

    @Override
    public void updateRiderPosition() {
        if(riddenByEntity != null) {
            double stern = rotationYaw == -90 ? -0.82 : 0.82;
            riddenByEntity.setPosition(posX + stern, posY + getMountedYOffset() + riddenByEntity.getYOffset(), posZ);
            riddenByEntity.fallDistance = 0;
        }
    }

    @SideOnly(Side.CLIENT)
    @Override public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        targetX = x;
        targetY = y;
        targetZ = z;
        targetYaw = yaw;
        interpolationTicks = increments;
    }

    @SideOnly(Side.CLIENT)
    @Override public int getBrightnessForRender(float partial) {
        return Math.max(160, super.getBrightnessForRender(partial));
    }

    @Override public double getMountedYOffset() { return 0.68; }
    @Override protected boolean canTriggerWalking() { return false; }
    @Override public boolean writeMountToNBT(NBTTagCompound data) { return false; }
    @Override public boolean writeToNBTOptional(NBTTagCompound data) { return false; }
    @Override protected void entityInit() { }
    @Override protected void readEntityFromNBT(NBTTagCompound data) { }
    @Override protected void writeEntityToNBT(NBTTagCompound data) { }
}
