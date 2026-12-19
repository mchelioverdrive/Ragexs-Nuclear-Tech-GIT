package com.hbm.dim;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import com.hbm.blocks.ModBlocks;
import com.hbm.config.SpaceConfig;
import com.hbm.dim.SolarSystem.Body;
import com.hbm.dim.mapgen.MapGenCrater;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import net.minecraftforge.common.BiomeDictionary;

public class WorldProviderOuterSystem extends WorldProviderCelestial {

	private static final Map<Body, SurfaceBiome> SURFACES = new EnumMap<>(Body.class);

	public static void registerBiomes() {
		int first = SpaceConfig.outerSystemBiomeBase;
		for(int id = first; id < first + 8; id++) {
			if(BiomeGenBase.getBiomeGenArray()[id] != null)
				throw new IllegalStateException("Outer solar system biome ID " + id + " is occupied. Set 16.30_outerSystemBiomeBase to a free eight-ID range.");
		}

		SURFACES.put(Body.EELOO, new SurfaceBiome(first, "Pluto", Blocks.packed_ice, Blocks.snow, ModBlocks.ike_regolith, 0.05F, 0.16F, 0));
		SURFACES.put(Body.CHARON, new SurfaceBiome(first + 1, "Charon", ModBlocks.ike_stone, ModBlocks.ike_regolith, Blocks.packed_ice, 0.2F, 0.24F, 23));
		SURFACES.put(Body.VALL, new SurfaceBiome(first + 2, "Ganymede", Blocks.packed_ice, ModBlocks.ike_regolith, Blocks.packed_ice, 0.15F, 0.22F, 34));
		SURFACES.put(Body.TYLO, new SurfaceBiome(first + 3, "Callisto", ModBlocks.ike_stone, ModBlocks.ike_regolith, Blocks.packed_ice, 0.12F, 0.11F, 14));
		SURFACES.put(Body.SLATE, new SurfaceBiome(first + 4, "Enceladus", Blocks.packed_ice, Blocks.snow, Blocks.packed_ice, 0.08F, 0.12F, 0));
		SURFACES.put(Body.TEKTO, new SurfaceBiome(first + 5, "Titan", ModBlocks.basalt, ModBlocks.duna_sands, ModBlocks.sand_boron, 0.07F, 0.08F, 0));
		SURFACES.put(Body.TITANIA, new SurfaceBiome(first + 6, "Titania", ModBlocks.ike_stone, Blocks.packed_ice, ModBlocks.ike_regolith, 0.25F, 0.27F, 27));
		SURFACES.put(Body.TRITON, new SurfaceBiome(first + 7, "Triton", Blocks.packed_ice, Blocks.snow, Blocks.packed_ice, 0.07F, 0.09F, 0));
	}

	private SurfaceBiome surface() {
		return SURFACES.get(CelestialBody.getBody(dimensionId).type);
	}

	@Override
	public String getDimensionName() {
		return surface().biomeName;
	}

	@Override
	public Block getStone() {
		return surface().bedrockMaterial;
	}

	@Override
	public void registerWorldChunkManager() {
		worldChunkMgr = new WorldChunkManagerHell(surface(), 0F);
	}

	@Override
	public IChunkProvider createChunkGenerator() {
		return new Terrain(worldObj, getSeed(), surface());
	}

	private static final class SurfaceBiome extends BiomeGenBaseCelestial {
		private final Block bedrockMaterial;
		private final Block highSurface;
		private final int craterSpacing;

		SurfaceBiome(int id, String name, Block stone, Block lowSurface, Block highSurface,
				float height, float relief, int craterSpacing) {
			super(id);
			bedrockMaterial = stone;
			this.highSurface = highSurface;
			this.craterSpacing = craterSpacing;
			topBlock = lowSurface;
			fillerBlock = stone;
			setBiomeName(name);
			setHeight(new Height(height, relief));
			setTemperatureRainfall(0F, 0F);
			setDisableRain();
			BiomeDictionary.registerBiomeType(this, BiomeDictionary.Type.COLD, BiomeDictionary.Type.DRY, BiomeDictionary.Type.DEAD);
		}

		@Override
		public void decorate(World world, Random random, int x, int z) { }
	}

	private static final class Terrain extends ChunkProviderCelestial {
		private final SurfaceBiome surface;
		private final NoiseGeneratorPerlin deposits;
		private final MapGenCrater craters;

		Terrain(World world, long seed, SurfaceBiome surface) {
			super(world, seed, false);
			this.surface = surface;
			stoneBlock = surface.bedrockMaterial;
			deposits = new NoiseGeneratorPerlin(new Random(seed ^ 0x15ACCE55L), 2);
			craters = surface.craterSpacing == 0 ? null : new MapGenCrater(surface.craterSpacing);
			if(craters != null) {
				craters.setSize(10, 48);
				craters.rock = stoneBlock;
				craters.regolith = surface.topBlock;
			}
		}

		@Override
		protected void generateBlocks(int chunkX, int chunkZ, Block[] blocks) {
			super.generateBlocks(chunkX, chunkZ, blocks);
			if(craters != null) craters.func_151539_a(this, worldObj, chunkX, chunkZ, blocks);
		}

		@Override
		protected void replaceBlocksForBiome(int chunkX, int chunkZ, Block[] blocks, byte[] metas, BiomeGenBase[] biomes) {
			for(int x = 0; x < 16; x++) {
				for(int z = 0; z < 16; z++) {
					int column = (x * 16 + z) * 256;
					int top = 255;
					while(top > 4 && blocks[column + top] != stoneBlock && blocks[column + top] != surface.topBlock) top--;
					double deposit = deposits.func_151601_a((chunkX * 16 + x) / 120D, (chunkZ * 16 + z) / 120D);
					Block cover = top > 72 + deposit * 12 ? surface.highSurface : surface.topBlock;
					for(int y = top; y > top - 3 && y > 4; y--) {
						if(blocks[column + y] == stoneBlock || blocks[column + y] == surface.topBlock)
							blocks[column + y] = cover;
					}
					for(int y = rand.nextInt(4); y >= 0; y--) blocks[column + y] = Blocks.bedrock;
				}
			}
		}
	}
}
