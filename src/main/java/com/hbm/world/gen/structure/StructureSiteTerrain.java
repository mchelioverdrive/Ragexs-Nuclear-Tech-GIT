package com.hbm.world.gen.structure;

import com.hbm.config.StructureConfig.Feature;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenOcean;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.gen.ChunkProviderFlat;
import net.minecraft.world.gen.ChunkProviderGenerate;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.common.BiomeDictionary;

/** Surveys foundations before a structure writes its first population slice. */
public final class StructureSiteTerrain {
    private StructureSiteTerrain() { }

    /** First block above dry footing, or -1 for liquid or missing footing. */
    public static int drySurface(Chunk chunk, int x, int z) {
        int lx = x & 15, lz = z & 15;
        for(int y = Math.min(chunk.getHeightValue(lx, lz), 255); y >= 0; y--) {
            Block block = chunk.getBlock(lx, y, lz);
            Material material = block.getMaterial();
            if(material.isLiquid()) return -1;
            if(material == Material.ice && y > 0 && chunk.getBlock(lx, y - 1, lz).getMaterial().isLiquid()) return -1;
            if(material.blocksMovement() && material != Material.leaves && block != Blocks.cactus
                    && !block.isWood(chunk.worldObj, x, y, z) && !block.isLeaves(chunk.worldObj, x, y, z)) return y + 1;
        }
        return -1;
    }

    public static int drySurface(World world, int x, int z) {
        Chunk chunk = terrain(world, x >> 4, z >> 4);
        return chunk == null ? -1 : drySurface(chunk, x, z);
    }

    public static int dryAverage(World world, StructureBoundingBox footprint) {
        return survey(world, footprint, -1, 0);
    }

