package com.hbm.render.model;

import com.hbm.entity.mob.mythology.EntityCetus;
import com.hbm.entity.mob.mythology.EntityCharybdis;
import com.hbm.entity.mob.mythology.EntityChimera;
import com.hbm.entity.mob.mythology.EntityGoldenRam;
import com.hbm.entity.mob.mythology.EntityMinotaur;
import com.hbm.entity.mob.mythology.MythicAction;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

public final class MythologyModels {
    private static final float RAD = (float) Math.PI / 180F;

    private MythologyModels() { }

    private abstract static class Creature extends ModelBase {
        final ModelRenderer root;

        Creature() {
            textureWidth = 512;
            textureHeight = 256;
            root = joint(null, 0, 0, 0);
        }

        final ModelRenderer joint(ModelRenderer parent, float x, float y, float z) {
            ModelRenderer part = new ModelRenderer(this);
            part.setRotationPoint(x, y, z);
            if (parent != null) parent.addChild(part);
            return part;
        }

        final void box(ModelRenderer parent, int material, float x, float y, float z, int w, int h, int d) {
            ModelRenderer part = new ModelRenderer(this, material % 4 * 128, material / 4 * 64);
            part.addBox(x, y, z, w, h, d);
            parent.addChild(part);
        }

        @Override
        public final void render(Entity entity, float swing, float movement, float age, float yaw, float pitch, float scale) {
            pose((EntityLivingBase) entity, swing, movement, age, yaw, pitch);
            root.render(scale);
        }

        abstract void pose(EntityLivingBase entity, float swing, float movement, float age, float yaw, float pitch);

        final float progress(EntityLivingBase entity, MythicAction action, float age) {
            return action.age() + MathHelper.clamp_float(age - entity.ticksExisted, 0, 1);
        }

        final float pulse(float time, float peak, float end) {
            float p = time < peak ? time / peak : (end - time) / (end - peak);
            p = MathHelper.clamp_float(p, 0, 1);
            return p * p * (3 - 2 * p);
        }

        final float dead(EntityLivingBase entity) {
            return MathHelper.clamp_float(entity.deathTime / 18F, 0, 1);
        }

        final void eye(ModelRenderer head, int color, int pupil, float x, float y, float z) {
            box(head, color, x, y, z, 2, 2, 1);
            box(head, pupil, x + 0.52F, y + 0.3F, z - 0.08F, 1, 1, 1);
        }
    }

    public static final class Minotaur extends Creature {
        private final ModelRenderer torso = joint(root, 0, 2, 0);
        private final ModelRenderer head = joint(torso, 0, -20, -1);
        private final ModelRenderer jaw = joint(head, 0, 4, -5);
        private final ModelRenderer[] arms = new ModelRenderer[2];
        private final ModelRenderer[] legs = new ModelRenderer[2];

