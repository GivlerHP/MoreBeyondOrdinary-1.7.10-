package ru.givler.mbo.registry;

import ru.givler.mbo.block.BlockLockableDoor;

import ru.givler.mbo.api.content.MboItems;

import ru.givler.mbo.api.content.MboBlocks;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.oredict.OreDictionary;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.block.DoorBase;
import ru.givler.mbo.item.*;
import ru.givler.mbo.item.weapon.ItemEffectArrow;
import ru.givler.mbo.recipes.RecipeEffectArrows;
import ru.givler.mbo.integration.minefantasy2.UndeadMineFantasy;
import ru.givler.mbo.item.amulets.*;
import ru.givler.mbo.item.belt.ItemFallBelt;
import ru.givler.mbo.item.belt.ItemFertilityBelt;
import ru.givler.mbo.item.belt.ItemMinerBelt;
import ru.givler.mbo.item.fauna.ItemCreatureBucket;
import ru.givler.mbo.entity.fauna.EntityMBOAxolotl;
import ru.givler.mbo.entity.fauna.EntityMBOFish;
import ru.givler.mbo.item.fauna.ItemGoatHorn;
import ru.givler.mbo.item.fauna.ItemPowderSnowBucket;
import ru.givler.mbo.item.glyph.*;
import ru.givler.mbo.item.glyph.ItemGlyphWeapon;
import ru.givler.mbo.item.magic.ItemSpectralWeapon;
import ru.givler.mbo.item.ring.*;
import ru.givler.mbo.item.wand.ItemWandWizard;
import ru.givler.mbo.item.weapon.*;
import ru.givler.mbo.magic.item.SpectralEffects;


/** MBO items (except armor, food, drinks and magic, which have their own registries). */
public final class ItemRegistry {
    private ItemRegistry() {}

    private static final String[] FISH = {"cod", "salmon", "tropical_fish", "pufferfish", "tadpole"};

    private static void registerEffectArrows() {
        MboItems.effectArrow = Loader.isModLoaded("minefantasy2") ? UndeadMineFantasy.createArrow() : new ItemEffectArrow();
        GameRegistry.registerItem(MboItems.effectArrow, "effect_arrow");
        ItemEffectArrow.registerDispenser(MboItems.effectArrow);
    }

    private static net.minecraft.item.Item oysterFood(String name, int hunger, float saturation) {
        net.minecraft.item.Item food = new net.minecraft.item.ItemFood(hunger, saturation, false) {
            @Override public int getMaxItemUseDuration(net.minecraft.item.ItemStack stack) { return 16; }
        }.setUnlocalizedName("mbo." + name).setTextureName("mbo:food/" + name).setCreativeTab(CreativeTabRegistry.tabMBOfoods);
        GameRegistry.registerItem(food, name);
        return food;
    }

    private static void registerFaunaItems() {
        MboItems.oysterMeat = oysterFood("oyster_meat", 2, .3F);
        MboItems.cookedOyster = oysterFood("cooked_oyster", 4, .6F);
        MboItems.pearl = new net.minecraft.item.Item().setUnlocalizedName("mbo.pearl").setTextureName("mbo:material/pearl").setCreativeTab(CreativeTabRegistry.tabMBOitems);
        GameRegistry.registerItem(MboItems.pearl, "pearl");
        MboItems.blackPearl = new ItemBase("mbo.black_pearl", "material/black_pearl", 64, false);
        GameRegistry.registerItem(MboItems.blackPearl, "black_pearl");
        net.minecraftforge.oredict.OreDictionary.registerOre("gemPearl", MboItems.pearl);
        MboItems.nautilusShell = new ItemBase("mbo.nautilus_shell", "material/nautilus_shell", 64, false);
        GameRegistry.registerItem(MboItems.nautilusShell, "nautilus_shell");
        MboItems.axolotlBucket = new ItemCreatureBucket<EntityMBOAxolotl>("mbo.axolotl_bucket", "bucket/axolotl_bucket",
                EntityMBOAxolotl::new, .1F, "mbo:entity.axolotl.splash");
        GameRegistry.registerItem(MboItems.axolotlBucket, "axolotl_bucket");
        MboItems.prismarineShard = new ItemBase("mbo.prismarine_shard", "material/prismarine_shard", 64, false);
        GameRegistry.registerItem(MboItems.prismarineShard, "prismarine_shard");
        MboItems.prismarineCrystal = new ItemBase("mbo.prismarine_crystals", "material/prismarine_crystals", 64, false);
        GameRegistry.registerItem(MboItems.prismarineCrystal, "prismarine_crystals");
        MboItems.goatHorn = new ItemGoatHorn();
        GameRegistry.registerItem(MboItems.goatHorn, "goat_horn");
        MboItems.seagrass = Item.getItemFromBlock(MboBlocks.seagrassBlock);
        MboItems.turtleScute = new ItemBase("mbo.turtle_scute", "material/turtle_scute", 64, false);
        GameRegistry.registerItem(MboItems.turtleScute, "turtle_scute");
        MboItems.powderSnowBucket = new ItemPowderSnowBucket();
        GameRegistry.registerItem(MboItems.powderSnowBucket, "powder_snow_bucket");
        for (int i = 0; i < FISH.length; i++) {
            final int type = i;
            MboItems.fishBuckets[i] = new ItemCreatureBucket<EntityMBOFish>("mbo." + FISH[i] + "_bucket",
                    "bucket/" + FISH[i] + "_bucket", world -> EntityMobRegistry.createFish(world, type),
                    .25F, "game.neutral.swim");
            GameRegistry.registerItem(MboItems.fishBuckets[i], FISH[i] + "_bucket");
        }
    }

