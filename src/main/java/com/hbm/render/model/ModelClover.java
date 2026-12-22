package com.hbm.render.model;

import com.hbm.entity.mob.clover.CloverPose;
import com.hbm.render.model.CloverGeometry.Shape;
import org.lwjgl.opengl.GL11;

import static com.hbm.entity.mob.clover.CloverPose.Joint.*;

/** An original sculpted model. All major attachments share the server pose. */
public final class ModelClover {
    private final CloverGeometry mesh = new CloverGeometry();
    private boolean detail;
    private CloverPose pose;

    public void render(CloverPose pose, boolean detail, float color) {
        this.pose = pose;
        this.detail = detail;

        skin(color, 0.96F, 0.96F, 0.93F);
        segment(PELVIS, SPINE, 7.8, 6.5, Shape.FLESH);
        segment(SPINE, CHEST, 13.5, 9.2, Shape.FLESH);
        segment(CHEST, NECK, 9, 7.8, Shape.MUSCLE);
        segment(NECK, HEAD, 5.7, 5.5, Shape.FLESH);
        segment(LEFT_HIP, RIGHT_HIP, 5.5, 5.5, Shape.FLESH);
        segment(LEFT_SHOULDER, CHEST, 7.4, 7.8, Shape.MUSCLE);
        segment(RIGHT_SHOULDER, CHEST, 7.4, 7.8, Shape.MUSCLE);
        chestDetail(color);
        forelimb(LEFT_SHOULDER, pose.digitCurlLeft, 1, color);
        forelimb(RIGHT_SHOULDER, pose.digitCurlRight, -1, color);
        hindlimb(LEFT_HIP, 1, color);
        hindlimb(RIGHT_HIP, -1, color);

        skin(color, 0.87F, 0.91F, 0.85F);
        segment(PELVIS, TAIL_BASE, 5, 4.9, Shape.FLESH);
        for (int i = 0; i < 5; i++)
            segment(TAIL_BASE + i, TAIL_BASE + i + 1, 4.9 - i * 0.85, 4.5 - i * 0.77, Shape.TENDON);
        for (int i = TAIL_LEFT; i <= TAIL_RIGHT; i++)
            segment(TAIL_5, i, 1.55, 1.12, Shape.TAPER);

        feeder(LEFT_FEEDING_BASE, color);
        feeder(RIGHT_FEEDING_BASE, color);
        head(color);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void chestDetail(float color) {
        int root = SPINE;
        GL11.glPushMatrix();
        GL11.glTranslated(pose.x[root], pose.y[root], pose.z[root]);
        CloverGeometry.orientAlong(pose.x[CHEST] - pose.x[root], pose.y[CHEST] - pose.y[root], pose.z[CHEST] - pose.z[root]);
        // Long dorsal arches, sternum and narrowing paired rib arcs.
        skin(color, 0.79F, 0.82F, 0.78F);
        mesh.oval(0, 6, -7.0, 4.3, 9.1, 3.5, Shape.FLESH, detail);
        mesh.oval(0, 5, 6.4, 3.2, 7.7, 2.8, Shape.FLESH, detail);
        for (int side = -1; side <= 1; side += 2) {
            skin(color, 0.91F, 0.88F, 0.82F);
            mesh.oval(side * 6.6, 5.5, 3.4, 5.8, 8.1, 5.7, Shape.MUSCLE, detail);
            for (int i = 0; i < (detail ? 5 : 3); i++) {
                double y = i * (detail ? 1.7 : 2.8) + 0.5;
                double r = 7 + i * (detail ? 0.65 : 1.2);
                skin(color, 0.74F, 0.78F, 0.71F);
                mesh.bone(side * r, y + 2.3, -4.5, side * (r + 1.1), y, 0.8, 1.35, 1.2, Shape.FLESH, detail);
                mesh.bone(side * (r + 1.1), y, 0.8, side * 4.0, y - 1.0, 6.0, 1.12, 1.05, Shape.FLESH, detail);
            }
        }
        GL11.glPopMatrix();
    }

    private void forelimb(int shoulder, double curl, int side, float color) {
        skin(color, 0.94F, 0.97F, 0.93F);
        segment(shoulder, shoulder + 1, 6.0, 5.4, Shape.MUSCLE);
        skin(color, 0.84F, 0.89F, 0.84F);
        joint(shoulder + 1, 4.3, 4.8, 4.2);
        segment(shoulder + 1, shoulder + 2, 4.8, 4.0, Shape.TENDON);
        skin(color, 0.94F, 0.95F, 0.88F);
        joint(shoulder + 2, 3.0, 3.5, 2.8);
        hand(shoulder + 2, shoulder + 3, side, curl, false, color);
    }

    private void hindlimb(int hip, int side, float color) {
        skin(color, 0.95F, 0.96F, 0.91F);
        segment(hip, hip + 1, 6.2, 5.1, Shape.MUSCLE);
        skin(color, 0.89F, 0.91F, 0.85F);
        segment(hip + 1, hip + 2, 4.6, 4.0, Shape.TENDON);
        joint(hip + 1, 3.6, 4.1, 3.7);
        hand(hip + 2, hip + 3, side, 0.18, true, color);
    }

    /** Hand/foot frame inherited from the arm; each digit has a second pivot. */
    private void hand(int root, int end, int side, double curl, boolean hind, float color) {
        double dx = pose.x[end] - pose.x[root], dy = pose.y[end] - pose.y[root], dz = pose.z[end] - pose.z[root];
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        GL11.glPushMatrix();
        GL11.glTranslated(pose.x[root], pose.y[root], pose.z[root]);
        CloverGeometry.orientAlong(dx, dy, dz);
        skin(color, 0.86F, 0.89F, 0.81F);
        mesh.oval(0, length * 0.5, 0, hind ? 3.7 : 4.45, length * 0.66, 2.5, Shape.FLESH, detail);
        int fingers = hind ? 3 : 4;
        for (int i = 0; i < fingers; i++) {
            double f = i - (fingers - 1) * 0.5;
            GL11.glPushMatrix();
            GL11.glTranslated(f * (hind ? 2.0 : 1.9), length * 0.83, 0);
            GL11.glRotated(f * 9, 0, 0, 1);
            GL11.glRotated(12 + curl * 23 + Math.abs(f) * 4, 1, 0, 0);
            double digitLength = (hind ? 3.2 : 4.7) - Math.abs(f) * 0.62;
            mesh.bone(0, 0, 0, 0, digitLength * 0.6, 0, 1.02, 0.9, Shape.TENDON, detail);
            GL11.glTranslated(0, digitLength * 0.6, 0);
            GL11.glRotated(18 + curl * 34 + i * 2, 1, 0, 0);
            mesh.bone(0, 0, 0, 0, digitLength * 0.58, 0, 0.82, 0.7, Shape.TENDON, detail);
            skin(color, 0.5F, 0.53F, 0.49F);
            mesh.bone(0, digitLength * 0.45, 0, 0, digitLength * 0.91, 0.2, 0.58, 0.55, Shape.TAPER, detail);
            skin(color, 0.86F, 0.89F, 0.81F);
            GL11.glPopMatrix();
        }
        if (!hind) {
            double thumb = -side;
            mesh.bone(thumb * 2.7, length * 0.28, 0.1, thumb * 5.0, length * 0.64, 0.9, 1.2, 1.2, Shape.MUSCLE, detail);
            mesh.bone(thumb * 5.0, length * 0.64, 0.9, thumb * 5.8, length * 0.93, 1.8, 0.8, 0.7, Shape.TAPER, detail);
        }
        GL11.glPopMatrix();
    }

    private void feeder(int base, float color) {
        skin(color, 0.77F, 0.7F, 0.65F);
        segment(base, base + 1, 2.5, 2.1, Shape.FLESH);
        segment(base + 1, base + 2, 2.0, 1.7, Shape.TENDON);
        GL11.glPushMatrix();
        GL11.glTranslated(pose.x[base + 2], pose.y[base + 2], pose.z[base + 2]);
        CloverGeometry.orientAlong(pose.x[base + 2] - pose.x[base + 1], pose.y[base + 2] - pose.y[base + 1],
            pose.z[base + 2] - pose.z[base + 1]);
        skin(color, 0.51F, 0.29F, 0.27F);
        mesh.oval(0, 0, 0, 1.5, 1.4, 1.5, Shape.FLESH, detail);
        for (int i = 0; i < 4; i++) {
            GL11.glPushMatrix();
            GL11.glRotated(i * 90, 0, 1, 0);
            skin(color, 0.91F, 0.86F, 0.74F);
            mesh.bone(1.1, 0, 0, 2.0, 2.1, 0, 0.65, 0.62, Shape.TAPER, detail);
            mesh.bone(2.0, 1.7, 0, 0.85, 3.3, 0, 0.48, 0.4, Shape.TAPER, detail);
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
    }

    private void head(float color) {
        GL11.glPushMatrix();
        GL11.glTranslated(pose.x[HEAD], pose.y[HEAD], pose.z[HEAD]);
        CloverGeometry.orientForward(pose.x[MUZZLE] - pose.x[HEAD], pose.y[MUZZLE] - pose.y[HEAD], pose.z[MUZZLE] - pose.z[HEAD]);
        skin(color, 0.97F, 1.0F, 0.94F);
        mesh.oval(0, 1.7, 0, 6.8, 6.1, 7.4, Shape.FLESH, detail);
        mesh.oval(0, -0.2, 5.7, 5.1, 3.3, 5.4, Shape.FLESH, detail);
        skin(color, 0.73F, 0.75F, 0.68F);
        mesh.oval(0, -2.6, 6.1, 4.7, 1.0, 4.7, Shape.FLESH, detail);

        for (int side = -1; side <= 1; side += 2) {
            // Recessed dark narrow eyes beneath a heavier brow.
            skin(color, 0.39F, 0.43F, 0.39F);
            mesh.oval(side * 5.3, 2.4, 3.9, 1.52, 1.34, 1.9, Shape.FLESH, detail);
            flatOval(side * 5.8, 2.5, 4.45, 0.57, 0.60, 1.04, color, 0.07F, 0.12F, 0.10F);
            skin(color, 0.86F, 0.91F, 0.83F);
            mesh.bone(side * 5.1, 4.0, 2.4, side * 4.8, 3.4, 6.1, 1.36, 1.37, Shape.FLESH, detail);

            // Lateral respirators expand independently from the skull and brow.
            double inflation = side > 0 ? pose.sacInflationLeft : pose.sacInflationRight;
            skin(color, 0.73F, 0.46F, 0.44F);
            mesh.oval(side * (5.4 + inflation), 4.0 + inflation, -3.2,
                2.5 * inflation, 3.0 * inflation, 4.0 * inflation, Shape.SAC, detail);
            skin(color, 0.79F, 0.72F, 0.64F);
            mesh.bone(side * 5.2, 1.6, -6.0, side * 6.1, 1.8, -0.5, 1.3, 1.25, Shape.MUSCLE, detail);
        }

        flatOval(0, -3.1, 5.4, 4.75, 1.4, 4.4, color, 0.15F, 0.047F, 0.046F);
        teeth(false, color);
        GL11.glPushMatrix();
        GL11.glTranslated(0, -2.9, -2.6);
        GL11.glRotated(Math.toDegrees(pose.jawOpening), 1, 0, 0);
        skin(color, 0.78F, 0.77F, 0.69F);
        mesh.oval(0, -1.1, 6.3, 4.65, 2.0, 6.7, Shape.FLESH, detail);
        flatOval(0, 0.25, 6.8, 3.9, 0.65, 5.6, color, 0.27F, 0.07F, 0.08F);
        teeth(true, color);
        GL11.glPopMatrix();
        GL11.glPopMatrix();
    }

    private void teeth(boolean lower, float color) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        skin(color, 0.82F, 0.78F, 0.64F);
        int count = detail ? 8 : 5;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < count; i++) {
                double f = (double)i / (count - 1);
                double x = side * (4.1 - 1.7 * f * f);
                double z = 1.8 + f * (lower ? 9.9 : 8.2);
                double y = lower ? 0.36 : -2.55;
                mesh.bone(x, y, z, x - side * 0.18, y + (lower ? 1 : -1) * (1.25 + 0.55 * (1 - f)), z + 0.3,
                    0.34 + 0.09 * (1 - f), 0.42, Shape.TAPER, detail);
            }
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    private void flatOval(double x, double y, double z, double rx, double ry, double rz, float color, float r, float g, float b) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        skin(color, r, g, b);
        mesh.oval(x, y, z, rx, ry, rz, Shape.ELLIPSOID, detail);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    private void segment(int a, int b, double rx, double rz, Shape shape) {
        mesh.bone(pose.x[a], pose.y[a], pose.z[a], pose.x[b], pose.y[b], pose.z[b], rx, rz, shape, detail);
    }

    private void joint(int i, double rx, double ry, double rz) {
        mesh.oval(pose.x[i], pose.y[i], pose.z[i], rx, ry, rz, Shape.FLESH, detail);
    }

    private static void skin(float color, float r, float g, float b) {
        GL11.glColor4f(r * color, g * color, b * color, 1);
    }
}
