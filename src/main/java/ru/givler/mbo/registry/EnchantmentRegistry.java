package ru.givler.mbo.registry;

import ru.givler.mbo.api.content.MboEnchantments;

import net.minecraft.enchantment.Enchantment;
import ru.givler.mbo.enchantment.EnchantmentTimed;
import ru.givler.mbo.enchantment.EnchantmentWeaponImbuement;

/** Enchantments used internally by MBO spells. IDs are allocated from free vanilla slots. */
public final class EnchantmentRegistry {

  private EnchantmentRegistry() {}

  public static void register() {
    if (MboEnchantments.weaponImbuement != null) return;
    MboEnchantments.weaponImbuement = new EnchantmentWeaponImbuement(nextFreeId());
    MboEnchantments.bowImbuement = new EnchantmentTimed(nextFreeId(), "mbo.imbuement");
    MboEnchantments.flamingWeapon = new EnchantmentTimed(nextFreeId(), "mbo.flamingWeapon");
    MboEnchantments.freezingWeapon = new EnchantmentTimed(nextFreeId(), "mbo.freezingWeapon");
    MboEnchantments.attackSpeed = new ru.givler.mbo.enchantment.EnchantmentCombatStat(nextFreeId(), "mbo.attackSpeed");
    MboEnchantments.extendedReach = new ru.givler.mbo.enchantment.EnchantmentCombatStat(nextFreeId(), "mbo.extendedReach");
    Enchantment.addToBookList(MboEnchantments.attackSpeed);
    Enchantment.addToBookList(MboEnchantments.extendedReach);
    MboEnchantments.attackSlowness = new ru.givler.mbo.enchantment.EnchantmentCombatStat(nextFreeId(), "mbo.attackSlowness", true);
    MboEnchantments.shortReach = new ru.givler.mbo.enchantment.EnchantmentCombatStat(nextFreeId(), "mbo.shortReach", true);
    Enchantment.addToBookList(MboEnchantments.attackSlowness);
    Enchantment.addToBookList(MboEnchantments.shortReach);
  }

  private static int nextFreeId() {
    for (int id = Enchantment.enchantmentsList.length - 1; id >= 0; id--) {
      if (Enchantment.enchantmentsList[id] == null) return id;
    }
    throw new IllegalStateException("No free enchantment IDs remain for MBO magic");
  }

  public static boolean isTemporary(int id) {
    return idOf(MboEnchantments.weaponImbuement) == id || idOf(MboEnchantments.bowImbuement) == id
        || idOf(MboEnchantments.flamingWeapon) == id || idOf(MboEnchantments.freezingWeapon) == id;
  }

  private static int idOf(Enchantment enchantment) { return enchantment == null ? -1 : enchantment.effectId; }
}