    /** Pre-init: creates and registers items. */
    public static void register() {
        registerMaterials();
        MboItems.archaeologyBrush = new ItemArchaeologyBrush();
        GameRegistry.registerItem(MboItems.archaeologyBrush, "brush");
        for (int i = 0; i < MboItems.potterySherds.length; i++) {
            String name = MboItems.POTTERY_PATTERNS[i] + "_pottery_sherd";
            MboItems.potterySherds[i] = new ItemBase("mbo." + name, "material/" + name, 64, false);
            GameRegistry.registerItem(MboItems.potterySherds[i], name);
        }
        registerFaunaItems();
        registerEffectArrows();
        registerTools();
        registerWeapons();
        registerGlyphs();
        registerBijouterie();
        registerWands();
    }

    private static void registerMaterials() {
        MboItems.copperIngot = new ItemBase("CopperIngot", "material/copper_ingot", 64);
        OreDictionary.registerOre("ingotCopper", new ItemStack(MboItems.copperIngot));
        MboItems.honeycomb = new ItemBase("Honeycomb", "material/honeycomb", 64);
        for (String waxName : new String[] {"materialWax", "materialWaxcomb",
                "materialHoneycomb", "itemBeeswax"}) {
            OreDictionary.registerOre(waxName, new ItemStack(MboItems.honeycomb));
        }
        MboItems.rabbitHide = new ItemBase("RabbitHide", "material/rabbit_hide", 64);
        MboItems.rabbitFoot = new ItemBase("RabbitFoot", "material/rabbit_foot", 64);
        MboItems.rabbitFoot.setPotionEffect("+0+1-2+3&4-4+13");
        MboItems.metal = new ItemMeta("Metal", "material/metal", 64, 1);
        MboItems.drop = new ItemMeta("Drop", "material/drop", 64, 3);
        MboItems.sapphireHeart = new ItemBase("SapphireHeart", "material/sapphire_heart", 64);
        MboItems.sapphireEye = new ItemBase("SapphireEye", "material/sapphire_eye", 64);
        MboItems.crystall = new ItemMeta("Crystall", "material/crystall", 64, 16);
        MboItems.tooltipDemo = new ItemTooltipDemo();
    }

