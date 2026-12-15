package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.extprop.HbmPlayerProps;
import com.hbm.main.MainRegistry;
import com.hbm.world.sandworm.WormTeleporter;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.ExplosionEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static com.hbm.world.underworld.UnderworldTerrain.*;

public final class UnderworldEvents {
    private static final int SENTENCE_LANDING = 1, LOCAL_RESPAWN = 2;
    private static final Field IN_PORTAL = ReflectionHelper.findField(Entity.class, "inPortal", "field_71087_bX");

    public static void registerEntities(int id) {
        EntityRegistry.registerModEntity(UnderworldFerry.class, "acheron_ferry", id++, MainRegistry.instance, 80, 2, false);
        EntityRegistry.registerModEntity(EntityCharon.class, "charon", id++, MainRegistry.instance, 80, 2, true);
        EntityRegistry.registerModEntity(EntityWanderingSoul.class, "wandering_soul", id, MainRegistry.instance, 64, 3, true);
    }

    static boolean inside(World world) { return world.provider instanceof WorldProviderUnderworld; }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void death(LivingDeathEvent event) {
        if(!(event.entityLiving instanceof EntityPlayerMP) || event.entityLiving instanceof FakePlayer) return;
        EntityPlayerMP player = (EntityPlayerMP) event.entityLiving;
        HbmPlayerProps.getData(player).underworldSentence = !inside(player.worldObj)
                && UnderworldConfig.transport && ExecutionLedger.count(player) >= UnderworldConfig.executions;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void clonePlayer(PlayerEvent.Clone event) {
        if(!event.wasDeath || !(event.entityPlayer instanceof EntityPlayerMP)) return;
        HbmPlayerProps props = HbmPlayerProps.getData(event.entityPlayer);
        HbmPlayerProps previous = HbmPlayerProps.getData(event.original);
        props.underworldLanding = inside(event.original.worldObj) ? LOCAL_RESPAWN : previous.underworldSentence ? SENTENCE_LANDING : 0;
        props.underworldSentence = false;
        props.underworldFerryPassage = false;
    }

    @SubscribeEvent
    public void login(PlayerLoggedInEvent event) {
        if(!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        ExecutionLedger.count(player);
    }

    @SubscribeEvent
    public void logout(PlayerLoggedOutEvent event) {
        if(event.player instanceof EntityPlayerMP && event.player.ridingEntity instanceof UnderworldFerry) {
            // Vanilla removes a player's mount on logout. Save the passage marker and keep the ferry in service.
            event.player.mountEntity(null);
        }
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = MinecraftServer.getServer();
        if(server == null || server.getConfigurationManager() == null) return;
        List<EntityPlayerMP> landings = null;
        for(Object entry : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP player = (EntityPlayerMP) entry;
            if(player.isEntityAlive() && HbmPlayerProps.getData(player).underworldLanding != 0
                    && player.playerNetServerHandler.playerEntity == player) {
                if(landings == null) landings = new ArrayList<>();
                landings.add(player);
            }
        }
        if(landings == null) return;
        // Native respawn replaces the connection's player after it returns. Transfer only after that replacement.
        for(EntityPlayerMP player : landings) {
            HbmPlayerProps props = HbmPlayerProps.getData(player);
            int landing = props.underworldLanding;
            props.underworldLanding = 0;
            if(landing == LOCAL_RESPAWN && inside(player.worldObj)) {
                landOnShore(player, false, false);
            } else if(landing == SENTENCE_LANDING && UnderworldConfig.transport && !inside(player.worldObj)) {
                WorldServer destination = server.worldServerForDimension(UnderworldConfig.dimension);
                if(destination == null || !inside(destination)) continue;
                props.underworldFerrymanSeen = false;
                land(player, destination, ARRIVAL_X, SHORE_Y, ROUTE_Z);
                player.addChatMessage(new ChatComponentTranslation("underworld.arrival"));
                player.addChatMessage(new ChatComponentTranslation("underworld.route"));
            }
        }
    }

    @SubscribeEvent
    public void suppressNetherPortal(LivingUpdateEvent event) {
        if(!(event.entityLiving instanceof EntityPlayer) || !inside(event.entityLiving.worldObj)) return;
        // Forge 1.7.10 calls LivingUpdate before consuming the flag set by BlockPortal.
        try {
            IN_PORTAL.setBoolean(event.entityLiving, false);
        } catch(IllegalAccessException impossible) {
            throw new IllegalStateException("Cannot clear Minecraft Nether portal contact", impossible);
        }
    }

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent event) {
        if(event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if(!player.isEntityAlive()) return;
        HbmPlayerProps props = HbmPlayerProps.getData(player);
        if(!inside(player.worldObj)) {
            props.underworldFerryPassage = false;
            return;
        }
        if(props.underworldFerryPassage && !(player.ridingEntity instanceof UnderworldFerry))
            recoverPassenger(player, player.posX >= ACHERON_EAST * 0.5);
        if(player.ticksExisted % 20 != 0) return;
        WorldServer world = player.getServerForPlayer();
        WorldProviderUnderworld provider = (WorldProviderUnderworld) world.provider;
        if(player.getDistanceSq(WEST_BERTH, SHORE_Y, ROUTE_Z + 0.5) < 24 * 24) {
            if(provider.ferry != null && provider.ferry.needsDockReset()) provider.ferry.retire();
            if(provider.ferry == null && world.blockExists(0, SHORE_Y, ROUTE_Z)) new UnderworldFerry(world).launch(provider);
            if(UnderworldConfig.atmosphere && !props.underworldFerrymanSeen && provider.ferry != null
                    && player.getDistanceSqToEntity(provider.ferry.charon) < 12 * 12) {
                props.underworldFerrymanSeen = true;
                player.addChatMessage(new ChatComponentTranslation("underworld.ferryman"));
            }
        }
        int x = MathHelper.floor_double(player.posX), z = MathHelper.floor_double(player.posZ);
        Region region = Region.at(x, z);
        if(region == Region.STYX && player.isInWater() && !player.capabilities.disableDamage)
            player.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 0, true));
        if(UnderworldConfig.atmosphere && world.rand.nextInt(12) == 0) ambient(world, player, region);
        if(world.getGameRules().getGameRuleBooleanValue("doMobSpawning") && world.rand.nextInt(8) == 0)
            spawnSoul(world, player, x, z);
    }

