package com.hbm.world.gen.structure;

import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.hbm.blocks.ModBlocks;
import com.hbm.config.StructureConfig;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.config.WorldConfig;
import com.hbm.world.dungeon.AncientTomb;
import com.hbm.world.dungeon.AncientTombV1;
import com.hbm.world.dungeon.Antenna;
import com.hbm.world.dungeon.ArcticVault;
import com.hbm.world.dungeon.Barrel;
import com.hbm.world.dungeon.DesertAtom001;
import com.hbm.world.dungeon.Factory;
import com.hbm.world.dungeon.LibraryDungeon;
import com.hbm.world.dungeon.Radio01;
import com.hbm.world.dungeon.Relay;
import com.hbm.world.dungeon.Satellite;
import com.hbm.world.generator.CellularDungeonFactory;
import com.hbm.world.generator.JungleDungeon;

import cpw.mods.fml.common.IWorldGenerator;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

/** Persistent starts for the Java-built structures that predate NBTStructure. */
public class LegacyStructureGenerator implements IWorldGenerator {

	public enum Kind {
		RADIO(-1, 10, 0, 25), ANTENNA(0, 2, 0, 2), ATOM(0, 40, 0, 33),
		LIBRARY(0, 8, 0, 10), RELAY(0, 11, 0, 15), SATELLITE(0, 24, 0, 30),
		FACTORY(0, 19, 0, 29), BARREL(0, 4, 0, 6), VAULT(-5, 5, -5, 5),
		TOMB(-AncientTomb.RADIUS, AncientTomb.RADIUS, -AncientTomb.RADIUS, AncientTomb.REACH), JUNGLE(-62, 38, -62, 38);

		final int minX, maxX, minZ, maxZ;
		final Feature feature = Feature.valueOf(name());
		Kind(int minX, int maxX, int minZ, int maxZ) {
			this.minX = minX;
			this.maxX = maxX;
			this.minZ = minZ;
			this.maxZ = maxZ;
		}

		int rarity() {
			switch(this) {
			case RADIO: return WorldConfig.radioStructure;
			case ANTENNA: return WorldConfig.antennaStructure;
			case ATOM: return WorldConfig.atomStructure;
			case LIBRARY: return WorldConfig.dungeonStructure;
			case RELAY: return WorldConfig.relayStructure;
			case SATELLITE: return WorldConfig.satelliteStructure;
			case FACTORY: return WorldConfig.factoryStructure;
			case BARREL: return WorldConfig.barrelStructure;
			case VAULT: return WorldConfig.arcticStructure;
			case TOMB: return WorldConfig.pyramidStructure;
			case JUNGLE: return WorldConfig.jungleStructure;
			default: return 0;
			}
		}

		boolean accepts(BiomeGenBase biome) {
			if(!feature.acceptsBiome(biome) || StructureSiteTerrain.isOcean(biome)) return false;
			if(feature.hasBiomeRestrictions()) return true;
			switch(this) {
			case RADIO: return BiomeDictionary.isBiomeOfType(biome, Type.PLAINS) || BiomeDictionary.isBiomeOfType(biome, Type.SANDY);
			case ANTENNA: return biome.temperature >= 0.4F && biome.rainfall <= 0.6F;
			case ATOM:
			case BARREL: return biome.temperature >= 1.5F && !biome.canSpawnLightningBolt();
			case RELAY:
			case SATELLITE: return biome.temperature >= 0.45F && biome.temperature <= 0.65F
				|| BiomeDictionary.isBiomeOfType(biome, Type.PLAINS) || biome.temperature >= 1.5F && biome.rainfall <= 0.2F;
			case TOMB: return BiomeDictionary.isBiomeOfType(biome, Type.SANDY) && BiomeDictionary.isBiomeOfType(biome, Type.HOT);
			case JUNGLE: return BiomeDictionary.isBiomeOfType(biome, Type.JUNGLE);
            case VAULT: return biome.temperature < 0.2F;
			default: return true;
			}
		}
	}
	private static final Kind[] KINDS = Kind.values();

    static void registerWands() {
        for(Kind kind : KINDS) StructureWands.add(kind.feature, (player, world, random, x, y, z) -> {
            Component component = new Component(kind, x, z, random.nextLong(), y);
            component.groundY = y;
            return component.force(world);
        });
    }

