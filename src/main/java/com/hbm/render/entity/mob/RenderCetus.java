package com.hbm.render.entity.mob;

import com.hbm.entity.mob.mythology.CetusPose;
import com.hbm.entity.mob.mythology.EntityCetus;
import com.hbm.lib.RefStrings;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

final class RenderCetus extends Render {
    private static final ResourceLocation TEXTURE = new ResourceLocation(RefStrings.MODID, "textures/entity/mythology/cetus.png");
    private static final int SIDES = 16;
    private static final float[] COS = new float[SIDES + 1], SIN = new float[SIDES + 1];
    private final float[][] skinX = new float[CetusPose.RINGS][SIDES + 1];
    private final float[][] skinY = new float[CetusPose.RINGS][SIDES + 1];
    private final float[][] skinZ = new float[CetusPose.RINGS][SIDES + 1];
    private final CetusPose pose = new CetusPose();
    private final Skull skull = new Skull();

    static {
        for (int side = 0; side <= SIDES; side++) {
            double angle = Math.PI * 2 * side / SIDES;
            COS[side] = (float) Math.cos(angle);
            SIN[side] = (float) Math.sin(angle);
        }
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityCetus creature = (EntityCetus) entity;
        if (creature.isEntityAlive() && x * x + y * y + z * z < 85 * 85) BossStatus.setBossStatus(creature, false);
        creature.hydratePose(pose, partial);
        float bodyYaw = creature.prevRotationYaw + MathHelper.wrapAngleTo180_float(creature.rotationYaw - creature.prevRotationYaw) * partial;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(-bodyYaw, 0, 1, 0);
        GL11.glRotatef(Math.min(20, creature.deathTime) * 2.65F, 0, 0, 1);
        GL11.glDisable(GL11.GL_CULL_FACE);
        bindEntityTexture(creature);
        renderSkin();
        GL11.glTranslatef(pose.x[CetusPose.HEAD], pose.y[CetusPose.HEAD], pose.z[CetusPose.HEAD]);
        GL11.glRotatef((float) Math.toDegrees(pose.headYaw), 0, 1, 0);
        GL11.glRotatef((float) Math.toDegrees(pose.headPitch), 1, 0, 0);
        GL11.glScalef(1, -1, -1);
        GL11.glColor4f(1, 1, 1, 1);
        skull.jaw.rotateAngleX = pose.jaw;
        for (int side = 0; side < 2; side++) skull.gills[side].rotateAngleZ = (side == 0 ? -1 : 1) * (.18F + pose.fins);
        skull.head.render(.25F);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private void renderSkin() {
        // Ring topology and texture coordinates are fixed. Only the skinned vertex positions change with the pose.
        for (int ring = 0; ring < CetusPose.RINGS; ring++) {
            int back = Math.max(0, ring - 1), forward = Math.min(CetusPose.HEAD, ring + 1);
            float dx = pose.x[forward] - pose.x[back], dz = pose.z[forward] - pose.z[back];
            float length = (float) Math.sqrt(dx * dx + dz * dz);
            float sideX = dz / length * CetusPose.halfWidth(ring), sideZ = -dx / length * CetusPose.halfWidth(ring);
            for (int side = 0; side <= SIDES; side++) {
                skinX[ring][side] = pose.x[ring] + COS[side] * sideX;
                skinY[ring][side] = pose.y[ring] + SIN[side] * CetusPose.halfHeight(ring);
                skinZ[ring][side] = pose.z[ring] + COS[side] * sideZ;
            }
        }
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        for (int ring = 0; ring < CetusPose.HEAD; ring++) {
            for (int side = 0; side < SIDES; side++) {
                boolean belly = side >= 9 && side < 15;
                double tile = belly ? .25 : 0;
                double u = tile + .009 + (side % 4) * .043;
                double end = u + .043;
                float light = .60F + .33F * Math.abs(SIN[side]);
                tess.setColorOpaque_F(light, light, light);
                skinVertex(tess, ring, side, u, .014);
                skinVertex(tess, ring + 1, side, u, .153);
                skinVertex(tess, ring + 1, side + 1, end, .153);
                skinVertex(tess, ring, side + 1, end, .014);
            }
        }
        tess.draw();
        tess.startDrawing(GL11.GL_TRIANGLES);
        for (int ring = 2; ring < CetusPose.HEAD; ring++) {
            float height = ring < 5 ? 1.10F + ring * .25F : ring < 7 ? 2.25F : 1.65F;
            blade(tess, ring, 0, CetusPose.halfHeight(ring) - .25F, 1.1F, -.4F, height, -1.6F, .6F);
        }
        for (int side : new int[] { -1, 1 }) {
            blade(tess, 6, side * 3.35F, -1.3F, 2.35F, side * (7.1F + pose.fins), -1.75F + pose.fins * side * 5, -4.3F, 4.1F);
            blade(tess, 3, side * 2.1F, -.55F, 1.65F, side * 3.9F, -1.35F - pose.fins * side * 3, -3.7F, 2.7F);
            blade(tess, 0, side * .3F, 0, 2.55F, side * 6.1F, -.7F + pose.fins * side * 4, -3.95F, 2.4F);
        }
        blade(tess, 0, 0, 0, 2.8F, 0, 4.7F + pose.fins, -1.4F, 1.8F);
        blade(tess, 0, 0, 0, 2.1F, 0, -3.2F, -1.55F, 1.8F);
        tess.draw();
    }

    private void skinVertex(Tessellator tess, int ring, int side, double u, double v) {
        tess.setNormal(COS[side], SIN[side], 0);
        tess.addVertexWithUV(skinX[ring][side], skinY[ring][side], skinZ[ring][side], u, v);
    }

    private void blade(Tessellator tess, int ring, float baseX, float baseY, float leading,
            float tipX, float tipY, float reach, float trailing) {
        float x = pose.x[ring] + baseX, y = pose.y[ring] + baseY, z = pose.z[ring];
        tess.setNormal(.25F, .94F, 0);
        tess.setColorOpaque_F(.69F, .75F, .80F);
        tess.addVertexWithUV(x, y + .19, z + leading, .015, .263);
        tess.addVertexWithUV(x + tipX, y + tipY, z + reach, .174, .318);
        tess.addVertexWithUV(x, y + .19, z - trailing, .024, .385);
        tess.setNormal(.15F, -.98F, 0);
        tess.setColorOpaque_F(.42F, .49F, .56F);
        tess.addVertexWithUV(x, y - .19, z - trailing, .024, .385);
        tess.addVertexWithUV(x + tipX, y + tipY, z + reach, .174, .318);
        tess.addVertexWithUV(x, y - .19, z + leading, .015, .263);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return TEXTURE; }

    /** Static, stepped reptilian skull and short head fins. The lower jaw pivots behind the teeth. */
    private static final class Skull extends ModelBase {
        final ModelRenderer head = new ModelRenderer(this), jaw = new ModelRenderer(this);
        final ModelRenderer[] gills = { new ModelRenderer(this), new ModelRenderer(this) };

        Skull() {
            textureWidth = 512;
            textureHeight = 256;
            head.addChild(jaw);
            jaw.setRotationPoint(0, 2.5F, -4);
            box(head, 2, -11, -8.5F, -16, 22, 15, 20);
            box(head, 0, -9.5F, -7, -31, 19, 10, 18);
            box(head, 0, -8, -4.2F, -44, 16, 8, 15);
            box(head, 3, -6.5F, -3.55F, -48, 13, 7, 7);
            box(head, 7, -8.5F, 2.55F, -44, 17, 2, 20);
            box(head, 7, -9, 3, -26, 18, 2, 18);
            box(jaw, 1, -9.5F, 1.5F, -25, 19, 5, 25);
            box(jaw, 1, -7.5F, .6F, -42, 15, 4, 19);
            box(jaw, 7, -6.75F, -.35F, -40, 14, 1, 22);
            box(jaw, 7, -8.5F, .3F, -20, 17, 1, 18);
            for (int side = 0; side < 2; side++) {
                int sign = side == 0 ? -1 : 1;
                box(head, 3, sign * 9 - (sign < 0 ? 3 : 0), -9, -17.5F, 4, 4, 10);
                box(head, 6, sign * 10.8F - (sign < 0 ? 1 : 0), -5, -16, 1, 3, 4);
                box(head, 7, sign * 11.45F - (sign < 0 ? 1 : 0), -4.7F, -14.2F, 1, 2, 1);
                box(head, 7, sign * 4.4F - 1, -4.7F, -44.5F, 2, 1, 2);
                for (int tooth = 0; tooth < 12; tooth++) {
                    float z = -9 - tooth * 3, edge = 9.4F - tooth * .25F;
                    box(head, 5, sign * edge - .65F, 2.7F, z, 2, 2 + tooth % 4, 2);
                    box(jaw, 5, sign * (edge - 1.4F) - .43F, -.8F - tooth % 3, z + 3.8F, 1, 2 + tooth % 3, 2);
                    if (tooth < 9) box(head, 5, sign * (edge - 2.8F) - .45F, 2.6F, z - 1, 1, 2, 1);
                }
                ModelRenderer gill = gills[side];
                gill.setRotationPoint(sign * 10, -3, -8);
                head.addChild(gill);
                box(gill, 4, sign < 0 ? -9 : 0, -3, -2, 9, 2, 12);
                box(gill, 4, sign < 0 ? -15 : 4, -4, 5, 11, 2, 10);
                box(gill, 3, sign < 0 ? -18 : 10, -5, 9, 8, 2, 9);
            }
        }

        private void box(ModelRenderer parent, int tile, float x, float y, float z, int w, int h, int d) {
            ModelRenderer part = new ModelRenderer(this, tile % 4 * 128, tile / 4 * 64);
            part.addBox(x, y, z, w, h, d);
            parent.addChild(part);
        }
    }
}
