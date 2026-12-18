package com.hbm.world.underworld;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import static com.hbm.world.underworld.UnderworldCreature.*;

@SideOnly(Side.CLIENT)
final class UnderworldCreatureModel extends ModelBase {
    private static final float DEG = (float) Math.PI / 180F;
    private static final int CLOTH = 0, SKIN = 1, TRIM = 2, EYE = 3, SHADOW = 4, PLUME = 5,
            BONE = 6, METAL = 7, VERMILION = 8, SOOT = 9, OCHRE = 10, FROST = 11, ICE = 12,
            EMBER = 13, MOUTH = 14, PUPIL = 15;
    private final Kind kind;
    private final ModelRenderer root, frame;
    private final ModelRenderer[] heads = new ModelRenderer[3], jaws = new ModelRenderer[3], arms = new ModelRenderer[2],
            hands = new ModelRenderer[2], legs = new ModelRenderer[4], knees = new ModelRenderer[4],
            wings = new ModelRenderer[6], pinions = new ModelRenderer[6], tail = new ModelRenderer[9],
            hair = new ModelRenderer[8], hairTips = new ModelRenderer[8], coils = new ModelRenderer[9],
            branches = new ModelRenderer[6], flames = new ModelRenderer[6];
    private ModelRenderer mantle, caps, cage, blade, bow, robe;
    final float widthPixels, heightPixels;

    UnderworldCreatureModel(Kind kind) {
        this.kind = kind;
        textureWidth = 512;
        textureHeight = 256;
        root = joint(null, 0, 24, 0);
        frame = joint(root, 0, 0, 0);
        switch(kind.model) {
            case HOUND: hound(); widthPixels = 28; heightPixels = 28; break;
            case MINOS: minos(); widthPixels = 20; heightPixels = 35; break;
            case CENTAUR: centaur(); widthPixels = 19; heightPixels = 42; break;
            case HARPY: harpy(); widthPixels = 13; heightPixels = 26; break;
            case TREE: tree(); widthPixels = 20; heightPixels = 34; break;
            case GERYON: geryon(); widthPixels = 23; heightPixels = 22; break;
            case SERPENT: serpent(); widthPixels = 12; heightPixels = 15; break;
            case LUCIFER: lucifer(); widthPixels = 30; heightPixels = 41; break;
            case WEIGHT: weight(); widthPixels = 15; heightPixels = 15; break;
            case SOUL: humanoid(false, true); soulDetails(); widthPixels = 14; heightPixels = 28; break;
            case GIANT:
                humanoid(true, true);
                giantDetails();
                widthPixels = 26;
                heightPixels = kind == Kind.NIMROD ? 37F : 34.4F;
                break;
            default:
                humanoid(false, true);
                humanoidDetails();
                widthPixels = 15;
                heightPixels = 30;
                break;
        }
    }

    private ModelRenderer joint(ModelRenderer parent, float x, float y, float z) {
        ModelRenderer joint = new ModelRenderer(this);
        joint.setRotationPoint(x, y, z);
        if(parent != null) parent.addChild(joint);
        return joint;
    }

    private void box(ModelRenderer parent, int material, float x, float y, float z, int width, int height, int depth) {
        ModelRenderer part = new ModelRenderer(this, material % 8 * 64, material / 8 * 64);
        part.addBox(x, y, z, width, height, depth);
        parent.addChild(part);
    }

    private void humanFace(int index, ModelRenderer parent, float x, float y, float z, int skin, boolean large) {
        ModelRenderer head = heads[index] = joint(parent, x, y, z);
        int radius = large ? 5 : 4, depth = large ? 5 : 4;
        box(head, skin, -radius, -radius - 2, -depth, 2 * radius, 2 * radius, 2 * depth);
        box(head, SHADOW, -radius - 0.1F, -radius - 2.4F, -depth + 1, 2 * radius, 2, 2 * depth);
        box(head, skin, -1, -1.1F, -depth - 1, 2, 3, 2);
        eye(head, -radius + 1, -3.1F, -depth - 0.27F);
        eye(head, radius - 3, -3.1F, -depth - 0.27F);
        ModelRenderer jaw = jaws[index] = joint(head, 0, 1, -depth + 1);
        box(jaw, skin, -radius + 0.5F, 0, -1.3F, 2 * radius - 1, 3, depth + 1);
        box(jaw, MOUTH, -radius + 1.3F, 0.2F, -1.7F, 2 * radius - 3, 1, 1);
    }

    private void eye(ModelRenderer head, float x, float y, float z) {
        box(head, SHADOW, x - 0.26F, y - 0.27F, z + 0.06F, 3, 2, 1);
        box(head, EYE, x, y, z - 0.12F, 2, 1, 1);
        box(head, PUPIL, x + 0.7F, y + 0.01F, z - 0.21F, 1, 1, 1);
    }

    private void torso(ModelRenderer parent, boolean broad) {
        int half = broad ? 8 : 5;
        box(parent, CLOTH, -half, -8, -3.5F, half * 2, 11, 7);
        box(parent, SKIN, -half + 1, -7, -4.25F, half * 2 - 2, 5, 2);
        box(parent, TRIM, -half - 0.25F, 0, -4.1F, half * 2, 2, 8);
        box(parent, BONE, -1, -0.5F, -4.4F, 2, 3, 1);
    }

