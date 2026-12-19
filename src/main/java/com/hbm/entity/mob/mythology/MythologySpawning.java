package com.hbm.entity.mob.mythology;

import com.hbm.config.MythologyConfig;
import com.hbm.dim.BiomeGenBaseCelestial;
import com.hbm.entity.EntityMappings;
import com.hbm.lib.RefStrings;
import com.hbm.main.MainRegistry;
import com.hbm.world.squirrelstapler.StaplerWorldType;

import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import net.minecraftforge.event.ForgeEventFactory;

public final class MythologySpawning {
    public static void registerEntities(int id) {
        register(EntityMinotaur.class, "minotaur", id++, 104, 0x49291D, 0xDBB570);
        register(EntityGoldenRam.class, "golden_ram", id++, 104, 0xE7A536, 0xFFF0A6);
        register(EntityCetus.class, "cetus", id++, 208, 0x1B4E4D, 0x73C3AC);
        register(EntityCharybdis.class, "charybdis", id++, 176, 0x2F1F3C, 0xA96B98);
        register(EntityChimera.class, "chimera", id, 112, 0xAA632D, 0x66743C);
    }

    private static void register(Class<? extends EntityLiving> entity, String name, int id, int range, int shell, int spots) {
        EntityRegistry.registerGlobalEntityID(entity, RefStrings.MODID + "." + name, EntityRegistry.findGlobalUniqueEntityId(), shell, spots);
        EntityRegistry.registerModEntity(entity, name, id, MainRegistry.instance, range, 2, true);
    }

