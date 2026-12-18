package com.hbm.entity.mob;

import com.hbm.inventory.container.ContainerRestaurant;
import com.hbm.main.MainRegistry;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

public class EntityRestaurantVillager extends EntityVillager {
    public static final String SPAWN_MARKER = "restaurant_villager";
    private static final int LINE_COUNT = 5;
    private int lastLine = -1;

    public EntityRestaurantVillager(World world) {
        super(world, 0);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if(!isEntityAlive() || isChild()) return false;
        if(!worldObj.isRemote) {
            player.openGui(MainRegistry.instance, ContainerRestaurant.GUI_ID, worldObj, getEntityId(), 0, 0);
        }
        return true;
    }

    public int fillOrder(int requested, int menuSize) {
        if(rand.nextInt(5) == 0) return requested;
        int substitute = rand.nextInt(menuSize - 1);
        return substitute < requested ? substitute : substitute + 1;
    }

    public void announceOrder(EntityPlayer player) {
        int line = rand.nextInt(lastLine < 0 ? LINE_COUNT : LINE_COUNT - 1);
        if(lastLine >= 0 && line >= lastLine) line++;
        lastLine = line;
        player.addChatMessage(new ChatComponentTranslation("restaurant.rtm.dialogue." + line));
    }
}
