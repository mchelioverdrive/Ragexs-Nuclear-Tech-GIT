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
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.IBossDisplayData;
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
        RenderingRegistry.registerEntityRenderingHandler(EntityCetus.class, new RenderCetus());
        RenderingRegistry.registerEntityRenderingHandler(EntityCharybdis.class, new RenderCharybdis());
        RenderingRegistry.registerEntityRenderingHandler(com.hbm.entity.mob.mythology.EntityCetusPart.class,
            new com.hbm.render.entity.RenderEmpty());
        RenderingRegistry.registerEntityRenderingHandler(EntityChimera.class,
            new RenderMythology(new MythologyModels.Chimera(), "chimera", 0.92F, 1F));
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof IBossDisplayData && entity.isEntityAlive() && x * x + y * y + z * z < 64 * 64) {
            BossStatus.setBossStatus((IBossDisplayData) entity, false);
        }
        super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) {
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }
}
