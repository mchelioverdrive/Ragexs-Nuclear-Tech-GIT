package com.hbm.world.gen;

import java.util.Random;

import com.hbm.blocks.generic.BlockDepth;
import com.hbm.blocks.generic.BlockOre;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.lib.RefStrings;
import com.hbm.main.MainRegistry;
import com.hbm.world.gen.structure.StructureSiteTerrain;
import com.hbm.world.gen.structure.StructurePopulation;
import com.hbm.world.labyrinth.LabyrinthMarker;
import com.hbm.world.labyrinth.WorldProviderLabyrinth;
import com.hbm.world.squirrelstapler.StaplerWorldType;

import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.StructureBoundingBox;

/** Overworld placement only. The descent marker is shared by both placement paths. */
public final class MinotaurLabyrinth implements IWorldGenerator {
    private static final int GRID = 3;
    private static final int SIZE = GRID * 4 + 1;
    private static final int HEIGHT = 5;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world,
            IChunkProvider terrainProvider, IChunkProvider chunkProvider) {
        Feature feature = Feature.MINOTAUR_LABYRINTH;
        if(world.provider.dimensionId != 0 || StaplerWorldType.suppressStructures(world)
                || !feature.roll(world, random, chunkX, chunkZ, feature.frequency())) return;
        int x = (chunkX << 4) + 1, z = (chunkZ << 4) + 1;
        int entranceX = x + 1, entranceZ = z + 1;
        int surface = StructureSiteTerrain.landSurface(world, entranceX, entranceZ);
        int y = surface - 16 - random.nextInt(10);
        StructureBoundingBox footprint = new StructureBoundingBox(x, y, z, x + SIZE - 1, surface + 1, z + SIZE - 1);
        if (surface < 48 || surface > world.getHeight() - 4 || !feature.acceptsHeight(y)
                || !feature.acceptsBiome(world, entranceX, entranceZ)
                || StructureSiteTerrain.landAverage(world, footprint, 16, y + HEIGHT + 2) < 0
                || !canBuild(world, x, y, z, entranceX, entranceZ, surface)
                || !StructureSiteTerrain.reserveLand(world, footprint, feature)) return;

        buildMaze(world, random, x, y, z, surface);
    }

    public static boolean force(World world, Random random, int entranceX, int surface, int entranceZ) {
        int x = entranceX - 1, z = entranceZ - 1, y = surface - 16 - random.nextInt(10);
        StructureBoundingBox bounds = new StructureBoundingBox(x, y, z, x + SIZE - 1, surface + 1, z + SIZE - 1);
        if(!StructurePopulation.preparePlacement(world, bounds)) return false;
        buildMaze(world, random, x, y, z, surface);
        return true;
    }

    private static void buildMaze(World world, Random random, int x, int y, int z, int surface) {
        int entranceX = x + 1, entranceZ = z + 1;
        boolean[][] open = new boolean[SIZE][SIZE];
        for (int cx = 0; cx < GRID; cx++) {
            for (int cz = 0; cz < GRID; cz++) {
                for (int dx = 1; dx <= 3; dx++) {
                    for (int dz = 1; dz <= 3; dz++) open[cx * 4 + dx][cz * 4 + dz] = true;
                }
            }
        }
        carve(random, open, new boolean[GRID][GRID], 0, 0);
        for (int dx = 0; dx < SIZE; dx++) {
            for (int dz = 0; dz < SIZE; dz++) {
                for (int dy = 0; dy <= HEIGHT; dy++) {
                    if (dy > 0 && dy < HEIGHT && open[dx][dz]) set(world, x + dx, y + dy, z + dz, Blocks.air, 0);
                    else brick(world, random, x + dx, y + dy, z + dz);
                }
            }
        }
        set(world, entranceX, y, entranceZ, WorldProviderLabyrinth.marker, LabyrinthMarker.ENTRY);
        for (int sy = y + 1; sy <= surface; sy++) {
            brick(world, random, entranceX, sy, entranceZ - 1);
            set(world, entranceX, sy, entranceZ, Blocks.ladder, 3);
        }
        // Exposed masonry marks the shaft and provides ladder backing above the lip.
        brick(world, random, entranceX, surface + 1, entranceZ - 1);
        brick(world, random, entranceX - 1, surface, entranceZ - 1);
        brick(world, random, entranceX + 1, surface, entranceZ - 1);
        set(world, entranceX, surface + 1, entranceZ, Blocks.ladder, 3);
        for (int cz = 0; cz < GRID; cz++) {
            int cellZ = cz * 4 + 2;
            set(world, x + 1, y + 3, z + cellZ, Blocks.torch, 1);
            set(world, x + SIZE - 2, y + 3, z + cellZ, Blocks.torch, 2);
        }
    }

    private static void carve(Random random, boolean[][] open, boolean[][] visited, int x, int z) {
        visited[x][z] = true;
        int first = random.nextInt(4);
        for (int i = 0; i < 4; i++) {
            int direction = (i + first) % 4;
            int dx = direction == 0 ? 1 : direction == 1 ? -1 : 0;
            int dz = direction == 2 ? 1 : direction == 3 ? -1 : 0;
            int nx = x + dx, nz = z + dz;
            if (nx < 0 || nx >= GRID || nz < 0 || nz >= GRID || visited[nx][nz]) continue;
            for (int offset = -1; offset <= 1; offset++) {
                open[x * 4 + 2 + dx * 2 + dz * offset][z * 4 + 2 + dz * 2 + dx * offset] = true;
            }
            carve(random, open, visited, nx, nz);
        }
    }

    private static void set(World world, int x, int y, int z, Block block, int meta) {
        world.setBlock(x, y, z, block, meta, 2);
    }

    public static void registerWand() {
        Item wand = new EntranceWand().setUnlocalizedName("structure_wand_minotaur").setMaxStackSize(1)
                .setCreativeTab(MainRegistry.consumableTab).setFull3D().setTextureName(RefStrings.MODID + ":wand");
        GameRegistry.registerItem(wand, wand.getUnlocalizedName());
    }

    private static final class EntranceWand extends Item {
        @Override public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
                int side, float hitX, float hitY, float hitZ) {
            if(world.isRemote) return false;
            if(!player.capabilities.isCreativeMode) {
                player.addChatMessage(new ChatComponentTranslation("settlement.wand.creative"));
                return true;
            }
            int surface = y + 1, floor = surface - 20;
            if(world.provider.dimensionId != 0 || side != 1 || surface > world.getHeight() - 4 || floor < 2
                    || !canBuildEntrance(world, x, floor, z, surface)) {
                player.addChatMessage(new ChatComponentTranslation("labyrinth.wand.site"));
                return true;
            }
            buildEntrance(world, world.rand, x, floor, z, surface);
            player.addChatMessage(new ChatComponentTranslation("labyrinth.wand.placed"));
            return true;
        }
    }

    private static void buildEntrance(World world, Random random, int x, int y, int z, int surface) {
        for(int dx = -2; dx <= 2; dx++) for(int dz = -2; dz <= 2; dz++) for(int dy = 0; dy <= HEIGHT; dy++) {
            if(Math.abs(dx) == 2 || Math.abs(dz) == 2 || dy == 0 || dy == HEIGHT)
                brick(world, random, x + dx, y + dy, z + dz);
            else world.setBlock(x + dx, y + dy, z + dz, Blocks.air, 0, 2);
        }
        world.setBlock(x, y, z, WorldProviderLabyrinth.marker, LabyrinthMarker.ENTRY, 2);
        for(int sy = y + 1; sy <= surface + 1; sy++) {
            brick(world, random, x, sy, z - 1);
            world.setBlock(x, sy, z, Blocks.ladder, 3, 2);
        }
        brick(world, random, x - 1, surface, z - 1);
        brick(world, random, x + 1, surface, z - 1);
        brick(world, random, x, surface - 1, z + 1);
        world.setBlock(x - 1, y + 3, z, Blocks.torch, 1, 2);
    }

    /** Earlier natural entrances had no special block. Recognize their old shaft and masonry on descent. */
    public static boolean isLegacyEntrance(World world, int x, int y, int z, int lip) {
        if((x & 15) != 2 || (z & 15) != 2 || lip - y < 17 || lip - y > 26
                || world.getBlock(x, y, z) != Blocks.stonebrick) return false;
        for(int dx : new int[] {-1, 11}) for(int dz : new int[] {-1, 11}) {
            if(world.getBlock(x + dx, y, z + dz) != Blocks.stonebrick
                    || world.getBlock(x + dx, y + HEIGHT, z + dz) != Blocks.stonebrick) return false;
        }
        for(int sy = y + 1; sy <= lip; sy++) {
            if(world.getBlock(x, sy, z - 1) != Blocks.stonebrick) return false;
        }
        return true;
    }

    private static boolean canBuild(World world, int x, int y, int z, int shaftX, int shaftZ, int surface) {
        for (int dx = 0; dx < SIZE; dx++) {
            for (int dz = 0; dz < SIZE; dz++) {
                for (int dy = 0; dy <= HEIGHT + 1; dy++) {
                    if (!ground(world, x + dx, y + dy, z + dz)) return false;
                }
            }
        }
        if (!world.canBlockSeeTheSky(shaftX, surface + 1, shaftZ)) return false;
        for (int sy = y + HEIGHT + 1; sy < surface; sy++) {
            if (!ground(world, shaftX, sy, shaftZ) || !ground(world, shaftX, sy, shaftZ - 1)) return false;
        }
        return world.isAirBlock(shaftX, surface, shaftZ) && world.isAirBlock(shaftX, surface + 1, shaftZ)
                && !world.getBlock(shaftX, surface - 1, shaftZ).getMaterial().isLiquid();
    }

    private static boolean canBuildEntrance(World world, int x, int y, int z, int surface) {
        for(int dx = -2; dx <= 2; dx++) for(int dz = -2; dz <= 2; dz++) {
            for(int dy = 0; dy <= HEIGHT; dy++) {
                if(!ground(world, x + dx, y + dy, z + dz)) return false;
            }
        }
        for(int sy = y + HEIGHT + 1; sy <= surface + 1; sy++) {
            if(!ground(world, x, sy, z) || !ground(world, x, sy, z - 1)) return false;
        }
        return world.canBlockSeeTheSky(x, surface + 1, z) && world.isAirBlock(x, surface, z)
                && world.isAirBlock(x, surface + 1, z) && world.isAirBlock(x, surface, z + 1)
                && world.isAirBlock(x, surface + 1, z + 1)
                && ground(world, x, surface - 1, z + 1) && ground(world, x - 1, surface, z - 1)
                && ground(world, x + 1, surface, z - 1) && !world.getBlock(x, surface - 1, z).getMaterial().isLiquid();
    }

    private static boolean ground(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        Material material = block.getMaterial();
        return !block.hasTileEntity(world.getBlockMetadata(x, y, z))
                && (block == Blocks.stone || block == Blocks.dirt || block == Blocks.grass
                || block == Blocks.gravel || block == Blocks.sand || block == Blocks.sandstone || block == Blocks.hardened_clay
                || block == Blocks.stained_hardened_clay || block == Blocks.coal_ore || block == Blocks.iron_ore
                || block == Blocks.gold_ore || block == Blocks.redstone_ore || block == Blocks.diamond_ore
                || block == Blocks.lapis_ore || block == Blocks.emerald_ore || material == Material.air
                || block instanceof BlockOre || block instanceof BlockDepth);
    }

    private static void brick(World world, Random random, int x, int y, int z) {
        int wear = random.nextInt(13);
        world.setBlock(x, y, z, Blocks.stonebrick, wear < 3 ? 2 : wear == 3 ? 1 : 0, 2);
    }
}
