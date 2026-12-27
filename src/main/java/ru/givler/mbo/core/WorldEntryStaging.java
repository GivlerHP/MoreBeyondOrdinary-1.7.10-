package ru.givler.mbo.core;

import com.mojang.authlib.GameProfile;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import io.netty.util.ReferenceCountUtil;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.network.play.server.S26PacketMapChunkBulk;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.EmptyChunk;
import org.apache.logging.log4j.LogManager;

public final class WorldEntryStaging {
    public static final String CHANNEL = "Ariamis|Entry";
    public static final byte LOCAL_FALLBACK = 6;
    public static final byte TOWN = 9;
    public static final byte REGION_ART = 10;
    private static final String INPUT_GATE = "mbo:entry";
    private static final int RADIUS = 4;
    private static final int MAX_PENDING = 8;
    private static final long CHUNK_LIMIT = 25_000_000_000L;
    private static final long WAIT_LIMIT = 45_000_000_000L;
    private static final List<int[]> OFFSETS = buildOffsets(RADIUS);
    private static final Map<NetworkManager, Entry> pending = new ConcurrentHashMap<>();
    private static volatile boolean installed;

    public interface Continuation {
        void mboFinishEntry(NetworkManager network, EntityPlayerMP player, NetHandlerPlayServer handler,
                NBTTagCompound saved, WorldServer world);
    }

    private WorldEntryStaging() {}

    // Names are stable across versions. Never send file paths or region names.
    static byte[] artPacket(LoadingArt art) {
        byte[] id = art.name().getBytes(StandardCharsets.US_ASCII);
        return ByteBuffer.allocate(1 + id.length).put(REGION_ART).put(id).array();
    }

    public static LoadingArt readArt(byte[] packet) {
        if (packet.length < 2 || packet.length > 65 || packet[0] != REGION_ART) return null;
        return LoadingArt.named(new String(packet, 1, packet.length - 1, StandardCharsets.US_ASCII));
    }

    public static void install() {
        FMLCommonHandler.instance().bus().register(new WorldEntryStaging());
        installed = true;
    }

    public static void begin(ServerConfigurationManager manager, NetworkManager network, EntityPlayerMP player,
            NetHandlerPlayServer handler, NBTTagCompound saved, WorldServer world) {
        Continuation continuation = (Continuation) manager;
        GameProfile profile = player.getGameProfile();
        if (!network.isChannelOpen()) return;
        if (!manager.func_152607_e(profile)) {
            handler.kickPlayerFromServer("You are not white-listed on this server.");
            return;
        }
        if (!installed || pending.size() >= MAX_PENDING) {
            handler.kickPlayerFromServer("Terrain preparation is unavailable. Rejoin to retry.");
            return;
        }
        ChannelPipeline pipeline = network.channel().pipeline();
        if (pipeline.get(INPUT_GATE) != null) return;
        String pipelineAnchor = pipeline.get("fml:packet_handler") == null ? "packet_handler" : "fml:packet_handler";
        if (pipeline.get(pipelineAnchor) == null) {
            LogManager.getLogger("MBO").warn("Entry staging unavailable: connection has no packet handler");
            handler.kickPlayerFromServer("Could not start terrain preparation.");
            return;
        }
        Entry entry = new Entry(continuation, player, handler, saved, world, network.isLocalChannel());
        if (pending.putIfAbsent(network, entry) != null) return;
        pipeline.addBefore(pipelineAnchor, INPUT_GATE, new ChannelInboundHandlerAdapter() {
            // DH asks once when the client world opens, before the server's login event
            // creates its session. Keep only the two startup messages on this connection.
            private C17PacketCustomPayload dhConfig, dhLevel;

            @Override
            public void channelRead(ChannelHandlerContext context, Object message) throws Exception {
                if (!entry.local && message instanceof C17PacketCustomPayload) {
                    C17PacketCustomPayload payload = (C17PacketCustomPayload) message;
                    int kind = dhStartupMessage(payload);
                    if (kind == 4) { dhConfig = payload; return; }
                    if (kind == 3) { dhLevel = payload; return; }
                }
                if (message instanceof Packet && intercept(network, (Packet) message)) {
                    ReferenceCountUtil.release(message);
                } else super.channelRead(context, message);
            }

            @Override
            public void handlerRemoved(ChannelHandlerContext context) {
                if (!entry.completed || !context.channel().isActive()) return;
                if (dhConfig != null) context.fireChannelRead(dhConfig);
                if (dhLevel != null) context.fireChannelRead(dhLevel);
            }
        });
        if (EntryDiagnostics.ENABLED) LogManager.getLogger("MBO").info("Preparing entry scene for {}", profile.getName());
    }

