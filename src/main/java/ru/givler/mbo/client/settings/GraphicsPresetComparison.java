package ru.givler.mbo.client.settings;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import ru.givler.mbo.client.settings.GraphicsPresets.Difference;
import ru.givler.mbo.client.settings.GraphicsPresets.Preset;

/** Preview the same change plan used by Apply, without writing configuration. */
final class GraphicsPresetComparison extends GuiScreen {
  private static final int TOP = 30;
  private static final int ROW = 26;
  private final GuiScreen parent;
  private final Runnable refresh;
  private final Preset preset;
  private final List<Difference> differences;
  private int offset;
  private String error;

  GraphicsPresetComparison(GuiScreen parent, Runnable refresh, Preset preset)
      throws ReflectiveOperationException, IOException {
    this.parent = parent;
    this.refresh = refresh;
    this.preset = preset;
    differences = GraphicsPresets.preview(preset);
  }

  @Override
  public void initGui() {
    buttonList.clear();
    buttonList.add(new GuiButton(0, width / 2 - 104, height - 25, 102, 20,
        I18n.format("mbo.graphics.apply")));
    buttonList.add(new GuiButton(1, width / 2 + 2, height - 25, 102, 20,
        I18n.format("mbo.graphics.back")));
    ((GuiButton) buttonList.get(0)).enabled = error == null && !differences.isEmpty();
    scroll(0);
  }

  @Override
  protected void actionPerformed(GuiButton button) {
    if (button.id == 1) {
      mc.displayGuiScreen(parent);
      return;
    }
    try {
      GraphicsPresets.apply(preset);
      refresh.run();
    } catch (ReflectiveOperationException | IOException | RuntimeException | LinkageError failure) {
      LogManager.getLogger("MBO").error("Cannot apply graphics preset", failure);
      error = I18n.format("mbo.graphics.error");
      button.enabled = false;
    }
  }

  @Override
  protected void keyTyped(char character, int key) {
    if (key == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
    if (key == Keyboard.KEY_UP) scroll(-1);
    if (key == Keyboard.KEY_DOWN) scroll(1);
    if (key == Keyboard.KEY_PRIOR) scroll(-visibleRows());
    if (key == Keyboard.KEY_NEXT) scroll(visibleRows());
  }

  @Override
  public void handleMouseInput() {
    super.handleMouseInput();
    int wheel = Mouse.getEventDWheel();
    if (wheel != 0) scroll(wheel > 0 ? -1 : 1);
  }

  private int visibleRows() {
    return Math.max(1, (height - TOP - 41) / ROW);
  }

  private void scroll(int rows) {
    offset = Math.max(0, Math.min(offset + rows, differences.size() - visibleRows()));
  }

  @Override
  public void drawScreen(int mouseX, int mouseY, float partialTicks) {
    drawDefaultBackground();
    String name = preset == null ? I18n.format("mbo.graphics.saved") : GraphicsPresetDropdown.label(preset);
    drawCenteredString(fontRendererObj, I18n.format("mbo.graphics.preview", name), width / 2, 12, 0xffffff);
    int left = Math.max(8, width / 2 - 225), right = width - left;
    int end = Math.min(differences.size(), offset + visibleRows());
    for (int index = offset; index < end; index++) {
      Difference change = differences.get(index);
      int y = TOP + (index - offset) * ROW;
      int direction = change.direction();
      int color = direction > 0 ? 0xff94e4d3 : direction < 0 ? 0xffffc086 : 0xffaaaaaa;
      drawRect(left, y, right, y + ROW - 1, 0xb0000000);
      drawRect(left, y, left + 1, y + ROW - 1, color);
      fontRendererObj.drawStringWithShadow(I18n.format("mbo.graphics.option." + change.key),
          left + 6, y + 4, 0xffffff);
      fontRendererObj.drawStringWithShadow(value(change.from) + "  >  " + value(change.to),
          left + 6, y + 15, 0xffffff);
      String status = I18n.format(direction > 0 ? "mbo.graphics.increase"
          : direction < 0 ? "mbo.graphics.decrease" : "mbo.graphics.changed");
      if (width > 260) fontRendererObj.drawStringWithShadow(status,
          right - 6 - fontRendererObj.getStringWidth(status), y + 15, color);
    }
    String footer = error != null ? error : differences.isEmpty() ? I18n.format("mbo.graphics.noChanges")
        : I18n.format("mbo.graphics.visible", offset + 1, end, differences.size());
    drawCenteredString(fontRendererObj, footer, width / 2, height - 38, error == null ? 0xcccccc : 0xffaaaa);
    super.drawScreen(mouseX, mouseY, partialTicks);
  }

  private static String value(Object value) {
    if (value instanceof Boolean) return I18n.format((Boolean) value ? "options.on" : "options.off");
    if (value instanceof Enum<?>) {
      String key = "mbo.graphics.value." + ((Enum<?>) value).name();
      String translated = I18n.format(key);
      return translated.equals(key) ? ((Enum<?>) value).name() : translated;
    }
    return value.toString();
  }
}