        public Minotaur() {
            box(torso, 0, -8, -19, -4, 16, 14, 9);
            box(torso, 1, -7, -18, -5, 14, 8, 2);
            box(torso, 2, -6, -7, -3.8F, 12, 5, 8);
            box(torso, 3, -6.5F, -3, -4.1F, 13, 5, 9);
            box(torso, 6, -2.5F, -3, -4.9F, 5, 4, 1);
            box(torso, 0, -4, -22, -3, 8, 5, 7);
            box(head, 2, -5.5F, -6, -5.7F, 11, 11, 11);
            box(head, 1, -5.5F, -5.3F, -6.5F, 11, 3, 4);
            box(head, 4, -4.5F, -0.8F, -9, 9, 4, 5);
            box(head, 7, -3.4F, 0, -9.25F, 2, 1, 1);
            box(head, 7, 1.4F, 0, -9.25F, 2, 1, 1);
            box(jaw, 4, -4, -1, -3.5F, 8, 3, 5);
            box(jaw, 6, -0.5F, 1, -4.1F, 1, 3, 1);
            eye(head, 8, 7, -4.5F, -3.4F, -6.2F);
            eye(head, 8, 7, 2.5F, -3.4F, -6.2F);
            for (int i = 0; i < 2; i++) {
                int side = i == 0 ? -1 : 1;
                ModelRenderer horn = joint(head, side * 4.5F, -3.8F, 0.3F);
                horn.rotateAngleZ = side * 0.35F;
                box(horn, 5, side < 0 ? -5 : 0, -3, -2, 5, 4, 4);
                box(horn, 5, side < 0 ? -8 : 4, -5, -2.8F, 4, 4, 4);
                box(horn, 9, side < 0 ? -9 : 6, -8, -3.5F, 3, 5, 3);
                box(horn, 9, side < 0 ? -9 : 7, -9, -4.2F, 2, 3, 2);
                ModelRenderer ear = joint(head, side * 5, -1.4F, 0.9F);
                ear.rotateAngleZ = side * -0.36F;
                box(ear, 4, side < 0 ? -3 : 0, -1, -1, 3, 3, 2);
                arms[i] = joint(torso, side * 9.7F, -15.3F, 0);
                box(arms[i], 0, -3.4F, -2, -3.3F, 7, 8, 7);
                box(arms[i], 1, -2.9F, 4, -2.8F, 6, 8, 6);
                box(arms[i], 3, -3.1F, 10, -3, 6, 3, 6);
                box(arms[i], 2, -2.8F, 12, -2.8F, 6, 5, 6);
                legs[i] = joint(root, side * 3.8F, 2, 0.5F);
                box(legs[i], 0, -3.4F, 0, -3, 7, 9, 7);
                box(legs[i], 2, -2.75F, 8, 0, 5, 7, 5);
                box(legs[i], 2, -2.3F, 14, -1, 5, 5, 4);
                box(legs[i], 7, -3.05F, 18, -4.3F, 6, 4, 7);
                box(legs[i], 3, -0.35F, 19, -4.65F, 1, 3, 1);
            }
        }

        @Override
        void pose(EntityLivingBase entity, float swing, float movement, float age, float yaw, float pitch) {
            MythicAction action = ((EntityMinotaur) entity).getMythicAction();
            int state = action.current();
            float time = progress(entity, action, age);
            float rush = state == EntityMinotaur.CHARGE ? 1 : state == EntityMinotaur.WINDUP ? Math.min(time / 10, 1) : 0;
            float swingAttack = state == EntityMinotaur.SWING ? pulse(time, 8, 18) : 0;
            float gore = state == EntityMinotaur.GORE ? pulse(time, 8, 18) : 0;
            float stride = MathHelper.cos(swing * (0.69F + rush * 0.18F)) * Math.max(movement, rush * 0.7F);
            root.rotationPointY = Math.abs(stride) * 0.7F;
            torso.rotateAngleX = 0.32F * rush + 0.24F * gore + 0.28F * dead(entity);
            torso.rotateAngleY = swingAttack * 0.23F;
            head.rotateAngleY = yaw * RAD * (1 - rush * 0.9F);
            head.rotateAngleX = pitch * RAD * 0.7F + 0.42F * rush - 0.52F * gore + MathHelper.sin(age * 0.11F) * 0.035F;
            jaw.rotateAngleX = -0.16F * rush - 0.32F * gore;
            arms[0].rotateAngleX = -stride * 0.65F - 1.82F * swingAttack;
            arms[1].rotateAngleX = stride * 0.65F - 0.28F * gore;
            arms[0].rotateAngleZ = 0.12F + swingAttack * 0.37F;
            arms[1].rotateAngleZ = -0.12F;
            legs[0].rotateAngleX = stride * 0.82F;
            legs[1].rotateAngleX = -stride * 0.82F;
        }
    }

    public static final class GoldenRam extends Creature {
        private final ModelRenderer trunk = joint(root, 0, 13, 0);
        private final ModelRenderer wool = joint(trunk, 0, 0, 0);
        private final ModelRenderer neck = joint(trunk, 0, -3, -5);
        private final ModelRenderer[] legs = new ModelRenderer[4];
        private final ModelRenderer[] wings = new ModelRenderer[2];
        private final ModelRenderer[] tips = new ModelRenderer[2];

