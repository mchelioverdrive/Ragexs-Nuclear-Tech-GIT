package com.hbm.lib;

import java.util.Random;

import com.hbm.blocks.BlockEnums.EnumStoneType;
import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.generic.BlockMotherOfAllOres;
import com.hbm.blocks.generic.BlockNTMFlower.EnumFlowerType;
import com.hbm.config.GeneralConfig;
import com.hbm.config.MobConfig;
import com.hbm.config.WorldConfig;
import com.hbm.config.StructureConfig;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.dim.WorldProviderCelestial;
import com.hbm.handler.MultiblockHandlerXR;
import com.hbm.itempool.ItemPool;
import com.hbm.itempool.ItemPoolsSingle;
import com.hbm.items.ModItems;
import com.hbm.main.MainRegistry;
import com.hbm.saveddata.TomSaveData;
import com.hbm.tileentity.bomb.TileEntityLandmine;
import com.hbm.tileentity.deco.TileEntityLanternBehemoth;
import com.hbm.tileentity.machine.storage.TileEntitySafe;
import com.hbm.tileentity.machine.storage.TileEntitySoyuzCapsule;
import com.hbm.util.LootGenerator;
import com.hbm.util.WeightedRandomGeneric;
import com.hbm.world.dungeon.*;
import com.hbm.world.feature.BedrockOre;
import com.hbm.world.feature.BedrockOre.BedrockOreDefinition;
import com.hbm.world.feature.DepthDeposit;
import com.hbm.world.feature.Geyser;
import com.hbm.world.feature.GeyserLarge;
import com.hbm.world.gen.terrain.PetroleumDistribution;
//import com.hbm.world.feature.GlyphidHive;
import com.hbm.world.generator.DungeonToolbox;
import com.hbm.world.gen.structure.StructureSiteTerrain;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.WeightedRandom;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderEnd;
import net.minecraft.world.WorldProviderHell;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenBeach;
import net.minecraft.world.biome.BiomeGenForest;
import net.minecraft.world.biome.BiomeGenJungle;
import net.minecraft.world.biome.BiomeGenPlains;
import net.minecraft.world.biome.BiomeGenRiver;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.common.BiomeDictionary;
import cpw.mods.fml.common.IWorldGenerator;

public class HbmWorldGen implements IWorldGenerator {
    public static void registerStructureWands() {
        com.hbm.world.gen.structure.StructureWands.add(Feature.CAPSULE, (player, world, random, x, y, z) ->
            prepare(world, x, y, z, 0, 0, 0) && placeCapsule(world, random, x, y, z));
        com.hbm.world.gen.structure.StructureWands.add(Feature.SAFE, (player, world, random, x, y, z) ->
            prepare(world, x, y, z, 0, 0, 0) && placeSafe(world, random, x, y, z));
        com.hbm.world.gen.structure.StructureWands.add(Feature.POWDER_CACHES, (player, world, random, x, y, z) ->
            prepare(world, x, y, z, 0, 0, 0) && placePowderCache(world, random, x, y, z));
        com.hbm.world.gen.structure.StructureWands.add(Feature.WATER_GEYSER, (player, world, random, x, y, z) ->
            prepare(world, x, y, z, 2, 6, 0) && new Geyser().generate(world, random, x, y, z));
        com.hbm.world.gen.structure.StructureWands.add(Feature.CHLORINE_GEYSER, (player, world, random, x, y, z) ->
            prepare(world, x, y, z, 4, 5, 0) && new GeyserLarge().generate(world, random, x, y, z));
        com.hbm.world.gen.structure.StructureWands.add(Feature.VAPOR_GEYSER, (player, world, random, x, y, z) ->
            prepare(world, x, y, z, 0, 0, 0) && placeBlock(world, x, y, z, ModBlocks.geysir_vapor, 0));
        com.hbm.world.gen.structure.StructureWands.add(Feature.KEYHOLE_STONE, (player, world, random, x, y, z) ->
            prepare(world, x, y, z, 0, 0, 0) && placeBlock(world, x, y, z, ModBlocks.stone_keyhole, 0));
        com.hbm.world.gen.structure.StructureWands.add(Feature.PINK_TREE, (player, world, random, x, y, z) ->
            prepare(world, x, y, z, 0, 0, 0) && placeBlock(world, x, y, z, ModBlocks.pink_log, 0));
    }

