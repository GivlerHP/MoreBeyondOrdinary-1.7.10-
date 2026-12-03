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
    private static final ResourceLocation BAR = new ResourceLocation("mbo", "textures/gui/world_loading/progress_bar.png");
    private static final GuiScreen BACKGROUND = new GuiScreen() {};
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
        entering = true;
        resetProgress();
        WorldEntryPreparation.begin(mc.gameSettings.renderDistanceChunks);
        stopLoadingSounds(mc);
    }

    private static void resetProgress() {
        progress = .06f;
    }

    static void stopLoadingSounds(Minecraft mc) {
        mc.getSoundHandler().stopSounds();
    }

    public static void endStartup() {
        starting = false;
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
        if (screen instanceof GuiConnecting || screen instanceof GuiDownloadTerrain) {
            if (!entering || screen instanceof GuiConnecting && !starting) resetProgress();
            entering = true;
            stopLoadingSounds(Minecraft.getMinecraft());
        } else if (!(screen instanceof GuiScreenWorking) && !ClientEntryStaging.owns(screen)) {
            entering = false;
            starting = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void connectingDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (event.gui instanceof GuiConnecting) drawBar(event.gui.width, event.gui.height, .12f);
    }

    @SubscribeEvent
    public void terrainDraw(GuiScreenEvent.DrawScreenEvent.Pre event) {
        if (!(event.gui instanceof GuiDownloadTerrain) && !(entering && event.gui instanceof GuiScreenWorking)) return;
        float target = event.gui instanceof GuiDownloadTerrain ? .65f : .63f;
        draw(event.gui.width, event.gui.height, I18n.format("mbo.loading.world"), target);
        event.setCanceled(true);
    }

    public static boolean drawStartup(boolean handled) {
        if (!starting) return handled;
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution resolution = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int total = WorldEntryPreparation.total();
        int chunks = WorldEntryPreparation.loaded();
        draw(resolution.getScaledWidth(), resolution.getScaledHeight(), I18n.format("mbo.loading.world"),
                total == 0 ? .1f : .15f + .47f * chunks / total);
        return true;
    }

    static void draw(int width, int height, String label, float target) {
        Minecraft mc = Minecraft.getMinecraft();
        BACKGROUND.mc = mc;
        BACKGROUND.width = width;
        BACKGROUND.height = height;
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        try {
            BACKGROUND.drawBackground(0);
            int top = height / 2 + 3;
            mc.fontRenderer.drawStringWithShadow(label, (width - mc.fontRenderer.getStringWidth(label))/2,
                    top - mc.fontRenderer.FONT_HEIGHT - 3, 0xffffff);
            drawBar(width, height, target);
        } finally {
            if (depth) GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
    }

    private static void drawBar(int width, int height, float target) {
        int left = (width - 194) / 2, top = height / 2 + 3;
        progress = Math.max(.06f, Math.max(progress, progress + (target - progress) * .25f));
        Minecraft.getMinecraft().getTextureManager().bindTexture(BAR);
        GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            Gui.func_152125_a(left, top, 0, 0, 194, 24, 194, 16, 256, 256);
            int fill = Math.round(progress * 194);
            Gui.func_152125_a(left, top, 0, 24, fill, 24, fill, 16, 256, 256);
        } finally {
            GL11.glPopAttrib();
        }
    }
}
