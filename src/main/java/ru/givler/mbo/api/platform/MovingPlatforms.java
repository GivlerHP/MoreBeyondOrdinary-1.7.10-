package ru.givler.mbo.api.platform;

import net.minecraft.entity.Entity;
import ru.givler.mbo.movingplatform.EntityMovingPlatform;
import ru.givler.mbo.movingplatform.MovingPlatformTickHandler;

/**
 * MBO moving platforms. A platform is an entity; its blocks are virtual while
 * moving and are placed into the world when it stops. Events: {@link ru.givler.mbo.api.event.PlatformEvent}.
 */
public final class MovingPlatforms {
    private MovingPlatforms() {}

    public static final int STOPPED_A = EntityMovingPlatform.STOPPED_A, MOVING_TO_B = EntityMovingPlatform.MOVING_TO_B,
            STOPPED_B = EntityMovingPlatform.STOPPED_B, MOVING_TO_A = EntityMovingPlatform.MOVING_TO_A;

    public static boolean isPlatform(Entity entity) {
        return entity instanceof EntityMovingPlatform;
    }

    /** The platform the entity stands on, or null. */
    public static Entity getCarrier(Entity entity) {
        return MovingPlatformTickHandler.carrierOf(entity);
    }

    public static boolean isOnPlatform(Entity entity) {
        return getCarrier(entity) != null;
    }

    /** The platform's offset over the last tick {dx, dy, dz}; zeros when stopped or not a platform. */
    public static double[] getVelocity(Entity platform) {
        if (!isPlatform(platform)) return new double[3];
        return new double[] {platform.posX - platform.prevPosX, platform.posY - platform.prevPosY,
                platform.posZ - platform.prevPosZ};
    }

    public static boolean isMoving(Entity platform) {
        return isPlatform(platform) && ((EntityMovingPlatform) platform).isMoving();
    }

    /** One of STOPPED_A, MOVING_TO_B, STOPPED_B, MOVING_TO_A; -1 if not a platform. */
    public static int getState(Entity platform) {
        return isPlatform(platform) ? ((EntityMovingPlatform) platform).getState() : -1;
    }

    /** Coordinates of point A {x, y, z}, or null. */
    public static int[] getEndpointA(Entity platform) {
        if (!isPlatform(platform)) return null;
        EntityMovingPlatform p = (EntityMovingPlatform) platform;
        return new int[] {p.getEndpointAX(), p.getEndpointAY(), p.getEndpointAZ()};
    }

    /** Coordinates of point B {x, y, z}, or null. */
    public static int[] getEndpointB(Entity platform) {
        if (!isPlatform(platform)) return null;
        EntityMovingPlatform p = (EntityMovingPlatform) platform;
        return new int[] {p.getEndpointBX(), p.getEndpointBY(), p.getEndpointBZ()};
    }

    /** Platform size in blocks {x, y, z}, or null. */
    public static int[] getSize(Entity platform) {
        if (!isPlatform(platform)) return null;
        EntityMovingPlatform p = (EntityMovingPlatform) platform;
        return new int[] {p.getSizeX(), p.getSizeY(), p.getSizeZ()};
    }

    /** Send to point B (true) or A (false). Server. false if busy, moving or not configured. */
    public static boolean send(Entity platform, boolean toB) {
        if (!isPlatform(platform) || platform.worldObj.isRemote) return false;
        return ((EntityMovingPlatform) platform).start(toB, null);
    }

    /** Reverse a moving platform or send a stopped one. Server. */
    public static boolean redirect(Entity platform, boolean toB) {
        if (!isPlatform(platform) || platform.worldObj.isRemote) return false;
        return ((EntityMovingPlatform) platform).redirect(toB);
    }
}
