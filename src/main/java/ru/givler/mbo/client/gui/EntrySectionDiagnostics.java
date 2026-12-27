package ru.givler.mbo.client.gui;

import java.lang.reflect.Method;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Snapshots only. No scheduling, renderer state changes or readiness decisions. */
final class EntrySectionDiagnostics {
    private static final Logger LOG = LogManager.getLogger("MBO");
    private static final int[] TIMES_MS = {0, 1500, 4000, 10000, 20000, 30000, 39000};
    private int next, written;
    private Method sectionAt;
    private boolean warned;
    private Class<?> sectionType;
    private Method submitted, built, disposed, ready, token, pendingUpdate;

    // Angelica 2.2.47 uses frame numbers, 2.2.55 uses build IDs. Both start at -1.
    private boolean resolveSection(Class<?> type) {
        if (type == sectionType) return submitted != null;
        sectionType = type;
        submitted = null;
        try {
            disposed = type.getMethod("isDisposed");
            ready = type.getMethod("isBuilt");
            token = type.getMethod("getBuildCancellationToken");
            pendingUpdate = type.getMethod("getPendingUpdate");
            try {
                built = type.getMethod("getLastBuiltId");
                submitted = type.getMethod("getLastSubmittedId");
            } catch (NoSuchMethodException older) {
                built = type.getMethod("getLastBuiltFrame");
                submitted = type.getMethod("getLastSubmittedFrame");
            }
            return true;
        } catch (NoSuchMethodException unavailable) {
            LOG.warn("Unsupported entry section API for {}", type.getName(), unavailable);
            return false;
        }
    }

    boolean sample(long now, long received) {
        if (next == TIMES_MS.length || now - received < TIMES_MS[next] * 1_000_000L) return false;
        do { next++; } while (next < TIMES_MS.length && now - received >= TIMES_MS[next] * 1_000_000L);
        written = 0;
        return true;
    }

    private static Object value(Object target, String method) {
        try {
            Method getter = target.getClass().getMethod(method);
            return getter.invoke(target);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            return "?";
        }
    }

    private static Method findSection(Class<?> type) throws NoSuchMethodException {
        for (; type != null; type = type.getSuperclass()) {
            try {
                Method method = type.getDeclaredMethod("getRenderSection", int.class, int.class, int.class);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException inherited) {
                // Continue up to the Celeritas base implementation.
            }
        }
        throw new NoSuchMethodException("getRenderSection");
    }

    boolean workersIdle(Object manager) {
        Object builder = value(manager, "getBuilder");
        return Integer.valueOf(0).equals(value(builder, "getBusyThreadCount"))
                && Integer.valueOf(0).equals(value(builder, "getScheduledJobCount"));
    }

    Object unsubmitted(Object manager, int x, int y, int z) {
        try {
            if (sectionAt == null) sectionAt = findSection(manager.getClass());
            Object section = sectionAt.invoke(manager, x, y, z);
            if (section == null || !resolveSection(section.getClass()) || (Boolean) disposed.invoke(section)
                    || (Boolean) ready.invoke(section) || (Integer) submitted.invoke(section) != -1
                    || (Integer) built.invoke(section) != -1 || token.invoke(section) != null) return null;
            Object pending = pendingUpdate.invoke(section);
            return pending instanceof Enum && "INITIAL_BUILD".equals(((Enum<?>) pending).name()) ? section : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            if (!warned) LOG.warn("Cannot check unscheduled entry sections", unavailable);
            warned = true;
            return null;
        }
    }

    void missing(Object manager, WorldClient world, int x, int y, int z) {
        if (written >= 64) return;
        written++;
        try {
            if (sectionAt == null) sectionAt = findSection(manager.getClass());
            Object section = sectionAt.invoke(manager, x, y, z);
            Object empty = manager.getClass().getMethod("isSectionVisuallyEmpty", int.class, int.class, int.class)
                    .invoke(manager, x, y, z);
            ExtendedBlockStorage[] storage = world.getChunkFromChunkCoords(x, z).getBlockStorageArray();
            String blocks = y < 0 || y >= storage.length ? "outside-vanilla"
                    : storage[y] == null ? "absent" : storage[y].isEmpty() ? "empty" : "occupied";
            String state = "absent";
            if (section != null) {
                Object token = value(section, "getBuildCancellationToken");
                String task = token == null ? "none" : token.getClass().getSimpleName()
                        + "/started=" + value(token, "isStarted") + "/cancelled=" + value(token, "isCancelled");
                boolean known = resolveSection(section.getClass());
                state = "id=" + System.identityHashCode(section) + " built=" + value(section, "isBuilt")
                        + " disposed=" + value(section, "isDisposed") + " pending=" + value(section, "getPendingUpdate")
                        + " submitted=" + (known ? submitted.invoke(section) : "?")
                        + " completed=" + (known ? built.invoke(section) : "?")
                        + " task=" + task;
            }
            LOG.info("Entry section #{} xyz={},{},{} visible=true ready=false visualEmpty={} storage={} section={} rebuilds={}",
                    next, x, y, z, empty, blocks, state, EntryRebuildTrace.describe(x, y, z));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            if (!warned) LOG.warn("Entry section inspection unavailable", error);
            warned = true;
        }
    }

    void report(Object manager, long elapsed, boolean empty, int visible, int missing) {
        Object builder = value(manager, "getBuilder");
        LOG.info("Entry sample #{} after transfer={} ms, visible={}, missing={}, logged={}, queueEmpty={}, jobs={}, busyThreads={}, nearbyRequests={}",
                next, elapsed / 1_000_000L, visible, missing, written, empty,
                value(builder, "getScheduledJobCount"), value(builder, "getBusyThreadCount"), EntryRebuildTrace.count());
    }
}
