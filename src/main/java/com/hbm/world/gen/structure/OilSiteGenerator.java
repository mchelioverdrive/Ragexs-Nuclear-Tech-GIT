package com.hbm.world.gen.structure;

import java.util.Random;

import com.hbm.blocks.BlockDummyable;
import com.hbm.blocks.ModBlocks;
import com.hbm.config.StructureConfig;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.tileentity.machine.oil.TileEntityOilDrillBase;
import com.hbm.tileentity.machine.storage.TileEntityMachineFluidTank;
import com.hbm.tileentity.network.TileEntityPipeBaseNT;
import com.hbm.util.fauxpointtwelve.DirPos;
import com.hbm.world.squirrelstapler.StaplerWorldType;

import cpw.mods.fml.common.IWorldGenerator;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.common.util.ForgeDirection;

/** Builds above actual oil ore after terrain and normal decoration are in place. */
public final class OilSiteGenerator implements IWorldGenerator {
    private static final int MIN = 1;
    private static final int MAX = 14;
    private static final int DRILL_X = 8;
    private static final int DRILL_Z = 7;
    private static final int[][] LEGS = {{2, 2}, {2, 13}, {13, 2}, {13, 13}};
    private static final ForgeDirection FACING = ForgeDirection.NORTH;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator, IChunkProvider chunks) {
        if(world.isRemote || world.provider.dimensionId != 0 || StaplerWorldType.suppressStructures(world)
                || !StructureConfig.allowedByMapFlag(world, StructureConfig.enableStructures)) return;
        if(!Feature.LAND_OIL_WELL.enabled(world) && !Feature.OFFSHORE_OIL_RIG.enabled(world)) return;

        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int x = baseX + DRILL_X;
        int z = baseZ + DRILL_Z;
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        boolean offshore = StructureSiteTerrain.isOcean(biome);
        Feature feature = offshore ? Feature.OFFSHORE_OIL_RIG : Feature.LAND_OIL_WELL;
        if(!feature.acceptsBiome(biome) || !feature.roll(world, random, chunkX, chunkZ, feature.frequency())) return;

        int surface = world.getHeightValue(x, z) - 1;
        int oilY = surveyBore(world, x, surface, z);
        if(oilY < 1) return;

        int floor = offshore ? surface + 4 : landFloor(world, baseX, baseZ);
        if(floor <= oilY || floor >= world.getHeight() - 10 || !feature.acceptsHeight(floor + 1)) return;
        if(!clearFootprint(world, baseX, baseZ, floor, offshore)) return;
        int[] seabed = null;
        if(offshore) {
            seabed = new int[LEGS.length];
            for(int i = 0; i < LEGS.length; i++) {
                seabed[i] = seabed(world, baseX + LEGS[i][0], surface, baseZ + LEGS[i][1]);
                if(seabed[i] < 0) return;
            }
        }
        if(!StructureSiteTerrain.reserveLand(world, new StructureBoundingBox(baseX + MIN, oilY,
                baseZ + MIN, baseX + MAX, floor + 10, baseZ + MAX), feature)) return;
        build(world, baseX, baseZ, floor, surface, oilY, seabed);
    }

    static boolean force(World world, int x, int y, int z, boolean offshore) {
        int baseX = x - DRILL_X, baseZ = z - DRILL_Z;
        int oilY = Math.max(1, y - 32);
        if(oilY >= y || !StructurePopulation.preparePlacement(world, new StructureBoundingBox(baseX + MIN, oilY,
                baseZ + MIN, baseX + MAX, y + 10, baseZ + MAX))) return false;
        int[] seabed = null;
        if(offshore) {
            seabed = new int[LEGS.length];
            for(int i = 0; i < LEGS.length; i++) {
                int terrain = StructureSiteTerrain.drySurface(world, baseX + LEGS[i][0], baseZ + LEGS[i][1]);
                seabed[i] = terrain >= 0 ? Math.min(y - 1, terrain - 1) : oilY;
            }
        }
        world.setBlock(x, oilY, z, ModBlocks.ore_oil, 0, 2);
        build(world, baseX, baseZ, y, y - 4, oilY, seabed);
        return true;
    }

    private static void build(World world, int baseX, int baseZ, int floor, int surface, int oilY, int[] seabed) {
        boolean offshore = seabed != null;
        if(offshore) buildLegs(world, baseX, baseZ, floor, surface, seabed);
        int x = baseX + DRILL_X, z = baseZ + DRILL_Z;
        buildDeck(world, baseX, floor, baseZ, offshore);
        for(int y = floor; y > oilY; y--) put(world, x, y, z, ModBlocks.oil_pipe);
        installEquipment(world, x, floor + 1, z, oilY, offshore);
    }

    private static int surveyBore(World world, int x, int y, int z) {
        for(; y >= 1; y--) {
            Block block = world.getBlock(x, y, z);
            if(block == ModBlocks.ore_oil && world.getBlockMetadata(x, y, z) == 0) return y;
            if(!naturalGround(block) && !water(block) && block != Blocks.air) break;
        }
        return -1;
    }

    private static int landFloor(World world, int baseX, int baseZ) {
        int low = world.getHeight();
        int high = 0;
        for(int dx = MIN; dx <= MAX; dx++) {
            for(int dz = MIN; dz <= MAX; dz++) {
                int x = baseX + dx;
                int z = baseZ + dz;
                int y = StructureSiteTerrain.landSurface(world, x, z) - 1;
                if(y < 0 || !naturalGround(world.getBlock(x, y, z))) return -1;
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        int approach = StructureSiteTerrain.landSurface(world, baseX + MAX + 1, baseZ + DRILL_Z) - 1;
        return approach >= 0 && high - low <= 1 && Math.abs(high - approach) <= 1
            && naturalGround(world.getBlock(baseX + MAX + 1, approach, baseZ + DRILL_Z)) ? high : -1;
    }

    private static boolean clearFootprint(World world, int baseX, int baseZ, int floor, boolean offshore) {
        for(int dx = MIN; dx <= MAX; dx++) {
            for(int dz = MIN; dz <= MAX; dz++) {
                int x = baseX + dx;
                int z = baseZ + dz;
                if(offshore && (world.getHeightValue(x, z) != floor - 3
                        || !water(world.getBlock(x, floor - 4, z)) || !water(world.getBlock(x, floor - 8, z)))) return false;
                for(int y = offshore ? floor : floor + 1; y <= floor + 10; y++) {
                    Block block = world.getBlock(x, y, z);
                    if(block != Blocks.air && (offshore || block != Blocks.tallgrass && block != Blocks.deadbush
                            && block != Blocks.snow_layer && block != Blocks.red_flower && block != Blocks.yellow_flower)) return false;
                }
            }
        }
        return true;
    }

    private static int seabed(World world, int x, int surface, int z) {
        int y = surface;
        while(y >= surface - 40 && water(world.getBlock(x, y, z))) y--;
        return y >= surface - 40 && surface - y >= 8 && naturalGround(world.getBlock(x, y, z)) ? y : -1;
    }

    private static boolean naturalGround(Block block) {
        return block == Blocks.stone || block == Blocks.dirt || block == Blocks.grass || block == Blocks.sand
            || block == Blocks.sandstone || block == Blocks.gravel || block == Blocks.clay || block == Blocks.hardened_clay
            || block == Blocks.stained_hardened_clay || block == Blocks.mycelium || block == ModBlocks.ore_oil_sand
            || block == ModBlocks.stone_porous;
    }

    private static boolean water(Block block) {
        return block == Blocks.water || block == Blocks.flowing_water;
    }

    private static void buildLegs(World world, int baseX, int baseZ, int floor, int surface, int[] seabed) {
        for(int i = 0; i < LEGS.length; i++) {
            int x = baseX + LEGS[i][0];
            int z = baseZ + LEGS[i][1];
            for(int y = seabed[i] + 1; y < floor; y++) put(world, x, y, z, Blocks.iron_block);
        }
        for(int y = surface; y <= floor; y++)
            world.setBlock(baseX + MAX, y, baseZ + 13, Blocks.ladder, ForgeDirection.EAST.ordinal(), 2);
    }

    private static void buildDeck(World world, int baseX, int floor, int baseZ, boolean offshore) {
        for(int dx = MIN; dx <= MAX; dx++) {
            for(int dz = MIN; dz <= MAX; dz++) {
                boolean entrance = dx == MAX && (offshore ? dz == 13 : dz == DRILL_Z || dz == DRILL_Z + 1);
                int x = baseX + dx;
                int z = baseZ + dz;
                if(offshore && entrance) continue;
                if(!offshore && world.getHeightValue(x, z) == floor) put(world, x, floor - 1, z, ModBlocks.concrete);

                Block deck = offshore && (dx == MIN || dz == MIN || dz == MAX) ? ModBlocks.steel_grate : ModBlocks.concrete;
                put(world, x, floor, z, deck);
                if(dx == MIN || dx == MAX || dz == MIN || dz == MAX) {
                    if(!entrance) put(world, x, floor + 1, z, Blocks.iron_bars);
                } else if(world.getBlock(x, floor + 1, z) != Blocks.air) {
                    world.setBlock(x, floor + 1, z, Blocks.air, 0, 2);
                }
            }
        }

        // Open-sided maintenance shelter with a clear path from the deck entrance.
        for(int dx = 10; dx <= 13; dx++) {
            for(int dz = 4; dz <= 10; dz++) put(world, baseX + dx, floor + 4, baseZ + dz, ModBlocks.steel_beam);
        }
        for(int dz : new int[] {4, 10}) {
            for(int dy = 1; dy <= 3; dy++) put(world, baseX + 13, floor + dy, baseZ + dz, ModBlocks.steel_beam);
        }
        put(world, baseX + 12, floor + 1, baseZ + 5, Blocks.crafting_table);
        put(world, baseX + 12, floor + 1, baseZ + 9, Blocks.chest);
        world.setBlock(baseX + 12, floor + 1, baseZ + 6, Blocks.torch, 5, 2);
        world.setBlock(baseX + 12, floor + 1, baseZ + 8, Blocks.torch, 5, 2);
    }

    private static void installEquipment(World world, int x, int y, int z, int oilY, boolean offshore) {
        BlockDummyable block = (BlockDummyable) (offshore ? ModBlocks.machine_well : ModBlocks.machine_pumpjack);
        block.placeGenerated(world, x, y, z, FACING);
        TileEntityOilDrillBase drill = (TileEntityOilDrillBase) world.getTileEntity(x, y, z);
        drill.setCasedOilDepth(oilY);
        drill.setStoredEnergyQuanta(drill.getEnergyCapacityQuanta());

        DirPos[] ports = drill.getConPos();
        installStorage(world, y, z - 4, ports[offshore ? 3 : 0], Fluids.OIL);
        installStorage(world, y, z + 5, ports[offshore ? 2 : 1], Fluids.RAW_NATURAL_GAS);
    }

    private static void installStorage(World world, int y, int tankZ, DirPos port, FluidType fluid) {
        int pipeX = port.getX();
        int tankX = pipeX + 1;
        ((BlockDummyable) ModBlocks.machine_fluidtank).placeGenerated(world, tankX, y, tankZ, FACING);
        TileEntityMachineFluidTank tank = (TileEntityMachineFluidTank) world.getTileEntity(tankX, y, tankZ);
        tank.tank.setTankType(fluid);
        tank.markDirty();

        // The port lines up with a corner proxy on the tank's facing edge.
        int step = port.getDir().offsetZ;
        int end = tankZ - step;
        for(int z = port.getZ(); (end - z) * step > 0; z += step) {
            put(world, pipeX, y, z, ModBlocks.fluid_duct_neo);
            ((TileEntityPipeBaseNT) world.getTileEntity(pipeX, y, z)).setType(fluid);
        }
    }

    private static void put(World world, int x, int y, int z, Block block) {
        world.setBlock(x, y, z, block, 0, 2);
    }
}
