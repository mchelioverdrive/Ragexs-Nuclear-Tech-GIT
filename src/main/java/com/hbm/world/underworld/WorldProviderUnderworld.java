package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStaticLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.DimensionManager;

public final class WorldProviderUnderworld extends WorldProvider {
    static Block riverWater;
    UnderworldFerry ferry;

    public static void register() {
        int id = UnderworldConfig.dimension;
        if(DimensionManager.isDimensionRegistered(id) || !DimensionManager.registerProviderType(id, WorldProviderUnderworld.class, false))
            throw new IllegalStateException("Underworld dimension ID " + id + " is occupied. Set underworld.dimensionID to an unused ID.");
        DimensionManager.registerDimension(id, id);
        riverWater = new RiverWater().setBlockName("underworld_water");
        GameRegistry.registerBlock(riverWater, null, "underworld_water");
    }

    @Override protected void registerWorldChunkManager() {
        worldChunkMgr = new WorldChunkManagerHell(BiomeGenBase.hell, 0);
        hasNoSky = true;
    }

    @Override public IChunkProvider createChunkGenerator() { return new UnderworldTerrain(worldObj); }
    @Override public String getDimensionName() { return "Greek Underworld"; }
    @Override public String getSaveFolder() { return "DIM_RNT_Underworld"; }
    @Override public boolean isSurfaceWorld() { return false; }
    @Override public boolean canRespawnHere() { return false; }
    @Override public int getRespawnDimension(EntityPlayerMP player) { return dimensionId; }
    @Override public boolean isDaytime() { return false; }
    @Override public float calculateCelestialAngle(long time, float partial) { return 0.5F; }
    @Override public boolean canDoRainSnowIce(Chunk chunk) { return false; }
    @Override public boolean canDoLightning(Chunk chunk) { return false; }
    @Override public void updateWeather() { }
    @Override public ChunkCoordinates getSpawnPoint() {
        return new ChunkCoordinates(UnderworldTerrain.ARRIVAL_X, UnderworldTerrain.SHORE_Y, UnderworldTerrain.ROUTE_Z);
    }
    @Override public ChunkCoordinates getRandomizedSpawnPoint() { return getSpawnPoint(); }

    @Override protected void generateLightBrightnessTable() {
        for(int i = 0; i < 16; ++i) {
            float darkness = 1 - i / 15F;
            lightBrightnessTable[i] = 0.12F + 0.88F * (1 - darkness) / (1 + 3 * darkness);
        }
    }

    @SideOnly(Side.CLIENT)
    @Override public Vec3 getFogColor(float time, float partial) {
        return Vec3.createVectorHelper(0.081, 0.086, 0.105);
    }

    private static final class RiverWater extends BlockStaticLiquid {
        private RiverWater() { super(Material.water); setHardness(100F); setLightOpacity(3); }
        @Override public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) { }
        @SideOnly(Side.CLIENT)
        @Override public void registerBlockIcons(IIconRegister registry) { }
        @SideOnly(Side.CLIENT)
        @Override public IIcon getIcon(int side, int meta) { return Blocks.water.getIcon(side, meta); }
        @SideOnly(Side.CLIENT)
        @Override public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
            return UnderworldTerrain.Region.at(x, z) == UnderworldTerrain.Region.STYX ? 0x404458 : 0x304C50;
        }
    }
}
