package ru.givler.mbo.api.world;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import ru.givler.mbo.waterlogging.ClientWaterloggedBlocks;
import ru.givler.mbo.waterlogging.WaterloggedBlockSupport;
import ru.givler.mbo.waterlogging.WaterloggedWorldData;

/**
 * Water inside non-water blocks (slabs, stairs, fences, plants...). MBO keeps it in world data,
 * not in the block or its metadata, so the block itself stays unchanged.
 *
 * <p>Ingress mask bits: 1 = -X, 2 = +X, 4 = -Y, 8 = +Y, 16 = -Z, 32 = +Z (faces water entered
 * through), 64 = source inside, 128 = open trapdoor. Zero means dry.
 */
public final class Waterlogging {
    private Waterlogging() {}

    /** Whether the block at the position holds water. Works on both sides (client uses the synced copy). */
    public static boolean isWaterlogged(World world, int x, int y, int z) {
        if (world == null) return false;
        if (world.isRemote) return ClientWaterloggedBlocks.contains(world.provider.dimensionId, x, y, z);
        return WaterloggedWorldData.get(world).contains(x, y, z);
    }

    /** Ingress mask (see class doc), 0 if dry. Server side. */
    public static int getMask(World world, int x, int y, int z) {
        return WaterloggedWorldData.get(world).ingressMask(x, y, z) & 0xFF;
    }

    /** Whether this block type can hold water at all. */
    public static boolean supportsWaterlogging(Block block) {
        return block != null && WaterloggedBlockSupport.supportsWaterlogging(block);
    }

    /** Whether the block currently at the position can be waterlogged (shape, state, neighbours). */
    public static boolean canWaterlog(World world, int x, int y, int z) {
        return WaterloggedBlockSupport.canWaterlog(world, x, y, z);
    }

    /**
     * Fills or drains the block. Server side; synced to clients and flowing like vanilla water.
     * @return false if the block can't hold water or nothing changed
     */
    public static boolean setWaterlogged(World world, int x, int y, int z, boolean waterlogged) {
        if (world == null || world.isRemote) return false;
        return WaterloggedWorldData.get(world).set(world, x, y, z, waterlogged);
    }

    /**
     * Client: block the camera is inside, counting waterlogged water (vanilla
     * ActiveRenderInfo.getBlockAtEntityViewpoint only sees real water). For fog and overlays.
     */
    public static Block getCameraBlock(World world, net.minecraft.entity.EntityLivingBase view, float partialTicks) {
        return ru.givler.mbo.core.WaterloggingCameraHooks.getViewBlock(world, view, partialTicks);
    }

    /** Restores an exact ingress mask (e.g. from a schematic). 0 drains. Server side. */
    public static boolean setMask(World world, int x, int y, int z, int mask) {
        if (world == null || world.isRemote) return false;
        WaterloggedWorldData water = WaterloggedWorldData.get(world);
        if ((mask & 0xFF) != 0) return water.restoreMask(world, x, y, z, (byte) mask);
        return water.contains(x, y, z) && water.set(world, x, y, z, false);
    }
}
