package com.hbm.explosion.nuclear;

import java.util.List;

import com.hbm.explosion.ExplosionNukeGeneric;
import com.hbm.explosion.ExplosionTerrainAccess;
import com.hbm.entity.mob.clover.EntityClover;
import com.hbm.entity.mob.clover.CloverPose;
import com.hbm.lib.ModDamageSource;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toclient.AuxParticlePacketNT;

import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/** One server-side snapshot of immediate damage, before the terrain jobs can open cover. */
public final class NuclearEntityDamage {

	private static final int MAX_INCINERATION_EFFECTS = 24;
	private static final double EFFECT_RANGE = 48D;

	private NuclearEntityDamage() { }

	public static void detonate(World world, double x, double y, double z, int radius, double minimumBlastRadius) {
		detonate(world, x, y, z, radius, minimumBlastRadius, null);
	}

	public static void detonate(World world, double x, double y, double z, int radius, double minimumBlastRadius, NuclearRemains remains) {
		if(radius <= 0 || !hasSourceChunk(world, x, z)) return;
		NuclearDetonationSpec spec = NuclearBurstResolver.entityDamageSpec(world, x, y, z, radius);
		NuclearEffectsProfile profile = NuclearEffectsSolver.solve(spec);
		if(profile.lightBlastRadius > 0D) {
			profile.lightBlastRadius = Math.max(profile.lightBlastRadius, minimumBlastRadius);
			profile.moderateBlastRadius = Math.max(profile.moderateBlastRadius, minimumBlastRadius * .65D);
		}
		apply(world, x, y, z, spec, profile, remains);
	}

	public static void detonateSmall(World world, double x, double y, double z, double craterRadius, double killRadius) {
		detonateSmall(world, x, y, z, craterRadius, killRadius, null);
	}

	public static void detonateSmall(World world, double x, double y, double z, double craterRadius, double killRadius, NuclearRemains remains) {
		if(killRadius <= 0D || !hasSourceChunk(world, x, z)) return;
		double size = craterRadius > 0D ? craterRadius : killRadius / 3D;
		NuclearDetonationSpec spec = NuclearBurstResolver.entityDamageSpec(world, x, y, z, Math.max(1, (int)Math.ceil(size)));
		NuclearEffectsProfile profile = NuclearEffectsSolver.solve(spec);
		profile.fireballRadius = Math.min(killRadius, size) * NuclearBurstResolver.FIREBALL_RADIUS_FACTOR;
		profile.thermalRadius = killRadius * .85D;
		if(profile.lightBlastRadius > 0D) {
			profile.lightBlastRadius = killRadius;
			profile.moderateBlastRadius = killRadius * .65D;
		}
		apply(world, x, y, z, spec, profile, remains);
	}

	private static boolean hasSourceChunk(World world, double x, double z) {
		return !world.isRemote && ExplosionTerrainAccess.loaded(world, MathHelper.floor_double(x) >> 4, MathHelper.floor_double(z) >> 4) != null;
	}

