package com.hbm.entity.mob.mythology;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;

public final class MythicGround {
    private MythicGround() { }

    public static void wander(EntityCreature creature, double speed) {
        Vec3 destination = RandomPositionGenerator.findRandomTarget(creature, 6, 3);
        if (destination != null) path(creature, destination.xCoord, destination.yCoord, destination.zCoord, speed);
    }

    public static void path(EntityCreature creature, double x, double y, double z, double speed) {
        World world = creature.worldObj;
        int startX = MathHelper.floor_double(creature.posX);
        int startZ = MathHelper.floor_double(creature.posZ);
        int targetX = MathHelper.floor_double(x);
        int targetY = MathHelper.floor_double(y);
        int targetZ = MathHelper.floor_double(z);
        for (int margin = 8; margin >= 2; margin -= 3) {
            int minX = Math.min(startX, targetX) - margin;
            int minZ = Math.min(startZ, targetZ) - margin;
            int maxX = Math.max(startX, targetX) + margin;
            int maxZ = Math.max(startZ, targetZ) + margin;
            if (!world.checkChunksExist(minX, 0, minZ, maxX, world.getHeight() - 1, maxZ)) continue;
            int startY = MathHelper.floor_double(creature.posY);
            ChunkCache cache = new ChunkCache(world, minX, Math.min(startY, targetY) - 8, minZ,
                maxX, Math.max(startY, targetY) + 8, maxZ, 0);
            creature.getNavigator().setPath(new PathFinder(cache, true, false, true, true)
                .createEntityPathTo(creature, targetX, targetY, targetZ, 28F), speed);
            return;
        }
        creature.getNavigator().clearPathEntity();
    }
}
