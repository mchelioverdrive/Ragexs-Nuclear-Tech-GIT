package com.hbm.entity.mob;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.world.World;

/** Pyramid guardians have no biome spawn entry. Tomb spawners and placement supply them. */
public final class EntityPyramidMummy extends EntityMob {
    public static final String SAVE_NAME = "hbm.pyramid_mummy";

    public EntityPyramidMummy(World world) {
        super(world);
        setSize(0.6F, 1.85F);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.0D, false));
        tasks.addTask(5, new EntityAIWander(this, 0.8D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        tasks.addTask(7, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
    }

    @Override protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(22.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.22D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(3.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20.0D);
    }

    @Override protected boolean isAIEnabled() { return true; }
    @Override protected boolean isValidLightLevel() { return true; }
    @Override public EnumCreatureAttribute getCreatureAttribute() { return EnumCreatureAttribute.UNDEAD; }
    @Override public boolean attackEntityAsMob(Entity victim) {
        swingItem();
        return super.attackEntityAsMob(victim);
    }
    @Override protected Item getDropItem() { return Items.string; }
    @Override protected String getLivingSound() { return "mob.zombie.say"; }
    @Override protected String getHurtSound() { return "mob.zombie.hurt"; }
    @Override protected String getDeathSound() { return "mob.zombie.death"; }
    @Override protected float getSoundPitch() { return super.getSoundPitch() * 0.72F; }
}
