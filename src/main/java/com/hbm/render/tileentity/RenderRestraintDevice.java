package com.hbm.render.tileentity;

import com.hbm.blocks.machine.BlockRestraintDevice;
import com.hbm.blocks.machine.BlockRestraintDevice.Kind;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.render.model.ModelRestraintDevice;
import com.hbm.tileentity.machine.TileEntityRestraintDevice;
import com.hbm.tileentity.machine.TileEntityExecutionDevice;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

public final class RenderRestraintDevice extends TileEntitySpecialRenderer implements IItemRenderer {
    private final ModelRestraintDevice[] models = new ModelRestraintDevice[Kind.values().length];
    private final ResourceLocation[] textures = new ResourceLocation[Kind.values().length];
    public RenderRestraintDevice() {
        for(Kind kind : Kind.values()) {
            if(kind == Kind.WOODCHIPPER) continue;
            models[kind.ordinal()] = new ModelRestraintDevice(kind);
            textures[kind.ordinal()] = kind.isHanging() ? new ResourceLocation("minecraft:textures/blocks/planks_oak.png")
                    : new ResourceLocation("hbm:textures/models/restraint/" + (kind.isExpansion() ? "execution" : kind.name().toLowerCase(java.util.Locale.ROOT)) + ".png");
        }
    }
    @Override public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partial) {
        TileEntityRestraintDevice t = (TileEntityRestraintDevice) tile;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_LINE_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5); GL11.glRotatef(t.yaw(), 0, 1, 0);
        bindTexture(textures[t.kind().ordinal()]); GL11.glColor4f(1, 1, 1, 1);
        TileEntityExecutionDevice extension = t instanceof TileEntityExecutionDevice ? (TileEntityExecutionDevice) t : null;
        models[t.kind().ordinal()].render(t.animationCycle(partial), t.previousHatch + (t.hatch - t.previousHatch) * partial,
                t.previousStraps + (t.straps - t.previousStraps) * partial, t.active,
                t.kind() == Kind.STONE_PRESS ? extension.weights() : 0, extension != null && extension.isWheelHorizontal(), t.captive != null);
        if(t.kind() == Kind.BOILING_CAULDRON && extension.bath().getFill() > 0) fluid(extension);
        if(t.kind() == Kind.CHAIR && t.active) arcs(t.animationCycle(partial));
        if(t.kind().isHanging() && t.hasNoose()) rope(t.animationCycle(partial), t.captiveHeight, t.captive != null, t.kind() == Kind.RIB_HANGING);
        GL11.glPopMatrix(); GL11.glPopAttrib();
    }
    private void arcs(float time) {
        GL11.glDisable(GL11.GL_TEXTURE_2D); GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(0.4F, 0.75F, 1F, 1F); GL11.glLineWidth(2F);
        Tessellator tess = Tessellator.instance; tess.startDrawing(GL11.GL_LINES);
        for(int side = -1; side <= 1; side += 2) for(int segment = 0; segment < 6; ++segment) {
            double y = 1 + segment * 0.17;
            double a = Math.sin(time * 2 + segment * 7) * 0.09;
            double b = Math.sin(time * 2 + (segment + 1) * 7) * 0.09;
            tess.addVertex(side * (0.28 + a), y, 0.05);
            tess.addVertex(side * (0.28 + b), y + 0.17, 0.05);
        }
        tess.draw();
    }
    private void fluid(TileEntityExecutionDevice device) {
        FluidType type = device.bath().getTankType();
        float u0 = 0, u1 = 1, v0 = 0, v1 = 1;
        if(type == Fluids.FRESH_WATER || type == Fluids.SALT_WATER || type == Fluids.LAVA) {
            bindTexture(TextureMap.locationBlocksTexture);
            IIcon icon = (type == Fluids.LAVA ? Blocks.lava : Blocks.water).getIcon(1, 0);
            u0 = icon.getMinU(); u1 = icon.getMaxU(); v0 = icon.getMinV(); v1 = icon.getMaxV();
        } else bindTexture(type.getTexture());
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        int color = type == Fluids.LAVA ? 0xffffff : type.getColor();
        double half = 10.98 / 16, y = device.surfaceHeight();
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.setColorOpaque_I(color);
        tess.addVertexWithUV(-half, y, half, u0, v1);
        tess.addVertexWithUV(half, y, half, u1, v1);
        tess.addVertexWithUV(half, y, -half, u1, v0);
        tess.addVertexWithUV(-half, y, -half, u0, v0);
        tess.draw();
    }

    private void rope(float time, float height, boolean occupied, boolean ribs) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(0.62F, 0.45F, 0.25F, 1F); GL11.glLineWidth(3F);
        Tessellator tess = Tessellator.instance;
        double x = occupied ? TileEntityRestraintDevice.hangingSway(time) : 0;
        double neck = occupied ? 1 - TileEntityRestraintDevice.hangingDrop(time) + height * (ribs ? 0.58 : 0.83) : 2.5;
        tess.startDrawing(GL11.GL_LINE_STRIP);
        tess.addVertex(0, 4.56, 0); tess.addVertex(x, neck + (occupied ? 0 : 0.24), occupied ? 0.18 : 0);
        tess.draw();
        tess.startDrawing(GL11.GL_LINE_STRIP);
        for(int i = 0; i <= 24; ++i) {
            double angle = i * Math.PI / 12;
            tess.addVertex(x + Math.sin(angle) * 0.18, neck + (occupied ? 0 : Math.cos(angle) * 0.24),
                    occupied ? Math.cos(angle) * 0.18 : 0);
        }
        tess.draw(); GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
    @Override public boolean handleRenderType(ItemStack item, ItemRenderType type) { return type != ItemRenderType.FIRST_PERSON_MAP; }
    @Override public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) { return true; }
    @Override public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        if(!(net.minecraft.block.Block.getBlockFromItem(stack.getItem()) instanceof BlockRestraintDevice)) return;
        Kind kind = ((BlockRestraintDevice) net.minecraft.block.Block.getBlockFromItem(stack.getItem())).kind;
        GL11.glPushMatrix();
        float scale = kind == Kind.CHAIR ? 0.48F : 0.27F;
        GL11.glScalef(scale, scale, scale); GL11.glTranslated(0, -0.5, 0);
        bindTexture(textures[kind.ordinal()]); GL11.glColor4f(1, 1, 1, 1);
        models[kind.ordinal()].render(0, 0, 1, false);
        GL11.glPopMatrix();
    }
}
