package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.entity.mob.mythology.EntityMinotaur;
import com.hbm.extprop.HbmLivingProps;
import com.hbm.handler.disease.DiseaseManager;
import com.hbm.extprop.HbmPlayerProps;
import com.hbm.main.MainRegistry;
import com.hbm.world.sandworm.WormTeleporter;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.entity.Entity;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandHelp;
import net.minecraft.command.server.CommandEmote;
import net.minecraft.command.server.CommandListPlayers;
import net.minecraft.command.server.CommandMessage;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import cpw.mods.fml.common.eventhandler.Event;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static com.hbm.world.underworld.UnderworldTerrain.*;

public final class UnderworldEvents {
    private static final int SENTENCE_LANDING = 1, LOCAL_RESPAWN = 2, PORTAL_RECOVERY = 3, SPECIAL_LANDING = 4;
    private static final Field IN_PORTAL = ReflectionHelper.findField(Entity.class, "inPortal", "field_71087_bX");

    public static int registerEntities(int id) {
        EntityRegistry.registerModEntity(UnderworldFerry.class, "acheron_ferry", id++, MainRegistry.instance, 80, 2, false);
        EntityRegistry.registerModEntity(EntityCharon.class, "charon", id++, MainRegistry.instance, 80, 2, true);
        EntityRegistry.registerModEntity(EntityWanderingSoul.class, "wandering_soul", id++, MainRegistry.instance, 64, 3, true);
        EntityRegistry.registerModEntity(EntityPhlegyas.class, "phlegyas", id++, MainRegistry.instance, 80, 2, true);
        return UnderworldPopulation.registerEntities(id);
    }

    static boolean inside(World world) { return world.provider instanceof WorldProviderUnderworld; }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void death(LivingDeathEvent event) {
        if(event.entityLiving instanceof EntityMinotaur && ((EntityMinotaur) event.entityLiving).isUnderworldGuardian()
                && event.source.getEntity() instanceof EntityPlayerMP && inside(event.entityLiving.worldObj))
            UnderworldProgress.minotaurDefeated((EntityPlayerMP) event.source.getEntity());
        if(!(event.entityLiving instanceof EntityPlayerMP) || event.entityLiving instanceof FakePlayer) return;
        EntityPlayerMP player = (EntityPlayerMP) event.entityLiving;
        HbmPlayerProps props = HbmPlayerProps.getData(player);
        boolean judge = UnderworldConfig.enabled && !inside(player.worldObj);
        props.underworldSpecialSentence = judge && UnderworldConfig.receivesSpecialJudgment(player.getUniqueID(), player.getGameProfile().getName());
        props.underworldSentence = judge && !props.underworldSpecialSentence && ordinarySentence(player);
    }

