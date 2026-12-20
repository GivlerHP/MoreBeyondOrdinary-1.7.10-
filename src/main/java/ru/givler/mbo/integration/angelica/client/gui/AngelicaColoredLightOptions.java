package ru.givler.mbo.integration.angelica.client.gui;

import com.google.common.collect.ImmutableList;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import ru.givler.mbo.config.ColoredLightConfig;
import ru.givler.mbo.config.ParticleConfig;
import ru.givler.mbo.client.lighting.ColoredLightClient;
import ru.givler.mbo.client.lighting.ColoredEntityLightHooks;
import ru.givler.mbo.client.settings.ItemSpriteSettings;
import ru.givler.mbo.client.settings.MirrorSettings;
import ru.givler.mbo.client.settings.GraphicsPresetDropdown;

/** Native Angelica controls through its optional API; vanilla keeps MBO's existing menu. */
public final class AngelicaColoredLightOptions {
  private static final String ROOT="me.jellysquid.mods.sodium.client.gui.options.";
  private AngelicaColoredLightOptions() {}
  public static boolean attach(GuiScreen screen) {
    if(!screen.getClass().getName().equals("me.flashyreese.mods.reeses_sodium_options.client.gui.ReeseSodiumVideoOptionsScreen"))return false;
    try {
      Field field=screen.getClass().getDeclaredField("pages");field.setAccessible(true);
      List<Object> pages=(List<Object>)field.get(screen);
      for(Object page:pages)if("RGB-MBO".equals(page.getClass().getMethod("getName").invoke(page)))return true;
      AngelicaGuiScale.replace(pages);
      attachGraphicsPresets(screen, pages);
      AngelicaWindowOptions.attach(pages);
      attachCubicParticles(pages);
      attachItemOutline(pages);
      attachMirrors(pages);
      pages.add(createPage());
      pages.add(AngelicaCtmOptions.createPage());
      screen.getClass().getMethod("rebuildGUI").invoke(screen);
      return true;
    }catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot add RGB-MBO page to Angelica",e);}
  }

