package ru.givler.mbo.client.settings;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Properties;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.lang.reflect.Field;
import cpw.mods.fml.common.Loader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import ru.givler.mbo.client.lighting.ColoredLightClient;
import ru.givler.mbo.config.ColoredLightConfig;

/** Explicit allowlist of client settings controlled by the Ariamis quality profiles. */
public final class GraphicsPresets {
  private static final String SODIUM = "me.jellysquid.mods.sodium.client.gui.";
  private static final String DH = "com.seibel.distanthorizons.core.config.Config$Client";
  private static final String DH_GRAPHICS = DH + "$Advanced$Graphics";

  public enum Preset {
    MINIMUM(6, 0, 0, 0, 0, null, 0, 0),
    LOW(8, 1, 2, 1, 48, "LOWEST", 0, 0),
    MEDIUM(10, 2, 4, 2, 64, "LOW", 8, 2),
    HIGH(12, 2, 4, 3, 96, "MEDIUM", 12, 3),
    MAXIMUM(16, 2, 4, 4, 128, "MEDIUM", 16, 4),
    ULTRA(20, 2, 4, 5, 192, "HIGH", 20, 6);

    final int chunks, ao, mipmaps, blend, lod, lightRadius, lightSources;
    final String lodDetail;

    Preset(int chunks, int ao, int mipmaps, int blend, int lod, String lodDetail,
        int lightRadius, int lightSources) {
      this.chunks = chunks;
      this.ao = ao;
      this.mipmaps = mipmaps;
      this.blend = blend;
      this.lod = lod;
      this.lodDetail = lodDetail;
      this.lightRadius = lightRadius;
      this.lightSources = lightSources;
    }

    public String key() {
      return "mbo.graphics." + name().toLowerCase(java.util.Locale.ROOT);
    }
  }

  private GraphicsPresets() {}

  public static Preset current() throws ReflectiveOperationException {
    Minecraft mc = Minecraft.getMinecraft();
    for (Preset preset : Preset.values()) {
      if (new Settings(mc, preset, null).changes.isEmpty()) return preset;
    }
    return null;
  }

  private static Path customFile() {
    return Minecraft.getMinecraft().mcDataDir.toPath()
        .resolve("config/MoreBeyondOrdinary/graphics-preset.properties");
  }

  public static boolean hasSavedPreset() {
    return Files.isRegularFile(customFile());
  }

  public static void savePreset() throws ReflectiveOperationException, IOException {
    Path file = customFile();
    Properties values = hasSavedPreset() ? readSavedPreset() : new Properties();
    values.putAll(new Settings(Minecraft.getMinecraft(), Preset.ULTRA, null).snapshot);
    Files.createDirectories(file.getParent());
    Path temp = Files.createTempFile(file.getParent(), "graphics-preset-", ".tmp");
    try {
      try (OutputStream out = Files.newOutputStream(temp)) {
        values.store(out, "Saved Ariamis graphics preset");
      }
      Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(temp);
    }
  }

  private static Properties readSavedPreset() throws IOException {
    Properties values = new Properties();
    try (InputStream in = Files.newInputStream(customFile())) {
      values.load(in);
    }
    return values;
  }

  public static List<Difference> preview(Preset preset) throws ReflectiveOperationException, IOException {
    return settings(preset).differences;
  }

  private static Settings settings(Preset preset) throws ReflectiveOperationException, IOException {
    return new Settings(Minecraft.getMinecraft(), preset == null ? Preset.ULTRA : preset,
        preset == null ? readSavedPreset() : null);
  }

  public static void apply(Preset preset) throws ReflectiveOperationException, IOException {
    Minecraft mc = Minecraft.getMinecraft();
    Settings settings = settings(preset);
    if (settings.changes.isEmpty()) return;
    for (Change change : settings.changes) change.apply();
    if (settings.sodium != null) call(settings.sodium, "writeChanges");
    mc.gameSettings.saveOptions();
    if (settings.rgb) ColoredLightClient.INSTANCE.applyOptions();
    if (settings.assets) {
      if (settings.sodium != null)
        Class.forName(SODIUM + "SodiumGameOptions").getMethod("applyAtlasSettings").invoke(null);
      mc.refreshResources();
    } else if (mc.theWorld != null) {
      mc.renderGlobal.loadRenderers();
    }
  }

