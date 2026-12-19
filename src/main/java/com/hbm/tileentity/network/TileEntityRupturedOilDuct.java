package com.hbm.tileentity.network;

import api.hbm.fluid.IFluidConnector;
import api.hbm.fluidmk2.FluidNetEndpointRegistry;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.machine.MachineExecutionStrategy;
import com.hbm.tileentity.TileEntityLoadedBase;
import com.hbm.tileentity.machine.oil.OilInfrastructureFire;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

/** A severed connection that accepts a small buffer from adjacent oil lines. */
public class TileEntityRupturedOilDuct extends TileEntityLoadedBase implements IFluidConnector {
    private static final int TASK_BURN = 1;
    private final FluidTank oil = new FluidTank(Fluids.OIL, 8);
    private boolean capped;

    @Override
    public boolean canUpdate() { return false; }

    @Override
    public int getMachineExecutionStrategies() {
        return MachineExecutionStrategy.EVENT_DRIVEN | MachineExecutionStrategy.SCHEDULED;
    }

    @Override
    public void onMachineRuntimeDirty(int causes) {
        if(capped) return;
        for(ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            trySubscribe(Fluids.OIL, worldObj, xCoord + side.offsetX, yCoord + side.offsetY, zCoord + side.offsetZ, side);
        }
        if(oil.getFill() > 0) scheduleBurn();
    }

    @Override
    public void onMachineScheduledTransition(int taskType, int taskSlot, long dueTick) {
        if(taskType != TASK_BURN || capped || oil.getFill() == 0) return;
        OilInfrastructureFire.burn(this, oil);
        saveState();
        if(oil.getFill() > 0) scheduleBurn();
    }

    private void scheduleBurn() {
        scheduleMachineTransition(worldObj.getTotalWorldTime() + OilInfrastructureFire.INTERVAL, TASK_BURN, 0);
    }

    private void saveState() {
        worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    @Override
    public boolean canConnect(FluidType fluid, ForgeDirection side) {
        return !capped && fluid == Fluids.OIL && side != ForgeDirection.UNKNOWN;
    }

    @Override
    public long getDemand(FluidType fluid, int pressure) {
        return capped || fluid != Fluids.OIL || pressure != oil.getPressure() ? 0 : oil.getMaxFill() - oil.getFill();
    }

    @Override
    public long transferFluid(FluidType fluid, int pressure, long amount) {
        if(worldObj == null || worldObj.isRemote || isInvalid() || !isLoaded() || amount <= 0) return amount;
        int admitted = (int) Math.min(amount, getDemand(fluid, pressure));
        if(admitted <= 0) return amount;
        boolean wasEmpty = oil.getFill() == 0;
        oil.setFill(oil.getFill() + admitted);
        saveState();
        if(wasEmpty) scheduleBurn();
        return amount - admitted;
    }

    public void cap() {
        if(worldObj == null || worldObj.isRemote || capped) return;
        capped = true;
        cancelMachineTransition(TASK_BURN, 0);
        FluidNetEndpointRegistry.detach(this);
        saveState();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        capped = tag.getBoolean("capped");
        oil.readFromNBT(tag, "oil");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("capped", capped);
        oil.writeToNBT(tag, "oil");
    }
}