    private static void registerTools() {
        GameRegistry.registerItem(ru.givler.mbo.item.skin.ItemSkinTemplate.INSTANCE, "skin_template");
        MboItems.copperDoorItems = new DoorItemBase[12];
        String[] copperDoorTextures = {"copper_door", "exposed_copper_door",
                "weathered_copper_door", "oxidized_copper_door"};
        for (int stage = 0; stage < 4; stage++) for (int wax = 0; wax <= 8; wax += 8) {
            int state = stage + wax;
            DoorBase block = ((DoorBase[]) MboBlocks.copperDoors)[state];
            MboItems.copperDoorItems[state] = new DoorItemBase(block, "CopperDoorItem" + state,
                    "mbo:door/" + copperDoorTextures[stage] + "_item");
            MboItems.copperDoorItems[state].setMaxStackSize(64);
            block.setDropItem(MboItems.copperDoorItems[state]);
        }
        MboItems.lockpick = new ItemLockpick();
        MboItems.adminKey = new ItemAdminKey();
        MboItems.adminLighter = new ItemAdminLighter();
        MboItems.platformEditor = new ItemPlatformEditor();
        MboItems.dungeonEditor = new ItemDungeonEditor();
        GameRegistry.registerItem(MboItems.lockpick, "Lockpick");
        GameRegistry.registerItem(MboItems.adminKey, "AdminKey");
        GameRegistry.registerItem(MboItems.adminLighter, "AdminLighter");
        GameRegistry.registerItem(MboItems.platformEditor, "PlatformEditor");
        GameRegistry.registerItem(MboItems.dungeonEditor, "DungeonEditor");
        MboItems.lockableDoorItem = new DoorItemBase(MboBlocks.lockableDoor, "LockableDoorItem", "minecraft:door_wood");
        ((BlockLockableDoor) MboBlocks.lockableDoor).setDropItem(MboItems.lockableDoorItem);
    }

    private static void registerWeapons() {

        // Weapon materials
        Item.ToolMaterial BrokenLongswordMat = ItemWeaponBase.createMaterial("BrokenLongswordMat", 0, 800, 0.0F, 1.5F, 30);
        Item.ToolMaterial BrokenSwordMat = ItemWeaponBase.createMaterial("BrokenSwordMat", 0, 800, 0.0F, 0.0F, 30);
        Item.ToolMaterial BrokenRapierMat = ItemWeaponBase.createMaterial("BrokenRapierMat", 0, 800, 0.0F, -1.0F, 30);
        Item.ToolMaterial BrokenDaggerMat = ItemWeaponBase.createMaterial("BrokenDaggerMat", 0, 800, 0.0F, -2.0F, 30);
        Item.ToolMaterial BrokenMaceMat = ItemWeaponBase.createMaterial("BrokenMaceMat", 0, 800, 0.0F, 1.0F, 30);
        Item.ToolMaterial BrokenAxeMat = ItemWeaponBase.createMaterial("BrokenAxeMat", 0, 800, 0.0F, 0.5F, 30);
        Item.ToolMaterial Divine = ItemWeaponBase.createMaterial("Divine", 3, 10000, 0.0F, 10000.0f, 30);
        Item.ToolMaterial DragonSlayerMat  = ItemWeaponBase.createMaterial("DragonSlayerMat", 3, 800, 0.0F, 12.0f, 30);
        Item.ToolMaterial TorchMat = ItemWeaponBase.createMaterial("TorchMat", 0, 800, 0.0F, -2.0F, 30);

        MboItems.brokenLongsword = new ItemGreatswordMBO("BrokenLongsword", "broadsword", BrokenLongswordMat, 80, 1);
        MboItems.brokenSword = new ItemSwordMBO("BrokenSword", "brokenstraightsword", BrokenSwordMat, 110, 1);
        MboItems.brokenDagger = new ItemDaggerMBO("BrokenDagger", "ruineddagger", BrokenDaggerMat, 160, 1);
        MboItems.brokenRapier = new ItemRapierMBO("BrokenRapier", "bluntedrapier", BrokenRapierMat, 120, 1);
        MboItems.brokenMace = new ItemMaceMBO("BrokenMace", "brokenshestoper", BrokenMaceMat, 100, 1);
        MboItems.brokenAxe = new ItemBattleaxeMBO("BrokenAxe", "therustyaxe", BrokenAxeMat, 100, 1);
        MboItems.brokenCudgel = new ItemMaceMBO("BrokenCudgel", "cudgel", BrokenSwordMat, 200, 1);

        MboItems.brokenBowHunting = new ItemBowMBO("BrokenBowHunting", "brokenlittlecrossbow", 30, 0.25F, 0.7F);
        MboItems.weaponRapier = createSpectralWeapon("WeaponRapier", "mithrilsword", BrokenSwordMat, 800);
        MboItems.uchigatana = new ItemSwordMBO("Uchigatana", "uchigatana", Divine, 10000, 1);
        MboItems.dragonSlayer = new ItemDragonSlayerMBO("DragonSlayer", "dragon_slayer", DragonSlayerMat, 1750, 1);

        MboItems.torchWeapon = createSpectralWeapon("TorchWeapon", "torch", TorchMat, 800);
        ((ItemSpectralWeapon) MboItems.torchWeapon).setImpactEffect(SpectralEffects.IGNITE, 0.75F)
                .setEnchantedAppearance(false)
                .setDescription("item.TorchWeapon.desc", EnumChatFormatting.RED);
    }

