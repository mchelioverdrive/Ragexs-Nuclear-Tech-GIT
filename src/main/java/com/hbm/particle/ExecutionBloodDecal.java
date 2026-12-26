package com.hbm.particle;

import java.util.ArrayList;
import java.util.List;

import com.hbm.config.ClientConfig;


import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/** A stationary mark on a loaded block face, drawn in the shared world-space batch. */
@SideOnly(Side.CLIENT)
final class ExecutionBloodDecal {
    private static final double[] OUTLINE = {
        -1, 0.1, -0.65, -0.35, -0.38, -0.78, 0.2, -0.57, 0.58, -0.76,
        0.82, -0.25, 0.65, 0.24, 0.9, 0.6, 0.15, 0.84, -0.3, 0.53, -0.8, 0.73
    };

    private final Block support;
    private final ForgeDirection face;
    private final int blockX, blockY, blockZ, metadata, distanceSq;
    private final double posX, posY, posZ;
    private final float[] vertices = new float[OUTLINE.length / 2 * 9 * 3];
    private final float red;
    private final int lifetime;
    private final float fadeTicks;
    private final boolean chipper;
    private int age;

    static ExecutionBloodDecal project(WorldClient world, Vec3 start, Vec3 end, int lifetime, int distanceSq, boolean chipper) {
        int minX = MathHelper.floor_double(Math.min(start.xCoord, end.xCoord)) >> 4;
        int maxX = MathHelper.floor_double(Math.max(start.xCoord, end.xCoord)) >> 4;
        int minZ = MathHelper.floor_double(Math.min(start.zCoord, end.zCoord)) >> 4;
        int maxZ = MathHelper.floor_double(Math.max(start.zCoord, end.zCoord)) >> 4;
        for(int x = minX; x <= maxX; x++) {
            for(int z = minZ; z <= maxZ; z++) {
                // ChunkProviderClient only looks up received chunks and returns a blank chunk if absent.
                if(world.getChunkFromChunkCoords(x, z).isEmpty()) return null;
            }
        }
        MovingObjectPosition hit = world.func_147447_a(start, end, false, true, false);
        if(hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return null;
        ForgeDirection face = ForgeDirection.getOrientation(hit.sideHit);
        if(face == ForgeDirection.UNKNOWN) return null;
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        if(!world.blockExists(x, y, z)) return null;
        Block block = world.getBlock(x, y, z);
        if(!exposed(world, x, y, z, face)) return null;
        // Stairs and other multipart blocks can leave their bounds set to the last tested box.
        Vec3 point = hit.hitVec;
        AxisAlignedBB probe = AxisAlignedBB.getBoundingBox(point.xCoord, point.yCoord, point.zCoord,
                point.xCoord, point.yCoord, point.zCoord).expand(0.001, 0.001, 0.001);
        List<AxisAlignedBB> boxes = new ArrayList<>();
        block.addCollisionBoxesToList(world, x, y, z, probe, boxes, null);
        AxisAlignedBB bounds = null;
        for(AxisAlignedBB box : boxes) {
            double surface = face.offsetX != 0 ? (face.offsetX > 0 ? box.maxX : box.minX)
                    : face.offsetY != 0 ? (face.offsetY > 0 ? box.maxY : box.minY)
                    : (face.offsetZ > 0 ? box.maxZ : box.minZ);
            double contact = face.offsetX != 0 ? point.xCoord : face.offsetY != 0 ? point.yCoord : point.zCoord;
            if(Math.abs(surface - contact) <= 0.001) {
                bounds = box;
                break;
            }
        }
        if(bounds == null) return null;

        double width = face.offsetX == 0 ? bounds.maxX - bounds.minX : 1;
        double height = face.offsetY == 0 ? bounds.maxY - bounds.minY : 1;
        double depth = face.offsetZ == 0 ? bounds.maxZ - bounds.minZ : 1;
        double radius = Math.min(0.16 + world.rand.nextDouble() * 0.12, Math.min(width, Math.min(height, depth)) / 3.2);
        if(radius < 0.035) return null;
        return new ExecutionBloodDecal(world, block, hit, face, bounds, radius, lifetime, distanceSq, chipper);
    }

    private ExecutionBloodDecal(World world, Block support, MovingObjectPosition hit, ForgeDirection face,
            AxisAlignedBB bounds, double radius, int lifetime, int distanceSq, boolean chipper) {
        posX = hit.hitVec.xCoord;
        posY = hit.hitVec.yCoord;
        posZ = hit.hitVec.zCoord;
        this.support = support;
        this.face = face;
        this.distanceSq = distanceSq;
        blockX = hit.blockX;
        blockY = hit.blockY;
        blockZ = hit.blockZ;
        metadata = world.getBlockMetadata(blockX, blockY, blockZ);
        // Keep the shared setting as a ceiling. Both spray and limb contacts use this clock.
        this.chipper = chipper;
        this.lifetime = chipper ? Math.min(lifetime, 590 + world.rand.nextInt(21)) : lifetime;
        fadeTicks = chipper ? this.lifetime * (4F / 15F) : Math.min(400F, lifetime * 0.25F);
        red = 0.42F + world.rand.nextFloat() * 0.15F;

        Vec3 normal = Vec3.createVectorHelper(face.offsetX, face.offsetY, face.offsetZ);
        Vec3 tangent = face.offsetY == 0 ? Vec3.createVectorHelper(0, 1, 0) : Vec3.createVectorHelper(1, 0, 0);
        Vec3 bitangent = normal.crossProduct(tangent);
        double angle = world.rand.nextDouble() * 2D * Math.PI;
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double ax = tangent.xCoord * cos + bitangent.xCoord * sin;
        double ay = tangent.yCoord * cos + bitangent.yCoord * sin;
        double az = tangent.zCoord * cos + bitangent.zCoord * sin;
        double bx = bitangent.xCoord * cos - tangent.xCoord * sin;
        double by = bitangent.yCoord * cos - tangent.yCoord * sin;
        double bz = bitangent.zCoord * cos - tangent.zCoord * sin;

        // Clip the outline once at impact. Moving the entire stamp inward clusters hits at block centers.
        int offset = 0;
        for(int stamp = 0; stamp < 3; stamp++) {
            double size = radius * (stamp == 0 ? 1 : stamp == 1 ? 0.25 : 0.18);
            double u = stamp == 1 ? radius * 1.25 : 0;
            double v = stamp == 2 ? -radius * 1.28 : 0;
            for(int i = 0; i < OUTLINE.length; i += 2) {
                int next = (i + 2) % OUTLINE.length;
                for(int point = 0; point < 3; point++) {
                    int index = point == 1 ? i : next;
                    double a = point == 0 ? u : u + OUTLINE[index] * size;
                    double b = point == 0 ? v : v + OUTLINE[index + 1] * size;
                    vertices[offset++] = clip(ax * a + bx * b, bounds.minX - posX, bounds.maxX - posX);
                    vertices[offset++] = clip(ay * a + by * b, bounds.minY - posY, bounds.maxY - posY);
                    vertices[offset++] = clip(az * a + bz * b, bounds.minZ - posZ, bounds.maxZ - posZ);
                }
            }
        }
    }

    private static float clip(double value, double min, double max) {
        return (float) Math.max(min, Math.min(max, value));
    }

    private static boolean exposed(World world, int x, int y, int z, ForgeDirection face) {
        x += face.offsetX;
        y += face.offsetY;
        z += face.offsetZ;
        return world.blockExists(x, y, z) && !world.getChunkFromBlockCoords(x, z).isEmpty()
                && world.getBlock(x, y, z).getCollisionBoundingBoxFromPool(world, x, y, z) == null;
    }

    boolean tick(WorldClient world) {
        return ++age < lifetime && ClientConfig.EXECUTION_DEVICE_GORE.get()
                && world.blockExists(blockX, blockY, blockZ)
                && world.getBlock(blockX, blockY, blockZ) == support
                && world.getBlockMetadata(blockX, blockY, blockZ) == metadata
                && exposed(world, blockX, blockY, blockZ, face);
    }

    void render(Tessellator tess, double cameraX, double cameraY, double cameraZ, float partial) {
        double x = posX - cameraX, y = posY - cameraY, z = posZ - cameraZ;
        if(x * x + y * y + z * z > distanceSq || x * face.offsetX + y * face.offsetY + z * face.offsetZ >= 0) return;
        float alpha = MathHelper.clamp_float((lifetime - age - partial) / fadeTicks, 0F, 1F);
        if(chipper) alpha *= alpha * (3F - 2F * alpha);
        tess.setColorRGBA_F(red, 0.018F, 0.025F, 0.9F * alpha);
        for(int i = 0; i < vertices.length; i += 3)
            tess.addVertex(x + vertices[i], y + vertices[i + 1], z + vertices[i + 2]);
    }
}
