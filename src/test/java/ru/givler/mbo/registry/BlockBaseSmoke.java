package ru.givler.mbo.registry;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Items;
import net.minecraft.world.World;
import ru.givler.mbo.block.BlockBase;

public final class BlockBaseSmoke {
    public static void check(World world) {
        BlockBase ice = BlockRegistry.blueIce();
        if (ice.getMaterial() != Material.packedIce || ice.slipperiness != .989F
                || ice.getBlockHardness(world, 0, 41, 0) != 2.8F || ice.stepSound != Block.soundTypeGlass
                || !"tile.mbo.blue_ice".equals(ice.getUnlocalizedName()) || ice.getHarvestTool(0) != null
                || !ice.canSilkHarvest(world, null, 0, 41, 0, 0)
                || !ice.getDrops(world, 0, 41, 0, 0, 3).isEmpty())
            throw new AssertionError("Blue ice properties or silk harvest");

        BlockBase block = BlockBase.create(Material.rock, "test", "minecraft:stone_slab_top")
                .withHardness(2).withResistance(10).withTool("pickaxe", 0)
                .withLight(1).withOpacity(7).withBounds(.25F, 0, .25F, .75F, .5F, .75F);
        if (!"pickaxe".equals(block.getHarvestTool(0)) || block.getHarvestLevel(0) != 0
                || block.getLightValue() != 15 || block.getLightOpacity() != 7
                || block.getBlockBoundsMaxY() != .5 || block.quantityDropped(0, 0, world.rand) != 1)
            throw new AssertionError("Building defaults or overrides");
        block.withTopBottomTexture("stone/chiseled_tuff_top");
        block.registerBlockIcons(path -> new net.minecraft.client.renderer.texture.TextureAtlasSprite(path) {});
        for (int face = 0; face < 6; face++) {
            String expected = face < 2 ? "mbo:stone/chiseled_tuff_top" : "minecraft:stone_slab_top";
            if (!expected.equals(block.getIcon(face, 0).getIconName())) throw new AssertionError("Face " + face);
        }
        block.withDrop(Items.dye, 2, 10);
        java.util.List<net.minecraft.item.ItemStack> drops = block.getDrops(world, 0, 41, 0, 0, 0);
        if (drops.size() != 2 || drops.get(0).getItem() != Items.dye || drops.get(1).getItemDamage() != 10)
            throw new AssertionError("Custom drops");
        block.withNoDrop();
        if (block.canSilkHarvest(world, null, 0, 41, 0, 0) || !block.getDrops(world, 0, 41, 0, 0, 0).isEmpty())
            throw new AssertionError("No-drop policy");
        System.out.println("BlockBase properties, blue ice, silk and custom drops OK");
    }
}
