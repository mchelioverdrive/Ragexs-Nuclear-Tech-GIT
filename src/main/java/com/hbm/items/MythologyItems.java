package com.hbm.items;

import com.hbm.lib.RefStrings;
import com.hbm.main.MainRegistry;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public final class MythologyItems {
    public static Item minotaurHorn, goldenFleece, cetusTooth, charybdisPearl, chimeraFang;

    private MythologyItems() { }

    public static void register() {
        minotaurHorn = material("minotaur_horn");
        goldenFleece = material("golden_fleece");
        cetusTooth = material("cetus_tooth");
        charybdisPearl = material("charybdis_pearl");
        chimeraFang = material("chimera_fang");
        GameRegistry.addShapelessRecipe(new ItemStack(Items.golden_apple, 1, 1),
            new ItemStack(Items.golden_apple, 1, 0), goldenFleece);
    }

    private static Item material(String name) {
        Item item = new Item().setUnlocalizedName(name).setTextureName(RefStrings.MODID + ":" + name)
            .setCreativeTab(MainRegistry.partsTab);
        GameRegistry.registerItem(item, item.getUnlocalizedName());
        return item;
    }
}
