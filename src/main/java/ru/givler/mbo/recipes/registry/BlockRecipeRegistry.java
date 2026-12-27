package ru.givler.mbo.recipes.registry;

import ru.givler.mbo.api.content.MboItems;

import ru.givler.mbo.api.content.MboBlocks;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.common.Loader;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import java.util.List;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import java.util.Arrays;
import net.minecraft.block.Block;
import ru.givler.mbo.block.*;
import ru.givler.mbo.registry.BlockRegistry;
import ru.givler.mbo.registry.ItemRegistry;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** MBO block recipes. */
public final class BlockRecipeRegistry {
    private BlockRecipeRegistry() {}

    public static void register() {
        registerDerivedShapes();
        GameRegistry.addRecipe(new ItemStack(MboBlocks.blueIce), "III", "III", "III", 'I', Blocks.packed_ice);
        GameRegistry.addSmelting(MboBlocks.seaPickle, new ItemStack(Items.dye, 1, 10), .1F);
        GameRegistry.addShapelessRecipe(new ItemStack(Items.dye, 3, 15), MboItems.nautilusShell);
        if (!Loader.isModLoaded("minefantasy2")) {
            GameRegistry.addRecipe(new ItemStack(MboItems.archaeologyBrush), "F", "C", "S",
                    'F', Items.feather, 'C', MboItems.copperIngot, 'S', Items.stick);
            GameRegistry.addRecipe(new ru.givler.mbo.recipes.RecipeDecoratedPot());
        }
        registerShelvesSlabsAndFences();
        registerBanner();
        registerHoneycomb("BiomesOPlenty", "food", 9);
        registerHoneycomb("Growthcraft|Bees", "grc.honeyCombFilled", 0);
        GameRegistry.addShapelessRecipe(new ItemStack(MboBlocks.framelessGlass), Blocks.glass);
        for (int color = 0; color < 16; color++)
            GameRegistry.addShapelessRecipe(new ItemStack(MboBlocks.framelessStainedGlass, 1, color),
                    new ItemStack(Blocks.stained_glass, 1, color));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.observer),
                "CCC", "RRQ", "CCC", 'C', Blocks.cobblestone, 'R', "dustRedstone",
                'Q', Items.quartz));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.copperBlock),
                "III", "III", "III", 'I', "ingotCopper"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboItems.copperIngot, 9),
                "B", 'B', new ItemStack(MboBlocks.copperBlock)));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.cutCopper, 4),
                "BB", "BB", 'B', new ItemStack(MboBlocks.copperBlock)));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.chiseledCopper),
                "B", "B", 'B', new ItemStack(MboBlocks.cutCopperSlabs[0])));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.copperGrate, 4),
                " B ", "B B", " B ", 'B', new ItemStack(MboBlocks.copperBlock)));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.cutCopperStairs[0], 4),
                "B  ", "BB ", "BBB", 'B', new ItemStack(MboBlocks.cutCopper)));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.cutCopperSlabs[0], 6),
                "BBB", 'B', new ItemStack(MboBlocks.cutCopper)));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.copperTrapdoors[0], 2),
                "III", "III", 'I', "ingotCopper"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboItems.copperDoorItems[0], 3),
                "II", "II", "II", 'I', "ingotCopper"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.copperBulbs[0], 4),
                " C ", "CBC", " R ", 'C', new ItemStack(MboBlocks.copperBlock),
                'B', Items.blaze_rod, 'R', "dustRedstone"));
        if (!Loader.isModLoaded("BiomesOPlenty") && !Loader.isModLoaded("Growthcraft|Bees")) {
            GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboItems.honeycomb),
                    " S ", "SLS", " S ", 'S', Items.sugar, 'L', Items.slime_ball));
        }
        for (int stage = 0; stage < 4; stage++) {
            addWaxRecipe(new ItemStack(MboBlocks.copperBlock, 1, stage),
                    new ItemStack(MboBlocks.copperBlock, 1, stage + 8));
            addWaxRecipe(new ItemStack(MboBlocks.cutCopper, 1, stage),
                    new ItemStack(MboBlocks.cutCopper, 1, stage + 8));
            addWaxRecipe(new ItemStack(MboBlocks.chiseledCopper, 1, stage),
                    new ItemStack(MboBlocks.chiseledCopper, 1, stage + 8));
            addWaxRecipe(new ItemStack(MboBlocks.copperGrate, 1, stage),
                    new ItemStack(MboBlocks.copperGrate, 1, stage + 8));
            addWaxRecipe(new ItemStack(MboBlocks.cutCopperStairs[stage]),
                    new ItemStack(MboBlocks.cutCopperStairs[stage + 8]));
            addWaxRecipe(new ItemStack(MboBlocks.cutCopperSlabs[stage]),
                    new ItemStack(MboBlocks.cutCopperSlabs[stage + 8]));
            addWaxRecipe(new ItemStack(MboBlocks.copperTrapdoors[stage]),
                    new ItemStack(MboBlocks.copperTrapdoors[stage + 8]));
            addWaxRecipe(new ItemStack(MboItems.copperDoorItems[stage]),
                    new ItemStack(MboItems.copperDoorItems[stage + 8]));
            addWaxRecipe(new ItemStack(MboBlocks.copperBulbs[stage]),
                    new ItemStack(MboBlocks.copperBulbs[stage + 8]));
        }
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.ironTrapdoor),
                "II", "II", 'I', "ingotIron"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(MboBlocks.barrel),
                "PSP", "P P", "PSP", 'P', "plankWood", 'S', "slabWood"));
        //Grey stone
        GameRegistry.addRecipe(new ItemStack(MboBlocks.greyStone, 8),
                "xxx",
                "xyx",
                "xxx",
                'x', Blocks.stone,
                'y', new ItemStack(Items.dye, 1, 8)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.greyCobblestone, 8),
                "xxx",
                "xyx",
                "xxx",
                'x', Blocks.cobblestone,
                'y', new ItemStack(Items.dye, 1, 8)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.greyCobblesMossy, 1, 2),
                "xy",
                'x', new ItemStack(MboBlocks.greyCobblestone, 1, 0),
                'y', Blocks.vine
        );
        //Grey bricks
        GameRegistry.addRecipe(new ItemStack(MboBlocks.stonebrick, 4, 0),
                "xx",
                "xx",
                'x', MboBlocks.greyStone
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.stonebrick, 1, 1),
                "x",
                'x', new ItemStack(MboBlocks.stonebrick, 1, 0)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.stonebrick, 1, 2),
                "xy",
                'x', new ItemStack(MboBlocks.stonebrick, 1, 0),
                'y', Blocks.vine
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.totemStone, 6),
                "xyx",
                "x x",
                "xyx",
                'x', new ItemStack(Blocks.stonebrick, 1),
                'y', Blocks.stone_slab
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.stonebrick, 4, 3),
                " x ",
                "x x",
                " x ",
                'x', new ItemStack(MboBlocks.stonebrick, 1, 0)
        );
        //Fired clay bricks
        GameRegistry.addSmelting(new ItemStack(Blocks.brick_block, 1, 0),
                new ItemStack(MboBlocks.firedClay, 1, 0), 0.2F);
        //Hardened sandstone
        GameRegistry.addRecipe(new ItemStack(MboBlocks.sandstone, 8, 0),
                "xyx",
                "yyy",
                "xyx",
                'x', Blocks.sandstone,
                'y', Blocks.sand
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.sandstone, 4, 1),
                "xx",
                "xx",
                'x', new ItemStack(MboBlocks.sandstone, 8, 0)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.sandstone, 4, 2),
                " x ",
                "x x",
                " x ",
                'x', new ItemStack(MboBlocks.sandstone, 8, 0)
        );
        //MF bricks
        // Tuff
        BlockMetaSlab.addStandardRecipes(
                ((BlockMetaSlab[]) MboBlocks.slabTuff), (BlockMeta) MboBlocks.tuff);

        GameRegistry.addRecipe(new ItemStack(MboBlocks.chiseledTuff),
                "x",
                "x",
                'x', new ItemStack(MboBlocks.slabTuff[0])
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.chiseledTuffBricks),
                "x",
                "x",
                'x', new ItemStack(MboBlocks.slabTuff[2])
        );

        // Prismarine
        BlockMetaSlab.addStandardRecipes(
                ((BlockMetaSlab[]) MboBlocks.slabPrismarine), (BlockMeta) MboBlocks.prismarine);

    }

    private static void addWaxRecipe(ItemStack input, ItemStack output) {
        GameRegistry.addRecipe(new ShapelessOreRecipe(output, input, "materialHoneycomb"));
    }

    private static void registerHoneycomb(String modId, String name, int metadata) {
        Item item = GameRegistry.findItem(modId, name);
        if (item != null)
            OreDictionary.registerOre("materialHoneycomb", new ItemStack(item, 1, metadata));
    }

    /** Vertical slabs, quarter columns and cubes, ground covers from their source blocks. */
    private static void registerDerivedShapes() {
        for (BlockVerticalSlab slab : BlockRegistry.getVerticalSlabs()) {
            ItemStack source = slab.ingredient();
            BlockQuarterColumn column = BlockRegistry.columnFor(slab);
            BlockQuarterColumn cube = BlockRegistry.cubeFor(slab);
            GameRegistry.addRecipe(new ItemStack(slab, 6), "X", "X", "X", 'X', source);
            GameRegistry.addShapelessRecipe(new ItemStack(column, 2), new ItemStack(slab));
            GameRegistry.addShapelessRecipe(new ItemStack(slab), new ItemStack(column), new ItemStack(column));
            GameRegistry.addShapelessRecipe(source, new ItemStack(column), new ItemStack(column),
                    new ItemStack(column), new ItemStack(column));
            GameRegistry.addShapelessRecipe(new ItemStack(cube, 2), new ItemStack(column));
            GameRegistry.addShapelessRecipe(new ItemStack(column), new ItemStack(cube), new ItemStack(cube));
        }
        for (BlockWallCladding cladding : BlockRegistry.getWallCladdings()) {
            GameRegistry.addRecipe(new ItemStack(cladding, 12), "XX", "X ", 'X', cladding.ingredient());
        }
        for (BlockGroundCover cover : BlockRegistry.getGroundCovers()) {
            ItemStack source = cover.ingredient();
            GameRegistry.addRecipe(new ItemStack(cover, 4), "XX", 'X', source);
            Object[] layers = new Object[8];
            Arrays.fill(layers, Item.getItemFromBlock(cover));
            GameRegistry.addShapelessRecipe(source, layers);
        }
    }

    /** Vanilla stonebrick recipes accept all metadata. Match exact shapes first. */
    public static void beforeVanillaShape(IRecipe exact, Block vanillaShape) {
        List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
        Item vanilla = Item.getItemFromBlock(vanillaShape);
        for (int i = 0; i < recipes.size(); i++) {
            IRecipe candidate = recipes.get(i);
            if (candidate == exact) break;
            ItemStack output = candidate.getRecipeOutput();
            if (output != null && output.getItem() == vanilla) {
                recipes.remove(exact);
                recipes.add(i, exact);
                break;
            }
        }
    }

    public static void registerVanillaStoneSlabs() {
        // The original striped slab remains available alongside the plain one in the stonecutter.
        beforeVanillaShape(BlockBasicSlab.addStandardRecipes(MboBlocks.slabVanillaStone, Blocks.stone, 0), Blocks.stone_slab);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabMossyCobblestone, Blocks.mossy_cobblestone, 0);
        beforeVanillaShape(BlockBasicSlab.addStandardRecipes(MboBlocks.slabMossyStonebrick, Blocks.stonebrick, 1), Blocks.stone_slab);
        beforeVanillaShape(BlockBasicSlab.addStandardRecipes(MboBlocks.slabCrackedStonebrick, Blocks.stonebrick, 2), Blocks.stone_slab);
    }

    /** Shelves, slabs, slime, fences and fence gates. */
    private static void registerShelvesSlabsAndFences() {
        registerVanillaStoneSlabs();
        Block[] shelfLogs = {MboBlocks.debarkedOak, MboBlocks.debarkedSpruce, MboBlocks.debarkedBirch,
                MboBlocks.debarkedJungle, MboBlocks.debarkedAcacia, MboBlocks.debarkedBigOak};
        for (int i = 0; i < MboBlocks.shelves.length; i++) {
            GameRegistry.addRecipe(new ItemStack(MboBlocks.shelves[i], 6), "LLL", "   ", "LLL",
                    'L', new ItemStack(shelfLogs[i], 1, OreDictionary.WILDCARD_VALUE));
        }

        BlockMetaSlab.addStandardRecipes(MboBlocks.slabRoofStandart,  MboBlocks.roofStandart);
        BlockMetaSlab.addStandardRecipes(MboBlocks.slabRoofLaminated, MboBlocks.roofLaminated);
        BlockMetaSlab.addStandardRecipes(MboBlocks.slabRoofSheet,     MboBlocks.roofSheet);
        BlockMetaSlab.addStandardRecipes(MboBlocks.slabRoofFlake,     MboBlocks.roofFlake);
        BlockMetaSlab.addStandardRecipes(MboBlocks.slabRoofWood,      MboBlocks.roofWood);

        BlockBasicSlab.addStandardRecipes(MboBlocks.slabCobblestone,   MboBlocks.greyCobblestone);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabStone,         MboBlocks.greyStone);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabStonebrick,    MboBlocks.stonebrick);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabSandstone,     MboBlocks.sandstone);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabIrgadBrick,    MboBlocks.irgadBrick);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabEndbrick,      MboBlocks.endbrick);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabImperialBrick, MboBlocks.imperialBrick);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabHeneizenBrick, MboBlocks.heneizenBrick);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabAshgarBrick,   MboBlocks.ashgarBrick);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabFiredClay,     MboBlocks.firedClay);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabSmoothStone,   MboBlocks.smoothStone);
        BlockBasicSlab.addStandardRecipes(MboBlocks.slabDirt,          Blocks.dirt);

        GameRegistry.addRecipe(new ItemStack(MboBlocks.slimeBlock), "SSS", "SSS", "SSS", 'S', Items.slime_ball);
        GameRegistry.addShapelessRecipe(new ItemStack(Items.slime_ball, 9), MboBlocks.slimeBlock);

        ((BlockBasicFence) MboBlocks.fenceVanilla).addStandardRecipes();
        for (Block gate : new Block[] {MboBlocks.fenceGateSpruce, MboBlocks.fenceGateBirch,
                MboBlocks.fenceGateJungle, MboBlocks.fenceGateAcacia, MboBlocks.fenceGateDarkOak})
            ((BlockBasicFenceGate) gate).addStandardRecipe();
    }

    /** Banners of all 16 colours and the loom. */
    private static void registerBanner() {
        for (int color = 0; color < 16; color++)
            GameRegistry.addRecipe(new ItemStack(MboBlocks.banner, 1, color), "WWW", "WWW", " S ",
                    'W', new ItemStack(Blocks.wool, 1, color), 'S', Items.stick);
        GameRegistry.addRecipe(new ItemStack(MboBlocks.loom), "SS", "PP", 'S', Items.string, 'P', Blocks.planks);
    }
}
