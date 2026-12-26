package com.hbm.particle;

import com.hbm.config.ClientConfig;
import com.hbm.config.WoodchipperConfig;
import com.hbm.handler.restraint.WoodchipperAnimal;
import com.hbm.handler.restraint.WoodchipperStage;
import com.hbm.handler.restraint.ExecutionDeviceEffects.Cue;
import com.hbm.render.entity.WoodchipperModel;
import com.hbm.render.entity.WoodchipperModel.Piece;
import cpw.mods.fml.common.registry.VillagerRegistry;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelVillager;
import net.minecraft.client.model.ModelZombieVillager;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** One independently tumbling part, with its own collision and impact mark. */
@SideOnly(Side.CLIENT)
final class WoodchipperLimb extends EntityFX {
    private static final Method ENTITY_TEXTURE = ReflectionHelper.findMethod(Render.class, null,
            new String[] {"getEntityTexture", "func_110775_a"}, Entity.class);
    private static final Field MAIN_MODEL = ReflectionHelper.findField(RendererLivingEntity.class, "mainModel", "field_77045_g");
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
    private static final Part[] VILLAGER_PARTS = createParts(true, 64, false);
    private static final Part[] BIPED_PARTS = createParts(false, 32, false);
    private static final Part[] TALL_SKIN_PARTS = createParts(false, 64, false);
    private static final Part[] ZOMBIE_VILLAGER_PARTS = createParts(false, 64, true);
    private static final ModelRenderer CUT = new ModelRenderer(MODEL, 0, 0).setTextureSize(16, 16)
            .addBox(-2, -1, -2, 4, 1, 4);

    private final Part part;
    private final Piece animalPart;
    private final ResourceLocation skin;
    private static final float BABY_MODEL_SCALE = WoodchipperStage.VILLAGER_SCALE * WoodchipperStage.BABY_SCALE;
    private final float scale;
    private final int sourceX, sourceZ;
    private final float spin, tumble;
    private ExecutionEffectsClient.Impact impact;

    private static final class Part {
        final ModelRenderer model;
        final int cutY;
        final float halfDepth;

        Part(ModelRenderer model, int cutY) {
            this.model = model;
            this.cutY = cutY;
            ModelBox body = (ModelBox) model.cubeList.get(0);
            halfDepth = (body.posZ2 - body.posZ1) / 2F;
        }
    }

    // Detached, centered geometry keeps the live renderer's pose and visibility flags out of the particles.
    private static Part[] createParts(boolean villager, int textureHeight, boolean zombieVillager) {
        int headHeight = villager || zombieVillager ? 10 : 8;
        int headV = zombieVillager ? 32 : 0;
        ModelRenderer head = box(0, headV, textureHeight, 8, headHeight, 8, false);
        if(villager || zombieVillager) {
            head.setTextureOffset(24, headV).addBox(-1, 2, -6, 2, 4, 2);
        } else {
            head.setTextureOffset(32, 0).addBox(-4, -4, -4, 8, 8, 8, 0.5F);
        }
        ModelRenderer torso = villager ? box(0, 38, 64, 8, 18, 6, false)
                : box(16, 16, textureHeight, 8, 12, 4, false);
        if(villager) {
            // Vanilla's robe has an open collar. Keep the body underneath slightly inset to avoid coplanar faces.
            torso.setTextureOffset(16, 20).addBox(-4, -9, -3, 8, 12, 6, -0.0625F);
            // The hem is transparent on the robe. Close it with the underside of the same body texture.
            torso.setTextureOffset(16, 20).addBox(-4, 8, -3, 8, 1, 6, -0.0625F);
        }
        int limbV = villager ? 22 : 16;
        int armU = villager ? 44 : 40;
        int armHeight = villager ? 8 : 12;
        return new Part[] {
            new Part(head, headHeight / 2),
            new Part(torso, villager ? -9 : -6),
            new Part(box(armU, limbV, textureHeight, 4, armHeight, 4, true), -armHeight / 2),
            new Part(box(armU, limbV, textureHeight, 4, armHeight, 4, false), -armHeight / 2),
            new Part(box(0, limbV, textureHeight, 4, 12, 4, true), -6),
            new Part(box(0, limbV, textureHeight, 4, 12, 4, false), -6)
        };
    }

