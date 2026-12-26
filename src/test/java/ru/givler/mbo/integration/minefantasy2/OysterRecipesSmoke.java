package ru.givler.mbo.integration.minefantasy2;

import minefantasy.mf2.api.cooking.CookRecipe;
import minefantasy.mf2.api.crafting.carpenter.*;
import minefantasy.mf2.block.tileentity.TileEntityFirepit;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import ru.givler.mbo.api.content.MboItems;

public final class OysterRecipesSmoke {
    public static void check() {
        MboItems.oysterMeat=Items.spider_eye;
        MboItems.cookedOyster=Items.baked_potato;
        CookRecipe.burnt_food=Items.coal;
        MineFantasyCompat.OysterRecipes.register(Items.beef);
        ItemStack raw=new ItemStack(MboItems.oysterMeat);
        if (FurnaceRecipes.smelting().getSmeltingResult(raw)!=null
                || TileEntityFirepit.cookingResult(raw).getItem()!=MboItems.cookedOyster
                || CookRecipe.getResult(raw,false).output.getItem()!=MboItems.cookedOyster)
            throw new AssertionError("Oyster roast");
        CarpenterCraftMatrix matrix=new CarpenterCraftMatrix(null,new Container() {
            public boolean canInteractWith(EntityPlayer player) { return true; }
        },4,4);
        matrix.setInventorySlotContents(6,raw);
        for (Object entry:CraftingManagerCarpenter.getInstance().recipes) {
            ICarpenterRecipe recipe=(ICarpenterRecipe)entry;
            if (!recipe.matches(matrix)) continue;
            ItemStack result=recipe.getRecipeOutput();
            if (result.getItem()==Items.beef && result.stackSize==1 && "knife".equals(recipe.getToolType())) {
                System.out.println("Oyster: MF2 firepit, hotplate, furnace exclusion and 1:1 carpenter cut OK");
                return;
            }
        }
        throw new AssertionError("Oyster cut");
    }
}