    private static net.minecraft.world.gen.structure.StructureBoundingBox footprint(int x, int y, int z, int radius, int down, int up) {
        return new net.minecraft.world.gen.structure.StructureBoundingBox(x - radius, y - down, z - radius, x + radius, y + up, z + radius);
    }

    private static boolean prepare(World world, int x, int y, int z, int radius, int down, int up) {
        return com.hbm.world.gen.structure.StructurePopulation.preparePlacement(world, footprint(x, y, z, radius, down, up));
    }

    private static boolean placeBlock(World world, int x, int y, int z, Block block, int meta) {
        return world.setBlock(x, y, z, block, meta, 2) || world.getBlock(x, y, z) == block;
    }

	@Override
	public void generate(Random rand, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator, IChunkProvider chunkProvider) {
		if(world.provider instanceof WorldProviderCelestial) {
			generateSurface(world, rand, chunkX * 16, chunkZ * 16);
			return;
		}

		switch (world.provider.dimensionId) {
		case -1:
			generateNether(world, rand, chunkX * 16, chunkZ * 16); break;
		case 0:
			generateSurface(world, rand, chunkX * 16, chunkZ * 16); break;
		case 1:
			generateEnd(world, rand, chunkX * 16, chunkZ * 16); break;
		default:
			if(GeneralConfig.enableMDOres)
				generateSurface(world, rand, chunkX * 16, chunkZ * 16); break;
		}
	}