    private void pairArms(ModelRenderer parent, float extent, float y, float z, boolean thick) {
        int dimension = thick ? 6 : 4;
        for(int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            ModelRenderer arm = arms[i] = joint(parent, side * extent, y, z);
            box(arm, CLOTH, -dimension * 0.5F, -1, -dimension * 0.5F, dimension, 6, dimension);
            box(arm, TRIM, -dimension * 0.5F - 0.12F, -1.1F, -dimension * 0.5F - 0.2F, dimension, 2, dimension);
            ModelRenderer hand = hands[i] = joint(arm, 0, 5, 0);
            box(hand, SKIN, -dimension * 0.45F, 0, -dimension * 0.5F, dimension - 1, 5, dimension - 1);
            box(hand, SHADOW, -dimension * 0.45F - 0.1F, 3.5F, -dimension * 0.5F - 0.2F, dimension, 2, dimension);
        }
    }

    private void leg(int index, ModelRenderer parent, float x, float y, float z, int material, int length, int thickness) {
        ModelRenderer thigh = legs[index] = joint(parent, x, y, z);
        int half = length / 2;
        float edge = thickness * -0.5F;
        box(thigh, material, edge, -1, edge, thickness, half + 2, thickness);
        ModelRenderer ankle = knees[index] = joint(thigh, 0, half, 0);
        box(ankle, material, edge + 0.5F, -1, edge + 0.5F, thickness - 1, length - half, thickness - 1);
        box(ankle, SHADOW, edge, length - half - 2, edge - 1, thickness, 2, thickness + 1);
    }

    private void humanoid(boolean large, boolean biped) {
        float belt = large ? -16 : -12;
        frame.rotationPointY = belt;
        torso(frame, large);
        humanFace(0, frame, 0, -11, 0, SKIN, large);
        pairArms(frame, large ? 10 : 6.5F, -6, 0, large);
        if(biped) {
            int length = -((int) belt);
            leg(0, frame, large ? -4 : -2.6F, 0, 0, CLOTH, length, large ? 6 : 4);
            leg(1, frame, large ? 4 : 2.6F, 0, 0, CLOTH, length, large ? 6 : 4);
        }
    }

    private void humanoidDetails() {
        if(kind.model == Shape.ANGEL) {
            boolean heavenly = kind.id.equals("heavenly_angel");
            wing(0, frame, -3, -6, 2, 13, true, heavenly ? BONE : PLUME, !heavenly);
            wing(1, frame, 3, -6, 2, 13, true, heavenly ? BONE : PLUME, !heavenly);
            if(heavenly) halo(heads[0]);
            else weapon(hands[0], false);
        } else if(kind.model == Shape.GORGON || kind.model == Shape.FURY) {
            snakes();
            if(kind.model == Shape.FURY) {
                horn(heads[0], -1, 4);
                horn(heads[0], 1, 4);
                wing(0, frame, -3, -5, 2, 9, false, PLUME, true);
                wing(1, frame, 3, -5, 2, 9, false, PLUME, true);
                weapon(hands[0], kind.id.equals("tisiphone"));
                mantle(frame, 10, 9, 6);
            }
        } else if(kind.model == Shape.DEMON) {
            int hornHeight = kind.id.equals("malacoda") ? 8 : kind.id.equals("plutus") ? 6 : 4;
            horn(heads[0], -1, hornHeight);
            horn(heads[0], 1, hornHeight - (kind.id.equals("plutus") ? 2 : 0));
            if(!kind.id.equals("plutus")) {
                boolean hooked = !kind.id.equals("infernal_demon");
                wing(0, frame, -4, -5, 2, 10, false, PLUME, true);
                wing(1, frame, 4, -5, 2, 10, false, PLUME, true);
                weapon(hands[0], hooked);
                makeTail(frame, 0, 1, 4, 4, 4, 4, hooked);
            } else {
                mantle(frame, 12, 12, 7);
                box(frame, TRIM, -4, -9, -4.8F, 8, 3, 1);
                box(frame, METAL, -2, -9.9F, -5.3F, 4, 4, 1);
            }
        }
    }

    private void mantle(ModelRenderer parent, int width, int length, int depth) {
        mantle = joint(parent, 0, -3, 3);
        box(mantle, CLOTH, -width * 0.5F, -3, 0, width, length, 2);
        box(mantle, TRIM, -width * 0.5F - 0.3F, length - 6, -0.2F, width, 2, 2);
        box(mantle, SHADOW, -width * 0.5F + 1, -1, 1, width - 2, length - 2, depth / 2);
    }

    private void halo(ModelRenderer head) {
        ModelRenderer halo = joint(head, 0, -9.2F, 0.4F);
        box(halo, TRIM, -5, 0, -5, 10, 1, 2);
        box(halo, TRIM, -5, 0, 3, 10, 1, 2);
        box(halo, BONE, -5, 0, -3, 2, 1, 6);
        box(halo, BONE, 3, 0, -3, 2, 1, 6);
    }

    private void snakes() {
        for(int i = 0; i < hair.length; i++) {
            float around = (float) (i * Math.PI / 4);
            ModelRenderer snake = hair[i] = joint(heads[0], MathHelper.cos(around) * 3.7F, -5.6F, MathHelper.sin(around) * 3.7F);
            box(snake, PLUME, -0.9F, -2, -0.95F, 2, 5, 2);
            ModelRenderer tip = hairTips[i] = joint(snake, 0, -2, 0);
            box(tip, SKIN, -0.8F, -3, -1, 2, 4, 2);
            box(tip, TRIM, -1, -3.5F, -1.2F, 2, 2, 3);
            box(tip, EYE, 0, -3.2F, -1.45F, 1, 1, 1);
        }
    }

