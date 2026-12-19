package com.hbm.explosion.nuclear;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import com.hbm.config.BombConfig;
import com.hbm.config.RadiationConfig;
import com.hbm.dim.CelestialBody;
import com.hbm.dim.trait.CBT_Atmosphere;
import com.hbm.handler.radiation.ChunkRadiationManager;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toclient.BlackRainPacket;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;

/** A fallout footprint outlives its terrain job and is independent of global weather. */
public final class BlackRain extends WorldSavedData {
	private static final String NAME = "rtmBlackRain";
	private static final int DEPOSIT_INTERVAL = 20;
	private static final int SYNC_INTERVAL = 10;
	private static final int VIEW_MARGIN = 24;

	public static class Area {
		public final double x, z;
		public final int radius;
		public final long end;

		public Area(double x, double z, int radius, long end) {
			this.x = x;
			this.z = z;
			this.radius = radius;
			this.end = end;
		}

		public boolean contains(double x, double z, int margin) {
			double dx = x - this.x, dz = z - this.z, reach = (double)radius + margin;
			return dx * dx + dz * dz <= reach * reach;
		}
	}

	private static final class Storm extends Area {
		private final long start;
		private final float rate;

		private Storm(double x, double z, int radius, long start, long end, float rate) {
			super(x, z, radius, end);
			this.start = start;
			this.rate = rate;
		}
	}

	private final List<Storm> storms = new ArrayList<>();

	public BlackRain(String name) {
		super(name);
	}

	public static void start(World world, double x, double z, int radius) {
		if(!(world instanceof WorldServer) || radius <= 150 || BombConfig.rain <= 0 || world.provider.hasNoSky) return;
		CBT_Atmosphere atmosphere = CelestialBody.getTrait(world, CBT_Atmosphere.class);
		if(CelestialBody.inOrbit(world) || atmosphere == null || atmosphere.getPressure() < .01D) return;

		BlackRain data = getData(world);
		long now = world.getTotalWorldTime();
		data.storms.add(new Storm(x, z, radius, now, now + BombConfig.rain, Math.max(0, BombConfig.cont) / 100F));
		data.markDirty();
		data.sync((WorldServer)world, now);
	}

	private static BlackRain getData(World world) {
		BlackRain data = (BlackRain)world.perWorldStorage.loadData(BlackRain.class, NAME);
		if(data == null) {
			data = new BlackRain(NAME);
			world.perWorldStorage.setData(NAME, data);
		}
		return data;
	}

	public static void tick(WorldServer world) {
		BlackRain data = getData(world);
		if(data.storms.isEmpty()) return;

		long now = world.getTotalWorldTime();
		boolean depositTick = now % DEPOSIT_INTERVAL == 0;
		for(Iterator<Storm> it = data.storms.iterator(); it.hasNext();) {
			Storm storm = it.next();
			if(RadiationConfig.enableChunkRads && storm.rate > 0F && now > storm.start
					&& (now == storm.end || depositTick && now < storm.end)) {
				long previous = Math.floorDiv(now - 1, DEPOSIT_INTERVAL) * DEPOSIT_INTERVAL;
				float amount = storm.rate * (now - Math.max(previous, storm.start)) / DEPOSIT_INTERVAL;
				deposit(world, storm, amount);
			}
			if(now >= storm.end) {
				it.remove();
				data.markDirty();
			}
		}
		if(now % SYNC_INTERVAL == 0 && !data.storms.isEmpty()) data.sync(world, now);
	}

	private static void deposit(WorldServer world, Storm storm, float amount) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		int centerX = MathHelper.floor_double(storm.x), centerZ = MathHelper.floor_double(storm.z);
		for(Object entry : world.theChunkProviderServer.loadedChunks) {
			Chunk chunk = (Chunk)entry;
			int baseX = chunk.xPosition << 4, baseZ = chunk.zPosition << 4;
			int nearestX = MathHelper.clamp_int(centerX, baseX, baseX + 15);
			int nearestZ = MathHelper.clamp_int(centerZ, baseZ, baseZ + 15);
			if(!storm.contains(nearestX + .5D, nearestZ + .5D, 0)) continue;

			int x = baseX + random.nextInt(16), z = baseZ + random.nextInt(16);
			if(!storm.contains(x + .5D, z + .5D, 0)) {
				x = nearestX;
				z = nearestZ;
			}
			int y = chunk.getPrecipitationHeight(x & 15, z & 15);
			if(y > 0 && y < 256 && chunk.canBlockSeeTheSky(x & 15, y, z & 15)) {
				ChunkRadiationManager.proxy.incrementRad(world, x, y, z, amount);
				chunk.setChunkModified();
			}
		}
	}

	private void sync(WorldServer world, long now) {
		for(Object entry : world.playerEntities) {
			if(!(entry instanceof EntityPlayerMP)) continue;
			EntityPlayerMP player = (EntityPlayerMP)entry;
			List<Area> nearby = null;
			for(Storm storm : storms) {
				if(storm.end <= now || !storm.contains(player.posX, player.posZ, VIEW_MARGIN)) continue;
				if(nearby == null) nearby = new ArrayList<>();
				nearby.add(storm);
			}
			if(nearby != null) {
				PacketDispatcher.wrapper.sendTo(new BlackRainPacket(world.provider.dimensionId, now, nearby), player);
			}
		}
	}

	@Override
	public void readFromNBT(NBTTagCompound tag) {
		storms.clear();
		NBTTagList list = tag.getTagList("storms", 10);
		for(int i = 0; i < list.tagCount(); i++) {
			NBTTagCompound storm = list.getCompoundTagAt(i);
			storms.add(new Storm(storm.getDouble("x"), storm.getDouble("z"), storm.getInteger("radius"),
					storm.getLong("start"), storm.getLong("end"), storm.getFloat("rate")));
		}
	}

	@Override
	public void writeToNBT(NBTTagCompound tag) {
		NBTTagList list = new NBTTagList();
		for(Storm storm : storms) {
			NBTTagCompound entry = new NBTTagCompound();
			entry.setDouble("x", storm.x);
			entry.setDouble("z", storm.z);
			entry.setInteger("radius", storm.radius);
			entry.setLong("start", storm.start);
			entry.setLong("end", storm.end);
			entry.setFloat("rate", storm.rate);
			list.appendTag(entry);
		}
		tag.setTag("storms", list);
	}
}