    private static boolean ordinarySentence(EntityPlayerMP player) {
        return UnderworldConfig.transport && ExecutionLedger.count(player) >= UnderworldConfig.executions;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void clonePlayer(PlayerEvent.Clone event) {
        if(!event.wasDeath || !(event.entityPlayer instanceof EntityPlayerMP)) return;
        HbmPlayerProps props = HbmPlayerProps.getData(event.entityPlayer);
        HbmPlayerProps previous = HbmPlayerProps.getData(event.original);
        if(inside(event.original.worldObj)) props.underworldLanding = LOCAL_RESPAWN;
        else if(previous.underworldSpecialSentence) props.underworldLanding = SPECIAL_LANDING;
        else props.underworldLanding = previous.underworldSentence ? SENTENCE_LANDING : 0;
        props.underworldSpecialSentence = props.underworldSentence = false;
        props.underworldFerryPassage = false;
        props.underworldProgress.ferry = 0;
    }

    @SubscribeEvent
    public void login(PlayerLoggedInEvent event) {
        if(!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        UnderworldRestrictions.apply(player);
        ExecutionLedger.count(player);
        if(inside(player.worldObj) && UnderworldGreed.isBound(player)) UnderworldGreed.showObjective(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void respawn(PlayerRespawnEvent event) {
        if(event.player instanceof EntityPlayerMP && inside(event.player.worldObj))
            UnderworldRestrictions.apply((EntityPlayerMP) event.player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void command(CommandEvent event) {
        if(!UnderworldRestrictions.confined(event.sender)) return;
        Class<?> type = event.command.getClass();
        if(type == CommandHelp.class || type == CommandListPlayers.class || type == CommandMessage.class
                || type == CommandEmote.class || type == CommandUnderworld.class && event.parameters.length == 1
                && "objective".equalsIgnoreCase(event.parameters[0])) return;
        event.exception = new CommandException("commands.generic.permission");
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void enderTeleport(EnderTeleportEvent event) {
        if(UnderworldRestrictions.confined(event.entityLiving)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void logout(PlayerLoggedOutEvent event) {
        if(!(event.player instanceof EntityPlayerMP)) return;
        UnderworldTitles.logout((EntityPlayerMP) event.player);
        if(event.player.ridingEntity instanceof UnderworldFerry || event.player.ridingEntity instanceof UnderworldCreature) {
            // Vanilla removes a player's mount on logout. Keep the journey marker and the carrier.
            event.player.mountEntity(null);
        }
    }

    @SubscribeEvent
    public void changedDimension(PlayerChangedDimensionEvent event) {
        if(!(event.player instanceof EntityPlayerMP) || event.player instanceof FakePlayer || !UnderworldConfig.enabled) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if(player.dimension != event.toDim || event.fromDim == event.toDim) return;
        HbmPlayerProps props = HbmPlayerProps.getData(player);
        if(inside(player.worldObj)) {
            UnderworldRestrictions.apply(player);
            if(props.underworldLanding != PORTAL_RECOVERY && props.underworldLanding != LOCAL_RESPAWN)
                UnderworldPossessions.clear(player, UnderworldConfig.clearInventoryOnEntry, UnderworldConfig.clearExperienceOnEntry);
            return;
        }
        if(event.fromDim != UnderworldConfig.dimension) return;
        if(!props.underworldProgress.exiting) {
            props.underworldLanding = PORTAL_RECOVERY;
            return;
        }
        UnderworldRestrictions.apply(player);
        UnderworldPossessions.clear(player, UnderworldConfig.clearInventoryOnEscape, UnderworldConfig.clearExperienceOnEscape);
        DiseaseManager.remove(player, UnderworldAffliction.ID);
        HbmLivingProps.setTemperature(player, 0);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void discardPossessions(ItemTossEvent event) {
        UnderworldPossessions.discardClosingDrop(event);
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = MinecraftServer.getServer();
        if(server == null || server.getConfigurationManager() == null) return;
        List<EntityPlayerMP> landings = null;
        for(Object entry : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP player = (EntityPlayerMP) entry;
            if(!player.isEntityAlive() || player.playerNetServerHandler.playerEntity != player) continue;
            if(HbmPlayerProps.getData(player).underworldLanding != 0) {
                if(landings == null) landings = new ArrayList<>();
                landings.add(player);
            } else {
                UnderworldTitles.tick(player);
            }
        }
        if(landings == null) return;
        // Native respawn replaces the connection's player after it returns. Transfer only after that replacement.
        for(EntityPlayerMP player : landings) {
            HbmPlayerProps props = HbmPlayerProps.getData(player);
            int landing = props.underworldLanding;
            if(landing == PORTAL_RECOVERY) {
                WorldServer destination = world();
                // Keep the marker through the transfer so recovery cannot apply the entry purge a second time.
                if(destination != null && UnderworldProgress.respawn(player, destination)) {
                    props.underworldLanding = 0;
                    if(UnderworldGreed.isBound(player)) UnderworldGreed.warn(player);
                    else player.addChatMessage(new ChatComponentTranslation("underworld.portal.barred"));
                    UnderworldTitles.tick(player);
                }
                continue;
            }
            if(landing == LOCAL_RESPAWN) {
                WorldServer destination = inside(player.worldObj) ? player.getServerForPlayer() : world();
                if(destination != null && UnderworldProgress.respawn(player, destination)) {
                    props.underworldLanding = 0;
                    UnderworldTitles.checkpointLanding(player);
                    UnderworldProgress.showObjective(player);
                }
                continue;
            }
            props.underworldLanding = 0;
            if(landing == SPECIAL_LANDING && UnderworldConfig.specialJudgment && !inside(player.worldObj)) {
                WorldServer destination = world();
                if(destination != null) UnderworldProgress.specialSentence(player, destination);
            } else if(!inside(player.worldObj) && UnderworldConfig.transport
                    && (landing == SENTENCE_LANDING || landing == SPECIAL_LANDING && ordinarySentence(player))) {
                WorldServer destination = world();
                if(destination != null && land(player, destination, UnderworldRegion.locate("acheron"))) {
                    props.underworldFerrymanSeen = false;
                    UnderworldProgress.sentence(player);
                }
            }
            UnderworldTitles.tick(player);
        }
    }

    @SubscribeEvent
    public void suppressNetherPortal(LivingUpdateEvent event) {
        if(!inside(event.entityLiving.worldObj)) return;
        if(!(event.entityLiving instanceof EntityPlayer)) {
            if(!event.entityLiving.worldObj.isRemote && event.entityLiving instanceof UnderworldCreature
                    && (event.entityLiving.ticksExisted + event.entityLiving.getEntityId()) % UnderworldConfig.hazardInterval == 0) {
                UnderworldCreature creature = (UnderworldCreature) event.entityLiving;
                if(creature.kind() == UnderworldCreature.Kind.CONDEMNED_SOUL && creature.soulStyle() == UnderworldCreature.SoulStyle.HURRICANE
                        && creature.worldObj.getClosestPlayerToEntity(creature, UnderworldConfig.simulationDistance) != null)
                    UnderworldHazards.wind(creature, UnderworldRegion.LUST, UnderworldHazards.sheltered(creature));
            }
            return;
        }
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
        if(props.underworldLanding != 0) return;
        if(!inside(player.worldObj)) {
            props.underworldFerryPassage = false;
            return;
        }
        UnderworldRestrictions.apply(player);
        if(props.underworldFerryPassage && !(player.ridingEntity instanceof UnderworldFerry)) {
            UnderworldFerry.Route route = props.underworldProgress.ferry == 2 ? UnderworldFerry.Route.STYX : UnderworldFerry.Route.ACHERON;
            recoverPassenger(player, route, route.far(player.posX));
        }
        UnderworldProgress.tick(player);
        UnderworldHazards.playerTick(player);
        if(player.ticksExisted % 20 != 0) return;
        UnderworldGreed.repairNearby(player);
        WorldServer world = player.getServerForPlayer();
        for(UnderworldFerry.Route route : UnderworldFerry.Route.values()) {
            if(player.getDistanceSq(route.west, route.deck, ROUTE_Z + 0.5) >= 24 * 24) continue;
            UnderworldFerry ferry = ensureFerry(world, route);
            if(route == UnderworldFerry.Route.ACHERON && UnderworldConfig.atmosphere && !props.underworldFerrymanSeen
                    && ferry != null && player.getDistanceSqToEntity(ferry.charon) < 12 * 12) {
                props.underworldFerrymanSeen = true;
                player.addChatMessage(new ChatComponentTranslation("underworld.ferryman"));
            }
        }
        if(UnderworldProgress.current(player) != UnderworldRegion.LEGACY) {
            maintainMinotaur(player, world);
            return;
        }
        int x = MathHelper.floor_double(player.posX), z = MathHelper.floor_double(player.posZ);
        Region region = Region.at(x, z);
        if(region == Region.STYX && player.isInWater() && !player.capabilities.disableDamage)
            player.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 0, true));
        if(UnderworldConfig.atmosphere && world.rand.nextInt(Math.max(1, UnderworldConfig.ambientInterval / 20)) == 0) ambient(world, player, region);
        if(world.getGameRules().getGameRuleBooleanValue("doMobSpawning") && world.rand.nextInt(100) < UnderworldConfig.spawnRate / 3)
            spawnSoul(world, player, x, z);
    }

    static UnderworldFerry ensureFerry(WorldServer world, UnderworldFerry.Route route) {
        WorldProviderUnderworld provider = (WorldProviderUnderworld) world.provider;
        UnderworldFerry ferry = provider.ferries[route.ordinal()];
        if(ferry != null && ferry.needsDockReset()) {
            ferry.retire();
            ferry = null;
        }
        if(ferry == null && world.blockExists(MathHelper.floor_double(route.west), MathHelper.floor_double(route.deck), ROUTE_Z))
            new UnderworldFerry(world).launch(provider, route);
        return provider.ferries[route.ordinal()];
    }

    @SubscribeEvent
    public void worldTick(TickEvent.WorldTickEvent event) {
        if(event.phase == TickEvent.Phase.END && !event.world.isRemote && inside(event.world))
            UnderworldPopulation.tick((WorldServer) event.world);
    }

    @SubscribeEvent
    public void forbidHostilesInLimbo(LivingSpawnEvent.CheckSpawn event) {
        if(event.entityLiving instanceof IMob && inside(event.world)
                && UnderworldRegion.at(MathHelper.floor_double(event.x), MathHelper.floor_double(event.z)) == UnderworldRegion.LIMBO)
            event.setResult(Event.Result.DENY);
    }

    private static void maintainMinotaur(EntityPlayerMP player, WorldServer world) {
        if(UnderworldProgress.current(player) != UnderworldRegion.VIOLENCE_OUTER) return;
        ChunkCoordinates home = UnderworldRegion.locate("minotaur");
        if(home == null || player.getDistanceSq(home.posX, home.posY, home.posZ) > 48 * 48
                || !world.blockExists(home.posX, home.posY, home.posZ)) return;
        for(Object entry : world.getEntitiesWithinAABB(EntityMinotaur.class,
                AxisAlignedBB.getBoundingBox(home.posX - 40, home.posY - 20, home.posZ - 40,
                        home.posX + 40, home.posY + 20, home.posZ + 40))) {
            if(((EntityMinotaur) entry).isUnderworldGuardian()) return;
        }
        spawnMinotaur(world, home);
    }

    static EntityMinotaur spawnMinotaur(WorldServer world, ChunkCoordinates home) {
        EntityMinotaur guardian = new EntityMinotaur(world);
        guardian.guardUnderworld(home);
        guardian.setLocationAndAngles(home.posX + 0.5, home.posY, home.posZ + 0.5, -90, 0);
        return world.spawnEntityInWorld(guardian) ? guardian : null;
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
        if(world.getEntitiesWithinAABB(EntityWanderingSoul.class, player.boundingBox.expand(32, 18, 32)).size()
                >= Math.min(5, UnderworldConfig.populationLimit)) return;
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
        if(inside(event.world)) for(UnderworldFerry ferry : ((WorldProviderUnderworld) event.world.provider).ferries)
            if(ferry != null && (event.entity == ferry || event.entity == ferry.charon)) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void unloadDock(ChunkEvent.Unload event) {
        if(event.world.isRemote || !inside(event.world)) return;
        for(UnderworldFerry ferry : ((WorldProviderUnderworld) event.world.provider).ferries) {
            if(ferry == null) continue;
            for(List entities : event.getChunk().entityLists) {
                if(!entities.contains(ferry) && !entities.contains(ferry.charon)) continue;
                ferry.retire();
                break;
            }
        }
    }

    @SubscribeEvent
    public void protectShore(BlockEvent.BreakEvent event) {
        if(inside(event.world) && protectedAt(event.x, event.y, event.z)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void protectShore(BlockEvent.PlaceEvent event) {
        if(inside(event.world) && protectedAt(event.x, event.y, event.z)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void protectShore(ExplosionEvent.Detonate event) {
        if(inside(event.world)) event.getAffectedBlocks().removeIf(p -> protectedAt(p.chunkPosX, p.chunkPosY, p.chunkPosZ));
    }

    private static boolean protectedAt(int x, int y, int z) {
        return UnderworldRegion.isProtected(x, y, z);
    }

    @SubscribeEvent
    public void useExit(PlayerInteractEvent event) {
        if(event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || !(event.entityPlayer instanceof EntityPlayerMP)
                || !inside(event.world)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.entityPlayer;
        if(player.getDistanceSq(event.x + 0.5, event.y + 0.5, event.z + 0.5) > 36 || !player.isEntityAlive()) return;
        if((UnderworldConfig.clearInventoryOnEntry || UnderworldConfig.clearInventoryOnEscape)
                && event.world.getBlock(event.x, event.y, event.z) == Blocks.ender_chest) {
            event.setCanceled(true);
            player.addChatMessage(new ChatComponentTranslation("underworld.ender_chest.barred"));
        } else if(event.x == EXIT_X && event.y == EXIT_Y && event.z == EXIT_Z) {
            event.setCanceled(true);
            if(!UnderworldConfig.requireEscape) release(player, true);
            else player.addChatMessage(new ChatComponentTranslation("underworld.legacy.altar"));
        } else if(UnderworldProgress.useBlock(player, event.x, event.y, event.z)) {
            event.setCanceled(true);
        }
    }

    static WorldServer world() {
        if(!UnderworldConfig.enabled || !DimensionManager.isDimensionRegistered(UnderworldConfig.dimension)) return null;
        WorldServer world = MinecraftServer.getServer().worldServerForDimension(UnderworldConfig.dimension);
        return world != null && inside(world) ? world : null;
    }

    static boolean release(EntityPlayerMP player, boolean completed) {
        if(completed && UnderworldProgress.greedBarsPassage(player, UnderworldRegion.LEGACY)) return false;
        WorldServer overworld = DimensionManager.getWorld(0);
        if(overworld == null) return false;
        ChunkCoordinates bed = player.getBedLocation(0);
        ChunkCoordinates target = bed == null ? null : EntityPlayer.verifyRespawnCoordinates(overworld, bed, player.isSpawnForced(0));
        if(target == null || !safeFooting(overworld, target.posX, target.posY, target.posZ)) {
            target = overworld.provider.getRandomizedSpawnPoint();
            resolveSurface(overworld, target);
        }
        HbmPlayerProps props = HbmPlayerProps.getData(player);
        props.underworldProgress.exiting = true;
        try {
            if(!land(player, overworld, target)) return false;
        } finally {
            props.underworldProgress.exiting = false;
        }
        props.underworldFerryPassage = props.underworldSpecialSentence = props.underworldSentence = false;
        props.underworldLanding = 0;
        UnderworldProgress.leave(player, completed);
        player.addChatMessage(new ChatComponentTranslation("underworld.escaped"));
        return true;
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

    static void recoverPassenger(EntityPlayerMP player, UnderworldFerry.Route route, boolean east) {
        HbmPlayerProps.getData(player).underworldFerryPassage = false;
        UnderworldProgress.state(player).ferry = 0;
        if(UnderworldProgress.greedBarsPassage(player, route == UnderworldFerry.Route.ACHERON ? UnderworldRegion.LEGACY : UnderworldRegion.WRATH)) {
            UnderworldProgress.respawn(player);
            return;
        }
        if(east) UnderworldProgress.arrivedByFerry(player, route);
        land(player, player.getServerForPlayer(), route.shore(east));
    }

    static boolean land(EntityPlayerMP player, WorldServer world, ChunkCoordinates target) {
        if(inside(world)) {
            target = findSafeLanding(world, target, UnderworldRegion.at(target.posX, target.posZ));
            if(target == null) return false;
        }
        int x = target.posX, y = target.posY, z = target.posZ;
        world.getChunkFromBlockCoords(x, z);
        WormTeleporter.transfer(player, world, x + 0.5, y, z + 0.5);
        if(player.worldObj != world || player.dimension != world.provider.dimensionId) return false;
        player.extinguish();
        player.setAir(300);
        player.fallDistance = 0;
        return true;
    }

    static ChunkCoordinates findSafeLanding(WorldServer world, ChunkCoordinates target, UnderworldRegion region) {
        if(target == null) return null;
        // Stay near the intended route and the regional arrival elevation. Never dig a new checkpoint out of old terrain.
        for(int radius = 0; radius <= 6; ++radius) for(int dx = -radius; dx <= radius; ++dx) for(int dz = -radius; dz <= radius; ++dz) {
            if(Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
            int x = target.posX + dx, z = target.posZ + dz;
            if(UnderworldRegion.at(x, z) != region) continue;
            world.getChunkFromBlockCoords(x, z);
            int y = target.posY;
            if(safeFooting(world, x, y, z)) return new ChunkCoordinates(x, y, z);
            for(int dy = 1; dy <= 2; dy++) {
                if(safeFooting(world, x, y + dy, z)) return new ChunkCoordinates(x, y + dy, z);
                if(safeFooting(world, x, y - dy, z)) return new ChunkCoordinates(x, y - dy, z);
            }
        }
        return null;
    }

    static ChunkCoordinates findRegionalLanding(WorldServer world, UnderworldRegion region) {
        ChunkCoordinates arrival = region.arrival();
        if(region == UnderworldRegion.LEGACY) return findSafeLanding(world, arrival, region);
        for(int offset = -12; offset <= 8; offset += 4) {
            int x = arrival.posX + offset;
            ChunkCoordinates safe = findSafeLanding(world,
                    new ChunkCoordinates(x, UnderworldRegion.floorOfRoad(x) + 1, arrival.posZ), region);
            if(safe != null) return safe;
        }
        return null;
    }

    static ChunkCoordinates restoreProtectedCheckpoint(WorldServer world, ChunkCoordinates point) {
        int x = point.posX, y = point.posY, z = point.posZ;
        world.getChunkFromBlockCoords(x, z);
        // Only the last-resort protected arrival may need repair if a damaged save has no walkable checkpoint.
        if(!safeFooting(world, x, y, z)) {
            world.setBlock(x, y - 1, z, Blocks.bedrock, 0, 3);
            world.setBlockToAir(x, y, z);
            world.setBlockToAir(x, y + 1, z);
        }
        return safeFooting(world, x, y, z) ? point : null;
    }

    private static boolean safeFooting(World world, int x, int y, int z) {
        return y > 0 && y < 254 && World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)
                && world.getBlock(x, y - 1, z) != Blocks.cactus
                && world.isAirBlock(x, y, z) && world.isAirBlock(x, y + 1, z);
    }
}
