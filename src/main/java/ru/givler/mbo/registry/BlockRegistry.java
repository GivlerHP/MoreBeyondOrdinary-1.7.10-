package ru.givler.mbo.registry;

import ru.givler.mbo.integration.caveabyss.CaveBuildingBlocks;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.block.*;
import ru.givler.mbo.block.craft.BlockArcanum;
import ru.givler.mbo.block.craft.BlockDescriptionWorkbench;
import ru.givler.mbo.block.fauna.BlockFroglight;
import ru.givler.mbo.block.fauna.BlockFrogspawn;
import ru.givler.mbo.block.fauna.BlockPowderSnow;
import ru.givler.mbo.block.fauna.BlockSeagrass;
import ru.givler.mbo.block.fauna.BlockCoralPlant;
import ru.givler.mbo.block.fauna.BlockSeaPickle;
import ru.givler.mbo.block.fauna.BlockTurtleEgg;
import ru.givler.mbo.block.magic.BlockMagicSnare;
import ru.givler.mbo.block.magic.BlockPetrifiedStatue;
import ru.givler.mbo.block.magic.BlockTemporaryMagic;
import ru.givler.mbo.block.model.BlockDecoratedPot;
import ru.givler.mbo.block.model.BlockModelCollision;
import ru.givler.mbo.block.special.*;
import ru.givler.mbo.item.ItemBlockMetadata;
import ru.givler.mbo.item.ItemLeafLitter;
import ru.givler.mbo.item.fauna.ItemFrogspawn;
import ru.givler.mbo.item.fauna.ItemTurtleEgg;
import ru.givler.mbo.movingplatform.BlockPlatformStation;

/**
 * MBO blocks (except decorative models, see {@link DecorBlockRegistry}). Creates blocks in
 * {@link MboBlocks}; methods follow the holder's group order.
 *
 * <p>Many block classes (BlockMeta, stairs, walls, doors...) register themselves
 * in their constructor, the rest are registered here explicitly. Registry names must never
 * change: worlds store blocks by them.
 */
public final class BlockRegistry {
    private BlockRegistry() {}

    private static final List<Lantern> LANTERNS = new ArrayList<>();
    private static final List<BlockGroundCover> GROUND_COVERS = new ArrayList<>();
    private static final List<BlockVerticalSlab> VERTICAL_SLABS = new ArrayList<>();
    private static final java.util.Map<BlockVerticalSlab, BlockWallCladding> WALL_CLADDINGS =
            new java.util.LinkedHashMap<>();
    private static final java.util.Map<BlockVerticalSlab,BlockQuarterColumn> QUARTER_COLUMNS = new java.util.IdentityHashMap<>();
    private static final java.util.Map<BlockVerticalSlab,BlockQuarterColumn> QUARTER_CUBES = new java.util.IdentityHashMap<>();

    /** Pre-init: creates and registers all blocks. */
    public static void register() {
        registerBuildingBlocks();
        MboBlocks.suspiciousSand = new BlockSuspiciousSediment(true);
        MboBlocks.suspiciousGravel = new BlockSuspiciousSediment(false);
        MboBlocks.oyster = new ru.givler.mbo.block.model.BlockOyster(false);
        MboBlocks.oysterShell = new ru.givler.mbo.block.model.BlockOyster(true);
        GameRegistry.registerBlock(MboBlocks.oyster, ru.givler.mbo.item.ItemBlockDecorModel.class, "oyster");
        GameRegistry.registerBlock(MboBlocks.oysterShell, ru.givler.mbo.item.ItemBlockDecorModel.class, "oyster_shell");
        GameRegistry.registerTileEntity(ru.givler.mbo.block.model.BlockOyster.Opening.class, "mbo:oyster_opening");
        MboBlocks.decoratedPot = new BlockDecoratedPot();
        GameRegistry.registerBlock(MboBlocks.suspiciousSand, "suspicious_sand");
        GameRegistry.registerBlock(MboBlocks.suspiciousGravel, "suspicious_gravel");
        GameRegistry.registerBlock(MboBlocks.decoratedPot, BlockDecoratedPot.PotItem.class, "decorated_pot");
        GameRegistry.registerTileEntity(BlockSuspiciousSediment.Find.class, "mbo:find");
        GameRegistry.registerTileEntity(BlockDecoratedPot.Vessel.class, "mbo:vessel");
        registerFramelessGlass();
        registerVanillaStoneShapes();
        registerStairs();
        registerSlabs();
        registerWallsAndFences();
        registerMultiTextureBlocks();
        registerShelves();
        registerCopper();
        registerLockable();
        registerMechanisms();
        registerNature();
        registerMagic();
        registerUtility();

        // Derived shapes: vertical slabs, quarter columns and cubes, ground covers.
        registerVerticalSlabs();
        registerQuarterColumns();
        for (BlockVerticalSlab slab : VERTICAL_SLABS) registerWallCladding(slab);
        registerGroundCovers();
        MboBlocks.marineLantern = registerLantern("marine_lantern", 0x8DEAFF);
    }

    /** Registers the block and item. The creative tab, hand renderer and RGB defaults use this list. */
    public static Lantern registerLantern(String name, int rgb) {
        Lantern lantern = new Lantern(name, rgb);
        GameRegistry.registerBlock(lantern, name);
        LANTERNS.add(lantern);
        return lantern;
    }

    public static List<Lantern> getLanterns() {
        return Collections.unmodifiableList(LANTERNS);
    }

