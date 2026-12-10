package ru.givler.mbo.api.render;

import net.minecraft.entity.Entity;
import ru.givler.mbo.mirror.MirrorActors;

/**
 * MBO mirrors (regular ones reflect the surroundings, silver ones show the scene at the exit).
 * By default they reflect players, animals, water and ambient creatures, CustomNPCs NPCs and
 * moving platforms.
 */
public final class Mirrors {
    private Mirrors() {}

    /** Always reflect entities of this class and its subclasses. Call on both sides. */
    public static void allow(Class<? extends Entity> type) {
        MirrorActors.setOverride(type, Boolean.TRUE);
    }

    /** Never reflect (vampires, ghosts, technical entities). Call on both sides. */
    public static void deny(Class<? extends Entity> type) {
        MirrorActors.setOverride(type, Boolean.FALSE);
    }

    /** Restore the default behaviour. */
    public static void reset(Class<? extends Entity> type) {
        MirrorActors.setOverride(type, null);
    }

    public static boolean reflects(Entity entity) {
        return entity != null && MirrorActors.supportsLocalReflection(entity);
    }

    /**
     * Client: true while MBO renders the scene for a mirror. Skip your own post effects, overlays
     * and expensive renders in this pass.
     */
    public static boolean isRenderingReflection() {
        return ru.givler.mbo.client.render.MirrorRenderer.isRenderingReflection();
    }
}
