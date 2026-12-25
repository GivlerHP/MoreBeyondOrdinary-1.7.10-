package ru.givler.mbo.block;

import java.util.Random;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.integration.minefantasy2.MineFantasyCompat;

/** One find per sediment block. Keep the original coastal pattern sets exclusive. */
final class ArchaeologyLoot {
    private static final int[] WARM = {0, 20, 22};
    private static final int[] COLD = {3, 7, 15, 16};

    private ArchaeologyLoot() {}

    static ItemStack roll(Random random, boolean warm) {
        int roll = random.nextInt(100);
        if (roll < 25) {
            int[] patterns = warm ? WARM : COLD;
            return new ItemStack(MboItems.potterySherds[patterns[random.nextInt(patterns.length)]]);
        }
        if (roll < 40) return new ItemStack(warm ? MboItems.prismarineCrystal : MboItems.prismarineShard);
        if (roll < 50) return new ItemStack(warm ? MboItems.prismarineShard : MboItems.prismarineCrystal);
        if (roll < 56) return new ItemStack(MboItems.nautilusShell);
        if (roll < 60) return new ItemStack(MboItems.turtleScute);
        if (roll < 70) return new ItemStack(warm ? Items.gold_nugget : Items.iron_ingot);
        if (roll < 76) return new ItemStack(Items.emerald);
        if (roll < 98) {
            if (MineFantasyCompat.isLoaded()) return Metals.find(roll, warm);
            return new ItemStack(roll < 90 ? MboItems.copperIngot : Items.gold_ingot);
        }
        ItemStack tool = MineFantasyCompat.isLoaded() ? Metals.weapon(warm)
                : new ItemStack(warm ? Items.iron_sword : Items.iron_axe);
        tool.setItemDamage(tool.getMaxDamage() * (35 + random.nextInt(31)) / 100);
        return tool;
    }

    private static final class Metals {
        static ItemStack find(int roll, boolean warm) {
            if (roll >= 95) return new ItemStack(minefantasy.mf2.item.list.ComponentListMF.bronze_gears);
            String metal = roll < 88 ? (warm ? "copper" : "tin") : roll < 93 ? "bronze" : "silver";
            return minefantasy.mf2.item.list.ComponentListMF.ingot(metal);
        }

        static ItemStack weapon(boolean warm) {
            return warm ? minefantasy.mf2.item.list.CustomToolListMF.standard_dagger.construct("Bronze", "OakWood")
                    : minefantasy.mf2.item.list.CustomToolListMF.standard_spear.construct("Copper", "OakWood");
        }
    }
}
