package com.hbm.world.labyrinth;

import java.util.HashSet;
import java.util.Set;

import com.hbm.config.MythologyConfig;
import com.hbm.entity.mob.mythology.EntityMinotaur;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/** A lair is spent after its first successful spawn, even if the creature later dies. */
public final class LabyrinthLairs extends WorldSavedData {
    private static final String NAME = "rnt_labyrinth_lairs";
    private final Set<Long> occupied = new HashSet<>();

    public LabyrinthLairs(String name) { super(name); }

    private static LabyrinthLairs get(World world) {
        LabyrinthLairs data = (LabyrinthLairs) world.perWorldStorage.loadData(LabyrinthLairs.class, NAME);
        if(data == null) {
            data = new LabyrinthLairs(NAME);
            world.perWorldStorage.setData(NAME, data);
        }
        return data;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        occupied.clear();
        NBTTagList list = tag.getTagList("Spent", 10);
        for(int i = 0; i < list.tagCount(); i++) occupied.add(list.getCompoundTagAt(i).getLong("Section"));
    }

    @Override public void writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for(long key : occupied) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Section", key);
            list.appendTag(entry);
        }
        tag.setTag("Spent", list);
    }

    public static final class Events {
        @SubscribeEvent public void tick(TickEvent.WorldTickEvent event) {
            World world = event.world;
            if(event.phase != TickEvent.Phase.END || world.isRemote || !WorldProviderLabyrinth.inside(world)
                    || world.playerEntities.isEmpty() || world.getTotalWorldTime() % 20 != 0
                    || world.difficultySetting == EnumDifficulty.PEACEFUL || !MythologyConfig.MINOTAUR.canSpawnNaturally()
                    || !world.getGameRules().getGameRuleBooleanValue("doMobSpawning")) return;
            LabyrinthLayout layout = WorldProviderLabyrinth.layout(world);
            LabyrinthLairs lairs = get(world);
            for(Object entry : world.playerEntities) {
                EntityPlayerMP player = (EntityPlayerMP) entry;
                if(!player.isEntityAlive()) continue;
                int sx = LabyrinthLayout.section(MathHelper.floor_double(player.posX) >> 4);
                int sz = LabyrinthLayout.section(MathHelper.floor_double(player.posZ) >> 4);
                for(int dx = -1; dx <= 1; dx++) for(int dz = -1; dz <= 1; dz++) {
                    trySpawn(world, layout, lairs, player, sx + dx, sz + dz);
                }
            }
        }

        private void trySpawn(World world, LabyrinthLayout layout, LabyrinthLairs lairs, EntityPlayerMP player, int sx, int sz) {
            long key = LabyrinthLayout.key(sx, sz);
            if(lairs.occupied.contains(key) || layout.roll(sx, sz, 60, 100) >= MythologyConfig.MINOTAUR.spawnWeight) return;
            int cx = layout.lairX(sx, sz), cz = layout.lairZ(sx, sz);
            int x = LabyrinthLayout.center(cx), y = LabyrinthLayout.EDGE_FLOOR + 1, z = LabyrinthLayout.center(cz);
            if(!layout.lair(cx, cz) || player.getDistanceSq(x + .5, y, z + .5) > 56 * 56
                    || !world.getChunkProvider().chunkExists(cx, cz)
                    || world.getClosestPlayer(x + .5, y, z + .5, 24) != null) return;
            EntityMinotaur beast = new EntityMinotaur(world);
            beast.setLocationAndAngles(x + .5, y, z + .5, world.rand.nextFloat() * 360, 0);
            if(!world.checkNoEntityCollision(beast.boundingBox)
                    || !world.getCollidingBoundingBoxes(beast, beast.boundingBox).isEmpty()) return;
            beast.onSpawnWithEgg(null);
            beast.guardLabyrinth(cx, cz);
            if(world.spawnEntityInWorld(beast)) {
                lairs.occupied.add(key);
                lairs.markDirty();
            }
        }
    }
}