    private void horn(ModelRenderer head, int side, int height) {
        ModelRenderer horn = joint(head, side * 4, -5, 1);
        horn.rotateAngleZ = side * 0.32F;
        box(horn, BONE, -1.6F, -height + 1, -1.3F, 3, height, 3);
        box(horn, TRIM, -1.2F, -height - 1, -1.9F, 2, 3, 2);
    }

    private void weapon(ModelRenderer hand, boolean hook) {
        blade = joint(hand, 0, 4, -1);
        blade.rotateAngleX = 1.57F;
        box(blade, SHADOW, -0.6F, -5, -0.65F, 1, hook ? 21 : 13, 1);
        if(hook) {
            box(blade, METAL, -1, -9, -1, 2, 6, 2);
            box(blade, METAL, 0, -9.2F, -1, 5, 2, 2);
            box(blade, METAL, 3, -8, -1.05F, 2, 4, 2);
            box(blade, BONE, 2.8F, -5, -1.01F, 1, 2, 1);
        } else {
            box(blade, TRIM, -2.5F, -0.6F, -0.6F, 5, 1, 1);
            box(blade, METAL, -1.2F, -9, -0.7F, 2, 9, 1);
            box(blade, BONE, -0.7F, -11, -0.67F, 1, 3, 1);
        }
    }

    private void huntingBow(ModelRenderer hand) {
        bow = joint(hand, 0, 4, 0);
        box(bow, TRIM, -0.5F, -6, -0.5F, 1, 14, 1);
        box(bow, TRIM, -0.5F, -8, 0, 1, 3, 3);
        box(bow, TRIM, -0.5F, 6, 0, 1, 3, 3);
        box(bow, BONE, -0.4F, -7, 2, 1, 15, 1);
    }

    private void wing(int index, ModelRenderer parent, float x, float y, float z, int size, boolean feathered, int color, boolean torn) {
        int side = index % 2 == 0 ? -1 : 1;
        ModelRenderer wing = wings[index] = joint(parent, x, y, z);
        box(wing, color, side < 0 ? -size : 0, -0.7F, -0.5F, size, 2, size * 2 / 3);
        ModelRenderer tip = pinions[index] = joint(wing, side * (size - 1), 0, size * 0.23F);
        box(tip, feathered ? PLUME : color, side < 0 ? -size / 2 : 0, -0.3F, 0, size / 2, 1, size / 2);
        for(int feather = 0; feather < 4; feather++) {
            if(torn && feather == 2) continue;
            ModelRenderer rib = joint(feather < 2 ? wing : tip, side * (feather % 2 + 1) * size * 0.23F, 0, size * 0.17F);
            rib.rotateAngleY = side * (0.22F + feather * 0.12F);
            box(rib, feather % 2 == 0 ? color : feathered ? TRIM : SKIN,
                    -0.7F, 0, 0, feathered ? 3 : 2, 1, size - feather - (torn ? 1 : 0));
        }
    }

    private void makeTail(ModelRenderer parent, float x, float y, float z, int parts, int length, int girth, boolean stinger) {
        for(int i = 0; i < parts; i++) {
            ModelRenderer joint = tail[i] = joint(parent, x, y, i == 0 ? z : length - 1);
            int width = Math.max(2, girth - i / 2);
            box(joint, i % 2 == 0 ? SKIN : CLOTH, -width * 0.5F, -width * 0.5F, -1, width, width, length + 1);
            box(joint, TRIM, -width * 0.5F + 0.7F, -width * 0.5F - 0.19F, -0.4F, width - 1, 1, 2);
            parent = joint;
            x = 0;
            y = 0;
        }
        if(stinger) {
            box(parent, METAL, -1.2F, -3, length - 1, 2, 4, 3);
            box(parent, BONE, -0.7F, -3.2F, length + 1, 1, 5, 1);
        }
    }

    private void minos() {
        humanoid(true, false);
        frame.rotationPointY = -17;
        box(frame, SKIN, -5.5F, 1, -4.4F, 11, 6, 9);
        box(frame, SHADOW, -5.2F, 5, -4.1F, 10, 8, 9);
        box(frame, TRIM, -7, 3, -5, 14, 2, 10);
        crown(heads[0], 8);
        makeTail(frame, 0, 11, 3, 7, 5, 7, false);
        for(int turn = 0; turn < coils.length; turn++) {
            float r = 9.6F - turn * 0.22F;
            ModelRenderer loop = coils[turn] = joint(frame, 0, 13 - turn * 2.0F, 0);
            for(int arc = 0; arc < 8; arc++) {
                float a = (float) (arc * Math.PI / 4);
                ModelRenderer segment = joint(loop, MathHelper.cos(a) * r, 0, MathHelper.sin(a) * r);
                segment.rotateAngleY = -a;
                box(segment, arc % 2 == 0 ? SKIN : PLUME, -1.2F, -0.6F, -r * 0.41F, 3, 2, 8);
            }
        }
    }

    private void crown(ModelRenderer head, int width) {
        box(head, METAL, -width * 0.5F, -7.2F, -5.2F, width, 2, 10);
        for(int tooth = -1; tooth <= 1; tooth++)
            box(head, TRIM, tooth * (width / 3F) - 0.75F, -10 + Math.abs(tooth), -5.25F, 2, 4, 1);
    }

