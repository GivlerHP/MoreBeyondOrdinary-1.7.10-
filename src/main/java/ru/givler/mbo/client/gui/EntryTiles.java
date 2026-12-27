package ru.givler.mbo.client.gui;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;

/** Limit first-time TESR work only under the opaque local loading screen. */
public final class EntryTiles {
    private static EntryTiles active;
    private final Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
    private final Set<Class<?>> types = Collections.newSetFromMap(new IdentityHashMap<Class<?>, Boolean>());
    private int left, frames, deferred;
    private boolean newType, held;
    private long firstBatch;

    static void begin() { active = new EntryTiles(); }
    static void end() {
        if (ru.givler.mbo.core.EntryDiagnostics.ENABLED && active != null) org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                "Entry TESR: admitted={}, classes={}, frames={}, deferred draws={}",
                active.seen.size(), active.types.size(), active.frames, active.deferred);
        active = null;
    }
    static void frameStart() {
        if (active != null) active.nextFrame();
    }
    public void nextFrame() {
        left = 12;
        newType = held = false;
        frames++;
    }
    public boolean admit(Object tile) {
        if (seen.contains(tile)) return true;
        boolean fresh = !types.contains(tile.getClass());
        if (left == 0 || (fresh && newType)) {
            held = true;
            deferred++;
            return false;
        }
        left--;
        newType |= fresh;
        types.add(tile.getClass());
        seen.add(tile);
        return true;
    }
    static boolean drained() { return active == null || !active.held; }

    public static void filter(List<TileEntity> frame) {
        EntryTiles state = active;
        if (state == null || frame.isEmpty() || !ClientEntryStaging.owns(Minecraft.getMinecraft().currentScreen)) return;
        long now = System.nanoTime();
        if (state.firstBatch == 0) state.firstBatch = now;
        if (now - state.firstBatch >= 5_000_000_000L) return;
        int write = 0;
        for (int i = 0; i < frame.size(); i++) {
            TileEntity tile = frame.get(i);
            if (state.admit(tile)) frame.set(write++, tile);
        }
        while (frame.size() > write) frame.remove(frame.size() - 1);
    }
}
