package com.hbm.blocks.generic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.hbm.blocks.ModBlocks;
import com.hbm.items.ItemAmmoEnums.Ammo50BMG;
import com.hbm.items.ItemAmmoEnums.AmmoRocket;
import com.hbm.items.ItemAmmoEnums.AmmoStinger;
import com.hbm.items.ModItems;
import com.hbm.items.food.ItemConserve.EnumFoodType;
import com.hbm.main.MainRegistry;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class BlockCrate extends BlockFalling {

	private volatile List<ItemStack> lootPool;

	public BlockCrate(Material material) {
		super(material);
	}

	@Override
	public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
		ItemStack held = player.getHeldItem();
		if(held == null || held.getItem() != ModItems.crowbar) return false;

		if(!world.isRemote && world.getBlock(x, y, z) == this) {
			List<ItemStack> pool = getLootPool();
			if(!pool.isEmpty() && world.setBlockToAir(x, y, z)) {
				spawnLoot(world, x, y, z, pool);
				world.playSoundEffect(x, y, z, "hbm:block.crateBreak", 0.5F, 1.0F);
			}
		}
		return true;
	}

	private List<ItemStack> getLootPool() {
		if(lootPool == null) setDrops();
		return lootPool;
	}

	public void setDrops() {
		// Resolve items after the block and item registries have been populated.
		List<ItemStack> pool = new ArrayList<>();
		if(this == ModBlocks.crate) addSupplyLoot(pool);
		if(this == ModBlocks.crate_weapon) addWeaponLoot(pool);
		if(this == ModBlocks.crate_lead) addHazmatLoot(pool);
		if(this == ModBlocks.crate_metal) addMachineLoot(pool);
		if(this == ModBlocks.crate_red) addToListWithWeight(pool, ModItems.battery_spark, 1);

		validateLootPool(this, pool);
		lootPool = pool;
	}

	private static void addSupplyLoot(List<ItemStack> pool) {
		addToListWithWeight(pool, ModItems.syringe_metal_stimpak, 10);
		addToListWithWeight(pool, ModItems.syringe_antidote, 5);
		addToListWithWeight(pool, new ItemStack(ModItems.ammo_rocket, 4, AmmoRocket.STOCK.ordinal()), 5);
		addToListWithWeight(pool, new ItemStack(ModItems.canned_conserve, 3, EnumFoodType.BEEF.ordinal()), 10);
		addToListWithWeight(pool, ModItems.radaway, 5);
		addToListWithWeight(pool, new ItemStack(ModItems.plate_steel, 4), 8);
		addToListWithWeight(pool, new ItemStack(ModItems.plate_copper, 4), 8);
		addToListWithWeight(pool, new ItemStack(Blocks.torch, 8), 6);
	}

	private static void addWeaponLoot(List<ItemStack> pool) {
		addToListWithWeight(pool, ModItems.gun_rpg, 7);
		addToListWithWeight(pool, ModItems.gun_karl, 4);
		addToListWithWeight(pool, ModItems.gun_panzerschreck, 6);
		addToListWithWeight(pool, ModItems.gun_stinger, 7);
		addToListWithWeight(pool, ModItems.gun_ar15, 3);
	}

	private static void addHazmatLoot(List<ItemStack> pool) {
		addToListWithWeight(pool, ModItems.ingot_uranium, 10);
		addToListWithWeight(pool, ModItems.ingot_u238, 8);
		addToListWithWeight(pool, ModItems.ingot_plutonium, 7);
		addToListWithWeight(pool, ModItems.ingot_pu240, 6);
		addToListWithWeight(pool, ModItems.ingot_neptunium, 7);
		addToListWithWeight(pool, ModItems.ingot_uranium_fuel, 8);
		addToListWithWeight(pool, ModItems.ingot_plutonium_fuel, 7);
		addToListWithWeight(pool, ModItems.ingot_mox_fuel, 6);
		addToListWithWeight(pool, ModItems.nugget_uranium, 10);
		addToListWithWeight(pool, ModItems.nugget_u238, 8);
		addToListWithWeight(pool, ModItems.nugget_plutonium, 7);
		addToListWithWeight(pool, ModItems.nugget_pu240, 6);
		addToListWithWeight(pool, ModItems.nugget_neptunium, 7);
		addToListWithWeight(pool, ModItems.nugget_uranium_fuel, 8);
		addToListWithWeight(pool, ModItems.nugget_plutonium_fuel, 7);
		addToListWithWeight(pool, ModItems.nugget_mox_fuel, 6);
		addToListWithWeight(pool, ModItems.cell_deuterium, 8);
		addToListWithWeight(pool, ModItems.cell_tritium, 8);
		addToListWithWeight(pool, ModItems.cell_uf6, 8);
		addToListWithWeight(pool, ModItems.cell_puf6, 8);
		addToListWithWeight(pool, ModItems.pellet_rtg, 6);
		addToListWithWeight(pool, ModItems.pellet_rtg_weak, 7);
		addToListWithWeight(pool, ModItems.tritium_deuterium_cake, 5);
		addToListWithWeight(pool, ModItems.powder_yellowcake, 10);
	}

	private static void addMachineLoot(List<ItemStack> pool) {
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_press), 10);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_difurnace_off), 9);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_reactor_breeding), 6);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_nuke_furnace_off), 7);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_wood_burner), 10);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_diesel), 8);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_rtg_grey), 4);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.red_pylon), 9);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_battery), 8);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_lithium_battery), 5);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_electric_furnace_off), 8);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_assembler), 10);
		addToListWithWeight(pool, Item.getItemFromBlock(ModBlocks.machine_fluidtank), 7);
		addToListWithWeight(pool, ModItems.centrifuge_element, 6);
		addToListWithWeight(pool, ModItems.motor, 8);
		addToListWithWeight(pool, ModItems.coil_tungsten, 7);
		addToListWithWeight(pool, ModItems.photo_panel, 3);
		addToListWithWeight(pool, ModItems.coil_copper, 10);
		addToListWithWeight(pool, ModItems.tank_steel, 9);
		addToListWithWeight(pool, ModItems.blade_titanium, 3);
		addToListWithWeight(pool, ModItems.piston_selenium, 6);
	}

	public void dropItems(World world, int x, int y, int z) {
		if(world.isRemote) return;

		List<ItemStack> pool = getLootPool();
		if(!pool.isEmpty()) spawnLoot(world, x, y, z, pool);
	}

	private void spawnLoot(World world, int x, int y, int z, List<ItemStack> pool) {
		Random rand = world.rand;
		if(this == ModBlocks.crate_red) {
			for(ItemStack stack : pool) spawnStack(world, x, y, z, stack);
			return;
		}

		boolean weaponCrate = this == ModBlocks.crate_weapon;
		int rolls = weaponCrate ? 1 + rand.nextInt(2) : 3 + rand.nextInt(3);
		if(weaponCrate && rand.nextInt(100) == 34) rolls = 25;

		for(int i = 0; i < rolls; i++) {
			ItemStack stack = pool.get(rand.nextInt(pool.size()));
			spawnStack(world, x, y, z, stack);
			if(weaponCrate) spawnWeaponSupply(world, x, y, z, getWeaponAmmo(stack.getItem()));
		}
		if(weaponCrate) spawnWeaponSupply(world, x, y, z, new ItemStack(ModItems.ammo_container));
	}

	private static ItemStack getWeaponAmmo(Item weapon) {
		if(weapon == ModItems.gun_stinger) return new ItemStack(ModItems.ammo_stinger_rocket, 2, AmmoStinger.STOCK.ordinal());
		if(weapon == ModItems.gun_ar15) return new ItemStack(ModItems.ammo_50bmg, 16, Ammo50BMG.STOCK.ordinal());
		return new ItemStack(ModItems.ammo_rocket, 4, AmmoRocket.STOCK.ordinal());
	}

	private void spawnWeaponSupply(World world, int x, int y, int z, ItemStack stack) {
		if(isValidLoot(stack)) {
			spawnStack(world, x, y, z, stack);
		} else {
			MainRegistry.logger.warn("Skipping missing or invalid ammunition or equipment for {} at {}, {}, {}",
					getUnlocalizedName(), x, y, z);
		}
	}

	private static void spawnStack(World world, int x, int y, int z, ItemStack stack) {
		Random rand = world.rand;
		float offsetX = rand.nextFloat() * 0.8F + 0.1F;
		float offsetY = rand.nextFloat() * 0.8F + 0.1F;
		float offsetZ = rand.nextFloat() * 0.8F + 0.1F;

		EntityItem entity = new EntityItem(world, x + offsetX, y + offsetY, z + offsetZ, stack.copy());
		entity.motionX = (float) rand.nextGaussian() * 0.05F;
		entity.motionY = (float) rand.nextGaussian() * 0.05F + 0.2F;
		entity.motionZ = (float) rand.nextGaussian() * 0.05F;
		world.spawnEntityInWorld(entity);
	}

	static void validateLootPool(Block crate, List<ItemStack> pool) {
		int size = pool.size();
		pool.removeIf(stack -> !isValidLoot(stack));
		if(pool.size() != size) {
			MainRegistry.logger.warn("Removed {} loot entries with missing or unregistered items or invalid stack sizes from {}",
					size - pool.size(), crate.getUnlocalizedName());
		}
		if(pool.isEmpty()) {
			MainRegistry.logger.warn("Invalid loot pool for {}: no valid drops are registered. The crate cannot be opened.",
					crate.getUnlocalizedName());
		}
	}

	private static boolean isValidLoot(ItemStack stack) {
		return stack != null && stack.stackSize > 0 && stack.getItem() != null
				&& Item.itemRegistry.getNameForObject(stack.getItem()) != null;
	}

	public static void addToListWithWeight(List<ItemStack> list, Item item, int weight) {
		addToListWithWeight(list, new ItemStack(item), weight);
	}

	public static void addToListWithWeight(List<ItemStack> list, ItemStack stack, int weight) {
		for(int i = 0; i < weight; i++) list.add(stack);
	}
}
