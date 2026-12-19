package com.hbm.items.food;

import java.util.List;
import java.util.Locale;
import java.util.Random;

import com.hbm.lib.RefStrings;
import com.hbm.main.MainRegistry;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;

/** National menu and serving sizes. Append new entries to preserve saved item metadata. */
public enum RestaurantMenu {
    // The first offer must use the minimum price. Vanilla falls back to the first
    // affordable offer when its selected recipe index is zero.
    HAMBURGER(5, 0.63F, 5),
    BIG_MAC(9, 0.63F, 8),
    QUARTER_POUNDER(9, 0.63F, 8),
    DOUBLE_QUARTER(12, 0.63F, 11),
    DELUXE_QUARTER(10, 0.63F, 9),
    BACON_QUARTER(10, 0.63F, 9),
    MCDOUBLE(7, 0.63F, 6),
    DAILY_DOUBLE(8, 0.63F, 7),
    CHEESEBURGER(5, 0.63F, 5),
    DOUBLE_CHEESEBURGER(8, 0.63F, 7),
    MCCRISPY(8, 0.63F, 7),
    DELUXE_MCCRISPY(9, 0.63F, 8),
    SPICY_MCCRISPY(8, 0.63F, 7),
    SPICY_DELUXE(9, 0.63F, 8),
    FILET_O_FISH(6, 0.63F, 5),
    MCCHICKEN(6, 0.63F, 5),
    RANCH_WRAP(5, 0.63F, 5),
    SPICY_WRAP(5, 0.63F, 5),
    NUGGETS_4(5, 0.47F, 5),
    NUGGETS_6(7, 0.47F, 7),
    NUGGETS_10(11, 0.47F, 11),
    NUGGETS_20(15, 0.47F, 21),
    NUGGETS_40(15, 0.47F, 26),
    STRIPS_3(7, 0.58F, 6),
    STRIPS_4(8, 0.58F, 7),
    BACON_BISCUIT(7, 0.62F, 6),
    EGG_MCMUFFIN(6, 0.62F, 5),
    SAUSAGE_MCMUFFIN(6, 0.62F, 5),
    SAUSAGE_EGG_MCMUFFIN(7, 0.62F, 6),
    SAUSAGE_BISCUIT(6, 0.62F, 5),
    SAUSAGE_EGG_BISCUIT(7, 0.62F, 6),
    BACON_MCGRIDDLES(7, 0.62F, 6),
    SAUSAGE_MCGRIDDLES(6, 0.62F, 5),
    SAUSAGE_EGG_MCGRIDDLES(8, 0.62F, 7),
    BACON_BAGEL(7, 0.62F, 6),
    SAUSAGE_BAGEL(8, 0.62F, 7),
    STEAK_BAGEL(9, 0.62F, 8),
    PLAIN_BAGEL(4, 0.62F, 5),
    EGG_BAGEL(5, 0.62F, 5),
    EGG_BISCUIT(5, 0.62F, 5),
    BIG_BREAKFAST(10, 0.62F, 9),
    BIG_BREAKFAST_HOTCAKES(13, 0.62F, 12),
    HOTCAKES(6, 0.62F, 5),
    HOTCAKES_SAUSAGE(8, 0.62F, 7),
    SAUSAGE_BURRITO(5, 0.62F, 5),
    HASH_BROWNS(3, 0.62F, 5),
    OATMEAL(5, 0.62F, 5),
    FRIES_KIDS(2, 0.32F, 5),
    FRIES_SMALL(3, 0.35F, 5),
    FRIES_MEDIUM(4, 0.35F, 6),
    FRIES_LARGE(5, 0.35F, 7),
    APPLE_SLICES(2, 0.35F, 5),
    OREO_MCFLURRY(5, 0.35F, 6),
    OREO_MCFLURRY_MINI(3, 0.35F, 5),
    MMS_MCFLURRY(5, 0.35F, 6),
    MMS_MCFLURRY_MINI(3, 0.35F, 5),
    VANILLA_CONE(3, 0.26F, 5),
    CHOCOLATE_SHAKE_SMALL(4, 0.32F, 6, true),
    CHOCOLATE_SHAKE_MEDIUM(5, 0.32F, 7, true),
    CHOCOLATE_SHAKE_LARGE(6, 0.32F, 8, true),
    VANILLA_SHAKE_SMALL(4, 0.32F, 6, true),
    VANILLA_SHAKE_MEDIUM(5, 0.32F, 7, true),
    VANILLA_SHAKE_LARGE(6, 0.32F, 8, true),
    STRAWBERRY_SHAKE_SMALL(4, 0.32F, 6, true),
    STRAWBERRY_SHAKE_MEDIUM(5, 0.32F, 7, true),
    STRAWBERRY_SHAKE_LARGE(6, 0.32F, 8, true),
    FUDGE_SUNDAE(4, 0.32F, 6),
    CARAMEL_SUNDAE(4, 0.32F, 6),
    APPLE_PIE(4, 0.42F, 5),
    COOKIE(3, 0.39F, 5),
    ROAST_COFFEE_SMALL(1, 0.18F, 5, true),
    ROAST_COFFEE_MEDIUM(2, 0.18F, 6, true),
    ROAST_COFFEE_LARGE(3, 0.18F, 7, true),
    DECAF_COFFEE_SMALL(1, 0.18F, 5, true),
    DECAF_COFFEE_MEDIUM(2, 0.18F, 6, true),
    DECAF_COFFEE_LARGE(3, 0.18F, 7, true),
    HOT_TEA_SMALL(1, 0.18F, 5, true),
    HOT_TEA_MEDIUM(2, 0.18F, 6, true),
    HOT_TEA_LARGE(3, 0.18F, 7, true),
    HOT_CHOCOLATE_SMALL(3, 0.18F, 5, true),
    HOT_CHOCOLATE_MEDIUM(4, 0.18F, 6, true),
    HOT_CHOCOLATE_LARGE(5, 0.18F, 7, true),
    AMERICANO_SMALL(1, 0.18F, 5, true),
    AMERICANO_MEDIUM(2, 0.18F, 6, true),
    AMERICANO_LARGE(3, 0.18F, 7, true),
    CAPPUCCINO_SMALL(2, 0.18F, 5, true),
    CAPPUCCINO_MEDIUM(3, 0.18F, 6, true),
    CAPPUCCINO_LARGE(4, 0.18F, 7, true),
    VANILLA_CAPPUCCINO_SMALL(2, 0.18F, 5, true),
    VANILLA_CAPPUCCINO_MEDIUM(3, 0.18F, 6, true),
    VANILLA_CAPPUCCINO_LARGE(4, 0.18F, 7, true),
    CARAMEL_CAPPUCCINO_SMALL(2, 0.18F, 5, true),
    CARAMEL_CAPPUCCINO_MEDIUM(3, 0.18F, 6, true),
    CARAMEL_CAPPUCCINO_LARGE(4, 0.18F, 7, true),
    MOCHA_LATTE_SMALL(3, 0.18F, 5, true),
    MOCHA_LATTE_MEDIUM(4, 0.18F, 6, true),
    MOCHA_LATTE_LARGE(5, 0.18F, 7, true),
    LATTE_SMALL(2, 0.18F, 5, true),
    LATTE_MEDIUM(3, 0.18F, 6, true),
    LATTE_LARGE(4, 0.18F, 7, true),
    CARAMEL_LATTE_SMALL(3, 0.18F, 5, true),
    CARAMEL_LATTE_MEDIUM(4, 0.18F, 6, true),
    CARAMEL_LATTE_LARGE(5, 0.18F, 7, true),
    VANILLA_LATTE_SMALL(3, 0.18F, 5, true),
    VANILLA_LATTE_MEDIUM(4, 0.18F, 6, true),
    VANILLA_LATTE_LARGE(5, 0.18F, 7, true),
    CARAMEL_MACCHIATO_SMALL(3, 0.18F, 5, true),
    CARAMEL_MACCHIATO_MEDIUM(4, 0.18F, 6, true),
    CARAMEL_MACCHIATO_LARGE(5, 0.18F, 7, true),
    ICED_COFFEE_SMALL(2, 0.16F, 5, true),
    ICED_COFFEE_MEDIUM(3, 0.16F, 6, true),
    ICED_COFFEE_LARGE(4, 0.16F, 7, true),
    ICED_BLACK_COFFEE_SMALL(1, 0.16F, 5, true),
    ICED_BLACK_COFFEE_MEDIUM(2, 0.16F, 6, true),
    ICED_BLACK_COFFEE_LARGE(3, 0.16F, 7, true),
    ICED_CARAMEL_COFFEE_SMALL(2, 0.16F, 5, true),
    ICED_CARAMEL_COFFEE_MEDIUM(3, 0.16F, 6, true),
    ICED_CARAMEL_COFFEE_LARGE(4, 0.16F, 7, true),
    ICED_VANILLA_COFFEE_SMALL(2, 0.16F, 5, true),
    ICED_VANILLA_COFFEE_MEDIUM(3, 0.16F, 6, true),
    ICED_VANILLA_COFFEE_LARGE(4, 0.16F, 7, true),
    CARAMEL_FRAPPE_SMALL(4, 0.16F, 5, true),
    CARAMEL_FRAPPE_MEDIUM(5, 0.16F, 6, true),
    CARAMEL_FRAPPE_LARGE(6, 0.16F, 7, true),
    MOCHA_FRAPPE_SMALL(4, 0.16F, 5, true),
    MOCHA_FRAPPE_MEDIUM(5, 0.16F, 6, true),
    MOCHA_FRAPPE_LARGE(6, 0.16F, 7, true),
    ICED_MOCHA_LATTE_SMALL(3, 0.16F, 5, true),
    ICED_MOCHA_LATTE_MEDIUM(4, 0.16F, 6, true),
    ICED_MOCHA_LATTE_LARGE(5, 0.16F, 7, true),
    ICED_LATTE_SMALL(2, 0.16F, 5, true),
    ICED_LATTE_MEDIUM(3, 0.16F, 6, true),
    ICED_LATTE_LARGE(4, 0.16F, 7, true),
    ICED_CARAMEL_LATTE_SMALL(3, 0.16F, 5, true),
    ICED_CARAMEL_LATTE_MEDIUM(4, 0.16F, 6, true),
    ICED_CARAMEL_LATTE_LARGE(5, 0.16F, 7, true),
    ICED_CARAMEL_MACCHIATO_SMALL(3, 0.16F, 5, true),
    ICED_CARAMEL_MACCHIATO_MEDIUM(4, 0.16F, 6, true),
    ICED_CARAMEL_MACCHIATO_LARGE(5, 0.16F, 7, true),
    STRAWBERRY_BANANA_SMOOTHIE_SMALL(3, 0.16F, 5, true),
    STRAWBERRY_BANANA_SMOOTHIE_MEDIUM(4, 0.16F, 6, true),
    STRAWBERRY_BANANA_SMOOTHIE_LARGE(5, 0.16F, 7, true),
    MANGO_PINEAPPLE_SMOOTHIE_SMALL(3, 0.16F, 5, true),
    MANGO_PINEAPPLE_SMOOTHIE_MEDIUM(4, 0.16F, 6, true),
    MANGO_PINEAPPLE_SMOOTHIE_LARGE(5, 0.16F, 7, true),
    DRAGONBERRY_ENERGIZER(2, 0.16F, 5, true),
    LIGHT_DRAGONBERRY_ENERGIZER(1, 0.16F, 5, true),
    SPRITE_BERRY_BLAST_SMALL(2, 0.16F, 5, true),
    SPRITE_BERRY_BLAST_MEDIUM(3, 0.16F, 6, true),
    SPRITE_BERRY_BLAST_LARGE(4, 0.16F, 7, true),
    STRAWBERRY_WATERMELON_SMALL(2, 0.16F, 5, true),
    STRAWBERRY_WATERMELON_MEDIUM(3, 0.16F, 6, true),
    STRAWBERRY_WATERMELON_LARGE(4, 0.16F, 7, true),
    DIRTY_DR_PEPPER_SMALL(2, 0.16F, 5, true),
    DIRTY_DR_PEPPER_MEDIUM(3, 0.16F, 6, true),
    DIRTY_DR_PEPPER_LARGE(4, 0.16F, 7, true),
    VANILLA_COLA_SMALL(2, 0.16F, 5, true),
    VANILLA_COLA_MEDIUM(3, 0.16F, 6, true),
    VANILLA_COLA_LARGE(4, 0.16F, 7, true),
    LIGHT_VANILLA_COLA_SMALL(1, 0.16F, 5, true),
    LIGHT_VANILLA_COLA_MEDIUM(2, 0.16F, 6, true),
    LIGHT_VANILLA_COLA_LARGE(3, 0.16F, 7, true),
    MANGO_PINEAPPLE_REFRESHER_SMALL(2, 0.16F, 5, true),
    MANGO_PINEAPPLE_REFRESHER_MEDIUM(3, 0.16F, 6, true),
    MANGO_PINEAPPLE_REFRESHER_LARGE(4, 0.16F, 7, true),
    BLACKBERRY_PASSIONFRUIT_SMALL(2, 0.16F, 5, true),
    BLACKBERRY_PASSIONFRUIT_MEDIUM(3, 0.16F, 6, true),
    BLACKBERRY_PASSIONFRUIT_LARGE(4, 0.16F, 7, true),
    HI_C_ORANGE_DREAM_SMALL(2, 0.16F, 5, true),
    HI_C_ORANGE_DREAM_MEDIUM(3, 0.16F, 6, true),
    HI_C_ORANGE_DREAM_LARGE(4, 0.16F, 7, true),
    FANTA_ORANGE_DREAM_SMALL(2, 0.16F, 5, true),
    FANTA_ORANGE_DREAM_MEDIUM(3, 0.16F, 6, true),
    FANTA_ORANGE_DREAM_LARGE(4, 0.16F, 7, true),
    COCA_COLA_SMALL(2, 0.12F, 5, true),
    COCA_COLA_MEDIUM(3, 0.12F, 6, true),
    COCA_COLA_LARGE(4, 0.12F, 7, true),
    DIET_COKE_SMALL(0, 0.12F, 5, true),
    DIET_COKE_MEDIUM(0, 0.12F, 6, true),
    DIET_COKE_LARGE(0, 0.12F, 7, true),
    COKE_ZERO_SMALL(0, 0.12F, 5, true),
    COKE_ZERO_MEDIUM(0, 0.12F, 6, true),
    COKE_ZERO_LARGE(0, 0.12F, 7, true),
    SPRITE_SMALL(1, 0.12F, 5, true),
    SPRITE_MEDIUM(2, 0.12F, 6, true),
    SPRITE_LARGE(3, 0.12F, 7, true),
    HI_C_SMALL(2, 0.12F, 5, true),
    HI_C_MEDIUM(3, 0.12F, 6, true),
    HI_C_LARGE(4, 0.12F, 7, true),
    DR_PEPPER_SMALL(2, 0.12F, 5, true),
    DR_PEPPER_MEDIUM(3, 0.12F, 6, true),
    DR_PEPPER_LARGE(4, 0.12F, 7, true),
    LEMONADE_SMALL(2, 0.12F, 5, true),
    LEMONADE_MEDIUM(3, 0.12F, 6, true),
    LEMONADE_LARGE(4, 0.12F, 7, true),
    SWEET_TEA_SMALL(2, 0.12F, 5, true),
    SWEET_TEA_MEDIUM(3, 0.12F, 6, true),
    SWEET_TEA_LARGE(4, 0.12F, 7, true),
    ICED_TEA_SMALL(0, 0.12F, 5, true),
    ICED_TEA_MEDIUM(0, 0.12F, 6, true),
    ICED_TEA_LARGE(0, 0.12F, 7, true),
    FROZEN_PUNCH_SMALL(2, 0.17F, 5, true),
    FROZEN_PUNCH_MEDIUM(3, 0.17F, 6, true),
    FROZEN_PUNCH_LARGE(4, 0.17F, 7, true),
    FROZEN_COLA_SMALL(2, 0.17F, 5, true),
    FROZEN_COLA_MEDIUM(3, 0.17F, 6, true),
    FROZEN_COLA_LARGE(4, 0.17F, 7, true),
    FROZEN_FANTA_SMALL(2, 0.17F, 5, true),
    FROZEN_FANTA_MEDIUM(3, 0.17F, 6, true),
    FROZEN_FANTA_LARGE(4, 0.17F, 7, true),
    BOTTLED_WATER(0, 0.00F, 5, true),
    LOW_FAT_MILK(2, 0.22F, 5, true),
    CHOCOLATE_MILK(3, 0.25F, 5, true),
    ORANGE_JUICE(2, 0.20F, 5, true),
    APPLE_JUICE(2, 0.20F, 5, true),
    CREAMY_CHILI(0, 0.05F, 5),
    BARBECUE(0, 0.05F, 5),
    BUFFALO(0, 0.05F, 5),
    RANCH(0, 0.05F, 5),
    HONEY_MUSTARD(0, 0.05F, 5),
    SWEET_SOUR(0, 0.05F, 5),
    KETCHUP(0, 0.05F, 5),
    MAYONNAISE(0, 0.05F, 5),
    MUSTARD(0, 0.05F, 5),
    HONEY(0, 0.05F, 5),
    BIG_MAC_MEAL(15, 0.62F, 13),
    QUARTER_POUNDER_MEAL(15, 0.62F, 13),
    BACON_QUARTER_MEAL(16, 0.62F, 14),
    DELUXE_QUARTER_MEAL(16, 0.62F, 14),
    DOUBLE_QUARTER_MEAL(18, 0.62F, 16),
    CHEESEBURGER_MEAL(11, 0.62F, 10),
    NUGGETS_MEAL(17, 0.62F, 16),
    MCCRISPY_MEAL(14, 0.62F, 12),
    SPICY_MCCRISPY_MEAL(14, 0.62F, 12),
    DELUXE_MCCRISPY_MEAL(15, 0.62F, 13),
    SPICY_DELUXE_MEAL(15, 0.62F, 13),
    STRIPS_MEAL(13, 0.62F, 11),
    RANCH_WRAP_MEAL(11, 0.62F, 10),
    SPICY_WRAP_MEAL(11, 0.62F, 10),
    MIXED_WRAP_MEAL(11, 0.62F, 10),
    FILET_MEAL(12, 0.62F, 10),
    SAUSAGE_MCMUFFIN_MEAL(11, 0.62F, 11),
    EGG_MCMUFFIN_MEAL(10, 0.62F, 10),
    BACON_BISCUIT_MEAL(11, 0.62F, 11),
    SAUSAGE_BISCUIT_MEAL(11, 0.62F, 11),
    SAUSAGE_MCGRIDDLES_MEAL(10, 0.62F, 10),
    SAUSAGE_EGG_MCGRIDDLES_MEAL(12, 0.62F, 12),
    BACON_MCGRIDDLES_MEAL(11, 0.62F, 11),
    BURRITO_MEAL(9, 0.62F, 10),
    BACON_BAGEL_MEAL(11, 0.62F, 11),
    STEAK_BAGEL_MEAL(13, 0.62F, 13),
    HAMBURGER_HAPPY_MEAL(8, 0.52F, 9),
    NUGGETS_4_HAPPY_MEAL(8, 0.52F, 9),
    NUGGETS_6_HAPPY_MEAL(10, 0.52F, 9);

