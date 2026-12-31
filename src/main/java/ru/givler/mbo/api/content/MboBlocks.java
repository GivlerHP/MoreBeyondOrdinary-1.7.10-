package ru.givler.mbo.api.content;

import net.minecraft.block.Block;

/**
 * Blocks of MoreBeyondOrdinary (except decorative models, those are in {@link MboDecor}).
 *
 * <p>The single store of references: MBO registries create content directly into these fields during
 * MBO pre-init. Before that, and without MBO, the fields are null. Arrays are shared with MBO: read
 * them, never write. Field names are the API contract; implementation types (BlockMeta,
 * ItemCustomArmor...) are intentionally hidden behind Block.
 *
 * <p>With a hard dependency, access the fields after MBO pre-init (in your init or later).
 * With an optional one, look content up via GameRegistry.findBlock("mbo", registry name).
 *
 * <p>New content: a field in the matching group here and the assignment in the matching MBO registry.
 */
public final class MboBlocks {
    private MboBlocks() {}

    // Building blocks: stone, bricks, roofing, tuff, prismarine
    public static Block greyStone, greyCobblestone, greyCobblesMossy, smoothStone, sandstone, stonebrick,
            endbrick, imperialBrick, heneizenBrick, irgadBrick, ashgarBrick, firedClay, clayWall,
            roofStandart, roofUnfired, roofLaminated, roofSheet, roofFlake, roofWood, tuff, chiseledTuff,
            chiseledTuffBricks, prismarine, seaLantern, marineLantern, coralBlock, deadCoralBlock, glass, woodenBox,
            fogWhite, fogGrey;

    // Frameless glass
    public static Block framelessGlass, framelessStainedGlass, framelessTintedGlass;

    // Stairs
    public static Block stairsVanillaStone, stairsMossyCobblestone, stairsMossyStonebrick, stairsCrackedStonebrick;
    public static Block stairsStone, stairsGreyCobblestone, stairsSmoothStone, stairsSandstone,
            stairsStonebrick, stairsEndbrick, stairsImperialBrick, stairsHeneizenBrick, stairsIrgadBrick,
            stairsAshgarBrick, stairsFiredClay, stairsDirt;

    // Metadata stairs (arrays per variant)
    public static Block[] stairsRoofStandart, stairsRoofLaminated, stairsRoofSheet, stairsRoofFlake,
            stairsRoofWood, stairsTuff, stairsPrismarine;

    // Slabs
    public static Block slabVanillaStone, slabMossyCobblestone, slabMossyStonebrick, slabCrackedStonebrick;
    public static Block slabStone, slabCobblestone, slabSmoothStone, slabSandstone, slabStonebrick,
            slabEndbrick, slabImperialBrick, slabHeneizenBrick, slabIrgadBrick, slabAshgarBrick,
            slabFiredClay, slabDirt;

    // Metadata slabs (arrays per variant)
    public static Block[] slabRoofStandart, slabRoofLaminated, slabRoofSheet, slabRoofFlake, slabRoofWood,
            slabTuff, slabPrismarine;

    // Walls
    public static Block wallStonebrick, wallSandstone, wallAshgarBrick, wallFiredClay, wallSmoothStone,
            wallVanillaStonebrick, wallVanillaSandstone, wallVanillaBrick;
    public static Block[] wallTuff, wallPrismarine;

    // Fences and fence gates
    public static Block fenceVanilla, fenceGateSpruce, fenceGateBirch, fenceGateJungle, fenceGateAcacia,
            fenceGateDarkOak;

    // Multi-texture blocks: bookshelves, totems, debarked logs
    public static Block booksheelSkull, booksheelVoid, booksheelWeb, booksheelCandle, booksheelSkullWeb,
            booksheelSkullCandle, totemStone, woodTotemOak, woodTotemSpruce, woodTotemBirch, woodTotemJungle,
            woodTotemAcacia, woodTotemBigOak, debarkedOak, debarkedSpruce, debarkedBirch, debarkedJungle,
            debarkedAcacia, debarkedBigOak;

    // Shelves by wood type: oak, spruce, birch, jungle, acacia, dark oak
    public static Block[] shelves;

    // Copper: blocks, stairs and slabs (arrays per oxidation stage)
    public static Block copperBlock, cutCopper, chiseledCopper, copperGrate;
    public static Block[] cutCopperStairs, cutCopperSlabs, cutCopperDoubleSlabs;

    // Copper: quarter cubes, columns and vertical slabs
    public static Block[] cutCopperCubes, cutCopperColumns, cutCopperVerticalSlabs;

    // Copper: doors, trapdoors and bulbs
    public static Block[] copperDoors, copperTrapdoors, copperBulbs;

    // Lockable doors, trapdoors and chests
    public static Block lockableDoor, lockableChest, lockableTrapdoor, ironTrapdoor;

    // Mechanisms and utility blocks
    public static Block barrel, campfire, observer, invertedDaylightDetector, slimeBlock;

    // Workstations: stonecutter, loom; banner
    public static Block stonecutter, loom, banner;

    // Nature and fauna
    public static Block oyster, oysterShell, seaPickle, blueIce, suspiciousSand, suspiciousGravel, decoratedPot;
    public static Block hayNest, groundClutch;
    public static Block leafLitter, bouncyBrownMushroomBlock, bouncyRedMushroomBlock, powderSnow, turtleEgg,
            frogspawn, froglight, seagrassBlock, glowshroom;

    // Magic: Arcanum, snare, meteorite, statues, temporary spell blocks
    public static Block magicFurnace, magicSnare, meteorBlock, petrifiedStatue, frozenStatue,
            temporaryCobweb, temporaryFrost, temporaryLight, temporarySpectral;

    // Technical blocks: barrier, platform station, description workbench, colored fire, model collision part
    public static Block barrier, platformStation, descriptionWorkbench, colourFire, colourFireVanilla,
            modelCollisionPart;
}
