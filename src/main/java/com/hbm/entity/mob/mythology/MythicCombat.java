package com.hbm.entity.mob.mythology;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

final class MythicCombat {
    private MythicCombat() { }

    static boolean prey(Entity entity) {
        return entity.isEntityAlive() && (!(entity instanceof EntityPlayer) || !((EntityPlayer) entity).capabilities.disableDamage);
    }

    static boolean hit(EntityLiving creature, Entity target, float damage) {
        return prey(target) && damage > 0 && target.attackEntityFrom(DamageSource.causeMobDamage(creature), damage);
    }

    static void push(Entity source, Entity target, double strength, double lift) {
        double dx = target.posX - source.posX;
        double dz = target.posZ - source.posZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.01) {
            dx = -MathHelper.sin(source.rotationYaw * 0.017453292F);
            dz = MathHelper.cos(source.rotationYaw * 0.017453292F);
            length = 1;
        }
        target.addVelocity(dx / length * strength, lift, dz / length * strength);
        target.velocityChanged = true;
    }

    static boolean loaded(World world, AxisAlignedBB box) {
        return world.checkChunksExist(MathHelper.floor_double(box.minX), 0, MathHelper.floor_double(box.minZ),
            MathHelper.floor_double(box.maxX), world.getHeight() - 1, MathHelper.floor_double(box.maxZ));
    }

    static boolean loadedLine(EntityLiving source, Entity target) {
        return loaded(source.worldObj, source.boundingBox.addCoord(target.posX - source.posX,
            target.posY - source.posY, target.posZ - source.posZ));
    }

    static boolean visible(EntityLiving source, Entity target) {
        return loadedLine(source, target) && source.getEntitySenses().canSee(target);
    }

    static double distanceToBody(Entity source, Entity target) {
        double y = source.posY + source.height * 0.55;
        double dx = source.posX - MathHelper.clamp_double(source.posX, target.boundingBox.minX, target.boundingBox.maxX);
        double dy = y - MathHelper.clamp_double(y, target.boundingBox.minY, target.boundingBox.maxY);
        double dz = source.posZ - MathHelper.clamp_double(source.posZ, target.boundingBox.minZ, target.boundingBox.maxZ);
        return dx * dx + dy * dy + dz * dz;
    }

    static void breakWeakBlocks(EntityLiving creature, AxisAlignedBB area, int budget, boolean timber) {
        World world = creature.worldObj;
        if (world.isRemote || !world.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        for (int x = MathHelper.floor_double(area.minX); x <= MathHelper.floor_double(area.maxX); x++) {
            for (int z = MathHelper.floor_double(area.minZ); z <= MathHelper.floor_double(area.maxZ); z++) {
                if (!world.getChunkProvider().chunkExists(x >> 4, z >> 4)) continue;
                for (int y = Math.max(1, MathHelper.floor_double(area.minY));
                        y <= Math.min(world.getHeight() - 1, MathHelper.floor_double(area.maxY)); y++) {
                    Block block = world.getBlock(x, y, z);
                    Material material = block.getMaterial();
                    boolean weak = material == Material.leaves || block == Blocks.glass || block == Blocks.glass_pane
                        || block == Blocks.stained_glass || block == Blocks.stained_glass_pane || block == Blocks.fence
                        || block == Blocks.fence_gate || (timber && block == Blocks.planks);
                    if (weak && world.getTileEntity(x, y, z) == null && world.func_147480_a(x, y, z, true) && --budget == 0) return;
                }
            }
        }
    }
}