    private static final RestaurantMenu[] MENU = values();

    private static Item serving;
    private static Item takeout;

    private final String id = name().toLowerCase(Locale.ROOT);
    private final int hunger;
    private final float saturation;
    private final int price;
    private final boolean drink;

    RestaurantMenu(int hunger, float saturation, int price) {
        this(hunger, saturation, price, false);
    }

    RestaurantMenu(int hunger, float saturation, int price, boolean drink) {
        this.hunger = hunger;
        this.saturation = saturation;
        this.price = price;
        this.drink = drink;
    }

    public static void register() {
        serving = new Serving().setUnlocalizedName("restaurant_serving").setCreativeTab(MainRegistry.consumableTab);
        takeout = new Takeout().setUnlocalizedName("restaurant_takeout")
                .setTextureName(RefStrings.MODID + ":restaurant/takeout");
        GameRegistry.registerItem(serving, serving.getUnlocalizedName());
        GameRegistry.registerItem(takeout, takeout.getUnlocalizedName());
    }

    public static boolean hasAftereffects(ItemStack stack) {
        int damage = stack.getItemDamage();
        return stack.getItem() == serving && damage >= 0 && damage < MENU.length
                && MENU[damage] != BOTTLED_WATER && MENU[damage] != APPLE_SLICES;
    }

