package com.hbm.world.gen.component;

import java.util.Random;

import com.hbm.blocks.ModBlocks;
import com.hbm.config.StructureConfig.Feature;

import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.common.util.ForgeDirection;

public final class MeatProcessingFacility extends Component {
    // Fits within a single shifted 16x16 population window in every orientation.
    private static final int WIDTH = 13;
    private static final int DEPTH = 12;
    private static final int ROOF = 6;

    public MeatProcessingFacility() { }

    public MeatProcessingFacility(Random random, int x, int z) {
        super(random, x, 64, z, WIDTH - 1, ROOF, DEPTH - 1);
    }

    @Override public boolean addComponentParts(World world, Random random, StructureBoundingBox box) {
        if(hpos < 0 && !survey(world, box)) return false;
        fillWithAir(world, box, 0, 1, 0, WIDTH - 1, ROOF, DEPTH - 1);
        placeFoundationUnderneath(world, Blocks.stonebrick, 0, 0, 0, WIDTH - 1, DEPTH - 1, -1, box);
        fillWithBlocks(world, box, 0, 0, 0, 12, 0, 11, ModBlocks.concrete, ModBlocks.concrete, false);
        fillWithBlocks(world, box, 0, 1, 0, 12, 5, 11, ModBlocks.concrete, Blocks.air, false);
        fillWithBlocks(world, box, 0, ROOF, 0, 12, ROOF, 11, ModBlocks.block_steel, ModBlocks.block_steel, false);
        fillWithAir(world, box, 4, 1, 0, 7, 3, 0);

        fillWithBlocks(world, box, 2, 3, 11, 10, 3, 11, ModBlocks.reinforced_glass, Blocks.air, false);
        fillWithBlocks(world, box, 8, 1, 1, 8, 4, 10, ModBlocks.reinforced_glass, Blocks.air, false);
        fillWithAir(world, box, 8, 1, 3, 8, 2, 4);
        fillWithBlocks(world, box, 10, 1, 7, 11, 1, 9, ModBlocks.block_steel, Blocks.air, false);
        placeBlockAtCurrentPosition(world, Blocks.chest, facing(0, -1), 10, 2, 7, box);
        placeBlockAtCurrentPosition(world, Blocks.chest, facing(0, -1), 11, 2, 9, box);
        placeBlockAtCurrentPosition(world, Blocks.glowstone, 0, 5, 5, 3, box);
        placeBlockAtCurrentPosition(world, Blocks.glowstone, 0, 5, 5, 8, box);
        placeBlockAtCurrentPosition(world, Blocks.glowstone, 0, 10, 5, 7, box);

        // Loading chest, powered processor, and a separate collection chest.
        placeBlockAtCurrentPosition(world, Blocks.chest, facing(0, -1), 6, 1, 7, box);
        placeBlockAtCurrentPosition(world, Blocks.hopper, facing(1, 0), 5, 1, 7, box);
        placeBlockAtCurrentPosition(world, ModBlocks.machine_meat_processing, facing(0, -1), 5, 2, 7, box);
        placeBlockAtCurrentPosition(world, Blocks.hopper, ForgeDirection.DOWN.ordinal(), 5, 3, 7, box);
        placeBlockAtCurrentPosition(world, Blocks.chest, facing(0, -1), 5, 4, 7, box);
        fillWithBlocks(world, box, 0, 2, 7, 4, 2, 7, ModBlocks.red_cable, Blocks.air, false);
        return true;
    }

    private boolean survey(World world, StructureBoundingBox box) {
        if(!box.isVecInside(boundingBox.minX, 64, boundingBox.minZ)
                || !box.isVecInside(boundingBox.maxX, 64, boundingBox.maxZ)) return false;
        int lowest = 255;
        int highest = 0;
        for(int x = boundingBox.minX; x <= boundingBox.maxX; x++) {
            for(int z = boundingBox.minZ; z <= boundingBox.maxZ; z++) {
                int y = world.getTopSolidOrLiquidBlock(x, z);
                if(y < world.provider.getAverageGroundLevel() - 2 || y > 255 - ROOF
                        || world.getBlock(x, y, z).getMaterial().isLiquid()
                        || world.getBlock(x, y - 1, z).getMaterial().isLiquid()) return false;
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
                if(highest - lowest > 2) return false;
            }
        }
        int floor = highest - 1;
        if(!Feature.MEAT_PROCESSING_FACILITY.acceptsHeight(floor)) return false;
        hpos = floor;
        boundingBox.offset(0, hpos - boundingBox.minY, 0);
        return true;
    }

    private int facing(int x, int z) {
        int dx = getXWithOffset(x, z) - getXWithOffset(0, 0);
        int dz = getZWithOffset(x, z) - getZWithOffset(0, 0);
        if(dx > 0) return ForgeDirection.EAST.ordinal();
        if(dx < 0) return ForgeDirection.WEST.ordinal();
        return dz > 0 ? ForgeDirection.SOUTH.ordinal() : ForgeDirection.NORTH.ordinal();
    }
}
