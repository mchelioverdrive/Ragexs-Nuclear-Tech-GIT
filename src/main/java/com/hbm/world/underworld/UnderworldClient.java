package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.lib.RefStrings;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public final class UnderworldClient {
    private static final float PIXEL = 1F / 16F;
    private static final ResourceLocation CHARON = texture("charon");
    private static final ResourceLocation PHLEGYAS = texture("phlegyas");
    private static final ResourceLocation SOUL = texture("wandering_soul");
    private static final ResourceLocation FERRY = texture("acheron_ferry");

    public static void register() {
        RenderingRegistry.registerEntityRenderingHandler(UnderworldFerry.class, new FerryRenderer());
        RenderingRegistry.registerEntityRenderingHandler(EntityCharon.class, new CharonRenderer(CHARON));
        RenderingRegistry.registerEntityRenderingHandler(EntityPhlegyas.class, new CharonRenderer(PHLEGYAS));
        RenderingRegistry.registerEntityRenderingHandler(EntityWanderingSoul.class, new SoulRenderer());
        MinecraftForge.EVENT_BUS.register(new UnderworldClient());
        UnderworldPresentation.register();
        CocytusAtmosphere.register();
        UnderworldTitleClient.register();
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(RefStrings.MODID, "textures/entity/mythology/" + name + ".png");
    }

    private static boolean showFog(EntityViewRenderEvent event) {
        return UnderworldConfig.atmosphere && UnderworldEvents.inside(event.entity.worldObj)
                && UnderworldRegion.isLegacyTerritory(MathHelper.floor_double(event.entity.posX))
                && event.block.getMaterial() == Material.air;
    }

    private static UnderworldTerrain.Region region(Entity entity) {
        return UnderworldTerrain.Region.at(MathHelper.floor_double(entity.posX), MathHelper.floor_double(entity.posZ));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void fog(EntityViewRenderEvent.FogDensity event) {
        if(!showFog(event)) return;
        switch(region(event.entity)) {
            case SHORE: case ACHERON: case STYX: event.density = 0.034F; break;
            case PUNISHMENT: case TARTARUS: event.density = 0.027F; break;
            case FOREST: event.density = 0.022F; break;
            default: event.density = 0.016F;
        }
        GL11.glFogi(GL11.GL_FOG_MODE, GL11.GL_EXP);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void tint(EntityViewRenderEvent.FogColors event) {
        if(!showFog(event)) return;
        switch(region(event.entity)) {
            case STYX: event.red = 0.13F; event.green = 0.11F; event.blue = 0.17F; break;
            case ASPHODEL: event.red = 0.12F; event.green = 0.16F; event.blue = 0.16F; break;
            case FOREST: event.red = 0.07F; event.green = 0.12F; event.blue = 0.105F; break;
            case PUNISHMENT: event.red = 0.15F; event.green = 0.11F; event.blue = 0.095F; break;
            case TARTARUS: event.red = 0.18F; event.green = 0.09F; event.blue = 0.08F; break;
            default: event.red = 0.08F; event.green = 0.105F; event.blue = 0.13F;
        }
    }

    private static final class CharonRenderer extends RenderLiving {
        private final CharonModel model;
        private final ResourceLocation skin;

        CharonRenderer(ResourceLocation skin) {
            super(new CharonModel(), 0.25F);
            model = (CharonModel) mainModel;
            this.skin = skin;
        }

        @Override protected ResourceLocation getEntityTexture(Entity entity) { return skin; }

        @Override
        protected void renderEquippedItems(EntityLivingBase entity, float partial) {
            GL11.glPushMatrix();
            model.bipedRightArm.postRender(PIXEL);
            GL11.glTranslatef(0, 0.46F, 0);
            GL11.glRotatef(-48, 0, 0, 1);
            GL11.glRotatef(26, 1, 0, 0);
            model.oar.render(PIXEL);
            GL11.glPopMatrix();
        }
    }

    private static final class CharonModel extends ModelBiped {
        private final ModelRenderer hem = new ModelRenderer(this, 0, 34);
        private final ModelRenderer oar = new ModelRenderer(this, 32, 34);
        private final ModelRenderer blade = new ModelRenderer(this, 42, 34);

        CharonModel() {
            super(0, 0, 64, 64);
            hem.setRotationPoint(0, 10, 0);
            hem.addBox(-4.5F, 0, -2.5F, 9, 12, 5);
            oar.addBox(-0.6F, -17, -0.6F, 1, 29, 1);
            blade.addBox(-2.25F, 11, -0.5F, 4, 8, 1);
            oar.addChild(blade);
        }

        @Override
        public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) {
            super.render(entity, limbSwing, limbAmount, age, yaw, pitch, scale);
            hem.render(scale);
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity entity) {
            super.setRotationAngles(0, 0, age, yaw, pitch, scale, entity);
            float stroke = ((EntityCharon) entity).isRowing() ? MathHelper.sin(age * 0.23F) : 0;
            bipedRightArm.rotateAngleX = -0.82F + stroke * 0.65F;
            bipedRightArm.rotateAngleZ = 0.30F + stroke * 0.15F;
            bipedLeftArm.rotateAngleX = -0.57F + stroke * 0.38F;
            bipedLeftArm.rotateAngleZ = -0.20F;
            bipedBody.rotateAngleY = stroke * 0.18F;
            oar.rotateAngleY = stroke * 0.7F;
        }
    }

    private static final class SoulRenderer extends RenderLiving {
        SoulRenderer() { super(new ModelBiped(), 0); }
        @Override protected ResourceLocation getEntityTexture(Entity entity) { return SOUL; }

        @Override
        protected void renderModel(EntityLivingBase entity, float swing, float speed, float age, float yaw, float pitch, float scale) {
            bindEntityTexture(entity);
            GL11.glPushMatrix();
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
            GL11.glTranslatef(0, -0.12F + MathHelper.sin(age * 0.11F) * 0.06F, 0);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            GL11.glColor4f(0.78F, 0.92F, 1F, 0.55F + MathHelper.sin(age * 0.09F) * 0.11F);
            mainModel.render(entity, swing, speed * 0.55F, age, yaw, pitch, scale);
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static final class FerryRenderer extends Render {
        private final ModelBase mesh = new ModelBase() { };
        private final ModelRenderer floor, port, starboard, bow, stern, benches, keel;

        FerryRenderer() {
            mesh.textureWidth = 128;
            mesh.textureHeight = 128;
            floor = part(0, 0, -9, 1, -19, 18, 3, 38);
            port = part(0, 42, -11, -4, -17, 3, 6, 34);
            starboard = part(0, 42, 8, -4, -17, 3, 6, 34);
            bow = part(0, 83, -7, -5, 17, 14, 7, 5);
            stern = part(0, 83, -7, -4, -22, 14, 6, 5);
            benches = part(48, 83, -9, -3, -11, 18, 3, 6);
            benches.addBox(-9, -2, 7, 18, 3, 4);
            keel = part(0, 0, -5, 4, -16, 10, 2, 32);
        }

        private ModelRenderer part(int u, int v, float x, float y, float z, int w, int h, int d) {
            return new ModelRenderer(mesh, u, v).addBox(x, y, z, w, h, d);
        }

        @Override
        public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
            bindEntityTexture(entity);
            GL11.glPushMatrix();
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(-yaw, 0, 1, 0);
            GL11.glScalef(-1, -1, 1);
            floor.render(PIXEL);
            port.render(PIXEL);
            starboard.render(PIXEL);
            bow.render(PIXEL);
            stern.render(PIXEL);
            benches.render(PIXEL);
            keel.render(PIXEL);
            GL11.glPopMatrix();
        }

        @Override protected ResourceLocation getEntityTexture(Entity entity) { return FERRY; }
    }
}
