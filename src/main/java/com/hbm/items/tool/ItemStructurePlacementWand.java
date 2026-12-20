package com.hbm.items.tool;

import java.util.Locale;
import java.util.Random;

import com.hbm.config.StructureConfig.Feature;
import com.hbm.lib.RefStrings;
import com.hbm.main.MainRegistry;
import com.hbm.world.gen.structure.StructureWands.QueuedPlacement;

import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.Facing;
import net.minecraft.world.World;

public final class ItemStructurePlacementWand extends Item {
    private final Feature feature;
    private final QueuedPlacement placement;
    private final String name;

    public ItemStructurePlacementWand(Feature feature, QueuedPlacement placement) {
        this.feature = feature;
        this.placement = placement;
        this.name = displayName(feature);
        setUnlocalizedName("structure_wand_" + feature.name().toLowerCase(Locale.ROOT));
        setTextureName(RefStrings.MODID + ":wand_s");
        setMaxStackSize(1);
        setCreativeTab(MainRegistry.consumableTab);
        setFull3D();
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return name + " Structure Wand";
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        return !world.isRemote && use(player, world, x, y, z, side);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        return world.isRemote || use(player, world, x, y, z, side);
    }

    private boolean use(EntityPlayer player, World world, int x, int y, int z, int side) {
        if(!player.capabilities.isCreativeMode && !player.canCommandSenderUseCommand(2, "rtmstructure")) {
            tell(player, "Creative mode or operator permission is required.");
            return true;
        }
        if(side < 0 || side >= Facing.offsetsXForSide.length) return false;
        x += Facing.offsetsXForSide[side];
        y += Facing.offsetsYForSide[side];
        z += Facing.offsetsZForSide[side];
        try {
            Random random = new Random(world.getSeed() ^ x * 341873128712L ^ z * 132897987541L ^ y ^ feature.ordinal());
            tell(player, placement.place(player, world, random, x, y, z));
        } catch(CommandException rejected) {
            tell(player, rejected.getMessage());
        } catch(RuntimeException failure) {
            MainRegistry.logger.error("Structure wand failed for " + feature + " at " + x + "," + y + "," + z, failure);
            tell(player, "Placement failed at " + x + ", " + y + ", " + z + ". See the server log.");
        }
        return true;
    }

    private void tell(EntityPlayer player, String message) {
        player.addChatMessage(new ChatComponentText(name + " — " + message));
    }

    private static String displayName(Feature feature) {
        switch(feature) {
        case TOMB: return "Small Pyramid";
        case IMPACT_CRATER: return "Meteor Impact Crater";
        case DESERT_RESEARCH_SITE: return "Dry Basin Field Annex";
        case UNDERGROUND_RESEARCH: return "Underground Research Facility";
        case ATOM: return "Desert Power Plant";
        case RADIO: return "Radio Station";
        case VAULT: return "Arctic Vault";
        case JUNGLE: return "Jungle Temple";
        default:
            StringBuilder name = new StringBuilder();
            for(String word : feature.name().toLowerCase(Locale.ROOT).split("_")) {
                if(name.length() > 0) name.append(' ');
                name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
            return name.toString();
        }
    }
}
