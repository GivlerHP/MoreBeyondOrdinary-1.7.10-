package ru.givler.mbo.recipes.registry;

import ru.givler.mbo.integration.caveabyss.CaveBuildingBlocks;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.block.BlockVerticalSlab;
import ru.givler.mbo.block.BlockWallCladding;
import ru.givler.mbo.block.craft.BlockStonecutter;
import ru.givler.mbo.recipes.stonecutter.StonecutterRecipe;
import ru.givler.mbo.recipes.stonecutter.StonecutterRecipes;
import ru.givler.mbo.registry.BlockRegistry;

/** Stonecutter recipes (crafting and the cutting table). */
public final class StonecutterRecipeRegistry {
    private StonecutterRecipeRegistry() {}

  /**
   * Central place for built-in stonecutter recipes. Add addon recipes through
   * StonecutterRecipes.add.
   */
  public static void register() {
    GameRegistry.addRecipe(
        new ItemStack(MboBlocks.stonecutter), " I ", "SSS", 'I', Items.iron_ingot, 'S', Blocks.stone);

    addFamily(
        new ItemStack(Blocks.stone),
        new ItemStack(Blocks.stonebrick),
        new ItemStack(MboBlocks.slabVanillaStone, 2),
        new ItemStack(MboBlocks.stairsVanillaStone));
    add(new ItemStack(Blocks.stone), new ItemStack(Blocks.stone_slab, 2, 0));
    add(new ItemStack(Blocks.stone), new ItemStack(Blocks.stone_brick_stairs));
    add(new ItemStack(Blocks.stone), new ItemStack(Blocks.stonebrick, 1, 3));
    add(new ItemStack(Blocks.stone), new ItemStack(MboBlocks.wallVanillaStonebrick));
    add(new ItemStack(Blocks.stone), new ItemStack(Blocks.stone_slab, 2, 5));
    addFamily(
        new ItemStack(Blocks.stonebrick),
        new ItemStack(Blocks.stonebrick, 1, 3),
        new ItemStack(Blocks.stone_slab, 2, 5),
        new ItemStack(Blocks.stone_brick_stairs));
    add(new ItemStack(Blocks.stonebrick), new ItemStack(MboBlocks.wallVanillaStonebrick));
    addFamily(new ItemStack(Blocks.stonebrick, 1, 1), null,
        new ItemStack(MboBlocks.slabMossyStonebrick, 2), new ItemStack(MboBlocks.stairsMossyStonebrick));
    addFamily(new ItemStack(Blocks.stonebrick, 1, 2), null,
        new ItemStack(MboBlocks.slabCrackedStonebrick, 2), new ItemStack(MboBlocks.stairsCrackedStonebrick));
    addFamily(
        new ItemStack(Blocks.cobblestone),
        null,
        new ItemStack(Blocks.stone_slab, 2, 3),
        new ItemStack(Blocks.stone_stairs));
    add(new ItemStack(Blocks.cobblestone), new ItemStack(Blocks.cobblestone_wall));
    addFamily(new ItemStack(Blocks.mossy_cobblestone), null,
        new ItemStack(MboBlocks.slabMossyCobblestone, 2), new ItemStack(MboBlocks.stairsMossyCobblestone));
    addFamily(
        new ItemStack(Blocks.brick_block),
        null,
        new ItemStack(Blocks.stone_slab, 2, 4),
        new ItemStack(Blocks.brick_stairs));
    add(new ItemStack(Blocks.brick_block), new ItemStack(MboBlocks.wallVanillaBrick));
    addFamily(
        new ItemStack(Blocks.sandstone),
        new ItemStack(Blocks.sandstone, 1, 2),
        new ItemStack(Blocks.stone_slab, 2, 1),
        new ItemStack(Blocks.sandstone_stairs));
    add(new ItemStack(Blocks.sandstone), new ItemStack(MboBlocks.wallVanillaSandstone));
    addFamily(
        new ItemStack(Blocks.nether_brick),
        null,
        new ItemStack(Blocks.stone_slab, 2, 6),
        new ItemStack(Blocks.nether_brick_stairs));
    add(new ItemStack(Blocks.nether_brick), new ItemStack(Blocks.nether_brick_fence));
    addFamily(
        new ItemStack(Blocks.quartz_block),
        new ItemStack(Blocks.quartz_block, 1, 2),
        new ItemStack(Blocks.stone_slab, 2, 7),
        new ItemStack(Blocks.quartz_stairs));

    StonecutterRecipes.add(
        new ItemStack(MboBlocks.smoothStone), new ItemStack(MboBlocks.slabSmoothStone, 2));
    StonecutterRecipes.add(
        new ItemStack(MboBlocks.smoothStone), new ItemStack(MboBlocks.stairsSmoothStone));
    StonecutterRecipes.add(
        new ItemStack(MboBlocks.smoothStone), new ItemStack(MboBlocks.wallSmoothStone));

    add(
        new ItemStack(MboBlocks.sandstone, 1, 0),
        new ItemStack(MboBlocks.sandstone, 1, 1));
    add(
        new ItemStack(MboBlocks.sandstone, 1, 0),
        new ItemStack(MboBlocks.sandstone, 1, 2));

    add(
        new ItemStack(MboBlocks.greyStone),
        new ItemStack(MboBlocks.stonebrick, 1, 0));
    add(
        new ItemStack(MboBlocks.greyStone),
        new ItemStack(MboBlocks.stonebrick, 1, 3));
    addMboFamily(
        MboBlocks.greyStone,
        MboBlocks.slabStone,
        MboBlocks.stairsStone,
        MboBlocks.wallStonebrick);
    addMboFamily(
        MboBlocks.greyCobblestone,
        MboBlocks.slabCobblestone,
        MboBlocks.stairsGreyCobblestone,
        null);
    addMboFamily(
        MboBlocks.stonebrick,
        MboBlocks.slabStonebrick,
        MboBlocks.stairsStonebrick,
        MboBlocks.wallStonebrick);
    addMboFamily(
        MboBlocks.sandstone,
        MboBlocks.slabSandstone,
        MboBlocks.stairsSandstone,
        MboBlocks.wallSandstone);
    addMboFamily(
        MboBlocks.irgadBrick,
        MboBlocks.slabIrgadBrick,
        MboBlocks.stairsIrgadBrick,
        null);
    addMboFamily(
        MboBlocks.endbrick,
        MboBlocks.slabEndbrick,
        MboBlocks.stairsEndbrick,
        null);
    addMboFamily(
        MboBlocks.imperialBrick,
        MboBlocks.slabImperialBrick,
        MboBlocks.stairsImperialBrick,
        null);
    addMboFamily(
        MboBlocks.heneizenBrick,
        MboBlocks.slabHeneizenBrick,
        MboBlocks.stairsHeneizenBrick,
        null);
    addMboFamily(
        MboBlocks.firedClay,
        MboBlocks.slabFiredClay,
        MboBlocks.stairsFiredClay,
        MboBlocks.wallFiredClay);
    addMboFamily(
        MboBlocks.ashgarBrick,
        MboBlocks.slabAshgarBrick,
        MboBlocks.stairsAshgarBrick,
        MboBlocks.wallAshgarBrick);

    registerTuffRecipes();
    registerPrismarineRecipes();
    registerMineFantasyRecipes();
    registerCutShapes();
  }