	private LegacyMapGen generator;
	private WeakReference<World> world = new WeakReference<World>(null);

	public static void register() {
		MapGenStructureIO.registerStructure(Start.class, "RTMLegacyStart");
		MapGenStructureIO.func_143031_a(Component.class, "RTMLegacyComponent");
	}

	@Override
	public void generate(Random rand, int chunkX, int chunkZ, World current, IChunkProvider chunkGenerator, IChunkProvider chunkProvider) {
		if(current.provider.dimensionId != 0 || !StructureConfig.allowsLegacySites(current)) return;
		boolean anyEnabled = false;
		for(Kind kind : KINDS) if(kind.rarity() > 0 && kind.feature.enabled(current)) { anyEnabled = true; break; }
		if(!anyEnabled) return;
		if(world.get() != current) {
			generator = new LegacyMapGen();
			world = new WeakReference<World>(current);
		}
		generator.generateStructures(current, rand, chunkProvider, chunkX, chunkZ);
	}

	public static class LegacyMapGen extends MapGenStructure {
		private Component selected;

		LegacyMapGen() { range = 5; }

		void generateStructures(World world, Random rand, IChunkProvider provider, int chunkX, int chunkZ) {
			try {
				func_151539_a(provider, world, chunkX, chunkZ, null);
				generateStructuresInChunk(world, rand, chunkX, chunkZ);
			} finally {
				worldObj = null;
			}
		}

		@Override public String func_143025_a() { return "RTMLegacyStructures"; }

		private static boolean chosen(World world, Kind kind, int chunkX, int chunkZ) {
			int rarity = kind.rarity();
			if(rarity <= 0 || !kind.feature.enabled(world) || !kind.feature.acceptsChunk(world, chunkX, chunkZ)) return false;
			return rarity == 1 || (siteSeed(world, kind, chunkX, chunkZ) & Long.MAX_VALUE) % rarity == 0;
		}

		private static long siteSeed(World world, Kind kind, int chunkX, int chunkZ) {
			long choice = world.getSeed() + (long)chunkX * 341873128712L + (long)chunkZ * 132897987541L + (long)kind.ordinal() * 0x9E3779B97F4A7C15L;
			choice ^= choice >>> 33;
			choice *= 0xff51afd7ed558ccdL;
			return choice ^ (choice >>> 33);
		}

		private static Component candidate(World world, Kind kind, int chunkX, int chunkZ) {
			if(!chosen(world, kind, chunkX, chunkZ)) return null;
			Random position = new Random(siteSeed(world, kind, chunkX, chunkZ) ^ 0x75BD78A94578B9F1L);
			int x = (chunkX << 4) + position.nextInt(16), z = (chunkZ << 4) + position.nextInt(16);
			if(!kind.accepts(world.getWorldChunkManager().getBiomeGenAt(x, z))) return null;
			return new Component(kind, x, z, position.nextLong(), position.nextInt(256));
		}

        @Override
        protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
            selected = null;
            if(!StructureConfig.allowsLegacySites(worldObj)) return false;
            long best = Long.MAX_VALUE;
            for(Kind kind : KINDS) {
                Component candidate = candidate(worldObj, kind, chunkX, chunkZ);
                if(candidate == null || !StructureSiteTerrain.available(worldObj, candidate.getBoundingBox(), kind.feature)) continue;
                long priority = new Random(candidate.seed).nextLong();
                if(selected == null || priority < best) {
                    selected = candidate;
                    best = priority;
                }
            }
            return selected != null;
        }