    private void hound() {
        frame.rotationPointY = -12;
        box(frame, CLOTH, -7.5F, -7, -9, 15, 12, 24);
        box(frame, PLUME, -8, -9, -10, 16, 6, 15);
        box(frame, SHADOW, -5.6F, -4, 5, 11, 10, 10);
        for(int i = 0; i < heads.length; i++) {
            int side = i - 1;
            ModelRenderer head = heads[i] = joint(frame, side * 8.4F, -7 - (i == 1 ? 2 : 0), -8 + Math.abs(side) * 2);
            box(head, CLOTH, -4, -4, -4, 8, 8, 9);
            box(head, SKIN, -3.5F, -0.7F, -8, 7, 3, 6);
            box(head, SHADOW, -2, -0.7F, -9, 4, 2, 2);
            eye(head, -3.2F, -2.9F, -4.05F);
            eye(head, 1.1F, -2.9F, -4.05F);
            for(int ear = -1; ear <= 1; ear += 2) {
                ModelRenderer fold = joint(head, ear * 3.1F, -3, 2);
                fold.rotateAngleZ = ear * 0.35F;
                box(fold, PLUME, -1.05F, -5, -1, 2, 6, 3);
            }
            ModelRenderer jaw = jaws[i] = joint(head, 0, 2, -1);
            box(jaw, SKIN, -3.5F, 0, -7, 7, 3, 8);
            box(jaw, MOUTH, -2.5F, -0.35F, -6.8F, 5, 1, 6);
            box(jaw, BONE, -3.0F, -1.8F, -6, 1, 2, 1);
            box(jaw, BONE, 2, -1.8F, -6, 1, 2, 1);
            box(head, TRIM, -4.4F, 1.5F, 3, 9, 3, 2);
        }
        for(int i = 0; i < legs.length; i++) leg(i, frame, i % 2 == 0 ? -5.8F : 5.8F, 1, i < 2 ? -6 : 10, SKIN, 11, 5);
        makeTail(frame, 0, -4, 13, 4, 4, 4, false);
    }

    private void centaur() {
        frame.rotationPointY = -15;
        box(frame, PLUME, -6, -6, -7, 12, 10, 23);
        box(frame, SHADOW, -6.2F, -2, 8, 12, 6, 9);
        ModelRenderer human = joint(frame, 0, -13, -5.1F);
        torso(human, false);
        humanFace(0, human, 0, -8, -0.6F, SKIN, false);
        pairArms(human, 6, -6, 0, false);
        for(int i = 0; i < legs.length; i++) leg(i, frame, i % 2 == 0 ? -4.1F : 4.1F, 1, i < 2 ? -4 : 12, PLUME, 14, 4);
        makeTail(frame, 0, -4, 14, 3, 4, 3, false);
        huntingBow(hands[1]);
        weapon(hands[0], false);
        if(kind.id.equals("chiron")) {
            box(heads[0], BONE, -3.5F, 1.5F, -4.3F, 7, 5, 2);
            box(human, TRIM, -4.5F, -7.8F, -4.6F, 9, 2, 1);
        } else if(kind.id.equals("nessus")) {
            box(frame, TRIM, -6.3F, -6.5F, 2, 13, 2, 6);
            box(frame, CLOTH, -6.25F, -6.0F, 1.5F, 2, 10, 7);
            box(frame, CLOTH, 4.3F, -6.0F, 1.5F, 2, 10, 7);
        } else if(kind.id.equals("pholus")) {
            box(human, METAL, -3.6F, -7.5F, -4.1F, 7, 6, 2);
        }
    }

    private void harpy() {
        frame.rotationPointY = -10;
        box(frame, PLUME, -4.5F, -4.8F, -3.8F, 9, 8, 9);
        box(frame, CLOTH, -4.7F, -0.9F, -4.1F, 9, 5, 8);
        humanFace(0, frame, 0, -10, -1.3F, SKIN, false);
        for(int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            wing(i, frame, side * 3.8F, -4, 0.2F, 9, true, PLUME, true);
            leg(i, frame, side * 2.6F, 2, 0.9F, TRIM, 8, 3);
            for(int claw = 0; claw < 3; claw++) box(knees[i], BONE, claw - 1.5F, 3, -3, 1, 1, 3);
        }
        makeTail(frame, 0, -1, 4, 3, 3, 4, false);
    }

    private void tree() {
        frame.rotationPointY = -4;
        box(frame, CLOTH, -5.5F, -20, -4, 11, 23, 9);
        box(frame, PLUME, -3.5F, -27, -3, 7, 14, 6);
        box(frame, TRIM, -6, -10, -4.1F, 3, 14, 2);
        humanFace(0, frame, 0, -13, -4, CLOTH, false);
        heads[0].rotationPointZ = -3.5F;
        for(int i = 0; i < branches.length; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            ModelRenderer branch = branches[i] = joint(frame, side * (i < 2 ? 4.8F : 3), -8 - 6 * (i / 2), i % 3 - 1);
            box(branch, PLUME, -1.7F, -11, -1.2F, 3, 12, 3);
            box(branch, TRIM, side < 0 ? -6 : 1, -12, -0.7F, 5, 2, 2);
            box(branch, CLOTH, side < 0 ? -6.2F : 4.5F, -17, -0.6F, 2, 6, 2);
        }
        for(int i = 0; i < 4; i++) {
            ModelRenderer roots = joint(frame, 0, 1, 0);
            roots.rotateAngleY = i * 1.57F + 0.4F;
            box(roots, CLOTH, -2, 0, 3, 4, 3, 9);
            box(roots, PLUME, -1, 1, 10, 2, 2, 4);
        }
    }

