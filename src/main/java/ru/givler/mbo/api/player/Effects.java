package ru.givler.mbo.api.player;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import ru.givler.mbo.potion.SyncedPotionEffects;

/** Applying MBO potion effects. The potions themselves: {@link ru.givler.mbo.api.content.MboPotions}. */
public final class Effects {
    private Effects() {}

    /**
     * Adds an effect and syncs it to watching clients (MBO effects such as Frost have visuals
     * other players must see). Server side.
     */
    public static void apply(EntityLivingBase target, PotionEffect effect) {
        SyncedPotionEffects.apply(target, effect);
    }
}
