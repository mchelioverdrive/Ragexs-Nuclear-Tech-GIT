package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.extprop.HbmPlayerProps;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;

import java.util.function.Predicate;

/** Server-owned passage permissions, judgment, and safe checkpoints for the shared dimension. */
public final class UnderworldProgress {
    private static final UnderworldRegion[] ROUTE = {
            UnderworldRegion.LIMBO, UnderworldRegion.LUST, UnderworldRegion.GLUTTONY, UnderworldRegion.GREED,
            UnderworldRegion.WRATH, UnderworldRegion.DIS, UnderworldRegion.HERESY, UnderworldRegion.VIOLENCE_OUTER,
            UnderworldRegion.VIOLENCE_MIDDLE, UnderworldRegion.VIOLENCE_INNER,
            UnderworldRegion.BOLGIA_1, UnderworldRegion.BOLGIA_2, UnderworldRegion.BOLGIA_3, UnderworldRegion.BOLGIA_4,
            UnderworldRegion.BOLGIA_5, UnderworldRegion.BOLGIA_6, UnderworldRegion.BOLGIA_7, UnderworldRegion.BOLGIA_8,
            UnderworldRegion.BOLGIA_9, UnderworldRegion.BOLGIA_10, UnderworldRegion.CAINA, UnderworldRegion.ANTENORA,
            UnderworldRegion.PTOLOMEA, UnderworldRegion.JUDECCA
    };
    private static final int ALL_CIRCLES = (1 << 9) - 1;
    private static final int CERBERUS = 1, PLUTUS = 2, MINOTAUR = 4, DIS = 8, MALACODA = 16, LUCIFER = 32;
    private static final int TRIAL_TICKS = 160;
    private static final ChunkCoordinates LUCIFER_CENTER = UnderworldRegion.locate("lucifer");
    private static final JudgmentRule[] SENTENCES = {
            new JudgmentRule(player -> ExecutionLedger.count(player) >= UnderworldConfig.executions, UnderworldRegion.VIOLENCE_OUTER)
    };

    private UnderworldProgress() { }

    private static final class JudgmentRule {
        final Predicate<EntityPlayerMP> applies;
        final UnderworldRegion destination;

        JudgmentRule(Predicate<EntityPlayerMP> applies, UnderworldRegion destination) {
            this.applies = applies;
            this.destination = destination;
        }
    }

    public static final class State {
        private int opened, visited, trials, defeated;
        private int pendingTicks, trialTicks;
        private boolean initialized, crossedAcheron, crossedStyx, judged, escaped, specialJudgment;
        private UnderworldRegion checkpoint = UnderworldRegion.LEGACY;
        private UnderworldRegion pendingSentence, transit, transitOrigin;
        private UnderworldRegion trialRegion;
        private boolean adminAccess;
        boolean exiting;
        int ferry;

        public NBTTagCompound save() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setBoolean("initialized", initialized);
            tag.setBoolean("acheron", crossedAcheron);
            tag.setBoolean("styx", crossedStyx);
            tag.setBoolean("judged", judged);
            tag.setBoolean("escaped", escaped);
            tag.setBoolean("specialJudgment", specialJudgment);
            tag.setBoolean("adminAccess", adminAccess);
            tag.setInteger("opened", opened);
            tag.setInteger("visited", visited);
            tag.setInteger("defeated", defeated);
            tag.setInteger("trials", trials);
            tag.setInteger("ferry", ferry);
            tag.setInteger("judgmentTicks", pendingTicks);
            tag.setString("checkpoint", checkpoint.name());
            if(pendingSentence != null) tag.setString("sentence", pendingSentence.name());
            if(transit != null) tag.setString("transit", transit.name());
            if(transitOrigin != null) tag.setString("transitOrigin", transitOrigin.name());
            return tag;
        }

        public void load(NBTTagCompound tag) {
            initialized = tag.getBoolean("initialized");
            crossedAcheron = tag.getBoolean("acheron");
            crossedStyx = tag.getBoolean("styx");
            judged = tag.getBoolean("judged");
            escaped = tag.getBoolean("escaped");
            specialJudgment = tag.getBoolean("specialJudgment");
            adminAccess = tag.getBoolean("adminAccess");
            opened = tag.getInteger("opened");
            visited = tag.getInteger("visited");
            defeated = tag.getInteger("defeated");
            trials = tag.getInteger("trials");
            ferry = Math.max(0, Math.min(2, tag.getInteger("ferry")));
            pendingTicks = Math.max(0, Math.min(80, tag.getInteger("judgmentTicks")));
            checkpoint = region(tag.getString("checkpoint"), UnderworldRegion.LEGACY);
            pendingSentence = region(tag.getString("sentence"), null);
            transit = region(tag.getString("transit"), null);
            transitOrigin = region(tag.getString("transitOrigin"), null);
            trialTicks = 0;
            trialRegion = null;
        }

