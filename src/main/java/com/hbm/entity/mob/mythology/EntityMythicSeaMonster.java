package com.hbm.entity.mob.mythology;

import com.hbm.config.MythologyConfig.Creature;
import com.hbm.entity.item.EntityBoatRubber;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

abstract class EntityMythicSeaMonster extends EntityWaterMob implements IBossDisplayData {
    private final MythicAction action = new MythicAction(this);
    private int moveDelay;
    private boolean naturalEncounter;
    private double swimX, swimY, swimZ;
    protected int specialCooldown;

    EntityMythicSeaMonster(World world) {
        super(world);
    }

    protected abstract Creature settings();
    protected abstract String voice();
    protected abstract void tickEncounter();

    @Override
    protected void entityInit() {
        super.entityInit();
        MythicAction.init(this);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(settings().health);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.9);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (specialCooldown > 0) specialCooldown--;
        if (moveDelay > 0) moveDelay--;
        if (worldObj.difficultySetting == EnumDifficulty.PEACEFUL && canDespawn()) {
            setDead();
            return;
        }
        if (worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
            if (getMythicAction().current() != 0) getMythicAction().start(0);
            stopSwimming();
            return;
        }
        tickEncounter();
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) return;
        if (!isInWater() && !canSwimAt(0, -0.65, 0, true)) motionY -= 0.055;
        if (MythicCombat.loaded(worldObj, boundingBox.addCoord(motionX, motionY, motionZ).expand(1, 0, 1))) {
            moveEntity(motionX, motionY, motionZ);
        }
        motionX *= 0.86;
        motionY *= 0.82;
        motionZ *= 0.86;
        fallDistance = 0;
    }

    @Override
    public boolean getCanSpawnHere() {
        return settings().canSpawnNaturally() && worldObj.provider.dimensionId == 0
            && worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && worldObj.checkNoEntityCollision(boundingBox) && canSwimAt(0, 0, 0, false);
    }

    static boolean boat(Entity entity) {
        return entity instanceof EntityBoat || entity instanceof EntityBoatRubber;
    }

    protected boolean canSwimAt(double dx, double dy, double dz, boolean broach) {
        AxisAlignedBB box = boundingBox.getOffsetBoundingBox(dx, dy, dz);
        if (box.minY < 1 || box.maxY >= worldObj.getHeight() || !MythicCombat.loaded(worldObj, box.expand(1, 0, 1))) return false;
        int y = MathHelper.floor_double(box.minY + 0.35);
        int x = MathHelper.floor_double(posX + dx);
        int z = MathHelper.floor_double(posZ + dz);
        if (!water(x, y, z) || !water(x, y - 1, z)) return false;
        if (!broach && !water(x, MathHelper.floor_double(box.maxY - 0.3), z)) return false;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                if (!water(MathHelper.floor_double(posX + dx + width * 0.4 * sx), y,
                        MathHelper.floor_double(posZ + dz + width * 0.4 * sz))) return false;
            }
        }
        return worldObj.getCollidingBoundingBoxes(this, box).isEmpty();
    }

    protected final boolean water(int x, int y, int z) {
        return worldObj.getBlock(x, y, z).getMaterial() == Material.water;
    }

    protected final int surfaceY() {
        int x = MathHelper.floor_double(posX);
        int z = MathHelper.floor_double(posZ);
        int bottom = MathHelper.floor_double(posY + 0.33);
        if (!worldObj.getChunkProvider().chunkExists(x >> 4, z >> 4)) return bottom;
        int y = bottom;
        for (; y < Math.min(worldObj.getHeight(), bottom + 44) && water(x, y, z); y++) { }
        return y;
    }

    protected final void swimTowards(double x, double y, double z, double speed, boolean broach) {
        if (moveDelay == 0) {
            moveDelay = 5;
            chooseDirection(x - posX, y - posY, z - posZ, broach);
        }
        motionX = motionX * 0.55 + swimX * speed * 0.45;
        motionY = motionY * 0.55 + swimY * speed * 0.45;
        motionZ = motionZ * 0.55 + swimZ * speed * 0.45;
        if (Math.abs(swimX) + Math.abs(swimZ) > 0.05) {
            float yaw = (float) Math.toDegrees(Math.atan2(swimZ, swimX)) - 90;
            rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(yaw - rotationYaw), -swimTurnRate(), swimTurnRate());
        }
        float pitch = (float) -Math.toDegrees(Math.asin(MathHelper.clamp_double(swimY, -1, 1)));
        rotationPitch += MathHelper.clamp_float(pitch - rotationPitch, -5, 5);
        rotationYawHead = renderYawOffset = rotationYaw;
    }

    protected float swimTurnRate() { return 12; }

    final void markNaturalEncounter() {
        naturalEncounter = true;
        func_110163_bv();
    }

    @Override
    public void setDead() {
        if (!worldObj.isRemote && naturalEncounter && !isDead) MythicOceanTerritories.get(worldObj).release(this);
        super.setDead();
    }

    private void chooseDirection(double dx, double dy, double dz, boolean broach) {
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        swimX = swimY = swimZ = 0;
        if (distance < 0.35) return;
        double stride = Math.min(1.8, distance);
        if (tryDirection(dx / distance, dy / distance, dz / distance, stride, broach)) return;
        double heading = Math.atan2(dz, dx);
        double pitch = MathHelper.clamp_double(dy / distance, -0.65, 0.65);
        int side = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(heading) - rotationYaw - 90) < 0 ? 1 : -1;
        for (int i = 0; i < 8; i++) {
            double angle = heading + side * ((i & 1) == 0 ? 1 : -1) * (1 + i / 2) * Math.PI / 5;
            double slope = i < 4 ? Math.min(-0.2, pitch) : i < 6 ? 0 : 0.38;
            double horizontal = Math.sqrt(1 - slope * slope);
            if (tryDirection(Math.cos(angle) * horizontal, slope, Math.sin(angle) * horizontal, stride, false)) return;
        }
        if (tryDirection(0, -1, 0, stride, false)) return;
        tryDirection(0, 1, 0, stride, broach);
    }

    private boolean tryDirection(double x, double y, double z, double stride, boolean broach) {
        if (!canSwimAt(x * stride, y * stride, z * stride, broach)) return false;
        swimX = x;
        swimY = y;
        swimZ = z;
        return true;
    }

    protected final void stopSwimming() {
        moveDelay = 0;
        motionX *= 0.65;
        motionY *= 0.65;
        motionZ *= 0.65;
        rotationPitch *= 0.82;
    }

    protected final void begin(int state) {
        action.start(state);
        moveDelay = 0;
    }

    public final MythicAction getMythicAction() {
        return action;
    }

    @Override protected String getLivingSound() { return voice() + ".idle"; }
    @Override protected String getHurtSound() { return voice() + ".hurt"; }
    @Override protected String getDeathSound() { return voice() + ".death"; }
    @Override protected float getSoundVolume() { return 1.45F; }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("MythicCooldown", specialCooldown);
        nbt.setBoolean("NaturalOceanEncounter", naturalEncounter);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        specialCooldown = Math.max(40, nbt.getInteger("MythicCooldown"));
        naturalEncounter = nbt.getBoolean("NaturalOceanEncounter");
    }
}
