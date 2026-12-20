package com.hbm.handler.radiation;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.generic.BlockFallingRad;
import com.hbm.blocks.generic.BlockHazard;
import com.hbm.blocks.generic.BlockHazardFalling;
import com.hbm.config.RadiationConfig;
import com.hbm.hazard.HazardRegistry;
import com.hbm.hazard.HazardSystem;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toclient.AuxParticlePacket;
import com.hbm.tileentity.machine.TileEntityStorageDrum;

import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

/** Samples active block emissions and deposited activity through the same exposure calculation. */
public final class EnvironmentalRadiation extends ChunkRadiationHandler {

	private static final String DEPOSITS = "rtm_environmental_contamination";
	private static final int RANGE = 32;
	private static final float MIN_RATE = 0.001F;
	private static final float MAX_DEPOSIT = 1_000_000F;
	private static final int SAMPLE_LIFETIME = 5;
	private final Map<World, Field> worlds = new IdentityHashMap<>();
	private final Map<Block, Float> materialRates = new IdentityHashMap<>();
	private final Map<World, WeakHashMap<Chunk, Map<Integer, Float>>> savedDeposits = new IdentityHashMap<>();
	private boolean[] sourceIds;

	@Override
	public float getRadiation(World world, int x, int y, int z) {
		Field field = worlds.get(world);
		if(field == null || !RadiationConfig.enableChunkRads || y < 0 || y > 255) return 0;
		long key = columnKey(x >> 4, z >> 4);
		if(!field.columns.containsKey(key)) return 0;
		field.invalidateSamples();
		Map<Integer, Sample> samples = field.samples.computeIfAbsent(key, pos -> new HashMap<>());
		int position = position(x, y, z);
		long now = world.getTotalWorldTime();
		Sample cached = samples.get(position);
		if(cached != null && now >= cached.tick && now - cached.tick < SAMPLE_LIFETIME) return cached.rate;

		float rate = 0;
		int lowY = Math.max(0, y - RANGE), highY = Math.min(255, y + RANGE);
		for(int cx = (x - RANGE) >> 4; cx <= (x + RANGE) >> 4; cx++) {
			for(int cz = (z - RANGE) >> 4; cz <= (z + RANGE) >> 4; cz++) {
				Column column = field.columns.get(columnKey(cx, cz));
				if(column == null) continue;
				for(int pos = column.sources.nextSetBit(lowY << 8); pos >= 0 && pos >> 8 <= highY; pos = column.sources.nextSetBit(pos + 1)) {
					int sx = (cx << 4) + (pos & 15), sy = pos >> 8, sz = (cz << 4) + (pos >> 4 & 15);
					int distanceSquared = distanceSquared(sx, sy, sz, x, y, z);
					if(distanceSquared >= RANGE * RANGE) continue;
					Block block = column.chunk.getBlock(sx & 15, sy, sz & 15);
					float strength = blockRate(column.chunk, block, sx, sy, sz);
					int radius = block == ModBlocks.yellow_barrel || block == ModBlocks.vitrified_barrel ? 16 : RANGE;
					rate += received(world, strength, radius, distanceSquared, sx, sy, sz, x, y, z);
				}
				for(Map.Entry<Integer, Emission> entry : column.emissions.entrySet()) {
					int pos = entry.getKey();
					Emission emission = entry.getValue();
					if(now > emission.expires) continue;
					int sx = (cx << 4) + (pos & 15), sy = pos >> 8, sz = (cz << 4) + (pos >> 4 & 15);
					if(emission.emitter.isInvalid() || column.chunk.getTileEntityUnsafe(sx & 15, sy, sz & 15) != emission.emitter) continue;
					rate += received(world, emission.rate, RANGE, distanceSquared(sx, sy, sz, x, y, z), sx, sy, sz, x, y, z);
				}
				for(Map.Entry<Integer, Float> deposit : column.deposits.entrySet()) {
					int pos = deposit.getKey();
					int sx = (cx << 4) + (pos & 15), sy = pos >> 8, sz = (cz << 4) + (pos >> 4 & 15);
					rate += received(world, deposit.getValue(), RANGE, distanceSquared(sx, sy, sz, x, y, z), sx, sy, sz, x, y, z);
				}
			}
		}
		if(samples.size() >= 256) samples.clear();
		samples.put(position, new Sample(now, rate));
		return rate;
	}

