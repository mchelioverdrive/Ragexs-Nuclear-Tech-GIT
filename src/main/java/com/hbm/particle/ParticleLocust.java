package com.hbm.particle;

import com.hbm.main.ModEventHandlerClient;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

@SideOnly(Side.CLIENT)
public final class ParticleLocust extends EntityFX {
    private ParticleLocust(World world, double x, double y, double z, double driftX, double driftZ) {
        super(world, x, y, z);
        particleIcon = ModEventHandlerClient.locustWingsUp;
        particleScale = 1.1F + rand.nextFloat() * .6F;
        particleMaxAge = 9 + rand.nextInt(7);
        motionX = driftX + (rand.nextDouble() - .5) * .18;
        motionY = (rand.nextDouble() - .5) * .09;
        motionZ = driftZ + (rand.nextDouble() - .5) * .18;
        noClip = true;
    }

    public static void spawnSwarm(World world, double x, double y, double z, NBTTagCompound data) {
        Minecraft client = Minecraft.getMinecraft();
        double driftX = data.getDouble("driftX");
        double driftZ = data.getDouble("driftZ");
        client.func_152344_a(() -> {
            int setting = client.gameSettings.particleSetting;
            if (client.theWorld != world || setting == 2 || ModEventHandlerClient.locustWingsUp == null) return;
            int count = setting == 0 ? 20 : 8;
            for (int i = 0; i < count; i++) {
                client.effectRenderer.addEffect(new ParticleLocust(world,
                        x + (world.rand.nextDouble() - .5) * 5,
                        y + (world.rand.nextDouble() - .5) * 1.5,
                        z + (world.rand.nextDouble() - .5) * 5, driftX, driftZ));
            }
        });
    }

    @Override public int getFXLayer() { return 1; }

    @Override public void onUpdate() {
        super.onUpdate();
        particleIcon = (particleAge + particleMaxAge) % 2 == 0
                ? ModEventHandlerClient.locustWingsUp : ModEventHandlerClient.locustWingsDown;
    }
}
