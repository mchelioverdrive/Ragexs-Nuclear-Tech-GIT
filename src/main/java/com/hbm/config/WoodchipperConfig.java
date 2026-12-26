package com.hbm.config;

import net.minecraftforge.common.config.Configuration;

public final class WoodchipperConfig {
    public static final int MAX_FRAGMENT_TICKS = 600;
    private static final String CATEGORY = CommonConfig.CATEGORY_MACHINES;
    public static volatile Values settings = new Values(new Configuration());

    private WoodchipperConfig() {}

    public static final class Values {
        public final boolean enabled, entities, players, bosses, particles;
        public final int durationTicks, energyPerTick, maxParticles, fragmentTicks;
        public final float damage, goreIntensity;
        public final String villagerFleshItem;

        public Values(Configuration config) {
            enabled = config.get(CATEGORY, "enableWoodchipper", true,
                    "Allow placed woodchippers to operate. Block and recipe registrations are retained.").getBoolean(true);
            durationTicks = config.getInt("woodchipperDurationTicks", CATEGORY, 20, 1, 1200,
                    "Powered ticks to process one material item.");
            energyPerTick = config.getInt("woodchipperEnergyPerTick", CATEGORY, 100, 1, 10000,
                    "Energy per working tick in legacy HE (one half-joule quantum per HE).");
            entities = config.get(CATEGORY, "woodchipperEntityProcessing", true,
                    "Allow woodchipper occupants when restraint devices are enabled.").getBoolean(true);
            players = config.get(CATEGORY, "woodchipperAllowPlayers", true,
                    "Allow player occupants when the shared player restraint setting also allows them.").getBoolean(true);
            bosses = config.get(CATEGORY, "woodchipperAllowBosses", false,
                    "Allow boss occupants that fit and meet the shared restraint and capture rules.").getBoolean(false);
            particles = config.get(CATEGORY, "woodchipperProcessingParticles", true,
                    "Show wood chips and occupant processing effects.").getBoolean(true);
            villagerFleshItem = config.getString("woodchipperVillagerFleshItem", CATEGORY, "hbm:item.flesh",
                    "Registered raw flesh item (modid:item) for villager processing. Missing items fall back to RTM Flesh.").trim();
            float intensity = config.getFloat("woodchipperGoreIntensity", CATEGORY, 1F, 0F, 4F,
                    "Scale occupant blood, debris and decals. Zero disables gore. Shared execution effect settings still apply.");
            goreIntensity = Float.isFinite(intensity) ? intensity : 1F;
            boolean migrate = ExecutionEffectsConfig.migrateDefaults(config, CATEGORY, "woodchipperEffectDefaultsUpdated");
            maxParticles = ExecutionEffectsConfig.effectLimit(config, CATEGORY, "woodchipperMaxParticlesPerEvent",
                    ExecutionEffectsConfig.PARTICLE_LIMIT, 64, migrate,
                    "Maximum particles per occupant burst, including limb fragments. The shared execution limit also applies.");
            fragmentTicks = config.getInt("woodchipperFragmentLifetime", CATEGORY, 100, 1, MAX_FRAGMENT_TICKS,
                    "Lifetime of detached body parts in client ticks.");
            double configuredDamage = config.get(CATEGORY, "woodchipperEntityDamage", 6D,
                    "Damage in health points per strike. Animals take 14 to 28 powered ticks per strike depending on size.", 0D, 100D).getDouble(6D);
            damage = Double.isFinite(configuredDamage) ? (float) Math.max(0D, Math.min(100D, configuredDamage)) : 6F;
        }
    }
}
