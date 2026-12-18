package com.hbm.tileentity.machine;

import api.hbm.energymk2.EnergyUnits;
import java.util.Iterator;
import java.util.List;

import com.hbm.config.GeneralConfig;
import com.hbm.config.WorldConfig;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.machine.MachineDirtyCause;
import com.hbm.machine.MachineExecutionStrategy;
import com.hbm.tileentity.INBTPacketReceiver;
import com.hbm.tileentity.TileEntityLoadedBase;

import api.hbm.fluid.IFluidStandardReceiver;
import api.hbm.energymk2.IEnergyReceiverMK2;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityTracker;
import net.minecraft.entity.EntityTrackerEntry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IntHashMap;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

public class TileEntityMachineTeleporter extends TileEntityLoadedBase implements IEnergyReceiverMK2, IFluidStandardReceiver, INBTPacketReceiver {
	private static final int TASK_TRANSFER = 1;
	private boolean runtimeEnergyMutation;

	public long energyQuanta = 0;
	public int targetX = -1;
	public int targetY = -1;
	public int targetZ = -1;
	public int targetDim = 0;
	public static final int maxPower = 1_500_000;
	public static final int consumption = 1_000_000;
	public static final int flucu = 100;

	public FluidTank tank;

	public TileEntityMachineTeleporter() {
		tank = new FluidTank(Fluids.NMASS, 16000);
		tank.setChangeListener(changed -> { if(worldObj != null && !worldObj.isRemote) markMachineFluidDirty(); });
		
	}

	@Override
	public void updateEntity() {
		if(worldObj.isRemote) {

			if(this.targetY != -1 && energyQuanta >= consumption && this.tank.getFill() >= flucu) {
				double x = xCoord + 0.5 + worldObj.rand.nextGaussian() * 0.25D;
				double y = yCoord + 1 + worldObj.rand.nextDouble() * 2D;
				double z = zCoord + 0.5 + worldObj.rand.nextGaussian() * 0.25D;
				worldObj.spawnParticle("reddust", x, y, z, 0.4F, 0.8F, 1F);
			}
		}
	}

	@Override
	public int getMachineExecutionStrategies() {
		return MachineExecutionStrategy.EVENT_DRIVEN | MachineExecutionStrategy.SCHEDULED | MachineExecutionStrategy.COARSE_20;
	}

	public void setTarget(int x, int y, int z, int dimension) {
		targetX = x;
		targetY = y;
		targetZ = z;
		targetDim = dimension;
		markDirty();
		markMachineDirty(MachineDirtyCause.CONFIGURATION);
	}

	@Override
	public void onMachineRuntimeDirty(int causes) {
		if(worldObj == null || worldObj.isRemote) return;
		sendRuntimePacket();
		if(targetY != -1 && energyQuanta >= consumption)
			this.scheduleMachineTransition(worldObj.getTotalWorldTime() + 1L, TASK_TRANSFER, 0);
	}

	@Override
	public void onMachineScheduledTransition(int taskType, int taskSlot, long dueTick) {
		if(taskType != TASK_TRANSFER || taskSlot != 0 || worldObj == null || worldObj.isRemote) return;
		if(targetY != -1 && energyQuanta >= consumption) {
			List<Entity> entities = worldObj.getEntitiesWithinAABB(Entity.class, AxisAlignedBB.getBoundingBox(xCoord + 0.25, yCoord, zCoord + 0.25, xCoord + 0.75, yCoord + 2, zCoord + 0.75));
			runtimeEnergyMutation = true;
			try { for(Entity entity : entities) teleport(entity); }
			finally { runtimeEnergyMutation = false; }
			sendRuntimePacket();
			if(energyQuanta >= consumption) this.scheduleMachineTransition(worldObj.getTotalWorldTime() + 1L, TASK_TRANSFER, 0);
		}
	}

	@Override
	public void onMachineCoarsePoll(int cadence) {
		if(cadence != 20 || worldObj == null || worldObj.isRemote) return;
		this.subscribeToAllAround(tank.getTankType(), this);
		for(ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) this.trySubscribe(worldObj, xCoord + dir.offsetX, yCoord + dir.offsetY, zCoord + dir.offsetZ, dir);
		onMachineRuntimeDirty(0);
	}

