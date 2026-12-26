package com.hbm.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import net.minecraftforge.common.config.Configuration;

public final class ExecutionEffectsConfig {
    private static final String CATEGORY = RestraintConfig.CATEGORY + ".executioneffects";
    public static final int PARTICLE_LIMIT = 128, DECAL_LIMIT = 512, DECAL_TICK_LIMIT = 7200, DISTANCE_LIMIT = 128;
    public static volatile Values settings = new Values(new Configuration());

    private ExecutionEffectsConfig() { }

    // Upgrade the previous defaults once, including on installations that already wrote them to disk.
    static boolean migrateDefaults(Configuration config, String category, String key) {
        net.minecraftforge.common.config.Property updated = config.get(category, key, false,
                "Internal one-time migration of the previous particle and blood mark defaults.");
        if(updated.getBoolean(false)) return false;
        updated.set(true);
        return true;
    }

    static int effectLimit(Configuration config, String category, String key, int maximum, int previous,
            boolean migrate, String comment) {
        int value = config.getInt(key, category, maximum, 0, maximum, comment);
        if(!migrate || value != previous) return value;
        config.get(category, key, maximum).set(maximum);
        return maximum;
    }

    public static final class Values {
        public final boolean enabled, blood, debris, decals;
        public final float intensity;
        public final int maxParticles, maxDecals, decalTicks, distance;
        public final Set<String> nonBiologicalTypes;

        public Values(Configuration config) {
            config.setCategoryComment(CATEGORY, "Visual effects only. Supports /rntconfig reload.");
            enabled = config.get(CATEGORY, "enableExecutionDeviceEffects", true, "Send execution device visual effects to nearby clients.").getBoolean(true);
            blood = config.get(CATEGORY, "enableBloodParticles", true, "Show stylized blood particles for eligible occupants.").getBoolean(true);
            debris = config.get(CATEGORY, "enableDebrisParticles", true, "Show stylized debris particles for eligible occupants.").getBoolean(true);
            decals = config.get(CATEGORY, "enableBloodDecals", true, "Allow temporary blood marks on exposed solid surfaces.").getBoolean(true);
            double value = config.get(CATEGORY, "particleIntensityMultiplier", 1D, "Scale the number of particles and marks. Zero disables emission.", 0D, 4D).getDouble(1D);
            intensity = Double.isFinite(value) ? (float) Math.max(0D, Math.min(4D, value)) : 1F;
            boolean migrate = migrateDefaults(config, CATEGORY, "effectDefaultsUpdated");
            maxParticles = effectLimit(config, CATEGORY, "maxParticlesPerEvent", PARTICLE_LIMIT, 64, migrate,
                    "Maximum particles per device effect event.");
            maxDecals = effectLimit(config, CATEGORY, "maxActiveDecalsPerClient", DECAL_LIMIT, 128, migrate,
                    "Maximum active execution blood marks on each client.");
            int ticks = config.getInt("bloodDecalLifetime", CATEGORY, 2400, 1, DECAL_TICK_LIMIT, "Blood mark lifetime in client ticks.");
            if(migrate && (ticks == 1200 || ticks == 3600)) {
                ticks = 2400;
                config.get(CATEGORY, "bloodDecalLifetime", ticks).set(ticks);
            }
            decalTicks = ticks;
            distance = config.getInt("maxEffectRenderingDistance", CATEGORY, 64, 1, DISTANCE_LIMIT, "Maximum distance in blocks for execution effects.");
            nonBiologicalTypes = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(config.get(CATEGORY, "nonBiologicalEntityTypes",
                    new String[0], "Additional entities that produce no blood or debris. Use vanilla entity names or Forge names such as modid:entityName.").getStringList())));
        }
    }
}