    public static boolean isOcean(BiomeGenBase biome) {
        return biome instanceof BiomeGenOcean || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.OCEAN);
    }

    public static int landSurface(Chunk chunk, int x, int z) {
        if(isOcean(chunk.getBiomeGenForWorldCoords(x & 15, z & 15, chunk.worldObj.getWorldChunkManager()))) return -1;
        int surface = drySurface(chunk, x, z);
        if(surface < 4) return -1;
        int support = 0;
        // Reject thin ledges and floating caps while allowing small cavities under sound ground.
        for(int y = surface - 1; y >= Math.max(1, surface - 8); y--) {
            Block block = chunk.getBlock(x & 15, y, z & 15);
            if(block.getMaterial().blocksMovement() && block.getMaterial() != Material.leaves) support++;
        }
        return support >= Math.min(5, surface - 1) ? surface : -1;
    }

    public static int landSurface(World world, int x, int z) {
        Chunk chunk = terrain(world, x >> 4, z >> 4);
        return chunk == null ? -1 : landSurface(chunk, x, z);
    }

    public static int landAverage(World world, StructureBoundingBox footprint, int maximumRise, int minimumY) {
        return survey(world, footprint, -1, minimumY, maximumRise);
    }

    /** Share the settlement footprint index with structures placed by vanilla population windows. */
    static final int REPEAT_DISTANCE = 128;

    public static boolean reserveLand(World world, StructureBoundingBox footprint, Feature feature) {
        return SettlementData.get(world).reserveFootprint(footprint, feature.name(), 1);
    }

    public static boolean available(World world, StructureBoundingBox footprint, Feature feature) {
        return SettlementData.get(world).available(footprint, feature);
    }

    public static boolean hasReservation(World world, StructureBoundingBox footprint, Feature feature) {
        return SettlementData.get(world).hasFootprint(footprint, feature.name());
    }

    static void recordManual(World world, StructureBoundingBox footprint, Feature feature) {
        SettlementData.get(world).recordManual(footprint, feature);
    }

    static boolean isManual(World world, StructureBoundingBox footprint, Feature feature) {
        return SettlementData.get(world).isManual(footprint, feature);
    }

    public static boolean firstSuccessfulSlice(World world, StructureBoundingBox footprint, Feature feature) {
        return SettlementData.get(world).firstSuccessfulSlice(footprint, feature.name());
    }

    static String category(String feature) {
        switch(feature) {
        case "TOMB": case "GREAT_PYRAMIDS": case "MASSIVE_PYRAMID": return "pyramids";
        case "RADIO": case "ANTENNA": case "RELAY": case "SATELLITE": return "communications";
        case "ATOM": case "BARREL": case "FACTORY": case "INDUSTRIAL_STORAGE": case "MEAT_PROCESSING_FACILITY": return "industrial";
        case "LAB_1": case "LAB_2": case "DESERT_RESEARCH_SITE": case "UNDERGROUND_RESEARCH": return "research";
        case "RUIN_1": case "RUIN_2": case "RUIN_3": case "RUIN_4": return "ruins";
        case "DESERT_HOUSE_1": case "DESERT_HOUSE_2": case "RURAL_HOUSE": case "RESIDENTIAL_SUBURBS": case "HOUSE": return "housing";
        case "OFFICE": case "CORNER_OFFICE": case "TAX_ADMINISTRATION": return "offices";
        case "LAND_OIL_WELL": case "OFFSHORE_OIL_RIG": return "oil";
        case "MINING_OUTPOST": case "SURVEY_WRECK": case "RESEARCH_RUIN": case "EXCAVATION": return "sirocco sites";
        case "STAPLER_BLIND": case "STAPLER_POST": case "STAPLER_CAIRN": return "forest landmarks";
        default: return "";
        }
    }

    public static long windowBit(StructureBoundingBox footprint, StructureBoundingBox window) {
        int x = ((window.minX - 8) >> 4) - ((footprint.minX - 8) >> 4);
        int z = ((window.minZ - 8) >> 4) - ((footprint.minZ - 8) >> 4);
        if(x < 0 || x >= 8 || z < 0 || z >= 8) return 0;
        return 1L << (z * 8 + x);
    }

    public static boolean supports(World world, StructureBoundingBox footprint, int minimumY) {
        return survey(world, footprint, -1, minimumY) >= 0;
    }

    public static boolean openWater(World world, StructureBoundingBox footprint, int waterY) {
        return survey(world, footprint, waterY, 0) >= 0;
    }

    private static int survey(World world, StructureBoundingBox footprint, int waterY, int minimumY) {
        return survey(world, footprint, waterY, minimumY, -1);
    }

    private static int survey(World world, StructureBoundingBox footprint, int waterY, int minimumY, int maximumRise) {
        int total = 0;
        int columns = 0;
        int low = 256, high = 0;
        for(int cx = footprint.minX >> 4; cx <= footprint.maxX >> 4; cx++) {
            for(int cz = footprint.minZ >> 4; cz <= footprint.maxZ >> 4; cz++) {
                Chunk chunk = terrain(world, cx, cz);
                if(chunk == null) return -1;
                int firstX = Math.max(footprint.minX, cx << 4), lastX = Math.min(footprint.maxX, (cx << 4) + 15);
                int firstZ = Math.max(footprint.minZ, cz << 4), lastZ = Math.min(footprint.maxZ, (cz << 4) + 15);
                for(int x = firstX; x <= lastX; x++) {
                    for(int z = firstZ; z <= lastZ; z++) {
                        int y = maximumRise >= 0 ? landSurface(chunk, x, z)
                            : waterY < 0 ? drySurface(chunk, x, z) : waterSurface(chunk, x & 15, z & 15, waterY);
                        if(y < minimumY) return -1;
                        low = Math.min(low, y);
                        high = Math.max(high, y);
                        if(maximumRise >= 0 && high - low > maximumRise) return -1;
                        total += y;
                        columns++;
                    }
                }
            }
        }
        return columns == 0 ? -1 : total / columns;
    }

    private static int waterSurface(Chunk chunk, int x, int z, int waterY) {
        Block cover = chunk.getBlock(x, waterY + 1, z);
        if(cover.getMaterial().blocksMovement() && cover != Blocks.ice) return -1;
        Block water = chunk.getBlock(x, waterY, z);
        if(water == Blocks.ice && chunk.getBlock(x, waterY - 1, z).getMaterial() == Material.water) return waterY;
        return water.getMaterial() == Material.water && chunk.getBlock(x, waterY - 3, z).getMaterial() == Material.water
            ? waterY : -1;
    }

    private static Chunk terrain(World world, int x, int z) {
        IChunkProvider chunks = world.getChunkProvider();
        if(chunks == null) return null;
        if(chunks.chunkExists(x, z)) return chunks.provideChunk(x, z);
        if(!(chunks instanceof ChunkProviderServer)) return null;
        ChunkProviderServer server = (ChunkProviderServer) chunks;
        if(!(server.currentChunkLoader instanceof AnvilChunkLoader)
                || ((AnvilChunkLoader) server.currentChunkLoader).chunkExists(world, x, z)) return null;
        IChunkProvider generator = server.currentChunkProvider;
        // Ask vanilla for base terrain only. Do not install or populate the preview chunk.
        if(generator != null && (generator.getClass() == ChunkProviderGenerate.class || generator.getClass() == ChunkProviderFlat.class))
            return generator.provideChunk(x, z);
        return null;
    }
}
