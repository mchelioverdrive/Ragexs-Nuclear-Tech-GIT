package com.hbm.world.labyrinth;

import com.hbm.entity.mob.mythology.EntityMinotaur;
import com.hbm.entity.mob.mythology.MythicGround;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Routes local movement through the same doorways that the chunk generator carves. */
public final class LabyrinthGuard {
    private static final int SEARCH_RADIUS = 4;
    private final int homeX, homeZ;
    private int activityCheck, previousPatrol = -1, stalls;
    private double lastX, lastZ;
    private boolean active;

    public LabyrinthGuard(int homeX, int homeZ) {
        this.homeX = homeX;
        this.homeZ = homeZ;
    }

    public int[] home() { return new int[] {homeX, homeZ}; }

    public boolean active(EntityMinotaur beast) {
        if(!WorldProviderLabyrinth.inside(beast.worldObj)) return false;
        if(--activityCheck <= 0) {
            activityCheck = 20;
            active = beast.worldObj.getClosestPlayerToEntity(beast, 64) != null;
        }
        return active;
    }

    public boolean canHunt(EntityLivingBase target) {
        return canEnter(cell(target.posX), cell(target.posZ));
    }

    public void patrol(EntityMinotaur beast) {
        int x = cell(beast.posX), z = cell(beast.posZ);
        if(recoverIfStuck(beast, x, z)) return;
        LabyrinthLayout layout = WorldProviderLabyrinth.layout(beast.worldObj);
        int first = beast.getRNG().nextInt(4), back = -1;
        for(int i = 0; i < 4; i++) {
            int d = (first + i) & 3;
            int nx = x + LabyrinthLayout.DX[d], nz = z + LabyrinthLayout.DZ[d];
            if(!layout.open(x, z, d) || !loaded(beast.worldObj, nx, nz)
                    || distance(nx, nz) > Math.max(2, distance(x, z))) continue;
            if(d == previousPatrol) back = d;
            else {
                previousPatrol = LabyrinthLayout.opposite(d);
                cross(beast, layout, x, z, d, .80);
                return;
            }
        }
        if(back >= 0) {
            previousPatrol = LabyrinthLayout.opposite(back);
            cross(beast, layout, x, z, back, .80);
        }
    }

    public void pursue(EntityMinotaur beast, EntityLivingBase target) {
        int x = cell(beast.posX), z = cell(beast.posZ);
        if(recoverIfStuck(beast, x, z)) return;
        int tx = cell(target.posX), tz = cell(target.posZ);
        if(x == tx && z == tz) {
            MythicGround.path(beast, target.posX, target.boundingBox.minY, target.posZ, 1.15);
            return;
        }
        World world = beast.worldObj;
        LabyrinthLayout layout = WorldProviderLabyrinth.layout(world);
        int direction = layout.firstStep(x, z, tx, tz, x - SEARCH_RADIUS, z - SEARCH_RADIUS,
                SEARCH_RADIUS * 2 + 1, (cx, cz) -> loaded(world, cx, cz));
        if(direction != LabyrinthLayout.NO_STEP) cross(beast, layout, x, z, direction, 1.15);
        else {
            beast.getNavigator().clearPathEntity();
            beast.setAttackTarget(null);
        }
    }

    private boolean loaded(World world, int x, int z) {
        return canEnter(x, z) && world.getChunkProvider().chunkExists(x, z);
    }

    private boolean canEnter(int x, int z) {
        return distance(x, z) <= 4 && Math.max(Math.abs(x), Math.abs(z)) >= 2;
    }

    private int distance(int x, int z) { return Math.max(Math.abs(x - homeX), Math.abs(z - homeZ)); }

    private static int cell(double block) { return MathHelper.floor_double(block) >> 4; }

    private static void cross(EntityMinotaur beast, LabyrinthLayout layout, int x, int z, int direction, double speed) {
        int nx = x + LabyrinthLayout.DX[direction], nz = z + LabyrinthLayout.DZ[direction];
        int offset = layout.offset(x, z, direction);
        int lx = (direction & 1) == 0 ? offset : direction == 1 ? 2 : 13;
        int lz = (direction & 1) != 0 ? offset : direction == 2 ? 2 : 13;
        int y = LabyrinthLayout.EDGE_FLOOR + layout.rise(nx, nz) + 1;
        MythicGround.path(beast, nx * 16 + lx + .5, y, nz * 16 + lz + .5, speed);
    }

    private boolean recoverIfStuck(EntityMinotaur beast, int x, int z) {
        if(Math.abs(beast.posX - lastX) + Math.abs(beast.posZ - lastZ) > 1.5) stalls = 0;
        lastX = beast.posX;
        lastZ = beast.posZ;
        if(++stalls < 6) return false;
        stalls = 0;
        LabyrinthLayout layout = WorldProviderLabyrinth.layout(beast.worldObj);
        if(recover(beast, layout, x, z)) return true;
        for(int d = 0; d < 4; d++) {
            if(layout.open(x, z, d) && recover(beast, layout, x + LabyrinthLayout.DX[d], z + LabyrinthLayout.DZ[d])) return true;
        }
        return false;
    }

    private boolean recover(EntityMinotaur beast, LabyrinthLayout layout, int x, int z) {
        World world = beast.worldObj;
        if(!loaded(world, x, z)) return false;
        double px = LabyrinthLayout.center(x) + .5, pz = LabyrinthLayout.center(z) + .5;
        int y = LabyrinthLayout.EDGE_FLOOR + layout.rise(x, z) + 1;
        if(beast.getDistanceSq(px, y, pz) < 3 * 3 || world.getClosestPlayer(px, y, pz, 12) != null
                || !World.doesBlockHaveSolidTopSurface(world, (int) Math.floor(px), y - 1, (int) Math.floor(pz))
                || !world.getCollidingBoundingBoxes(beast, beast.boundingBox.getOffsetBoundingBox(
                        px - beast.posX, y - beast.posY, pz - beast.posZ)).isEmpty()) return false;
        beast.getNavigator().clearPathEntity();
        beast.setPositionAndUpdate(px, y, pz);
        beast.motionX = beast.motionY = beast.motionZ = 0;
        return true;
    }
}