  public static final class Difference {
    final String key;
    final Object from, to;

    Difference(String key, Object from, Object to) {
      this.key = key;
      this.from = from;
      this.to = to;
    }

    int direction() {
      int before = rank(from), after = rank(to);
      return before < 0 || after < 0 ? 0 : Integer.compare(after, before);
    }

    private int rank(Object value) {
      if (value instanceof Integer) return (Integer) value;
      if (value instanceof Boolean) {
        int enabled = (Boolean) value ? 1 : 0;
        return key.endsWith("Clouds") || "enableCloudRendering".equals(key) ? -1 : enabled;
      }
      switch (((Enum<?>) value).name()) {
        case "OFF": return 0;
        case "DEFAULT": return -1;
        case "FAST":
        case "LOWEST":
        case "SHELLED_FAST": return 1;
        case "SMART":
        case "LOW": return 2;
        case "FANCY":
        case "MEDIUM":
        case "ON": return 3;
        case "SHELLED_FANCY":
        case "DETAILED":
        case "HIGH": return 4;
        case "EXTREME":
        case "HIGHEST": return 5;
        default: return -1;
      }
    }
  }

  private static final class Settings {
    final List<Change> changes = new ArrayList<>();
    final List<Difference> differences = new ArrayList<>();
    final Properties snapshot = new Properties();
    final Properties custom;
    Object sodium;
    boolean assets, rgb;

    Settings(Minecraft mc, Preset p, Properties custom) throws ReflectiveOperationException {
      this.custom = custom;
      GameSettings game = mc.gameSettings;
      int distance = Math.min(p.chunks, (int) GameSettings.Options.RENDER_DISTANCE.getValueMax());
      add("distance", game.renderDistanceChunks, distance, v -> game.renderDistanceChunks = v);
      add("ao", game.ambientOcclusion, p.ao, v -> game.ambientOcclusion = v);
      add("mipmaps", game.mipmapLevels, p.mipmaps, v -> game.mipmapLevels = v);
      assets = !Objects.equals(game.mipmapLevels, expected("mipmaps", game.mipmapLevels, p.mipmaps));
      if (Loader.isModLoaded("angelica")) {
        Object storage = Class.forName(SODIUM + "options.storage.SodiumOptionsStorage")
            .getConstructor().newInstance();
        sodium = call(storage, "getData");
        Object quality = sodium.getClass().getField("quality").get(sodium);
        field(quality, "biomeBlendRadius", p.blend);
        field(quality, "grassQuality", p.ordinal() < Preset.HIGH.ordinal() ? "FAST" : "FANCY");
        if (Boolean.TRUE.equals(Class.forName("com.gtnewhorizons.angelica.config.AngelicaConfig")
            .getField("enableNotFineFeatures").get(null))) {
          notFine("MODE_CLOUDS", "OFF");
          notFine("MODE_LEAVES", p == Preset.MEDIUM ? "SMART"
              : p.ordinal() < Preset.HIGH.ordinal() ? "FAST" : "SHELLED_FANCY");
          notFine("MODE_SHADOWS", p.ordinal() < Preset.MEDIUM.ordinal() ? "OFF" : "ON");
        }
      }
      add("vanillaClouds", game.clouds, false, v -> game.clouds = v);
      if (Loader.isModLoaded("ariamisdh")) {
        dh(DH, "quickEnableRendering", p.lod != 0);
        dh(DH_GRAPHICS + "$GenericRendering", "enableCloudRendering", false);
        if (p.lod != 0 || custom != null) {
          dh(DH_GRAPHICS + "$Quality", "lodChunkRenderDistanceRadius", p.lod);
          dh(DH_GRAPHICS + "$Quality", "horizontalQuality", p.lodDetail);
        }
      }
      add("mirrors", MirrorSettings.mode(), p.ordinal() < Preset.HIGH.ordinal()
          ? MirrorSettings.Mode.FAST : MirrorSettings.Mode.DETAILED, MirrorSettings::apply);
      int before = changes.size();
      add("rgb", ColoredLightConfig.enabled, p.lightRadius != 0, v -> ColoredLightConfig.enabled = v);
      add("dynamic", ColoredLightConfig.dynamicLights, p.lightSources != 0, v -> ColoredLightConfig.dynamicLights = v);
      if (p.lightRadius != 0 || custom != null)
        add("radius", ColoredLightConfig.radius, p.lightRadius, v -> ColoredLightConfig.radius = v);
      if (p.lightSources != 0 || custom != null)
        add("sources", ColoredLightConfig.dynamicLimit, p.lightSources, v -> ColoredLightConfig.dynamicLimit = v);
      rgb = changes.size() != before;
      if (rgb) changes.add(ColoredLightConfig::saveGraphicsPresetOptions);
    }

