package ru.givler.mbo.recipes.registry;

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
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemSoup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.oredict.OreDictionary;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.api.content.MboPotions;
import ru.givler.mbo.block.*;
import ru.givler.mbo.block.BlockLockableDoor;
import ru.givler.mbo.block.DoorBase;
import ru.givler.mbo.block.banner.BlockBanner;
import ru.givler.mbo.block.banner.BlockLoom;
import ru.givler.mbo.block.craft.BlockArcanum;
import ru.givler.mbo.block.craft.BlockDescriptionWorkbench;
import ru.givler.mbo.block.fauna.BlockFroglight;
import ru.givler.mbo.block.fauna.BlockFrogspawn;
import ru.givler.mbo.block.fauna.BlockPowderSnow;
import ru.givler.mbo.block.fauna.BlockSeagrass;
import ru.givler.mbo.block.fauna.BlockTurtleEgg;
import ru.givler.mbo.block.magic.BlockMagicSnare;
import ru.givler.mbo.block.magic.BlockPetrifiedStatue;
import ru.givler.mbo.block.magic.BlockTemporaryMagic;
import ru.givler.mbo.block.model.BlockModelCollision;
import ru.givler.mbo.block.special.*;
import ru.givler.mbo.entity.fauna.EntityMBOAxolotl;
import ru.givler.mbo.entity.fauna.EntityMBOFish;
import ru.givler.mbo.integration.minefantasy2.UndeadMineFantasy;
import ru.givler.mbo.magic.item.SpectralEffects;
import ru.givler.mbo.movingplatform.BlockPlatformStation;
import ru.givler.mbo.recipes.RecipeEffectArrows;

/** Item, armor and food recipes. */
public final class ItemRecipeRegistry {
    private ItemRecipeRegistry() {}

    public static void register() {
        registerItems();
        registerArmor();
        registerFood();
    }

    private static void registerItems() {
        if (!Loader.isModLoaded("minefantasy2") || GameRegistry.findBlock("minefantasy2","poultry_trough")==null)
            GameRegistry.addRecipe(new ItemStack(MboBlocks.hayNest), "W W", "WWW", 'W', Items.wheat);
        GameRegistry.addRecipe(new ItemStack(MboBlocks.prismarine,1,0),"SS","SS",'S',MboItems.prismarineShard);
        GameRegistry.addRecipe(new ItemStack(MboBlocks.prismarine,1,1),"SSS","SSS","SSS",'S',MboItems.prismarineShard);
        GameRegistry.addRecipe(new ItemStack(MboBlocks.prismarine,1,2),"SSS","SIS","SSS",'S',MboItems.prismarineShard,'I',new ItemStack(Items.dye,1,0));
        GameRegistry.addRecipe(new ItemStack(MboBlocks.seaLantern),"SCS","CCC","SCS",'S',MboItems.prismarineShard,'C',MboItems.prismarineCrystal);
        GameRegistry.addRecipe(new net.minecraftforge.oredict.ShapedOreRecipe(new ItemStack(MboBlocks.marineLantern),
                "C", "L", "C", 'C', "ingotCopper", 'L', MboBlocks.seaLantern));
    
    }

    private static void registerArmor() {
        GameRegistry.addRecipe(new ItemStack(MboItems.turtleHelmet), "SSS", "S S", 'S', MboItems.turtleScute);
    
    }

    private static void registerFood() {
        if (!ru.givler.mbo.integration.minefantasy2.MineFantasyCompat.isLoaded()) {
            GameRegistry.addSmelting(MboItems.oysterMeat, new ItemStack(MboItems.cookedOyster), .35F);
        }
        GameRegistry.addSmelting(MboItems.duckRaw, new ItemStack(MboItems.duckCooked), 0.35F);
        GameRegistry.addSmelting(MboItems.muttonRaw, new ItemStack(MboItems.muttonCooked), 0.35F);
        GameRegistry.addSmelting(MboItems.rabbitRaw, new ItemStack(MboItems.rabbitCooked), 0.35F);
        GameRegistry.addShapelessRecipe(new ItemStack(MboItems.rabbitStew), MboItems.rabbitCooked, Items.carrot,
                Items.baked_potato, Blocks.brown_mushroom, Items.bowl);
        GameRegistry.addShapedRecipe(new ItemStack(Items.leather), "HH", "HH", 'H', MboItems.rabbitHide);
    
    }
}