	private static float received(World world, float strength, int radius, int distanceSquared, int sx, int sy, int sz, int x, int y, int z) {
		if(!(strength > 0) || distanceSquared >= radius * radius) return 0;
		// A finite near field and a smooth fade at the simulation boundary.
		float rate = (strength / Math.max(1, distanceSquared)) * (1F - distanceSquared / (float) (radius * radius));
		if(rate < MIN_RATE) return 0;
		return rate * RadiationShielding.trace(world, sx, sy, sz, x, y, z).gamma;
	}

	private static int distanceSquared(int sx, int sy, int sz, int x, int y, int z) {
		int dx = sx - x, dy = sy - y, dz = sz - z;
		return dx * dx + dy * dy + dz * dz;
	}

	private float blockRate(Chunk chunk, Block block, int x, int y, int z) {
		if(block == ModBlocks.yellow_barrel) return 120F;
		if(block == ModBlocks.vitrified_barrel) return 1.8F;
		if(block == ModBlocks.sellafield) return 6F * (1 + chunk.getBlockMetadata(x & 15, y, z & 15));
		if(block == ModBlocks.salted_fallout) return 50F * (1 + chunk.getBlockMetadata(x & 15, y, z & 15));
		if(block == ModBlocks.machine_storage_drum) {
			TileEntity tile = chunk.getTileEntityUnsafe(x & 15, y, z & 15);
			if(tile instanceof TileEntityStorageDrum) return ((TileEntityStorageDrum) tile).getEnvironmentalRate();
			return 0;
		}
		if(block instanceof BlockFallingRad) return ((BlockFallingRad) block).getRadiationRate();
		return materialRate(block);
	}

	private float materialRate(Block block) {
		if(!(block instanceof BlockHazard) && !(block instanceof BlockHazardFalling)) return 0;
		return materialRates.computeIfAbsent(block,
				b -> HazardSystem.getHazardLevelFromStack(new ItemStack(b), HazardRegistry.RADIATION) * 0.1F);
	}

	private boolean isSource(Block block) {
		return block == ModBlocks.yellow_barrel || block == ModBlocks.vitrified_barrel || block == ModBlocks.sellafield
				|| block == ModBlocks.salted_fallout || block == ModBlocks.machine_storage_drum || block instanceof BlockFallingRad
				|| materialRate(block) > 0;
	}

	private void index(Column column) {
		if(sourceIds == null) {
			sourceIds = new boolean[4096];
			for(Object entry : Block.blockRegistry) {
				Block block = (Block) entry;
				sourceIds[Block.getIdFromBlock(block)] = isSource(block);
			}
		}
		column.sources.clear();
		ExtendedBlockStorage[] sections = column.chunk.getBlockStorageArray();
		for(int sectionY = 0; sectionY < sections.length; sectionY++) {
			ExtendedBlockStorage section = sections[sectionY];
			if(section == null || section.isEmpty()) continue;
			byte[] low = section.getBlockLSBArray();
			NibbleArray high = section.getBlockMSBArray();
			for(int pos = 0; pos < 4096; pos++) {
				int id = low[pos] & 255;
				if(high != null) id |= high.get(pos & 15, pos >> 8, pos >> 4 & 15) << 8;
				if(sourceIds[id]) column.sources.set(sectionY << 12 | pos);
			}
		}
	}

	@Override
	public void setRadiation(World world, int x, int y, int z, float rate) {
		changeDeposit(world, x, y, z, rate, false);
	}

