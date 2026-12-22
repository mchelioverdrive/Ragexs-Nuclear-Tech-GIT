package com.hbm.render.entity.mob;

import com.hbm.config.ClientConfig;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

/** Render-only camera impulse from a nearby physical contact. */
@SideOnly(Side.CLIENT)
public final class CloverImpactClient {
    private static volatile Impulse current;
    private CloverImpactClient() { }

    public static void receive(double x,double y,double z,float strength) {
        Minecraft mc=Minecraft.getMinecraft(); Entity player=mc.renderViewEntity;
        if(player==null || mc.theWorld==null || strength<=0 || !Float.isFinite(strength)) return;
        double distance=Math.sqrt(player.getDistanceSq(x,y,z));
        float amplitude=(float)(Math.min(2F,strength)*Math.max(0D,1D-distance/145D));
        Impulse previous=current;
        long now=System.nanoTime();
        if(previous!=null && previous.world==mc.theWorld) amplitude=Math.max(amplitude,previous.amplitude*previous.remaining(now));
        current=new Impulse(mc.theWorld,now,amplitude);
    }

    public static void applyCamera(float partial) {
        Impulse impulse=current;
        if(impulse==null || impulse.world!=Minecraft.getMinecraft().theWorld || !ClientConfig.CLOVER_CAMERA_SHAKE.get()) return;
        long now=System.nanoTime(); float remaining=impulse.remaining(now);
        if(remaining<=0F) return;
        double time=(now-impulse.time)/1.0E8D;
        float strength=impulse.amplitude*remaining*remaining;
        GL11.glRotatef((float)Math.sin(time*4.1D)*strength,1F,0F,0F);
        GL11.glRotatef((float)Math.sin(time*3.2D)*strength*0.4F,0F,1F,0F);
        GL11.glRotatef((float)Math.sin(time*5.3D)*strength*0.65F,0F,0F,1F);
    }

    private static final class Impulse {
        final WorldClient world; final long time; final float amplitude;
        Impulse(WorldClient world,long time,float amplitude) { this.world=world; this.time=time; this.amplitude=amplitude; }
        float remaining(long now) { return Math.max(0F,1F-(now-time)/650000000F); }
    }
}
