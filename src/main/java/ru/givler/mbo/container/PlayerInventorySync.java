package ru.givler.mbo.container;

import net.minecraft.entity.player.EntityPlayer;

public final class PlayerInventorySync {
    private PlayerInventorySync() {}

    // Flush before 1.7.10 reconciles the held item with other slot packets suppressed.
    public static void afterBlockUse(EntityPlayer player) {
        player.inventory.markDirty();
        if (player.inventoryContainer != null) player.inventoryContainer.detectAndSendChanges();
        if (player.openContainer != null && player.openContainer != player.inventoryContainer)
            player.openContainer.detectAndSendChanges();
    }
}