    // Forge wrapper discriminator, then AriamisDH MessageRegistry ID.
    static int dhStartupMessage(C17PacketCustomPayload packet) {
        if (!"channelDH".equals(packet.func_149559_c())) return 0;
        byte[] data = packet.func_149558_e();
        if (data == null || data.length < 3 || data.length > 4096 || data[0] != 0) return 0;
        return data[1] == 3 || data[1] == 4 ? data[1] : 0;
    }

    public static boolean disconnect(NetHandlerPlayServer handler) {
        for (Entry entry : pending.values()) {
            if (entry.handler == handler && !entry.joined) return true;
        }
        return false;
    }

    public static boolean intercept(NetworkManager network, Packet packet) {
        Entry entry = pending.get(network);
        if (entry == null) return false;
        if (packet instanceof C17PacketCustomPayload) {
            C17PacketCustomPayload payload = (C17PacketCustomPayload) packet;
            if (CHANNEL.equals(payload.func_149559_c())) {
                byte[] data = payload.func_149558_e();
                if (data != null && data.length == 1 && entry.sent) {
                    if (!entry.joined && (data[0] == 1 || data[0] == 3 || (entry.local && data[0] == LOCAL_FALLBACK) || data[0] == 7))
                        entry.result = data[0];
                }
            }
        }
        return true;
    }

