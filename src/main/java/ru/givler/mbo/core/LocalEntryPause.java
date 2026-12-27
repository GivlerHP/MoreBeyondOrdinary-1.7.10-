package ru.givler.mbo.core;

import cpw.mods.fml.relauncher.ReflectionHelper;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.NetworkSystem;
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
    private final List<NetworkManager> connections;
    private final long total, day;
    private final int ticks;
    private volatile boolean displayed;
    private volatile long renderedFrames;
    private long lastTransferFrame, lastTransfer;
    private boolean clientAdvanced;
    private final Thread loadingThread = Thread.currentThread();
    private volatile long firstPass;
    private long lastMarker;
    private net.minecraft.network.NetworkManager joined;
    private int retries;
    private Method terrain;
    private int passes;
    private final EntryServerWarmup warmup = new EntryServerWarmup();

    static void stageChunk(net.minecraft.world.chunk.Chunk chunk) {
        LocalEntryPause state = active;
        if (state != null && state.loadingThread == Thread.currentThread()) state.warmup.offer(chunk);
    }

    public static void rendered(IntegratedServer server) {
        LocalEntryPause state = active;
        if (state != null && state.owner.get() == server) state.renderedFrames++;
    }

    // Do not pile up the whole initial terrain behind the first Angelica frame.
    // Never wait on the client thread or block keepalives. Fall back if rendering stops.
    static boolean allowTransfer(long now) {
        LocalEntryPause state = active;
        if (state == null || state.loadingThread != Thread.currentThread()) return true;
        long frame = state.renderedFrames;
        if (state.lastTransfer != 0 && state.lastTransferFrame == frame
                && now - state.lastTransfer < 250_000_000L) return false;
        state.clientAdvanced = frame > state.lastTransferFrame;
        state.lastTransferFrame = frame;
        state.lastTransfer = now;
        return true;
    }

    static int transferBatch(int sent) {
        LocalEntryPause state = active;
        boolean advanced = state != null && state.loadingThread == Thread.currentThread() && state.clientAdvanced;
        return batchSize(sent, advanced);
    }

    static int batchSize(int sent, boolean advanced) {
        if (sent < 64) return advanced ? 12 : 8;
        return advanced ? 24 : 16;
    }

    private LocalEntryPause(IntegratedServer server) {
        owner = new WeakReference<>(server);
        connections = ReflectionHelper.getPrivateValue(NetworkSystem.class, server.func_147137_ag(),
                "networkManagers", "field_151272_f");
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
        EntryPopulation.begin();
        LOG.info("Local entry pause started");
    }

    public static boolean paused(IntegratedServer server) {
        LocalEntryPause state = active;
        return state != null && server != null && state.owner.get() == server && !state.displayed && !server.getPublic();
    }

    // Timer runs before runTick. During the private preview the server is
    // servicing packets only, so there are no simulation ticks to catch up on.
    static boolean previewing() {
        LocalEntryPause state = active;
        if (state == null || state.displayed) return false;
        IntegratedServer server = state.owner.get();
        return server != null && !server.getPublic();
    }

    static void completionSent(net.minecraft.network.NetworkManager network) {
        LocalEntryPause state = active;
        if (state != null && state.loadingThread == Thread.currentThread() && network.isLocalChannel()) {
            state.joined = network;
            state.lastMarker = System.nanoTime();
        }
    }

    public static void stopped(IntegratedServer server) {
        LocalEntryPause state = active;
        if (state != null && state.owner.get() == server) {
            active = null;
            EntryPopulation.end(state.loadingThread);
            WorldEntryStaging.cancelLocal(server);
        }
    }

    public static boolean expired(IntegratedServer server, long now) {
        LocalEntryPause state = active;
        return state != null && server != null && state.owner.get() == server && !state.displayed
                && !server.getPublic() && state.firstPass != 0 && now - state.firstPass > 150_000_000_000L;
    }

    public static void displayed(IntegratedServer server) {
        LocalEntryPause state = active;
        if (state != null && server != null && state.owner.get() == server) state.displayed = true;
    }

    // 1.7.10 registers the local manager before channelActive assigns its channel.
    // networkTick would remove it as disconnected. Use the same lock as vanilla
    // so a new manager cannot be published between the check and the tick.
    static void tickConnections(NetworkSystem network, List<NetworkManager> managers) {
        synchronized (managers) {
            for (NetworkManager manager : managers) {
                if (manager.channel() == null) return;
            }
            network.networkTick();
        }
    }

    // Called at the head of IntegratedServer.tick, before MinecraftServer.tick and both Forge tick buses.
    public static boolean service(IntegratedServer server) {
        LocalEntryPause state = active;
        if (state == null || state.owner.get() != server) return false;
        if (!server.isServerRunning()) {
            stopped(server);
            return true;
        }
        if (state.displayed || server.getPublic()) {
            active = null;
            EntryPopulation.end(state.loadingThread);
            state.warmup.report();
            WorldServer world = server.worldServerForDimension(0);
            LOG.info("Local entry pause ended: service passes={}, server ticks={}, world ticks={}, day delta={}",
                    state.passes, server.getTickCounter() - state.ticks,
                    world.getTotalWorldTime() - state.total, world.getWorldTime() - state.day);
            return false;
        }
        long start = System.nanoTime();
        if (state.passes++ == 0) {
            state.firstPass = start;
            int distance = WorldEntryPreparation.viewRadius();
            if (distance >= 2 && server.getConfigurationManager().getViewDistance() != distance)
                server.getConfigurationManager().func_152611_a(distance);
        }
        ChunkIOExecutor.tick();
        tickConnections(server.func_147137_ag(), state.connections);
        WorldEntryStaging.serviceEntries(start);
        if (!state.displayed && state.joined == null && System.nanoTime() - start < 35_000_000L)
            state.warmup.step();
        // A lost completion notification must not advance the world behind a stuck screen.
        // Repeating the marker is idempotent: only the current entry screen accepts it.
        if (state.joined != null && state.joined.isChannelOpen() && !state.displayed
                && start - state.lastMarker >= 5_000_000_000L && state.retries < 3) {
            state.lastMarker = start;
            state.retries++;
            WorldEntryStaging.sendCompletion(state.joined);
            LOG.warn("Retrying local entry completion, attempt {}", state.retries);
        }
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
