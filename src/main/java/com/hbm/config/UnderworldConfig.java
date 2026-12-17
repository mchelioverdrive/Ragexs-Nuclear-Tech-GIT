package com.hbm.config;

import net.minecraftforge.common.config.Configuration;

import java.util.UUID;

public final class UnderworldConfig {
    public static boolean enabled = true, transport = true, atmosphere = true, gore = true;
    public static boolean disease = true, requireEscape = true, specialJudgment = true;
    public static boolean clearInventoryOnEntry = true, clearInventoryOnEscape = true;
    public static boolean clearExperienceOnEntry = true, clearExperienceOnEscape = true;
    public static boolean greedPunishment = true, generateGreedDeposits = true;
    public static int greedDepositDensity = 60, greedWarningCooldown = 60;
    public static int dimension = -39, executions = 100;
    public static int biomeBaseID = 96, structureDensity = 60, spawnRate = 40, populationLimit = 14, simulationDistance = 48;
    public static int petrifyRange = 18, petrifyDuration = 100, hazardInterval = 10, particleDensity = 65, ambientInterval = 180;
    public static int progressionDifficulty = 1;
    public static float bossHealth = 1, bossDamage = 1, environmentalDamage = 1, windIntensity = 1, temperatureSeverity = 1;
    public static final int[] circleSizes = {384, 384, 384, 384, 384, 384, 384, 384, 384};
    private static SpecialJudgmentAccounts specialAccounts =
            new SpecialJudgmentAccounts(SpecialJudgmentAccounts.defaultNames(), SpecialJudgmentAccounts.defaultIds());

    private UnderworldConfig() { }

    public static boolean receivesSpecialJudgment(UUID id, String username) {
        return specialJudgment && specialAccounts.matches(id, username);
    }

    public static void loadFromConfig(Configuration config) {
        String category = "underworld";
        config.setCategoryComment(category, "The nine circles of the Underworld. Restart after changing these values.");
        enabled = config.getBoolean("enabled", category, true, "Register the Underworld dimension. Return players before disabling it.");
        dimension = config.getInt("dimensionID", category, -39, -4096, 4096,
                "An unused Forge dimension ID. Keep this ID consistent between server and clients and across saves.");
        executions = config.getInt("executionThreshold", category, 100, 1, Integer.MAX_VALUE,
                "Cumulative villager executions required for Underworld transport after death.");
        transport = config.getBoolean("transportOnDeath", category, true,
                "Send players who meet the execution threshold to Acheron after normal respawn. Special judgment has its own toggle.");
        specialJudgment = config.getBoolean("specialJudgment", category, true,
                "Send HbMinecraft and listed accounts straight to Judecca upon respawn after a death outside the Underworld.");
        clearInventoryOnEntry = config.getBoolean("clearInventoryOnEntry", category, true,
                "Destroy carried items, armor, and cursor contents after entering the Underworld.");
        clearInventoryOnEscape = config.getBoolean("clearInventoryOnEscape", category, true,
                "Destroy carried items, armor, and cursor contents after departing the Underworld.");
        clearExperienceOnEntry = config.getBoolean("clearExperienceOnEntry", category, true,
                "Remove player levels and experience after entering the Underworld.");
        clearExperienceOnEscape = config.getBoolean("clearExperienceOnEscape", category, true,
                "Remove player levels and experience after departing the Underworld.");
        greedPunishment = config.getBoolean("greedPunishment", category, true,
                "Bind players who take the designated wealth of Circle 4 until they return it.");
        generateGreedDeposits = config.getBoolean("generateGreedDeposits", category, true,
                "Generate designated gold deposits in Circle 4.");
        greedDepositDensity = config.getInt("greedDepositDensity", category, 60, 0, 100,
                "Percentage of optional designated gold deposit sites used in Circle 4.");
        greedWarningCooldown = config.getInt("greedWarningCooldown", category, 60, 0, 1200,
                "Minimum number of ticks between repeated warnings that greed blocks a passage.");
        specialAccounts = new SpecialJudgmentAccounts(
                config.get(category, "specialJudgmentUsernames", SpecialJudgmentAccounts.defaultNames(),
                        "Case-insensitive account names for special judgment. HbMinecraft also qualifies independently.").getStringList(),
                config.get(category, "specialJudgmentUUIDs", SpecialJudgmentAccounts.defaultIds(),
                        "Account UUIDs for special judgment, checked before username fallbacks. Use canonical dashed UUIDs.").getStringList());
        atmosphere = config.getBoolean("atmosphere", category, true,
                "Enable local fog, ambient sounds and ferryman messages. Use the same setting on clients for fog.");
        biomeBaseID = config.getInt("biomeBaseID", category, 96, 40, 245,
                "First of ten consecutive unused biome IDs (the nine circles and Dis). Keep consistent across clients and existing saves.");
        for(int i = 0; i < circleSizes.length; i++) {
            circleSizes[i] = config.getInt("circle" + (i + 1) + "Width", category, 384, 192, 768,
                    "Cavern width in blocks. Changes affect new terrain; route and checkpoint coordinates stay fixed.");
        }
        structureDensity = config.getInt("structureDensity", category, 60, 0, 100, "Percentage of optional landmarks to generate.");
        spawnRate = config.getInt("spawnRate", category, 40, 0, 100, "Percent chance of an ambient population spawn per active player and second.");
        populationLimit = config.getInt("populationLimit", category, 14, 0, 64, "Maximum ambient population near each player.");
        simulationDistance = config.getInt("simulationDistance", category, 48, 16, 96, "Underworld creature simulation distance in blocks.");
        bossHealth = config.getFloat("bossHealthMultiplier", category, 1, 0.1F, 5, "Named guardian health multiplier.");
        bossDamage = config.getFloat("bossDamageMultiplier", category, 1, 0, 5, "Named guardian attack damage multiplier.");
        environmentalDamage = config.getFloat("environmentalDamageMultiplier", category, 1, 0, 5, "Environment damage multiplier.");
        windIntensity = config.getFloat("windIntensity", category, 1, 0, 3, "Magnitude of environmental wind forces.");
        temperatureSeverity = config.getFloat("temperatureSeverity", category, 1, 0, 3, "Intensity of regional heat and cold exposure.");
        disease = config.getBoolean("environmentalDisease", category, true, "Enable exposure to the fictional Falsifiers' affliction. It cannot spread by contact.");
        gore = config.getBoolean("gore", category, true, "Show fictional injury effects in the Underworld.");
        particleDensity = config.getInt("particleDensity", category, 65, 0, 100, "Percentage of Underworld environmental and creature particles.");
        ambientInterval = config.getInt("ambientInterval", category, 180, 20, 2400, "Ticks between local environmental sound selections.");
        hazardInterval = config.getInt("hazardInterval", category, 10, 5, 40, "Ticks between server-side exposure updates.");
        petrifyRange = config.getInt("petrificationRange", category, 18, 2, 32, "Maximum distance to Medusa's gaze.");
        petrifyDuration = config.getInt("petrificationDuration", category, 100, 10, 600, "Petrification effect duration in ticks.");
        progressionDifficulty = config.getInt("progressionDifficulty", category, 1, 0, 2,
                "0 skips guardian trials, 1 accepts combat, stealth, or endurance, 2 accepts combat or stealth and requires visits to all nine circles.");
        requireEscape = config.getBoolean("requireLuciferEscape", category, true, "Require the passage beneath Lucifer; when false the legacy altar also permits escape.");
    }
}