    private static void registerBuildingBlocks() {
        MboBlocks.greyStone = BlockBase.create(Material.rock, "BlockGreyStone", "stone/stone").register();
        MboBlocks.greyCobblestone = BlockBase.create(Material.rock, "BlockGreyCobblestone", "stone/cobblestone").register();
        MboBlocks.greyCobblesMossy = BlockBase.create(Material.rock, "BlockGreyCobblesMossy", "stone/cobblestone_mossy").register();
        MboBlocks.smoothStone = BlockBase.create(Material.rock, "SmoothStone", "minecraft:stone_slab_top")
                .withHardness(2.0F).withTool("pickaxe", 0).register();
        MboBlocks.endbrick = BlockBase.create(Material.rock, "BlockEndbrick", "stone/end_bricks").register();
        MboBlocks.imperialBrick = BlockBase.create(Material.rock, "BlockImperialBrick", "stone/imperial_brick").register();
        MboBlocks.heneizenBrick = BlockBase.create(Material.rock, "BlockHeneizenBrick", "stone/heneizen_brick").register();
        MboBlocks.irgadBrick = BlockBase.create(Material.rock, "BlockIrgadBrick", "stone/irgad_brick").register();
        MboBlocks.ashgarBrick = BlockBase.create(Material.rock, "BlockAshgarBrick", "stone/ashgar_brick").register();
        MboBlocks.firedClay = BlockBase.create(Material.rock, "BlockFiredClay", "stone/brick_firedclay").register();
        MboBlocks.clayWall = BlockBase.create(Material.wood, "BlockClayWall", "wood/clay_wall_old").withSound(Block.soundTypeWood).register();
        MboBlocks.woodenBox = BlockBase.create(Material.wood, "BlockWoodenBox", "wood/wooden_box").withSound(Block.soundTypeWood).register();

        MboBlocks.sandstone = new BlockMeta(Material.rock, "BlockSandstone", "stone/sandstone", 3);
        MboBlocks.stonebrick = new BlockMeta(Material.rock, "BlockStonebrick", "stone/stonebrick", 4);

        MboBlocks.roofStandart = new BlockMeta(Material.rock, "StandartRoof", "roof/roofk", 3);
        MboBlocks.roofUnfired = new BlockMeta(Material.clay, "UnfiredRoof", "roof/roofu", 3).setStepSound(Block.soundTypeGravel);
        MboBlocks.roofLaminated = new BlockMeta(Material.rock, "LaminatedRoof", "roof/roof1", 16);
        MboBlocks.roofSheet = new BlockMeta(Material.rock, "SheetRoof", "roof/roof2", 16);
        MboBlocks.roofFlake = new BlockMeta(Material.rock, "FlakeRoof", "roof/roof3", 16);
        MboBlocks.roofWood = new BlockMeta(Material.wood, "RoofWood", "wood/roofwood", 6).setStepSound(Block.soundTypeWood);

        MboBlocks.tuff = new BlockMeta(Material.rock, "BlockTuff", "stone/tuff", 3);
        MboBlocks.chiseledTuff = twoTextures(Material.rock, "BlockChiseledTuff",
                "stone/chiseled_tuff_top", "stone/chiseled_tuff").register();
        MboBlocks.chiseledTuffBricks = twoTextures(Material.rock, "BlockChiseledTuffBricks",
                "stone/chiseled_tuff_bricks_top", "stone/chiseled_tuff_bricks").register();

        MboBlocks.prismarine = new BlockMeta(Material.rock, "BlockPrismarine", new String[] {
                "stone/prismarine", "stone/prismarine_bricks", "stone/dark_prismarine"
        });
        MboBlocks.seaLantern = BlockBase.create(Material.glass, "BlockSeaLantern", "stone/sea_lantern")
                .withHardness(0.3F).withResistance(1.5F).withLight(1.0F)
                .withSound(Block.soundTypeGlass).register();
        MboBlocks.deadCoralBlock = new BlockMeta(Material.rock, "DeadCoralBlock", new String[] {
                "coral/dead_tube_coral_block", "coral/dead_brain_coral_block",
                "coral/dead_bubble_coral_block", "coral/dead_fire_coral_block",
                "coral/dead_horn_coral_block"
        }).setHardness(1.5F).setResistance(6.0F);
        MboBlocks.deadCoralBlock.setHarvestLevel("pickaxe", 0);
        MboBlocks.coralBlock = new BlockCoral("CoralBlock", new String[] {
                "coral/tube_coral_block", "coral/brain_coral_block",
                "coral/bubble_coral_block", "coral/fire_coral_block",
                "coral/horn_coral_block"
        }, MboBlocks.deadCoralBlock);

        MboBlocks.glass = new BlockTemporaryGlass("BlockGlass");
        MboBlocks.fogWhite = new BlockFog(Material.web, "BlockFogWhite", "another/fogwhite");
        MboBlocks.fogGrey = new BlockFogGrey(Material.web, "BlockFogGrey", "another/foggrey");
    }

    private static void registerFramelessGlass() {
        BlockMeta clear = new BlockMeta(Material.glass, "FramelessGlass",
                new String[] {"glass/glass"}).withGlass(false);
        BlockMeta stained = new BlockMeta(Material.glass, "FramelessStainedGlass",
                new String[] {"glass/white_stained_glass", "glass/orange_stained_glass",
                        "glass/magenta_stained_glass", "glass/light_blue_stained_glass",
                        "glass/yellow_stained_glass", "glass/lime_stained_glass",
                        "glass/pink_stained_glass", "glass/gray_stained_glass",
                        "glass/light_gray_stained_glass", "glass/cyan_stained_glass",
                        "glass/purple_stained_glass", "glass/blue_stained_glass",
                        "glass/brown_stained_glass", "glass/green_stained_glass",
                        "glass/red_stained_glass", "glass/black_stained_glass"}).withGlass(false);
        BlockMeta tinted = new BlockMeta(Material.glass, "FramelessTintedGlass",
                new String[] {"glass/tinted_glass"}).withGlass(true);
        for (BlockMeta glass : new BlockMeta[] {clear, stained, tinted}) {
            glass.setHardness(0.3F);
            glass.setResistance(1.5F);
            glass.setStepSound(Block.soundTypeGlass);
            glass.setLightOpacity(glass == tinted ? 255 : 0);
        }
        MboBlocks.framelessGlass = clear;
        MboBlocks.framelessStainedGlass = stained;
        MboBlocks.framelessTintedGlass = tinted;
    }

    private static void registerStairs() {
        MboBlocks.stairsStone = new BlockBasicStairs(MboBlocks.greyStone);
        MboBlocks.stairsGreyCobblestone = new BlockBasicStairs(MboBlocks.greyCobblestone);
        MboBlocks.stairsSmoothStone = new BlockBasicStairs(MboBlocks.smoothStone);
        MboBlocks.stairsEndbrick = new BlockBasicStairs(MboBlocks.endbrick);
        MboBlocks.stairsImperialBrick = new BlockBasicStairs(MboBlocks.imperialBrick);
        MboBlocks.stairsHeneizenBrick = new BlockBasicStairs(MboBlocks.heneizenBrick);
        MboBlocks.stairsIrgadBrick = new BlockBasicStairs(MboBlocks.irgadBrick);
        MboBlocks.stairsAshgarBrick = new BlockBasicStairs(MboBlocks.ashgarBrick);
        MboBlocks.stairsFiredClay = new BlockBasicStairs(MboBlocks.firedClay);
        MboBlocks.stairsDirt = new BlockBasicStairs(Blocks.dirt);
        MboBlocks.stairsSandstone = new BlockMetaStairs(MboBlocks.sandstone, 0);
        MboBlocks.stairsStonebrick = new BlockMetaStairs(MboBlocks.stonebrick, 0);

        // One stair per metadata variant.
        MboBlocks.stairsRoofStandart = BlockMetaStairs.registerStairs(MboBlocks.roofStandart, 3);
        MboBlocks.stairsRoofLaminated = BlockMetaStairs.registerStairs(MboBlocks.roofLaminated, 16);
        MboBlocks.stairsRoofSheet = BlockMetaStairs.registerStairs(MboBlocks.roofSheet, 16);
        MboBlocks.stairsRoofFlake = BlockMetaStairs.registerStairs(MboBlocks.roofFlake, 16);
        MboBlocks.stairsRoofWood = BlockMetaStairs.registerStairs(MboBlocks.roofWood, 6);
        MboBlocks.stairsTuff = BlockMetaStairs.registerStairs(MboBlocks.tuff, 3);
        MboBlocks.stairsPrismarine = BlockMetaStairs.registerStairs(MboBlocks.prismarine, 3);
    }

