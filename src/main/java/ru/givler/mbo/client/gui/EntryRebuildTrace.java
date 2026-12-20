package ru.givler.mbo.client.gui;

import java.util.HashMap;
import java.util.Map;

/** Diagnostic only. The injected call is inert outside the staging interval. */
public final class EntryRebuildTrace {
    private static volatile EntryRebuildTrace active;
    private final int cx, cz;
    private final boolean detailed = Boolean.getBoolean("mbo.entryTrace");
    private final Map<Long, Requests> requests = new HashMap<>();
    private int samples, watchedSamples;
    private long total;

    private EntryRebuildTrace(int cx, int cz) { this.cx = cx; this.cz = cz; }
    static void begin(int x, int z) { active = new EntryRebuildTrace(x, z); }
    static void end() { active = null; }

    private static final class Requests {
        int count;
        boolean watched;
        String caller = "-";
    }

    private long key(int x, int y, int z) {
        return ((long)y << 8) | ((x - cx + 3) << 4) | (z - cz + 3);
    }

    public static void request(int x, int y, int z) {
        EntryRebuildTrace trace = active;
        if (trace == null || Math.abs(x - trace.cx) > 3 || Math.abs(z - trace.cz) > 3) return;
        trace.record(x, y, z);
    }

    private synchronized void record(int x, int y, int z) {
        total++;
        if (!detailed) return;
        Requests r = requests.computeIfAbsent(key(x, y, z), k -> new Requests());
        int n = ++r.count;
        if (r.watched && watchedSamples < 128) {
            r.watched = false;
            watchedSamples++;
        } else {
            if ((n != 2 && n != 32) || samples >= 128) return;
            samples++;
        }
        StringBuilder path = new StringBuilder();
        for (StackTraceElement frame : new Throwable().getStackTrace()) {
            String owner = frame.getClassName();
            if (owner.equals(EntryRebuildTrace.class.getName()) || owner.startsWith("org.embeddedt.")
                    || owner.startsWith("com.gtnewhorizons.angelica.")) continue;
            if (path.length() > 0) path.append(" <- ");
            path.append(owner).append('.').append(frame.getMethodName()).append(':').append(frame.getLineNumber());
            if (path.length() >= 300) break;
        }
        r.caller = path.toString();
    }

    static String describe(int x, int y, int z) {
        EntryRebuildTrace trace = active;
        if (trace == null) return "inactive";
        synchronized (trace) {
            Requests r = trace.requests.computeIfAbsent(trace.key(x, y, z), k -> new Requests());
            r.watched = true;
            return r.count + " sampledCaller=" + r.caller;
        }
    }

    static long count() {
        EntryRebuildTrace trace = active;
        if (trace == null) return 0;
        synchronized (trace) { return trace.total; }
    }
}