    private long tickStart;

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            tickStart = System.nanoTime();
            return;
        }
        serviceEntries(tickStart);
        if (WorldEntryTransformer.pacedSaves && pending.isEmpty())
            ru.givler.mbo.server.AutosavePacer.tick(tickStart);
    }

    static void cancelLocal(net.minecraft.server.MinecraftServer server) {
        for (Map.Entry<NetworkManager, Entry> item : pending.entrySet()) {
            Entry entry = item.getValue();
            if (entry.local && entry.world.func_73046_m() == server) pending.remove(item.getKey(), entry);
        }
    }

    static void sendCompletion(NetworkManager network) {
        network.scheduleOutboundPacket(new S3FPacketCustomPayload(CHANNEL, new byte[]{5}));
    }

    static void serviceEntries(long tickStart) {
        for (Map.Entry<NetworkManager, Entry> value : pending.entrySet()) {
            NetworkManager network = value.getKey();
            Entry entry = value.getValue();
            if (!network.isChannelOpen()) {
                pending.remove(network, entry);
            } else {
                try {
                    if (!entry.sent) entry.sendScene(network, tickStart);
                    else if (entry.result == 1 || entry.result == LOCAL_FALLBACK) {
                        entry.joined = true;
                        entry.continuation.mboFinishEntry(network, entry.player, entry.handler, entry.saved, entry.world);
                        entry.completed = true;
                        pending.remove(network, entry);
                        ChannelPipeline pipeline = network.channel().pipeline();
                        if (pipeline.get(INPUT_GATE) != null) pipeline.remove(INPUT_GATE);
                        sendCompletion(network);
                        if (entry.local) LocalEntryPause.completionSent(network);
                        if (EntryDiagnostics.ENABLED) LogManager.getLogger("MBO").info("Entry scene ended for {} ({}, {} chunks sent)",
                                entry.player.getCommandSenderName(),
                                entry.result == LOCAL_FALLBACK ? "local timeout" : "ready", entry.chunksSent);
                    } else if (entry.result == 3 || entry.result == 7 || System.nanoTime() - entry.started >= WAIT_LIMIT) {
                        entry.handler.kickPlayerFromServer("Terrain did not finish preparing. Rejoin to retry.");
                        pending.remove(network, entry);
                    }
                } catch (RuntimeException error) {
                    LogManager.getLogger("MBO").error("Preparing the entry scene", error);
                    entry.handler.kickPlayerFromServer("Could not prepare the world");
                    pending.remove(network, entry);
                }
            }
        }
    }

    private static List<int[]> buildOffsets(int radius) {
        List<int[]> offsets = new ArrayList<>();
        offsets.add(new int[]{0, 0});
        for (int ring = 1; ring <= radius; ring++) {
            for (int n = -ring; n < ring; n++) {
                offsets.add(new int[]{n, -ring});
                offsets.add(new int[]{ring, n});
                offsets.add(new int[]{-n, ring});
                offsets.add(new int[]{-ring, -n});
            }
        }
        return offsets;
    }

    private static final class Entry {
        final Continuation continuation;
        final EntityPlayerMP player;
        final NetHandlerPlayServer handler;
        final NBTTagCompound saved;
        final WorldServer world;
        final List<int[]> offsets;
        final int radius;
        final boolean local;
        volatile boolean sent;
        volatile byte result;
        volatile boolean joined;
        volatile boolean completed;
        long started;
        int nextChunk;
        int chunksSent;
        int contiguous;

        Entry(Continuation continuation, EntityPlayerMP player, NetHandlerPlayServer handler,
                NBTTagCompound saved, WorldServer world, boolean local) {
            this.continuation = continuation;
            this.player = player;
            this.handler = handler;
            this.saved = saved;
            this.world = world;
            this.local = local;
            radius = local ? Math.max(RADIUS, WorldEntryPreparation.viewRadius()) : RADIUS;
            offsets = radius == RADIUS ? OFFSETS : buildOffsets(radius);
        }

        private int batches, coldChunks;

        void sendScene(NetworkManager network, long tickStart) {
            int cx = MathHelper.floor_double(player.posX) >> 4;
            int cz = MathHelper.floor_double(player.posZ) >> 4;
            if (nextChunk == 0) {
                started = System.nanoTime();
                byte[] camera = ByteBuffer.allocate(33).put((byte) 0).putDouble(player.posX).putDouble(player.posY + 1.62F)
                        .putDouble(player.posZ).putFloat(player.rotationYaw).putFloat(player.rotationPitch).array();
                network.scheduleOutboundPacket(new S3FPacketCustomPayload(CHANNEL, camera));
                if (!local) {
                    LoadingArt art = ru.givler.mbo.integration.bukkit.WorldGuardEntry.at(player);
                    if (art != null)
                        network.scheduleOutboundPacket(new S3FPacketCustomPayload(CHANNEL, artPacket(art)));
                    else if (ru.givler.mbo.integration.bukkit.TownyEntry.inTown(player))
                        network.scheduleOutboundPacket(new S3FPacketCustomPayload(CHANNEL, new byte[]{TOWN}));
                }
                network.scheduleOutboundPacket(new S3FPacketCustomPayload(CHANNEL, new byte[]{4, (byte) radius}));
                byte[] season = EntrySeasonSync.snapshot(world);
                if (season != null) network.scheduleOutboundPacket(new S3FPacketCustomPayload(CHANNEL, season));
            }
            long now = System.nanoTime();
            if (local && now - started < CHUNK_LIMIT && !LocalEntryPause.allowTransfer(now)) return;
            int batch = local ? LocalEntryPause.transferBatch(nextChunk) : 1;
            int coldLimit = local ? LocalEntryPause.batchSize(nextChunk, false) : 1;
            // Reserve headroom for packet encoding and other end-of-tick handlers.
            long budget = Math.max(1_000_000L, Math.min(10_000_000L, 40_000_000L - (now - tickStart)));
            batches++;
            List<Chunk> prepared = new ArrayList<>(batch);
            for (int i = 0; i < batch && nextChunk < offsets.size(); i++) {
                int[] offset = offsets.get(nextChunk);
                int x = cx + offset[0], z = cz + offset[1];
                boolean loaded = world.theChunkProviderServer.chunkExists(x, z);
                // Extra slots are for resident terrain only. Keep cold loads in the regular budget.
                if (!loaded && i >= coldLimit) break;
                nextChunk++;
                Chunk chunk = world.theChunkProviderServer.loadChunk(x, z);
                if (chunk != null && !(chunk instanceof EmptyChunk)) {
                    prepared.add(chunk);
                    if (local) LocalEntryPause.stageChunk(chunk);
                    chunksSent++;
                    if (nextChunk == contiguous + 1) contiguous++;
                }
                if (!loaded) coldChunks++;
                long elapsed = System.nanoTime();
                if (elapsed - now >= budget || elapsed - started >= CHUNK_LIMIT) break;
            }
            if (!prepared.isEmpty()) network.scheduleOutboundPacket(new S26PacketMapChunkBulk(prepared));
            if (nextChunk < offsets.size() && System.nanoTime() - started < CHUNK_LIMIT) return;
            // Only wait for complete rings. The integrated server streams the rest after login.
            if (local && contiguous < offsets.size() && contiguous >= 9) {
                int completeRadius = ((int) Math.sqrt(contiguous) - 1) / 2;
                network.scheduleOutboundPacket(new S3FPacketCustomPayload(CHANNEL, new byte[]{4, (byte) completeRadius}));
            }
            if (EntryDiagnostics.ENABLED) LogManager.getLogger("MBO").info("Entry transfer: {}/{} chunks, {} cold, {} ticks, {} ms",
                    chunksSent, offsets.size(), coldChunks, batches, (System.nanoTime() - started) / 1_000_000L);
            started = System.nanoTime();
            sent = true;
            network.scheduleOutboundPacket(new S3FPacketCustomPayload(CHANNEL, new byte[]{1}));
        }
    }
}
