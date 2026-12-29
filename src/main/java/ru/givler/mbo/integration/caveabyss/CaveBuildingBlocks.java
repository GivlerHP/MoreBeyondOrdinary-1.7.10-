package ru.givler.mbo.integration.caveabyss;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.recipes.stonecutter.StonecutterRecipes;

/** CaveAbyss publishes building families as name, name_slab and name_stairs. */
public final class CaveBuildingBlocks {
    private static final String MOD = "caveabyss";
    private static final String SUFFIX = "_slab";

    private CaveBuildingBlocks() {}

    public static boolean supportsCladding(String name) {
        switch (name) {
            case "deepslate":
            case "cobbled_deepslate":
            case "polished_deepslate":
            case "deepslate_bricks":
            case "cracked_deepslate_bricks":
            case "deepslate_tiles":
            case "cracked_deepslate_tiles":
            case "chiseled_deepslate":
            case "smooth_basalt":
            case "calcite":
            case "polished_calcite":
            case "polished_calcite_bricks":
            case "dripstone_block":
            case "packed_ice_bricks":
            case "snow_bricks":
                return true;
            default:
                return false;
        }
    }

    public static Collection<Block> sources() {
        Map<String, Block> families = new TreeMap<>();
        if (Loader.isModLoaded(MOD)) {
            for (Object entry : Block.blockRegistry) {
                if (!(entry instanceof BlockSlab)) continue;
                GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor((Block) entry);
                if (id == null || !MOD.equals(id.modId) || !id.name.endsWith(SUFFIX)) continue;
                String name = id.name.substring(0, id.name.length() - SUFFIX.length());
                Block source = GameRegistry.findBlock(MOD, name);
                if (source != null && GameRegistry.findBlock(MOD, name + "_stairs") instanceof BlockStairs)
                    families.put(name, source);
            }
        }
        return families.values();
    }

    public static void registerCalciteCuts() {
        if (!Loader.isModLoaded(MOD)) return;
        Block raw = GameRegistry.findBlock(MOD, "calcite");
        Block polished = GameRegistry.findBlock(MOD, "polished_calcite");
        Block bricks = GameRegistry.findBlock(MOD, "polished_calcite_bricks");
        if (raw == null || polished == null || bricks == null) return;
        StonecutterRecipes.add(new ItemStack(raw), new ItemStack(polished));
        StonecutterRecipes.add(new ItemStack(raw), new ItemStack(bricks));
        StonecutterRecipes.add(new ItemStack(polished), new ItemStack(bricks));
    }

    public static Block variant(Block source, String suffix) {
        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(source);
        return id != null && MOD.equals(id.modId) ? GameRegistry.findBlock(MOD, id.name + suffix) : null;
    }
}
