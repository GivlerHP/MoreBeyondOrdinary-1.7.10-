package ru.givler.mbo.integration.minefantasy2;

import cpw.mods.fml.common.Loader;
import minefantasy.mf2.block.list.BlockListMF;
import minefantasy.mf2.item.list.CreativeTabMF;
import net.minecraft.block.Block;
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
        if (isLoaded()) KnowledgeListMBO.init();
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