	private static void apply(World world, double x, double y, double z, NuclearDetonationSpec spec, NuclearEffectsProfile profile, NuclearRemains remains) {
		double fireball = profile.fireballRadius;
		double thermal = spec.contained || spec.burstType == BurstType.UNDERWATER || spec.burstType == BurstType.VACUUM ? 0D : profile.thermalRadius;
		double severeThermal = Math.max(fireball, thermal * .5D);
		double blast = spec.contained ? profile.groundShockRadius : profile.lightBlastRadius;
		double fireballSq = fireball * fireball, thermalSq = thermal * thermal, blastRangeSq = blast * blast;
		double flashRangeSq = Math.max(fireballSq, thermalSq);
		double lowerReach = spec.burstType == BurstType.AIR ? 2D : 1D;
		double range = Math.max(fireball, Math.max(thermal, blast));
		double down = Math.max(range, blast * lowerReach);
		// Clover's root is small and its body can extend far into adjacent chunks.
		// Evaluate its loaded anatomy once per detonation before any terrain changes.
		List<EntityClover> giants = world.getEntitiesWithinAABB(EntityClover.class,
				AxisAlignedBB.getBoundingBox(x-range-150D,y-down-150D,z-range-150D,x+range+150D,y+range+150D,z+range+150D));
		for(EntityClover giant : giants) {
			if(giant.isEntityAlive() && !giant.isEntityInvulnerable() && !giant.isPermanentlyDying())
				applyClover(world,giant,x,y,z,spec,profile,fireball,thermal,blast,lowerReach);
		}
		List<EntityLivingBase> entities = world.getEntitiesWithinAABB(EntityLivingBase.class,
				AxisAlignedBB.getBoundingBox(x - range, y - down, z - range, x + range, y + range, z + range));
		int effectsSent = 0;
		for(EntityLivingBase entity : entities) {
			if(entity instanceof EntityClover || !entity.isEntityAlive() || entity.isEntityInvulnerable()
					|| entity instanceof EntityPlayer && ((EntityPlayer)entity).capabilities.disableDamage) continue;

			AxisAlignedBB box = entity.boundingBox;
			double targetY = (box.minY + box.maxY) * .5D;
			double inset = (box.maxY - box.minY) * .1D;
			double nearBodyY = MathHelper.clamp_double(y, box.minY + inset, box.maxY - inset);
			double dx = entity.posX - x, dy = targetY - y, dz = entity.posZ - z;
			double nearX = x - MathHelper.clamp_double(x, box.minX, box.maxX);
			double nearZ = z - MathHelper.clamp_double(z, box.minZ, box.maxZ);
			double horizontalSq = nearX * nearX + nearZ * nearZ;
			double nearestSq = horizontalSq + (nearBodyY - y) * (nearBodyY - y);
			double blastY = dy < 0D ? dy / lowerReach : dy;
			double blastSq = dx * dx + blastY * blastY + dz * dz;
			boolean inBlast = blastSq < blastRangeSq && (!spec.contained || dy < spec.burialDepth);
			if(nearestSq > flashRangeSq && !inBlast) continue;

			double blastDistance = inBlast ? Math.sqrt(blastSq) : 0D;
			double edge = inBlast ? 1D - blastSq / blastRangeSq : 0D;
			double pressure = !inBlast ? 0D : spec.contained ? 12D * (1D - blastDistance / blast)
					: ExplosionNukeGeneric.getOverpressurePsi(blastDistance / profile.moderateBlastRadius) * edge;
			double coverBudget = Math.min(28D, 7D + pressure * .45D);
			double transmission = transmission(world, x, y, z, entity.posX, nearBodyY, entity.posZ, inBlast ? coverBudget : 0D);
			double exposedSq = transmission == 1D ? nearestSq : Double.POSITIVE_INFINITY;
			if(transmission < 1D && nearestSq <= flashRangeSq) {
				double oppositeY = nearBodyY <= targetY ? box.maxY - inset : box.minY + inset;
				double oppositeSq = horizontalSq + (oppositeY - y) * (oppositeY - y);
				if(Math.abs(oppositeY - nearBodyY) > .25D && oppositeSq <= flashRangeSq
						&& transmission(world, x, y, z, entity.posX, oppositeY, entity.posZ, 0D) == 1D) exposedSq = oppositeSq;
			}
			if(exposedSq <= fireballSq) {
				if(incinerate(entity)) {
					if(remains != null) remains.record(entity);
					if(effectsSent < MAX_INCINERATION_EFFECTS && sendIncinerationEffect(entity, targetY)) effectsSent++;
				}
				continue;
			}

			float thermalDamage = 0F;
			if(exposedSq < thermalSq && !entity.isImmuneToFire() && !entity.isPotionActive(Potion.fireResistance)) {
				double distance = Math.sqrt(exposedSq);
				if(distance <= severeThermal) {
					double inner = Math.max(0D, (distance - fireball) / Math.max(1D, severeThermal - fireball));
					thermalDamage = (float)(24D + 96D * (1D - inner));
					entity.setFire(20);
					entity.addPotionEffect(new PotionEffect(Potion.blindness.id, 100));
				} else {
					double heat = (thermal - distance) / (thermal - severeThermal);
					thermalDamage = (float)(24D * heat);
					if(entity.getRNG().nextDouble() < heat) entity.setFire(Math.max(1, (int)(8D * heat)));
				}
			}

			double exposedPressure = pressure * transmission;
			float blastDamage = (float)(exposedPressure * 2.5D);
			// One hit with the dominant damage source keeps native armor and potion handling.
			boolean applied = false;
			if(thermalDamage > blastDamage) applied = hit(entity, ModDamageSource.nuclearThermal, thermalDamage);
			else if(blastDamage > 0F) applied = hit(entity, ModDamageSource.nuclearBlast, blastDamage);
			if(applied && remains != null && entity.getHealth() <= 0F) remains.record(entity);
			if(entity.isEntityAlive() && exposedPressure > 0D) {
				double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
				if(distance > 0D) {
					double impulse = Math.min(1.8D, exposedPressure * .035D) / distance;
					entity.addVelocity(dx * impulse, dy * impulse, dz * impulse);
					entity.velocityChanged = true;
				}
			}
		}
	}

