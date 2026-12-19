package com.hbm.dim.tekto;

import com.hbm.dim.CelestialBody;
import com.hbm.dim.WorldProviderOuterSystem;
import com.hbm.dim.trait.CBT_Atmosphere;
import com.hbm.inventory.fluid.Fluids;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.chunk.Chunk;

public class WorldProviderTekto extends WorldProviderOuterSystem {

	@Override
	public boolean canDoLightning(Chunk chunk) {
		return false;
	}

	@Override
	public boolean canDoRainSnowIce(Chunk chunk) {
		return false;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public Vec3 getSkyColor(Entity camera, float partialTicks) {
		return tintHaze(super.getSkyColor(camera, partialTicks));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public Vec3 getFogColor(float celestialAngle, float partialTicks) {
		return tintHaze(super.getFogColor(celestialAngle, partialTicks));
	}

	@SideOnly(Side.CLIENT)
	private Vec3 tintHaze(Vec3 color) {
		CBT_Atmosphere atmosphere = CelestialBody.getTrait(worldObj, CBT_Atmosphere.class);
		if(atmosphere == null) return color;

		double haze = MathHelper.clamp_double(atmosphere.getPressure(Fluids.GAS) / 0.075D, 0D, 1D);
		return Vec3.createVectorHelper(color.xCoord, color.yCoord * (1D - 0.30D * haze), color.zCoord * (1D - 0.68D * haze));
	}
}
