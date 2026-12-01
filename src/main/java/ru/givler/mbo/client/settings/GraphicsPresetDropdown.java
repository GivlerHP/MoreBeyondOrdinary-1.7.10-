package ru.givler.mbo.client.settings;

import java.io.IOException;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import ru.givler.mbo.client.settings.GraphicsPresets.Preset;

public final class GraphicsPresetDropdown extends Gui {
  private static final Preset[] LEVELS = Preset.values();
  private static final int ROW = 18;
  private static final int WIDTH = 148;
  private static final int ACCENT = 0xff94e4d3;
  private static GraphicsPresetDropdown open;
  private final WeakReference<GuiScreen> owner;
  private final Runnable refresh;
  private final Preset current;
  private final boolean saved;
  private final int x, y;
  private int focused;

  private GraphicsPresetDropdown(GuiScreen screen, Runnable refresh, int x, int y) {
    this.owner = new WeakReference<>(screen);
    this.refresh = refresh;
    this.current = current();
    this.saved = GraphicsPresets.hasSavedPreset();
    this.focused = current == null ? 0 : current.ordinal();
    this.x = Math.max(2, Math.min(x, screen.width - WIDTH - 2));
    this.y = Math.max(2, Math.min(y, screen.height - ROW * rows() - 2));
  }

  public static Preset current() {
    try {
      return GraphicsPresets.current();
    } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
      LogManager.getLogger("MBO").error("Cannot read Ariamis graphics level", failure);
      return null;
    }
  }

  public static String label(Preset preset) {
    return I18n.format(preset == null ? "mbo.graphics.custom" : preset.key());
  }

  public static void open(GuiScreen screen, Runnable refresh, int x, int y) {
    open = new GraphicsPresetDropdown(screen, refresh, x, y);
  }

  public static void openAtPointer(GuiScreen screen, Runnable refresh) {
    open(screen, refresh, mouseX(screen) - WIDTH / 2, mouseY(screen) + 10);
  }

  private static GraphicsPresetDropdown active(GuiScreen screen) {
    if (open != null && open.owner.get() != screen) open = null;
    return open;
  }

  public static boolean blocksHover(GuiScreen screen) {
    return active(screen) != null;
  }

  public static void draw(GuiScreen screen, int mouseX, int mouseY) {
    GraphicsPresetDropdown popup = active(screen);
    if (popup == null) return;
    int x = popup.x, y = popup.y;
    drawRect(x - 1, y - 1, x + WIDTH + 1, y + ROW * popup.rows() + 1, 0xff4e5957);
    drawRect(x, y, x + WIDTH, y + ROW * popup.rows(), 0xf5141414);
    int hover = popup.rowAt(mouseX, mouseY);
    for (int index = 0; index < popup.rows(); index++) {
      int top = y + index * ROW;
      boolean selected = popup.current != null && index == popup.current.ordinal();
      boolean highlighted = index == hover || (index == popup.focused && hover < 0);
      drawRect(x, top, x + WIDTH, top + ROW - 1, highlighted ? 0xe0000000 : 0x90000000);
      if (selected || highlighted)
        drawRect(x, top, x + 1, top + ROW - 1, ACCENT);
      Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(
          popup.rowLabel(index), x + 6, top + ROW / 2 - 4, selected ? ACCENT : 0xffffffff);
    }
  }

  public static boolean handleMouse(GuiScreen screen) {
    GraphicsPresetDropdown popup = active(screen);
    if (popup == null) return false;
    if (Mouse.getEventButtonState()) {
      int row = popup.rowAt(mouseX(screen), mouseY(screen));
      open = null;
      if (Mouse.getEventButton() == 0 && row >= 0) popup.select(row);
    }
    return true;
  }

  public static boolean handleKeyboard(GuiScreen screen) {
    GraphicsPresetDropdown popup = active(screen);
    if (popup == null) return false;
    if (!Keyboard.getEventKeyState()) return true;
    switch (Keyboard.getEventKey()) {
      case Keyboard.KEY_ESCAPE:
        open = null;
        break;
      case Keyboard.KEY_UP:
        popup.focused = Math.max(0, popup.focused - 1);
        break;
      case Keyboard.KEY_DOWN:
        popup.focused = Math.min(popup.rows() - 1, popup.focused + 1);
        break;
      case Keyboard.KEY_RETURN:
      case Keyboard.KEY_NUMPADENTER:
        open = null;
        popup.select(popup.focused);
        break;
      default:
        break;
    }
    return true;
  }

  private int rowAt(int mouseX, int mouseY) {
    if (mouseX < x || mouseX >= x + WIDTH || mouseY < y || mouseY >= y + ROW * rows())
      return -1;
    return (mouseY - y) / ROW;
  }

  private int rows() {
    return LEVELS.length + (saved ? 2 : 1);
  }

  private String rowLabel(int index) {
    if (index < LEVELS.length) return label(LEVELS[index]);
    if (index < rows() - 1) return I18n.format("mbo.graphics.saved");
    return I18n.format(saved ? "mbo.graphics.overwrite" : "mbo.graphics.save");
  }

  private void select(int index) {
    GuiScreen screen = owner.get();
    if (screen == null) return;
    Preset level = index < LEVELS.length ? LEVELS[index] : null;
    if (level != null && level == current) return;
    Minecraft mc = Minecraft.getMinecraft();
    try {
      if (index == rows() - 1) {
        GraphicsPresets.savePreset();
      } else {
        mc.displayGuiScreen(new GraphicsPresetComparison(screen, refresh, level));
      }
    } catch (ReflectiveOperationException | IOException | RuntimeException | LinkageError failure) {
      LogManager.getLogger("MBO").error("Cannot use Ariamis graphics preset", failure);
      mc.displayGuiScreen(new net.minecraft.client.gui.GuiYesNo(
          (confirmed, id) -> mc.displayGuiScreen(screen), I18n.format("mbo.graphics.title"),
          I18n.format("mbo.graphics.error"), I18n.format("gui.done"), I18n.format("gui.cancel"), 0));
    }
  }

  private static int mouseX(GuiScreen screen) {
    return Mouse.getEventX() * screen.width / Minecraft.getMinecraft().displayWidth;
  }

  private static int mouseY(GuiScreen screen) {
    return screen.height - Mouse.getEventY() * screen.height / Minecraft.getMinecraft().displayHeight - 1;
  }
}
