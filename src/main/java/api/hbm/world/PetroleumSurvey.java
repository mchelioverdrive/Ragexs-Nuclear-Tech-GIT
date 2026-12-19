package api.hbm.world;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

import com.hbm.blocks.ModBlocks;
import com.hbm.world.WorldUtil;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/** Read-only petroleum survey for map integrations. Call on the owning server thread. */
public final class PetroleumSurvey {
    private static final int CACHE_SIZE = 256;
    private static final long FRESH_TICKS = 100;
    private static final Map<WorldServer, Map<Long, Snapshot>> WORLDS = new WeakHashMap<>();

    private PetroleumSurvey() { }

    /** Counts blocks and drillable bedrock columns in the queried biome within one chunk.
     * A null result means no terrain observation is available. */
    public static Estimate estimate(WorldServer world, int blockX, int blockZ) {
        long key = ChunkCoordIntPair.chunkXZ2Int(blockX >> 4, blockZ >> 4);
        Object provider = world.theChunkProviderServer;
        CubicTerrain cubic = CUBIC_TERRAIN.get(provider.getClass());
        Chunk chunk = cubic == CubicTerrain.VANILLA
            ? (Chunk) world.theChunkProviderServer.loadedChunkHashMap.getValueByKey(key)
            : cubic.loadedColumn(provider, blockX >> 4, blockZ >> 4);
        Map<Long, Snapshot> cache = WORLDS.computeIfAbsent(world, ignored -> new LinkedHashMap<Long, Snapshot>(32, .75F, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Long, Snapshot> eldest) {
                return size() > CACHE_SIZE;
            }
        });
        Snapshot snapshot = cache.get(key);
        boolean loaded = chunk != null && !chunk.isEmpty();
        long tick = world.getTotalWorldTime();
        if (loaded && (snapshot == null || snapshot.chunk.get() != chunk || tick < snapshot.tick || tick - snapshot.tick >= FRESH_TICKS)) {
            ExtendedBlockStorage[] sections = cubic == CubicTerrain.VANILLA ? chunk.getBlockStorageArray() : cubic.loadedSections(chunk);
            if (sections == null) return null;
            snapshot = new Snapshot(chunk, tick, sections);
            cache.put(key, snapshot);
        }
        if (snapshot == null) return null;
        int biome = snapshot.biomes[(blockZ & 15) * 16 + (blockX & 15)];
        if (biome < 0) return null;
        int[] counts = snapshot.counts.get(biome);
        return new Estimate(biome, counts[0], counts[1], counts[2], counts[3], !loaded);
    }

    public static final class Estimate {
        public final int biome, oil, oilSand, gas, bedrockColumns;
        public final boolean historical;

        public Estimate(int biome, int oil, int oilSand, int gas, int bedrockColumns, boolean historical) {
            this.biome = biome;
            this.oil = oil;
            this.oilSand = oilSand;
            this.gas = gas;
            this.bedrockColumns = bedrockColumns;
            this.historical = historical;
        }
    }

    private static final class Snapshot {
        final WeakReference<Chunk> chunk;
        final long tick;
        final int[] biomes = new int[256];
        final Map<Integer, int[]> counts = new HashMap<>();

        Snapshot(Chunk chunk, long tick, ExtendedBlockStorage[] sections) {
            this.chunk = new WeakReference<>(chunk);
            this.tick = tick;
            WorldUtil.BiomeAccess biomes = new WorldUtil.BiomeAccess(chunk);
            for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BiomeGenBase biome = biomes.getStored(x, z);
                this.biomes[z * 16 + x] = biome == null ? -1 : biome.biomeID;
                if (biome == null) continue;
                int[] tally = counts.computeIfAbsent(biome.biomeID, ignored -> new int[4]);
                boolean bedrock = false;
                for (ExtendedBlockStorage section : sections) {
                    if (section == null || section.isEmpty()) continue;
                    for (int y = 0; y < 16; y++) {
                        Block block = section.getBlockByExtId(x, y, z);
                        if (block == ModBlocks.ore_oil) tally[0]++;
                        else if (block == ModBlocks.ore_oil_sand) tally[1]++;
                        else if (block == ModBlocks.ore_gas) tally[2]++;
                        else if (block == Blocks.bedrock) bedrock = true;
                    }
                }
                if (bedrock) tally[3]++;
            }
        }
    }

    private static final ClassValue<CubicTerrain> CUBIC_TERRAIN = new ClassValue<CubicTerrain>() {
        @Override protected CubicTerrain computeValue(Class<?> provider) {
            try {
                Method column = provider.getMethod("getLoadedColumn", int.class, int.class);
                ClassLoader loader = provider.getClassLoader();
                Method cubes = Class.forName("com.cardinalstar.cubicchunks.api.IColumn", false, loader).getMethod("getLoadedCubes");
                Method storage = Class.forName("com.cardinalstar.cubicchunks.api.ICube", false, loader).getMethod("getStorage");
                return new CubicTerrain(column, cubes, storage);
            } catch (ReflectiveOperationException | LinkageError | SecurityException unavailable) {
                return CubicTerrain.VANILLA;
            }
        }
    };

    /** XenoFactions' native Earth worlds store blocks in CubicChunks' loaded cubes. */
    private static final class CubicTerrain {
        static final CubicTerrain VANILLA = new CubicTerrain(null, null, null);
        final Method column, cubes, storage;

        CubicTerrain(Method column, Method cubes, Method storage) {
            this.column = column;
            this.cubes = cubes;
            this.storage = storage;
        }

        Chunk loadedColumn(Object provider, int x, int z) {
            try {
                return (Chunk) column.invoke(provider, x, z);
            } catch (ReflectiveOperationException | IllegalArgumentException unavailable) {
                return null;
            }
        }

        ExtendedBlockStorage[] loadedSections(Chunk chunk) {
            try {
                ArrayList<ExtendedBlockStorage> sections = new ArrayList<>();
                for (Object cube : (Iterable<?>) cubes.invoke(chunk)) {
                    ExtendedBlockStorage section = (ExtendedBlockStorage) storage.invoke(cube);
                    if (section != null && !section.isEmpty()) sections.add(section);
                }
                return sections.toArray(new ExtendedBlockStorage[0]);
            } catch (ReflectiveOperationException | IllegalArgumentException unavailable) {
                return null;
            }
        }
    }
}
