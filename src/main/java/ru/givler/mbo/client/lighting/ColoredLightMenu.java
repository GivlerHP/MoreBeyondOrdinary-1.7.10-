package ru.givler.mbo.client.lighting;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiScreenEvent;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.config.ColoredLightConfig;
import ru.givler.mbo.client.settings.GraphicsPresetDropdown;

/** Forge GUI events work with both the vanilla and E7 video settings screen. */
public final class ColoredLightMenu {
  @SubscribeEvent public void init(GuiScreenEvent.InitGuiEvent.Post event) {
    if (ru.givler.mbo.integration.angelica.client.gui.AngelicaColoredLightOptions.attach(event.gui)) return;
    if (!(event.gui instanceof GuiVideoSettings)) return;
    int x = Math.min(event.gui.width - 24,event.gui.width / 2 + 160);
    int y = event.gui.width < 360 ? 6 : Math.max(28,event.gui.height / 6 - 10);
    event.buttonList.add(new TorchButton(x,y));
    event.buttonList.add(new GuiButton(29472, 5, 5, 190, 20, graphicsLabel()));
  }
  @SubscribeEvent public void click(GuiScreenEvent.ActionPerformedEvent.Pre event) {
    if (event.gui instanceof GuiVideoSettings && event.button.id == 29472) {
      event.setCanceled(true);
      GraphicsPresetDropdown.open(event.gui, () -> Minecraft.getMinecraft().displayGuiScreen(event.gui),
          event.button.xPosition, event.button.yPosition + 21);
      return;
    }
    if (!(event.button instanceof TorchButton)) return;
    event.setCanceled(true);
    Minecraft.getMinecraft().displayGuiScreen(new Options(event.gui));
  }
  @SubscribeEvent public void draw(GuiScreenEvent.DrawScreenEvent.Post event) {
    GraphicsPresetDropdown.draw(event.gui, event.mouseX, event.mouseY);
  }
  private static String graphicsLabel() {
    try {
      return I18n.format("mbo.graphics.title") + ": "
          + GraphicsPresetDropdown.label(GraphicsPresetDropdown.current()) + "  v";
    } catch (NullPointerException clientNotReady) { // no language or game settings yet (headless checks)
      return "mbo.graphics.title  v";
    }
  }
  public static final class TorchButton extends GuiButton {
    private final RenderItem renderer = new RenderItem();
    private final ItemStack icon = new ItemStack(Blocks.torch);
    TorchButton(int x,int y) { super(29471,x,y,20,20,""); }
    @Override public void drawButton(Minecraft mc,int mouseX,int mouseY) {
      super.drawButton(mc,mouseX,mouseY);
      if (!visible) return;
      GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT);
      try { RenderHelper.enableGUIStandardItemLighting(); renderer.renderItemAndEffectIntoGUI(mc.fontRenderer,mc.getTextureManager(),icon,xPosition+2,yPosition+2); }
      finally { GL11.glPopAttrib(); }
      if (mouseX >= xPosition && mouseX < xPosition+width && mouseY >= yPosition && mouseY < yPosition+height) {
        String label = I18n.format("mbo.light.title");
        mc.fontRenderer.drawStringWithShadow(label,Math.max(4,xPosition-mc.fontRenderer.getStringWidth(label)+20),yPosition+24,0xFFFFFF);
      }
    }
  }
  public static final class Options extends GuiScreen {
    private final GuiScreen parent;
    Options(GuiScreen parent) { this.parent = parent; }
    @Override public void initGui() {
      buttonList.clear();
      int top=height/2-94;
      buttonList.add(new GuiButton(0,width/2-100,top,200,20,toggleLabel()));
      buttonList.add(new LightSlider(1,width/2-100,top+24,1F,ColoredLightConfig.strength));
      buttonList.add(new LightSlider(2,width/2-100,top+48,2F,ColoredLightConfig.brightnessGain));
      buttonList.add(new GuiButton(4,width/2-100,top+72,200,20,I18n.format("mbo.light.entities")+": "+I18n.format(ColoredLightConfig.entityLighting?"options.on":"options.off")));
      buttonList.add(new GuiButton(5,width/2-100,top+96,200,20,I18n.format("mbo.light.dynamic")+": "+I18n.format(ColoredLightConfig.dynamicLights?"options.on":"options.off")));
      buttonList.add(new GuiButton(6,width/2-100,top+120,200,20,I18n.format("mbo.light.speed")+": "+I18n.format("mbo.light.speed."+ColoredLightConfig.updateSpeed)));
      buttonList.add(new GuiButton(7,width/2-100,top+144,200,20,I18n.format("mbo.light.mode")+": "+
          I18n.format(ColoredLightConfig.threadedPropagation?"mbo.light.mode.threaded":"mbo.light.mode.adaptive")));
      buttonList.add(new GuiButton(3,width/2-100,top+188,200,20,I18n.format("gui.done")));
    }
    private static String toggleLabel() { return I18n.format("mbo.light.enabled") + ": " + I18n.format(ColoredLightConfig.enabled ? "options.on" : "options.off"); }
    private static String valueLabel(String key,float value) { return I18n.format(key) + ": " + Math.round(value*100) + "%"; }
    @Override protected void actionPerformed(GuiButton button) {
      if(button instanceof LightSlider)return;
      if (button.id == 3) { mc.displayGuiScreen(parent); return; }
      if(button.id==5) {
        ColoredLightConfig.dynamicLights=!ColoredLightConfig.dynamicLights;
        ColoredLightConfig.saveUserOptions();ColoredLightClient.INSTANCE.applyDynamicOptions();initGui();return;
      }
      if(button.id==7) {
        ColoredLightConfig.threadedPropagation=!ColoredLightConfig.threadedPropagation;
        ColoredLightConfig.saveUserOptions();initGui();return;
      }
      if(button.id==6) {
        ColoredLightConfig.updateSpeed=(ColoredLightConfig.updateSpeed+1)%3;
        ColoredLightConfig.saveUserOptions();initGui();return;
      }
      if (button.id == 4) {
        ColoredLightConfig.entityLighting=!ColoredLightConfig.entityLighting;
        if(!ColoredLightConfig.entityLighting)ColoredEntityLightHooks.release();
        ColoredLightConfig.saveUserOptions();initGui();return;
      }
      if (button.id == 0) ColoredLightConfig.enabled = !ColoredLightConfig.enabled;
      ColoredLightConfig.saveUserOptions(); ColoredLightClient.INSTANCE.applyOptions(); initGui();
    }
    @Override public void onGuiClosed() {
      for(Object button:buttonList)if(button instanceof LightSlider)((LightSlider)button).commit();
    }
    @Override protected void keyTyped(char letter,int key) { if (key == 1) mc.displayGuiScreen(parent); }
    @Override public void drawScreen(int mouseX,int mouseY,float partial) {
      drawDefaultBackground(); drawCenteredString(fontRendererObj,I18n.format("mbo.light.title"),width/2,height/2-112,0xFFFFFF);
      String hint="mbo.light.offHint";
      for(Object value:buttonList) {
        GuiButton button=(GuiButton)value;
        if(mouseX>=button.xPosition && mouseX<button.xPosition+button.width && mouseY>=button.yPosition && mouseY<button.yPosition+button.height) {
          if(button.id==5)hint="mbo.light.dynamicHint";
          if(button.id==7)hint="mbo.light.modeHint";
          if(button.id==6)hint="mbo.light.speedHint";
        }
      }
      drawCenteredString(fontRendererObj,I18n.format(hint),width/2,height/2+78,0xAAAAAA);
      super.drawScreen(mouseX,mouseY,partial);
    }
  }
  public static final class LightSlider extends GuiButton {
    private final float maximum;
    private float value;
    private boolean dragging,changed;
    LightSlider(int id,int x,int y,float maximum,float initial) {
      super(id,x,y,200,20,"");this.maximum=maximum;value=Math.max(0,Math.min(maximum,initial));label();
    }
    static float mouseValue(int mouseX,int x,int width,float maximum) {
      float fraction=Math.max(0,Math.min(1,(mouseX-x-4)/(float)(width-8)));
      return Math.round(fraction*maximum*100)/100F;
    }
    private void label() {displayString=Options.valueLabel(id==1?"mbo.light.saturation":"mbo.light.brightness",value);}
    private void update(int mouseX) {
      float next=mouseValue(mouseX,xPosition,width,maximum);
      if(next!=value){value=next;changed=true;label();}
    }
    @Override public int getHoverState(boolean hovered) {return 0;}
    @Override public boolean mousePressed(Minecraft mc,int mouseX,int mouseY) {
      if(!super.mousePressed(mc,mouseX,mouseY))return false;
      dragging=true;update(mouseX);return true;
    }
    @Override protected void mouseDragged(Minecraft mc,int mouseX,int mouseY) {
      if(!visible)return;
      if(dragging)update(mouseX);
      GL11.glColor4f(1,1,1,1);
      int handle=xPosition+Math.round((width-8)*value/maximum);
      drawTexturedModalRect(handle,yPosition,0,66,4,20);
      drawTexturedModalRect(handle+4,yPosition,196,66,4,20);
    }
    @Override public void mouseReleased(int mouseX,int mouseY) {dragging=false;commit();}
    private void commit() {
      if(!changed)return;changed=false;
      if(id==1)ColoredLightConfig.strength=value;else ColoredLightConfig.brightnessGain=value;
      ColoredLightConfig.saveUserOptions();ColoredLightClient.INSTANCE.applyOptions();
    }
  }
}
