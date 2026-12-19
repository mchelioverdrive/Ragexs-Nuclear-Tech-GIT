package com.hbm.world.gen;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

import com.hbm.config.StructureConfig;
import com.hbm.world.squirrelstapler.StaplerWorldType;

import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import net.minecraftforge.event.terraingen.InitMapGenEvent.EventType;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.terraingen.TerrainGen;
import net.minecraftforge.event.world.WorldEvent;

public class NTMWorldGenerator implements IWorldGenerator {
    private final Map<World, Population> worlds = new WeakHashMap<>();

    @SubscribeEvent
    public void onUnload(WorldEvent.Unload event) {
        worlds.remove(event.world);
    }

    @SubscribeEvent
    public void generateStructures(PopulateChunkEvent.Post event) {
        if(!enabled(event.world)) return;
        Population state = state(event.world);
        // A provider can dispatch the event without running Forge's IWorldGenerator list.
        if(state.populated.size() >= 256) state.populated.remove(state.populated.iterator().next());
        state.populated.add(ChunkCoordIntPair.chunkXZ2Int(event.chunkX, event.chunkZ));
        generateOverworldStructures(event.world, event.chunkProvider, event.chunkX, event.chunkZ);
    }

    @Override
    public void generate(Random ignored, int chunkX, int chunkZ, World world, IChunkProvider generator, IChunkProvider chunks) {
        if(!enabled(world)) return;
        Population state = state(world);
        if(!state.populated.remove(ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ)))
            generateOverworldStructures(world, generator, chunkX, chunkZ);
    }

    private static boolean enabled(World world) {
        return !world.isRemote && world.provider.dimensionId == 0 && !StaplerWorldType.suppressStructures(world)
            && StructureConfig.allowedByMapFlag(world, StructureConfig.enableStructures)
            && StructureConfig.structureMaxChunks > StructureConfig.structureMinChunks
            && MapGenNTMFeatures.hasAny(world);
    }

    protected void generateOverworldStructures(World world, IChunkProvider chunkProvider, int chunkX, int chunkZ) {
        if(!enabled(world)) return;
        Random random = new Random(world.getSeed());
        long xSalt = random.nextLong() / 2L * 2L + 1L;
        long zSalt = random.nextLong() / 2L * 2L + 1L;
        random.setSeed((long) chunkX * xSalt + (long) chunkZ * zSalt ^ world.getSeed());
        state(world).generator.populate(chunkProvider, world, random, chunkX, chunkZ);
    }

    private Population state(World world) {
        return worlds.computeIfAbsent(world, ignored -> new Population());
    }

    private static final class Population {
        final MapGenNTMFeatures generator = (MapGenNTMFeatures) TerrainGen.getModdedMapGen(new MapGenNTMFeatures(), EventType.CUSTOM);
        final Set<Long> populated = new LinkedHashSet<>();
    }

    public static boolean isBiomeOfTypes(BiomeGenBase biome, Type... types) {
        for(Type type : types) if(!BiomeDictionary.isBiomeOfType(biome, type)) return false;
        return true;
    }

    public static boolean doesBiomeHaveTypes(BiomeGenBase biome, Type... types) {
        for(Type type : types) if(BiomeDictionary.isBiomeOfType(biome, type)) return true;
        return false;
    }
}
