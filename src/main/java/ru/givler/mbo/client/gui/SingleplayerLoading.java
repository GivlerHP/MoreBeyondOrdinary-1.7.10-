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
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.core.LoadingArt;
import ru.givler.mbo.core.WorldEntryPreparation;

public final class SingleplayerLoading {
    private static final LoadingMist mist = new LoadingMist();
    // Null means that no destination has been received yet, even if the actual art will be VALLEY.
    private static LoadingArt background, previousArt;
    private static long transitionStart, revealStart;
    private static boolean armorNext;
    private static long lastFrame, gapSince, completed;
    private static long startupFrame, animationNanos, worstFrame;
    private static int frameCount, longFrames;
    private static String previousPhase, worstTransition;
    private static long readyFirstDraw, fadeNanos;
    private static final long FADE_END = 430_000_000L;
    private static boolean menuSkyChecked;
    private static LoadingStalls stalls;
    private static boolean warmSky;
    private static ResourceLocation nodeAtlas;
    private static final java.util.ArrayDeque<ResourceLocation> skyTextures = new java.util.ArrayDeque<>();
    private static final java.util.ArrayDeque<ResourceLocation> skyVerify = new java.util.ArrayDeque<>();
    private static int skyUploads, alreadyLoaded;
    private static final SkyPrefetch sky = new SkyPrefetch();
    private static boolean preparingLocal;
    private static final String CELERITAS = "com.gtnewhorizons.angelica.rendering.celeritas.";
    private static final String CHUNK = "org.embeddedt.embeddium.impl.render.chunk.";
    private static final String INVENTORY = "com.gtnewhorizon.gtnhlib.inventory.";
    private static final String DH = "com.seibel.distanthorizons.";
    private static final String[] PRELINK = {
            CELERITAS + "AngelicaRenderSectionManager", CELERITAS + "AngelicaRenderPassConfiguration",
            CHUNK + "compile.executor.ChunkBuilder", CHUNK + "compile.executor.ChunkJobQueue",
            CELERITAS + "AngelicaChunkBuildContext", CELERITAS + "SmoothBiomeColorCache",
            CHUNK + "lists.RenderListManager", CHUNK + "occlusion.SectionLattice",
            CHUNK + "region.RenderRegionManager", CHUNK + "sorting.CutPlaneIndex",
            CHUNK + "compile.executor.ChunkJobMetricsTracker", CHUNK + "metrics.RenderSectionMetricsTracker",
            CHUNK + "compile.executor.ChunkJobTyped", CHUNK + "data.SectionRenderDataStorage",
            CHUNK + "lists.ChunkRenderList", CHUNK + "lists.VisibleChunkCollector",
            CHUNK + "region.RenderRegion", CHUNK + "region.RenderRegionManager$MeshUploader",
            CELERITAS + "world.cloned.ClonedChunkSection", CELERITAS + "world.WorldSlice",
            CELERITAS + "TerrainVertexFormats", CHUNK + "RenderSectionManager",
            "com.gtnewhorizons.angelica.rendering.particles.ParticleDescriptorRegistry",
            "com.gtnewhorizons.angelica.rendering.particles.ParticleInstancer",
            "com.gtnewhorizons.angelica.iris.ImmediateExtendedAttribs",
            DH + "core.render.renderer.LodRenderer", DH + "core.render.RenderBufferHandler",
            DH + "common.render.openGl.GlDhTerrainRenderer", DH + "common.render.openGl.GlDhMetaRenderer",
            DH + "common.render.openGl.glObject.buffer.GLVertexBuffer",
            DH + "common.render.openGl.generic.GlGenericObjectRenderer",
            // Only link classes. NEI's plugin loader needs its per-world state first.
            "codechicken.nei.ItemPanels", "codechicken.nei.LayoutManager",
            "codechicken.nei.NEIClientConfig", "codechicken.nei.CollapsibleItems",
            "org.embeddedt.embeddium.impl.util.suppliers.ExpiringSupplier",
            "software.bernie.geckolib3.core.processor.AnimationProcessor",
            "software.bernie.geckolib3.core.controller.AnimationController",
            "software.bernie.geckolib3.core.snapshot.BoneSnapshot",
            "software.bernie.geckolib3.core.keyframe.AnimationPoint",
            "software.bernie.geckolib3.animation.AnimationTicker",
            "software.bernie.geckolib3.renderers.geo.GeoEntityRenderer",
            "com.goodbird.npcgecko.client.model.ModelCustom",
            "com.goodbird.npcgecko.client.renderer.RenderCustomModel",
            // The first player tick otherwise transforms these classes on both
            // client and server. Link without dispatching an inventory event.
            "it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap",
            "it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap",
            "com.gtnewhorizon.gtnhlib.eventhandlers.PlayerInventoryEventHandler",
            "com.gtnewhorizon.gtnhlib.client.PlayerInventoryClientHelper",
            INVENTORY + "InventoryEventPoster", INVENTORY + "InventoryEventListeners",
            INVENTORY + "PlayerInvState", INVENTORY + "PlayerInventoryScanner",
            INVENTORY + "InventoryDiffer", INVENTORY + "InventoryDiffer$DeltaConsumer"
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
        nodeAtlas = null;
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

    public static void collectOutsideEntry() {
        if (!starting && !entering) System.gc();
    }

    // The normal sky pass calls bindTexture, which would synchronously decode
    // a second copy of an image still in flight on the PNG worker.
    public static boolean preparingSky() {
        return preparingLocal && entering && ClientEntryStaging.active();
    }

    static void presentConnection(Minecraft mc) {
        // GameJoin, the first chunk batch and the first terrain pass can all run
        // in a single game loop. Present between them, outside the world render.
        if (entering && mc.loadingScreen != null && System.nanoTime() - lastFrame >= 33_333_333L)
            mc.loadingScreen.resetProgresAndWorkingMessage("");
    }

    private static void stopDiagnostics() {
        if (stalls != null) stalls.stop();
        stalls = null;
    }

    private static void resetProgress() {
        background = previousArt = null;
        transitionStart = revealStart = 0;
        progress = .03f;
        gapSince = completed = 0;
        lastFrame = System.nanoTime();
        animationNanos = startupFrame = worstFrame = 0;
        frameCount = longFrames = 0;
        previousPhase = "start";
        worstTransition = "none";
        readyFirstDraw = fadeNanos = 0;
    }

    static void stopLoadingSounds(Minecraft mc) {
        mc.getSoundHandler().stopSounds();
    }

    public static GuiScreen localConnectionScreen() {
        if (!starting || !entering) return null;
        return new GuiScreenWorking() {
            private long loginStarted;
            @Override public boolean doesGuiPauseGame() { return false; }
            @Override protected void keyTyped(char key, int code) {}
            @Override public void updateScreen() {
                super.updateScreen();
                if (mc.currentScreen != this || mc.theWorld != null || !entering
                        || !ru.givler.mbo.core.LocalEntryPause.paused(mc.getIntegratedServer())) return;
                long now = System.nanoTime();
                if (loginStarted == 0) loginStarted = now;
                if (now - loginStarted < 30_000_000_000L) return;
                // Before GameJoin there is no player, so getNetHandler() is still null.
                net.minecraft.network.NetworkManager connection = cpw.mods.fml.relauncher.ReflectionHelper
                        .getPrivateValue(Minecraft.class, mc, "myNetworkManager", "field_71453_ak");
                net.minecraft.util.ChatComponentTranslation reason =
                        new net.minecraft.util.ChatComponentTranslation("mbo.loading.login_timeout");
                org.apache.logging.log4j.LogManager.getLogger("MBO").warn("Local login timed out before GameJoin");
                if (connection != null && connection.isChannelOpen()) connection.closeChannel(reason);
                finish(false);
                mc.loadWorld(null);
                mc.displayGuiScreen(new net.minecraft.client.gui.GuiDisconnected(
                        new net.minecraft.client.gui.GuiMainMenu(), "connect.failed", reason));
            }
        };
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
        if (nodeAtlas != null) org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                "Entry node atlas resident={}", Minecraft.getMinecraft().getTextureManager().getTexture(nodeAtlas) != null);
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
        // MCPatcher validates every sky layer by decoding its PNG synchronously.
        // Populate its own overworld metadata cache once before the first menu.
        if (!menuSkyChecked && screen != null && (screen instanceof net.minecraft.client.gui.GuiMainMenu
                || "lumien.custommainmenu.gui.GuiCustom".equals(screen.getClass().getName()))) {
            menuSkyChecked = true;
            prepareSky(0, false);
        }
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
            readyFirstDraw = fadeNanos = 0;
        }
    }

    static boolean readyOverlayActive(long now) {
        if (completed == 0) return false;
        // Start fading only after the first world frame actually reaches the overlay.
        // Keep a bounded fallback for a hidden HUD or another mod cancelling the overlay.
        if (readyFirstDraw == 0) return now - completed < 1_000_000_000L;
        return fadeNanos < FADE_END && now - readyFirstDraw < 2_000_000_000L;
    }

    static void finish(boolean success) {
        stopDiagnostics();
        if (frameCount > 0)
            org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                    "Loading animation: frames={}, over 50 ms={}, max gap={} ms at {}, completed={}",
                    frameCount, longFrames, worstFrame / 1_000_000L, worstTransition, success);
        endPreparation();
        starting = entering = false;
        readyFirstDraw = fadeNanos = 0;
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
            if (!starting && !ClientEntryStaging.active() && !ClientEntryStaging.localPause()) {
                // Vanilla portal transfers have no entry packet. Wait for the client world and position.
                Minecraft mc = Minecraft.getMinecraft();
                if (background == null && mc.thePlayer != null && mc.theWorld != null
                        && mc.thePlayer.worldObj == mc.theWorld) {
                    int x = MathHelper.floor_double(mc.thePlayer.posX);
                    int z = MathHelper.floor_double(mc.thePlayer.posZ);
                    if (mc.theWorld.getChunkProvider().chunkExists(x >> 4, z >> 4)
                            && !(mc.theWorld.getChunkFromBlockCoords(x,z) instanceof EmptyChunk))
                        selectArt(LoadingArt.at(mc.theWorld, x, mc.thePlayer.posY, z));
                }
                if (now - gapSince > 350_000_000L) {
                    finish(mc.theWorld != null && mc.thePlayer != null && background != null);
                    if (completed != 0) {
                        readyFirstDraw = now;
                        draw(w, h, I18n.format("mbo.loading.ready"), 1f);
                    }
                    return;
                }
            }
            draw(w, h, I18n.format("mbo.loading.terrain"), progress);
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
            // The provider alone identifies this single-biome dimension, even before its first chunk.
            if (background == null && event.gui instanceof GuiDownloadTerrain
                    && LoadingArt.isOuterLands(Minecraft.getMinecraft().theWorld))
                selectArt(LoadingArt.ELDRITCH_CRAB);
            draw(event.gui.width, event.gui.height, I18n.format("mbo.loading.terrain"), .56f);
        } else return;
        event.setCanceled(true);
    }

    public static boolean drawStartup(boolean handled) {
        if (!starting && !entering) return handled;
        startupFrame = System.nanoTime();
        Minecraft mc = Minecraft.getMinecraft();
        if (!starting && ClientEntryStaging.owns(mc.currentScreen)) {
            // An extra presentation between packet batches must keep the current
            // art and progress label. Don't run texture uploads twice per frame.
            mc.currentScreen.drawScreen(0, 0, 0f);
            return true;
        }
        ScaledResolution resolution = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        if (preparingLocal) prepareFrame(mc);
        if (!starting) {
            draw(resolution.getScaledWidth(), resolution.getScaledHeight(), I18n.format("mbo.loading.terrain"), .56f);
            return true;
        }
        int total = WorldEntryPreparation.total();
        int chunks = WorldEntryPreparation.loaded();
        if (background == null) selectArt(WorldEntryPreparation.entryArt());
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
            prepareSky(WorldEntryPreparation.dimension(), true);
        }
        if (!skyTextures.isEmpty() || sky.pending()) {
            prepareFrame(mc);
            return false;
        }
        // Invalid metadata and oversized PNGs bypass the asynchronous decoder.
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
        if (nodeAtlas == null && WorldEntryPreparation.needsNodeTexture()) {
            // TileNodeRenderer binds this 2048x2048 atlas even before its distance test.
            // Give the worker a head start before the first tile render.
            nodeAtlas = new ResourceLocation("thaumcraft", "textures/misc/nodes.png");
            skyTextures.addFirst(nodeAtlas);
        }
        if (warmSky && WorldEntryPreparation.total() > 0) {
            warmSky = false;
            prepareSky(WorldEntryPreparation.dimension(), true);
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
        }
        // The PNG worker can be busy for hundreds of frames. Use spare time on
        // those frames to link one class without running static GL initializers.
        if (nextClass < PRELINK.length && System.nanoTime() - start < 4_000_000L) {
            start = System.nanoTime();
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
    private static void prepareSky(int dimension, boolean enqueue) {
        if (!cpw.mods.fml.common.Loader.isModLoaded("angelica")) return;
        try {
            Class<?> sky = Class.forName("com.prupe.mcpatcher.sky.SkyRenderer");
            java.lang.reflect.Field enabled = sky.getDeclaredField("enable");
            enabled.setAccessible(true);
            if (!enabled.getBoolean(null)) return;
            java.lang.reflect.Method entry = sky.getDeclaredMethod("getWorldEntry", int.class);
            entry.setAccessible(true);
            Object worldSky = entry.invoke(null, dimension);
            if (!enqueue) return;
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

    static void selectArt(LoadingArt art) {
        if (art == null) return;
        if (art == LoadingArt.ELDRITCH_CRAB) {
            // Server preloading and the client chunk can both announce the same visit.
            if (background == LoadingArt.ELDRITCH_CRAB || background == LoadingArt.ELDRITCH_ARMOR) return;
            if (armorNext) art = LoadingArt.ELDRITCH_ARMOR;
            armorNext = !armorNext;
        }
        selectExactArt(art);
    }

    // A configured region names a specific illustration, including either labyrinth variant.
    static void selectExactArt(LoadingArt art) {
        if (background == art) return;
        previousArt = background;
        if (background == null) revealStart = animationNanos;
        background = art;
        transitionStart = animationNanos;
    }

    private static void drawArt(Minecraft mc, float alpha) {
        float mix = previousArt == null ? 1f
                : Math.min(1f, (animationNanos - transitionStart) / 450_000_000f);
        if (mix < 1f) {
            mc.getTextureManager().bindTexture(previousArt.texture);
            GL11.glColor4f(1, 1, 1, alpha);
            Gui.func_152125_a(0, 0, 0, 0, 16, 9, LoadingArt.WIDTH, LoadingArt.HEIGHT, 16, 9);
        }
        mc.getTextureManager().bindTexture(background.texture);
        GL11.glColor4f(1, 1, 1, alpha * mix);
        Gui.func_152125_a(0, 0, 0, 0, 16, 9, LoadingArt.WIDTH, LoadingArt.HEIGHT, 16, 9);
    }

    static void draw(int width, int height, String label, float target) {
        draw(width, height, label, target, height * 4 / 5);
    }

    private static int opacity(int color, float alpha) {
        return (color & 0x00ffffff) | (Math.round((color >>> 24) * alpha) << 24);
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
        // A slow first world frame must not consume the entire fade.
        if (readyFirstDraw != 0 && lastFrame >= readyFirstDraw) fadeNanos += Math.min(gap, 33_333_333L);
        // A blocking world load must not fling particles across the next frame.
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
            double time = animationNanos / 1.0e9;
            float fade = Math.max(0f, Math.min(1f, (fadeNanos - 80_000_000L) / 350_000_000f));
            float alpha = 1 - fade * fade * (3 - 2 * fade);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            float scale = Math.max((float)width / LoadingArt.WIDTH, (float)height / LoadingArt.HEIGHT);
            GL11.glPushMatrix();
            try {
                GL11.glTranslatef((width-LoadingArt.WIDTH*scale)*.5f, (height-LoadingArt.HEIGHT*scale)*.5f, 0);
                GL11.glScalef(scale, scale, 1);
                float reveal = 0;
                if (background != null) {
                    reveal = Math.min(1f, (animationNanos-revealStart)/(float)LoadingMist.REVEAL_NANOS);
                    // Short transfers finish the reveal within the existing world fade. Never hold up login.
                    if (readyFirstDraw != 0)
                        reveal = Math.max(reveal, Math.min(1f, fadeNanos/240_000_000f));
                    drawArt(mc, alpha);
                    LoadingAtmosphere.draw(background, time, alpha);
                }
                if (reveal < 1f) mist.draw(time, reveal, alpha);
            } finally {
                GL11.glPopMatrix();
            }
            float ui = Math.max(0f, 1f - fade * 2f);
            if (ui < .02f) return;
            Gui.drawRect(x-8, y-20, x+span+8, y+11, opacity(0xad041019, ui));
            Gui.drawRect(x-1, y-1, x+span+1, y+5, opacity(0xff917255, ui));
            Gui.drawRect(x, y, x+span, y+4, opacity(0xff14232c, ui));
            Gui.drawRect(x, y, end, y+4, opacity(0xffbc8946, ui));
            Gui.drawRect(x, y, end, y+1, opacity(0xffffdf9b, ui));
            int glint = x + (int)((animationNanos / 8_000_000L) % (span+16));
            if (glint > x && glint < end) Gui.drawRect(Math.max(x, glint-6), y, glint, y+3, opacity(0x70ffe1aa, ui));
            for (int point : new int[]{x, end, x+span}) {
                int color = opacity(point <= end ? 0xffffdb9d : 0xffac8966, ui);
                for (int i = -3; i <= 3; i++)
                    Gui.drawRect(point-3+Math.abs(i), y+2+i, point+4-Math.abs(i), y+3+i, color);
            }
            String percent = Math.round(progress * 100) + "%";
            // Gui.drawRect disables blending. Cut out transparent pixels in the Unicode glyph atlas.
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1f * ui);
            GL11.glEnable(GL11.GL_BLEND);
            mc.fontRenderer.drawStringWithShadow(mc.fontRenderer.trimStringToWidth(label, span-36), x, y-14, opacity(0xffffeed9, ui));
            mc.fontRenderer.drawStringWithShadow(percent, x+span-mc.fontRenderer.getStringWidth(percent), y-14, opacity(0xffffcc86, ui));
            if (!(mc.currentScreen instanceof GuiConnecting) && height - y >= 36) {
                String tip = I18n.format("mbo.loading.tip" + (int)(time / 7 % 3));
                int length = mc.fontRenderer.getStringWidth(tip);
                if (length < width - 16) {
                    int left = (width - length) / 2;
                    Gui.drawRect(left - 5, y + 16, left + length + 5, y + 30, opacity(0xad041019, ui));
                    GL11.glEnable(GL11.GL_BLEND);
                    mc.fontRenderer.drawStringWithShadow(tip, left, y+19, opacity(0xffe1e6e6, ui));
                }
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

}
