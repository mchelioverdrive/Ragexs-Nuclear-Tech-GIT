package com.hbm.inventory.gui;

import org.lwjgl.opengl.GL11;

import com.hbm.inventory.container.ContainerMeatProcessing;
import com.hbm.lib.RefStrings;
import com.hbm.realsim.MachineInfo;
import com.hbm.tileentity.machine.TileEntityMeatProcessing;

import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;

public final class GUIMeatProcessing extends GuiInfoContainer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(RefStrings.MODID, "textures/gui/gui_meat_processing.png");
    private final TileEntityMeatProcessing plant;

    public GUIMeatProcessing(InventoryPlayer inventory, TileEntityMeatProcessing plant) {
        super(new ContainerMeatProcessing(inventory, plant));
        this.plant = plant;
        this.ySize = 187;
    }

    @Override protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(I18n.format(plant.getName()), 8, 6, 0x404040);
        fontRendererObj.drawString(I18n.format("gui.meat_processing.input_label"), 26, 22, 0x404040);
        fontRendererObj.drawString(I18n.format("gui.meat_processing.output_label"), 104, 22, 0x404040);
        int percent = 100 * plant.getProgress() / TileEntityMeatProcessing.PROCESS_TICKS;
        fontRendererObj.drawString(I18n.format("gui.meat_processing.progress", percent), 26, 56, 0x404040);
        fontRendererObj.drawString(I18n.format(plant.getStatusKey()), 26, 68, 0x404040);
        fontRendererObj.drawString(I18n.format("gui.meat_processing.draw", MachineInfo.watts(TileEntityMeatProcessing.DEMAND_WATTS)), 26, 80, 0x404040);
        fontRendererObj.drawString(I18n.format("container.inventory"), 8, 94, 0x404040);
    }

    @Override protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(TEXTURE);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
        int energy = (int) (64 * plant.getStoredEnergyQuanta() / TileEntityMeatProcessing.CAPACITY);
        if(energy > 0) drawTexturedModalRect(guiLeft + 9, guiTop + 88 - energy, 176, 64 - energy, 10, energy);
        int progress = 33 * plant.getProgress() / TileEntityMeatProcessing.PROCESS_TICKS;
        if(progress > 0) drawTexturedModalRect(guiLeft + 61, guiTop + 37, 176, 66, progress, 10);
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawElectricityInfo(this, mouseX, mouseY, guiLeft + 8, guiTop + 23, 12, 66,
                plant.getStoredEnergyQuanta(), TileEntityMeatProcessing.CAPACITY);
    }
}