  private static void registerCutShapes() {
    CaveBuildingBlocks.registerCalciteCuts();
    // Use the existing full-block conversions as sources of variants, without following recipe chains.
    List<StonecutterRecipe> conversions = new ArrayList<>(StonecutterRecipes.getAllRecipes());
    for (BlockWallCladding cladding : BlockRegistry.getWallCladdings()) {
      addShapeOnce(cladding.ingredient(), new ItemStack(cladding, 5));
    }
    for (BlockVerticalSlab slab : BlockRegistry.getVerticalSlabs()) {
      ItemStack material = slab.ingredient();
      Block horizontal = CaveBuildingBlocks.variant(slab.source, "_slab");
      Block stairs = CaveBuildingBlocks.variant(slab.source, "_stairs");
      // CaveAbyss building families also include packed ice and snow.
      if ((horizontal == null || stairs == null) && slab.source.getMaterial() != Material.rock
              && BlockRegistry.columnFor(slab).getCopperState() < 0) continue;
      Block wall = CaveBuildingBlocks.variant(slab.source, "_wall");
      addShapes(material, slab, horizontal, stairs, wall);
      for (StonecutterRecipe conversion : conversions) {
        ItemStack output = conversion.getOutput();
        if (output.stackSize != 1 || !output.isItemEqual(material)) continue;
        ItemStack input = conversion.getInput();
        if (input.isItemEqual(material)) continue;
        addShapes(input, slab, horizontal, stairs, wall);
        BlockWallCladding cladding = BlockRegistry.claddingFor(slab);
        if (cladding != null) addShapeOnce(input, new ItemStack(cladding, 5));
      }
      add(new ItemStack(slab),new ItemStack(BlockRegistry.columnFor(slab),2));
      add(new ItemStack(slab),new ItemStack(BlockRegistry.cubeFor(slab),4));
      add(new ItemStack(BlockRegistry.columnFor(slab)),new ItemStack(BlockRegistry.cubeFor(slab),2));
    }
  }