    private static void registerGlyphs() {
        MboItems.glyphAmphibian = new ItemGlyphAmphibian("GlyphAmphibian", "glyph_amphibian", 1);
        MboItems.glyphDragon = new ItemGlyphDragon("GlyphDragon", "glyph_dragon", 1);
        MboItems.glyphHawk = new ItemGlyphHawk("GlyphHawk", "glyph_hawk", 1);
        MboItems.glyphMiner = new ItemGlyphMiner("GlyphMiner", "glyph_miner", 1);
        MboItems.glyphOwl = new ItemGlyphOwl("GlyphOwl", "glyph_owl", 1);
        MboItems.glyphWeapon = new ItemGlyphWeapon("GlyphWeapon", "glyph_weapon", 1);
        MboItems.glyphCleansing = new ItemGlyphCleansing("GlyphCleansing", "glyph_cleansing", 1);
        MboItems.glyphHealing = new ItemGlyphMHealing("GlyphHealing", "glyph_healing", 1);
        MboItems.glyphVoid = new ItemBase("GlyphVoid", "glyph/glyph_void", 1);
    }

    private static void registerBijouterie() {
        MboItems.goldBasicAmulet = new ItemVoidAmulet("GoldBasicAmulet", "bijouterie/amulet_basic_gold");
        MboItems.silverBasicAmulet = new ItemVoidAmulet("SilverBasicAmulet", "bijouterie/amulet_basic_silver");

        MboItems.healingAmulet = new ItemHealingAmulet("HealingAmulet", "bijouterie/amulet_healing");
        MboItems.vampirismAmulet = new ItemVampirismAmulet("VampirismAmulet", "bijouterie/amulet_vampirism");
        MboItems.cleansingAmulet = new ItemCleansingAmulet("CleansingAmulet", "bijouterie/amulet_cleansing");
        MboItems.phoenixAmulet = new ItemPhoenixAmulet("PhoenixAmulet", "bijouterie/amulet_phoenix");
        MboItems.cowardAmulet = new ItemCowardAmulet("CowardAmulet", "bijouterie/amulet_coward");
        MboItems.dragonAmulet = new ItemDragonAmulet("DragonAmulet", "bijouterie/amulet_dragon");
        MboItems.staminaAmulet = new ItemStaminaAmulet("StaminaAmulet", "bijouterie/amulet_stamina");
        MboItems.veilAmulet = new ItemVeilAmulet("VeilAmulet", "bijouterie/amulet_veil");
        MboItems.thornsAmulet = new ItemThornsAmulet("ThronsAmulet", "bijouterie/amulet_thorns");
        MboItems.strengthAmulet = new ItemStrengthAmulet("StrengthAmulet", "bijouterie/amulet_strength");
        MboItems.mercenaryAmulet = new ItemMercenaryAmulet("MercenaryAmulet", "bijouterie/amulet_mercenary")
                .setDescription("item.MercenaryAmulet.desc", EnumChatFormatting.BLUE);
        MboItems.goblinAmulet = new ItemGoblinAmulet("GoblinAmulet", "bijouterie/amulet_goblin_ear");

        MboItems.smallBasicRing = new ItemVoidRing("SmallBasicRing", "bijouterie/ring_basic_small");
        MboItems.basicRing = new ItemVoidRing("BasicRing", "bijouterie/ring_basic");

        MboItems.lifeSmallRing = new ItemStatRing("LifeSmallRing", "bijouterie/ring_small_life", ItemStatRing.Stat.HEALTH, 4.0D, "0");
        MboItems.staminaSmallRing = new ItemStatRing("StaminaSmallRing", "bijouterie/ring_small_stamina", ItemStatRing.Stat.STAMINA, 15.0D, "0");
        MboItems.damageSmallRing = new ItemStatRing("DamageSmallRing", "bijouterie/ring_small_damage", ItemStatRing.Stat.DAMAGE, 0.05D, "0");
        MboItems.speedSmallRing = new ItemStatRing("SpeedSmallRing", "bijouterie/ring_small_speed", ItemStatRing.Stat.SPEED, 0.05D, "0");

        MboItems.lifeRing = new ItemStatRing("LifeRing", "bijouterie/ring_life", ItemStatRing.Stat.HEALTH, 6.0D, "1");
        MboItems.staminaRing = new ItemStatRing("StaminaRing", "bijouterie/ring_stamina", ItemStatRing.Stat.STAMINA, 25.0D, "1");
        MboItems.damageRing = new ItemStatRing("DamageRing", "bijouterie/ring_damage", ItemStatRing.Stat.DAMAGE, 0.075D, "1");
        MboItems.speedRing = new ItemStatRing("SpeedRing", "bijouterie/ring_speed", ItemStatRing.Stat.SPEED, 0.075D, "1");
        MboItems.mushroomRing = new ItemMushroomRing("MushroomRing", "bijouterie/ring_mushroom", 4.0D, "1");

        if (Loader.isModLoaded("minefantasy2")) {
            MboItems.strengthAttributeRing = createOptionalAttributeRing("StrengthAttributeRing", "bijouterie/ring_strength", "STRENGTH");
            MboItems.dexterityAttributeRing = createOptionalAttributeRing("DexterityAttributeRing", "bijouterie/ring_dexterity", "DEXTERITY");
            MboItems.enduranceAttributeRing = createOptionalAttributeRing("EnduranceAttributeRing", "bijouterie/ring_endurance", "ENDURANCE");
            MboItems.spiritAttributeRing = createOptionalAttributeRing("SpiritAttributeRing", "bijouterie/ring_spirit", "SPIRIT");
        }

        MboItems.fertilityBelt = new ItemFertilityBelt("FertilityBelt", "bijouterie/belt_fertility");
        MboItems.fallBelt = new ItemFallBelt("FallBelt", "bijouterie/belt_fall");
        MboItems.minerBelt = new ItemMinerBelt("MinerBelt", "bijouterie/belt_miner");
        MboItems.waterminerBelt = new ItemMinerBelt("WaterminerBelt", "bijouterie/belt_waterminer");
        MboItems.knightBelt = new ItemMinerBelt("KnightBelt", "bijouterie/belt_knight").setMaxDamage(1).setDescription("item.KnightBelt.desc", EnumChatFormatting.YELLOW);
    }

