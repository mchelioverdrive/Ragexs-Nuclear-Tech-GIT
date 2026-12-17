package com.hbm.world.underworld;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.network.play.server.S1FPacketSetExperience;
import net.minecraftforge.event.entity.item.ItemTossEvent;

import java.util.ArrayList;

final class UnderworldPossessions {
    private static final ThreadLocal<EntityPlayerMP> CLOSING_PLAYER = new ThreadLocal<>();

    static void clear(EntityPlayerMP player, boolean items, boolean experience) {
        if(items) {
            closeInventories(player);
            // RTM equipment and installed armor modifications are carried as vanilla item stacks.
            player.inventory.clearInventory(null, -1);
            player.inventory.markDirty();
            player.sendContainerToPlayer(player.inventoryContainer);
        }
        if(experience) {
            player.experience = 0F;
            player.experienceLevel = 0;
            player.experienceTotal = 0;
            player.playerNetServerHandler.sendPacket(new S1FPacketSetExperience(0F, 0, 0));
        }
    }

    private static void closeInventories(EntityPlayerMP player) {
        // Some crafting windows return their inputs on close through vanilla or Forge drop hooks.
        EntityPlayerMP previousPlayer = CLOSING_PLAYER.get();
        boolean previousCapture = player.captureDrops;
        ArrayList<EntityItem> previousDrops = player.capturedDrops;
        CLOSING_PLAYER.set(player);
        player.captureDrops = true;
        player.capturedDrops = new ArrayList<>();
        try {
            player.inventory.setItemStack(null);
            Container open = player.openContainer;
            player.closeScreen();
            if(open != player.inventoryContainer) player.inventoryContainer.onContainerClosed(player);
        } finally {
            player.captureDrops = previousCapture;
            player.capturedDrops = previousDrops;
            if(previousPlayer == null) CLOSING_PLAYER.remove();
            else CLOSING_PLAYER.set(previousPlayer);
        }
    }

    static void discardClosingDrop(ItemTossEvent event) {
        if(event.player != CLOSING_PLAYER.get()) return;
        // Forge's toss hook disables capture just before it posts the event.
        event.player.captureDrops = true;
        event.setCanceled(true);
    }
}
