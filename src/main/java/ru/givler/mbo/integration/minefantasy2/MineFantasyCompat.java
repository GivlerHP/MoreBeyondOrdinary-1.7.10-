package ru.givler.mbo.integration.minefantasy2;

import cpw.mods.fml.common.Loader;
import minefantasy.mf2.block.list.BlockListMF;
import minefantasy.mf2.item.list.CreativeTabMF;
import minefantasy.mf2.api.MineFantasyAPI;
import minefantasy.mf2.api.cooking.CookRecipe;
import minefantasy.mf2.api.rpg.SkillList;
import minefantasy.mf2.item.food.FoodListMF;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.integration.wood.WoodFamily;
import ru.givler.mbo.integration.minefantasy2.knowledge.KnowledgeListMBO;
import ru.givler.mbo.recipes.registry.ArcanumRecipeRegistry;

public final class MineFantasyCompat {
    private MineFantasyCompat() {}

    public static boolean isLoaded() { return Loader.isModLoaded("minefantasy2"); }

    public static void init() {
        if (isLoaded()) WoodRegistration.register();
    }

    public static void registerArcanumRecipes() {
        if (isLoaded()) ArcanumRecipeRegistry.register();
    }

    public static void postInit() {
        if (!isLoaded()) return;
        KnowledgeListMBO.init();
        OysterRecipes.register(FoodListMF.generic_meat_uncooked);
    }

    static final class OysterRecipes {
        static void register(Item rawMeat) {
            CookRecipe.registerRoast(MboItems.oysterMeat, MineFantasyAPI.addCookingRecipe(
                    new ItemStack(MboItems.oysterMeat), new ItemStack(MboItems.cookedOyster), 100, 200, 15, false));
            // Keep this cut on the carpenter even when MF2 has a separate kitchen bench.
            MineFantasyAPI.addCarpenterRecipe(SkillList.provisioning, new ItemStack(rawMeat),
                    "dig.wood", "knife", -1, 15, new Object[]{"M", 'M', MboItems.oysterMeat});
        }
    }

    private static final class WoodRegistration {
        static void register() {
            String[] names = {"MFNailed", "MFRefined", "MFYew", "MFIronbark", "MFEbony"};
            Block[] planks = {
                BlockListMF.nailed_planks, BlockListMF.refined_planks, BlockListMF.yew_planks,
                BlockListMF.ironbark_planks, BlockListMF.ebony_planks
            };
            for (int i = 0; i < planks.length; i++) {
                if (planks[i] != null) new WoodFamily(names[i], planks[i], 0, CreativeTabMF.tabOres);
            }
        }
    }
}
