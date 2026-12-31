package ru.givler.mbo.recipes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ListIterator;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

public final class EggRecipes {
  private EggRecipes() {}

  private static boolean egg(Object value) {
    return value instanceof ItemStack && ((ItemStack) value).getItem() == Items.egg
        && !((ItemStack) value).hasTagCompound();
  }

  // Keep the original recipe order. Custom recipes can have extra matching or output rules.
  public static void install() {
    List<ItemStack> eggs = OreDictionary.getOres("listAllegg");
    if (eggs.stream().noneMatch(EggRecipes::egg)) OreDictionary.registerOre("listAllegg", Items.egg);
    ListIterator<IRecipe> recipes = CraftingManager.getInstance().getRecipeList().listIterator();
    while (recipes.hasNext()) {
      IRecipe recipe = recipes.next();
      if (recipe == null) continue;
      if (recipe.getClass() == ShapedRecipes.class) {
        ShapedRecipes shaped = (ShapedRecipes) recipe;
        if (Arrays.stream(shaped.recipeItems).noneMatch(EggRecipes::egg)) continue;
        List<Object> args = new ArrayList<>();
        String[] rows = new String[shaped.recipeHeight];
        for (int y = 0; y < rows.length; y++) {
          StringBuilder row = new StringBuilder();
          for (int x = 0; x < shaped.recipeWidth; x++) {
            int i = y * shaped.recipeWidth + x;
            ItemStack stack = shaped.recipeItems[i];
            if (stack == null) row.append(' ');
            else {
              char key = (char) ('A' + i);
              row.append(key);
              args.add(key);
              args.add(egg(stack) ? "listAllegg" : stack);
            }
          }
          rows[y] = row.toString();
        }
        args.add(0, rows);
        recipes.set(new ShapedOreRecipe(recipe.getRecipeOutput(), args.toArray()));
      } else if (recipe.getClass() == ShapelessRecipes.class) {
        Object[] input = ((ShapelessRecipes) recipe).recipeItems.toArray();
        if (Arrays.stream(input).noneMatch(EggRecipes::egg)) continue;
        for (int i = 0; i < input.length; i++) if (egg(input[i])) input[i] = "listAllegg";
        recipes.set(new ShapelessOreRecipe(recipe.getRecipeOutput(), input));
      } else if (recipe.getClass() == ShapedOreRecipe.class) {
        Object[] input = ((ShapedOreRecipe) recipe).getInput();
        for (int i = 0; i < input.length; i++) if (egg(input[i])) input[i] = eggs;
      } else if (recipe.getClass() == ShapelessOreRecipe.class) {
        ((ShapelessOreRecipe) recipe).getInput().replaceAll(i -> egg(i) ? eggs : i);
      }
    }
  }
}
