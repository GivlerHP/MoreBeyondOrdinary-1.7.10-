package ru.givler.mbo.client.gui;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenWorking;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.core.WorldEntryPreparation;

public final class SingleplayerLoading {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("mbo", "textures/gui/world_loading/mistlands.png");
    private static long lastFrame, gapSince, completed;
    private static long startupFrame, animationNanos, worstFrame;
    private static int frameCount, longFrames;
    private static String previousPhase, worstTransition;
    private static long readyFirstDraw;
    private static LoadingStalls stalls;
    private static boolean warmSky;
    private static final java.util.ArrayDeque<ResourceLocation> skyTextures = new java.util.ArrayDeque<>();
    private static final java.util.ArrayDeque<ResourceLocation> skyVerify = new java.util.ArrayDeque<>();
    private static int skyUploads, alreadyLoaded;
    private static final SkyPrefetch sky = new SkyPrefetch();
    private static boolean preparingLocal;
    private static final String CELERITAS = "com.gtnewhorizons.angelica.rendering.celeritas.";
    private static final String CHUNK = "org.embeddedt.embeddium.impl.render.chunk.";
    private static final String[] PRELINK = {
            CELERITAS + "AngelicaRenderSectionManager", CELERITAS + "AngelicaRenderPassConfiguration",
            CHUNK + "compile.executor.ChunkBuilder", CHUNK + "compile.executor.ChunkJobQueue",
            CELERITAS + "AngelicaChunkBuildContext", CELERITAS + "SmoothBiomeColorCache",
            CHUNK + "lists.RenderListManager", CHUNK + "occlusion.SectionLattice",
            CHUNK + "region.RenderRegionManager", CHUNK + "sorting.CutPlaneIndex",
            CHUNK + "compile.executor.ChunkJobMetricsTracker", CHUNK + "metrics.RenderSectionMetricsTracker",
            "org.embeddedt.embeddium.impl.util.suppliers.ExpiringSupplier",
            "software.bernie.geckolib3.core.processor.AnimationProcessor",
            "software.bernie.geckolib3.core.controller.AnimationController",
            "software.bernie.geckolib3.core.snapshot.BoneSnapshot",
            "software.bernie.geckolib3.core.keyframe.AnimationPoint",
            "software.bernie.geckolib3.animation.AnimationTicker",
            "software.bernie.geckolib3.renderers.geo.GeoEntityRenderer",
            "com.goodbird.npcgecko.client.model.ModelCustom",
            "com.goodbird.npcgecko.client.renderer.RenderCustomModel"
    };
    private static int nextClass;
    private static long prelinkNanos, skyNanos;
    private static boolean starting;
    private static boolean entering;
    private static float progress;

    public static void install() {
        MinecraftForge.EVENT_BUS.register(new SingleplayerLoading());
        ClientEntryStaging.install();
    }

    public static void beginStartup() {
        Minecraft mc = Minecraft.getMinecraft();
        starting = true;
        sky.reset();
        preparingLocal = warmSky = cpw.mods.fml.common.Loader.isModLoaded("angelica");
        prelinkNanos = skyNanos = 0;
        alreadyLoaded = 0;
        skyTextures.clear();
        skyVerify.clear();
        skyUploads = 0;
        entering = true;
        resetProgress();
        stopDiagnostics();
        stalls = new LoadingStalls();
        stalls.start();
        WorldEntryPreparation.begin(mc.gameSettings.renderDistanceChunks);
        stopLoadingSounds(mc);
    }

    private static void stopDiagnostics() {
        if (stalls != null) stalls.stop();
        stalls = null;
    }

    private static void resetProgress() {
        progress = .03f;
        gapSince = completed = 0;
        lastFrame = System.nanoTime();
        animationNanos = startupFrame = worstFrame = 0;
        frameCount = longFrames = 0;
        previousPhase = "start";
        worstTransition = "none";
        readyFirstDraw = 0;
    }

