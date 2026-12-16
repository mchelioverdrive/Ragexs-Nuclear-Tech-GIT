package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.handler.disease.DiseaseHost;
import com.hbm.handler.disease.DiseaseManager;
import com.hbm.handler.disease.Infection;
import com.hbm.handler.disease.Pathogen;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/** The fictional affliction of the Falsifiers belongs to the existing saved disease system. */
public final class UnderworldAffliction implements Pathogen {
    public static final String ID = "underworld_falsifiers";
    private static final int DURATION = 600;

    @Override public String id() { return ID; }
    @Override public boolean enabled() { return UnderworldConfig.enabled && UnderworldConfig.disease; }
    @Override public boolean supports(EntityLivingBase host) {
        return host instanceof EntityPlayerMP && UnderworldEvents.inside(host.worldObj);
    }

    @Override public boolean canInfect(EntityLivingBase host) {
        return Pathogen.super.canInfect(host) && !((EntityPlayerMP) host).capabilities.disableDamage;
    }

    @Override public void onHostTick(EntityLivingBase host, DiseaseHost data) {
        Infection infection = data.infections.get(ID);
        if(infection != null && (!supports(host) || !enabled() || DiseaseManager.now(host) - infection.infectedAt >= DURATION))
            DiseaseManager.remove(host, ID);
    }

    @Override public Infection establish(EntityLivingBase host, String source, String sourceHost, long now) {
        return new Infection(ID, source, sourceHost, now, "afflicted", "weakness", new NBTTagCompound());
    }

    @Override public void progress(EntityLivingBase host, Infection infection, long now) { }
    @Override public void update(EntityLivingBase host, Infection infection, long now) {
        host.addPotionEffect(new PotionEffect(Potion.weakness.id, 40, 0, true));
        if(now - infection.infectedAt >= 100)
            host.addPotionEffect(new PotionEffect(Potion.hunger.id, 40, 0, true));
    }

    @Override public void removeEffects(EntityLivingBase host) { }
    @Override public boolean infectious(Infection infection) { return false; }
    @Override public double biteProbability(EntityLivingBase source, EntityLivingBase target) { return 0; }
}
