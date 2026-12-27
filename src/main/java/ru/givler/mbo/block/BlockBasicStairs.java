package ru.givler.mbo.block;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.IBlockAccess;
import ru.givler.mbo.recipes.registry.BlockRecipeRegistry;
import ru.givler.mbo.registry.CreativeTabRegistry;

public class BlockBasicStairs extends BlockStairs {

    public BlockBasicStairs(Block baseBlock) {
        this(baseBlock, 0, baseBlock.getUnlocalizedName() + "_stairs", baseBlock);
    }

    public BlockBasicStairs(Block baseBlock, int meta, String name) {
        this(baseBlock, meta, name, new ItemStack(baseBlock, 1, meta));
    }

    private BlockBasicStairs(Block baseBlock, int meta, String name, Object ingredient) {
        super(baseBlock, meta);

        this.setBlockName(name);
        this.setCreativeTab(CreativeTabRegistry.tabMBOblocks);
        this.setHardness(baseBlock.getBlockHardness(null, 0, 0, 0));
        this.setResistance(baseBlock.getExplosionResistance(null));
        this.setStepSound(baseBlock.stepSound);
        this.setHarvestLevel("pickaxe", 0);
        this.setLightLevel(baseBlock.getLightValue());
        this.setLightOpacity(baseBlock.getLightOpacity());
        this.useNeighborBrightness = true;

        GameRegistry.registerBlock(this, name);
        IRecipe recipe = GameRegistry.addShapedRecipe(new ItemStack(this, 4),
                "X  ", "XX ", "XXX", 'X', ingredient);
        if (baseBlock == Blocks.stonebrick) BlockRecipeRegistry.beforeVanillaShape(recipe, Blocks.stone_brick_stairs);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        super.setBlockBoundsBasedOnState(world, x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        if ((meta & 4) != 0) {
            this.minY = 0.0F;
            this.maxY = 1.0F;
        }
    }
}
