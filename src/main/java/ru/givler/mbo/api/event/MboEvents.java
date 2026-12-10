package ru.givler.mbo.api.event;

import cpw.mods.fml.common.eventhandler.Event;
import net.minecraftforge.common.MinecraftForge;

/** Posting of MBO events. For the MBO implementation; other mods only need a Forge bus subscriber. */
public final class MboEvents {
    private MboEvents() {}

    /** @return true if the event was cancelled. */
    public static boolean post(Event event) {
        return MinecraftForge.EVENT_BUS.post(event);
    }
}
