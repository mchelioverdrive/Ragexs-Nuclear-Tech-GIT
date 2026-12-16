package com.hbm.world.underworld;

import com.hbm.extprop.HbmPlayerProps;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import static com.hbm.world.underworld.UnderworldTerrain.*;

/** One native passenger slot. The ferryman occupies the bow without using that slot. */
public final class UnderworldFerry extends Entity {
    private enum Voyage { DOCKED, OUTBOUND, UNLOADING, RETURNING }
    enum Route {
        ACHERON(WEST_BERTH, EAST_BERTH, 62.05, 0.18),
        STYX(2688.5, 2943.5, 47.05, 0.35);

        final double west, east, deck, speed;
        Route(double west, double east, double deck, double speed) {
            this.west = west;
            this.east = east;
            this.deck = deck;
            this.speed = speed;
        }

        ChunkCoordinates shore(boolean far) {
            if(this == STYX) return UnderworldRegion.locate(far ? "styx_east" : "styx_west");
            return new ChunkCoordinates(far ? LANDING_X : -3, SHORE_Y, ROUTE_Z);
        }

        boolean far(double x) { return x >= (west + east) / 2; }
    }

    private Voyage voyage = Voyage.DOCKED;
    Route route = Route.ACHERON;
    EntityCharon charon;
    private int stopTicks, interpolationTicks;
    private long lastRouteTick;
    private double targetX, targetY, targetZ;
    private float targetYaw;

    public UnderworldFerry(World world) {
        super(world);
        setSize(1.9F, 0.55F);
    }

    boolean launch(WorldProviderUnderworld provider, Route route) {
        this.route = route;
        lastRouteTick = worldObj.getTotalWorldTime();
        setPositionAndRotation(route.west, route.deck, ROUTE_Z + 0.5, -90, 0);
        charon = route == Route.STYX ? new EntityPhlegyas(worldObj) : new EntityCharon(worldObj);
        charon.ferry = this;
        placeCharon(false);
        provider.ferries[route.ordinal()] = this;
        if(worldObj.spawnEntityInWorld(this) && worldObj.spawnEntityInWorld(charon)) return true;
        retire();
        return false;
    }

    boolean board(EntityPlayerMP player) {
        if(isDead || voyage != Voyage.DOCKED || riddenByEntity != null || player.ridingEntity != null
                || !player.isEntityAlive() || player.posX >= route.west || player.getDistanceSqToEntity(charon) > 25) return false;
        player.mountEntity(this);
        if(player.ridingEntity != this) return false;
        HbmPlayerProps.getData(player).underworldFerryPassage = true;
        UnderworldProgress.state(player).ferry = route.ordinal() + 1;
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
            double next = outbound ? Math.min(route.east, posX + route.speed) : Math.max(route.west, posX - route.speed);
            if(!worldObj.blockExists(MathHelper.floor_double(next), MathHelper.floor_double(route.deck), ROUTE_Z)) {
                retire();
                return;
            }
            setPositionAndRotation(next, route.deck, ROUTE_Z + 0.5, outbound ? -90 : 90, 0);
            if(outbound && next == route.east) {
                unload(true);
                voyage = Voyage.UNLOADING;
                stopTicks = 40;
            } else if(!outbound && next == route.west) {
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
        unload(route.far(posX));
        setDead();
        if(charon != null) charon.setDead();
        if(worldObj.provider instanceof WorldProviderUnderworld) {
            WorldProviderUnderworld provider = (WorldProviderUnderworld) worldObj.provider;
            if(provider.ferries[route.ordinal()] == this) provider.ferries[route.ordinal()] = null;
        }
    }

    private void unload(boolean east) {
        if(riddenByEntity instanceof EntityPlayerMP && riddenByEntity.isEntityAlive())
            UnderworldEvents.recoverPassenger((EntityPlayerMP) riddenByEntity, route, east);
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
