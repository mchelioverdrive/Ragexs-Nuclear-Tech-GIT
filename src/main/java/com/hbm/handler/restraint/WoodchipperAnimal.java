package com.hbm.handler.restraint;

import com.hbm.entity.mob.EntityPigeon;
import com.hbm.entity.mob.mythology.EntityGoldenRam;
import com.hbm.entity.mob.squirrel.EntitySquirrel;
import com.hbm.util.EntityDamageUtil;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.INpc;
import net.minecraft.entity.monster.EntityGolem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAmbientCreature;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.passive.IAnimals;
import net.minecraft.util.MathHelper;

/** Feet-first cuts. The second cut takes the front legs on quadrupeds and the wings on birds. */
public enum WoodchipperAnimal {
    QUADRUPED(0.30F, 0.46F, 0.76F),
    HORSE(0.26F, 0.42F, 0.72F),
    BIRD(0.23F, 0.45F, 0.68F),
    BAT(0F, 0.34F, 0.71F),
    SMALL(0.19F, 0.32F, 0.65F),
    RAM(0.26F, 0.49F, 0.76F);

    private final float legs, forelimbs, torso;

    WoodchipperAnimal(float legs, float forelimbs, float torso) {
        this.legs = legs;
        this.forelimbs = forelimbs;
        this.torso = torso;
    }

    public static WoodchipperAnimal of(EntityLivingBase entity) {
        // INpc extends IAnimals in 1.7.10. Villagers retain their own intake and payout.
        if(entity instanceof IMob || entity instanceof INpc) return null;
        if(entity instanceof EntityBat) return BAT;
        if(entity instanceof EntityChicken || entity instanceof EntityPigeon) return BIRD;
        if(entity instanceof EntityHorse) return ((EntityHorse) entity).getHorseType() <= 2 ? HORSE : null;
        if(entity instanceof EntityGoldenRam) return RAM;
        if(entity instanceof EntitySquirrel || entity instanceof EntityOcelot || entity instanceof EntityWolf) return SMALL;
        if(entity instanceof EntityAmbientCreature) return QUADRUPED;
        return entity instanceof EntityCreature && entity instanceof IAnimals
                && !(entity instanceof EntityGolem) && !(entity instanceof EntityWaterMob) ? QUADRUPED : null;
    }

    public float depth(WoodchipperStage stage) {
        switch(stage) {
            case LEGS: return legs;
            case ARMS: return forelimbs;
            case TORSO: return torso;
            default: return 1F;
        }
    }

    public WoodchipperStage next(float intake) {
        if(intake < legs) return WoodchipperStage.LEGS;
        if(intake < forelimbs) return WoodchipperStage.ARMS;
        if(intake < torso) return WoodchipperStage.TORSO;
        return WoodchipperStage.HEAD;
    }

    public int period(EntityLivingBase entity) {
        float size = MathHelper.sqrt_float(entity.width * entity.height);
        return MathHelper.clamp_int(Math.round(12F + 8F * size), 14, 28);
    }

    public static float size(EntityLivingBase entity) {
        return MathHelper.clamp_float(MathHelper.sqrt_float(entity.width * entity.height), 0.45F, 1.65F);
    }

    public static String distress(EntityLivingBase entity) {
        // Calling the horse hurt hook directly can make it rear even without a strike.
        if(entity instanceof EntityHorse) return ((EntityHorse) entity).getHorseType() == 0
                ? "mob.horse.hit" : "mob.horse.donkey.hit";
        return EntityDamageUtil.getHurtSound(entity);
    }
}