	private void generateSurface(World world, Random rand, int i, int j) {

		// Don't generate anything for non-surface dimensions
		if(world.provider instanceof WorldProviderHell || world.provider instanceof WorldProviderEnd)
			return;

		BiomeGenBase biome = world.getWorldChunkManager().getBiomeGenAt(i, j);

		/// CELESTIAL AND EARTH EVENTS
		// Only generate our ores for the overworld and for custom dimensions
		// We'll handle ore generation on planets separately
		if(world.provider instanceof WorldProviderCelestial && world.provider.dimensionId != 0)
			return;

		if(!TomSaveData.forWorld(world).impact) {

			if(biome instanceof BiomeGenForest && rand.nextInt(16) == 0) {
				DungeonToolbox.generateFlowers(world, rand, i, j, ModBlocks.plant_flower, EnumFlowerType.FOXGLOVE.ordinal());
			}
			if(biome == BiomeGenBase.roofedForest && rand.nextInt(8) == 0) {
				DungeonToolbox.generateFlowers(world, rand, i, j, ModBlocks.plant_flower, EnumFlowerType.NIGHTSHADE.ordinal());
			}
			if(biome instanceof BiomeGenJungle && rand.nextInt(8) == 0) {
				DungeonToolbox.generateFlowers(world, rand, i, j, ModBlocks.plant_flower, EnumFlowerType.TOBACCO.ordinal());
			}
			if(rand.nextInt(64) == 0) {
				DungeonToolbox.generateFlowers(world, rand, i, j, ModBlocks.plant_flower, EnumFlowerType.WEED.ordinal());
			}
			if(biome instanceof BiomeGenPlains && rand.nextInt(16) == 0) {
				DungeonToolbox.generateFlowers(world, rand, i, j, ModBlocks.plant_flower, EnumFlowerType.STRAWBERRY.ordinal());
			}
			if(biome instanceof BiomeGenRiver && rand.nextInt(4) == 0) {
				DungeonToolbox.generateFlowers(world, rand, i, j, ModBlocks.reeds, 0);
			}
			if(biome instanceof BiomeGenBeach && rand.nextInt(8) == 0) {
				DungeonToolbox.generateFlowers(world, rand, i, j, ModBlocks.reeds, 0);
			}
		}

		if(WorldConfig.alexandriteSpawn > 0 && rand.nextInt(WorldConfig.alexandriteSpawn) == 0) {
			DungeonToolbox.generateOre(world, rand, i, j, 1, 3, 10, 5, ModBlocks.ore_alexandrite);
		}

		if(WorldConfig.oilcoalSpawn > 0 && rand.nextInt(WorldConfig.oilcoalSpawn) == 0)
			DungeonToolbox.generateOre(world, rand, i, j, 1, 64, 32, 32, ModBlocks.ore_coal_oil);

		if(WorldConfig.gasbubbleSpawn > 0) {
			Random gasRandom = new Random(PetroleumDistribution.chunkSeed(world, i >> 4, j >> 4, 0x676173427562626CL));
			if(gasRandom.nextInt(WorldConfig.gasbubbleSpawn) == 0) {
				double multiplier = PetroleumDistribution.multiplier(world, i >> 4, j >> 4);
				int size = (int)Math.round((24 + gasRandom.nextInt(17)) * Math.cbrt(multiplier));
				if(size > 0) DungeonToolbox.generateOre(world, gasRandom, i, j, 1, size, 30, 10, ModBlocks.gas_flammable, 1);
			}
		}

		if(WorldConfig.explosivebubbleSpawn > 0 && rand.nextInt(WorldConfig.explosivebubbleSpawn) == 0)
			DungeonToolbox.generateOre(world, rand, i, j, 1, 32, 30, 10, ModBlocks.gas_explosive, 1);

		if(WorldConfig.overworldOre) {

			DepthDeposit.generateConditionOverworld(world, i, 0, 3, j, 5, 0.6D, ModBlocks.cluster_depth_iron, rand, 24);
			DepthDeposit.generateConditionOverworld(world, i, 0, 3, j, 5, 0.6D, ModBlocks.cluster_depth_titanium, rand, 32);
			DepthDeposit.generateConditionOverworld(world, i, 0, 3, j, 5, 0.6D, ModBlocks.cluster_depth_tungsten, rand, 32);
			DepthDeposit.generateConditionOverworld(world, i, 0, 3, j, 5, 0.8D, ModBlocks.ore_depth_cinnebar, rand, 16);
			DepthDeposit.generateConditionOverworld(world, i, 0, 3, j, 5, 0.8D, ModBlocks.ore_depth_zirconium, rand, 16);
			DepthDeposit.generateConditionOverworld(world, i, 0, 3, j, 5, 0.8D, ModBlocks.ore_depth_borax, rand, 16);

			DungeonToolbox.generateOre(world, rand, i, j, 25, 6, 30, 10, ModBlocks.ore_gneiss_iron, ModBlocks.stone_gneiss);
			DungeonToolbox.generateOre(world, rand, i, j, 10, 6, 30, 10, ModBlocks.ore_gneiss_gold, ModBlocks.stone_gneiss);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.uraniumSpawn * 3, 6, 30, 10, ModBlocks.ore_gneiss_uranium, ModBlocks.stone_gneiss);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.copperSpawn * 3, 6, 30, 10, ModBlocks.ore_gneiss_copper, ModBlocks.stone_gneiss);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.asbestosSpawn * 3, 6, 30, 10, ModBlocks.ore_gneiss_asbestos, ModBlocks.stone_gneiss);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.lithiumSpawn, 6, 30, 10, ModBlocks.ore_gneiss_lithium, ModBlocks.stone_gneiss);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.rareSpawn, 6, 30, 10, ModBlocks.ore_gneiss_rare, ModBlocks.stone_gneiss);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.gassshaleSpawn * 3, 10, 30, 10, ModBlocks.ore_gneiss_gas, ModBlocks.stone_gneiss);

			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.uraniumSpawn, 5, 5, 20, ModBlocks.ore_uranium);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.thoriumSpawn, 5, 5, 25, ModBlocks.ore_thorium);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.titaniumSpawn, 6, 5, 30, ModBlocks.ore_titanium);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.sulfurSpawn, 8, 5, 30, ModBlocks.ore_sulfur);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.aluminiumSpawn, 6, 5, 40, ModBlocks.ore_aluminium);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.copperSpawn, 6, 5, 45, ModBlocks.ore_copper);
			// DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.nickelSpawn, 6, 5, 10, ModBlocks.ore_nickel);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.zincSpawn, 6, 5, 32, ModBlocks.ore_zinc);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.potashSpawn, 6, 5, 32, ModBlocks.ore_potash);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.polluciteSpawn, 4, 5, 30, ModBlocks.ore_pollucite);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.polluciteSpawn, 6, 5, 30, ModBlocks.ore_tin);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.magnesiteSpawn, 4, 5, 30, ModBlocks.ore_magnesite);

			// DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.mineralSpawn, 10, 12, 32, ModBlocks.ore_mineral);
			//DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.siliconSpawn, 4, 5, 45, ModBlocks.ore_silicon);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.quartzSpawn, 4, 5, 50, ModBlocks.ore_quartz);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.fluoriteSpawn, 4, 5, 45, ModBlocks.ore_fluorite);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.niterSpawn, 6, 5, 30, ModBlocks.ore_niter);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.tungstenSpawn, 8, 5, 30, ModBlocks.ore_tungsten);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.leadSpawn, 9, 5, 30, ModBlocks.ore_lead);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.berylliumSpawn, 4, 5, 30, ModBlocks.ore_beryllium);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.rareSpawn, 5, 5, 20, ModBlocks.ore_rare);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.ligniteSpawn, 24, 35, 25, ModBlocks.ore_lignite);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.asbestosSpawn, 4, 16, 16, ModBlocks.ore_asbestos);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.cinnebarSpawn, 4, 8, 16, ModBlocks.ore_cinnebar);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.cobaltSpawn, 4, 4, 8, ModBlocks.ore_cobalt);

			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.celestiteSpawn, 12, 5, 50, ModBlocks.ore_celestite);

			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.ironClusterSpawn, 6, 15, 45, ModBlocks.cluster_iron);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.titaniumClusterSpawn, 6, 15, 30, ModBlocks.cluster_titanium);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.aluminiumClusterSpawn, 6, 15, 35, ModBlocks.cluster_aluminium);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.copperClusterSpawn, 6, 15, 20, ModBlocks.cluster_copper);

			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.malachiteSpawn, 16, 6, 40, ModBlocks.stone_resource, EnumStoneType.MALACHITE.ordinal());
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.limestoneSpawn, 12, 25, 30, ModBlocks.stone_resource, EnumStoneType.LIMESTONE.ordinal());

			// if(WorldConfig.newBedrockOres) {


			// 		int randPosX = i + rand.nextInt(2) + 8;
			// 		int randPosZ = j + rand.nextInt(2) + 8;

			// 		BedrockOre.generate(world, randPosX, randPosZ, new ItemStack(ModItems.bedrock_ore_base), null, 0xD78A16, 1);
			// 	}

			// } else {

			// For now, no new BROs
			if(WorldConfig.bedrockOreOneInChunks > 0 && !BedrockOre.weightedOres.isEmpty() && rand.nextInt(WorldConfig.bedrockOreOneInChunks) == 0) {
				@SuppressWarnings("unchecked")
				WeightedRandomGeneric<BedrockOreDefinition> item = (WeightedRandomGeneric<BedrockOreDefinition>) WeightedRandom.getRandomItem(rand, BedrockOre.weightedOres);
				BedrockOreDefinition def = item.get();

				if(GeneralConfig.enable528 && GeneralConfig.enable528BedrockReplacement) {
					BedrockOreDefinition replacement = BedrockOre.replacements.get(def.id);
					if(replacement != null) def = replacement;
				}

				int randPosX = i + rand.nextInt(2) + 11;
				int randPosZ = j + rand.nextInt(2) + 11;
				BedrockOre.generate(world, randPosX, randPosZ, def.stack, def.acid, def.color, def.tier);
			}

			for(int k = 0; WorldConfig.enableRandom && k < WorldConfig.randomSpawn; k++) {
				BlockMotherOfAllOres.shuffleOverride(rand);
				DungeonToolbox.generateOre(world, rand, i, j, 1, 10, 4, 30, ModBlocks.ore_random);
			}
			BlockMotherOfAllOres.resetOverride();

			if(GeneralConfig.enable528ColtanSpawn)
				DungeonToolbox.generateOre(world, rand, i, j, GeneralConfig.coltanRate, 8, 15, 40, ModBlocks.ore_coltan);

			Random colRand = new Random(world.getSeed() + 5);
			int colX = (int) (colRand.nextGaussian() * 1500);
			int colZ = (int) (colRand.nextGaussian() * 1500);
			int colRange = 750;

			if(GeneralConfig.bedrockRate > 1 && (GeneralConfig.enable528BedrockSpawn || GeneralConfig.enable528BedrockDeposit)
				&& rand.nextInt(GeneralConfig.bedrockRate) != 0) {
				int x = i + rand.nextInt(10) + 11;
				int z = j + rand.nextInt(10) + 11;

				if(GeneralConfig.enable528BedrockSpawn || (GeneralConfig.enable528BedrockDeposit && x <= colX + colRange && x >= colX - colRange && z <= colZ + colRange && z >= colZ - colRange)) {
					BedrockOre.generate(world, x, z, new ItemStack(ModItems.fragment_coltan), null, 0xA78D7A, 1);
				}
			}

			if(GeneralConfig.enable528ColtanDeposit) {
				for(int k = 0; k < 2; k++) {

					for(int r = 1; r <= 5; r++) {
						int randPosX = i + rand.nextInt(16);
						int randPosY = rand.nextInt(25) + 15;
						int randPosZ = j + rand.nextInt(16);

						int range = colRange / r;

						if(randPosX <= colX + range && randPosX >= colX - range && randPosZ <= colZ + range && randPosZ >= colZ - range) {
							(new WorldGenMinable(ModBlocks.ore_coltan, 4)).generate(world, rand, randPosX, randPosY, randPosZ);
						}
					}
				}
			}
		}

		generateSites(world, rand, i, j, biome);
	}

	private static void generateSites(World world, Random rand, int i, int j, BiomeGenBase biome) {
		int cx = i >> 4, cz = j >> 4;
		if(world.provider.dimensionId == 0 && StructureConfig.allowsLegacySites(world)) {
			if(biome == BiomeGenBase.plains && Feature.WATER_GEYSER.acceptsBiome(biome)
					&& Feature.WATER_GEYSER.roll(world, rand, cx, cz, WorldConfig.geyserWater)) {
				for(int attempt = 0; attempt < Feature.WATER_GEYSER.attempts(); attempt++) {
					int x = i + 10 + rand.nextInt(12), z = j + 10 + rand.nextInt(12);
					int y = world.getHeightValue(x, z);
					if(Feature.WATER_GEYSER.acceptsHeight(y) && world.getBlock(x, y - 1, z) == Blocks.grass
                            && StructureSiteTerrain.reserveLand(world, footprint(x, y, z, 2, 6, 0), Feature.WATER_GEYSER))
						new Geyser().generate(world, rand, x, y, z);
				}
			}
			if(biome == BiomeGenBase.desert && Feature.CHLORINE_GEYSER.acceptsBiome(biome)
					&& Feature.CHLORINE_GEYSER.roll(world, rand, cx, cz, WorldConfig.geyserChlorine)) {
				for(int attempt = 0; attempt < Feature.CHLORINE_GEYSER.attempts(); attempt++) {
					int x = i + 12 + rand.nextInt(8), z = j + 12 + rand.nextInt(8);
					int y = world.getHeightValue(x, z);
					if(Feature.CHLORINE_GEYSER.acceptsHeight(y) && world.getBlock(x, y - 1, z) == Blocks.sand
                            && StructureSiteTerrain.reserveLand(world, footprint(x, y, z, 4, 5, 0), Feature.CHLORINE_GEYSER))
						new GeyserLarge().generate(world, rand, x, y, z);
				}
			}
			if(Feature.CAPSULE.roll(world, rand, cx, cz, WorldConfig.capsuleStructure)) {
				for(int attempt = 0; attempt < Feature.CAPSULE.attempts(); attempt++) {
					int x = i + rand.nextInt(16), z = j + rand.nextInt(16);
					BiomeGenBase siteBiome = world.getWorldChunkManager().getBiomeGenAt(x, z);
					if(!Feature.CAPSULE.acceptsBiome(siteBiome) || !Feature.CAPSULE.hasBiomeRestrictions()
							&& !BiomeDictionary.isBiomeOfType(siteBiome, BiomeDictionary.Type.BEACH)) continue;
					int y = StructureSiteTerrain.landSurface(world, x, z) - 4;
					if(!Feature.CAPSULE.acceptsHeight(y) || !world.getBlock(x, y + 1, z).getMaterial().blocksMovement()) continue;
                    if(StructureSiteTerrain.reserveLand(world, footprint(x, y, z, 0, 0, 0), Feature.CAPSULE))
                        placeCapsule(world, rand, x, y, z);
				}
			}
			if(Feature.VAPOR_GEYSER.acceptsBiome(biome) && Feature.VAPOR_GEYSER.roll(world, rand, cx, cz, WorldConfig.geyserVapor)) {
				for(int attempt = 0; attempt < Feature.VAPOR_GEYSER.attempts(); attempt++) {
					int x = i + rand.nextInt(16), z = j + rand.nextInt(16), y = world.getHeightValue(x, z);
					if(world.getBlock(x, y, z) != Blocks.stone) y--;
					if(Feature.VAPOR_GEYSER.acceptsHeight(y) && world.getBlock(x, y, z) == Blocks.stone)
						world.setBlock(x, y, z, ModBlocks.geysir_vapor);
				}
			}
			if(Feature.PINK_TREE.acceptsBiome(biome) && Feature.PINK_TREE.roll(world, rand, cx, cz, Feature.PINK_TREE.frequency())) {
				for(int attempt = 0; attempt < Feature.PINK_TREE.attempts(); attempt++) {
					int x = i + rand.nextInt(16), z = j + rand.nextInt(16);
					for(int y = Feature.PINK_TREE.minimumY(); y <= Feature.PINK_TREE.maximumY(); y++) {
						if(world.getBlock(x, y, z) == Blocks.log && world.getBlockMetadata(x, y, z) == 0)
							world.setBlock(x, y, z, ModBlocks.pink_log);
					}
				}
			}
			if(GeneralConfig.enableVaults && Feature.SAFE.roll(world, rand, cx, cz, WorldConfig.vaultfreq)) {
				for(int attempt = 0; attempt < Feature.SAFE.attempts(); attempt++) generateSafe(world, rand, i, j);
			}
		}
		if(GeneralConfig.enableNITAN && Feature.POWDER_CACHES.selectedInWorld(world)
				&& !com.hbm.world.squirrelstapler.StaplerWorldType.suppressStructures(world)
				&& Feature.POWDER_CACHES.acceptsHeight(250)) {
			for(int x = -10000; x <= 10000; x += 10000) for(int z = -10000; z <= 10000; z += 10000) {
				if((x != 0 || z != 0) && x >> 4 == cx && z >> 4 == cz && Feature.POWDER_CACHES.acceptsBiome(world, x, z)
                        && world.getBlock(x, 250, z) == Blocks.air
                        && StructureSiteTerrain.reserveLand(world, footprint(x, 250, z, 0, 0, 0), Feature.POWDER_CACHES))
                    placePowderCache(world, rand, x, 250, z);
			}
		}
		if(Feature.KEYHOLE_STONE.acceptsBiome(biome) && Feature.KEYHOLE_STONE.roll(world, rand, cx, cz, Feature.KEYHOLE_STONE.frequency())) {
			for(int attempt = 0; attempt < Feature.KEYHOLE_STONE.attempts(); attempt++) {
				int x = i + rand.nextInt(16) + 8, y = 6 + rand.nextInt(13), z = j + rand.nextInt(16) + 8;
				if(Feature.KEYHOLE_STONE.acceptsHeight(y) && world.getBlock(x, y, z).isReplaceableOreGen(world, x, y, z, Blocks.stone))
					world.setBlock(x, y, z, ModBlocks.stone_keyhole);
			}
		}
	}

    private static boolean placeCapsule(World world, Random random, int x, int y, int z) {
        if(!placeBlock(world, x, y, z, ModBlocks.soyuz_capsule, 3)) return false;
        TileEntitySoyuzCapsule cap = (TileEntitySoyuzCapsule)world.getTileEntity(x, y, z);
        if(cap != null) cap.setInventorySlotContents(random.nextInt(cap.getSizeInventory()), new ItemStack(ModItems.record_glass));
        return cap != null;
    }

    private static boolean placePowderCache(World world, Random random, int x, int y, int z) {
        if(!placeBlock(world, x, y, z, Blocks.chest, 0)) return false;
        TileEntityChest chest = (TileEntityChest)world.getTileEntity(x, y, z);
        if(chest != null) WeightedRandomChestContent.generateChestContents(random, ItemPool.getPool(ItemPoolsSingle.POOL_POWDER), chest, 29);
        return chest != null;
    }

	private static void generateSafe(World world, Random rand, int i, int j) {
		int x = i + rand.nextInt(16), z = j + rand.nextInt(16), y = StructureSiteTerrain.landSurface(world, x, z);
		if(!Feature.SAFE.acceptsBiome(world, x, z) || !Feature.SAFE.acceptsHeight(y)
				|| !world.getBlock(x, y - 1, z).isSideSolid(world, x, y - 1, z, ForgeDirection.UP)
                || !StructureSiteTerrain.reserveLand(world, footprint(x, y, z, 0, 0, 0), Feature.SAFE)) return;
        placeSafe(world, rand, x, y, z);
    }

    private static boolean placeSafe(World world, Random rand, int x, int y, int z) {
        if(!placeBlock(world, x, y, z, ModBlocks.safe, rand.nextInt(4) + 2)) return false;
		TileEntitySafe safe = (TileEntitySafe) world.getTileEntity(x, y, z);
		if(safe == null) return false;
		int rarity = rand.nextInt(10);
		if(rarity < 4) {
			safe.setMod(1);
			WeightedRandomChestContent.generateChestContents(rand, ItemPool.getPool(ItemPoolsSingle.POOL_VAULT_RUSTY), safe, rand.nextInt(4) + 3);
		} else if(rarity < 7) {
			safe.setMod(0.1);
			WeightedRandomChestContent.generateChestContents(rand, ItemPool.getPool(ItemPoolsSingle.POOL_VAULT_STANDARD), safe, rand.nextInt(3) + 2);
		} else if(rarity < 9) {
			safe.setMod(0.02);
			WeightedRandomChestContent.generateChestContents(rand, ItemPool.getPool(ItemPoolsSingle.POOL_VAULT_REINFORCED), safe, rand.nextInt(3) + 1);
		} else {
			safe.setMod(0.0);
			WeightedRandomChestContent.generateChestContents(rand, ItemPool.getPool(ItemPoolsSingle.POOL_VAULT_UNBREAKABLE), safe, rand.nextInt(2) + 1);
		}
		safe.setPins(rand.nextInt(999) + 1);
		safe.lock();
        return true;
	}

	private void generateNether(World world, Random rand, int i, int j) {
		if(WorldConfig.netherOre) {
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.netherUraniumuSpawn, 6, 0, 127, ModBlocks.ore_nether_uranium, Blocks.netherrack);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.netherTungstenSpawn, 10, 0, 127, ModBlocks.ore_nether_tungsten, Blocks.netherrack);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.netherSulfurSpawn, 12, 0, 127, ModBlocks.ore_nether_sulfur, Blocks.netherrack);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.netherPhosphorusSpawn, 6, 0, 127, ModBlocks.ore_nether_fire, Blocks.netherrack);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.netherCoalSpawn, 32, 16, 96, ModBlocks.ore_nether_coal, Blocks.netherrack);
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.netherCobaltSpawn, 6, 100, 26, ModBlocks.ore_nether_cobalt, Blocks.netherrack);

			if(GeneralConfig.enablePlutoniumOre)
				DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.netherPlutoniumSpawn, 4, 0, 127, ModBlocks.ore_nether_plutonium, Blocks.netherrack);

			if(WorldConfig.netherBedrockOreOneInChunks > 0 && !BedrockOre.weightedOresNether.isEmpty()
				&& rand.nextInt(WorldConfig.netherBedrockOreOneInChunks) == 0) {
				@SuppressWarnings("unchecked")
				WeightedRandomGeneric<BedrockOreDefinition> item = (WeightedRandomGeneric<BedrockOreDefinition>) WeightedRandom.getRandomItem(rand, BedrockOre.weightedOresNether);
				BedrockOreDefinition def = item.get();
				int randPosX = i + rand.nextInt(2) + 11;
				int randPosZ = j + rand.nextInt(2) + 11;
				BedrockOre.generate(world, randPosX, randPosZ, def.stack, def.acid, def.color, def.tier, ModBlocks.stone_depth_nether);
			}

			DepthDeposit.generateConditionNether(world, i, 0, 3, j, 7, 0.6D, ModBlocks.ore_depth_nether_neodymium, rand, 16);
			DepthDeposit.generateConditionNether(world, i, 125, 3, j, 7, 0.6D, ModBlocks.ore_depth_nether_neodymium, rand, 16);
		}

		for(int k = 0; k < WorldConfig.smolderingNetherrackAttempts; k++){
			int x = i + rand.nextInt(16);
			int z = j + rand.nextInt(16);
			int d = 16 + rand.nextInt(96);

			for(int y = d - 5; y <= d; y++)
			if(world.getBlock(x, y + 1, z) == Blocks.air && world.getBlock(x, y, z) == Blocks.netherrack)
				world.setBlock(x, y, z, ModBlocks.ore_nether_smoldering);
		}

		for(int k = 0; k < WorldConfig.netherGeyserAttempts; k++){
			int x = i + rand.nextInt(16);
			int z = j + rand.nextInt(16);
			int d = 16 + rand.nextInt(96);

			for(int y = d - 5; y <= d; y++)
			if(world.getBlock(x, y + 1, z) == Blocks.air && world.getBlock(x, y, z) == Blocks.netherrack)
				world.setBlock(x, y, z, ModBlocks.geysir_nether);
		}
	}

	private void generateEnd(World world, Random rand, int i, int j) {
		if(WorldConfig.endOre) {
			DungeonToolbox.generateOre(world, rand, i, j, WorldConfig.endTikiteSpawn, 6, 0, 127, ModBlocks.ore_tikite, Blocks.end_stone);
		}
	}
}
