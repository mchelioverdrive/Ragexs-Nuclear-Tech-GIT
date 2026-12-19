package com.hbm.world.gen.structure;

import java.util.Random;

import com.hbm.util.fauxpointtwelve.Rotation;
import com.hbm.world.gen.component.Component;
import com.hbm.world.gen.structure.SettlementPlan.Column;
import com.hbm.world.gen.structure.SettlementPlan.Plot;
import com.hbm.world.gen.structure.SettlementPlan.State;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;

/** Uses the residential lot plans in scattered structures' existing population windows. */
public abstract class ResidentialComponent extends Component {
    private static final int HALF_WIDTH = 11, DEPTH = 26, HEIGHT = 13;
    protected boolean residentialPlan;

    protected ResidentialComponent() { }

    protected ResidentialComponent(Random random, int x, int z) {
        super(random, x, 64, z, HALF_WIDTH * 2, HEIGHT, DEPTH - 1);
        residentialPlan = true;
    }

    @Override protected void func_143012_a(NBTTagCompound nbt) {
        super.func_143012_a(nbt);
        nbt.setBoolean("ResidentialPlan", residentialPlan);
    }

    @Override protected void func_143011_b(NBTTagCompound nbt) {
        super.func_143011_b(nbt);
        residentialPlan = nbt.getBoolean("ResidentialPlan");
    }

    @Override public boolean prepareSurface(World world) {
        if(!residentialPlan) return super.prepareSurface(world);
        if(hpos != -1) return hpos >= 0;
        int floor = StructureSiteTerrain.landAverage(world, boundingBox, 1, 4) - 1;
        if(floor < 0 || floor + HEIGHT >= world.getActualHeight()) {
            hpos = -2;
            return false;
        }
        hpos = floor;
        boundingBox.offset(0, hpos - boundingBox.minY, 0);
        return true;
    }

    protected boolean placeResidence(World world, StructureBoundingBox window, int variant, boolean desert) {
        if(!prepareSurface(world)) return false;
        Rotation rotation = Rotation.values()[coordBaseMode];
        int x = (coordBaseMode == 0 || coordBaseMode == 3 ? boundingBox.minX : boundingBox.maxX)
            + (coordBaseMode == 0 ? HALF_WIDTH : coordBaseMode == 2 ? -HALF_WIDTH : 0);
        int z = (coordBaseMode == 0 || coordBaseMode == 1 ? boundingBox.minZ : boundingBox.maxZ)
            + (coordBaseMode == 1 ? HALF_WIDTH : coordBaseMode == 3 ? -HALF_WIDTH : 0);
        long seed = world.getSeed() ^ x * 341873128712L ^ z * 132897987541L;
        SettlementPlan plan = new SettlementPlan();
        SettlementBuildings.house(new Plot(plan, HALF_WIDTH, DEPTH, x, hpos, z, rotation), variant, new Random(seed), desert);
        for(Column column : plan.columns.values()) {
            if(!window.isVecInside(column.x, column.y, column.z)) continue;
            int floor = column.y + column.bottom;
            for(int y = floor - 1; y > 0 && !world.getBlock(column.x, y, column.z).getMaterial().blocksMovement(); y--)
                world.setBlock(column.x, y, column.z, Blocks.stone, 0, 2);
            int top = Math.max(column.top, world.getHeightValue(column.x, column.z) - column.y - 1);
            for(int layer = column.bottom; layer <= top; layer++) {
                State state = column.at(layer);
                int y = column.y + layer;
                Block block = desert && state.block == Blocks.grass ? Blocks.sand : state.block;
                boolean changed = world.setBlock(column.x, y, column.z, block, state.meta, 2);
                if(block == Blocks.chest) world.setBlockMetadataWithNotify(column.x, y, column.z, state.meta, 2);
                if(changed && state.lootPool != null) SettlementGenerator.fillLoot(world, column.x, y, column.z, state.lootPool);
            }
        }
        return true;
    }
}
