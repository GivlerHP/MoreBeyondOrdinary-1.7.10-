package ru.givler.mbo.core;

import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.common.network.FMLIndexedMessageToMessageCodec;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleChannelHandlerWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.channel.ChannelHandler;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/** Only time synchronous handling on the joining client thread. */
public final class EntryPacketTimer {
    private static final boolean TRACE = EntryDiagnostics.ENABLED;
    private static volatile Thread owner;
    private static long deadline, start, total, slowest;
    private static int count;
    private static String packet, worst;

    private static final Map<String, long[]> groups = new HashMap<>();
    private static boolean batch = !Boolean.getBoolean("mbo.disableEntrySoundBatch");
    private static Method pending, flush;
    private static long soundStart, soundTime, soundMax, npcStart, npcTime, npcMax;
    private static int deferred, sounds, npcs;

    private static int neiWrites;
    private static long neiStart, neiTime;

    public static void configStart() {
        if (owner == Thread.currentThread() && start != 0 && "NEI".equals(packet)) neiStart = System.nanoTime();
    }

    public static void configEnd() {
        if (owner != Thread.currentThread() || neiStart == 0) return;
        neiTime += System.nanoTime() - neiStart;
        neiStart = 0;
        neiWrites++;
    }

    public static boolean defer(Class<?> manager) {
        if (owner != Thread.currentThread()) return false;
        if (batch && start != 0) {
            try {
                if (flush == null) flush = manager.getMethod("flushSound");
                pending = flush;
                if (TRACE) deferred++;
                return true;
            } catch (ReflectiveOperationException | SecurityException unavailable) {
                batch = false;
            }
        }
        if (TRACE) soundStart = System.nanoTime();
        return false;
    }

    // Run the original method on the same client thread before leaving the network tick.
    public static void drain() {
        if (owner != Thread.currentThread() || pending == null) return;
        Method call = pending;
        pending = null;
        long saved = start;
        start = 0;
        try {
            call.invoke(null);
        } catch (ReflectiveOperationException failure) {
            batch = false;
            org.apache.logging.log4j.LogManager.getLogger("MBO").warn("Entry audio batching disabled", failure);
        } finally {
            start = saved;
        }
    }

    public static void soundEnd() {
        if (!TRACE || owner != Thread.currentThread()) return;
        long cost = System.nanoTime() - soundStart;
        sounds++;
        soundTime += cost;
        soundMax = Math.max(soundMax, cost);
    }

    public static void npcStart() {
        if (owner == Thread.currentThread()) npcStart = System.nanoTime();
    }

    public static void npcEnd() {
        if (owner != Thread.currentThread()) return;
        long cost = System.nanoTime() - npcStart;
        npcs++;
        npcTime += cost;
        npcMax = Math.max(npcMax, cost);
    }

    private static String describe(FMLProxyPacket proxy) {
        String channel = proxy.channel();
        try {
            if (!proxy.payload().isReadable()) return channel;
            byte id = proxy.payload().getByte(proxy.payload().readerIndex());
            if ("FML".equals(channel) && id == 2) {
                // Forge 1.7.10: discriminator, entity ID, mod ID, registered type.
                io.netty.buffer.ByteBuf in = proxy.payload().duplicate();
                in.skipBytes(5);
                String mod = cpw.mods.fml.common.network.ByteBufUtils.readUTF8String(in);
                int type = in.readInt();
                cpw.mods.fml.common.ModContainer container =
                        cpw.mods.fml.common.Loader.instance().getIndexedModList().get(mod);
                cpw.mods.fml.common.registry.EntityRegistry.EntityRegistration registration = container == null
                        ? null : cpw.mods.fml.common.registry.EntityRegistry.instance().lookupModSpawn(container, type);
                return "FML#2 " + mod + ":" + type + (registration == null ? "" : " " + registration.getEntityClass().getName());
            }
            if ("NEI".equals(channel)) return channel;
            return channel + "#" + (id & 255);
        } catch (RuntimeException | LinkageError unavailable) {
            return channel;
        }
    }

    public static void begin() {
        neiWrites = 0;
        neiStart = neiTime = 0;
        groups.clear();
        deferred = sounds = npcs = 0;
        soundTime = soundMax = npcTime = npcMax = 0;
        start = total = slowest = count = 0;
        worst = "-";
        deadline = System.nanoTime() + 10_000_000_000L;
        owner = Thread.currentThread();
    }

    public static void start(Object message) {
        if (owner != Thread.currentThread()) return;
        // Sound batching needs the packet boundary even when no statistics are collected.
        if (!TRACE) {
            start = 1;
            return;
        }
        packet = message instanceof FMLProxyPacket ? describe((FMLProxyPacket)message) : message.getClass().getName();
        start = System.nanoTime();
    }

    public static void stop() {
        if (owner != Thread.currentThread() || start == 0) return;
        if (!TRACE) {
            start = 0;
            return;
        }
        long cost = System.nanoTime() - start;
        start = 0;
        long[] stats = groups.computeIfAbsent(packet, ignored -> new long[3]);
        stats[0]++;
        stats[1] += cost;
        stats[2] = Math.max(stats[2], cost);
        count++;
        total += cost;
        if (cost > slowest) { slowest = cost; worst = packet; }
    }

