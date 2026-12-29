package ru.givler.mbo.registry;

import cpw.mods.fml.common.DummyModContainer;
import cpw.mods.fml.common.LoadController;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModMetadata;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import ru.givler.mbo.recipes.registry.BlockRecipeRegistry;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraftforge.oredict.RecipeSorter;
import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.recipes.registry.StonecutterRecipeRegistry;
import ru.givler.mbo.recipes.stonecutter.StonecutterRecipe;
import ru.givler.mbo.recipes.stonecutter.StonecutterRecipes;

public final class StoneStairsSmoke {
    private static void set(Class<?> type, Object target, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static void bootstrap() throws Exception {
        set(cpw.mods.fml.relauncher.FMLRelaunchLog.class, null, "side", cpw.mods.fml.relauncher.Side.CLIENT);
        Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        Loader loader = (Loader) ((sun.misc.Unsafe) field.get(null)).allocateInstance(Loader.class);
        set(Loader.class, null, "instance", loader);
        set(Loader.class, loader, "namedMods", new HashMap<>());
        Bootstrap.func_151354_b();
        CraftingManager.getInstance();
        LoadController controller = new LoadController(loader);
        set(Loader.class, loader, "modController", controller);
        ModMetadata metadata = new ModMetadata();
        metadata.modId = "mbo";
        set(LoadController.class, controller, "activeContainer", new DummyModContainer(metadata));
    }

    private static void craft(Block source, int meta, Block stairs) {
        for (boolean mirror : new boolean[]{false, true}) {
            InventoryCrafting grid = new InventoryCrafting(new Container() {
                public boolean canInteractWith(EntityPlayer player) { return true; }
            }, 3, 3);
            for (int y = 0; y < 3; y++) for (int x = 0; x <= y; x++)
                grid.setInventorySlotContents(y * 3 + (mirror ? 2 - x : x), new ItemStack(source, 1, meta));
            ItemStack result = CraftingManager.getInstance().findMatchingRecipe(grid, null);
            if (result == null || !result.isItemEqual(new ItemStack(stairs)) || result.stackSize != 4)
                throw new AssertionError("Crafting " + source + ":" + meta + " -> " + result);
        }
    }

    private static void cuts(Block source, int meta, Block stairs, int expected) {
        int count = 0;
        for (StonecutterRecipe recipe : StonecutterRecipes.getRecipes(new ItemStack(source, 1, meta))) {
            ItemStack result = recipe.getOutput();
            if (!result.isItemEqual(new ItemStack(stairs))) continue;
            if (result.stackSize != (stairs instanceof BlockSlab ? 2 : 1)) throw new AssertionError("Stonecutter yield");
            count++;
        }
        if (count != expected) throw new AssertionError("Cuts for " + source + ":" + meta + ": " + count);
    }

    private static void recipe(ItemStack material, ItemStack output, int... slots) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            public boolean canInteractWith(EntityPlayer player) { return true; }
        }, 3, 3);
        for (int slot : slots) grid.setInventorySlotContents(slot, material.copy());
        ItemStack result = CraftingManager.getInstance().findMatchingRecipe(grid, null);
        if (!ItemStack.areItemStacksEqual(output, result))
            throw new AssertionError("Crafting " + material + " expected " + output + " got " + result);
    }

    private static void verify(Block source, int meta, Block stairs, Block slab) {
        craft(source, meta, stairs);
        cuts(source, meta, stairs, 1);
        cuts(source, meta, slab, 1);
        ItemStack original = new ItemStack(source, 1, meta);
        for (int row : new int[]{0, 3, 6}) recipe(original, new ItemStack(slab, 6), row, row + 1, row + 2);
        recipe(new ItemStack(slab), original, 1, 4);
        String id = Block.blockRegistry.getNameForObject(slab);
        Block pair = (Block) Block.blockRegistry.getObject(id + "_double");
        java.util.Random random = new java.util.Random(1);
        if (!(pair instanceof BlockSlab) || pair.getItemDropped(0, random, 0) != Item.getItemFromBlock(slab)
                || pair.quantityDropped(random) != 2 || pair.getCreativeTabToDisplayOn() != null)
            throw new AssertionError("Double slab " + id);
        CreativeTabs tab = source.getCreativeTabToDisplayOn();
        if (tab != slab.getCreativeTabToDisplayOn()) throw new AssertionError("Slab creative tab");
        if (tab != stairs.getCreativeTabToDisplayOn()) throw new AssertionError("Wrong creative tab");
        List<ItemStack> items = new ArrayList<>();
        tab.displayAllReleventItems(items);
        CreativeTabOrder.arrange(tab, items);
        CreativeTabOrder.arrange(tab, items);
        int count = 0, slabs = 0;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getItem() == Item.getItemFromBlock(slab)) {
                slabs++;
                if (i == 0 || !items.get(i-1).isItemEqual(new ItemStack(stairs)))
                    throw new AssertionError("Slab position " + id);
            }
            if (items.get(i).getItem() != Item.getItemFromBlock(stairs)) continue;
            if (i == 0 || !items.get(i-1).isItemEqual(new ItemStack(source, 1, meta)))
                throw new AssertionError("Wrong creative position for " + stairs);
            count++;
        }
        if (count != 1 || slabs != 1) throw new AssertionError("Creative entries: " + count + "/" + slabs);
    }

    public static void main(String[] args) throws Exception {
        bootstrap();
        BlockRegistry.registerCaveAbyssShapes();
        if (!BlockRegistry.getVerticalSlabs().isEmpty() || !BlockRegistry.getWallCladdings().isEmpty())
            throw new AssertionError("CaveAbyss shapes registered without CaveAbyss");
        BlockRegistry.registerVanillaStoneShapes();
        BlockRecipeRegistry.registerVanillaStoneSlabs();
        BlockRegistry.orderCreativeTabs();
        // Empty variant arrays stand in for the unrelated families in the full cutter registry.
        MboBlocks.stairsTuff = MboBlocks.slabTuff = MboBlocks.wallTuff = new Block[3];
        MboBlocks.stairsPrismarine = MboBlocks.slabPrismarine = MboBlocks.wallPrismarine = new Block[3];
        StonecutterRecipeRegistry.register();
        RecipeSorter.sortCraftManager();
        verify(Blocks.stone, 0, MboBlocks.stairsVanillaStone, MboBlocks.slabVanillaStone);
        verify(Blocks.mossy_cobblestone, 0, MboBlocks.stairsMossyCobblestone, MboBlocks.slabMossyCobblestone);
        verify(Blocks.stonebrick, 1, MboBlocks.stairsMossyStonebrick, MboBlocks.slabMossyStonebrick);
        verify(Blocks.stonebrick, 2, MboBlocks.stairsCrackedStonebrick, MboBlocks.slabCrackedStonebrick);
        recipe(new ItemStack(Blocks.stonebrick), new ItemStack(Blocks.stone_slab, 6, 5), 0, 1, 2);
        recipe(new ItemStack(Blocks.cobblestone), new ItemStack(Blocks.stone_slab, 6, 3), 3, 4, 5);
        cuts(Blocks.stone, 0, Blocks.stone_slab, 1);
        cuts(Blocks.stonebrick, 1, MboBlocks.slabCrackedStonebrick, 0);
        cuts(Blocks.stonebrick, 2, MboBlocks.slabMossyStonebrick, 0);
        craft(Blocks.stonebrick, 0, Blocks.stone_brick_stairs);
        craft(Blocks.cobblestone, 0, Blocks.stone_stairs);
        cuts(Blocks.stone, 0, Blocks.stone_brick_stairs, 1);
        cuts(Blocks.cobblestone, 0, MboBlocks.stairsMossyCobblestone, 0);
        for (int meta : new int[]{0, 2, 3}) cuts(Blocks.stonebrick, meta, MboBlocks.stairsMossyStonebrick, 0);
        System.out.println("STONE_STAIRS_OK: stairs, slabs, reverse crafts, double drops, exact cuts, vanilla outputs, creative order");
        FenceStairSmoke.verify();
    }
}
