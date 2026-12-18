package com.hbm.inventory.container;

import com.hbm.entity.mob.EntityRestaurantVillager;
import com.hbm.items.ModItems;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;

public class ContainerRestaurant extends Container {
    public static final int GUI_ID = 422;

    public enum MenuItem {
        NUGGET(5), QUESADILLA(7), ICE_CREAM(5);

        public final int price;

        MenuItem(int price) {
            this.price = price;
        }

        public ItemStack createServing() {
            switch(this) {
            case NUGGET: return new ItemStack(ModItems.nugget);
            case QUESADILLA: return new ItemStack(ModItems.quesadilla);
            case ICE_CREAM: return new ItemStack(ModItems.s_cream);
            default: throw new AssertionError(this);
            }
        }
    }

    private final EntityRestaurantVillager cashier;

    public ContainerRestaurant(EntityPlayer player, EntityRestaurantVillager cashier) {
        this.cashier = cashier;
        for(int row = 0; row < 3; row++) {
            for(int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, col + row * 9 + 9, 8 + col * 18, 97 + row * 18));
            }
        }
        for(int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, 8 + col * 18, 155));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return cashier.isEntityAlive() && !cashier.isChild() && player.worldObj == cashier.worldObj
                && player.getDistanceSqToEntity(cashier) <= 64D;
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int button) {
        MenuItem[] menu = MenuItem.values();
        if(player.worldObj.isRemote || !canInteractWith(player) || button < 0 || button >= menu.length) return false;

        int price = menu[button].price;
        InventoryPlayer inventory = player.inventory;
        int remaining = price;
        boolean hasSpace = false;
        for(ItemStack stack : inventory.mainInventory) {
            if(stack == null) {
                hasSpace = true;
            } else if(remaining > 0 && stack.getItem() == Items.emerald) {
                if(stack.stackSize <= remaining) hasSpace = true;
                remaining -= Math.min(remaining, stack.stackSize);
            }
        }

        if(remaining > 0 || !hasSpace) {
            String key = remaining > 0 ? "restaurant.rtm.needEmeralds" : "restaurant.rtm.needSpace";
            player.addChatMessage(new ChatComponentTranslation(key, price));
            return false;
        }

        ItemStack serving = menu[cashier.fillOrder(button, menu.length)].createServing();
        remaining = price;
        for(int slot = 0; slot < inventory.mainInventory.length && remaining > 0; slot++) {
            ItemStack stack = inventory.mainInventory[slot];
            if(stack == null || stack.getItem() != Items.emerald) continue;
            int paid = Math.min(stack.stackSize, remaining);
            inventory.decrStackSize(slot, paid);
            remaining -= paid;
        }

        if(!inventory.addItemStackToInventory(serving)) player.dropPlayerItemWithRandomChoice(serving, false);
        cashier.announceOrder(player);
        return true;
    }
}
