package com.hbm.render.entity.mob;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/** Parts route hits to the boss. The shared boss model already draws their geometry. */
@SideOnly(Side.CLIENT)
public final class RenderCloverPart extends Render {
    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return null; }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) { }
}
