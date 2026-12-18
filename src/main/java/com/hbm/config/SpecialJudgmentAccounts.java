package com.hbm.config;

import com.hbm.util.ShadyUtil;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** The explicit cape assignments from HBM's archived RenderAccessoryUtility and ShadyUtil. */
final class SpecialJudgmentAccounts {
    private static final String BOBCAT_NAME = "HbMinecraft";
    private static final UUID BOBCAT_ID = UUID.fromString(ShadyUtil.HbMinecraft);
    private static final String[][] CAPE_ACCOUNTS = {
            {BOBCAT_NAME, ShadyUtil.HbMinecraft},
            {"Drillgon", ShadyUtil.Drillgon},
            {"Dafnik", ShadyUtil.Dafnik},
            {"LPkukin", ShadyUtil.LPkukin},
            {"LordVertice", ShadyUtil.LordVertice},
            {"CodeRed_", ShadyUtil.CodeRed_},
            {"dxmaster769", ShadyUtil.dxmaster769},
            {"Dr_Nostalgia", ShadyUtil.Dr_Nostalgia},
            {"Samino2", ShadyUtil.Samino2},
            {"Hoboy03new", ShadyUtil.Hoboy03new},
            {"Dragon59MC", ShadyUtil.Dragon59MC},
            {"Steelcourage", ShadyUtil.Steelcourage},
            {"ZippySqrl", ShadyUtil.ZippySqrl},
            {"Schrabby", ShadyUtil.Schrabby},
            {"SweatySwiggs", ShadyUtil.SweatySwiggs},
            {"Doctor17", ShadyUtil.Doctor17},
            {"Doctor17PH", ShadyUtil.Doctor17PH},
            {"ShimmeringBlaze", ShadyUtil.ShimmeringBlaze},
            {"FifeMiner", ShadyUtil.FifeMiner},
            {"lag_add", ShadyUtil.lag_add},
            {"Tankish", ShadyUtil.Tankish},
            {"FrizzleFrazzle", ShadyUtil.FrizzleFrazzle},
            {"Barnaby99_x", ShadyUtil.Barnaby99_x},
            {"Ma118", ShadyUtil.Ma118},
            {"Adam29Adam29", ShadyUtil.Adam29Adam29},
            {"Alcater", ShadyUtil.Alcater},
            {"ege444", ShadyUtil.ege444},
            {"DUODEC_", ShadyUtil.DUODEC_},
            {"MellowRPG8", "99b9efa5-8c38-4b22-86c2-baf97789d2fb"},
            {"mustang_rudolf", "06ab7c03-55ce-43f8-9d3c-2850e3c652de"},
            {"JMF781", "5bf069bc-5b46-4179-aafe-35c0a07dee8b"},
            {"kakseao", "ccd9aa1c-26b9-4dde-8f37-b96f8d99de22"}
    };

    private final Set<UUID> ids = new HashSet<>();
    private final Set<String> names = new HashSet<>();

    SpecialJudgmentAccounts(String[] usernames, String[] uuids) {
        for(String entry : usernames) {
            String name = entry.trim();
            if(!name.isEmpty()) names.add(name.toLowerCase(Locale.ROOT));
        }
        for(String entry : uuids) {
            String value = entry.trim();
            try {
                UUID id = UUID.fromString(value);
                if(id.toString().equalsIgnoreCase(value)) ids.add(id);
            } catch(IllegalArgumentException ignored) {
                // A malformed entry cannot match an account.
            }
        }
    }

    static String[] defaultNames() {
        return Arrays.stream(CAPE_ACCOUNTS).map(account -> account[0]).toArray(String[]::new);
    }

    static String[] defaultIds() {
        return Arrays.stream(CAPE_ACCOUNTS).map(account -> account[1]).toArray(String[]::new);
    }

    boolean matches(UUID id, String name) {
        return BOBCAT_ID.equals(id) || ids.contains(id)
                || name != null && (BOBCAT_NAME.equalsIgnoreCase(name) || names.contains(name.toLowerCase(Locale.ROOT)));
    }

    boolean containsUuid(UUID id) {
        return ids.contains(id);
    }
}
