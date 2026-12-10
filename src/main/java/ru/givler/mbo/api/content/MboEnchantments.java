package ru.givler.mbo.api.content;

import net.minecraft.enchantment.Enchantment;

/**
 * Enchantments of MoreBeyondOrdinary. Created in MBO pre-init on free ids, so the id can differ
 * between modpack builds: compare the objects or the {@code effectId} of these fields.
 */
public final class MboEnchantments {
    private MboEnchantments() {}

    // Temporary (applied by spells and then removed)
    public static Enchantment weaponImbuement, bowImbuement, flamingWeapon, freezingWeapon;

    // Combat stats: positive ones and curses
    public static Enchantment attackSpeed, extendedReach, attackSlowness, shortReach;
}