  private static void addShapes(ItemStack input, BlockVerticalSlab slab, Block horizontal, Block stairs, Block wall) {
    if (horizontal != null) addShapeOnce(input, new ItemStack(horizontal, 2));
    if (stairs != null) addShapeOnce(input, new ItemStack(stairs));
    if (wall != null) addShapeOnce(input, new ItemStack(wall));
    addShapeOnce(input,new ItemStack(slab,2));
    addShapeOnce(input,new ItemStack(BlockRegistry.columnFor(slab),4));
    addShapeOnce(input,new ItemStack(BlockRegistry.cubeFor(slab),8));
  }

  private static void addShapeOnce(ItemStack input, ItemStack output) {
    for (StonecutterRecipe recipe : StonecutterRecipes.getRecipes(input)) {
      if (recipe.getOutput().isItemEqual(output)) return;
    }
    add(input,output);
  }

  private static void addFamily(
      ItemStack input, ItemStack variant, ItemStack slab, ItemStack stairs) {
    if (variant != null) StonecutterRecipes.add(input, variant);
    if (slab != null) StonecutterRecipes.add(input, slab);
    if (stairs != null) StonecutterRecipes.add(input, stairs);
  }

  private static void addMboFamily(
      net.minecraft.block.Block input,
      net.minecraft.block.Block slab,
      net.minecraft.block.Block stairs,
      net.minecraft.block.Block wall) {
    if (slab != null) StonecutterRecipes.add(new ItemStack(input), new ItemStack(slab, 2));
    if (stairs != null) StonecutterRecipes.add(new ItemStack(input), new ItemStack(stairs));
    if (wall != null) StonecutterRecipes.add(new ItemStack(input), new ItemStack(wall));
  }

  private static void registerTuffRecipes() {
    ItemStack base = new ItemStack(MboBlocks.tuff, 1, 0);
    add(base, new ItemStack(MboBlocks.tuff, 1, 1));
    add(base, new ItemStack(MboBlocks.tuff, 1, 2));
    add(base, new ItemStack(MboBlocks.chiseledTuff));
    add(base, new ItemStack(MboBlocks.chiseledTuffBricks));
    for (int meta = 0; meta < 3; meta++) {
      add(base, new ItemStack(MboBlocks.stairsTuff[meta]));
      add(base, new ItemStack(MboBlocks.slabTuff[meta], 2));
      add(base, new ItemStack(MboBlocks.wallTuff[meta]));
      if (meta > 0) {
        ItemStack input = new ItemStack(MboBlocks.tuff, 1, meta);
        add(input, new ItemStack(MboBlocks.stairsTuff[meta]));
        add(input, new ItemStack(MboBlocks.slabTuff[meta], 2));
        add(input, new ItemStack(MboBlocks.wallTuff[meta]));
      }
    }
  }

  private static void registerPrismarineRecipes() {
    ItemStack base = new ItemStack(MboBlocks.prismarine, 1, 0);
    add(base, new ItemStack(MboBlocks.prismarine, 1, 1));
    add(base, new ItemStack(MboBlocks.prismarine, 1, 2));
    for (int meta = 0; meta < 3; meta++) {
      add(base, new ItemStack(MboBlocks.stairsPrismarine[meta]));
      add(base, new ItemStack(MboBlocks.slabPrismarine[meta], 2));
      add(base, new ItemStack(MboBlocks.wallPrismarine[meta]));
      if (meta > 0) {
        ItemStack input = new ItemStack(MboBlocks.prismarine, 1, meta);
        add(input, new ItemStack(MboBlocks.stairsPrismarine[meta]));
        add(input, new ItemStack(MboBlocks.slabPrismarine[meta], 2));
        add(input, new ItemStack(MboBlocks.wallPrismarine[meta]));
      }
    }
  }

