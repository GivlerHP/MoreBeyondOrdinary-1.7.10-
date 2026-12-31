package ru.givler.mbo.api.content;

import net.minecraft.item.Item;

/**
 * Items of MoreBeyondOrdinary: materials, weapons, magic, bijouterie, armor, food, drinks, tools.
 *
 * <p>The single store of references: MBO registries create content directly into these fields during
 * MBO pre-init. Before that, and without MBO, the fields are null. Arrays are shared with MBO: read
 * them, never write. Field names are the API contract; implementation types (BlockMeta,
 * ItemCustomArmor...) are intentionally hidden behind Item.
 *
 * <p>With a hard dependency, access the fields after MBO pre-init (in your init or later).
 * With an optional one, look content up via GameRegistry.findItem("mbo", registry name).
 *
 * <p>New content: a field in the matching group here and the assignment in the matching MBO registry.
 */
public final class MboItems {
    private MboItems() {}

    // Materials
    public static Item copperIngot, honeycomb, metal, crystall, drop, sapphireHeart, sapphireEye,
            prismarineShard, prismarineCrystal, turtleScute, rabbitHide, rabbitFoot, goatHorn;

    // Buckets and fauna items
    public static Item powderSnowBucket, axolotlBucket, seagrass, nautilusShell, oysterMeat, cookedOyster, pearl, blackPearl, archaeologyBrush;
    public static final String[] POTTERY_PATTERNS = ("angler archer arms_up blade brewer burn danger explorer flow friend "
            + "guster heart heartbreak howl miner mourner plenty prize scrape sheaf shelter skull snort").split(" ");
    public static final Item[] potterySherds = new Item[POTTERY_PATTERNS.length];
    public static final Item[] fishBuckets = new Item[5];

    // Glyphs (totem items)
    public static Item glyphAmphibian, glyphDragon, glyphHawk, glyphMiner, glyphOwl, glyphWeapon,
            glyphCleansing, glyphHealing, glyphVoid;

    // Melee weapons
    public static Item brokenLongsword, brokenSword, brokenRapier, brokenMace, brokenAxe, brokenDagger,
            brokenCudgel, uchigatana, dragonSlayer;

    // Spectral weapons
    public static Item weaponRapier, torchWeapon;

    // Bows and arrows
    public static Item brokenBowHunting, effectArrow;

    // Magic staffs
    public static Item brokenStaffHealing, brokenWandWizard, brokenWandPyromancer;

    // Magic items
    public static Item spellScroll, spectralBow, spectralSword, spectralPickaxe, flamingAxe, frostAxe;

    // Amulets
    public static Item healingAmulet, vampirismAmulet, cleansingAmulet, phoenixAmulet, cowardAmulet,
            dragonAmulet, staminaAmulet, veilAmulet, thornsAmulet, strengthAmulet, mercenaryAmulet,
            goblinAmulet, goldBasicAmulet, silverBasicAmulet;

    // Rings
    public static Item lifeRing, staminaRing, damageRing, speedRing, lifeSmallRing, staminaSmallRing,
            damageSmallRing, speedSmallRing, smallBasicRing, basicRing, mushroomRing, strengthAttributeRing,
            dexterityAttributeRing, enduranceAttributeRing, spiritAttributeRing;

    // Belts
    public static Item fertilityBelt, fallBelt, minerBelt, waterminerBelt, knightBelt;

    // Armor: turtle helmet and the knight, mercenary, wanderer, pyromancer, cleric and wizard sets
    public static Item turtleHelmet, knightHelmet, knightChest, knightLegs, knightBoots, mercenaryHelmet,
            mercenaryChest, mercenaryLegs, mercenaryBoots, wandererHelmet, wandererChest, wandererLegs,
            wandererBoots, pyromancerHelmet, pyromancerChest, pyromancerLegs, pyromancerBoots, clericHelmet,
            clericChest, clericLegs, clericBoots, wizardHelmet, wizardChest, wizardLegs, wizardBoots;

    // Food
    public static Item foodBacon, foodBlackBread, foodFreshBread, foodBurger, foodChowder, foodSoup,
            foodCheese, foodDeliciousChicken, foodDeliciousSalad, foodDivineSteak, foodFriedSausage,
            foodMeatPie, foodStrangeFish, rabbitRaw, rabbitCooked, rabbitStew;
    public static Item duckRaw, duckCooked, duckEgg, muttonRaw, muttonCooked;

    // Drinks
    public static Item drinkWine, drinkMulledWine, drinkAle, drinkBeer, drinkBarrelBeer, drinkMead,
            drinkCider, drinkBrandy, drinkTincure, drinkBreathWyvern;

    // Lockable door items (place the block)
    public static Item lockableDoorItem;
    public static Item[] copperDoorItems;

    // Boats (vanilla wood types and Biomes O' Plenty; bop* are null without BoP)
    public static Item vanillaBoats, vanillaChestBoats, bopBoats, bopChestBoats;

    // Tools: lockpick, admin key, editors
    public static Item lockpick, adminKey, adminLighter, platformEditor, dungeonEditor;

    // Debug
    public static Item tooltipDemo;
}
