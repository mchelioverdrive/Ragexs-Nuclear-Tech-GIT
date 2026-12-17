package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.sound.PositionedAudio;
import com.hbm.world.underworld.UnderworldTitles.Title;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public final class UnderworldTitleClient {
    private static final UnderworldTitleClient INSTANCE = new UnderworldTitleClient();
    private static final double NANOS_PER_TICK = 50_000_000.0;

    private World world;
    private long pending;
    private Title active;
    private long start;
    private String main, subtitle;
    private int mainWidth, subtitleWidth;
    private PositionedAudio sound;

    private UnderworldTitleClient() { }

    public static void register() {
        FMLCommonHandler.instance().bus().register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    public static void accept(World world, int dimension, long entered) {
        if(world == null || world.provider.dimensionId != dimension || !UnderworldEvents.inside(world)) return;
        if(INSTANCE.world != world) {
            INSTANCE.clear();
            INSTANCE.world = world;
        }
        INSTANCE.pending |= entered;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if(event.phase != TickEvent.Phase.END || world == null) return;
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayer player = client.thePlayer;
        if(client.theWorld != world || player == null || !player.isEntityAlive()) {
            clear();
            return;
        }
        if(active != null && elapsed() >= totalTicks()) active = null;
        if(pending == 0) return;
        pending &= UnderworldTitles.at(player);
        for(Title title : UnderworldTitles.ORDER) {
            if((pending & title.bit()) == 0) continue;
            if(!enabled(title)) {
                pending &= ~title.bit();
                continue;
            }
            if(active != null && !title.circle()) break;
            pending &= ~title.bit();
            begin(title, player);
            break;
        }
    }

    private void begin(Title title, EntityPlayer player) {
        stopSound();
        active = title;
        start = System.nanoTime();
        main = I18n.format(title.key);
        subtitle = I18n.format(title.key + ".subtitle");
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        mainWidth = font.getStringWidth(main);
        subtitleWidth = font.getStringWidth(subtitle);
        if(title.sound != null && UnderworldConfig.titleSounds && UnderworldConfig.titleSoundVolume > 0) {
            sound = new PositionedAudio(title.sound, (float) player.posX, (float) player.posY, (float) player.posZ,
                    UnderworldConfig.titleSoundVolume, 1, false);
            sound.startSound();
        }
    }

    private static boolean enabled(Title title) {
        if(title.circle()) return UnderworldConfig.circleTitles;
        if(title.trench()) return UnderworldConfig.trenchTitles;
        return UnderworldConfig.locationTitles;
    }

    private void stopSound() {
        if(sound == null) return;
        sound.stopSound();
        sound = null;
    }

    private void clear() {
        stopSound();
        world = null;
        active = null;
        pending = 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void render(RenderGameOverlayEvent.Post event) {
        Minecraft client = Minecraft.getMinecraft();
        if(event.type != RenderGameOverlayEvent.ElementType.ALL || active == null || world != client.theWorld) return;
        int alpha = alpha(elapsed());
        if(alpha < 4) return; // FontRenderer treats all-zero top six alpha bits as opaque.

        int width = event.resolution.getScaledWidth(), height = event.resolution.getScaledHeight();
        FontRenderer font = client.fontRenderer;
        float maxWidth = Math.max(1, width - 16);
        float mainScale = Math.min(UnderworldConfig.mainTitleScale, maxWidth / Math.max(1, mainWidth));
        float subScale = Math.min(UnderworldConfig.subtitleScale, maxWidth / Math.max(1, subtitleWidth));
        float textHeight = font.FONT_HEIGHT * (mainScale + subScale);
        float gap = Math.min(6, height / 12F);
        float fit = Math.min(1, Math.max(1F, height - 8F - gap) / Math.max(1F, textHeight));
        mainScale *= fit;
        subScale *= fit;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.005F);
        float titleY = (height - gap - textHeight * fit) / 2;
        draw(font, main, mainWidth, width, titleY, mainScale, (alpha << 24) | active.color);
        draw(font, subtitle, subtitleWidth, width, titleY + font.FONT_HEIGHT * mainScale + gap,
                subScale, (alpha << 24) | active.subtitleColor);
        GL11.glPopAttrib();
    }

    private static void draw(FontRenderer font, String text, int textWidth, int width, float y, float scale, int color) {
        GL11.glPushMatrix();
        GL11.glTranslatef((width - textWidth * scale) / 2, y, 0);
        GL11.glScalef(scale, scale, 1);
        font.drawStringWithShadow(text, 0, 0, color);
        GL11.glPopMatrix();
    }

    private double elapsed() {
        return (System.nanoTime() - start) / NANOS_PER_TICK;
    }

    private static int totalTicks() {
        return UnderworldConfig.titleFadeInTicks + UnderworldConfig.titleDisplayTicks + UnderworldConfig.titleFadeOutTicks;
    }

    private static int alpha(double elapsed) {
        int fadeIn = UnderworldConfig.titleFadeInTicks;
        int fadeOut = UnderworldConfig.titleFadeOutTicks;
        int displayEnd = fadeIn + UnderworldConfig.titleDisplayTicks;
        double opacity;
        if(elapsed < fadeIn) opacity = elapsed / fadeIn;
        else if(elapsed < displayEnd) opacity = 1;
        else if(elapsed < displayEnd + fadeOut) opacity = 1 - (elapsed - displayEnd) / fadeOut;
        else opacity = 0;
        return (int) (255 * opacity * opacity * (3 - 2 * opacity));
    }
}