    static void stopLoadingSounds(Minecraft mc) {
        mc.getSoundHandler().stopSounds();
    }

    public static void endStartup() {
        starting = false;
        startupFrame = 0;
    }

    public static long startupDelay(long vanilla) {
        if (!starting || startupFrame == 0) return vanilla;
        long remaining = 16_666_667L - (System.nanoTime() - startupFrame);
        return Math.max(1L, (remaining + 500_000L) / 1_000_000L);
    }

    static void endPreparation() {
        if (!preparingLocal) return;
        preparingLocal = false;
        sky.reset();
        org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                "Entry prefetch: sky tried={}, uploaded={}, cached={}, remaining={}, sky ms={}, class loading ms={}",
                !warmSky, skyUploads, alreadyLoaded, skyTextures.size(), skyNanos / 1_000_000L, prelinkNanos / 1_000_000L);
        skyTextures.clear();
        skyVerify.clear();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void sound(PlaySoundEvent17 event) {
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        if (starting || ClientEntryStaging.active() || screen instanceof GuiConnecting
                || screen instanceof GuiDownloadTerrain) event.result = null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void screenOpening(GuiOpenEvent event) {
        GuiScreen screen = event.gui;
        if (screen == null) {
            if (entering && gapSince == 0) gapSince = System.nanoTime();
            return;
        }
        gapSince = 0;
        if (screen instanceof GuiConnecting || screen instanceof GuiDownloadTerrain || ClientEntryStaging.owns(screen)) {
            if (!entering) resetProgress();
            entering = true;
            stopLoadingSounds(Minecraft.getMinecraft());
        } else if (!(screen instanceof GuiScreenWorking)) {
            stopDiagnostics();
            endPreparation();
            entering = starting = false;
            completed = 0;
        }
    }

    static boolean readyOverlayActive(long now) {
        if (completed == 0) return false;
        // Start fading only after the first world frame actually reaches the overlay.
        // Keep a bounded fallback for a hidden HUD or another mod cancelling the overlay.
        return readyFirstDraw == 0 ? now - completed < 500_000_000L
                : now - readyFirstDraw < 250_000_000L;
    }

    static void finish(boolean success) {
        stopDiagnostics();
        if (frameCount > 0)
            org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                    "Loading animation: frames={}, over 50 ms={}, max gap={} ms at {}, completed={}",
                    frameCount, longFrames, worstFrame / 1_000_000L, worstTransition, success);
        endPreparation();
        starting = entering = false;
        readyFirstDraw = 0;
        completed = success ? System.nanoTime() : 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void overlay(net.minecraftforge.client.event.RenderGameOverlayEvent.Post event) {
        if (event.type != net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.ALL
                || Minecraft.getMinecraft().currentScreen != null) return;
        int w = event.resolution.getScaledWidth(), h = event.resolution.getScaledHeight();
        long now = System.nanoTime();
        if (readyOverlayActive(now)) {
            if (readyFirstDraw == 0) readyFirstDraw = now;
            draw(w, h, I18n.format("mbo.loading.ready"), 1f);
        } else if (entering) {
            if (gapSince == 0) gapSince = now;
            if (!starting && !ClientEntryStaging.active() && !ClientEntryStaging.localPause()
                    && now - gapSince > 350_000_000L) finish(false);
            else draw(w, h, I18n.format("mbo.loading.terrain"), progress);
        }
    }

    @SubscribeEvent
    public void terrainDraw(GuiScreenEvent.DrawScreenEvent.Pre event) {
        if (preparingLocal && (event.gui instanceof GuiConnecting || event.gui instanceof GuiScreenWorking
                || event.gui instanceof GuiDownloadTerrain)) prepareFrame(Minecraft.getMinecraft());
        if (event.gui instanceof GuiConnecting) {
            java.util.List<?> buttons = cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(
                    GuiScreen.class, event.gui, "buttonList", "field_146292_n");
            int barY = event.gui.height * 4 / 5;
            for (Object item : buttons) {
                int buttonY = ((net.minecraft.client.gui.GuiButton) item).yPosition;
                if (buttonY < barY + 12 && buttonY + 20 > barY - 20) barY = buttonY - 17;
            }
            draw(event.gui.width, event.gui.height, I18n.format("connect.connecting"), .12f, barY);
            for (Object button : buttons)
                ((net.minecraft.client.gui.GuiButton) button).drawButton(Minecraft.getMinecraft(), event.mouseX, event.mouseY);
        } else if (event.gui instanceof GuiDownloadTerrain || entering && event.gui instanceof GuiScreenWorking) {
            draw(event.gui.width, event.gui.height, I18n.format("mbo.loading.terrain"), .56f);
        } else return;
        event.setCanceled(true);
    }

    public static boolean drawStartup(boolean handled) {
        if (!starting && !entering) return handled;
        startupFrame = System.nanoTime();
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution resolution = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int total = starting ? WorldEntryPreparation.total() : 0;
        int chunks = WorldEntryPreparation.loaded();
        if (preparingLocal) prepareFrame(mc);
        draw(resolution.getScaledWidth(), resolution.getScaledHeight(),
                total == 0 ? I18n.format("mbo.loading.world") : I18n.format("mbo.loading.chunks", chunks, total),
                total == 0 ? .1f : .15f + .35f * chunks / total);
        return true;
    }

    // Resource access and GL uploads stay on the client thread. Only PNG decoding is asynchronous.
    static boolean finishSkyFrame() {
        if (!preparingLocal) return true;
        Minecraft mc = Minecraft.getMinecraft();
        if (warmSky) {
            warmSky = false;
            prepareSky();
        }
        if (!skyTextures.isEmpty() || sky.pending()) {
            prepareFrame(mc);
            return false;
        }
        // Metadata and oversized PNGs deliberately bypass the asynchronous decoder.
        // Let vanilla handle these on the GL thread, one missing texture per frame.
        while (!skyVerify.isEmpty()) {
            ResourceLocation key = skyVerify.removeFirst();
            if (mc.getTextureManager().getTexture(key) != null) continue;
            long start = System.nanoTime();
            try {
                if (mc.getTextureManager().loadTexture(key, new net.minecraft.client.renderer.texture.SimpleTexture(key)))
                    skyUploads++;
            } catch (RuntimeException failure) {
                org.apache.logging.log4j.LogManager.getLogger("MBO").warn("Sky prefetch skipped " + key, failure);
            }
            skyNanos += System.nanoTime() - start;
            return false;
        }
        endPreparation();
        return true;
    }

    private static void prepareFrame(Minecraft mc) {
        long start = System.nanoTime();
        if (warmSky && WorldEntryPreparation.total() > 0) {
            warmSky = false;
            prepareSky();
            skyNanos += System.nanoTime() - start;
        } else if (!skyTextures.isEmpty() || sky.pending()) {
            try {
                if (sky.uploadReady(mc)) skyUploads++;
                if (System.nanoTime() - start < 4_000_000L && sky.hasRoom() && !skyTextures.isEmpty()) {
                    ResourceLocation texture = skyTextures.removeFirst();
                    if (mc.getTextureManager().getTexture(texture) == null) sky.submit(mc, texture);
                    else alreadyLoaded++;
                }
            } catch (java.io.IOException | RuntimeException unavailable) {
                skyTextures.clear();
                sky.reset();
                org.apache.logging.log4j.LogManager.getLogger("MBO").warn("Sky prefetch stopped", unavailable);
            }
            skyNanos += System.nanoTime() - start;
        } else if (nextClass < PRELINK.length) {
            String name = PRELINK[nextClass++];
            try {
                // Load and transform without running a static initializer or creating GL resources.
                Class.forName(name, false, SingleplayerLoading.class.getClassLoader());
            } catch (ClassNotFoundException | LinkageError incompatible) {
                org.apache.logging.log4j.LogManager.getLogger("MBO").debug("Skipped entry preload {}", name);
            }
            prelinkNanos += System.nanoTime() - start;
        }
    }

    // Populate Angelica's own cache on the GL thread while the integrated server prepares terrain.
    private static void prepareSky() {
        if (!cpw.mods.fml.common.Loader.isModLoaded("angelica")) return;
        try {
            Class<?> sky = Class.forName("com.prupe.mcpatcher.sky.SkyRenderer");
            java.lang.reflect.Field enabled = sky.getDeclaredField("enable");
            enabled.setAccessible(true);
            if (!enabled.getBoolean(null)) return;
            java.lang.reflect.Method entry = sky.getDeclaredMethod("getWorldEntry", int.class);
            entry.setAccessible(true);
            Object worldSky = entry.invoke(null, WorldEntryPreparation.dimension());
            java.lang.reflect.Field unload = sky.getDeclaredField("unloadTextures");
            unload.setAccessible(true);
            if (unload.getBoolean(null)) return;
            java.lang.reflect.Field textures = worldSky.getClass().getDeclaredField("textures");
            textures.setAccessible(true);
            java.util.List<ResourceLocation> pending = new java.util.ArrayList<>();
            for (Object resource : (Iterable<?>) textures.get(worldSky)) {
                if (resource instanceof ResourceLocation) pending.add((ResourceLocation)resource);
            }
            // Prefer the base sky over optional flares when only a few frames remain.
            pending.sort(java.util.Comparator.comparingInt(location ->
                    location.getResourcePath().contains("sky_box") ? 0 : 1));
            for (ResourceLocation resource : pending) {
                skyTextures.add(resource);
                skyVerify.add(resource);
            }
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            org.apache.logging.log4j.LogManager.getLogger("MBO").debug("Sky preload unavailable", unavailable);
        }
    }

    static void draw(int width, int height, String label, float target) {
        draw(width, height, label, target, height * 4 / 5);
    }

    private static void draw(int width, int height, String label, float target, int y) {
        Minecraft mc = Minecraft.getMinecraft();
        long now = System.nanoTime();
        long gap = Math.max(0L, now - lastFrame);
        String phase = starting ? "server" : target >= 1 ? "ready" : target >= .99f ? "sync"
                : target >= .96f ? "lod" : target >= .92f ? "mesh" : target >= .57f ? "chunks" : "connection";
        if (frameCount++ > 0) {
            if (gap > worstFrame) {
                worstFrame = gap;
                worstTransition = previousPhase + " -> " + phase;
            }
            if (gap > 50_000_000L) longFrames++;
            if (gap > 200_000_000L)
                org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                        "Loading gap {} ms: {} -> {}", gap / 1_000_000L, previousPhase, phase);
        }
        previousPhase = phase;
        if (stalls != null) stalls.draw(phase);
        // A blocking world load must not fling the ash and mist across the next frame.
        animationNanos += Math.min(gap, 50_000_000L);
        float weight = (float) (1 - Math.exp(-Math.min(gap, 80_000_000L) / 160_000_000.0));
        lastFrame = now;
        progress = target >= 1 ? 1 : progress + Math.max(0, target - progress) * weight;
        int span = Math.min(width - 36, Math.min(310, Math.max(190, width * 3 / 5)));
        int x = (width - span) / 2;
        int end = x + Math.round(span * progress);
        GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDepthMask(false);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            mc.getTextureManager().bindTexture(BACKGROUND);
            double time = animationNanos / 1.0e9;
            float alpha = completed == 0 || readyFirstDraw == 0 ? 1f
                    : Math.min(1f, Math.max(0f, (250_000_000L - (now-readyFirstDraw)) / 190_000_000f));
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glColor4f(1, 1, 1, alpha);
            int artWidth = Math.max(width, (int)Math.ceil(height * 16.0 / 9)) + 12;
            int artHeight = (int)Math.ceil(artWidth * 9.0 / 16);
            GL11.glPushMatrix();
            GL11.glTranslatef((width-artWidth)*.69f + 5f*(float)Math.sin(time*.095), 0, 0);
            Gui.func_152125_a(0, 0, 0, 0, 16, 9, artWidth, artHeight, 16, 9);
            GL11.glPopMatrix();
            atmosphere(width, height, time, alpha);
            if (alpha < .8f) return;
            Gui.drawRect(x-8, y-20, x+span+8, y+11, 0x88041019);
            Gui.drawRect(x-1, y-1, x+span+1, y+5, 0xff917255);
            Gui.drawRect(x, y, x+span, y+4, 0xff14232c);
            Gui.drawRect(x, y, end, y+4, 0xffbc8946);
            Gui.drawRect(x, y, end, y+1, 0xffffdf9b);
            int glint = x + (int)((animationNanos / 8_000_000L) % (end-x+16));
            if (glint > x && glint < end) Gui.drawRect(Math.max(x, glint-6), y, glint, y+3, 0x70ffe1aa);
            for (int point : new int[]{x, end, x+span}) {
                int color = point <= end ? 0xffffdb9d : 0xffac8966;
                for (int i = -3; i <= 3; i++)
                    Gui.drawRect(point-3+Math.abs(i), y+2+i, point+4-Math.abs(i), y+3+i, color);
            }
            String percent = Math.round(progress * 100) + "%";
            mc.fontRenderer.drawStringWithShadow(mc.fontRenderer.trimStringToWidth(label, span-36), x, y-14, 0xffeed9);
            mc.fontRenderer.drawStringWithShadow(percent, x+span-mc.fontRenderer.getStringWidth(percent), y-14, 0xffcc86);
            if (!(mc.currentScreen instanceof GuiConnecting) && height - y >= 36) {
                String tip = I18n.format("mbo.loading.tip" + (int)(time / 7 % 3));
                int length = mc.fontRenderer.getStringWidth(tip);
                if (length < width - 16)
                    mc.fontRenderer.drawStringWithShadow(tip, (width-length)/2, y+19, 0xd1d9d9);
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    // One untextured batch for mist ribbons and drifting ash.
    private static void atmosphere(int w, int h, double time, float opacity) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        net.minecraft.client.renderer.Tessellator t = net.minecraft.client.renderer.Tessellator.instance;
        int shade = GL11.glGetInteger(GL11.GL_SHADE_MODEL);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        t.startDrawingQuads();
        for (int i = 0; i < 18; i++) {
            double x = w * ((i * .618 + time * (.005 + i%3*.002)) % 1.6 - .3);
            double y = h * (.43 + (i*7%17)*.018 + .015*Math.sin(i+time*.17));
            for (int dx = -1; dx <= 1; dx += 2) {
                for (int dy = -1; dy <= 1; dy += 2) {
                    double a = x + dx*w*.28, b = y + dy*h*.06;
                    t.setColorRGBA(179, 209, 222, (int)(opacity*31));
                    t.addVertex(x,y,0);
                    t.setColorRGBA(179, 209, 222, 0);
                    if (dx == dy) t.addVertex(x,b,0); else t.addVertex(a,y,0);
                    t.addVertex(a,b,0);
                    if (dx == dy) t.addVertex(a,y,0); else t.addVertex(x,b,0);
                }
            }
        }
        for (int i = 0; i < 36; i++) {
            double phase = (i*.347 + time*(.026+i%5*.004)) % 1;
            double x = w*((i*.618+time*.009)%1) + 5*Math.sin(i+time*.6);
            double y = h*(1-phase*.6);
            t.setColorRGBA(255, 219, 156, (int)(opacity*168*Math.sin(phase*Math.PI)));
            t.addVertex(x,y,0); t.addVertex(x,y+1,0);
            t.addVertex(x+1,y+1,0); t.addVertex(x+1,y,0);
        }
        t.draw();
        GL11.glShadeModel(shade);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1,1,1,1);
    }
}
