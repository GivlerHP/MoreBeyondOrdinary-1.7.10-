package ru.givler.mbo.integration.minefantasy2.client;

import mods.battlegear2.api.core.InventoryPlayerBattle;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.integration.minefantasy2.MineFantasyCompat;

public final class MineFantasyClientCompat {
    private MineFantasyClientCompat() {}

    public static void postInit() {
        if (MineFantasyCompat.isLoaded()) KnowledgePageRegistryMBO.registerPages();
    }

    public static void prepareMannequin(EntityPlayer player) {
        if (MineFantasyCompat.isLoaded()) MannequinInventory.prepare(player);
    }

    public static void setMannequinOffhand(EntityPlayer player, ItemStack stack) {
        if (MineFantasyCompat.isLoaded()) MannequinInventory.setOffhand(player, stack);
    }

    private static final class MannequinInventory {
        static void prepare(EntityPlayer player) {
            player.inventory = new InventoryPlayerBattle(player);
        }

        static void setOffhand(EntityPlayer player, ItemStack stack) {
            if (player.inventory instanceof InventoryPlayerBattle)
                player.inventory.setInventorySlotContents(InventoryPlayerBattle.OFFHAND_SLOT, stack);
        }
    }
}
