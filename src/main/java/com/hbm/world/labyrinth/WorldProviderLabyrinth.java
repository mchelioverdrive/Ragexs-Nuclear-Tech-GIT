package com.hbm.world.labyrinth;

import com.hbm.config.MythologyConfig;
import com.hbm.world.gen.MinotaurLabyrinth;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;

public final class WorldProviderLabyrinth extends WorldProvider {
    public static LabyrinthMarker marker;
    private LabyrinthLayout layout;

    public static void register() {
        int id = MythologyConfig.labyrinthDimension;
        if(DimensionManager.isDimensionRegistered(id) || !DimensionManager.registerProviderType(id, WorldProviderLabyrinth.class, false))
            throw new IllegalStateException("Minotaur Labyrinth dimension ID " + id
                    + " is occupied. Set entities.mythology.minotaur.dimensionID to an unused ID.");
        DimensionManager.registerDimension(id, id);
        marker = new LabyrinthMarker();
        GameRegistry.registerBlock(marker, null, "labyrinth_marker");
        MinotaurLabyrinth.registerWand();

        LabyrinthJourney journey = new LabyrinthJourney();
        MinecraftForge.EVENT_BUS.register(journey);
        FMLCommonHandler.instance().bus().register(journey);
        FMLCommonHandler.instance().bus().register(new LabyrinthLairs.Events());
    }

    static boolean inside(World world) { return world.provider instanceof WorldProviderLabyrinth; }
    static LabyrinthLayout layout(World world) { return ((WorldProviderLabyrinth) world.provider).layout; }

    @Override protected void registerWorldChunkManager() {
        worldChunkMgr = new WorldChunkManagerHell(BiomeGenBase.plains, 0);
        hasNoSky = true;
        layout = new LabyrinthLayout(worldObj.getSeed());
        setAllowedSpawnTypes(false, false);
    }

    @Override public IChunkProvider createChunkGenerator() { return new LabyrinthTerrain(worldObj, layout); }
    @Override public String getDimensionName() { return "Minotaur Labyrinth"; }
    @Override public String getSaveFolder() { return "DIM_RNT_Labyrinth"; }
    @Override public boolean isSurfaceWorld() { return false; }
    @Override public boolean canRespawnHere() { return false; }
    @Override public int getRespawnDimension(EntityPlayerMP player) { return dimensionId; }
    @Override public ChunkCoordinates getSpawnPoint() {
        return new ChunkCoordinates(LabyrinthLayout.CENTER, LabyrinthLayout.EDGE_FLOOR + 1, LabyrinthLayout.CENTER);
    }
    @Override public ChunkCoordinates getRandomizedSpawnPoint() { return getSpawnPoint(); }
    @Override public boolean canDoRainSnowIce(Chunk chunk) { return false; }
    @Override public boolean canDoLightning(Chunk chunk) { return false; }
    @Override public void updateWeather() { }

    @Override protected void generateLightBrightnessTable() {
        for(int i = 0; i < 16; i++) {
            float dark = 1 - i / 15F;
            lightBrightnessTable[i] = 0.10F + 0.90F * (1 - dark) / (1 + 3 * dark);
        }
    }
}
