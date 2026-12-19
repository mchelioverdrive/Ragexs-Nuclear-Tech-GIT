package com.hbm.inventory.recipes;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.hbm.inventory.RecipesCommon.AStack;
import com.hbm.inventory.RecipesCommon.ComparableStack;
import com.hbm.inventory.recipes.loader.SerializableRecipe;
import com.hbm.items.ModItems;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public final class MeatProcessingRecipes extends SerializableRecipe {
    private static final String[] OUTPUT_KEYS = {"meat", "fat", "byproduct"};
    private static final List<Recipe> RECIPES = new ArrayList<>();
    private static final HashMap<AStack, ItemStack[]> NEI_RECIPES = new LinkedHashMap<>();

    public static Recipe find(ItemStack input) {
        if(input != null) {
            for(Recipe recipe : RECIPES) {
                if(recipe.input.matchesRecipe(input, true)) return recipe;
            }
        }
        return null;
    }

    @Override public String getFileName() { return "hbmMeatProcessing.json"; }
    @Override public Object getRecipeObject() { return RECIPES; }
    @Override public void deleteRecipes() {
        RECIPES.clear();
        NEI_RECIPES.clear();
    }

    @Override public void registerDefaults() {
        register(Items.beef, 1, Items.leather);
        register(Items.porkchop, 2, null);
        register(Items.chicken, 1, Items.feather);
        add(new ComparableStack(ModItems.flesh, 2), new ItemStack[] {
            new ItemStack(ModItems.processed_human_meat, 2),
            new ItemStack(ModItems.animal_fat),
            null
        });
    }

    private void register(Item input, int fat, Item byproduct) {
        add(new ComparableStack(input, 2), new ItemStack[] {
            new ItemStack(ModItems.processed_meat, 2),
            new ItemStack(ModItems.animal_fat, fat),
            byproduct == null ? null : new ItemStack(byproduct)
        });
    }

    @Override public void readRecipe(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        AStack input = readAStack(json.getAsJsonArray("input"));
        if(input.stacksize < 1 || input.stacksize > 64
                || input instanceof ComparableStack && ((ComparableStack) input).item == ModItems.nothing)
            throw new IllegalArgumentException("Invalid meat processing input");
        ItemStack[] outputs = new ItemStack[OUTPUT_KEYS.length];
        for(int i = 0; i < outputs.length; i++) {
            String key = OUTPUT_KEYS[i];
            if(!json.has(key)) continue;
            ItemStack stack = readItemStack(json.getAsJsonArray(key));
            if(stack.getItem() == ModItems.nothing || stack.stackSize < 1 || stack.stackSize > stack.getMaxStackSize())
                throw new IllegalArgumentException("Invalid meat processing output: " + key);
            outputs[i] = stack;
        }
        if(outputs[0] == null) throw new IllegalArgumentException("Meat processing recipes require a meat output");
        add(input, outputs);
    }

    private void add(AStack input, ItemStack[] outputs) {
        Recipe recipe = new Recipe(input, outputs);
        recipe.key = accountingKey(recipe);
        RECIPES.add(recipe);
        NEI_RECIPES.put(input, outputs);
    }

    @Override public void writeRecipe(Object value, JsonWriter writer) throws IOException {
        Recipe recipe = (Recipe) value;
        writer.name("input");
        writeAStack(recipe.input, writer);
        for(int i = 0; i < OUTPUT_KEYS.length; i++) {
            if(recipe.outputs[i] == null) continue;
            writer.name(OUTPUT_KEYS[i]);
            writeItemStack(recipe.outputs[i], writer);
        }
    }

    public static HashMap<AStack, ItemStack[]> getNEIRecipes() {
        return NEI_RECIPES;
    }

    public static final class Recipe {
        private final AStack input;
        private final ItemStack[] outputs;
        private String key;

        private Recipe(AStack input, ItemStack[] outputs) {
            this.input = input;
            this.outputs = outputs;
        }

        public int inputCount() { return input.stacksize; }
        public String key() { return key; }

        /** The recipe owns this stack. Copy it before inserting it into an inventory. */
        public ItemStack output(int index) { return outputs[index]; }
    }
}
