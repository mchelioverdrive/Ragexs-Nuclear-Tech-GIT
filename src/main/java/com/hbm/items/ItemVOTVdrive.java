package com.hbm.items;

import java.util.List;

import com.hbm.config.SpaceConfig;
import com.hbm.dim.CelestialBody;
import com.hbm.dim.SolarSystem;
import com.hbm.dim.orbit.OrbitalStation;
import com.hbm.dim.trait.CBT_Atmosphere;
import com.hbm.dim.trait.CBT_Temperature;
import com.hbm.entity.missile.EntityRideableRocket;
import com.hbm.entity.missile.EntityRideableRocket.RocketState;
import com.hbm.lib.RefStrings;
import com.hbm.util.I18nUtil;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;

public class ItemVOTVdrive extends ItemEnumMulti {

	private IIcon[] IIcons;
	private IIcon baseIcon;

	public ItemVOTVdrive() {
		super(SolarSystem.Body.class, false, true);
		this.setMaxStackSize(1);
		this.canRepair = false;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean bool) {
		super.addInformation(stack, player, list, bool);

		Destination destination = getDestination(stack);

		if(destination.body == SolarSystem.Body.ORBIT) {
			String identifier = stack.stackTagCompound.getString("stationName");

			if(identifier.equals("")) identifier = "0x" + Integer.toHexString(new ChunkCoordIntPair(destination.x, destination.z).hashCode()).toUpperCase();

			list.add("Destination: ORBITAL STATION");
			list.add("Station: " + identifier);
			return;
		}

		int processingLevel = destination.body.getProcessingLevel();
		CelestialBody body = destination.body.getBody();

		list.add("Destination: " + EnumChatFormatting.AQUA + I18nUtil.resolveKey("body." + destination.body.name));
		addEnvironmentTooltip(body, list);

		if(!body.canLand) {
			if(!getProcessed(stack)) list.add(EnumChatFormatting.GOLD + "Process requirement: Level " + processingLevel);
			return;
		}

		if(destination.x == 0 && destination.z == 0) {
			list.add(EnumChatFormatting.GOLD + "Needs destination coordinates!");
		} else if(!getProcessed(stack)) {
			// Display processing level info if not processed
			list.add("Process requirement: Level " + processingLevel);
			list.add(EnumChatFormatting.GOLD + "Needs processing!");
			list.add("Target coordinates: " + destination.x + ", " + destination.z);
		} else {
			// Display destination info if processed
			list.add(EnumChatFormatting.GREEN + "Processed!");
			list.add("Target coordinates: " + destination.x + ", " + destination.z);
		}
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private void addEnvironmentTooltip(CelestialBody body, List list) {
		if(body == null) return;

		list.add(EnumChatFormatting.DARK_GRAY + (body.canLand ? "Dimension: " + body.dimensionId : I18nUtil.resolveKey("space.orbitOnly")));
		if(body.parent != null) {
			list.add(EnumChatFormatting.DARK_GRAY + "Orbits: " + displayBodyName(body.parent));
		}

		CBT_Atmosphere atmosphere = body.getTrait(CBT_Atmosphere.class);
		if(atmosphere != null) {
			double pressure = atmosphere.getPressure();
			list.add(EnumChatFormatting.GRAY + String.format(java.util.Locale.US,
					pressure > 0D && pressure < 0.001D ? "Pressure: %.2e atm" : "Pressure: %.3f atm", pressure));
			try {
				list.add(EnumChatFormatting.GRAY + "Main atmosphere: " + atmosphere.getMainFluid().getLocalizedName());
			} catch(Exception ignored) {
				list.add(EnumChatFormatting.GRAY + "Main atmosphere: unknown");
			}
		} else {
			list.add(EnumChatFormatting.GRAY + "Pressure: vacuum/trace");
		}

		CBT_Temperature temperature = body.getTrait(CBT_Temperature.class);
		if(temperature != null) {
			list.add(EnumChatFormatting.GRAY + String.format(java.util.Locale.US, "Mean temperature: %.0f C", temperature.degrees));
		}

		if(body.canLand) {
			list.add(EnumChatFormatting.GRAY + String.format(java.util.Locale.US, "Gravity: %.3f g", body.getSurfaceGravity() / 9.81F));
			if(body.surfaceRadiation > 0F)
				list.add(EnumChatFormatting.GRAY + String.format(java.util.Locale.US, "Open-sky radiation: %.2f RAD/s", body.surfaceRadiation));
		}

		if(body.hasRings) {
			list.add(EnumChatFormatting.GRAY + "Visible ring system");
		}
	}

	private String displayBodyName(CelestialBody body) {
		if(body == null) return "unknown";
		String key = "body." + body.name;
		return StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : body.name;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerIcons(IIconRegister iconRegister) {
		IIcons = new IIcon[4]; // Four unique icons for each processing level

		for (int i = 0; i < IIcons.length; i++) { // Change the loop to start from 0
			IIcons[i] = iconRegister.registerIcon(RefStrings.MODID + ":votv_f" + i);
		}

		baseIcon = iconRegister.registerIcon(RefStrings.MODID + ":votv_f0"); // Base icon for unprocessed drives
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IIcon getIconFromDamage(int metadata) {

		try {

			SolarSystem.Body destinationType = SolarSystem.Body.values()[metadata];

			if (destinationType == SolarSystem.Body.ORBIT)
				return baseIcon;

			int processingLevel = destinationType.getProcessingLevel();
			if (processingLevel >= 0 && processingLevel <= IIcons.length) {
				return IIcons[processingLevel]; // Subtract 1 to match array indexing
			}

			// Default to the base icon for unprocessed drives
			return baseIcon;

		} catch (ArrayIndexOutOfBoundsException e) {
			// Handle the case where metadata is out of bounds
			System.out.println("Invalid metadata for ItemVOTVdrive: " + metadata + ". Defaulting to base icon.");
			return baseIcon;
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	@SideOnly(Side.CLIENT)
	public void getSubItems(Item item, CreativeTabs tab, List list) {
		NBTTagCompound stackTag = new NBTTagCompound();
		stackTag.setInteger("x", 1);
		stackTag.setInteger("ax", 1);
		stackTag.setBoolean("Processed", true);
		for(int i = 0; i < theEnum.getEnumConstants().length; i++) {
			ItemStack stack = new ItemStack(item, 1, i);
			stack.stackTagCompound = stackTag;
			list.add(stack);
		}
	}

	public static Destination getDestination(ItemStack stack) {
		if(!stack.hasTagCompound())
			stack.stackTagCompound = new NBTTagCompound();

		SolarSystem.Body body = SolarSystem.Body.values()[stack.getItemDamage()];
		int x = stack.stackTagCompound.getInteger("x");
		int z = stack.stackTagCompound.getInteger("z");
		return new Destination(body, x, z);
	}

	public static Target getTarget(ItemStack stack, World world) {
		if(stack == null) {
			return new Target(null, false, false);
		}

		if(!stack.hasTagCompound())
			stack.stackTagCompound = new NBTTagCompound();

		Destination destination = getDestination(stack);

		if(destination.body == SolarSystem.Body.ORBIT) {
			if(world.isRemote) {
				CelestialBody body = CelestialBody.getBody(stack.stackTagCompound.getInteger("sDim"));
				boolean hasStation = stack.stackTagCompound.getBoolean("sHas");

				return new Target(body, true, hasStation);
			}

			OrbitalStation station = OrbitalStation.getStation(destination.x, destination.z);
			if(!station.hasStation) station.orbiting = CelestialBody.getBody(world);

			// The client can't get this information, so any time the server grabs it, serialize it to the itemstack
			stack.stackTagCompound.setString("stationName", station.name);
			stack.stackTagCompound.setInteger("sDim", station.orbiting.dimensionId);
			stack.stackTagCompound.setBoolean("sHas", station.hasStation);

			return new Target(station.orbiting, true, station.hasStation);
		} else {
			CelestialBody body = destination.body.getBody();
			return new Target(body, false, body.canLand);
		}
	}

	public static void setCoordinates(ItemStack stack, int x, int z) {
		if(!stack.hasTagCompound())
			stack.stackTagCompound = new NBTTagCompound();

		stack.stackTagCompound.setInteger("x", x);
		stack.stackTagCompound.setInteger("z", z);
	}

	public static int getProcessingTier(ItemStack stack) {
		SolarSystem.Body body = SolarSystem.Body.values()[stack.getItemDamage()];
		return body.getProcessingLevel();
	}

	public static boolean getProcessed(ItemStack stack) {
		if(!stack.hasTagCompound())
			stack.stackTagCompound = new NBTTagCompound();

		return stack.stackTagCompound.getBoolean("Processed");
	}

	public static void setProcessed(ItemStack stack, boolean processed) {
		if(!stack.hasTagCompound())
			stack.stackTagCompound = new NBTTagCompound();

		stack.stackTagCompound.setBoolean("Processed", processed);
	}

	// Returns an area for the Stardar to draw, so the player can pick a safe spot to land
	public static Destination getApproximateDestination(ItemStack stack) {
		if(!stack.hasTagCompound())
			stack.stackTagCompound = new NBTTagCompound();

		SolarSystem.Body body = SolarSystem.Body.values()[stack.getItemDamage()];
		if(!stack.stackTagCompound.hasKey("ax") || !stack.stackTagCompound.hasKey("az")) {
			stack.stackTagCompound.setInteger("ax", itemRand.nextInt(SpaceConfig.maxProbeDistance * 2) - SpaceConfig.maxProbeDistance);
			stack.stackTagCompound.setInteger("az", itemRand.nextInt(SpaceConfig.maxProbeDistance * 2) - SpaceConfig.maxProbeDistance);
		}
		int ax = stack.stackTagCompound.getInteger("ax");
		int az = stack.stackTagCompound.getInteger("az");
		return new Destination(body, ax, az);
	}

	public static void markCopied(ItemStack stack) {
		if(!stack.hasTagCompound())
			stack.stackTagCompound = new NBTTagCompound();

		stack.stackTagCompound.setBoolean("copied", true);
	}

	public static boolean wasCopied(ItemStack stack) {
		if(!stack.hasTagCompound()) return false;
		return stack.stackTagCompound.getBoolean("copied");
	}

	@Override
	public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
		boolean isProcessed = getProcessed(stack);
		SolarSystem.Body target = getDestination(stack).body;
		boolean rocketDestination = target == SolarSystem.Body.ORBIT || target.getBody().canLand;
		boolean onDestination = rocketDestination && world.provider.dimensionId == target.getDimensionId();

		// If we're on the body (or in creative), immediately process
		if(!isProcessed && (player.capabilities.isCreativeMode || onDestination)) {
			isProcessed = true;
			setProcessed(stack, true);
		}

		ItemStack newStack = stack;

		if(isProcessed && rocketDestination && player.ridingEntity instanceof EntityRideableRocket) {
			EntityRideableRocket rocket = (EntityRideableRocket) player.ridingEntity;

			if(rocket.getRocket().stages.size() > 0 || world.provider.dimensionId == SpaceConfig.orbitDimension || rocket.isReusable()) {
				if(rocket.getState() == RocketState.LANDED || rocket.getState() == RocketState.AWAITING) {
					// Replace our held stack with the rocket drive and place our held drive into the rocket
					if(rocket.navDrive != null) {
						newStack = rocket.navDrive;
					} else {
						newStack.stackSize = 0;
					}

					rocket.navDrive = stack.copy();
					rocket.navDrive.stackSize = 1;

					if(!world.isRemote) {
						rocket.setState(RocketState.AWAITING);
					}

					world.playSoundEffect(player.posX, player.posY, player.posZ, "hbm:item.upgradePlug", 1.0F, 1.0F);
				}
			}
		}

		return newStack;
	}


	@Override
	public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float fx, float fy, float fz) {
		Destination destination = getDestination(stack);
		if(destination.body == SolarSystem.Body.ORBIT || !destination.body.getBody().canLand)
			return false;

		boolean onDestination = world.provider.dimensionId == destination.body.getDimensionId();
		if(!onDestination)
			return false;

		setCoordinates(stack, x, z);
		setProcessed(stack, true);

		if(!world.isRemote)
			player.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "" + EnumChatFormatting.ITALIC + "Set landing coordinates to: " + x + ", " + z));

		return true;
	}

	public static class Destination {

		public int x;
		public int z;
		public SolarSystem.Body body;

		public Destination(SolarSystem.Body body, int x, int z) {
			this.body = body;
			this.x = x;
			this.z = z;
		}

		public ChunkCoordIntPair getChunk() {
			return new ChunkCoordIntPair(x >> 4, z >> 4);
		}

	}

	public static class Target {

		public CelestialBody body;
		public boolean inOrbit;
		public boolean isValid;

		public Target(CelestialBody body, boolean inOrbit, boolean isValid) {
			this.body = body;
			this.inOrbit = inOrbit;
			this.isValid = isValid;
		}

	}

}
