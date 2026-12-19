package com.hbm.config;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Set;
import com.hbm.blocks.machine.BlockRestraintDevice.Kind;
import net.minecraftforge.common.config.Configuration;

/** Gameplay values only; simplified ketamine sedation and potassium chloride damage over time. */
public final class RestraintConfig {
    static final String CATEGORY = "27_restraints";
    public static boolean enabled = true, players = false, devices = true;
    public static int interactionTicks = 40;
    public static int sedationTicks = 1200, onsetTicks = 60, recoveryTicks = 200;
    public static int injectionTicks = 200, bullMaxTemperature = 600, bullSafeTemperature = 60;
    public static float bladeDamage = 10000F, electricDamage = 12F, bullDamage = 2F, injectionDamage = 4F;
    public static long chairQuantaPerTick = 2000L;
    public static final Set<String> humanoids = new HashSet<String>(), excluded = new HashSet<String>();
    public static volatile TaserValues taser = new TaserValues(new Configuration());
    private static final EnumMap<Kind, Boolean> deviceEnabled = new EnumMap<>(Kind.class);
    private static final EnumMap<Kind, Float> deviceDamage = new EnumMap<>(Kind.class);

    public static boolean deviceEnabled(Kind kind) {
        return enabled && devices && deviceEnabled.getOrDefault(kind, true);
    }

    public static float deviceDamage(Kind kind) {
        return deviceDamage.getOrDefault(kind, kind.defaultDamage);
    }

    private RestraintConfig() { }

    public static void loadFromConfig(Configuration c) {
        String category = CATEGORY;
        c.setCategoryComment(category, "Restraints, taser incapacitation, simplified ketamine sedation and terminal injection. Durations are simulation ticks (20/second). Taser values support /rntconfig reload. Other values require a restart.");
        taser = new TaserValues(c);
        enabled = c.get(category, "enabled", true).getBoolean(true);
        players = c.get(category, "allowPlayerRestraint", false, "Explicitly opt in to player restraint, sedation and device captivity.").getBoolean(false);
        devices = c.get(category, "enableDevices", true).getBoolean(true);
        interactionTicks = c.getInt("interactionTicks", category, 40, 1, 1200,
                "Continuous use time for direct entity restraint interactions.");
        for(Kind kind : Kind.values()) {
            if(!kind.isExpansion() && kind != Kind.BULL) continue;
            String id = kind == Kind.BULL ? "brazen_bull" : kind.registryName;
            deviceEnabled.put(kind, c.get(category, id + "Enabled", true,
                    "Allow this execution device to capture or activate.").getBoolean(true));
            if(kind.defaultDamage > 0) {
                String description = kind == Kind.BOILING_CAULDRON ? "Multiplier for direct fluid-contact damage."
                        : kind == Kind.ROMAN_CANDLE ? "Duration of each vanilla ignition refresh, in seconds."
                        : "Damage per hit or per second for sustained devices.";
                int maximum = kind == Kind.ROMAN_CANDLE ? 10 : 1000000;
                deviceDamage.put(kind, c.getFloat(id + (kind == Kind.ROMAN_CANDLE ? "FireSeconds" : "Damage"),
                        category, kind.defaultDamage, 0, maximum, description + " Zero disables this effect."));
            }
        }
        sedationTicks = c.getInt("sedationTicks", category, 1200, 20, 72000, "Unconscious duration after onset.");
        onsetTicks = c.getInt("sedationOnsetTicks", category, 60, 1, 1200, "Slowing before unconsciousness.");
        recoveryTicks = c.getInt("sedationRecoveryTicks", category, 200, 20, 72000, "Slowing, weakness and immunity to further ketamine during recovery.");
        injectionTicks = c.getInt("injectionEffectTicks", category, 200, 40, 72000, "Potassium chloride damage-over-time duration; damage occurs every 20 loaded ticks.");
        bladeDamage = c.getFloat("guillotineDamage", category, 10000F, 0F, 1000000F, "Damage on blade impact.");
        electricDamage = c.getFloat("chairDamage", category, 12F, 0F, 10000F, "Electrical damage per second to the captive only.");
        bullDamage = c.getFloat("bullDamage", category, 2F, 0F, 10000F, "Fire damage per second per 100 degrees above ambient.");
        injectionDamage = c.getFloat("injectionDamage", category, 4F, 0F, 10000F, "Constant damage every 20 loaded ticks; zero disables damage. No final burst.");
        chairQuantaPerTick = c.getInt("chairQuantaPerTick", category, 2000, 1, 1000000, "Half-joule quanta/tick drawn from RNT power; capacity holds 100 ticks.");
        bullMaxTemperature = c.getInt("bullMaxTemperature", category, 600, 100, 2000, "Maximum gameplay temperature.");
        bullSafeTemperature = c.getInt("bullSafeTemperature", category, 60, 20, 99, "Hatch cannot open above this temperature.");
        humanoids.clear();
        humanoids.addAll(Arrays.asList(c.get(category, "additionalHumanoidTypes", new String[0], "Entity registry names for other bipedal mobs. Zombie/skeleton/villager subclasses and tall, narrow EntityCreature shapes are detected automatically; creepers and blazes are excluded from shape detection. Size and boss exclusions always apply.").getStringList()));
        excluded.clear();
        excluded.addAll(Arrays.asList(c.get(category, "excludedEntityTypes", new String[0], "Entity registry names to exclude, in addition to bosses and oversized entities.").getStringList()));
    }

    public static final class TaserValues {
        public final boolean enabled, players, hostile, passive, bosses;
        public final int duration, cooldown, capacity;
        public final float damage;

        public TaserValues(Configuration c) {
            enabled = c.get(CATEGORY, "enableTaser", true, "Allow firing the taser and applying its stun.").getBoolean(true);
            duration = c.getInt("taserDurationTicks", CATEGORY, 100, 1, 1200, "Duration of a successful taser stun.");
            cooldown = c.getInt("taserCooldownTicks", CATEGORY, 40, 1, 1200, "Cooldown shared by all tasers used by the same player.");
            capacity = c.getInt("taserMaxActivations", CATEGORY, 16, 1, 1024, "Maximum full discharges stored in one taser.");
            double configuredDamage = c.get(CATEGORY, "taserDamage", 1D, "Damage in HP per accepted discharge. Zero applies only the stun.", 0D, 100D).getDouble(1D);
            damage = Double.isFinite(configuredDamage) ? (float) Math.max(0D, Math.min(100D, configuredDamage)) : 1F;
            players = c.get(CATEGORY, "taserAllowPlayers", true, "Allow player stuns where PvP is permitted.").getBoolean(true);
            hostile = c.get(CATEGORY, "taserAllowHostileMobs", true, "Allow the taser to stun compatible hostile mobs.").getBoolean(true);
            passive = c.get(CATEGORY, "taserAllowPassiveMobs", true, "Allow non-hostile living mobs, including villagers.").getBoolean(true);
            bosses = c.get(CATEGORY, "taserAllowBosses", false, "Allow compatible bosses. Mechanical entities and bosses with independent movement remain excluded.").getBoolean(false);
        }
    }
}