	@Override
	public void incrementRad(World world, int x, int y, int z, float rate) {
		changeDeposit(world, x, y, z, rate, true);
	}

	private void changeDeposit(World world, int x, int y, int z, float rate, boolean add) {
		Field field = worlds.get(world);
		if(field == null || !RadiationConfig.enableChunkRads || !Float.isFinite(rate)) return;
		long key = columnKey(x >> 4, z >> 4);
		Column column = field.columns.get(key);
		if(column == null) return;
		int pos = position(x, MathHelper.clamp_int(y, 0, 255), z);
		float old = column.deposits.getOrDefault(pos, 0F);
		float changed = Math.min(MAX_DEPOSIT, add ? old + rate : rate);
		if(changed < MIN_RATE) changed = 0F;
		if(changed == old) return;
		if(changed > 0) column.deposits.put(pos, changed);
		else column.deposits.remove(pos);
		column.chunk.setChunkModified();
		if(column.deposits.isEmpty()) field.contaminated.remove(key);
		else field.contaminated.add(key);
		field.changed.add(key);
	}

	@Override
	public void emit(World world, int x, int y, int z, float rate, int duration) {
		Field field = worlds.get(world);
		if(field == null || !(rate > 0) || !Float.isFinite(rate) || y < 0 || y > 255) return;
		long key = columnKey(x >> 4, z >> 4);
		Column column = field.columns.get(key);
		if(column == null) return;
		TileEntity tile = column.chunk.getTileEntityUnsafe(x & 15, y, z & 15);
		if(tile == null || tile.isInvalid()) return;
		long now = world.getTotalWorldTime();
		int position = position(x, y, z);
		Emission emission = column.emissions.get(position);
		if(emission == null || emission.emitter != tile || now > emission.expires) {
			emission = new Emission(tile);
			column.emissions.put(position, emission);
			field.emitting.add(key);
			field.changed.add(key);
		}
		emission.rate = now == emission.tick ? emission.rate + rate : rate;
		emission.tick = now;
		emission.expires = now + duration;
	}

	@Override
	public void decrementRad(World world, int x, int y, int z, float rate) {
		Field field = worlds.get(world);
		if(field == null || !RadiationConfig.enableChunkRads || !(rate > 0)) return;
		// A scrubber can remove nearby deposits, including across a chunk edge.
		while(rate > 0) {
			int nearest = 8 * 8 + 1, px = x, py = y, pz = z;
			float strength = 0;
			for(int cx = (x - 8) >> 4; cx <= (x + 8) >> 4; cx++) {
				for(int cz = (z - 8) >> 4; cz <= (z + 8) >> 4; cz++) {
					Column column = field.columns.get(columnKey(cx, cz));
					if(column == null) continue;
					for(Map.Entry<Integer, Float> deposit : column.deposits.entrySet()) {
						int pos = deposit.getKey();
						int sx = (cx << 4) + (pos & 15), sy = pos >> 8, sz = (cz << 4) + (pos >> 4 & 15);
						int distance = distanceSquared(sx, sy, sz, x, y, z);
						if(distance >= nearest) continue;
						nearest = distance;
						px = sx;
						py = sy;
						pz = sz;
						strength = deposit.getValue();
					}
				}
			}
			if(strength == 0) return;
			float removed = Math.min(rate, strength);
			incrementRad(world, px, py, pz, -removed);
			rate -= removed;
		}
	}

	@Override
	public void updateSystem() {
		for(Field field : worlds.values()) {
			long now = field.world.getTotalWorldTime();
			Iterator<Long> emitting = field.emitting.iterator();
			while(emitting.hasNext()) {
				Column column = field.columns.get(emitting.next());
				column.emissions.values().removeIf(emission -> now > emission.expires || emission.emitter.isInvalid());
				if(column.emissions.isEmpty()) emitting.remove();
			}
			Iterator<Long> keys = field.contaminated.iterator();
			while(keys.hasNext()) {
				long key = keys.next();
				Column column = field.columns.get(key);
				Iterator<Map.Entry<Integer, Float>> deposits = column.deposits.entrySet().iterator();
				while(deposits.hasNext()) {
					Map.Entry<Integer, Float> entry = deposits.next();
					float rate = entry.getValue() * 0.99F - 0.005F;
					if(rate < MIN_RATE) deposits.remove();
					else entry.setValue(rate);
				}
				if(column.deposits.isEmpty()) keys.remove();
				column.chunk.setChunkModified();
				field.changed.add(key);
			}
		}
	}

