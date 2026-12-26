package com.hbm.particle;

import com.hbm.config.ClientConfig;
import com.hbm.config.WoodchipperConfig;
import cpw.mods.fml.common.registry.VillagerRegistry;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import java.lang.reflect.Method;

/** A client-only particle with the villager's sleeve or leg UVs and RTM's giblet texture. */
@SideOnly(Side.CLIENT)
final class WoodchipperLimb extends EntityFX {
    private static final Method ENTITY_TEXTURE = ReflectionHelper.findMethod(Render.class, null,
            new String[] {"getEntityTexture", "func_110775_a"}, Entity.class);
    private static final ResourceLocation VILLAGER = new ResourceLocation("textures/entity/villager/villager.png");
    private static final ResourceLocation[] PROFESSIONS = {
        new ResourceLocation("textures/entity/villager/farmer.png"),
        new ResourceLocation("textures/entity/villager/librarian.png"),
        new ResourceLocation("textures/entity/villager/priest.png"),
        new ResourceLocation("textures/entity/villager/smith.png"),
        new ResourceLocation("textures/entity/villager/butcher.png")
    };
    private static final ResourceLocation MEAT = new ResourceLocation("hbm:textures/particle/meat.png");
    private static final ModelBase MODEL = new ModelBase() { };
    private static final ModelRenderer ARM = new ModelRenderer(MODEL, 44, 22).setTextureSize(64, 64)
            .addBox(-2, -4, -2, 4, 8, 4);
    private static final ModelRenderer LEG = new ModelRenderer(MODEL, 0, 22).setTextureSize(64, 64)
            .addBox(-2, -6, -2, 4, 12, 4);
    private static final ModelRenderer CUT = new ModelRenderer(MODEL, 0, 0).setTextureSize(16, 16)
            .addBox(-2, -1, -2, 4, 1, 4);

    private final boolean arm;
    private final ResourceLocation skin;
    private final float scale;
    private final int sourceX, sourceZ;
    private final float spin, tumble;

    WoodchipperLimb(World world, double x, double y, double z, int forwardX, int forwardZ, int lifetime, int profession, int villagerId) {
        super(world, x, y, z);
        // Snapshot the tracked villager's texture on the client thread while the first grind is still in progress.
        Entity source = villagerId < 0 ? null : world.getEntityByID(villagerId);
        EntityVillager villager = source instanceof EntityVillager ? (EntityVillager) source : null;
        skin = texture(villager, profession);
        scale = villager != null && villager.isChild() ? 0.5F : 1F;
        sourceX = MathHelper.floor_double(x - forwardX * 0.51);
        sourceZ = MathHelper.floor_double(z - forwardZ * 0.51);
        arm = rand.nextBoolean();
        particleMaxAge = Math.min(lifetime, WoodchipperConfig.MAX_FRAGMENT_TICKS);
        particleGravity = 1F;
        double speed = 0.18 + rand.nextDouble() * 0.17;
        double side = (rand.nextDouble() - 0.5) * 0.24;
        motionX = forwardX * speed + forwardZ * side;
        motionY = 0.16 + rand.nextDouble() * 0.16;
        motionZ = forwardZ * speed - forwardX * side;
        rotationYaw = prevRotationYaw = rand.nextFloat() * 360F;
        rotationPitch = prevRotationPitch = rand.nextFloat() * 360F;
        spin = (rand.nextFloat() - 0.5F) * 60F;
        tumble = (rand.nextBoolean() ? 1 : -1) * (24F + rand.nextFloat() * 32F);
    }

    private static ResourceLocation texture(EntityVillager villager, int profession) {
        if(villager != null) {
            Render renderer = RenderManager.instance.getEntityRenderObject(villager);
            if(renderer != null) {
                try {
                    ResourceLocation texture = (ResourceLocation) ENTITY_TEXTURE.invoke(renderer, villager);
                    if(texture != null) return texture;
                } catch(ReflectiveOperationException ignored) {
                    // A modded renderer can reject a texture lookup outside its render pass.
                }
            }
        }
        // The observer may be outside entity tracking range or receive the cue after removal.
        return profession >= 0 && profession < PROFESSIONS.length ? PROFESSIONS[profession]
                : VillagerRegistry.getVillagerSkin(profession, VILLAGER);
    }

    @Override public int getFXLayer() { return 3; }

    @Override public void onUpdate() {
        if(!ClientConfig.EXECUTION_DEVICE_GORE.get() || worldObj.getChunkFromBlockCoords(sourceX, sourceZ).isEmpty()
                || worldObj.getChunkFromBlockCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ)).isEmpty()
                || particleAge >= particleMaxAge - 1) {
            setDead();
            return;
        }
        super.onUpdate();
        prevRotationYaw = rotationYaw;
        prevRotationPitch = rotationPitch;
        if(onGround) {
            // Settle flat at the nearest horizontal orientation.
            rotationPitch = 90F + 180F * Math.round((rotationPitch - 90F) / 180F);
            motionX *= 0.45;
            motionZ *= 0.45;
        } else {
            rotationYaw += spin;
            rotationPitch += tumble;
        }
    }

    @Override public void renderParticle(Tessellator tess, float partial, float rx, float ry, float rz, float ux, float uz) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity camera = mc.renderViewEntity;
        if(camera == null || isDead || !ClientConfig.EXECUTION_DEVICE_GORE.get()) return;
        // Lit particles render before the ordinary particle pass updates EntityFX.interpPos.
        double x = prevPosX + (posX - prevPosX) * partial - camera.lastTickPosX - (camera.posX - camera.lastTickPosX) * partial;
        double y = prevPosY + (posY - prevPosY) * partial - camera.lastTickPosY - (camera.posY - camera.lastTickPosY) * partial;
        double z = prevPosZ + (posZ - prevPosZ) * partial - camera.lastTickPosZ - (camera.posZ - camera.lastTickPosZ) * partial;
        if(x * x + y * y + z * z > 64 * 64) return;
        TextureManager textures = mc.getTextureManager();
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 0.025, z);
        GL11.glRotatef(prevRotationYaw + (rotationYaw - prevRotationYaw) * partial, 0, 1, 0);
        GL11.glRotatef(prevRotationPitch + (rotationPitch - prevRotationPitch) * partial, 1, 0, 0);
        GL11.glScalef(scale, scale, scale);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        textures.bindTexture(skin);
        (arm ? ARM : LEG).render(1F / 16F);
        GL11.glTranslatef(0, (arm ? -4F : -6F) / 16F, 0);
        textures.bindTexture(MEAT);
        CUT.render(1F / 16F);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
