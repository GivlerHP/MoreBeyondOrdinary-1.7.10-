package ru.givler.mbo.core;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.chunkio.ChunkIOExecutor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Owned by one private integrated server. Never post simulation events from the loading loop. */
public final class LocalEntryPause {
    private static final Logger LOG = LogManager.getLogger("MBO");
    private static volatile LocalEntryPause active;
    private final WeakReference<IntegratedServer> owner;
    private final long total, day;
    private final int ticks;
    private volatile boolean displayed;
    private Method terrain;
    private int passes;

    private LocalEntryPause(IntegratedServer server) {
        owner = new WeakReference<>(server);
        WorldServer world = server.worldServerForDimension(0);
        total = world.getTotalWorldTime();
        day = world.getWorldTime();
        ticks = server.getTickCounter();
        try {
            terrain = Class.forName("com.seibel.distanthorizons.forge.ForgeServerProxy", false,
                    LocalEntryPause.class.getClassLoader()).getMethod("prepareLocalTerrain");
        } catch (ClassNotFoundException absent) {
            // Distant Horizons is optional.
        } catch (ReflectiveOperationException | LinkageError incompatible) {
            LOG.warn("No loading-time terrain service", incompatible);
        }
    }

    static void begin(IntegratedServer server) {
        if (server.getPublic()) return;
        active = new LocalEntryPause(server);
        LOG.info("Local entry pause started");
    }

    public static boolean paused(IntegratedServer server) {
        LocalEntryPause state = active;
        return state != null && server != null && state.owner.get() == server && !state.displayed && !server.getPublic();
    }

    public static void displayed(IntegratedServer server) {
        LocalEntryPause state = active;
        if (state != null && server != null && state.owner.get() == server) state.displayed = true;
    }

    // Called at the head of IntegratedServer.tick, before MinecraftServer.tick and both Forge tick buses.
    public static boolean service(IntegratedServer server) {
        LocalEntryPause state = active;
        if (state == null || state.owner.get() != server) return false;
        if (!server.isServerRunning()) {
            active = null;
            return true;
        }
        if (state.displayed || server.getPublic()) {
            active = null;
            WorldServer world = server.worldServerForDimension(0);
            LOG.info("Local entry pause ended: service passes={}, server ticks={}, world ticks={}, day delta={}",
                    state.passes, server.getTickCounter() - state.ticks,
                    world.getTotalWorldTime() - state.total, world.getWorldTime() - state.day);
            return false;
        }
        long start = System.nanoTime();
        if (state.passes++ == 0) {
            int distance = WorldEntryPreparation.viewRadius();
            if (distance >= 2 && server.getConfigurationManager().getViewDistance() != distance)
                server.getConfigurationManager().func_152611_a(distance);
        }
        ChunkIOExecutor.tick();
        server.func_147137_ag().networkTick();
        WorldEntryStaging.serviceEntries(start);
        if (state.terrain != null) {
            try {
                state.terrain.invoke(null);
            } catch (ReflectiveOperationException | LinkageError failure) {
                state.terrain = null;
                LOG.warn("Loading-time terrain service stopped", failure);
            }
        }
        return true;
    }
}
