package ru.givler.mbo.client.handler;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import java.lang.reflect.Field;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.client.settings.GraphicsPresetDropdown;
import ru.givler.mbo.network.PacketManager;
import ru.givler.mbo.network.packet.PacketDebugPermission;

public final class AriamisDebugOverlay {
  public static final AriamisDebugOverlay INSTANCE = new AriamisDebugOverlay();
  private static final Field FPS = ReflectionHelper.findField(Minecraft.class, "debugFPS", "field_71470_ab");
  private static final long RECHECK = TimeUnit.SECONDS.toNanos(2);
  private static final long TIMEOUT = TimeUnit.SECONDS.toNanos(5);
  private static final long MIB = 1024L * 1024L;
  private static final String[] DIRECTIONS = {"south", "west", "north", "east"};

  private NetHandlerPlayClient connection;
  private WorldClient world;
  private int requestId;
  private long requestedAt, authorizedAt;
  private boolean pending, opening, advanced;
  private boolean chordHeld;
  private long qualityReadAt;
  private String quality;
  private long usedMemory, peakMemory, largestMemoryJump;
  private final FrameRateLow frameRate = new FrameRateLow();
  private int lowFps;

  private AriamisDebugOverlay() {}

  public static boolean consumeDebugKey() {
    return INSTANCE.handleDebugKey();
  }

  private boolean handleDebugKey() {
    if (Keyboard.getEventKey() != Keyboard.KEY_I) return false;
    if (!Keyboard.getEventKeyState()) {
      chordHeld = false;
      return false;
    }
    if (chordHeld) return true;
    if (!Keyboard.isKeyDown(Keyboard.KEY_F3)) return false;
    Minecraft mc = Minecraft.getMinecraft();
    syncSession(mc);
    if (mc.currentScreen != null || mc.thePlayer == null || connection == null || world == null) return false;
    chordHeld = true;
    if (Keyboard.isRepeatEvent()) return true;
    mc.gameSettings.showDebugInfo = true;
    if (advanced || opening) {
      resetPermission();
    } else {
      opening = true;
      request(System.nanoTime());
    }
    return true;
  }

  @SubscribeEvent
  public void tick(TickEvent.ClientTickEvent event) {
    if (event.phase != TickEvent.Phase.END) return;
    Minecraft mc = Minecraft.getMinecraft();
    syncSession(mc);
    sampleMemory();
    long now = System.nanoTime();
    if (pending && now - requestedAt >= TIMEOUT) {
      if (opening && mc.thePlayer != null)
        mc.thePlayer.addChatMessage(new ChatComponentTranslation("mbo.debug.timeout"));
      resetPermission();
    }
    if (advanced && now - authorizedAt >= TIMEOUT) resetPermission();
    if (advanced && !pending && now - authorizedAt >= RECHECK) request(now);
    if (!advanced && mc.gameSettings != null) mc.gameSettings.showDebugProfilerChart = false;
  }

  private void syncSession(Minecraft mc) {
    NetHandlerPlayClient current = mc.getNetHandler();
    if (connection == current && world == mc.theWorld) return;
    connection = current;
    world = mc.theWorld;
    resetPermission();
    chordHeld = false;
    quality = null;
    frameRate.reset();
    lowFps = 0;
  }

  @SubscribeEvent
  public void frame(TickEvent.RenderTickEvent event) {
    if (event.phase != TickEvent.Phase.END) return;
    Minecraft mc = Minecraft.getMinecraft();
    syncSession(mc);
    if (world != null) frameRate.record(System.nanoTime());
  }

  private void resetPermission() {
    pending = opening = advanced = false;
  }

  private void sampleMemory() {
    Runtime runtime = Runtime.getRuntime();
    long used = runtime.totalMemory() - runtime.freeMemory();
    if (usedMemory != 0) largestMemoryJump = Math.max(largestMemoryJump, used - usedMemory);
    usedMemory = used;
    peakMemory = Math.max(peakMemory, used);
  }

