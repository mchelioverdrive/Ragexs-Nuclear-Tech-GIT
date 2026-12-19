package com.hbm.entity.mob.alien;

import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.hbm.config.SpaceConfig;
import com.hbm.dim.duna.WorldProviderDuna;
import com.hbm.dim.duna.biome.BiomeGenBaseDuna;
import com.hbm.dim.eve.WorldProviderEve;
import com.hbm.dim.eve.biome.BiomeGenBaseEve;
import com.hbm.dim.laythe.WorldProviderLaythe;
import com.hbm.dim.laythe.biome.BiomeGenBaseLaythe;
import com.hbm.dim.trait.CBT_Atmosphere;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.main.MainRegistry;

import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.ForgeEventFactory;

public final class AlienSpawning {
    private static final int ROLL_INTERVAL = 200;

    enum Habitat {
        LAYTHE(WorldProviderLaythe.class, () -> SpaceConfig.laytheDimension,
            () -> BiomeGenBaseLaythe.europaPlains, () -> Fluids.AIR, 0.08D, 0.16D, 0.65D,
            () -> SpaceConfig.prismGrazerSpawnChance, EntityAlien.PrismGrazer.class, EntityAlien.PrismGrazer::new, 4, false),
        DUNA(WorldProviderDuna.class, () -> SpaceConfig.dunaDimension,
            () -> BiomeGenBaseDuna.dunaLowlands, () -> Fluids.DUNAAIR, 0.003D, 0.003D, 0.04D,
            () -> SpaceConfig.rillbackSpawnChance, EntityAlien.Rillback.class, EntityAlien.Rillback::new, 2, true),
        EVE(WorldProviderEve.class, () -> SpaceConfig.eveDimension,
            () -> BiomeGenBaseEve.eveSeismicPlains, () -> Fluids.EVEAIR, 45D, 45D, 140D,
            () -> SpaceConfig.cinderSkitterSpawnChance, EntityAlien.CinderSkitter.class, EntityAlien.CinderSkitter::new, 3, true);

        private final Class<? extends WorldProvider> provider;
        private final IntSupplier dimension;
        private final Supplier<BiomeGenBase> biome;
        private final Supplier<FluidType> gas;
        private final double gasMinimum, pressureMinimum, pressureMaximum;
        private final IntSupplier chance;
        private final Class<? extends EntityAlien> entityClass;
        private final Function<World, EntityAlien> create;
        private final int localCap;
        private final boolean peacefulExcluded;

        Habitat(Class<? extends WorldProvider> provider, IntSupplier dimension, Supplier<BiomeGenBase> biome,
                Supplier<FluidType> gas, double gasMinimum, double pressureMinimum, double pressureMaximum,
                IntSupplier chance, Class<? extends EntityAlien> entityClass, Function<World, EntityAlien> create,
                int localCap, boolean peacefulExcluded) {
            this.provider = provider;
            this.dimension = dimension;
            this.biome = biome;
            this.gas = gas;
            this.gasMinimum = gasMinimum;
            this.pressureMinimum = pressureMinimum;
            this.pressureMaximum = pressureMaximum;
            this.chance = chance;
            this.entityClass = entityClass;
            this.create = create;
            this.localCap = localCap;
            this.peacefulExcluded = peacefulExcluded;
        }

        private boolean isNativeWorld(World world) {
            return provider.isInstance(world.provider) && world.provider.dimensionId == dimension.getAsInt();
        }

        boolean permits(World world, int x, int z) {
            return isNativeWorld(world) && chance.getAsInt() > 0 && world.getBiomeGenForCoords(x, z) == biome.get()
                && (!peacefulExcluded || world.difficultySetting != EnumDifficulty.PEACEFUL);
        }

        boolean supports(CBT_Atmosphere atmosphere) {
            if (atmosphere == null || !atmosphere.hasFluid(gas.get(), gasMinimum)) return false;
            double pressure = atmosphere.getPressure();
            return pressure >= pressureMinimum && pressure <= pressureMaximum;
        }
    }

    public static int registerEntities(int id) {
        EntityRegistry.registerModEntity(EntityAlien.PrismGrazer.class, "prism_grazer", id++, MainRegistry.instance, 80, 3, true);
        EntityRegistry.registerModEntity(EntityAlien.Rillback.class, "rillback", id++, MainRegistry.instance, 80, 3, true);
        EntityRegistry.registerModEntity(EntityAlien.CinderSkitter.class, "cinder_skitter", id++, MainRegistry.instance, 80, 3, true);
        return id;
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        World world = event.world;
        if (event.phase != TickEvent.Phase.END || world.isRemote || world.getTotalWorldTime() % ROLL_INTERVAL != 0
                || world.playerEntities.isEmpty() || !world.getGameRules().getGameRuleBooleanValue("doMobSpawning")) return;

        for (Habitat habitat : Habitat.values()) {
            if (habitat.isNativeWorld(world) && (!habitat.peacefulExcluded || world.difficultySetting != EnumDifficulty.PEACEFUL)
                    && world.rand.nextInt(100) < habitat.chance.getAsInt()) {
                trySpawn(world, habitat);
                return;
            }
        }
    }

    private void trySpawn(World world, Habitat habitat) {
        EntityPlayer player = (EntityPlayer) world.playerEntities.get(world.rand.nextInt(world.playerEntities.size()));
        if (!player.isEntityAlive() || player.capabilities.disableDamage) return;
        if (world.getEntitiesWithinAABB(habitat.entityClass, player.boundingBox.expand(96, 64, 96)).size() >= habitat.localCap) return;

        for (int attempt = 0; attempt < 6; attempt++) {
            double angle = world.rand.nextDouble() * Math.PI * 2D;
            int radius = 32 + world.rand.nextInt(25);
            int x = MathHelper.floor_double(player.posX + Math.cos(angle) * radius);
            int z = MathHelper.floor_double(player.posZ + Math.sin(angle) * radius);
            if (!world.checkChunksExist(x - 2, 0, z - 2, x + 2, world.getHeight() - 1, z + 2)
                    || !habitat.permits(world, x, z)) continue;
            int y = world.getTopSolidOrLiquidBlock(x, z);
            if (Math.abs(y - player.posY) > 24D || world.getClosestPlayer(x + 0.5D, y, z + 0.5D, 28D) != null) continue;

            EntityAlien alien = habitat.create.apply(world);
            alien.setLocationAndAngles(x + 0.5D, y, z + 0.5D, world.rand.nextFloat() * 360F, 0F);
            if (!alien.getCanSpawnHere() || ForgeEventFactory.canEntitySpawn(alien, world, x + 0.5F, y, z + 0.5F) == Result.DENY) continue;
            alien.onSpawnWithEgg(null);
            if (world.spawnEntityInWorld(alien)) return;
        }
    }
}