    static void registerVanillaStoneShapes() {
        MboBlocks.stairsVanillaStone = new BlockBasicStairs(Blocks.stone, 0, "stone_stairs");
        MboBlocks.stairsMossyCobblestone = new BlockBasicStairs(Blocks.mossy_cobblestone, 0, "mossy_cobblestone_stairs");
        MboBlocks.stairsMossyStonebrick = new BlockBasicStairs(Blocks.stonebrick, 1, "mossy_stone_brick_stairs");
        MboBlocks.stairsCrackedStonebrick = new BlockBasicStairs(Blocks.stonebrick, 2, "cracked_stone_brick_stairs");
        MboBlocks.slabVanillaStone = BlockBasicSlab.registerPair("stone", "minecraft:stone");
        MboBlocks.slabMossyCobblestone = BlockBasicSlab.registerPair("mossy_cobblestone", "minecraft:cobblestone_mossy");
        MboBlocks.slabMossyStonebrick = BlockBasicSlab.registerPair("mossy_stone_brick", "minecraft:stonebrick_mossy");
        MboBlocks.slabCrackedStonebrick = BlockBasicSlab.registerPair("cracked_stone_brick", "minecraft:stonebrick_cracked");
    }

    private static void registerSlabs() {
        MboBlocks.slabStone = BlockBasicSlab.registerPair("SlabStone", "stone/stone");
        MboBlocks.slabCobblestone = BlockBasicSlab.registerPair("SlabCobblestone", "stone/cobblestone");
        MboBlocks.slabSmoothStone = BlockBasicSlab.registerPair("SlabSmoothStone", "minecraft:stone_slab_top");
        MboBlocks.slabSandstone = BlockBasicSlab.registerPair("SlabSandstone", "stone/sandstone_0");
        MboBlocks.slabStonebrick = BlockBasicSlab.registerPair("SlabStonebrick", "stone/stonebrick_0");
        MboBlocks.slabEndbrick = BlockBasicSlab.registerPair("SlabEndbrick", "stone/end_bricks");
        MboBlocks.slabImperialBrick = BlockBasicSlab.registerPair("SlabImperialBrick", "stone/imperial_brick");
        MboBlocks.slabHeneizenBrick = BlockBasicSlab.registerPair("SlabHeneizenBrick", "stone/heneizen_brick");
        MboBlocks.slabIrgadBrick = BlockBasicSlab.registerPair("SlabIrgadBrick", "stone/irgad_brick");
        MboBlocks.slabAshgarBrick = BlockBasicSlab.registerPair("SlabAshgarBrick", "stone/ashgar_brick");
        MboBlocks.slabFiredClay = BlockBasicSlab.registerPair("SlabFiredClay", "stone/brick_firedclay");
        MboBlocks.slabDirt = BlockBasicSlab.registerPair("SlabDirt", "minecraft:dirt", Material.ground);

        // One slab per metadata variant.
        MboBlocks.slabRoofStandart = BlockMetaSlab.registerSlabs(MboBlocks.roofStandart, 3, "roof/roofk");
        MboBlocks.slabRoofLaminated = BlockMetaSlab.registerSlabs(MboBlocks.roofLaminated, 16, "roof/roof1");
        MboBlocks.slabRoofSheet = BlockMetaSlab.registerSlabs(MboBlocks.roofSheet, 16, "roof/roof2");
        MboBlocks.slabRoofFlake = BlockMetaSlab.registerSlabs(MboBlocks.roofFlake, 16, "roof/roof3");
        MboBlocks.slabRoofWood = BlockMetaSlab.registerSlabs(MboBlocks.roofWood, 6, "wood/roofwood");
        MboBlocks.slabTuff = BlockMetaSlab.registerSlabs(MboBlocks.tuff, 3, "stone/tuff");
        MboBlocks.slabPrismarine = BlockMetaSlab.registerSlabs(MboBlocks.prismarine, new String[] {
                "stone/prismarine", "stone/prismarine_bricks", "stone/dark_prismarine"
        });
    }

    private static void registerWallsAndFences() {
        MboBlocks.wallStonebrick = new BlockBasicWall(MboBlocks.stonebrick, "WallStonebrick", "stone/stonebrick_0");
        MboBlocks.wallSandstone = new BlockBasicWall(MboBlocks.sandstone, "WallSandstone", "stone/sandstone_0");
        MboBlocks.wallAshgarBrick = new BlockBasicWall(MboBlocks.ashgarBrick, "WallAshgarBrick", "stone/ashgar_brick");
        MboBlocks.wallFiredClay = new BlockBasicWall(MboBlocks.firedClay, "WallFiredClay", "stone/brick_firedclay");
        MboBlocks.wallSmoothStone = new BlockBasicWall(MboBlocks.smoothStone, "WallSmoothStone", "minecraft:stone_slab_top");
        MboBlocks.wallTuff = new Block[] {
                new BlockBasicWall(MboBlocks.tuff, 0, "WallTuff", "stone/tuff_0"),
                new BlockBasicWall(MboBlocks.tuff, 1, "WallSmoothTuff", "stone/tuff_1"),
                new BlockBasicWall(MboBlocks.tuff, 2, "WallTuffBricks", "stone/tuff_2")
        };
        MboBlocks.wallPrismarine = new Block[] {
                new BlockBasicWall(MboBlocks.prismarine, 0, "WallPrismarine", "stone/prismarine"),
                new BlockBasicWall(MboBlocks.prismarine, 1, "WallPrismarineBricks", "stone/prismarine_bricks"),
                new BlockBasicWall(MboBlocks.prismarine, 2, "WallDarkPrismarine", "stone/dark_prismarine")
        };
        MboBlocks.wallVanillaStonebrick = new BlockBasicWall(Blocks.stonebrick, "WallVanillaStonebrick", "minecraft:stonebrick");
        MboBlocks.wallVanillaSandstone = new BlockBasicWall(Blocks.sandstone, "WallVanillaSandstone", "minecraft:sandstone_normal");
        MboBlocks.wallVanillaBrick = new BlockBasicWall(Blocks.brick_block, "WallVanillaBrick", "minecraft:brick");

        MboBlocks.fenceVanilla = new BlockBasicFence("FenceVanilla", Blocks.planks, 1, 2, 3, 4, 5);
        MboBlocks.fenceGateSpruce = new BlockBasicFenceGate("FenceGateSpruce", Blocks.planks, 1);
        MboBlocks.fenceGateBirch = new BlockBasicFenceGate("FenceGateBirch", Blocks.planks, 2);
        MboBlocks.fenceGateJungle = new BlockBasicFenceGate("FenceGateJungle", Blocks.planks, 3);
        MboBlocks.fenceGateAcacia = new BlockBasicFenceGate("FenceGateAcacia", Blocks.planks, 4);
        MboBlocks.fenceGateDarkOak = new BlockBasicFenceGate("FenceGateDarkOak", Blocks.planks, 5);
    }

