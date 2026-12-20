package com.hbm.render.item;

import com.hbm.items.tool.ItemFlashlight;
import com.hbm.render.entity.WoodcrawlerToolsClient;
import com.hbm.render.loader.prepared.PreparedModelCache;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.model.IModelCustom;
import org.lwjgl.opengl.GL11;

public final class ItemRenderHandheldTool implements IItemRenderer {
    private final IModelCustom model;
    private final ResourceLocation texture;
    private final boolean flashlight;

    public ItemRenderHandheldTool(String name, boolean flashlight) {
        model = PreparedModelCache.get(new ResourceLocation("hbm", "models/items/" + name + ".obj"), false, true);
        texture = new ResourceLocation("hbm", "textures/models/items/" + name + ".png");
        this.flashlight = flashlight;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type == ItemRenderType.EQUIPPED_FIRST_PERSON || type == ItemRenderType.EQUIPPED || type == ItemRenderType.ENTITY;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return helper == ItemRendererHelper.EQUIPPED_BLOCK && type != ItemRenderType.ENTITY
                || type == ItemRenderType.ENTITY && (helper == ItemRendererHelper.ENTITY_ROTATION || helper == ItemRendererHelper.ENTITY_BOBBING);
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        try {
            switch(type) {
            case EQUIPPED_FIRST_PERSON:
                // Includes the half-block offset applied by Forge's equipped helper.
                GL11.glTranslated(0.27, 1.04, 0.33);
                GL11.glRotated(150, 0, 1, 0);
                if(flashlight) {
                    GL11.glRotated(14, 0, 0, 1);
                } else {
                    GL11.glRotated(18, 1, 0, 0);
                    GL11.glRotated(-12, 0, 0, 1);
                }
                break;
            case EQUIPPED:
                GL11.glTranslated(0.5, 0.5, 0.5);
                // Undo RenderPlayer's stock icon pose around the grip. Keep the arm animation.
                if(flashlight) {
                    GL11.glRotated(-45, 0, 1, 0);
                    GL11.glRotated(100, 1, 0, 0);
                    GL11.glScaled(1, -1, 1);
                    GL11.glTranslated(0, -0.1875 / 0.625, 0);
                } else {
                    GL11.glRotated(-20, 0, 0, 1);
                    GL11.glRotated(90, 1, 0, 0);
                    GL11.glRotated(-60, 0, 0, 1);
                    GL11.glTranslated(-0.25 / 0.375, -0.1875 / 0.375, 0.1875 / 0.375);
                    GL11.glScaled(0.625 / 0.375, 0.625 / 0.375, 0.625 / 0.375);
                }
                GL11.glRotated(180, 1, 0, 0);
                break;
            case ENTITY:
                GL11.glTranslated(0, flashlight ? 0.06 : 0.20, 0);
                break;
            default:
                return;
            }

            GL11.glEnable(GL11.GL_NORMALIZE);
            Minecraft.getMinecraft().renderEngine.bindTexture(texture);
            model.renderAll();
            if(ItemFlashlight.on(item) && type != ItemRenderType.ENTITY && data.length > 1 && data[1] instanceof EntityPlayer) {
                // Optical center at the opening of the bezel in flashlight.obj.
                WoodcrawlerToolsClient.captureLens((EntityPlayer) data[1], type == ItemRenderType.EQUIPPED_FIRST_PERSON, 0.257F);
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
