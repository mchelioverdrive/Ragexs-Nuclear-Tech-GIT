package com.hbm.render.entity.mob;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public final class RenderPyramidMummy extends RenderLiving {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/entity/pyramid_mummy.png");

    public RenderPyramidMummy() {
        super(new MummyModel(), 0.5F);
    }

    @Override protected ResourceLocation getEntityTexture(Entity entity) { return TEXTURE; }

    private static final class MummyModel extends ModelBiped {
        MummyModel() { super(0.0F); }

        @Override public void setRotationAngles(float swing, float stride, float age, float yaw, float pitch, float scale, Entity entity) {
            super.setRotationAngles(swing, stride, age, yaw, pitch, scale, entity);
            float reach = MathHelper.sin(onGround * (float)Math.PI);
            bipedRightArm.rotateAngleX = -0.62F + MathHelper.cos(swing * 0.65F) * stride * 0.32F - reach;
            bipedLeftArm.rotateAngleX = -0.68F - MathHelper.cos(swing * 0.65F) * stride * 0.27F - reach * 0.84F;
            bipedRightArm.rotateAngleZ = 0.12F + MathHelper.sin(age * 0.12F) * 0.05F;
            bipedLeftArm.rotateAngleZ = -0.18F - MathHelper.sin(age * 0.10F) * 0.06F;
            bipedHead.rotateAngleZ = MathHelper.sin(age * 0.035F) * 0.07F;
            bipedHeadwear.rotateAngleZ = bipedHead.rotateAngleZ;
        }
    }
}
