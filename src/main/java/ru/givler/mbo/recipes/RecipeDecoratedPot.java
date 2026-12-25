package ru.givler.mbo.recipes;

import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.api.content.MboItems;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public final class RecipeDecoratedPot implements IRecipe {
    public static int pattern(Item item) {
        if (item==null) return -1;
        if (item==Items.brick) return 0;
        for (int i=0;i<MboItems.potterySherds.length;i++) if (item==MboItems.potterySherds[i]) return i+1;
        return -1;
    }

    // Ordered back, left, right, front. Zero represents an undecorated brick.
    public static ItemStack assemble(InventoryCrafting grid, int width) {
        int count=0, left=width, top=width;
        for (int i=0;i<grid.getSizeInventory();i++) if (grid.getStackInSlot(i)!=null) {
            count++;
            left=Math.min(left,i%width);
            top=Math.min(top,i/width);
        }
        if (count!=4 || left+2>=width || top+2>=width) return null;
        int[] sides=new int[4];
        int n=0;
        for (int offset:new int[]{1,width,width+2,2*width+1}) {
            ItemStack ingredient=grid.getStackInSlot(top*width+left+offset);
            if (ingredient==null || (sides[n++]=pattern(ingredient.getItem()))<0) return null;
        }
        ItemStack stack=new ItemStack(MboBlocks.decoratedPot);
        stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound().setIntArray("Sides", sides);
        return stack;
    }

    public boolean matches(InventoryCrafting grid, World world) { return getCraftingResult(grid)!=null; }
    public ItemStack getCraftingResult(InventoryCrafting grid) { return grid.getSizeInventory()==9 ? assemble(grid,3) : null; }
    public int getRecipeSize() { return 4; }
    public ItemStack getRecipeOutput() { return new ItemStack(MboBlocks.decoratedPot); }
}
