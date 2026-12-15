package com.hbm.world.underworld;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public final class EntityWanderingSoul extends EntityCreature {
    public EntityWanderingSoul(World world) {
        super(world);
        setSize(0.55F, 1.75F);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new EntityAIWander(this, 0.8));
        tasks.addTask(2, new EntityAIWatchClosest(this, EntityPlayer.class, 5));
    }

    @Override protected boolean isAIEnabled() { return true; }
    @Override protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.19);
    }

    @SideOnly(Side.CLIENT)
    @Override public int getBrightnessForRender(float partial) {
        return Math.max(208, super.getBrightnessForRender(partial));
    }
}
