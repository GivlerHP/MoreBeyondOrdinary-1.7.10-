package ru.givler.mbo.integration.sereneseasons;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import ru.givler.mbo.integration.weather.WeatherClimate;

/** Optional bridge to the world-aware precipitation rules in Serene Seasons for 1.7.10. */
public final class SereneSeasonsWeather implements WeatherClimate.Provider {
  private final Class<?> seasonalBiome;
  private final MethodHandle precipitates, temperature, originalRain, originalSnow;
  private final MethodHandle seasonState, subSeason, tropicalSeason;

  SereneSeasonsWeather() throws ReflectiveOperationException {
    Class<?> rules = Class.forName("sereneseasons.season.SeasonASMHelper");
    Class<?> helper = Class.forName("sereneseasons.api.season.SeasonHelper");
    Class<?> state = Class.forName("sereneseasons.api.season.ISeasonState");
    seasonalBiome = Class.forName("sereneseasons.asm.IBiomeMixin");
    MethodHandles.Lookup lookup = MethodHandles.publicLookup();
    precipitates = lookup.unreflect(rules.getMethod("shouldRenderRainSnow", World.class, BiomeGenBase.class));
    temperature = lookup.unreflect(rules.getMethod("getFloatTemperature",
        World.class, BiomeGenBase.class, int.class, int.class, int.class));
    MethodType biomeFlag = MethodType.methodType(boolean.class, Object.class);
    originalRain = lookup.unreflect(seasonalBiome.getMethod("canSpawnLightningBoltOld")).asType(biomeFlag);
    originalSnow = lookup.unreflect(seasonalBiome.getMethod("getEnableSnowOld")).asType(biomeFlag);
    seasonState = lookup.unreflect(helper.getMethod("getSeasonState", World.class))
        .asType(MethodType.methodType(Object.class, World.class));
    MethodType seasonType = MethodType.methodType(Enum.class, Object.class);
    subSeason = lookup.unreflect(state.getMethod("getSubSeason")).asType(seasonType);
    tropicalSeason = lookup.unreflect(state.getMethod("getTropicalSeason")).asType(seasonType);
  }

  public static void init() {
    if (!Loader.isModLoaded("sereneseasons")) return;
    try {
      WeatherClimate.install(new SereneSeasonsWeather());
    } catch (ReflectiveOperationException | LinkageError unavailable) {
      FMLLog.warning("[MBO] Serene Seasons weather API unavailable: %s", unavailable);
    }
  }

  @Override
  public WeatherClimate at(World world, BiomeGenBase biome, int x, int y, int z) {
    try {
      // In this port, getEnableSnow() means that precipitation can render, including rain.
      if ((boolean) precipitates.invokeExact(world, biome)) {
        return (float) temperature.invokeExact(world, biome, x, y, z) < 0.15F
            ? WeatherClimate.SNOW : WeatherClimate.RAIN;
      }
      // Original biome flags distinguish seasonal suppression from a naturally dry biome.
      Object original = biome;
      if (seasonalBiome.isInstance(original)
          && ((boolean) originalRain.invokeExact(original) || (boolean) originalSnow.invokeExact(original))) {
        return WeatherClimate.NONE;
      }
      return WeatherClimate.DRY;
    } catch (Throwable failure) {
      throw invocationFailure(failure);
    }
  }

  @Override
  public int revision(World world) {
    try {
      Object state = (Object) seasonState.invokeExact(world);
      return ((Enum<?>) subSeason.invokeExact(state)).ordinal() << 8
          | ((Enum<?>) tropicalSeason.invokeExact(state)).ordinal();
    } catch (Throwable failure) {
      throw invocationFailure(failure);
    }
  }

  private static RuntimeException invocationFailure(Throwable failure) {
    if (failure instanceof Error) throw (Error) failure;
    if (failure instanceof RuntimeException) return (RuntimeException) failure;
    return new IllegalStateException("Cannot query Serene Seasons weather", failure);
  }
}
