package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.lib.RefStrings;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;

import java.util.Random;

@SideOnly(Side.CLIENT)
public final class CocytusAtmosphere {
    static final float LUCIFER_WING_RATE = 0.22F;
    private static final CocytusAtmosphere INSTANCE = new CocytusAtmosphere();
    private static final ChunkCoordinates CENTER = UnderworldRegion.locate("lucifer");
    private static final double CENTER_X = CENTER.posX + 0.5D;
    private static final double CENTER_Z = CENTER.posZ + 0.5D;
    private static final int GUST_LENGTH = 26;
    private static final ResourceLocation WIND = new ResourceLocation(RefStrings.MODID, "underworld.ambience.caina");
    private static final ResourceLocation CHATTER = new ResourceLocation(RefStrings.MODID, "stapler.chatter");
    private static final ResourceLocation WINGS = new ResourceLocation("minecraft", "mob.enderdragon.wings");

    private final Random random = new Random();
    private World world;
    private EntityPlayer listener;
    private UnderworldCreature lucifer;
    private int ticks, nextLookup, nextGust, nextChatter, nextLoop;
    private int gustStart;
    private float previousStrength, strength;
    private WindLoop wind;
    private ISound accent;

    static void register() {
        FMLCommonHandler.instance().bus().register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    static void rememberLucifer(UnderworldCreature creature) {
        if(creature.worldObj == INSTANCE.world && creature.isEntityAlive()) INSTANCE.lucifer = creature;
    }

    private static UnderworldRegion region(EntityPlayer player) {
        return UnderworldRegion.at(MathHelper.floor_double(player.posX), MathHelper.floor_double(player.posZ));
    }

    private boolean active(Minecraft minecraft) {
        return world != null && world == minecraft.theWorld && listener != null && listener == minecraft.thePlayer
                && listener == minecraft.renderViewEntity && listener.isEntityAlive() && region(listener).isCocytus();
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        UnderworldRegion zone = player != null && player.worldObj == minecraft.theWorld
                && player == minecraft.renderViewEntity && player.isEntityAlive()
                && UnderworldEvents.inside(player.worldObj) ? region(player) : null;
        if(zone == null || !zone.isCocytus()) {
            if(world != null) reset(minecraft.getSoundHandler());
            return;
        }
        if(world != minecraft.theWorld || listener != player) {
            reset(minecraft.getSoundHandler());
            world = minecraft.theWorld;
            listener = player;
        }
        if(minecraft.isGamePaused()) return;
        ticks++;

        double dx = player.posX - CENTER_X, dz = player.posZ - CENTER_Z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        float proximity = 1F - (float) Math.min(1D, distance / UnderworldRegion.COCYTUS_RADIUS);
        float target = 0.16F + (zone.ordinal() - UnderworldRegion.CAINA.ordinal()) * 0.17F + proximity * 0.33F;
        previousStrength = strength;
        strength += (target - strength) * 0.12F;

        boolean gustStarted = updateGust(distance);
        float gust = gust(ticks);
        updateSound(minecraft.getSoundHandler(), gust, gustStarted, proximity, dx, dz, distance);
        if(ticks % 3 == 0 && minecraft.gameSettings.particleSetting < 2 && UnderworldConfig.particleDensity > 0)
            snow(minecraft.gameSettings.particleSetting, gust, dx, dz, distance);
    }

    private boolean updateGust(double distance) {
        if(lucifer != null && (lucifer.worldObj != world || !lucifer.isEntityAlive())) lucifer = null;
        if(lucifer == null && distance < 128D && ticks >= nextLookup) {
            nextLookup = ticks + 25;
            AxisAlignedBB landmark = AxisAlignedBB.getBoundingBox(CENTER_X - 8, CENTER.posY - 8, CENTER_Z - 8,
                    CENTER_X + 8, CENTER.posY + 30, CENTER_Z + 8);
            for(Object entry : world.getEntitiesWithinAABB(UnderworldCreature.Lucifer.class, landmark)) {
                UnderworldCreature candidate = (UnderworldCreature) entry;
                if(candidate.isEntityAlive()) {
                    lucifer = candidate;
                    break;
                }
            }
        }
        if(UnderworldConfig.cocytusGustIntensity <= 0F || ticks < nextGust) return false;
        // When the model is available, begin a gust during the main pair's outward stroke.
        if(lucifer != null && distance < 128D
                && MathHelper.cos((lucifer.ticksExisted + 6) * LUCIFER_WING_RATE) < 0.85F) return false;
        gustStart = ticks;
        int interval = Math.max(GUST_LENGTH + 1, UnderworldConfig.cocytusGustInterval);
        nextGust = ticks + interval + random.nextInt(1 + interval / 4);
        return true;
    }

    private float gust(float time) {
        float age = time - gustStart;
        if(age <= 0F || age >= GUST_LENGTH) return 0F;
        return smooth(age / 6F) * smooth((GUST_LENGTH - age) / 20F) * UnderworldConfig.cocytusGustIntensity;
    }

    private static float smooth(float value) {
        float t = MathHelper.clamp_float(value, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    private void updateSound(SoundHandler sounds, float gust, boolean gustStarted, float proximity,
            double dx, double dz, double distance) {
        float volume = UnderworldConfig.atmosphere ? UnderworldConfig.cocytusSoundVolume : 0F;
        if(volume <= 0F) return;
        if(UnderworldConfig.cocytusWindSounds) {
            if(wind != null) wind.setGain(volume * (0.14F + strength * 0.37F + gust * 0.25F));
            if(ticks >= nextLoop && (wind == null || !sounds.isSoundPlaying(wind))) {
                wind = new WindLoop(volume * (0.14F + strength * 0.37F));
                sounds.playSound(wind);
                nextLoop = ticks + 20;
            }
        }
        if(accent != null && sounds.isSoundPlaying(accent)) return;
        if(gustStarted && UnderworldConfig.cocytusWindSounds && proximity > 0.50F) {
            float wingGain = volume * (0.06F + smooth((proximity - 0.5F) * 2F) * 0.35F);
            double sourceOffset = (4D + (1F - proximity) * 10D) / Math.max(1D, distance);
            accent = new PositionedSoundRecord(WINGS, wingGain, 0.61F + proximity * 0.07F,
                    (float) (listener.posX - dx * sourceOffset), (float) (listener.posY + 2),
                    (float) (listener.posZ - dz * sourceOffset));
            sounds.playSound(accent);
        } else if(UnderworldConfig.cocytusChattering && ticks >= nextChatter && gust < 0.1F) {
            accent = new PositionedSoundRecord(CHATTER, volume * (0.09F + strength * 0.13F),
                    1.22F + random.nextFloat() * 0.16F, (float) listener.posX,
                    (float) (listener.posY + 1.4), (float) listener.posZ);
            sounds.playSound(accent);
            nextChatter = ticks + 125 + random.nextInt(145);
        }
    }

    private void snow(int particleSetting, float gust, double dx, double dz, double distance) {
        float density = UnderworldConfig.cocytusParticleDensity / (particleSetting == 1 ? 200F : 100F);
        float target = (2F + strength * 6F + gust * 4F) * density;
        int count = (int) target;
        if(random.nextFloat() < target - count) count++;
        double heading = Math.atan2(dz, dx) + 0.16D * Math.sin(ticks * 0.061D);
        if(distance < 1D) heading = ticks * 0.025D;
        double speed = 0.08D + strength * 0.24D + gust * 0.26D;
        double windX = Math.cos(heading) * speed, windZ = Math.sin(heading) * speed;
        for(int i = 0; i < count; i++) {
            double x = listener.posX + random.nextDouble() * 20D - 10D;
            double z = listener.posZ + random.nextDouble() * 20D - 10D;
            double y = listener.posY + random.nextDouble() * 6D - 1D;
            int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
            if(by < 1 || by > 254 || !world.getChunkProvider().chunkExists(bx >> 4, bz >> 4)
                    || !UnderworldRegion.at(bx, bz).isCocytus() || world.getBlock(bx, by, bz).getMaterial().isSolid()) continue;
            boolean drift = i == 0 && gust > 0.15F;
            world.spawnParticle(drift ? "cloud" : "snowshovel", x, y, z, windX, drift ? -0.015D : -0.07D, windZ);
        }
    }

    private void reset(SoundHandler sounds) {
        if(wind != null) sounds.stopSound(wind);
        if(accent != null) sounds.stopSound(accent);
        wind = null;
        accent = null;
        world = null;
        listener = null;
        lucifer = null;
        ticks = nextLookup = nextLoop = 0;
        gustStart = -GUST_LENGTH;
        nextGust = UnderworldConfig.cocytusGustInterval;
        nextChatter = 125;
        previousStrength = strength = 0F;
    }

    /** Called while setting up the world model-view matrix, independent of mouse picking. */
    public static void applyCamera(float partialTicks) {
        com.hbm.render.entity.mob.CloverImpactClient.applyCamera(partialTicks);
        if(!UnderworldConfig.cocytusShivering || UnderworldConfig.cocytusMaxShake <= 0F
                || !INSTANCE.active(Minecraft.getMinecraft())) return;
        float regionStrength = INSTANCE.interpolatedStrength(partialTicks);
        float max = UnderworldConfig.cocytusMaxShake;
        float base = Math.min(max, UnderworldConfig.cocytusBaseShake);
        double time = INSTANCE.ticks + partialTicks;
        float gust = INSTANCE.gust((float) time);
        float amplitude = Math.min(max, base + (max - base) * regionStrength * 0.55F
                + max * gust * (0.25F + regionStrength * 0.55F)) * smooth((float) time / 12F);
        float pitch = (float) (Math.sin(time * 1.63D) * 0.67D + Math.sin(time * 0.97D + 1.2D) * 0.33D);
        float yaw = (float) (Math.sin(time * 1.21D + 0.6D) * 0.62D + Math.sin(time * 1.87D) * 0.38D);
        float roll = (float) (Math.sin(time * 1.42D + 2.1D) * 0.66D + Math.sin(time * 0.76D) * 0.34D);
        GL11.glRotatef(amplitude * pitch * 0.7F, 1F, 0F, 0F);
        GL11.glRotatef(amplitude * yaw * 0.45F, 0F, 1F, 0F);
        GL11.glRotatef(amplitude * roll, 0F, 0F, 1F);
    }

    private float interpolatedStrength(float partialTicks) {
        return previousStrength + (strength - previousStrength) * partialTicks;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void frost(RenderGameOverlayEvent.Pre event) {
        if(event.type != RenderGameOverlayEvent.ElementType.ALL || !UnderworldConfig.cocytusFrost
                || !active(Minecraft.getMinecraft())) return;
        float opacity = UnderworldConfig.cocytusFrostOpacity * interpolatedStrength(event.partialTicks);
        if(opacity < 0.005F) return;
        double width = event.resolution.getScaledWidth_double(), height = event.resolution.getScaledHeight_double();
        double inset = Math.min(width, height) * 0.16D;
        // Forge posts Pre ALL before installing the HUD projection. Draw just the edge mesh with its own matrices.
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_TRANSFORM_BIT);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0D, width, height, 0D, -1D, 1D);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            Tessellator tess = Tessellator.instance;
            tess.startDrawing(GL11.GL_TRIANGLES);
            for(int side = 0; side < 4; side++) {
                double length = side % 2 == 0 ? width : height;
                float mist = opacity * 0.68F;
                frostVertex(tess, side, width, height, 0D, 0D, mist);
                frostVertex(tess, side, width, height, 1D, 0D, mist);
                frostVertex(tess, side, width, height, 1D, inset, 0F);
                frostVertex(tess, side, width, height, 0D, 0D, mist);
                frostVertex(tess, side, width, height, 1D, inset, 0F);
                frostVertex(tess, side, width, height, 0D, inset, 0F);
                int crystals = Math.min(20, 5 + (int) length / 35);
                for(int i = 0; i < crystals; i++) {
                    double along = (i + 0.15D + 0.12D * ((i * 7 + side) % 5)) / crystals;
                    double tip = inset * (0.24D + 0.095D * ((i * 7 + side * 3) % 6));
                    frostVertex(tess, side, width, height, along, 0D, opacity * 0.25F);
                    frostVertex(tess, side, width, height, along + 0.36D / crystals, 0D, opacity * 0.31F);
                    frostVertex(tess, side, width, height, along + 0.12D / crystals, tip, 0F);
                }
            }
            tess.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    /** Interpolates between the corners of each inset screen edge without overlapping at corners. */
    private static void frostVertex(Tessellator tess, int side, double width, double height, double at, double inset, float opacity) {
        boolean horizontal = side % 2 == 0;
        double length = horizontal ? width : height;
        double along = inset + (length - inset * 2D) * at;
        double across = side < 2 ? inset : (horizontal ? height : width) - inset;
        tess.setColorRGBA_F(0.74F, 0.88F, 1F, opacity);
        tess.addVertex(horizontal ? along : across, horizontal ? across : along, 0D);
    }

    private static final class WindLoop extends MovingSound {
        WindLoop(float gain) {
            super(WIND);
            volume = gain;
            repeat = true;
            field_147666_i = AttenuationType.NONE;
        }

        void setGain(float gain) { volume = gain; }

        @Override public void update() {
            if(!INSTANCE.active(Minecraft.getMinecraft())) donePlaying = true;
        }
    }
}
