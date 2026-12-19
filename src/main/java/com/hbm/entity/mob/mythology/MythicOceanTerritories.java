package com.hbm.entity.mob.mythology;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/** Natural encounters reserve their original site while their owner is alive, including while its chunk is unloaded. */
public final class MythicOceanTerritories extends WorldSavedData {
    private static final String NAME = "rtm_mythic_ocean_territories";
    private final Map<UUID, Site> sites = new HashMap<>();

    public MythicOceanTerritories(String name) {
        super(name);
    }

    static MythicOceanTerritories get(World world) {
        MythicOceanTerritories data = (MythicOceanTerritories) world.perWorldStorage.loadData(MythicOceanTerritories.class, NAME);
        if (data == null) {
            data = new MythicOceanTerritories(NAME);
            world.perWorldStorage.setData(NAME, data);
        }
        return data;
    }

    boolean reserved(boolean cetus, int x, int z, int separation) {
        for (Site site : sites.values()) {
            double dx = (double) site.x - x, dz = (double) site.z - z;
            if (site.cetus == cetus && dx * dx + dz * dz < (double) separation * separation) return true;
        }
        return false;
    }

    void reserve(EntityMythicSeaMonster entity, boolean cetus, int x, int z) {
        sites.put(entity.getUniqueID(), new Site(cetus, x, z));
        markDirty();
    }

    void release(EntityMythicSeaMonster entity) {
        if (sites.remove(entity.getUniqueID()) != null) markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        sites.clear();
        NBTTagList list = tag.getTagList("Sites", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound site = list.getCompoundTagAt(i);
            sites.put(new UUID(site.getLong("Most"), site.getLong("Least")),
                new Site(site.getBoolean("Cetus"), site.getInteger("X"), site.getInteger("Z")));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<UUID, Site> entry : sites.entrySet()) {
            NBTTagCompound site = new NBTTagCompound();
            site.setLong("Most", entry.getKey().getMostSignificantBits());
            site.setLong("Least", entry.getKey().getLeastSignificantBits());
            site.setBoolean("Cetus", entry.getValue().cetus);
            site.setInteger("X", entry.getValue().x);
            site.setInteger("Z", entry.getValue().z);
            list.appendTag(site);
        }
        tag.setTag("Sites", list);
    }

    private static final class Site {
        final boolean cetus;
        final int x, z;

        Site(boolean cetus, int x, int z) {
            this.cetus = cetus;
            this.x = x;
            this.z = z;
        }
    }
}
