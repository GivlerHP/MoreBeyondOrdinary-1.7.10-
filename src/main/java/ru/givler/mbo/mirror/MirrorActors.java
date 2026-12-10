package ru.givler.mbo.mirror;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import ru.givler.mbo.movingplatform.EntityMovingPlatform;
import net.minecraft.entity.passive.EntityAmbientCreature;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;

public final class MirrorActors {
    private MirrorActors() {}

    private static final ClassValue<Boolean> MODDED_NPC = new ClassValue<Boolean>() {
        @Override protected Boolean computeValue(Class<?> type) {
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                if ("noppes.npcs.entity.EntityNPCInterface".equals(current.getName())
                    || "com.goodbird.npcgecko.entity.EntityCustomModel".equals(current.getName())) return true;
            }
            return false;
        }
    };

    /** Class -> reflect or not, set by other mods through api.render.Mirrors. Checked up the hierarchy. */
    private static final java.util.Map<Class<?>, Boolean> OVERRIDES =
        new java.util.concurrent.ConcurrentHashMap<Class<?>, Boolean>();
    private static volatile ClassValue<Boolean> overrideCache = newCache();

    private static ClassValue<Boolean> newCache() {
        return new ClassValue<Boolean>() {
            @Override protected Boolean computeValue(Class<?> type) {
                for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                    Boolean value = OVERRIDES.get(current);
                    if (value != null) return value;
                }
                return null;
            }
        };
    }

    /** @param reflect true always reflect, false never, null remove the override. */
    public static void setOverride(Class<? extends Entity> type, Boolean reflect) {
        if (reflect == null) OVERRIDES.remove(type); else OVERRIDES.put(type, reflect);
        overrideCache = newCache();
    }

    private static Boolean override(Entity entity) {
        return OVERRIDES.isEmpty() ? null : overrideCache.get(entity.getClass());
    }

    /** Kinds shown in silver mirror scenes (with overrides). */
    public static boolean reflectsInScene(EntityLivingBase entity) {
        Boolean value = override(entity);
        return value != null ? value.booleanValue() : isVisibleKind(entity);
    }

    public static boolean supportsLocalReflection(Entity entity) {
        Boolean value = override(entity);
        if (value != null && !value.booleanValue()) return false;
        if (entity instanceof EntityMovingPlatform) {
            return ((EntityMovingPlatform) entity).shouldRenderMovingBlocks();
        }
        if (value != null) return true;
        return entity instanceof EntityLivingBase
            && (isVisibleKind((EntityLivingBase) entity) || MODDED_NPC.get(entity.getClass()));
    }

    public static boolean isVisibleKind(EntityLivingBase entity) {
        return entity instanceof EntityPlayer || entity instanceof EntityAnimal
            || entity instanceof EntityWaterMob || entity instanceof EntityAmbientCreature;
    }
}
