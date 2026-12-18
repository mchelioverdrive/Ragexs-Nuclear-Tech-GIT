package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.entity.mob.mythology.EntityMinotaur;
import com.hbm.extprop.HbmPlayerProps;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.util.AxisAlignedBB;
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
    private static final int TRIAL_START = 26, TRIAL_END = 18, TRIAL_MARGIN = 6;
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
        private int opened, visited, trials, stealthTrials, defeated, waivedCircles;
        private int pendingTicks, trialTicks;
        private boolean initialized, crossedAcheron, crossedStyx, judged, escaped, specialJudgment;
        private UnderworldRegion checkpoint = UnderworldRegion.LEGACY;
        private UnderworldRegion pendingSentence, transit, transitOrigin;
        private UnderworldRegion trialRegion;
        private boolean sneakingTrial, trialHintShown;
        private boolean adminAccess;
        private String lastObjective = "", relocation = "";
        private long lastHint, lastDebug = -20, lastObjectiveTime = -20;
        private UnderworldRegion lastObjectiveRegion;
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
            tag.setInteger("waivedCircles", waivedCircles);
            tag.setString("lastObjective", lastObjective);
            tag.setInteger("trials", trials);
            tag.setInteger("stealthTrials", stealthTrials);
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
            waivedCircles = tag.getInteger("waivedCircles") & ALL_CIRCLES;
            lastObjective = tag.getString("lastObjective");
            relocation = "";
            lastObjectiveRegion = null;
            lastHint = 0;
            // Older direct judgments did not record the circles exempted by Minos.
            if(!tag.hasKey("waivedCircles") && judged && (opened & bit(UnderworldRegion.VIOLENCE_OUTER)) != 0
                    && (opened & bit(UnderworldRegion.HERESY)) == 0) waivedCircles |= (1 << 6) - 1;
            trials = tag.getInteger("trials");
            stealthTrials = tag.getInteger("stealthTrials");
            ferry = Math.max(0, Math.min(2, tag.getInteger("ferry")));
            pendingTicks = Math.max(0, Math.min(80, tag.getInteger("judgmentTicks")));
            checkpoint = region(tag.getString("checkpoint"), UnderworldRegion.LEGACY);
            pendingSentence = region(tag.getString("sentence"), null);
            transit = region(tag.getString("transit"), null);
            transitOrigin = region(tag.getString("transitOrigin"), null);
            trialTicks = 0;
            trialRegion = null;
            sneakingTrial = trialHintShown = false;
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
        message(player, "underworld.objective.command");
    }

    static void specialSentence(EntityPlayerMP player, WorldServer world) {
        if(!UnderworldEvents.land(player, world, specialArrival())) return;
        State state = beginSentence(player);
        state.specialJudgment = true;
        state.checkpoint = UnderworldRegion.JUDECCA;
        state.trials &= ~LUCIFER;
        unlock(state, state.checkpoint);
        state.visited |= 1 << (state.checkpoint.circle - 1);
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

    static boolean adminEnter(EntityPlayerMP player, WorldServer world, UnderworldRegion region) {
        if(!UnderworldEvents.land(player, world, region.arrival())) return false;
        State state = state(player);
        state.initialized = true;
        state.adminAccess = player.canCommandSenderUseCommand(2, "underworld");
        state.ferry = 0;
        HbmPlayerProps.getData(player).underworldFerryPassage = false;
        state.transit = state.transitOrigin = null;
        state.pendingSentence = null;
        state.pendingTicks = 0;
        state.checkpoint = region;
        return true;
    }

    static void respawn(EntityPlayerMP player) {
        respawn(player, player.getServerForPlayer());
    }

    static boolean respawn(EntityPlayerMP player, WorldServer world) {
        State state = state(player);
        HbmPlayerProps.getData(player).underworldFerryPassage = false;
        state.ferry = 0;
        state.transit = state.transitOrigin = null;
        state.trialTicks = 0;
        state.trialRegion = null;
        state.sneakingTrial = state.trialHintShown = false;
        if(UnderworldGreed.isBound(player, world)) {
            state.checkpoint = UnderworldRegion.GREED;
            state.pendingSentence = null;
            state.pendingTicks = 0;
        }
        ChunkCoordinates arrival = safeCheckpoint(player, world, state);
        if(arrival == null) return false;
        return UnderworldEvents.land(player, world, arrival);
    }

    private static ChunkCoordinates safeCheckpoint(EntityPlayerMP player, WorldServer world, State state) {
        UnderworldRegion region = state.checkpoint;
        ChunkCoordinates point;
        if(region == UnderworldRegion.LEGACY) point = UnderworldRegion.locate(state.crossedAcheron ? "acheron_landing" : "acheron");
        else if(region == UnderworldRegion.WRATH && state.crossedStyx) point = UnderworldRegion.locate("styx_east");
        else if(region == UnderworldRegion.VIOLENCE_OUTER && (state.opened & bit(UnderworldRegion.VIOLENCE_MIDDLE)) != 0)
            point = UnderworldRegion.locate("phlegethon_far");
        else if(region == UnderworldRegion.JUDECCA && state.specialJudgment) point = specialArrival();
        else point = region.arrival();
        ChunkCoordinates safe = UnderworldEvents.findSafeLanding(world, point, region);
        if(safe != null) return safe;
        if(UnderworldGreed.isBound(player, world)) {
            // Greed is always a mandatory regional fallback for a player with an outstanding debt.
            safe = UnderworldEvents.findRegionalLanding(world, region);
            return safe != null ? safe : UnderworldEvents.restoreProtectedCheckpoint(world, region.arrival());
        }
        safe = UnderworldEvents.findRegionalLanding(world, region);
        if(safe != null) return safe;
        // Prefer the prior unlocked region's arrival to carving a checkpoint through an existing structure.
        for(int i = region.ordinal() - 1; i >= 1; i--) {
            UnderworldRegion previous = UnderworldRegion.values()[i];
            if((state.opened & bit(previous)) == 0) continue;
            safe = UnderworldEvents.findSafeLanding(world, previous.arrival(), previous);
            if(safe != null) return safe;
        }
        safe = UnderworldEvents.findSafeLanding(world,
                UnderworldRegion.locate(state.crossedAcheron ? "acheron_landing" : "acheron"), UnderworldRegion.LEGACY);
        return safe != null ? safe : UnderworldEvents.restoreProtectedCheckpoint(world, region.arrival());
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
            state.lastObjective = "underworld.need.charon";
        } else {
            state.crossedStyx = true;
            unlock(state, UnderworldRegion.DIS);
            message(player, "underworld.styx.crossed");
            state.lastObjective = "underworld.need.phlegyas";
        }
    }

    public static boolean authorized(EntityPlayerMP player, UnderworldRegion region) {
        if(UnderworldGreed.isBound(player)) return region == UnderworldRegion.GREED;
        State state = state(player);
        return region == UnderworldRegion.LEGACY || canBypass(player, state) || (state.opened & bit(region)) != 0;
    }

    static boolean greedBarsPassage(EntityPlayerMP player, UnderworldRegion destination) {
        if(destination == UnderworldRegion.GREED || !UnderworldGreed.isBound(player)) return false;
        UnderworldGreed.warn(player);
        return true;
    }

    static void showGreedRoute(EntityPlayerMP player) {
        message(player, "underworld.greed.route");
    }

    static boolean authorizedDisGate(EntityPlayerMP player) {
        State state = state(player);
        return (state.trials & DIS) != 0 || canBypass(player, state);
    }

    private static boolean canBypass(EntityPlayerMP player, State state) {
        return !UnderworldRestrictions.confined(player)
                && (player.capabilities.isCreativeMode || state.adminAccess && player.canCommandSenderUseCommand(2, "underworld"));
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
        if(!UnderworldEvents.land(player, player.getServerForPlayer(), region.arrival())) return;
        unlock(state, region);
        state.checkpoint = region;
        if(region.circle > 0) state.visited |= 1 << (region.circle - 1);
    }

    static void tick(EntityPlayerMP player) {
        State state = state(player);
        UnderworldRegion region = current(player);
        if(canBypass(player, state) && state.transit == null && state.pendingSentence == null && !(player.ridingEntity instanceof UnderworldFerry)) {
            showObjectiveOnEntry(player, state, region);
            return;
        }
        if(greedBarsPassage(player, region)) {
            relocate(player, state, "underworld.greed.barred");
            return;
        }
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
            if(origin != null) {
                state.checkpoint = origin;
                relocate(player, state, "underworld.passage.interrupted");
            }
            return;
        }
        if(player.ridingEntity instanceof UnderworldFerry) return;
        if(region == UnderworldRegion.LEGACY && !UnderworldRegion.isLegacyTerritory(MathHelper.floor_double(player.posX))) {
            relocate(player, state, "underworld.outside_route");
            return;
        }
        if(!canBypass(player, state) && region == UnderworldRegion.LEGACY && !state.crossedAcheron
                && player.posX >= UnderworldTerrain.ACHERON_EAST) {
            relocate(player, state, "underworld.need.charon");
            return;
        }
        if(!authorized(player, region)) {
            relocate(player, state, objective(state, player, state.checkpoint));
            return;
        }
        if(region != UnderworldRegion.LEGACY) {
            if(region.circle > 0 && !canBypass(player, state)) state.visited |= 1 << (region.circle - 1);
            if(region == UnderworldRegion.GREED && state.checkpoint != region) showGreedRoute(player);
            state.checkpoint = region;
        }
        showObjectiveOnEntry(player, state, region);
        if(state.pendingSentence != null && state.pendingTicks > 0 && --state.pendingTicks == 0) {
            UnderworldRegion destination = state.pendingSentence;
            state.pendingSentence = null;
            state.judged = true;
            unlock(state, UnderworldRegion.LUST);
            if(destination.circle > 2) state.waivedCircles |= (1 << (destination.circle - 1)) - 1;
            state.lastObjective = "underworld.need.minos";
            message(player, "underworld.judgment.done", destination.name);
            enter(player, state, destination);
            return;
        }
        // The angel opens a real portcullis. Authorization remains per player even while it is visibly open.
        if(region == UnderworldRegion.DIS && !authorizedDisGate(player)
                && UnderworldRegion.beyondDisGate(player.posX)) {
            relocate(player, state, "underworld.need.angel");
            return;
        }
        if(region == UnderworldRegion.JUDECCA && (state.trials & LUCIFER) == 0
                && player.getDistanceSq(LUCIFER_CENTER.posX + 0.5, LUCIFER_CENTER.posY, LUCIFER_CENTER.posZ + 0.5) <= 14 * 14)
            reachLucifer(player, state);
        trackTrial(player, state, region);
        if(region != UnderworldRegion.LEGACY && region != UnderworldRegion.JUDECCA) {
            ChunkCoordinates gate = region.gate();
            UnderworldRegion next = next(region);
            if(next != null && (state.opened & bit(next)) == 0 && Math.abs(player.posX - gate.posX) <= 5
                    && Math.abs(player.posZ - gate.posZ) <= InfernoTerrain.ROAD_WIDTH
                    && Math.abs(player.boundingBox.minY - gate.posY) <= 2)
                openRoadPassage(player, state, region, false);
        }
    }

    private static void relocate(EntityPlayerMP player, State state, String reason) {
        state.relocation = reason;
        if(player.worldObj.getTotalWorldTime() - state.lastHint >= 40 || state.lastHint == 0) {
            state.lastHint = player.worldObj.getTotalWorldTime();
            message(player, "underworld.relocated");
            showObjective(player, reason, state);
        }
        respawn(player);
    }

    private static void trackTrial(EntityPlayerMP player, State state, UnderworldRegion region) {
        if(state.trialRegion != region) {
            state.trialRegion = region;
            state.trialTicks = 0;
            state.sneakingTrial = state.trialHintShown = false;
        }
        int test = trial(region);
        if(test == 0 || overcame(state, test) || canBypass(player, state)) return;
        ChunkCoordinates arena = trialArena(test);
        double offset = player.posX - (arena.posX + .5);
        boolean onRoad = isTrialRoad(player, arena);
        if(onRoad && offset <= -TRIAL_START && !state.trialHintShown) {
            state.trialHintShown = true;
            explainTrial(player, test);
        }
        if(!onRoad || !player.isSneaking() || player.ridingEntity != null) {
            state.sneakingTrial = false;
        } else if(offset <= -TRIAL_START && player.onGround) {
            state.sneakingTrial = true;
        } else if(offset >= TRIAL_END && state.sneakingTrial && player.onGround) {
            state.stealthTrials |= test;
            completeTrial(player, state, test);
            return;
        }
        if(UnderworldConfig.progressionDifficulty != 1) return;
        double distance = player.getDistanceSq(arena.posX + .5, arena.posY, arena.posZ + .5);
        if(distance >= 9 && distance <= 26 * 26 && player.ridingEntity == null && player.onGround) {
            if(++state.trialTicks >= TRIAL_TICKS) {
                state.trials |= test;
                completeTrial(player, state, test);
            } else if(state.trialTicks % 20 == 1) message(player, "underworld.trial.remaining", guardianName(test),
                    (TRIAL_TICKS - state.trialTicks + 19) / 20);
        }
    }

    private static String guardianName(int guardian) {
        switch(guardian) {
            case CERBERUS: return "Cerberus";
            case PLUTUS: return "Plutus";
            case MINOTAUR: return "Minotaur";
            case MALACODA: return "Malacoda";
            default: return "None";
        }
    }

    private static void completeTrial(EntityPlayerMP player, State state, int guardian) {
        state.lastObjective = "underworld.need.trial";
        message(player, "underworld.trial.complete_named", guardianName(guardian));
        showObjective(player);
    }

    private static ChunkCoordinates trialArena(int test) {
        switch(test) {
            case CERBERUS: return UnderworldRegion.locate("cerberus");
            case PLUTUS: return UnderworldRegion.locate("plutus");
            case MINOTAUR: return UnderworldRegion.locate("minotaur");
            default: return UnderworldRegion.locate("malacoda");
        }
    }

    private static boolean isTrialRoad(EntityPlayerMP player, ChunkCoordinates arena) {
        double offset = player.posX - (arena.posX + .5);
        double roadY = UnderworldRegion.floorOfRoad(MathHelper.floor_double(player.posX)) + 1;
        return offset >= -TRIAL_START - TRIAL_MARGIN && offset <= TRIAL_END + TRIAL_MARGIN
                && Math.abs(MathHelper.floor_double(player.posZ) - arena.posZ) <= InfernoTerrain.ROAD_WIDTH
                && Math.abs(player.boundingBox.minY - roadY) <= 1.25;
    }

    static boolean sneakingPastGuardian(EntityPlayerMP player, UnderworldCreature.Kind guardian) {
        return sneakingPastGuardian(player, guardianTrial(guardian));
    }

    public static boolean sneakingPastMinotaur(EntityPlayerMP player) {
        return sneakingPastGuardian(player, MINOTAUR);
    }

    private static boolean sneakingPastGuardian(EntityPlayerMP player, int test) {
        return test != 0 && player.isSneaking() && UnderworldEvents.inside(player.worldObj)
                && isTrialRoad(player, trialArena(test));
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
        int completed = state.defeated | state.stealthTrials;
        if(UnderworldConfig.progressionDifficulty == 1) completed |= state.trials;
        return (completed & guardian) != 0;
    }

    private static void explainTrial(EntityPlayerMP player, int guardian) {
        ChunkCoordinates arena = trialArena(guardian);
        message(player, UnderworldConfig.progressionDifficulty == 1 ? "underworld.trial.endure" : "underworld.trial.stealth",
                guardianName(guardian), arena.posX, arena.posZ, (TRIAL_TICKS - state(player).trialTicks + 19) / 20);
    }

    static boolean useBlock(EntityPlayerMP player, int x, int y, int z) {
        State state = state(player);
        UnderworldRegion region = current(player);
        if(greedBarsPassage(player, region)) return true;
        if(region == UnderworldRegion.LEGACY) {
            if(!clicked(x, y, z, UnderworldRegion.locate("acheron_gate"))) return false;
            if(state.crossedAcheron || canBypass(player, state)) enter(player, state, UnderworldRegion.LIMBO);
            else message(player, "underworld.need.charon");
            return true;
        }
        if(player.isSneaking() && clicked(x, y, z, region.arrival()) && region != UnderworldRegion.LIMBO) {
            if(!greedBarsPassage(player, UnderworldRegion.LIMBO) && (state.opened & bit(UnderworldRegion.LIMBO)) != 0)
                enter(player, state, UnderworldRegion.LIMBO);
            return true;
        }
        if(region == UnderworldRegion.JUDECCA && clicked(x, y, z, UnderworldRegion.locate("escape"))) {
            if((state.trials & LUCIFER) == 0) message(player, "underworld.need.lucifer");
            else if(UnderworldConfig.progressionDifficulty == 2 && !state.specialJudgment && (state.visited | state.waivedCircles) != ALL_CIRCLES)
                message(player, "underworld.need.circles");
            else UnderworldEvents.release(player, true);
            return true;
        }
        if(!clicked(x, y, z, region.gate())) return false;
        openRoadPassage(player, state, region, true);
        return true;
    }

    private static void openRoadPassage(EntityPlayerMP player, State state, UnderworldRegion region, boolean explicit) {
        if(region == UnderworldRegion.GREED && greedBarsPassage(player, UnderworldRegion.WRATH)) return;
        String required = objective(state, player, region);
        UnderworldRegion next = next(region);
        if(next != null && (state.opened & bit(next)) != 0) return;
        switch(region) {
            case LIMBO: if(!state.judged) { if(explicit) showObjective(player, required, state); return; } break;
            case WRATH: if(!state.crossedStyx) { if(explicit) showObjective(player, required, state); return; } break;
            case DIS: if((state.trials & DIS) == 0) { if(explicit) showObjective(player, required, state); return; } break;
            case VIOLENCE_OUTER: case VIOLENCE_INNER: case BOLGIA_10:
                if(explicit) showObjective(player, required, state);
                return;
            default: break;
        }
        if(!overcame(state, trial(region))) {
            if(explicit) explainTrial(player, trial(region));
            return;
        }
        if(next != null) {
            unlock(state, next);
            state.lastObjective = required;
            message(player, "underworld.passage.open", next.name);
        }
    }

    private static boolean clicked(int x, int y, int z, ChunkCoordinates point) {
        return point != null && Math.abs(x - point.posX) <= 1 && Math.abs(y - point.posY) <= 1 && Math.abs(z - point.posZ) <= 1;
    }

    public static boolean interact(EntityPlayerMP player, UnderworldCreature creature) {
        if(!UnderworldEvents.inside(player.worldObj) || !player.isEntityAlive()) return false;
        State state = state(player);
        UnderworldRegion region = current(player);
        if(greedBarsPassage(player, region)) return true;
        switch(creature.kind()) {
            case MINOS:
                if(region != UnderworldRegion.LIMBO) return false;
                if(state.pendingSentence != null) return true;
                if(creature.animation() == UnderworldCreature.COIL) {
                    message(player, "underworld.judgment.busy");
                    return true;
                }
                UnderworldRegion sentence = UnderworldRegion.LUST;
                if(!state.judged) {
                    for(JudgmentRule rule : SENTENCES) if(rule.applies.test(player)) { sentence = rule.destination; break; }
                }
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
                state.lastObjective = "underworld.need.angel";
                message(player, "underworld.dis.open");
                return true;
            case NESSUS:
                if(region != UnderworldRegion.VIOLENCE_OUTER) return false;
                if(!overcame(state, MINOTAUR)) {
                    explainTrial(player, MINOTAUR);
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
                if(UnderworldGreed.isBound(player)) UnderworldGreed.showObjective(player);
                else message(player, "underworld.plutus");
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
        if(greedBarsPassage(player, destination)) return true;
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
        player.mountEntity(null);
        player.fallDistance = 0;
        if(greedBarsPassage(player, destination)) {
            respawn(player);
            return;
        }
        UnderworldRegion origin = state.transitOrigin;
        if(destination == UnderworldRegion.VIOLENCE_MIDDLE) {
            ChunkCoordinates farBank = UnderworldRegion.locate("phlegethon_far");
            if(!UnderworldEvents.land(player, player.getServerForPlayer(), farBank)) return;
            unlock(state, destination);
            state.checkpoint = origin;
            state.lastObjective = "underworld.need.nessus";
            message(player, "underworld.passage.open", destination.name);
        } else {
            if(!UnderworldEvents.land(player, player.getServerForPlayer(), destination.arrival())) return;
            unlock(state, destination);
            state.checkpoint = destination;
            if(!canBypass(player, state)) state.visited |= 1 << (destination.circle - 1);
            state.lastObjective = origin == UnderworldRegion.BOLGIA_10 ? "underworld.need.antaeus" : "underworld.need.geryon";
            message(player, "underworld.passage.open", destination.name);
        }
        state.transit = state.transitOrigin = null;
        player.fallDistance = 0;
    }

    public static void cancelPassage(EntityPlayerMP player, UnderworldCreature creature) {
        State state = state(player);
        if(state.transit == null || player.ridingEntity != creature) return;
        player.mountEntity(null);
        player.fallDistance = 0;
        if(state.transitOrigin != null) state.checkpoint = state.transitOrigin;
        relocate(player, state, "underworld.passage.interrupted");
    }

    public static void guardianDefeated(EntityPlayerMP player, UnderworldCreature creature) {
        if(!UnderworldEvents.inside(player.worldObj) || creature.worldObj != player.worldObj || canBypass(player, state(player))) return;
        int guardian = guardianTrial(creature.kind());
        if(guardian != 0 && trial(current(player)) == guardian && !overcame(state(player), guardian)) {
            state(player).defeated |= guardian;
            completeTrial(player, state(player), guardian);
        }
    }

    private static int guardianTrial(UnderworldCreature.Kind guardian) {
        switch(guardian) {
            case CERBERUS: return CERBERUS;
            case PLUTUS: return PLUTUS;
            case MALACODA: return MALACODA;
            default: return 0;
        }
    }

    static void minotaurDefeated(EntityPlayerMP player) {
        State state = state(player);
        if(canBypass(player, state) || current(player) != UnderworldRegion.VIOLENCE_OUTER || overcame(state, MINOTAUR)) return;
        state.defeated |= MINOTAUR;
        completeTrial(player, state, MINOTAUR);
    }

    public static boolean minotaurCompleted(EntityPlayerMP player) { return overcame(state(player), MINOTAUR); }

    public static boolean guardianCompleted(EntityPlayerMP player, UnderworldCreature.Kind creature) {
        int guardian = guardianTrial(creature);
        return guardian != 0 && overcame(state(player), guardian);
    }

    private static String objective(State state, EntityPlayerMP player, UnderworldRegion region) {
        if(UnderworldGreed.isBound(player)) return "underworld.greed.barred";
        if(region == UnderworldRegion.LEGACY) return state.crossedAcheron ? "underworld.acheron.crossed" : "underworld.route";
        if(!overcame(state, trial(region))) return "underworld.need.trial";
        switch(region) {
            case LIMBO: if(!state.judged) return "underworld.need.minos"; break;
            case WRATH: if(!state.crossedStyx) return "underworld.need.phlegyas"; break;
            case DIS: if((state.trials & DIS) == 0) return "underworld.need.angel"; break;
            case VIOLENCE_OUTER: if((state.opened & bit(UnderworldRegion.VIOLENCE_MIDDLE)) == 0) return "underworld.need.nessus"; break;
            case VIOLENCE_INNER: return "underworld.need.geryon";
            case BOLGIA_6: return "underworld.objective.broken_bridge";
            case BOLGIA_10: return "underworld.need.antaeus";
            case JUDECCA: return (state.trials & LUCIFER) == 0 ? "underworld.need.lucifer" : "underworld.lucifer.passage";
            default: break;
        }
        return "underworld.objective.road";
    }

    private static void showObjectiveOnEntry(EntityPlayerMP player, State state, UnderworldRegion region) {
        if(state.lastObjectiveRegion == region) return;
        long now = player.worldObj.getTotalWorldTime();
        if(now >= state.lastObjectiveTime && now - state.lastObjectiveTime < 20) return;
        state.lastObjectiveTime = now;
        state.lastObjectiveRegion = region;
        showObjective(player);
    }

    static void showObjective(EntityPlayerMP player) {
        State state = state(player);
        showObjective(player, objective(state, player, current(player)), state);
    }

    private static void showObjective(EntityPlayerMP player, String key, State state) {
        UnderworldRegion region = current(player);
        if(key.equals("underworld.need.trial")) {
            int guardian = trial(region);
            if(guardian == 0) guardian = trial(state.checkpoint);
            if(guardian != 0) explainTrial(player, guardian);
        } else if(key.equals("underworld.objective.road")) {
            UnderworldRegion next = next(authorized(player, region) ? region : state.checkpoint);
            if(next != null) message(player, key, next.name);
        } else if(key.equals("underworld.greed.barred")) UnderworldGreed.showObjective(player);
        else message(player, key);
    }

    static String describe(EntityPlayerMP player) {
        State state = state(player);
        return "Checkpoint " + state.checkpoint.name + ", circles visited " + Integer.bitCount(state.visited) + "/9"
                + ", Acheron " + state.crossedAcheron + ", judgment " + state.judged
                + ", Styx " + state.crossedStyx + ", Dis " + ((state.trials & DIS) != 0)
                + ", Lucifer " + ((state.trials & LUCIFER) != 0) + ", escaped " + state.escaped;
    }

    static String diagnostics(EntityPlayerMP player) {
        State state = state(player);
        UnderworldRegion region = current(player);
        int trial = trial(region);
        String entity = "none loaded";
        if(trial != 0) {
            ChunkCoordinates arena = trialArena(trial);
            AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(arena.posX - 40, arena.posY - 20, arena.posZ - 40,
                    arena.posX + 40, arena.posY + 20, arena.posZ + 40);
            if(trial == MINOTAUR) {
                for(Object entry : player.worldObj.getEntitiesWithinAABB(EntityMinotaur.class, bounds)) {
                    EntityMinotaur minotaur = (EntityMinotaur) entry;
                    if(!minotaur.isUnderworldGuardian() || !minotaur.isEntityAlive()) continue;
                    entity = minotaur.getEntityId() + ", invulnerable " + minotaur.isEntityInvulnerable();
                    break;
                }
            } else for(Object entry : player.worldObj.getEntitiesWithinAABB(UnderworldCreature.class, bounds)) {
                UnderworldCreature guardian = (UnderworldCreature) entry;
                if(guardianTrial(guardian.kind()) != trial || !guardian.isEntityAlive()) continue;
                entity = guardian.getEntityId() + ", invulnerable " + (guardian.isProtectedCreature() || guardian.isEntityInvulnerable());
                break;
            }
        }
        String objective = objective(state, player, region);
        UnderworldRegion next = next(region);
        String missing = next != null && (state.opened & bit(next)) != 0 ? "none" : objective;
        return "Objective " + objective + ", missing progression " + missing + ", last completed " + state.lastObjective
                + ". Guardian " + guardianName(trial) + " (" + entity + "), " + (overcame(state, trial) ? "complete or none required" : "pending")
                + ", endurance remaining " + (UnderworldConfig.progressionDifficulty == 1 && !overcame(state, trial)
                ? (TRIAL_TICKS - state.trialTicks + 19) / 20 + "s" : "n/a")
                + ". Next destination " + (next(region) == null ? "escape" : next(region).name)
                + ", physical Dis gate " + WorldProviderUnderworld.isDisGateOpen(player.worldObj)
                + ", transit " + (state.transit == null ? "none" : state.transit.name) + ", ferry " + state.ferry
                + ", last relocation " + state.relocation + ". Hunger restriction active in Underworld.";
    }

    static boolean allowDiagnostics(EntityPlayerMP player) {
        State state = state(player);
        long now = player.worldObj.getTotalWorldTime();
        if(now >= state.lastDebug && now - state.lastDebug < 20) return false;
        state.lastDebug = now;
        return true;
    }

    private static void message(EntityPlayerMP player, String key, Object... args) {
        player.addChatMessage(new ChatComponentTranslation(key, args));
    }
}
