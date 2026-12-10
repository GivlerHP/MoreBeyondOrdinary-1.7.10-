package ru.givler.mbo.api.lock;

import java.util.Random;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import ru.givler.mbo.lockable.ILockableTile;
import ru.givler.mbo.lockable.LockData;
import ru.givler.mbo.lockable.LockDifficulty;
import ru.givler.mbo.lockable.LockableAccess;

/**
 * Lockable chests, doors and trapdoors. A lock has a difficulty (pin count) and is picked with a
 * lockpick in a minigame; builders configure it with the admin key. Locks relock after a delay
 * once no player is near. The lock lives in the tile entity NBT, so it is copied with the block.
 *
 * <p>Protection mods, thieves' tools and quests should use this instead of MBO lock classes.
 */
public final class Locks {
    private Locks() {}

    /** Difficulty names, from {@link #getDifficulty}: NONE, EASY, NORMAL, HARD. */
    public static final String NONE = "NONE", EASY = "EASY", NORMAL = "NORMAL", HARD = "HARD";

    /** Whether the block at the position carries an MBO lock (locked or not). */
    public static boolean isLockable(World world, int x, int y, int z) {
        return LockableAccess.get(world, x, y, z) != null;
    }

    /** Whether the block at the position is currently locked. */
    public static boolean isLocked(World world, int x, int y, int z) {
        LockData lock = data(world, x, y, z);
        return lock != null && lock.isLocked();
    }

    /** Difficulty name (see constants), or null if the block has no lock. */
    public static String getDifficulty(World world, int x, int y, int z) {
        LockData lock = data(world, x, y, z);
        return lock == null ? null : lock.getDifficulty().name();
    }

    /** Pin count of the lock, 0 if none. */
    public static int getPinCount(World world, int x, int y, int z) {
        LockData lock = data(world, x, y, z);
        return lock == null ? 0 : lock.getDifficulty().pinCount;
    }

    /**
     * Sets the difficulty by name and locks (NONE removes the lock). Server side.
     * @return false if the block has no lock or the name is unknown
     */
    public static boolean setDifficulty(World world, int x, int y, int z, String difficulty) {
        ILockableTile tile = LockableAccess.get(world, x, y, z);
        if (tile == null || world.isRemote) return false;
        LockDifficulty value;
        try { value = LockDifficulty.valueOf(difficulty); } catch (IllegalArgumentException | NullPointerException e) { return false; }
        tile.getLockData().setDifficulty(value, world.rand);
        changed(tile);
        return true;
    }

    /** Unlocks (it relocks after its delay, as after picking). Server side. */
    public static boolean unlock(World world, int x, int y, int z, EntityPlayer by) {
        ILockableTile tile = LockableAccess.get(world, x, y, z);
        if (tile == null || world.isRemote || !tile.getLockData().isLocked()) return false;
        tile.getLockData().unlock();
        if (by != null) tile.onUnlocked(by);
        changed(tile);
        ru.givler.mbo.api.event.MboEvents.post(new ru.givler.mbo.api.event.LockEvent.Unlocked(world, x, y, z, by));
        return true;
    }

    /** Locks with fresh pins (no effect for difficulty NONE). Server side. */
    public static boolean lock(World world, int x, int y, int z) {
        ILockableTile tile = LockableAccess.get(world, x, y, z);
        if (tile == null || world.isRemote) return false;
        tile.getLockData().lock(world.rand == null ? new Random() : world.rand);
        changed(tile);
        return tile.getLockData().isLocked();
    }

    /** Whether the player holds a lockpick. */
    public static boolean holdsLockpick(EntityPlayer player) {
        return player != null && LockableAccess.hasLockpick(player);
    }

    /** Whether the player holds the admin key and may configure locks. */
    public static boolean holdsAdminKey(EntityPlayer player) {
        return player != null && LockableAccess.isAdminKey(player);
    }

    /** Opens the lockpicking minigame for the player at the lock. Server side. */
    public static boolean startLockpicking(EntityPlayer player, World world, int x, int y, int z) {
        return LockableAccess.openLockpicking(player, LockableAccess.get(world, x, y, z));
    }

    private static LockData data(World world, int x, int y, int z) {
        ILockableTile tile = world == null ? null : LockableAccess.get(world, x, y, z);
        return tile == null ? null : tile.getLockData();
    }

    private static void changed(ILockableTile tile) {
        TileEntity te = tile.asTileEntity();
        if (te == null || te.getWorldObj() == null) return;
        te.markDirty();
        te.getWorldObj().markBlockForUpdate(te.xCoord, te.yCoord, te.zCoord);
    }
}
