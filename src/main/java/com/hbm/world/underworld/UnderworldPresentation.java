package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.lib.RefStrings;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Random;

@SideOnly(Side.CLIENT)
public final class UnderworldPresentation {
    private static final String AMBIENCE = RefStrings.MODID + ":underworld.ambience.";
    private static final ResourceLocation SERPENT = texture("infernal_serpent");
    private final Random random = new Random();
    private final UnderworldCreatureModel disguise = new UnderworldCreatureModel(UnderworldCreature.Kind.INFERNAL_SERPENT);
    private World lastWorld;
    private UnderworldRegion lastRegion;
    private long nextAmbient;

    private UnderworldPresentation() { }

    public static void register() {
        RenderingRegistry.registerEntityRenderingHandler(UnderworldCreature.class, new CreatureRenderer());
        UnderworldPresentation presentation = new UnderworldPresentation();
        FMLCommonHandler.instance().bus().register(presentation);
        MinecraftForge.EVENT_BUS.register(presentation);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void fog(EntityViewRenderEvent.FogDensity event) {
        Atmosphere atmosphere = atmosphereFor(event);
        if(atmosphere == null) return;
        event.density = atmosphere.fog;
        GL11.glFogi(GL11.GL_FOG_MODE, GL11.GL_EXP);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void tint(EntityViewRenderEvent.FogColors event) {
        Atmosphere atmosphere = atmosphereFor(event);
        if(atmosphere == null) return;
        event.red = (atmosphere.color >> 16 & 255) / 255F;
        event.green = (atmosphere.color >> 8 & 255) / 255F;
        event.blue = (atmosphere.color & 255) / 255F;
    }

    private static Atmosphere atmosphereFor(EntityViewRenderEvent event) {
        return UnderworldConfig.atmosphere && event.block != null && event.block.getMaterial() == Material.air
                && UnderworldEvents.inside(event.entity.worldObj) ? Atmosphere.BY_REGION.get(region(event.entity)) : null;
    }

    private static UnderworldRegion region(Entity entity) {
        return UnderworldRegion.at(MathHelper.floor_double(entity.posX), MathHelper.floor_double(entity.posZ));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void transformation(RenderPlayerEvent.Pre event) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayer player = event.entityPlayer;
        if(!UnderworldTransformation.isTransformed(player) || player.isInvisible()
                || player == client.thePlayer && client.currentScreen instanceof GuiContainer) return;
        event.setCanceled(true);
        float partial = event.partialRenderTick;
        double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * partial - RenderManager.renderPosX;
        double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * partial - RenderManager.renderPosY - player.yOffset;
        double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partial - RenderManager.renderPosZ;
        float yaw = player.prevRenderYawOffset + MathHelper.wrapAngleTo180_float(player.renderYawOffset - player.prevRenderYawOffset) * partial;
        float look = MathHelper.wrapAngleTo180_float(player.rotationYawHead - yaw);
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partial;
        boolean moving = player.limbSwingAmount > 0.06F;
        client.getTextureManager().bindTexture(SERPENT);
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glRotatef(180F - yaw, 0, 1, 0);
        GL11.glScalef(-0.9F, -0.65F, 0.9F);
        GL11.glTranslatef(0, -1.5F, 0);
        disguise.renderDisguise(player.ticksExisted + partial, look, pitch, moving);
        GL11.glPopMatrix();
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityLivingBase viewer = minecraft.renderViewEntity;
        if(viewer == null || minecraft.isGamePaused() || !UnderworldEvents.inside(viewer.worldObj)) {
            lastWorld = null;
            lastRegion = null;
            return;
        }
        World world = viewer.worldObj;
        UnderworldRegion zone = region(viewer);
        if(zone.isCocytus()) {
            lastWorld = null;
            lastRegion = null;
            return;
        }
        Atmosphere atmosphere = Atmosphere.BY_REGION.get(zone);
        long now = world.getTotalWorldTime();
        if(world != lastWorld || zone != lastRegion) {
            lastWorld = world;
            lastRegion = zone;
            nextAmbient = now + 30;
        }
        if(atmosphere == null) return;
        int interval = UnderworldConfig.ambientInterval;
        if(UnderworldConfig.atmosphere && interval > 0 && now >= nextAmbient) {
            nextAmbient = now + interval + random.nextInt(1 + interval / 3);
            world.playSound(viewer.posX, viewer.posY + 1, viewer.posZ, AMBIENCE + atmosphere.sound,
                    atmosphere.volume, 0.96F + random.nextFloat() * 0.08F, false);
        }
        if(now % 3 == 0 && minecraft.gameSettings.particleSetting < 2)
            particles(world, viewer, zone, atmosphere, now, minecraft.gameSettings.particleSetting == 1 ? 2 : 1);
    }

    private void particles(World world, Entity viewer, UnderworldRegion zone, Atmosphere atmosphere, long now, int divisor) {
        int density = UnderworldConfig.particleDensity;
        int count = atmosphere.particles * density / (100 * divisor);
        if(random.nextInt(100 * divisor) < atmosphere.particles * density % (100 * divisor)) count++;
        if(count == 0) return;
        if(viewer instanceof EntityLivingBase && (zone == UnderworldRegion.GLUTTONY || zone == UnderworldRegion.VIOLENCE_INNER
                || zone == UnderworldRegion.LUST) && UnderworldHazards.sheltered((EntityLivingBase) viewer)) {
            count = (count + 1) / 3;
        }
        double heading = UnderworldHazards.windHeading(now, viewer.posZ);
        double speed = atmosphere.wind * UnderworldConfig.windIntensity * (0.68 + Math.sin(now * 0.0168) * 0.28);
        double windX = Math.cos(heading) * speed, windZ = Math.sin(heading) * speed;
        for(int i = 0; i < count; i++) {
            double x = viewer.posX + random.nextDouble() * 24 - 12;
            double z = viewer.posZ + random.nextDouble() * 24 - 12;
            int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
            int y = MathHelper.floor_double(viewer.posY + random.nextDouble() * 7 - 2);
            if(y < 1 || y > 249 || UnderworldRegion.at(bx, bz) != zone
                    || !world.getChunkProvider().chunkExists(bx >> 4, bz >> 4)) continue;
            String particle = atmosphere.particle;
            if(zone == UnderworldRegion.BOLGIA_9 && !UnderworldConfig.gore) particle = "largesmoke";
            double vertical = atmosphere.lift;
            if(zone == UnderworldRegion.GLUTTONY) {
                particle = i % 3 == 1 ? "snowshovel" : i % 3 == 2 ? "crit" : "dripWater";
                vertical = -0.22;
            }
            if(zone == UnderworldRegion.WRATH) {
                y = findWaterSurface(world, bx, y, bz);
                if(y < 0) continue;
                world.spawnParticle("bubble", x, y - 0.25, z, 0, 0.08, 0);
                world.spawnParticle("splash", x, y + 0.04, z, 0, 0.12, 0);
                continue;
            }
            if(world.getBlock(bx, y, bz).getMaterial().isSolid()) continue;
            world.spawnParticle(particle, x, y + random.nextDouble(), z, windX, vertical, windZ);
        }
    }

    private static int findWaterSurface(World world, int x, int y, int z) {
        for(int dy = 3; dy >= -5; dy--) {
            int height = y + dy;
            if(height > 0 && world.getBlock(x, height - 1, z).getMaterial() == Material.water
                    && !world.getBlock(x, height, z).getMaterial().isLiquid()) return height;
        }
        return -1;
    }

    private static final class Atmosphere {
        static final EnumMap<UnderworldRegion, Atmosphere> BY_REGION = new EnumMap<>(UnderworldRegion.class);
        static {
            add(UnderworldRegion.LIMBO, "limbo", 0x24352E, 0.011F, "townaura", 1, 0, 0.015, 0.37F);
            add(UnderworldRegion.LUST, "lust", 0x293040, 0.027F, "cloud", 14, 0.38, -0.035, 0.61F);
            add(UnderworldRegion.GLUTTONY, "gluttony", 0x36434E, 0.029F, "snowshovel", 14, 0.12, -0.15, 0.54F);
            add(UnderworldRegion.GREED, "greed", 0x504838, 0.015F, "townaura", 4, 0.09, -0.02, 0.55F);
            add(UnderworldRegion.WRATH, "wrath", 0x27283A, 0.035F, "bubble", 8, 0, 0.10, 0.55F);
            add(UnderworldRegion.DIS, "dis", 0x4A241F, 0.022F, "smoke", 4, 0.02, 0.04, 0.60F);
            add(UnderworldRegion.HERESY, "heresy", 0x4F2820, 0.028F, "largesmoke", 7, 0.03, 0.09, 0.50F);
            add(UnderworldRegion.VIOLENCE_OUTER, "violence_outer", 0x532628, 0.021F, "smoke", 4, 0.02, 0.10, 0.53F);
            add(UnderworldRegion.VIOLENCE_MIDDLE, "violence_middle", 0x242E25, 0.033F, "townaura", 5, 0.04, -0.03, 0.45F);
            add(UnderworldRegion.VIOLENCE_INNER, "violence_inner", 0x59351E, 0.024F, "flame", 14, 0.07, -0.25, 0.63F);
            add(UnderworldRegion.BOLGIA_1, "bolgia_1", 0x352D28, 0.024F, "townaura", 4, 0.06, -0.03, 0.47F);
            add(UnderworldRegion.BOLGIA_2, "bolgia_2", 0x43492B, 0.036F, "smoke", 8, 0.02, 0.04, 0.52F);
            add(UnderworldRegion.BOLGIA_3, "bolgia_3", 0x4E2A27, 0.029F, "flame", 6, 0, 0.025, 0.53F);
            add(UnderworldRegion.BOLGIA_4, "bolgia_4", 0x3A2D4C, 0.039F, "portal", 4, 0.02, -0.04, 0.48F);
            add(UnderworldRegion.BOLGIA_5, "bolgia_5", 0x34271F, 0.031F, "largesmoke", 6, 0.03, 0.11, 0.60F);
            add(UnderworldRegion.BOLGIA_6, "bolgia_6", 0x4A4535, 0.026F, "townaura", 3, 0.04, -0.05, 0.44F);
            add(UnderworldRegion.BOLGIA_7, "bolgia_7", 0x342F42, 0.031F, "townaura", 7, 0.06, 0.03, 0.53F);
            add(UnderworldRegion.BOLGIA_8, "bolgia_8", 0x482A29, 0.042F, "flame", 11, 0.03, 0.03, 0.46F);
            add(UnderworldRegion.BOLGIA_9, "bolgia_9", 0x432627, 0.034F, "dripLava", 5, 0.02, -0.02, 0.54F);
            add(UnderworldRegion.BOLGIA_10, "bolgia_10", 0x3D4432, 0.040F, "witchMagic", 6, 0.03, 0.035, 0.52F);
            add(UnderworldRegion.CAINA, "caina", 0x303C4D, 0.026F, "snowshovel", 11, 0.18, -0.05, 0.57F);
            add(UnderworldRegion.ANTENORA, "antenora", 0x29354A, 0.033F, "snowshovel", 12, 0.21, -0.06, 0.62F);
            add(UnderworldRegion.PTOLOMEA, "ptolomea", 0x252C42, 0.043F, "snowshovel", 13, 0.24, -0.07, 0.67F);
            add(UnderworldRegion.JUDECCA, "judecca", 0x161D30, 0.052F, "snowshovel", 14, 0.29, -0.08, 0.70F);
        }

        final String sound, particle;
        final int color, particles;
        final float fog, volume;
        final double wind, lift;

        Atmosphere(String sound, int color, float fog, String particle, int particles, double wind, double lift, float volume) {
            this.sound = sound;
            this.color = color;
            this.fog = fog;
            this.particle = particle;
            this.particles = particles;
            this.wind = wind;
            this.lift = lift;
            this.volume = volume;
        }

        static void add(UnderworldRegion region, String sound, int color, float fog, String particle, int particles, double wind, double lift, float volume) {
            BY_REGION.put(region, new Atmosphere(sound, color, fog, particle, particles, wind, lift, volume));
        }
    }

    private static final class CreatureRenderer extends RenderLiving {
        private final EnumMap<UnderworldCreature.Kind, UnderworldCreatureModel> models = new EnumMap<>(UnderworldCreature.Kind.class);
        private final EnumMap<UnderworldCreature.Kind, ResourceLocation> textures = new EnumMap<>(UnderworldCreature.Kind.class);
        private final EnumMap<UnderworldCreature.SoulStyle, ResourceLocation> souls = new EnumMap<>(UnderworldCreature.SoulStyle.class);

        CreatureRenderer() {
            super(new net.minecraft.client.model.ModelBase() { }, 0.45F);
            for(UnderworldCreature.Kind kind : UnderworldCreature.Kind.values()) {
                models.put(kind, new UnderworldCreatureModel(kind));
                textures.put(kind, texture(kind.id));
            }
            for(UnderworldCreature.SoulStyle style : UnderworldCreature.SoulStyle.values())
                souls.put(style, texture("soul_" + style.name().toLowerCase(Locale.ROOT)));
        }

        @Override
        public void doRender(EntityLiving living, double x, double y, double z, float yaw, float partial) {
            UnderworldCreature creature = (UnderworldCreature) living;
            if(creature.kind() == UnderworldCreature.Kind.LUCIFER) CocytusAtmosphere.rememberLucifer(creature);
            mainModel = models.get(creature.kind());
            shadowSize = creature.kind().model == UnderworldCreature.Shape.SOUL ? 0.12F : Math.min(creature.width * 0.52F, 4F);
            if(creature instanceof IBossDisplayData && creature.isEntityAlive() && x * x + y * y + z * z < 4096)
                BossStatus.setBossStatus((IBossDisplayData) creature, false);
            super.doRender(living, x, y, z, yaw, partial);
        }

        @Override protected void preRenderCallback(EntityLivingBase living, float partial) {
            UnderworldCreature creature = (UnderworldCreature) living;
            UnderworldCreatureModel model = models.get(creature.kind());
            float vertical = creature.height * 16F / model.heightPixels;
            float lateral = creature.kind().model == UnderworldCreature.Shape.GIANT
                    ? vertical : creature.width * 16F / model.widthPixels;
            GL11.glScalef(lateral, vertical, lateral);
        }

        @Override
        protected void renderModel(EntityLivingBase living, float limb, float movement, float age, float yaw, float pitch, float scale) {
            UnderworldCreature creature = (UnderworldCreature) living;
            boolean celestial = creature.kind() == UnderworldCreature.Kind.HEAVENLY_ANGEL;
            boolean lucifer = creature.kind() == UnderworldCreature.Kind.LUCIFER;
            boolean cerberus = creature.kind() == UnderworldCreature.Kind.CERBERUS;
            boolean flame = creature.kind().model == UnderworldCreature.Shape.SOUL && creature.soulStyle() == UnderworldCreature.SoulStyle.FLAME;
            if(!celestial && !lucifer && !cerberus && !flame) {
                super.renderModel(living, limb, movement, age, yaw, pitch, scale);
                return;
            }
            float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
            float blockLight = celestial ? 220F : lucifer ? Math.max(lx, 192F) : cerberus ? Math.max(lx, 176F) : 195F;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, blockLight, lucifer || cerberus ? ly : 208F);
            super.renderModel(living, limb, movement, age, yaw, pitch, scale);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
        }

        @Override protected ResourceLocation getEntityTexture(Entity entity) {
            UnderworldCreature creature = (UnderworldCreature) entity;
            if(creature.kind().id.equals("condemned_soul")) return souls.get(creature.soulStyle());
            return textures.get(creature.kind());
        }

    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(RefStrings.MODID, "textures/entity/underworld/" + name + ".png");
    }
}
