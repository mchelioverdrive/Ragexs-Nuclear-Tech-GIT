package com.hbm.config;

import com.hbm.util.ShadyUtil;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SpecialJudgmentAccountsTest {
    @Test
    public void defaultsMatchArchivedAssignmentsByUuidOrUsername() {
        String[] names = SpecialJudgmentAccounts.defaultNames();
        String[] ids = SpecialJudgmentAccounts.defaultIds();
        assertEquals(32, new HashSet<>(Arrays.asList(names)).size());
        assertEquals(32, new HashSet<>(Arrays.asList(ids)).size());
        SpecialJudgmentAccounts defaults = new SpecialJudgmentAccounts(names, ids);
        assertTrue(defaults.matches(UUID.fromString(ShadyUtil.Doctor17PH), "Renamed"));
        assertTrue(defaults.matches(null, "mUsTaNg_RuDoLf"));
        assertTrue(defaults.matches(UUID.fromString(ShadyUtil.Barnaby99_x), null));
        assertFalse(defaults.matches(UUID.fromString(ShadyUtil.the_NCR), "the_NCR"));
        assertFalse(defaults.matches(null, "Player123"));
    }

    @Test
    public void configuredAccountsCanUseEitherIdentity() {
        UUID listed = UUID.fromString("00000000-0000-4000-8000-000000000001");
        SpecialJudgmentAccounts accounts = new SpecialJudgmentAccounts(
                new String[] {" CustomPlayer "}, new String[] {" " + listed + " ", "1-1-1-1-1", "invalid"});
        assertTrue(accounts.matches(listed, "NewName"));
        assertTrue(accounts.matches(null, "customPLAYER"));
        assertFalse(accounts.matches(UUID.fromString("00000001-0001-0001-0001-000000000001"), null));
        assertFalse(accounts.matches(null, "NewName"));
    }

    @Test
    public void bobcatQualifiesWithoutCapeLists() {
        SpecialJudgmentAccounts accounts = new SpecialJudgmentAccounts(new String[0], new String[0]);
        assertTrue(accounts.matches(UUID.fromString(ShadyUtil.HbMinecraft), "Renamed"));
        assertTrue(accounts.matches(null, "hbminecraft"));
        assertFalse(accounts.matches(null, "HbMinecraft2"));
    }
}