        public GoldenRam() {
            box(trunk, 1, -4, -4.5F, -7, 8, 8, 14);
            box(trunk, 2, -3.5F, 0, -6, 7, 4, 11);
            box(wool, 0, -5.9F, -5.9F, -7.3F, 12, 11, 15);
            box(wool, 3, -5.2F, -6.8F, -5.4F, 10, 3, 10);
            box(wool, 3, -3, -3.2F, 7.2F, 6, 5, 3);
            box(neck, 1, -3, -3, -4, 6, 7, 6);
            box(neck, 2, -3.6F, -6.5F, -7, 7, 7, 6);
            box(neck, 3, -2.8F, -7.5F, -6, 6, 3, 5);
            box(neck, 4, -2.65F, -2, -9, 5, 3, 4);
            eye(neck, 8, 4, -3.48F, -4.3F, -7.15F);
            eye(neck, 8, 4, 1.45F, -4.3F, -7.15F);
            for (int i = 0; i < 4; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                float z = i < 2 ? -5 : 5;
                legs[i] = joint(trunk, side * 3.35F, 2, z);
                box(legs[i], 1, -1.45F, -1, -1.5F, 3, 5, 4);
                box(legs[i], 2, -0.95F, 3.8F, -1, 2, 4, 2);
                box(legs[i], 4, -1.45F, 6.6F, -1.9F, 3, 2, 3);
            }
            for (int i = 0; i < 2; i++) {
                int s = i == 0 ? -1 : 1;
                ModelRenderer horn = joint(neck, s * 3.1F, -4.8F, -2.4F);
                box(horn, 5, s < 0 ? -3 : 0, -2.7F, -1, 3, 3, 5);
                box(horn, 5, s < 0 ? -4.5F : 1.5F, -1, 2, 3, 5, 3);
                box(horn, 6, s < 0 ? -4.3F : 1.3F, 2.7F, -0.1F, 3, 3, 4);
                box(horn, 6, s < 0 ? -3.6F : 1.6F, 1.15F, -2.5F, 2, 3, 3);
                box(horn, 9, s < 0 ? -3.5F : 2.5F, -0.2F, -2.6F, 1, 2, 2);
                wings[i] = joint(trunk, s * 4.2F, -4.1F, -3.8F);
                box(wings[i], 7, s < 0 ? -9 : 0, -1, -0.5F, 9, 2, 7);
                box(wings[i], 3, s < 0 ? -8 : 0, -0.6F, 5.9F, 8, 1, 5);
                tips[i] = joint(wings[i], s * 8, 0, 1.2F);
                box(tips[i], 7, s < 0 ? -6 : 0, -0.6F, -0.7F, 6, 1, 6);
                for (int feather = 0; feather < 4; feather++) {
                    ModelRenderer flightFeather = joint(tips[i], s * (feather * 1.75F + 1), 0, 2);
                    flightFeather.rotateAngleY = s * (0.25F + feather * 0.12F);
                    box(flightFeather, feather % 2 == 0 ? 9 : 3, -0.82F, 0, 0, 2, 1, 9 - feather);
                }
            }
        }

