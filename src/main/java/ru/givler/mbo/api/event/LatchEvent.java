package ru.givler.mbo.api.event;

import cpw.mods.fml.common.eventhandler.Cancelable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Trapdoor latch events. */
public final class LatchEvent {
    private LatchEvent() {}

    /** The latch state changed. */
    public static class Changed extends MboBlockEvent {
        public final boolean latched;

        public Changed(World world, int x, int y, int z, boolean latched) {
            super(world, x, y, z);
            this.latched = latched;
        }
    }

    /** A player toggles the latch with a wrench. Cancelling forbids the toggle. */
    @Cancelable
    public static class Toggle extends MboBlockEvent {
        public final EntityPlayer player;
        public final ItemStack tool;
        /** The state after the toggle. */
        public final boolean latch;

        public Toggle(World world, int x, int y, int z, EntityPlayer player, ItemStack tool, boolean latch) {
            super(world, x, y, z);
            this.player = player;
            this.tool = tool;
            this.latch = latch;
        }
    }
}