    private static ModelRenderer box(int u, int v, int textureHeight, int width, int height, int depth, boolean mirror) {
        ModelRenderer model = new ModelRenderer(MODEL, u, v).setTextureSize(64, textureHeight);
        model.mirror = mirror;
        return model.addBox(-width / 2F, -height / 2F, -depth / 2F, width, height, depth);
    }

    static WoodchipperLimb[] create(Cue cue, World world, double x, double y, double z, int forwardX, int forwardZ,
            int lifetime, int profession, int occupantId, int maxParticles, boolean babyVillager,
            ExecutionEffectsClient.Impact impact) {
        Entity source = occupantId < 0 ? null : world.getEntityByID(occupantId);
        Render renderer = source == null ? null : RenderManager.instance.getEntityRenderObject(source);
        Part[] parts = VILLAGER_PARTS;
        ResourceLocation skin = null;
        if(renderer instanceof RendererLivingEntity && source instanceof EntityLivingBase) {
            try {
                ModelBase model = (ModelBase) MAIN_MODEL.get(renderer);
                if(WoodchipperAnimal.of((EntityLivingBase) source) != null) {
                    for(WoodchipperStage stage : WoodchipperStage.values()) {
                        if(stage.cue != cue) continue;
                        List<Piece> pieces = WoodchipperModel.cut((RendererLivingEntity) renderer, model, (EntityLivingBase) source, stage);
                        pieces.removeIf(Piece::empty);
                        if(pieces.size() > maxParticles) return null;
                        WoodchipperLimb[] result = new WoodchipperLimb[pieces.size()];
                        for(int i = 0; i < result.length; i++)
                            result[i] = new WoodchipperLimb(world, x, y, z, forwardX, forwardZ, lifetime,
                                    null, pieces.get(i), null, 1F, impact);
                        return result;
                    }
                    return null;
                }
                if(model instanceof ModelBiped) {
                    // RenderZombie shares its last active model across all zombies.
                    boolean zombieVillager = source instanceof EntityZombie
                            ? ((EntityZombie) source).isVillager() : model instanceof ModelZombieVillager;
                    parts = zombieVillager ? ZOMBIE_VILLAGER_PARTS
                            : model.textureHeight == 64 ? TALL_SKIN_PARTS : BIPED_PARTS;
                } else if(!(model instanceof ModelVillager)) return null;
                skin = (ResourceLocation) ENTITY_TEXTURE.invoke(renderer, source);
            } catch(ReflectiveOperationException ignored) {
                if(WoodchipperAnimal.of((EntityLivingBase) source) != null) return null;
            }
        }
        if(skin == null) {
            // A distant observer may receive the cue without tracking the occupant.
            if(parts != VILLAGER_PARTS || profession < 0) return null;
            skin = profession < PROFESSIONS.length ? PROFESSIONS[profession] : VillagerRegistry.getVillagerSkin(profession, VILLAGER);
        }
        float scale = babyVillager ? BABY_MODEL_SCALE
                : source instanceof EntityLivingBase && ((EntityLivingBase) source).isChild() ? 0.5F : 1F;
        // Part arrays use head, torso, paired arms, paired legs for every supported skin.
        int start, count;
        switch(cue) {
            case CHIPPER_LEGS: start = 4; count = 2; break;
            case CHIPPER_TORSO: start = 1; count = 1; break;
            case CHIPPER_ARMS: start = 2; count = 2; break;
            case CHIPPER_HEAD: start = 0; count = 1; break;
            case CHIPPER_EJECT: start = 0; count = parts.length; break;
            default: return null;
        }
        if(count > maxParticles) return null;
        WoodchipperLimb[] result = new WoodchipperLimb[count];
        for(int i = 0; i < count; i++) {
            result[i] = new WoodchipperLimb(world, x, y, z, forwardX, forwardZ, lifetime, parts[start + i], null, skin, scale, impact);
        }
        return result;
    }