    public static void registerBiomeSpawns() {
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (biome == null || biome instanceof BiomeGenBaseCelestial || biome == BiomeGenBase.sky) continue;
            if (MythologyConfig.CHIMERA.canSpawnNaturally() && rocky(biome)) {
                if (biome == BiomeGenBase.hell) {
                    EntityRegistry.addSpawn(EntityChimera.class, MythologyConfig.CHIMERA.spawnWeight, 1, 1, EnumCreatureType.monster, biome);
                } else {
                    EntityMappings.addSpawn(EntityChimera.class, MythologyConfig.CHIMERA.spawnWeight, 1, 1, EnumCreatureType.monster, biome);
                }
            }
        }
    }

    private static boolean ocean(World world, int x, int z) {
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        return !(biome instanceof BiomeGenBaseCelestial) && BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
            && !BiomeDictionary.isBiomeOfType(biome, Type.RIVER) && !BiomeDictionary.isBiomeOfType(biome, Type.BEACH);
    }

    static boolean oceanBasin(World world, int x, int surface, int z, int radius, int depth) {
        if (surface < depth + 1 || surface >= world.getHeight()
                || !world.checkChunksExist(x - radius, surface - depth, z - radius, x + radius, surface, z + radius)) return false;
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                // The visible water surface must be continuous. Sample depth on a four-block grid.
                if (world.getBlock(x + dx, surface - 1, z + dz).getMaterial() != Material.water
                        || world.getBlock(x + dx, surface, z + dz).getMaterial() != Material.air) return false;
                if (dx % 4 != 0 || dz % 4 != 0) continue;
                if (!ocean(world, x + dx, z + dz)) return false;
                for (int y = surface - 2; y >= surface - depth; y--) {
                    if (world.getBlock(x + dx, y, z + dz).getMaterial() != Material.water) return false;
                }
            }
        }
        return true;
    }

    private static void trySeaEncounter(World world, EntityPlayer player, boolean cetus) {
        int chance = cetus ? MythologyConfig.cetusSpawnChance : MythologyConfig.charybdisSpawnChance;
        if (chance == 0 || !(cetus ? MythologyConfig.CETUS : MythologyConfig.CHARYBDIS).canSpawnNaturally()
                || world.rand.nextInt(chance) != 0 || !ocean(world, MathHelper.floor_double(player.posX), MathHelper.floor_double(player.posZ))) return;
        double angle = world.rand.nextDouble() * Math.PI * 2;
        int radius = 56 + world.rand.nextInt(17);
        int x = MathHelper.floor_double(player.posX + Math.cos(angle) * radius);
        int z = MathHelper.floor_double(player.posZ + Math.sin(angle) * radius);
        if (!world.blockExists(x, 1, z) || !ocean(world, x, z)) return;
        int surface = world.getPrecipitationHeight(x, z);
        int y = surface - (cetus ? 16 : 9);
        if (y < 1 || Math.abs(player.posY - y) > 60 || world.getClosestPlayer(x + 0.5, y, z + 0.5, 40) != null) return;
        int separation = cetus ? MythologyConfig.cetusSeparation : MythologyConfig.charybdisSeparation;
        MythicOceanTerritories territories = MythicOceanTerritories.get(world);
        if (territories.reserved(cetus, x, z, separation)) return;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x - separation, 0, z - separation,
            x + separation, world.getHeight(), z + separation);
        Class<? extends EntityMythicSeaMonster> species = cetus ? EntityCetus.class : EntityCharybdis.class;
        for (Object entry : world.getEntitiesWithinAABB(species, area)) {
            EntityMythicSeaMonster existing = (EntityMythicSeaMonster) entry;
            double dx = existing.posX - x, dz = existing.posZ - z;
            if (existing.isEntityAlive() && dx * dx + dz * dz < (double) separation * separation) return;
        }
        EntityMythicSeaMonster creature = cetus ? new EntityCetus(world) : new EntityCharybdis(world);
        creature.setLocationAndAngles(x + 0.5, y, z + 0.5, world.rand.nextFloat() * 360F, 0);
        if (!creature.getCanSpawnHere()
                || ForgeEventFactory.canEntitySpawn(creature, world, x + 0.5F, y, z + 0.5F) == Result.DENY) return;
        creature.onSpawnWithEgg(null);
        if (world.spawnEntityInWorld(creature)) {
            territories.reserve(creature, cetus, x, z);
            creature.markNaturalEncounter();
        }
    }
    private static boolean rocky(BiomeGenBase biome) {
        return biome == BiomeGenBase.hell || BiomeDictionary.isBiomeOfType(biome, Type.MOUNTAIN)
            || BiomeDictionary.isBiomeOfType(biome, Type.MESA) || biome == BiomeGenBase.stoneBeach;
    }

    static boolean chimeraHabitat(World world, int x, int y, int z) {
        if (world.provider.dimensionId != 0 && world.provider.dimensionId != -1) return false;
        if (!world.checkChunksExist(x - 2, 0, z - 2, x + 2, world.getHeight() - 1, z + 2)) return false;
        if (!rocky(world.getBiomeGenForCoords(x, z)) || !World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)) return false;
        if (world.provider.dimensionId == -1) return world.getBlock(x, y - 1, z) == Blocks.netherrack;
        // Mountain and mesa populations stay near the exposed terrain instead of filling caves below their biomes.
        return y >= world.getTopSolidOrLiquidBlock(x, z) - 4 && world.getBlock(x, y - 1, z).getMaterial() != Material.wood;
    }

    /** A sparse loaded-chunk roll avoids the much more frequent passive groups generated with new chunks. */
    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        World world = event.world;
        if (event.phase != TickEvent.Phase.END || world.isRemote || world.provider.dimensionId != 0
                || !world.getGameRules().getGameRuleBooleanValue("doMobSpawning") || world.playerEntities.isEmpty()
                || StaplerWorldType.suppressStructures(world)) return;
        long tick = world.getTotalWorldTime();
        if (tick % 1200 == 371 && world.difficultySetting != EnumDifficulty.PEACEFUL) {
            EntityPlayer player = (EntityPlayer) world.playerEntities.get(world.rand.nextInt(world.playerEntities.size()));
            if (MythicCombat.prey(player)) {
                trySeaEncounter(world, player, true);
                trySeaEncounter(world, player, false);
            }
        }
        if (tick % 600 != 173 || !MythologyConfig.RAM.canSpawnNaturally()
                || world.rand.nextInt(240) >= MythologyConfig.RAM.spawnWeight) return;
        EntityPlayer player = (EntityPlayer) world.playerEntities.get(world.rand.nextInt(world.playerEntities.size()));
        if (!MythicCombat.prey(player) || player.posY < 48
                || !world.getEntitiesWithinAABB(EntityGoldenRam.class, player.boundingBox.expand(96, 48, 96)).isEmpty()) return;
        for (int attempt = 0; attempt < 6; attempt++) {
            double angle = world.rand.nextDouble() * Math.PI * 2;
            int radius = 33 + world.rand.nextInt(28);
            int x = MathHelper.floor_double(player.posX + Math.cos(angle) * radius);
            int z = MathHelper.floor_double(player.posZ + Math.sin(angle) * radius);
            if (!world.checkChunksExist(x - 2, 0, z - 2, x + 2, world.getHeight() - 1, z + 2)) continue;
            int y = world.getTopSolidOrLiquidBlock(x, z);
            if (Math.abs(player.posY - y) > 28 || world.getBlock(x, y - 1, z) != Blocks.grass
                    || world.getClosestPlayer(x + 0.5, y, z + 0.5, 30) != null) continue;
            EntityGoldenRam ram = new EntityGoldenRam(world);
            ram.setLocationAndAngles(x + 0.5, y, z + 0.5, world.rand.nextFloat() * 360F, 0);
            if (ForgeEventFactory.canEntitySpawn(ram, world, x + 0.5F, y, z + 0.5F) == Result.DENY || !ram.getCanSpawnHere()) continue;
            ram.onSpawnWithEgg(null);
            if (world.spawnEntityInWorld(ram)) return;
        }
    }
}
