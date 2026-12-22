package com.hbm.render.entity.mob;

import com.hbm.config.CloverConfig;
import com.hbm.entity.mob.clover.CloverPose;
import com.hbm.entity.mob.clover.EntityClover;
import com.hbm.render.model.ModelClover;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.ClippingHelperImpl;
import net.minecraft.client.renderer.culling.Frustrum;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public final class RenderClover extends Render {
    private static final ResourceLocation SKIN = new ResourceLocation("hbm", "textures/entity/clover.png");
    private final ModelClover model = new ModelClover();
    private final CloverPose pose = new CloverPose();
    private final Frustrum camera = new Frustrum();

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return SKIN; }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityClover clover = (EntityClover)entity;
        Entity viewer = Minecraft.getMinecraft().renderViewEntity;
        if (viewer == null) return;
        double distance = viewer.getDistanceSqToEntity(clover);
        double radius = 84 * clover.getCreatureScale();
        double range = CloverConfig.renderDistance + radius;
        if (distance > range * range || !visible(x, y, z, radius)) return;

        if (clover instanceof IBossDisplayData) BossStatus.setBossStatus((IBossDisplayData)clover, true);
        double detailRange = 180 * CloverConfig.animationDetail + radius * 0.40;
        pose.update(clover, partial);

        bindTexture(SKIN);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        float bodyYaw = clover.prevRotationYaw + MathHelper.wrapAngleTo180_float(clover.rotationYaw - clover.prevRotationYaw) * partial;
        GL11.glRotatef(-bodyYaw, 0, 1, 0);
        double scale = clover.getCreatureScale();
        GL11.glScaled(scale, scale, scale);
        GL11.glEnable(GL11.GL_NORMALIZE);
        float color = clover.getBehavior() == 15 ? Math.max(0.22F, 1 - clover.getBehaviorAge() / 95F) : 1F;
        model.render(pose, distance < detailRange * detailRange, color);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private boolean visible(double x, double y, double z, double radius) {
        ClippingHelperImpl.getInstance();
        camera.setPosition(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ);
        double wx = x + RenderManager.renderPosX, wy = y + RenderManager.renderPosY, wz = z + RenderManager.renderPosZ;
        return camera.isBoxInFrustum(wx - radius, wy - radius, wz - radius, wx + radius, wy + radius, wz + radius);
    }
}
