package ru.givler.mbo.api.world;

import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import ru.givler.mbo.core.CauldronHooks;

/**
 * Vanilla cauldrons with MBO extensions: lava (metadata bit 4) and cauldrons that join into one
 * basin and share a level. Mods that fill or drain cauldrons should read and write through these
 * so joined cauldrons stay in sync.
 */
public final class Cauldrons {
    private Cauldrons() {}

    /** Effective metadata of the cauldron, taking joined neighbours into account. */
    public static int getConnectedMetadata(IBlockAccess world, int x, int y, int z) {
        return CauldronHooks.getConnectedMetadata(world, x, y, z);
    }

    /** Fill level 0..3 from cauldron metadata. */
    public static int getLevel(int metadata) {
        return CauldronHooks.getLevel(metadata);
    }

    /** Whether the metadata describes lava. */
    public static boolean isLava(int metadata) {
        return (metadata & 4) != 0 && (metadata & 3) != 0;
    }

    /** Spreads the level of the cauldron at the position over its joined basin. Call after changing it. */
    public static void normalizeConnected(World world, int x, int y, int z) {
        CauldronHooks.normalizeConnected(world, x, y, z);
    }
}