  private static void attachGraphicsPresets(GuiScreen screen, List<Object> pages)
      throws ReflectiveOperationException {
    Object general = pages.get(0);
    Class<?> optionType = Class.forName(ROOT + "Option");
    Method changed = optionType.getMethod("hasChanged");
    GuiScreen parent = (GuiScreen) screen.getClass().getField("prevScreen").get(screen);
    Constructor<?> constructor = screen.getClass().getConstructor(GuiScreen.class);
    Runnable open = () -> GraphicsPresetDropdown.openAtPointer(screen, () -> {
          try {
            Minecraft.getMinecraft().displayGuiScreen((GuiScreen) constructor.newInstance(parent));
          } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot reopen Angelica video settings", failure);
          }
        });
    BooleanSupplier available = () -> {
      try {
        for (Object page : pages) {
          for (Object option : (List<?>) page.getClass().getMethod("getOptions").invoke(page)) {
            if (Boolean.TRUE.equals(changed.invoke(option))) return false;
          }
        }
        return true;
      } catch (ReflectiveOperationException failure) {
        return false;
      }
    };
    Supplier<String> label = new Supplier<String>() {
      private long lastRead;
      private String value;

      @Override
      public String get() {
        long now = System.nanoTime();
        if (value == null || now - lastRead >= 500_000_000L) {
          value = GraphicsPresetDropdown.label(GraphicsPresetDropdown.current()) + "  v";
          lastRead = now;
        }
        return value;
      }
    };
    Object link = Class.forName(ROOT + "ActionOption")
        .getConstructor(String.class, String.class, Supplier.class, Runnable.class, BooleanSupplier.class)
        .newInstance(I18n.format("mbo.graphics.title"), I18n.format("mbo.graphics.hint"),
            label, open, available);
    Object group = Class.forName(ROOT + "OptionGroup").getMethod("createBuilder").invoke(null);
    group.getClass().getMethod("add", optionType).invoke(group, link);
    List<Object> groups = new ArrayList<>();
    groups.add(group.getClass().getMethod("build").invoke(group));
    groups.addAll((List<?>) general.getClass().getMethod("getGroups").invoke(general));
    pages.set(0, general.getClass().getConstructor(String.class, ImmutableList.class)
        .newInstance(general.getClass().getMethod("getName").invoke(general), ImmutableList.copyOf(groups)));
  }
  private enum LightMode { ADAPTIVE, THREADED }

  public static Object createPage() throws ReflectiveOperationException {
    final Map<String,Object> values=new HashMap<String,Object>();
    values.put("enabled",ColoredLightConfig.enabled);values.put("entities",ColoredLightConfig.entityLighting);
    values.put("dynamic",ColoredLightConfig.dynamicLights);values.put("saturation",Math.round(ColoredLightConfig.strength*100));
    values.put("brightness",Math.round(ColoredLightConfig.brightnessGain*100));values.put("speed",ColoredLightConfig.updateSpeed);
    values.put("mode",ColoredLightConfig.threadedPropagation ? LightMode.THREADED : LightMode.ADAPTIVE);
    values.put("particles",ParticleConfig.rgbLighting);
    Class<?> storageType=Class.forName(ROOT+"storage.OptionStorage");
    Object storage=Proxy.newProxyInstance(storageType.getClassLoader(),new Class<?>[]{storageType},(proxy,method,args)->{
      if(method.getName().equals("getData"))return values;
      if(method.getName().equals("save")){save(values);return null;}
      if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);
      if(method.getName().equals("equals"))return proxy==args[0];
      return "MBO RGB options";
    });
    Object group=Class.forName(ROOT+"OptionGroup").getMethod("createBuilder").invoke(null);
    add(group,storage,storageType,"enabled",Boolean.class,1,"offHint");
    add(group,storage,storageType,"saturation",Integer.class,100,"offHint");
    add(group,storage,storageType,"brightness",Integer.class,200,"offHint");
    add(group,storage,storageType,"entities",Boolean.class,1,"offHint");
    add(group,storage,storageType,"particles",Boolean.class,1,"particlesHint");
    add(group,storage,storageType,"dynamic",Boolean.class,1,"dynamicHint");
    add(group,storage,storageType,"speed",Integer.class,2,"speedHint");
    add(group,storage,storageType,"mode",LightMode.class,1,"modeHint");
    Object built=group.getClass().getMethod("build").invoke(group);
    return Class.forName(ROOT+"OptionPage").getConstructor(String.class,ImmutableList.class)
        .newInstance("RGB-MBO",ImmutableList.of(built));
  }
  private static void add(Object group,Object storage,Class<?> storageType,String key,Class<?> valueType,int max,String hint)throws ReflectiveOperationException {
    Object builder=Class.forName(ROOT+"OptionImpl").getMethod("createBuilder",Class.class,storageType).invoke(null,valueType,storage);
    builder.getClass().getMethod("setName",String.class).invoke(builder,I18n.format("mbo.light."+key));
    builder.getClass().getMethod("setTooltip",String.class).invoke(builder,I18n.format("mbo.light."+hint));
    BiConsumer<Map<String,Object>,Object> setter=(data,value)->data.put(key,value);
    Function<Map<String,Object>,Object> getter=data->data.get(key);
    builder.getClass().getMethod("setBinding",BiConsumer.class,Function.class).invoke(builder,setter,getter);
    Function<Object,Object> control=option->{try {
      Class<?> optionType=Class.forName(ROOT+"Option");
      if(valueType==Boolean.class)return Class.forName(ROOT+"control.TickBoxControl").getConstructor(optionType).newInstance(option);
      if(valueType==LightMode.class) {
        String[] labels={I18n.format("mbo.light.mode.adaptive"), I18n.format("mbo.light.mode.threaded")};
        return Class.forName(ROOT+"control.CyclingControl")
            .getConstructor(optionType,Class.class,String[].class).newInstance(option,valueType,labels);
      }
      if(valueType==ItemSpriteSettings.Mode.class) {
        String[] labels={
            I18n.format("mbo.light.itemOutline.firstPerson"),
            I18n.format("mbo.light.itemOutline.off")
        };
        return Class.forName(ROOT+"control.CyclingControl")
            .getConstructor(optionType,Class.class,String[].class).newInstance(option,valueType,labels);
      }
      if(valueType==MirrorSettings.Mode.class) {
        String[] labels={
            I18n.format("mbo.light.mirrors.detailed"),
            I18n.format("mbo.light.mirrors.fast"),
            I18n.format("mbo.light.mirrors.off")
        };
        return Class.forName(ROOT+"control.CyclingControl")
            .getConstructor(optionType,Class.class,String[].class).newInstance(option,valueType,labels);
      }
      Class<?> formatterType=Class.forName(ROOT+"control.ControlValueFormatter");
      Object formatter=Proxy.newProxyInstance(formatterType.getClassLoader(),new Class<?>[]{formatterType},(p,m,a)->{
        if(m.getName().equals("format"))return key.equals("speed")?I18n.format("mbo.light.speed."+a[0]):a[0]+"%";
        if(m.getName().equals("hashCode"))return System.identityHashCode(p);
        if(m.getName().equals("equals"))return p==a[0];return "MBO formatter";
      });
      return Class.forName(ROOT+"control.SliderControl").getConstructor(optionType,int.class,int.class,int.class,formatterType)
          .newInstance(option,0,max,1,formatter);
    }catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot create native RGB control",e);}};
    builder.getClass().getMethod("setControl",Function.class).invoke(builder,control);
    Object option=builder.getClass().getMethod("build").invoke(builder);
    group.getClass().getMethod("add",Class.forName(ROOT+"Option")).invoke(group,option);
  }
  private static void save(Map<String,Object> values) {
    boolean enabled=(Boolean)values.get("enabled"), entities=(Boolean)values.get("entities"), dynamic=(Boolean)values.get("dynamic");
    float saturation=((Integer)values.get("saturation"))/100F, brightness=((Integer)values.get("brightness"))/100F;
    boolean rebuild=enabled!=ColoredLightConfig.enabled || saturation!=ColoredLightConfig.strength || brightness!=ColoredLightConfig.brightnessGain;
    boolean dynamicChanged=dynamic!=ColoredLightConfig.dynamicLights;
    ColoredLightConfig.enabled=enabled;ColoredLightConfig.entityLighting=entities;ColoredLightConfig.dynamicLights=dynamic;
    ColoredLightConfig.strength=saturation;ColoredLightConfig.brightnessGain=brightness;ColoredLightConfig.updateSpeed=(Integer)values.get("speed");
    ColoredLightConfig.threadedPropagation=values.get("mode")==LightMode.THREADED;
    ParticleConfig.rgbLighting=(Boolean)values.get("particles");ParticleConfig.save();
    if(!entities)ColoredEntityLightHooks.release();
    ColoredLightConfig.saveUserOptions();
    if(rebuild)ColoredLightClient.INSTANCE.applyOptions();
    else if(dynamicChanged)ColoredLightClient.INSTANCE.applyDynamicOptions();
  }

  /** Insert the independent cube toggle immediately after Angelica's particle quantity. */
  public static void attachCubicParticles(List<Object> pages)throws ReflectiveOperationException {
    attachOption(pages,"cubicParticles",null,"options.particles",Boolean.class,ParticleConfig.cubicParticles,value->{
      ParticleConfig.cubicParticles=value;
      ParticleConfig.save();
    });
  }

  private static void attachItemOutline(List<Object> pages)throws ReflectiveOperationException {
    attachOption(pages,"itemOutline","sodium.options.pages.quality",null,
        ItemSpriteSettings.Mode.class,ItemSpriteSettings.mode(),ItemSpriteSettings::apply);
  }

  public static void attachMirrors(List<Object> pages)throws ReflectiveOperationException {
    attachOption(pages,"mirrors","sodium.options.pages.quality",null,
        MirrorSettings.Mode.class,MirrorSettings.mode(),MirrorSettings::apply);
  }

  private static <T> void attachOption(List<Object> pages,String key,String pageKey,String anchorKey,
      Class<T> valueType,T initial,Consumer<T> save)throws ReflectiveOperationException {
    for(int index=0;index<pages.size();index++) {
      Object page=pages.get(index);
      boolean found=pageKey!=null && I18n.format(pageKey).equals(page.getClass().getMethod("getName").invoke(page));
      for(Object option:(List<?>)page.getClass().getMethod("getOptions").invoke(page)) {
        Object label=option.getClass().getMethod("getName").invoke(option);
        if(I18n.format("mbo.light."+key).equals(label)) return;
        if(anchorKey!=null && I18n.format(anchorKey).equals(label)) found=true;
      }
      if(!found) continue;
      Map<String,Object> values=new HashMap<String,Object>();values.put(key,initial);
      Class<?> storageType=Class.forName(ROOT+"storage.OptionStorage");
      Object storage=Proxy.newProxyInstance(storageType.getClassLoader(),new Class<?>[]{storageType},(proxy,method,args)->{
        if(method.getName().equals("getData"))return values;
        if(method.getName().equals("save")) {
          save.accept(valueType.cast(values.get(key)));return null;
        }
        if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);
        if(method.getName().equals("equals"))return proxy==args[0];return "MBO "+key;
      });
      List<Object> groups=new ArrayList<Object>();
      for(Object group:(List<?>)page.getClass().getMethod("getGroups").invoke(page)) {
        if(anchorKey==null){groups.add(group);continue;}
        Object builder=Class.forName(ROOT+"OptionGroup").getMethod("createBuilder").invoke(null);
        Method append=builder.getClass().getMethod("add",Class.forName(ROOT+"Option"));
        for(Object option:(List<?>)group.getClass().getMethod("getOptions").invoke(group)) {
          append.invoke(builder,option);
          if(I18n.format(anchorKey).equals(option.getClass().getMethod("getName").invoke(option)))
            add(builder,storage,storageType,key,valueType,1,key+"Hint");
        }
        groups.add(builder.getClass().getMethod("build").invoke(builder));
      }
      if(anchorKey==null) {
        Object builder=Class.forName(ROOT+"OptionGroup").getMethod("createBuilder").invoke(null);
        add(builder,storage,storageType,key,valueType,1,key+"Hint");
        groups.add(builder.getClass().getMethod("build").invoke(builder));
      }
      pages.set(index,page.getClass().getConstructor(String.class,ImmutableList.class).newInstance(
          page.getClass().getMethod("getName").invoke(page),ImmutableList.copyOf(groups)));
      return;
    }
    if(anchorKey!=null) throw new IllegalStateException("Angelica option not found: "+anchorKey);
  }
}
