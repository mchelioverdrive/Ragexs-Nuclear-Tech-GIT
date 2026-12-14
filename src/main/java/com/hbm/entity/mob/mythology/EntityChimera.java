package com.hbm.entity.mob.mythology;

import com.hbm.config.MythologyConfig;
import com.hbm.config.MythologyConfig.Creature;
import com.hbm.extprop.HbmLivingProps;
import com.hbm.items.MythologyItems;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public final class EntityChimera extends EntityMythicHunter {
    public static final int BITE = 1, RAM = 2, VENOM = 3, BREATH = 4;
    private int nextHead;
    private float breathYaw;

    public EntityChimera(World world) {
        super(world);
        setSize(2.35F, 2.35F);
        experienceValue = 32;
        isImmuneToFire = true;
        stepHeight = 1F;
    }

    @Override
    protected Creature settings() {
        return MythologyConfig.CHIMERA;
    }

    @Override
    protected String voice() {
        return "hbm:mythology.chimera";
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.31);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.5);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!settings().canSpawnNaturally() || !MythologySpawning.chimeraHabitat(worldObj,
                MathHelper.floor_double(posX), MathHelper.floor_double(posY), MathHelper.floor_double(posZ))) return false;
        return worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox).isEmpty() && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected boolean hunts(EntityLivingBase candidate) {
        return candidate instanceof EntityPlayer || candidate instanceof EntityVillager
            || (candidate instanceof EntityAnimal && !(candidate instanceof EntityGoldenRam));
    }

    @Override
    protected void chooseAttack(EntityLivingBase target) {
        double distance = MythicCombat.distanceToBody(this, target);
        if (distance > 3.8 * 3.8 && distance < 9 * 9 && Math.abs(target.posY - posY) < 3
                && settings().specialAbilities && specialCooldown == 0) {
            specialCooldown = settings().cooldown;
            breathYaw = (float) Math.toDegrees(Math.atan2(target.posZ - posZ, target.posX - posX)) - 90;
            beginAttack(BREATH);
        } else if (distance < 3.25 * 3.25) {
            int head = nextHead++ % 3;
            boolean specials = settings().specialAbilities;
            beginAttack(head == 1 && specials ? RAM : head == 2 && specials && MythologyConfig.chimeraVenom ? VENOM : BITE);
        }
    }

    @Override
    protected void tickAttack(int kind, int age, EntityLivingBase target) {
        if (kind == BREATH) {
            rotationYaw = rotationYawHead = renderYawOffset = breathYaw;
            motionX *= 0.45;
            motionZ *= 0.45;
            if (age >= 12 && age <= 30 && age % 6 == 0) breathe();
            if (age >= 37) finishAttack(18);
            return;
        }
        if (target != null) getLookHelper().setLookPositionWithEntity(target, 40F, 30F);
        if (age == 7 && inReach(target, 3.6)) {
            if (kind == BITE) {
                MythicCombat.hit(this, target, damage(1));
            } else if (kind == RAM && MythicCombat.hit(this, target, damage(0.9F))) {
                MythicCombat.push(this, target, 1.05, 0.32);
            } else if (kind == VENOM && MythicCombat.hit(this, target, damage(0.65F))) {
                target.addPotionEffect(new PotionEffect(Potion.poison.id, MythologyConfig.venomTicks, 0));
            }
        }
        if (age >= 18) finishAttack(12);
    }

    private void breathe() {
        double forwardX = -MathHelper.sin(breathYaw * 0.017453292F);
        double forwardZ = MathHelper.cos(breathYaw * 0.017453292F);
        for (Object entry : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(9, 2, 9))) {
            EntityLivingBase victim = (EntityLivingBase) entry;
            if (victim == this || victim instanceof EntityChimera || !MythicCombat.prey(victim)) continue;
            double dx = victim.posX - posX;
            double dz = victim.posZ - posZ;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > 9 || dx * forwardX + dz * forwardZ < distance * 0.83 || !MythicCombat.visible(this, victim)) continue;
            if (MythicCombat.hit(this, victim, damage(0.65F)) && !victim.isImmuneToFire()) {
                victim.setFire(4);
                HbmLivingProps props = HbmLivingProps.getData(victim);
                props.fire = Math.max(props.fire, 40);
            }
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        MythicAction action = getMythicAction();
        if (!worldObj.isRemote || !isEntityAlive() || action.current() != BREATH || action.age() < 11 || action.age() > 31) return;
        for (int i = 0; i < 6; i++) {
            float angle = rotationYawHead * 0.017453292F + (rand.nextFloat() - 0.5F) * 0.57F;
            double x = -MathHelper.sin(angle);
            double z = MathHelper.cos(angle);
            double speed = 0.23 + rand.nextFloat() * 0.45;
            worldObj.spawnParticle(i == 0 ? "smoke" : "flame", posX + x * 1.12, posY + 1.28, posZ + z * 1.12,
                x * speed, (rand.nextFloat() - 0.43F) * 0.11F, z * speed);
        }
    }

    @Override
    protected Item getDropItem() {
        return MythologyItems.chimeraFang;
    }

    @Override
    protected void dropFewItems(boolean playerKill, int looting) {
        dropItem(MythologyItems.chimeraFang, 1 + rand.nextInt(2 + looting));
    }
}