    <T> void add(String key, T actual, T target, Consumer<T> setter)
        throws ReflectiveOperationException {
      @SuppressWarnings("unchecked")
      T expected = (T) expected(key, actual, target);
      change(key, actual, expected, () -> setter.accept(expected));
    }

    private Object expected(String key, Object actual, Object target)
        throws ReflectiveOperationException {
      if (custom == null) return convert(actual, target);
      String value = custom.getProperty(key);
      if (value == null) return actual;
      if (actual instanceof Integer) {
        int number = Integer.parseInt(value);
        if (key.equals("distance")) {
          number = Math.max(2, Math.min(number, (int) GameSettings.Options.RENDER_DISTANCE.getValueMax()));
        }
        return number;
      }
      if (actual instanceof Boolean) return Boolean.valueOf(value);
      return convert(actual, value);
    }

    private void change(String key, Object actual, Object expected, Change setter) {
      snapshot.setProperty(key, actual instanceof Enum ? ((Enum<?>) actual).name() : actual.toString());
      if (!Objects.equals(actual, expected)) {
        differences.add(new Difference(key, actual, expected));
        changes.add(setter);
      }
    }

    void field(Object target, String name, Object value) throws ReflectiveOperationException {
      Field field = target.getClass().getField(name);
      Object actual = field.get(target);
      Object expected = expected(name, actual, value);
      change(name, actual, expected, () -> field.set(target, expected));
    }

    void notFine(String name, String value) throws ReflectiveOperationException {
      Class<?> settings = Class.forName("jss.notfine.core.Settings");
      Object option = settings.getField("option").get(settings.getField(name).get(null));
      Object actual = call(option, "getStore");
      Object expected = expected(name, actual, value);
      if (!actual.equals(expected)) {
        Class<?> type = Class.forName("jss.notfine.core.Settings$NotFineOption");
        change(name, actual, expected, () -> {
          type.getMethod("setValue", Object.class).invoke(option, expected);
          type.getMethod("applyChanges").invoke(option);
          Object storage = type.getMethod("getStorage").invoke(option);
          call(storage, "save");
        });
      } else {
        change(name, actual, expected, () -> {});
      }
    }

    void dh(String owner, String name, Object value) throws ReflectiveOperationException {
      Object option = Class.forName(owner).getField(name).get(null);
      Object actual = call(option, "get");
      Object expected = expected(name, actual, value);
      change(name, actual, expected, () -> option.getClass().getMethod("set", Object.class).invoke(option, expected));
    }
  }

  private static Object convert(Object actual, Object value) throws ReflectiveOperationException {
    if (!(actual instanceof Enum) || !(value instanceof String)) return value;
    return ((Enum<?>) actual).getDeclaringClass().getField((String) value).get(null);
  }

  private static Object call(Object target, String method) throws ReflectiveOperationException {
    return target.getClass().getMethod(method).invoke(target);
  }

  private interface Change {
    void apply() throws ReflectiveOperationException;
  }
}
