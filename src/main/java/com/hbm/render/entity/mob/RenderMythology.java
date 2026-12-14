package com.hbm.render.entity.mob;

import com.hbm.entity.mob.mythology.EntityCetus;
import com.hbm.entity.mob.mythology.EntityCharybdis;
import com.hbm.entity.mob.mythology.EntityChimera;
import com.hbm.entity.mob.mythology.EntityGoldenRam;
import com.hbm.entity.mob.mythology.EntityMinotaur;
import com.hbm.lib.RefStrings;
import com.hbm.render.model.MythologyModels;

import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class RenderMythology extends RenderLiving {
    private final ResourceLocation texture;
    private final float scale;

    private RenderMythology(ModelBase model, String name, float shadow, float scale) {
        super(model, shadow);
        texture = new ResourceLocation(RefStrings.MODID, "textures/entity/mythology/" + name + ".png");
        this.scale = scale;
    }

    public static void register() {
        RenderingRegistry.registerEntityRenderingHandler(EntityMinotaur.class,
            new RenderMythology(new MythologyModels.Minotaur(), "minotaur", 0.8F, 1F));
        RenderingRegistry.registerEntityRenderingHandler(EntityGoldenRam.class,
            new RenderMythology(new MythologyModels.GoldenRam(), "golden_ram", 0.58F, 1F));
        RenderingRegistry.registerEntityRenderingHandler(EntityCetus.class,
            new RenderMythology(new MythologyModels.Cetus(), "cetus", 2.25F, 2.45F));
        RenderingRegistry.registerEntityRenderingHandler(EntityCharybdis.class,
            new RenderMythology(new MythologyModels.Charybdis(), "charybdis", 3.15F, 3.4F));
        RenderingRegistry.registerEntityRenderingHandler(EntityChimera.class,
            new RenderMythology(new MythologyModels.Chimera(), "chimera", 0.92F, 1F));
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof IBossDisplayData && entity.isEntityAlive() && x * x + y * y + z * z < 64 * 64) {
            BossStatus.setBossStatus((IBossDisplayData) entity, false);
        }
        super.doRender(entity, x, y, z, yaw, partialTicks);
        if (entity instanceof EntityCharybdis && entity.isEntityAlive()) {
            renderWhirlpool((EntityCharybdis) entity, x, y, z, partialTicks);
        }
    }

    private void renderWhirlpool(EntityCharybdis entity, double x, double y, double z, float partial) {
        int state = entity.getMythicAction().current();
        if (state != EntityCharybdis.ACTIVE && state != EntityCharybdis.FEEDING) return;
        double height = entity.vortexSurface() - entity.mouthY();
        double radius = Math.sqrt(Math.max(0, entity.vortexRadius() * entity.vortexRadius() - height * height));
        if (height < 0 || radius < 1.2) return;
        double surface = y + entity.vortexSurface() - entity.posY + 0.20;
        double rotation = (entity.ticksExisted + partial) * 0.105;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        int blockY = MathHelper.floor_double(entity.vortexSurface());
        for (int arm = 0; arm < 3; arm++) {
            for (int segment = 0; segment < 28; segment++) {
                double f = segment / 28D;
                double r = radius * (0.12 + f * 0.78);
                double angle = rotation + arm * Math.PI * 2 / 3 + f * 8.5;
                double a = Math.cos(angle), b = Math.sin(angle);
                double nextR = r + radius * 0.78 / 28;
                double nextA = Math.cos(angle + 8.5 / 28), nextB = Math.sin(angle + 8.5 / 28);
                int bx = MathHelper.floor_double(entity.posX + a * r);
                int bz = MathHelper.floor_double(entity.posZ + b * r);
                if (!entity.worldObj.getChunkProvider().chunkExists(bx >> 4, bz >> 4)
                        || entity.worldObj.getBlock(bx, blockY, bz).getMaterial() != Material.water) continue;
                double width = 0.22 + 0.65 * (1 - f);
                float alpha = (float) (Math.sin(Math.PI * f) * 0.68);
                tess.setColorRGBA_F(0.50F, 0.86F, 0.90F, alpha);
                tess.addVertex(x + a * r, surface, z + b * r);
                tess.addVertex(x + nextA * nextR, surface, z + nextB * nextR);
                tess.setColorRGBA_F(0.34F, 0.72F, 0.83F, 0.06F);
                tess.addVertex(x + nextA * (nextR - width), surface, z + nextB * (nextR - width));
                tess.addVertex(x + a * (r - width), surface, z + b * (r - width));
            }
        }
        tess.draw();
        GL11.glPopAttrib();
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) {
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase entity) {
        return entity instanceof EntityCharybdis ? 31 : super.getDeathMaxRotation(entity);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }
}
