package com.hbm.entity.mob;

import com.hbm.items.food.RestaurantMenu;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;

public class EntityRestaurantVillager extends EntityVillager {
    public static final String SPAWN_MARKER = "restaurant_villager";
    private static final int LINE_COUNT = 5;
    private int lastLine = -1;
    private MerchantRecipeList menu;

    public EntityRestaurantVillager(World world) {
        super(world, 0);
    }

    @Override
    public MerchantRecipeList getRecipes(EntityPlayer player) {
        if(menu == null) menu = RestaurantMenu.createOffers();
        return menu;
    }

    @Override
    public void useRecipe(MerchantRecipe recipe) {
        // Fixed menu prices and unlimited stock replace the villager's rotating offers.
        livingSoundTime = -getTalkInterval();
        playSound("mob.villager.yes", getSoundVolume(), getSoundPitch());
        EntityPlayer customer = getCustomer();
        if(!worldObj.isRemote && customer != null) announceOrder(customer);
    }

    private void announceOrder(EntityPlayer player) {
        int line = rand.nextInt(lastLine < 0 ? LINE_COUNT : LINE_COUNT - 1);
        if(lastLine >= 0 && line >= lastLine) line++;
        lastLine = line;
        player.addChatMessage(new ChatComponentTranslation("restaurant.rtm.dialogue." + line));
    }
}
