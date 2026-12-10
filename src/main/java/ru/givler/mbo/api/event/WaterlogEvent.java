package ru.givler.mbo.api.event;

import net.minecraft.world.World;

/** Waterlogged data events. Masks use the {@link ru.givler.mbo.api.world.Waterlogging} format. */
public final class WaterlogEvent {
    private WaterlogEvent() {}

    /** A block's mask changed; {@code newMask == 0} means the block was drained. */
    public static class Changed extends MboBlockEvent {
        public final int oldMask, newMask;

        public Changed(World world, int x, int y, int z, int oldMask, int newMask) {
            super(world, x, y, z);
            this.oldMask = oldMask;
            this.newMask = newMask;
        }

        public boolean becameWaterlogged() { return oldMask == 0 && newMask != 0; }
        public boolean drained() { return oldMask != 0 && newMask == 0; }
    }
}