        @Override
        void pose(EntityLivingBase entity, float swing, float movement, float age, float yaw, float pitch) {
            EntityGoldenRam ram = (EntityGoldenRam) entity;
            MythicAction action = ram.getMythicAction();
            int state = action.current();
            float time = progress(entity, action, age);
            float flight = state == EntityGoldenRam.FLY || state == EntityGoldenRam.LAND ? 1 : 0;
            float graze = state == EntityGoldenRam.GRAZE ? Math.min(1F, pulse(time, 18, 40) * 1.45F) : 0;
            float shear = state == EntityGoldenRam.SHEAR ? pulse(time, 4, 20) * MathHelper.sin(time * 0.85F) : 0;
            float butt = state == EntityGoldenRam.BUTT ? pulse(time, 7, 17) : 0;
            float step = MathHelper.cos(swing * 0.88F) * movement * (1 - flight);
            float flap = MathHelper.sin(age * 0.61F);
            wool.showModel = !ram.isShorn();
            trunk.rotateAngleX = -flight * 0.14F + butt * 0.12F + dead(entity) * 0.26F;
            trunk.rotateAngleZ = shear * 0.12F;
            neck.rotateAngleX = pitch * RAD * 0.5F + graze * 1.18F + butt * 0.69F;
            neck.rotateAngleY = yaw * RAD * (1 - graze) + shear * 0.23F;
            for (int i = 0; i < 4; i++) {
                legs[i].rotateAngleX = step * (i == 0 || i == 3 ? 0.87F : -0.87F) + flight * (i < 2 ? -0.69F : 0.46F);
            }
            for (int i = 0; i < 2; i++) {
                int side = i == 0 ? -1 : 1;
                wings[i].rotateAngleY = side * (-1.13F + flight * 0.97F);
                wings[i].rotateAngleZ = side * (0.32F + flight * flap * 0.65F + shear * 0.19F);
                tips[i].rotateAngleY = side * (-0.64F + flight * 0.64F);
                tips[i].rotateAngleZ = side * flight * MathHelper.sin(age * 0.61F + 0.6F) * 0.44F;
            }
        }
    }

    public static final class Cetus extends Creature {
        private final ModelRenderer body = joint(root, 0, 15, 0);
        private final ModelRenderer neck = joint(body, 0, -1, -7.4F);
        private final ModelRenderer jaw = joint(neck, 0, 2, 1);
        private final ModelRenderer tail = joint(body, 0, 0.5F, 7);
        private final ModelRenderer fluke = joint(tail, 0, -0.5F, 8);
        private final ModelRenderer[] fins = new ModelRenderer[2];

        public Cetus() {
            box(body, 0, -9.5F, -7, -8, 19, 13, 17);
            box(body, 1, -7, 3.5F, -8, 14, 4, 16);
            box(body, 2, -7.5F, -9, -4, 15, 4, 12);
            box(body, 4, -1, -12.2F, 0.5F, 2, 6, 7);
            box(body, 4, -0.6F, -11, 6.5F, 1, 4, 4);
            box(neck, 2, -6.8F, -5, -5, 14, 9, 8);
            box(neck, 0, -5.75F, -4.2F, -12, 12, 6, 9);
            box(neck, 3, -4.4F, -2.6F, -14, 9, 4, 4);
            box(neck, 2, -5.7F, -6.2F, -6.8F, 11, 3, 5);
            eye(neck, 6, 7, -6.2F, -3.7F, -6.1F);
            eye(neck, 6, 7, 4.2F, -3.7F, -6.1F);
            box(jaw, 7, -5.8F, 0, -13.8F, 12, 2, 15);
            box(jaw, 1, -5.35F, 1.55F, -13.2F, 11, 3, 14);
            for (int i = 0; i < 6; i++) {
                for (int s : new int[] { -1, 1 }) {
                    box(neck, 5, s * (5.1F - i * 0.23F), 1.2F, -3 - i * 1.65F, 1, 2 + i % 2, 1);
                    box(jaw, 5, s * (4.65F - i * 0.16F), -1.5F, -2.7F - i * 1.55F, 1, 2, 1);
                }
            }
            box(tail, 0, -6, -4.5F, -1, 12, 9, 9);
            box(tail, 2, -4, -5.5F, 4, 8, 5, 5);
            box(fluke, 0, -3.75F, -3.4F, -1, 8, 6, 9);
            box(fluke, 4, -1, -8.2F, 4, 2, 7, 7);
            box(fluke, 4, -1, 2.2F, 4, 2, 6, 7);
            box(fluke, 8, -5.2F, -1.1F, 7, 11, 2, 4);
            for (int i = 0; i < 2; i++) {
                int side = i == 0 ? -1 : 1;
                fins[i] = joint(body, side * 8, 1.5F, -1.7F);
                box(fins[i], 3, side < 0 ? -8 : 0, 0, -2, 8, 2, 8);
                box(fins[i], 4, side < 0 ? -11 : 6, 0, 2, 5, 1, 6);
                box(fins[i], 8, side < 0 ? -13 : 9, 0, 5, 4, 1, 3);
                for (int gill = 0; gill < 3; gill++) {
                    box(body, 7, side * 9.35F - (side < 0 ? 0.2F : 0), -4, -6 + gill * 2, 1, 5, 1);
                }
            }
        }