        private static UnderworldRegion region(String name, UnderworldRegion fallback) {
            if(name.isEmpty()) return fallback;
            try { return UnderworldRegion.valueOf(name); }
            catch(IllegalArgumentException ignored) { return fallback; }
        }
    }

    static State state(EntityPlayerMP player) {
        return HbmPlayerProps.getData(player).underworldProgress;
    }

    static UnderworldRegion current(EntityPlayerMP player) {
        return UnderworldRegion.at(MathHelper.floor_double(player.posX), MathHelper.floor_double(player.posZ));
    }

    static void sentence(EntityPlayerMP player) {
        State state = beginSentence(player);
        state.checkpoint = UnderworldRegion.LEGACY;
        state.crossedAcheron = false;
        state.specialJudgment = false;
        message(player, "underworld.arrival");
        message(player, "underworld.route");
    }

    static void specialSentence(EntityPlayerMP player, WorldServer world) {
        State state = beginSentence(player);
        state.specialJudgment = true;
        state.checkpoint = UnderworldRegion.JUDECCA;
        state.trials &= ~LUCIFER;
        unlock(state, state.checkpoint);
        state.visited |= 1 << (state.checkpoint.circle - 1);
        UnderworldEvents.land(player, world, specialArrival());
        player.playerNetServerHandler.sendPacket(new S29PacketSoundEffect("hbm:underworld.special_judgment",
                player.posX, player.posY, player.posZ, 1F, 1F));
        message(player, "underworld.special_judgment");
    }

    private static State beginSentence(EntityPlayerMP player) {
        State state = state(player);
        if(state.escaped) state.load(new NBTTagCompound());
        state.initialized = true;
        state.adminAccess = false;
        state.ferry = 0;
        state.transit = state.transitOrigin = null;
        state.pendingSentence = null;
        state.pendingTicks = 0;
        return state;
    }

    private static ChunkCoordinates specialArrival() {
        int x = LUCIFER_CENTER.posX - 11;
        return new ChunkCoordinates(x, UnderworldRegion.floorOfRoad(x) + 1, LUCIFER_CENTER.posZ);
    }

    static void reset(EntityPlayerMP player) {
        state(player).load(new NBTTagCompound());
        HbmPlayerProps props = HbmPlayerProps.getData(player);
        props.underworldFerryPassage = false;
        props.underworldSpecialSentence = props.underworldSentence = false;
        props.underworldLanding = 0;
        if(UnderworldEvents.inside(player.worldObj)) {
            state(player).initialized = true;
            UnderworldEvents.land(player, player.getServerForPlayer(), UnderworldRegion.locate("acheron"));
        }
    }

    static void adminEnter(EntityPlayerMP player, WorldServer world, UnderworldRegion region) {
        State state = state(player);
        state.initialized = true;
        state.adminAccess = player.canCommandSenderUseCommand(2, "underworld");
        state.ferry = 0;
        HbmPlayerProps.getData(player).underworldFerryPassage = false;
        state.transit = state.transitOrigin = null;
        state.pendingSentence = null;
        state.pendingTicks = 0;
        state.checkpoint = region;
        UnderworldEvents.land(player, world, region == UnderworldRegion.LEGACY ? UnderworldRegion.locate("acheron") : region.arrival());
    }

    static void respawn(EntityPlayerMP player) {
        respawn(player, player.getServerForPlayer());
    }

    static void respawn(EntityPlayerMP player, WorldServer world) {
        State state = state(player);
        HbmPlayerProps.getData(player).underworldFerryPassage = false;
        state.ferry = 0;
        state.transit = state.transitOrigin = null;
        state.trialTicks = 0;
        ChunkCoordinates arrival = state.checkpoint == UnderworldRegion.LEGACY
                ? UnderworldRegion.locate(state.crossedAcheron ? "acheron_landing" : "acheron") : state.checkpoint.arrival();
        if(state.specialJudgment && state.checkpoint == UnderworldRegion.JUDECCA) arrival = specialArrival();
        UnderworldEvents.land(player, world, arrival);
    }

    static void leave(EntityPlayerMP player, boolean escaped) {
        State state = state(player);
        state.escaped |= escaped;
        state.adminAccess = false;
        state.ferry = 0;
        state.transit = state.transitOrigin = null;
        state.pendingSentence = null;
        state.pendingTicks = 0;
    }

    static void arrivedByFerry(EntityPlayerMP player, UnderworldFerry.Route route) {
        State state = state(player);
        if(route == UnderworldFerry.Route.ACHERON) {
            state.crossedAcheron = true;
            unlock(state, UnderworldRegion.LIMBO);
            message(player, "underworld.acheron.crossed");
        } else {
            state.crossedStyx = true;
            unlock(state, UnderworldRegion.DIS);
            message(player, "underworld.styx.crossed");
        }
    }

    public static boolean authorized(EntityPlayerMP player, UnderworldRegion region) {
        State state = state(player);
        return region == UnderworldRegion.LEGACY || canBypass(player, state) || (state.opened & bit(region)) != 0;
    }

    static boolean authorizedDisGate(EntityPlayerMP player) {
        State state = state(player);
        return (state.trials & DIS) != 0 || canBypass(player, state);
    }

    private static boolean canBypass(EntityPlayerMP player, State state) {
        return state.adminAccess && player.canCommandSenderUseCommand(2, "underworld");
    }

    private static int bit(UnderworldRegion region) {
        for(int i = 0; i < ROUTE.length; ++i) if(ROUTE[i] == region) return 1 << i;
        return 0;
    }

    private static UnderworldRegion next(UnderworldRegion region) {
        for(int i = 0; i < ROUTE.length - 1; ++i) if(ROUTE[i] == region) return ROUTE[i + 1];
        return null;
    }

    private static void unlock(State state, UnderworldRegion region) { state.opened |= bit(region); }

    private static void enter(EntityPlayerMP player, State state, UnderworldRegion region) {
        unlock(state, region);
        state.checkpoint = region;
        if(region.circle > 0) state.visited |= 1 << (region.circle - 1);
        UnderworldEvents.land(player, player.getServerForPlayer(), region.arrival());
    }

    static void tick(EntityPlayerMP player) {
        State state = state(player);
        UnderworldRegion region = current(player);
        if(!state.initialized) {
            state.initialized = true;
            // Pre-expansion saves only stored ferry-in-flight, so keep visitors already beyond the landing.
            if(player.posX >= UnderworldTerrain.ACHERON_EAST && region == UnderworldRegion.LEGACY) {
                state.crossedAcheron = true;
                unlock(state, UnderworldRegion.LIMBO);
            }
        }
        if(state.transit != null) {
            if(player.ridingEntity instanceof UnderworldCreature && ((UnderworldCreature) player.ridingEntity).inPassage()) return;
            UnderworldRegion origin = state.transitOrigin;
            state.transit = state.transitOrigin = null;
            if(origin != null) enter(player, state, origin);
            return;
        }
        if(player.ridingEntity instanceof UnderworldFerry) return;
        if(region == UnderworldRegion.LEGACY && !UnderworldRegion.isLegacyTerritory(MathHelper.floor_double(player.posX))) {
            respawn(player);
            return;
        }
        if(!canBypass(player, state) && region == UnderworldRegion.LEGACY && !state.crossedAcheron
                && player.posX >= UnderworldTerrain.ACHERON_EAST) {
            respawn(player);
            return;
        }
        if(!authorized(player, region)) {
            message(player, "underworld.barred");
            respawn(player);
            return;
        }
        if(region != UnderworldRegion.LEGACY) {
            if(region.circle > 0 && !canBypass(player, state)) state.visited |= 1 << (region.circle - 1);
            state.checkpoint = region;
        }
        if(state.pendingSentence != null && state.pendingTicks > 0 && --state.pendingTicks == 0) {
            UnderworldRegion destination = state.pendingSentence;
            state.pendingSentence = null;
            state.judged = true;
            unlock(state, UnderworldRegion.LUST);
            message(player, "underworld.judgment.done", destination.name);
            enter(player, state, destination);
            return;
        }
        // The angel opens a real portcullis. Authorization remains per player even while it is visibly open.
        if(region == UnderworldRegion.DIS && !authorizedDisGate(player)
                && UnderworldRegion.beyondDisGate(player.posX)) {
            enter(player, state, UnderworldRegion.DIS);
            return;
        }
        if(region == UnderworldRegion.JUDECCA && (state.trials & LUCIFER) == 0
                && player.getDistanceSq(LUCIFER_CENTER.posX + 0.5, LUCIFER_CENTER.posY, LUCIFER_CENTER.posZ + 0.5) <= 14 * 14)
            reachLucifer(player, state);
        trackTrial(player, state, region);
    }

    private static void trackTrial(EntityPlayerMP player, State state, UnderworldRegion region) {
        if(state.trialRegion != region) {
            state.trialRegion = region;
            state.trialTicks = 0;
        }
        int test = trial(region);
        if(test == 0 || (state.trials & test) != 0 || canBypass(player, state)) return;
        String landmark = test == CERBERUS ? "cerberus" : test == PLUTUS ? "plutus" : test == MINOTAUR ? "minotaur" : "malacoda";
        ChunkCoordinates arena = UnderworldRegion.locate(landmark);
        if(arena == null && test == MALACODA) arena = UnderworldRegion.BOLGIA_5.arrival();
        if(arena == null || player.getDistanceSq(arena.posX + 0.5, arena.posY, arena.posZ + 0.5) > 26 * 26) return;
        if(player.getDistanceSq(arena.posX + 0.5, arena.posY, arena.posZ + 0.5) < 9) return;
        if(++state.trialTicks >= TRIAL_TICKS) state.trials |= test;
    }

    private static int trial(UnderworldRegion region) {
        switch(region) {
            case GLUTTONY: return CERBERUS;
            case GREED: return PLUTUS;
            case VIOLENCE_OUTER: return MINOTAUR;
            case BOLGIA_5: return MALACODA;
            default: return 0;
        }
    }

    private static boolean overcame(State state, int guardian) {
        if(guardian == 0 || UnderworldConfig.progressionDifficulty == 0) return true;
        int evidence = state.defeated;
        if(UnderworldConfig.progressionDifficulty == 1) evidence |= state.trials;
        return (evidence & guardian) != 0;
    }

    static boolean useBlock(EntityPlayerMP player, int x, int y, int z) {
        State state = state(player);
        UnderworldRegion region = current(player);
        if(region == UnderworldRegion.LEGACY) {
            if(!clicked(x, y, z, UnderworldRegion.locate("acheron_gate"))) return false;
            if(state.crossedAcheron || canBypass(player, state)) enter(player, state, UnderworldRegion.LIMBO);
            else message(player, "underworld.need.charon");
            return true;
        }
        if(player.isSneaking() && clicked(x, y, z, region.arrival()) && region != UnderworldRegion.LIMBO) {
            if((state.opened & bit(UnderworldRegion.LIMBO)) != 0) enter(player, state, UnderworldRegion.LIMBO);
            return true;
        }
        if(region == UnderworldRegion.JUDECCA && clicked(x, y, z, UnderworldRegion.locate("escape"))) {
            if((state.trials & LUCIFER) == 0) message(player, "underworld.need.lucifer");
            else if(UnderworldConfig.progressionDifficulty == 2 && !state.specialJudgment && state.visited != ALL_CIRCLES)
                message(player, "underworld.need.circles");
            else UnderworldEvents.release(player, true);
            return true;
        }
        if(!clicked(x, y, z, region.gate())) return false;
        switch(region) {
            case LIMBO: if(!state.judged) { message(player, "underworld.need.minos"); return true; } break;
            case WRATH: if(!state.crossedStyx) { message(player, "underworld.need.phlegyas"); return true; } break;
            case DIS: if((state.trials & DIS) == 0) { message(player, "underworld.need.angel"); return true; } break;
            case VIOLENCE_OUTER: message(player, "underworld.need.nessus"); return true;
            case VIOLENCE_INNER: message(player, "underworld.need.geryon"); return true;
            case BOLGIA_10: message(player, "underworld.need.antaeus"); return true;
            default: break;
        }
        if(!overcame(state, trial(region))) {
            message(player, UnderworldConfig.progressionDifficulty == 2 ? "underworld.need.guardian" : "underworld.need.trial");
            return true;
        }
        UnderworldRegion next = next(region);
        if(next != null) {
            unlock(state, next);
            message(player, "underworld.passage.open", next.name);
        }
        return true;
    }

    private static boolean clicked(int x, int y, int z, ChunkCoordinates point) {
        return point != null && Math.abs(x - point.posX) <= 1 && Math.abs(y - point.posY) <= 1 && Math.abs(z - point.posZ) <= 1;
    }

    public static boolean interact(EntityPlayerMP player, UnderworldCreature creature) {
        if(!UnderworldEvents.inside(player.worldObj) || !player.isEntityAlive()) return false;
        State state = state(player);
        UnderworldRegion region = current(player);
        switch(creature.kind()) {
            case MINOS:
                if(region != UnderworldRegion.LIMBO) return false;
                if(state.pendingSentence != null) return true;
                if(creature.animation() == UnderworldCreature.COIL) {
                    message(player, "underworld.judgment.busy");
                    return true;
                }
                UnderworldRegion sentence = UnderworldRegion.LUST;
                for(JudgmentRule rule : SENTENCES) if(rule.applies.test(player)) { sentence = rule.destination; break; }
                state.pendingSentence = sentence;
                state.pendingTicks = 80;
                creature.beginJudgment(sentence.circle);
                message(player, "underworld.judgment.start");
                return true;
            case HEAVENLY_ANGEL:
                if(region != UnderworldRegion.DIS) return false;
                if(!UnderworldRegion.setDisGate(player.worldObj, true)) {
                    message(player, "underworld.dis.wait");
                    return true;
                }
                creature.gesture();
                state.trials |= DIS;
                message(player, "underworld.dis.open");
                return true;
            case NESSUS:
                if(region != UnderworldRegion.VIOLENCE_OUTER) return false;
                if(!overcame(state, MINOTAUR)) {
                    message(player, UnderworldConfig.progressionDifficulty == 2 ? "underworld.need.guardian" : "underworld.need.trial");
                    return true;
                }
                return beginPassage(player, creature, region, UnderworldRegion.VIOLENCE_MIDDLE, UnderworldRegion.locate("phlegethon_far"));
            case GERYON:
                return region == UnderworldRegion.VIOLENCE_INNER
                        && beginPassage(player, creature, region, UnderworldRegion.BOLGIA_1, UnderworldRegion.BOLGIA_1.arrival());
            case ANTAEUS:
                return region == UnderworldRegion.BOLGIA_10
                        && beginPassage(player, creature, region, UnderworldRegion.CAINA, UnderworldRegion.locate("antaeus_descent"));
            case PLUTUS:
                message(player, "underworld.plutus");
                return true;
            case CAPANEUS:
                message(player, "underworld.capaneus");
                return true;
            case LUCIFER:
                if(region != UnderworldRegion.JUDECCA) return false;
                reachLucifer(player, state);
                return true;
            default: return false;
        }
    }

    private static void reachLucifer(EntityPlayerMP player, State state) {
        if((state.trials & LUCIFER) != 0) return;
        state.trials |= LUCIFER;
        message(player, "underworld.lucifer.passage");
    }

    private static boolean beginPassage(EntityPlayerMP player, UnderworldCreature creature, UnderworldRegion origin,
                                        UnderworldRegion destination, ChunkCoordinates staging) {
        State state = state(player);
        if(state.transit != null || !creature.beginPassage(player, staging == null ? destination.arrival() : staging)) {
            message(player, "underworld.ferry.busy");
            return true;
        }
        state.transitOrigin = origin;
        state.transit = destination;
        return true;
    }

    public static void finishPassage(EntityPlayerMP player, UnderworldCreature creature) {
        State state = state(player);
        if(state.transit == null || player.ridingEntity != creature) return;
        UnderworldRegion destination = state.transit;
        state.transit = state.transitOrigin = null;
        if(destination == UnderworldRegion.VIOLENCE_MIDDLE) {
            unlock(state, destination);
            ChunkCoordinates farBank = UnderworldRegion.locate("phlegethon_far");
            if(farBank != null) UnderworldEvents.land(player, player.getServerForPlayer(), farBank);
            else enter(player, state, destination);
            message(player, "underworld.passage.open", destination.name);
        } else {
            enter(player, state, destination);
        }
    }

    public static void guardianDefeated(EntityPlayerMP player, UnderworldCreature creature) {
        if(!UnderworldEvents.inside(player.worldObj) || creature.worldObj != player.worldObj) return;
        switch(creature.kind()) {
            case CERBERUS: state(player).defeated |= CERBERUS; break;
            case PLUTUS: state(player).defeated |= PLUTUS; break;
            case MALACODA: state(player).defeated |= MALACODA; break;
            default: break;
        }
    }

    static void minotaurDefeated(EntityPlayerMP player) { state(player).defeated |= MINOTAUR; }

    static String describe(EntityPlayerMP player) {
        State state = state(player);
        return "Checkpoint " + state.checkpoint.name + ", circles visited " + Integer.bitCount(state.visited) + "/9"
                + ", Acheron " + state.crossedAcheron + ", judgment " + state.judged
                + ", Styx " + state.crossedStyx + ", Dis " + ((state.trials & DIS) != 0)
                + ", Lucifer " + ((state.trials & LUCIFER) != 0) + ", escaped " + state.escaped;
    }

    private static void message(EntityPlayerMP player, String key, Object... args) {
        player.addChatMessage(new ChatComponentTranslation(key, args));
    }
}