	@Override
	public void handleWorldDestruction() {
		for(Field field : worlds.values()) {
			// Limit terrain edits to a fixed budget and test the local shielded dose rate.
			if(field.contaminated.isEmpty()) continue;
			World world = field.world;
			List<Long> selected = new ArrayList<>();
			Iterator<Long> it = field.contaminated.iterator();
			while(selected.size() < RadiationConfig.worldRad && it.hasNext()) {
				selected.add(it.next());
				it.remove();
			}
			field.contaminated.addAll(selected);
			for(long key : selected) {
				Chunk chunk = field.columns.get(key).chunk;
				int lx = world.rand.nextInt(16), lz = world.rand.nextInt(16);
				int x = (chunk.xPosition << 4) + lx, z = (chunk.zPosition << 4) + lz;
				int y = chunk.getHeightValue(lx, lz);
				float rate = getRadiation(world, x, y, z);
				Block surface = chunk.getBlock(lx, y - 1, lz);
				if(rate >= RadiationConfig.worldRadThreshold) {
					if(surface == Blocks.grass) world.setBlock(x, y - 1, z, ModBlocks.waste_earth);
					else if(surface.getMaterial() == Material.leaves && surface != ModBlocks.waste_leaves)
						world.setBlock(x, y - 1, z, ModBlocks.waste_leaves);
					if(chunk.getBlock(lx, y, lz) == Blocks.tallgrass) world.setBlockToAir(x, y, z);
				}
				if(rate > RadiationConfig.fogRad && RadiationConfig.fogCh > 0 && world.getTotalWorldTime() % 20 == 0
						&& world.rand.nextInt(RadiationConfig.fogCh) == 0) {
					PacketDispatcher.wrapper.sendToAllAround(new AuxParticlePacket(x, y, z, 3),
							new TargetPoint(world.provider.dimensionId, x, y, z, 100));
				}
			}
		}
	}

	@Override
	public void clearSystem(World world) {
		Field field = worlds.get(world);
		if(field == null) return;
		for(long key : field.contaminated) {
			Column column = field.columns.get(key);
			column.deposits.clear();
			column.chunk.setChunkModified();
		}
		field.contaminated.clear();
		field.samples.clear();
	}

	void blockChanged(Chunk chunk, int x, int y, int z) {
		if(chunk.worldObj.isRemote) return;
		Field field = worlds.get(chunk.worldObj);
		if(field == null) return;
		long key = columnKey(chunk.xPosition, chunk.zPosition);
		Column column = field.columns.get(key);
		if(column == null || column.chunk != chunk) return;
		field.refreshBlock(key, column, x, y, z);
	}

	private Field fieldFor(World world) {
		return worlds.computeIfAbsent(world, Field::new);
	}

	@Override
	public void receiveWorldLoad(WorldEvent.Load event) {
		if(!event.world.isRemote) fieldFor(event.world);
	}

	@Override
	public void receiveWorldUnload(WorldEvent.Unload event) {
		Field field = worlds.remove(event.world);
		savedDeposits.remove(event.world);
		if(field != null) event.world.removeWorldAccess(field);
	}