        @Override
        void pose(EntityLivingBase entity, float swing, float movement, float age, float yaw, float pitch) {
            MythicAction action = ((EntityCetus) entity).getMythicAction();
            int state = action.current();
            float time = progress(entity, action, age);
            float bite = state == EntityCetus.BITE ? pulse(time, 5, 12) : 0;
            float lunge = state == EntityCetus.LUNGE ? pulse(time, 16, 28) : 0;
            float sweep = state == EntityCetus.SWEEP ? pulse(time, 13, 23) : 0;
            float breach = state == EntityCetus.BREACH ? Math.min(1, time / 12) : 0;
            float dive = state == EntityCetus.DIVE ? pulse(time, 9, 40) : 0;
            float swim = MathHelper.sin(age * (0.23F + 0.17F * lunge));
            body.rotateAngleX = pitch * RAD * 0.52F - breach * 0.28F + dive * 0.21F;
            body.rotateAngleZ = sweep * -0.27F + dead(entity) * 0.38F;
            neck.rotateAngleY = yaw * RAD * 0.45F + swim * 0.07F - sweep * 0.28F;
            neck.rotateAngleX = -breach * 0.16F - lunge * 0.15F;
            jaw.rotateAngleX = -0.055F - bite * 0.58F - lunge * 0.57F - breach * 0.39F - dead(entity) * 0.38F;
            tail.rotateAngleY = swim * 0.29F + sweep * 0.95F;
            fluke.rotateAngleY = MathHelper.sin(age * 0.23F - 0.65F) * 0.44F + sweep * 0.64F;
            for (int i = 0; i < 2; i++) {
                int side = i == 0 ? -1 : 1;
                fins[i].rotateAngleZ = side * (0.21F + swim * 0.14F + dive * 0.24F);
                fins[i].rotateAngleY = side * (-0.22F - lunge * 0.26F);
            }
        }
    }

    public static final class Charybdis extends Creature {
        private final ModelRenderer mantle = joint(root, 0, 16, 0);
        private final ModelRenderer[] lips = new ModelRenderer[12];
        private final ModelRenderer[] gills = new ModelRenderer[12];
        private final ModelRenderer throat = joint(mantle, 0, -1, 0);

        public Charybdis() {
            box(mantle, 0, -9, 1, -9, 18, 7, 18);
            box(mantle, 1, -12, -2, -8, 24, 6, 16);
            box(mantle, 1, -8, -2, -12, 16, 6, 24);
            box(throat, 3, -8, -1, -8, 16, 2, 16);
            box(throat, 6, -4.5F, -1.3F, -5, 9, 1, 10);
            for (int i = 0; i < 12; i++) {
                ModelRenderer radial = joint(mantle, 0, 0, 0);
                radial.rotateAngleY = (float) (i * Math.PI / 6);
                gills[i] = joint(radial, 0, 0, -11);
                box(gills[i], i % 2 == 0 ? 2 : 0, -3.25F, -2, -4.7F, 7, 4, 7);
                box(gills[i], 7, -2.65F, -1, -6, 5, 2, 3);
                lips[i] = joint(radial, 0, -6, -11.2F);
                box(lips[i], 2, -3.2F, -2, -3.8F, 7, 7, 7);
                box(lips[i], 4, -2.9F, -4.1F, -2.5F, 6, 3, 6);
                box(lips[i], 3, -2.3F, -1.3F, 2.2F, 5, 4, 3);
                box(lips[i], 5, -2.35F, -5.4F, 1.8F, 2, 5, 2);
                box(lips[i], 5, 0.75F, -5.45F, 2.25F, 2, 5, 2);
                box(lips[i], 8, -0.7F, -4.05F, 2.6F, 1, 3, 1);
                if (i % 2 == 0) eye(lips[i], 9, 6, -1, -3.7F, -2.94F);
            }
        }

