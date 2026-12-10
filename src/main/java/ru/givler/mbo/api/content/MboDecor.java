package ru.givler.mbo.api.content;

import net.minecraft.block.Block;

/**
 * Decorative models of MoreBeyondOrdinary: furniture, interiors, props, mirrors.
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
public final class MboDecor {
    private MboDecor() {}

    // Mirrors: regular and silver
    public static Block mirror, silverMirror;

    // Tailor interior
    public static Block threads, tailorShelf, cloth, dummy, hangers, pillow, rulers, scissors;

    // Alchemist interior
    public static Block ingredients, cauldron, bottles, books, alchemistShelf, alchemicalFlag;

    // Hunter interior
    public static Block arrow, bowWall, bow, ducks, furKnife, fur, horn, leatherDryer, rabbits, mooseHead,
            deerHead, deerLegendHead;

    // Trader interior
    public static Block magnifyinGlass, bagGold, coins, smallChest, scales;

    // Farmer interior
    public static Block bagsPotatoes, basketApples, basketBerries, bucket, carrot, garlic, hay, hayfork,
            jugs, shelfFlower, wateringCan, wheelBarrow;

    // Jeweler interior
    public static Block filledChest, pliers, jewelryHammer, amulet, instruments;

    // Registrar interior
    public static Block lute, broom, wanted, papers, keys, deskBell;

    // Armorer interior
    public static Block sword, swords, shield1, shield2, shield3, helmet, hammer, dragonSlayer, axe;

    // Engineer interior
    public static Block gas, oiler, gears, drawing1, drawing2, clock, brokenMechanism;

    // Books
    public static Block book0, book1, book2, book3, book4, book5, book6, book7, book8, book9;

    // Mushrooms
    public static Block vishroom;

    // Food and tableware
    public static Block plateVoid, plate1, plate2, plate3, plate4, plate5, plate6, plate7, plate8, plate9,
            plate10, cup, bottle;

    // Bricks
    public static Block bricks1, bricks2, bricks3, bricks4, bricks5, bricks6, bricks7;

    // Bones
    public static Block pileBones0, pileBones1, pileBones2, pileBones3, pileBones4, pileBones5, pileBones6,
            pileBones7, pileBones8, pileBones9;

    // Urns
    public static Block urn0, urn1, urn2, urn3, urn4, funeraryUrn0, funeraryUrn1, funeraryUrn2, funeraryUrn3;

    // Crypt
    public static Block altar, stonePedestal, stoneCoffin, statue, graveyardPlate0, graveyardPlate1,
            graveyardPlate2, graveyardPlate3;

    // Torture chamber
    public static Block tortureBag, tortureBagsOnTheFeet, tortureBedOnChains, tortureBeheading, tortureBench,
            tortureBundleOfKeys, tortureCorpseTruck, tortureDeathHorse, tortureEmbalmedCorpse, tortureGrave,
            tortureGuillotine, tortureHandcuffs, tortureHangedCorpse, tortureHook, tortureHourglass,
            tortureIronBall, tortureIronCage, tortureIronCollar, tortureIronMaiden, tortureKeys,
            torturePileOfRottingCorpses, torturePlaceOfSleep, torturePrisonWagon, tortureRope, tortureRope1,
            tortureRope2, tortureRope3, tortureRope4, tortureRope5, tortureRopeAroundTheNeck,
            tortureRopeCore, tortureSharpenedInThePads, tortureStoneGrave, tortureStretchingTable,
            tortureSuspendedCorpse, tortureToolsForOversupply, tortureToolsForOversupply1,
            tortureToolsForOversupply2, tortureToolsForOversupply3, tortureToolsForOversupply4,
            tortureToolsForOversupply5, tortureTortureTable, tortureTortureTable1, tortureTortureWithCoals,
            tortureWheeledCorpse, tortureWheeling, tortureWitchSChair;

    // Breakable loot container
    public static Block lootContainer;

    // Animated models
    public static Block wisp;
}
