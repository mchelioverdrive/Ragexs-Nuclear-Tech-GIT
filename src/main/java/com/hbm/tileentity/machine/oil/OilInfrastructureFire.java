package com.hbm.tileentity.machine.oil;

import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.inventory.fluid.trait.FT_Polluting;
import com.hbm.inventory.fluid.trait.FluidTrait.FluidReleaseType;
import com.hbm.tileentity.IRepairable.EnumExtinguishType;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;

public final class OilInfrastructureFire {
    public static final int INTERVAL = 20;

    private OilInfrastructureFire() { }

    public static boolean hasFuel(FluidTank tank) {
        return tank.getTankType() == Fluids.OIL && tank.getFill() > 0;
    }

    public static boolean isSuppressant(EnumExtinguishType type) {
        return type == EnumExtinguishType.FOAM || type == EnumExtinguishType.CO2;
    }

    public static void burn(TileEntity source, FluidTank tank) {
        if(!(source.getWorldObj() instanceof WorldServer) || !hasFuel(tank)) return;
        WorldServer world = (WorldServer) source.getWorldObj();
        int amount = Math.max(1, tank.getFill() / 200);
        tank.setFill(tank.getFill() - amount);
        FT_Polluting.pollute(world, source.xCoord, source.yCoord, source.zCoord, Fluids.OIL, FluidReleaseType.BURN, amount);

        double x = source.xCoord + 0.5;
        double y = source.yCoord + 1.1;
        double z = source.zCoord + 0.5;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x - 1.5, y - 1, z - 1.5, x + 1.5, y + 2, z + 1.5);
        for(Object object : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            EntityLivingBase living = (EntityLivingBase) object;
            if(!living.isImmuneToFire() && !(living instanceof EntityPlayer && ((EntityPlayer) living).capabilities.disableDamage))
                living.setFire(2);
        }
        world.func_147487_a("flame", x, y, z, 2, 0.23, 0.2, 0.23, 0.02);
        world.func_147487_a("largesmoke", x, y + 0.4, z, 2, 0.22, 0.25, 0.22, 0.02);
    }
}
