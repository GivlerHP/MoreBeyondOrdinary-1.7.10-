package ru.givler.mbo.client.gui;

import cpw.mods.fml.relauncher.ReflectionHelper;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S26PacketMapChunkBulk;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.EmptyChunk;

/** Keep the preview chunk objects alive when the player watch list starts sending bulk updates. */
public final class EntryChunkReuse {
    private static final int MAX_CHUNKS = 65 * 65;
    private static final Map<Long, Snapshot> snapshots = new HashMap<>();
    private static final Map<Long, Chunk> updating = new HashMap<>();
    private static NetHandlerPlayClient owner;
    private static WorldClient world;
    private static boolean receiving;
    private static long deadline;
    private static int reused;

    private EntryChunkReuse() {}

    static void begin(NetHandlerPlayClient handler, WorldClient preview) {
        clear();
        owner = handler;
        world = preview;
        receiving = true;
    }

    static void transferred() {
        receiving = false;
        deadline = System.nanoTime() + 55_000_000_000L;
        for (Snapshot snapshot : snapshots.values()) {
            snapshot.chunk = world.getChunkFromChunkCoords(snapshot.x, snapshot.z);
        }
    }

    static void entered() {
        if (owner != null) deadline = System.nanoTime() + 20_000_000_000L;
    }

    static void tick() {
        updating.clear();
        if (owner != null && (Minecraft.getMinecraft().theWorld != world
                || (!receiving && (snapshots.isEmpty() || System.nanoTime() >= deadline)))) clear();
    }

    private static void clear() {
        if (ru.givler.mbo.core.EntryDiagnostics.ENABLED && reused != 0) org.apache.logging.log4j.LogManager.getLogger("MBO")
                .info("Kept {} unchanged entry chunks", reused);
        owner = null;
        world = null;
        reused = 0;
        snapshots.clear();
        updating.clear();
    }

    public static boolean retain(WorldClient target, int x, int z, boolean load) {
        if (!load || target != world || updating.isEmpty()) return false;
        Chunk expected = updating.remove(ChunkCoordIntPair.chunkXZ2Int(x, z));
        return expected != null && target.getChunkFromChunkCoords(x, z) == expected;
    }

    public static void bulk(NetHandlerPlayClient handler, S26PacketMapChunkBulk packet) {
        if (owner != handler || Minecraft.getMinecraft().theWorld != world) return;
        updating.clear();
        int count = packet.func_149254_d();
        if (receiving) {
            for (int i = 0; i < count && snapshots.size() < MAX_CHUNKS; i++) {
                Snapshot snapshot = new Snapshot(packet, i);
                snapshots.put(ChunkCoordIntPair.chunkXZ2Int(snapshot.x, snapshot.z), snapshot);
            }
            return;
        }
        if (snapshots.isEmpty()) return;
        int[] x = new int[count], z = new int[count], primary = new int[count], add = new int[count];
        byte[][] data = new byte[count][];
        int keep = 0;
        for (int i = 0; i < count; i++) {
            Snapshot next = new Snapshot(packet, i);
            long key = ChunkCoordIntPair.chunkXZ2Int(next.x, next.z);
            Snapshot previous = snapshots.remove(key);
            if (previous != null && !(previous.chunk instanceof EmptyChunk)
                    && world.getChunkFromChunkCoords(next.x, next.z) == previous.chunk) {
                if (previous.primary == next.primary && previous.add == next.add && Arrays.equals(previous.data, next.data)) {
                    reused++;
                    continue;
                }
                updating.put(key, previous.chunk);
            }
            x[keep] = next.x;
            z[keep] = next.z;
            primary[keep] = next.primary;
            add[keep] = next.add;
            data[keep++] = next.data;
        }
        if (keep == count) return;
        ReflectionHelper.setPrivateValue(S26PacketMapChunkBulk.class, packet, Arrays.copyOf(x, keep), "field_149266_a");
        ReflectionHelper.setPrivateValue(S26PacketMapChunkBulk.class, packet, Arrays.copyOf(z, keep), "field_149264_b");
        ReflectionHelper.setPrivateValue(S26PacketMapChunkBulk.class, packet, Arrays.copyOf(primary, keep), "field_149265_c");
        ReflectionHelper.setPrivateValue(S26PacketMapChunkBulk.class, packet, Arrays.copyOf(add, keep), "field_149262_d");
        ReflectionHelper.setPrivateValue(S26PacketMapChunkBulk.class, packet, Arrays.copyOf(data, keep), "field_149260_f");
    }

    private static final class Snapshot {
        final int x, z, primary, add;
        final byte[] data;
        Chunk chunk;

        Snapshot(S26PacketMapChunkBulk packet, int index) {
            x = packet.func_149255_a(index);
            z = packet.func_149253_b(index);
            primary = packet.func_149252_e()[index];
            add = packet.func_149257_f()[index];
            data = packet.func_149256_c(index);
        }
    }
}