	/** The score is a fictional, single-event encounter mechanic derived from the existing
	 * burst profile and local exposure. Ordinary nuclear damage and other entities are unchanged. */
	private static void applyClover(World world,EntityClover giant,double x,double y,double z,NuclearDetonationSpec spec,
			NuclearEffectsProfile profile,double fireball,double thermal,double blast,double lowerReach) {
		CloverPose pose=giant.damagePose();
		double best=0D;
		float damage=0F;
		for(CloverPose.Region region : CloverPose.Region.values()) {
			double ax=pose.worldX(giant,region.start),ay=pose.worldY(giant,region.start),az=pose.worldZ(giant,region.start);
			double dx=pose.worldX(giant,region.end)-ax,dy=pose.worldY(giant,region.end)-ay,dz=pose.worldZ(giant,region.end)-az;
			double lengthSq=dx*dx+dy*dy+dz*dz;
			double t=lengthSq>0D?MathHelper.clamp_double(((x-ax)*dx+(y-ay)*dy+(z-az)*dz)/lengthSq,0D,1D):0D;
			double tx=ax+dx*t,ty=ay+dy*t,tz=az+dz*t;
			double distance=Math.sqrt((tx-x)*(tx-x)+(ty-y)*(ty-y)+(tz-z)*(tz-z));
			double radius=region.radius*giant.getCreatureScale();
			if(distance>radius) { double factor=radius/distance; tx+=(x-tx)*factor; ty+=(y-ty)*factor; tz+=(z-tz)*factor; }
			double near=Math.max(0D,distance-radius);
			double by=ty-y; double scaledY=by<0D?by/lowerReach:by;
			double blastSq=(tx-x)*(tx-x)+(tz-z)*(tz-z)+scaledY*scaledY;
			boolean inBlast=blast>0D && blastSq<blast*blast && (!spec.contained || by<spec.burialDepth);
			if(near>Math.max(fireball,thermal) && !inBlast) continue;
			double distanceBlast=Math.sqrt(blastSq),edge=inBlast?1D-blastSq/(blast*blast):0D;
			double pressure=!inBlast?0D:spec.contained?12D*(1D-distanceBlast/blast):
					ExplosionNukeGeneric.getOverpressurePsi(distanceBlast/Math.max(1D,profile.moderateBlastRadius))*edge;
			double pass=transmission(world,x,y,z,tx,ty,tz,inBlast?Math.min(28D,7D+pressure*.45D):0D);
			double thermalFactor=pass==1D?(near<=fireball?1D:thermal>0D?Math.max(0D,1D-near/thermal)*.5D:0D):0D;
			double pressureFactor=Math.min(1D,pressure*pass/24D)*edge;
			best=Math.max(best,Math.max(thermalFactor,pressureFactor));
			damage=Math.max(damage,(float)Math.max(thermalFactor*120D,pressure*pass*2.5D));
			if(best>=1D) break;
		}
		if(best>0D || damage>0F) giant.nuclearExposure(spec.yieldKt*best,damage);
		else if(giant.getDistanceSq(x,y,z)<160D*160D) giant.hearDisturbance(x,z,0.5F,true);
	}

	private static boolean hit(EntityLivingBase entity, DamageSource source, float amount) {
		int previousCooldown = entity.hurtResistantTime;
		entity.hurtResistantTime = 0;
		if(entity.attackEntityFrom(source, amount)) return true;
		entity.hurtResistantTime = Math.max(previousCooldown, entity.hurtResistantTime);
		return false;
	}

