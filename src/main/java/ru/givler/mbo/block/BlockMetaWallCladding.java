package ru.givler.mbo.block;

import net.minecraft.block.Block;

/** One source variant per block, leaving world metadata for placement and connections. */
public final class BlockMetaWallCladding extends BlockWallCladding {
    public BlockMetaWallCladding(Block source, int meta) {
        super(source, meta);
    }
}
