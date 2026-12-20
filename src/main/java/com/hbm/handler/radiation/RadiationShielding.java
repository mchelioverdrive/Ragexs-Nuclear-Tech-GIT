package com.hbm.handler.radiation;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

import com.hbm.blocks.IRadResistantBlock;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/** Game-scale attenuation coefficients per block of material. */
public final class RadiationShielding {

	private static final MaterialShield AIR = new MaterialShield(0, 0);
	private static final MaterialShield WATER = new MaterialShield(0.65, 1.35);
	private static final MaterialShield CONCRETE = new MaterialShield(1.8, 1.4);
	private static final MaterialShield STEEL = new MaterialShield(2.2, 0.7);
	private static final MaterialShield LEAD = new MaterialShield(3.2, 0.35);
	private static final MaterialShield SOIL = new MaterialShield(0.65, 0.85);
	private static final MaterialShield STONE = new MaterialShield(0.95, 0.75);
	private static final MaterialShield LIGHT = new MaterialShield(0.15, 0.3);
	private static final Map<Block, MaterialShield> MATERIALS = new IdentityHashMap<>();

	private RadiationShielding() { }

	/** Transmission through all loaded voxels on a center-to-center path. The emitter owns its casing. */
	public static Transmission trace(World world, int sx, int sy, int sz, int x, int y, int z) {
		int dx = x - sx, dy = y - sy, dz = z - sz;
		double distance = Math.sqrt((double) dx * dx + (double) dy * dy + (double) dz * dz);
		if(distance == 0) return Transmission.CLEAR;
		double stepX = dx == 0 ? Double.POSITIVE_INFINITY : 1D / Math.abs(dx);
		double stepY = dy == 0 ? Double.POSITIVE_INFINITY : 1D / Math.abs(dy);
		double stepZ = dz == 0 ? Double.POSITIVE_INFINITY : 1D / Math.abs(dz);
		double nextX = stepX * 0.5, nextY = stepY * 0.5, nextZ = stepZ * 0.5;
		double start = 0, gamma = 0, neutron = 0;
		int cx = sx, cy = sy, cz = sz;
		Chunk chunk = null;
		while(start < 1D) {
			double end = Math.min(1D, Math.min(nextX, Math.min(nextY, nextZ)));
			if(cx != sx || cy != sy || cz != sz) {
				if(chunk == null || chunk.xPosition != cx >> 4 || chunk.zPosition != cz >> 4) {
					if(!world.getChunkProvider().chunkExists(cx >> 4, cz >> 4)) return Transmission.UNAVAILABLE;
					chunk = world.getChunkFromChunkCoords(cx >> 4, cz >> 4);
				}
				Block block = chunk.getBlock(cx & 15, cy, cz & 15);
				MaterialShield shield = MATERIALS.computeIfAbsent(block, RadiationShielding::materialShield);
				if(shield != AIR) {
					double length = end - start;
					if(block instanceof BlockSlab && !block.isOpaqueCube()) {
						boolean top = (chunk.getBlockMetadata(cx & 15, cy, cz & 15) & 8) != 0;
						length = layerLength(start, end, sy + 0.5D, dy, cy + (top ? 0.5D : 0D), cy + (top ? 1D : 0.5D));
					} else if(block instanceof BlockLiquid && block.getMaterial() == Material.water) {
						int meta = chunk.getBlockMetadata(cx & 15, cy, cz & 15);
						double height = meta == 0 || meta >= 8 || chunk.getBlock(cx & 15, cy + 1, cz & 15).getMaterial() == Material.water
								? 1D : 1D - BlockLiquid.getLiquidHeightPercent(meta);
						length = layerLength(start, end, sy + 0.5D, dy, cy, cy + height);
					} else if(block.getMaterial().blocksMovement() && !block.renderAsNormalBlock() && !block.isOpaqueCube()) {
						length *= 0.25D;
					}
					gamma += length * distance * shield.gamma;
					neutron += length * distance * shield.neutron;
				}
			}
			if(nextX <= end + 1e-10) { cx += Integer.signum(dx); nextX += stepX; }
			if(nextY <= end + 1e-10) { cy += Integer.signum(dy); nextY += stepY; }
			if(nextZ <= end + 1e-10) { cz += Integer.signum(dz); nextZ += stepZ; }
			start = end;
		}
		return new Transmission((float) Math.exp(-gamma), (float) Math.exp(-neutron));
	}

	/** Atmospheric and celestial background arrives through the blocks above the sample. */
	public static float fromSky(World world, int x, int y, int z) {
		if(!world.getChunkProvider().chunkExists(x >> 4, z >> 4)) return 0;
		Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
		int sky = chunk.getHeightValue(x & 15, z & 15);
		return sky <= y ? 1F : trace(world, x, sky, z, x, y, z).gamma;
	}

	public static Transmission toEntity(World world, int x, int y, int z, EntityLivingBase entity) {
		return trace(world, x, y, z, MathHelper.floor_double(entity.posX),
				sampleY(entity.posY + entity.getEyeHeight()), MathHelper.floor_double(entity.posZ));
	}

	public static int sampleY(double y) {
		return MathHelper.clamp_int(MathHelper.floor_double(y), 0, 255);
	}

	private static double layerLength(double start, double end, double origin, int dy, double low, double high) {
		if(dy == 0) return origin >= low && origin <= high ? end - start : 0D;
		double a = (low - origin) / dy, b = (high - origin) / dy;
		return Math.max(0D, Math.min(end, Math.max(a, b)) - Math.max(start, Math.min(a, b)));
	}

	private static MaterialShield materialShield(Block block) {
		Material material = block.getMaterial();
		if(material == Material.water) return WATER;
		String name = String.valueOf(Block.blockRegistry.getNameForObject(block)).toLowerCase(Locale.ROOT);
		if(material == Material.iron && name.contains("lead")) return LEAD;
		if(material == Material.iron || material == Material.anvil) return STEEL;
		if(block instanceof IRadResistantBlock || name.contains("concrete") || name.endsWith(":reinforced_brick")) return CONCRETE;
		if(material == Material.ground || material == Material.grass || material == Material.sand || material == Material.clay) return SOIL;
		if(material == Material.rock) return STONE;
		return material.blocksMovement() ? LIGHT : AIR;
	}

	private static final class MaterialShield {
		final double gamma, neutron;

		MaterialShield(double gamma, double neutron) {
			this.gamma = gamma;
			this.neutron = neutron;
		}
	}

	public static final class Transmission {
		static final Transmission CLEAR = new Transmission(1, 1);
		static final Transmission UNAVAILABLE = new Transmission(0, 0);
		public final float gamma, neutron;

		Transmission(float gamma, float neutron) {
			this.gamma = gamma;
			this.neutron = neutron;
		}
	}
}
