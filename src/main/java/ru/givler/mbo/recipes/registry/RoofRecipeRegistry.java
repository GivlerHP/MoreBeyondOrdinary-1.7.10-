package ru.givler.mbo.recipes.registry;

import ru.givler.mbo.api.content.MboBlocks;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.registry.BlockRegistry;

public final class RoofRecipeRegistry {
    private RoofRecipeRegistry() {}

    public static void register() {
        //Unfired roof tiles
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofUnfired, 2, 0),
                "yyy",
                " x ",
                "yyy",
                'x', Blocks.clay,
                'y', Items.clay_ball
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofUnfired, 2, 1),
                " yy",
                "yxy",
                "yy ",
                'x', Blocks.clay,
                'y', Items.clay_ball
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofUnfired, 2, 2),
                "yyy",
                "yxy",
                " y ",
                'x', Blocks.clay,
                'y', Items.clay_ball
        );
        //Standard roof tiles
        GameRegistry.addSmelting(new ItemStack(MboBlocks.roofUnfired, 1, 0),
                new ItemStack(MboBlocks.roofStandart, 1, 0), 0.2F);
        GameRegistry.addSmelting(new ItemStack(MboBlocks.roofUnfired, 1, 1),
                new ItemStack(MboBlocks.roofStandart, 1, 1), 0.2F);
        GameRegistry.addSmelting(new ItemStack(MboBlocks.roofUnfired, 1, 2),
                new ItemStack(MboBlocks.roofStandart, 1, 2), 0.2F);
        //Laminated roof tiles
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 0),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 0)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 1),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 4)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 2),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 3)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 3),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 12)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 4),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 8)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 5),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 2)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 6),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 6)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 7),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 10)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 8),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 13)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 9),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 11)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 10),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 9)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 11),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 5)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 12),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 1)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 13),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 7)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 14),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 15)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofSheet, 8, 15),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 1),
                'y', new ItemStack(Items.dye, 1, 14)
        );
        //Sheet roof tiles
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 0),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 0)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 1),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 4)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 2),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 3)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 3),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 12)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 4),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 8)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 5),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 2)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 6),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 6)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 7),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 10)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 8),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 13)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 9),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 11)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 10),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 9)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 11),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 5)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 12),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 1)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 13),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 7)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 14),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 15)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofLaminated, 8, 15),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 0),
                'y', new ItemStack(Items.dye, 1, 14)
        );
        //Flake roof tiles
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 0),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 0)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 1),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 4)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 2),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 3)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 3),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 12)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 4),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 8)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 5),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 2)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 6),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 6)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 7),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 10)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 8),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 13)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 9),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 11)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 10),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 9)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 11),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 5)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 12),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 1)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 13),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 7)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 14),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 15)
        );
        GameRegistry.addRecipe(new ItemStack(MboBlocks.roofFlake, 8, 15),
                "xxx",
                "xyx",
                "xxx",
                'x', new ItemStack(MboBlocks.roofStandart, 1, 2),
                'y', new ItemStack(Items.dye, 1, 14)
        );
        //Roof tile stairs
        for (int meta = 0; meta < 16; meta++) {
            GameRegistry.addRecipe(
                    new ItemStack(MboBlocks.stairsRoofLaminated[meta], 4),
                    "x  ",
                    "xx ",
                    "xxx",
                    'x', new ItemStack(MboBlocks.roofLaminated, 1, meta)
            );
        }
        for (int meta = 0; meta < 16; meta++) {
            GameRegistry.addRecipe(
                    new ItemStack(MboBlocks.stairsRoofSheet[meta], 4),
                    "x  ",
                    "xx ",
                    "xxx",
                    'x', new ItemStack(MboBlocks.roofSheet, 1, meta)
            );
        }
        for (int meta = 0; meta < 16; meta++) {
            GameRegistry.addRecipe(
                    new ItemStack(MboBlocks.stairsRoofFlake[meta], 4),
                    "x  ",
                    "xx ",
                    "xxx",
                    'x', new ItemStack(MboBlocks.roofFlake, 1, meta)
            );
        }
        for (int meta = 0; meta < 3; meta++) {
            GameRegistry.addRecipe(
                    new ItemStack(MboBlocks.stairsRoofStandart[meta], 4),
                    "x  ",
                    "xx ",
                    "xxx",
                    'x', new ItemStack(MboBlocks.roofStandart, 1, meta)
            );
        }
        for (int meta = 0; meta < 6; meta++) {
            GameRegistry.addRecipe(
                    new ItemStack(MboBlocks.stairsRoofWood[meta], 4),
                    "x  ",
                    "xx ",
                    "xxx",
                    'x', new ItemStack(MboBlocks.roofWood, 1, meta)
            );
        }

    }

}
