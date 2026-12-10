package ru.givler.mbo.api.event;

import cpw.mods.fml.common.eventhandler.Event;
import net.minecraft.entity.player.EntityPlayer;

/** A player entered or left MBO spectator mode (server, after the state change). */
public class SpectatorEvent extends Event {
    public final EntityPlayer player;
    public final boolean active;

    public SpectatorEvent(EntityPlayer player, boolean active) {
        this.player = player;
        this.active = active;
    }
}