    public static MerchantRecipeList createOffers() {
        // The vanilla trade list packet stores the number of recipes in one unsigned byte.
        if(MENU.length > 255) throw new IllegalStateException("Restaurant menu exceeds the villager trade list limit");
        MerchantRecipeList offers = new MerchantRecipeList();
        for(RestaurantMenu entry : MENU) {
            offers.add(new MerchantRecipe(new ItemStack(Items.emerald, entry.price),
                    new ItemStack(takeout, 1, entry.ordinal())));
        }
        return offers;
    }

    private static RestaurantMenu fromDamage(int damage) {
        return damage >= 0 && damage < MENU.length ? MENU[damage] : MENU[0];
    }

    private ItemStack createServing() {
        return new ItemStack(serving, 1, ordinal());
    }

    private ItemStack fillOrder(Random random) {
        if(random.nextInt(5) == 0) return createServing();
        int substitute = random.nextInt(MENU.length - 1);
        return MENU[substitute < ordinal() ? substitute : substitute + 1].createServing();
    }

    private static final class Serving extends ItemFood {
        @SideOnly(Side.CLIENT) private IIcon[] icons;

        private Serving() {
            super(0, 0F, false);
            setHasSubtypes(true);
        }

        @Override public String getUnlocalizedName(ItemStack stack) {
            return super.getUnlocalizedName() + "." + fromDamage(stack.getItemDamage()).id;
        }

