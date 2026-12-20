package com.hbm.world.labyrinth;

import com.hbm.config.MythologyConfig;
import com.hbm.world.gen.MinotaurLabyrinth;
import com.hbm.world.sandworm.WormTeleporter;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S2APacketParticles;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Server authority for the entrance, each player's thread and the return trip. */
public final class LabyrinthJourney {
    private static final String SAVE = "RntLabyrinth";
    private static final String[] DIRECTIONS = {"north", "east", "south", "west"};

    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)
                || event.player instanceof FakePlayer || !event.player.isEntityAlive()) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        World world = player.worldObj;
        if(WorldProviderLabyrinth.inside(world)) {
            if(player.posY < 39 || player.posY >= 70) arrive(player, (WorldServer) world);
            return;
        }
        if(player.dimension != 0 || player.ridingEntity != null) return;
        int x = MathHelper.floor_double(player.posX), z = MathHelper.floor_double(player.posZ);
        int y = MathHelper.floor_double(player.boundingBox.minY + .05) - 1;
        if(y < 1 || world.getBlock(x, y + 1, z) != Blocks.ladder) return;
        boolean marked = world.getBlock(x, y, z) == WorldProviderLabyrinth.marker
                && world.getBlockMetadata(x, y, z) == LabyrinthMarker.ENTRY;
        if(!marked && ((x & 15) != 2 || (z & 15) != 2 || world.getBlock(x, y, z) != Blocks.stonebrick)) return;
        NBTTagCompound state = state(player);
        if(world.getTotalWorldTime() < state.getLong("EntranceReady")) return;
        int lip = y + 1;
        while(lip + 1 < world.getHeight() && world.getBlock(x, lip + 1, z) == Blocks.ladder) lip++;
        if(!marked && !MinotaurLabyrinth.isLegacyEntrance(world, x, y, z, lip)) return;
        enter(player, state, x, y, z, lip);
    }

    private static void enter(EntityPlayerMP player, NBTTagCompound state, int x, int y, int z, int lip) {
        state.setLong("EntranceReady", player.worldObj.getTotalWorldTime() + 60);
        WorldServer destination = player.mcServer.worldServerForDimension(MythologyConfig.labyrinthDimension);
        if(destination == null || !WorldProviderLabyrinth.inside(destination)) {
            message(player, "unavailable");
            return;
        }
        int[] previous = state.getIntArray("Entrance");
        state.setIntArray("Entrance", new int[] {x, y, z, lip});
        if(!arrive(player, destination)) {
            state.setIntArray("Entrance", previous);
            message(player, "unavailable");
            return;
        }
        message(player, state.getBoolean("Seal") ? "resume" : "arrival");
        if(state.getBoolean("Escaped")) message(player, "returnVisit");
        message(player, "thread.controls");
    }

    @SubscribeEvent public void respawn(PlayerRespawnEvent event) {
        if(event.player instanceof EntityPlayerMP && WorldProviderLabyrinth.inside(event.player.worldObj)) {
            EntityPlayerMP player = (EntityPlayerMP) event.player;
            arrive(player, player.getServerForPlayer());
            message(player, state(player).getBoolean("Seal") ? "resume" : "arrival");
        }
    }

    private static boolean arrive(EntityPlayerMP player, WorldServer world) {
        ChunkCoordinates spawn = world.provider.getSpawnPoint();
        world.getChunkFromBlockCoords(spawn.posX, spawn.posZ);
        int x = spawn.posX, y = spawn.posY, z = spawn.posZ;
        if(!safe(world, x, y, z)) {
            world.setBlock(x, y - 1, z, Blocks.glowstone, 0, 3);
            world.setBlockToAir(x, y, z);
            world.setBlockToAir(x, y + 1, z);
        }
        WormTeleporter.transfer(player, world, x + .5, y, z + .5);
        return player.worldObj == world && player.dimension == world.provider.dimensionId;
    }

    static void activate(EntityPlayerMP player, int marker) {
        NBTTagCompound state = state(player);
        if(marker == LabyrinthMarker.SEAL) {
            state.setBoolean("Seal", true);
            message(player, "seal");
        } else if(marker == LabyrinthMarker.THRESHOLD) {
            leave(player, state);
        } else if(marker == LabyrinthMarker.REFUGE) {
            if(player.getFoodStats().getFoodLevel() < 18) player.getFoodStats().addStats(18 - player.getFoodStats().getFoodLevel(), .25F);
            message(player, "refuge");
        }
    }

    private static void leave(EntityPlayerMP player, NBTTagCompound state) {
        WorldServer world = DimensionManager.getWorld(0);
        if(world == null) {
            message(player, "unavailable");
            return;
        }
        ChunkCoordinates landing = returnLanding(world, state.getIntArray("Entrance"));
        if(landing == null) {
            message(player, "returnBlocked");
            return;
        }
        state.setLong("EntranceReady", world.getTotalWorldTime() + 60);
        WormTeleporter.transfer(player, world, landing.posX + .5, landing.posY, landing.posZ + .5);
        if(player.worldObj != world || player.dimension != 0) return;
        boolean completed = state.getBoolean("Seal");
        if(completed) state.setBoolean("Escaped", true);
        state.removeTag("Seal");
        state.removeTag("Entrance");
        message(player, completed ? "escaped" : "retreated");
    }

    private static ChunkCoordinates returnLanding(WorldServer world, int[] entrance) {
        if(entrance.length == 4) {
            int x = entrance[0], z = entrance[2], y = entrance[3] - 1;
            if(safe(world, x, y, z + 1)) return new ChunkCoordinates(x, y, z + 1);
            ChunkCoordinates nearby = near(world, x, y, z);
            if(nearby != null) return nearby;
            // If the shaft was buried or the surface changed, look above its old mouth.
            for(int dy = Math.max(y + 1, world.getTopSolidOrLiquidBlock(x, z)); dy < world.getHeight() - 1; dy++) {
                if(safe(world, x, dy, z)) return new ChunkCoordinates(x, dy, z);
            }
        }
        ChunkCoordinates spawn = world.getSpawnPoint();
        return near(world, spawn.posX, spawn.posY, spawn.posZ);
    }

    private static ChunkCoordinates near(World world, int x, int y, int z) {
        for(int radius = 0; radius <= 4; radius++) for(int dx = -radius; dx <= radius; dx++) for(int dz = -radius; dz <= radius; dz++) {
            if(Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
            for(int dy = 0; dy <= 4; dy++) {
                if(safe(world, x + dx, y + dy, z + dz)) return new ChunkCoordinates(x + dx, y + dy, z + dz);
                if(dy > 0 && safe(world, x + dx, y - dy, z + dz)) return new ChunkCoordinates(x + dx, y - dy, z + dz);
            }
        }
        return null;
    }

    private static boolean safe(World world, int x, int y, int z) {
        return y > 0 && y < world.getHeight() - 1 && World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)
                && world.isAirBlock(x, y, z) && world.isAirBlock(x, y + 1, z);
    }

    @SubscribeEvent public void thread(PlayerInteractEvent event) {
        if(!(event.entityPlayer instanceof EntityPlayerMP) || !WorldProviderLabyrinth.inside(event.world)
                || event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR || !event.entityPlayer.isSneaking()
                || event.entityPlayer.getHeldItem() != null || event.world.getBlock(event.x, event.y, event.z) == WorldProviderLabyrinth.marker)
            return;
        event.setCanceled(true);
        EntityPlayerMP player = (EntityPlayerMP) event.entityPlayer;
        NBTTagCompound transientData = player.getEntityData();
        long now = event.world.getTotalWorldTime();
        if(now < transientData.getLong("RntThreadReady")) return;
        transientData.setLong("RntThreadReady", now + 8);
        LabyrinthLayout layout = WorldProviderLabyrinth.layout(event.world);
        boolean home = event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK || state(player).getBoolean("Seal");
        int cx = MathHelper.floor_double(player.posX) >> 4, cz = MathHelper.floor_double(player.posZ) >> 4;
        int direction = layout.threadStep(cx, cz, home ? 0 : layout.sealX, home ? 0 : layout.sealZ);
        if(direction == LabyrinthLayout.NO_STEP) {
            message(player, home ? "thread.threshold" : "thread.seal");
            sparkle(player, cx * 16 + LabyrinthTerrain.MARKER + .5F, LabyrinthLayout.EDGE_FLOOR + 2.3F,
                    cz * 16 + LabyrinthTerrain.MARKER + .5F);
            return;
        }
        int offset = layout.offset(cx, cz, direction);
        int x = cx * 16 + ((direction & 1) == 0 ? offset : direction == 1 ? 15 : 0);
        int z = cz * 16 + ((direction & 1) != 0 ? offset : direction == 2 ? 15 : 0);
        message(player, "thread.direction", new ChatComponentTranslation("labyrinth.direction." + DIRECTIONS[direction]));
        sparkle(player, x + .5F, LabyrinthLayout.EDGE_FLOOR + 2F, z + .5F);
    }

    private static void sparkle(EntityPlayerMP player, float x, float y, float z) {
        player.playerNetServerHandler.sendPacket(new S2APacketParticles("reddust", x, y, z, .3F, .5F, .3F, .02F, 18));
    }

    private static NBTTagCompound state(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if(!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        NBTTagCompound state = persisted.getCompoundTag(SAVE);
        if(!persisted.hasKey(SAVE)) persisted.setTag(SAVE, state);
        return state;
    }

    private static void message(EntityPlayerMP player, String key, Object... args) {
        player.addChatMessage(new ChatComponentTranslation("labyrinth." + key, args));
    }
}
