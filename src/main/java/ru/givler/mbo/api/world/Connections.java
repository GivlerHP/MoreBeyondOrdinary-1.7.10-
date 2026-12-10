package ru.givler.mbo.api.world;

import net.minecraft.world.World;
import ru.givler.mbo.client.state.ClientFenceConnections;
import ru.givler.mbo.client.state.ClientTrapdoorLatches;
import ru.givler.mbo.data.world.FenceConnectionData;
import ru.givler.mbo.data.world.TrapdoorLatchData;

/**
 * Block connections that players change with tools; MBO keeps them in world data.
 *
 * <ul>
 *   <li><b>Cut fence/wall connections</b> - a saw cuts the link between two fences or walls on one
 *   side. Mask bits: 1 = north (-Z), 2 = south (+Z), 4 = west (-X), 8 = east (+X); a set bit means
 *   the side is cut. Cutting is two-sided: both neighbours get the opposite bit.</li>
 *   <li><b>Trapdoor latches</b> - a latched trapdoor can't be opened by hand or redstone.</li>
 * </ul>
 *
 * Vertical slab connections are cut via metadata instead and travel with the block.
 */
public final class Connections {
    private Connections() {}

    public static final int NORTH = 1, SOUTH = 2, WEST = 4, EAST = 8;

    /** Cut sides of the fence or wall at the position (mask, see class doc). Works on both sides. */
    public static int getCutMask(World world, int x, int y, int z) {
        if (world == null) return 0;
        if (world.isRemote) return ClientFenceConnections.get(x, y, z) & 15;
        return FenceConnectionData.get(world).mask(x, y, z) & 15;
    }

    /** Whether the connection towards a Forge side (2..5) is cut. */
    public static boolean isCut(World world, int x, int y, int z, int side) {
        return (getCutMask(world, x, y, z) & FenceConnectionData.bit(side)) != 0;
    }

    /**
     * Cuts or restores the connection between the block and its neighbour on a Forge side (2..5),
     * on both blocks, as the saw does. Server side.
     */
    public static void setCut(World world, int x, int y, int z, int side, boolean cut) {
        if (world == null || world.isRemote || FenceConnectionData.bit(side) == 0) return;
        FenceConnectionData data = FenceConnectionData.get(world);
        data.set(world, x, y, z, side, cut);
        int nx = x + (side == 4 ? -1 : side == 5 ? 1 : 0), nz = z + (side == 2 ? -1 : side == 3 ? 1 : 0);
        data.set(world, nx, y, nz, FenceConnectionData.opposite(side), cut);
    }

    /** Sets the whole cut mask of one block only (restoring copied data; neighbours are copied too). Server side. */
    public static void setCutMask(World world, int x, int y, int z, int mask) {
        if (world == null || world.isRemote) return;
        FenceConnectionData data = FenceConnectionData.get(world);
        for (int side = 2; side <= 5; side++) {
            data.set(world, x, y, z, side, (mask & FenceConnectionData.bit(side)) != 0);
        }
    }

    /** Whether the trapdoor at the position is latched. Works on both sides. */
    public static boolean isLatched(World world, int x, int y, int z) {
        if (world == null) return false;
        if (world.isRemote) return ClientTrapdoorLatches.contains(world.provider.dimensionId, x, y, z);
        return TrapdoorLatchData.get(world).contains(x, y, z);
    }

    /** Latches or unlatches the trapdoor. Server side. */
    public static void setLatched(World world, int x, int y, int z, boolean latched) {
        if (world == null || world.isRemote) return;
        TrapdoorLatchData data = TrapdoorLatchData.get(world);
        if (data.contains(x, y, z) != latched) data.toggle(world, x, y, z);
    }
}
