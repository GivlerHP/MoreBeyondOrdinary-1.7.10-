package ru.givler.mbo.integration.worldedit;

import net.minecraft.world.World;
import ru.givler.mbo.api.world.WorldBlockData;

/**
 * @deprecated use {@link ru.givler.mbo.api.world.WorldBlockData}. Kept for older WorldEdit and MF2
 * builds that look this class up by reflection; signatures must not change.
 */
@Deprecated
public final class WorldEditBridge {

    private WorldEditBridge() {}

    public static int getWaterlogMask(World world, int x, int y, int z) {
        return WorldBlockData.getWaterlogMask(world, x, y, z);
    }

    public static int getCubeMask(World world, int x, int y, int z) {
        return WorldBlockData.getCubeMask(world, x, y, z);
    }

    public static void apply(World world, int x, int y, int z, int waterlogMask, int cubeMask) {
        WorldBlockData.apply(world, x, y, z, waterlogMask, cubeMask);
    }
}
