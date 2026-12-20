package com.hbm.world.gen;

import java.util.Random;

import com.hbm.blocks.generic.BlockDepth;
import com.hbm.blocks.generic.BlockOre;
import com.hbm.config.MythologyConfig;
import com.hbm.config.StructureConfig.Feature;
import com.hbm.entity.mob.mythology.EntityMinotaur;
import com.hbm.world.squirrelstapler.StaplerWorldType;
import com.hbm.world.gen.structure.StructureSiteTerrain;
import com.hbm.world.gen.structure.StructurePopulation;

import cpw.mods.fml.common.IWorldGenerator;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.StructureBoundingBox;

public final class MinotaurLabyrinth implements IWorldGenerator {
    private static final int GRID = 3;
    private static final int SIZE = GRID * 4 + 1;
    private static final int HEIGHT = 5;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world,
            IChunkProvider terrainProvider, IChunkProvider chunkProvider) {
        Feature feature = Feature.MINOTAUR_LABYRINTH;
        if (world.provider.dimensionId != 0 || StaplerWorldType.suppressStructures(world)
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

        build(world, random, x, y, z, surface);
    }

    public static boolean force(World world, Random random, int entranceX, int surface, int entranceZ) {
        int x = entranceX - 1, z = entranceZ - 1, y = surface - 16 - random.nextInt(10);
        StructureBoundingBox bounds = new StructureBoundingBox(x, y, z, x + SIZE - 1, surface + 1, z + SIZE - 1);
        if(!StructurePopulation.preparePlacement(world, bounds)) return false;
        build(world, random, x, y, z, surface);
        return true;
    }

    private static void build(World world, Random random, int x, int y, int z, int surface) {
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
        if (MythologyConfig.MINOTAUR.canSpawnNaturally() && world.difficultySetting != EnumDifficulty.PEACEFUL
                && world.getGameRules().getGameRuleBooleanValue("doMobSpawning")
                && random.nextInt(100) < MythologyConfig.MINOTAUR.spawnWeight) {
            EntityMinotaur guardian = new EntityMinotaur(world);
            guardian.setLocationAndAngles(x + 6.5, y + 1, z + 6.5, random.nextFloat() * 360, 0);
            guardian.func_110163_bv();
            guardian.onSpawnWithEgg(null);
            world.spawnEntityInWorld(guardian);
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

    private static boolean canBuild(World world, int x, int y, int z, int shaftX, int shaftZ, int surface) {
        for (int dx = 0; dx < SIZE; dx++) {
            for (int dz = 0; dz < SIZE; dz++) {
                for (int dy = 0; dy <= HEIGHT + 1; dy++) {
                    if (!ground(world.getBlock(x + dx, y + dy, z + dz), world.getBlockMetadata(x + dx, y + dy, z + dz))) return false;
                }
            }
        }
        if (!world.canBlockSeeTheSky(shaftX, surface + 1, shaftZ)) return false;
        for (int sy = y + HEIGHT + 1; sy < surface; sy++) {
            if (!ground(world.getBlock(shaftX, sy, shaftZ), world.getBlockMetadata(shaftX, sy, shaftZ))
                    || !ground(world.getBlock(shaftX, sy, shaftZ - 1), world.getBlockMetadata(shaftX, sy, shaftZ - 1))) return false;
        }
        return world.isAirBlock(shaftX, surface, shaftZ) && world.isAirBlock(shaftX, surface + 1, shaftZ)
            && !world.getBlock(shaftX, surface - 1, shaftZ).getMaterial().isLiquid();
    }

    private static boolean ground(Block block, int metadata) {
        Material material = block.getMaterial();
        return !block.hasTileEntity(metadata) && (block == Blocks.stone || block == Blocks.dirt || block == Blocks.grass
            || block == Blocks.gravel || block == Blocks.sand || block == Blocks.sandstone || block == Blocks.hardened_clay
            || block == Blocks.stained_hardened_clay || block == Blocks.coal_ore || block == Blocks.iron_ore
            || block == Blocks.gold_ore || block == Blocks.redstone_ore || block == Blocks.diamond_ore
            || block == Blocks.lapis_ore || block == Blocks.emerald_ore || material == Material.air
            || block instanceof BlockOre || block instanceof BlockDepth);
    }

    private static void brick(World world, Random random, int x, int y, int z) {
        int wear = random.nextInt(13);
        set(world, x, y, z, Blocks.stonebrick, wear < 3 ? 2 : wear == 3 ? 1 : 0);
    }

    private static void set(World world, int x, int y, int z, Block block, int meta) {
        world.setBlock(x, y, z, block, meta, 2);
    }
}