        @Override public int func_150905_g(ItemStack stack) {
            return fromDamage(stack.getItemDamage()).hunger;
        }

        @Override public float func_150906_h(ItemStack stack) {
            return fromDamage(stack.getItemDamage()).saturation;
        }

        @Override public EnumAction getItemUseAction(ItemStack stack) {
            return fromDamage(stack.getItemDamage()).drink ? EnumAction.drink : EnumAction.eat;
        }

        @Override public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
            RestaurantMenu entry = fromDamage(stack.getItemDamage());
            if(entry.drink || entry.hunger == 0 || player.canEat(false)) {
                player.setItemInUse(stack, getMaxItemUseDuration(stack));
            }
            return stack;
        }

        @Override @SideOnly(Side.CLIENT)
        public void getSubItems(Item item, CreativeTabs tab, List stacks) {
            for(RestaurantMenu entry : MENU) stacks.add(entry.createServing());
        }

        @Override @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister register) {
            icons = new IIcon[MENU.length];
            for(RestaurantMenu entry : MENU) {
                icons[entry.ordinal()] = register.registerIcon(RefStrings.MODID + ":restaurant/" + entry.id);
            }
        }

        @Override @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int damage) {
            return icons[fromDamage(damage).ordinal()];
        }
    }

    private static final class Takeout extends Item {
        private Takeout() {
            setHasSubtypes(true);
        }

        @Override public String getItemStackDisplayName(ItemStack stack) {
            String order = fromDamage(stack.getItemDamage()).createServing().getDisplayName();
            return StatCollector.translateToLocalFormatted("item.restaurant_takeout.name", order);
        }

        @Override public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
            if(world.isRemote) return stack;

            ItemStack food = fromDamage(stack.getItemDamage()).fillOrder(world.rand);
            if(--stack.stackSize == 0) return food;
            if(!player.inventory.addItemStackToInventory(food)) player.dropPlayerItemWithRandomChoice(food, false);
            return stack;
        }

        @Override @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
            lines.add(StatCollector.translateToLocal("item.restaurant_takeout.open"));
        }
    }
}