        @Override
        void pose(EntityLivingBase entity, float swing, float movement, float age, float yaw, float pitch) {
            MythicAction action = ((EntityCharybdis) entity).getMythicAction();
            int state = action.current();
            float time = progress(entity, action, age);
            float opening = state == EntityCharybdis.ACTIVE ? 1 : state == EntityCharybdis.FEEDING ? 0.82F
                : state == EntityCharybdis.RECOVERING ? Math.max(0, 1 - time / 44) : 0;
            float feed = state == EntityCharybdis.FEEDING ? pulse(time, 8, 24) : 0;
            mantle.rotationPointY = 16 + MathHelper.sin(age * 0.054F) * 0.14F + dead(entity) * 1.7F;
            throat.rotateAngleY = age * 0.013F * (1 + opening);
            for (int i = 0; i < 12; i++) {
                float wave = MathHelper.sin(age * (0.09F + 0.19F * opening) + i * 0.55F);
                lips[i].rotateAngleX = 0.47F + opening * 0.52F - feed * 0.62F + wave * (0.045F + opening * 0.085F);
                gills[i].rotateAngleX = wave * (0.09F + opening * 0.27F);
            }
        }
    }

    public static final class Chimera extends Creature {
        private final ModelRenderer trunk = joint(root, 0, 10, 0);
        private final ModelRenderer lion = joint(trunk, 0, -1.5F, -10);
        private final ModelRenderer lionJaw = joint(lion, 0, 2, -1);
        private final ModelRenderer goat = joint(trunk, 1, -8, 1);
        private final ModelRenderer goatJaw = joint(goat, 0, 1, -1);
        private final ModelRenderer tail = joint(trunk, 0, -1, 10);
        private final ModelRenderer snake = joint(tail, 0, -5.5F, 10.5F);
        private final ModelRenderer snakeJaw = joint(snake, 0, 1, 0);
        private final ModelRenderer[] legs = new ModelRenderer[4];

        public Chimera() {
            box(trunk, 0, -6.5F, -5.5F, -10.5F, 13, 12, 21);
            box(trunk, 1, -5.5F, 2.7F, -8, 11, 6, 15);
            box(trunk, 2, -8, -6.9F, -12, 16, 13, 8);
            box(trunk, 2, -6, -8, -7.5F, 12, 7, 7);
            box(lion, 2, -6.1F, -5.9F, -4.7F, 12, 12, 8);
            box(lion, 0, -4.85F, -4.6F, -7.5F, 10, 9, 7);
            box(lion, 1, -3.45F, -0.3F, -9.75F, 7, 3, 5);
            box(lion, 3, -1.55F, -0.6F, -10.3F, 3, 2, 1);
            box(lionJaw, 3, -3.6F, 0, -7.2F, 7, 2, 5);
            box(lionJaw, 1, -3, 1.2F, -7.1F, 6, 2, 5);
            eye(lion, 8, 3, -4.5F, -3.1F, -7.65F);
            eye(lion, 8, 3, 2.45F, -3.1F, -7.65F);
            box(goat, 4, -3.1F, -5.4F, -1, 6, 10, 6);
            box(goat, 4, -3.6F, -6.65F, -5.1F, 7, 7, 6);
            box(goat, 5, -2.25F, -3, -7, 5, 4, 4);
            box(goatJaw, 5, -2.15F, -0.3F, -5.3F, 4, 2, 5);
            box(goatJaw, 2, -1.2F, 0.6F, -4.45F, 2, 4, 2);
            eye(goat, 9, 3, -3.4F, -5, -5.25F);
            eye(goat, 9, 3, 1.4F, -5, -5.25F);
            box(tail, 6, -2, -2.7F, 0, 4, 5, 8);
            box(tail, 6, -1.4F, -5.7F, 6, 3, 7, 4);
            box(tail, 7, -1.4F, -6.8F, 8, 3, 3, 4);
            box(snake, 6, -2.7F, -2.1F, -1.3F, 5, 4, 6);
            box(snake, 7, -2.2F, -1.4F, 2.7F, 4, 3, 3);
            box(snakeJaw, 9, -2, 0, 2.4F, 4, 2, 3);
            box(snake, 10, -1.8F, 0.2F, 4.6F, 1, 3, 1);
            box(snake, 10, 0.65F, 0.2F, 4.6F, 1, 3, 1);
            box(snake, 8, -2.35F, -1.65F, 1.6F, 1, 1, 2);
            box(snake, 8, 1.55F, -1.65F, 1.6F, 1, 1, 2);
            for (int side : new int[] { -1, 1 }) {
                box(lion, 2, side * 4.05F - 1, -6.35F, -3.4F, 3, 3, 3);
                box(lion, 10, side * 2F - 0.43F, 1.65F, -8.2F, 1, 3, 1);
                ModelRenderer horn = joint(goat, side * 2.25F, -5.4F, -2.1F);
                horn.rotateAngleZ = side * 0.28F;
                box(horn, 5, -1.3F, -4.5F, -1, 3, 5, 3);
                box(horn, 10, -1.1F, -6.2F, 0, 2, 4, 3);
                box(horn, 10, -0.65F, -7.85F, 1.6F, 1, 3, 2);
            }
            for (int i = 0; i < 4; i++) {
                int side = (i % 2 == 0 ? -1 : 1);
                legs[i] = joint(trunk, side * 5.05F, 4, i < 2 ? -7.3F : 7.4F);
                box(legs[i], i < 2 ? 2 : 0, -2.35F, -2.1F, -2.3F, 5, 7, 5);
                box(legs[i], 0, -1.9F, 4.4F, -1.8F, 4, 5, 4);
                box(legs[i], 1, -2.4F, 7.6F, -3, 5, 2, 5);
                box(legs[i], 10, -1.7F, 8.25F, -3.6F, 3, 1, 1);
            }
        }

