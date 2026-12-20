package ru.givler.mbo.client.gui;


import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.eventhandler.EventPriority;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraft.client.settings.KeyBinding;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.concurrent.ArrayBlockingQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.cutscene.*;

public final class GuiCutscene extends GuiScreen {
    private static boolean consumeSpace;

    private static void releaseSkipKey(Minecraft game) {
        if (!consumeSpace) return;
        if (!Keyboard.isKeyDown(Keyboard.KEY_SPACE)) {
            consumeSpace = false;
            return;
        }
        KeyBinding.setKeyBindState(Keyboard.KEY_SPACE, false);
        KeyBinding jump = game.gameSettings.keyBindJump;
        if (jump.getKeyCode() == Keyboard.KEY_SPACE) {
            while (jump.isPressed()) { /* discard queued repeats */ }
            if (game.thePlayer != null && game.thePlayer.movementInput != null)
                game.thePlayer.movementInput.jump = false;
        }
    }

    public static final class Controller implements Cutscenes.Receiver {
        private boolean startup;
        private int menuTicks;
        private GuiCutscene pending;
        private java.lang.reflect.Field profile;

        // RPGSystem retries the same mandatory form every tick. Leave profile views alone.
        private boolean characterCreation(GuiScreen screen) {
            if (screen == null || !screen.getClass().getName().equals(
                    "by.jackraidenph.rpgsystem.gui.CharacterGUI")) return false;
            try {
                if (profile == null) {
                    profile = screen.getClass().getDeclaredField("profile");
                    profile.setAccessible(true);
                }
                return profile.get(screen) == null;
            } catch (ReflectiveOperationException | SecurityException incompatible) {
                return false;
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void opening(GuiOpenEvent event) {
            if (characterCreation(event.gui) && (pending != null
                    || Minecraft.getMinecraft().currentScreen instanceof GuiCutscene
                    || ClientEntryStaging.active() || SingleplayerLoading.readyOverlayActive(System.nanoTime())))
                event.setCanceled(true);
        }

        @SubscribeEvent public void beforeMovement(TickEvent.PlayerTickEvent event) {
            if (consumeSpace && event.side.isClient() && event.phase == TickEvent.Phase.START
                    && event.player == Minecraft.getMinecraft().thePlayer)
                releaseSkipKey(Minecraft.getMinecraft());
        }
        private SceneCamera rendering;
        @SubscribeEvent public void render(TickEvent.RenderTickEvent event) {
            if (rendering != null) {
                rendering.restore();
                rendering = null;
            }
            if (event.phase != TickEvent.Phase.START) return;
            GuiScreen screen = Minecraft.getMinecraft().currentScreen;
            if (!(screen instanceof GuiCutscene)) return;
            GuiCutscene gui = (GuiCutscene)screen;
            if (gui.eye == null || gui.closed) return;
            if (camera.busy() || !gui.eye.begin(gui.elapsed())) {
                gui.exit(false);
                return;
            }
            rendering = gui.eye;
            gui.beginPlayback();
        }
        private final ru.givler.mbo.cutscene.CameraCompat camera = new ru.givler.mbo.cutscene.CameraCompat();

        private boolean cameraBusy(Minecraft game) {
            if (game.renderViewEntity != null && game.renderViewEntity != game.thePlayer) return true;
            return camera.busy();
        }

        public static void register() {
            Controller controller = new Controller();
            Cutscenes.client = controller;
            FMLCommonHandler.instance().bus().register(controller);
            MinecraftForge.EVENT_BUS.register(controller);
        }

        public void receive(final net.minecraft.network.INetHandler sender, final long token, final String json) {
            final Minecraft game = Minecraft.getMinecraft();
            game.func_152344_a(new Runnable() {
                public void run() {
                    if (game.getNetHandler() != sender) return;
                    if (pending != null && pending.token == token) pending = null;
                    if (game.currentScreen instanceof GuiCutscene) {
                        GuiCutscene old = (GuiCutscene)game.currentScreen;
                        if (old.token == token || !json.isEmpty()) old.exit(false);
                    }
                    if (json.isEmpty()) return;
                    try {
                        pending = new GuiCutscene(Scene.decode(json), token, null, game.getNetHandler());
                    } catch (RuntimeException e) {
                        Cutscenes.LOG.error("Invalid scene", e);
                        if (game.getNetHandler() != null) Cutscenes.finish(token, false);
                    }
                }
            });
        }
        @SubscribeEvent public void tick(TickEvent.ClientTickEvent event) {
            if (consumeSpace) releaseSkipKey(Minecraft.getMinecraft());
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft game = Minecraft.getMinecraft();
            GuiScreen screen = game.currentScreen;
            if (pending != null) {
                if (pending.connection == null || game.getNetHandler() != pending.connection) pending = null;
                else if (System.nanoTime() - pending.created > 10000000000L) {
                    Cutscenes.finish(pending.token, false);
                    pending = null;
                } else if (game.thePlayer != null && game.theWorld != null
                        && (screen == null || characterCreation(screen))
                        && !ClientEntryStaging.active() && !SingleplayerLoading.readyOverlayActive(System.nanoTime())
                        && !cameraBusy(game)) {
                    GuiCutscene next = pending;
                    pending = null;
                    game.displayGuiScreen(next);
                    if (game.currentScreen != next) Cutscenes.finish(next.token, false);
                }
            } else if (!startup && game.theWorld == null && screen != null && (screen instanceof GuiMainMenu
                    || screen.getClass().getName().equals("lumien.custommainmenu.gui.GuiCustom"))) {
                // Allow LaunchGui to replace the menu before starting the intro.
                if (++menuTicks < 10) return;
                startup = true;
                Scene scene = Scene.find(Scene.Trigger.STARTUP, 0);
                if (scene != null) game.displayGuiScreen(new GuiCutscene(scene, 0, screen, null));
            } else menuTicks = 0;
        }
        @SubscribeEvent(priority = cpw.mods.fml.common.eventhandler.EventPriority.LOWEST)
        public void sound(PlaySoundEvent17 event) {
            if (event.result == null) return;
            GuiScreen screen = Minecraft.getMinecraft().currentScreen;
            if (screen instanceof GuiCutscene) {
                GuiCutscene gui = (GuiCutscene)screen;
                if (!gui.closed && event.sound != gui.music && event.result != gui.music) event.result = null;
            }
        }
        @SubscribeEvent public void stream(net.minecraftforge.client.event.sound.PlayStreamingSourceEvent event) {
            source(event);
        }
        @SubscribeEvent public void sample(net.minecraftforge.client.event.sound.PlaySoundSourceEvent event) {
            source(event);
        }
        private void source(net.minecraftforge.client.event.sound.SoundEvent.SoundSourceEvent event) {
            GuiScreen screen = Minecraft.getMinecraft().currentScreen;
            if (screen instanceof GuiCutscene) {
                GuiCutscene gui = (GuiCutscene)screen;
                if (!gui.closed) gui.audio.capture(event, gui.music);
            }
        }
    }

    private final class Frame {
        final long time;
        final int width, height;
        final int[] pixels;
        final Scene.Slide slide;
        Frame(long time, Mp4 decoder, int[] pixels) {
            this.time = time;
            width = decoder.width();
            height = decoder.height();
            this.pixels = pixels;
            slide = null;
        }
        Frame(long time, BufferedImage image, Scene.Slide slide) {
            this.time = time;
            width = image.getWidth();
            height = image.getHeight();
            int[] buffer = recycled.poll();
            if (buffer == null || buffer.length != width * height) buffer = new int[width * height];
            pixels = image.getRGB(0, 0, width, height, buffer, 0, width);
            this.slide = slide;
        }
    }

    private final ArrayBlockingQueue<Frame> frames;
    private final ArrayBlockingQueue<int[]> recycled = new ArrayBlockingQueue<>(6);
    private final Scene scene;
    private final long token, created = System.nanoTime();
    private final GuiScreen menu;
    private final NetHandlerPlayClient connection;
    private Thread worker;
    private volatile Mp4 decoder;
    private volatile Exception failure;
    private volatile boolean decoded;
    private volatile long start;
    private long hold, opened;
    private boolean watched, closed, pausedAudio, checkedAudio;
    private int uploadedFrames, skippedFrames;
    private long lastFrame;
    private DynamicTexture texture;
    private int w, h;
    private Frame current;
    private ISound music;
    private final SceneAudio audio = new SceneAudio();
    private SceneCamera eye;

    private GuiCutscene(Scene scene, long token, GuiScreen menu, NetHandlerPlayClient connection) {
        this.scene = scene;
        frames = new ArrayBlockingQueue<>(scene.video.endsWith(".mp4") ? 5 : 2);
        this.token = token;
        this.menu = menu;
        this.connection = connection;
    }
    @Override public boolean doesGuiPauseGame() { return false; }
    @Override protected void keyTyped(char c, int key) {}

    @Override public void initGui() {
        if (worker != null || eye != null) return;
        opened = System.nanoTime();
        mc.getSoundHandler().pauseSounds();
        pausedAudio = true;
        if (scene.camera != null) {
            eye = new SceneCamera(mc, scene.camera);
            return;
        }
        worker = new Thread(new Runnable() {
            public void run() {
                try { decode(); }
                catch (InterruptedException ignored) {}
                catch (Exception ex) { failure = ex; }
                finally { decoded = true; }
            }
        }, "MBO cutscene decoder");
        worker.setDaemon(true);
        worker.start();
    }
    private long elapsed() { return start == 0 ? 0 : (System.nanoTime() - start) / 1000000L; }
    private void decode() throws Exception {
        if (scene.video.isEmpty()) {
            long time = 0;
            for (Scene.Slide slide : scene.slides) {
                if (Thread.currentThread().isInterrupted()) return;
                try (InputStream input = slide.image.indexOf(':') < 0
                        ? new BufferedInputStream(new FileInputStream(scene.media(slide.image)))
                        : mc.getResourceManager().getResource(new ResourceLocation(slide.image)).getInputStream()) {
                    frames.put(new Frame(time, Avi.image(input), slide));
                }
                time += slide.ms;
            }
        } else if (scene.video.endsWith(".mp4")) {
            try (Mp4 movie = new Mp4(scene.videoFile(), scene.fps)) {
                decoder = movie;
                for (long index = 0; !Thread.currentThread().isInterrupted(); index++) {
                    long time = index * 1000 / scene.fps;
                    if (time >= scene.durationMs) break;
                    int[] pixels = movie.next(recycled);
                    if (pixels == null) {
                        if (index == 0) throw new IOException("No MP4 frames");
                        break;
                    }
                    // Even if decoding falls behind, always deliver a frame. Only the
                    // renderer knows whether a newer frame is available to replace it.
                    frames.put(new Frame(time, movie, pixels));
                }
            } finally { decoder = null; }
        } else {
            try (Avi avi = new Avi(scene.videoFile())) {
                boolean first = true;
                while (!Thread.currentThread().isInterrupted()) {
                    long time = avi.nextMs();
                    BufferedImage image = avi.next(elapsed());
                    if (image == null) {
                        if (first) throw new IOException("No video frames");
                        break;
                    }
                    frames.put(new Frame(time, image, null));
                    first = false;
                }
            }
        }
    }
    private void exit(boolean success) {
        watched = success;
        mc.displayGuiScreen(menu);
    }
    @Override public void onGuiClosed() {
        if (closed) return;
        if (scene.skippable && Keyboard.isKeyDown(Keyboard.KEY_SPACE)) {
            consumeSpace = true;
            releaseSkipKey(mc);
        }
        closed = true;
        if (pausedAudio) audio.close(mc.getSoundHandler(), music);
        if (eye != null) eye.restore();
        if (worker != null) worker.interrupt();
        Mp4 active = decoder;
        if (active != null) active.close();
        if (texture != null) texture.deleteGlTexture();
        Cutscenes.LOG.info("Closed {} after {} ms, displayed={}, skipped={}, watched={}",
                scene.id, elapsed(), uploadedFrames, skippedFrames, watched);
        if (connection != null && mc.getNetHandler() == connection) Cutscenes.finish(token, watched);
    }

    private void upload(Frame frame) {
        if (texture == null || w != frame.width || h != frame.height) {
            if (texture != null) texture.deleteGlTexture();
            w = frame.width;
            h = frame.height;
            texture = new DynamicTexture(w, h);
        }
        TextureUtil.uploadTexture(texture.getGlTextureId(), frame.pixels, w, h);
        uploadedFrames++;
        lastFrame = System.nanoTime();
        recycled.offer(frame.pixels);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        beginPlayback();
    }
    private void beginPlayback() {
        if (start == 0) {
            if (!scene.music.isEmpty() && scene.music.indexOf(':') < 0) {
                audio.playFile(mc.getSoundHandler(), scene.media(scene.music),
                        mc.gameSettings.getSoundLevel(SoundCategory.MUSIC));
            } else if (!scene.music.isEmpty()) {
                ResourceLocation track = new ResourceLocation(scene.music);
                if (mc.getSoundHandler().getSound(track) == null)
                    Cutscenes.LOG.warn("Missing sound event {} for scene {}", scene.music, scene.id);
                else {
                    music = PositionedSoundRecord.func_147673_a(track);
                    mc.getSoundHandler().playSound(music);
                }
            }
            start = System.nanoTime();
            Cutscenes.LOG.info("Started {} after {} ms, audio={}, buffered={}", scene.id,
                    (start-opened)/1000000L, scene.music, frames.size());
        }
    }
    @Override public void drawScreen(int mouseX, int mouseY, float delta) {
        if (eye == null || start == 0) drawRect(0, 0, width, height, 0xff000000);
        long now = System.nanoTime(), t = elapsed();
        if (failure != null || start == 0 && now - opened > 4000000000L
                || start != 0 && !decoded && !scene.video.isEmpty() && frames.isEmpty()
                && now - lastFrame > 5000000000L) {
            Cutscenes.LOG.error("Could not load scene " + scene.id, failure);
            exit(false);
            return;
        }
        if (t >= scene.length()) { exit(true); return; }
        if (music != null && !checkedAudio && t >= 800) {
            checkedAudio = true;
            Cutscenes.LOG.info("Sound {} playing={}, music volume={}, master={}", scene.music,
                    mc.getSoundHandler().isSoundPlaying(music), mc.gameSettings.getSoundLevel(SoundCategory.MUSIC),
                    mc.gameSettings.getSoundLevel(SoundCategory.MASTER));
        }
        if (eye != null && start != 0) {
            int bar = Math.max(0, (height - Math.round(width / 2.39f)) / 2);
            drawRect(0, 0, width, bar, 0xff000000);
            drawRect(0, height-bar, width, height, 0xff000000);
            if (!eye.caption().isEmpty())
                drawCenteredString(fontRendererObj, eye.caption(), width/2, height-bar-22, 0xffffff);
            int fade = Math.min(scene.fadeMs, scene.durationMs/2);
            long edge = Math.min(t, scene.durationMs-t);
            if (edge < fade) drawRect(0, 0, width, height, (int)(255*(fade-edge)/fade)<<24);
        }
        Frame next = null;
        int available = frames.size();
        if (start == 0 && scene.video.endsWith(".mp4") && !decoded
                && available < 4 && now-opened < 500000000L) available = 0;
        while (available-- > 0 && frames.peek().time <= t) {
            if (next != null) {
                recycled.offer(next.pixels);
                skippedFrames++;
            }
            next = frames.poll();
        }
        if (next != null) {
            current = next;
            upload(next);
        }
        if (current != null) {
            double sx = width / (double)w, sy = height / (double)h;
            double scale = scene.cover ? Math.max(sx, sy) : Math.min(sx, sy);
            int dw = (int)Math.ceil(w * scale), dh = (int)Math.ceil(h * scale);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture.getGlTextureId());
            Gui.func_146110_a((width-dw)/2, (height-dh)/2, 0, 0, dw, dh, dw, dh);
            long edge = Math.min(t, scene.length()-t);
            if (current.slide != null) {
                long local = t - current.time;
                edge = Math.min(local, current.slide.ms - local);
                if (!current.slide.caption.isEmpty())
                    drawCenteredString(fontRendererObj, current.slide.caption, width/2, height*4/5, 0xffffff);
            }
            int fade = Math.min(scene.fadeMs, (current.slide == null ? scene.length() : current.slide.ms)/2);
            if (fade > 0 && edge < fade) drawRect(0, 0, width, height, (int)(255*(fade-Math.max(0,edge))/fade)<<24);
        }
        if (!scene.skippable) return;
        boolean down = org.lwjgl.opengl.Display.isActive() && Keyboard.isKeyDown(Keyboard.KEY_SPACE);
        if (!down) hold = 0;
        else if (hold == 0) hold = now;
        float progress = hold == 0 ? 0 : (now-hold)/(scene.holdMs*1000000f);
        if (progress >= 1) { exit(true); return; }
        float opacity = down ? 1 : Math.min(1, (3500-t)/800f);
        if (opacity <= .02f) return;
        opacity = opacity*opacity*(3-2*opacity);
        if (opacity < .02f) return;
        drawSkipHint(opacity, progress);
    }

