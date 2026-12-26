package com.hbm.handler.restraint;

import com.hbm.config.ExecutionEffectsConfig;
import com.hbm.config.ExecutionEffectsConfig.Values;
import com.hbm.config.WoodchipperConfig;
import com.hbm.entity.mob.EntityCyberCrab;
import com.hbm.entity.mob.EntityGhost;
import com.hbm.entity.mob.EntityUAP;
import com.hbm.entity.mob.EntityUFO;
import com.hbm.entity.mob.EntityUFOBase;
import com.hbm.entity.mob.botprime.EntityBOTPrimeBase;
import com.hbm.entity.mob.magmagolem.EntityGiantMagmaGolem;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toclient.ExecutionEffectPacket;

import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.EntityRegistry.EntityRegistration;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityGolem;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Visual cues are sent from the server without depending on a client tile or occupant. */
public final class ExecutionDeviceEffects {
    public static final int ORDINARY = 1, BLOOD = 2, DEBRIS = 4, DECALS = 8;

    public enum Cue {
        BLADE_DEATH(BLOOD | DECALS), BULL_HEAT(ORDINARY), CHAIR_DISCHARGE(ORDINARY),
        INJECTION(ORDINARY), TRAPDOOR(ORDINARY), CHIPPER_HIT(ORDINARY | BLOOD),
        CHIPPER_DEATH(ORDINARY | BLOOD | DEBRIS | DECALS), CAULDRON_STEAM(ORDINARY), STAKE_FIRE(ORDINARY),
        CHIPPER_SPRAY(BLOOD), CHIPPER_GRIND(BLOOD | DEBRIS), CHIPPER_EJECT(ORDINARY | BLOOD | DEBRIS | DECALS),
        CHIPPER_FIRST_GRIND(BLOOD | DEBRIS),
        CHIPPER_LEGS(BLOOD | DEBRIS), CHIPPER_TORSO(BLOOD | DEBRIS), CHIPPER_ARMS(BLOOD | DEBRIS),
        CHIPPER_HEAD(ORDINARY | BLOOD | DEBRIS | DECALS);

        private static final Cue[] VALUES = values();
        private final int channels;

        Cue(int channels) { this.channels = channels; }

        public boolean isChipper() {
            return this == CHIPPER_HIT || this == CHIPPER_DEATH || this == CHIPPER_SPRAY
                    || this == CHIPPER_GRIND || hasParts() || this == CHIPPER_FIRST_GRIND;
        }

        public boolean hasParts() {
            return this == CHIPPER_EJECT || this == CHIPPER_LEGS || this == CHIPPER_TORSO
                    || this == CHIPPER_ARMS || this == CHIPPER_HEAD;
        }

        public static Cue fromId(int id) { return id >= 0 && id < VALUES.length ? VALUES[id] : null; }
    }

    private ExecutionDeviceEffects() { }

    public static void emit(World world, Cue cue, Vec3 origin, float yaw, EntityLivingBase occupant) {
        Values config = ExecutionEffectsConfig.settings;
        if(world.isRemote || !config.enabled || config.intensity <= 0F) return;

        WoodchipperConfig.Values chipper = cue.isChipper() ? WoodchipperConfig.settings : null;
        int maxParticles = chipper == null ? config.maxParticles : Math.min(config.maxParticles, chipper.maxParticles);
        float intensity = config.intensity * (chipper == null ? 1F : chipper.goreIntensity);
        if(intensity <= 0F) return;
        boolean babyVillager = chipper != null && occupant instanceof EntityVillager && occupant.isChild();
        int channels = maxParticles > 0 ? cue.channels & ORDINARY : 0;
        if(babyVillager && cue.hasParts() && maxParticles > 0) channels |= ORDINARY;
        if((cue.channels & ~ORDINARY) != 0 && producesBlood(occupant, config)) {
            if(maxParticles > 0 && config.blood) channels |= cue.channels & BLOOD;
            if(maxParticles > 0 && config.debris) channels |= cue.channels & DEBRIS;
            if(config.maxDecals > 0 && config.decals) {
                if(chipper == null) channels |= cue.channels & DECALS;
                else if(!babyVillager && (channels & (BLOOD | DEBRIS)) != 0) channels |= DECALS;
            }
        }
        if(channels == 0) return;

        float size = MathHelper.clamp_float(occupant.width * occupant.height / (0.6F * 1.8F), 0.5F, 2F);
        if(chipper != null && WoodchipperAnimal.of(occupant) != null) size = WoodchipperAnimal.size(occupant);
        int dimension = world.provider.dimensionId;
        int rotation = Math.round(yaw / 90F) & 3;
        int fragmentTicks = 0, profession = -1, occupantId = -1;
        if(cue.hasParts() && (channels & DEBRIS) != 0) {
            fragmentTicks = chipper.fragmentTicks;
            if(occupant instanceof EntityVillager) profession = ((EntityVillager) occupant).getProfession();
            occupantId = occupant.getEntityId();
        }
        PacketDispatcher.wrapper.sendToAllAround(new ExecutionEffectPacket(cue, dimension, origin, rotation, channels,
                Math.min(8F, size * intensity), config, maxParticles, fragmentTicks, profession, occupantId, babyVillager, chipper != null && occupant instanceof EntityVillager && !babyVillager),
                new TargetPoint(dimension, origin.xCoord, origin.yCoord, origin.zCoord, config.distance));
    }

    private static boolean producesBlood(EntityLivingBase entity, Values config) {
        if(entity instanceof EntityGolem || entity instanceof EntityCyberCrab || entity instanceof EntityBOTPrimeBase
                || entity instanceof EntityUFO || entity instanceof EntityUFOBase || entity instanceof EntityUAP
                || entity instanceof EntityGiantMagmaGolem || entity instanceof EntityGhost || entity instanceof EntitySkeleton
                || entity instanceof EntityWither || entity instanceof EntityBlaze) return false;
        if(config.nonBiologicalTypes.isEmpty()) return true;
        if(config.nonBiologicalTypes.contains(EntityList.getEntityString(entity))) return false;
        EntityRegistration registration = EntityRegistry.instance().lookupModSpawn(entity.getClass(), false);
        return registration == null || !config.nonBiologicalTypes.contains(registration.getContainer().getModId() + ":" + registration.getEntityName());
    }
}
