package com.hbm.entity.mob.clover;

import java.util.UUID;

import com.hbm.config.CloverConfig;
import com.hbm.handler.disease.BiteDamageSource;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Independently living HSP. The optional Clover UUID accounts for its shedding event, not obedience. */
public final class EntityHumanScaleParasite extends EntityMob {
    private UUID clover;
    private int attackCooldown;
    private int leapCooldown;

    public EntityHumanScaleParasite(World world) {
        super(world);
        setSize(0.78F, 1.08F); // Can pursue through a one-block-wide doorway.
        getNavigator().setAvoidsWater(true);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new Hunt());
        tasks.addTask(4, new EntityAIWander(this, 0.70D) {
            @Override public boolean shouldExecute() { return navigationChunksLoaded() && super.shouldExecute(); }
        });
        tasks.addTask(5, new EntityAILookIdle(this));
        targetTasks.addTask(0, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityVillager.class, 10, true));
        targetTasks.addTask(3, new EntityAINearestAttackableTarget(this, EntityAnimal.class, 10, true));
    }

    @Override protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(28D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.34D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20D);
    }

    @Override protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0); // Climbing, as in native ladder physics.
        dataWatcher.addObject(21, (byte) 0); // Remaining attack animation ticks.
    }

    @Override protected boolean isAIEnabled() { return true; }
    @Override protected boolean isValidLightLevel() { return true; }
    @Override public EnumCreatureAttribute getCreatureAttribute() { return EnumCreatureAttribute.ARTHROPOD; }
    @Override protected boolean canDespawn() { return clover == null; }
    @Override public boolean isOnLadder() { return isClimbing() || super.isOnLadder(); }
    @Override protected void fall(float distance) { super.fall(Math.max(0F, distance - 4F)); }

    public UUID getClover() { return clover; }
    public void setClover(UUID owner) { clover = owner; }
    public boolean isClimbing() { return dataWatcher.getWatchableObjectByte(20) != 0; }
    public int getBiteTicks() { return dataWatcher.getWatchableObjectByte(21); }

    @Override public void onUpdate() {
        super.onUpdate();
        if(worldObj.isRemote || !isEntityAlive()) return;
        if(attackCooldown > 0) attackCooldown--;
        if(leapCooldown > 0) leapCooldown--;
        if(getBiteTicks() > 0) dataWatcher.updateObject(21, (byte) (getBiteTicks() - 1));
        EntityLivingBase target = getAttackTarget();
        boolean climb = isCollidedHorizontally && target != null && target.isEntityAlive() && !isInWater();
        dataWatcher.updateObject(20, (byte) (climb ? 1 : 0));
        if(climb && ticksExisted % 10 == 0) playSound("hbm:hsp.climb", getSoundVolume() * 0.6F, getSoundPitch());
    }

    @Override public boolean attackEntityAsMob(Entity victim) {
        if(worldObj.isRemote || attackCooldown > 0 || !(victim instanceof EntityLivingBase)
                || victim instanceof EntityHumanScaleParasite || !BiteDamageSource.hasContact(this, (EntityLivingBase) victim)) return false;
        attackCooldown = 20;
        dataWatcher.updateObject(21, (byte) 12);
        playSound("hbm:hsp.bite", getSoundVolume(), getSoundPitch());
        // DiseaseEvents confirms the actual post-armor wound before establishing illness.
        return victim.attackEntityFrom(new BiteDamageSource(this),
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    private boolean navigationChunksLoaded() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        // Native entity path requests read a radius of follow range + 16 around the pursuer.
        for(int cx = (x - 36) >> 4; cx <= (x + 36) >> 4; cx++)
            for(int cz = (z - 36) >> 4; cz <= (z + 36) >> 4; cz++)
                if(!worldObj.getChunkProvider().chunkExists(cx, cz)) return false;
        return true;
    }

    private final class Hunt extends EntityAIBase {
        private int pathDelay;

        Hunt() { setMutexBits(3); }

        @Override public boolean shouldExecute() {
            EntityLivingBase target = getAttackTarget();
            return target != null && target.isEntityAlive() && !(target instanceof EntityHumanScaleParasite)
                    && getDistanceSqToEntity(target) <= 24D * 24D;
        }

        @Override public boolean continueExecuting() { return shouldExecute(); }
        @Override public void startExecuting() { pathDelay = 0; }
        @Override public void resetTask() { getNavigator().clearPathEntity(); }

        @Override public void updateTask() {
            EntityLivingBase target = getAttackTarget();
            if(target == null) return;
            getLookHelper().setLookPositionWithEntity(target, 30F, 30F);
            if(BiteDamageSource.hasContact(EntityHumanScaleParasite.this, target)) {
                getNavigator().clearPathEntity();
                attackEntityAsMob(target);
                return;
            }

            if(--pathDelay <= 0) {
                pathDelay = 12 + rand.nextInt(12);
                if(navigationChunksLoaded()) getNavigator().tryMoveToEntityLiving(target, 1.15D);
            }

            double dx = target.posX - posX, dz = target.posZ - posZ;
            double horizontal = dx * dx + dz * dz;
            boolean visible = getEntitySenses().canSee(target);
            // Vanilla ladder motion handles wall climbing if a route cannot be found. The short-range
            // move helper lets the creature approach a wall even when the target is above the pathfinder.
            if(getNavigator().noPath() && horizontal < 64D && (visible || target.posY > posY + 0.5D))
                getMoveHelper().setMoveTo(target.posX, target.posY, target.posZ, 1.15D);

            if(leapCooldown == 0 && onGround && visible && horizontal > 4D && horizontal < 20D
                    && Math.abs(target.posY - posY) < 2D && rand.nextInt(5) == 0) {
                double distance = Math.sqrt(horizontal);
                motionX = dx / distance * 0.53D;
                motionZ = dz / distance * 0.53D;
                motionY = 0.42D;
                velocityChanged = true;
                leapCooldown = 55;
            }
        }
    }

    @Override protected float getSoundVolume() { return CloverConfig.soundVolume; }
    @Override protected String getLivingSound() { return getAttackTarget() == null ? "hbm:hsp.chitter" : "hbm:hsp.hiss"; }
    @Override protected String getHurtSound() { return "hbm:hsp.hurt"; }
    @Override protected String getDeathSound() { return "hbm:hsp.death"; }
    @Override protected void func_145780_a(int x, int y, int z, Block block) {
        if(!isClimbing()) playSound("hbm:hsp.crawl", 0.45F * getSoundVolume(), getSoundPitch());
    }

    @Override public void setDead() {
        if(!isDead && clover != null && !worldObj.isRemote)
            CloverEvents.parasiteDied(worldObj, clover, getUniqueID());
        super.setDead();
    }

    @Override public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        if(clover != null) {
            nbt.setLong("CloverMost", clover.getMostSignificantBits());
            nbt.setLong("CloverLeast", clover.getLeastSignificantBits());
        }
        nbt.setInteger("BiteTicks", getBiteTicks());
        nbt.setInteger("AttackCooldown", attackCooldown);
        nbt.setInteger("LeapCooldown", leapCooldown);
    }

    @Override public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        clover = nbt.hasKey("CloverMost") && nbt.hasKey("CloverLeast")
                ? new UUID(nbt.getLong("CloverMost"), nbt.getLong("CloverLeast")) : null;
        dataWatcher.updateObject(21, (byte) MathHelper.clamp_int(nbt.getInteger("BiteTicks"), 0, 12));
        attackCooldown = MathHelper.clamp_int(nbt.getInteger("AttackCooldown"), 0, 20);
        leapCooldown = MathHelper.clamp_int(nbt.getInteger("LeapCooldown"), 0, 55);
    }
}
