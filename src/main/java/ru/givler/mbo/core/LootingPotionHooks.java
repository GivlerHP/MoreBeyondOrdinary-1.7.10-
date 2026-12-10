package ru.givler.mbo.core;

import ru.givler.mbo.api.content.MboPotions;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;

public final class LootingPotionHooks {
    private LootingPotionHooks() { }

    public static int addPotionLevel(int enchantmentLevel, EntityLivingBase entity) {
        if (entity == null || MboPotions.looting == null
                || !entity.isPotionActive(MboPotions.looting)) {
            return enchantmentLevel;
        }
        PotionEffect effect = entity.getActivePotionEffect(MboPotions.looting);
        return enchantmentLevel + effect.getAmplifier() + 1;
    }
}