    private void drawSkipHint(float opacity, float progress) {
        String key = I18n.format("mbo.scene.space");
        String label = I18n.format("mbo.scene.skip");
        int iconX = width - 16 - 26, y = height - 28;
        int right = iconX - 8;
        int keyWidth = fontRendererObj.getStringWidth(key);
        int textWidth = fontRendererObj.getStringWidth(label);
        int alpha = (int)(255*opacity)<<24;
        drawGradientRect(0, height-68, width, height, 0, (int)(125*opacity)<<24);
        fontRendererObj.drawStringWithShadow(key, right-keyWidth, y-10, alpha | 0xffdb99);
        fontRendererObj.drawStringWithShadow(label, right-textWidth, y+2, alpha | 0xeee1c9);
        net.minecraft.client.renderer.Tessellator t = net.minecraft.client.renderer.Tessellator.instance;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            t.startDrawingQuads();
            drawMoon(t, iconX, y-13, (int)(255*opacity), progress);
            t.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glColor4f(1,1,1,1);
        }
    }

    // Two GUI pixels per texel. The 28 rim cells light clockwise from the top.
    private static final String[] MOON = {
        "    ##+##    ",
        "   #QR012#   ",
        "  #P#####3#  ",
        " #O#####*#4# ",
        "#N######*!#5#",
        "#M######*!#6#",
        "+L#####*!:#7+",
        "#K##***!!:#8#",
        "#J###!!::##9#",
        " #I###::##A# ",
        "  #H#####B#  ",
        "   #GFEDC#   ",
        "    ##+##    "
    };

    private static void drawMoon(net.minecraft.client.renderer.Tessellator t, int left, int top,
                                 int alpha, float progress) {
        int lit = (int)Math.ceil(progress * 28);
        for (int row=0; row<MOON.length; row++) {
            String line = MOON[row];
            for (int col=0; col<line.length(); col++) {
                char pixel = line.charAt(col);
                int color;
                switch (pixel) {
                    case ' ': continue;
                    case '#': color = 0x1a1319; break;
                    case '+': color = 0xffdc95; break;
                    case '*': color = 0xff8958; break;
                    case '!': color = 0xc13c2e; break;
                    case ':': color = 0x802435; break;
                    default:
                        int step = pixel <= '9' ? pixel - '0' : 10 + pixel - 'A';
                        color = step < lit ? (step == lit-1 ? 0xfff2bc : 0xffbc53)
                                : (row < 6 ? 0xb88b58 : 0x876044);
                }
                int x = left + 2*col, y = top + 2*row;
                t.setColorRGBA_I(color, alpha);
                t.addVertex(x,y,0); t.addVertex(x,y+2,0);
                t.addVertex(x+2,y+2,0); t.addVertex(x+2,y,0);
            }
        }
    }
}
