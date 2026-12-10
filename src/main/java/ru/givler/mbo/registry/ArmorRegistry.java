package ru.givler.mbo.registry;

import ru.givler.mbo.api.content.MboItems;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.item.ItemCustomArmor;
import ru.givler.mbo.item.fauna.ItemTurtleHelmet;

/** MBO armor. */
public final class ArmorRegistry {
    private ArmorRegistry() {}

    public static ItemArmor.ArmorMaterial RustyKnight, RustyMercenary, RustyWanderer, RustyWizard;
    static {
        RustyKnight = ItemCustomArmor.createArmorMaterial("RustyKnight", 8,
                new int[]{2, 4, 4, 2}, 10);
        RustyMercenary = ItemCustomArmor.createArmorMaterial("RustyMercenary", 8,
                new int[]{1, 4, 4, 1}, 10);
        RustyWanderer = ItemCustomArmor.createArmorMaterial("RustyWanderer", 8,
                new int[]{1, 3, 3, 1}, 10);
        RustyWizard = ItemCustomArmor.createArmorMaterial("RustyWizard", 8,
                new int[]{1, 2, 2, 1}, 10);
    }
    /** Pre-init: turtle helmet and armor sets. */
    public static void register() {
        MboItems.turtleHelmet = new ItemTurtleHelmet();
        GameRegistry.registerItem(MboItems.turtleHelmet, "turtle_helmet");
        MboItems.knightHelmet = armor("KnightHelmet", "knight_helmet", "knight", RustyKnight, 0, 0);
        MboItems.knightChest = armor("KnightChest", "knight_chest", "knight", RustyKnight, 0, 1);
        MboItems.knightLegs = armor("KnightLegs", "knight_legs", "knight", RustyKnight, 0, 2);
        MboItems.knightBoots = armor("KnightBoots", "knight_boots", "knight", RustyKnight, 0, 3);

        MboItems.mercenaryHelmet = armor("MercenaryHelmet", "mercenary_helmet", "mercenary", RustyMercenary, 0, 0);
        MboItems.mercenaryChest = armor("MercenaryChest", "mercenary_chest", "mercenary", RustyMercenary, 0, 1);
        MboItems.mercenaryLegs = armor("MercenaryLegs", "mercenary_legs", "mercenary", RustyMercenary, 0, 2);
        MboItems.mercenaryBoots = armor("MercenaryBoots", "mercenary_boots", "mercenary", RustyMercenary, 0, 3);

        MboItems.wandererHelmet = armor("WandererHelmet", "wanderer_helmet", "wanderer", RustyWanderer, 0, 0);
        MboItems.wandererChest = armor("WandererChest", "wanderer_chest", "wanderer", RustyWanderer, 0, 1);
        MboItems.wandererLegs = armor("WandererLegs", "wanderer_legs", "wanderer", RustyWanderer, 0, 2);
        MboItems.wandererBoots = armor("WandererBoots", "wanderer_boots", "wanderer", RustyWanderer, 0, 3);

        MboItems.pyromancerHelmet = armor("PyromancerHelmet", "pyromancer_helmet", "pyromancer", RustyWizard, 0, 0);
        MboItems.pyromancerChest = armor("PyromancerChest", "pyromancer_chest", "pyromancer", RustyWizard, 0, 1);
        MboItems.pyromancerLegs = armor("PyromancerLegs", "pyromancer_legs", "pyromancer", RustyWizard, 0, 2);
        MboItems.pyromancerBoots = armor("PyromancerBoots", "pyromancer_boots", "pyromancer", RustyWizard, 0, 3);

        MboItems.clericHelmet = armor("ClericHelmet", "cleric_helmet", "cleric", RustyWizard, 0, 0);
        MboItems.clericChest = armor("ClericChest", "cleric_chest", "cleric", RustyWizard, 0, 1);
        MboItems.clericLegs = armor("ClericLegs", "cleric_legs", "cleric", RustyWizard, 0, 2);
        MboItems.clericBoots = armor("ClericBoots", "cleric_boots", "cleric", RustyWizard, 0, 3);

        MboItems.wizardHelmet = armor("WizardHelmet", "wizard_helmet", "wizard", RustyWizard, 0, 0);
        MboItems.wizardChest = armor("WizardChest", "wizard_chest", "wizard", RustyWizard, 0, 1);
        MboItems.wizardLegs = armor("WizardLegs", "wizard_legs", "wizard", RustyWizard, 0, 2);
        MboItems.wizardBoots = armor("WizardBoots", "wizard_boots", "wizard", RustyWizard, 0, 3);
    }


    private static Item armor(String name, String texture, String set, ItemArmor.ArmorMaterial material,
                              int renderIndex, int slot) {
        ItemCustomArmor armor = new ItemCustomArmor(name, texture, set, material, renderIndex, slot);
        armor.register();
        return armor;
    }
}