  private static void registerMineFantasyRecipes() {
    if (!Loader.isModLoaded("minefantasy2")) return;
    try {
      Class<?> list = Class.forName("minefantasy.mf2.block.list.BlockListMF");
      Block brick = (Block) list.getField("cobble_brick").get(null);
      Block mosaic = (Block) list.getField("cobble_pavement").get(null);
      add(new ItemStack(Blocks.cobblestone), new ItemStack(brick));
      add(new ItemStack(Blocks.cobblestone), new ItemStack(mosaic));
      add(
          new ItemStack(Blocks.cobblestone),
          new ItemStack((Block) list.getField("cobble_brick_stair").get(null)));
      add(
          new ItemStack(Blocks.cobblestone),
          new ItemStack((Block) list.getField("cobble_brick_slab").get(null), 2));
      add(
          new ItemStack(Blocks.cobblestone),
          new ItemStack((Block) list.getField("cobble_pavement_stair").get(null)));
      add(
          new ItemStack(Blocks.cobblestone),
          new ItemStack((Block) list.getField("cobble_pavement_slab").get(null), 2));

      Block brickStair = (Block) list.getField("cobble_brick_stair").get(null);
      Block brickSlab = (Block) list.getField("cobble_brick_slab").get(null);
      Block mosaicStair = (Block) list.getField("cobble_pavement_stair").get(null);
      Block mosaicSlab = (Block) list.getField("cobble_pavement_slab").get(null);
      add(new ItemStack(brick), new ItemStack(brickStair));
      add(new ItemStack(brick), new ItemStack(brickSlab, 2));
      add(new ItemStack(mosaic), new ItemStack(mosaicStair));
      add(new ItemStack(mosaic), new ItemStack(mosaicSlab, 2));

      registerMineFantasyLimestone(list);
      registerMineFantasyReinforcedStone(list);
    } catch (ReflectiveOperationException exception) {
      System.err.println("[MBO] Could not register minefantasy2 stonecutter recipes: " + exception);
    }
  }

  private static void registerMineFantasyLimestone(Class<?> list)
      throws ReflectiveOperationException {
    Block limestone = (Block) list.getField("limestone").get(null);
    Block[] stairs = (Block[]) limestone.getClass().getField("stairblocks").get(limestone);
    Block slabs = (Block) limestone.getClass().getField("slabBlock").get(limestone);
    ItemStack cobble = new ItemStack(limestone, 1, 1);

    add(cobble, new ItemStack(limestone, 1, 2));
    add(cobble, new ItemStack(limestone, 1, 3));
    for (int meta = 1; meta <= 3; meta++) {
      add(cobble, new ItemStack(stairs[meta]));
      add(cobble, new ItemStack(slabs, 2, meta));
    }

    ItemStack bricks = new ItemStack(limestone, 1, 2);
    add(bricks, new ItemStack(stairs[2]));
    add(bricks, new ItemStack(slabs, 2, 2));

    ItemStack mosaic = new ItemStack(limestone, 1, 3);
    add(mosaic, new ItemStack(stairs[3]));
    add(mosaic, new ItemStack(slabs, 2, 3));
  }

  private static void registerMineFantasyReinforcedStone(Class<?> list)
      throws ReflectiveOperationException {
    Block reinforced = (Block) list.getField("reinforced_stone").get(null);
    Block reinforcedBricks = (Block) list.getField("reinforced_stone_bricks").get(null);
    Block reinforcedStair = (Block) list.getField("reinforced_stone_stair").get(null);
    Block reinforcedSlab = (Block) list.getField("reinforced_stone_slab").get(null);
    Block brickStair = (Block) list.getField("reinforced_stone_brick_stair").get(null);
    Block brickSlab = (Block) list.getField("reinforced_stone_brick_slab").get(null);
    ItemStack base = new ItemStack(reinforced, 1, 0);

    add(base, new ItemStack(reinforcedBricks, 1, 0));
    for (int meta = 1; meta <= 4; meta++) add(base, new ItemStack(reinforced, 1, meta));
    add(base, new ItemStack(reinforcedStair));
    add(base, new ItemStack(reinforcedSlab, 2));
    add(base, new ItemStack(brickStair));
    add(base, new ItemStack(brickSlab, 2));

    ItemStack bricks = new ItemStack(reinforcedBricks, 1, 0);
    add(bricks, new ItemStack(brickStair));
    add(bricks, new ItemStack(brickSlab, 2));
  }

  private static void add(ItemStack input, ItemStack output) {
    StonecutterRecipes.add(input, output);
  }
}
