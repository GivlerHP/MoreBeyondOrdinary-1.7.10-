package ru.givler.mbo.client.gui;

import static ru.givler.mbo.core.EntryDiagnostics.ENABLED;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.util.MathHelper;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import ru.givler.mbo.core.WorldEntryStaging;
import ru.givler.mbo.core.EntrySeasonSync;
import ru.givler.mbo.core.LoadingArt;

public final class ClientEntryStaging {
    private static volatile Screen current;
    private static Screen finishing;
    private static WorldClient awaitingFrame;
    private long playStart, lastPlayFrame, longestFrame;
    private int playFrames, slowFrames;

    public static boolean localPause() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc != null && mc.theWorld != null
                && ru.givler.mbo.core.LocalEntryPause.paused(mc.getIntegratedServer());
    }

    public static long weatherTickStep() {
        return localPause() ? 0L : 1L;
    }

    public static boolean pauseWaves(boolean vanilla, Object proxy) {
        if (vanilla) return true;
        if (!localPause()) return false;
        Screen screen = current;
        if (screen != null && screen.received != 0 && !screen.acknowledged)
            screen.resources.waves(proxy, screen.x, screen.z);
        return true;
    }

    public static boolean includeLocalPause(boolean vanilla) {
        return vanilla || localPause();
    }

    public static void tickLocalWorld(WorldClient world) {
        if (!ru.givler.mbo.core.LocalEntryPause.paused(Minecraft.getMinecraft().getIntegratedServer())) world.tick();
    }

    public static void updateLocalEntities(WorldClient world) {
        if (!ru.givler.mbo.core.LocalEntryPause.paused(Minecraft.getMinecraft().getIntegratedServer())) world.updateEntities();
    }

    public static boolean hasEntryWork(boolean normal, Object manager) {
        Screen screen = current != null ? current : finishing;
        return screen == null ? normal : screen.warm.beginPass(normal, manager, screen.acknowledged);
    }

    // Called on the render thread immediately before Angelica consumes its normal build budget.
    public static void warmEntry(java.util.ArrayDeque<Object> jobs, Object manager, Object type, boolean budget) {
        Screen screen = current != null ? current : finishing;
        if (screen != null && type instanceof Enum
                && "INITIAL_BUILD".equals(((Enum<?>) type).name()))
            screen.warm.pump(jobs, manager, screen.diagnostics, budget, screen.acknowledged);
    }

    static boolean active() {
        return current != null;
    }

    static boolean owns(GuiScreen screen) {
        return screen != null && screen == current;
    }

    public static void install() {
        ClientEntryStaging events = new ClientEntryStaging();
        FMLCommonHandler.instance().bus().register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }

    public static boolean packet(NetHandlerPlayClient handler, S3FPacketCustomPayload packet) {
        if (!WorldEntryStaging.CHANNEL.equals(packet.func_149169_c())) return false;
        byte[] bytes = packet.func_149168_d();
        if (bytes != null) Minecraft.getMinecraft().func_152344_a(() -> receive(handler, bytes));
        return true;
    }

    private static void receive(NetHandlerPlayClient handler, byte[] bytes) {
        Minecraft mc = Minecraft.getMinecraft();
        if (handler != mc.getNetHandler() || mc.theWorld == null || mc.thePlayer == null) return;
        if (bytes.length == 33 && bytes[0] == 0) {
            finishing = null;
            ByteBuffer location = ByteBuffer.wrap(bytes, 1, 32);
            double x = location.getDouble(), y = location.getDouble(), z = location.getDouble();
            float yaw = location.getFloat(), pitch = location.getFloat();
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return;
            if (current != null) current.endLodEntry();
            current = new Screen(handler, mc.theWorld, x, y, z, yaw, pitch);
            EntryRebuildTrace.begin(current.cx, current.cz);
            EntryChunkReuse.begin(handler, mc.theWorld);
            SingleplayerLoading.stopLoadingSounds(mc);
            ReflectionHelper.setPrivateValue(NetHandlerPlayClient.class, handler, true,
                    "doneLoadingTerrain", "field_147309_h");
            current.positionCamera(mc);
            // DH interpolates from lastTickPos, which may still be the login origin.
            mc.thePlayer.lastTickPosX = mc.thePlayer.prevPosX = mc.thePlayer.posX;
            mc.thePlayer.lastTickPosY = mc.thePlayer.prevPosY = mc.thePlayer.posY;
            mc.thePlayer.lastTickPosZ = mc.thePlayer.prevPosZ = mc.thePlayer.posZ;
            EntryTiles.end();
            if (mc.isIntegratedServerRunning()) {
                EntryTiles.begin();
                current.beginLodEntry(mc.gameSettings.renderDistanceChunks);
            }
            mc.displayGuiScreen(current);
            SingleplayerLoading.presentConnection(mc);
            if (ENABLED) org.apache.logging.log4j.LogManager.getLogger("MBO").info("Client is preparing the entry scene");
        } else if (bytes.length > 1 && bytes[0] == WorldEntryStaging.REGION_ART && current != null
                && current.handler == handler && current.received == 0) {
            LoadingArt art = WorldEntryStaging.readArt(bytes);
            if (art != null) {
                SingleplayerLoading.selectExactArt(art);
                current.artSelected = true;
            }
        } else if (bytes.length == 9 && bytes[0] == EntrySeasonSync.MESSAGE && current != null
                && current.handler == handler && current.received == 0) {
            EntrySeasonSync.apply(mc.theWorld, bytes);
        } else if (bytes.length == 2 && bytes[0] == 4 && current != null
                && current.handler == handler && current.received == 0) {
            current.setRadius(bytes[1] & 255);
        } else if (bytes.length == 1 && current != null && current.handler == handler) {
            if (bytes[0] == WorldEntryStaging.TOWN && current.received == 0) {
                SingleplayerLoading.selectArt(LoadingArt.TOWN);
                current.artSelected = true;
            } else if (bytes[0] == 1) {
                current.received = System.nanoTime();
                EntryChunkReuse.transferred();
            } else if (bytes[0] == 5 || bytes[0] == 2) {
                Screen finished = current;
                long finishStart = System.nanoTime();
                if (finished.acknowledged && finished.warm.remaining() > 0) {
                    // The first few seconds may contain only a handful of world frames.
                    finished.finishDeadline = finishStart + 20_000_000_000L;
                    finishing = finished;
                }
                finished.endLodEntry();
                EntryTiles.end();
                EntryRebuildTrace.end();
                current = null;
                SingleplayerLoading.finish(true);
                if (ru.givler.mbo.core.LocalEntryPause.paused(mc.getIntegratedServer())) awaitingFrame = mc.theWorld;
                EntryChunkReuse.entered();
                if (mc.currentScreen == finished) mc.displayGuiScreen(null);
                mc.gameSettings.sendSettingsToServer();
                if (ENABLED) org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                        "Entry final sync: ack to completion={} ms, close and settings={} ms",
                        finished.ackTime == 0 ? -1 : (finishStart - finished.ackTime) / 1_000_000L,
                        (System.nanoTime() - finishStart) / 1_000_000L);
                ru.givler.mbo.core.EntryPacketTimer.joined();
            }
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntryChunkReuse.tick();
        Minecraft mc = Minecraft.getMinecraft();
        if (finishing != null && (mc.theWorld != finishing.world || mc.thePlayer == null
                || mc.getNetHandler() != finishing.handler || System.nanoTime() >= finishing.finishDeadline
                || Math.abs(mc.thePlayer.posX - finishing.x) > 32 || Math.abs(mc.thePlayer.posZ - finishing.z) > 32)) {
            finishing.warm.reportTail("stopped");
            finishing = null;
        }
        if (ru.givler.mbo.core.LocalEntryPause.expired(mc.getIntegratedServer(), System.nanoTime())
                && mc.getNetHandler() != null && mc.getNetHandler().getNetworkManager().isChannelOpen()) {
            mc.getNetHandler().getNetworkManager().closeChannel(new net.minecraft.util.ChatComponentText(
                    "Local world entry timed out. Reopen the world to retry."));
            return;
        }
        if (current == null) return;
        if (mc.theWorld != current.world || mc.thePlayer == null) { current.endLodEntry(); EntryTiles.end(); EntryRebuildTrace.end(); current = null; SingleplayerLoading.finish(false); }
        else {
            current.positionCamera(mc);
            if (!current.acknowledged && localPause()) {
                // Present after a slow packet batch, before starting a terrain pass.
                SingleplayerLoading.presentConnection(mc);
            }
            // Catch-up ticks can run several times without a render in between.
            if (current.warmupThisFrame) return;
            if (!current.acknowledged && current.lastCheck != 0 && localPause()
                    && current.resources.prepareFootsteps()) {
                current.warmupThisFrame = true;
                return;
            }
            if (current.lastCheck != 0 && !current.acknowledged && !current.preparedItems
                    && (current.smoothFrames >= 2 || System.nanoTime() - current.opened > 5_000_000_000L)
                    && localPause()) {
                current.preparedItems = true;
                current.warmupThisFrame = true;
                current.prepareItems(mc);
                return;
            }
            if (current.lastCheck != 0 && !current.acknowledged && mc.isIntegratedServerRunning()
                    && current.nextSpawn <= Screen.SPAWN_TYPES.length) {
                current.warmupThisFrame = true;
                current.prepareSpawn();
            }
        }
    }

    @SubscribeEvent
    public void frame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            EntryTiles.frameStart();
            if (current != null && !current.warmupThisFrame && !current.acknowledged && !current.skyReady)
                current.skyReady = SingleplayerLoading.finishSkyFrame();
            if (current != null) current.warmupThisFrame = false;
            ru.givler.mbo.core.EntryPacketTimer.poll();
        } else if (current != null && current.received == 0 && localPause()) {
            ru.givler.mbo.core.LocalEntryPause.rendered(Minecraft.getMinecraft().getIntegratedServer());
        } else if (awaitingFrame != null) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.theWorld == awaitingFrame && current == null) {
                if (SingleplayerLoading.readyOverlayActive(System.nanoTime())) return;
                ru.givler.mbo.core.LocalEntryPause.displayed(mc.getIntegratedServer());
                if (ENABLED) playStart = lastPlayFrame = System.nanoTime();
                longestFrame = playFrames = slowFrames = 0;
            }
            awaitingFrame = null;
        } else if (playStart != 0) {
            Minecraft mc = Minecraft.getMinecraft();
            if (current != null || mc.theWorld == null || mc.currentScreen != null) {
                playStart = 0;
                return;
            }
            long now = System.nanoTime(), elapsed = now - playStart;
            long gap = now - lastPlayFrame;
            lastPlayFrame = now;
            playFrames++;
            if (gap > 50_000_000L) slowFrames++;
            longestFrame = Math.max(longestFrame, gap);
            if (elapsed >= 5_000_000_000L) {
                org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                        "Entry gameplay: {} frames in {} ms, avg FPS={}, over 50 ms={}, max gap={} ms",
                        playFrames, elapsed / 1_000_000L, Math.round(playFrames * 1e9 / elapsed),
                        slowFrames, longestFrame / 1_000_000L);
                playStart = 0;
            }
        }
    }

    @SubscribeEvent
    public void rendered(RenderWorldLastEvent event) {
        Screen screen = current;
        if (screen != null && !screen.acknowledged) screen.checkTerrain();
        else if (finishing != null && !finishing.finishNearby()) finishing = null;
    }

    private static final class Screen extends GuiScreen {
        private final EntryClientWarmup resources = new EntryClientWarmup();
        private final NetHandlerPlayClient handler;
        private final WorldClient world;
        private final double x, y, z;
        private final float yaw, pitch;
        private final int cx, cz;
        private boolean artSelected;
        private int radius, total;
        private int loaded;
        private final long opened = System.nanoTime();
        private long received, lastCheck, firstStable, firstLodCheck;
        private boolean acknowledged, skyReady;
        private long ackTime;
        private long finishDeadline;

        private boolean finishNearby() {
            long now = System.nanoTime();
            if (now - lastCheck < 250_000_000L) return true;
            lastCheck = now;
            try {
                if (celeritasInstance == null || managerGetter == null) return false;
                Object renderer = celeritasInstance.invoke(null);
                if (renderer == null || !warm.refresh(managerGetter.invoke(renderer), renderer, sectionBuilt))
                    return false;
                if (warm.remaining() > 0) return true;
                warm.reportTail("complete");
            } catch (ReflectiveOperationException | RuntimeException unavailable) {
                warm.reportTail("renderer unavailable");
            }
            return false;
        }
        private int previousVisible = -1;
        private long stableSince;
        private int recentStable, meshWaits, visibilityWaits;
        private boolean preparedItems;

        // bootNEI alone starts plugins with a null ConfigSet. Use NEI's own
        // local world setup only for the first matching private save.
        private void prepareItems(Minecraft mc) {
            if (!cpw.mods.fml.common.Loader.isModLoaded("NotEnoughItems") || !mc.isSingleplayer()
                    || mc.getIntegratedServer() == null || mc.playerController == null) return;
            try {
                Class<?> config = Class.forName("codechicken.nei.NEIClientConfig");
                if (config.getField("world").get(null) != null) return;
                Method saveName = Class.forName("codechicken.nei.NEICPH").getDeclaredMethod("getSaveName");
                saveName.setAccessible(true);
                String path = (String) saveName.invoke(null);
                if (!("local/" + mc.getIntegratedServer().getFolderName()).equals(path)) return;
                long start = ENABLED ? System.nanoTime() : 0;
                config.getMethod("loadWorld", String.class).invoke(null, path);
                if (ENABLED) org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                        "Entry NEI local config: {} ms", (System.nanoTime() - start) / 1_000_000L);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
                org.apache.logging.log4j.LogManager.getLogger("MBO").warn("NEI local preload unavailable", unavailable);
            }
        }

        // Resolve one constructor per tick while terrain builds. Never construct a dummy entity.
        private static final String[] SPAWN_TYPES = {
                "noppes.npcs.entity.EntityCustomNpc",
                "net.minecraft.entity.passive.EntityHorse",
                "noppes.npcs.entity.EntityNPCInterface",
                "noppes.npcs.entity.data.ModelData"
        };
        private int nextSpawn;
        private boolean warmupThisFrame;
        private void prepareSpawn() {
            if (nextSpawn == SPAWN_TYPES.length) {
                nextSpawn++;
                try {
                    AnimationWarmup.prepare();
                } catch (RuntimeException | LinkageError unavailable) {
                    org.apache.logging.log4j.LogManager.getLogger("MBO").debug("Animation warmup unavailable", unavailable);
                }
                return;
            }
            if (nextSpawn > SPAWN_TYPES.length) return;
            String name = SPAWN_TYPES[nextSpawn++];
            try {
                Class<?> type = name.equals("net.minecraft.entity.passive.EntityHorse")
                        ? net.minecraft.entity.passive.EntityHorse.class
                        : Class.forName(name, false, ClientEntryStaging.class.getClassLoader());
                if (net.minecraft.entity.Entity.class.isAssignableFrom(type))
                    type.getConstructor(net.minecraft.world.World.class);
            } catch (ReflectiveOperationException | LinkageError | SecurityException unavailable) {
                org.apache.logging.log4j.LogManager.getLogger("MBO").debug("Skipped spawn preload {}", name);
            }
        }
        private boolean waitingForLod;
        private Method celeritasInstance, terrainComplete, visibleSections;
        private Method managerGetter, sectionVisible, sectionBuilt;
        private final EntrySectionDiagnostics diagnostics = new EntrySectionDiagnostics();
        private final EntryChunkWarmup warm = new EntryChunkWarmup();
        private int nearVisible, nearMissing, backgroundChecks;
        private final EntryIdleCheck idle = new EntryIdleCheck();
        private int smoothFrames;
        private long previousFrame;
        private boolean deferred;

        private void observeFrame(long now) {
            if (previousFrame != 0 && now - previousFrame < 100_000_000L) smoothFrames++;
            else smoothFrames = 0;
            previousFrame = now;
        }
        private long firstLodReady;
        private boolean lodUnavailable;
        private Method endEntry, coverage;
        private int lodPercent = -1;
        private long terrainReadyAt;
        private boolean lodGraceExpired;

        private void beginLodEntry(int distance) {
            try {
                Class<?> bridge = Class.forName("com.seibel.distanthorizons.core.render.EntryLod");
                Method end = bridge.getMethod("end");
                bridge.getMethod("begin", int.class, int.class, int.class)
                        .invoke(null, MathHelper.floor_double(x), MathHelper.floor_double(z), distance);
                endEntry = end;
            } catch (ClassNotFoundException absent) {
                // Older DH versions use the buffer check below.
            } catch (ReflectiveOperationException | LinkageError incompatible) {
                org.apache.logging.log4j.LogManager.getLogger("MBO").warn("Entry LOD hints unavailable", incompatible);
            }
        }

        private void endLodEntry() {
            if (endEntry == null) return;
            try {
                endEntry.invoke(null);
            } catch (ReflectiveOperationException | LinkageError error) {
                org.apache.logging.log4j.LogManager.getLogger("MBO").warn("Ending LOD hints", error);
            } finally {
                endEntry = null;
            }
        }

        private boolean nearbyReady(Object renderer, boolean queueEmpty) {
            if (managerGetter == null) return queueEmpty;
            try {
                Object manager = managerGetter.invoke(renderer);
                if (manager == null) return false;
                nearVisible = nearMissing = 0;
                boolean sample = received != 0 && ENABLED && diagnostics.sample(lastCheck, received);
                idle.begin();
                int distance = Math.min(3, radius);
                int bottom = ru.givler.mbo.lighting.ColoredLightApi.minimumY(world) >> 4;
                int top = (world.getHeight() - 1) >> 4;
                int cy = MathHelper.floor_double(y) >> 4;
                warm.begin(manager);
                for (int sx = cx - distance; sx <= cx + distance; sx++) {
                    for (int sz = cz - distance; sz <= cz + distance; sz++) {
                        int ring = Math.max(Math.abs(sx - cx), Math.abs(sz - cz));
                        net.minecraft.world.chunk.storage.ExtendedBlockStorage[] storage =
                                world.getChunkFromChunkCoords(sx, sz).getBlockStorageArray();
                        for (int sy = bottom; sy <= top; sy++) {
                            boolean visible = (Boolean) sectionVisible.invoke(manager, sx, sy, sz);
                            boolean nearby = ring < radius && Math.abs(cy - sy) <= 2
                                    && sy >= 0 && sy < storage.length && storage[sy] != null && !storage[sy].isEmpty();
                            if (!visible && !nearby) continue;
                            boolean built = (Boolean) sectionBuilt.invoke(renderer, sx, sy, sz);
                            if (nearby) warm.observe(sx, sy, sz, visible, built, ring, Math.abs(cy - sy));
                            if (!visible) continue;
                            nearVisible++;
                            if (!built) {
                                nearMissing++;
                                idle.observe(diagnostics.unsubmitted(manager, sx, sy, sz));
                                if (sample) diagnostics.missing(manager, world, sx, sy, sz);
                            }
                        }
                    }
                }
                if (sample) diagnostics.report(manager, lastCheck - received, queueEmpty, nearVisible, nearMissing);
                // No visible sample is not evidence of completion inside opaque terrain.
                deferred = idle.accept(lastCheck, nearVisible, nearMissing,
                        queueEmpty && nearMissing > 0 && diagnostics.workersIdle(manager), smoothFrames >= 12);
                return nearVisible == 0 ? queueEmpty : nearMissing == 0 || deferred;
            } catch (ReflectiveOperationException | IllegalArgumentException unavailable) {
                managerGetter = null;
                org.apache.logging.log4j.LogManager.getLogger("MBO").warn("Using global terrain readiness", unavailable);
                return queueEmpty;
            }
        }

        Screen(NetHandlerPlayClient handler, WorldClient world, double x, double y, double z, float yaw, float pitch) {
            this.handler = handler;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            setRadius(4);
            cx = MathHelper.floor_double(x) >> 4;
            cz = MathHelper.floor_double(z) >> 4;
            try {
                Class<?> type = Class.forName("com.gtnewhorizons.angelica.rendering.celeritas.CeleritasWorldRenderer");
                celeritasInstance = type.getMethod("getInstanceOrNull");
                terrainComplete = type.getMethod("isTerrainRenderComplete");
                visibleSections = type.getMethod("getVisibleChunkCount");
                try {
                    Method getter = type.getMethod("getRenderSectionManager");
                    sectionVisible = getter.getReturnType().getMethod("isSectionVisible", int.class, int.class, int.class);
                    sectionBuilt = type.getMethod("isSectionReady", int.class, int.class, int.class);
                    managerGetter = getter;
                } catch (NoSuchMethodException olderRenderer) {
                    managerGetter = null;
                }
            } catch (ReflectiveOperationException ignored) {
                celeritasInstance = null;
            }
        }

        void setRadius(int radius) {
            this.radius = Math.max(1, Math.min(32, radius));
            int width = 2 * this.radius + 1;
            total = width * width;
        }

        void positionCamera(Minecraft mc) {
            mc.thePlayer.setPositionAndRotation(x, y, z, yaw, pitch);
            mc.thePlayer.setVelocity(0, 0, 0);
        }

        void checkTerrain() {
            long now = System.nanoTime();
            observeFrame(now);
            if (now - lastCheck < 250_000_000L) return;
            lastCheck = now;
            loaded = 0;
            boolean haloLoaded = true;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (!(world.getChunkFromChunkCoords(cx + dx, cz + dz) instanceof EmptyChunk)) loaded++;
                    else if (Math.abs(dx) <= 4 && Math.abs(dz) <= 4) haloLoaded = false;
                }
            }
            boolean local = Minecraft.getMinecraft().isIntegratedServerRunning();
            boolean meshesReady = true;
            int visible = -1;
            try {
                Object renderer = celeritasInstance == null ? null : celeritasInstance.invoke(null);
                meshesReady = celeritasInstance == null || renderer != null && (Boolean) terrainComplete.invoke(renderer);
                if (renderer != null) {
                    visible = (Integer) visibleSections.invoke(renderer);
                    // Inner rings arrive first. A one-chunk border supplies neighbours for meshing.
                    if (haloLoaded && managerGetter != null) {
                        if (!meshesReady) backgroundChecks++;
                        boolean nearby = nearbyReady(renderer, meshesReady);
                        if (local) meshesReady = nearby;
                    }
                }
            } catch (ReflectiveOperationException ignored) {
                celeritasInstance = null;
            }
            warm.snapshot(now, opened, loaded, total, nearVisible, nearMissing, meshesReady, false);
            if (received == 0) return;
            // A camera inside opaque terrain can legitimately see zero sections.
            boolean stable = loaded == total && meshesReady && (celeritasInstance == null
                    || visible >= 0 && previousVisible >= 0 && Math.abs(visible - previousVisible) <= Math.max(2, visible / 50));
            previousVisible = visible;
            if (!stable) stableSince = 0;
            else if (stableSince == 0) stableSince = now;
            if (!meshesReady) meshWaits++;
            else if (loaded == total && !stable) visibilityWaits++;
            if (stable && firstStable == 0) firstStable = now;
            // Require a complete, stable sample now and at least one more in
            // the previous three checks. Never carry samples across missing chunks.
            recentStable = loaded == total ? ((recentStable << 1) | (stable ? 1 : 0)) & 15 : 0;
            waitingForLod = local
                    ? stable && Integer.bitCount(recentStable) >= 2
                    : stableSince != 0 && now - stableSince >= 1_750_000_000L;
            // Probe DH independently, but require both checks on the frame that admits the player.
            boolean horizon = false;
            if (local || waitingForLod) {
                if (firstLodCheck == 0) firstLodCheck = now;
                horizon = lodReady();
                if (horizon && firstLodReady == 0) firstLodReady = now;
            }
            // Keep a cold login behind the loading screen until several frames
            // have rendered normally. Slow hardware must not add an unbounded wait.
            boolean settled = !local || (EntryTiles.drained() && (smoothFrames >= 4 || now - received >= 8_000_000_000L));
            if (waitingForLod && settled && terrainReadyAt == 0) terrainReadyAt = now;
            // A partial or empty cache must not keep a local world behind the loading UI.
            lodGraceExpired = !horizon && endEntry != null && terrainReadyAt != 0
                    && now - terrainReadyAt >= 3_000_000_000L;
            boolean ready = skyReady && waitingForLod && (horizon || lodGraceExpired) && settled;
            if (ready && warm.waitForNearby(now)) ready = false;
            if (ENABLED && ready && local) org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                    "Entry idle decision: deferred={}, stable frames={}, missing={}", deferred, smoothFrames, nearMissing);
            if (!ready && now - received < 40_000_000_000L) return;
            // The integrated server can stream the remaining chunks after entry.
            boolean localFallback = !ready && Minecraft.getMinecraft().isIntegratedServerRunning()
                    && !(world.getChunkFromChunkCoords(cx, cz) instanceof EmptyChunk);
            warm.snapshot(now, opened, loaded, total, nearVisible, nearMissing, meshesReady, true);
            EntryRebuildTrace.end();
            EntryTiles.end();
            if (ENABLED) resources.report();
            acknowledged = true;
            if (ENABLED) ackTime = System.nanoTime();
            ru.givler.mbo.core.EntryPacketTimer.begin();
            if (ENABLED && endEntry != null) org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                    "Entry LOD band: coverage={}%, continuing in background={}, terrain ready at={} ms",
                    lodPercent, lodGraceExpired, terrainReadyAt == 0 ? -1 : (terrainReadyAt - opened) / 1_000_000L);
            if (ENABLED) org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                    "Entry nearby: API={}, visible={}, missing={}, busy queue checks={}, first LOD ready={} ms",
                    managerGetter != null, nearVisible, nearMissing, backgroundChecks,
                    firstLodReady == 0 ? -1 : (firstLodReady - opened) / 1_000_000L);
            if (ENABLED) org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                    "Entry milestones (ms from open): transfer={}, stable={}, LOD check={}, finish={}, mesh waits={}, visibility waits={}",
                    (received - opened) / 1_000_000L, firstStable == 0 ? -1 : (firstStable - opened) / 1_000_000L,
                    firstLodCheck == 0 ? -1 : (firstLodCheck - opened) / 1_000_000L, (now - opened) / 1_000_000L, meshWaits, visibilityWaits);
            if (ENABLED) org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                    "Client entry scene {} ({}/{} chunks, {} visible sections)",
                    ready ? "ready" : localFallback ? "continuing after timeout" : "timed out",
                    loaded, total, visible);
            byte result = ready ? (byte) 1 : localFallback ? WorldEntryStaging.LOCAL_FALLBACK : (byte) 3;
            handler.addToSendQueue(new C17PacketCustomPayload(WorldEntryStaging.CHANNEL, new byte[]{result}));
        }

        private boolean lodReady() {
            if (lodUnavailable) return true;
            try {
                Class<?> debugging = Class.forName("com.seibel.distanthorizons.core.config.Config$Client$Advanced$Debugging");
                Object mode = debugging.getField("rendererMode").get(null);
                if (!"DEFAULT".equals(((Enum<?>) mode.getClass().getMethod("get").invoke(mode)).name())) return true;
                Class<?> wrappers = Class.forName("com.seibel.distanthorizons.common.wrappers.world.ClientLevelWrapper");
                Object wrapper = wrappers.getMethod("getWrapper", WorldClient.class).invoke(null, world);
                if (wrapper == null) return false;
                Object level = wrappers.getMethod("getDhLevel").invoke(wrapper);
                if (level == null) return false;
                Object module = level.getClass().getField("clientside").get(level);
                Object render = ((AtomicReference<?>) module.getClass().getField("ClientRenderStateRef").get(module)).get();
                if (render == null) return false;
                Object tree = render.getClass().getField("quadtree").get(render);
                if (endEntry != null) {
                    if (coverage == null) coverage = tree.getClass().getMethod("getEntryDetailPercent");
                    lodPercent = (Integer) coverage.invoke(tree);
                    return lodPercent >= 90;
                }
                ArrayList<Object> sections = new ArrayList<>();
                tree.getClass().getMethod("populateListWithEnabledRenderSections", ArrayList.class).invoke(tree, sections);
                for (Object section : sections) {
                    Object buffer = section.getClass().getField("renderBufferContainer").get(section);
                    if (buffer != null && buffer.getClass().getField("buffersUploaded").getBoolean(buffer)) return true;
                }
                return false;
            } catch (ClassNotFoundException absent) {
                lodUnavailable = true;
                return true;
            } catch (ReflectiveOperationException unavailable) {
                lodUnavailable = true;
                org.apache.logging.log4j.LogManager.getLogger("MBO").warn("Cannot query optional DH readiness", unavailable);
                return true;
            }
        }

        @Override public boolean doesGuiPauseGame() { return false; }
        @Override protected void keyTyped(char character, int key) {}
        @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            // Region and town hints precede the first chunk. Older servers only send terrain.
            if (!artSelected && !(world.getChunkFromChunkCoords(cx, cz) instanceof EmptyChunk)) {
                SingleplayerLoading.selectArt(LoadingArt.at(world, MathHelper.floor_double(x), y, MathHelper.floor_double(z)));
                artSelected = true;
            }
            if (acknowledged) SingleplayerLoading.draw(width, height, I18n.format("mbo.loading.enter"), .99f);
            else if (received == 0 || loaded < total)
                SingleplayerLoading.draw(width, height, I18n.format("mbo.loading.chunks", loaded, total),
                        .57f + .31f * loaded / total);
            else if (waitingForLod && lodPercent >= 0) SingleplayerLoading.draw(width, height,
                    I18n.format("mbo.loading.horizon") + "  " + lodPercent + "%", .92f + .06f * lodPercent / 100f);
            else if (waitingForLod) SingleplayerLoading.draw(width, height, I18n.format("mbo.loading.horizon"), .96f);
            else SingleplayerLoading.draw(width, height, I18n.format("mbo.loading.mesh"), .92f);
        }
    }
}
