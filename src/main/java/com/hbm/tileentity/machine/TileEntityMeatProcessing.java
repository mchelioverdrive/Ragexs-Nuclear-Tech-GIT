package com.hbm.tileentity.machine;

import api.hbm.energymk2.EnergyUnits;
import api.hbm.energymk2.IEnergyReceiverMK2;
import com.hbm.inventory.container.ContainerMeatProcessing;
import com.hbm.inventory.gui.GUIMeatProcessing;
import com.hbm.inventory.recipes.MeatProcessingRecipes;
import com.hbm.inventory.recipes.MeatProcessingRecipes.Recipe;
import com.hbm.tileentity.IGUIProvider;
import com.hbm.tileentity.TileEntityMachineBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public final class TileEntityMeatProcessing extends TileEntityMachineBase implements IEnergyReceiverMK2, IGUIProvider {
    public static final int SLOT_COUNT = 4;
    public static final int PROCESS_TICKS = 100;
    public static final long CAPACITY = 24_000;
    public static final long DEMAND_WATTS = 1_200;
    private static final long ENERGY_PER_TICK = DEMAND_WATTS / 10;
    private static final int[] SIDED_SLOTS = {0, 1, 2, 3};
    private static final String[] STATUS_KEYS = {"idle", "input", "blocked", "power", "running"};

    private long energy;
    private int progress;
    private int status;
    private String activeRecipe = "";

    public TileEntityMeatProcessing() {
        super(SLOT_COUNT);
    }

    @Override public String getName() { return "tile.machine_meat_processing.name"; }

    @Override public void updateEntity() {
        if(worldObj.isRemote) return;
        for(ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            trySubscribe(worldObj, xCoord + dir.offsetX, yCoord + dir.offsetY, zCoord + dir.offsetZ, dir);
        }

        ItemStack input = slots[0];
        Recipe recipe = MeatProcessingRecipes.find(input);
        String recipeKey = recipe == null ? "" : recipe.key();
        if(!recipeKey.equals(activeRecipe)) {
            activeRecipe = recipeKey;
            if(progress > 0) {
                progress = 0;
                markChanged();
            }
        }

        if(recipe == null) status = 0;
        else if(input.stackSize < recipe.inputCount()) status = 1;
        else if(!hasOutputSpace(recipe)) status = 2;
        else if(energy < ENERGY_PER_TICK) status = 3;
        else {
            status = 4;
            setStoredEnergyQuanta(energy - ENERGY_PER_TICK);
            if(++progress == PROCESS_TICKS) {
                process(recipe);
                progress = 0;
            }
        }
    }

    private boolean hasOutputSpace(Recipe recipe) {
        for(int slot = 1; slot < SLOT_COUNT; slot++) {
            ItemStack output = recipe.output(slot - 1);
            ItemStack existing = slots[slot];
            if(output != null && existing != null && (!existing.isItemEqual(output)
                    || !ItemStack.areItemStackTagsEqual(existing, output)
                    || existing.stackSize + output.stackSize > Math.min(getInventoryStackLimit(), existing.getMaxStackSize())))
                return false;
        }
        return true;
    }

    private void process(Recipe recipe) {
        decrStackSize(0, recipe.inputCount());
        for(int slot = 1; slot < SLOT_COUNT; slot++) {
            ItemStack output = recipe.output(slot - 1);
            if(output == null) continue;
            if(slots[slot] == null) setInventorySlotContents(slot, output.copy());
            else {
                slots[slot].stackSize += output.stackSize;
                onInventorySlotChanged(slot);
            }
        }
    }

    @Override public int[] getAccessibleSlotsFromSide(int side) { return SIDED_SLOTS; }
    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot == 0 && MeatProcessingRecipes.find(stack) != null;
    }
    @Override public boolean canExtractItem(int slot, ItemStack stack, int side) { return slot > 0 && slot < SLOT_COUNT; }

    @Override protected void onInventorySlotChanged(int slot) {
        super.onInventorySlotChanged(slot);
        if(worldObj != null && !worldObj.isRemote) markChanged();
    }

    @Override public long getStoredEnergyQuanta() { return energy; }
    @Override public long getEnergyCapacityQuanta() { return CAPACITY; }
    @Override public void setStoredEnergyQuanta(long value) {
        long stored = Math.max(0, Math.min(CAPACITY, value));
        if(energy == stored) return;
        energy = stored;
        markPowerNetDirty();
        if(worldObj != null && !worldObj.isRemote) markChanged();
    }

    public int getProgress() { return progress; }
    public int getStatus() { return status; }
    public String getStatusKey() { return "gui.meat_processing." + STATUS_KEYS[status]; }

    @SideOnly(Side.CLIENT)
    public void applyGuiField(int field, int value) {
        switch(field) {
        case 0: progress = value; break;
        case 1: energy = value; break;
        case 2: status = value; break;
        default: break;
        }
    }

    @Override public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        energy = Math.max(0, Math.min(CAPACITY, EnergyUnits.readEnergyQuanta(nbt, "power")));
        progress = Math.max(0, Math.min(PROCESS_TICKS - 1, nbt.getInteger("progress")));
        activeRecipe = nbt.getString("activeRecipe");
    }

    @Override public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        EnergyUnits.writeEnergyQuanta(nbt, energy);
        nbt.setInteger("progress", progress);
        nbt.setString("activeRecipe", activeRecipe);
    }

    @Override public Container provideContainer(int id, EntityPlayer player, World world, int x, int y, int z) {
        return new ContainerMeatProcessing(player.inventory, this);
    }

    @Override @SideOnly(Side.CLIENT)
    public Object provideGUI(int id, EntityPlayer player, World world, int x, int y, int z) {
        return new GUIMeatProcessing(player.inventory, this);
    }
}
