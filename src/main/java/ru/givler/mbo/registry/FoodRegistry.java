package ru.givler.mbo.registry;

import ru.givler.mbo.api.content.MboItems;

import ru.givler.mbo.api.content.MboPotions;

import net.minecraft.item.Item;
import net.minecraft.item.ItemSoup;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import cpw.mods.fml.common.registry.GameRegistry;
import ru.givler.mbo.item.ItemFood;

public final class FoodRegistry {
    private FoodRegistry() {}

    /**
     * The first stat (healAmount) is the amount of hunger restored.
     * The second (saturation) is the saturation modifier.
     * To find the resulting saturation, use the formula:
     * healAmount * 2 * saturation, i.e. hunger restored * 2 * saturation modifier
     */
    /** Pre-init. */
    public static void register() {
        MboItems.duckRaw = new ItemFood("DuckRaw", "food/duck", 3, 0.3F, 64, true);
        MboItems.duckCooked = new ItemFood("DuckCooked", "food/cooked_duck", 7, 0.65F, 64, true);
        MboItems.muttonRaw = new ItemFood("MuttonRaw", "food/mutton", 2, 0.3F, 64, true);
        MboItems.muttonCooked = new ItemFood("MuttonCooked", "food/cooked_mutton", 6, 0.8F, 64, true);
        MboItems.duckEgg = new ru.givler.mbo.item.fauna.ItemDuckEgg();
        net.minecraftforge.oredict.OreDictionary.registerOre("listAllegg", MboItems.duckEgg);
        net.minecraftforge.oredict.OreDictionary.registerOre("listAllmuttonraw", MboItems.muttonRaw);
        net.minecraftforge.oredict.OreDictionary.registerOre("listAllmuttoncooked", MboItems.muttonCooked);
        net.minecraftforge.oredict.OreDictionary.registerOre("listAllchickenraw", MboItems.duckRaw);
        net.minecraftforge.oredict.OreDictionary.registerOre("listAllchickencooked", MboItems.duckCooked);
        MboItems.rabbitRaw = new ItemFood("RabbitRaw", "food/rabbit", 3, 0.3F, 64, true);
        MboItems.rabbitCooked = new ItemFood("RabbitCooked", "food/cooked_rabbit", 5, 0.6F, 64, true);
        MboItems.rabbitStew = new ItemSoup(10).setUnlocalizedName("RabbitStew")
                .setTextureName("mbo:food/rabbit_stew")
                .setCreativeTab(CreativeTabRegistry.tabMBOfoods);
        GameRegistry.registerItem(MboItems.rabbitStew, "RabbitStew");
        MboItems.foodBacon = new ItemFood("FoodBacon", "food/bacon", 6, 0.85F, 64, false);
        MboItems.foodBlackBread = new ItemFood("FoodBlackBread", "food/black_bread", 5, 0.7F, 64, false);
        MboItems.foodBurger = new ItemFood("FoodBurger", "food/burger", 8, 0.8F, 64, false);
        MboItems.foodChowder = new ItemFood("FoodChowder", "food/chowder", 7, 0.8F, 1, false);
        MboItems.foodDeliciousChicken = new ItemFood("FoodDeliciousChicken", "food/delicious_chicken", 6, 0.8F, 64, false);
        MboItems.foodDeliciousSalad = new ItemFood("FoodDeliciousSalad", "food/delicious_salad", 7, 0.75F, 1, false);
        MboItems.foodDivineSteak = new ItemFood("FoodDivineSteak", "food/divine_steak", 8, 0.85F, 64, false);
        MboItems.foodFreshBread = new ItemFood("FoodFreshBread", "food/fresh_bread", 5, 0.7F, 64, false);
        MboItems.foodFriedSausage = new ItemFood("FoodFriedSausage", "food/fried_sausage", 6, 0.9F, 64, false);
        MboItems.foodCheese = new ItemFood("FoodCheese", "food/great_cheese", 6, 0.8F, 64, false);
        MboItems.foodSoup = new ItemFood("FoodSoup", "food/hearty_soup", 7, 0.8F, 1, false);
        MboItems.foodMeatPie = new ItemFood("FoodMeatPie", "food/meat_pie", 8, 0.8F, 64, false);

        MboItems.foodStrangeFish = new ItemFood("FoodStrangeFish", "food/strange_fried_fish", 6, 0.8F, 1, false)
                .addPotionEffect(MboPotions.sixthSense.id, 800, 2);
    }
}
