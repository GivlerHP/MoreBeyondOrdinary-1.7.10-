package ru.givler.mbo.client.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.util.StatCollector;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import ru.givler.mbo.client.handler.CreatureFormClient;
import ru.givler.mbo.magic.morph.CreatureFormCatalog;
import ru.givler.mbo.magic.morph.CreatureFormCatalog.Form;

public final class GuiCreatureForms extends GuiScreen {
  private static final int ROW_HEIGHT = 15;
  private final List<String> catalog = new ArrayList<>(CreatureFormCatalog.forms().keySet());
  private final List<String> matches = new ArrayList<>();
  private GuiTextField search;
  private GuiButton apply;
  private String selection;
  private EntityLivingBase preview;
  private int firstRow;
  private int rows;
  private int left;
  private int top;
  private int panelWidth;
  private int listWidth;
  private int listTop;
  private int listBottom;

  public GuiCreatureForms() {
    catalog.sort(Comparator.comparing(GuiCreatureForms::name, String.CASE_INSENSITIVE_ORDER)
        .thenComparing(Comparator.naturalOrder()));
  }

  @Override
  @SuppressWarnings("unchecked")
  public void initGui() {
    Keyboard.enableRepeatEvents(true);
    panelWidth = Math.min(420, width - 20);
    listWidth = panelWidth / 2;
    left = (width - panelWidth) / 2;
    top = Math.max(6, (height - 312) / 2);
    listTop = top + 52;
    rows = Math.max(1, (height - 2 * top - 81) / ROW_HEIGHT);
    listBottom = listTop + rows * ROW_HEIGHT;
    String query = search == null ? "" : search.getText();
    search = new GuiTextField(fontRendererObj, left + 1, top + 25, listWidth - 2, 19);
    search.setMaxStringLength(100);
    search.setText(query);
    search.setFocused(true);

    int buttonWidth = (panelWidth - 8) / 3;
    int buttonsY = listBottom + 7;
    buttonList.clear();
    buttonList.add(new GuiButton(0, left, buttonsY, buttonWidth, 20, tr("back")));
    GuiButton restore = new GuiButton(1, left + buttonWidth + 4, buttonsY, buttonWidth, 20, tr("restore"));
    restore.enabled = CreatureFormClient.INSTANCE.hasOwnForm();
    buttonList.add(restore);
    apply = new GuiButton(2, left + panelWidth - buttonWidth, buttonsY, buttonWidth, 20, tr("apply"));
    buttonList.add(apply);
    filter();
  }