	private void sendRuntimePacket() {
		NBTTagCompound data = new NBTTagCompound();
		tank.writeToNBT(data, "t");
		EnergyUnits.writeEnergyQuanta(data, energyQuanta);
		data.setIntArray("target", new int[] {targetX, targetY, targetZ, targetDim});
		INBTPacketReceiver.networkPack(this, data, 15);
	}

	@Override
	public void networkUnpack(NBTTagCompound nbt) {
		this.energyQuanta = EnergyUnits.readEnergyQuanta(nbt, "power");
		int[] target = nbt.getIntArray("target");
		this.targetX = target[0];
		this.targetY = target[1];
		this.targetZ = target[2];
		this.targetDim = target[3];
		this.tank.readFromNBT(nbt, "t");

	}

	@Override
	public void readFromNBT(NBTTagCompound nbt) {
		super.readFromNBT(nbt);

		energyQuanta = EnergyUnits.readEnergyQuanta(nbt, "power");
		targetX = nbt.getInteger("x1");
		targetY = nbt.getInteger("y1");
		targetZ = nbt.getInteger("z1");
		targetDim = nbt.getInteger("dim");
		this.tank.readFromNBT(nbt, "tt");

	}

	@Override
	public void writeToNBT(NBTTagCompound nbt) {
		super.writeToNBT(nbt);
		
		EnergyUnits.writeEnergyQuanta(nbt, energyQuanta);
		nbt.setInteger("x1", targetX);
		nbt.setInteger("y1", targetY);
		nbt.setInteger("z1", targetZ);
		nbt.setInteger("dim", targetDim);
		tank.writeToNBT(nbt, "tt");

	}

	public void teleport(Entity entity) {
		if(com.hbm.world.underworld.UnderworldRestrictions.confined(entity)) return;
		
		if(this.energyQuanta < consumption) return;
		if(entity.dimension != this.targetDim && tank.getFill() < flucu) return; // N-MASS is required for cross-dimension teleporting
		worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1.5, zCoord + 0.5, "mob.endermen.portal", 1.0F, 1.0F);

		if(entity.dimension != this.targetDim) {
			this.tank.setFill(this.tank.getFill() - flucu);
		}
		
		if((entity instanceof EntityPlayerMP)) {
			
			EntityPlayerMP player = (EntityPlayerMP) entity;
			if(entity.dimension == this.targetDim) {
				player.setPositionAndUpdate(this.targetX + 0.5D, this.targetY + 1.5D + entity.getYOffset(), this.targetZ + 0.5D);
			} else {
				teleportPlayerInterdimensionally(player, this.targetX + 0.5D, this.targetY + 1.5D + entity.getYOffset(), this.targetZ + 0.5D, this.targetDim);
			}
			
		} else {
			
			if(entity.dimension == this.targetDim) {
				entity.setPositionAndRotation(this.targetX + 0.5D, this.targetY + 1.5D + entity.getYOffset(), this.targetZ + 0.5D, entity.rotationYaw, entity.rotationPitch);
				
				try {
					EntityTracker entitytracker = ((WorldServer)worldObj).getEntityTracker();
					IntHashMap map = ReflectionHelper.getPrivateValue(EntityTracker.class, entitytracker, "trackedEntityIDs", "field_72794_c");
					EntityTrackerEntry entry = (EntityTrackerEntry) map.lookup(entity.getEntityId());
					int yawByte = MathHelper.floor_float(entity.rotationYaw * 256.0F / 360.0F);
					int pitchByte = MathHelper.floor_float(entity.rotationPitch * 256.0F / 360.0F);
					int x32 = entity.myEntitySize.multiplyBy32AndRound(entity.posX);
					int y32 = MathHelper.floor_double(entity.posY * 32.0D);
					int z32 = entity.myEntitySize.multiplyBy32AndRound(entity.posZ);
					entry.func_151259_a(new S18PacketEntityTeleport(entity.getEntityId(), x32, y32, z32, (byte)yawByte, (byte)pitchByte));
				} catch(Exception ex) { }
			} else {
				teleportEntityInterdimensionally(entity, this.targetX + 0.5D, this.targetY + 1.5D + entity.getYOffset(), this.targetZ + 0.5D, this.targetDim);
			}
		}
		
