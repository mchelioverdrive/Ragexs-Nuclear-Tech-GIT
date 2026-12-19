package com.hbm.world.bible;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.hbm.blocks.ModBlocks;
import com.hbm.config.BibleConfig;
import com.hbm.explosion.ExplosionTerrainAccess;
import com.hbm.handler.restraint.RestraintState;
import com.hbm.particle.helper.IParticleCreator;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.village.Village;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;

public final class BibleEvents {
    private final Map<World, Schedule> schedules = new IdentityHashMap<>();

    public static void register() {
        if (!BibleConfig.enabled) return;
        BibleEvents events = new BibleEvents();
        FMLCommonHandler.instance().bus().register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (!event.world.isRemote) schedules.remove(event.world);
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer)
                || !BibleConfig.allowsDimension(event.world.provider.dimensionId)) return;
        WorldServer world = (WorldServer) event.world;
        if (world.playerEntities.isEmpty()) return;
        Schedule schedule = schedules.computeIfAbsent(world, key -> new Schedule());
        if (schedule.active != null) {
            if (schedule.active.tick(world)) schedule.active = null;
            return;
        }
        for (int offset = 0; offset < schedule.types.length; offset++) {
            int i = (schedule.first + offset) % schedule.types.length;
            Type type = schedule.types[i];
            int interval = type.interval();
            if (interval == 0 || (type != Type.LOCUSTS && !editsAllowed(world))) continue;
            long now = world.getTotalWorldTime();
            if (schedule.next[i] == 0) schedule.next[i] = now + interval;
            if (now < schedule.next[i]) continue;
            schedule.next[i] = now + Math.min(interval, 200);
            EntityPlayer player = (EntityPlayer) world.playerEntities.get(world.rand.nextInt(world.playerEntities.size()));
            if (player instanceof FakePlayer || !player.isEntityAlive()) continue;
            int x = MathHelper.floor_double(player.posX);
            int y = MathHelper.floor_double(player.posY);
            int z = MathHelper.floor_double(player.posZ);
            if (!BibleConfig.contains(x, z)) continue;
            if (type == Type.SALT ? petrify(world, x, y, z) : start(world, schedule, type, x, y, z)) {
                schedule.next[i] = now + interval;
                schedule.first = (i + 1) % schedule.types.length;
                return;
            }
        }
    }

    private enum Type {
        LOCUSTS, SALT, FISSURE, CITY;

        int interval() {
            switch (this) {
                case LOCUSTS: return BibleConfig.locustInterval;
                case SALT: return BibleConfig.saltInterval;
                case FISSURE: return BibleConfig.fissureInterval;
                case CITY: return BibleConfig.cityInterval;
                default: throw new AssertionError(this);
            }
        }
    }

    private static final class Schedule {
        final Type[] types = Type.values();
        final long[] next = new long[types.length];
        int first;
        EventRun active;
    }

    private static boolean start(WorldServer world, Schedule schedule, Type type, int x, int y, int z) {
        if (type == Type.CITY) {
            Village village = world.villageCollectionObj.findNearestVillage(x, y, z, 16);
            if (village == null) return false;
            ChunkCoordinates center = village.getCenter();
            x = center.posX;
            y = center.posY;
            z = center.posZ;
        } else {
            x += world.rand.nextInt(25) - 12;
            z += world.rand.nextInt(25) - 12;
            if (!BibleConfig.contains(x, z)) return false;
            int surface = surface(world, x, z);
            if (surface < 2 || surface > 254 || Math.abs(surface - y) > 16) return false;
            y = surface;
        }
        if (!BibleConfig.contains(x, z) || !loaded(world, x, z)) return false;
        schedule.active = new EventRun(type, x, y, z, world.rand.nextBoolean() ? 1 : -1, world.rand.nextBoolean());
        world.playSoundEffect(x + .5, y + .5, z + .5,
                type == Type.LOCUSTS ? "mob.silverfish.say" : "ambient.weather.thunder", 1F, .7F);
        return true;
    }

    private static final class EventRun {
        final Type type;
        final int x, y, z, direction;
        final boolean alongX;
        int cursor, age, columnTop;

        EventRun(Type type, int x, int y, int z, int direction, boolean alongX) {
            this.type = type;
            this.x = x;
            this.y = y;
            this.z = z;
            this.direction = direction;
            this.alongX = alongX;
        }

        boolean tick(WorldServer world) {
            if (type == Type.LOCUSTS) return swarm(world);
            if (!editsAllowed(world)) return true;
            if (age++ % 20 == 0 && loaded(world, x, z)) {
                world.func_147487_a(type == Type.CITY ? "largesmoke" : "cloud", x + .5, y + 1, z + .5, 18, 3, 1, 3, .04);
            }
            int size = type == Type.FISSURE ? 31 * 3 * 6 : 33 * 33 * 12;
            for (int checked = 0; checked < BibleConfig.blocksPerTick && cursor < size; checked++, cursor++) {
                if (type == Type.FISSURE) {
                    int step = cursor / 18 - 15;
                    int offset = cursor / 6 % 3 - 1 + MathHelper.floor_double(2 * Math.sin(step * .28));
                    int bx = x + (alongX ? step : offset);
                    int bz = z + (alongX ? offset : step);
                    // Keep each column's cut stable as its top blocks disappear.
                    if (cursor % 6 == 0) {
                        columnTop = BibleConfig.contains(bx, bz) ? Math.min(y + 3, surface(world, bx, bz) - 1) : -1;
                    }
                    int by = columnTop - cursor % 6;
                    remove(world, type, bx, by, bz);
                } else {
                    int dx = cursor / 12 / 33 - 16;
                    int dz = cursor / 12 % 33 - 16;
                    if (dx * dx + dz * dz > 256 || ((dx * 17 ^ dz * 31) & 7) < 2) continue;
                    remove(world, type, x + dx, y + 9 - cursor % 12, z + dz);
                }
            }
            return cursor >= size;
        }

        private boolean swarm(WorldServer world) {
            if (age++ % 5 == 0) {
                int drift = direction * (age / 10 - 10);
                int cx = x + (alongX ? drift : 0);
                int cz = z + (alongX ? 0 : drift);
                if (BibleConfig.contains(cx, cz) && loaded(world, cx, cz)) {
                    int top = surface(world, cx, cz);
                    NBTTagCompound visual = new NBTTagCompound();
                    visual.setString("type", "bibleLocusts");
                    visual.setDouble("driftX", alongX ? direction * .10 : 0);
                    visual.setDouble("driftZ", alongX ? 0 : direction * .10);
                    IParticleCreator.sendPacket(world, cx + .5, top + 1.5, cz + .5, 40, visual);
                    if (editsAllowed(world)) {
                        for (int i = 0; i < Math.min(8, BibleConfig.blocksPerTick); i++) {
                            int bx = cx + world.rand.nextInt(7) - 3;
                            int bz = cz + world.rand.nextInt(7) - 3;
                            if (!BibleConfig.contains(bx, bz) || !loaded(world, bx, bz)) continue;
                            // Crops sit above farmland and don't raise the opaque height map.
                            remove(world, type, bx, surface(world, bx, bz), bz);
                        }
                    }
                }
            }
            return age >= 200;
        }
    }

    private static boolean petrify(WorldServer world, int x, int y, int z) {
        if (BibleConfig.blocksPerTick < 2) return false;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x - 16, y - 5, z - 16, x + 17, y + 6, z + 17);
        List<?> villagers = world.getEntitiesWithinAABB(EntityVillager.class, area);
        for (int i = 0; i < Math.min(16, villagers.size()); i++) {
            EntityVillager host = (EntityVillager) villagers.get(i);
            if (host.getClass() != EntityVillager.class || !host.isEntityAlive() || !host.onGround || host.isChild()
                    || host.hasCustomNameTag() || host.isTrading() || host.ridingEntity != null || host.riddenByEntity != null
                    || RestraintState.get(host).active()) continue;
            int bx = MathHelper.floor_double(host.posX);
            int by = MathHelper.floor_double(host.boundingBox.minY);
            int bz = MathHelper.floor_double(host.posZ);
            if (by < 1 || by > 254 || !BibleConfig.contains(bx, bz) || !loaded(world, bx, bz)
                    || world.getBlock(bx, by, bz) != Blocks.air || world.getBlock(bx, by + 1, bz) != Blocks.air
                    || !World.doesBlockHaveSolidTopSurface(world, bx, by - 1, bz)) continue;
            AxisAlignedBB pillar = AxisAlignedBB.getBoundingBox(bx, by, bz, bx + 1, by + 2, bz + 1);
            if (!world.checkNoEntityCollision(pillar, host)) continue;
            FakePlayer actor = FakePlayerFactory.getMinecraft(world);
            if (!world.canMineBlock(actor, bx, by, bz) || !world.canMineBlock(actor, bx, by + 1, bz)) continue;
            BlockSnapshot foot = BlockSnapshot.getBlockSnapshot(world, bx, by, bz);
            BlockSnapshot head = BlockSnapshot.getBlockSnapshot(world, bx, by + 1, bz);
            Block salt = ModBlocks.salt_pillar;
            if (!world.setBlock(bx, by, bz, salt, 0, 0)) continue;
            boolean committed = false;
            try {
                if (!world.setBlock(bx, by + 1, bz, salt, 0, 0)
                        || ForgeEventFactory.onPlayerMultiBlockPlace(actor, Arrays.asList(foot, head), ForgeDirection.UP).isCanceled()
                        || !editsAllowed(world) || !host.isEntityAlive()
                        || world.getBlock(bx, by, bz) != salt || world.getBlock(bx, by + 1, bz) != salt
                        || !host.boundingBox.intersectsWith(pillar) || !world.checkNoEntityCollision(pillar, host)) return false;
                host.setDead();
                committed = true;
            } finally {
                if (!committed) {
                    if (world.getBlock(bx, by + 1, bz) == salt) head.restore(true, false);
                    if (world.getBlock(bx, by, bz) == salt) foot.restore(true, false);
                }
            }
            world.markBlockForUpdate(bx, by, bz);
            world.markBlockForUpdate(bx, by + 1, bz);
            world.func_147487_a("cloud", bx + .5, by + 1, bz + .5, 16, .3, .7, .3, .02);
            return true;
        }
        return false;
    }

    private static void remove(WorldServer world, Type type, int x, int y, int z) {
        if (y < 1 || y > 254 || !BibleConfig.contains(x, z) || !loaded(world, x, z)) return;
        Block block = world.getBlock(x, y, z);
        if (!affected(type, block)) return;
        int meta = world.getBlockMetadata(x, y, z);
        if (block.hasTileEntity(meta) || world.getTileEntity(x, y, z) != null || block.getBlockHardness(world, x, y, z) < 0) return;
        FakePlayer actor = FakePlayerFactory.getMinecraft(world);
        if (!world.canMineBlock(actor, x, y, z)
                || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(x, y, z, world, block, meta, actor))) return;
        if (editsAllowed(world) && loaded(world, x, z) && world.getBlock(x, y, z) == block
                && world.getBlockMetadata(x, y, z) == meta && world.getTileEntity(x, y, z) == null) {
            world.setBlock(x, y, z, Blocks.air, 0, 2);
        }
    }

    private static boolean affected(Type type, Block block) {
        if (type == Type.LOCUSTS) return block instanceof BlockCrops;
        if (type == Type.FISSURE) return block == Blocks.grass || block == Blocks.dirt || block == Blocks.stone
                || block == Blocks.sand || block == Blocks.gravel || block == Blocks.sandstone || block == Blocks.clay;
        return block == Blocks.planks || block == Blocks.log || block == Blocks.cobblestone
                || block == Blocks.sandstone || block == Blocks.oak_stairs || block == Blocks.stone_stairs
                || block == Blocks.sandstone_stairs || block == Blocks.glass_pane || block == Blocks.fence;
    }

    private static boolean editsAllowed(World world) {
        return BibleConfig.blocksPerTick > 0 && world.getGameRules().getGameRuleBooleanValue("mobGriefing");
    }

    private static boolean loaded(WorldServer world, int x, int z) {
        return ExplosionTerrainAccess.loaded(world, x >> 4, z >> 4) != null;
    }

    private static int surface(WorldServer world, int x, int z) {
        Chunk chunk = ExplosionTerrainAccess.loaded(world, x >> 4, z >> 4);
        return chunk == null ? -1 : chunk.getHeightValue(x & 15, z & 15);
    }
}
