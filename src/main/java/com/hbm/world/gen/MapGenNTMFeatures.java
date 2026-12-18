package com.hbm.world.gen;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import com.hbm.config.GeneralConfig;
import com.hbm.config.StructureConfig;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.config.WorldConfig;
import com.hbm.world.gen.component.BunkerComponents.BunkerStart;
import com.hbm.world.gen.component.CivilianFeatures.NTMHouse1;
import com.hbm.world.gen.component.CivilianFeatures.NTMHouse2;
import com.hbm.world.gen.component.CivilianFeatures.NTMLab1;
import com.hbm.world.gen.component.CivilianFeatures.NTMLab2;
import com.hbm.world.gen.component.CivilianFeatures.NTMWorkshop1;
import com.hbm.world.gen.component.CivilianFeatures.RuralHouse1;
import com.hbm.world.gen.component.MeatProcessingFacility;
import com.hbm.world.gen.component.OfficeFeatures.LargeOffice;
import com.hbm.world.gen.component.OfficeFeatures.LargeOfficeCorner;
import com.hbm.world.gen.component.RuinFeatures.NTMRuin1;
import com.hbm.world.gen.component.RuinFeatures.NTMRuin2;
import com.hbm.world.gen.component.RuinFeatures.NTMRuin3;
import com.hbm.world.gen.component.RuinFeatures.NTMRuin4;
import com.hbm.world.gen.component.SiloComponent;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenMesa;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.gen.structure.StructureBoundingBox;

public class MapGenNTMFeatures extends MapGenStructure {
	
	private static final List<BiomeGenBase> WATER = Arrays.asList(BiomeGenBase.ocean, BiomeGenBase.river,
		BiomeGenBase.frozenOcean, BiomeGenBase.frozenRiver, BiomeGenBase.deepOcean);
	private static final Feature[] RUINS = {Feature.RUIN_1, Feature.RUIN_2, Feature.RUIN_3, Feature.RUIN_4};
	private static final Feature[] DESERT = {Feature.DESERT_HOUSE_2, Feature.DESERT_HOUSE_1};
	private static final Feature[] COMMON = {Feature.LAB_2, Feature.LAB_1, Feature.OFFICE, Feature.CORNER_OFFICE,
		Feature.RURAL_HOUSE, Feature.MEAT_PROCESSING_FACILITY};
	private Feature selected;

	static boolean hasAny(World world) {
		if(Feature.BUNKER.enabled(world) || Feature.WORKSHOP.enabled(world) || Feature.SILO.enabled(world)) return true;
		for(Feature feature : RUINS) if(WorldConfig.scatteredRuinOneIn > 0 && feature.enabled(world)) return true;
		for(Feature feature : DESERT) if(feature.enabled(world)) return true;
		for(Feature feature : COMMON) if(feature.enabled(world)) return true;
		return false;
	}

	void populate(IChunkProvider provider, World world, Random random, int chunkX, int chunkZ) {
		try {
			func_151539_a(provider, world, chunkX, chunkZ, null);
			generateStructuresInChunk(world, random, chunkX, chunkZ);
		} finally {
			worldObj = null;
		}
	}

	/** String ID for this MapGen */
	@Override
	public String func_143025_a() {
		return "NTMFeatures";
	}
	