    private static void registerMultiTextureBlocks() {
        MboBlocks.booksheelSkull = bookshelf("BooksheelSkull", "wood/bookshelf_skull", false);
        MboBlocks.booksheelVoid = bookshelf("BooksheelVoid", "wood/bookshelf_void", false);
        MboBlocks.booksheelWeb = bookshelf("BooksheelWeb", "wood/bookshelf_web", false);
        MboBlocks.booksheelCandle = bookshelf("BooksheelCandle", "wood/bookshelf_candle", true);
        MboBlocks.booksheelSkullWeb = bookshelf("BooksheelSkullWeb", "wood/bookshelf_skull_web", false);
        MboBlocks.booksheelSkullCandle = bookshelf("BooksheelSkullCandle", "wood/bookshelf_skull_candle", true);

        MboBlocks.totemStone = twoTextures(Material.rock, "TotemStone", "stone/stone_slab_top", "stone/totem_truesight").register();
        MboBlocks.woodTotemOak = new BlockRotatableWood("WoodTotemOak", "wood/log_oak_top", "wood/carved_log_oak_side");
        MboBlocks.woodTotemSpruce = new BlockRotatableWood("WoodTotemSpruce", "wood/log_spruce_top", "wood/carved_log_spruce_side");
        MboBlocks.woodTotemBirch = new BlockRotatableWood("WoodTotemBirch", "wood/log_birch_top", "wood/carved_log_birch_side");
        MboBlocks.woodTotemJungle = new BlockRotatableWood("WoodTotemJungle", "wood/log_jungle_top", "wood/carved_log_jungle_side");
        MboBlocks.woodTotemAcacia = new BlockRotatableWood("WoodTotemAcacia", "wood/log_acacia_top", "wood/carved_log_acacia_side");
        MboBlocks.woodTotemBigOak = new BlockRotatableWood("WoodTotemBigOak", "wood/log_big_oak_top", "wood/carved_log_dark_oak_side");

        MboBlocks.debarkedOak = new BlockRotatableWood("DebarkedOak", "wood/stripped_oak_log_top", "wood/stripped_oak_log");
        MboBlocks.debarkedSpruce = new BlockRotatableWood("DebarkedSpruce", "wood/stripped_spruce_log_top", "wood/stripped_spruce_log");
        MboBlocks.debarkedBirch = new BlockRotatableWood("DebarkedBirch", "wood/stripped_birch_log_top", "wood/stripped_birch_log");
        MboBlocks.debarkedJungle = new BlockRotatableWood("DebarkedJungle", "wood/stripped_jungle_log_top", "wood/stripped_jungle_log");
        MboBlocks.debarkedAcacia = new BlockRotatableWood("DebarkedAcacia", "wood/stripped_acacia_log_top", "wood/stripped_acacia_log");
        MboBlocks.debarkedBigOak = new BlockRotatableWood("DebarkedBigOak", "wood/stripped_dark_oak_log_top", "wood/stripped_dark_oak_log");
    }

    private static BlockBase twoTextures(Material material, String name, String ends, String sides) {
        return BlockBase.create(material, name, sides).withTopBottomTexture(ends)
                .withOpacity(0).withTool("pick_axe", 0);
    }

    private static Block bookshelf(String name, String sideTexture, boolean candle) {
        return twoTextures(Material.wood, name, "wood/planks_oak", sideTexture)
                .withLight(candle ? .75F : 0).withSound(Block.soundTypeWood).register();
    }

