package ru.givler.mbo.registry;

import ru.givler.mbo.block.BlockBasicFence;
import ru.givler.mbo.block.Lantern;

import ru.givler.mbo.api.content.MboItems;

import ru.givler.mbo.api.content.MboDecor;

import ru.givler.mbo.api.content.MboBlocks;

import static ru.givler.mbo.registry.ArmorRegistry.*;
import static ru.givler.mbo.registry.BlockRegistry.*;
import static ru.givler.mbo.registry.DrinkRegistry.*;
import static ru.givler.mbo.registry.FoodRegistry.*;
import static ru.givler.mbo.registry.ItemRegistry.*;
import static ru.givler.mbo.registry.DecorBlockRegistry.*;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class CreativeTabRegistry {
  public static final CreativeTabs tabMBOmagic =
      new CreativeTabs("MBOmagic") {
        @Override
        public Item getTabIconItem() {
          return MboItems.spellScroll;
        }
      };

  public static final CreativeTabs tabMBOblocks =
      new CreativeTabs("MBOblocks") {
        @Override
        public Item getTabIconItem() {
          return Item.getItemFromBlock(MboBlocks.imperialBrick);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        @SideOnly(Side.CLIENT)
        // list.add(new ItemStack());
        public void displayAllReleventItems(List list) {
          if (MboBlocks.platformStation != null)
            list.add(new ItemStack(MboBlocks.platformStation));
          list.add(new ItemStack(MboBlocks.stairsDirt));
          list.add(new ItemStack(MboBlocks.slabDirt));

          list.add(new ItemStack(MboBlocks.greyStone));
          list.add(new ItemStack(MboBlocks.stairsStone));
          list.add(new ItemStack(MboBlocks.slabStone));
          addVerticalSlabs(list, MboBlocks.greyStone, -1);

          list.add(new ItemStack(MboBlocks.greyCobblestone));
          list.add(new ItemStack(MboBlocks.greyCobblesMossy));
          list.add(new ItemStack(MboBlocks.stairsGreyCobblestone));
          list.add(new ItemStack(MboBlocks.slabCobblestone));
          addVerticalSlabs(list, MboBlocks.greyCobblestone, -1);

          for (int i = 0; i <= 3; i++) {
            list.add(new ItemStack(MboBlocks.stonebrick, 1, i));
          }
          list.add(new ItemStack(MboBlocks.stairsStonebrick));
          list.add(new ItemStack(MboBlocks.slabStonebrick));
          addVerticalSlabs(list, MboBlocks.stonebrick, -1);
          list.add(new ItemStack(MboBlocks.wallStonebrick));

          list.add(new ItemStack(MboBlocks.smoothStone));
          list.add(new ItemStack(MboBlocks.stairsSmoothStone));
          list.add(new ItemStack(MboBlocks.slabSmoothStone));
          addVerticalSlabs(list, MboBlocks.smoothStone, -1);
          list.add(new ItemStack(MboBlocks.wallSmoothStone));

          list.add(new ItemStack(MboBlocks.wallVanillaStonebrick));
          list.add(new ItemStack(MboBlocks.wallVanillaBrick));
          list.add(new ItemStack(MboBlocks.totemStone));

          for (int i = 0; i <= 2; i++) {
            list.add(new ItemStack(MboBlocks.sandstone, 1, i));
          }
          list.add(new ItemStack(MboBlocks.stairsSandstone));
          list.add(new ItemStack(MboBlocks.slabSandstone));
          addVerticalSlabs(list, MboBlocks.sandstone, -1);
          list.add(new ItemStack(MboBlocks.wallSandstone));
          list.add(new ItemStack(MboBlocks.wallVanillaSandstone));

          list.add(new ItemStack(MboBlocks.imperialBrick));
          list.add(new ItemStack(MboBlocks.stairsImperialBrick));
          list.add(new ItemStack(MboBlocks.slabImperialBrick));
          addVerticalSlabs(list, MboBlocks.imperialBrick, -1);

          list.add(new ItemStack(MboBlocks.heneizenBrick));
          list.add(new ItemStack(MboBlocks.stairsHeneizenBrick));
          list.add(new ItemStack(MboBlocks.slabHeneizenBrick));
          addVerticalSlabs(list, MboBlocks.heneizenBrick, -1);

          list.add(new ItemStack(MboBlocks.irgadBrick));
          list.add(new ItemStack(MboBlocks.stairsIrgadBrick));
          list.add(new ItemStack(MboBlocks.slabIrgadBrick));
          addVerticalSlabs(list, MboBlocks.irgadBrick, -1);

          list.add(new ItemStack(MboBlocks.ashgarBrick));
          list.add(new ItemStack(MboBlocks.stairsAshgarBrick));
          list.add(new ItemStack(MboBlocks.slabAshgarBrick));
          addVerticalSlabs(list, MboBlocks.ashgarBrick, -1);
          list.add(new ItemStack(MboBlocks.wallAshgarBrick));

          list.add(new ItemStack(MboBlocks.endbrick));
          list.add(new ItemStack(MboBlocks.stairsEndbrick));
          list.add(new ItemStack(MboBlocks.slabEndbrick));
          addVerticalSlabs(list, MboBlocks.endbrick, -1);

          list.add(new ItemStack(MboBlocks.firedClay));
          list.add(new ItemStack(MboBlocks.stairsFiredClay));
          list.add(new ItemStack(MboBlocks.slabFiredClay));
          addVerticalSlabs(list, MboBlocks.firedClay, -1);
          list.add(new ItemStack(MboBlocks.wallFiredClay));

          for (int meta = 0; meta < 3; meta++) {
            list.add(new ItemStack(MboBlocks.tuff, 1, meta));
            list.add(new ItemStack(MboBlocks.stairsTuff[meta]));
            list.add(new ItemStack(MboBlocks.slabTuff[meta]));
            addVerticalSlabs(list, MboBlocks.tuff, meta);
            list.add(new ItemStack(MboBlocks.wallTuff[meta]));
          }
          list.add(new ItemStack(MboBlocks.chiseledTuff));
          list.add(new ItemStack(MboBlocks.chiseledTuffBricks));

          for (int meta = 0; meta < 3; meta++) {
            list.add(new ItemStack(MboBlocks.prismarine, 1, meta));
            list.add(new ItemStack(MboBlocks.stairsPrismarine[meta]));
            list.add(new ItemStack(MboBlocks.slabPrismarine[meta]));
            addVerticalSlabs(list, MboBlocks.prismarine, meta);
            list.add(new ItemStack(MboBlocks.wallPrismarine[meta]));
          }
          list.add(new ItemStack(MboBlocks.seaLantern));
          for (Lantern lantern : getLanterns()) list.add(new ItemStack(lantern));
          addVariants(list, MboBlocks.coralBlock, tabMBOblocks);
          addVariants(list, MboBlocks.deadCoralBlock, tabMBOblocks);
          addVariants(list, MboBlocks.froglight, tabMBOblocks);

          list.add(new ItemStack(MboBlocks.clayWall));
          list.add(new ItemStack(MboBlocks.fogWhite));
          list.add(new ItemStack(MboBlocks.fogGrey));
          list.add(new ItemStack(MboBlocks.framelessGlass));
          for (int color = 0; color < 16; color++)
            list.add(new ItemStack(MboBlocks.framelessStainedGlass, 1, color));
          list.add(new ItemStack(MboBlocks.framelessTintedGlass));

          list.add(new ItemStack(MboBlocks.woodenBox));
          list.add(new ItemStack(MboBlocks.barrel));
          for (net.minecraft.block.Block shelf : MboBlocks.shelves) addIfPresent(list, shelf);
          addIfPresent(list, MboBlocks.observer);
          addIfPresent(list, MboBlocks.leafLitter);
          addIfPresent(list, MboBlocks.hayNest);
          addIfPresent(list, MboBlocks.turtleEgg);
          addIfPresent(list, MboBlocks.frogspawn);
          addIfPresent(list, MboBlocks.seagrassBlock);
          list.add(new ItemStack(MboBlocks.barrier));
          addIfPresent(list, MboBlocks.lockableChest);
          addIfPresent(list, MboItems.lockableDoorItem);
          addIfPresent(list, MboBlocks.lockableTrapdoor);
          addIfPresent(list, MboBlocks.ironTrapdoor);
          for (int stage = 0; stage < 4; stage++) {
            list.add(new ItemStack(MboBlocks.copperBlock, 1, stage));
            list.add(new ItemStack(MboBlocks.cutCopper, 1, stage));
            list.add(new ItemStack(MboBlocks.chiseledCopper, 1, stage));
            list.add(new ItemStack(MboBlocks.copperGrate, 1, stage));
            list.add(new ItemStack(MboBlocks.cutCopperStairs[stage]));
            list.add(new ItemStack(MboBlocks.cutCopperSlabs[stage]));
            addVerticalSlabs(list, MboBlocks.cutCopper, stage);
            list.add(new ItemStack(MboBlocks.copperTrapdoors[stage]));
            list.add(new ItemStack(MboItems.copperDoorItems[stage]));
            list.add(new ItemStack(MboBlocks.copperBulbs[stage]));
            list.add(new ItemStack(MboBlocks.copperBlock, 1, stage + 8));
            list.add(new ItemStack(MboBlocks.cutCopper, 1, stage + 8));
            list.add(new ItemStack(MboBlocks.chiseledCopper, 1, stage + 8));
            list.add(new ItemStack(MboBlocks.copperGrate, 1, stage + 8));
            list.add(new ItemStack(MboBlocks.cutCopperStairs[stage + 8]));
            list.add(new ItemStack(MboBlocks.cutCopperSlabs[stage + 8]));
            addVerticalSlabs(list, MboBlocks.cutCopper, stage + 8);
            list.add(new ItemStack(MboBlocks.copperTrapdoors[stage + 8]));
            list.add(new ItemStack(MboItems.copperDoorItems[stage + 8]));
            list.add(new ItemStack(MboBlocks.copperBulbs[stage + 8]));
          }
          list.add(new ItemStack(MboBlocks.slimeBlock));
          list.add(new ItemStack(MboBlocks.campfire));
          list.add(new ItemStack(MboBlocks.bouncyBrownMushroomBlock));
          list.add(new ItemStack(MboBlocks.bouncyRedMushroomBlock));
          list.add(new ItemStack(MboBlocks.loom));
          list.add(new ItemStack(MboBlocks.stonecutter));
          for (int color = 0; color < 16; color++) {
            list.add(new ItemStack(MboBlocks.banner, 1, color));
          }

          for (int i = 0; i < ((BlockBasicFence) MboBlocks.fenceVanilla).getVariantCount(); ++i) {
            list.add(new ItemStack(MboBlocks.fenceVanilla, 1, i));
          }
          list.add(new ItemStack(MboBlocks.fenceGateSpruce));
          list.add(new ItemStack(MboBlocks.fenceGateBirch));
          list.add(new ItemStack(MboBlocks.fenceGateJungle));
          list.add(new ItemStack(MboBlocks.fenceGateAcacia));
          list.add(new ItemStack(MboBlocks.fenceGateDarkOak));

          addOptionalBoPCreativeItems(list);

          list.add(new ItemStack(MboBlocks.booksheelSkull));
          list.add(new ItemStack(MboBlocks.booksheelVoid));
          list.add(new ItemStack(MboBlocks.booksheelWeb));
          list.add(new ItemStack(MboBlocks.booksheelCandle));
          list.add(new ItemStack(MboBlocks.booksheelSkullWeb));
          list.add(new ItemStack(MboBlocks.booksheelSkullCandle));

          list.add(new ItemStack(MboBlocks.debarkedOak));
          list.add(new ItemStack(MboBlocks.debarkedSpruce));
          list.add(new ItemStack(MboBlocks.debarkedBirch));
          list.add(new ItemStack(MboBlocks.debarkedJungle));
          list.add(new ItemStack(MboBlocks.debarkedAcacia));
          list.add(new ItemStack(MboBlocks.debarkedBigOak));

          list.add(new ItemStack(MboBlocks.woodTotemOak));
          list.add(new ItemStack(MboBlocks.woodTotemSpruce));
          list.add(new ItemStack(MboBlocks.woodTotemBirch));
          list.add(new ItemStack(MboBlocks.woodTotemJungle));
          list.add(new ItemStack(MboBlocks.woodTotemAcacia));
          list.add(new ItemStack(MboBlocks.woodTotemBigOak));

          for (int i = 0; i <= 5; i++) {
            list.add(new ItemStack(MboBlocks.roofWood, 1, i));
          }
          for (int i = 0; i <= 5; i++) {
            list.add(new ItemStack(MboBlocks.stairsRoofWood[i]));
          }
          for (int i = 0; i <= 5; i++) {
            list.add(new ItemStack(MboBlocks.slabRoofWood[i]));
            addVerticalSlabs(list, MboBlocks.roofWood, i);
          }

          for (int i = 0; i <= 2; i++) {
            list.add(new ItemStack(MboBlocks.roofUnfired, 1, i));
          }
          for (int i = 0; i <= 2; i++) {
            list.add(new ItemStack(MboBlocks.roofStandart, 1, i));
          }
          for (int i = 0; i <= 2; i++) {
            list.add(new ItemStack(MboBlocks.stairsRoofStandart[i]));
          }
          for (int i = 0; i <= 2; i++) {
            list.add(new ItemStack(MboBlocks.slabRoofStandart[i]));
            addVerticalSlabs(list, MboBlocks.roofStandart, i);
          }

          for (int i = 0; i <= 15; i++) {
            list.add(new ItemStack(MboBlocks.roofLaminated, 1, i));
          }
          for (int i = 0; i <= 15; i++) {
            list.add(new ItemStack(MboBlocks.stairsRoofLaminated[i]));
          }
          for (int i = 0; i <= 15; i++) {
            list.add(new ItemStack(MboBlocks.slabRoofLaminated[i]));
            addVerticalSlabs(list, MboBlocks.roofLaminated, i);
          }

          for (int i = 0; i <= 15; i++) {
            list.add(new ItemStack(MboBlocks.roofSheet, 1, i));
          }
          for (int i = 0; i <= 15; i++) {
            list.add(new ItemStack(MboBlocks.stairsRoofSheet[i]));
          }
          for (int i = 0; i <= 15; i++) {
            list.add(new ItemStack(MboBlocks.slabRoofSheet[i]));
            addVerticalSlabs(list, MboBlocks.roofSheet, i);
          }

          for (int i = 0; i <= 15; i++) {
            list.add(new ItemStack(MboBlocks.roofFlake, 1, i));
          }
          for (int i = 0; i <= 15; i++) {
            list.add(new ItemStack(MboBlocks.stairsRoofFlake[i]));
          }
          for (int i = 0; i <= 15; i++) {
            list.add(new ItemStack(MboBlocks.slabRoofFlake[i]));
            addVerticalSlabs(list, MboBlocks.roofFlake, i);
          }
        }
      };

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void addIfPresent(List list, Object itemOrBlock) {
    if (itemOrBlock instanceof Item) {
      list.add(new ItemStack((Item) itemOrBlock));
    } else if (itemOrBlock instanceof net.minecraft.block.Block) {
      list.add(new ItemStack((net.minecraft.block.Block) itemOrBlock));
    }
  }

  @SuppressWarnings("rawtypes")
  private static void addOptionalBoPCreativeItems(List list) {
    if (!cpw.mods.fml.common.Loader.isModLoaded("BiomesOPlenty")) return;
    try {
      Class.forName("ru.givler.mbo.integration.biomesoplenty.BiomesOPlentyRegistry")
          .getMethod("addCreativeItems", List.class)
          .invoke(null, list);
    } catch (ReflectiveOperationException e) {
      throw new RuntimeException("Failed to populate optional Biomes O' Plenty content", e);
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  @SideOnly(Side.CLIENT)
  private static void addVariants(List list, Object itemOrBlock, CreativeTabs tab) {
    if (itemOrBlock instanceof net.minecraft.block.Block) {
      net.minecraft.block.Block block = (net.minecraft.block.Block) itemOrBlock;
      Item item = Item.getItemFromBlock(block);
      if (item != null) block.getSubBlocks(item, tab, list);
    } else if (itemOrBlock instanceof Item) {
      Item item = (Item) itemOrBlock;
      item.getSubItems(item, tab, list);
    }
  }

  @SuppressWarnings("rawtypes")
  private static void addOptionalThaumcraftFocusItems(List list) {
    if (!ru.givler.mbo.integration.thaumcraft.ThaumcraftCompat.isLoaded()) return;
    addIfPresent(list, ru.givler.mbo.integration.thaumcraft.ThaumcraftCompat.FocusDarkLightning);
    addIfPresent(list, ru.givler.mbo.integration.thaumcraft.ThaumcraftCompat.FocusVisShard);
    addIfPresent(list, ru.givler.mbo.integration.thaumcraft.ThaumcraftCompat.FocusDarkMatter);
  }

  public static final CreativeTabs tabMBOitems =
      new CreativeTabs("MBOitems") {
        @Override
        public Item getTabIconItem() {
          return MboItems.weaponRapier;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        @SideOnly(Side.CLIENT)
        public void displayAllReleventItems(List list) {

          list.add(new ItemStack(MboItems.copperIngot));
          list.add(new ItemStack(MboItems.honeycomb));
          list.add(new ItemStack(MboItems.rabbitHide));
          list.add(new ItemStack(MboItems.rabbitFoot));
          addIfPresent(list, MboItems.prismarineShard);
          addIfPresent(list, MboItems.prismarineCrystal);
          addIfPresent(list, MboItems.turtleScute);
          addIfPresent(list, MboItems.nautilusShell);
          addIfPresent(list, MboItems.pearl);
          addIfPresent(list, MboItems.blackPearl);
          for (Item sherd : MboItems.potterySherds) addIfPresent(list, sherd);
          list.add(new ItemStack(MboItems.glyphAmphibian));
          list.add(new ItemStack(MboItems.glyphDragon));
          list.add(new ItemStack(MboItems.glyphHawk));
          list.add(new ItemStack(MboItems.glyphMiner));
          list.add(new ItemStack(MboItems.glyphOwl));
          list.add(new ItemStack(MboItems.glyphWeapon));
          list.add(new ItemStack(MboItems.glyphCleansing));
          list.add(new ItemStack(MboItems.glyphHealing));
          list.add(new ItemStack(MboItems.glyphVoid));
          addIfPresent(list, MboItems.lockpick);

          for (int i = 0; i <= 0; i++) {
            list.add(new ItemStack(MboItems.metal, 1, i));
          }
          list.add(new ItemStack(MboItems.sapphireEye));
          list.add(new ItemStack(MboItems.sapphireHeart));
          for (int i = 0; i < 3; i++) {
            list.add(new ItemStack(MboItems.drop, 1, i));
          }
          for (int i = 0; i < 16; i++) {
            list.add(new ItemStack(MboItems.crystall, 1, i));
          }

          list.add(new ItemStack(MboItems.smallBasicRing));
          list.add(new ItemStack(MboItems.basicRing));
          addIfPresent(list, MboItems.mushroomRing);

          list.add(new ItemStack(MboItems.lifeSmallRing));
          list.add(new ItemStack(MboItems.staminaSmallRing));
          list.add(new ItemStack(MboItems.damageSmallRing));
          list.add(new ItemStack(MboItems.speedSmallRing));

          list.add(new ItemStack(MboItems.lifeRing));
          list.add(new ItemStack(MboItems.staminaRing));
          list.add(new ItemStack(MboItems.damageRing));
          list.add(new ItemStack(MboItems.speedRing));
          addIfPresent(list, MboItems.strengthAttributeRing);
          addIfPresent(list, MboItems.dexterityAttributeRing);
          addIfPresent(list, MboItems.enduranceAttributeRing);
          addIfPresent(list, MboItems.spiritAttributeRing);

          list.add(new ItemStack(MboItems.goldBasicAmulet));
          list.add(new ItemStack(MboItems.silverBasicAmulet));

          list.add(new ItemStack(MboItems.healingAmulet));
          list.add(new ItemStack(MboItems.strengthAmulet));
          list.add(new ItemStack(MboItems.staminaAmulet));

          list.add(new ItemStack(MboItems.vampirismAmulet));
          list.add(new ItemStack(MboItems.cleansingAmulet));
          list.add(new ItemStack(MboItems.phoenixAmulet));
          list.add(new ItemStack(MboItems.cowardAmulet));
          list.add(new ItemStack(MboItems.dragonAmulet));
          list.add(new ItemStack(MboItems.veilAmulet));
          list.add(new ItemStack(MboItems.thornsAmulet));
          list.add(new ItemStack(MboItems.mercenaryAmulet));
          list.add(new ItemStack(MboItems.goblinAmulet));

          list.add(new ItemStack(MboItems.fertilityBelt));
          list.add(new ItemStack(MboItems.fallBelt));
          list.add(new ItemStack(MboItems.minerBelt));
          list.add(new ItemStack(MboItems.waterminerBelt));
          list.add(new ItemStack(MboItems.knightBelt));

          list.add(new ItemStack(MboItems.brokenLongsword));
          list.add(new ItemStack(MboItems.brokenSword));
          list.add(new ItemStack(MboItems.brokenDagger));
          list.add(new ItemStack(MboItems.brokenRapier));
          list.add(new ItemStack(MboItems.brokenMace));
          list.add(new ItemStack(MboItems.brokenAxe));
          list.add(new ItemStack(MboItems.brokenCudgel));
          list.add(new ItemStack(MboItems.brokenBowHunting));
          list.add(new ItemStack(MboItems.brokenStaffHealing));

          addIfPresent(list, MboItems.brokenWandWizard);
          addIfPresent(list, MboItems.brokenWandPyromancer);

          list.add(new ItemStack(MboItems.weaponRapier));
          addIfPresent(list, MboItems.torchWeapon);
          list.add(new ItemStack(MboItems.uchigatana));
          list.add(new ItemStack(MboItems.dragonSlayer));
          addVariants(list, MboItems.effectArrow, tabMBOitems);
          addOptionalThaumcraftFocusItems(list);

          list.add(new ItemStack(MboItems.knightHelmet));
          list.add(new ItemStack(MboItems.knightChest));
          list.add(new ItemStack(MboItems.knightLegs));
          list.add(new ItemStack(MboItems.knightBoots));

          list.add(new ItemStack(MboItems.mercenaryHelmet));
          list.add(new ItemStack(MboItems.mercenaryChest));
          list.add(new ItemStack(MboItems.mercenaryLegs));
          list.add(new ItemStack(MboItems.mercenaryBoots));

          list.add(new ItemStack(MboItems.wandererHelmet));
          list.add(new ItemStack(MboItems.wandererChest));
          list.add(new ItemStack(MboItems.wandererLegs));
          list.add(new ItemStack(MboItems.wandererBoots));

          list.add(new ItemStack(MboItems.pyromancerHelmet));
          list.add(new ItemStack(MboItems.pyromancerChest));
          list.add(new ItemStack(MboItems.pyromancerLegs));
          list.add(new ItemStack(MboItems.pyromancerBoots));

          list.add(new ItemStack(MboItems.clericHelmet));
          list.add(new ItemStack(MboItems.clericChest));
          list.add(new ItemStack(MboItems.clericLegs));
          list.add(new ItemStack(MboItems.clericBoots));

          list.add(new ItemStack(MboItems.wizardHelmet));
          list.add(new ItemStack(MboItems.wizardChest));
          list.add(new ItemStack(MboItems.wizardLegs));
          list.add(new ItemStack(MboItems.wizardBoots));
          addIfPresent(list, MboItems.turtleHelmet);

          for (int i = 0; i <= 5; i++) {
            list.add(new ItemStack(MboItems.vanillaBoats, 1, i));
          }
          for (int i = 0; i <= 5; i++) {
            list.add(new ItemStack(MboItems.vanillaChestBoats, 1, i));
          }

          addIfPresent(list, MboItems.axolotlBucket);
          for (Item bucket : MboItems.fishBuckets) addIfPresent(list, bucket);
          addIfPresent(list, MboItems.powderSnowBucket);
          addVariants(list, MboItems.goatHorn, tabMBOitems);

          addIfPresent(list, MboItems.adminKey);
          addIfPresent(list, MboItems.adminLighter);
          addIfPresent(list, MboItems.platformEditor);
          addIfPresent(list, MboItems.dungeonEditor);
        }
      };

  public static final CreativeTabs tabMBOfoods =
      new CreativeTabs("MBOfoods") {
        @Override
        public Item getTabIconItem() {
          return MboItems.drinkWine;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        @SideOnly(Side.CLIENT)
        public void displayAllReleventItems(List list) {
          list.add(new ItemStack(MboItems.foodBacon));
          list.add(new ItemStack(MboItems.foodBlackBread));
          list.add(new ItemStack(MboItems.foodBurger));
          list.add(new ItemStack(MboItems.foodChowder));
          list.add(new ItemStack(MboItems.foodDeliciousChicken));
          list.add(new ItemStack(MboItems.foodDeliciousSalad));
          list.add(new ItemStack(MboItems.foodDivineSteak));
          list.add(new ItemStack(MboItems.foodFreshBread));
          list.add(new ItemStack(MboItems.foodFriedSausage));
          list.add(new ItemStack(MboItems.foodCheese));
          list.add(new ItemStack(MboItems.foodSoup));
          list.add(new ItemStack(MboItems.foodMeatPie));
          list.add(new ItemStack(MboItems.foodStrangeFish));
          addIfPresent(list, MboItems.oysterMeat);
          addIfPresent(list, MboItems.cookedOyster);
          list.add(new ItemStack(MboItems.duckRaw));
          list.add(new ItemStack(MboItems.duckCooked));
          list.add(new ItemStack(MboItems.duckEgg));
          list.add(new ItemStack(MboItems.muttonRaw));
          list.add(new ItemStack(MboItems.muttonCooked));
          list.add(new ItemStack(MboItems.rabbitRaw));
          list.add(new ItemStack(MboItems.rabbitCooked));
          list.add(new ItemStack(MboItems.rabbitStew));

          list.add(new ItemStack(MboItems.drinkWine));
          list.add(new ItemStack(MboItems.drinkAle));
          list.add(new ItemStack(MboItems.drinkMead));
          list.add(new ItemStack(MboItems.drinkCider));
          list.add(new ItemStack(MboItems.drinkBrandy));
          list.add(new ItemStack(MboItems.drinkMulledWine));
          list.add(new ItemStack(MboItems.drinkTincure));
          list.add(new ItemStack(MboItems.drinkBreathWyvern));
          list.add(new ItemStack(MboItems.drinkBeer));
          list.add(new ItemStack(MboItems.drinkBarrelBeer));
        }
      };

  public static final CreativeTabs tabMBOdecors =
      new CreativeTabs("MBOdecors") {
        @Override
        public Item getTabIconItem() {
          return Item.getItemFromBlock(MboDecor.dummy);
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"unchecked", "rawtypes"})
        public void displayAllReleventItems(List list) {
          list.add(new ItemStack(MboBlocks.oyster));
          list.add(new ItemStack(MboBlocks.oysterShell));
          list.add(new ItemStack(MboDecor.threads));
          list.add(new ItemStack(MboDecor.tailorShelf));
          list.add(new ItemStack(MboDecor.cloth));
          list.add(new ItemStack(MboDecor.dummy));
          list.add(new ItemStack(MboDecor.hangers));
          list.add(new ItemStack(MboDecor.pillow));
          list.add(new ItemStack(MboDecor.rulers));
          list.add(new ItemStack(MboDecor.scissors));

          list.add(new ItemStack(MboDecor.ingredients));
          list.add(new ItemStack(MboDecor.cauldron));
          list.add(new ItemStack(MboDecor.bottles));
          list.add(new ItemStack(MboDecor.books));
          list.add(new ItemStack(MboDecor.alchemistShelf));
          list.add(new ItemStack(MboDecor.alchemicalFlag));

          list.add(new ItemStack(MboDecor.arrow));
          list.add(new ItemStack(MboDecor.bowWall));
          list.add(new ItemStack(MboDecor.bow));
          list.add(new ItemStack(MboDecor.ducks));
          list.add(new ItemStack(MboDecor.furKnife));
          list.add(new ItemStack(MboDecor.fur));
          list.add(new ItemStack(MboDecor.horn));
          list.add(new ItemStack(MboDecor.leatherDryer));
          list.add(new ItemStack(MboDecor.rabbits));
          list.add(new ItemStack(MboDecor.mooseHead));
          list.add(new ItemStack(MboDecor.deerHead));
          list.add(new ItemStack(MboDecor.deerLegendHead));

          list.add(new ItemStack(MboDecor.magnifyinGlass));
          list.add(new ItemStack(MboDecor.bagGold));
          list.add(new ItemStack(MboDecor.coins));
          list.add(new ItemStack(MboDecor.smallChest));
          list.add(new ItemStack(MboDecor.scales));

          list.add(new ItemStack(MboDecor.bagsPotatoes));
          list.add(new ItemStack(MboDecor.basketApples));
          list.add(new ItemStack(MboDecor.basketBerries));
          list.add(new ItemStack(MboDecor.bucket));
          list.add(new ItemStack(MboDecor.carrot));
          list.add(new ItemStack(MboDecor.garlic));
          list.add(new ItemStack(MboDecor.hay));
          list.add(new ItemStack(MboDecor.hayfork));
          list.add(new ItemStack(MboDecor.jugs));
          list.add(new ItemStack(MboDecor.shelfFlower));
          list.add(new ItemStack(MboDecor.wateringCan));
          list.add(new ItemStack(MboDecor.wheelBarrow));

          list.add(new ItemStack(MboDecor.filledChest));
          list.add(new ItemStack(MboDecor.pliers));
          list.add(new ItemStack(MboDecor.jewelryHammer));
          list.add(new ItemStack(MboDecor.amulet));
          list.add(new ItemStack(MboDecor.instruments));

          list.add(new ItemStack(MboDecor.lute));
          list.add(new ItemStack(MboDecor.broom));
          list.add(new ItemStack(MboDecor.wanted));
          list.add(new ItemStack(MboDecor.papers));
          list.add(new ItemStack(MboDecor.keys));
          list.add(new ItemStack(MboDecor.deskBell));

          list.add(new ItemStack(MboDecor.sword));
          list.add(new ItemStack(MboDecor.swords));
          list.add(new ItemStack(MboDecor.shield1));
          list.add(new ItemStack(MboDecor.shield2));
          list.add(new ItemStack(MboDecor.shield3));
          list.add(new ItemStack(MboDecor.helmet));
          list.add(new ItemStack(MboDecor.hammer));
          list.add(new ItemStack(MboDecor.dragonSlayer));
          list.add(new ItemStack(MboDecor.axe));

          list.add(new ItemStack(MboDecor.gas));
          list.add(new ItemStack(MboDecor.oiler));
          list.add(new ItemStack(MboDecor.gears));
          list.add(new ItemStack(MboDecor.drawing1));
          list.add(new ItemStack(MboDecor.drawing2));
          list.add(new ItemStack(MboDecor.clock));
          list.add(new ItemStack(MboDecor.brokenMechanism));

          list.add(new ItemStack(MboDecor.book0));
          list.add(new ItemStack(MboDecor.book1));
          list.add(new ItemStack(MboDecor.book2));
          list.add(new ItemStack(MboDecor.book3));
          list.add(new ItemStack(MboDecor.book4));
          list.add(new ItemStack(MboDecor.book5));
          list.add(new ItemStack(MboDecor.book6));
          list.add(new ItemStack(MboDecor.book7));
          list.add(new ItemStack(MboDecor.book8));
          list.add(new ItemStack(MboDecor.book9));

          list.add(new ItemStack(MboDecor.vishroom));

          list.add(new ItemStack(MboDecor.plateVoid));
          list.add(new ItemStack(MboDecor.plate1));
          list.add(new ItemStack(MboDecor.plate2));
          list.add(new ItemStack(MboDecor.plate3));
          list.add(new ItemStack(MboDecor.plate4));
          list.add(new ItemStack(MboDecor.plate5));
          list.add(new ItemStack(MboDecor.plate6));
          list.add(new ItemStack(MboDecor.plate7));
          list.add(new ItemStack(MboDecor.plate8));
          list.add(new ItemStack(MboDecor.plate9));
          list.add(new ItemStack(MboDecor.plate10));

          list.add(new ItemStack(MboDecor.cup));
          list.add(new ItemStack(MboDecor.bottle));

          list.add(new ItemStack(MboDecor.bricks1));
          list.add(new ItemStack(MboDecor.bricks2));
          list.add(new ItemStack(MboDecor.bricks3));
          list.add(new ItemStack(MboDecor.bricks4));
          list.add(new ItemStack(MboDecor.bricks5));
          list.add(new ItemStack(MboDecor.bricks6));
          list.add(new ItemStack(MboDecor.bricks7));

          list.add(new ItemStack(MboDecor.pileBones0));
          list.add(new ItemStack(MboDecor.pileBones1));
          list.add(new ItemStack(MboDecor.pileBones2));
          list.add(new ItemStack(MboDecor.pileBones3));
          list.add(new ItemStack(MboDecor.pileBones4));
          list.add(new ItemStack(MboDecor.pileBones5));
          list.add(new ItemStack(MboDecor.pileBones6));
          list.add(new ItemStack(MboDecor.pileBones7));
          list.add(new ItemStack(MboDecor.pileBones8));
          list.add(new ItemStack(MboDecor.pileBones9));

          list.add(new ItemStack(MboDecor.urn0));
          list.add(new ItemStack(MboDecor.urn1));
          list.add(new ItemStack(MboDecor.urn2));
          list.add(new ItemStack(MboDecor.urn3));
          list.add(new ItemStack(MboDecor.urn4));
          list.add(new ItemStack(MboDecor.funeraryUrn0));
          list.add(new ItemStack(MboDecor.funeraryUrn1));
          list.add(new ItemStack(MboDecor.funeraryUrn2));
          list.add(new ItemStack(MboDecor.funeraryUrn3));

          list.add(new ItemStack(MboDecor.altar));
          list.add(new ItemStack(MboDecor.stonePedestal));
          list.add(new ItemStack(MboDecor.stoneCoffin));
          list.add(new ItemStack(MboDecor.statue));

          list.add(new ItemStack(MboDecor.lootContainer));

          list.add(new ItemStack(MboDecor.wisp));

          // Instruments of torture
          list.add(new ItemStack(MboDecor.tortureCorpseTruck));
          list.add(new ItemStack(MboDecor.tortureBag));
          list.add(new ItemStack(MboDecor.tortureBedOnChains));
          list.add(new ItemStack(MboDecor.tortureBeheading));
          list.add(new ItemStack(MboDecor.tortureBench));
          list.add(new ItemStack(MboDecor.tortureBundleOfKeys));
          list.add(new ItemStack(MboDecor.tortureBagsOnTheFeet));
          list.add(new ItemStack(MboDecor.tortureDeathHorse));
          list.add(new ItemStack(MboDecor.tortureEmbalmedCorpse));
          list.add(new ItemStack(MboDecor.tortureGrave));
          list.add(new ItemStack(MboDecor.tortureGuillotine));
          list.add(new ItemStack(MboDecor.tortureHandcuffs));
          list.add(new ItemStack(MboDecor.tortureHangedCorpse));
          list.add(new ItemStack(MboDecor.tortureHook));
          list.add(new ItemStack(MboDecor.tortureHourglass));
          list.add(new ItemStack(MboDecor.tortureIronBall));
          list.add(new ItemStack(MboDecor.tortureIronCage));
          list.add(new ItemStack(MboDecor.tortureIronCollar));
          list.add(new ItemStack(MboDecor.tortureIronMaiden));
          list.add(new ItemStack(MboDecor.tortureKeys));
          list.add(new ItemStack(MboDecor.torturePileOfRottingCorpses));
          list.add(new ItemStack(MboDecor.torturePlaceOfSleep));
          list.add(new ItemStack(MboDecor.torturePrisonWagon));
          list.add(new ItemStack(MboDecor.tortureRope));
          list.add(new ItemStack(MboDecor.tortureRope3));
          list.add(new ItemStack(MboDecor.tortureRopeAroundTheNeck));
          list.add(new ItemStack(MboDecor.tortureRopeCore));
          list.add(new ItemStack(MboDecor.tortureSharpenedInThePads));
          list.add(new ItemStack(MboDecor.tortureStoneGrave));
          list.add(new ItemStack(MboDecor.tortureStretchingTable));
          list.add(new ItemStack(MboDecor.tortureSuspendedCorpse));
          list.add(new ItemStack(MboDecor.tortureToolsForOversupply));
          list.add(new ItemStack(MboDecor.tortureToolsForOversupply1));
          list.add(new ItemStack(MboDecor.tortureToolsForOversupply2));
          list.add(new ItemStack(MboDecor.tortureToolsForOversupply3));
          list.add(new ItemStack(MboDecor.tortureToolsForOversupply4));
          list.add(new ItemStack(MboDecor.tortureToolsForOversupply5));
          list.add(new ItemStack(MboDecor.tortureTortureTable));
          list.add(new ItemStack(MboDecor.tortureTortureTable1));
          list.add(new ItemStack(MboDecor.tortureTortureWithCoals));
          list.add(new ItemStack(MboDecor.tortureWheeledCorpse));
          list.add(new ItemStack(MboDecor.tortureWheeling));
          list.add(new ItemStack(MboDecor.tortureWitchSChair));
        }
      };

  public static void init(FMLInitializationEvent event) {}
}