        @Override
        protected StructureStart getStructureStart(int chunkX, int chunkZ) {
            return new Start(chunkX, chunkZ, selected);
        }
    }

    public static class Start extends StructureStart {
        public Start() { }

        @SuppressWarnings("unchecked")
        Start(int chunkX, int chunkZ, Component selected) {
            super(chunkX, chunkZ);
            components.add(selected);
            updateBoundingBox();
        }

		@Override public boolean isSizeableStructure() { return !components.isEmpty(); }
	}

	public static class Component extends StructureComponent {
		private Kind kind;
		private int anchorX, anchorZ, groundY, libraryY;
		private long seed;
		private boolean heightSet, surveyedFoundation;
		private boolean modernTomb = true;
		private long completedWindows;
		private transient SoftReference<Map<Long, List<RecordingStructureWorld.Placement>>> layout;

		public Component() { }
		Component(Kind kind, int x, int z, long seed, int libraryY) {
			this.kind = kind;
			this.anchorX = x;
			this.anchorZ = z;
			this.seed = seed;
			this.libraryY = libraryY;
			boundingBox = new StructureBoundingBox(x + kind.minX, 0, z + kind.minZ, x + kind.maxX, 255, z + kind.maxZ);
		}

		@Override
		protected void func_143012_a(NBTTagCompound nbt) {
			nbt.setString("kind", kind.name());
			nbt.setInteger("anchorX", anchorX);
			nbt.setInteger("anchorZ", anchorZ);
			nbt.setInteger("groundY", groundY);
			nbt.setInteger("libraryY", libraryY);
			nbt.setLong("seed", seed);
			nbt.setBoolean("heightSet", heightSet);
			nbt.setBoolean("surveyedFoundation", surveyedFoundation);
			nbt.setLong("completedWindows", completedWindows);
			if(kind == Kind.TOMB) nbt.setBoolean("modernTomb", modernTomb);
		}

		@Override
		protected void func_143011_b(NBTTagCompound nbt) {
			kind = Kind.valueOf(nbt.getString("kind"));
			anchorX = nbt.getInteger("anchorX");
			anchorZ = nbt.getInteger("anchorZ");
			groundY = nbt.getInteger("groundY");
			libraryY = nbt.getInteger("libraryY");
			seed = nbt.getLong("seed");
			heightSet = nbt.getBoolean("heightSet");
			surveyedFoundation = nbt.getBoolean("surveyedFoundation");
			completedWindows = nbt.getLong("completedWindows");
			modernTomb = nbt.hasKey("modernTomb") ? nbt.getBoolean("modernTomb") : !heightSet;
		}

		@Override
		public boolean addComponentParts(World world, Random ignored, StructureBoundingBox box) {
			long window = StructureSiteTerrain.windowBit(boundingBox, box);
			if((completedWindows & window) != 0) return true;
			if(kind.rarity() <= 0 || !kind.feature.enabled(world) || !StructureConfig.allowsLegacySites(world)) return true;
			if(!kind.feature.acceptsBiome(world, anchorX, anchorZ)) return true;
			if(!heightSet) survey(world, box);
			if(groundY < 0) return true;
			int anchorY = kind == Kind.LIBRARY ? libraryY : kind == Kind.VAULT ? 16 + new Random(seed).nextInt(32)
				: kind == Kind.JUNGLE ? 20 : groundY;
			if(!kind.feature.acceptsHeight(anchorY) || !kind.feature.acceptsBiome(world, anchorX, anchorZ)) return true;
            Map<Long, List<RecordingStructureWorld.Placement>> blocks = layout == null ? null : layout.get();
            if(blocks == null) {
                blocks = RecordingStructureWorld.partition(record(world, false));
                layout = new SoftReference<>(blocks);
            }
            if(surfaceFoundation()) RecordingStructureWorld.placeSurfaceSlice(world, box, blocks, groundY);
            else RecordingStructureWorld.placeSlice(world, box, blocks);
            completedWindows |= window;
            return true;
        }

        private boolean surfaceFoundation() {
            return surveyedFoundation && kind != Kind.LIBRARY && kind != Kind.VAULT && kind != Kind.JUNGLE;
        }

        private boolean force(World world) {
            surveyedFoundation = true;
            List<RecordingStructureWorld.Placement> blocks = record(world, true);
            if(blocks.isEmpty()) return false;
            StructureBoundingBox bounds = StructureBoundingBox.getNewBoundingBox();
            for(RecordingStructureWorld.Placement block : blocks) bounds.expandTo(
                new StructureBoundingBox(block.x, block.y, block.z, block.x, block.y, block.z));
            if(!StructurePopulation.preparePlacement(world, bounds)) return false;
            if(surfaceFoundation()) {
                Map<Long, List<RecordingStructureWorld.Placement>> slices = RecordingStructureWorld.partition(blocks);
                for(List<RecordingStructureWorld.Placement> slice : slices.values()) {
                    RecordingStructureWorld.Placement first = slice.get(0);
                    int x = ((first.x - 8) & ~15) + 8, z = ((first.z - 8) & ~15) + 8;
                    RecordingStructureWorld.placeSurfaceSlice(world, new StructureBoundingBox(x, 0, z, x + 15, 255, z + 15), slices, groundY);
                }
            } else RecordingStructureWorld.placeSlice(world, bounds, blocks);
            return true;
        }

        private List<RecordingStructureWorld.Placement> record(World world, boolean forced) {
				BiomeGenBase biome = world.getWorldChunkManager().getBiomeGenAt(anchorX, anchorZ);
				// The site survey owns admission. The recorded ground keeps the legacy builders' own probes valid.
				Block top = surveyedFoundation ? Blocks.stone : biome.topBlock == null ? Blocks.grass : biome.topBlock;
				RecordingStructureWorld recording = new RecordingStructureWorld(world, seed, groundY, top, kind == Kind.LIBRARY);
				Random random = new Random(seed);
				switch(kind) {
				case RADIO: new Radio01().generate(recording, random, anchorX, groundY, anchorZ); break;
				case ANTENNA: new Antenna().generate(recording, random, anchorX, groundY, anchorZ); break;
				case ATOM: new DesertAtom001().generate(recording, random, anchorX, groundY, anchorZ); break;
				case LIBRARY: new LibraryDungeon().generate(recording, random, anchorX, libraryY, anchorZ); break;
				case RELAY: new Relay().generate(recording, random, anchorX, groundY, anchorZ); break;
				case SATELLITE: new Satellite().generate(recording, random, anchorX, groundY, anchorZ); break;
				case FACTORY: new Factory().generate(recording, random, anchorX, groundY, anchorZ); break;
				case BARREL: new Barrel().generate(recording, random, anchorX, groundY, anchorZ); break;
				case VAULT:
                    if(forced) new ArcticVault().build(recording, anchorX, groundY, anchorZ);
                    else new ArcticVault().trySpawn(recording, anchorX, 16 + random.nextInt(32), anchorZ);
                    break;
				case TOMB:
					if(modernTomb) new AncientTomb().build(recording, random, anchorX, groundY, anchorZ);
					else new AncientTombV1().build(recording, random, anchorX, groundY, anchorZ);
					break;
				case JUNGLE:
					for(int y = forced ? groundY - 12 : 20, end = y + 8; y <= end; y += 4) {
						JungleDungeon jungle = CellularDungeonFactory.createJungle();
						jungle.generate(recording, anchorX, y, anchorZ, random);
					}
					for(int i = 0; i < 3; i++) recording.setBlock(anchorX, groundY + i, anchorZ, ModBlocks.deco_titanium);
					recording.setBlock(anchorX, groundY + 3, anchorZ, Blocks.redstone_block);
					break;
				}
				recording.runQueuedJobs();
            return recording.snapshot();
        }

		private void survey(World world, StructureBoundingBox window) {
			heightSet = true;
			if(!StructurePopulation.untouchedFootprint(world, boundingBox, window)) {
				groundY = -1;
				return;
			}
			boolean buried = kind == Kind.JUNGLE || kind == Kind.LIBRARY || kind == Kind.VAULT;
			groundY = StructureSiteTerrain.landAverage(world, boundingBox, buried ? 24 : 8,
				kind == Kind.JUNGLE ? 34 : kind == Kind.VAULT ? 50 : 4);
			if(groundY >= 0 && kind == Kind.LIBRARY) {
				int min = Math.max(6, kind.feature.minimumY());
				int max = Math.min(groundY - 9, kind.feature.maximumY());
				if(min > max) groundY = -1;
				else libraryY = min + new Random(seed).nextInt(max - min + 1);
			}
			int y = kind == Kind.LIBRARY ? libraryY : kind == Kind.VAULT ? 16 + new Random(seed).nextInt(32)
				: kind == Kind.JUNGLE ? 20 : groundY;
			if(kind == Kind.TOMB && (groundY < 10 || groundY - 1 + AncientTomb.RADIUS >= world.getActualHeight())) groundY = -1;
			if(groundY >= 0 && (!kind.feature.acceptsHeight(y) || !StructureSiteTerrain.reserveLand(world, boundingBox, kind.feature))) groundY = -1;
			surveyedFoundation = true;
		}
	}
}
