package ru.givler.mbo.api.event;

import cpw.mods.fml.common.eventhandler.Cancelable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Events for cut fence/wall connections. Masks and sides use the format of
 * {@link ru.givler.mbo.api.world.Connections}.
 */
public final class ConnectionEvent {
    private ConnectionEvent() {}

    /** A block's cut mask changed (cut, restore, block break, paste). */
    public static class Changed extends MboBlockEvent {
        public final int oldMask, newMask;

        public Changed(World world, int x, int y, int z, int oldMask, int newMask) {
            super(world, x, y, z);
            this.oldMask = oldMask;
            this.newMask = newMask;
        }
    }

    /**
     * A player cuts or restores a connection with a saw. Cancelling forbids the action
     * (the saw is not damaged, no sound plays).
     */
    @Cancelable
    public static class SawUse extends MboBlockEvent {
        public final EntityPlayer player;
        public final ItemStack tool;
        /** Minecraft side: 2 north, 3 south, 4 west, 5 east. */
        public final int side;
        /** true to cut, false to restore. */
        public final boolean cut;

        public SawUse(World world, int x, int y, int z, EntityPlayer player, ItemStack tool, int side, boolean cut) {
            super(world, x, y, z);
            this.player = player;
            this.tool = tool;
            this.side = side;
            this.cut = cut;
        }
    }
}
