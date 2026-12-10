package ru.givler.mbo.registry;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import ru.givler.mbo.api.content.MboBlocks;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.block.banner.BlockBanner;
import ru.givler.mbo.block.banner.BlockLoom;
import ru.givler.mbo.item.ItemBlockBanner;

/** Banner and loom. */
public final class BannerRegistry {
    private BannerRegistry() { }

    /** Pre-init. */
    public static void register() {
        MboBlocks.banner = new BlockBanner();
        MboBlocks.loom = new BlockLoom();
        GameRegistry.registerBlock(MboBlocks.banner, ItemBlockBanner.class, "Banner");
        GameRegistry.registerBlock(MboBlocks.loom, "Loom");
    }
}
