package ru.givler.mbo.api.player;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import ru.givler.mbo.spectator.SpectatorManager;

/**
 * MBO spectator mode (F3 + F4 switcher / command). A spectator keeps their game mode, flies
 * through blocks and should be ignored by gameplay: no stamina, no targeting, no triggers,
 * no pickup, no protection checks. Other mods should test {@link #isSpectator} where they
 * would test creative mode or {@code noClip}.
 */
public final class Spectators {
    private Spectators() {}

    /** Whether the player is in MBO spectator mode. Works on both sides. */
    public static boolean isSpectator(EntityPlayer player) {
        return player != null && SpectatorManager.isSpectator(player);
    }

    /** Same check for any entity: false for non-players. */
    public static boolean isSpectator(Entity entity) {
        return entity instanceof EntityPlayer && isSpectator((EntityPlayer) entity);
    }
}
