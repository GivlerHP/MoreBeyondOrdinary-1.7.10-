package ru.givler.mbo.registry;

import ru.givler.mbo.api.content.MboDecor;

import ru.givler.mbo.api.content.MboPotions;

import net.minecraft.block.material.Material;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import ru.givler.mbo.block.BlockDecorModel;
import ru.givler.mbo.block.model.BlockConnectedRope;
import ru.givler.mbo.block.special.BlockDestructibleLootContainer;
import ru.givler.mbo.block.model.BlockModelFood;

import static net.minecraft.block.Block.*;

/** MBO decorative models: created in {@link #register()}, registered in {@link #registerModels()}. */
public final class DecorBlockRegistry {
    private DecorBlockRegistry() {}

    /** Pre-init: creates the decorative models. */
    public static void register(){
        // Mirrors: regular and silver
        MboDecor.mirror = new ru.givler.mbo.block.BlockMirror();
        MboDecor.silverMirror = new ru.givler.mbo.block.BlockMirror(true);

        // Tailor interior
        MboDecor.threads = new BlockDecorModel(Material.cloth, "ModelThreads", "threads", "threads");
        MboDecor.tailorShelf = new BlockDecorModel(Material.wood,"ModelTailorShelf", "tailor's_shelf", "tailor's_shelf");
        MboDecor.cloth = new BlockDecorModel(Material.cloth,"ModelCloth", "cloth", "cloth")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);
        MboDecor.dummy = new BlockDecorModel(Material.wood, "ModelDummy", "dummy", "dummy")
                .withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 1.6F, 0.8F);
        MboDecor.hangers = new BlockDecorModel(Material.wood,"ModelHangers", "hangers", "hangers")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);
        MboDecor.pillow = new BlockDecorModel(Material.cloth,"ModelPillow", "pillow_for_needles", "pillow_for_needles");
        MboDecor.rulers = new BlockDecorModel(Material.wood,"ModelRulers", "rulers", "rulers")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);
        MboDecor.scissors = new BlockDecorModel(Material.iron,"ModelScissors", "scissors", "scissors");

        // Alchemist interior
        MboDecor.ingredients = new BlockDecorModel(Material.wood,"ModelIngredients", "ingredients", "ingredients")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);
        MboDecor.cauldron = new BlockDecorModel(Material.iron,"ModelCauldron", "cauldron", "cauldron");
        MboDecor.bottles = new BlockDecorModel(Material.glass,"ModelBottles", "bottles", "bottles");
        MboDecor.books = new BlockDecorModel(Material.wood,"ModelBooks", "books", "books");

        MboDecor.alchemistShelf = new BlockDecorModel(Material.wood,"ModelAlchemistShelf", "alchemist's_shelf", "alchemist's_shelf");

        MboDecor.alchemicalFlag = new BlockDecorModel(Material.cloth,"ModelAlchemicalFlag", "alchemical_flag", "alchemical_flag")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        // Hunter interior
        MboDecor.arrow = new BlockDecorModel(Material.wood,"ModelArrow", "arrows", "arrows")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.2F, 1.0F);

        MboDecor.bowWall = new BlockDecorModel(Material.wood,"ModelBowWall", "bow", "bow_on_the_wall")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.bow = new BlockDecorModel(Material.wood,"ModelBow", "bow", "bow")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.2F, 1.0F);

        MboDecor.ducks = new BlockDecorModel(Material.cloth,"ModelDucks", "ducks", "ducks")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.furKnife = new BlockDecorModel(Material.cloth,"ModelFurKnife", "fur_with_a_knife", "fur_with_a_knife")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.1F, 1.0F);

        MboDecor.fur = new BlockDecorModel(Material.cloth,"ModelFur", "fur", "fur")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.1F, 1.0F);

        MboDecor.horn = new BlockDecorModel(Material.cloth,"ModelHorn", "horn", "horn")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.leatherDryer = new BlockDecorModel(Material.wood,"ModelLeatherDryer", "leather_dryer", "leather_dryer")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.7F, 1.0F);

        MboDecor.rabbits = new BlockDecorModel(Material.cloth,"ModelRabbits", "rabbits", "rabbits")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.mooseHead = new BlockDecorModel(Material.cloth,"ModelMooseHead", "moose_head", "moose_head")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);

        MboDecor.deerHead = new BlockDecorModel(Material.cloth,"ModelDeerHead", "deer_head", "deer_head")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);

        MboDecor.deerLegendHead = new BlockDecorModel(Material.cloth,"ModelDeerLegendHead", "deer_legend_head", "deer_head")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        // Trader interior
        MboDecor.magnifyinGlass = new BlockDecorModel(Material.glass,"ModelMagnifyinGlass", "magnifying_glass", "magnifying_glass")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.1F, 1.0F);

        MboDecor.bagGold = new BlockDecorModel(Material.cloth,"ModelBagGold", "bag_of_gold", "bag_of_gold");

        MboDecor.coins = new BlockDecorModel(Material.iron,"ModelCoins", "coins", "coins")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.2F, 1.0F);

        MboDecor.smallChest = new BlockDecorModel(Material.wood,"ModelSmallChest", "small_chest", "small_chest")
                .withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.5F, 0.8F);

        MboDecor.scales = new BlockDecorModel(Material.iron,"ModelScales", "scales", "scales")
                .withRotatingBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.5F, 0.9F);

        // Farmer interior
        MboDecor.bagsPotatoes = new BlockDecorModel(Material.cloth,"ModelBagsPotatoes", "bags_of_potatoes", "bags_of_potatoes");

        MboDecor.basketApples = new BlockDecorModel(Material.cloth,"ModelBasketApples", "basket_of_apples", "basket_of_apples")
                .withRotatingBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.3F, 0.9F);

        MboDecor.basketBerries = new BlockDecorModel(Material.cloth,"ModelBasketBerries", "basket_of_berries", "basket_of_berries")
                .withRotatingBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.4F, 0.9F);

        MboDecor.bucket = new BlockDecorModel(Material.iron,"ModelBucket", "bucket", "bucket")
                .withRotatingBounds(0.3F, 0.0F, 0.3F, 0.7F, 0.4F, 0.7F);

        MboDecor.carrot = new BlockDecorModel(Material.plants,"ModelCarrot", "carrot", "carrot")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.2F, 1.0F);

        MboDecor.garlic = new BlockDecorModel(Material.plants,"ModelGarlic", "garlic", "garlic")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.hay = new BlockDecorModel(Material.grass,"ModelHay", "hay", "hay")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.1F, 1.0F);

        MboDecor.hayfork = new BlockDecorModel(Material.iron,"ModelHayfork", "hayfork", "hayfork")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.jugs = new BlockDecorModel(Material.clay,"ModelJugs", "jugs", "jugs");

        MboDecor.shelfFlower = new BlockDecorModel(Material.wood,"ModelShelfFlower", "shelf_with_flower", "shelf_with_flower");

        MboDecor.wateringCan = new BlockDecorModel(Material.iron,"ModelWateringCan", "watering_can", "watering_can")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);


        MboDecor.wheelBarrow = new BlockDecorModel(Material.wood,"ModelWheelBarrow", "wheelbarrow", "wheelbarrow")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);


        // Jeweler interior
        MboDecor.filledChest = new BlockDecorModel(Material.wood,"ModelFilledChest", "small_filled_chest", "small_filled_chest")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.6F, 1.0F);


        MboDecor.pliers = new BlockDecorModel(Material.iron,"ModelPliers", "pliers", "pliers")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.3F, 1.0F);

        MboDecor.jewelryHammer = new BlockDecorModel(Material.iron,"ModelJewelryHammer", "jewelry_hammer", "jewelry_hammer")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.3F, 1.0F);

        MboDecor.amulet = new BlockDecorModel(Material.iron,"ModelAmulet", "amulet", "amulet")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.instruments = new BlockDecorModel(Material.wood,"ModelInstruments", "instruments", "instruments")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        // Registrar interior
        MboDecor.lute = new BlockDecorModel(Material.wood,"ModelLute", "lute", "lute")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.broom = new BlockDecorModel(Material.wood,"ModelBroom", "broom", "broom")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.5F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.wanted = new BlockDecorModel(Material.cloth,"ModelWanted", "wanted", "wanted")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.papers = new BlockDecorModel(Material.cloth,"ModelPapers", "papers", "papers")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.2F, 1.0F);

        MboDecor.keys = new BlockDecorModel(Material.iron,"ModelKeys", "keys", "keys")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.deskBell = new BlockDecorModel(Material.iron,"ModelDeskBell", "desk_bell", "desk_bell")
                .withRotatingBounds(0.3F, 0.0F, 0.3F, 0.7F, 0.3F, 0.7F)
                .setCollisionEnabled(false);

        // Armorer interior
        MboDecor.sword = new BlockDecorModel(Material.iron,"ModelSword", "sword", "sword")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.2F, 1.0F);

        MboDecor.swords = new BlockDecorModel(Material.iron,"ModelSwords", "swords", "swords")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.2F, 1.0F);


        MboDecor.shield1 = new BlockDecorModel(Material.wood,"ModelShield1", "shield1", "shield")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.shield2 = new BlockDecorModel(Material.wood,"ModelShield2", "shield2", "shield")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.shield3 = new BlockDecorModel(Material.wood,"ModelShield3", "shield3", "shield")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.helmet = new BlockDecorModel(Material.iron,"ModelHelmet", "helmet", "helmet")
                .withRotatingBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.7F, 0.9F);

        MboDecor.hammer = new BlockDecorModel(Material.iron,"ModelHammer", "hammer", "hammer");

        MboDecor.dragonSlayer = new BlockDecorModel(Material.iron, "ModelDragonSlayer", "dragon_slayer", "dragon_slayer")
                .setModelHeight(2)
                .withRotatingBounds(0.0F, 0.0F, 0.4F, 0.7F, 2.0F, 0.6F);

        MboDecor.dragonSlayer.setStepSound(soundTypeAnvil);

        MboDecor.axe = new BlockDecorModel(Material.iron,"ModelAxe", "axe", "axe")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        // Engineer interior
        MboDecor.gas = new BlockDecorModel(Material.iron,"ModelGas", "gas_cylinders", "gas_cylinders")
                .withRotatingBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.7F, 0.9F);

        MboDecor.oiler = new BlockDecorModel(Material.iron,"ModelOiler", "oiler", "oiler")
                .withRotatingBounds(0.3F, 0.0F, 0.3F, 0.7F, 0.6F, 0.7F);

        MboDecor.gears = new BlockDecorModel(Material.iron,"ModelGears", "gears", "gears")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.2F, 1.0F);

        MboDecor.drawing1 = new BlockDecorModel(Material.cloth,"ModelDrawing1", "drawing1", "drawing")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.drawing2 = new BlockDecorModel(Material.cloth,"ModelDrawing2", "drawing2", "drawing")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.clock = new BlockDecorModel(Material.wood,"ModelClock", "clock", "clock")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setCollisionEnabled(false);

        MboDecor.brokenMechanism = new BlockDecorModel(Material.iron,"ModelBrokenMechanism", "broken_mechanism", "broken_mechanism")
                .withRotatingBounds(0.3F, 0.0F, 0.3F, 0.7F, 0.3F, 0.7F);


        // Books
        MboDecor.book0 = new BlockDecorModel(Material.cloth, "ModelBook0", "book_0", "book_0")
                .withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.3F, 0.8F);
        MboDecor.book1 = new BlockDecorModel(Material.cloth, "ModelBook1", "book_1", "book_1")
                .withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.5F, 0.8F);
        MboDecor.book2 = new BlockDecorModel(Material.cloth, "ModelBook2", "book_2", "book_2")
                .withRotatingBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.6F, 0.9F);
        MboDecor.book3 = new BlockDecorModel(Material.cloth, "ModelBook3", "book_3", "book_3")
                .withRotatingBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.7F, 0.9F);
        MboDecor.book4 = new BlockDecorModel(Material.cloth, "ModelBook4", "book_4", "book_4")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.65F, 1.0F);
        MboDecor.book5 = new BlockDecorModel(Material.cloth, "ModelBook5", "book_5", "book_5")
                .withRotatingBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.75F, 0.9F);
        MboDecor.book6 = new BlockDecorModel(Material.cloth, "ModelBook6", "book_6", "book_6")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.65F, 1.0F);
        MboDecor.book7 = new BlockDecorModel(Material.cloth, "ModelBook7", "book_7", "book_7")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.65F, 1.0F);
        MboDecor.book8 = new BlockDecorModel(Material.cloth, "ModelBook8", "book_8", "book_8")
                .withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.3F, 0.8F);
        MboDecor.book9 = new BlockDecorModel(Material.cloth, "ModelBook9", "book_9", "book_9");


        // Mushrooms
        MboDecor.vishroom = new BlockDecorModel(Material.plants, "ModelVishroom", "vishroom", "vishroom")
                .withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.5F, 0.8F);

        // Food and tableware
        MboDecor.plateVoid = new BlockDecorModel(Material.iron, "ModelPlateVoid", "plate_empty", "plate");
        MboDecor.plateVoid.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plateVoid).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);

        MboDecor.plate1 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate1", "plate_1", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(6)
                .setSaturationModifier(0.4F)
                .setEatDelay(30);
        MboDecor.plate1.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate1).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);
        MboDecor.plate2 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate2", "plate_2", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(4)
                .setSaturationModifier(0.4F)
                .setEatDelay(30);
        MboDecor.plate2.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate2).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);
        MboDecor.plate3 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate3", "plate_3", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(6)
                .setSaturationModifier(0.4F)
                .setEatDelay(30);
        MboDecor.plate3.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate3).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);
        MboDecor.plate4 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate4", "plate_4", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(7)
                .setSaturationModifier(0.4F)
                .setEatDelay(30);
        MboDecor.plate4.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate4).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);
        MboDecor.plate5 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate5", "plate_5", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(8)
                .setSaturationModifier(0.4F)
                .setEatDelay(30);
        MboDecor.plate5.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate5).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);
        MboDecor.plate6 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate6", "plate_6", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(6)
                .setSaturationModifier(0.4F)
                .setEatDelay(30);
        MboDecor.plate6.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate6).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);
        MboDecor.plate7 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate7", "plate_7", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(7)
                .setSaturationModifier(0.4F)
                .setEatDelay(30);
        MboDecor.plate7.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate7).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);
        MboDecor.plate8 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate8", "plate_8", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(4)
                .setSaturationModifier(0.4F)
                .setEatDelay(30);
        MboDecor.plate8.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate8).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);
        MboDecor.plate9 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate9", "plate_9", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(4)
                .setSaturationModifier(0.4F)
                .setEatDelay(30);
        MboDecor.plate9.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate9).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);
        MboDecor.plate10 = ((BlockModelFood) new BlockModelFood(Material.cloth, "ModelPlate10", "plate_10", "plate"))
                .setEmptyBlock(MboDecor.plateVoid)
                .setFoodAmount(4)
                .setSaturationModifier(0.4F)
                .setEatSound("mbo:omnomnom")
                .setEatDelay(30).
                setFoodEffects(
                    new PotionEffect(MboPotions.sixthSense.id, 200, 0),
                    new PotionEffect(Potion.confusion.id, 600, 1)
        );
        MboDecor.plate10.setStepSound(soundTypeGlass);
        ((BlockDecorModel) MboDecor.plate10).withRotatingBounds(0.2F, 0.0F, 0.2F, 0.8F, 0.1F, 0.8F);

        // Animated models
        MboDecor.wisp = new BlockDecorModel(Material.cloth,"ModelWisp", "wisp", "wisp")
                .withAnimation("idle", true)
                .withAnimatedTexture(6, 100)
                .withParticleTexture("wisp_0");

        // Food and tableware
        MboDecor.cup = new BlockDecorModel(Material.glass, "ModelCup", "cup", "cup")
                .withRotatingBounds(0.4F, 0.0F, 0.4F, 0.6F, 0.3F, 0.6F);

        MboDecor.bottle  = new BlockDecorModel(Material.glass, "ModelBottle", "bottle", "bottle");
        ((BlockDecorModel) MboDecor.bottle).withRotatingBounds(0.4F, 0.0F, 0.4F, 0.6F, 0.5F, 0.6F);

        // Breakable loot container
        MboDecor.lootContainer = new BlockDestructibleLootContainer(Material.cloth, "LootContainer");

        // Bricks
        MboDecor.bricks1 = new BlockDecorModel(Material.rock, "ModelBricks1", "bricks_1", "bricks_1")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        MboDecor.bricks1.setStepSound(soundTypeStone);
        MboDecor.bricks2 = new BlockDecorModel(Material.rock, "ModelBricks2", "bricks_2", "bricks_2")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        MboDecor.bricks2.setStepSound(soundTypeStone);
        MboDecor.bricks3 = new BlockDecorModel(Material.rock, "ModelBricks3", "bricks_3", "bricks_3")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        MboDecor.bricks3.setStepSound(soundTypeStone);
        MboDecor.bricks4 = new BlockDecorModel(Material.rock, "ModelBricks4", "bricks_4", "bricks_4");
        MboDecor.bricks5 = new BlockDecorModel(Material.rock, "ModelBricks5", "bricks_5", "bricks_5");
        MboDecor.bricks6 = new BlockDecorModel(Material.rock, "ModelBricks6", "bricks_6", "bricks_6");
        MboDecor.bricks6.setStepSound(soundTypeStone);
        MboDecor.bricks7 = new BlockDecorModel(Material.rock, "ModelBricks7", "bricks_7", "bricks_7");
        MboDecor.bricks7.setStepSound(soundTypeStone);

        // Bones
        MboDecor.pileBones0 = new BlockDecorModel(Material.rock, "ModelPileBones0", "pile_of_bones_0", "pile_of_bones_0");
        MboDecor.pileBones0.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones0).withRotatingBounds(0.25F, 0.0F, 0.6F, 0.8F, 0.35F, 0.9F);

        MboDecor.pileBones1 = new BlockDecorModel(Material.rock, "ModelPileBones1", "pile_of_bones_1", "pile_of_bones_1");
        MboDecor.pileBones1.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones1).withRotatingBounds(0.1F, 0.0F, 0.2F, 0.7F, 0.5F, 0.7F);

        MboDecor.pileBones2 = new BlockDecorModel(Material.rock, "ModelPileBones2", "pile_of_bones_2", "pile_of_bones_2");
        MboDecor.pileBones2.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones2).withRotatingBounds(0.2F, 0.0F, 0.0F, 0.8F, 0.8F, 0.35F);

        MboDecor.pileBones3 = new BlockDecorModel(Material.rock, "ModelPileBones3", "pile_of_bones_3", "pile_of_bones_3");
        MboDecor.pileBones3.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones3).withRotatingBounds(0.15F, 0.0F, 0.0F, 0.9F, 0.5F, 0.9F);

        MboDecor.pileBones4 = new BlockDecorModel(Material.rock, "ModelPileBones4", "pile_of_bones_4", "pile_of_bones_4");
        MboDecor.pileBones4.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones4).withRotatingBounds(0.3F, 0.0F, 0.1F, 1.0F, 0.7F, 0.65F);

        MboDecor.pileBones5 = new BlockDecorModel(Material.rock, "ModelPileBones5", "pile_of_bones_5", "pile_of_bones_5");
        MboDecor.pileBones5.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones5).withRotatingBounds(0.15F, 0.0F, 0.0F, 0.85F, 0.25F, 1.0F);

        MboDecor.pileBones6 = new BlockDecorModel(Material.rock, "ModelPileBones6", "pile_of_bones_6", "pile_of_bones_6");
        MboDecor.pileBones6.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones6).withRotatingBounds(0.3F, 0.0F, 0.0F, 0.8F, 0.45F, 1.0F);

        MboDecor.pileBones7 = new BlockDecorModel(Material.rock, "ModelPileBones7", "pile_of_bones_7", "pile_of_bones_7");
        MboDecor.pileBones7.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones7).withRotatingBounds(0.15F, 0.0F, 0.1F, 0.85F, 0.3F, 1.0F);
        MboDecor.pileBones8 = new BlockDecorModel(Material.rock, "ModelPileBones8", "pile_of_bones_8", "pile_of_bones_8");
        MboDecor.pileBones8.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones8).withRotatingBounds(0.15F, 0.0F, 0.0F, 0.85F, 0.25F, 1.0F);
        MboDecor.pileBones9 = new BlockDecorModel(Material.rock, "ModelPileBones9", "pile_of_bones_9", "pile_of_bones_9");
        MboDecor.pileBones9.setStepSound(soundTypeStone);
        ((BlockDecorModel) MboDecor.pileBones9).withRotatingBounds(0.2F, 0.0F, 0.0F, 0.8F, 0.8F, 0.35F);

        // Urns
        MboDecor.urn0 = new BlockDecorModel(Material.rock, "ModelUrn0", "urn_0", "urn_0");
        MboDecor.urn1 = new BlockDecorModel(Material.rock, "ModelUrn1", "urn_1", "urn_1");
        MboDecor.urn2 = new BlockDecorModel(Material.rock, "ModelUrn2", "urn_2", "urn_1");
        MboDecor.urn3 = new BlockDecorModel(Material.rock, "ModelUrn3", "urn_3", "urn_1");
        MboDecor.urn4 = new BlockDecorModel(Material.rock, "ModelUrn4", "urn_4", "urn_4");

        MboDecor.funeraryUrn0 = new BlockDecorModel(Material.rock, "ModelFuneraryUrn0", "funerary_urn_0", "funerary_urn_0");
        MboDecor.funeraryUrn1 = new BlockDecorModel(Material.rock, "ModelFuneraryUrn1", "funerary_urn_1", "funerary_urn_1");
        MboDecor.funeraryUrn2 = new BlockDecorModel(Material.rock, "ModelFuneraryUrn2", "funerary_urn_2", "funerary_urn_2");
        MboDecor.funeraryUrn3 = new BlockDecorModel(Material.rock, "ModelFuneraryUrn3", "funerary_urn_3", "funerary_urn_3")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .setModelHeight(2);

        // Crypt
        MboDecor.altar = new BlockDecorModel(Material.rock, "ModelAltar", "altar", "altar")
                .addSideCollision(-1).addSideCollision(1);;
        ((BlockDecorModel) MboDecor.altar).withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);

        MboDecor.stonePedestal = new BlockDecorModel(Material.rock, "ModelStonePedestal", "stone_pedestal", "stone_pedestal")
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);

        MboDecor.stoneCoffin = new BlockDecorModel(Material.rock, "ModelStoneCoffin", "stone_coffin", "stone_coffin").
        addForwardCollision(-1)
                .withRotatingBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);

        MboDecor.statue = new BlockDecorModel(Material.rock, "ModelStatue", "statue", "statue")
                .withRotatingBounds(0.17F, 0.0F, 0.32F, 0.83F, 1.0F, 0.68F)
                .addVerticalCollisionUsingBaseBounds(1);

        registerTortureModels();
    }

    /** Torture chamber. */
    private static void registerTortureModels() {
        MboDecor.tortureCorpseTruck = new BlockDecorModel(Material.wood, "ModelTortureCorpseTruck", "instruments_of_torture/corpse_truck", "instruments_of_torture/corpse_truck")
                .withModelCells();

        MboDecor.tortureBag = new BlockDecorModel(Material.cloth, "ModelTortureBag", "instruments_of_torture/bag", "instruments_of_torture/bag")
                .withModelOffsetY(-0.1250F)
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureBedOnChains = new BlockDecorModel(Material.wood, "ModelTortureBedOnChains", "instruments_of_torture/bed_on_chains", "instruments_of_torture/bed_on_chains")
                .withModelOffsetY(0.2625F)
                .withSleepingNoRespawn(0.3875F,1,.7F,.5625F)
                .withMultipartCollisionBoxes(new float[][] {
            {0.125F, 0.2625F, 0.0F, 1.875F, 0.3875F, 0.875F},
        });

        MboDecor.tortureBeheading = new BlockDecorModel(Material.wood, "ModelTortureBeheading", "instruments_of_torture/beheading", "instruments_of_torture/beheading")
                .withModelCells();

        MboDecor.tortureBench = new BlockDecorModel(Material.wood, "ModelTortureBench", "instruments_of_torture/bench", "instruments_of_torture/bench")
                .withModelCells()
                .withSeats(new float[]{0F,.5F,.5F},new float[]{1F,.5F,.5F});

        MboDecor.tortureBundleOfKeys = new BlockDecorModel(Material.iron, "ModelTortureBundleOfKeys", "instruments_of_torture/bundle_of_keys", "instruments_of_torture/bundle_of_keys")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureBagsOnTheFeet = new BlockDecorModel(Material.cloth, "ModelTortureBagsOnTheFeet", "instruments_of_torture/bags_on_the_feet", "instruments_of_torture/bags_on_the_feet")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureDeathHorse = new BlockDecorModel(Material.wood, "ModelTortureDeathHorse", "instruments_of_torture/death_horse", "instruments_of_torture/death_horse")
                .withMultipartCollisionBoxes(new float[][] {
            {0.187500F, 0.000000F, 0.000000F, 0.312500F, 0.625000F, 0.187500F},
            {0.187500F, 0.000000F, 0.812500F, 0.312500F, 0.625000F, 1.000000F},
            {0.187500F, 0.625000F, 0.000000F, 0.812500F, 0.875000F, 0.187500F},
            {0.187500F, 0.625000F, 0.812500F, 0.812500F, 0.875000F, 1.000000F},
            {0.312500F, 0.187500F, 0.062500F, 0.687500F, 0.375000F, 0.125000F},
            {0.312500F, 0.187500F, 0.875000F, 0.687500F, 0.375000F, 0.937500F},
            {0.375000F, 0.625000F, 0.000000F, 0.625000F, 0.875000F, 1.000000F},
            {0.687500F, 0.000000F, 0.000000F, 0.812500F, 0.625000F, 0.187500F},
            {0.687500F, 0.000000F, 0.812500F, 0.812500F, 0.625000F, 1.000000F},
        });

        MboDecor.tortureEmbalmedCorpse = new BlockDecorModel(Material.cloth, "ModelTortureEmbalmedCorpse", "instruments_of_torture/embalmed_corpse", "instruments_of_torture/embalmed_corpse")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureGrave = new BlockDecorModel(Material.rock, "ModelTortureGrave", "instruments_of_torture/grave", "instruments_of_torture/grave")
                .withMultipartCollisionBoxes(new float[][] {
            {-0.251000F, 0.005250F, -0.251000F, 1.251000F, 0.007250F, 2.001000F},
            {0.000000F, 0.000000F, 0.000000F, 1.000000F, 0.006250F, 1.750000F},
            {0.542826F, 0.000000F, 0.155250F, 0.977658F, 0.378032F, 0.157250F},
            {0.786792F, 0.288640F, 0.112500F, 0.901116F, 0.402964F, 0.200000F},
            {0.803124F, 0.304972F, 0.125000F, 1.195715F, 1.137284F, 0.187500F},
            {1.073805F, 0.981550F, 0.112500F, 1.212047F, 1.153617F, 0.200000F},
        });

        MboDecor.tortureGuillotine = new BlockDecorModel(Material.iron, "ModelTortureGuillotine", "instruments_of_torture/guillotine", "instruments_of_torture/guillotine")
                .withModelOffsetY(1.0000F)
                .withModelCells();

        MboDecor.tortureHandcuffs = new BlockDecorModel(Material.iron, "ModelTortureHandcuffs", "instruments_of_torture/handcuffs", "instruments_of_torture/handcuffs")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureHangedCorpse = new BlockDecorModel(Material.cloth, "ModelTortureHangedCorpse", "instruments_of_torture/hanged_corpse", "instruments_of_torture/hanged_corpse")
                .withModelOffsetY(1.0000F)
                .withMultipartCollisionBoxes(new float[][] {
                    {.0625F, 0, .25F, .9375F, 1, 1},
                    {.4375F, 1, .4375F, .5625F, 2, .5625F}
                })
                .setCollisionEnabled(false);

        MboDecor.tortureHook = new BlockDecorModel(Material.iron, "ModelTortureHook", "instruments_of_torture/hook", "instruments_of_torture/hook")
                .withRotatingBounds(0.4375F, 0.2500F, 0.3750F, 0.5625F, 1.0000F, 0.8750F)
                .setCollisionEnabled(false);

        MboDecor.tortureHourglass = new BlockDecorModel(Material.iron, "ModelTortureHourglass", "instruments_of_torture/hourglass", "instruments_of_torture/hourglass")
                .withModelCells();

        MboDecor.tortureIronBall = new BlockDecorModel(Material.iron, "ModelTortureIronBall", "instruments_of_torture/iron_ball", "instruments_of_torture/iron_ball")
                .withModelCells();

        MboDecor.tortureIronCage = new ru.givler.mbo.block.model.BlockDecorCage();

        MboDecor.tortureIronCollar = new BlockDecorModel(Material.iron, "ModelTortureIronCollar", "instruments_of_torture/iron_collar", "instruments_of_torture/iron_collar")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureIronMaiden = new BlockDecorModel(Material.iron, "ModelTortureIronMaiden", "instruments_of_torture/iron_maiden", "instruments_of_torture/iron_maiden")
                .withModelOffsetY(0.8750F)
                .withModelCells();

        MboDecor.tortureKeys = new BlockDecorModel(Material.iron, "ModelTortureKeys", "instruments_of_torture/keys", "instruments_of_torture/keys")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.torturePileOfRottingCorpses = new BlockDecorModel(Material.cloth, "ModelTorturePileOfRottingCorpses", "instruments_of_torture/pile_of_rotting_corpses", "instruments_of_torture/pile_of_rotting_corpses")
                .withModelOffsetY(0.1875F)
                .withModelCells()
                .setCollisionEnabled(false)
                .withAnimatedTexture(6, 50);

        MboDecor.torturePlaceOfSleep = new BlockDecorModel(Material.wood, "ModelTorturePlaceOfSleep", "instruments_of_torture/place_of_sleep", "instruments_of_torture/place_of_sleep")
                .withModelCells()
                .withSleepingNoRespawn(.125F,2,.5F,.3125F);

        MboDecor.torturePrisonWagon = new BlockDecorModel(Material.wood, "ModelTorturePrisonWagon", "instruments_of_torture/prison_wagon", "instruments_of_torture/prison_wagon")
                .withModelOffsetY(0.8750F)
                .withModelCells();

        MboDecor.tortureRope = new BlockConnectedRope("ModelTortureRope", "instruments_of_torture/rope");

        MboDecor.tortureRope1 = new BlockConnectedRope("ModelTortureRope1", "instruments_of_torture/rope_1");

        MboDecor.tortureRope2 = new BlockConnectedRope("ModelTortureRope2", "instruments_of_torture/rope_2");

        MboDecor.tortureRope3 = new BlockConnectedRope("ModelTortureRope3", "instruments_of_torture/rope_3");

        MboDecor.tortureRope4 = new BlockConnectedRope("ModelTortureRope4", "instruments_of_torture/rope_4");

        MboDecor.tortureRope5 = new BlockConnectedRope("ModelTortureRope5", "instruments_of_torture/rope_5");

        MboDecor.tortureRopeAroundTheNeck = new BlockDecorModel(Material.cloth, "ModelTortureRopeAroundTheNeck", "instruments_of_torture/rope_around_the_neck", "instruments_of_torture/rope_around_the_neck")
                .withRotatingBounds(0.2500F, 0.2500F, 0.3750F, 0.7500F, 1.0000F, 0.6250F)
                .setCollisionEnabled(true);

        MboDecor.tortureRopeCore = new BlockDecorModel(Material.cloth, "ModelTortureRopeCore", "instruments_of_torture/rope_core", "instruments_of_torture/rope_core")
                .withMultipartCollisionBoxes(new float[][] {
            {0.12500000F, 0.00000000F, 0.25000000F, 0.87500000F, 0.50000000F, 0.37500000F},
            {0.62500000F, 0.18750000F, 0.18750000F, 0.75000000F, 0.56250000F, 0.31250000F},
            {0.12500000F, 0.00000000F, 0.81250000F, 0.87500000F, 0.50000000F, 0.93750000F},
            {0.75000000F, 0.00000000F, 0.37500000F, 0.87500000F, 0.50000000F, 0.81250000F},
            {0.12500000F, 0.00000000F, 0.37500000F, 0.25000000F, 0.50000000F, 0.81250000F},
        })
                .setCollisionEnabled(true);

        MboDecor.tortureSharpenedInThePads = new BlockDecorModel(Material.wood, "ModelTortureSharpenedInThePads", "instruments_of_torture/sharpened_in_the_pads", "instruments_of_torture/sharpened_in_the_pads")
                .withModelCells();

        MboDecor.tortureStoneGrave = new BlockDecorModel(Material.rock, "ModelTortureStoneGrave", "instruments_of_torture/stone_grave", "instruments_of_torture/stone_grave")
                .withModelCells();

        MboDecor.tortureStretchingTable = new BlockDecorModel(Material.wood, "ModelTortureStretchingTable", "instruments_of_torture/stretching_table", "instruments_of_torture/stretching_table")
                .withModelCells();

        MboDecor.tortureSuspendedCorpse = new BlockDecorModel(Material.cloth, "ModelTortureSuspendedCorpse", "instruments_of_torture/suspended_corpse", "instruments_of_torture/suspended_corpse")
                .withModelOffsetY(0.1875F)
                .withMultipartCollisionBoxes(new float[][] {
            {0.25000000F, 1.33984375F, 0.20507812F, 0.75000000F, 1.99609375F, 0.85742188F},
            {0.25000000F, 0.75000000F, 0.43945312F, 0.75000000F, 1.50000000F, 0.68945312F},
            {0.49218750F, 1.35546875F, 0.43945312F, 1.01171875F, 2.00000000F, 0.68945312F},
            {0.49218750F, 0.00000000F, 0.43945312F, 0.74218750F, 0.75000000F, 0.68945312F},
            {0.25781250F, 0.00000000F, 0.43945312F, 0.50781250F, 0.75000000F, 0.68945312F},
            {0.24218750F, 0.00000000F, 0.43945312F, 0.49218750F, 0.75000000F, 0.68945312F},
            {0.12500000F, 1.87500000F, 0.37695312F, 0.87500000F, 2.00000000F, 0.75195312F},
            {-0.01171875F, 1.35546875F, 0.43945312F, 0.50781250F, 2.00000000F, 0.68945312F},
        })
                .setCollisionEnabled(false);

        MboDecor.tortureToolsForOversupply = new BlockDecorModel(Material.iron, "ModelTortureToolsForOversupply", "instruments_of_torture/tools_for_oversupply", "instruments_of_torture/tools_for_oversupply")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureToolsForOversupply1 = new BlockDecorModel(Material.iron, "ModelTortureToolsForOversupply1", "instruments_of_torture/tools_for_oversupply_1", "instruments_of_torture/tools_for_oversupply_1")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureToolsForOversupply2 = new BlockDecorModel(Material.iron, "ModelTortureToolsForOversupply2", "instruments_of_torture/tools_for_oversupply_2", "instruments_of_torture/tools_for_oversupply_2")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureToolsForOversupply3 = new BlockDecorModel(Material.iron, "ModelTortureToolsForOversupply3", "instruments_of_torture/tools_for_oversupply_3", "instruments_of_torture/tools_for_oversupply_3")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureToolsForOversupply4 = new BlockDecorModel(Material.iron, "ModelTortureToolsForOversupply4", "instruments_of_torture/tools_for_oversupply_4", "instruments_of_torture/tools_for_oversupply_4")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureToolsForOversupply5 = new BlockDecorModel(Material.iron, "ModelTortureToolsForOversupply5", "instruments_of_torture/tools_for_oversupply_5", "instruments_of_torture/tools_for_oversupply_5")
                .withModelCells()
                .setCollisionEnabled(false);

        MboDecor.tortureTortureTable = new BlockDecorModel(Material.wood, "ModelTortureTortureTable", "instruments_of_torture/torture_table", "instruments_of_torture/torture_table")
                .withModelCells();

        MboDecor.tortureTortureTable1 = new BlockDecorModel(Material.wood, "ModelTortureTortureTable1", "instruments_of_torture/torture_table_1", "instruments_of_torture/torture_table_1")
                .withModelCells();

        MboDecor.tortureTortureWithCoals = new BlockDecorModel(Material.iron, "ModelTortureTortureWithCoals", "instruments_of_torture/torture_with_coals", "instruments_of_torture/torture_with_coals")
                .withModelCells();

        MboDecor.tortureWheeledCorpse = new BlockDecorModel(Material.cloth, "ModelTortureWheeledCorpse", "instruments_of_torture/wheeled_corpse", "instruments_of_torture/wheeled_corpse")
                .withModelOffsetY(0.3750F)
                .withModelCells();

        MboDecor.tortureWheeling = new BlockDecorModel(Material.wood, "ModelTortureWheeling", "instruments_of_torture/wheeling", "instruments_of_torture/wheeling")
                .withModelOffsetY(1.0000F)
                .withModelCells();

        MboDecor.tortureWitchSChair = new BlockDecorModel(Material.wood, "ModelTortureWitchSChair", "instruments_of_torture/witch_s_chair", "instruments_of_torture/witch_s_chair")
                .withModelCells();

    }

    /**
     * Registers decor blocks in the game registry. Runs at the end of MBO pre-init, after every
     * registry that creates decor models, so other mods see them in their own pre-init.
     */
    public static void registerModels(){
        cpw.mods.fml.common.registry.GameRegistry.registerBlock(MboDecor.mirror, ru.givler.mbo.item.ItemBlockMirror.class, "ModelMirror");
        cpw.mods.fml.common.registry.GameRegistry.registerBlock(new ru.givler.mbo.block.BlockDoll(), ru.givler.mbo.item.ItemBlockDoll.class, "doll");
        cpw.mods.fml.common.registry.GameRegistry.registerTileEntity(ru.givler.mbo.tileentity.TileDoll.class, "mbo_doll");
        cpw.mods.fml.common.registry.GameRegistry.registerTileEntity(ru.givler.mbo.tileentity.TileMirror.class, "mbo_mirror");
        cpw.mods.fml.common.registry.GameRegistry.registerBlock(MboDecor.silverMirror, ru.givler.mbo.item.ItemBlockMirror.class, "ModelSilverMirror");
        cpw.mods.fml.common.registry.GameRegistry.registerTileEntity(ru.givler.mbo.tileentity.TileSilverMirror.class, "mbo_silver_mirror");
        for (BlockDecorModel model : BlockDecorModel.getAllModels()) {
            model.applyModelHitboxes();
            model.register();
        }
    }
}