    private void geryon() {
        frame.rotationPointY = -9;
        box(frame, SKIN, -7, -5, -6, 14, 9, 15);
        box(frame, PLUME, -6.1F, -5.5F, -1, 12, 6, 11);
        humanFace(0, frame, 0, -6, -7, SKIN, true);
        pairArms(frame, 7.8F, -3.8F, -4, true);
        for(int i = 0; i < 2; i++) {
            box(arms[i], PLUME, -3, -1, -3.2F, 6, 6, 2);
            wing(i, frame, i == 0 ? -6.6F : 6.6F, -3, 0.3F, 13, false, PLUME, false);
        }
        makeTail(frame, 0, 0.8F, 7, 8, 6, 11, true);
    }

    private void serpent() {
        frame.rotationPointY = -5;
        ModelRenderer head = heads[0] = joint(frame, 0, -5, -2);
        box(head, SKIN, -4, -3.5F, -7, 8, 5, 9);
        box(head, CLOTH, -4.4F, -3.6F, -2, 9, 7, 3);
        box(head, TRIM, -3.2F, -0.4F, -7.8F, 6, 3, 4);
        eye(head, -3.7F, -2.8F, -6.1F);
        eye(head, 1.5F, -2.8F, -6.1F);
        ModelRenderer jaw = jaws[0] = joint(head, 0, 1, 0);
        box(jaw, PLUME, -3.1F, 0.5F, -6.7F, 6, 2, 7);
        box(jaw, BONE, -2.7F, -1.1F, -6, 1, 2, 1);
        box(jaw, BONE, 1.7F, -1.1F, -6, 1, 2, 1);
        box(frame, SKIN, -4.2F, -6, -1, 8, 9, 7);
        makeTail(frame, 0, 1, 3, 9, 4, 9, false);
    }

    private void giantDetails() {
        if(kind.id.equals("nimrod")) {
            crown(heads[0], 10);
            box(frame, TRIM, -6, -8, -4.9F, 12, 3, 1);
            ModelRenderer horn = joint(hands[0], 0, 3.5F, -3);
            horn.rotateAngleX = -0.65F;
            box(horn, BONE, -1.2F, -3, -1, 2, 8, 2);
            box(horn, TRIM, -1.55F, -.5F, -1.4F, 3, 1, 3);
            ModelRenderer flare = joint(horn, 0, 4, 0);
            flare.rotateAngleX = -.8F;
            box(flare, BONE, -2, 0, -1.7F, 4, 4, 4);
            box(flare, TRIM, -2.45F, 3, -2.25F, 5, 1, 5);
        } else if(kind.id.equals("ephialtes")) {
            for(int i = 0; i < 2; i++) box(hands[i], METAL, -3.4F, 0.1F, -3, 7, 3, 6);
            for(int i = 0; i < 6; i++) {
                ModelRenderer link = joint(frame, -6 + i * 2.2F, 2 - 0.7F * i, -4);
                link.rotateAngleZ = i % 2 == 0 ? -0.56F : 0.25F;
                box(link, METAL, -1.8F, -0.55F, -0.6F, 4, 2, 1);
            }
            // A heavy restraint belt and two shoulder chains distinguish the bound giant at a distance.
            box(frame, METAL, -8.25F, 1, -4.1F, 17, 2, 8);
            for(int side = -1; side <= 1; side += 2) {
                for(int i = 0; i < 4; i++) {
                    ModelRenderer link = joint(frame, side * (5.9F - i * .65F), -7 + i * 2.3F, -4.6F);
                    link.rotateAngleZ = side * (i % 2 == 0 ? -.28F : .45F);
                    box(link, METAL, -1.1F, -1.5F, -.5F, 2, 4, 1);
                }
            }
        } else if(kind.id.equals("antaeus")) {
            box(frame, SKIN, -7.5F, -6.1F, -5, 15, 6, 2);
            for(int i = 0; i < 2; i++) box(hands[i], TRIM, -3, 3, -3.2F, 6, 2, 6);
        } else if(kind.id.equals("capaneus")) {
            mantle(frame, 16, 19, 7);
            box(frame, EMBER, -7.5F, -8, -4.9F, 15, 3, 1);
            box(heads[0], TRIM, -5.1F, -6.6F, -4.5F, 10, 2, 9);
        } else {
            box(frame, METAL, -4.7F, -5.3F, -4.6F, 9, 5, 2);
        }
    }

    private void lucifer() {
        frame.rotationPointY = -11;
        box(frame, SHADOW, -13, -17, -4, 26, 20, 12);
        box(frame, FROST, -10, -13, -5, 20, 12, 4);
        box(frame, CLOTH, -14, -17.5F, -5.1F, 28, 7, 9);
        humanFace(0, frame, 0, -22, -5, VERMILION, true);
        humanFace(1, frame, -9, -19, -1, SOOT, true);
        humanFace(2, frame, 9, -19, -1, OCHRE, true);
        horn(heads[0], -1, 5);
        horn(heads[0], 1, 5);
        pairArms(frame, 14, -14, 0, true);
        for(int i = 0; i < wings.length; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            wing(i, frame, side * 10.5F, -17 + i / 2 * 5.8F, 5 + i / 2 * 2, 18 - i / 2 * 2, false,
                    i < 2 ? FROST : PLUME, i >= 4);
        }
        cage = joint(root, 0, 0, 0);
        for(int i = 0; i < 8; i++) {
            float a = (float) (i * Math.PI * 0.25);
            ModelRenderer shard = joint(cage, MathHelper.cos(a) * 10F, 0, MathHelper.sin(a) * 8F);
            shard.rotateAngleZ = (i % 3 - 1) * 0.25F;
            shard.rotateAngleX = (i % 2 == 0 ? -1 : 1) * 0.14F;
            box(shard, ICE, -2.5F, -7 - (i * 7 % 8), -2.4F, 5, 9 + i * 7 % 8, 5);
            box(shard, FROST, -1.4F, -9 - (i * 7 % 8), -1.5F, 3, 6, 3);
        }
    }

