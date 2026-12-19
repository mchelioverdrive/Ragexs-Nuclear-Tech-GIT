package com.hbm.handler.nei;

import java.awt.Rectangle;

import com.hbm.blocks.ModBlocks;
import com.hbm.inventory.gui.GUIMeatProcessing;
import com.hbm.inventory.recipes.MeatProcessingRecipes;

public final class MeatProcessingHandler extends NEIUniversalHandler {
    public MeatProcessingHandler() {
        super(ModBlocks.machine_meat_processing.getLocalizedName(), ModBlocks.machine_meat_processing,
                MeatProcessingRecipes.getNEIRecipes());
    }

    @Override public String getKey() { return "ntmMeatProcessing"; }

    @Override public void loadTransferRects() {
        super.loadTransferRects();
        transferRectsGui.add(new RecipeTransferRect(new Rectangle(60, 36, 35, 12), getKey()));
        guiGui.add(GUIMeatProcessing.class);
        RecipeTransferRectHandler.registerRectsToGuis(guiGui, transferRectsGui);
    }
}
