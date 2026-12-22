package com.hbm.render.entity.mob;

import com.hbm.entity.mob.clover.EntityHumanScaleParasite;
import com.hbm.render.model.ModelHumanScaleParasite;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public final class RenderHumanScaleParasite extends Render {
    private static final ResourceLocation SKIN = new ResourceLocation("hbm", "textures/entity/clover_parasite.png");
    private final ModelHumanScaleParasite model = new ModelHumanScaleParasite();

    public RenderHumanScaleParasite() {
        shadowSize = 0.48F;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return SKIN; }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityHumanScaleParasite parasite = (EntityHumanScaleParasite)entity;
        Entity viewer = Minecraft.getMinecraft().renderViewEntity;
        bindTexture(SKIN);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        float body = parasite.prevRenderYawOffset + MathHelper.wrapAngleTo180_float(parasite.renderYawOffset - parasite.prevRenderYawOffset) * partial;
        GL11.glRotatef(-body, 0, 1, 0);
        GL11.glEnable(GL11.GL_NORMALIZE);
        model.render(parasite, partial, viewer == null || viewer.getDistanceSqToEntity(parasite) < 1024);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
