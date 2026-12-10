package ru.givler.mbo.api.world;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import ru.givler.mbo.block.BlockQuarterColumn;
import ru.givler.mbo.data.world.QuarterCubeData;

/**
 * MBO state that lives in world data next to a block, not in the block or its tile entity:
 * waterlogged water, quarter cube cells, saw-cut fence connections and trapdoor latches.
 * Tools that copy, move, rotate or clear blocks (WorldEdit, schematics, structure generators)
 * must carry it along, otherwise it is lost or left behind as ghosts.
 *
 * <p>Preferred: {@link #save} before, {@link #transform} for rotation/mirroring, {@link #load}
 * after placing the block. The compound is opaque to callers (store it as is, e.g. under
 * {@code "AriamisExtra"}); new kinds of data are added to it without changes in the tools.
 * The single-mask methods remain for callers that store masks themselves.
 */
public final class WorldBlockData {
    private WorldBlockData() {}

    /** Waterlog ingress mask, see {@link Waterlogging}; 0 = dry. */
    public static int getWaterlogMask(World world, int x, int y, int z) {
        return Waterlogging.getMask(world, x, y, z);
    }

    /** Cube cells of a quarter cube (bit x | z << 1 | y << 2); 0 = no world data (single cube or not a cube). */
    public static int getCubeMask(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        if (!BlockQuarterColumn.isCube(block) || (meta & 8) == 0) return 0;
        return QuarterCubeData.mask(world, x, y, z, meta) & 0xFF;
    }

    /** Whether the position has any MBO world data that must travel with the block. */
    public static boolean hasData(World world, int x, int y, int z) {
        return save(world, x, y, z) != null;
    }

    public static final String WATER = "Water", CUBES = "Cubes", CUT = "Fence", LATCH = "Latch";

    /** All MBO world data of the position as a compound, or null if there is none. Server side. */
    public static NBTTagCompound save(World world, int x, int y, int z) {
        int water = getWaterlogMask(world, x, y, z), cubes = getCubeMask(world, x, y, z);
        int cut = Connections.getCutMask(world, x, y, z);
        boolean latch = Connections.isLatched(world, x, y, z);
        if (water == 0 && cubes == 0 && cut == 0 && !latch) return null;
        NBTTagCompound tag = new NBTTagCompound();
        if (water != 0) tag.setByte(WATER, (byte) water);
        if (cubes != 0) tag.setByte(CUBES, (byte) cubes);
        if (cut != 0) tag.setByte(CUT, (byte) cut);
        if (latch) tag.setBoolean(LATCH, true);
        return tag;
    }

    /**
     * Sets the position's MBO world data to the compound from {@link #save}; null or missing keys
     * clear it. Call after the block is placed. Server side.
     */
    public static void load(World world, int x, int y, int z, NBTTagCompound tag) {
        int water = tag == null ? 0 : tag.getByte(WATER) & 0xFF;
        int cubes = tag == null ? 0 : tag.getByte(CUBES) & 0xFF;
        apply(world, x, y, z, water, cubes);
        Connections.setCutMask(world, x, y, z, tag == null ? 0 : tag.getByte(CUT) & 15);
        Connections.setLatched(world, x, y, z, tag != null && tag.getBoolean(LATCH));
    }

    /**
     * Copy of the compound turned clockwise (seen from above) by quarter turns, then mirrored
     * along X and/or Z. Null stays null.
     */
    public static NBTTagCompound transform(NBTTagCompound tag, int quarterTurns, boolean flipX, boolean flipZ) {
        if (tag == null) return null;
        NBTTagCompound out = (NBTTagCompound) tag.copy();
        if (tag.hasKey(WATER)) out.setByte(WATER, (byte) flipWaterMask(rotateWaterMask(tag.getByte(WATER) & 0xFF, quarterTurns), flipX, flipZ));
        if (tag.hasKey(CUBES)) out.setByte(CUBES, (byte) flipCubeMask(rotateCubeMask(tag.getByte(CUBES) & 0xFF, quarterTurns), flipX, flipZ));
        if (tag.hasKey(CUT)) out.setByte(CUT, (byte) flipCutMask(rotateCutMask(tag.getByte(CUT) & 15, quarterTurns), flipX, flipZ));
        return out;
    }

