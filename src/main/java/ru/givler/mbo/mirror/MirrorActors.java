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

    public static boolean supportsLocalReflection(Entity entity) {
        if (entity instanceof EntityMovingPlatform) {
            return ((EntityMovingPlatform) entity).shouldRenderMovingBlocks();
        }
        return entity instanceof EntityLivingBase
            && (isVisibleKind((EntityLivingBase) entity) || MODDED_NPC.get(entity.getClass()));
    }

    public static boolean isVisibleKind(EntityLivingBase entity) {
        return entity instanceof EntityPlayer || entity instanceof EntityAnimal
            || entity instanceof EntityWaterMob || entity instanceof EntityAmbientCreature;
    }
}
