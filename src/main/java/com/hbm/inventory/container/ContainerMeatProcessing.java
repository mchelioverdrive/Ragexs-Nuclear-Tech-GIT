package com.hbm.inventory.container;

import com.hbm.inventory.SlotNonRetarded;
import com.hbm.inventory.SlotTakeOnly;
import com.hbm.tileentity.machine.TileEntityMeatProcessing;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public final class ContainerMeatProcessing extends Container {
    private final TileEntityMeatProcessing plant;
    // Container fields are signed shorts on the wire. The energy capacity fits in one field.
    private final int[] lastFields = {-1, -1, -1};

    public ContainerMeatProcessing(InventoryPlayer player, TileEntityMeatProcessing plant) {
        this.plant = plant;
        addSlotToContainer(new SlotNonRetarded(plant, 0, 33, 34));
        for(int i = 1; i < TileEntityMeatProcessing.SLOT_COUNT; i++) {
            addSlotToContainer(new SlotTakeOnly(plant, i, 106 + (i - 1) * 20, 34));
        }
        for(int row = 0; row < 3; row++) {
            for(int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player, 9 + row * 9 + col, 8 + col * 18, 105 + row * 18));
            }
        }
        for(int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player, col, 8 + col * 18, 163));
        }
    }

    @Override public boolean canInteractWith(EntityPlayer player) { return plant.isUseableByPlayer(player); }

    @Override public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if(!slot.getHasStack()) return null;
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if(index < TileEntityMeatProcessing.SLOT_COUNT) {
            if(!mergeItemStack(stack, TileEntityMeatProcessing.SLOT_COUNT, inventorySlots.size(), true)) return null;
        } else {
            if(!plant.isItemValidForSlot(0, stack) || !mergeItemStack(stack, 0, 1, false)) return null;
        }
        if(stack.stackSize == 0) slot.putStack(null);
        else slot.onSlotChanged();
        slot.onPickupFromSlot(player, stack);
        return original;
    }

    @Override public void addCraftingToCrafters(ICrafting listener) {
        super.addCraftingToCrafters(listener);
        for(int field = 0; field < lastFields.length; field++) {
            listener.sendProgressBarUpdate(this, field, fieldValue(field));
        }
    }

    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for(int field = 0; field < lastFields.length; field++) {
            int value = fieldValue(field);
            if(lastFields[field] == value) continue;
            for(Object listener : crafters) ((ICrafting) listener).sendProgressBarUpdate(this, field, value);
            lastFields[field] = value;
        }
    }

    private int fieldValue(int field) {
        switch(field) {
        case 0: return plant.getProgress();
        case 1: return (int) plant.getStoredEnergyQuanta();
        case 2: return plant.getStatus();
        default: throw new IllegalArgumentException("Unknown meat processing GUI field: " + field);
        }
    }

    @Override @SideOnly(Side.CLIENT)
    public void updateProgressBar(int field, int value) { plant.applyGuiField(field, value); }
}