  @Override public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }
  @Override public boolean doesGuiPauseGame() { return false; }
  @Override public void updateScreen() {
    search.updateCursorCounter();
    if (preview != null) preview.ticksExisted++;
  }

  private void filter() {
    String query = search.getText().trim().toLowerCase(Locale.ROOT);
    matches.clear();
    for (String id : catalog) {
      if (id.toLowerCase(Locale.ROOT).contains(query)
          || name(id).toLowerCase(Locale.ROOT).contains(query)
          || baseName(CreatureFormCatalog.forms().get(id)).toLowerCase(Locale.ROOT).contains(query)) matches.add(id);
    }
    firstRow = Math.min(firstRow, lastOffset());
    if (!matches.contains(selection)) select(matches.isEmpty() ? null : matches.get(0));
    apply.enabled = preview != null;
  }

  private int lastOffset() { return Math.max(0, matches.size() - rows); }

  private void select(String id) {
    selection = id;
    preview = null;
    if (id != null && mc.theWorld != null) {
      try {
        EntityLivingBase entity = CreatureFormCatalog.create(id, mc.theWorld);
        if (entity != null && net.minecraft.client.renderer.entity.RenderManager.instance
            .getEntityRenderObject(entity) != null) {
          entity.setPosition(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ);
          if (entity instanceof EntityBat) ((EntityBat) entity).setIsBatHanging(false);
          preview = entity;
        }
      } catch (RuntimeException | LinkageError e) {
        org.apache.logging.log4j.LogManager.getLogger("MBO.CreatureForms")
            .warn("Could not create preview for " + id, e);
      }
    }
    apply.enabled = preview != null;
  }

  @Override
  protected void actionPerformed(GuiButton button) {
    if (button.id == 1) CreatureFormClient.select("");
    if (button.id == 2 && selection != null) CreatureFormClient.select(selection);
    mc.displayGuiScreen(null);
  }

  @Override
  protected void keyTyped(char character, int key) {
    if (key == Keyboard.KEY_ESCAPE) {
      mc.displayGuiScreen(null);
    } else if (search.textboxKeyTyped(character, key)) {
      firstRow = 0;
      filter();
    }
  }

  @Override
  public void handleMouseInput() {
    super.handleMouseInput();
    int wheel = Mouse.getEventDWheel();
    int x = Mouse.getEventX() * width / mc.displayWidth;
    int y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
    if (wheel != 0 && inList(x, y)) {
      firstRow = Math.max(0, Math.min(lastOffset(), firstRow - Integer.signum(wheel) * 3));
    }
  }

  @Override
  protected void mouseClicked(int x, int y, int button) {
    search.mouseClicked(x, y, button);
    if (button == 0 && inList(x, y)) {
      int index = firstRow + (y - listTop) / ROW_HEIGHT;
      if (x < left + listWidth - 7 && index < matches.size()) select(matches.get(index));
      else if (x >= left + listWidth - 7) {
        firstRow = Math.round((y - listTop) * lastOffset() / (float) (listBottom - listTop - 1));
      }
    }
    super.mouseClicked(x, y, button);
  }

  private boolean inList(int x, int y) {
    return x >= left && x < left + listWidth && y >= listTop && y < listBottom;
  }

  @Override
  public void drawScreen(int x, int y, float partial) {
    drawDefaultBackground();
    drawCenteredString(fontRendererObj, tr("title"), width / 2, top + 1, 0xFFFFFF);
    drawString(fontRendererObj, tr("search"), left + 1, top + 14, 0xBBBBBB);
    search.drawTextBox();
    drawRect(left, listTop, left + listWidth, listBottom, 0xB0181818);
    for (int row = 0; row < rows && firstRow + row < matches.size(); row++) {
      String id = matches.get(firstRow + row);
      int rowY = listTop + row * ROW_HEIGHT;
      if (id.equals(selection)) drawRect(left + 1, rowY, left + listWidth - 7,
          rowY + ROW_HEIGHT, 0xFF435568);
      else if (inList(x, y) && y >= rowY && y < rowY + ROW_HEIGHT) {
        drawRect(left + 1, rowY, left + listWidth - 7, rowY + ROW_HEIGHT, 0xFF303030);
      }
      drawString(fontRendererObj, fontRendererObj.trimStringToWidth(name(id), listWidth - 14),
          left + 5, rowY + 4, 0xEEEEEE);
    }
    if (matches.isEmpty()) drawString(fontRendererObj, tr("empty"), left + 5, listTop + 5, 0xAAAAAA);
    if (lastOffset() > 0) {
      int track = listBottom - listTop;
      int thumb = Math.max(8, track * rows / matches.size());
      int offset = firstRow * (track - thumb) / lastOffset();
      drawRect(left + listWidth - 6, listTop + offset, left + listWidth - 2,
          listTop + offset + thumb, 0xFF9A9A9A);
    }
    drawPreview(x, y);
    super.drawScreen(x, y, partial);
  }

  private void drawPreview(int mouseX, int mouseY) {
    int panelX = left + listWidth + 8;
    int panelRight = left + panelWidth;
    int previewWidth = panelRight - panelX;
    int center = (panelX + panelRight) / 2;
    int height = listBottom - listTop;
    drawRect(panelX, listTop, panelRight, listBottom, 0xB0181818);
    if (selection == null) return;
    drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(name(selection), previewWidth - 8),
        center, listTop + 7, 0xFFFFFF);
    drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(selection, previewWidth - 8),
        center, listBottom - 13, 0xAAAAAA);
    if (preview == null || height < 36) return;
    int modelHeight = height - 36;
    int scale = (int) Math.max(1, Math.min(52, Math.min(
        (modelHeight - 6) / Math.max(0.5F, preview.height),
        (previewWidth - 16) / Math.max(1F, preview.width * 1.35F))));
    int anchor = Math.min(modelHeight / 2 - 2, Math.round(preview.height * scale * 0.5F));
    String boss = BossStatus.bossName;
    int bossTime = BossStatus.statusBarTime;
    float bossHealth = BossStatus.healthScale;
    boolean bossColor = BossStatus.hasColorModifier;
    try {
      float yaw = Math.max(-35, Math.min(35, (mouseX - center) * 0.35F));
      MannequinPreview.draw(mc, preview, panelX, listTop + 17, previewWidth, modelHeight, scale,
          width, this.height, yaw, 0, anchor);
    } catch (RuntimeException | LinkageError e) {
      preview = null;
      apply.enabled = false;
      org.apache.logging.log4j.LogManager.getLogger("MBO.CreatureForms")
          .warn("Could not render preview for " + selection, e);
    } finally {
      BossStatus.bossName = boss;
      BossStatus.statusBarTime = bossTime;
      BossStatus.healthScale = bossHealth;
      BossStatus.hasColorModifier = bossColor;
    }
  }

  private static String name(String id) {
    Form form = CreatureFormCatalog.forms().get(id);
    if (form.translation == null) return baseName(form);
    String translated = form.argument == null ? I18n.format(form.translation)
        : I18n.format(form.translation, I18n.format(form.argument));
    return form.translation.equals(translated) ? baseName(form) : translated;
  }

  private static String baseName(Form form) {
    String unqualified = form.shortName.substring(
        Math.max(form.shortName.lastIndexOf('.'), form.shortName.lastIndexOf(':')) + 1);
    for (String entityName : new String[] {form.baseId, form.shortName, unqualified}) {
      String key = "entity." + entityName + ".name";
      String translated = I18n.format(key);
      if (!key.equals(translated)) return translated;
    }
    String readable = unqualified.replaceFirst("^(MBO|MF_)", "")
        .replaceAll("([a-z0-9])([A-Z])", "$1 $2").replace('_', ' ').trim();
    return readable.isEmpty() ? unqualified
        : Character.toUpperCase(readable.charAt(0)) + readable.substring(1);
  }

  private static String tr(String key) {
    return StatCollector.translateToLocal("mbo.creatureForm." + key);
  }
}