    /** Staffs; the fire staff only with Thaumcraft. */
    private static void registerWands() {
        MboItems.brokenStaffHealing = new ItemStaffHealing("BrokenStaffHealing", "staff/staff", 1)
                .setDescription("item.BrokenStaffHealing.desc", EnumChatFormatting.RED);
        MboItems.brokenWandWizard = new ItemWandWizard(15);
        if (Loader.isModLoaded("Thaumcraft")) {
            MboItems.brokenWandPyromancer = createOptionalWand(
                    "ru.givler.mbo.item.wand.ItemWandPyromancer", 15);
        }
    }

    private static ItemSpectralWeapon createSpectralWeapon(String name, String texture,
                                                            Item.ToolMaterial material, int duration) {
        ItemSpectralWeapon item = new ItemSpectralWeapon(material, duration);
        item.setUnlocalizedName(name);
        item.setTextureName(MoreBeyondOrdinary.MODID + ":weapon/" + texture);
        item.setCreativeTab(CreativeTabRegistry.tabMBOitems);
        item.setMaxDamage(duration);
        item.setMaxStackSize(1);
        GameRegistry.registerItem(item, name);
        return item;
    }

    // These classes refer to optional mods. Reflection prevents the JVM from loading them
    // when the corresponding mod is absent.
    private static ItemWandBase createOptionalWand(String className, int durability) {
        try {
            return (ItemWandBase) Class.forName(className)
                    .getConstructor(int.class).newInstance(durability);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create optional item " + className, e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Item createOptionalAttributeRing(String name, String texture, String attributeName) {
        try {
            Class<?> itemClass = Class.forName("ru.givler.mbo.item.ring.ItemAttributeRing");
            Class<? extends Enum> attributeClass = (Class<? extends Enum>) Class.forName(
                    "ru.givler.mbo.item.ring.ItemAttributeRing$Attribute");
            Object attribute = Enum.valueOf(attributeClass, attributeName);
            return (Item) itemClass.getConstructor(String.class, String.class, attributeClass)
                    .newInstance(name, texture, attribute);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create optional MineFantasy ring " + name, e);
        }
    }
}