    private void soulDetails() {
        robe = joint(frame, 0, -6, 0.3F);
        box(robe, TRIM, -5.3F, 0, -3.75F, 11, 8, 8);
        box(robe, SOOT, -4.7F, 6.1F, -3.5F, 10, 1, 7);
        caps = joint(heads[0], 0, 0, 0);
        box(caps, FROST, -4.05F, -6.2F, -4.09F, 8, 2, 8);
        for(int i = 0; i < flames.length; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            int row = i / 2;
            ModelRenderer flame = flames[i] = joint(frame, side * (4 + row * 0.5F), 5 - row * 5, row % 2 == 0 ? -3 : 3);
            box(flame, EMBER, -1.7F, -8 - i % 3, -0.9F, 4, 10 + i % 3, 2);
            box(flame, OCHRE, -0.9F, -5, -1.05F, 2, 6, 2);
            box(flame, EMBER, -0.9F, -11 - i % 3, -0.8F, 2, 4, 2);
        }
        cage = joint(root, 0, 0, 0);
        for(int i = 0; i < 4; i++) {
            ModelRenderer spike = joint(cage, i % 2 == 0 ? -5.8F : 5.8F, 0, i < 2 ? -2.9F : 3.8F);
            spike.rotateAngleZ = (i % 2 == 0 ? 1 : -1) * 0.27F;
            box(spike, ICE, -1.5F, -11 - i * 4 % 7, -2, 3, 12 + i * 4 % 7, 4);
        }
    }

    private void weight() {
        frame.rotationPointY = -7.5F;
        box(frame, CLOTH, -6.6F, -5.5F, -7.5F, 13, 11, 15);
        box(frame, SHADOW, -7.5F, -4.5F, -5.7F, 15, 9, 11);
        box(frame, PLUME, -5, -7.6F, -5, 10, 15, 10);
        box(frame, TRIM, -4.9F, -6, -7.7F, 9, 2, 1);
        box(frame, TRIM, 1, -4.9F, -7.7F, 1, 7, 1);
        box(frame, SHADOW, -5, 4, -7.8F, 9, 1, 1);
    }

    @Override
    public void render(Entity entity, float limb, float movement, float age, float yaw, float pitch, float scale) {
        UnderworldCreature creature = (UnderworldCreature) entity;
        int action = creature.animation();
        float progress = creature.actionAge() + MathHelper.clamp_float(age - entity.ticksExisted, 0, 1);
        float impact = pulse(progress, 8, 18), sweep = pulse(progress, 11, 22);
        float stride = MathHelper.cos(limb * 0.74F) * movement;
        float breath = MathHelper.sin(age * 0.11F);
        boolean flying = creature.isFlying() || action == FLY;
        root.rotateAngleX = 0;
        root.rotateAngleY = 0;
        root.rotateAngleZ = 0;
        root.rotationPointY = 24;
        frame.rotateAngleX = action == LUNGE ? 0.34F * sweep : action == STRAIN ? 0.21F + breath * 0.07F : breath * 0.018F;
        frame.rotateAngleY = action == CLAW ? 0.31F * impact : 0;
        frame.rotateAngleZ = kind.model == Shape.WEIGHT ? limb * 0.66F : 0;
        animateHeads(age, yaw, pitch, action, progress);
        animateLegs(age, stride, flying, action);
        animateArms(age, stride, action, impact, sweep);
        if (kind == Kind.ANTAEUS && (action == CARRY || action == LOWER)) {
            float lower = creature.loweringProgress();
            frame.rotateAngleX = .14F + lower * .55F;
            for (int i = 0; i < arms.length; i++) {
                int side = i == 0 ? -1 : 1;
                arms[i].rotateAngleX = -1.6F + lower * .98F;
                arms[i].rotateAngleY = -side * .45F;
                hands[i].rotateAngleX = -.28F;
                knees[i].rotateAngleX += lower * .35F;
            }
        }
        if (kind == Kind.NIMROD && action == CAST) {
            arms[0].rotateAngleX = -1.4F;
            arms[0].rotateAngleY = .5F;
            hands[0].rotateAngleX = -.65F;
        }
        if (kind == Kind.EPHIALTES) {
            for (int i = 0; i < arms.length; i++) {
                int side = i == 0 ? -1 : 1;
                arms[i].rotateAngleX = -.55F;
                arms[i].rotateAngleY = -side * .45F;
                arms[i].rotateAngleZ = -side * .28F;
            }
        }
        animateWings(age, flying, action);
        animateTail(age, action, impact);
        if(mantle != null) mantle.rotateAngleX = -0.08F - movement * 0.39F + breath * 0.04F;
        if(kind.model == Shape.SOUL) animateSoul(creature, age, action, impact);
        if(kind.model == Shape.MINOS) animateCoils(creature, age, action, progress);
        if(kind.model == Shape.TREE) {
            for(int i = 0; i < branches.length; i++) {
                branches[i].rotateAngleZ = (i % 2 == 0 ? -1 : 1) * (0.59F - i * 0.046F)
                        + MathHelper.sin(age * 0.115F + i * 0.6F) * (action == REGENERATE ? 0.29F : 0.07F);
            }
        }
        root.render(scale);
    }