    private static void ambient(WorldServer world, EntityPlayerMP player, Region region) {
        String sound;
        float pitch = 0.72F + world.rand.nextFloat() * 0.2F;
        switch(region) {
            case SHORE: case ACHERON: sound = world.rand.nextBoolean() ? "liquid.water" : "mob.ghast.moan"; break;
            case STYX: sound = "liquid.water"; pitch = 0.48F; break;
            case PUNISHMENT: sound = world.rand.nextBoolean() ? "hbm:underworld.whispers" : "mob.ghast.moan"; break;
            case TARTARUS: sound = "liquid.lava"; break;
            default: sound = "ambient.cave.cave";
        }
        double x = player.posX + (world.rand.nextBoolean() ? 1 : -1) * (6 + world.rand.nextInt(8));
        world.playSoundEffect(x, player.posY + 1, player.posZ + world.rand.nextInt(13) - 6, sound, 1.05F, pitch);
    }

    private static void spawnSoul(WorldServer world, EntityPlayerMP player, int x, int z) {
        if(world.getEntitiesWithinAABB(EntityWanderingSoul.class, player.boundingBox.expand(32, 18, 32)).size() >= 5) return;
        int sx = x + world.rand.nextInt(39) - 19, sz = z + world.rand.nextInt(39) - 19;
        if(Math.abs(sx - x) + Math.abs(sz - z) < 10 || !world.blockExists(sx, SHORE_Y, sz)) return;
        int py = MathHelper.floor_double(player.posY);
        for(int y = Math.min(91, py + 6); y >= Math.max(1, py - 8); --y) {
            if(!safeFooting(world, sx, y, sz)) continue;
            EntityWanderingSoul soul = new EntityWanderingSoul(world);
            soul.setLocationAndAngles(sx + 0.5, y, sz + 0.5, world.rand.nextFloat() * 360, 0);
            if(soul.getCanSpawnHere()) world.spawnEntityInWorld(soul);
            return;
        }
    }

    @SubscribeEvent
    public void uniqueFerry(EntityJoinWorldEvent event) {
        if(event.world.isRemote || !(event.entity instanceof UnderworldFerry || event.entity instanceof EntityCharon)) return;
        UnderworldFerry ferry = inside(event.world) ? ((WorldProviderUnderworld) event.world.provider).ferry : null;
        if(ferry == null || event.entity != ferry && event.entity != ferry.charon) event.setCanceled(true);
    }