    private WoodchipperLimb(World world, double x, double y, double z, int forwardX, int forwardZ, int lifetime,
            Part part, Piece animalPart, ResourceLocation skin, float scale, ExecutionEffectsClient.Impact impact) {
        super(world, x, y, z);
        this.part = part;
        this.animalPart = animalPart;
        this.skin = skin;
        this.scale = scale;
        this.impact = impact;
        int halfDepth = part == VILLAGER_PARTS[0] ? 4 : part == VILLAGER_PARTS[1] ? 3 : 2;
        float thickness = animalPart == null ? halfDepth * scale / 8F : animalPart.thickness();
        setSize(thickness, thickness);
        yOffset = thickness / 2;
        setPosition(x + forwardX * yOffset, y, z + forwardZ * yOffset);
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        sourceX = MathHelper.floor_double(x - forwardX * 0.51);
        sourceZ = MathHelper.floor_double(z - forwardZ * 0.51);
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

    @Override public int getFXLayer() { return 3; }

    @Override public void onUpdate() {
        if(!ClientConfig.EXECUTION_DEVICE_GORE.get() || worldObj.getChunkFromBlockCoords(sourceX, sourceZ).isEmpty()
                || worldObj.getChunkFromBlockCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ)).isEmpty()
                || particleAge >= particleMaxAge - 1) {
            setDead();
            return;
        }
        double vx = motionX, vz = motionZ;
        super.onUpdate();
        if(impact != null && isCollided) {
            impact.contact(this, vx, vz, true);
            if(onGround) impact = null;
        }
        prevRotationYaw = rotationYaw;
        prevRotationPitch = rotationPitch;
        if(onGround) {
            // Settle flat at the nearest horizontal orientation.
            float flat = animalPart != null && animalPart.halfDepth() > animalPart.halfHeight() ? 0F : 90F;
            rotationPitch = flat + 180F * Math.round((rotationPitch - flat) / 180F);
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
        float pitch = prevRotationPitch + (rotationPitch - prevRotationPitch) * partial;
        if(onGround) {
            // The collision box is sized for a settled limb. Keep the rotating ends above its contact plane.
            double radians = Math.toRadians(pitch);
            double halfHeight = animalPart == null ? Math.abs(part.cutY) * scale / 16F : animalPart.halfHeight();
            double halfDepth = animalPart == null ? part.halfDepth * scale / 16F : animalPart.halfDepth();
            double extent = Math.abs(Math.cos(radians)) * halfHeight + Math.abs(Math.sin(radians)) * halfDepth;
            y += Math.max(0, extent - yOffset);
        }
        // EntityFX removes this particle at maxAge - 1. Fade to zero on that exact boundary.
        float remaining = particleMaxAge - 1 - particleAge - partial;
        float fade = MathHelper.clamp_float(remaining / Math.min(10F, Math.max(1F, particleMaxAge - 1)), 0F, 1F);
        float alpha = fade * fade * (3F - 2F * fade);
        float oldX = OpenGlHelper.lastBrightnessX, oldY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT | GL11.GL_TEXTURE_BIT
                | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_POLYGON_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_CULL_FACE);
            // Model display lists reset Tessellator brightness. Supply the local lightmap explicitly.
            int light = getBrightnessForRender(partial);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 65535, light >>> 16);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_COLOR_MATERIAL);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F * alpha);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(prevRotationYaw + (rotationYaw - prevRotationYaw) * partial, 0, 1, 0);
            GL11.glRotatef(pitch, 1, 0, 0);
            GL11.glScalef(scale, scale, scale);
            GL11.glColor4f(1F, 1F, 1F, alpha);
            if(animalPart != null) {
                animalPart.render(textures, alpha);
                return;
            }
            textures.bindTexture(skin);
            part.model.render(1F / 16F);
            // Put the cut just outside the skin so the two faces never share depth.
            GL11.glTranslatef(0, (part.cutY > 0 ? part.cutY + 1.01F : part.cutY - 0.01F) / 16F, 0);
            textures.bindTexture(MEAT);
            CUT.render(1F / 16F);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, oldX, oldY);
        }
    }
}