	private static boolean incinerate(EntityLivingBase entity) {
		float lethal = Math.max(1000000F, Math.max(entity.getHealth(), entity.getAbsorptionAmount()) * 4F);
		if(!hit(entity, ModDamageSource.nuclearIncineration, lethal) || entity.getHealth() > 0F) return false;
		if(entity instanceof EntityPlayer) {
			// Leave native player death and respawn intact. Player orb payout uses experienceLevel.
			if(!entity.worldObj.getGameRules().getGameRuleBooleanValue("keepInventory")) {
				EntityPlayer player = (EntityPlayer)entity;
				player.experienceLevel = player.experienceTotal = 0;
				player.experience = 0F;
			}
		} else {
			// Native death hooks and drop handling have run. Remove the body before its XP tick.
			entity.setDead();
		}
		return true;
	}

	private static boolean sendIncinerationEffect(EntityLivingBase entity, double y) {
		World world = entity.worldObj;
		double x = entity.posX, z = entity.posZ;
		if(world.getClosestPlayer(x, y, z, EFFECT_RANGE) == null) return false;
		NBTTagCompound data = new NBTTagCompound();
		data.setString("type", "vanillaburst");
		data.setString("mode", "cloud");
		data.setInteger("count", 8);
		data.setDouble("motion", .18D);
		PacketDispatcher.wrapper.sendToAllAround(new AuxParticlePacketNT(data, x, y, z), new TargetPoint(entity.dimension, x, y, z, EFFECT_RANGE));
		world.playSoundEffect(x, y, z, "random.fizz", .65F, 1.1F);
		return true;
	}

	/** Traverse each crossed voxel once. Full transmission is also the thermal line
	 * of sight. Missing chunks stop the ray without loading terrain. */
	private static double transmission(World world, double sx, double sy, double sz, double tx, double ty, double tz, double budget) {
		double dx = tx - sx, dy = ty - sy, dz = tz - sz;
		int x = MathHelper.floor_double(sx), y = MathHelper.floor_double(sy), z = MathHelper.floor_double(sz);
		int stepX = dx < 0D ? -1 : 1, stepY = dy < 0D ? -1 : 1, stepZ = dz < 0D ? -1 : 1;
		double strideX = 1D / Math.abs(dx), strideY = 1D / Math.abs(dy), strideZ = 1D / Math.abs(dz);
		double nextX = dx == 0D ? Double.POSITIVE_INFINITY : (stepX > 0 ? x + 1D - sx : sx - x) * strideX;
		double nextY = dy == 0D ? Double.POSITIVE_INFINITY : (stepY > 0 ? y + 1D - sy : sy - y) * strideY;
		double nextZ = dz == 0D ? Double.POSITIVE_INFINITY : (stepZ > 0 ? z + 1D - sz : sz - z) * strideZ;
		int chunkX = x >> 4, chunkZ = z >> 4;
		Chunk chunk = ExplosionTerrainAccess.loaded(world, chunkX, chunkZ);
		double cover = 0D;
		Vec3 start = null, end = null;
		while(true) {
			double next = Math.min(nextX, Math.min(nextY, nextZ));
			if(next >= 1D) return cover == 0D ? 1D : 1D - cover / budget;
			// Start after the impact voxel, which can still contain the detonating block.
			if(nextX == next) { x += stepX; nextX += strideX; }
			if(nextY == next) { y += stepY; nextY += strideY; }
			if(nextZ == next) { z += stepZ; nextZ += strideZ; }
			if(y < 0 || y >= 256) continue;
			if((x >> 4) != chunkX || (z >> 4) != chunkZ) {
				chunkX = x >> 4;
				chunkZ = z >> 4;
				chunk = ExplosionTerrainAccess.loaded(world, chunkX, chunkZ);
			}
			if(chunk == null) return 0D;
			Block block = chunk.getBlock(x & 15, y, z & 15);
			if(block == Blocks.air) continue;
			if(!block.getMaterial().isLiquid() && !block.isNormalCube()) {
				if(block.getCollisionBoundingBoxFromPool(world, x, y, z) == null) continue;
				if(start == null) {
					start = Vec3.createVectorHelper(sx, sy, sz);
					end = Vec3.createVectorHelper(tx, ty, tz);
				}
				if(block.collisionRayTrace(world, x, y, z, start, end) == null) continue;
			}
			cover += ExplosionTerrainAccess.groundShieldingCost(world, block, x, y, z, sx, sy, sz);
			if(cover > 0D && cover >= budget) return 0D;
		}
	}
}
