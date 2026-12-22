package com.hbm.render.model;

import com.hbm.entity.mob.clover.EntityHumanScaleParasite;
import com.hbm.render.model.CloverGeometry.Shape;
import org.lwjgl.opengl.GL11;

/** Original arthropod anatomy with six independently articulated limbs. */
public final class ModelHumanScaleParasite {
    private final CloverGeometry mesh = new CloverGeometry();
    private boolean detail;
    private float red, green, blue;

    public void render(EntityHumanScaleParasite entity, float partial, boolean detail) {
        this.detail = detail;
        double age = entity.ticksExisted + partial;
        double stride = entity.prevLimbSwingAmount + (entity.limbSwingAmount - entity.prevLimbSwingAmount) * partial;
        double phase = (entity.limbSwing - entity.limbSwingAmount * (1 - partial)) * 2.0;
        double biting = Math.sin(Math.PI * Math.max(0, Math.min(1, (entity.getBiteTicks() - partial) / 12.0)));
        double jump = !entity.onGround && !entity.isClimbing() ? 1 : 0;
        double death = entity.deathTime > 0 ? Math.min(1, (entity.deathTime + partial) / 20.0) : 0;
        float hurt = Math.max(0, entity.hurtTime - partial) / 10F;
        red = 1.0F;
        green = 1.0F - hurt * 0.45F;
        blue = 1.0F - hurt * 0.5F;

        GL11.glPushMatrix();
        if (entity.isClimbing()) {
            GL11.glTranslated(0, 0.47, 0);
            GL11.glRotated(-73, 1, 0, 0);
            GL11.glTranslated(0, -0.47, 0);
            stride = Math.max(stride, 0.55);
            phase = age * 0.46;
        }
        GL11.glRotated(death * 78, 0, 0, 1);
        double lift = Math.sin(age * 0.15) * 0.025 + Math.cos(phase * 2) * stride * 0.045;
        GL11.glTranslated(0, lift - death * 0.18, 0);
        // An armored tapered cephalothorax, flexing waist and raised abdomen.
        tint(1.4F, 1.31F, 1.21F);
        mesh.oval(0, 0.64, 0.12, 0.27, 0.38, 0.40, Shape.SHELL, detail);
        mesh.oval(0, 0.55, -0.31, 0.24, 0.26, 0.28, Shape.SHELL, detail);
        for (int i = 0; i < 4; i++) {
            double z = -0.17 - i * 0.10;
            tint(1.35F - i * 0.1F, 1.24F - i * 0.07F, 1.10F);
            mesh.oval(0, 0.72 - i * 0.035, z, 0.24 - i * 0.035, 0.14, 0.16, Shape.SHELL, detail);
        }
        tint(1.65F, 0.80F, 0.72F);
        mesh.oval(0, 0.40, 0.08, 0.16, 0.21, 0.28, Shape.FLESH, detail);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) {
                double wave = phase + i * 2.094 + (side > 0 ? Math.PI : 0);
                double swing = Math.cos(wave) * stride * 0.23;
                double footLift = Math.max(0, Math.sin(wave)) * stride * 0.19 + jump * 0.18 + death * 0.12;
                double z0 = 0.19 - i * 0.23;
                double kx = side * (0.47 - jump * 0.085 - death * 0.16);
                double ky = 0.56 + footLift * 0.64;
                double kz = z0 + (1 - i) * 0.24 + swing * 0.38;
                double ax = side * (0.54 - jump * 0.18 - death * 0.25);
                double az = z0 + (1 - i) * 0.32 + swing;
                tint(1.55F, 1.42F, 1.29F);
                mesh.bone(side * 0.17, 0.57 - i * 0.07, z0, kx, ky, kz, 0.071, 0.068, Shape.MUSCLE, detail);
                tint(0.92F, 0.85F, 0.80F);
                mesh.oval(kx, ky, kz, 0.080, 0.084, 0.083, Shape.SHELL, detail);
                tint(1.30F, 1.27F, 1.18F);
                mesh.bone(kx, ky, kz, ax, 0.055 + footLift, az, 0.063, 0.058, Shape.TENDON, detail);
                tint(0.7F, 0.66F, 0.62F);
                mesh.bone(ax, 0.08 + footLift, az, ax - side * 0.045, footLift, az + 0.075, 0.048, 0.051, Shape.TAPER, detail);
            }
        }
        head(age, biting, death);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void head(double age, double bite, double death) {
        GL11.glPushMatrix();
        GL11.glTranslated(0, 0.78, 0.29);
        GL11.glRotated(-bite * 23 + Math.sin(age * 0.08) * 3, 1, 0, 0);
        tint(1.55F, 1.45F, 1.31F);
        mesh.oval(0, 0, 0.07, 0.25, 0.25, 0.29, Shape.SHELL, detail);
        // Mouth membrane and independently hinged grasping mandibles.
        tint(1.6F, 0.68F, 0.64F);
        mesh.oval(0, -0.10, 0.21, 0.125, 0.17, 0.19, Shape.SAC, detail);
        for (int side = -1; side <= 1; side += 2) {
            tint(0.9F, 0.81F, 0.74F);
            mesh.oval(side * 0.175, 0.08, 0.23, 0.084, 0.10, 0.090, Shape.SHELL, detail);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            tint(0.09F, 0.15F, 0.15F);
            mesh.oval(side * 0.198, 0.09, 0.276, 0.055, 0.065, 0.045, Shape.ELLIPSOID, detail);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glPushMatrix();
            GL11.glTranslated(side * 0.13, -0.11, 0.16);
            GL11.glRotated(side * (22 + bite * 42 + Math.sin(age * 0.21) * 8 - death * 11), 0, 1, 0);
            tint(1.70F, 1.48F, 1.22F);
            mesh.bone(0, 0, 0, side * 0.065, -0.08, 0.25 + bite * 0.08, 0.07, 0.076, Shape.MUSCLE, detail);
            mesh.bone(side * 0.065, -0.08, 0.25 + bite * 0.08, -side * 0.05, -0.10, 0.35 + bite * 0.08,
                0.06, 0.066, Shape.TAPER, detail);
            GL11.glPopMatrix();
            // Thin sensory appendages and hook-like handling claws below the mouth.
            tint(1.62F, 1.42F, 1.22F);
            mesh.bone(side * 0.15, 0.16, 0.13, side * 0.29, 0.23, 0.38 + Math.sin(age * 0.2 + side) * 0.06,
                0.029, 0.028, Shape.TAPER, detail);
            mesh.bone(side * 0.11, -0.15, 0.08, side * 0.21, -0.27, 0.28 + bite * 0.1, 0.048, 0.049, Shape.TENDON, detail);
            mesh.bone(side * 0.21, -0.27, 0.28 + bite * 0.1, side * 0.065, -0.24, 0.40 + bite * 0.1,
                0.042, 0.041, Shape.TAPER, detail);
        }
        GL11.glPopMatrix();
    }

    private void tint(float r, float g, float b) {
        GL11.glColor4f(Math.min(1, red * r), Math.min(1, green * g), Math.min(1, blue * b), 1);
    }
}