  private void request(long now) {
    pending = true;
    requestedAt = now;
    PacketManager.INSTANCE.sendToServer(new PacketDebugPermission.Request(++requestId));
  }

  public void permission(int replyId, boolean allowed) {
    Minecraft mc = Minecraft.getMinecraft();
    syncSession(mc);
    if (!pending || replyId != requestId || mc.thePlayer == null) return;
    if (!allowed && opening)
      mc.thePlayer.addChatMessage(new ChatComponentTranslation("mbo.debug.denied"));
    advanced = allowed;
    authorizedAt = System.nanoTime();
    pending = opening = false;
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public void hideDetailedText(RenderGameOverlayEvent.Text event) {
    Minecraft mc = Minecraft.getMinecraft();
    syncSession(mc);
    // The Angelica grouped debug overlay also honors cancellation of this Forge event.
    if (showCompact(mc)) event.setCanceled(true);
  }

  public static void drawCompactOverHud() {
    INSTANCE.drawCompact();
  }

  private void drawCompact() {
    Minecraft mc = Minecraft.getMinecraft();
    syncSession(mc);
    if (!showCompact(mc)) return;
    int screenWidth = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaledWidth();
    EntityPlayer player = mc.thePlayer;
    int x = MathHelper.floor_double(player.posX);
    int y = MathHelper.floor_double(player.boundingBox.minY);
    int z = MathHelper.floor_double(player.posZ);
    int direction = MathHelper.floor_double(player.rotationYaw / 90F + .5D) & 3;
    long now = System.nanoTime();
    if (quality == null || now - qualityReadAt >= TimeUnit.SECONDS.toNanos(1)) {
      quality = GraphicsPresetDropdown.label(GraphicsPresetDropdown.current());
      lowFps = frameRate.framesPerSecond();
      qualityReadAt = now;
    }
    GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
    try {
      GL11.glDisable(GL11.GL_DEPTH_TEST);
      draw(mc, screenWidth, 0, I18n.format("mbo.debug.fps", fps(),
          lowFps == 0 ? "—" : Integer.toString(lowFps), quality));
      draw(mc, screenWidth, 1, I18n.format("mbo.debug.position", x, y, z,
          I18n.format("mbo.debug." + DIRECTIONS[direction])));
      draw(mc, screenWidth, 2, I18n.format("mbo.debug.biome",
          BiomeNames.localized(world.getBiomeGenForCoords(x, z).biomeName)));
      draw(mc, screenWidth, 3, I18n.format("mbo.debug.distance", mc.gameSettings.renderDistanceChunks));
      draw(mc, screenWidth, 4, I18n.format("mbo.debug.memory", usedMemory / MIB,
          Runtime.getRuntime().maxMemory() / MIB));
      draw(mc, screenWidth, 5, I18n.format("mbo.debug.memoryPeak", peakMemory / MIB,
          largestMemoryJump / MIB));
    } finally {
      GL11.glPopAttrib();
    }
  }

  private boolean showCompact(Minecraft mc) {
    return !advanced && mc.gameSettings.showDebugInfo && mc.thePlayer != null && world != null;
  }

  private static int fps() {
    try {
      return FPS.getInt(null);
    } catch (IllegalAccessException failure) {
      throw new IllegalStateException("Cannot read Minecraft FPS", failure);
    }
  }

  private static void draw(Minecraft mc, int screenWidth, int index, String line) {
    int width = mc.fontRenderer.getStringWidth(line);
    int left = screenWidth - 2 - width;
    int top = 2 + index * mc.fontRenderer.FONT_HEIGHT;
    Gui.drawRect(left - 1, top - 1, left + width + 1, top + mc.fontRenderer.FONT_HEIGHT, 0x90505050);
    mc.fontRenderer.drawString(line, left, top, 0xe0e0e0);
  }
}
