package com.hbm.entity.mob.mythology;

import java.util.HashSet;
import java.util.Set;

import com.hbm.config.MythologyConfig;
import com.hbm.config.MythologyConfig.Creature;
import com.hbm.items.MythologyItems;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public final class EntityMinotaur extends EntityMythicHunter {
    public static final int SWING = 1, GORE = 2, WINDUP = 3, CHARGE = 4;
    private final Set<Integer> chargeVictims = new HashSet<>();
    private float chargeYaw;
    private int blocksBrokenTicks;

    public EntityMinotaur(World world) {
        super(world);
        setSize(1.65F, 3.17F);
        experienceValue = 24;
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
        return candidate instanceof EntityPlayer || candidate instanceof EntityVillager;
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
        if (MythologyConfig.minotaurBreaksBlocks && age % 2 == 0 && blocksBrokenTicks < 8) {
            MythicCombat.breakWeakBlocks(this, sweep, 2, false);
            blocksBrokenTicks++;
        }
        motionX = vx;
        motionZ = vz;
        for (Object entry : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, sweep)) {
            EntityLivingBase victim = (EntityLivingBase) entry;
            if (victim != this && !(victim instanceof EntityMinotaur) && MythicCombat.visible(this, victim)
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
        dropItem(MythologyItems.minotaurHorn, 1 + (rand.nextInt(5) < looting ? 1 : 0));
    }
}