        @Override
        void pose(EntityLivingBase entity, float swing, float movement, float age, float yaw, float pitch) {
            MythicAction action = ((EntityChimera) entity).getMythicAction();
            int state = action.current();
            float time = progress(entity, action, age);
            float bite = state == EntityChimera.BITE ? pulse(time, 6, 16) : 0;
            float ram = state == EntityChimera.RAM ? pulse(time, 7, 18) : 0;
            float venom = state == EntityChimera.VENOM ? pulse(time, 7, 17) : 0;
            float roar = state == EntityChimera.BREATH ? pulse(time, 12, 38) : 0;
            float fire = state == EntityChimera.BREATH ? Math.min(1F, pulse(time, 18, 37) * 1.7F) : 0;
            float walk = MathHelper.cos(swing * 0.75F) * movement;
            trunk.rotationPointY = 10 + Math.abs(walk) * 0.75F;
            trunk.rotateAngleX = -roar * 0.14F + ram * 0.15F + dead(entity) * 0.28F;
            lion.rotateAngleX = pitch * RAD * 0.5F - roar * 0.28F + bite * 0.15F;
            lion.rotateAngleY = yaw * RAD * (1 - fire);
            lionJaw.rotateAngleX = -0.08F - 0.62F * bite - fire * 0.91F;
            goat.rotateAngleX = -0.1F + ram * 0.84F + MathHelper.sin(age * 0.12F) * 0.08F;
            goat.rotateAngleY = yaw * RAD * 0.35F + MathHelper.cos(age * 0.09F) * 0.18F;
            goatJaw.rotateAngleX = -0.45F * ram;
            tail.rotateAngleY = MathHelper.sin(age * 0.19F) * 0.37F + venom * 1.8F;
            tail.rotateAngleX = -0.15F - venom * 0.28F + MathHelper.sin(age * 0.1F) * 0.09F;
            snake.rotateAngleY = MathHelper.cos(age * 0.21F + 1F) * 0.47F + venom * 1.07F;
            snake.rotateAngleX = MathHelper.sin(age * 0.14F) * 0.13F - venom * 0.6F;
            snakeJaw.rotateAngleX = 0.06F + venom * 0.75F;
            for (int i = 0; i < 4; i++) {
                legs[i].rotateAngleX = walk * (i == 0 || i == 3 ? 0.82F : -0.82F) + (i < 2 ? -0.38F * roar : 0);
            }
        }
    }
}
