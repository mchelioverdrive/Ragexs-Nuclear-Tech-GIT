package com.hbm.world.gen.structure;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.function.Predicate;

import com.hbm.config.StructureConfig;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.lib.RefStrings;
import com.hbm.world.gen.NBTStructure;
import com.hbm.world.gen.NBTStructure.Definition;
import com.hbm.world.gen.NBTStructure.HeightStrategy;
import com.hbm.world.squirrelstapler.StaplerWorldType;

import cpw.mods.fml.common.IWorldGenerator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

/** One possible NBT site per region. All six sites share the same footprint reservation grid. */
public final class OverworldSiteGenerator implements IWorldGenerator {
    private static final int REGION = 8;
    private static final Predicate<BiomeGenBase> DESERT = biome ->
        BiomeDictionary.isBiomeOfType(biome, Type.SANDY) && biome.temperature >= 1.5F && biome.heightVariation <= 0.25F;
    private static final Predicate<BiomeGenBase> OPEN = biome ->
        biome.heightVariation <= 0.25F && (BiomeDictionary.isBiomeOfType(biome, Type.PLAINS)
            || BiomeDictionary.isBiomeOfType(biome, Type.SAVANNA));
    private static final Predicate<BiomeGenBase> WOODED = biome ->
        biome.heightVariation <= 0.35F && BiomeDictionary.isBiomeOfType(biome, Type.FOREST);

    private static final Site[] sites = {
        new Site(Feature.GREAT_PYRAMIDS, "great-pyramids", DESERT),
        new Site(Feature.TAX_ADMINISTRATION, "tax-administration", OPEN),
        new Site(Feature.DESERT_RESEARCH_SITE, "desert-research-site", DESERT.or(biome -> OPEN.test(biome) && biome.rainfall <= 0.2F)),
        new Site(Feature.RESIDENTIAL_SUBURBS, "residential-suburbs", OPEN),
        new Site(Feature.INDUSTRIAL_STORAGE, "industrial-storage", OPEN.or(DESERT)),
        new Site(Feature.UNDERGROUND_RESEARCH, "underground-research", WOODED.or(OPEN))
    };
    private final Map<World, SiteMap> worlds = new WeakHashMap<>();

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator, IChunkProvider chunks) {
        if(world.isRemote || world.provider.dimensionId != 0 || StaplerWorldType.suppressStructures(world)
            || !StructureConfig.allowedByMapFlag(world, StructureConfig.enableStructures)) return;
        for(Site site : sites) {
            if(site.feature.enabled(world)) {
                worlds.computeIfAbsent(world, ignored -> new SiteMap()).populate(world, chunks, random, chunkX, chunkZ);
                return;
            }
        }
    }

    static void registerWands() {
        for(Site site : sites) StructureWands.add(site.feature,
            (player, world, random, x, y, z) -> site.definition.force(world, x, y, z));
    }

    private static final class Site {
        final Feature feature;
        final Predicate<BiomeGenBase> biome;
        final Definition definition;

        Site(Feature feature, String name, Predicate<BiomeGenBase> biome) {
            this.feature = feature;
            this.biome = biome;
            String layout = feature == Feature.GREAT_PYRAMIDS || feature == Feature.RESIDENTIAL_SUBURBS ? name + "-v2" : name;
            definition = new Definition("RTMSite/" + name, new ResourceLocation(RefStrings.MODID, "structures/sites/" + layout + ".nbt"),
                0, 1, 8, 8, HeightStrategy.GRADED_SURFACE, 0, biome, null, feature);
        }
    }

    private final class SiteMap extends MapGenStructure {
        private int populationX, populationZ;
        private Site selected;

        SiteMap() { range = 4; }

        @Override public String func_143025_a() { return "RTMOverworldSites"; }

        void populate(World world, IChunkProvider chunks, Random random, int chunkX, int chunkZ) {
            populationX = chunkX;
            populationZ = chunkZ;
            try {
                func_151539_a(chunks, world, chunkX, chunkZ, null);
                generateStructuresInChunk(world, random, chunkX, chunkZ);
            } finally {
                worldObj = null;
            }
        }

        @Override
        protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
            int regionX = Math.floorDiv(chunkX, REGION), regionZ = Math.floorDiv(chunkZ, REGION);
            long seed = worldObj.getSeed() ^ (341873128712L * regionX + 132897987541L * regionZ + 734827125L);
            Random choice = new Random(seed);
            // Leave margin for the full template and its offset population windows.
            if(chunkX != regionX * REGION + 2 + choice.nextInt(REGION - 4)
                || chunkZ != regionZ * REGION + 2 + choice.nextInt(REGION - 4)) return false;
            int x = (chunkX << 4) + 8, z = (chunkZ << 4) + 8;
            if(Math.abs(x) >= 29999968 || Math.abs(z) >= 29999968) return false;
            BiomeGenBase center = worldObj.getWorldChunkManager().getBiomeGenAt(x, z);
            Site winner = null;
            long best = Long.MAX_VALUE;
            for(Site site : sites) {
                Random siteChoice = new Random(seed ^ (site.feature.ordinal() * 0x9E3779B97F4A7C15L));
                if(!site.feature.roll(worldObj, siteChoice, chunkX, chunkZ, site.feature.frequency())
                    || !site.biome.test(center) || !site.feature.acceptsBiome(center)
                    || !footprintFits(site, x, z)) continue;
                int width = site.definition.width(), length = site.definition.length();
                StructureBoundingBox bounds = new StructureBoundingBox(
                    x - width / 2, z - length / 2, x - width / 2 + width - 1, z - length / 2 + length - 1);
                if(!StructureSiteTerrain.available(worldObj, bounds, site.feature)) continue;
                long priority = siteChoice.nextLong();
                if(winner == null || priority < best) {
                    winner = site;
                    best = priority;
                }
            }
            if(winner == null) return false;
            int width = winner.definition.width(), length = winner.definition.length();
            // Vanilla's population window begins eight blocks into the population chunk.
            int minX = (x - width / 2 - 8) >> 4, maxX = (x - width / 2 + width - 1 - 8) >> 4;
            int minZ = (z - length / 2 - 8) >> 4, maxZ = (z - length / 2 + length - 1 - 8) >> 4;
            if(populationX < minX || populationX > maxX || populationZ < minZ || populationZ > maxZ
                || !StructurePopulation.untouchedWindows(worldObj, minX, minZ, maxX, maxZ, populationX, populationZ)) return false;
            selected = winner;
            return true;
        }

        private boolean footprintFits(Site site, int x, int z) {
            int width = site.definition.width(), length = site.definition.length();
            for(int dz = 0; dz < length; dz += 4) for(int dx = 0; dx < width; dx += 4) {
                BiomeGenBase biome = worldObj.getWorldChunkManager().getBiomeGenAt(x - width / 2 + dx, z - length / 2 + dz);
                if(StructureSiteTerrain.isOcean(biome) || !site.biome.test(biome) || !site.feature.acceptsBiome(biome)) return false;
            }
            return true;
        }

        @Override protected StructureStart getStructureStart(int chunkX, int chunkZ) {
            return new NBTStructure.Start(selected.definition, chunkX, chunkZ);
        }
    }
}
