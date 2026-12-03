package ru.givler.mbo.client.gui;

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

public final class ClientEntryStaging {
    private static volatile Screen current;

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
            ByteBuffer location = ByteBuffer.wrap(bytes, 1, 32);
            double x = location.getDouble(), y = location.getDouble(), z = location.getDouble();
            float yaw = location.getFloat(), pitch = location.getFloat();
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return;
            current = new Screen(handler, mc.theWorld, x, y, z, yaw, pitch);
            EntryChunkReuse.begin(handler, mc.theWorld);
            SingleplayerLoading.stopLoadingSounds(mc);
            ReflectionHelper.setPrivateValue(NetHandlerPlayClient.class, handler, true,
                    "doneLoadingTerrain", "field_147309_h");
            current.positionCamera(mc);
            mc.displayGuiScreen(current);
            org.apache.logging.log4j.LogManager.getLogger("MBO").info("Client is preparing the entry scene");
        } else if (bytes.length == 9 && bytes[0] == EntrySeasonSync.MESSAGE && current != null
                && current.handler == handler && current.received == 0) {
            EntrySeasonSync.apply(mc.theWorld, bytes);
        } else if (bytes.length == 2 && bytes[0] == 4 && current != null
                && current.handler == handler && current.received == 0) {
            current.setRadius(bytes[1] & 255);
        } else if (bytes.length == 1 && current != null && current.handler == handler) {
            if (bytes[0] == 1) {
                current.received = System.nanoTime();
                EntryChunkReuse.transferred();
            } else if (bytes[0] == 5 || bytes[0] == 2) {
                Screen finished = current;
                current = null;
                EntryChunkReuse.entered();
                if (mc.currentScreen == finished) mc.displayGuiScreen(null);
                mc.gameSettings.sendSettingsToServer();
            }
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntryChunkReuse.tick();
        if (current == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld != current.world || mc.thePlayer == null) current = null;
        else current.positionCamera(mc);
    }

    @SubscribeEvent
    public void rendered(RenderWorldLastEvent event) {
        Screen screen = current;
        if (screen != null && !screen.acknowledged) screen.checkTerrain();
    }

    private static final class Screen extends GuiScreen {
        private final NetHandlerPlayClient handler;
        private final WorldClient world;
        private final double x, y, z;
        private final float yaw, pitch;
        private final int cx, cz;
        private int radius, total;
        private int loaded;
        private long received, lastCheck;
        private boolean acknowledged;
        private int previousVisible = -1;
        private long stableSince;
        private Method celeritasInstance, terrainComplete, visibleSections;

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
            if (now - lastCheck < 250_000_000L) return;
            lastCheck = now;
            loaded = 0;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (!(world.getChunkFromChunkCoords(cx + dx, cz + dz) instanceof EmptyChunk)) loaded++;
                }
            }
            if (received == 0) return;
            boolean meshesReady = true;
            int visible = -1;
            try {
                Object renderer = celeritasInstance == null ? null : celeritasInstance.invoke(null);
                meshesReady = celeritasInstance == null || renderer != null && (Boolean) terrainComplete.invoke(renderer);
                if (renderer != null) visible = (Integer) visibleSections.invoke(renderer);
            } catch (ReflectiveOperationException ignored) {
                celeritasInstance = null;
            }
            // A camera inside opaque terrain can legitimately see zero sections.
            boolean stable = loaded == total && meshesReady && (celeritasInstance == null
                    || visible >= 0 && previousVisible >= 0 && Math.abs(visible - previousVisible) <= Math.max(2, visible / 50));
            previousVisible = visible;
            if (!stable) stableSince = 0;
            else if (stableSince == 0) stableSince = now;
            boolean ready = stableSince != 0 && now - stableSince >= 1_750_000_000L && lodReady();
            if (!ready && now - received < 40_000_000_000L) return;
            // The integrated server can stream the remaining chunks after entry.
            boolean localFallback = !ready && Minecraft.getMinecraft().isIntegratedServerRunning()
                    && !(world.getChunkFromChunkCoords(cx, cz) instanceof EmptyChunk);
            acknowledged = true;
            org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                    "Client entry scene {} ({}/{} chunks, {} visible sections)",
                    ready ? "ready" : localFallback ? "continuing after timeout" : "timed out",
                    loaded, total, visible);
            byte result = ready ? (byte) 1 : localFallback ? WorldEntryStaging.LOCAL_FALLBACK : (byte) 3;
            handler.addToSendQueue(new C17PacketCustomPayload(WorldEntryStaging.CHANNEL, new byte[]{result}));
        }

        private boolean lodReady() {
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
                ArrayList<Object> sections = new ArrayList<>();
                tree.getClass().getMethod("populateListWithEnabledRenderSections", ArrayList.class).invoke(tree, sections);
                for (Object section : sections) {
                    Object buffer = section.getClass().getField("renderBufferContainer").get(section);
                    if (buffer != null && buffer.getClass().getField("buffersUploaded").getBoolean(buffer)) return true;
                }
                return false;
            } catch (ClassNotFoundException absent) {
                return true;
            } catch (ReflectiveOperationException unavailable) {
                return false;
            }
        }

        @Override public boolean doesGuiPauseGame() { return false; }
        @Override protected void keyTyped(char character, int key) {}
        @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            float target = acknowledged ? .98f : received == 0 ? .66f + .22f * loaded / total : .93f;
            SingleplayerLoading.draw(width, height, I18n.format("mbo.loading.world"), target);
        }
    }
}
