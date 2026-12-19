package com.hbm.config;

import com.hbm.items.ModItems;
import com.hbm.items.food.ItemConserve.EnumFoodType;
import com.hbm.items.food.RestaurantMenu;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraftforge.common.config.Configuration;

import java.util.function.Supplier;

public final class FoodAftereffectConfig {

	private FoodAftereffectConfig() { }

	public enum Effect {
		NAUSEA("nausea", Potion.confusion),
		WEAKNESS("weakness", Potion.weakness),
		HUNGER("hunger", Potion.hunger),
		FATIGUE("fatigue", Potion.digSlowdown);

		public final String key;
		public final Potion potion;

		Effect(String key, Potion potion) {
			this.key = key;
			this.potion = potion;
		}
	}

	public enum Food {
		FLESH_BURGER("flesh_burger", () -> ModItems.flesh_burger, 12, 0, 45, 0),
		NUGGET("nugget", () -> ModItems.nugget, 0, 0, 25, 0),
		PIZZA("canned_pizza", EnumFoodType.PIZZA, 0, 0, 40, 0),
		HOTDOGS("canned_hotdogs", EnumFoodType.HOTDOGS, 0, 0, 30, 0),
		CHINESE("canned_chinese", EnumFoodType.CHINESE, 0, 0, 30, 0),
		SMART("can_smart", () -> ModItems.can_smart, 8, 0, 0, 30),
		CREATURE("can_creature", () -> ModItems.can_creature, 0, 25, 0, 45),
		REDBOMB("can_redbomb", () -> ModItems.can_redbomb, 0, 20, 0, 40),
		OVERCHARGE("can_overcharge", () -> ModItems.can_overcharge, 12, 30, 0, 60),
		MCDONALDS("mcdonalds", () -> null, 12, 20, 35, 0);

		private final String key;
		private final Supplier<Item> item;
		private final int metadata;
		private final int[] defaults;
		private final int[] seconds;

		Food(String key, Supplier<Item> item, int nausea, int weakness, int hunger, int fatigue) {
			this(key, item, 0, nausea, weakness, hunger, fatigue);
		}

		Food(String key, EnumFoodType variant, int nausea, int weakness, int hunger, int fatigue) {
			this(key, () -> ModItems.canned_conserve, variant.ordinal(), nausea, weakness, hunger, fatigue);
		}

		Food(String key, Supplier<Item> item, int metadata, int nausea, int weakness, int hunger, int fatigue) {
			this.key = key;
			this.item = item;
			this.metadata = metadata;
			this.defaults = new int[] { nausea, weakness, hunger, fatigue };
			this.seconds = defaults.clone();
		}

		public int durationTicks(Effect effect) {
			return seconds[effect.ordinal()] * 20;
		}

		public static Food forStack(ItemStack stack) {
			if(RestaurantMenu.hasAftereffects(stack)) return MCDONALDS;
			for(Food food : values()) {
				if(stack.getItem() == food.item.get() && stack.getItemDamage() == food.metadata) return food;
			}
			return null;
		}
	}

	public static void loadFromConfig(Configuration config) {
		for(Food food : Food.values()) {
			String category = "food_aftereffects." + food.key;
			for(Effect effect : Effect.values()) {
				int index = effect.ordinal();
				food.seconds[index] = config.getInt(effect.key + "Seconds", category, food.defaults[index], 0, 300,
						"Level I aftereffect duration in seconds. Set to 0 to disable this effect for this item.");
			}
		}
	}
}
