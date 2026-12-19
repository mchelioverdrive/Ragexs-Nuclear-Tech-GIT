package com.hbm.world.season;

import com.hbm.config.SeasonConfig;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toclient.SeasonStatePacket;
import com.hbm.world.squirrelstapler.StaplerWorldType;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.event.world.WorldEvent;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

public final class Seasons {
    private static final String DATA_NAME = "rtm_seasons";
    private static final Map<World, Calendar> CALENDARS = new ConcurrentHashMap<>();
    private static volatile ClientState clientState;

    private static final class ClientState {
        final World world;
        final SeasonClimate climate;

        ClientState(World world, SeasonClimate climate) {
            this.world = world;
            this.climate = climate;
        }
    }

    public static final class Calendar extends WorldSavedData {
        private Season season = Season.SPRING;
        private int elapsed;
        private volatile SeasonClimate climate;

        public Calendar(String name) {
            super(name);
        }

        @Override public void readFromNBT(NBTTagCompound tag) {
            Season saved = Season.byId(tag.getInteger("season"));
            season = saved == null ? Season.SPRING : saved;
            elapsed = Math.max(0, tag.getInteger("elapsed"));
        }

        @Override public void writeToNBT(NBTTagCompound tag) {
            tag.setInteger("season", season.ordinal());
            tag.setInteger("elapsed", elapsed);
        }

        private boolean tick() {
            markDirty();
            if(++elapsed < SeasonConfig.duration(season)) return false;
            season = season.next();
            elapsed = 0;
            climate = new SeasonClimate(season, climate.dimensionStrength, climate.biomeStrengths);
            return true;
        }
    }

    private static Calendar calendar(World world) {
        float strength = SeasonConfig.dimensionStrength(world.provider.dimensionId);
        if(strength == 0F || StaplerWorldType.isForest(world)) return null;
        return CALENDARS.computeIfAbsent(world, key -> {
            Calendar saved = (Calendar) key.perWorldStorage.loadData(Calendar.class, DATA_NAME);
            if(saved == null) {
                saved = new Calendar(DATA_NAME);
                key.perWorldStorage.setData(DATA_NAME, saved);
            }
            saved.elapsed = Math.min(saved.elapsed, SeasonConfig.duration(saved.season) - 1);
            saved.climate = new SeasonClimate(saved.season, strength, SeasonConfig.biomeStrengths);
            return saved;
        });
    }

    static SeasonClimate climate(World world) {
        if(world == null) return null;
        if(world.isRemote) {
            ClientState state = clientState;
            return state != null && state.world == world ? state.climate : null;
        }
        if(!SeasonConfig.enabled) return null;
        Calendar calendar = CALENDARS.get(world);
        return calendar == null ? null : calendar.climate;
    }

    static void setClientClimate(World world, SeasonClimate climate) {
        clientState = climate == null ? null : new ClientState(world, climate);
    }

    static boolean hasClientClimate() {
        return clientState != null;
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent event) {
        if(event.world.isRemote || !SeasonConfig.enabled) return;
        if(event.phase == TickEvent.Phase.START) {
            if(!CALENDARS.containsKey(event.world)) calendar(event.world);
            return;
        }
        Calendar calendar = CALENDARS.get(event.world);
        if(calendar != null && calendar.tick()) {
            PacketDispatcher.wrapper.sendToDimension(new SeasonStatePacket(event.world.provider.dimensionId, calendar.climate),
                    event.world.provider.dimensionId);
        }
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if(event.world.isRemote) {
            ClientState state = clientState;
            if(state != null && state.world == event.world) clientState = null;
        } else {
            CALENDARS.remove(event.world);
        }
    }

    @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent event) { sync(event.player); }
    @SubscribeEvent public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { sync(event.player); }
    @SubscribeEvent public void respawn(PlayerEvent.PlayerRespawnEvent event) { sync(event.player); }

    private static void sync(EntityPlayer player) {
        if(!SeasonConfig.enabled || !(player instanceof EntityPlayerMP)) return;
        Calendar calendar = calendar(player.worldObj);
        PacketDispatcher.wrapper.sendTo(new SeasonStatePacket(player.dimension, calendar == null ? null : calendar.climate),
                (EntityPlayerMP) player);
    }

    private static float growth(World world, int x, int z) {
        SeasonClimate climate = climate(world);
        if(climate == null || world.isRemote) return 1F;
        float strength = climate.strength(world.getBiomeGenForCoords(x, z));
        return Math.max(0F, 1F + (climate.season.growth - 1F) * strength);
    }

    /** Replaces the random growth roll in vanilla crops, while retaining all native growth conditions. */
    public static int cropRoll(Random random, int bound, Object world, int x, int z) {
        float rate = growth((World) world, x, z);
        if(rate == 1F) return random.nextInt(bound);
        return rate > 0F && random.nextDouble() < rate / (double) bound ? 0 : 1;
    }

    public static int cropStages(Random random, World world, int x, int z) {
        float rate = growth(world, x, z);
        int whole = (int) rate;
        float fraction = rate - whole;
        return fraction > 0F && random.nextFloat() < fraction ? whole + 1 : whole;
    }
}
