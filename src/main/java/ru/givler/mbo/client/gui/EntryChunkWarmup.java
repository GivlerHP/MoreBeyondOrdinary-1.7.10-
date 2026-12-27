package ru.givler.mbo.client.gui;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import org.apache.logging.log4j.LogManager;

/** One staging screen owns these coordinates. Never retain section objects across frames. */
final class EntryChunkWarmup {
    private static final class Candidate {
        final int x, y, z, rank;
        Candidate(int x, int y, int z, int rank) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.rank = rank;
        }
    }

    private final ArrayList<Candidate> candidates = new ArrayList<>();
    private Object manager;
    private Method shadow;
    private int cursor, hidden, hiddenMissing, occupied, missing, offers, passes, peakQueue, noBudget, wakeups;
    private long lastReport, waiting;
    private boolean firstCheck;
    private int spare, refills, contested;
    private boolean disabled = Boolean.getBoolean("mbo.disableEntryWarmup");

    void begin(Object current) {
        if (current != manager) shadow = null;
        manager = current;
        cursor = hidden = hiddenMissing = occupied = missing = 0;
        candidates.clear();
    }

    void observe(int x, int y, int z, boolean visible, boolean built, int ring, int dy) {
        occupied++;
        if (!visible) hidden++;
        if (built) return;
        missing++;
        if (!visible) hiddenMissing++;
        if (!disabled) candidates.add(new Candidate(x, y, z, (visible ? 0 : 32) + ring * 3 + dy));
    }

    boolean hasWork(Object current) {
        if (disabled || current != manager || cursor >= candidates.size()) return false;
        try {
            if (shadow == null) shadow = current.getClass().getMethod("isInShadowPass");
            return !(Boolean) shadow.invoke(current);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            disabled = true;
            LogManager.getLogger("MBO").warn("Entry warmup disabled for this renderer", unavailable);
            return false;
        }
    }

    boolean beginPass(boolean normal, Object current, boolean background) {
        firstCheck = hasWork(current);
        spare = firstCheck ? (background ? 1 : 3) : 0;
        if (!firstCheck) return normal;
        if (!normal) wakeups++;
        return true;
    }

    void pump(ArrayDeque<Object> jobs, Object current, EntrySectionDiagnostics diagnostics,
               boolean budget, boolean background) {
        if (jobs == null || current != manager || cursor >= candidates.size()) return;
        boolean first = firstCheck;
        if (first) {
            firstCheck = false;
            passes++;
            peakQueue = Math.max(peakQueue, jobs.size());
            if (!budget) { noBudget++; return; }
            if (background && !jobs.isEmpty() && (++contested & 3) != 0) return;
        } else {
            // Never preempt another visible job. Re-read the collector budget on every loop.
            if (spare == 0 || !jobs.isEmpty() || !budget) return;
            spare--;
        }
        if (cursor == 0) candidates.sort(Comparator.comparingInt(c -> c.rank));
        int limit = Math.min(cursor + 12, candidates.size());
        while (cursor < limit) {
            Candidate c = candidates.get(cursor++);
            Object section = diagnostics.unsubmitted(manager, c.x, c.y, c.z);
            if (section == null) continue;
            // One guaranteed slot. Alternate hidden work with normal visibility work under load.
            if (!background && c.rank >= 32 && !jobs.isEmpty() && (passes & 1) == 0) {
                cursor--;
                return;
            }
            if (jobs.peekFirst() == section) return;
            if (jobs.removeFirstOccurrence(section)) {
                jobs.addFirst(section);
                return;
            }
            jobs.addFirst(section);
            offers++;
            if (!first) refills++;
            return;
        }
    }

    int remaining() { return candidates.size(); }

    // Recheck just the original holes, never query world chunks after login.
    boolean refresh(Object current, Object renderer, Method built) throws ReflectiveOperationException {
        if (disabled || current != manager) return false;
        for (int i = candidates.size() - 1; i >= 0; i--) {
            Candidate c = candidates.get(i);
            if ((Boolean) built.invoke(renderer, c.x, c.y, c.z)) candidates.remove(i);
        }
        cursor = 0;
        return true;
    }

    void reportTail(String result) {
        if (!ru.givler.mbo.core.EntryDiagnostics.ENABLED) return;
        LogManager.getLogger("MBO").info("Entry background {} remaining={} offers={} noBudget={} wakeups={} refills={} contested={}",
                result, remaining(), offers, noBudget, wakeups, refills, contested);
    }

    boolean waitForNearby(long now) {
        if (disabled || missing == hiddenMissing || offers == 0) return false;
        if (waiting == 0) waiting = now;
        return now - waiting < 1_000_000_000L;
    }

    void snapshot(long now, long opened, int loaded, int total, int visible, int visibleMissing,
                  boolean ready, boolean done) {
        if (!ru.givler.mbo.core.EntryDiagnostics.ENABLED) return;
        if (!done && now - lastReport < 1_000_000_000L) return;
        lastReport = now;
        LogManager.getLogger("MBO").info(
                "Entry chunks {} +{}ms received={}/{} visibleMissing={}/{} occupiedMissing={}/{} hiddenMissing={}/{} offers={} passes={} peakQueue={} rebuildRequests={} ready={} disabled={} noBudget={} wakeups={}",
                done ? "exit" : "sample", (now - opened) / 1_000_000L, loaded, total, visibleMissing, visible,
                missing, occupied, hiddenMissing, hidden, offers, passes, peakQueue, EntryRebuildTrace.count(), ready, disabled, noBudget, wakeups);
    }
}