		worldObj.playSoundEffect(entity.posX, entity.posY, entity.posZ, "mob.endermen.portal", 1.0F, 1.0F);
		
		this.setStoredEnergyQuanta(this.energyQuanta - consumption);
		this.markDirty();
	}
	
	/** Teleports a player to a different dimension, gracefully copied from ServerConfigurationManager */
	public static boolean teleportPlayerInterdimensionally(EntityPlayerMP player, double x, double y, double z, int dim) {
		if(com.hbm.world.underworld.UnderworldRestrictions.confined(player)) return false;
		
		int prevDim = player.dimension;
		WorldServer prevWorld = player.mcServer.worldServerForDimension(prevDim);
		WorldServer newWorld = player.mcServer.worldServerForDimension(dim);
		player.dimension = dim;
		
		if(newWorld == null) return false;

		ServerConfigurationManager man = player.mcServer.getConfigurationManager();
		NetHandlerPlayServer net = player.playerNetServerHandler;
		net.sendPacket(new S07PacketRespawn(player.dimension, player.worldObj.difficultySetting, newWorld.getWorldInfo().getTerrainType(), player.theItemInWorldManager.getGameType()));
		prevWorld.removePlayerEntityDangerously(player);
		player.isDead = false;
		
		if(player.isEntityAlive()) {
			player.setLocationAndAngles(x, y, z, player.rotationYaw, player.rotationPitch);
			newWorld.spawnEntityInWorld(player);
			newWorld.updateEntityWithOptionalForce(player, false);
		}
		
		player.setWorld(newWorld);
		
		man.func_72375_a(player, prevWorld);
		net.setPlayerLocation(player.posX, player.posY, player.posZ, player.rotationYaw, player.rotationPitch);
		player.theItemInWorldManager.setWorld(newWorld);
		man.updateTimeAndWeatherForPlayer(player, newWorld);
		man.syncPlayerInventory(player);
		Iterator iterator = player.getActivePotionEffects().iterator();

		while(iterator.hasNext()) {
			PotionEffect potioneffect = (PotionEffect) iterator.next();
			player.playerNetServerHandler.sendPacket(new S1DPacketEntityEffect(player.getEntityId(), potioneffect));
		}
		FMLCommonHandler.instance().firePlayerChangedDimensionEvent(player, prevDim, dim);
		return true;
	}
	
	/** Teleports non-player entities to different dimensions, gracefully copied from Entity */
	public static boolean teleportEntityInterdimensionally(Entity oldEntity, double x, double y, double z, int dim) {

		MinecraftServer minecraftserver = MinecraftServer.getServer();
		WorldServer newWorld = minecraftserver.worldServerForDimension(dim);
		
		if(newWorld == null) return false;

		oldEntity.worldObj.removeEntity(oldEntity);
		oldEntity.isDead = false;
		
		Entity entity = EntityList.createEntityByName(EntityList.getEntityString(oldEntity), newWorld);

		if(entity != null) {
			entity.copyDataFrom(oldEntity, true);
			entity.setLocationAndAngles(x, y, z, entity.rotationYaw, entity.rotationPitch);
			newWorld.updateEntityWithOptionalForce(entity, false);
			entity.setWorld(newWorld);
			
			IChunkProvider provider = newWorld.getChunkProvider();
			provider.loadChunk(((int) Math.floor(x)) >> 4, ((int) Math.floor(z)) >> 4);
			newWorld.spawnEntityInWorld(entity);
		}

		oldEntity.isDead = true;
		newWorld.resetUpdateEntityTick();
		
		return true;
	}

	@Override
	public void setStoredEnergyQuanta(long i) {
		if(this.energyQuanta == i) return;
		this.energyQuanta = i;
		this.markPowerNetDirty();
		if(!runtimeEnergyMutation) this.markMachineEnergyDirty();
	}

	@Override
	public long getStoredEnergyQuanta() {
		return energyQuanta;
	}

	@Override
	public long getEnergyCapacityQuanta() {
		return maxPower;
	}

	@Override
	public FluidTank[] getAllTanks() {
		return new FluidTank[] {tank};
	}

	@Override
	public FluidTank[] getReceivingTanks() {
		return new FluidTank[] {tank};
	}
}
