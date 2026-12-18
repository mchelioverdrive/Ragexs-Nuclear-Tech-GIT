package com.hbm.inventory.gui;

import com.hbm.entity.mob.EntityRestaurantVillager;
import com.hbm.inventory.container.ContainerRestaurant;
import com.hbm.inventory.container.ContainerRestaurant.MenuItem;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

public class GUIRestaurant extends GuiContainer {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/container/generic_54.png");

    public GUIRestaurant(EntityPlayer player, EntityRestaurantVillager cashier) {
        super(new ContainerRestaurant(player, cashier));
        ySize = 179;
    }

    @Override
    public void initGui() {
        super.initGui();
        for(MenuItem item : MenuItem.values()) {
            String label = I18n.format("restaurant.rtm.menuItem", item.createServing().getDisplayName(), item.price);
            buttonList.add(new GuiButton(item.ordinal(), guiLeft + 8, guiTop + 17 + 21 * item.ordinal(), 160, 20, label));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        mc.playerController.sendEnchantPacket(inventorySlots.windowId, button.id);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(I18n.format("restaurant.rtm.title"), 8, 6, 0x404040);
        fontRendererObj.drawString(I18n.format("container.inventory"), 8, 85, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTick, int mouseX, int mouseY) {
        GL11.glColor4f(1F, 1F, 1F, 1F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, 83);
        drawTexturedModalRect(guiLeft, guiTop + 83, 0, 126, xSize, 96);
    }
}
