package ru.givler.mbo.client.gui;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.util.MathHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Confined to the loading screen. Do not run gameplay callbacks or play sounds here. */
final class EntryClientWarmup {
    private static final Logger LOG = LogManager.getLogger("MBO");
    private boolean footstepsAttempted, unavailable;
    private Field scene, surface;
    private Method scan;
    private int steps;
    private long nanos, last;

    boolean prepareFootsteps() {
        if (footstepsAttempted) return false;
        footstepsAttempted = true;
        long start = ru.givler.mbo.core.EntryDiagnostics.ENABLED ? System.nanoTime() : 0;
        try {
            Class<?> type = Class.forName("org.blockartistry.mod.DynSurround.client.footsteps.Footsteps",
                    false, EntryClientWarmup.class.getClassLoader());
            Object handler = type.getField("INSTANCE").get(null);
            if (handler == null) return false;
            Field first = type.getDeclaredField("isFirstTime");
            first.setAccessible(true);
            if (!first.getBoolean(handler)) return false;
            type.getMethod("reloadEverything").invoke(handler);
            // Only suppress the normal first-tick reload after all maps were successfully built.
            first.setBoolean(handler, false);
            if (ru.givler.mbo.core.EntryDiagnostics.ENABLED) LOG.info("Entry Footsteps: maps and acoustics loaded in {} ms", (System.nanoTime() - start) / 1000000);
            return true;
        } catch (ClassNotFoundException absent) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            LOG.warn("Footsteps will initialize on its regular tick", failure);
            return false;
        }
    }

    void waves(Object proxy, double x, double z) {
        if (unavailable || steps >= 48) return;
        long now = System.nanoTime();
        if (last != 0 && now - last < 45_000_000L) return;
        last = now;
        try {
            if (scene == null) {
                scene = proxy.getClass().getDeclaredField("scene");
                scene.setAccessible(true);
                surface = scene.getType().getField("surface");
                scan = surface.getType().getMethod("tick", int.class, int.class);
            }
            Object active = scene.get(proxy);
            if (active == null) return;
            // Wavify owns the snapshots and workers. Never invoke WaveScene.tick or consume world RNG.
            scan.invoke(surface.get(active), MathHelper.floor_double(x), MathHelper.floor_double(z));
            steps++;
            if (ru.givler.mbo.core.EntryDiagnostics.ENABLED) nanos += System.nanoTime() - now;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            unavailable = true;
            LOG.warn("Skipping Wavify surface prefetch", failure);
        }
    }

    void report() {
        LOG.info("Entry Wavify: surface steps={}, totalUs={}", steps, nanos / 1000);
    }
}
