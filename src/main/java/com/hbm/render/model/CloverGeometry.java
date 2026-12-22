package com.hbm.render.model;

import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

/** Retained, textured organic surfaces, shared by the two Cloverfield creatures. */
final class CloverGeometry {
    enum Shape {
        FLESH, MUSCLE, TENDON, TAPER, ELLIPSOID, SAC, SHELL
    }

    private final int[][] lists = new int[Shape.values().length][2];

    void bone(double ax, double ay, double az, double bx, double by, double bz,
              double rx, double rz, Shape shape, boolean detail) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 0.0001) return;
        GL11.glPushMatrix();
        GL11.glTranslated(ax, ay, az);
        orientAlong(dx, dy, dz);
        GL11.glScaled(rx, length, rz);
        draw(shape, detail);
        GL11.glPopMatrix();
    }

    void oval(double x, double y, double z, double rx, double ry, double rz, Shape shape, boolean detail) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y - ry, z);
        GL11.glScaled(rx, ry * 2, rz);
        draw(shape, detail);
        GL11.glPopMatrix();
    }

    static void orientAlong(double x, double y, double z) {
        GL11.glRotated(Math.toDegrees(Math.atan2(x, z)), 0, 1, 0);
        GL11.glRotated(Math.toDegrees(Math.atan2(Math.sqrt(x * x + z * z), y)), 1, 0, 0);
    }

    static void orientForward(double x, double y, double z) {
        GL11.glRotated(Math.toDegrees(Math.atan2(x, z)), 0, 1, 0);
        GL11.glRotated(-Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z))), 1, 0, 0);
    }

    private void draw(Shape shape, boolean detail) {
        int lod = detail ? 0 : 1;
        int list = lists[shape.ordinal()][lod];
        if (list == 0) lists[shape.ordinal()][lod] = list = compile(shape, detail);
        GL11.glCallList(list);
    }

    private int compile(Shape shape, boolean detail) {
        int list = GLAllocation.generateDisplayLists(1);
        GL11.glNewList(list, GL11.GL_COMPILE);
        int rings = detail ? 14 : 7, sides = detail ? 24 : 12;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double min = shape == Shape.FLESH || shape == Shape.MUSCLE || shape == Shape.TENDON ? -0.14 : 0;
        double max = min == 0 ? 1 : 1.14;
        for (int ring = 0; ring < rings; ring++) {
            double v0 = min + (max - min) * ring / rings, v1 = min + (max - min) * (ring + 1) / rings;
            for (int side = 0; side < sides; side++) {
                double u0 = (double)side / sides, u1 = (double)(side + 1) / sides;
                vertex(t, shape, u0, v0, min, max);
                vertex(t, shape, u0, v1, min, max);
                vertex(t, shape, u1, v1, min, max);
                vertex(t, shape, u1, v0, min, max);
            }
        }
        t.draw();
        GL11.glEndList();
        return list;
    }

    private void vertex(Tessellator t, Shape shape, double u, double v, double min, double max) {
        double angle = u * Math.PI * 2;
        double r = radius(shape, angle, v, min, max);
        double dr = (radius(shape, angle, Math.min(max, v + 0.001), min, max)
            - radius(shape, angle, Math.max(min, v - 0.001), min, max)) / 0.002;
        double nx = Math.cos(angle), ny = -dr, nz = Math.sin(angle);
        double n = Math.sqrt(nx * nx + ny * ny + nz * nz);
        t.setNormal((float)(nx / n), (float)(ny / n), (float)(nz / n));
        t.addVertexWithUV(nx * r, v, nz * r, u, (v - min) / (max - min));
    }

    private double radius(Shape shape, double angle, double v, double min, double max) {
        double t = Math.max(0, Math.min(1, (v - min) / (max - min)));
        double round = Math.sin(Math.PI * t);
        double fold = 1 + 0.055 * Math.sin(angle * 5 + t * 11) + 0.03 * Math.cos(angle * 3 - t * 15);
        switch (shape) {
            case FLESH:
                return Math.pow(round, 0.48) * fold * (0.85 + 0.15 * Math.sin(t * 7));
            case MUSCLE:
                return Math.pow(round, 0.43) * fold * (1.14 - t * 0.48);
            case TENDON:
                return Math.pow(round, 0.46) * (1 + 0.08 * Math.sin(angle * 5)) * (0.84 - t * 0.28);
            case TAPER:
                return Math.pow(round, 0.39) * (1.32 - t * 1.25);
            case SAC:
                return Math.pow(round, 0.66) * (1 + 0.028 * Math.sin(angle * 7 - t * 12));
            case SHELL:
                return Math.pow(round, 0.57) * (1 + 0.085 * Math.cos(angle * 4) + 0.035 * Math.cos(t * 32));
            default:
                return round;
        }
    }
}
