package com.hbm.entity.mob.mythology;

import java.util.HashSet;
import java.util.Set;

import com.hbm.config.UnderworldConfig;
import com.hbm.config.MythologyConfig;
import com.hbm.config.MythologyConfig.Creature;
import com.hbm.items.MythologyItems;
import com.hbm.world.labyrinth.LabyrinthGuard;
import com.hbm.world.underworld.UnderworldProgress;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public final class EntityMinotaur extends EntityMythicHunter {
    public static final int SWING = 1, GORE = 2, WINDUP = 3, CHARGE = 4;
    private final Set<Integer> chargeVictims = new HashSet<>();
    private float chargeYaw;
    private int blocksBrokenTicks;
    private ChunkCoordinates guardianHome;
    private LabyrinthGuard labyrinthGuard;
    private int labyrinthCall;

    public EntityMinotaur(World world) {
        super(world);
        setSize(1.65F, 3.17F);
        experienceValue = 24;
    }

    public void guardUnderworld(ChunkCoordinates home) {
        guardianHome = new ChunkCoordinates(home);
        setHomeArea(home.posX, home.posY, home.posZ, 28);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(Math.min(1024, settings().health * 2.5 * UnderworldConfig.bossHealth));
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(settings().damage * 1.2 * UnderworldConfig.bossDamage);
        setHealth(getMaxHealth());
        identifyGuardian();
        experienceValue = 0;
    }

    private void identifyGuardian() {
        setCustomNameTag("Minotaur - Guardian of Phlegethon");
        setAlwaysRenderNameTag(true);
    }

    public boolean isUnderworldGuardian() { return guardianHome != null; }

    public void guardLabyrinth(int x, int z) {
        labyrinthGuard = new LabyrinthGuard(x, z);
        func_110163_bv();
        stepHeight = 1F;
    }

    @Override protected boolean canDespawn() { return labyrinthGuard == null && !isUnderworldGuardian() && super.canDespawn(); }

    @Override
    protected void updateAITasks() {
        if(labyrinthGuard != null) {
            if(!labyrinthGuard.active(this)) {
                getNavigator().clearPathEntity();
                setAttackTarget(null);
                if(getMythicAction().current() != 0) finishAttack(20);
                return;
            }
            if(getAttackTarget() != null && !labyrinthGuard.canHunt(getAttackTarget())) {
                getNavigator().clearPathEntity();
                setAttackTarget(null);
                finishAttack(20);
            }
            if(--labyrinthCall <= 0) {
                labyrinthCall = 150 + rand.nextInt(130);
                playSound(voice() + ".idle", 3.5F, .8F + rand.nextFloat() * .12F);
            }
        }
        if(guardianHome != null && getDistanceSq(guardianHome.posX, guardianHome.posY, guardianHome.posZ) > 34 * 34) {
            getNavigator().clearPathEntity();
            setAttackTarget(null);
            if(worldObj.blockExists(guardianHome.posX, guardianHome.posY, guardianHome.posZ))
                setPositionAndUpdate(guardianHome.posX + 0.5, guardianHome.posY, guardianHome.posZ + 0.5);
            return;
        }
        if(protectedPilgrim(getAttackTarget())) {
            getNavigator().clearPathEntity();
            setAttackTarget(null);
            finishAttack(20);
        }
        super.updateAITasks();
    }

    @Override protected void patrol() {
        if(labyrinthGuard != null) labyrinthGuard.patrol(this);
        else super.patrol();
    }

    @Override protected void pursue(EntityLivingBase target) {
        if(labyrinthGuard != null) labyrinthGuard.pursue(this, target);
        else super.pursue(target);
    }

    @Override
    protected Creature settings() {
        return MythologyConfig.MINOTAUR;
    }

    @Override
    protected String voice() {
        return "hbm:mythology.minotaur";
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.28);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.65);
    }

    @Override
    protected boolean hunts(EntityLivingBase candidate) {
        if(labyrinthGuard != null) return candidate instanceof EntityPlayer && labyrinthGuard.canHunt(candidate);
        if(guardianHome != null)
            return candidate instanceof EntityPlayer && !protectedPilgrim(candidate)
                    && candidate.getDistanceSq(guardianHome.posX, guardianHome.posY, guardianHome.posZ) < 28 * 28;
        return candidate instanceof EntityPlayer || candidate instanceof EntityVillager;
    }

    private boolean protectedPilgrim(EntityLivingBase candidate) {
        return guardianHome != null && candidate instanceof EntityPlayerMP
                && (UnderworldProgress.sneakingPastMinotaur((EntityPlayerMP) candidate)
                || UnderworldProgress.minotaurCompleted((EntityPlayerMP) candidate));
    }

    @Override
    protected void chooseAttack(EntityLivingBase target) {
        double distance = MythicCombat.distanceToBody(this, target);
        if (distance <= 2.2 * 2.2) {
            beginAttack(settings().specialAbilities && rand.nextBoolean() ? GORE : SWING);
        } else if (distance >= 4 * 4 && distance <= 11 * 11 && Math.abs(posY - target.posY) < 1.5
                && onGround && settings().specialAbilities && specialCooldown == 0) {
            specialCooldown = settings().cooldown;
            beginAttack(WINDUP);
        }
    }

    @Override
    protected void tickAttack(int kind, int age, EntityLivingBase target) {
        if (kind != CHARGE && target != null) getLookHelper().setLookPositionWithEntity(target, 35, 30);
        if (kind == WINDUP && age >= 14) {
            if (!inReach(target, 13)) {
                finishAttack(10);
                return;
            }
            chargeYaw = (float) Math.toDegrees(Math.atan2(target.posZ - posZ, target.posX - posX)) - 90;
            chargeVictims.clear();
            blocksBrokenTicks = 0;
            beginAttack(CHARGE);
        } else if (kind == CHARGE) {
            charge(age);
        } else if (kind == SWING || kind == GORE) {
            if (age == 8 && inReach(target, kind == GORE ? 2.9 : 2.5)
                    && MythicCombat.hit(this, target, damage(kind == GORE ? 1.2F : 1F)) && kind == GORE) {
                MythicCombat.push(this, target, 0.72, 0.32);
            }
            if (age >= 19) finishAttack(13);
        }
    }

    private void charge(int age) {
        if (age >= 24 || (!onGround && age >= 7) || (isCollidedHorizontally && age > 2)) {
            motionX *= 0.2;
            motionZ *= 0.2;
            finishAttack(24);
            return;
        }
        rotationYaw = rotationYawHead = renderYawOffset = chargeYaw;
        double vx = -MathHelper.sin(chargeYaw * 0.017453292F) * 0.73;
        double vz = MathHelper.cos(chargeYaw * 0.017453292F) * 0.73;
        AxisAlignedBB sweep = boundingBox.addCoord(vx * 1.5, 0, vz * 1.5);
        if (!MythicCombat.loaded(worldObj, sweep.expand(0.4, 0, 0.4))) {
            finishAttack(20);
            return;
        }
        if (labyrinthGuard == null && !isUnderworldGuardian() && MythologyConfig.minotaurBreaksBlocks
                && age % 2 == 0 && blocksBrokenTicks < 8) {
            MythicCombat.breakWeakBlocks(this, sweep, 2, false);
            blocksBrokenTicks++;
        }
        motionX = vx;
        motionZ = vz;
        for (Object entry : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, sweep)) {
            EntityLivingBase victim = (EntityLivingBase) entry;
            if (victim != this && !(victim instanceof EntityMinotaur) && !protectedPilgrim(victim) && MythicCombat.visible(this, victim)
                    && chargeVictims.add(victim.getEntityId()) && MythicCombat.hit(this, victim, damage(1.55F))) {
                MythicCombat.push(this, victim, 1.45, 0.46);
            }
        }
    }

    @Override
    protected Item getDropItem() {
        return MythologyItems.minotaurHorn;
    }

    @Override
    protected void dropFewItems(boolean playerKill, int looting) {
        if(!isUnderworldGuardian()) dropItem(MythologyItems.minotaurHorn, 1 + (rand.nextInt(5) < looting ? 1 : 0));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if(guardianHome != null) tag.setIntArray("UnderworldGuardian", new int[] {guardianHome.posX, guardianHome.posY, guardianHome.posZ});
        if(labyrinthGuard != null) tag.setIntArray("LabyrinthLair", labyrinthGuard.home());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        int[] lair = tag.getIntArray("LabyrinthLair");
        if(lair.length == 2) guardLabyrinth(lair[0], lair[1]);
        int[] home = tag.getIntArray("UnderworldGuardian");
        if(home.length == 3) {
            guardianHome = new ChunkCoordinates(home[0], home[1], home[2]);
            setHomeArea(home[0], home[1], home[2], 28);
            identifyGuardian();
            experienceValue = 0;
        }
    }
}