    public static void joined() {
        if (owner != Thread.currentThread()) return;
        report("before completion marker");
        begin();
        deadline = System.nanoTime() + 3_000_000_000L;
    }

    public static void poll() {
        if (owner == Thread.currentThread() && System.nanoTime() >= deadline) report("end of capture");
    }

    private static final java.util.ArrayList<Snapshot> reports = new java.util.ArrayList<>();

    private static final class Snapshot {
        final String phase, worst = EntryPacketTimer.worst;
        final int count = EntryPacketTimer.count, neiWrites = EntryPacketTimer.neiWrites,
                sounds = EntryPacketTimer.sounds, deferred = EntryPacketTimer.deferred, npcs = EntryPacketTimer.npcs;
        final long total = EntryPacketTimer.total, slowest = EntryPacketTimer.slowest,
                neiTime = EntryPacketTimer.neiTime, soundTime = EntryPacketTimer.soundTime,
                soundMax = EntryPacketTimer.soundMax, npcTime = EntryPacketTimer.npcTime, npcMax = EntryPacketTimer.npcMax;
        final Map<String, long[]> groups = new HashMap<>(EntryPacketTimer.groups);
        Snapshot(String phase) { this.phase = phase; }
        // Snapshot handler references after capture. No packet buffers or world objects are queued.
        final Map<String, ChannelHandler[]> pipelines = new HashMap<>();
        void collectPipelines() {
            for (String key : groups.keySet()) {
                int sep = key.lastIndexOf('#');
                if (sep < 0 || key.startsWith("FML#2 ")) continue;
                String channel = key.substring(0, sep);
                if (pipelines.containsKey(channel)) continue;
                try {
                    io.netty.channel.Channel ch = NetworkRegistry.INSTANCE.getChannel(channel, Side.CLIENT);
                    if (ch != null) pipelines.put(channel, ch.pipeline().toMap().values().toArray(new ChannelHandler[0]));
                } catch (RuntimeException | LinkageError ignored) {}
            }
        }

        private static Object field(Class<?> type, Object obj, String name) throws ReflectiveOperationException {
            java.lang.reflect.Field f = type.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(obj);
        }

        private String label(String key) {
            int sep = key.lastIndexOf('#');
            if (sep < 0) return key;
            ChannelHandler[] handlers = pipelines.get(key.substring(0, sep));
            if (handlers == null) return key;
            String result = key;
            try {
                byte id = (byte)Integer.parseInt(key.substring(sep + 1));
                Class<?> message = null;
                for (ChannelHandler h : handlers) {
                    if (h instanceof FMLIndexedMessageToMessageCodec) {
                        Object map = field(FMLIndexedMessageToMessageCodec.class, h, "discriminators");
                        message = (Class<?>)map.getClass().getMethod("get", byte.class).invoke(map, id);
                        if (message != null) result = key + " " + message.getName();
                    } else if (message != null && h instanceof SimpleChannelHandlerWrapper) {
                        Object handler = field(SimpleChannelHandlerWrapper.class, h, "messageHandler");
                        for (Method m : handler.getClass().getMethods()) {
                            if ("onMessage".equals(m.getName()) && !m.isBridge()
                                    && m.getParameterCount() == 2 && m.getParameterTypes()[0] == message)
                                return result + " -> " + handler.getClass().getName() + ".onMessage";
                        }
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {}
            return result;
        }

        void print() {
            System.out.println("[MBO] Entry " + phase + " neiWrites=" + neiWrites
                    + " neiWriteUs=" + neiTime/1000 + " soundFlushes=" + sounds + " deferred=" + deferred
                    + " soundUs=" + soundTime/1000 + " maxSoundUs=" + soundMax/1000 + " npcAnimations=" + npcs
                    + " npcUs=" + npcTime/1000 + " maxNpcUs=" + npcMax/1000);
            groups.entrySet().stream().sorted((a,b) -> Long.compare(b.getValue()[1], a.getValue()[1]))
                    .limit(10).forEach(e -> System.out.println("[MBO] Entry packet " + phase + " " + label(e.getKey())
                            + " count=" + e.getValue()[0] + " totalUs=" + e.getValue()[1]/1000
                            + " maxUs=" + e.getValue()[2]/1000));
            System.out.println("[MBO] Entry packets " + phase + ": count=" + count + " totalMs=" + total/1_000_000L
                    + " worst=" + worst + " worstMs=" + slowest/1_000_000L);
        }
    }

    private static void report(String phase) {
        drain();
        owner = null;
        if (!TRACE) return;
        reports.add(new Snapshot(phase));
        if ("end of capture".equals(phase)) {
            final Snapshot[] batch = reports.toArray(new Snapshot[0]);
            reports.clear();
            for (Snapshot snapshot : batch) snapshot.collectPipelines();
            Thread printer = new Thread(() -> {
                for (Snapshot snapshot : batch) snapshot.print();
            }, "MBO entry report");
            printer.setDaemon(true);
            printer.start();
        }
    }
}
