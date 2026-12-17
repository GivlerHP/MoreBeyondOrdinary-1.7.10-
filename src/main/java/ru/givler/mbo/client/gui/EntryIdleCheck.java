package ru.givler.mbo.client.gui;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Recognize unchanged initial builds which the renderer has not scheduled. */
public final class EntryIdleCheck {
    private final Set<Object> previous = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
    private final Set<Object> current = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
    private long since;
    private boolean confirmed;
    private int idleSamples, history;

    public void begin() { current.clear(); }
    public void observe(Object unsubmitted) {
        if (unsubmitted != null) current.add(unsubmitted);
    }

    public boolean accept(long now, int visible, int missing, boolean idle) {
        return accept(now, visible, missing, idle, false);
    }

    public boolean accept(long now, int visible, int missing, boolean idle, boolean smooth) {
        if (missing == 0 || current.size() != missing || visible <= missing || !previous.equals(current)) {
            previous.clear();
            previous.addAll(current);
            confirmed = false;
            since = now;
            idleSamples = history = 0;
        }
        if (missing == 0 || current.size() != missing || visible <= missing) return false;
        // Once idle was proven, unrelated distant jobs must not revoke readiness.
        // A changed identity, submission or disposal invalidates the proof above.
        if (confirmed && smooth) return true;
        history = ((history << 1) | (idle ? 1 : 0)) & 63;
        // Unrelated distant rebuilds can interrupt the idle streak. Require
        // unchanged, never-submitted nearby sections and two recent idle samples.
        if (smooth && now - since >= 1_500_000_000L && Integer.bitCount(history) >= 2) return confirmed = true;
        if (!idle) {
            idleSamples = 0;
            return false;
        }
        if (++idleSamples >= 3 && now - since >= 1_000_000_000L) {
            confirmed = true;
            return true;
        }
        return false;
    }
}
