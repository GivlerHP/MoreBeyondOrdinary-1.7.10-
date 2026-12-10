package ru.givler.mbo.api.event;

import cpw.mods.fml.common.eventhandler.Cancelable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/** Lock events ({@link ru.givler.mbo.api.lock.Locks}). */
public final class LockEvent {
    private LockEvent() {}

    /**
     * A player has set all pins and is about to open the lock. Cancelling keeps the lock locked
     * (for example, to prevent theft in a claimed area).
     */
    @Cancelable
    public static class Pick extends MboBlockEvent {
        public final EntityPlayer player;
        public final String difficulty;

        public Pick(World world, int x, int y, int z, EntityPlayer player, String difficulty) {
            super(world, x, y, z);
            this.player = player;
            this.difficulty = difficulty;
        }
    }

    /** The lock was opened; {@code player} may be null if it was not opened by a player (API, command). */
    public static class Unlocked extends MboBlockEvent {
        public final EntityPlayer player;

        public Unlocked(World world, int x, int y, int z, EntityPlayer player) {
            super(world, x, y, z);
            this.player = player;
        }
    }

    /** The lockpick broke on a wrong pin, the lock was reset (new combination). */
    public static class PickBroken extends MboBlockEvent {
        public final EntityPlayer player;

        public PickBroken(World world, int x, int y, int z, EntityPlayer player) {
            super(world, x, y, z);
            this.player = player;
        }
    }
}
