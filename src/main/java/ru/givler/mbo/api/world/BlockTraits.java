package ru.givler.mbo.api.world;

import net.minecraft.block.Block;
import ru.givler.mbo.block.BlockDecorModel;
import ru.givler.mbo.block.BlockLockableChest;
import ru.givler.mbo.block.BlockLockableDoor;
import ru.givler.mbo.block.BlockLockableTrapdoor;
import ru.givler.mbo.block.BlockMirror;
import ru.givler.mbo.block.BlockQuarterColumn;
import ru.givler.mbo.block.BlockVerticalSlab;
import ru.givler.mbo.block.model.BlockModelCollision;

/**
 * What kind of MBO block a block is, without referencing MBO block classes. Use these instead of
 * {@code instanceof} on MBO classes, which may be renamed or split.
 */
public final class BlockTraits {
    private BlockTraits() {}

    /** Vertical slab (any material, including the quarter column family). */
    public static boolean isVerticalSlab(Block block) {
        return block instanceof BlockVerticalSlab;
    }

    /** Quarter column / quarter cube block (metadata holds slot and cube bits). */
    public static boolean isQuarterBlock(Block block) {
        return block instanceof BlockQuarterColumn;
    }

    /** Quarter cube that can hold several cubes per block (see {@link WorldBlockData#getCubeMask}). */
    public static boolean isQuarterCube(Block block) {
        return BlockQuarterColumn.isCube(block);
    }

    /** Decorative Geo/JSON model block (furniture, ropes...), rendered by a model, not a cube. */
    public static boolean isDecorModel(Block block) {
        return block instanceof BlockDecorModel;
    }

    /** Invisible collision part of a multi-block decor model; its owner is stored as a relative offset. */
    public static boolean isModelCollision(Block block) {
        return block instanceof BlockModelCollision;
    }

    /** Chest, door or trapdoor that can be locked with a key. */
    public static boolean isLockable(Block block) {
        return block instanceof BlockLockableChest || block instanceof BlockLockableDoor
                || block instanceof BlockLockableTrapdoor;
    }

    /** Mirror block (renders a reflection). */
    public static boolean isMirror(Block block) {
        return block instanceof BlockMirror;
    }

    /** Whether this block type can hold water, see {@link Waterlogging}. */
    public static boolean canHoldWater(Block block) {
        return Waterlogging.supportsWaterlogging(block);
    }
}
