package ru.givler.mbo.recipes.registry;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.Iterator;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.entity.boat.EntityMBOBoat;
import ru.givler.mbo.entity.boat.EntityMBOBoatSeat;
import ru.givler.mbo.entity.boat.EntityMBOChestBoat;
import ru.givler.mbo.item.ItemMBOBoat;

/** Boat recipes; the vanilla boat recipe is replaced with per-wood-type recipes. */
public final class BoatRecipeRegistry {
    private BoatRecipeRegistry() {}

    /** Init: removes the vanilla boat recipe so it does not conflict with the per-wood-type recipes. */
    @SuppressWarnings("unchecked")
    public static void register() {
        removeVanillaBoatRecipe();

        for (int meta = 0; meta < 6; ++meta) {
            addBoatRecipes(MboItems.vanillaBoats, MboItems.vanillaChestBoats, meta, Blocks.planks, meta);
        }

        if (MboItems.bopBoats != null && MboItems.bopChestBoats != null) {
            Block bopPlanks = biomesoplenty.api.content.BOPCBlocks.planks;
            for (int meta = 0; meta < 15; ++meta) {
                addBoatRecipes(MboItems.bopBoats, MboItems.bopChestBoats, meta, bopPlanks, meta);
            }
        }
    }

    private static void addBoatRecipes(Item boats, Item chestBoats,
                                       int outputMeta, Block planks, int plankMeta) {
        ItemStack plank = new ItemStack(planks, 1, plankMeta);
        GameRegistry.addRecipe(new ItemStack(boats, 1, outputMeta),
                "P P",
                "PPP",
                'P', plank);
        GameRegistry.addShapelessRecipe(new ItemStack(chestBoats, 1, outputMeta),
                new ItemStack(boats, 1, outputMeta), new ItemStack(Blocks.chest));
    }

    @SuppressWarnings("unchecked")
    private static void removeVanillaBoatRecipe() {
        Iterator<IRecipe> iterator = CraftingManager.getInstance().getRecipeList().iterator();
        while (iterator.hasNext()) {
            IRecipe recipe = iterator.next();
            ItemStack output = recipe.getRecipeOutput();
            if (output != null && output.getItem() == Items.boat) {
                iterator.remove();
            }
        }
    }
}