    void renderDisguise(float age, float yaw, float pitch, boolean moving) {
        frame.rotateAngleX = (moving ? 0.06F : 0) + MathHelper.sin(age * 0.19F) * 0.06F;
        animateHeads(age, yaw, pitch, IDLE, 0);
        animateTail(age, IDLE, 0);
        root.render(1F / 16F);
    }

    private void animateHeads(float age, float yaw, float pitch, int action, float progress) {
        for(int i = 0; i < heads.length; i++) {
            if(heads[i] == null) continue;
            float delay = i == 1 ? 0 : i == 2 ? 3 : 1.5F;
            float motion = MathHelper.sin(age * (kind.model == Shape.LUCIFER ? 0.093F : 0.145F) + i * 2.13F);
            float gesture = pulse(progress - delay, action == ROAR ? 10 : 7, action == ROAR ? 26 : 17);
            float offset = kind.model == Shape.LUCIFER ? i == 1 ? -0.69F : i == 2 ? 0.69F : 0F
                    : kind.model == Shape.HOUND ? (i - 1) * 0.14F : 0F;
            heads[i].rotateAngleY = offset + yaw * DEG * (kind.model == Shape.LUCIFER ? 0.09F : 0.56F) + motion * 0.08F;
            heads[i].rotateAngleX = pitch * DEG * 0.53F + motion * 0.07F;
            if(action == BITE || action == LUNGE) heads[i].rotateAngleX += gesture * 0.33F;
            if(action == ROAR || action == CAST) heads[i].rotateAngleX -= gesture * 0.25F;
            if(jaws[i] != null) jaws[i].rotateAngleX = -0.07F + motion * 0.05F
                    - (action == BITE || action == ROAR || action == CAST ? gesture * 0.68F : 0)
                    - (kind.model == Shape.LUCIFER ? (1 + motion) * 0.2F : 0);
        }
        for(int i = 0; i < hair.length; i++) {
            if(hair[i] == null) continue;
            float motion = MathHelper.sin(age * 0.17F + i * 0.9F);
            float around = i * 0.7853982F;
            hair[i].rotateAngleX = MathHelper.sin(around) * 0.55F + motion * 0.22F;
            hair[i].rotateAngleZ = -MathHelper.cos(around) * 0.56F + motion * (action == CAST ? 0.5F : 0.22F);
            hairTips[i].rotateAngleX = motion * 0.4F;
            hairTips[i].rotateAngleZ = MathHelper.cos(age * 0.18F + i) * 0.28F;
        }
    }

    private void animateLegs(float age, float stride, boolean flying, int action) {
        for(int i = 0; i < legs.length; i++) {
            if(legs[i] == null) continue;
            float phase = i % 3 == 0 ? 1 : -1;
            float angle = stride * phase * (kind.model == Shape.CENTAUR ? 0.94F : 0.84F);
            if(flying) angle = (i < 2 ? 0.5F : -0.47F) + MathHelper.sin(age * 0.18F + i) * 0.08F;
            if(action == PERCH) angle = -0.42F;
            legs[i].rotateAngleX = angle;
            knees[i].rotateAngleX = flying ? 0.65F : action == PERCH ? 0.61F : Math.max(0, -angle) * 0.52F;
        }
    }

    private void animateArms(float age, float stride, int action, float impact, float sweep) {
        for(int i = 0; i < arms.length; i++) {
            if(arms[i] == null) continue;
            int side = i == 0 ? -1 : 1;
            arms[i].rotateAngleX = stride * side * 0.66F + MathHelper.sin(age * 0.105F + side) * 0.03F;
            arms[i].rotateAngleY = 0;
            arms[i].rotateAngleZ = side * -0.095F;
            hands[i].rotateAngleX = 0;
            if(action == CLAW || action == LUNGE) {
                arms[i].rotateAngleX -= (i == 0 ? 1.55F : 0.85F) * impact;
                arms[i].rotateAngleZ -= side * 0.25F * sweep;
                hands[i].rotateAngleX -= impact * 0.28F;
            } else if(action == CAST || action == COIL || action == STRAIN) {
                float extent = action == STRAIN ? 1.0F : 0.5F + sweep * 0.5F;
                arms[i].rotateAngleX -= extent;
                arms[i].rotateAngleY = -side * 0.31F * extent;
                hands[i].rotateAngleX = -0.33F * extent;
            }
            if(kind.model == Shape.LUCIFER) arms[i].rotateAngleX = -0.34F + side * MathHelper.sin(age * 0.08F) * 0.07F;
            if(kind.model == Shape.GERYON) arms[i].rotateAngleX -= 0.47F;
        }
        if(bow != null) bow.showModel = action == CAST || action == IDLE || action == STRAIN;
        if(blade != null) blade.showModel = bow == null || !bow.showModel;
    }