    @SubscribeEvent
    public void unloadDock(ChunkEvent.Unload event) {
        if(event.world.isRemote || !inside(event.world)) return;
        UnderworldFerry ferry = ((WorldProviderUnderworld) event.world.provider).ferry;
        if(ferry == null) return;
        for(List entities : event.getChunk().entityLists)
            if(entities.contains(ferry) || entities.contains(ferry.charon)) {
                ferry.retire();
                return;
            }
    }

    @SubscribeEvent
    public void protectShore(BlockEvent.BreakEvent event) {
        if(inside(event.world) && protectedShore(event.x, event.y, event.z)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void protectShore(BlockEvent.PlaceEvent event) {
        if(inside(event.world) && protectedShore(event.x, event.y, event.z)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void protectShore(ExplosionEvent.Detonate event) {
        if(inside(event.world)) event.getAffectedBlocks().removeIf(p -> protectedShore(p.chunkPosX, p.chunkPosY, p.chunkPosZ));
    }

    @SubscribeEvent
    public void useExit(PlayerInteractEvent event) {
        if(event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || !(event.entityPlayer instanceof EntityPlayerMP)
                || event.x != EXIT_X || event.y != EXIT_Y || event.z != EXIT_Z || !inside(event.world)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.entityPlayer;
        if(player.getDistanceSq(EXIT_X + 0.5, EXIT_Y + 0.5, EXIT_Z + 0.5) > 36 || !player.isEntityAlive()) return;
        event.setCanceled(true);
        release(player);
    }

    static void release(EntityPlayerMP player) {
        WorldServer overworld = DimensionManager.getWorld(0);
        ChunkCoordinates bed = player.getBedLocation(0);
        ChunkCoordinates target = bed == null ? null : EntityPlayer.verifyRespawnCoordinates(overworld, bed, player.isSpawnForced(0));
        if(target == null || !safeFooting(overworld, target.posX, target.posY, target.posZ)) {
            target = overworld.provider.getRandomizedSpawnPoint();
            resolveSurface(overworld, target);
        }
        HbmPlayerProps props = HbmPlayerProps.getData(player);
        props.underworldFerryPassage = props.underworldSentence = false;
        props.underworldLanding = 0;
        land(player, overworld, target.posX, target.posY, target.posZ);
        player.addChatMessage(new ChatComponentTranslation("underworld.escaped"));
    }

    private static void resolveSurface(WorldServer world, ChunkCoordinates target) {
        for(int radius = 0; radius <= 8; ++radius) for(int dx = -radius; dx <= radius; ++dx) for(int dz = -radius; dz <= radius; ++dz) {
            if(Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
            int x = target.posX + dx, z = target.posZ + dz, y = world.getTopSolidOrLiquidBlock(x, z);
            if(!safeFooting(world, x, y, z)) continue;
            target.set(x, y, z);
            return;
        }
        // Honor the world's own fallback spawn in unusual terrain such as ocean or void worlds.
        target.posY = Math.max(target.posY, world.getTopSolidOrLiquidBlock(target.posX, target.posZ));
    }

    static void recoverPassenger(EntityPlayerMP player, boolean east) {
        HbmPlayerProps.getData(player).underworldFerryPassage = false;
        landOnShore(player, east, true);
    }

    private static void landOnShore(EntityPlayerMP player, boolean east, boolean fromFerry) {
        WorldServer world = player.getServerForPlayer();
        int x = east ? LANDING_X : fromFerry ? -3 : ARRIVAL_X;
        land(player, world, x, SHORE_Y, ROUTE_Z);
    }

    private static void land(EntityPlayerMP player, WorldServer world, int x, int y, int z) {
        world.getChunkFromBlockCoords(x, z);
        if(inside(world) && !safeFooting(world, x, y, z)) {
            world.setBlock(x, y - 1, z, Blocks.bedrock, 0, 3);
            world.setBlockToAir(x, y, z);
            world.setBlockToAir(x, y + 1, z);
        }
        WormTeleporter.transfer(player, world, x + 0.5, y, z + 0.5);
        player.extinguish();
        player.setAir(300);
    }

    private static boolean safeFooting(World world, int x, int y, int z) {
        return y > 0 && y < 254 && World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)
                && world.isAirBlock(x, y, z) && world.isAirBlock(x, y + 1, z);
    }
}