	/**
	 * Checks if a structure can be spawned at coords, based off of chance and biome
	 * (Good approach would probably be to only exclude ocean biomes through biomelist and rely on temperature and rainfall instead of biomegenbase, would allow for biomes o' plenty compat)
	 */
	@Override
	protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
		selected = null;
		int size = StructureConfig.structureMaxChunks, spread = size - StructureConfig.structureMinChunks;
		if(spread <= 0 || !hasAny(worldObj)) return false;
		int regionX = Math.floorDiv(chunkX, size), regionZ = Math.floorDiv(chunkZ, size);
		Random random = this.worldObj.setRandomSeed(regionX, regionZ, 14357617);
		int candidateX = regionX * size + random.nextInt(spread);
		int candidateZ = regionZ * size + random.nextInt(spread);
		if(chunkX != candidateX || chunkZ != candidateZ) return false;
		int x = (chunkX << 4) + 8, z = (chunkZ << 4) + 8;
		if(WATER.contains(worldObj.getWorldChunkManager().getBiomeGenAt(x, z))) return false;
		BiomeGenBase biome = worldObj.getBiomeGenForCoords(x, z);
		selected = eligible(Feature.BUNKER, worldObj, biome, chunkX, chunkZ) && rand.nextInt(Feature.BUNKER.frequency()) == 0
			? Feature.BUNKER : chooseSurface(worldObj, rand, biome, chunkX, chunkZ);
		return selected != null;
	}

	//StructureStart Methods Class
	
	/** Returns new StructureStart if structure can be spawned at coords */
	@Override
	protected StructureStart getStructureStart(int chunkX, int chunkZ) {
		return selected == Feature.BUNKER ? new BunkerStart(worldObj, rand, chunkX, chunkZ)
			: new Start(rand, chunkX, chunkZ, selected);
	}

	private static Feature chooseSurface(World world, Random random, BiomeGenBase biome, int chunkX, int chunkZ) {
		int ruinWeight = WorldConfig.scatteredRuinOneIn > 0 ? total(RUINS, world, biome, chunkX, chunkZ) : 0;
		if(ruinWeight > 0 && random.nextInt(WorldConfig.scatteredRuinOneIn) == 0)
			return pick(RUINS, ruinWeight, world, biome, chunkX, chunkZ, random);
		if(biome.heightVariation <= 0.25F && eligible(Feature.SILO, world, biome, chunkX, chunkZ)
				&& random.nextInt(Feature.SILO.frequency()) == 0) return Feature.SILO;
		if(biome.temperature >= 1.0 && biome.rainfall == 0 && !(biome instanceof BiomeGenMesa))
			return pick(DESERT, total(DESERT, world, biome, chunkX, chunkZ), world, biome, chunkX, chunkZ, random);
		if(biome.temperature >= 0.25 && biome.temperature <= 0.3 && biome.rainfall >= 0.6 && biome.rainfall <= 0.9
				&& eligible(Feature.WORKSHOP, world, biome, chunkX, chunkZ)
				&& random.nextInt(Feature.WORKSHOP.frequency()) == Feature.WORKSHOP.frequency() - 1) return Feature.WORKSHOP;
		return pick(COMMON, total(COMMON, world, biome, chunkX, chunkZ), world, biome, chunkX, chunkZ, random);
	}

	private static boolean eligible(Feature feature, World world, BiomeGenBase biome, int cx, int cz) {
		return feature.enabled(world) && feature.acceptsChunk(world, cx, cz) && feature.acceptsBiome(biome);
	}

	private static int total(Feature[] features, World world, BiomeGenBase biome, int cx, int cz) {
		int total = 0;
		for(Feature feature : features) if(eligible(feature, world, biome, cx, cz)) total += feature.frequency();
		return total;
	}

	private static Feature pick(Feature[] features, int total, World world, BiomeGenBase biome, int cx, int cz, Random random) {
		if(total == 0) return null;
		int choice = random.nextInt(total);
		for(Feature feature : features)
			if(eligible(feature, world, biome, cx, cz) && (choice -= feature.frequency()) < 0) return feature;
		throw new IllegalStateException("Scattered structure pool changed during selection");
	}

	private static Feature identify(StructureComponent component) {
		if(component instanceof NTMRuin1) return Feature.RUIN_1;
		if(component instanceof NTMRuin2) return Feature.RUIN_2;
		if(component instanceof NTMRuin3) return Feature.RUIN_3;
		if(component instanceof NTMRuin4) return Feature.RUIN_4;
		if(component instanceof NTMHouse1) return Feature.DESERT_HOUSE_1;
		if(component instanceof NTMHouse2) return Feature.DESERT_HOUSE_2;
		if(component instanceof NTMLab1) return Feature.LAB_1;
		if(component instanceof NTMLab2) return Feature.LAB_2;
		if(component instanceof NTMWorkshop1) return Feature.WORKSHOP;
		if(component instanceof LargeOffice) return Feature.OFFICE;
		if(component instanceof LargeOfficeCorner) return Feature.CORNER_OFFICE;
		if(component instanceof SiloComponent) return Feature.SILO;
		if(component instanceof MeatProcessingFacility) return Feature.MEAT_PROCESSING_FACILITY;
		return Feature.RURAL_HOUSE;
	}

	public static class Start extends StructureStart {
		
		public Start() {}
		
		public Start(World world, Random rand, int chunkX, int chunkZ) {
			this(rand, chunkX, chunkZ, chooseSurface(world, rand,
				world.getBiomeGenForCoords((chunkX << 4) + 8, (chunkZ << 4) + 8), chunkX, chunkZ));
		}

		private Start(Random rand, int chunkX, int chunkZ, Feature selected) {
			super(chunkX, chunkZ);
			int i = (chunkX << 4) + 8;
			int j = (chunkZ << 4) + 8;
			if(selected != null) switch(selected) {
			case RUIN_1: components.add(new NTMRuin1(rand, i, j)); break;
			case RUIN_2: components.add(new NTMRuin2(rand, i, j)); break;
			case RUIN_3: components.add(new NTMRuin3(rand, i, j)); break;
			case RUIN_4: components.add(new NTMRuin4(rand, i, j)); break;
			case DESERT_HOUSE_1: components.add(new NTMHouse1(rand, i, j)); break;
			case DESERT_HOUSE_2: components.add(new NTMHouse2(rand, i, j)); break;
			case LAB_1: components.add(new NTMLab1(rand, i, j)); break;
			case LAB_2: components.add(new NTMLab2(rand, i, j)); break;
			case WORKSHOP: components.add(new NTMWorkshop1(rand, i, j)); break;
			case SILO: components.add(new SiloComponent(rand, i, j)); break;
			case OFFICE: components.add(new LargeOffice(rand, i, j)); break;
			case CORNER_OFFICE: components.add(new LargeOfficeCorner(rand, i, j)); break;
			case RURAL_HOUSE: components.add(new RuralHouse1(rand, i, j)); break;
			case MEAT_PROCESSING_FACILITY: components.add(new MeatProcessingFacility(rand, i, j)); break;
			default: throw new IllegalStateException("Unexpected scattered feature " + selected);
			}
			if(GeneralConfig.enableDebugMode) {
				System.out.print("[Debug] StructureStart at " + i + ", 64, " + j + "\n[Debug] Components: ");
				this.components.forEach((component) -> {
					System.out.print(MapGenStructureIO.func_143036_a((StructureComponent) component) + " ");
				});
				
				System.out.print("\n");
			}
			
			this.updateBoundingBox();
		}

		@Override public boolean isSizeableStructure() { return !components.isEmpty(); }

		@Override public void generateStructure(World world, Random random, StructureBoundingBox box) {
			if(components.isEmpty()) return;
			Feature feature = identify((StructureComponent) components.getFirst());
			int x = (func_143019_e() << 4) + 8, z = (func_143018_f() << 4) + 8;
			if(!feature.enabled(world) || !feature.acceptsBiome(world, x, z)) return;
			if(feature != Feature.MEAT_PROCESSING_FACILITY && feature.customHeight() && (!world.getChunkProvider().chunkExists(x >> 4, z >> 4)
					|| !feature.acceptsHeight(world.getHeightValue(x, z)))) return;
			super.generateStructure(world, random, box);
		}
	}
}