    private static void registerShelves() {
        String[] woods = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};
        MboBlocks.shelves = new BlockShelf[woods.length];
        for (int i = 0; i < woods.length; i++) {
            MboBlocks.shelves[i] = new BlockShelf(woods[i]);
            GameRegistry.registerBlock(MboBlocks.shelves[i], woods[i] + "_shelf");
        }
    }

    /** Copper: 12 states = 4 oxidation stages, +8 for waxed. */
    private static void registerCopper() {
        BlockMeta block = copperBlock("CopperBlock", false,
                "copper_block", "exposed_copper", "weathered_copper", "oxidized_copper");
        BlockMeta cut = copperBlock("CutCopper", false,
                "cut_copper", "exposed_cut_copper", "weathered_cut_copper", "oxidized_cut_copper");
        BlockMeta chiseled = copperBlock("ChiseledCopper", false,
                "chiseled_copper", "exposed_chiseled_copper", "weathered_chiseled_copper", "oxidized_chiseled_copper");
        BlockMeta grate = copperBlock("CopperGrate", true,
                "copper_grate", "exposed_copper_grate", "weathered_copper_grate", "oxidized_copper_grate");
        MboBlocks.copperBlock = block;
        MboBlocks.cutCopper = cut;
        MboBlocks.chiseledCopper = chiseled;
        MboBlocks.copperGrate = grate;

        BlockMetaStairs[] stairs = new BlockMetaStairs[12];
        BlockMetaSlab[] doubleSlabs = new BlockMetaSlab[12];
        TrapDoorBase[] trapdoors = new TrapDoorBase[12];
        DoorBase[] doors = new DoorBase[12];
        BlockCopperBulb[] bulbs = new BlockCopperBulb[12];
        String[] trapdoorTextures = {"copper_trapdoor", "exposed_copper_trapdoor",
                "weathered_copper_trapdoor", "oxidized_copper_trapdoor"};
        String[] doorTextures = {"copper_door", "exposed_copper_door",
                "weathered_copper_door", "oxidized_copper_door"};
        for (int stage = 0; stage < 4; stage++) {
            for (int state = stage; state < 12; state += 8) {
                stairs[state] = new BlockMetaStairs(cut, stage, "CutCopperStairs" + state, false).withCopper(state);
                trapdoors[state] = new TrapDoorBase(Material.iron, "CopperTrapdoor" + state,
                        "mbo:copper/" + trapdoorTextures[stage]).withCopper(state, block.stepSound);
                doors[state] = new DoorBase(Material.iron, "CopperDoor" + state,
                        "mbo:copper/" + doorTextures[stage], null).withCopper(state, block.stepSound);
                bulbs[state] = new BlockCopperBulb(state);
            }
        }
        MboBlocks.cutCopperStairs = stairs;
        MboBlocks.cutCopperDoubleSlabs = doubleSlabs;
        MboBlocks.cutCopperSlabs = BlockMetaSlab.registerCopperSlabs(cut, doubleSlabs,
                new String[] {"copper/cut_copper", "copper/exposed_cut_copper",
                        "copper/weathered_cut_copper", "copper/oxidized_cut_copper"});
        MboBlocks.copperTrapdoors = trapdoors;
        MboBlocks.copperDoors = doors;
        MboBlocks.copperBulbs = bulbs;
    }

    private static BlockMeta copperBlock(String name, boolean grate, String... stages) {
        BlockMeta copper = new BlockMeta(Material.iron, name, copperTextures(stages)).withCopper(grate);
        copper.setHardness(3.0F);
        copper.setResistance(6.0F);
        copper.setHarvestLevel("pickaxe", 1);
        copper.setLightOpacity(grate ? 0 : 255);
        return copper;
    }

    private static void registerLockable() {
        MboBlocks.lockableDoor = new BlockLockableDoor();
        MboBlocks.lockableChest = new BlockLockableChest();
        MboBlocks.lockableTrapdoor = new BlockLockableTrapdoor();
        MboBlocks.ironTrapdoor = new TrapDoorBase(Material.iron, "IronTrapdoor", "iron_trapdoor")
                .requireRedstone("mbo:iron_trapdoor.open", "mbo:iron_trapdoor.close");
        OreDictionary.registerOre("trapdoorIron", new ItemStack(MboBlocks.ironTrapdoor));
    }

    private static void registerMechanisms() {
        MboBlocks.barrel = new BlockBarrel();
        GameRegistry.registerBlock(MboBlocks.barrel, "Barrel");
        MboBlocks.campfire = new BlockCampfire();
        GameRegistry.registerBlock(MboBlocks.campfire, "Campfire");
        MboBlocks.observer = new BlockObserver();
        GameRegistry.registerBlock(MboBlocks.observer, "Observer");
        MboBlocks.invertedDaylightDetector = new BlockInvertedDaylightDetector();
        GameRegistry.registerBlock(MboBlocks.invertedDaylightDetector, "InvertedDaylightDetector");
        MboBlocks.slimeBlock = new BlockSlimeMBO();
        GameRegistry.registerBlock(MboBlocks.slimeBlock, "SlimeBlock");
    }

    private static void registerNature() {
        MboBlocks.leafLitter = new BlockLeafLitter();
        GameRegistry.registerBlock(MboBlocks.leafLitter, ItemLeafLitter.class, "LeafLitter");
        MboBlocks.bouncyBrownMushroomBlock = BlockBouncyMushroom.brown();
        GameRegistry.registerBlock(MboBlocks.bouncyBrownMushroomBlock, "BouncyBrownMushroomBlock");
        MboBlocks.bouncyRedMushroomBlock = BlockBouncyMushroom.red();
        GameRegistry.registerBlock(MboBlocks.bouncyRedMushroomBlock, "BouncyRedMushroomBlock");
        MboBlocks.glowshroom = new BlockMushroomMeta("Glowshroom", "mushroom/glowshroom", 3);

        MboBlocks.powderSnow = new BlockPowderSnow();
        GameRegistry.registerBlock(MboBlocks.powderSnow, "powder_snow");
        MboBlocks.hayNest = new ru.givler.mbo.block.fauna.BlockClutch(true);
        MboBlocks.groundClutch = new ru.givler.mbo.block.fauna.BlockClutch(false);
        GameRegistry.registerBlock(MboBlocks.hayNest, "hay_nest");
        GameRegistry.registerBlock(MboBlocks.groundClutch, null, "ground_clutch");
        GameRegistry.registerTileEntity(ru.givler.mbo.tileentity.TileClutch.class, "mbo:clutch");
        MboBlocks.turtleEgg = new BlockTurtleEgg();
        GameRegistry.registerBlock(MboBlocks.turtleEgg, ItemTurtleEgg.class, "turtle_egg");
        MboBlocks.frogspawn = new BlockFrogspawn();
        GameRegistry.registerBlock(MboBlocks.frogspawn, ItemFrogspawn.class, "frogspawn");
        MboBlocks.froglight = new BlockFroglight();
        GameRegistry.registerBlock(MboBlocks.froglight, ItemBlockMetadata.class, "froglight");
        BlockCoralPlant.register();
        MboBlocks.seaPickle = new BlockSeaPickle();
        GameRegistry.registerBlock(MboBlocks.seaPickle, BlockSeaPickle.PickleItem.class, "sea_pickle");
        BlockSeaPickle.dry = new BlockSeaPickle(false);
        GameRegistry.registerBlock(BlockSeaPickle.dry, (Class<? extends net.minecraft.item.ItemBlock>)null, "dry_sea_pickle");
        MboBlocks.blueIce = blueIce().register("blue_ice");
        MboBlocks.seagrassBlock = new BlockSeagrass();
        GameRegistry.registerBlock(MboBlocks.seagrassBlock, "seagrass");
    }

    static BlockBase blueIce() {
        return BlockBase.plain(Material.packedIce, "mbo.blue_ice", "stone/blue_ice")
                .withHardness(2.8F).withSlipperiness(.989F).withSound(Block.soundTypeGlass)
                .withTab(CreativeTabs.tabBlock).withSilkTouchOnly();
    }

    private static void registerMagic() {
        MboBlocks.magicFurnace = new BlockArcanum(Material.rock, "MagicFurnace");
        MboBlocks.magicSnare = new BlockMagicSnare();
        GameRegistry.registerBlock(MboBlocks.magicSnare, "magic_snare");
        MboBlocks.meteorBlock = BlockBase.plain(Material.rock, "meteor_block", "magic/meteor")
                .withLight(1.0F).register();
        MboBlocks.petrifiedStatue = new BlockPetrifiedStatue();
        GameRegistry.registerBlock(MboBlocks.petrifiedStatue, "petrified_statue");
        MboBlocks.frozenStatue = new BlockPetrifiedStatue(true);
        GameRegistry.registerBlock(MboBlocks.frozenStatue, "frozen_statue");
        MboBlocks.temporaryCobweb = temporary(BlockTemporaryMagic.Kind.COBWEB, "temporary_cobweb");
        MboBlocks.temporaryFrost = temporary(BlockTemporaryMagic.Kind.FROST, "temporary_frost");
        MboBlocks.temporaryLight = temporary(BlockTemporaryMagic.Kind.LIGHT, "temporary_light");
        MboBlocks.temporarySpectral = temporary(BlockTemporaryMagic.Kind.SPECTRAL, "temporary_spectral");
    }

    private static Block temporary(BlockTemporaryMagic.Kind kind, String name) {
        Block block = new BlockTemporaryMagic(kind);
        GameRegistry.registerBlock(block, name);
        return block;
    }

    private static void registerUtility() {
        MboBlocks.barrier = new BlockBarrier();
        MboBlocks.platformStation = new BlockPlatformStation();
        MboBlocks.descriptionWorkbench = new BlockDescriptionWorkbench();
        MboBlocks.colourFire = new BlockColourFire(true);
        GameRegistry.registerBlock(MboBlocks.colourFire, "ColourFire");
        MboBlocks.colourFireVanilla = new BlockColourFire(false);
        GameRegistry.registerBlock(MboBlocks.colourFireVanilla, "ColourFireVanilla");
        MboBlocks.modelCollisionPart = new BlockModelCollision();
        GameRegistry.registerBlock(MboBlocks.modelCollisionPart, "ModelCollisionPart");
    }

    private static void registerGroundCovers() {
        registerGroundCover(new BlockGroundCover(Blocks.grass, true));
        registerGroundCover(new BlockGroundCover(Blocks.gravel, false));
        registerGroundCover(new BlockGroundCover(Blocks.mycelium, false));
        registerGroundCoverVariants(Blocks.dirt, 3, false);
        registerGroundCoverVariants(Blocks.sand, 2, false);
        if (Loader.isModLoaded("BiomesOPlenty")) {
            Block bopGrass = biomesoplenty.api.content.BOPCBlocks.bopGrass;
            if (bopGrass != null) {
                registerGroundCover(new BlockGroundCover(bopGrass, false));
                registerGroundCover(new BlockMetaGroundCover(bopGrass, 1, false, BlockGroundCover.SurfaceEffect.SMOLDERING));
            }
            registerGroundCoverVariants(biomesoplenty.api.content.BOPCBlocks.newBopGrass, 3, true);
            registerGroundCoverVariants(biomesoplenty.api.content.BOPCBlocks.newBopDirt, 6, false);
            Block mud = biomesoplenty.api.content.BOPCBlocks.mud;
            if (mud != null) {
                registerGroundCover(new BlockMetaGroundCover(mud, 0, false, BlockGroundCover.SurfaceEffect.MUD));
                registerGroundCover(new BlockMetaGroundCover(mud, 1, false, BlockGroundCover.SurfaceEffect.QUICKSAND));
            }
            for (Block source : new Block[] {biomesoplenty.api.content.BOPCBlocks.hardDirt,
                    biomesoplenty.api.content.BOPCBlocks.hardSand, biomesoplenty.api.content.BOPCBlocks.driedDirt}) {
                if (source != null) registerGroundCover(new BlockGroundCover(source, false));
            }
        }
    }

    private static void registerGroundCoverVariants(Block source, int count, boolean tintedTop) {
        if (source == null) return;
        for (int meta = 0; meta < count; meta++) {
            registerGroundCover(new BlockMetaGroundCover(source, meta, tintedTop));
        }
    }

    private static void registerGroundCover(BlockGroundCover cover) {
        String source = (String) Block.blockRegistry.getNameForObject(cover.source);
        String name = "GroundCover_" + source.replace(':', '_') + "_" + cover.getSourceMetadata();
        GameRegistry.registerBlock(cover.setBlockName(name), BlockGroundCover.ItemGroundCover.class, name);
        GROUND_COVERS.add(cover);
    }

    private static void registerVerticalSlabs() {
        registerVerticalFamily(Blocks.planks, 6);
        registerVerticalFamily(Blocks.sandstone, 3);
        registerVerticalFamily(Blocks.stonebrick, 4);
        registerVerticalFamily(Blocks.quartz_block, 3);
        registerVerticalFamily(Blocks.dirt, 3);
        registerVerticalFamily(Blocks.stained_hardened_clay, 16);
        registerVerticalBasics(Blocks.stone, Blocks.cobblestone, Blocks.mossy_cobblestone,
                Blocks.brick_block, Blocks.nether_brick, Blocks.hardened_clay, Blocks.end_stone,
                MboBlocks.greyStone, MboBlocks.greyCobblestone, MboBlocks.irgadBrick, MboBlocks.endbrick,
                MboBlocks.imperialBrick, MboBlocks.heneizenBrick, MboBlocks.ashgarBrick, MboBlocks.firedClay, MboBlocks.smoothStone);

        registerVerticalFamily(MboBlocks.stonebrick, 4);
        registerVerticalFamily(MboBlocks.sandstone, 3);
        registerVerticalFamily(MboBlocks.tuff, 3);
        registerVerticalFamily(MboBlocks.prismarine, 3);
        registerVerticalFamily(MboBlocks.roofStandart, 3);
        registerVerticalFamily(MboBlocks.roofLaminated, 16);
        registerVerticalFamily(MboBlocks.roofSheet, 16);
        registerVerticalFamily(MboBlocks.roofFlake, 16);
        registerVerticalFamily(MboBlocks.roofWood, 6);

        MboBlocks.cutCopperVerticalSlabs = new BlockMetaVerticalSlab[12];
        for (int wax = 0; wax <= 8; wax += 8) {
            for (int stage = 0; stage < 4; stage++) {
                int state = wax + stage;
                BlockMetaVerticalSlab slab = new BlockMetaVerticalSlab(MboBlocks.cutCopper, state);
                registerVerticalSlab(slab, state);
                MboBlocks.cutCopperVerticalSlabs[state] = slab;
            }
        }

        for (String name : new String[] {"refined_planks", "nailed_planks", "mud_brick",
                "mud_pavement", "cobble_brick", "cobble_pavement", "firebricks",
                "yew_planks", "ironbark_planks", "ebony_planks", "thatch"}) {
            registerVerticalBasics(GameRegistry.findBlock("minefantasy2", name));
        }
        registerVerticalFamily(GameRegistry.findBlock("minefantasy2", "reinforced_stone"), 5);
        registerVerticalFamily(GameRegistry.findBlock("minefantasy2", "reinforced_stone_bricks"), 3);

        Block thaumWood = GameRegistry.findBlock("Thaumcraft", "blockWoodenDevice");
        if (thaumWood != null) {
            registerVerticalSlab(new BlockMetaVerticalSlab(thaumWood, 6), 6);
            registerVerticalSlab(new BlockMetaVerticalSlab(thaumWood, 7), 7);
        }
        Block thaumStone = GameRegistry.findBlock("Thaumcraft", "blockCosmeticSolid");
        if (thaumStone != null) {
            registerVerticalSlab(new BlockMetaVerticalSlab(thaumStone, 7), 7);
            registerVerticalSlab(new BlockMetaVerticalSlab(thaumStone, 11), 11);
        }
        if (Loader.isModLoaded("BiomesOPlenty")) {
            registerVerticalFamily(biomesoplenty.api.content.BOPCBlocks.planks, 15);
        }
    }

    private static void registerVerticalBasics(Block... sources) {
        for (Block source : sources) {
            if (source != null) registerVerticalSlab(new BlockVerticalSlab(source), 0);
        }
    }

    private static void registerVerticalFamily(Block source, int count) {
        if (source == null) return;
        for (int meta = 0; meta < count; meta++) {
            registerVerticalSlab(new BlockMetaVerticalSlab(source, meta), meta);
        }
    }

    private static void registerVerticalSlab(BlockVerticalSlab slab, int sourceMeta) {
        String source = (String) Block.blockRegistry.getNameForObject(slab.source);
        String name = "VerticalSlab_" + source.replace(':', '_') + "_" + sourceMeta;
        GameRegistry.registerBlock(slab.setBlockName(name), BlockVerticalSlab.ItemVerticalSlab.class, name);
        VERTICAL_SLABS.add(slab);
    }

    private static void registerWallCladding(BlockVerticalSlab slab) {
        Block source = slab.source;
        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(source);
        if (id == null || !supportsWallCladding(source, id)) return;
        int meta = slab.getSourceMetadata();
        BlockWallCladding cladding = slab instanceof BlockMetaVerticalSlab
                ? new BlockMetaWallCladding(source, meta) : new BlockWallCladding(source);
        String name = "WallCladding_" + id.modId + "_" + id.name + "_" + meta;
        GameRegistry.registerBlock(cladding.setBlockName(name), BlockWallCladding.ItemWallCladding.class, name);
        WALL_CLADDINGS.put(slab, cladding);
    }

    private static boolean supportsWallCladding(Block source, GameRegistry.UniqueIdentifier id) {
        if ("minecraft".equals(id.modId)) return source != Blocks.planks && source != Blocks.dirt;
        if ("mbo".equals(id.modId)) {
            return source == MboBlocks.greyStone || source == MboBlocks.greyCobblestone
                    || source == MboBlocks.smoothStone || source == MboBlocks.stonebrick
                    || source == MboBlocks.sandstone || source == MboBlocks.tuff || source == MboBlocks.prismarine
                    || source == MboBlocks.irgadBrick || source == MboBlocks.imperialBrick
                    || source == MboBlocks.heneizenBrick || source == MboBlocks.ashgarBrick
                    || source == MboBlocks.endbrick || source == MboBlocks.firedClay;
        }
        if ("Thaumcraft".equals(id.modId)) return "blockCosmeticSolid".equals(id.name);
        if ("caveabyss".equals(id.modId)) return CaveBuildingBlocks.supportsCladding(id.name);
        if (!"minefantasy2".equals(id.modId)) return false;
        switch (id.name) {
            case "mud_brick":
            case "mud_pavement":
            case "cobble_brick":
            case "cobble_pavement":
            case "firebricks":
            case "reinforced_stone":
            case "reinforced_stone_bricks":
                return true;
            default:
                return false;
        }
    }

    public static java.util.Collection<BlockWallCladding> getWallCladdings() {
        return Collections.unmodifiableCollection(WALL_CLADDINGS.values());
    }

    public static BlockWallCladding claddingFor(BlockVerticalSlab slab) { return WALL_CLADDINGS.get(slab); }

    private static void registerQuarterColumns() {
        BlockQuarterColumn[] columns = new BlockQuarterColumn[12];
        BlockQuarterColumn[] cubes = new BlockQuarterColumn[12];
        registerQuarterShapes(false, QUARTER_COLUMNS, columns);
        registerQuarterShapes(true, QUARTER_CUBES, cubes);
        MboBlocks.cutCopperColumns = columns;
        MboBlocks.cutCopperCubes = cubes;
    }

    private static void registerQuarterShapes(boolean cube,
            java.util.Map<BlockVerticalSlab,BlockQuarterColumn> shapes, BlockQuarterColumn[] copper) {
        for (BlockVerticalSlab slab : VERTICAL_SLABS) {
            BlockQuarterColumn shape = registerQuarterShape(slab, cube, shapes);
            if (slab.source == MboBlocks.cutCopper && shape.getCopperState() >= 0) {
                copper[shape.getCopperState()] = shape;
            }
        }
    }

    private static BlockQuarterColumn registerQuarterShape(BlockVerticalSlab slab, boolean cube,
            java.util.Map<BlockVerticalSlab,BlockQuarterColumn> shapes) {
        String source = (String)Block.blockRegistry.getNameForObject(slab.source);
        String name = (cube ? "QuarterCube_" : "QuarterColumn_") + source.replace(':', '_') + "_" + slab.getSourceMetadata();
        BlockQuarterColumn shape = new BlockQuarterColumn(slab,cube);
        GameRegistry.registerBlock(shape.setBlockName(name), BlockQuarterColumn.ItemQuarterColumn.class, name);
        shapes.put(slab,shape);
        return shape;
    }

    // CaveAbyss runs preInit after MBO. Complete its families before ordering tabs and adding recipes.
    public static void registerCaveAbyssShapes() {
        for (Block source : CaveBuildingBlocks.sources()) {
            BlockVerticalSlab slab = new BlockVerticalSlab(source);
            registerVerticalSlab(slab, 0);
            registerQuarterShape(slab, false, QUARTER_COLUMNS);
            registerQuarterShape(slab, true, QUARTER_CUBES);
            registerWallCladding(slab);
        }
    }

    public static BlockQuarterColumn columnFor(BlockVerticalSlab slab) { return QUARTER_COLUMNS.get(slab); }
    public static BlockQuarterColumn cubeFor(BlockVerticalSlab slab) { return QUARTER_CUBES.get(slab); }

    public static List<BlockGroundCover> getGroundCovers() {
        return Collections.unmodifiableList(GROUND_COVERS);
    }

    public static List<BlockVerticalSlab> getVerticalSlabs() {
        return Collections.unmodifiableList(VERTICAL_SLABS);
    }

    static void addVerticalSlabs(List<ItemStack> list, Block source, int meta) {
        for (BlockVerticalSlab slab : VERTICAL_SLABS) {
            if (slab.source == source && (meta < 0 || slab.ingredient().getItemDamage() == meta)) {
                list.add(new ItemStack(slab));
                list.add(new ItemStack(columnFor(slab)));
                list.add(new ItemStack(cubeFor(slab)));
                BlockWallCladding cladding = claddingFor(slab);
                if (cladding != null) list.add(new ItemStack(cladding));
            }
        }
    }

    /** Init: places derived shapes in their source blocks' creative tabs, next to them. */
    public static void orderCreativeTabs() {
        for (BlockVerticalSlab slab : VERTICAL_SLABS) orderVerticalSlab(slab, slab.ingredient());
        for (BlockGroundCover cover : GROUND_COVERS) {
            CreativeTabs tab = cover.source.getCreativeTabToDisplayOn();
            cover.setCreativeTab(tab);
            CreativeTabOrder.register(tab, cover.ingredient(), new ItemStack(cover));
        }
        orderStoneShapes(Blocks.stone, 0, MboBlocks.stairsVanillaStone, MboBlocks.slabVanillaStone);
        orderStoneShapes(Blocks.mossy_cobblestone, 0, MboBlocks.stairsMossyCobblestone, MboBlocks.slabMossyCobblestone);
        orderStoneShapes(Blocks.stonebrick, 1, MboBlocks.stairsMossyStonebrick, MboBlocks.slabMossyStonebrick);
        orderStoneShapes(Blocks.stonebrick, 2, MboBlocks.stairsCrackedStonebrick, MboBlocks.slabCrackedStonebrick);
    }

    private static void orderStoneShapes(Block source, int meta, Block stairs, Block slab) {
        CreativeTabs tab = source.getCreativeTabToDisplayOn();
        stairs.setCreativeTab(tab);
        slab.setCreativeTab(tab);
        CreativeTabOrder.register(tab, new ItemStack(source, 1, meta), new ItemStack(stairs), new ItemStack(slab));
    }

    private static void orderVerticalSlab(BlockVerticalSlab slab, ItemStack source) {
        CreativeTabs tab = slab.source.getCreativeTabToDisplayOn();
        if (tab == null || tab == CreativeTabRegistry.tabMBOblocks) return;
        slab.setCreativeTab(tab);
        BlockQuarterColumn column = QUARTER_COLUMNS.get(slab);
        column.setCreativeTab(tab);
        BlockQuarterColumn cube=cubeFor(slab);
        cube.setCreativeTab(tab);
        ItemStack anchor = source;
        int meta = source.getItemDamage();
        if (slab.source == Blocks.planks) anchor = new ItemStack(Blocks.wooden_slab, 1, meta);
        else if (slab.source == Blocks.sandstone && meta == 0) anchor = new ItemStack(Blocks.stone_slab, 1, 1);
        else if (slab.source == Blocks.cobblestone) anchor = new ItemStack(Blocks.stone_slab, 1, 3);
        else if (slab.source == Blocks.brick_block) anchor = new ItemStack(Blocks.stone_slab, 1, 4);
        else if (slab.source == Blocks.stonebrick && meta == 0) anchor = new ItemStack(Blocks.stone_slab, 1, 5);
        else if (slab.source == Blocks.nether_brick) anchor = new ItemStack(Blocks.stone_slab, 1, 6);
        else if (slab.source == Blocks.quartz_block && meta == 0) anchor = new ItemStack(Blocks.stone_slab, 1, 7);

        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(slab.source);
        Block caveSlab = CaveBuildingBlocks.variant(slab.source, "_slab");
        if (caveSlab != null) anchor = new ItemStack(caveSlab);
        if (id != null && "minefantasy2".equals(id.modId) && meta == 0) {
            String name = id.name;
            if ("firebricks".equals(name)) name = "firebrick";
            else if ("reinforced_stone_bricks".equals(name)) name = "reinforced_stone_brick";
            else if ("yew_planks".equals(name) || "ironbark_planks".equals(name) || "ebony_planks".equals(name)) {
                name = name.substring(0, name.length() - "_planks".length());
            }
            Block horizontal = GameRegistry.findBlock(id.modId, name + "_slab");
            if (horizontal != null) anchor = new ItemStack(horizontal);
        }
        if (id != null && "Thaumcraft".equals(id.modId)) {
            Block horizontal = GameRegistry.findBlock(id.modId, "blockWoodenDevice".equals(id.name)
                    ? "blockCosmeticSlabWood" : "blockCosmeticSlabStone");
            if (horizontal != null && ("blockWoodenDevice".equals(id.name) || meta == 7)) {
                anchor = new ItemStack(horizontal, 1, "blockWoodenDevice".equals(id.name) ? meta - 6 : 0);
            }
        }
        if (id != null && "BiomesOPlenty".equals(id.modId) && meta < 13) {
            Block horizontal = GameRegistry.findBlock(id.modId, meta < 8 ? "woodenSingleSlab1" : "woodenSingleSlab2");
            if (horizontal != null) anchor = new ItemStack(horizontal, 1, meta & 7);
        }
        BlockWallCladding cladding = claddingFor(slab);
        if (cladding != null) cladding.setCreativeTab(tab);
        CreativeTabOrder.register(tab, anchor, new ItemStack(slab), new ItemStack(column), new ItemStack(cube),
                cladding == null ? null : new ItemStack(cladding));
    }

    private static String[] copperTextures(String... stages) {
        String[] textures = new String[12];
        for (int i = 0; i < textures.length; i++)
            textures[i] = "copper/" + stages[i & 3];
        return textures;
    }
}
