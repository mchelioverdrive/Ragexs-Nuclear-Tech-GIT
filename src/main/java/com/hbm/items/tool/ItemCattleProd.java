package com.hbm.items.tool;

import java.util.List;

import api.hbm.energymk2.EnergyUnits;
import com.hbm.config.ToolConfig;
import com.hbm.handler.GeminiCaptures;
import com.hbm.handler.WoodcrawlerCaptures;
import com.hbm.handler.restraint.Restraints;
import com.hbm.items.machine.ItemBattery;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.EntityInteractEvent;

public final class ItemCattleProd extends ItemBattery {
	private static final long DISCHARGE = EnergyUnits.joulesToQuanta(25);
	private static final String NEXT_USE = "cattleProdNextUse";

	public ItemCattleProd() {
		super(20 * DISCHARGE, DISCHARGE, 0);
		setMaxStackSize(1);
		setFull3D();
	}

	@Override
	public long getStoredEnergyQuanta(ItemStack stack) {
		return stack.hasTagCompound() ? super.getStoredEnergyQuanta(stack) : 0;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
		lines.add(StatCollector.translateToLocalFormatted("item.cattle_prod.charge",
				EnergyUnits.formatJoules(getStoredEnergyQuanta(stack)), EnergyUnits.formatJoules(maxCharge)));
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void useOnLivestock(EntityInteractEvent event) {
		EntityPlayer player = event.entityPlayer;
		ItemStack stack = player.getHeldItem();
		if(stack == null || stack.getItem() != this || !(event.target instanceof EntityCow
				|| event.target instanceof EntitySheep || event.target instanceof EntityPig
				|| event.target instanceof EntityChicken || event.target instanceof EntityHorse)) return;
		event.setCanceled(true);
		if(player.worldObj.isRemote || !player.isEntityAlive() || Restraints.blocked(player)) return;

		EntityAnimal animal = (EntityAnimal) event.target;
		if(animal.worldObj != player.worldObj || !canFlee(animal)
				|| player.getDistanceSqToEntity(animal) > 25D || !player.canEntityBeSeen(animal)) return;

		long now = MinecraftServer.getServer().worldServerForDimension(0).getTotalWorldTime();
		if(stack.hasTagCompound() && now < stack.getTagCompound().getLong(NEXT_USE)) return;
		if(getStoredEnergyQuanta(stack) < DISCHARGE) {
			player.addChatMessage(new ChatComponentTranslation("item.cattle_prod.empty"));
			return;
		}

		extractEnergyQuanta(stack, DISCHARGE);
		stack.getTagCompound().setLong(NEXT_USE, now + ToolConfig.cattleProdCooldownTicks);
		player.inventory.markDirty();

		FleeTask flee = null;
		for(Object entry : animal.tasks.taskEntries) {
			EntityAIBase action = ((EntityAITaskEntry) entry).action;
			if(action instanceof FleeTask) {
				flee = (FleeTask) action;
				break;
			}
		}
		if(flee == null) {
			flee = new FleeTask(animal);
			animal.tasks.addTask(0, flee);
		}
		flee.redirect(player);
		WorldServer world = (WorldServer) animal.worldObj;
		world.playSoundAtEntity(animal, "hbm:weapon.sparkShoot", 0.55F, 1.25F);
		world.func_147487_a("fireworksSpark", animal.posX, animal.boundingBox.minY + animal.height * 0.6D,
				animal.posZ, 8, animal.width * 0.25D, 0.15D, animal.width * 0.25D, 0.06D);
	}

	private static boolean canFlee(EntityAnimal animal) {
		return animal.isEntityAlive() && !animal.isRiding() && animal.riddenByEntity == null
				&& !Restraints.blocked(animal) && GeminiCaptures.available(animal) && WoodcrawlerCaptures.available(animal);
	}

	private static final class FleeTask extends EntityAIBase {
		private final EntityAnimal animal;
		private Vec3 origin;
		private PathEntity path;
		private int expires;
		private int nextSearch;

		FleeTask(EntityAnimal animal) {
			this.animal = animal;
			setMutexBits(1);
		}

		void redirect(EntityPlayer player) {
			resetTask();
			origin = Vec3.createVectorHelper(player.posX, player.boundingBox.minY, player.posZ);
			expires = animal.ticksExisted + ToolConfig.cattleProdDurationTicks;
			nextSearch = animal.ticksExisted;
		}

		@Override
		public boolean shouldExecute() {
			if(animal.ticksExisted >= expires || animal.ticksExisted < nextSearch || !canFlee(animal)) return false;
			nextSearch = animal.ticksExisted + 10;
			int radius = MathHelper.ceiling_float_int(animal.getNavigator().getPathSearchRange()) + 9;
			int x = MathHelper.floor_double(animal.posX);
			int z = MathHelper.floor_double(animal.posZ);
			if(!animal.worldObj.checkChunksExist(x - radius, 0, z - radius, x + radius, 0, z + radius)) return false;
			Vec3 destination = RandomPositionGenerator.findRandomTargetBlockAwayFrom(animal, 6, 4, origin);
			if(destination == null) return false;
			path = animal.getNavigator().getPathToXYZ(destination.xCoord, destination.yCoord, destination.zCoord);
			return path != null;
		}

		@Override
		public void startExecuting() {
			if(!animal.getNavigator().setPath(path, ToolConfig.cattleProdFleeSpeed)) path = null;
			else path = animal.getNavigator().getPath();
		}

		@Override
		public boolean continueExecuting() {
			return animal.ticksExisted < expires && path != null && animal.getNavigator().getPath() == path
					&& !animal.getNavigator().noPath() && canFlee(animal);
		}

		@Override
		public void resetTask() {
			if(path != null && animal.getNavigator().getPath() == path) animal.getNavigator().clearPathEntity();
			path = null;
		}
	}
}
