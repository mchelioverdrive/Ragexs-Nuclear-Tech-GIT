package com.hbm.world.underworld;

import com.hbm.blocks.ModBlocks;
import com.hbm.config.UnderworldConfig;
import com.hbm.inventory.fluid.Fluids;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockStaticLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;

import java.util.Random;

public final class WorldProviderUnderworld extends WorldProvider {
    public static Block riverWater, blood, pitch, sewage, mud;
    static Block cavernStone, eternalFire;
    final UnderworldFerry[] ferries = new UnderworldFerry[2];

    public static void register() {
        riverWater = registerTerrainBlock(new RiverWater(), "underworld_water");
        blood = registerTerrainBlock(new StillLiquid(Fluids.BLOOD.getColor()), "underworld_blood");
        pitch = registerTerrainBlock(new StillLiquid(Fluids.BITUMEN.getColor()), "underworld_pitch");
        sewage = registerTerrainBlock(new StillLiquid(Fluids.WASTEFLUID.getColor()), "underworld_sewage");
        cavernStone = registerTerrainBlock(new CavernStone(), "underworld_stone");
        eternalFire = registerTerrainBlock(new EternalFire(), "underworld_fire");
        UnderworldGreed.register();
        mud = ModBlocks.red_mud;
        if(!UnderworldConfig.enabled) return;
        MinecraftForge.EVENT_BUS.register(new UnderworldPassages.Events());
        UnderworldBiomes.register();
        int id = UnderworldConfig.dimension;
        if(DimensionManager.isDimensionRegistered(id) || !DimensionManager.registerProviderType(id, WorldProviderUnderworld.class, false))
            throw new IllegalStateException("Underworld dimension ID " + id + " is occupied. Set underworld.dimensionID to an unused ID.");
        DimensionManager.registerDimension(id, id);
    }

    private static Block registerTerrainBlock(Block block, String name) {
        block.setBlockName(name);
        GameRegistry.registerBlock(block, null, name);
        return block;
    }

    @Override protected void registerWorldChunkManager() {
        worldChunkMgr = new UnderworldBiomes();
        hasNoSky = true;
    }

    @Override public IChunkProvider createChunkGenerator() { return new UnderworldTerrain(worldObj); }
    @Override public String getDimensionName() { return "Underworld"; }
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

    /** Returns false if any section of the mechanism has unloaded. */
    public static boolean setDisGate(World world, boolean open) {
        if(world.isRemote || !(world.provider instanceof WorldProviderUnderworld)) return false;
        int x = UnderworldRegion.DIS_GATE_X;
        int floor = UnderworldRegion.floorOfRoad(x), z = UnderworldRegion.ROAD_Z;
        if(!world.blockExists(x, floor, z - 4) || !world.blockExists(x, floor, z + 4)) return false;
        for(int dz = -4; dz <= 4; dz++) for(int y = floor + 1; y <= floor + 7; y++) {
            Block current = world.getBlock(x, y, z + dz);
            if(open && current == Blocks.iron_bars) world.setBlockToAir(x, y, z + dz);
            if(!open && current == Blocks.air) world.setBlock(x, y, z + dz, Blocks.iron_bars);
        }
        UnderworldPassages.get(world).setGate(open);
        return true;
    }

    public static boolean isDisGateOpen(World world) {
        return !world.isRemote && world.provider instanceof WorldProviderUnderworld && UnderworldPassages.get(world).gateOpen();
    }

    private static class StillLiquid extends BlockStaticLiquid {
        private final int color;

        private StillLiquid(int color) {
            super(Material.water);
            this.color = color;
            setHardness(100F);
            setLightOpacity(3);
        }

        @Override public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) { }
        @SideOnly(Side.CLIENT)
        @Override public void registerBlockIcons(IIconRegister registry) { }
        @SideOnly(Side.CLIENT)
        @Override public IIcon getIcon(int side, int meta) { return Blocks.water.getIcon(side, meta); }
        @SideOnly(Side.CLIENT)
        @Override public int colorMultiplier(IBlockAccess world, int x, int y, int z) { return color; }
    }

    private static final class RiverWater extends StillLiquid {
        private RiverWater() { super(0x304C50); }

        @SideOnly(Side.CLIENT)
        @Override public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
            if(UnderworldRegion.at(x, z) == UnderworldRegion.WRATH) return 0x303B4A;
            return UnderworldTerrain.Region.at(x, z) == UnderworldTerrain.Region.STYX ? 0x404458 : super.colorMultiplier(world, x, y, z);
        }
    }

    private static final class CavernStone extends Block {
        private static final String[] TEXTURES = {
                "limbo", "lust", "gluttony", "greed", "wrath", "heresy", "violence", "fraud", "treason", "dis"
        };
        @SideOnly(Side.CLIENT) private IIcon[] icons;

        private CavernStone() {
            super(Material.rock);
            setHardness(2.4F);
            setResistance(18F);
            setStepSound(soundTypeStone);
        }

        @SideOnly(Side.CLIENT)
        @Override public void registerBlockIcons(IIconRegister registry) {
            icons = new IIcon[TEXTURES.length];
            for(int i = 0; i < icons.length; i++) icons[i] = registry.registerIcon("hbm:underworld/" + TEXTURES[i]);
        }

        @SideOnly(Side.CLIENT)
        @Override public IIcon getIcon(int side, int meta) { return icons[meta < icons.length ? meta : 0]; }

        @Override public Item getItemDropped(int meta, Random random, int fortune) { return Item.getItemFromBlock(Blocks.cobblestone); }
    }

    /** Fixed flame used on tombs and ritual sites. Vanilla fire updates could destroy adjoining structures. */
    private static final class EternalFire extends BlockFire {
        private EternalFire() {
            setLightLevel(0.86F);
            setBlockUnbreakable();
            setResistance(6000000F);
            setTickRandomly(false);
        }

        // BlockFire derives two atlas names from its own texture name. This block
        // has no separate fire animation, so share the registered vanilla layers.
        @SideOnly(Side.CLIENT)
        @Override public void registerBlockIcons(IIconRegister registry) { }

        @SideOnly(Side.CLIENT)
        @Override public IIcon getFireIcon(int layer) {
            return ((BlockFire) Blocks.fire).getFireIcon(layer);
        }

        @SideOnly(Side.CLIENT)
        @Override public IIcon getIcon(int side, int meta) { return getFireIcon(0); }

        @Override public void updateTick(World world, int x, int y, int z, Random random) { }
        @Override public void onBlockAdded(World world, int x, int y, int z) { }
        @Override public void onNeighborBlockChange(World world, int x, int y, int z, Block block) { }

        @Override public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
            if(!world.isRemote && UnderworldConfig.environmentalDamage > 0) entity.setFire(2);
        }
    }
}
