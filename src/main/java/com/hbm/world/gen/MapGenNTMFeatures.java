package com.hbm.world.gen;

import java.util.Random;

import com.hbm.config.GeneralConfig;
import com.hbm.config.StructureConfig;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.config.WorldConfig;
import com.hbm.world.gen.component.BunkerComponents.BunkerStart;
import com.hbm.world.gen.component.Component;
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
import com.hbm.world.gen.structure.StructureSiteTerrain;
import com.hbm.world.gen.structure.StructurePopulation;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenMesa;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

public class MapGenNTMFeatures extends MapGenStructure {
	
	private static final Feature[] RUINS = {Feature.RUIN_1, Feature.RUIN_2, Feature.RUIN_3, Feature.RUIN_4};
	private static final Feature[] DESERT = {Feature.DESERT_HOUSE_2, Feature.DESERT_HOUSE_1};
	private static final Feature[] COMMON = {Feature.LAB_2, Feature.LAB_1, Feature.OFFICE, Feature.CORNER_OFFICE,
		Feature.RURAL_HOUSE, Feature.MEAT_PROCESSING_FACILITY};
	private Feature selected;

    public static void registerWands() {
        for(Feature feature : Feature.values()) {
            if(component(feature, new Random(0), 0, 0) == null) continue;
            com.hbm.world.gen.structure.StructureWands.add(feature, (player, world, random, x, y, z) -> {
                Component structure = component(feature, random, x, z);
                return structure.forceSurface(world, y) && structure.addComponentParts(world, random,
                    new StructureBoundingBox(structure.getBoundingBox().minX, 0, structure.getBoundingBox().minZ,
                        structure.getBoundingBox().maxX, world.getActualHeight() - 1, structure.getBoundingBox().maxZ));
            });
        }
        com.hbm.world.gen.structure.StructureWands.add(Feature.BUNKER,
            (player, world, random, x, y, z) -> new BunkerStart(world, random, x >> 4, z >> 4).force(world, random, x, y, z));
    }

    private static Component component(Feature feature, Random random, int x, int z) {
        switch(feature) {
        case RUIN_1: return new NTMRuin1(random, x, z);
        case RUIN_2: return new NTMRuin2(random, x, z);
        case RUIN_3: return new NTMRuin3(random, x, z);
        case RUIN_4: return new NTMRuin4(random, x, z);
        case DESERT_HOUSE_1: return new NTMHouse1(random, x, z);
        case DESERT_HOUSE_2: return new NTMHouse2(random, x, z);
        case LAB_1: return new NTMLab1(random, x, z);
        case LAB_2: return new NTMLab2(random, x, z);
        case WORKSHOP: return new NTMWorkshop1(random, x, z);
        case SILO: return new SiloComponent(random, x, z);
        case OFFICE: return new LargeOffice(random, x, z);
        case CORNER_OFFICE: return new LargeOfficeCorner(random, x, z);
        case RURAL_HOUSE: return new RuralHouse1(random, x, z);
        case MEAT_PROCESSING_FACILITY: return new MeatProcessingFacility(random, x, z);
        default: return null;
        }
    }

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
		BiomeGenBase biome = worldObj.getWorldChunkManager().getBiomeGenAt(x, z);
		if(StructureSiteTerrain.isOcean(biome)) return false;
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
		if(eligible(Feature.SILO, world, biome, chunkX, chunkZ)
				&& random.nextInt(Feature.SILO.frequency()) == 0) return Feature.SILO;
		int desertWeight = total(DESERT, world, biome, chunkX, chunkZ);
		if(desertWeight > 0) return pick(DESERT, desertWeight, world, biome, chunkX, chunkZ, random);
		if(eligible(Feature.WORKSHOP, world, biome, chunkX, chunkZ)
				&& random.nextInt(Feature.WORKSHOP.frequency()) == Feature.WORKSHOP.frequency() - 1) return Feature.WORKSHOP;
		return pick(COMMON, total(COMMON, world, biome, chunkX, chunkZ), world, biome, chunkX, chunkZ, random);
	}

	private static boolean eligible(Feature feature, World world, BiomeGenBase biome, int cx, int cz) {
		if(!feature.enabled(world) || !feature.acceptsChunk(world, cx, cz) || !feature.acceptsBiome(biome)) return false;
        int x = (cx << 4) + 8, z = (cz << 4) + 8;
        if(!StructureSiteTerrain.available(world, new StructureBoundingBox(x, z, x, z), feature)) return false;
		if(feature.hasBiomeRestrictions()) return true;
		if(feature == Feature.DESERT_HOUSE_1 || feature == Feature.DESERT_HOUSE_2)
			return BiomeDictionary.isBiomeOfType(biome, Type.SANDY) && BiomeDictionary.isBiomeOfType(biome, Type.HOT)
				&& !(biome instanceof BiomeGenMesa);
		if(feature == Feature.WORKSHOP) return BiomeDictionary.isBiomeOfType(biome, Type.CONIFEROUS);
		return true;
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
		private long completedWindows;
		private boolean surveyed, rejected;
		
		public Start() {}
		
		public Start(World world, Random rand, int chunkX, int chunkZ) {
			this(rand, chunkX, chunkZ, chooseSurface(world, rand,
				world.getBiomeGenForCoords((chunkX << 4) + 8, (chunkZ << 4) + 8), chunkX, chunkZ));
		}

		private Start(Random rand, int chunkX, int chunkZ, Feature selected) {
			super(chunkX, chunkZ);
			int i = (chunkX << 4) + 8;
			int j = (chunkZ << 4) + 8;
            if(selected != null) components.add(component(selected, rand, i, j));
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

		@Override public void func_143022_a(net.minecraft.nbt.NBTTagCompound nbt) {
			nbt.setLong("RTMWindows", completedWindows);
			nbt.setBoolean("RTMSurveyed", surveyed);
			nbt.setBoolean("RTMRejected", rejected);
		}

		@Override public void func_143017_b(net.minecraft.nbt.NBTTagCompound nbt) {
			completedWindows = nbt.getLong("RTMWindows");
			surveyed = nbt.getBoolean("RTMSurveyed");
			rejected = nbt.getBoolean("RTMRejected");
		}

		@Override public void generateStructure(World world, Random random, StructureBoundingBox box) {
			if(components.isEmpty() || rejected) return;
			Component component = (Component) components.getFirst();
			long window = StructureSiteTerrain.windowBit(component.getBoundingBox(), box);
			if((completedWindows & window) != 0) return;
			Feature feature = identify(component);
			int x = (func_143019_e() << 4) + 8, z = (func_143018_f() << 4) + 8;
			if(!feature.enabled(world) || !feature.acceptsBiome(world, x, z)) return;
			if(!surveyed) {
				boolean previouslyPlaced = component.getSurfaceHeight() >= 0;
				surveyed = true;
				if(!previouslyPlaced && !StructurePopulation.untouchedFootprint(world, component.getBoundingBox(), box)
						|| !component.prepareSurface(world) || !feature.acceptsHeight(component.getSurfaceHeight())
						|| !previouslyPlaced && !StructureSiteTerrain.reserveLand(world, component.getBoundingBox(), feature)) {
					rejected = true;
					return;
				}
				updateBoundingBox();
			}
			super.generateStructure(world, random, box);
			completedWindows |= window;
		}
	}
}
