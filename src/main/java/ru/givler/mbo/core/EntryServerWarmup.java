package ru.givler.mbo.core;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import net.minecraft.world.chunk.Chunk;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Server thread only. Reuse the normal read-only eligibility query on resident chunks. */
final class EntryServerWarmup {
    private static final Logger LOG = LogManager.getLogger("MBO");
    private static final String[] TYPES = {
        "net.mcft.copy.betterstorage.tile.crate.CratePileCollection",
        "net.mcft.copy.betterstorage.tile.crate.CratePileData",
        "noppes.npcs.NPCSpawning",
        "noppes.npcs.NPCSpawning$RuntimeChunkState"
    };
    private final ArrayDeque<Chunk> pending = new ArrayDeque<>();
    private Method eligibility;
    private boolean resolved;
    private int next, scans, eligible;
    private long nanos;

    void offer(Chunk chunk) {
        if ((!resolved || eligibility != null) && pending.size() < 1024) pending.addLast(chunk);
    }

    void step() {
        long start = System.nanoTime();
        if (next < TYPES.length) {
            String type = TYPES[next++];
            try {
                // No pile construction, save access, spawn checks or RNG calls.
                Class.forName(type, true, EntryServerWarmup.class.getClassLoader());
                if (EntryDiagnostics.ENABLED) LOG.info("Entry class {} initialized in {} us", type, (System.nanoTime() - start) / 1000);
            } catch (ClassNotFoundException absent) {
                // Optional mod or older version.
            } catch (LinkageError incompatible) {
                LOG.warn("Entry class initialization failed " + type, incompatible);
            }
            return;
        }
        if (pending.isEmpty()) return;
        try {
            if (!resolved) {
                resolved = true;
                eligibility = Class.forName("ru.givler.caveabyss.data.MinusOneLayer")
                        .getMethod("needsRandomTick", Chunk.class, int.class);
            }
            for (int i = 0; i < 16 && !pending.isEmpty(); i++) {
                Chunk chunk = pending.removeFirst();
                if (chunk.isChunkLoaded) {
                    for (int section = 0; section < 4; section++) {
                        Object result = eligibility.invoke(null, chunk, section);
                        if (EntryDiagnostics.ENABLED) {
                            if (Boolean.TRUE.equals(result)) eligible++;
                            scans++;
                        }
                    }
                }
                if (System.nanoTime() - start >= 2_000_000L) break;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            eligibility = null;
            pending.clear();
            if (!(failure instanceof ClassNotFoundException)) LOG.warn("Skipped negative section prefetch", failure);
        }
        if (EntryDiagnostics.ENABLED) nanos += System.nanoTime() - start;
    }

    void report() {
        if (EntryDiagnostics.ENABLED) LOG.info("Entry CaveAbyss: sections={}, random tick eligible={}, pending chunks={}, totalUs={}",
                scans, eligible, pending.size(), nanos / 1000);
        pending.clear();
    }
}
