package ru.givler.mbo.registry;

import ru.givler.mbo.api.content.MboBlocks;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.block.BlockVerticalSlab;
import ru.givler.mbo.block.craft.BlockStonecutter;
import ru.givler.mbo.recipes.stonecutter.StonecutterRecipes;
import ru.givler.mbo.recipes.stonecutter.StonecutterRecipe;
import java.util.ArrayList;
import java.util.List;

public final class StonecutterRegistry {
  private StonecutterRegistry() {}

  /** Pre-init. */
  public static void register() {
    MboBlocks.stonecutter = new BlockStonecutter();
    GameRegistry.registerBlock(MboBlocks.stonecutter, "Stonecutter");
  }
}
