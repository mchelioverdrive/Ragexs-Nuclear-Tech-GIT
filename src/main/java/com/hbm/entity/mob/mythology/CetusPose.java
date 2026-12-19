package com.hbm.entity.mob.mythology;

import net.minecraft.util.MathHelper;

/** Shared centerline for the skin, hit regions, and attack origins. Units are world blocks. */
public final class CetusPose {
    private static final float LOOP_RATE = (float) (Math.PI * 2 / 4096);
    private static final float[] LENGTH = { -36, -31, -26, -20, -13, -6, 0, 6, 11, 16, 20 };
    private static final float[] RISE = { 2, 2.2F, 2.5F, 3.1F, 3.7F, 4.2F, 4.1F, 5.4F, 8.1F, 11.8F, 15.5F };
    private static final float[] WIDTH = { .35F, 1.35F, 1.85F, 2.65F, 3.5F, 4.35F, 4.2F, 3.3F, 2.7F, 2.3F, 2.05F };
    private static final float[] HEIGHT = { .35F, 1.1F, 1.55F, 2.25F, 2.95F, 3.55F, 3.6F, 3.1F, 2.65F, 2.35F, 2.05F };
    public static final int RINGS = LENGTH.length;
    public static final int HEAD = RINGS - 1;
    public static final float SKULL_LENGTH = 12;
    public static final int PARTS = 13;
    public final float[] x = new float[RINGS], y = new float[RINGS], z = new float[RINGS];
    public float headYaw, headPitch, jaw, fins;

    public static float halfWidth(int ring) { return WIDTH[ring]; }
    public static float halfHeight(int ring) { return HEIGHT[ring]; }

    void update(int state, float age, float surface) {
        float sweep = state == EntityCetus.SWEEP ? pulse(age, 13, 28) : 0;
        float bite = state == EntityCetus.BITE ? pulse(age, 6, 19) : 0;
        float lunge = state == EntityCetus.LUNGE ? pulse(age, 18, 32) : 0;
        float breach = state == EntityCetus.BREACH ? pulse(age, 27, 65) : 0;
        float dive = state == EntityCetus.DIVE ? pulse(age, 15, 37) : 0;
        float reach = Math.max(bite * .66F, lunge);
        fins = MathHelper.sin(surface * (117 * LOOP_RATE)) * .18F + dive * .2F;
        for (int i = 0; i < RINGS; i++) {
            float forward = LENGTH[i], tail = Math.max(0, -forward / 36), neck = Math.max(0, forward / 20);
            x[i] = MathHelper.sin(surface * (111 * LOOP_RATE) - forward * .19F) * (.55F + tail * 3.8F + neck * .54F)
                + sweep * tail * tail * 9;
            y[i] = RISE[i] + MathHelper.cos(surface * (68 * LOOP_RATE) + forward * .18F) * (.38F + tail * .65F)
                + neck * neck * (breach * 5 - dive * 3.8F - reach * 1.4F);
            z[i] = forward + neck * neck * (reach * 1.8F - breach * 1.6F);
        }
        headYaw = MathHelper.sin(surface * (111 * LOOP_RATE) - 3.6F) * .13F + sweep * .15F;
        headPitch = -.08F - breach * .30F + dive * .21F + reach * .10F;
        jaw = .13F + Math.max(bite * .63F, Math.max(lunge * .56F, breach * .50F));
    }

    private static float pulse(float age, float peak, float end) {
        float fraction = MathHelper.clamp_float(age < peak ? age / peak : (end - age) / (end - peak), 0, 1);
        return fraction * fraction * (3 - 2 * fraction);
    }

    float partX(int part) {
        if (part < HEAD) return (x[part] + x[part + 1]) * .5F;
        return x[HEAD] + MathHelper.sin(headYaw) * skullOffset(part);
    }

    float partY(int part) {
        if (part < HEAD) return (y[part] + y[part + 1]) * .5F;
        return y[HEAD] - MathHelper.sin(headPitch) * skullOffset(part) - MathHelper.sin(jaw) * skullOffset(part) * .35F;
    }

    float partZ(int part) {
        if (part < HEAD) return (z[part] + z[part + 1]) * .5F;
        return z[HEAD] + MathHelper.cos(headYaw) * skullOffset(part);
    }

    private static float skullOffset(int part) { return (part - HEAD) * 4 + 2; }

    static float partRadius(int part) {
        if (part >= HEAD) return part == PARTS - 1 ? 2.25F : 2.65F;
        return Math.max((LENGTH[part + 1] - LENGTH[part]) * .55F, Math.max(WIDTH[part], WIDTH[part + 1]));
    }

    static float partHalfHeight(int part) {
        if (part >= HEAD) return part == PARTS - 1 ? 1.95F : 2.4F;
        return Math.max(HEIGHT[part], HEIGHT[part + 1]) + (part >= 6 ? 1F : .2F);
    }

}
