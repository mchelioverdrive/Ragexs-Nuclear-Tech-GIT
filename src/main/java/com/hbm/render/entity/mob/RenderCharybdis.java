package com.hbm.render.entity.mob;

import com.hbm.entity.mob.mythology.EntityCharybdis;
import com.hbm.lib.RefStrings;

import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

final class RenderCharybdis extends Render {
    private static final ResourceLocation TEXTURE = new ResourceLocation(RefStrings.MODID, "textures/entity/mythology/charybdis.png");
    private static final int SEGMENTS = 96;
    private static final double TAU = 2 * Math.PI;
    private static final double[] RADII = { .0, .11, .22, .31, .43, .59, .75, .88, .96, 1 };
    private static final double[] HEIGHTS = { -1.13, -1.07, -.94, -.71, -.49, -.32, -.19, -.095, -.038, .01 };
    private static final double[] WAVE_X = new double[SEGMENTS + 1], WAVE_Z = new double[SEGMENTS + 1];
    private int funnel, teeth;

    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            WAVE_X[i] = Math.cos(i * TAU / SEGMENTS);
            WAVE_Z[i] = Math.sin(i * TAU / SEGMENTS);
        }
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityCharybdis creature = (EntityCharybdis) entity;
        if (!creature.isEntityAlive()) return;
        if (x * x + y * y + z * z < 64 * 64) BossStatus.setBossStatus(creature, false);
        if (funnel == 0) compile();
        if (creature.vortexSurface() <= 0) {
            bindEntityTexture(creature);
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glPushMatrix();
            GL11.glTranslated(x, y + 3.4, z);
            GL11.glScalef(6, 2.5F, 6);
            GL11.glCallList(funnel);
            GL11.glCallList(teeth);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            return;
        }
        int state = creature.getMythicAction().current();
        float actionAge = creature.getMythicAction().age() + partial;
        boolean active = state == EntityCharybdis.ACTIVE || state == EntityCharybdis.FEEDING;
        float feeding = state == EntityCharybdis.FEEDING ? (float) Math.sin(Math.PI * Math.min(1, actionAge / 24)) : 0;
        float rotation = (creature.worldObj.getTotalWorldTime() % 2400 + partial) * .15F;
        y += creature.vortexSurface() - (creature.lastTickPosY + (creature.posY - creature.lastTickPosY) * partial);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glScalef(creature.vortexRadius(), EntityCharybdis.FUNNEL_DEPTH, creature.vortexRadius());
        bindEntityTexture(creature);
        GL11.glPushMatrix();
        GL11.glRotatef(-rotation, 0, 1, 0);
        GL11.glCallList(funnel);
        GL11.glPopMatrix();
        GL11.glPushMatrix();
        GL11.glTranslated(0, feeding * .035, 0);
        GL11.glScalef(1 - feeding * .18F, 1, 1 - feeding * .18F);
        GL11.glCallList(teeth);
        GL11.glPopMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        spray(creature.ticksExisted + partial, active ? 7 : 3, active ? .65F : .24F);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private void compile() {
        funnel = GLAllocation.generateDisplayLists(1);
        GL11.glNewList(funnel, GL11.GL_COMPILE);
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        for (int band = 0; band < RADII.length - 1; band++) {
            for (int i = 0; i < SEGMENTS; i++) {
                surfaceVertex(tess, band, i);
                surfaceVertex(tess, band, i + 1);
                surfaceVertex(tess, band + 1, i + 1);
                surfaceVertex(tess, band + 1, i);
            }
        }
        tess.draw();
        GL11.glEndList();
        teeth = GLAllocation.generateDisplayLists(1);
        GL11.glNewList(teeth, GL11.GL_COMPILE);
        tess.startDrawing(GL11.GL_TRIANGLES);
        for (int i = 0; i < 34; i++) {
            double angle = i * TAU / 34 + .036 * Math.sin(i * 29.9);
            double width = .04 + .035 * noise(i * 3);
            double ridge = i % 3 == 0 ? .36 + noise(i * 7) * .11 : .235 + noise(i * 4) * .045;
            double base = waterHeight(ridge), point = base + .14 + noise(i * 9) * (i % 3 == 0 ? .24 : .16);
            tooth(tess, angle, width, ridge, base, point, i);
        }
        for (int i = 0; i < 16; i++) {
            double angle = i * TAU / 16 + .075 * Math.cos(i * 145);
            tooth(tess, angle, .09, .139, -.98, -.83 + noise(i * 11) * .07, i);
        }
        tess.draw();
        GL11.glEndList();
    }

    private static double noise(int seed) {
        double p = Math.sin(seed * 127.1 + 311.7) * 43758.5453;
        return p - Math.floor(p);
    }

    private static void surfaceVertex(Tessellator tess, int band, int i) {
        double r = RADII[band];
        double angle = i * TAU / SEGMENTS;
        double wobble = 1 + (.015 + .014 * r) * Math.sin(angle * 7 + r * 14) + .012 * Math.cos(angle * 13 - r * 6);
        double y = HEIGHTS[band] + r * r * (.021 * Math.sin(angle * 9 + r * 7) + .012 * Math.cos(angle * 17));
        float reflection = (float) (.84 + .12 * Math.sin(angle * 3 + r * 13));
        if (band < 3) {
            tess.setColorOpaque_F(.43F * reflection, .29F * reflection, .30F * reflection);
            tess.addVertexWithUV(WAVE_X[i] * r * wobble, y, WAVE_Z[i] * r * wobble, .535 + r * .06, .11 + reflection * .09);
        } else {
            float light = (float) (.37 + r * .50) * reflection;
            tess.setColorOpaque_F(light * .74F, light, light);
            tess.addVertexWithUV(WAVE_X[i] * r * wobble, y, WAVE_Z[i] * r * wobble, .245 * i / SEGMENTS, .05 + r * .38);
        }
    }

    private static void tooth(Tessellator tess, double angle, double width, double r, double y, double tipY, int i) {
        double tipAngle = angle + .026 * Math.sin(i * 8);
        double tipRadius = r - .062 - .02 * noise(i * 16);
        tess.setColorOpaque_F(.66F, .61F, .48F);
        toothVertex(tess, angle - width, r, y, .80, .12);
        toothVertex(tess, tipAngle, tipRadius, tipY, .85, .22);
        toothVertex(tess, angle, r + .036, y - .015, .89, .12);
        tess.setColorOpaque_F(.95F, .91F, .79F);
        toothVertex(tess, angle, r + .036, y - .015, .89, .12);
        toothVertex(tess, tipAngle, tipRadius, tipY, .85, .22);
        toothVertex(tess, angle + width, r, y, .81, .12);
        tess.setColorOpaque_F(.81F, .76F, .65F);
        toothVertex(tess, angle + width, r, y, .81, .12);
        toothVertex(tess, tipAngle, tipRadius, tipY, .85, .22);
        toothVertex(tess, angle - width, r, y, .80, .12);
    }

    private static void toothVertex(Tessellator tess, double angle, double r, double y, double u, double v) {
        tess.addVertexWithUV(Math.cos(angle) * r, y, Math.sin(angle) * r, u, v);
    }

    private static double waterHeight(double radius) {
        int i = 1;
        while (i < RADII.length - 1 && radius > RADII[i]) i++;
        double fraction = (radius - RADII[i - 1]) / (RADII[i] - RADII[i - 1]);
        return HEIGHTS[i - 1] + (HEIGHTS[i] - HEIGHTS[i - 1]) * fraction;
    }

    private static void spray(float age, int arms, float alpha) {
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        for (int arm = 0; arm < arms; arm++) {
            for (int i = 0; i < 30; i++) {
                double phase = (age * -.017 + arm * .313 + 100000) % 1;
                double r = .18 + .78 * (i + phase) / 30;
                double r2 = r + .026;
                double angle = age * .065 + arm * TAU / arms - r * 9.1;
                double angle2 = angle - .24;
                float foam = alpha * (float) (.20 + .8 * noise(arm * 37 + i)) * (float) Math.sin(i * Math.PI / 30);
                double width = .012 + noise(arm * 13 + i * 3) * .023;
                tess.setColorRGBA_F(.62F, .87F, .92F, foam);
                rippleVertex(tess, r, angle);
                rippleVertex(tess, r2, angle2);
                tess.setColorRGBA_F(.56F, .82F, .88F, 0);
                rippleVertex(tess, r2 - width, angle2 - .065);
                rippleVertex(tess, r - width, angle - .065);
            }
        }
        tess.draw();
    }

    private static void rippleVertex(Tessellator tess, double r, double angle) {
        tess.addVertex(Math.cos(angle) * r, waterHeight(r) + .053 + .024 * Math.sin(angle * 9), Math.sin(angle) * r);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return TEXTURE; }
}
