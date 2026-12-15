package com.hbm.handler.restraint;

import com.hbm.world.underworld.ExecutionLedger;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import java.lang.reflect.Field;
import java.util.UUID;

/** Carries provenance around the original damage call without changing its source or kill credit. */
public final class ExecutionCredit {
    private static final ThreadLocal<Hit> HIT = new ThreadLocal<>();
    private static final Field FIRE = ReflectionHelper.findField(Entity.class, "fire", "field_70151_c");

    private static final class Hit {
        private final EntityLivingBase victim;
        private final DamageSource source;
        private final UUID operator;

        private Hit(EntityLivingBase victim, DamageSource source, UUID operator) {
            this.victim = victim;
            this.source = source;
            this.operator = operator;
        }
    }

    public static UUID playerId(EntityPlayer player) {
        return player instanceof EntityPlayerMP && !(player instanceof FakePlayer) ? player.getUniqueID() : null;
    }

    public static boolean hit(EntityLivingBase victim, DamageSource source, float damage, UUID operator) {
        if(!(victim instanceof EntityVillager) || operator == null) return victim.attackEntityFrom(source, damage);
        Hit previous = HIT.get();
        HIT.set(new Hit(victim, source, operator));
        try {
            return victim.attackEntityFrom(source, damage);
        } finally {
            if(previous == null) HIT.remove();
            else HIT.set(previous);
        }
    }

    public static void ignite(EntityLivingBase victim, int seconds, UUID operator) {
        if(!(victim instanceof EntityVillager)) {
            victim.setFire(seconds);
            return;
        }
        int before = fireTicks(victim);
        victim.setFire(seconds);
        int after = fireTicks(victim);
        if(after > Math.max(0, before)) {
            RestraintState state = RestraintState.get(victim);
            state.fireOperator = operator;
            state.executionFireTicks = after;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void trackFire(LivingUpdateEvent event) {
        EntityLivingBase victim = event.entityLiving;
        if(victim.worldObj.isRemote || !(victim instanceof EntityVillager)) return;
        RestraintState state = RestraintState.get(victim);
        if(state.fireOperator == null) return;
        int remaining = fireTicks(victim);
        // Forge calls this before the native fire tick. A changed timer means the fire was replaced or extinguished.
        if(remaining <= 0 || remaining != state.executionFireTicks || victim.isWet() || victim.handleLavaMovement()) {
            state.fireOperator = null;
            state.executionFireTicks = 0;
        } else state.executionFireTicks = remaining - 1;
    }

    @SubscribeEvent(receiveCanceled = true)
    public void confirmedDeath(LivingDropsEvent event) {
        EntityLivingBase victim = event.entityLiving;
        if(!(victim instanceof EntityVillager) || !(victim.worldObj instanceof WorldServer)) return;
        RestraintState state = RestraintState.get(victim);
        if(state.executionCounted) return;
        Hit hit = HIT.get();
        UUID operator = hit != null && hit.victim == victim && hit.source == event.source ? hit.operator : null;
        if(operator == null && event.source == DamageSource.onFire && state.fireOperator != null
                && fireTicks(victim) == state.executionFireTicks + 1) operator = state.fireOperator;
        // Forge posts drops only after the death hook is accepted, including with doMobLoot disabled.
        if(operator != null) {
            state.executionCounted = true;
            ExecutionLedger.record((WorldServer) victim.worldObj, operator);
        }
    }

    private static int fireTicks(Entity victim) {
        try {
            return FIRE.getInt(victim);
        } catch(IllegalAccessException impossible) {
            throw new IllegalStateException("Cannot read Minecraft fire duration", impossible);
        }
    }
}
