package com.hbm.render.entity.mob;

import com.hbm.entity.mob.alien.EntityAlien;
import com.hbm.lib.RefStrings;

import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public final class RenderAlien extends RenderLiving {
    private final ResourceLocation texture;

    private RenderAlien(AlienModel model, String name, float shadow) {
        super(model, shadow);
        texture = new ResourceLocation(RefStrings.MODID, "textures/entity/alien/" + name + ".png");
    }

    public static void register() {
        RenderingRegistry.registerEntityRenderingHandler(EntityAlien.PrismGrazer.class,
            new RenderAlien(new PrismGrazerModel(), "prism_grazer", 0.36F));
        RenderingRegistry.registerEntityRenderingHandler(EntityAlien.Rillback.class,
            new RenderAlien(new RillbackModel(), "rillback", 0.48F));
        RenderingRegistry.registerEntityRenderingHandler(EntityAlien.CinderSkitter.class,
            new RenderAlien(new CinderSkitterModel(), "cinder_skitter", 0.45F));
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }

    private abstract static class AlienModel extends ModelBase {
        private final ModelRenderer root;

        AlienModel() {
            textureWidth = 128;
            textureHeight = 128;
            root = new ModelRenderer(this);
            root.setRotationPoint(0, 24, 0);
        }

        ModelRenderer box(ModelRenderer parent, int tile, float x, float y, float z,
                float left, float top, float front, int width, int height, int depth) {
            ModelRenderer part = new ModelRenderer(this, (tile % 2) * 64, (tile / 2) * 64);
            part.setRotationPoint(x, y, z);
            part.addBox(left, top, front, width, height, depth);
            (parent == null ? root : parent).addChild(part);
            return part;
        }

        @Override
        public final void render(Entity entity, float stride, float amount, float age, float yaw, float pitch, float scale) {
            pose(stride, amount, age, yaw, pitch);
            root.render(scale);
        }

        abstract void pose(float stride, float amount, float age, float yaw, float pitch);
    }

    private static final class PrismGrazerModel extends AlienModel {
        private final ModelRenderer head, vane;
        private final ModelRenderer[] legs = new ModelRenderer[4];

        PrismGrazerModel() {
            ModelRenderer body = box(null, 0, 0, -8, 0, -5, -3, -6, 10, 5, 12);
            head = box(body, 1, 0, 0, -5, -3, -2, -6, 6, 4, 6);
            box(head, 3, 0, 1, -4, -2, 0, -3, 4, 2, 3);
            vane = box(body, 2, 0, -2, 1, -1, -5, -4, 2, 5, 7);
            for (int side : new int[] {-1, 1}) {
                ModelRenderer prism = box(vane, 2, side * 2, 0, 0, -1, -4, -3, 2, 4, 6);
                prism.rotateAngleZ = side * 0.52F;
            }
            for (int i = 0; i < legs.length; i++) {
                legs[i] = box(body, 0, i % 2 == 0 ? -4 : 4, 1, i < 2 ? -4 : 4, -1, 0, -1, 2, 7, 2);
                box(legs[i], 1, 0, 6, 0, -1.5F, 0, -2, 3, 1, 4);
            }
        }

        @Override
        void pose(float stride, float amount, float age, float yaw, float pitch) {
            head.rotateAngleY = yaw * 0.012F;
            head.rotateAngleX = pitch * 0.012F - 0.12F * MathHelper.cos(age * 0.10F);
            vane.rotateAngleZ = 0.09F * MathHelper.sin(age * 0.16F);
            for (int i = 0; i < legs.length; i++) {
                legs[i].rotateAngleX = MathHelper.cos(stride * 0.8F) * amount * (i == 0 || i == 3 ? 0.8F : -0.8F);
            }
        }
    }

    private static final class RillbackModel extends AlienModel {
        private final ModelRenderer head, tail;
        private final ModelRenderer[] feet = new ModelRenderer[4];

        RillbackModel() {
            ModelRenderer body = box(null, 0, 0, -5, 0, -7, -4, -7, 14, 7, 14);
            for (int i = 0; i < 3; i++) {
                box(body, 2, 0, -4, -5 + i * 4, -6 + i, -3, 0, 12 - i * 2, 4, 4);
            }
            head = box(body, 1, 0, 0, -6, -5, -2, -6, 10, 5, 6);
            for (int side : new int[] {-1, 1}) {
                ModelRenderer scoop = box(head, 3, side * 4, 1, -4, -1, -2, -5, 2, 4, 5);
                scoop.rotateAngleY = -side * 0.32F;
            }
            tail = box(body, 3, 0, 0, 6, -2, -2, 0, 4, 4, 6);
            for (int i = 0; i < feet.length; i++) {
                feet[i] = box(body, 1, i % 2 == 0 ? -6 : 6, 0, i < 2 ? -4 : 4, -2, 0, -3, 4, 5, 6);
            }
        }

        @Override
        void pose(float stride, float amount, float age, float yaw, float pitch) {
            head.rotateAngleY = yaw * 0.008F;
            head.rotateAngleX = pitch * 0.009F - 0.08F;
            tail.rotateAngleY = MathHelper.sin(stride * 0.7F + age * 0.04F) * (0.14F + 0.24F * amount);
            for (int i = 0; i < feet.length; i++) {
                feet[i].rotateAngleX = MathHelper.cos(stride * 0.7F) * amount * (i == 0 || i == 3 ? 0.55F : -0.55F);
            }
        }
    }

    private static final class CinderSkitterModel extends AlienModel {
        private final ModelRenderer[] legs = new ModelRenderer[6];
        private final ModelRenderer[] jaws = new ModelRenderer[2];

        CinderSkitterModel() {
            ModelRenderer body = box(null, 0, 0, -5, 0, -4, -3, -5, 8, 6, 10);
            box(body, 2, 0, -1, 4, -4, -4, 0, 8, 7, 9);
            ModelRenderer mask = box(body, 1, 0, 0, -5, -3, -3, -4, 6, 5, 4);
            for (int i = 0; i < legs.length; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                legs[i] = box(body, 0, side * 3, -1, -4 + i / 2 * 4,
                    side < 0 ? -5 : 0, -1, -1, 5, 2, 2);
                ModelRenderer shin = box(legs[i], 3, side * 4, 0, 0, -1, 0, -1, 2, 6, 2);
                shin.rotateAngleZ = -side * 0.26F;
            }
            jaws[0] = box(mask, 2, -3, 0, -3, -1, -1, -5, 2, 2, 5);
            jaws[1] = box(mask, 2, 3, 0, -3, -1, -1, -5, 2, 2, 5);
        }

        @Override
        void pose(float stride, float amount, float age, float yaw, float pitch) {
            for (int i = 0; i < legs.length; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                float phase = stride * 1.4F + ((i + i / 2) % 2) * (float) Math.PI;
                legs[i].rotateAngleY = side * ((1 - i / 2) * 0.46F + MathHelper.cos(phase) * amount * 0.55F);
                legs[i].rotateAngleZ = -side * (0.14F + Math.max(0F, MathHelper.sin(phase)) * amount * 0.8F);
            }
            float spread = 0.23F + 0.16F * MathHelper.sin(age * 0.25F);
            jaws[0].rotateAngleY = spread;
            jaws[1].rotateAngleY = -spread;
        }
    }
}
