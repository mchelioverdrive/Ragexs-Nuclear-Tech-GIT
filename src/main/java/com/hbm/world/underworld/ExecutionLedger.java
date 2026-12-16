package com.hbm.world.underworld;

import com.hbm.extprop.HbmPlayerProps;
import com.hbm.handler.restraint.RestraintState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** World-scoped totals keep credit for operators who disconnect before a device finishes. */
public final class ExecutionLedger extends WorldSavedData {
    private static final String KEY = "rnt_villager_executions";
    private final Map<UUID, Integer> totals = new HashMap<>();
    private final Set<UUID> corrected = new HashSet<>();

    public ExecutionLedger(String name) { super(name); }

    private static ExecutionLedger get() {
        WorldServer overworld = DimensionManager.getWorld(0);
        ExecutionLedger ledger = (ExecutionLedger) overworld.mapStorage.loadData(ExecutionLedger.class, KEY);
        if(ledger == null) {
            ledger = new ExecutionLedger(KEY);
            overworld.mapStorage.setData(KEY, ledger);
        }
        return ledger;
    }

    public static void record(WorldServer world, UUID operator) {
        ExecutionLedger ledger = get();
        EntityPlayerMP player = null;
        for(Object entry : world.func_73046_m().getConfigurationManager().playerEntityList) {
            EntityPlayerMP candidate = (EntityPlayerMP) entry;
            if(operator.equals(candidate.getUniqueID())) {
                player = candidate;
                break;
            }
        }
        int count = player == null ? ledger.totals.getOrDefault(operator, 0) : ledger.sync(player);
        if(count < Integer.MAX_VALUE) ++count;
        ledger.totals.put(operator, count);
        ledger.markDirty();
        if(player != null) HbmPlayerProps.getData(player).villagerExecutions = count;
    }

    public static int count(EntityPlayerMP player) { return get().sync(player); }
    public static int count(UUID player) { return get().totals.getOrDefault(player, 0); }

    public static void set(UUID player, EntityPlayerMP online, int amount) {
        ExecutionLedger ledger = get();
        ledger.corrected.add(player);
        ledger.totals.put(player, amount);
        ledger.markDirty();
        if(online != null) HbmPlayerProps.getData(online).villagerExecutions = amount;
    }

    private int sync(EntityPlayerMP player) {
        HbmPlayerProps props = HbmPlayerProps.getData(player);
        UUID playerId = player.getUniqueID();
        int saved = totals.getOrDefault(playerId, 0);
        int count = corrected.contains(playerId) ? saved : Math.max(saved, props.villagerExecutions);
        if(count != saved) {
            totals.put(playerId, count);
            markDirty();
        }
        props.villagerExecutions = count;
        return count;
    }

    @Override
    public void readFromNBT(NBTTagCompound data) {
        totals.clear();
        corrected.clear();
        NBTTagList players = data.getTagList("players", 10);
        for(int i = 0; i < players.tagCount(); ++i) {
            NBTTagCompound player = players.getCompoundTagAt(i);
            UUID id = RestraintState.uuid(player.getString("uuid"));
            int count = player.getInteger("count");
            if(id == null) continue;
            if(player.getBoolean("corrected")) corrected.add(id);
            if(count > 0 || corrected.contains(id)) totals.put(id, Math.max(0, count));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound data) {
        NBTTagList players = new NBTTagList();
        totals.forEach((id, count) -> {
            NBTTagCompound player = new NBTTagCompound();
            player.setString("uuid", id.toString());
            player.setInteger("count", count);
            if(corrected.contains(id)) player.setBoolean("corrected", true);
            players.appendTag(player);
        });
        data.setTag("players", players);
    }
}
