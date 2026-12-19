package com.hbm.explosion.nuclear;

import com.hbm.config.BombConfig;
import com.hbm.explosion.ExplosionTerrainAccess;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

/** A small, saved set of confirmed casualties, placed after the terrain work. */
public final class NuclearRemains {
	private NBTTagList positions;

	void record(EntityLivingBase entity) {
		int limit = BombConfig.nuclearRemainsLimit;
		if(limit <= 0 || positions != null && positions.tagCount() >= limit) return;
		if(!(entity instanceof EntityPlayer || entity instanceof EntityVillager || entity instanceof EntityZombie
				|| entity instanceof EntitySkeleton || entity instanceof EntityWitch)) return;

		int x = MathHelper.floor_double(entity.posX);
		int y = MathHelper.floor_double(entity.boundingBox.minY);
		int z = MathHelper.floor_double(entity.posZ);
		if(y <= 0 || y > 255) return;
		if(positions == null) positions = new NBTTagList();
		for(int i = 0; i < positions.tagCount(); i++) {
			NBTTagCompound other = positions.getCompoundTagAt(i);
			if(other.getInteger("x") == x && other.getInteger("z") == z) return;
		}
		NBTTagCompound position = new NBTTagCompound();
		position.setInteger("x", x);
		position.setInteger("y", y);
		position.setInteger("z", z);
		position.setInteger("rotation", MathHelper.floor_double(entity.rotationYaw * 16F / 360F + .5F) & 15);
		positions.appendTag(position);
	}

	public void place(World world) {
		if(world.isRemote || positions == null) return;
		int limit = Math.min(positions.tagCount(), BombConfig.nuclearRemainsLimit);
		for(int i = 0; i < limit; i++) {
			NBTTagCompound position = positions.getCompoundTagAt(i);
			int x = position.getInteger("x"), y = position.getInteger("y"), z = position.getInteger("z");
			Chunk chunk = ExplosionTerrainAccess.loaded(world, x >> 4, z >> 4);
			if(chunk == null || y <= 0 || y > 255) continue;
			int surface = chunk.getPrecipitationHeight(x & 15, z & 15);
			int lowest = Math.max(1, y - 8);
			// On excavated columns, settle onto the new surface. Under intact roofs,
			// search only near the original position and never place through a floor.
			if(surface > 0 && surface < y) lowest = y = surface;
			while(y > lowest && world.isAirBlock(x, y, z) && world.isAirBlock(x, y - 1, z)) y--;

			// Vanilla skull metadata uses 1 for a floor mount and 8 to suppress drops.
			if(world.isAirBlock(x, y, z) && world.isSideSolid(x, y - 1, z, ForgeDirection.UP)
					&& world.setBlock(x, y, z, Blocks.skull, 1 | 8, 3)) {
				TileEntitySkull skull = (TileEntitySkull)world.getTileEntity(x, y, z);
				if(skull != null) {
					skull.func_145903_a(position.getInteger("rotation"));
					skull.markDirty();
					world.markBlockForUpdate(x, y, z);
				}
			}
		}
		positions = null;
	}

	public void read(NBTTagCompound tag) {
		positions = tag.hasKey("nuclearRemains", 9) ? tag.getTagList("nuclearRemains", 10) : null;
	}

	public void write(NBTTagCompound tag) {
		if(positions != null) tag.setTag("nuclearRemains", positions);
	}
}
