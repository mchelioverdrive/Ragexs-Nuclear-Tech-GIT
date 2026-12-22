package com.hbm.handler.disease;

import com.hbm.config.CloverConfig;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toclient.AuxParticlePacketNT;

import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;

/** Fictional HSP bite syndrome. Patient-to-patient transmission is impossible. */
public final class CloverParasiteIllness implements Pathogen {
    public static final String ID = "clover_parasite";
    private static final DamageSource PRESSURE = new DamageSource("cloverParasite").setDamageBypassesArmor();
    private static final DamageSource TERMINAL = new DamageSource("cloverParasite").setDamageBypassesArmor().setDamageIsAbsolute();
    public enum Stage { INCUBATING, SICK, DETERIORATING, PRESSURE, TERMINAL }

    @Override public String id() { return ID; }
    @Override public boolean enabled() { return CloverConfig.parasiteIllnessEnabled; }
    @Override public boolean supports(EntityLivingBase host) {
        if(host.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD) return false;
        if(host instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) host;
            return !player.capabilities.disableDamage && !player.capabilities.isCreativeMode;
        }
        return host instanceof EntityAnimal || host instanceof EntityVillager;
    }

    @Override public Infection establish(EntityLivingBase host, String source, String sourceHost, long now) {
        NBTTagCompound details = new NBTTagCompound();
        details.setLong("elapsed", 0L);
        details.setLong("duration", Math.max(1L, CloverConfig.parasiteIllnessSeconds) * 20L);
        return new Infection(ID, source, sourceHost, now, Stage.INCUBATING.name(), "latent", details);
    }

    public static long elapsed(Infection infection) { return Math.max(0L, infection.details.getLong("elapsed")); }
    public static long duration(Infection infection) {
        return Math.max(1L, infection.details.getLong("duration"));
    }

    @Override public void onHostTick(EntityLivingBase host, DiseaseHost data) {
        Infection infection = data.infections.get(ID);
        if(infection == null || !enabled() || !supports(host)) return;
        // Only loaded, susceptible host ticks count. The saved timeline survives logout,
        // dimension changes, or restarting the server without skipping symptoms.
        infection.details.setLong("elapsed", Math.min(duration(infection), elapsed(infection) + 1L));
    }

    @Override public void progress(EntityLivingBase host, Infection infection, long now) {
        double fraction = (double) elapsed(infection) / duration(infection);
        Stage stage = fraction >= 1D ? Stage.TERMINAL : fraction >= 0.82D ? Stage.PRESSURE
                : fraction >= 0.50D ? Stage.DETERIORATING : fraction >= 0.25D ? Stage.SICK : Stage.INCUBATING;
        infection.stage = stage.name();
        infection.presentation = stage == Stage.INCUBATING ? "latent" : "symptomatic";
    }

    @Override public void update(EntityLivingBase host, Infection infection, long now) {
        Stage stage = Stage.valueOf(infection.stage);
        if(stage == Stage.INCUBATING) return;

        // Short native effects are synchronized by Minecraft and expire quickly when treated.
        host.addPotionEffect(new PotionEffect(Potion.weakness.id, 45, stage.ordinal() >= 3 ? 2 : 0));
        if(host instanceof EntityPlayer)
            host.addPotionEffect(new PotionEffect(Potion.confusion.id, 65, 0));
        if(stage.ordinal() >= Stage.DETERIORATING.ordinal()) {
            host.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 45, stage.ordinal() >= 3 ? 2 : 0));
            host.addPotionEffect(new PotionEffect(Potion.hunger.id, 45, 1));
        }
        if(stage == Stage.PRESSURE) {
            if(host instanceof EntityPlayer) host.addPotionEffect(new PotionEffect(Potion.blindness.id, 35, 0));
            if(elapsed(infection) % 100L < 20L) {
                NBTTagCompound effect = new NBTTagCompound();
                effect.setString("type", "vomit");
                effect.setString("mode", "blood");
                effect.setInteger("entity", host.getEntityId());
                effect.setInteger("count", 6);
                PacketDispatcher.wrapper.sendToAllAround(new AuxParticlePacketNT(effect, host.posX, host.posY, host.posZ),
                        new TargetPoint(host.dimension, host.posX, host.posY, host.posZ, 32D));
            }
            // Internal pressure harms the patient before the terminal stage while leaving room to seek treatment.
            float injury = Math.min(1F, host.getHealth() - 1F);
            if(injury > 0F) host.attackEntityFrom(PRESSURE, injury);
        }
        if(stage == Stage.TERMINAL && host.isEntityAlive()) {
            // Existing death hooks still run. Retry after one second if another mod prevents death.
            host.attackEntityFrom(TERMINAL, Math.max(100F, host.getMaxHealth() * 4F));
            if(!host.isEntityAlive()) terminalEffect(host);
        }
    }

    private static void terminalEffect(EntityLivingBase host) {
        NBTTagCompound effect = new NBTTagCompound();
        effect.setString("type", "giblets");
        effect.setInteger("ent", host.getEntityId());
        effect.setInteger("cDiv", Math.max(2, (int) Math.ceil(host.width * host.height)));
        PacketDispatcher.wrapper.sendToAllAround(new AuxParticlePacketNT(effect, host.posX,
                host.posY + host.height * 0.5D, host.posZ), new TargetPoint(host.dimension, host.posX, host.posY, host.posZ, 64D));
    }

    @Override public void removeEffects(EntityLivingBase host) { /* Native short effects expire without clearing unrelated potion effects. */ }
    @Override public boolean infectious(Infection infection) { return false; }
    @Override public double biteProbability(EntityLivingBase source, EntityLivingBase target) { return 0D; }
}