    private void animateWings(float age, boolean flying, int action) {
        for(int i = 0; i < wings.length; i++) {
            if(wings[i] == null) continue;
            int side = i % 2 == 0 ? -1 : 1;
            float flap = MathHelper.sin(age * (kind.model == Shape.LUCIFER ? CocytusAtmosphere.LUCIFER_WING_RATE + i / 2 * 0.023F
                    : flying ? 0.60F : 0.13F) + i / 2 * 1.06F);
            boolean spread = flying || kind.model == Shape.LUCIFER || action == CAST;
            float fan = kind.model == Shape.LUCIFER ? (1 - i / 2) * 0.39F : 0;
            wings[i].rotateAngleX = spread ? 0.17F - fan * 0.45F : 0.2F;
            wings[i].rotateAngleY = side * (spread ? 0.13F + fan : -0.83F - (action == PERCH ? 0.16F : 0));
            wings[i].rotateAngleZ = side * ((spread ? 0.2F + flap * 0.42F : -0.50F + flap * 0.065F) + fan);
            pinions[i].rotateAngleY = side * (spread ? flap * 0.25F : -0.55F);
            pinions[i].rotateAngleZ = side * flap * 0.28F;
        }
    }

    private void animateTail(float age, int action, float impact) {
        for(int i = 0; i < tail.length; i++) {
            if(tail[i] == null) continue;
            float wave = MathHelper.sin(age * (kind.model == Shape.SERPENT ? 0.3F : 0.17F) - 0.62F * i);
            tail[i].rotateAngleY = wave * (kind.model == Shape.SERPENT ? 0.38F : 0.18F);
            tail[i].rotateAngleX = kind.model == Shape.MINOS ? -0.1F + (action == COIL ? -0.33F : 0)
                    : kind.model == Shape.GERYON ? -0.10F - i * 0.024F - impact * 0.20F : -0.05F + wave * 0.11F;
        }
    }

    private void animateCoils(UnderworldCreature creature, float age, int action, float progress) {
        int count = Math.min(coils.length, creature.coils());
        for(int i = 0; i < coils.length; i++) {
            coils[i].showModel = i < count && (action != COIL || progress >= 3 + 3 * i);
            coils[i].rotateAngleY = -age * 0.045F + i * 0.58F;
            coils[i].rotateAngleX = MathHelper.sin(age * 0.17F + i) * 0.12F;
        }
        for(int i = 1; i < tail.length && tail[i] != null; i++) tail[i].showModel = action != COIL || progress < 9 + i * 2;
    }

    private void animateSoul(UnderworldCreature creature, float age, int action, float impact) {
        SoulStyle style = creature.soulStyle();
        boolean frozen = style == SoulStyle.CAINA || style == SoulStyle.ANTENORA || style == SoulStyle.PTOLOMEA || style == SoulStyle.JUDECCA;
        boolean ember = style == SoulStyle.FLAME || style == SoulStyle.SCORCHED || style == SoulStyle.INVERTED;
        robe.showModel = style == SoulStyle.GILDED;
        caps.showModel = frozen;
        cage.showModel = frozen;
        for(int i = 0; i < flames.length; i++) {
            flames[i].showModel = ember || style == SoulStyle.SHED && action == REGENERATE && i < 3;
            flames[i].rotateAngleZ = MathHelper.sin(age * 0.3F + i * 1.2F) * 0.22F;
            flames[i].rotateAngleX = MathHelper.sin(age * 0.38F + i * 0.8F) * 0.20F;
        }
        for(int i = 0; i < arms.length; i++) {
            legs[i].showModel = !frozen;
            arms[i].showModel = style != SoulStyle.PTOLOMEA && style != SoulStyle.JUDECCA;
        }
        if(style == SoulStyle.INVERTED) {
            root.rotateAngleZ = (float) Math.PI;
            root.rotationPointY = 24 - heightPixels * 0.86F;
        } else if(style == SoulStyle.BACKWARD) {
            root.rotateAngleY = (float) Math.PI;
            heads[0].rotateAngleY += (float) Math.PI;
        } else if(style == SoulStyle.SUBMERGED || style == SoulStyle.BLOODBOUND || style == SoulStyle.PITCH || style == SoulStyle.SEWAGE) {
            frame.rotateAngleX += MathHelper.sin(age * 0.19F) * 0.23F;
            root.rotationPointY = 27 + MathHelper.sin(age * 0.15F) * 0.75F;
        } else if(style == SoulStyle.HURRICANE) {
            root.rotateAngleZ = 0.28F + MathHelper.sin(age * 0.22F) * 0.25F;
            root.rotateAngleX = 0.20F + MathHelper.cos(age * 0.18F) * 0.23F;
        } else if(frozen) {
            root.rotationPointY = style == SoulStyle.CAINA ? 28 : style == SoulStyle.ANTENORA ? 30 : 33;
            heads[0].rotateAngleX *= style == SoulStyle.CAINA ? 0.42F : 0.05F;
        } else if(style == SoulStyle.GILDED) {
            frame.rotateAngleX = 0.23F + MathHelper.sin(age * 0.16F) * 0.05F;
            heads[0].rotateAngleX += 0.16F;
        } else if(style == SoulStyle.PUSHER) {
            frame.rotateAngleX += 0.36F;
            for(ModelRenderer arm : arms) arm.rotateAngleX = -1.18F - impact * 0.27F;
        } else if(style == SoulStyle.ENTOMBED) {
            root.rotationPointY = 31;
            for(ModelRenderer arm : arms) arm.rotateAngleX = -0.4F;
        }
        if(action == REGENERATE) frame.rotateAngleZ = MathHelper.sin(age * 0.31F) * impact * 0.23F;
        else frame.rotateAngleZ = 0;
    }

    private static float pulse(float time, float peak, float end) {
        float value = MathHelper.clamp_float(time < peak ? time / peak : (end - time) / (end - peak), 0, 1);
        return value * value * (3 - 2 * value);
    }
}
