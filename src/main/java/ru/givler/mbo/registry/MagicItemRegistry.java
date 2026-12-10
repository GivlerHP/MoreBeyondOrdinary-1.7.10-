package ru.givler.mbo.registry;

import ru.givler.mbo.magic.item.SpectralEffects;

import ru.givler.mbo.api.content.MboItems;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import ru.givler.mbo.item.magic.ItemSpectralAxe;
import ru.givler.mbo.item.magic.ItemSpectralBow;
import ru.givler.mbo.item.magic.ItemSpectralPickaxe;
import ru.givler.mbo.item.magic.ItemSpectralWeapon;
import ru.givler.mbo.item.magic.ItemSpellScroll;

/** Registers items owned by MBO's magic subsystem. */
public final class MagicItemRegistry {

  private MagicItemRegistry() {}

  /** Pre-init. */
  public static void register() {
    MboItems.spellScroll = new ItemSpellScroll();
    GameRegistry.registerItem(MboItems.spellScroll, "spell_scroll");
    MboItems.spectralSword = spectral(new ItemSpectralWeapon(Item.ToolMaterial.IRON, 600), "spectral_sword");
    MboItems.spectralPickaxe = spectral(new ItemSpectralPickaxe(Item.ToolMaterial.IRON, 600), "spectral_pickaxe");
    MboItems.flamingAxe = spectral(
        new ItemSpectralAxe(Item.ToolMaterial.IRON, 600, SpectralEffects.AXE_IGNITE), "flaming_axe");
    MboItems.frostAxe = spectral(
        new ItemSpectralAxe(Item.ToolMaterial.IRON, 600, SpectralEffects.FREEZE), "frost_axe");
    MboItems.spectralBow = new ItemSpectralBow(600, "mbo:magic/spectral_bow").setImpactEffect(SpectralEffects.NONE);
    MboItems.spectralBow.setUnlocalizedName("spectral_bow");
    MboItems.spectralBow.setCreativeTab(CreativeTabRegistry.tabMBOmagic);
    GameRegistry.registerItem(MboItems.spectralBow, "spectral_bow");
  }

  /** Spectral weapon: name, texture magic/name, magic tab, registration. */
  private static Item spectral(Item item, String name) {
    item.setUnlocalizedName(name).setTextureName("mbo:magic/" + name).setCreativeTab(CreativeTabRegistry.tabMBOmagic);
    GameRegistry.registerItem(item, name);
    return item;
  }
}
