package com.hbm.entity.mob.mythology;

import com.hbm.config.MythologyConfig.Creature;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

abstract class EntityMythicHunter extends EntityMob {
    private static final double TARGET_RANGE = 24;
    protected int specialCooldown;
    private int nextAttack;
    private int scanDelay;
    private int pathDelay;
    private final MythicAction action = new MythicAction(this);

    EntityMythicHunter(World world) {
        super(world);
        tasks.addTask(0, new EntityAISwimming(this));
        getNavigator().setCanSwim(true);
    }

    protected abstract Creature settings();
    protected abstract String voice();
    protected abstract boolean hunts(EntityLivingBase candidate);
    protected abstract void chooseAttack(EntityLivingBase target);
    protected abstract void tickAttack(int kind, int age, EntityLivingBase target);

    @Override
    protected void entityInit() {
        super.entityInit();
        MythicAction.init(this);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(settings().health);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(settings().damage);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(TARGET_RANGE);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected String getLivingSound() {
        return voice() + ".idle";
    }

    @Override
    protected String getHurtSound() {
        return voice() + ".hurt";
    }

    @Override
    protected String getDeathSound() {
        return voice() + ".death";
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !worldObj.isRemote && source.getEntity() instanceof EntityLivingBase) {
            EntityLivingBase attacker = (EntityLivingBase) source.getEntity();
            if (attacker != this && !(attacker instanceof EntityMythicHunter) && MythicCombat.prey(attacker)) setAttackTarget(attacker);
        }
        return hurt;
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (specialCooldown > 0) specialCooldown--;
        if (nextAttack > 0) nextAttack--;
        EntityLivingBase target = getAttackTarget();
        if (target != null && (!MythicCombat.prey(target) || getDistanceSqToEntity(target) > TARGET_RANGE * TARGET_RANGE * 1.5)) {
            setAttackTarget(null);
            target = null;
        }
        if (target == null && --scanDelay <= 0) {
            scanDelay = 20 + rand.nextInt(12);
            target = findPrey();
            setAttackTarget(target);
        }

        if (action.current() != 0) {
            tickAttack(action.current(), action.age(), target);
            return;
        }
        if (target == null) {
            if (--pathDelay <= 0) {
                pathDelay = 75 + rand.nextInt(45);
                if (getNavigator().noPath()) patrol();
            }
            return;
        }

        if (nextAttack == 0 && MythicCombat.visible(this, target)) {
            chooseAttack(target);
            if (action.current() != 0) return;
        }
        getLookHelper().setLookPositionWithEntity(target, 30F, 30F);
        if (--pathDelay <= 0) {
            pathDelay = 14 + rand.nextInt(8);
            pursue(target);
            if (getNavigator().noPath()) pathDelay += 16;
        }
    }

    protected void patrol() {
        MythicGround.wander(this, 0.68);
    }

    protected void pursue(EntityLivingBase target) {
        MythicGround.path(this, target.posX, target.boundingBox.minY, target.posZ, 1.15);
    }

    private EntityLivingBase findPrey() {
        EntityLivingBase best = null;
        double bestDistance = TARGET_RANGE * TARGET_RANGE;
        for (Object entry : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(TARGET_RANGE, 8, TARGET_RANGE))) {
            EntityLivingBase candidate = (EntityLivingBase) entry;
            if (candidate == this || !hunts(candidate) || !MythicCombat.prey(candidate)) continue;
            double distance = getDistanceSqToEntity(candidate);
            // Walls do not conceal prey inside the maze. The native navigator still has to reach it.
            if (distance < bestDistance && MythicCombat.loadedLine(this, candidate)) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    protected final void beginAttack(int kind) {
        getNavigator().clearPathEntity();
        action.start(kind);
        playSound(voice() + ".ability", 1.1F, 0.95F + rand.nextFloat() * 0.1F);
    }

    protected final void finishAttack(int delay) {
        action.start(0);
        pathDelay = 0;
        nextAttack = delay;
    }

    protected final boolean inReach(EntityLivingBase target, double range) {
        return target != null && MythicCombat.prey(target) && MythicCombat.distanceToBody(this, target) <= range * range
            && MythicCombat.visible(this, target);
    }

    protected final float damage(float modifier) {
        return modifier * (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
    }

    public final MythicAction getMythicAction() {
        return action;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("MythicCooldown", specialCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        specialCooldown = Math.max(0, nbt.getInteger("MythicCooldown"));
        nextAttack = 20;
    }
}
