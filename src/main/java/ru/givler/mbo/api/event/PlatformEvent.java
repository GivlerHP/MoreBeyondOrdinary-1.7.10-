package ru.givler.mbo.api.event;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;
import net.minecraft.entity.Entity;

/**
 * Moving platform events (server). {@code platform} is the platform entity, used with
 * {@link ru.givler.mbo.api.platform.MovingPlatforms}. Endpoints: A (home) and B.
 */
public abstract class PlatformEvent extends Event {
    public final Entity platform;
    /** Trip target: true for point B, false for point A. */
    public final boolean toB;

    protected PlatformEvent(Entity platform, boolean toB) {
        this.platform = platform;
        this.toB = toB;
    }

    /**
     * The platform is ready to depart (route is clear, blocks are still placed). Cancelling keeps it
     * in place; in automatic modes the attempt repeats on the next waiting cycle.
     */
    @Cancelable
    public static class Depart extends PlatformEvent {
        public Depart(Entity platform, boolean toB) { super(platform, toB); }
    }

    /** The platform reached an endpoint; blocks are placed in the same tick. */
    public static class Arrive extends PlatformEvent {
        public Arrive(Entity platform, boolean toB) { super(platform, toB); }
    }
}