	@Override
	public void receiveChunkLoad(ChunkDataEvent.Load event) {
		if(event.world.isRemote) return;
		Chunk chunk = event.getChunk();
		NBTTagCompound data = event.getData();
		Map<Integer, Float> deposits = new HashMap<>();
		if(data.hasKey(DEPOSITS)) {
			NBTTagList list = data.getTagList(DEPOSITS, 10);
			for(int i = 0; i < list.tagCount(); i++) {
				NBTTagCompound value = list.getCompoundTagAt(i);
				addLoaded(deposits, value.getInteger("pos"), value.getFloat("rate"));
			}
		} else {
			migrate(chunk, data, deposits);
			if(!deposits.isEmpty()) chunk.setChunkModified();
		}
		savedDeposits.computeIfAbsent(event.world, world -> new WeakHashMap<>()).put(chunk, deposits);
	}

	private static void migrate(Chunk chunk, NBTTagCompound data, Map<Integer, Float> deposits) {
		boolean hasPrism = false;
		for(int sy = 0; sy < 16; sy++) hasPrism |= data.hasKey("hfr_prism_radiation_" + sy);
		if(data.hasKey("hfr_simple_radiation") && (!hasPrism || !RadiationConfig.enablePRISM)) {
			float rate = data.getFloat("hfr_simple_radiation");
			for(int x = 4; x < 16; x += 8) for(int z = 4; z < 16; z += 8)
				addLoaded(deposits, position(x, MathHelper.clamp_int(chunk.getHeightValue(x, z), 0, 255), z), rate);
			return;
		}
		for(int sy = 0; sy < 16; sy++) {
			float rate = data.getFloat((hasPrism ? "hfr_prism_radiation_" : "hfr_3d_radiation_") + sy);
			for(int x = 4; x < 16; x += 8) for(int z = 4; z < 16; z += 8)
				addLoaded(deposits, position(x, MathHelper.clamp_int(chunk.getHeightValue(x, z), sy << 4, (sy << 4) + 15), z), rate);
		}
	}

	private static void addLoaded(Map<Integer, Float> deposits, int pos, float rate) {
		if(pos >= 0 && pos <= 65535 && Float.isFinite(rate) && rate >= MIN_RATE)
			deposits.put(pos, Math.min(rate, MAX_DEPOSIT));
	}

	@Override
	public void receiveChunkReady(ChunkEvent.Load event) {
		if(event.world.isRemote) return;
		Chunk chunk = event.getChunk();
		Field field = fieldFor(event.world);
		Map<Integer, Float> deposits = savedDeposits.computeIfAbsent(event.world, world -> new WeakHashMap<>())
				.computeIfAbsent(chunk, c -> new HashMap<>());
		long key = columnKey(chunk.xPosition, chunk.zPosition);
		Column column = new Column(chunk, deposits);
		index(column);
		field.columns.put(key, column);
		if(!deposits.isEmpty()) field.contaminated.add(key);
		field.changed.add(key);
	}

	@Override
	public void receiveChunkSave(ChunkDataEvent.Save event) {
		WeakHashMap<Chunk, Map<Integer, Float>> worldDeposits = savedDeposits.get(event.world);
		if(worldDeposits == null) return;
		Map<Integer, Float> deposits = worldDeposits.get(event.getChunk());
		if(deposits == null) return;
		NBTTagList list = new NBTTagList();
		for(Map.Entry<Integer, Float> entry : deposits.entrySet()) {
			NBTTagCompound value = new NBTTagCompound();
			value.setInteger("pos", entry.getKey());
			value.setFloat("rate", entry.getValue());
			list.appendTag(value);
		}
		event.getData().setTag(DEPOSITS, list);
	}

	@Override
	public void receiveChunkUnload(ChunkEvent.Unload event) {
		Field field = worlds.get(event.world);
		if(field == null) return;
		Chunk chunk = event.getChunk();
		long key = columnKey(chunk.xPosition, chunk.zPosition);
		field.columns.remove(key);
		field.contaminated.remove(key);
		field.emitting.remove(key);
		field.changed.add(key);
		// Forge unloads the chunk before serializing it. Its deposits stay keyed to the Chunk until save.
	}