    /** Rotates a cut-connection mask (see {@link Connections}) clockwise: north -> east -> south -> west. */
    public static int rotateCutMask(int mask, int quarterTurns) {
        for (int t = 0; t < (quarterTurns & 3); t++) {
            int next = 0;
            if ((mask & Connections.NORTH) != 0) next |= Connections.EAST;
            if ((mask & Connections.EAST) != 0) next |= Connections.SOUTH;
            if ((mask & Connections.SOUTH) != 0) next |= Connections.WEST;
            if ((mask & Connections.WEST) != 0) next |= Connections.NORTH;
            mask = next;
        }
        return mask & 15;
    }

    public static int flipCutMask(int mask, boolean flipX, boolean flipZ) {
        int out = mask & 15;
        if (flipX) out = out & ~(Connections.WEST | Connections.EAST)
                | ((mask & Connections.WEST) != 0 ? Connections.EAST : 0) | ((mask & Connections.EAST) != 0 ? Connections.WEST : 0);
        int base = out;
        if (flipZ) out = base & ~(Connections.NORTH | Connections.SOUTH)
                | ((base & Connections.NORTH) != 0 ? Connections.SOUTH : 0) | ((base & Connections.SOUTH) != 0 ? Connections.NORTH : 0);
        return out;
    }

    /** Mirrors the side bits of a waterlog mask along X (-X/+X) and/or Z (-Z/+Z). */
    public static int flipWaterMask(int mask, boolean flipX, boolean flipZ) {
        int out = mask;
        if (flipX) out = out & ~3 | (mask & 1) << 1 | (mask & 2) >> 1;
        int base = out;
        if (flipZ) out = base & ~48 | (base & 16) << 1 | (base & 32) >> 1;
        return out & 0xFF;
    }

    /**
     * Sets the world data at the position to these values; call after the block is placed.
     * Zeros clear old records.
     */
    public static void apply(World world, int x, int y, int z, int waterlogMask, int cubeMask) {
        Block block = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        boolean multiCube = BlockQuarterColumn.isCube(block) && (meta & 8) != 0;
        QuarterCubeData.set(world, x, y, z, multiCube ? cubeMask & 0xFF : 0);
        Waterlogging.setMask(world, x, y, z, waterlogMask);
    }

    /** Clears all MBO world data at the position (e.g. after removing the block). */
    public static void clear(World world, int x, int y, int z) {
        load(world, x, y, z, null);
    }

    /** Rotates a cube mask clockwise (seen from above) by quarter turns. */
    public static int rotateCubeMask(int mask, int quarterTurns) {
        int turns = quarterTurns & 3;
        for (int t = 0; t < turns; t++) {
            int next = 0;
            for (int bit = 0; bit < 8; bit++) {
                if ((mask & 1 << bit) == 0) continue;
                int cx = bit & 1, cz = bit >> 1 & 1, cy = bit >> 2 & 1;
                int nx = 1 - cz, nz = cx; // (x, z) -> (1 - z, x): clockwise
                next |= 1 << (nx | nz << 1 | cy << 2);
            }
            mask = next;
        }
        return mask & 0xFF;
    }

    /** Mirrors a cube mask along X (flipX) and/or Z (flipZ). */
    public static int flipCubeMask(int mask, boolean flipX, boolean flipZ) {
        int next = 0;
        for (int bit = 0; bit < 8; bit++) {
            if ((mask & 1 << bit) == 0) continue;
            int cx = bit & 1, cz = bit >> 1 & 1, cy = bit >> 2 & 1;
            if (flipX) cx = 1 - cx;
            if (flipZ) cz = 1 - cz;
            next |= 1 << (cx | cz << 1 | cy << 2);
        }
        return next;
    }

    /** Rotates the side bits of a waterlog mask clockwise by quarter turns (-X -> -Z -> +X -> +Z). */
    public static int rotateWaterMask(int mask, int quarterTurns) {
        int turns = quarterTurns & 3;
        for (int t = 0; t < turns; t++) {
            int west = mask & 1, east = mask & 2, north = mask & 16, south = mask & 32;
            mask &= ~(1 | 2 | 16 | 32);
            // west(-X) -> north(-Z), north -> east(+X), east -> south(+Z), south -> west
            if (west != 0) mask |= 16;
            if (north != 0) mask |= 2;
            if (east != 0) mask |= 32;
            if (south != 0) mask |= 1;
        }
        return mask & 0xFF;
    }
}
