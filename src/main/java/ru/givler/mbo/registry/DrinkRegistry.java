package ru.givler.mbo.registry;

import ru.givler.mbo.api.content.MboItems;

import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import ru.givler.mbo.item.ItemDrink;

public final class DrinkRegistry {
  private DrinkRegistry() {}


  /** Pre-init. The drink registers itself in the ItemDrink constructor. */
  public static void register() {
    MboItems.drinkWine =
        new ItemDrink("DrinkWine", "drink/drink_wine")
            .addPotionEffect(Potion.regeneration.id, 120, 0)
            .addPotionEffect(Potion.weakness.id, 400, 0)
            .addPotionEffect(Potion.confusion.id, 400, 1);
    MboItems.drinkAle =
        new ItemDrink("DrinkAle", "drink/drink_ale")
            .addPotionEffect(Potion.digSpeed.id, 300, 0)
            .addPotionEffect(Potion.confusion.id, 500, 0);
    MboItems.drinkMead =
        new ItemDrink("DrinkMead", "drink/drink_mead")
            .addPotionEffect(Potion.resistance.id, 260, 0)
            .addPotionEffect(Potion.moveSlowdown.id, 500, 0)
            .addPotionEffect(Potion.hunger.id, 300, 1);
    MboItems.drinkCider =
        new ItemDrink("DrinkCider", "drink/drink_cider")
            .addPotionEffect(Potion.moveSpeed.id, 300, 0)
            .addPotionEffect(Potion.moveSlowdown.id, 80, 1)
            .addPotionEffect(Potion.confusion.id, 400, 0);
    MboItems.drinkBarrelBeer =
        new ItemDrink("DrinkBarrelBeer", "drink/drink_barrel_beer")
            .addPotionEffect(Potion.damageBoost.id, 100, 0)
            .addPotionEffect(Potion.blindness.id, 400, 1)
            .addPotionEffect(Potion.confusion.id, 400, 1)
            .addPotionEffect(Potion.hunger.id, 300, 1);
    MboItems.drinkBrandy =
        new ItemDrink("DrinkBrandy", "drink/drink_brandy")
            .addPotionEffect(Potion.field_76444_x.id, 300, 0)
            .addPotionEffect(Potion.moveSlowdown.id, 500, 0)
            .addPotionEffect(Potion.confusion.id, 500, 0);
    MboItems.drinkMulledWine =
        new ItemDrink("DrinkMulledWine", "drink/drink_mulled_wine")
            .addPotionEffect(Potion.jump.id, 300, 1)
            .addPotionEffect(Potion.fireResistance.id, 60, 0)
            .addPotionEffect(Potion.confusion.id, 500, 0);
    MboItems.drinkTincure =
        new ItemDrink("DrinkTincure", "drink/drink_tincture")
            .addPotionEffect(Potion.regeneration.id, 120, 0)
            .addPotionEffect(Potion.weakness.id, 400, 0)
            .addPotionEffect(Potion.blindness.id, 200, 0);
    MboItems.drinkBreathWyvern =
        new ItemDrink("DrinkBreathWyvern", "drink/drink_breath_wyvern")
            .addPotionEffect(Potion.fireResistance.id, 200, 0)
            .addPotionEffect(Potion.weakness.id, 400, 1)
            .addPotionEffect(Potion.blindness.id, 200, 0);
    MboItems.drinkBeer =
        new ItemDrink("DrinkBeer", "drink/drink_beer")
            .addPotionEffect(Potion.nightVision.id, 300, 1)
            .addPotionEffect(Potion.moveSlowdown.id, 400, 0)
            .addPotionEffect(Potion.confusion.id, 400, 1);
  }
}