	private static long columnKey(int x, int z) { return (long) x << 32 | (z & 0xffffffffL); }
	private static int position(int x, int y, int z) { return y << 8 | (z & 15) << 4 | (x & 15); }

	private static final class Sample {
		final long tick;
		final float rate;
		Sample(long tick, float rate) { this.tick = tick; this.rate = rate; }
	}

	private static final class Emission {
		final TileEntity emitter;
		long tick = Long.MIN_VALUE;
		long expires;
		float rate;

		Emission(TileEntity emitter) { this.emitter = emitter; }
	}

	private static final class Column {
		final Chunk chunk;
		final BitSet sources = new BitSet();
		final Map<Integer, Emission> emissions = new HashMap<>();
		final Map<Integer, Float> deposits;

		Column(Chunk chunk, Map<Integer, Float> deposits) {
			this.chunk = chunk;
			this.deposits = deposits;
		}
	}

	private final class Field implements IWorldAccess {
		final World world;
		final Map<Long, Column> columns = new HashMap<>();
		final Set<Long> contaminated = new LinkedHashSet<>();
		final Set<Long> emitting = new HashSet<>();
		final Set<Long> changed = new HashSet<>();
		final Map<Long, Map<Integer, Sample>> samples = new LinkedHashMap<Long, Map<Integer, Sample>>(128, 0.75F, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<Long, Map<Integer, Sample>> eldest) { return size() > 128; }
		};

		Field(World world) {
			this.world = world;
			world.addWorldAccess(this);
		}

		void invalidateSamples() {
			if(changed.size() >= 16) samples.clear();
			else for(long key : changed) {
				int x = (int) (key >> 32), z = (int) key;
				for(int cx = x - 2; cx <= x + 2; cx++) for(int cz = z - 2; cz <= z + 2; cz++) samples.remove(columnKey(cx, cz));
			}
			changed.clear();
		}

		@Override
		public void markBlockForUpdate(int x, int y, int z) {
			if(y < 0 || y > 255) return;
			long key = columnKey(x >> 4, z >> 4);
			Column column = columns.get(key);
			if(column == null) return;
			refreshBlock(key, column, x & 15, y, z & 15);
		}

		void refreshBlock(long key, Column column, int x, int y, int z) {
			Block block = column.chunk.getBlock(x, y, z);
			int pos = position(x, y, z);
			column.sources.set(pos, isSource(block));
			Emission emission = column.emissions.get(pos);
			if(emission != null && column.chunk.getTileEntityUnsafe(x & 15, y, z & 15) != emission.emitter)
				column.emissions.remove(pos);
			changed.add(key);
		}

		@Override
		public void markBlockRangeForRenderUpdate(int x, int y, int z, int xx, int yy, int zz) {
			for(int cx = x >> 4; cx <= xx >> 4; cx++) for(int cz = z >> 4; cz <= zz >> 4; cz++) {
				long key = columnKey(cx, cz);
				if(columns.containsKey(key)) changed.add(key);
			}
		}

		@Override public void markBlockForRenderUpdate(int x, int y, int z) { markBlockForUpdate(x, y, z); }
		@Override public void onEntityCreate(Entity entity) { }
		@Override public void onEntityDestroy(Entity entity) { }
		@Override public void onStaticEntitiesChanged() { }
		@Override public void playSound(String sound, double x, double y, double z, float volume, float pitch) { }
		@Override public void playSoundToNearExcept(EntityPlayer player, String sound, double x, double y, double z, float volume, float pitch) { }
		@Override public void spawnParticle(String particle, double x, double y, double z, double vx, double vy, double vz) { }
		@Override public void playRecord(String record, int x, int y, int z) { }
		@Override public void broadcastSound(int sound, int x, int y, int z, int data) { }
		@Override public void playAuxSFX(EntityPlayer player, int effect, int x, int y, int z, int data) { }
		@Override public void destroyBlockPartially(int entity, int x, int y, int z, int progress) { }
	}
}
