package com.hbm.handler.restraint;

import com.hbm.config.WoodchipperConfig;
import com.hbm.items.ModItems;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** The villager owns the yield across releases, machines and chunk reloads. */
public final class VillagerFlesh {
    private static final String PAID = "hbmWoodchipperFlesh";
    private static final int YIELD = 5;

    private VillagerFlesh() { }

    public static int remaining(EntityVillager villager) {
        return YIELD - MathHelper.clamp_int(villager.getEntityData().getInteger(PAID), 0, YIELD);
    }

    public static void eject(EntityVillager villager, WoodchipperStage stage, Vec3 outlet, Vec3 direction) {
        World world = villager.worldObj;
        if(world.isRemote || !world.getGameRules().getGameRuleBooleanValue("doMobLoot")) return;
        // Cumulative targets also cover a fatal strike that skips one or more cuts.
        int target = stage == WoodchipperStage.LEGS ? 1 : stage == WoodchipperStage.TORSO ? 3
                : stage == WoodchipperStage.ARMS ? 4 : YIELD;
        int paid = YIELD - remaining(villager);
        if(paid >= target) return;

        String name = WoodchipperConfig.settings.villagerFleshItem;
        int separator = name.indexOf(':');
        Item item = separator > 0 && separator < name.length() - 1
                ? GameRegistry.findItem(name.substring(0, separator), name.substring(separator + 1)) : null;
        if(item == null) item = ModItems.flesh;
        if(item == null) return;

        NBTTagCompound data = villager.getEntityData();
        while(paid < target) {
            int count = Math.min(target - paid, item.getItemStackLimit());
            if(count <= 0) return;
            EntityItem drop = new EntityItem(world, outlet.xCoord, outlet.yCoord, outlet.zCoord, new ItemStack(item, count));
            drop.motionX = direction.xCoord * 0.2;
            drop.motionY = 0.12;
            drop.motionZ = direction.zCoord * 0.2;
            drop.delayBeforeCanPickup = 10;
            data.setInteger(PAID, paid + count);
            if(!world.spawnEntityInWorld(drop)) {
                data.setInteger(PAID, paid);
                return;
            }
            paid += count;
        }
    }
}
