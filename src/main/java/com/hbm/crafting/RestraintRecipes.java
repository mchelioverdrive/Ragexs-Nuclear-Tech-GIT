package com.hbm.crafting;

import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.machine.BlockRestraintDevice.Kind;
import com.hbm.items.ModItems;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

public final class RestraintRecipes {
    private RestraintRecipes() { }
    public static void register() {
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModItems.handcuffs), "S S", "SCS", 'S', "ingotSteel", 'C', ModItems.plate_steel));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModItems.straight_jacket), "W W", "WSW", "WWW", 'W', Blocks.wool, 'S', Items.string));
        // Syringes are manufactured in the assembler/reactor; each dart now costs a full syringe.
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(ModItems.tranquilizer_dart), ModItems.tranquilizer_syringe, ModItems.ingot_steel, Items.feather));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModItems.taser), "SCC", "SBR", "I  ",
                'S', ModItems.plate_steel, 'C', ModItems.coil_copper, 'B', ModItems.battery_generic, 'R', Items.redstone, 'I', ModItems.ingot_rubber));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBlocks.guillotine), "WSW", "W W", "WWW", 'W', "plankWood", 'S', ModItems.plate_steel));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBlocks.brazen_bull), "BBB", "BFB", "BSB", 'B', "ingotBronze", 'F', Blocks.furnace, 'S', ModItems.plate_steel));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBlocks.electric_chair), " WC", "SWS", "SRS", 'W', "plankWood", 'C', ModItems.wire_copper, 'R', Items.redstone, 'S', ModItems.plate_steel));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBlocks.injection_table), "WWW", "SCS", "S S", 'W', Blocks.wool, 'S', ModItems.plate_steel, 'C', ModItems.syringe_empty));
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(ModItems.noose), Items.lead, Items.string));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBlocks.hanging_station), "LLL", "L L", "PPP", 'L', "logWood", 'P', "plankWood"));

        device(Kind.IRON_MAIDEN, "SSS", "SIS", "SSS", 'S', ModItems.plate_steel, 'I', Items.iron_door);
        device(Kind.STONE_PRESS, "CCC", "W W", "WWW", 'C', Blocks.cobblestone, 'W', "plankWood");
        device(Kind.BOILING_CAULDRON, "S S", "SCS", "SFS", 'S', ModItems.plate_steel, 'C', Items.cauldron, 'F', Blocks.iron_bars);
        device(Kind.ROMAN_CANDLE, " T ", " L ", "PPP", 'T', Items.string, 'L', "logWood", 'P', "plankWood");
        device(Kind.CRUCIFIXION, "TLT", " L ", "PPP", 'T', Items.string, 'L', "logWood", 'P', "plankWood");
        device(Kind.IMMUREMENT, " I ", "SSS", 'I', Blocks.iron_bars, 'S', Blocks.stonebrick);
        device(Kind.HEAD_CRUSHER, "SPS", "S S", "ISI", 'S', ModItems.plate_steel, 'P', Blocks.piston, 'I', "ingotIron");
        device(Kind.WAIST_CHOP, "PSP", "W W", "WWW", 'P', Blocks.piston, 'S', ModItems.plate_steel, 'W', "plankWood");
        device(Kind.IMPALEMENT, " I ", " L ", "PPP", 'I', "ingotIron", 'L', "logWood", 'P', "plankWood");
        device(Kind.BREAKING_WHEEL, "PP ", "PTP", " PP", 'P', "plankWood", 'T', Items.lead);
        device(Kind.ISHIKOZUME, "SIS", "S S", "SSS", 'S', Blocks.stonebrick, 'I', Blocks.iron_bars);
        device(Kind.RIB_HANGING, "ISI", "L L", "PPP", 'I', Blocks.iron_bars, 'S', ModItems.plate_steel, 'L', "logWood", 'P', "plankWood");
        device(Kind.SAWING, "ISI", "W W", "WWW", 'I', "ingotIron", 'S', ModItems.plate_steel, 'W', "plankWood");
        device(Kind.POENA_CULLEI, "TWT", "W W", "WWW", 'T', Items.string, 'W', Blocks.wool);
    }

    private static void device(Kind kind, Object... recipe) {
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBlocks.executionDevices.get(kind)), recipe));
    }
}
